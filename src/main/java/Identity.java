package com.markys.arena;
// Stable platform IDs shared by library, settings and gameplay.
final class Identity {
 static final String[] title={"Super Nintendo","NES","Nintendo 64","GameCube","Wii","PlayStation","PSP","PlayStation 2","Mega Drive","Master System","Atari 2600","Neo Geo"};
 static final int[] ink={0xffbda1ff,0xffff777e,0xff54e79d,0xff959dff,0xff69deff,0xffff9dbb,0xff5bf1da,0xff6baaff,0xffffab55,0xff58c4ff,0xffffd46a,0xffff8463};
 static int tint(int i,int percent){
  int c=ink[i],b=0xff071325,result=0xff000000;
  for(int k=0;k<24;k+=8)result|=((((c>>k)&255)*percent+((b>>k)&255)*(100-percent))/100)<<k;
  return result;
 }
 static boolean hasBios(int id){return id==5||id==11;}
 static String biosKey(int id){return "dir.bios."+id;}
 static boolean accepts(int id,String file){
  return id==5?(file.equalsIgnoreCase("SCPH1001.BIN")||file.equalsIgnoreCase("SCPH1001.ZIP")):id==11&&file.equalsIgnoreCase("neogeo.zip");
 }
 static boolean gpu(int i){return i==3||i==4||i==7;}
}
