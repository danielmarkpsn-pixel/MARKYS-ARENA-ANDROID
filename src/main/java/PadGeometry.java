package com.markys.arena;
final class PadGeometry {
 float scale,left,top;
 void fit(int w,int h){
  scale=Math.min(w/800f,h/550f);left=(w-800*scale)/2;top=(h-550*scale)/2;
 }
 float x(float px){return (px-left)/scale;}
 float y(float py){return (py-top)/scale;}
 static int cross(float x,float y){
  float ax=Math.abs(x),ay=Math.abs(y);
  // The caller clamps the thumb to radius 86, so an 18-unit dead zone is
  // ~21% of travel (was 30, ~35%): rocking the cross answers sooner.
  if(ax*ax+ay*ay<18*18||ax*ax+ay*ay>165*165)return 0;
  int mask=0;
  if(ax>=ay*.52f)mask|=x<0?64:128;
  if(ay>=ax*.52f)mask|=y<0?16:32;
  return mask;
 }
 static int direction(float x,float y){
  return direction(x,y,33);
 }
 static int direction(float x,float y,int neutral){
  float radius=86f*neutral/100;
  if(x*x+y*y<radius*radius)return 0;
  int mask=0;
  if(Math.abs(x)>.41421356f*Math.abs(y))mask|=x<0?64:128;
  if(Math.abs(y)>.41421356f*Math.abs(x))mask|=y<0?16:32;
  return mask<<10 & 0x30000 | mask<<14 & 0xc0000;
 }
 // Packed analog pair rescaled past the dead zone: deflection grows from 0
 // at the edge of the neutral zone instead of jumping straight to ~24%.
 // Nes should use this for the virtual thumb (and x*86,y*86 for a physical
 // stick) instead of pair(dx/86,dy/86) gated by direction().
 static int analog(float x,float y,int neutral){
  float radius=(float)Math.hypot(x,y),dead=86f*neutral/100;
  if(radius<=dead)return 0;
  float scale=Math.min(1,(radius-dead)/(86-dead))/radius;
  return pack(x*scale)|pack(y*scale)<<16;
 }
 static int pack(float v){
  return Math.round(Math.max(-1,Math.min(1,v))*32767)&65535;
 }
 // Union of every key under the finger, so one thumb mashing two face
 // buttons presses both (Multi.mask returns only the first hit).
 // Nes onTouchEvent should call this instead of Multi.mask(keys,x,y).
 static int maskAll(Multi.Key[] keys,float x,float y){
  int mask=0;
  for(Multi.Key key:keys){
   // Face buttons sit 144 apart with a 63 hit radius, leaving a dead gap
   // at the midpoint; +18 covers the gap without reaching the next centre.
   boolean hit=key.rx>60
    ?Math.abs(key.x-x)<=key.rx+10&&Math.abs(key.y-y)<=key.ry+10
    :Math.hypot(key.x-x,key.y-y)<=key.rx+18;
   if(hit)mask|=key.mask;
  }
  return mask;
 }
}
