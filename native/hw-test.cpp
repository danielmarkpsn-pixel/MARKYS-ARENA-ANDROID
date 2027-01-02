// Prova headless da ordem HW: contexto/context_reset antes do load_game
// (pedido cedo) ou dentro do load_game (pedido tardio), unload antes do
// context_destroy, quadro 1600x1200 e áudio >16384 sem truncar.
// Uso: hw-test <fake-core.so> <early|late> <dir>
#define HOST
#include "multi.cpp"
#include <cassert>
#include <fstream>
#include <sstream>
static std::string readAll(const std::string& p){
    std::ifstream in(p);std::stringstream ss;ss<<in.rdbuf();return ss.str();
}
static int at(const std::string& s,const char* e){return int(s.find(e));}
int main(int argc,char** argv){
    assert(argc==4);
    root=argv[3];
    std::string log=std::string(argv[3])+"/events.log";
    std::string game=std::string(argv[3])+"/game.bin";
    setenv("FAKE_LOG",log.c_str(),1);
    setenv("FAKE_DIR",argv[3],1);
    setenv("FAKE_HW_MODE",argv[2],1);
    FILE* f=fopen(game.c_str(),"wb");assert(f);fwrite("fake",1,4,f);fclose(f);
    hwMode=1;
    assert(boot(argv[1],"disc",game.c_str()));
    std::string events=readAll(log);
    // context_reset sempre antes do fim do load_game.
    assert(at(events,"reset")>=0&&at(events,"reset")<at(events,"load-end"));
    assert(at(events,"load-reset-seen")>=0);
    if(!strcmp(argv[2],"early"))assert(at(events,"reset")<at(events,"load-begin"));
    for(const char* e:{"hw-accepted","lang-ptbr","username","var-update-false",
        "options-v2","options-accepted","dead-preset-gone","citra-save-path",
        "vmu-per-content","set-variable","vfs-ok"})
        assert(at(events,e)>=0);
    keys=(7u<<24)|(15u<<28);
    render();
    assert(w==1600&&h==1200);
    assert(pixels.size()>=size_t(1600)*1200);
    assert((uint32_t)pixels[0]==0xff112233);
    assert(n==40000);
    events=readAll(log);
    assert(at(events,"triggers 15291 32767")>=0);
    shutdownCore();
    events=readAll(log);
    assert(at(events,"unload")>=0&&at(events,"unload")<at(events,"destroy"));
    printf("HW %s: reset<load-end, env/VFS, 1600x1200, audio 40000, triggers, unload<destroy OK\n",argv[2]);
    return 0;
}
