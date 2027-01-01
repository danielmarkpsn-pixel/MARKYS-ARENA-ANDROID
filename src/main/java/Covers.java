package com.markys.arena;
import android.graphics.*;
import android.net.Uri;
import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

final class Covers {
 static final ExecutorService queue=Executors.newSingleThreadExecutor();
 static final Set<Integer> active=ConcurrentHashMap.newKeySet();
 static byte[] get(String url,int limit)throws IOException{
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(6000);c.setReadTimeout(10000);
  c.setRequestProperty("User-Agent","MarkysArenaLab/1.0.6");
  try{
   if(c.getResponseCode()!=200||c.getContentLength()>limit)throw new IOException();
   try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] buffer=new byte[16384];int n;
    while((n=in.read(buffer))!=-1){if(out.size()+n>limit)throw new IOException();out.write(buffer,0,n);}
    return out.toByteArray();
   }
  }finally{c.disconnect();}
 }
 static File folder(Main m,int id){return new File(m.getFilesDir(),"covers-"+id);}
 static File file(Main m,int id,String name){
  return new File(folder(m,id),UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8))+".jpg");
 }
 static String local(Main m,int id,String name){
  String own=m.prefs.getString("art."+Folders.stem(name).toLowerCase(Locale.ROOT),null);
  if(own!=null)return own;
  File f=file(m,id,name);return f.isFile()?Uri.fromFile(f).toString():null;
 }
 static void cache(File f,byte[] data)throws IOException{
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
  BitmapFactory.decodeByteArray(data,0,data.length,o);
  int edge=Math.max(o.outWidth,o.outHeight);
  if(edge>6000||Math.min(o.outWidth,o.outHeight)<24)throw new IOException();
  o.inJustDecodeBounds=false;o.inSampleSize=1;while(edge/o.inSampleSize>640)o.inSampleSize*=2;
  Bitmap b=BitmapFactory.decodeByteArray(data,0,data.length,o);if(b==null)throw new IOException();
  File tmp=new File(f+".part");
  try{
   try(FileOutputStream out=new FileOutputStream(tmp)){if(!b.compress(Bitmap.CompressFormat.JPEG,88,out))throw new IOException();}
   if(!tmp.renameTo(f))throw new IOException();
  }finally{b.recycle();tmp.delete();}
 }
 static void fetch(Main m,int id,boolean manual){
  if(!manual&&!m.prefs.getBoolean("autoArt."+id,true))return;
  if(!active.add(id)){if(manual)m.msg("Busca em andamento");return;}
  if(manual)m.msg("Buscando capas no Libretro…");
  queue.execute(()->{
   int saved=0,missing=0,errors=0;
   try{
    ArtIndex catalog=null;folder(m,id).mkdirs();
    for(String key:m.files()){
     if(m.isDestroyed()||(!manual&&!m.prefs.getBoolean("autoArt."+id,true)))break;
     String value=m.prefs.getString(key,"");if(!value.startsWith(id+":"))continue;
     String name=value.substring(value.indexOf(':')+1);
     if(local(m,id,name)!=null)continue;
     String base=ArtIndex.base(id);
     if(catalog==null){
      try(InputStream stream=new java.util.zip.GZIPInputStream(m.getAssets().open("box/"+id+".gz"));ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
       byte[] buf=new byte[16384];int len;while((len=stream.read(buf))!=-1)bytes.write(buf,0,len);
       catalog=new ArtIndex(bytes.toString("UTF-8"));
      }catch(IOException bad){catalog=new ArtIndex(new String(get(base,12582912),"UTF-8"));}
     }
     String match=catalog.find(Folders.stem(name),m.prefs.getInt("regionArt."+id,0));
     if(match==null){missing++;continue;}
     try{cache(file(m,id,name),get(base+match,5242880));saved++;}
     catch(IOException ex){
      String repo=ArtIndex.systems[id].replace(" ","_");
      try{cache(file(m,id,name),get("https://raw.githubusercontent.com/libretro-thumbnails/"+repo+"/master/Named_Boxarts/"+match,5242880));saved++;}
      catch(IOException failed){errors++;if(errors>=4&&saved==0&&failed instanceof java.net.UnknownHostException)break;}
     }
     Thread.sleep(500);
    }
   }catch(Exception ex){errors++;}
   finally{
    active.remove(id);
    String status=saved+" novas  •  "+missing+" sem correspondência  •  "+errors+" falhas";
    m.prefs.edit().putString("lastArt."+id,status).apply();
    boolean update=saved>0||manual||m.browsing;
    m.runOnUiThread(()->{
     if(m.isDestroyed())return;
     if(manual)m.msg(status);
     if(update&&m.page==3&&m.selected==id&&m.arcade==null&&m.table==null&&m.board==null)m.show(3);
    });
   }
  });
 }
}
