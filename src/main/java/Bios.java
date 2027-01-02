package com.markys.arena;
import java.io.*;
import java.util.zip.*;
final class Bios {
 static final String[] names={"sp-u2.sp1","000-lo.lo","sfix.sfix","sm1.sm1","sp-s2.sp1","usa_2slt.bin"};
 interface Writer {void save(byte[] data)throws IOException;}
 static byte[] ps1(byte[] input)throws IOException{
  if(input==null)throw new IOException("Arquivo de BIOS vazio ou ilegível");
  if(input.length!=524288){
   try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(input))){
    ZipEntry item=zip.getNextEntry();
    if(item==null||!item.getName().toLowerCase(java.util.Locale.ROOT).matches("scph[0-9]{4}\\.bin"))throw new IOException();
    byte[] bin=new byte[524288];new DataInputStream(zip).readFully(bin);
    if(zip.read()!=-1||zip.getNextEntry()!=null)throw new IOException();
    input=bin;
   }
  }
  // Qualquer região (SCPH5500/5501/5502…): 512 KiB é a assinatura;
  // o núcleo escolhe a BIOS pelo nome em platform-5 (pcsx_rearmed_bios=auto).
  if(input.length!=524288)throw new IOException();
  return input;
 }
 // PS2: dump de BIOS do próprio usuário, 4 MiB. Sem BIOS no repo/APK;
 // o núcleo (armsx2_bios=auto) escolhe a primeira imagem válida em
 // <system>/pcsx2/bios — aqui só barra arquivo errado antes de vincular.
 static byte[] ps2(byte[] input)throws IOException{
  if(input==null||input.length!=4194304)throw new IOException("BIOS de PS2 deve ter 4 MiB");
  return input;
 }
 static void install(byte[] data,Writer writer)throws IOException {
  boolean[] found=new boolean[names.length];
  byte[] alias=null;
  int total=0,entries=0;
  byte[] buf=new byte[8192];
  try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(data))){
   ZipEntry e;
   while((e=zip.getNextEntry())!=null){
    if(++entries>512)throw new IOException();
    ByteArrayOutputStream old=names[5].equals(e.getName())?new ByteArrayOutputStream():null;
    int size=0,n;
    while((n=zip.read(buf))!=-1){
     if(old!=null)old.write(buf,0,n);
     total+=n;size+=n;
     if(total>32*1024*1024)throw new IOException();
    }
    for(int i=0;i<names.length;i++)if(names[i].equals(e.getName())){
     // usa_2slt.bin é só alternativa: tamanho/CRC errados não invalidam um zip válido.
     if(i==5){
      if(size==131072&&e.getCrc()==0xe72943deL){alias=old.toByteArray();found[i]=true;}
      continue;
     }
     if(found[i]||size!=131072)throw new IOException(names[i]);
     found[i]=true;
    }
   }
  }
  if(!found[0]&&!found[4]&&!found[5])throw new IOException("MVS");
  for(int i=1;i<=3;i++)if(!found[i])throw new IOException(names[i]);
  if(!found[0]&&alias!=null){
   ByteArrayOutputStream normalized=new ByteArrayOutputStream();
   try(ZipOutputStream out=new ZipOutputStream(normalized);
       ZipInputStream in=new ZipInputStream(new ByteArrayInputStream(data))){
    out.putNextEntry(new ZipEntry(names[0]));out.write(alias);out.closeEntry();
    ZipEntry entry;
    while((entry=in.getNextEntry())!=null){
     for(int i=1;i<=3;i++)if(names[i].equals(entry.getName())){
      out.putNextEntry(new ZipEntry(names[i]));
      int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
      out.closeEntry();
     }
    }
   }
   data=normalized.toByteArray();
  }
  writer.save(data);
 }
 // aes.zip/neocd.zip/neocdz.zip: zip legível com ROM dentro; o núcleo
 // confere o conteúdo na abertura. Sem BIOS no repo: arquivo do usuário.
 static void installNamed(String name,byte[] data,Writer writer)throws IOException{
  if(name==null||data==null)throw new IOException();
  String low=name.toLowerCase(java.util.Locale.ROOT);
  if(low.equals("neogeo.zip")){install(data,writer);return;}
  if(!low.equals("aes.zip")&&!low.equals("neocd.zip")&&!low.equals("neocdz.zip"))throw new IOException(name);
  int entries=0;long total=0;boolean rom=false;byte[] buf=new byte[8192];
  try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(data))){
   ZipEntry e;
   while((e=zip.getNextEntry())!=null){
    if(++entries>512)throw new IOException();
    String en=e.getName().toLowerCase(java.util.Locale.ROOT);
    if(en.endsWith(".bin")||en.endsWith(".rom")||en.endsWith(".sp1"))rom=true;
    int n;while((n=zip.read(buf))!=-1){total+=n;if(total>32*1024*1024)throw new IOException();}
   }
  }
  if(!rom||entries==0)throw new IOException(name);
  writer.save(data);
 }
 static boolean europe(File file)throws IOException{
  if(file==null||!file.isFile())throw new IOException("BIOS do Neo Geo não encontrada. Vincule o neogeo.zip de novo.");
  try(ZipFile z=new ZipFile(file)){
   return z.getEntry(names[0])==null&&z.getEntry(names[4])!=null;
  }
 }
}
