package com.markys.arena;
import java.io.*;
import java.util.zip.*;
final class DolphinAssets {
 static void prepare(File folder,InputStream source)throws IOException{
  File ready=new File(folder,".sys-5eb964ba");
  if(ready.isFile()){if(source!=null)source.close();return;}
  try(ZipInputStream in=new ZipInputStream(new BufferedInputStream(source))){
   String root=new File(folder,"dolphin-emu/Sys").getCanonicalPath()+File.separator;
   byte[] bytes=new byte[32768];int total=0,entries=0;
   for(ZipEntry entry;(entry=in.getNextEntry())!=null;){
    if(++entries>4096)throw new IOException("Pacote de sistema inválido");
    if(entry.isDirectory()||entry.getName().equals("dolphin-emu/license.txt"))continue;
    File file=new File(folder,entry.getName());
    if(!file.getCanonicalPath().startsWith(root))throw new IOException();
    File dir=file.getParentFile();
    if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
    try(OutputStream out=new BufferedOutputStream(new FileOutputStream(file))){
     int n;while((n=in.read(bytes))!=-1){
      total+=n;if(total>16*1024*1024)throw new IOException();
      out.write(bytes,0,n);
     }
    }
   }
   if(total!=6114346||!ready.createNewFile())throw new IOException();
  }
 }
}
