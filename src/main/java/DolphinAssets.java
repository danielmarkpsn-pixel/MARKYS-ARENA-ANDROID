package com.markys.arena;
import java.io.*;
import java.util.zip.*;
final class DolphinAssets {
 static void prepare(File folder,InputStream source)throws IOException{
  prepare(folder,source,null);
 }
 static void prepare(File folder,InputStream source,InputStream patch)throws IOException{
  File ready=new File(folder,patch==null?".sys-5eb964ba":".sys-mmjr107");
  File other=new File(folder,patch==null?".sys-mmjr107":".sys-5eb964ba");
  try(InputStream edits=patch;ZipInputStream in=new ZipInputStream(new BufferedInputStream(source))){
   if(ready.isFile())return;
   if(other.exists()&&!other.delete())throw new IOException();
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
   if(total!=6114346)throw new IOException();
   if(edits!=null){
    BufferedReader reader=new BufferedReader(new InputStreamReader(edits,"UTF-8"));
    for(String row;(row=reader.readLine())!=null;){
     String[] fields=row.split(" ");
     if(fields.length!=4||!fields[0].matches("[A-Z0-9]{1,16}"))throw new IOException();
     File file=new File(root,"GameSettings/"+fields[0]+".ini");
     java.nio.file.Path path=file.toPath();
     java.util.List<String> lines=java.nio.file.Files.readAllLines(path);
     String section="["+fields[1]+"]",line=fields[2]+" = "+fields[3];
     int start=lines.indexOf(section);
     if(start<0){start=lines.size();lines.add(section);}
     boolean found=false;
     for(int i=start+1;i<lines.size();i++){
      String l=lines.get(i).trim();if(l.startsWith("["))break;
      if(l.contains("=")&&l.substring(0,l.indexOf('=')).trim().equalsIgnoreCase(fields[2])){
       lines.set(i,line);found=true;
      }
     }
     if(!found)lines.add(start+1,line);
     java.nio.file.Files.write(path,lines);
    }
   }
   if(!ready.createNewFile())throw new IOException();
  }
 }
}
