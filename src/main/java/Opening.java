package com.markys.arena;
import android.graphics.*;
import android.view.*;
import android.widget.*;

final class Opening extends View {
 private Bitmap poster;
 private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
 private final RectF art=new RectF(),background=new RectF();
 private final Runnable finish=this::dismiss;
 private boolean closing;
 Opening(Main host){
  super(host);
  poster=host.atlas("intro");
  setContentDescription("MARKYS Arena. Toque para entrar.");
  setFocusable(true);setOnClickListener(v->dismiss());
  setBackgroundColor(0xff030a19);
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
 protected void onDraw(Canvas c){
  if(poster==null)return;
  c.drawBitmap(poster,null,background,paint);
  c.drawColor(0xeb020819);
  c.drawBitmap(poster,null,art,paint);
 }
 protected void onAttachedToWindow(){
  super.onAttachedToWindow();postDelayed(finish,2100);
 }
 protected void onDetachedFromWindow(){removeCallbacks(finish);super.onDetachedFromWindow();}
 void dismiss(){
  if(closing)return;closing=true;removeCallbacks(finish);
  animate().alpha(0).setDuration(260).withEndAction(()->{
   if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);
   poster=null;
  }).start();
 }
}
