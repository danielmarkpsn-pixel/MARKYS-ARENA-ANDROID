package com.markys.arena;
public class AtariTest{
 public static void main(String[] args)throws Exception{
  // Extensão específica manda.
  assert Atari.byName("jogo.a26")==Atari.M2600;
  assert Atari.byName("jogo.a52")==Atari.M5200;
  assert Atari.byName("jogo.a78")==Atari.M7800;
  assert Atari.byName("disco.atr")==Atari.M800;
  assert Atari.byName("prog.xex")==Atari.M800;
  assert Atari.byName("jogo.lnx")==Atari.LYNX;
  assert Atari.byName("jogo.jag")==Atari.JAGUAR;
  assert Atari.byName("jogo.j64")==Atari.JAGUAR;
  assert Atari.byName("disco.st")==Atari.ST;
  assert Atari.byName("disco.msa")==Atari.ST;
  assert Atari.byName("jogo.bin")==-1;
  // Cabeçalho vence extensão ambígua.
  byte[] h=new byte[8192];
  System.arraycopy("\1ATARI7800".getBytes("ISO-8859-1"),0,h,0,10);
  assert Atari.detect("jogo.bin",h,32768)==Atari.M7800;
  java.util.Arrays.fill(h,(byte)0);System.arraycopy("LYNX".getBytes("ISO-8859-1"),0,h,0,4);
  assert Atari.detect("jogo.bin",h,131072)==Atari.LYNX;
  java.util.Arrays.fill(h,(byte)0);h[0]=(byte)0x96;h[1]=0x02;
  assert Atari.detect("disco.bin",h,92160)==Atari.M800;
  java.util.Arrays.fill(h,(byte)0);System.arraycopy("CART".getBytes("ISO-8859-1"),0,h,0,4);
  assert Atari.detect("cart.rom",h,16384)==Atari.M800;
  // Sem assinatura, .bin segue 2600 (save antigo intacto).
  java.util.Arrays.fill(h,(byte)0);
  assert Atari.detect("jogo.bin",h,4096)==Atari.M2600;
  assert Atari.detect("jogo.a26",h,4096)==Atari.M2600;
  // ZIP pelo nome interno.
  java.util.Arrays.fill(h,(byte)0);
  byte[] zipHead="PK\3\4 jogo.a78".getBytes("ISO-8859-1");System.arraycopy(zipHead,0,h,0,zipHead.length);
  assert Atari.detect("jogo.zip",h,32768)==Atari.M7800;
  // BIOS: nomes e caixa canônica.
  assert Atari.biosName("lynxboot.img")&&Atari.biosName("LYNXBOOT.IMG");
  assert Atari.biosName("5200.rom")&&Atari.biosName("tos.img");
  assert !Atari.biosName("neogeo.zip");
  assert Atari.canonicalBios("atarixl.rom").equals("ATARIXL.ROM");
  assert Atari.biosRequired(Atari.LYNX)&&!Atari.biosRequired(Atari.M800);
  // Formatos aceitos na prateleira única.
  for(String ext:new String[]{"a26","a52","a78","atr","xex","lnx","jag","j64","st","msa","bin","rom","zip","cue","chd"})
   assert Disc.supported(10,"jogo."+ext):ext;
  assert !Disc.supported(10,"jogo.gba");
  Disc.validate(10,"a78",new byte[8192],32768);
  Disc.validate(10,"lnx",new byte[8192],131072);
  // Controles por máquina: Jaguar tem keypad, Lynx tem OPT, 2600 um botão.
  assert Multi.layoutAtari(Atari.JAGUAR).length>=10;
  assert Multi.layoutAtari(Atari.LYNX).length==6;
  assert Multi.layoutAtari(Atari.M2600).length==3;
  assert DeckPlan.keys(10,true,false,Atari.JAGUAR).length>=8;
  assert Identity.title[10].equals("Atari");
  assert Identity.hasBios(10)&&Identity.accepts(10,"lynxboot.img");
  System.out.println("Atari único: 7 máquinas, detecção, BIOS e controles OK");
 }
}
