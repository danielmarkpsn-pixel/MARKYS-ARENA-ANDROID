package com.markys.arena;
import android.graphics.*;
import android.media.*;
import android.view.*;
import java.io.*;
import java.nio.ByteBuffer;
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
  catch(Exception|LinkageError e){android.util.Log.e("Arena","MAME",e);note("Falha ao iniciar MAME4droid. Confira o ZIP 0.139u1.");}
  finally{
   live=false;
   if(staged!=null)staged.delete();
   runOnUiThread(this::finish);
  }
 }
 int launchDisc(File folder,boolean europe)throws Exception{
  File home=new File(folder,"mame4droid");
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
  android.app.AlertDialog d=new android.app.AlertDialog.Builder(this)
   .setTitle("Arena   /   MAME4droid")
   .setItems(new String[]{"Retomar",full?"Mostrar controles":"Tela cheia", "Sair da partida"},(dialog,k)->{
    if(k==1)setFull(!full);
    if(k==2)finish();
   }).setOnDismissListener(v->paused=false).create();
  d.show();d.getWindow().setGravity(Gravity.END);
  d.getWindow().setLayout(Math.min(dp(360),getResources().getDisplayMetrics().widthPixels),-1);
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
