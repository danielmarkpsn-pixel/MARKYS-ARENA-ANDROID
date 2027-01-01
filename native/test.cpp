#define ARENA_TEST
#include "bridge.cpp"
#include <cassert>
#include <cstdio>
int main(){
    directory=".";
    // Original iNES NROM diagnostic: strobe the controller, store A at $01.
    std::vector<unsigned char> rom(16+16384+8192);
    memcpy(rom.data(),"NES\032\001\001",6);
    unsigned char code[]={0x78,0xd8,0xa9,1,0x8d,0x16,0x40,0xa9,0,0x8d,0x16,0x40,
      0xad,0x16,0x40,0x29,1,0x85,1,0xe6,0,0x4c,2,0x80};
    memcpy(rom.data()+16,code,sizeof code);
    for(int i=0;i<3;i++)rom[16+16384-5+i*2]=0x80;
    assert(!start(rom.data(),8));
    for(int round=0;round<2;round++){
        assert(start(rom.data(),rom.size()));
        auto ram=static_cast<uint8_t*>(retro_get_memory_data(RETRO_MEMORY_SYSTEM_RAM));
        assert(ram);
        for(int i=0;i<120;i++)retro_run();
        assert(w&&h&&samples&&ram[1]==0);
        std::vector<unsigned char> state(retro_serialize_size());
        assert(!state.empty()&&retro_serialize(state.data(),state.size()));
        keys=1<<RETRO_DEVICE_ID_JOYPAD_A;
        for(int i=0;i<5;i++)retro_run();
        assert(ram[1]==1);
        assert(retro_unserialize(state.data(),state.size())&&ram[1]==0);
        printf("OK %ux%u audio=%u state=%zu\n",w,h,samples,state.size());stop();
    }
}
