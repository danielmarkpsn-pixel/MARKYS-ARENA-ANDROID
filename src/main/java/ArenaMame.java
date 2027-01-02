package com.markys.arena;
import android.graphics.*;
import android.media.*;
import android.view.*;
import java.io.*;
import java.nio.ByteBuffer;
// Contrato JNI do motor arcade direto: o pacote com.seleuco.mame4droid e os
// nomes das bibliotecas nativas são exigência binária da biblioteca original
// (símbolos JNI compilados) e não podem ser renomeados sem recompilar o
// motor. É nome interno de código, nunca exibido na interface; o crédito e a
// licença ficam em Consoles > Créditos e licenças. Ver THIRD-PARTY.md.
import com.seleuco.mame4droid.Emulator;

public final class ArenaMame extends Nes implements Emulator.Sink {
 private Bitmap image;
 private final Rect dst=new Rect();
 private final Paint scale=new Paint();
 private AudioTrack track;
 private boolean suspended;
 private volatile boolean live;
 private static final int[] bits={14,12,9,8,0,4,2,6,13,15,10,11};
 void play(){
  try{mount();}
  catch(Exception|LinkageError e){android.util.Log.e("Arena","MAME",e);note("Falha ao iniciar o arcade direto. Confira o ZIP do conjunto 0.139 com o nome curto original.");}
  finally{
   live=false;
   if(staged!=null)staged.delete();
   runOnUiThread(this::finish);
  }
 }
 // Pasta de dados do arcade direto com nome da Arena. Instalações anteriores
 // usavam "mame4droid": migra sem órfã — renomeia a pasta inteira quando a
 // nova não existe; se as duas existem, move só o que falta (cfg, nvram, hi,
 // sta etc.) sem sobrescrever save nenhum e apaga as pastas antigas vazias.
 // Arquivo em conflito fica na pasta antiga, intacto, em vez de ser apagado.
 static File home(File folder)throws IOException{
  File home=new File(folder,"arena-arcade"),old=new File(folder,"mame4droid");
  if(old.isDirectory()&&!home.exists())old.renameTo(home);
  if(old.isDirectory()&&home.isDirectory())merge(old,home);
  return home;
 }
 private static void merge(File from,File to)throws IOException{
  File[] items=from.listFiles();if(items==null)return;
  for(File item:items){
   File dest=new File(to,item.getName());
   if(item.isDirectory()){
    if(!dest.isDirectory()&&!dest.mkdirs())throw new IOException();
    merge(item,dest);
   }else if(!dest.exists()&&!item.renameTo(dest)){
    try(InputStream in=new FileInputStream(item);OutputStream out=new FileOutputStream(dest)){
     byte[] block=new byte[16384];int n;while((n=in.read(block))!=-1)out.write(block,0,n);
    }
    item.delete();
   }
  }
  String[] left=from.list();if(left!=null&&left.length==0)from.delete();
 }
 int launchDisc(File folder,boolean europe)throws Exception{
  File home=home(folder);
  for(String part:"cfg nvram sta hi inp snap memcard roms samples artwork diff".split(" ")){
   File dir=new File(home,part);
   if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
  }
  Emulator.sink=this;
  System.loadLibrary("mame4droid-jni");
  System.loadLibrary("MAME4droid");
  Emulator.init(getApplicationInfo().nativeLibraryDir,home.getAbsolutePath()+"/");
  Emulator.setValueStr(8,0,"Arena 1.0.9");
  Emulator.setValue(62,0,0);
  Emulator.setValueStr(6,0,staged.getParent());
  Emulator.setValueStr(7,0,staged.getName());
  Emulator.setValue(22,0,0);
  Emulator.setValue(12,0,-1);
  Emulator.setValue(13,0,44100);
  Emulator.setValue(14,0,1);
  live=true;screen.post(this::controls);
  Emulator.runT();
  return 1;
 }
 private void controls(){
  if(done||!live)return;
  boolean stop=paused||background;
  if(stop!=suspended){
   suspended=stop;Emulator.setValue(11,0,stop?1:0);
   if(!stop)Emulator.setValue(9,0,1);
  }
  int input=stop?0:aux|touches|buttons|physical|axesMask,mask=0;
  for(int i=0;i<bits.length;i++)if((input&(1<<i))!=0)mask|=1<<bits[i];
  Emulator.setPadData(0,mask);
  screen.postDelayed(this::controls,16);
 }
 public void video(int w,int h,int vw,int vh){
  if(w>0&&h>0&&w<=4096&&h<=4096)image=Bitmap.createBitmap(w,h,Bitmap.Config.RGB_565);
 }
 public void frame(ByteBuffer b){
  if(done||background||image==null||b==null||b.capacity()<image.getByteCount())return;
  SurfaceHolder holder=screen.getHolder();
  if(!holder.getSurface().isValid())return;
  b.rewind();image.copyPixelsFromBuffer(b);
  Canvas c=holder.lockCanvas();if(c==null)return;
  try{
   int w=c.getWidth(),h=c.getHeight();
   float ratio=Math.min((float)w/image.getWidth(),(float)h/image.getHeight());
   int dx=(w-Math.round(image.getWidth()*ratio))/2,dy=(h-Math.round(image.getHeight()*ratio))/2;
   dst.set(dx,dy,w-dx,h-dy);c.drawColor(Color.BLACK);c.drawBitmap(image,null,dst,scale);
  }finally{holder.unlockCanvasAndPost(c);}
  if(!ready){
   ready=true;screen.post(()->{loading.setVisibility(View.GONE);setResult(RESULT_OK,new android.content.Intent().setData(getIntent().getData()));});
  }
 }
 public synchronized void openAudio(int rate,boolean stereo){
  closeAudio();
  int channels=stereo?AudioFormat.CHANNEL_OUT_STEREO:AudioFormat.CHANNEL_OUT_MONO;
  int size=AudioTrack.getMinBufferSize(rate,channels,AudioFormat.ENCODING_PCM_16BIT);
  if(size<=0)return;
  try{
   track=new AudioTrack(AudioManager.STREAM_MUSIC,rate,channels,AudioFormat.ENCODING_PCM_16BIT,Math.max(4096,size*2),AudioTrack.MODE_STREAM);
   track.setVolume(volume/100f);track.play();
  }catch(RuntimeException e){closeAudio();}
 }
 public synchronized void pcm(byte[] b,int n){if(track!=null&&!done&&!background&&!paused&&n>0)track.write(b,0,Math.min(n,b.length));}
 public synchronized void closeAudio(){if(track!=null){track.release();track=null;}}
 void askExit(){toggle();}
 void toggle(){
  if(paused||done)return;
  paused=true;releasePads();physical=axesMask=0;
  int ink=Identity.ink[id];
  android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).create();
  android.widget.LinearLayout panel=new android.widget.LinearLayout(this);
  panel.setOrientation(android.widget.LinearLayout.VERTICAL);
  panel.setPadding(dp(22),dp(18),dp(22),dp(18));
  android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable(
   android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{Identity.tint(id,23),Main.BG});
  bg.setCornerRadius(dp(24));bg.setStroke(dp(1),Identity.tint(id,44));panel.setBackground(bg);
  android.widget.TextView brand=caption("MARKYS   /   ARENA      •      "+Lang.t("PAUSA"),12,ink);
  brand.setLetterSpacing(.14f);brand.setTypeface(ArenaUI.font(this));panel.addView(brand);
  android.widget.LinearLayout header=new android.widget.LinearLayout(this);
  header.setGravity(Gravity.CENTER_VERTICAL);
  android.widget.ImageView icon=new android.widget.ImageView(this);
  icon.setImageResource(getResources().getIdentifier("console_"+id,"drawable",getPackageName()));
  icon.setContentDescription(Identity.title[id]);header.addView(icon,dp(60),dp(60));
  android.widget.TextView title=caption("  "+Identity.title[id],24,Main.WHITE);
  title.setTypeface(ArenaUI.font(this));title.setSingleLine();
  title.setAutoSizeTextTypeUniformWithConfiguration(12,24,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  header.addView(title);panel.addView(header);
  String game=getIntent().getStringExtra("name");
  if(game!=null){
   android.widget.TextView name=caption(game,14,Main.SOFT);
   name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);panel.addView(name);
  }
  android.widget.TextView engine=caption(Lang.t(Engines.ARCADE_DIRECT)+"    •    "+Lang.t("Imagem original")+"    •    "+Lang.t("Estéreo"),13,ink);
  panel.addView(engine);
  android.widget.TextView resume=key("Retomar partida",dialog::dismiss);
  resume.setTypeface(ArenaUI.font(this));ArenaUI.style(resume,true);
  android.widget.LinearLayout.LayoutParams lp=new android.widget.LinearLayout.LayoutParams(-1,dp(50));
  lp.topMargin=dp(12);panel.addView(resume,lp);
  android.widget.TextView screenMode=key(full?"Mostrar controles":"Tela cheia",()->{setFull(!full);dialog.dismiss();});
  screenMode.setTypeface(ArenaUI.font(this));ArenaUI.style(screenMode,false);
  android.widget.LinearLayout.LayoutParams lp2=new android.widget.LinearLayout.LayoutParams(-1,dp(50));
  lp2.topMargin=dp(8);panel.addView(screenMode,lp2);
  android.widget.TextView exit=key("Sair da partida",()->{dialog.dismiss();finish();});
  exit.setTypeface(ArenaUI.font(this));exit.setTextColor(ink);
  panel.addView(exit,-1,dp(48));
  dialog.setView(panel);
  dialog.setOnDismissListener(v->paused=false);
  dialog.show();
  android.view.Window side=dialog.getWindow();
  side.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
  side.setLayout(Math.min(dp(385),getResources().getDisplayMetrics().widthPixels-dp(12)),-2);
  side.setDimAmount(.46f);
  side.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
  panel.setTranslationX(dp(96));panel.animate().translationX(0).setDuration(180).start();
 }
 protected void onDestroy(){
  super.onDestroy();
  // runT owns global state and has no shutdown JNI. Only end the private process.
  if(staged!=null)staged.delete();
  if(android.os.Build.VERSION.SDK_INT>=28){
   if(!android.app.Application.getProcessName().equals(getPackageName()+":mame"))return;
  }else{
   try(BufferedReader r=new BufferedReader(new FileReader("/proc/self/cmdline"))){
    if(!r.readLine().startsWith(getPackageName()+":mame\0"))return;
   }catch(Exception ignored){return;}
  }
  android.os.Process.killProcess(android.os.Process.myPid());
 }
}
