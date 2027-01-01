#define HOST
#include "multi.cpp"
#include <cassert>
int main(int argc,char** argv){
 assert(argc==2);root=".";
 std::vector<unsigned char> rom(131072);
 memcpy(rom.data(),"ARENA TEST  ARNE",16);
 auto word=[&](int i,unsigned v){memcpy(rom.data()+i,&v,4);};
 for(int k=0;k<2;k++){
  int h=32+k*16,a=k?0x03800000:0x02000000,b=0x8000+k*0x1000;
  word(h,b);word(h+4,a);word(h+8,a);word(h+12,0x200);
  word(b,0xeafffffe);
 }
 word(128,rom.size());word(132,0x4000);
 FILE* fp=fopen("demo.nds","wb");assert(fp);fwrite(rom.data(),1,rom.size(),fp);fclose(fp);
 assert(boot(argv[1],"disc","demo.nds"));
 for(int f=0;f<8;f++){penDown=f>2;penX=0;penY=16000;render();}
 printf("DS %ux%u audio %d\n",w,h,n);fflush(stdout);
 assert(w==256&&h==384&&n>0);shutdownCore();
}
