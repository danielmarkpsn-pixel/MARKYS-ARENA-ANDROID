#include <libretro.h>
#include <fcntl.h>
#include <sys/stat.h>
#include <unistd.h>
#include <sys/mman.h>
#include <dlfcn.h>
#include <string>
#include <vector>
#include <algorithm>
#include <cstdio>
#include <cstring>
#include <cmath>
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
bool running;
unsigned keys,w,h,n,format;
int32_t pixels[1024*768];
int16_t sound[16384];
std::string root,path;
std::vector<unsigned char> bytes;
#define LIST(X) X(set_environment) X(set_video_refresh) X(set_audio_sample) X(set_audio_sample_batch) X(set_input_state) X(set_input_poll) X(init) X(deinit) X(load_game) X(unload_game) X(get_system_av_info) X(run) X(serialize_size) X(serialize) X(unserialize) X(get_system_info) X(set_controller_port_device)
#define DECL(f) decltype(&retro_##f) f;
LIST(DECL)
#include <stdarg.h>
void log_stub(retro_log_level,const char* msg,...){
#ifdef HOST
va_list a;va_start(a,msg);vfprintf(stderr,msg,a);va_end(a);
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
#endif
        case RETRO_ENVIRONMENT_GET_CAN_DUPE:*(bool*)value=true;return true;
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY:
        case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY:
            *(const char**)value=root.c_str();return true;
        case RETRO_ENVIRONMENT_GET_LOG_INTERFACE:
            ((retro_log_callback*)value)->log=log_stub;return true;
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT:
            format=*(retro_pixel_format*)value;return format<=2;
        case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS:return true;
        case RETRO_ENVIRONMENT_GET_VARIABLE:{
            auto v=(retro_variable*)value;
            v->value=preset(v->key);
            if(!strcmp(v->key,"ppsspp_backend"))v->value=profile&4096?"vulkan":"none";
            if(!strcmp(v->key,"ppsspp_software_rendering"))v->value=profile&4096?"disabled":"enabled";
            if(!strcmp(v->key,"dolphin_cpu_core"))v->value=profile&256?"5":"4";
            if(!strcmp(v->key,"dolphin_call_back_audio_method"))v->value=profile&512?"0":"1";
            if(!strcmp(v->key,"dolphin_wiimote_default_device")&&(profile&192))v->value=profile&128?"nunchuk":"classic";
            if(!strcmp(v->key,"dolphin_fastmem"))v->value="enabled";
            if(!strcmp(v->key,"dolphin_fastmem_arena"))v->value="enabled";
            if(!strcmp(v->key,"dolphin_cpu_clock_rate"))v->value="1.00";
            if(!strcmp(v->key,"dolphin_emulation_speed"))v->value="0.0";
            if(!strcmp(v->key,"dolphin_efb_to_texture"))v->value="enabled";
            if(!strcmp(v->key,"dolphin_defer_efb_copies"))v->value="enabled";
            if(!strcmp(v->key,"dolphin_efb_access_enable"))v->value=profile&32?"enabled":"disabled";
            if(!strcmp(v->key,"dolphin_renderer"))v->value="Hardware";
            if(!strcmp(v->key,"dolphin_efb_scale"))v->value="1";
            if(!strcmp(v->key,"dolphin_main_cpu_thread"))v->value=profile&1?"enabled":"disabled";
            if(!strcmp(v->key,"dolphin_shader_compilation_mode"))v->value=profile&2048?"2":profile&1024?"1":profile&2?"3":"0";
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
    if(data==RETRO_HW_FRAME_BUFFER_VALID&&gpu::active&&width<=1024&&height<=768){
        w=width;h=height;
        if(gpu::output){sent=gpu::present(w,h);failed=!sent;return;}
        gpu::read(pixels,width,height);return;
    }
#endif
    if(data==RETRO_HW_FRAME_BUFFER_VALID||!data||width>1024||height>768||pitch<width*(format==1?4:2))return;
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
void sample(int16_t a,int16_t b){if(n+2<=16384){sound[n++]=a;sound[n++]=b;}}
size_t batch(const int16_t* src,size_t count){
    size_t length=std::min<size_t>(16384-n,count*2);
    if(length)memcpy(sound+n,src,2*length);
    n+=length;return count;
}
static int stick,penX,penY;static bool penDown;
int16_t input(unsigned port,unsigned device,unsigned index,unsigned id){
    if(!port&&!index&&device==RETRO_DEVICE_POINTER){
        if(id==RETRO_DEVICE_ID_POINTER_PRESSED||id==RETRO_DEVICE_ID_POINTER_COUNT)return penDown;
        return id==RETRO_DEVICE_ID_POINTER_X?penX:id==RETRO_DEVICE_ID_POINTER_Y?penY:0;
    }
    if(!port&&device==RETRO_DEVICE_ANALOG&&index<2&&id<2){
        if(!index&&stick)return (int16_t)(stick>>(16*id));
        int shift=16+4*index+2*id;
        return 32767*(((keys>>(shift+1))&1)-int((keys>>shift)&1));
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
void shutdownCore(){
    penDown=false;
#if !defined(HOST) || defined(VK_TEST)
 if(arena_vk::enabled)arena_vk::stop();
#endif
#ifndef HOST
    gpu::stop();
#endif
    if(running){unload_game();deinit();running=false;}
#if !defined(HOST) || defined(VK_TEST)
 if(arena_vk::enabled)arena_vk::release();
#endif
    if(handle){dlclose(handle);handle=nullptr;}
    if(mapped!=MAP_FAILED){munmap(mapped,mappedSize);mapped=MAP_FAILED;mappedSize=0;}
    if(!path.empty())std::remove(path.c_str());
    path.clear();bytes.clear();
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
bool boot(const char* lib,const char* ext,const char* file=nullptr){
    if(!strcmp(ext,"md"))mdRegion=territory(bytes);
    handle=dlopen(lib,RTLD_NOW|RTLD_LOCAL);
    if(!handle){fprintf(stderr,"%s\n",dlerror());return false;}
#define RESOLVE(f) f=(decltype(f))dlsym(handle,"retro_" #f);if(!f)return false;
    LIST(RESOLVE)
    n=w=h=keys=format=0;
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
    init();
    retro_game_info rom{path.c_str(),meta.need_fullpath?nullptr:file?mapped:bytes.data(),meta.need_fullpath?0:file?mappedSize:bytes.size(),nullptr};
    if(!load_game(&rom)){deinit();return false;}
    running=true;
    accum=left=right=0;divisor=strcmp(ext,"md")==0?5:1;
    set_controller_port_device(0,RETRO_DEVICE_JOYPAD | ((profile&128?3:profile&64?4:0)<<8));
    return true;
}
}
#ifndef HOST
#include <jni.h>
#define API(type,name) extern "C" JNIEXPORT type JNICALL Java_com_markys_arena_Multi_##name
API(void,configure)(JNIEnv*,jclass,jint flags){profile=flags;}
API(jboolean,attach)(JNIEnv* e,jclass,jobject view){if(!arena_vk::enabled)return gpu::attach(e,view);auto window=ANativeWindow_fromSurface(e,view);if(!window)return false;bool ok=arena_vk::rebind(window);ANativeWindow_release(window);return ok;}
API(jboolean,snapshot)(JNIEnv* e,jclass,jintArray rgb){
 if(!gpu::active||!w||!h||w*h>e->GetArrayLength(rgb))return false;
 gpu::read(pixels,w,h);e->SetIntArrayRegion(rgb,0,w*h,pixels);return true;
}
API(jboolean,state)(JNIEnv* e,jclass,jstring name,jboolean write){
    auto raw=e->GetStringUTFChars(name,nullptr);if(!raw)return false;
    bool ok=diskState(raw,write);e->ReleaseStringUTFChars(name,raw);return ok;
}
API(jint,disc)(JNIEnv* e,jclass,jint id,jstring filename,jstring dir,jboolean europe,jobject view){
    europeanMvs=id==11&&europe;
    const char* library=id==12?"libmarkys_flycast.so":id==13?"libmarkys_citra.so":
        id==14?"libmarkys_melonds.so":id==15?"libmarkys_mame2010.so":(id==3||id==4)?"libmarkys_dolphin.so":id==7?"libmarkys_play.so":id==6?"libmarkys_psp.so":id==5?"libmarkys_psx.so":id==2?"libmarkys_n64.so":id==11?"libmarkys_neo.so":nullptr;
    if(!library)return 0;
    auto base=e->GetStringUTFChars(dir,nullptr);if(!base)return 0;
    root=base;e->ReleaseStringUTFChars(dir,base);
    auto file=e->GetStringUTFChars(filename,nullptr);if(!file)return 0;
    arena_vk::enabled=(profile&4096)&&(id==3||id==4||id==6);
    bool ok=boot(library,"disc",file);
    e->ReleaseStringUTFChars(filename,file);
    if(ok&&arena_vk::enabled){auto window=view?ANativeWindow_fromSurface(e,view):nullptr;ok=window&&arena_vk::start(window,id==6);if(window)ANativeWindow_release(window);}else if(ok&&(id==3||id==4||id==7||id==12||id==13))ok=gpu::start(id==7);
    if(!ok){shutdownCore();return 0;}
    retro_system_av_info av{};get_system_av_info(&av);
    int rate=std::lround(av.timing.sample_rate),fps=std::lround(av.timing.fps*100);
    if(rate<8000||rate>130000||fps<3000||fps>8000){shutdownCore();return 0;}
    return (rate<<14)|fps;
}
API(jint,open)(JNIEnv* e,jclass,jint id,jbyteArray rom,jstring dir){
    const char* lib;const char* ext;
    switch(id){
        case 0:lib="libmarkys_sfc.so";ext="sfc";break;
        case 8:lib="libmarkys_md.so";ext="md";break;
        case 9:lib="libmarkys_sms.so";ext="sms";break;
        case 10:lib="libmarkys_a26.so";ext="a26";break;
        default:return 0;
    }
    auto folder=e->GetStringUTFChars(dir,nullptr);if(!folder)return 0;
    root=folder;e->ReleaseStringUTFChars(dir,folder);
    bytes.resize(e->GetArrayLength(rom));
    e->GetByteArrayRegion(rom,0,bytes.size(),(jbyte*)bytes.data());
    if(!boot(lib,ext)){shutdownCore();return 0;}
    retro_system_av_info av{};get_system_av_info(&av);
    int rate=std::lround(av.timing.sample_rate/divisor),fps=std::lround(av.timing.fps*100);
    if(rate<8000||rate>130000||fps<3000||fps>8000){shutdownCore();return 0;}
    return (rate<<14)|fps;
}
API(jint,frame)(JNIEnv* e,jclass,jint buttons,jintArray rgb,jshortArray pcm,jintArray dims,jboolean filter,jint analog,jint tx,jint ty){stick=analog;penDown=tx>=-32767&&ty>=-32767;penX=tx;penY=ty;
    gpu::smooth=filter;sent=failed=false;
    if(!running)return 0;
    keys=buttons;render();
    if(arena_vk::enabled){
        jint result[]={(int)w,(int)h,arena_vk::error.load()?-1:(arena_vk::delivered.exchange(false)?1:0)};
        e->SetIntArrayRegion(dims,0,3,result);if(n>e->GetArrayLength(pcm))return 0;
        e->SetShortArrayRegion(pcm,0,n,sound);return n;
    }
    if(w*h>e->GetArrayLength(rgb)||n>e->GetArrayLength(pcm))return 0;
    jint size[]={(int)w,(int)h,failed?-1:sent?1:0};e->SetIntArrayRegion(dims,0,3,size);
    if(!gpu::output)e->SetIntArrayRegion(rgb,0,w*h,pixels);e->SetShortArrayRegion(pcm,0,n,sound);return n;
}
API(jbyteArray,save)(JNIEnv* e,jclass){
    size_t len=running?serialize_size():0;if(!len||len>16777216)return nullptr;
    std::vector<jbyte> b(len);if(!serialize(b.data(),len))return nullptr;
    auto out=e->NewByteArray(len);if(out)e->SetByteArrayRegion(out,0,len,b.data());return out;
}
API(jboolean,load)(JNIEnv* e,jclass,jbyteArray data){
    if(!running||serialize_size()!=e->GetArrayLength(data))return false;
    auto p=e->GetByteArrayElements(data,nullptr);if(!p)return false;
    bool ok=unserialize(p,e->GetArrayLength(data));e->ReleaseByteArrayElements(data,p,JNI_ABORT);return ok;
}
API(void,close)(JNIEnv*,jclass){shutdownCore();}
#endif

#ifndef HOST
#include <aaudio/AAudio.h>
static AAudioStream* stream=nullptr;
API(void,endAudio)(JNIEnv*,jclass){
 if(stream){AAudioStream_close(stream);stream=nullptr;}
}
API(jboolean,startAudio)(JNIEnv*,jclass,jint rate,jint ms){
 AAudioStreamBuilder* b=nullptr;
 if(AAudio_createStreamBuilder(&b)!=AAUDIO_OK)return false;
 int frames=rate*ms/1000;
 AAudioStreamBuilder_setChannelCount(b,2);
 AAudioStreamBuilder_setSampleRate(b,rate);
 AAudioStreamBuilder_setFormat(b,AAUDIO_FORMAT_PCM_I16);
 AAudioStreamBuilder_setSharingMode(b,AAUDIO_SHARING_MODE_SHARED);
 AAudioStreamBuilder_setBufferCapacityInFrames(b,frames);
 auto result=AAudioStreamBuilder_openStream(b,&stream);
 AAudioStreamBuilder_delete(b);
 if(result!=AAUDIO_OK){stream=nullptr;return false;}
 AAudioStream_setBufferSizeInFrames(stream,frames);
 static int16_t silence[16384]={};
 AAudioStream_write(stream,silence,frames/2>8192?8192:frames/2,0);
 if(AAudioStream_requestStart(stream)==AAUDIO_OK)return true;
 AAudioStream_close(stream);stream=nullptr;return false;
}
API(jint,writeAudio)(JNIEnv* e,jclass,jshortArray pcm,jint count,jint volume){
 static int16_t samples[16384];
 if(!stream||count<0||count>16384||count%2||count>e->GetArrayLength(pcm))return -1;
 e->GetShortArrayRegion(pcm,0,count,samples);
 if(volume!=100)for(int i=0;i<count;i++)samples[i]=samples[i]*volume/100;
 for(int i=0;i<count;){
  int sent=AAudioStream_write(stream,samples+i,(count-i)/2,100000000);
  if(sent<=0)return -1;
  i+=sent*2;
 }
 int drops=AAudioStream_getXRunCount(stream);
 return drops<0?0:drops;
}
#endif
