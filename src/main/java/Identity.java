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
 static boolean hasBios(int id){return id==5||id==7||id==8||id==9||id==10||id==11||id==12||id==13||id==14;}
 static String biosKey(int id){return "dir.bios."+id;}
 static boolean accepts(int id,String file){
  if(id==10)return Atari.biosName(file);
  if(id==7){String low=file.toLowerCase(java.util.Locale.ROOT);return (low.contains("scph")||low.contains("bios"))&&(low.endsWith(".bin")||low.endsWith(".rom")||low.endsWith(".img"));}
  String low=file.toLowerCase(java.util.Locale.ROOT);
  if(id==5)return low.matches("scph[0-9]{4}\\.(bin|zip)");
  if(id==8)return low.matches("bios_cd_[uej]\\.bin");
  if(id==9)return low.equals("bios.sms")||low.equals("bios.gg");
  if(id==12)return low.equals("dc_boot.bin")||low.equals("dc_flash.bin");
  if(id==13)return low.equals("aes_keys.txt")||low.equals("seeddb.bin")||low.equals("shared_font.bin");
  if(id==14)return low.matches("(dsi_)?(bios7|bios9|firmware|nand)\\.bin");
  return id==11&&(low.equals("neogeo.zip")||low.equals("aes.zip")||low.equals("neocd.zip")||low.equals("neocdz.zip"));
 }
 static boolean gpu(int i){return i==3||i==4||i==6||i==7||i==13;}
}
