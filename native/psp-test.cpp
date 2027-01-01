#define HOST
#ifdef VK_TEST
#define START_VK arena_vk::enabled=true;profile=4096;
#else
#define START_VK
#endif
#include "multi.cpp"
#include <cassert>
#include <elf.h>
#include <thread>
#include <chrono>
int main(int argc,char** argv){
    if(argc!=2)return 1;
    root=".";
    START_VK
    bytes.resize(8192);
    Elf32_Ehdr eh{};
    memcpy(eh.e_ident,"\177ELF\1\1\1",7);
    eh.e_machine=EM_MIPS;eh.e_type=ET_EXEC;eh.e_version=1;eh.e_entry=0x08804000;
    eh.e_phoff=sizeof(eh);eh.e_phnum=1;eh.e_phentsize=sizeof(Elf32_Phdr);eh.e_ehsize=sizeof(eh);
    Elf32_Phdr ph{};
    ph.p_type=PT_LOAD;ph.p_offset=4096;ph.p_filesz=ph.p_memsz=4096;
    ph.p_vaddr=eh.e_entry;ph.p_paddr=0x1100;memcpy(bytes.data()+0x1104,"ARENA",5);ph.p_flags=PF_R|PF_X|PF_W;ph.p_align=4096;
    memcpy(bytes.data(),&eh,sizeof(eh));memcpy(bytes.data()+sizeof(eh),&ph,sizeof(ph));
    unsigned loop[]={0x1000ffff,0};memcpy(bytes.data()+4096,loop,8);
    assert(boot(argv[1],"elf"));
    #ifdef VK_TEST
    assert(arena_vk::start(nullptr,true));
    #endif
    retro_system_av_info av{};get_system_av_info(&av);
    printf("%u x %u %g %g\n",av.geometry.base_width,av.geometry.base_height,av.timing.sample_rate,av.timing.fps);fflush(stdout);
    unsigned audio=0;
    for(int i=0;i<80;i++){render();audio+=n;std::this_thread::sleep_for(std::chrono::milliseconds(3));}
    printf("state=%zu\n",serialize_size());fflush(stdout);
    #ifdef VK_TEST
    fprintf(stderr,"VK frames=%u error=%d\n",arena_vk::count.load(),arena_vk::error.load());assert(arena_vk::count>0&&!arena_vk::error);
    #endif
    assert(w==480&&h>0&&audio>0);
    assert(diskState("probe.state",true));assert(diskState("probe.state",false));
    unlink("probe.state");
    puts("disk save + restore OK");
    printf("frames %ux%u samples=%u\n",w,h,audio);fflush(stdout);
    shutdownCore();
}
