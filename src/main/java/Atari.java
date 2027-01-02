package com.markys.arena;
import java.util.*;
// Prateleira Atari única (plataforma 10): vários motores internos, um
// Atari só na tela. A máquina é detectada pelo arquivo (extensão +
// cabeçalho) e o app abre no motor certo sem o jogador escolher nada.
final class Atari {
 static final int M2600=0,M5200=1,M7800=2,M800=3,LYNX=4,JAGUAR=5,ST=6;
 static final String[] machine={"Atari 2600","Atari 5200","Atari 7800","Atari 800/XL/XE","Atari Lynx","Atari Jaguar","Atari ST"};
 static final String[] engine={"Arena Cartucho 2600","Arena Super System 5200","Arena Pro System 7800","Arena Computador 8-bit","Arena Portátil Lynx","Arena 64-bit Jaguar","Arena Computador ST"};
 static final String formats="a26 a52 a78 atr xfd dcm cas atx car xex com lnx lyx jag j64 abs cof prg st msa dim stx ipf bin rom zip cue cdi chd";
 // BIOS do usuário por máquina (todas opcionais menos a do Lynx, que o
 // motor pede para cartucho comercial). Nenhuma BIOS vai no repo/APK:
 // 2600/5200/800 rodam com sistema livre embutido, 7800/Jaguar/ST idem.
 static final String[] biosFiles={"5200.rom","ATARIXL.ROM","ATARIBAS.ROM","ATARIOSA.ROM","ATARIOSB.ROM","7800 BIOS (U).rom","7800 BIOS (E).rom","lynxboot.img","jagboot.rom","tos.img"};
 static boolean biosName(String name){
  if(name==null)return false;
  for(String b:biosFiles)if(b.equalsIgnoreCase(name))return true;
  return false;
 }
 static String canonicalBios(String name){
  if(name!=null)for(String b:biosFiles)if(b.equalsIgnoreCase(name))return b;
  return name;
 }
 static String biosFor(int m){
  switch(m){
   case M5200:return "5200.rom";
   case M7800:return "7800 BIOS (U).rom";
   case M800:return "ATARIXL.ROM";
   case LYNX:return "lynxboot.img";
   case JAGUAR:return "jagboot.rom";
   case ST:return "tos.img";
   default:return "";
  }
 }
 static boolean biosRequired(int m){return m==LYNX;}
 static int byName(String name){
  String ext=Disc.ext(name);
  if(ext.equals("a26"))return M2600;
  if(ext.equals("a52"))return M5200;
  if(ext.equals("a78")||ext.equals("cdf"))return M7800;
  if(ext.equals("lnx")||ext.equals("lyx"))return LYNX;
  if(ext.equals("jag")||ext.equals("j64")||ext.equals("abs")||ext.equals("cof")||ext.equals("prg"))return JAGUAR;
  if(ext.equals("cue")||ext.equals("cdi")||ext.equals("chd"))return JAGUAR;
  if(ext.equals("st")||ext.equals("msa")||ext.equals("dim")||ext.equals("stx")||ext.equals("ipf"))return ST;
  if(ext.equals("atr")||ext.equals("xfd")||ext.equals("dcm")||ext.equals("cas")||ext.equals("atx")||ext.equals("car")||ext.equals("xex")||ext.equals("com"))return M800;
  return -1;
 }
 // Detecção com cabeçalho: extensão manda quando é específica; .bin/.rom/
 // .zip ambíguos caem nas assinaturas e, sem assinatura, no 2600 (o
 // comportamento de sempre da prateleira, save antigo intacto).
 static int detect(String name,byte[] h,long length){
  int byExt=byName(name);
  if(h!=null&&h.length>=16){
   String magic=new String(h,0,Math.min(16,h.length),java.nio.charset.StandardCharsets.ISO_8859_1);
   if(magic.startsWith("\1ATARI7800"))return M7800;
   if(magic.startsWith("LYNX"))return LYNX;
   if(magic.startsWith("CART"))return M800;
   if((h[0]&255)==0x96&&(h[1]&255)==0x02)return M800; // ATR
   if((h[0]&255)==0xff&&(h[1]&255)==0xff&&Disc.ext(name).matches("xex|com|bin|rom|zip"))return M800; // XEX
  }
  if(byExt>=0)return byExt;
  String ext=Disc.ext(name);
  if(ext.equals("zip")&&h!=null){
   // ZIP: procura extensões conhecidas nos nomes internos (cabeçalhos
   // locais guardam o nome em claro) sem descompactar nada.
   String text=new String(h,java.nio.charset.StandardCharsets.ISO_8859_1).toLowerCase(Locale.ROOT);
   if(text.contains(".a78"))return M7800;
   if(text.contains(".lnx"))return LYNX;
   if(text.contains(".a52"))return M5200;
   if(text.contains(".st")||text.contains(".msa"))return ST;
   if(text.contains(".atr")||text.contains(".xex")||text.contains(".car"))return M800;
   if(text.contains(".jag")||text.contains(".j64"))return JAGUAR;
   return M800;
  }
  return M2600;
 }
 static boolean keyboard(int m){return m==M800||m==ST||m==M5200;}
}
