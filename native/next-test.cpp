#define HOST
#include "multi.cpp"
#include <cassert>
int main(int argc,char**argv){
    root=".";
    std::string type=argv[2];
    if(type=="exe"){
        bytes.resize(4096);
        memcpy(bytes.data(),"PS-X EXE",8);
        uint32_t pc=0x80010000,size=2048;
        memcpy(bytes.data()+16,&pc,4);memcpy(bytes.data()+24,&pc,4);memcpy(bytes.data()+28,&size,4);
        bytes[2048]=255;bytes[2049]=255;bytes[2051]=16;
    } else if(type=="z64"){
        bytes.resize(4194304);
        unsigned char base[]={128,55,18,64,0,0,0,15,128,0,4,0};
        memcpy(bytes.data(),base,12);
        int off=64;
        auto word=[&](unsigned v){for(int j=3;j>=0;j--)bytes[off++]=v>>(j*8);};
        word(0x3c08a440);
        unsigned vi[]={0x3202,0x10000,320,2,0,0x03e52239,525,0xc15,0xc150c15,0x006c02ec,0x002501ff,0x000e0204,0x200,0x400};
        for(unsigned i=0;i<14;i++)if(i!=4){
            word(0x3c090000|(vi[i]>>16));word(0x35290000|(vi[i]&65535));word(0xad090000|i*4);
        }
        word(0x3c08a450);word(0x340905ee);word(0xad090010);word(0x34090001);word(0xad090008);word(0x34091000);word(0xad000000);word(0xad090004);word(0x340a7fff);word(0x254affff);word(0x1540fffe);word(0);word(0x1000fff9);word(0);
        bytes[62]='E';bytes[4096]=16;bytes[4098]=bytes[4099]=255;
    }else{
        bytes.resize(4096);memcpy(bytes.data(),"NEO\1",4);
    }
    bool ok=boot(argv[1],argv[2]);
    if(type=="neo"){assert(!ok);shutdownCore();puts("BIOS missing: correct refusal");return 0;}
    assert(ok);
    retro_system_av_info av{};get_system_av_info(&av);
    printf("%g Hz / %g fps\n",av.timing.sample_rate,av.timing.fps);fflush(stdout);
    unsigned frames=0;
    for(int i=0;i<40;i++){render();frames+=n;}
    std::vector<unsigned char> b(serialize_size());
    bool saved=!b.empty()&&serialize(b.data(),b.size())&&unserialize(b.data(),b.size());
    printf("%ux%u audio=%u state=%zu saved=%d\n",w,h,frames,b.size(),saved);fflush(stdout);
    assert(w>0&&h>0&&frames>0&&saved);shutdownCore();
}
