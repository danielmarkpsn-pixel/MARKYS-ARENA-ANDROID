#include <libretro.h>
#include <fcntl.h>
#include <sys/stat.h>
#include <unistd.h>
#include <sys/mman.h>
#include <dlfcn.h>
#include <dirent.h>
#include <string>
#include <vector>
#include <deque>
#include <map>
#include <algorithm>
#include <cstdio>
#include <cstring>
#include <cmath>
#include <cerrno>
#include "presets.h"
#ifndef HOST
#include "gpu.h"
#endif
#if !defined(HOST) || defined(VK_TEST)
#include "arena_vk.h"
#endif
namespace {
void* handle;
int profile=0;bool sent=false,failed=false;
static retro_keyboard_event_t keyboardCb=nullptr;
bool running=false,initialized=false;
// Quadro/áudio dinâmicos com teto seguro: crescem sob demanda em vez de
// descartar quadro maior que 1024x768 ou truncar áudio em 16384 amostras.
const unsigned MAX_W=2560,MAX_H=1600,MAX_SND=65536;
unsigned keys,w,h,n,format;
std::vector<int32_t> pixels;
std::vector<int16_t> sound;
std::string root,path;
std::vector<unsigned char> bytes;
std::map<std::string,std::string> overrides;
// Opções reais do motor escolhidas pelo jogador (menu Áudio/Gráficos):
// NÃO são limpas no boot — antes tudo voltava ao preset e o menu
// parecia padrão mesmo com escolha salva.
std::map<std::string,std::string> userOptions;
unsigned geoMaxW=0,geoMaxH=0;
// hwMode: 0 software, 1 GLES (gpu.h), 2 Vulkan (arena_vk.h).
int hwMode=0;bool hwPs2=false,hwWide=false,hwStarted=false;
void* hwWindow=nullptr;
#ifdef HOST
// Gancho do teste headless: registra pedido HW e a ordem contexto/load.
bool hostHwRequested=false,hostHwStarted=false,hostHwPrepared=false;
retro_hw_render_callback hostHwCb{};
#endif
bool ensurePixels(unsigned width,unsigned height){
    if(!width||!height||width>MAX_W||height>MAX_H)return false;
    if(pixels.size()<size_t(width)*height)pixels.resize(size_t(width)*height);
    return true;
}
#define LIST(X) X(set_environment) X(set_video_refresh) X(set_audio_sample) X(set_audio_sample_batch) X(set_input_state) X(set_input_poll) X(init) X(deinit) X(load_game) X(unload_game) X(get_system_av_info) X(run) X(serialize_size) X(serialize) X(unserialize) X(get_system_info) X(set_controller_port_device) X(get_memory_data) X(get_memory_size)
#define DECL(f) decltype(&retro_##f) f;
LIST(DECL)
#include <stdarg.h>
void log_stub(retro_log_level,const char* msg,...){
#ifdef HOST
va_list a;va_start(a,msg);vfprintf(stderr,msg,a);va_end(a);
#endif
}
// ---- VFS (API v3) sobre POSIX: núcleos novos (Citra) pedem antes do load.
struct VfsFile{FILE* f;std::string path;};
struct VfsDir{DIR* d;std::string base,name;bool isDir=false,hidden=false;};
retro_vfs_interface vfsIface{};
bool vfsReady=false;
void buildVfs(){
    if(vfsReady)return;vfsReady=true;
    vfsIface.get_path=[](retro_vfs_file_handle* s)->const char*{return s?((VfsFile*)s)->path.c_str():nullptr;};
    vfsIface.open=[](const char* p,unsigned mode,unsigned)->retro_vfs_file_handle*{
        if(!p)return nullptr;
        struct stat st{};if(stat(p,&st)==0&&S_ISDIR(st.st_mode))return nullptr;
        bool read=mode&RETRO_VFS_FILE_ACCESS_READ,write=mode&RETRO_VFS_FILE_ACCESS_WRITE;
        bool update=mode&RETRO_VFS_FILE_ACCESS_UPDATE_EXISTING;
        const char* m=update?(read||write?"r+b":"rb"):read&&write?"w+b":write?"wb":"rb";
        FILE* f=fopen(p,m);
        if(!f&&update&&write)f=fopen(p,"w+b");
        return f?(retro_vfs_file_handle*)new VfsFile{f,p}:nullptr;
    };
    vfsIface.close=[](retro_vfs_file_handle* s){if(!s)return -1;auto* v=(VfsFile*)s;int r=fclose(v->f);delete v;return r?-1:0;};
    vfsIface.size=[](retro_vfs_file_handle* s)->int64_t{
        if(!s)return -1;struct stat st{};
        return fstat(fileno(((VfsFile*)s)->f),&st)==0?st.st_size:-1;
    };
    vfsIface.tell=[](retro_vfs_file_handle* s)->int64_t{return s?ftello(((VfsFile*)s)->f):-1;};
    vfsIface.seek=[](retro_vfs_file_handle* s,int64_t off,int pos)->int64_t{
        if(!s)return -1;
        int whence=pos==RETRO_VFS_SEEK_POSITION_CURRENT?SEEK_CUR:pos==RETRO_VFS_SEEK_POSITION_END?SEEK_END:SEEK_SET;
        return fseeko(((VfsFile*)s)->f,off,whence)==0?ftello(((VfsFile*)s)->f):-1;
    };
    vfsIface.read=[](retro_vfs_file_handle* s,void* buf,uint64_t len)->int64_t{
        if(!s||!buf)return -1;size_t r=fread(buf,1,len,((VfsFile*)s)->f);
        return r||feof(((VfsFile*)s)->f)?int64_t(r):-1;
    };
    vfsIface.write=[](retro_vfs_file_handle* s,const void* buf,uint64_t len)->int64_t{
        if(!s||!buf)return -1;size_t r=fwrite(buf,1,len,((VfsFile*)s)->f);
        return r||!len?int64_t(r):-1;
    };
    vfsIface.flush=[](retro_vfs_file_handle* s){return s&&fflush(((VfsFile*)s)->f)==0?0:-1;};
    vfsIface.remove=[](const char* p){return p&&::remove(p)==0?0:-1;};
    vfsIface.rename=[](const char* a,const char* b){return a&&b&&::rename(a,b)==0?0:-1;};
    vfsIface.truncate=[](retro_vfs_file_handle* s,int64_t len)->int64_t{
        if(!s||len<0)return -1;FILE* f=((VfsFile*)s)->f;
        return fflush(f)==0&&ftruncate(fileno(f),len)==0?0:-1;
    };
    vfsIface.stat=[](const char* p,int32_t* size)->int{
        struct stat st{};if(!p||stat(p,&st)!=0){if(size)*size=0;return 0;}
        if(size)*size=st.st_size>INT32_MAX?INT32_MAX:int32_t(st.st_size);
        int flags=RETRO_VFS_STAT_IS_VALID;
        if(S_ISDIR(st.st_mode))flags|=RETRO_VFS_STAT_IS_DIRECTORY;
        if(S_ISCHR(st.st_mode))flags|=RETRO_VFS_STAT_IS_CHARACTER_SPECIAL;
        return flags;
    };
    vfsIface.mkdir=[](const char* dir)->int{
        if(!dir)return -1;
        if(::mkdir(dir,0755)==0)return 0;
        return errno==EEXIST?-2:-1;
    };
    vfsIface.opendir=[](const char* dir,bool hidden)->retro_vfs_dir_handle*{
        if(!dir)return nullptr;DIR* d=::opendir(dir);
        return d?(retro_vfs_dir_handle*)new VfsDir{d,dir,"",false,hidden}:nullptr;
    };
    vfsIface.readdir=[](retro_vfs_dir_handle* s)->bool{
        if(!s)return false;auto* v=(VfsDir*)s;
        while(dirent* e=::readdir(v->d)){
            if(!strcmp(e->d_name,".")||!strcmp(e->d_name,".."))continue;
            if(!v->hidden&&e->d_name[0]=='.')continue;
            v->name=e->d_name;
            struct stat st{};
            v->isDir=stat((v->base+"/"+v->name).c_str(),&st)==0&&S_ISDIR(st.st_mode);
            return true;
        }
        return false;
    };
    vfsIface.dirent_get_name=[](retro_vfs_dir_handle* s)->const char*{return s?((VfsDir*)s)->name.c_str():nullptr;};
    vfsIface.dirent_is_dir=[](retro_vfs_dir_handle* s)->bool{return s&&((VfsDir*)s)->isDir;};
    vfsIface.closedir=[](retro_vfs_dir_handle* s){if(!s)return -1;auto* v=(VfsDir*)s;int r=::closedir(v->d);delete v;return r?-1:0;};
}
bool hwRequested(){
#ifdef HOST
    return hostHwRequested;
#else
    if(hwMode==2)return arena_vk::hw.context_reset!=nullptr;
    if(hwMode==1)return gpu::api.context_reset!=nullptr;
    return false;
#endif
}
bool env(unsigned cmd,void* value){
#if !defined(HOST) || defined(VK_TEST)
 if(arena_vk::enabled){
  if(cmd==RETRO_ENVIRONMENT_SET_HW_RENDER||cmd==RETRO_ENVIRONMENT_GET_PREFERRED_HW_RENDER||
     cmd==RETRO_ENVIRONMENT_GET_HW_RENDER_INTERFACE||cmd==RETRO_ENVIRONMENT_SET_HW_RENDER_CONTEXT_NEGOTIATION_INTERFACE||
     cmd==RETRO_ENVIRONMENT_GET_HW_RENDER_CONTEXT_NEGOTIATION_INTERFACE_SUPPORT)return arena_vk::env(cmd,value);
 }
#endif
    switch(cmd){
#ifndef HOST
        case RETRO_ENVIRONMENT_GET_PREFERRED_HW_RENDER:
            *(retro_hw_context_type*)value=RETRO_HW_CONTEXT_OPENGLES3;return true;
        case RETRO_ENVIRONMENT_SET_HW_RENDER:return gpu::request((retro_hw_render_callback*)value);
#else
        case RETRO_ENVIRONMENT_GET_PREFERRED_HW_RENDER:
            *(retro_hw_context_type*)value=RETRO_HW_CONTEXT_OPENGLES3;return true;
        case RETRO_ENVIRONMENT_SET_HW_RENDER:{
            hostHwCb=*(retro_hw_render_callback*)value;hostHwRequested=true;
            // Espelha gpu::request: contexto preparado => reset na hora.
            if(hostHwPrepared&&!hostHwStarted){hostHwStarted=true;hwStarted=true;hostHwCb.context_reset();}
            return true;
        }
#endif
        case RETRO_ENVIRONMENT_GET_CAN_DUPE:*(bool*)value=true;return true;
        case RETRO_ENVIRONMENT_SET_KEYBOARD_CALLBACK:
            keyboardCb=((retro_keyboard_callback*)value)->callback;return true;
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY:
        case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY:
        case RETRO_ENVIRONMENT_GET_CORE_ASSETS_DIRECTORY:
            *(const char**)value=root.c_str();return true;
        case RETRO_ENVIRONMENT_GET_LOG_INTERFACE:
            ((retro_log_callback*)value)->log=log_stub;return true;
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT:
            format=*(retro_pixel_format*)value;return format<=2;
        case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS:return true;
        case RETRO_ENVIRONMENT_GET_INPUT_DEVICE_CAPABILITIES:
            *(uint64_t*)value=(1<<RETRO_DEVICE_JOYPAD)|(1<<RETRO_DEVICE_ANALOG)|(1<<RETRO_DEVICE_POINTER)|(1<<RETRO_DEVICE_KEYBOARD)|(1<<RETRO_DEVICE_MOUSE);return true;
        case RETRO_ENVIRONMENT_GET_INPUT_MAX_USERS:*(unsigned*)value=1;return true;
        case RETRO_ENVIRONMENT_GET_USERNAME:*(const char**)value="Arena";return true;
        case RETRO_ENVIRONMENT_GET_LANGUAGE:*(unsigned*)value=RETRO_LANGUAGE_PORTUGUESE_BRAZIL;return true;
        case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE:*(bool*)value=false;return true;
        case RETRO_ENVIRONMENT_GET_CORE_OPTIONS_VERSION:*(unsigned*)value=2;return true;
        case RETRO_ENVIRONMENT_SET_VARIABLES:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_INTL:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2_INTL:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_DISPLAY:
        case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_UPDATE_DISPLAY_CALLBACK:
        case RETRO_ENVIRONMENT_SET_CONTROLLER_INFO:
        case RETRO_ENVIRONMENT_SET_INPUT_DESCRIPTORS:
        case RETRO_ENVIRONMENT_SET_SUBSYSTEM_INFO:
        case RETRO_ENVIRONMENT_SET_SERIALIZATION_QUIRKS:
        case RETRO_ENVIRONMENT_SET_PERFORMANCE_LEVEL:
        case RETRO_ENVIRONMENT_SET_SUPPORT_ACHIEVEMENTS:
            return true;
        case RETRO_ENVIRONMENT_SET_VARIABLE:{
            auto v=(retro_variable*)value;
            if(!v||!v->key)return false;
            if(v->value)overrides[v->key]=v->value;else overrides.erase(v->key);
            return true;
        }
        case RETRO_ENVIRONMENT_GET_VFS_INTERFACE:{
            auto info=(retro_vfs_interface_info*)value;
            if(!info||info->required_interface_version>3)return false;
            buildVfs();info->iface=&vfsIface;
            info->required_interface_version=3;return true;
        }
        case RETRO_ENVIRONMENT_GET_MESSAGE_INTERFACE_VERSION:*(unsigned*)value=1;return true;
        case RETRO_ENVIRONMENT_SET_MESSAGE:{
            auto m=(retro_message*)value;
            if(m&&m->msg)log_stub(RETRO_LOG_INFO,"%s\n",m->msg);
            return true;
        }
        case RETRO_ENVIRONMENT_SET_MESSAGE_EXT:{
            auto m=(retro_message_ext*)value;
            if(m&&m->msg)log_stub(RETRO_LOG_INFO,"%s\n",m->msg);
            return true;
        }
        case RETRO_ENVIRONMENT_GET_AUDIO_VIDEO_ENABLE:*(int*)value=1|2;return true;
        case RETRO_ENVIRONMENT_GET_FASTFORWARDING:*(bool*)value=false;return true;
        case RETRO_ENVIRONMENT_GET_TARGET_REFRESH_RATE:*(float*)value=60.0f;return true;
        case RETRO_ENVIRONMENT_GET_THROTTLE_STATE:{
            auto t=(retro_throttle_state*)value;
            if(!t)return false;t->mode=RETRO_THROTTLE_NONE;t->rate=60.0f;return true;
        }
        case RETRO_ENVIRONMENT_GET_SAVESTATE_CONTEXT:
            *(retro_savestate_context*)value=RETRO_SAVESTATE_CONTEXT_NORMAL;return true;
        case RETRO_ENVIRONMENT_SET_GEOMETRY:{
            auto g=(retro_game_geometry*)value;
            if(!g)return false;
            geoMaxW=std::max(geoMaxW,g->max_width);geoMaxH=std::max(geoMaxH,g->max_height);
            ensurePixels(std::min(geoMaxW,MAX_W),std::min(geoMaxH,MAX_H));
#ifndef HOST
            if(hwMode==1&&gpu::active)gpu::resize(std::min(geoMaxW,MAX_W),std::min(geoMaxH,MAX_H));
#endif
            return true;
        }
        case RETRO_ENVIRONMENT_SET_SYSTEM_AV_INFO:{
            auto av=(retro_system_av_info*)value;
            if(!av)return false;
            geoMaxW=std::max(geoMaxW,av->geometry.max_width);
            geoMaxH=std::max(geoMaxH,av->geometry.max_height);
            ensurePixels(std::min(geoMaxW,MAX_W),std::min(geoMaxH,MAX_H));
#ifndef HOST
            if(hwMode==1&&gpu::active)gpu::resize(std::min(geoMaxW,MAX_W),std::min(geoMaxH,MAX_H));
#endif
            return true;
        }
        case RETRO_ENVIRONMENT_GET_VARIABLE:{
            auto v=(retro_variable*)value;
            if(!v||!v->key)return false;
            auto uit=userOptions.find(v->key);
            auto it=overrides.find(v->key);
            v->value=uit!=userOptions.end()?uit->second.c_str():it!=overrides.end()?it->second.c_str():preset(v->key);
            if(!strcmp(v->key,"armsx2_renderer"))v->value=profile&4096?"Vulkan":"OpenGL";
            if(!strcmp(v->key,"armsx2_upscale"))v->value=(const char*[]){"1x","2x","3x","4x"}[(profile>>13)&3];
            if(!strcmp(v->key,"ppsspp_backend"))v->value=profile&1048576?"none":profile&4096?"vulkan":"opengl";
            if(!strcmp(v->key,"ppsspp_software_rendering"))v->value=profile&1048576?"enabled":"disabled";
            if(!strcmp(v->key,"ppsspp_internal_resolution"))v->value=(const char*[]){"480x272","960x544","1440x816"}[std::min(2,(profile>>15)&3)];
            if(!strcmp(v->key,"citra_graphics_api"))v->value=profile&4096?"Vulkan":"OpenGL";
            if(!strcmp(v->key,"citra_resolution_factor"))v->value=(const char*[]){"1x (Native 400x240)","2x (800x480)","3x (1200x720)"}[std::min(2,(profile>>15)&3)];
            // SNES no padrão SuperRetro16: escolhas do jogador valem de
            // verdade. violate_accuracy ligado é o que permite ao núcleo
            // aceitar HLE/overclock (sem ele, lia sempre o padrão LLE).
            if(!strcmp(v->key,"bsnes_violate_accuracy"))v->value="enabled";
            if(!strcmp(v->key,"bsnes_chip_hle"))v->value=profile&131072?"LLE":"HLE";
            if(!strcmp(v->key,"bsnes_superfx_overclock"))v->value=(const char*[]){"100%","150%","200%","300%"}[(profile>>23)&3];
            if(!strcmp(v->key,"bsnes_region"))v->value=(const char*[]){"auto","ntsc","pal","auto"}[(profile>>25)&3];
            if(!strcmp(v->key,"bsnes_gamma_ramp"))v->value=profile&(1<<27)?"enabled":"disabled";
            if(!strcmp(v->key,"bsnes_crop_overscan"))v->value=profile&(1<<28)?"enabled":"disabled";
            if(!strcmp(v->key,"reicast_hle_bios"))v->value=access((root+"/dc_boot.bin").c_str(),F_OK)==0?"disabled":"enabled";
            if(!strcmp(v->key,"dolphin_cpu_core"))v->value=profile&256?"5":"4";
            if(!strcmp(v->key,"dolphin_call_back_audio_method"))v->value=profile&512?"0":"1";
            if(!strcmp(v->key,"dolphin_wiimote_default_device")&&(profile&192))v->value=profile&128?"nunchuk":"classic";
            // Fastmem desligado: no Android ele derruba o processo em
            // vários aparelhos (app fecha ao abrir GC/Wii).
            if(!strcmp(v->key,"dolphin_fastmem"))v->value="disabled";
            if(!strcmp(v->key,"dolphin_fastmem_arena"))v->value="disabled";
            if(!strcmp(v->key,"dolphin_cpu_clock_rate"))v->value="1.00";
            if(!strcmp(v->key,"dolphin_emulation_speed"))v->value="0.0";
            if(!strcmp(v->key,"dolphin_efb_to_texture"))v->value="enabled";
            if(!strcmp(v->key,"dolphin_defer_efb_copies"))v->value="enabled";
            if(!strcmp(v->key,"dolphin_efb_access_enable"))v->value=profile&32?"enabled":"disabled";
            if(!strcmp(v->key,"dolphin_renderer"))v->value="Hardware";
            if(!strcmp(v->key,"dolphin_efb_scale"))v->value=(const char*[]){"1","2","3"}[std::min(2,(profile>>15)&3)];
            if(!strcmp(v->key,"dolphin_main_cpu_thread"))v->value=profile&1?"enabled":"disabled";
            if(!strcmp(v->key,"dolphin_shader_compilation_mode"))v->value=profile&2097152?"0":profile&1024?"1":profile&2?"3":"2";
            if(!strcmp(v->key,"dolphin_skip_dupe_frames"))v->value=profile&4?"enabled":"disabled";
            if(!strcmp(v->key,"dolphin_dsp_hle"))v->value=profile&8?"disabled":"enabled";
            if(!strcmp(v->key,"dolphin_fast_depth_calculation"))v->value=profile&16?"enabled":"disabled";
            return v->value!=nullptr;
        }
        default:return false;
    }
}
void video(const void* data,unsigned width,unsigned height,size_t pitch){
#if !defined(HOST) || defined(VK_TEST)
    if(arena_vk::enabled){
        if(data==RETRO_HW_FRAME_BUFFER_VALID){
            if(!arena_vk::present(width,height))arena_vk::error=true;
            w=width;h=height;
        }
        return;
    }
#endif
#ifndef HOST
    if(data==RETRO_HW_FRAME_BUFFER_VALID&&gpu::active){
        if(!ensurePixels(width,height)){failed=true;return;}
        w=width;h=height;
        if(width>gpu::fbW||height>gpu::fbH){
            // Geometria avisou menos que o quadro real: amplia o FBO e
            // perde só este quadro; o próximo já cabe inteiro.
            gpu::resize(width,height);sent=false;failed=false;return;
        }
        if(gpu::output){sent=gpu::present(w,h);failed=!sent;return;}
        gpu::read(pixels.data(),width,height);return;
    }
#endif
    if(data==RETRO_HW_FRAME_BUFFER_VALID||!data)return;
    if(pitch<width*(format==1?4:2)||!ensurePixels(width,height))return;
    w=width;h=height;
    for(unsigned y=0;y<h;y++){
        auto row=(const unsigned char*)data+y*pitch;
        for(unsigned x=0;x<w;x++){
            unsigned rgb;
            if(format==1)rgb=((const uint32_t*)row)[x];
            else{
                unsigned v=((const uint16_t*)row)[x];
                rgb=(((v>>(format==2?11:10))&31)<<19)|(((v>>5)&(format==2?63:31))<<(format==2?10:11))|((v&31)<<3);
            }
            pixels[w*y+x]=0xff000000u|rgb;
        }
    }
}
void sample(int16_t a,int16_t b){
    if(n+2>MAX_SND)return;
    if(sound.size()<n+2)sound.resize(std::min<unsigned>(MAX_SND,std::max(16384u,(n+2)*2)));
    sound[n++]=a;sound[n++]=b;
}
size_t batch(const int16_t* src,size_t count){
    size_t room=n<MAX_SND?MAX_SND-n:0;
    size_t length=std::min(room,count*2);
    if(sound.size()<n+length)sound.resize(std::min<size_t>(MAX_SND,std::max<size_t>(16384,(n+length)*2)));
    if(length)memcpy(sound.data()+n,src,2*length);
    n+=length;return count;
}
static int stick,stickR,penX,penY;static bool penDown;
static bool keyHeld[512]={};
int16_t input(unsigned port,unsigned device,unsigned index,unsigned id){
    if(device==RETRO_DEVICE_KEYBOARD)return id<512&&keyHeld[id]?1:0;
    if(device==RETRO_DEVICE_MOUSE){
        if(id==RETRO_DEVICE_ID_MOUSE_LEFT)return penDown?1:0;
        if(id==RETRO_DEVICE_ID_MOUSE_X||id==RETRO_DEVICE_ID_MOUSE_Y){
            static int lastX=0,lastY=0;
            int cur=id==RETRO_DEVICE_ID_MOUSE_X?penX:penY;
            int& last=id==RETRO_DEVICE_ID_MOUSE_X?lastX:lastY;
            int delta=penDown?(cur-last)/256:0;last=cur;return int16_t(delta);
        }
        return 0;
    }
    if(!port&&!index&&device==RETRO_DEVICE_POINTER){
        if(id==RETRO_DEVICE_ID_POINTER_PRESSED||id==RETRO_DEVICE_ID_POINTER_COUNT)return penDown;
        return id==RETRO_DEVICE_ID_POINTER_X?penX:id==RETRO_DEVICE_ID_POINTER_Y?penY:0;
    }
    if(!port&&device==RETRO_DEVICE_ANALOG){
        if(index==RETRO_DEVICE_INDEX_ANALOG_BUTTON){
            // Gatilhos analógicos (Dreamcast): nível 0..15 nos bits
            // 24..27 (L) e 28..31 (R) da máscara; botão digital vira cheio.
            if(id==RETRO_DEVICE_ID_JOYPAD_L2){
                unsigned level=(keys>>24)&15;
                return level?int16_t(level*32767/15):(keys&4096)?32767:0;
            }
            if(id==RETRO_DEVICE_ID_JOYPAD_R2){
                unsigned level=(keys>>28)&15;
                return level?int16_t(level*32767/15):(keys&8192)?32767:0;
            }
            return 0;
        }
        if(index<2&&id<2){
            if(index==1&&stickR)return (int16_t)(stickR>>(16*id));
            if(!index&&stick)return (int16_t)(stick>>(16*id));
            int shift=16+4*index+2*id;
            return 32767*(((keys>>(shift+1))&1)-int((keys>>shift)&1));
        }
        return 0;
    }
    if(port||device!=RETRO_DEVICE_JOYPAD||(id>=16&&id!=RETRO_DEVICE_ID_JOYPAD_MASK))return 0;
    return id==RETRO_DEVICE_ID_JOYPAD_MASK?(keys&65535):id<16?((keys>>id)&1):0;
}
int divisor=1,accum=0,left=0,right=0;
void render(){
    n=0;run();
    if(divisor==1)return;
    unsigned out=0;
    for(unsigned i=0;i+1<n;i+=2){
        left+=sound[i];right+=sound[i+1];
        if(++accum==divisor){
            sound[out++]=left/divisor;sound[out++]=right/divisor;
            accum=left=right=0;
        }
    }
    n=out;
}
static void* mapped=MAP_FAILED;
static size_t mappedSize;

// Save dentro do jogo (SRAM/bateria/memory card libretro): o frontend
// guarda RETRO_MEMORY_SAVE_RAM em arquivo persistente por jogo. Sem isto
// SNES/Mega/SMS/NES e o memory card do PS1 perdiam o save do próprio jogo.
std::string sramFile(){
    std::string base=path;size_t slash=base.rfind('/');
    if(slash!=std::string::npos)base=base.substr(slash+1);
    size_t dot=base.rfind('.');if(dot!=std::string::npos)base=base.substr(0,dot);
    return root+"/"+base+".arena-srm";
}
void loadSram(){
    if(!running||!get_memory_data||!get_memory_size)return;
    size_t len=get_memory_size(RETRO_MEMORY_SAVE_RAM);
    void* data=len?get_memory_data(RETRO_MEMORY_SAVE_RAM):nullptr;
    if(!data||!len||len>67108864)return;
    FILE* f=fopen(sramFile().c_str(),"rb");if(!f)return;
    size_t got=fread(data,1,len,f);(void)got;fclose(f);
}
void flushSram(){
    if(!running||!get_memory_data||!get_memory_size)return;
    size_t len=get_memory_size(RETRO_MEMORY_SAVE_RAM);
    void* data=len?get_memory_data(RETRO_MEMORY_SAVE_RAM):nullptr;
    if(!data||!len||len>67108864)return;
    std::string file=sramFile(),tmp=file+".tmp";
    FILE* f=fopen(tmp.c_str(),"wb");if(!f)return;
    bool ok=fwrite(data,1,len,f)==len;if(fclose(f))ok=false;
    if(ok)std::rename(tmp.c_str(),file.c_str());else std::remove(tmp.c_str());
}
// Rewind (voltar no tempo) e cheats: estado em memória, sem tocar no
// save do jogo. Cheats são opcionais no núcleo (dlsym, sem exigir).
std::deque<std::vector<unsigned char>> rewindBuf;
void (*cheat_reset_fn)()=nullptr;
void (*cheat_set_fn)(unsigned,bool,const char*)=nullptr;
void shutdownCore(){
    rewindBuf.clear();cheat_reset_fn=nullptr;cheat_set_fn=nullptr;
    penDown=false;keyboardCb=nullptr;memset(keyHeld,0,sizeof keyHeld);
    // unload/deinit ANTES de destruir o contexto: o núcleo ainda usa GL/
    // Vulkan ao descarregar (flush de VMU/SRAM inclusive).
    if(running){flushSram();unload_game();running=false;}
    if(initialized){deinit();initialized=false;}
#ifdef HOST
    if(hostHwStarted&&hostHwCb.context_destroy)hostHwCb.context_destroy();
#endif
#if !defined(HOST) || defined(VK_TEST)
 if(arena_vk::enabled)arena_vk::stop();
#endif
#ifndef HOST
    gpu::stop();
#endif
#if !defined(HOST) || defined(VK_TEST)
 if(arena_vk::enabled)arena_vk::release();
#endif
    if(handle){dlclose(handle);handle=nullptr;}
    if(mapped!=MAP_FAILED){munmap(mapped,mappedSize);mapped=MAP_FAILED;mappedSize=0;}
    if(!path.empty())std::remove(path.c_str());
    path.clear();bytes.clear();overrides.clear();
    hwMode=0;hwStarted=false;hwWindow=nullptr;geoMaxW=geoMaxH=0;
#ifdef HOST
    hostHwRequested=hostHwStarted=hostHwPrepared=false;hostHwCb={};
#endif
}
// Keep large PPSSPP snapshots out of the Java heap. Only replace after sync.
bool diskState(const std::string& base,bool write){
    if(!running)return false;
    size_t size=serialize_size();
    if(!size||size>160u*1024*1024)return false;
    std::string tmp=base+".stage";
    int fd=open((write?tmp:base).c_str(),(write?O_RDWR|O_CREAT|O_TRUNC:O_RDONLY)|O_CLOEXEC|O_NOFOLLOW,0600);
    if(fd<0)return false;
    struct stat st{};
    bool ok=write?posix_fallocate(fd,0,size)==0:(fstat(fd,&st)==0&&st.st_size==(off_t)size);
    if(ok){
        void* data=mmap(nullptr,size,PROT_READ|PROT_WRITE,write?MAP_SHARED:MAP_PRIVATE,fd,0);
        ok=data!=MAP_FAILED;
        if(ok){
            ok=write?(serialize(data,size)&&msync(data,size,MS_SYNC)==0):unserialize(data,size);
            munmap(data,size);
        }
    }
    if(write&&ok)ok=fsync(fd)==0;
    ::close(fd);
    if(write){
        if(ok)ok=rename(tmp.c_str(),base.c_str())==0;
        if(!ok)unlink(tmp.c_str());
    }
    return ok;
}
// Contexto HW antes do load_game para quem já pediu no set_environment/
// init; quem pede durante o load_game recebe context_reset dentro do
// próprio SET_HW_RENDER (GLES, contexto já preparado e corrente) ou logo
// após o load (Vulkan). Dolphin/ARMSX2/PPSSPP seguem no padrão que pedirem.
bool startHwBeforeLoad(){
    if(!hwMode||hwStarted)return true;
#ifdef HOST
    hostHwPrepared=true;
    if(hostHwRequested&&!hostHwStarted){hostHwStarted=true;hwStarted=true;hostHwCb.context_reset();}
    return true;
#else
    if(hwMode==1){
        if(!gpu::prepare(hwPs2))return false;
        if(geoMaxW||geoMaxH)gpu::resize(std::min(std::max(geoMaxW,1u),MAX_W),std::min(std::max(geoMaxH,1u),MAX_H));
        if(gpu::api.context_reset){
            if(!gpu::resetIfPending())return false;
            hwStarted=true;
        }
        return true;
    }
    if(hwMode==2&&arena_vk::hw.context_reset){
        if(!hwWindow||!arena_vk::start(hwWindow,hwWide))return false;
        hwStarted=true;
    }
    return true;
#endif
}
bool startHwAfterLoad(){
    if(!hwMode||hwStarted)return true;
#ifdef HOST
    if(hostHwRequested&&!hostHwStarted){hostHwStarted=true;hwStarted=true;hostHwCb.context_reset();}
    return hwMode!=2||hostHwStarted;
#else
    if(hwMode==1){
        if(!gpu::api.context_reset)return true; // núcleo optou por software
        if(!gpu::prepare(hwPs2)||!gpu::resetIfPending())return false;
        hwStarted=true;return true;
    }
    if(hwMode==2){
        if(!arena_vk::hw.context_reset||!hwWindow)return false;
        if(!arena_vk::start(hwWindow,hwWide))return false;
        hwStarted=true;return true;
    }
    return true;
#endif
}
bool boot(const char* lib,const char* ext,const char* file=nullptr){
    if(!strcmp(ext,"md"))mdRegion=territory(bytes);
    handle=dlopen(lib,RTLD_NOW|RTLD_LOCAL);
    if(!handle){fprintf(stderr,"%s\n",dlerror());return false;}
#define RESOLVE(f) f=(decltype(f))dlsym(handle,"retro_" #f);if(!f)return false;
    LIST(RESOLVE)
    rewindBuf.clear();
    cheat_reset_fn=(decltype(cheat_reset_fn))dlsym(handle,"retro_cheat_reset");
    cheat_set_fn=(decltype(cheat_set_fn))dlsym(handle,"retro_cheat_set");
    n=w=h=keys=format=0;overrides.clear();geoMaxW=geoMaxH=0;
    initialized=running=hwStarted=false;
    path=file?file:root+"/markys-session."+ext;
    retro_system_info meta{};get_system_info(&meta);
    if(!meta.need_fullpath&&file){
        int fd=open(file,O_RDONLY|O_CLOEXEC|O_NOFOLLOW);
        if(fd<0)return false;
        struct stat st{};
        if(fstat(fd,&st)==0&&st.st_size>0&&st.st_size<=536870912){
            mappedSize=st.st_size;
            mapped=mmap(nullptr,mappedSize,PROT_READ|PROT_WRITE,MAP_PRIVATE,fd,0);
        }
        ::close(fd);
        if(mapped==MAP_FAILED)return false;
    }
    if(meta.need_fullpath&&!file){
        FILE* file=fopen(path.c_str(),"wb");if(!file)return false;
        size_t count=fwrite(bytes.data(),1,bytes.size(),file);
        if(fclose(file)||count!=bytes.size())return false;
    }
    set_environment(env);set_input_poll([](){});set_input_state(input);
    set_audio_sample(sample);set_audio_sample_batch(batch);set_video_refresh(video);
    init();initialized=true;
    if(!startHwBeforeLoad())return false;
    retro_game_info rom{path.c_str(),meta.need_fullpath?nullptr:file?mapped:bytes.data(),meta.need_fullpath?0:file?mappedSize:bytes.size(),nullptr};
    if(!load_game(&rom))return false;
    running=true;loadSram();
    if(!startHwAfterLoad())return false;
    retro_system_av_info av{};get_system_av_info(&av);
    if(av.geometry.max_width||av.geometry.max_height){
        geoMaxW=std::max(geoMaxW,av.geometry.max_width);
        geoMaxH=std::max(geoMaxH,av.geometry.max_height);
        ensurePixels(std::min(geoMaxW,MAX_W),std::min(geoMaxH,MAX_H));
#ifndef HOST
        if(hwMode==1&&gpu::active)gpu::resize(std::min(geoMaxW,MAX_W),std::min(geoMaxH,MAX_H));
#endif
    }
    accum=left=right=0;divisor=1; // sem divisor: o Mega Drive entregava 1/5 das amostras achatadas (som abafado); a saída reamostra pra 48 kHz
    // SNES com mouse (padrão SuperRetro16): porta 1 vira mouse, o toque
    // na tela move o cursor e o toque pressiona o botão.
    if(!strcmp(ext,"sfc")&&(profile&(1<<29)))set_controller_port_device(0,RETRO_DEVICE_MOUSE);
    else set_controller_port_device(0,RETRO_DEVICE_JOYPAD | ((profile&128?3:profile&64?4:0)<<8));
    return true;
}
}
#ifndef HOST
#include <jni.h>
#define API(type,name) extern "C" JNIEXPORT type JNICALL Java_com_markys_arena_Multi_##name
API(void,configure)(JNIEnv*,jclass,jint flags){profile=flags;}
API(void,options)(JNIEnv* e,jclass,jstring text){
    userOptions.clear();if(!text)return;
    auto raw=e->GetStringUTFChars(text,nullptr);if(!raw)return;
    std::string all=raw;e->ReleaseStringUTFChars(text,raw);
    size_t at=0;while(at<all.size()){size_t end=all.find(';',at);std::string part=all.substr(at,end==std::string::npos?std::string::npos:end-at);
        at=end==std::string::npos?all.size():end+1;size_t eq=part.find('=');
        if(eq!=std::string::npos&&eq>0)userOptions[part.substr(0,eq)]=part.substr(eq+1);}
}
API(jboolean,attach)(JNIEnv* e,jclass,jobject view){if(!arena_vk::enabled)return gpu::attach(e,view);auto window=ANativeWindow_fromSurface(e,view);if(!window)return false;bool ok=arena_vk::rebind(window);ANativeWindow_release(window);return ok;}
API(jboolean,snapshot)(JNIEnv* e,jclass,jintArray rgb){
 if(!gpu::active||!w||!h||w*h>unsigned(e->GetArrayLength(rgb))||!ensurePixels(w,h))return false;
 gpu::read(pixels.data(),w,h);e->SetIntArrayRegion(rgb,0,w*h,pixels.data());return true;
}
API(jboolean,state)(JNIEnv* e,jclass,jstring name,jboolean write){
    auto raw=e->GetStringUTFChars(name,nullptr);if(!raw)return false;
    if(write)flushSram();bool ok=diskState(raw,write);e->ReleaseStringUTFChars(name,raw);return ok;
}
API(jint,disc)(JNIEnv* e,jclass,jint id,jstring filename,jstring dir,jboolean europe,jobject view){
    europeanMvs=id==11&&europe;
    neoCd=false;neoAes=false;
    const char* library=id==12?"libmarkys_flycast.so":id==13?"libmarkys_3ds.so":
        id==14?"libmarkys_melonds.so":id==15?"libmarkys_arcade.so":(id==3||id==4)?"libmarkys_dolphin.so":id==7?"libmarkys_ps2.so":id==6?"libmarkys_psp.so":id==5?"libmarkys_psx.so":id==2?"libmarkys_n64.so":id==11?"libmarkys_neo.so":id==10?"libmarkys_a26.so":id==8?"libmarkys_md.so":nullptr;
    if(!library)return 0;
    auto base=e->GetStringUTFChars(dir,nullptr);if(!base)return 0;
    root=base;e->ReleaseStringUTFChars(dir,base);
    auto file=e->GetStringUTFChars(filename,nullptr);if(!file)return 0;
    if(id==10){
        // Atari único: detecta a máquina pelo arquivo (extensão +
        // cabeçalho, mesma regra do Atari.java) e troca o motor.
        std::string path=file;size_t dot=path.rfind('.');
        std::string ext=dot==std::string::npos?"":path.substr(dot+1);
        for(char& c:ext)c=std::tolower((unsigned char)c);
        unsigned char head[8192]={};size_t got=0;
        if(FILE* f=fopen(file,"rb")){got=fread(head,1,sizeof head,f);fclose(f);}
        std::string magic((const char*)head,std::min<size_t>(got,16));
        int machine=0;
        if(magic.rfind("\x01" "ATARI7800",0)==0)machine=2;
        else if(magic.rfind("LYNX",0)==0)machine=4;
        else if(magic.rfind("CART",0)==0)machine=3;
        else if(got>=2&&head[0]==0x96&&head[1]==0x02)machine=3;
        else if(ext=="a52")machine=1;
        else if(ext=="a78"||ext=="cdf")machine=2;
        else if(ext=="lnx"||ext=="lyx")machine=4;
        else if(ext=="jag"||ext=="j64"||ext=="abs"||ext=="cof"||ext=="prg"||ext=="cue"||ext=="cdi"||ext=="chd")machine=5;
        else if(ext=="st"||ext=="msa"||ext=="dim"||ext=="stx"||ext=="ipf")machine=6;
        else if(ext=="atr"||ext=="xfd"||ext=="dcm"||ext=="cas"||ext=="atx"||ext=="car"||ext=="xex"||ext=="com")machine=3;
        else if(ext=="zip"){
            std::string text((const char*)head,got);
            for(char& c:text)c=std::tolower((unsigned char)c);
            machine=text.find(".a78")!=std::string::npos?2:text.find(".lnx")!=std::string::npos?4:
                text.find(".a52")!=std::string::npos?1:(text.find(".st")!=std::string::npos||text.find(".msa")!=std::string::npos)?6:
                (text.find(".jag")!=std::string::npos||text.find(".j64")!=std::string::npos)?5:3;
        }
        atariMachine=machine;
        library=machine==1||machine==3?"libmarkys_a800.so":machine==2?"libmarkys_a7800.so":
            machine==4?"libmarkys_lynx.so":machine==5?"libmarkys_jaguar.so":machine==6?"libmarkys_ast.so":"libmarkys_a26.so";
    }
    if(id==8)mdCd=true;
    if(id==11){
        std::string path=file;size_t dot=path.rfind('.');
        std::string ext=dot==std::string::npos?"":path.substr(dot+1);
        for(char& c:ext)c=std::tolower((unsigned char)c);
        neoCd=ext=="cue"||ext=="chd";
        neoCdZ=access((root+"/neocdz.zip").c_str(),F_OK)==0;
        // AES só quando não há BIOS MVS vinculada; com as duas, MVS manda
        // (compatibilidade maior, como recomenda o próprio núcleo).
        neoAes=!neoCd&&access((root+"/neogeo.zip").c_str(),F_OK)!=0&&access((root+"/aes.zip").c_str(),F_OK)==0;
    }
    arena_vk::enabled=(profile&4096)&&(id==3||id==4||id==6||id==7||id==13);
    hwMode=arena_vk::enabled?2:(id==2||id==3||id==4||id==6||id==7||id==12||id==13||id==14)?1:0;
    hwPs2=id==7;hwWide=id==6;
    ANativeWindow* window=nullptr;
    if(arena_vk::enabled&&view)window=ANativeWindow_fromSurface(e,view);
    hwWindow=window;
    bool ok=boot(library,"disc",file);
    e->ReleaseStringUTFChars(filename,file);
    if(window)ANativeWindow_release(window);
    hwWindow=nullptr;
    if(!ok){shutdownCore();return 0;}
    retro_system_av_info av{};get_system_av_info(&av);
    int rate=std::lround(av.timing.sample_rate),fps=std::lround(av.timing.fps*100);
    if(rate<8000||rate>130000||fps<3000||fps>8000){shutdownCore();return 0;}
    return (rate<<14)|fps;
}
API(jint,open)(JNIEnv* e,jclass,jint id,jbyteArray rom,jstring dir){
    const char* lib;const char* ext;
    switch(id){
        // Três motores SNES embutidos (tamanho não importa, desempenho
        // sim): desempenho é o padrão, equilibrado e precisão máxima
        // são escolha do jogador em Configurações do console.
        case 0:lib=((profile>>21)&3)==2?"libmarkys_sfc_accuracy.so":((profile>>21)&3)==1?"libmarkys_sfc_balanced.so":"libmarkys_sfc.so";ext="sfc";break;
        case 8:lib="libmarkys_md.so";ext="md";break;
        case 9:lib="libmarkys_sms.so";ext="sms";break;
        case 10:lib="libmarkys_a26.so";ext="a26";break;
        case 16:lib="libmarkys_gba.so";ext="gba";gbModel=3;break;
        case 17:lib="libmarkys_gba.so";ext="gb";gbModel=1;break;
        case 18:lib="libmarkys_gba.so";ext="gbc";gbModel=2;break;
        default:return 0;
    }
    auto folder=e->GetStringUTFChars(dir,nullptr);if(!folder)return 0;
    root=folder;e->ReleaseStringUTFChars(dir,folder);
    mdCd=false;smsModel=(profile>>18)&3;
    bytes.resize(e->GetArrayLength(rom));
    e->GetByteArrayRegion(rom,0,bytes.size(),(jbyte*)bytes.data());
    hwMode=0;
    if(!boot(lib,ext)){shutdownCore();return 0;}
    retro_system_av_info av{};get_system_av_info(&av);
    int rate=std::lround(av.timing.sample_rate/divisor),fps=std::lround(av.timing.fps*100);
    if(rate<8000||rate>130000||fps<3000||fps>8000){shutdownCore();return 0;}
    return (rate<<14)|fps;
}
API(jint,frame)(JNIEnv* e,jclass,jint buttons,jintArray rgb,jshortArray pcm,jintArray dims,jboolean filter,jint analog,jint analogR,jint tx,jint ty){stick=analog;stickR=analogR;penDown=tx>=-32767&&ty>=-32767;penX=tx;penY=ty;
    gpu::smooth=filter;sent=failed=false;
    if(!running)return 0;
    keys=buttons;render();
    unsigned pcmRoom=std::min<unsigned>(n,e->GetArrayLength(pcm));
    if(arena_vk::enabled){
        jint result[]={(int)w,(int)h,arena_vk::error.load()?-1:(arena_vk::delivered.exchange(false)?1:0)};
        e->SetIntArrayRegion(dims,0,3,result);
        if(pcmRoom)e->SetShortArrayRegion(pcm,0,pcmRoom,sound.data());return pcmRoom;
    }
    bool resize=w*h>unsigned(e->GetArrayLength(rgb));
    jint size[]={(int)w,(int)h,failed?-1:sent?1:resize?2:0};e->SetIntArrayRegion(dims,0,3,size);
    if(!gpu::output&&!resize&&w*h)e->SetIntArrayRegion(rgb,0,w*h,pixels.data());
    if(pcmRoom)e->SetShortArrayRegion(pcm,0,pcmRoom,sound.data());return pcmRoom;
}
API(jbyteArray,save)(JNIEnv* e,jclass){
    flushSram();size_t len=running?serialize_size():0;if(!len||len>16777216)return nullptr;
    std::vector<jbyte> b(len);if(!serialize(b.data(),len))return nullptr;
    auto out=e->NewByteArray(len);if(out)e->SetByteArrayRegion(out,0,len,b.data());return out;
}
API(jboolean,load)(JNIEnv* e,jclass,jbyteArray data){
    if(!running||serialize_size()!=size_t(e->GetArrayLength(data)))return false;
    auto p=e->GetByteArrayElements(data,nullptr);if(!p)return false;
    bool ok=unserialize(p,e->GetArrayLength(data));e->ReleaseByteArrayElements(data,p,JNI_ABORT);return ok;
}
API(jboolean,rewindCapture)(JNIEnv*,jclass){
    if(!running)return false;
    size_t len=serialize_size();if(!len||len>8388608)return false;
    std::vector<unsigned char> snap(len);
    if(!serialize(snap.data(),len))return false;
    rewindBuf.push_back(std::move(snap));
    while(rewindBuf.size()>48)rewindBuf.pop_front();
    return true;
}
API(jboolean,rewindStep)(JNIEnv*,jclass){
    if(!running||rewindBuf.empty())return false;
    auto snap=std::move(rewindBuf.back());rewindBuf.pop_back();
    return unserialize(snap.data(),snap.size());
}
API(jint,cheat)(JNIEnv* e,jclass,jstring codes){
    if(!running||!cheat_set_fn)return -1;
    auto raw=e->GetStringUTFChars(codes,nullptr);if(!raw)return -1;
    if(cheat_reset_fn)cheat_reset_fn();
    int applied=0;std::string text=raw;e->ReleaseStringUTFChars(codes,raw);
    size_t at=0;
    while(at<text.size()){
        size_t end=text.find_first_of("\n\r",at);
        std::string line=text.substr(at,end==std::string::npos?std::string::npos:end-at);
        at=end==std::string::npos?text.size():end+1;
        size_t first=line.find_first_not_of(" \t");
        if(first==std::string::npos||line[first]=='#')continue;
        line=line.substr(first,line.find_last_not_of(" \t")-first+1);
        if(line.size()>200)continue;
        cheat_set_fn(applied,true,line.c_str());applied++;
    }
    return applied;
}
API(void,close)(JNIEnv*,jclass){shutdownCore();}
API(void,key)(JNIEnv*,jclass,jint code,jboolean down){
    if(code>=0&&code<512)keyHeld[code]=down;
    if(keyboardCb)keyboardCb(down,(unsigned)code,0,0);
}
#endif

