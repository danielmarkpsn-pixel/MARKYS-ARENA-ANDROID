package com.markys.arena;
import java.io.*;
import java.util.zip.*;
public class BiosTest {
 static byte[] sample(int skip,int shortEntry,String prefix)throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(ZipOutputStream out=new ZipOutputStream(bytes)){
   for(int i=0;i<4;i++)if(i!=skip){
    out.putNextEntry(new ZipEntry(prefix+Bios.names[i]));
    out.write(new byte[i==shortEntry?1:131072]);out.closeEntry();
   }
  }
  return bytes.toByteArray();
 }
 public static void main(String[] args)throws IOException{
  byte[][] stored={null};
  Bios.Writer writer=data->stored[0]=data;
  byte[] valid=sample(-1,-1,"");
  Bios.install(valid,writer);assert stored[0]==valid;
  for(int i=0;i<4;i++)for(byte[] bad:new byte[][]{sample(i,-1,""),sample(-1,i,""),sample(-1,-1,"sub/"),new byte[4]}){
   try{Bios.install(bad,writer);throw new AssertionError();}catch(IOException expected){}
   assert stored[0]==valid;
  }
  // usa_2slt.bin inválido não derruba zip com sp-u2.sp1 válido.
  ByteArrayOutputStream extra=new ByteArrayOutputStream();
  try(ZipOutputStream out=new ZipOutputStream(extra)){
   for(int i=0;i<4;i++){out.putNextEntry(new ZipEntry(Bios.names[i]));out.write(new byte[131072]);out.closeEntry();}
   out.putNextEntry(new ZipEntry(Bios.names[5]));out.write(new byte[10]);out.closeEntry();
  }
  byte[] withAlias=extra.toByteArray();
  Bios.install(withAlias,writer);assert stored[0]==withAlias;
  try{Bios.europe(new File("nao-existe-neogeo.zip"));throw new AssertionError();}
  catch(IOException expected){assert expected.getMessage().contains("Neo Geo");}
  try{Bios.ps1(null);throw new AssertionError();}catch(IOException expected){}
  // AES/CD: zip com ROM dentro entra; sem ROM ou nome errado, não.
  ByteArrayOutputStream aes=new ByteArrayOutputStream();
  try(ZipOutputStream out=new ZipOutputStream(aes)){out.putNextEntry(new ZipEntry("sp-e.sp1"));out.write(new byte[131072]);out.closeEntry();}
  Bios.installNamed("aes.zip",aes.toByteArray(),writer);assert stored[0].length==aes.size();
  Bios.installNamed("neogeo.zip",valid,writer);assert stored[0]==valid;
  for(String badName:new String[]{"neocdz.zip","outra.zip"}){
   try{Bios.installNamed(badName,new byte[4],writer);throw new AssertionError();}catch(IOException expected){}
  }
  assert Identity.accepts(11,"aes.zip")&&Identity.accepts(11,"neocdz.zip")&&!Identity.accepts(11,"jogo.zip");
  // PS2: só dump de 4 MiB entra; tamanho errado não vincula.
  assert Bios.ps2(new byte[4194304]).length==4194304;
  for(int bad:new int[]{0,524288,4194303,4194305})try{Bios.ps2(new byte[bad]);throw new AssertionError();}catch(IOException expected){}
  try{Bios.ps2(null);throw new AssertionError();}catch(IOException expected){}
  System.out.println("MVS archive structure + preservation + PS2 BIOS size OK");
 }
}
