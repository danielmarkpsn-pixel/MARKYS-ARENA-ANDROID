package com.markys.arena;
class ArtTest {
 public static void main(String[] args)throws Exception{
  ArtIndex a=new ArtIndex("href=\"Teste%20%28USA%29.png\" href=\"Teste%20%28Europe%29.png\" href=\"Solo.png\" href=\"https://example.com/Bad.png\"");
  assert a.find("Teste",0).contains("USA");
  assert a.find("Teste (Europe)",0).contains("Europe");
  assert a.find("Teste (Japan)",0)==null;
  assert a.find("Teste",2)==null;
  assert a.find("Sólo",1).equals("Solo.png");
  assert a.find("Teste (U) [!]",0).contains("USA");assert a.find("Teste (Europe) (Rev 1)",0).contains("Europe");
  assert a.find("Bad",0)==null;
  for(int id=0;id<args.length;id++){
   ArtIndex index=new ArtIndex(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[id])),"UTF-8"));
   assert index.full.size()>100;
   if(id==4)assert index.find("Mario Kart Wii",0).contains("USA");
  }
  System.out.println("Art matching OK, online catalog snapshots: "+args.length);
 }
}
