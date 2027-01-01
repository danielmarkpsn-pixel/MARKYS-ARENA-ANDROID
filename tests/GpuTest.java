package com.markys.arena;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
class GpuTest {
 static void delete(File f){if(f.isDirectory())for(File c:f.listFiles())delete(c);f.delete();}
 public static void main(String[] args)throws Exception{
  for(int id:new int[]{3,4,7}){
   for(Multi.Key key:Multi.layout(id))assert Multi.mask(Multi.layout(id),key.x,key.y)==key.mask;
   byte[] h=new byte[34816];long length=8L*1024*Disc.MB;
   DiscTest.invalid(id,"iso",h,length);
   if(id==7)System.arraycopy("CD001".getBytes("US-ASCII"),0,h,32769,5);
   else ByteBuffer.wrap(h).putInt(id==3?28:24,id==3?0xc2339f3d:0x5d1c9ea3);
   Disc.validate(id,"iso",h,length);DiscTest.invalid(id,"iso",h,11L*1024*Disc.MB);
  }
  File ready=Files.createTempDirectory("arena-ready").toFile();
  try{
   assert new File(ready,".sys-5eb964ba").createNewFile();
   boolean[] closed={false};
   DolphinAssets.prepare(ready,new ByteArrayInputStream(new byte[0]){
    public void close(){closed[0]=true;}
   });
   assert closed[0];
  }finally{delete(ready);}
  File temp=Files.createTempDirectory("arena-gpu").toFile();
  try{
   for(int pass=0;pass<2;pass++)DolphinAssets.prepare(temp,new FileInputStream("src/main/assets/dolphin-sys.zip"));
   assert new File(temp,"dolphin-emu/Sys/GC/dsp_coef.bin").length()==4096;
   Path dd=new File(temp,"dolphin-emu/Sys/GameSettings/DD2.ini").toPath();byte[] before=Files.readAllBytes(dd);
   DolphinAssets.prepare(temp,new FileInputStream("src/main/assets/dolphin-sys.zip"),new FileInputStream("src/main/assets/mmjr.profile"));
   assert new String(Files.readAllBytes(dd),"UTF-8").contains("ForceTextureFiltering = False");
   for(String row:Files.readAllLines(Paths.get("src/main/assets/mmjr.profile"))){String[] f=row.split(" ");assert Files.readAllLines(dd.resolveSibling(f[0]+".ini")).contains(f[2]+" = "+f[3]);}
   DolphinAssets.prepare(temp,new FileInputStream("src/main/assets/dolphin-sys.zip"));assert java.util.Arrays.equals(before,Files.readAllBytes(dd));
  }finally{delete(temp);}
  System.out.println("Dolphin Sys + large discs + GPU controls OK");
 }
}
