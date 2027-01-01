package com.markys.arena;
class PadTest {
 public static void main(String[] args){
  int[] directions={128,160,32,96,64,80,16,144};
  for(int i=0;i<8;i++)assert PadGeometry.cross((float)Math.cos(i*Math.PI/4)*100,(float)Math.sin(i*Math.PI/4)*100)==directions[i];
  assert PadGeometry.cross(10,10)==0&&PadGeometry.cross(160,100)==0;
  assert PadGeometry.cross(-42,-118)==16&&PadGeometry.cross(118,42)==128;
  PadGeometry p=new PadGeometry();
  for(int[] size:new int[][]{{320,260},{360,740},{800,330},{1080,1080},{1440,720}}){
   p.fit(size[0],size[1]);
   assert p.left>=-.001&&p.top>=-.001;
   for(int id=0;id<16;id++){
    Multi.Key[] keys=Multi.layout(id);
    for(Multi.Key k:keys)assert Multi.mask(keys,p.x(p.left+k.x*p.scale),p.y(p.top+k.y*p.scale))==k.mask;
   }
  }
  int[] states={2,10,8,9,1,5,4,6};
  for(int i=0;i<8;i++)assert PadGeometry.direction((float)Math.cos(i*Math.PI/4)*100,(float)Math.sin(i*Math.PI/4)*100)==states[i]<<16;
  assert PadGeometry.direction(18,18)==0;
  // Cross answers at 21% of the clamped travel, still centred inside 18.
  assert PadGeometry.cross(17,0)==0&&PadGeometry.cross(19,0)==128;
  assert PadGeometry.cross(0,-19)==16&&PadGeometry.cross(14,14)==160;
  // Analog pair: silent inside the neutral zone, small just past it,
  // full at the rim, and proportional in between.
  assert PadGeometry.analog(20,0,24)==0;
  int small=PadGeometry.analog(26,0,24)&65535;
  assert small>0&&small<32767/4:small;
  assert (PadGeometry.analog(86,0,24)&65535)==32767;
  assert (PadGeometry.analog(-86,0,24)&65535)==(65536-32767);
  int half=PadGeometry.analog(53,0,24)&65535;
  assert half>small&&half<32767;
  // One thumb between two face buttons presses both.
  Multi.Key[] face=Multi.layout(0);
  int both=PadGeometry.maskAll(face,648,306);
  assert (both&256)!=0&&(both&1)!=0:both;
  assert PadGeometry.maskAll(face,598,356)==1;
  System.out.println("5 pad sizes / 16 layouts / 8 directions + center OK");
 }
}
