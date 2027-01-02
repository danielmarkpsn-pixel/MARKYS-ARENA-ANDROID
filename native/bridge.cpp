#include <libretro.h>
#include <cstring>
#include <vector>
#include <string>
#include <algorithm>
#include <cstdio>
namespace {
std::string directory;
unsigned keys,w,h,samples;
int32_t pixels[256*240];
int16_t pcm[8192];
bool audioFilter=true,dmcPop=true;
bool loaded;
bool environment(unsigned cmd,void* p){
    switch(cmd){
        case RETRO_ENVIRONMENT_GET_VARIABLE:{
            auto v=static_cast<retro_variable*>(p);
            static const char* const options[][2]={
                {"nestopia_force_system","auto"},{"nestopia_favored_system","ntsc"},
                {"nestopia_blargg_ntsc_filter","disabled"},{"nestopia_nospritelimit","disabled"},
                {"nestopia_dmc_pop_reducer",dmcPop?"enabled":"disabled"},{"nestopia_audio_filter",audioFilter?"enabled":"disabled"},
                {"nestopia_overscan_v_top","0"},{"nestopia_overscan_v_bottom","0"},
                {"nestopia_overscan_h_left","0"},{"nestopia_overscan_h_right","0"}};
            v->value=nullptr;
            for(auto& opt:options)if(!strcmp(v->key,opt[0])){v->value=opt[1];return true;}
            return false;
        }
        case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY:
        case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY:
            *static_cast<const char**>(p)=directory.c_str();return true;
        case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT:
            return *static_cast<retro_pixel_format*>(p)==RETRO_PIXEL_FORMAT_XRGB8888;
        case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS:return true;
        default:return false;
    }
}
void video(const void* data,unsigned width,unsigned height,size_t stride){
    if(!data||width>256||height>240||stride<width*4)return;
    w=width;h=height;
    for(unsigned y=0;y<h;y++){
        auto row=reinterpret_cast<const uint32_t*>(static_cast<const char*>(data)+stride*y);
        for(unsigned x=0;x<w;x++)pixels[y*w+x]=row[x]|0xff000000u;
    }
}
size_t audio(const int16_t* data,size_t n){
    // Acumula todos os lotes do quadro (antes o lote seguinte apagava o
    // anterior e o som saía cortado).
    size_t room=8192-samples,copy=std::min(room,n*2);
    memcpy(pcm+samples,data,copy*sizeof(int16_t));samples+=copy;return n;
}
int16_t input(unsigned port,unsigned device,unsigned,unsigned id){
    if(port||device!=RETRO_DEVICE_JOYPAD)return 0;
    return id==RETRO_DEVICE_ID_JOYPAD_MASK?keys:id<16?((keys>>id)&1):0;
}

void loadSram(){
    size_t len=retro_get_memory_size(RETRO_MEMORY_SAVE_RAM);
    void* data=len?retro_get_memory_data(RETRO_MEMORY_SAVE_RAM):nullptr;
    if(!data||!len||len>67108864)return;
    FILE* f=fopen((directory+"/arena-srm.bin").c_str(),"rb");if(!f)return;
    size_t got=fread(data,1,len,f);(void)got;fclose(f);
}
void flushSram(){
    if(!loaded)return;
    size_t len=retro_get_memory_size(RETRO_MEMORY_SAVE_RAM);
    void* data=len?retro_get_memory_data(RETRO_MEMORY_SAVE_RAM):nullptr;
    if(!data||!len||len>67108864)return;
    std::string file=directory+"/arena-srm.bin",tmp=file+".tmp";
    FILE* f=fopen(tmp.c_str(),"wb");if(!f)return;
    bool ok=fwrite(data,1,len,f)==len;if(fclose(f))ok=false;
    if(ok)std::rename(tmp.c_str(),file.c_str());else std::remove(tmp.c_str());
}
bool start(const void* data,size_t size){
    if(loaded||size<16||size>8388608||memcmp(data,"NES\032",4))return false;
    retro_set_environment(environment);
    retro_set_input_poll([](){});
    retro_set_input_state(input);
    retro_set_audio_sample_batch(audio);
    retro_set_audio_sample([](int16_t a,int16_t b){int16_t pair[2]={a,b};audio(pair,1);});
    retro_set_video_refresh(video);
    retro_init();
    retro_game_info info={"arena.nes",data,size,nullptr};
    loaded=retro_load_game(&info);
    if(loaded)loadSram();
    if(!loaded){retro_deinit();return false;}
    retro_set_controller_port_device(0,RETRO_DEVICE_JOYPAD);
    w=h=keys=samples=0;
    return true;
}
void stop(){
    if(loaded){flushSram();retro_unload_game();retro_deinit();loaded=false;}
}
}
#ifndef ARENA_TEST
#include <jni.h>
#define JNI(name) extern "C" JNIEXPORT
JNI(open) jint JNICALL Java_com_markys_arena_Nes_open(JNIEnv* env,jclass,jbyteArray rom,jstring dir){
    auto path=env->GetStringUTFChars(dir,nullptr);
    if(!path)return 0;
    directory=path;env->ReleaseStringUTFChars(dir,path);
    auto bytes=env->GetByteArrayElements(rom,nullptr);
    if(!bytes)return 0;
    bool ok=start(bytes,env->GetArrayLength(rom));
    env->ReleaseByteArrayElements(rom,bytes,JNI_ABORT);
    if(!ok)return 0;
    retro_system_av_info av{};retro_get_system_av_info(&av);
    return int(av.timing.fps*100+0.5);
}
JNI(frame) jint JNICALL Java_com_markys_arena_Nes_frame(JNIEnv* env,jclass,jint mask,jintArray image,jshortArray sound){
    if(!loaded||env->GetArrayLength(image)<61440||env->GetArrayLength(sound)<8192)return 0;
    keys=mask;samples=0;retro_run();
    env->SetIntArrayRegion(image,0,w*h,pixels);
    env->SetShortArrayRegion(sound,0,std::min<unsigned>(samples,4095),pcm);
    return (w<<20)|(h<<12)|(samples&4095);
}
JNI(save) jbyteArray JNICALL Java_com_markys_arena_Nes_save(JNIEnv* env,jclass){
    flushSram();size_t n=loaded?retro_serialize_size():0;
    if(!n||n>4194304)return nullptr;
    std::vector<jbyte> buf(n);
    if(!retro_serialize(buf.data(),n))return nullptr;
    auto bytes=env->NewByteArray(n);
    if(bytes)env->SetByteArrayRegion(bytes,0,n,buf.data());
    return bytes;
}
JNI(load) jboolean JNICALL Java_com_markys_arena_Nes_load(JNIEnv* env,jclass,jbyteArray bytes){
    if(!loaded||env->GetArrayLength(bytes)!=retro_serialize_size())return false;
    auto p=env->GetByteArrayElements(bytes,nullptr);
    if(!p)return false;
    bool ok=retro_unserialize(p,env->GetArrayLength(bytes));
    env->ReleaseByteArrayElements(bytes,p,JNI_ABORT);return ok;
}
JNI(close) void JNICALL Java_com_markys_arena_Nes_close(JNIEnv*,jclass){stop();}
JNI(configureAudio) void JNICALL Java_com_markys_arena_Nes_configureAudio(JNIEnv*,jclass,jboolean filter,jboolean pop){audioFilter=filter;dmcPop=pop;}
#endif
