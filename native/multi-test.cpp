#define HOST
#include "multi.cpp"
#include <cassert>
int main(int argc,char**argv){
    root=".";
    std::string ext=argv[2];
    for(int cycle=0;cycle<2;cycle++){
        bytes.assign(32768,0);
        if(ext=="a26"){
            bytes.assign(4096,0xea);bytes[4093]=bytes[4095]=0xf0;bytes[4092]=bytes[4094]=0;
            unsigned char loop[]={0xa9,0x44,0x85,9,0x85,2,0x4c,4,0xf0};memcpy(bytes.data(),loop,sizeof loop);
        }
        if(ext=="md"){
            bytes.resize(524288);bytes[1]=0xff;bytes[6]=2;bytes[512]=0x60;bytes[513]=0xfe;
            memcpy(bytes.data()+256,"SEGA MEGA DRIVE ",16);bytes[496]=cycle?'E':'U';
        }
        if(ext=="sfc"){
            memset(bytes.data()+0x7fc0,32,21);bytes[0x7fd5]=32;bytes[0x7fd7]=5;bytes[0x7fdc]=bytes[0x7fdd]=255;
            bytes[0x7ffd]=128;bytes[0]=0x78;bytes[1]=0x80;bytes[2]=0xfe;
        }
        if(ext=="sms"){bytes[0]=0xc3;memcpy(bytes.data()+0x7ff0,"TMR SEGA",8);bytes[0x7fff]=0x4c;}
        assert(boot(argv[1],argv[2]));
        retro_system_av_info av{};get_system_av_info(&av);
        if(ext=="md")assert(cycle?av.timing.fps<55:av.timing.fps>55);
        for(int k=0;k<90;k++){keys=k%2;render();}
        if(ext=="md"&&cycle)assert(n>1700);
        std::vector<unsigned char> state(serialize_size());
        bool ok=state.size()&&serialize(state.data(),state.size())&&unserialize(state.data(),state.size());
        printf("%s %ux%u %.2f Hz %.2f fps samples=%u state=%zu %d\n",argv[2],w,h,av.timing.sample_rate/divisor,av.timing.fps,n,state.size(),ok);
        fflush(stdout);assert(w&&h&&n&&ok);shutdownCore();
    }
}
