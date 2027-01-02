// Núcleo libretro falso, só para o teste headless de ordem HW/env/VFS.
// Nenhuma ROM/BIOS: o "jogo" é um arquivo qualquer e o quadro é gerado.
#include <libretro.h>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>
static retro_environment_t envCb;
static retro_video_refresh_t videoCb;
static retro_audio_sample_batch_t batchCb;
static retro_input_state_t inputCb;
static bool resetSeen=false;
static void logEvent(const char* e){
    const char* p=getenv("FAKE_LOG");if(!p)return;
    FILE* f=fopen(p,"a");if(f){fprintf(f,"%s\n",e);fclose(f);}
}
static void contextReset(){resetSeen=true;logEvent("reset");}
static void contextDestroy(){logEvent("destroy");}
static void requestHw(){
    retro_hw_render_callback cb{};
    cb.context_type=RETRO_HW_CONTEXT_OPENGLES_VERSION;
    cb.version_major=3;cb.version_minor=1;
    cb.context_reset=contextReset;cb.context_destroy=contextDestroy;
    cb.bottom_left_origin=true;
    logEvent(envCb(RETRO_ENVIRONMENT_SET_HW_RENDER,&cb)?"hw-accepted":"hw-refused");
}
extern "C" {
void retro_set_environment(retro_environment_t cb){
    envCb=cb;
    const char* mode=getenv("FAKE_HW_MODE");
    if(mode&&!strcmp(mode,"early"))requestHw();
}
void retro_set_video_refresh(retro_video_refresh_t cb){videoCb=cb;}
void retro_set_audio_sample(retro_audio_sample_t){}
void retro_set_audio_sample_batch(retro_audio_sample_batch_t cb){batchCb=cb;}
void retro_set_input_poll(retro_input_poll_t){}
void retro_set_input_state(retro_input_state_t cb){inputCb=cb;}
void retro_init(){
    retro_pixel_format fmt=RETRO_PIXEL_FORMAT_XRGB8888;
    envCb(RETRO_ENVIRONMENT_SET_PIXEL_FORMAT,&fmt);
    logEvent("init");
}
void retro_deinit(){logEvent("deinit");}
unsigned retro_api_version(){return RETRO_API_VERSION;}
void retro_get_system_info(retro_system_info* info){
    info->library_name="FakeHW";info->library_version="1";
    info->valid_extensions="bin";info->need_fullpath=true;info->block_extract=false;
}
void retro_get_system_av_info(retro_system_av_info* info){
    info->geometry.base_width=1600;info->geometry.base_height=1200;
    info->geometry.max_width=1600;info->geometry.max_height=1200;
    info->geometry.aspect_ratio=4.0f/3.0f;
    info->timing.fps=60;info->timing.sample_rate=48000;
}
void retro_set_controller_port_device(unsigned,unsigned){}
void retro_reset(){}
static void probeEnv(){
    unsigned lang=999;
    logEvent(envCb(RETRO_ENVIRONMENT_GET_LANGUAGE,&lang)&&lang==RETRO_LANGUAGE_PORTUGUESE_BRAZIL?"lang-ptbr":"lang-bad");
    const char* user=nullptr;
    logEvent(envCb(RETRO_ENVIRONMENT_GET_USERNAME,&user)&&user&&user[0]?"username":"username-bad");
    bool update=true;
    logEvent(envCb(RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE,&update)&&!update?"var-update-false":"var-update-bad");
    unsigned version=0;
    logEvent(envCb(RETRO_ENVIRONMENT_GET_CORE_OPTIONS_VERSION,&version)&&version==2?"options-v2":"options-bad");
    retro_core_options_v2 options{nullptr,nullptr};
    logEvent(envCb(RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2,&options)?"options-accepted":"options-refused");
    retro_variable dead{"melonds_opengl_renderer",nullptr};
    logEvent(!envCb(RETRO_ENVIRONMENT_GET_VARIABLE,&dead)?"dead-preset-gone":"dead-preset-alive");
    retro_variable save{"citra_use_libretro_save_path",nullptr};
    logEvent(envCb(RETRO_ENVIRONMENT_GET_VARIABLE,&save)&&save.value&&!strcmp(save.value,"LibRetro Default")?"citra-save-path":"citra-save-bad");
    retro_variable vmu{"reicast_per_content_vmus",nullptr};
    logEvent(envCb(RETRO_ENVIRONMENT_GET_VARIABLE,&vmu)&&vmu.value&&!strcmp(vmu.value,"enabled")?"vmu-per-content":"vmu-bad");
    retro_variable set{"fake_option","on"};
    envCb(RETRO_ENVIRONMENT_SET_VARIABLE,&set);
    retro_variable get{"fake_option",nullptr};
    logEvent(envCb(RETRO_ENVIRONMENT_GET_VARIABLE,&get)&&get.value&&!strcmp(get.value,"on")?"set-variable":"set-variable-bad");
    retro_vfs_interface_info info{3,nullptr};
    if(envCb(RETRO_ENVIRONMENT_GET_VFS_INTERFACE,&info)&&info.iface){
        auto* v=info.iface;
        std::string dir=std::string(getenv("FAKE_DIR"))+"/vfs";
        v->mkdir(dir.c_str());
        std::string file=dir+"/probe.bin";
        auto* f=v->open(file.c_str(),RETRO_VFS_FILE_ACCESS_WRITE,0);
        bool ok=f&&v->write(f,"arena",5)==5&&v->close(f)==0;
        int32_t size=0;
        ok=ok&&(v->stat(file.c_str(),&size)&RETRO_VFS_STAT_IS_VALID)&&size==5;
        f=v->open(file.c_str(),RETRO_VFS_FILE_ACCESS_READ,0);
        char buf[6]={};
        ok=ok&&f&&v->read(f,buf,5)==5&&!strcmp(buf,"arena")&&v->close(f)==0;
        auto* d=v->opendir(dir.c_str(),false);
        bool listed=false;
        if(d){while(v->readdir(d))if(!strcmp(v->dirent_get_name(d),"probe.bin"))listed=true;v->closedir(d);}
        logEvent(ok&&listed?"vfs-ok":"vfs-bad");
    }else logEvent("vfs-refused");
}
bool retro_load_game(const retro_game_info*){
    logEvent("load-begin");
    const char* mode=getenv("FAKE_HW_MODE");
    if(mode&&!strcmp(mode,"late"))requestHw();
    probeEnv();
    logEvent(resetSeen?"load-reset-seen":"load-no-reset");
    logEvent("load-end");
    return true;
}
bool retro_load_game_special(unsigned,const retro_game_info*,size_t){return false;}
void retro_unload_game(){logEvent("unload");}
void retro_run(){
    static uint32_t frame[1600*1200];
    for(int i=0;i<1600*1200;i++)frame[i]=0x00112233;
    videoCb(frame,1600,1200,1600*4);
    static int16_t audio[40000];
    for(int i=0;i<40000;i++)audio[i]=int16_t(i%2000-1000);
    batchCb(audio,20000);
    int16_t l=inputCb(0,RETRO_DEVICE_ANALOG,RETRO_DEVICE_INDEX_ANALOG_BUTTON,RETRO_DEVICE_ID_JOYPAD_L2);
    int16_t r=inputCb(0,RETRO_DEVICE_ANALOG,RETRO_DEVICE_INDEX_ANALOG_BUTTON,RETRO_DEVICE_ID_JOYPAD_R2);
    char line[64];snprintf(line,sizeof line,"triggers %d %d",l,r);logEvent(line);
}
size_t retro_serialize_size(){return 16;}
bool retro_serialize(void* data,size_t size){memset(data,7,size);return true;}
bool retro_unserialize(const void*,size_t){return true;}
void retro_cheat_reset(){}
void retro_cheat_set(unsigned,bool,const char*){}
}