#ifndef HOST
#include <aaudio/AAudio.h>
#include <atomic>
#include <mutex>
// Saída de áudio da Arena (todos os motores): anel + reamostragem cúbica
// pra taxa nativa do aparelho (48 kHz) + controle dinâmico de ritmo.
// Antes: escrita bloqueante no fio do jogo, na taxa crua de cada núcleo
// (32/44,1/223 kHz...) com reserva igual pra todos — o relógio do jogo e
// o do aparelho divergiam e o som cortava/engasgava na maioria.
// Agora quem escreve nunca bloqueia; o callback consome do anel e ajusta
// a razão ±0,5% conforme o nível, sem mudar o tom de forma audível.
namespace {
AAudioStream* stream=nullptr;
std::mutex audioMutex;
std::vector<int16_t> ring; // quadros estéreo intercalados
size_t ringHead=0,ringSize=0; // em quadros
int srcRate=48000,outRate=48000,targetFrames=2880;
double readPos=0; // posição fracionária dentro do anel
std::atomic<int> audioVolume{100};
std::atomic<int> audioDrops{0};
bool audioPrimed=false;
int16_t ringAt(size_t frame,int ch){
    size_t cap=ring.size()/2;if(!cap)return 0;
    return ring[((ringHead+frame)%cap)*2+ch];
}
aaudio_data_callback_result_t audioCallback(AAudioStream*,void*,void* data,int32_t frames){
    int16_t* out=(int16_t*)data;
    std::lock_guard<std::mutex> lock(audioMutex);
    double ratio=double(srcRate)/outRate;
    // Controle dinâmico: anel cheio demais acelera 0,5%, vazio desacelera.
    double fill=targetFrames?double(ringSize)/targetFrames:1;
    if(fill>1.25)ratio*=1.005;else if(fill<0.75)ratio*=0.995;
    int vol=audioVolume.load();
    for(int i=0;i<frames;i++){
        if(!audioPrimed||ringSize<4){out[2*i]=out[2*i+1]=0;continue;}
        size_t base=size_t(readPos);double frac=readPos-base;
        for(int ch=0;ch<2;ch++){
            // Catmull-Rom: bem melhor que linear nas taxas dos núcleos.
            double p0=ringAt(base>0?base-1:0,ch),p1=ringAt(base,ch),
                   p2=ringAt(base+1<ringSize?base+1:ringSize-1,ch),
                   p3=ringAt(base+2<ringSize?base+2:ringSize-1,ch);
            double v=p1+0.5*frac*(p2-p0+frac*(2*p0-5*p1+4*p2-p3+frac*(3*(p1-p2)+p3-p0)));
            v=v*vol/100;out[2*i+ch]=int16_t(std::max(-32768.0,std::min(32767.0,v)));
        }
        readPos+=ratio;
        size_t done=size_t(readPos);
        if(done){done=std::min(done,ringSize>4?ringSize-4:0);
            size_t cap=ring.size()/2;ringHead=(ringHead+done)%cap;ringSize-=done;readPos-=done;}
        if(ringSize<4){audioPrimed=false;audioDrops++;}
    }
    return AAUDIO_CALLBACK_RESULT_CONTINUE;
}
}
API(void,endAudio)(JNIEnv*,jclass){
 if(stream){AAudioStream_requestStop(stream);AAudioStream_close(stream);stream=nullptr;}
 std::lock_guard<std::mutex> lock(audioMutex);ringSize=0;ringHead=0;readPos=0;audioPrimed=false;
}
API(jboolean,startAudio)(JNIEnv*,jclass,jint rate,jint ms){
 if(stream)return true;
 if(rate<8000||rate>260000)return false;
 AAudioStreamBuilder* b=nullptr;
 if(AAudio_createStreamBuilder(&b)!=AAUDIO_OK)return false;
 AAudioStreamBuilder_setChannelCount(b,2);
 AAudioStreamBuilder_setSampleRate(b,48000);
 AAudioStreamBuilder_setFormat(b,AAUDIO_FORMAT_PCM_I16);
 AAudioStreamBuilder_setSharingMode(b,AAUDIO_SHARING_MODE_SHARED);
 AAudioStreamBuilder_setPerformanceMode(b,AAUDIO_PERFORMANCE_MODE_LOW_LATENCY);
 AAudioStreamBuilder_setDataCallback(b,audioCallback,nullptr);
 auto result=AAudioStreamBuilder_openStream(b,&stream);
 AAudioStreamBuilder_delete(b);
 if(result!=AAUDIO_OK||!stream){stream=nullptr;return false;}
 srcRate=rate;outRate=AAudioStream_getSampleRate(stream);
 if(outRate<=0)outRate=48000;
 targetFrames=std::max(480,rate*std::max(20,std::min(250,ms))/1000);
 {std::lock_guard<std::mutex> lock(audioMutex);
  ring.assign(size_t(targetFrames)*8,0);ringHead=0;ringSize=0;readPos=0;audioPrimed=false;}
 audioDrops=0;
 if(AAudioStream_requestStart(stream)==AAUDIO_OK)return true;
 AAudioStream_close(stream);stream=nullptr;return false;
}
API(jint,writeAudio)(JNIEnv* e,jclass,jshortArray pcm,jint count,jint volume){
 if(!stream||count<0||count%2||count>e->GetArrayLength(pcm))return -1;
 audioVolume=std::max(0,std::min(100,volume));
 static thread_local std::vector<int16_t> samples;
 samples.resize(count);
 if(count)e->GetShortArrayRegion(pcm,0,count,samples.data());
 std::lock_guard<std::mutex> lock(audioMutex);
 size_t cap=ring.size()/2;if(!cap)return -1;
 size_t frames=size_t(count)/2;
 if(frames>cap){ // quadro gigante: fica só o fim, sem travar o jogo
     samples.erase(samples.begin(),samples.begin()+(frames-cap)*2);frames=cap;audioDrops++;}
 if(ringSize+frames>cap){ // estouro: descarta o mais velho, conta o corte
     size_t drop=ringSize+frames-cap;ringHead=(ringHead+drop)%cap;ringSize-=drop;
     readPos=std::max(0.0,readPos-double(drop));audioDrops++;}
 size_t tail=(ringHead+ringSize)%cap;
 size_t first=std::min(frames,cap-tail);
 memcpy(&ring[tail*2],samples.data(),first*4);
 if(frames>first)memcpy(ring.data(),samples.data()+first*2,(frames-first)*4);
 ringSize+=frames;
 if(!audioPrimed&&int(ringSize)>=targetFrames/2)audioPrimed=true;
 return audioDrops.load();
}
#endif
