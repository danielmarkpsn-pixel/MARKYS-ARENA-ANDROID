package com.markys.arena;
// Stable platform IDs shared by library, settings and gameplay.
// Decisão do dan: os títulos são os nomes reais dos consoles — a busca de capas
// (ArtIndex/Covers) depende deles; não renomear. A paleta ink é harmonizada na
// família Electric Blue (azul/ciano/violeta/verde-água) para não competir com a marca.
final class Identity {
 static final String[] title={"Super Nintendo","NES","Nintendo 64","GameCube","Wii","PlayStation","PSP","PlayStation 2","Mega Drive","Master System","Atari","Neo Geo","Dreamcast","Nintendo 3DS","Nintendo DS","Arcade","Game Boy Advance","Game Boy","Game Boy Color"};
 static final int[] ink={0xff9d8cff,0xff6fb7ff,0xff3fd9a4,0xff7c9dff,0xff54dfff,0xff8fb8ff,0xff3fe0c5,0xff5aa2ff,0xff4cc3ff,0xff38b6ff,0xff7dd3fc,0xff64a8ff,0xff80a6ff,0xff25dece,0xffaccaff,0xff8d94ff,0xff7c6cff,0xff9fd8c9,0xffb45cff};
 static int tint(int i,int percent){
  int c=ink[i],b=0xff071325,result=0xff000000;
  for(int k=0;k<24;k+=8)result|=((((c>>k)&255)*percent+((b>>k)&255)*(100-percent))/100)<<k;
  return result;
 }
 static boolean hasBios(int id){return id==5||id==10||id==11;}
 static String biosKey(int id){return "dir.bios."+id;}
 static boolean accepts(int id,String file){
  if(id==10)return Atari.biosName(file);
  return id==5?(file.equalsIgnoreCase("SCPH1001.BIN")||file.equalsIgnoreCase("SCPH1001.ZIP")):id==11&&(file.equalsIgnoreCase("neogeo.zip")||file.equalsIgnoreCase("aes.zip")||file.equalsIgnoreCase("neocd.zip")||file.equalsIgnoreCase("neocdz.zip"));
 }
 static boolean gpu(int i){return i==3||i==4||i==7;}
}
