package com.markys.arena;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;

// Abertura MARKYS: pôster com fade-in, affordance "toque para entrar" pulsante,
// barra de progresso dos 2,1s e reserva de marca se o pôster falhar.
final class Opening extends View {
 private Bitmap poster;
 private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
 private final Paint text=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final RectF art=new RectF(),background=new RectF();
 private final Runnable finish=this::dismiss;
 private final Runnable tick=new Runnable(){public void run(){invalidate();postDelayed(this,32);}};
 private long start;
 private boolean closing;
 Opening(Main host){
  super(host);
  poster=host.atlas("intro");
  setContentDescription("MARKYS Arena. Toque para entrar.");
  setFocusable(true);setClickable(true);setOnClickListener(v->dismiss());
  setBackgroundColor(0xff030a19);
  setAlpha(0f);
 }
 protected void onSizeChanged(int w,int h,int ow,int oh){
  if(poster==null)return;
  float sx=(float)w/poster.getWidth(),sy=(float)h/poster.getHeight();
  fit(art,w,h,Math.min(sx,sy));fit(background,w,h,Math.max(sx,sy));
 }
 void fit(RectF rect,int w,int h,float scale){
  float x=(w-poster.getWidth()*scale)/2,y=(h-poster.getHeight()*scale)/2;
  rect.set(x,y,w-x,h-y);
 }
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 protected void onDraw(Canvas c){
  int w=getWidth(),h=getHeight();
  if(poster!=null){
   c.drawBitmap(poster,null,background,paint);
   paint.setShader(new LinearGradient(0,0,0,h,
    new int[]{0xd9020819,0x99020819,0xe6020819},new float[]{0f,.5f,1f},Shader.TileMode.CLAMP));
   c.drawRect(0,0,w,h,paint);paint.setShader(null);
   c.save();
   Path clip=new Path();clip.addRoundRect(art,dp(16),dp(16),Path.Direction.CW);c.clipPath(clip);
   c.drawBitmap(poster,null,art,paint);
   c.restore();
   paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1));paint.setColor(0xff2c5178);
   c.drawRoundRect(art,dp(16),dp(16),paint);paint.setStyle(Paint.Style.FILL);
  }else{
   paint.setShader(new LinearGradient(0,0,0,h,0xff071b3b,0xff030a19,Shader.TileMode.CLAMP));
   c.drawRect(0,0,w,h,paint);paint.setShader(null);
   text.setTypeface(ArenaUI.font(getContext()));text.setTextAlign(Paint.Align.CENTER);
   text.setLetterSpacing(.18f);text.setColor(0xff66d9ff);text.setTextSize(dp(15));
   c.drawText("MARKYS",w/2f,h*.42f,text);
   text.setLetterSpacing(.06f);text.setColor(Main.WHITE);text.setTextSize(dp(44));
   c.drawText("ARENA",w/2f,h*.42f+dp(52),text);
  }
  long elapsed=start==0?0:SystemClock.uptimeMillis()-start;
  float progress=Math.min(1f,elapsed/1100f);
  float pulse=.72f+.28f*(float)Math.sin(elapsed/280.0);
  text.setTypeface(ArenaUI.font(getContext()));text.setTextAlign(Paint.Align.CENTER);
  text.setLetterSpacing(.14f);text.setTextSize(dp(14));
  String hint=Lang.t("Toque para continuar").toUpperCase(java.util.Locale.ROOT);
  float tw=text.measureText(hint),pillW=tw+dp(40),pillH=dp(44);
  float left=(w-pillW)/2f,top=h-dp(96);
  paint.setColor(Color.argb((int)(200*pulse),7,27,59));
  c.drawRoundRect(left,top,left+pillW,top+pillH,pillH/2,pillH/2,paint);
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1));
  paint.setColor(Color.argb((int)(255*pulse),0,157,255));
  c.drawRoundRect(left,top,left+pillW,top+pillH,pillH/2,pillH/2,paint);
  paint.setStyle(Paint.Style.FILL);
  text.setColor(Color.argb((int)(255*pulse),243,248,255));
  c.drawText(hint,w/2f,top+pillH/2+dp(5),text);
  float barW=Math.min(dp(220),w-dp(64)),barLeft=(w-barW)/2f,barTop=top+pillH+dp(16);
  paint.setColor(0x552c5178);
  c.drawRoundRect(barLeft,barTop,barLeft+barW,barTop+dp(4),dp(2),dp(2),paint);
  paint.setColor(Main.BLUE);
  if(progress>0)c.drawRoundRect(barLeft,barTop,barLeft+barW*progress,barTop+dp(4),dp(2),dp(2),paint);
 }
 protected void onAttachedToWindow(){
  super.onAttachedToWindow();
  start=SystemClock.uptimeMillis();
  animate().alpha(1f).setDuration(220).start();
  postDelayed(finish,1100);postDelayed(tick,32);
 }
 protected void onDetachedFromWindow(){
  removeCallbacks(finish);removeCallbacks(tick);super.onDetachedFromWindow();
 }
 void dismiss(){
  if(closing)return;closing=true;removeCallbacks(finish);removeCallbacks(tick);
  animate().alpha(0).setDuration(200).withEndAction(()->{
   if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);
   poster=null;
  }).start();
 }
}
