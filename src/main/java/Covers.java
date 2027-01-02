package com.markys.arena;
import android.content.*;
import android.graphics.*;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.util.LruCache;
import android.widget.ImageView;
import java.net.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.*;

final class Covers {
 static final ExecutorService queue=Executors.newSingleThreadExecutor();
 static final ExecutorService decode=Executors.newFixedThreadPool(3);
 static final Set<Integer> active=ConcurrentHashMap.newKeySet();
 // Existência em memória: local() roda na thread principal por tile da grade.
 static final Set<String> known=ConcurrentHashMap.newKeySet(),absent=ConcurrentHashMap.newKeySet();
 // Teto de bitmaps decodificados; sem isso cada rebuild da coleção redecodifica tudo.
 static final LruCache<String,Bitmap> memory=new LruCache<String,Bitmap>(12*1024*1024){
  protected int sizeOf(String key,Bitmap bitmap){return bitmap.getByteCount();}
 };
 static final long DISK_LIMIT=256L*1024*1024,MISS_TTL=30L*24*3600*1000,FAIL_TTL=24L*3600*1000;

 static final class Http extends IOException{
  final int code;Http(int code){super("HTTP "+code);this.code=code;}
 }
 static byte[] get(String url,int limit)throws IOException{
  for(int attempt=0;;attempt++){
   try{return once(url,limit);}
   catch(Http e){
    // Só repete resposta rápida transitória; timeout cai pro espelho sem dobrar a espera.
    if(attempt>0||e.code!=429&&e.code<500)throw e;
    try{Thread.sleep(600);}
    catch(InterruptedException x){Thread.currentThread().interrupt();throw e;}
   }
  }
 }
 static byte[] once(String url,int limit)throws IOException{
  String target=url;
  for(int hop=0;hop<=3;hop++){
   HttpURLConnection c=(HttpURLConnection)new URL(target).openConnection();
   c.setInstanceFollowRedirects(false);c.setConnectTimeout(4000);c.setReadTimeout(8000);
   c.setRequestProperty("User-Agent","MarkysArenaLab/1.0.9");
   try{
    int code=c.getResponseCode();
    if(code>=300&&code<400){
     String next=c.getHeaderField("Location");
     if(next==null||hop==3)throw new Http(code);
     URL resolved=new URL(new URL(target),next);
     if(!"https".equals(resolved.getProtocol()))throw new Http(code);
     target=resolved.toString();continue;
    }
    if(code!=200)throw new Http(code);
    if(c.getContentLength()>limit)throw new IOException("Arquivo grande demais");
    try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
     byte[] buffer=new byte[16384];int n;
     while((n=in.read(buffer))!=-1){if(out.size()+n>limit)throw new IOException("Arquivo grande demais");out.write(buffer,0,n);}
     return out.toByteArray();
    }
   }finally{c.disconnect();}
  }
  throw new IOException();
 }
 static String describe(Exception ex){
  if(ex instanceof UnknownHostException)return "sem internet (confira a conexão)";
  if(ex instanceof SocketTimeoutException)return "tempo esgotado (rede lenta)";
  if(ex instanceof Http)return ((Http)ex).code==404?"capa não encontrada no servidor":"servidor respondeu "+((Http)ex).code;
  if(ex instanceof ConnectException)return "sem conexão com o servidor";
  return "falha de rede ou arquivo inválido";
 }
 static boolean metered(Main m){
  try{
   ConnectivityManager cm=(ConnectivityManager)m.getSystemService(Context.CONNECTIVITY_SERVICE);
   return cm!=null&&cm.isActiveNetworkMetered();
  }catch(RuntimeException e){return false;}
 }
 static File folder(Main m,int id){return new File(m.getFilesDir(),"covers-"+id);}
 static File file(Main m,int id,String name){
  return new File(folder(m,id),UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8))+".jpg");
 }
 static String key(File f){return f.getParentFile().getName()+"/"+f.getName();}
 static String local(Main m,int id,String name){
  String own=m.prefs.getString("art."+Folders.stem(name).toLowerCase(Locale.ROOT),null);
  if(own!=null)return own;
  File f=file(m,id,name);String k=key(f);
  if(known.contains(k))return Uri.fromFile(f).toString();
  if(absent.contains(k))return null;
  if(f.isFile()){known.add(k);return Uri.fromFile(f).toString();}
  absent.add(k);return null;
 }
 static void forget(int id){
  String prefix="covers-"+id+"/";
  known.removeIf(k->k.startsWith(prefix));
  absent.removeIf(k->k.startsWith(prefix));
  memory.evictAll();
 }
 // Carrega capa com cache limitado e token anti-troca; gancho: Main.loadCover delega aqui.
 static void load(ImageView view,String art){
  view.setTag(art);
  Bitmap cached=memory.get(art);
  if(cached!=null){view.setImageBitmap(cached);return;}
  Context ctx=view.getContext().getApplicationContext();
  WeakReference<ImageView> ref=new WeakReference<>(view);
  decode.execute(()->{
   Bitmap bitmap=memory.get(art);
   if(bitmap==null){
    try{
     Uri uri=Uri.parse(art);
     BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
     try(InputStream in=ctx.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}
     opt.inJustDecodeBounds=false;opt.inSampleSize=1;
     while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>384)opt.inSampleSize*=2;
     try(InputStream in=ctx.getContentResolver().openInputStream(uri)){
      bitmap=BitmapFactory.decodeStream(in,null,opt);
     }
     if(bitmap!=null)memory.put(art,bitmap);
    }catch(Exception ignored){}
   }
   if(bitmap==null)return;
   ImageView target=ref.get();if(target==null)return;
   Bitmap ready=bitmap;
   target.post(()->{if(art.equals(target.getTag()))target.setImageBitmap(ready);});
  });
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
   known.add(key(f));absent.remove(key(f));
  }finally{b.recycle();tmp.delete();}
 }
 static boolean fresh(File marker,long ttl){
  return marker.isFile()&&System.currentTimeMillis()-marker.lastModified()<ttl;
 }
 static void mark(File f,String suffix){
  try{
   File marker=new File(f.getPath()+suffix);
   if(!marker.createNewFile())marker.setLastModified(System.currentTimeMillis());
  }catch(IOException ignored){}
 }
 static void unmark(File f){
  new File(f.getPath()+".miss").delete();
  new File(f.getPath()+".fail").delete();
 }
 // Teto de disco das capas baixadas (rebaixáveis); apaga as mais antigas.
 static void prune(Main m){
  try{
   ArrayList<File> files=new ArrayList<>();long total=0;
   File[] dirs=m.getFilesDir().listFiles();if(dirs==null)return;
   for(File dir:dirs)if(dir.isDirectory()&&dir.getName().startsWith("covers-")){
    File[] items=dir.listFiles();if(items==null)continue;
    for(File f:items)if(f.getName().endsWith(".jpg")){files.add(f);total+=f.length();}
   }
   if(total<=DISK_LIMIT)return;
   files.sort(Comparator.comparingLong(File::lastModified));
   for(File f:files){
    if(total<=DISK_LIMIT)break;
    long size=f.length();
    if(f.delete()){total-=size;known.remove(key(f));absent.add(key(f));}
   }
  }catch(RuntimeException ignored){}
 }
 static void fetch(Main m,int id,boolean manual){
  if(!manual&&!m.prefs.getBoolean("autoArt."+id,true))return;
  if(!manual&&metered(m)){
   m.prefs.edit().putString("lastArt."+id,"Busca automática pausada em dados móveis • toque em Buscar capas").apply();
   return;
  }
  if(!active.add(id)){if(manual)m.msg("Busca em andamento");return;}
  if(manual)m.msg("Buscando capas no catálogo…");
  queue.execute(()->{
   int identified=0,saved=0,unmatched=0,errors=0,skipped=0,consecutive=0,seen=0;
   String reason=null;boolean paused=false;
   try{
    FileArt index=null;ArtIndex catalog=null;ArtIndex[] atariCatalogs=null;folder(m,id).mkdirs();
    int region=Math.max(0,Math.min(4,m.prefs.getInt("regionArt."+id,0)));
    for(String key:m.files()){
     if(m.isDestroyed()||(!manual&&!m.prefs.getBoolean("autoArt."+id,true)))break;
     if(!manual&&++seen%25==0&&metered(m)){reason="dados móveis";paused=true;break;}
     String value=m.prefs.getString(key,"");if(!value.startsWith(id+":"))continue;
     String name=value.substring(value.indexOf(':')+1);
     if(local(m,id,name)!=null)continue;
     File dest=file(m,id,name);
     // Sem correspondência/falha recentes não repetem rede a cada abertura do app.
     if(!manual&&(fresh(new File(dest.getPath()+".miss"),MISS_TTL)||
                  fresh(new File(dest.getPath()+".fail"),FAIL_TTL))){skipped++;continue;}
     String base=ArtIndex.base(id);
     if(catalog==null&&id!=10){
      try(InputStream stream=new java.util.zip.GZIPInputStream(m.getAssets().open("box/"+id+".gz"));ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
       byte[] buf=new byte[16384];int len;while((len=stream.read(buf))!=-1)bytes.write(buf,0,len);
       catalog=new ArtIndex(bytes.toString("UTF-8"));
      }catch(IOException bad){catalog=new ArtIndex(new String(get(base,12582912),"UTF-8"));}
      if(id==7||id==3||id==4)catalog.loadCodes(m.getAssets().open("box/serials.gz"));
     }
     if(id==10&&atariCatalogs==null){
      atariCatalogs=new ArtIndex[Atari.machine.length];
      for(int machine=0;machine<atariCatalogs.length;machine++){
       try(InputStream stream=new java.util.zip.GZIPInputStream(m.getAssets().open(ArtIndex.atariBox(machine)));ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
        byte[] buf=new byte[16384];int len;while((len=stream.read(buf))!=-1)bytes.write(buf,0,len);
        atariCatalogs[machine]=new ArtIndex(bytes.toString("UTF-8"));
       }catch(IOException bad){atariCatalogs[machine]=new ArtIndex(new String(get(ArtIndex.atariBase(machine),12582912),"UTF-8"));}
      }
     }
     String match=null;
     {
      if(index==null)index=new FileArt(m.getAssets().open("identify/"+id+".gz"));
      index.disc=null;
      try(InputStream rom=m.getContentResolver().openInputStream(Uri.parse(key))){
       if(rom!=null)match=index.identify(id,rom);
      }catch(IOException|SecurityException ignored){}
      if(index.disc!=null){
       if(match==null&&catalog!=null)match=catalog.resolve(id,index.disc,region);
       if(match==null)try{
        cache(dest,get(index.gameTdb(),5242880));saved++;identified++;consecutive=0;unmark(dest);
        Thread.sleep(200);continue;
       }catch(IOException ignored){}
      }
     }
     int atariMachine=id==10?Math.max(0,Atari.byName(name)):0;
     if(match!=null)identified++;
     else if(m.prefs.getBoolean("nameFallback."+id,true)){
      if(id==10){
       // Máquina do arquivo primeiro; depois as outras, sem trocar capa
       // de jogo homônimo de outra máquina quando a certa já casou.
       match=atariCatalogs[atariMachine].resolve(id,Folders.stem(name),region);
       for(int machine=0;match==null&&machine<atariCatalogs.length;machine++)
        if(machine!=atariMachine){match=atariCatalogs[machine].resolve(id,Folders.stem(name),region);if(match!=null)atariMachine=machine;}
      }else match=catalog.resolve(id,Folders.stem(name),region);
     }
     if(match==null){unmatched++;mark(dest,".miss");continue;}
     String matchBase=id==10?ArtIndex.atariBase(atariMachine):base;
     try{cache(dest,get(matchBase+match,5242880));saved++;consecutive=0;unmark(dest);}
     catch(IOException ex){
      boolean done=false;
      // Sem DNS o espelho também falha: não dobra a espera.
      if(!(ex instanceof UnknownHostException)){
       String repo=(id==10?ArtIndex.atariSystems[atariMachine]:ArtIndex.systems[id]).replace(" ","_");
       try{cache(dest,get("https://raw.githubusercontent.com/libretro-thumbnails/"+repo+"/master/Named_Boxarts/"+match,5242880));saved++;consecutive=0;unmark(dest);done=true;}
       catch(IOException failed){ex=failed;}
      }
      if(!done){
       errors++;reason=describe(ex);mark(dest,".fail");
       // Disjuntor: rede fora não pode travar a fila por dezenas de minutos.
       if(++consecutive>=4){paused=true;break;}
      }
     }
     Thread.sleep(200);
    }
   }catch(InterruptedException ex){Thread.currentThread().interrupt();errors++;reason="busca interrompida";}
   catch(Exception ex){errors++;reason=describe(ex);}
   finally{
    prune(m);
    active.remove(id);
    String status=identified+" identificados pelo arquivo  •  "+saved+" novas  •  "+unmatched+" sem correspondência  •  "+errors+" falhas";
    if(skipped>0)status+="  •  "+skipped+" aguardando nova tentativa";
    if(reason!=null&&errors>0)status+="  •  "+reason;
    else if(paused&&reason!=null)status+="  •  pausado: "+reason;
    m.prefs.edit().putString("lastArt."+id,status).apply();
    boolean update=saved>0||manual||m.browsing;
    final String shown=status;
    m.runOnUiThread(()->{
     if(m.isDestroyed())return;
     if(manual)m.msg(shown);
     if(update&&m.page==3&&m.selected==id&&m.arcade==null&&m.table==null&&m.board==null)m.show(3);
    });
   }
  });
 }
}
