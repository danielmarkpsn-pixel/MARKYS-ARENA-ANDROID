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
  if(ax*ax+ay*ay<30*30||ax*ax+ay*ay>165*165)return 0;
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
}
