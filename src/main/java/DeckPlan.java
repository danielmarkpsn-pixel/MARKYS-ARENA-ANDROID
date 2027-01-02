package com.markys.arena;
final class DeckPlan {
 final int x,y,w,h,arm,top,height,left,right;
 final boolean wide;
 DeckPlan(int width,int available,int size,int position,boolean swap,boolean visible,boolean psp){
  wide=width>available*1.18;
  float aspect=psp?16f/9:4f/3;
  if(wide){
   int spare=Math.round((width-available*aspect)/2f);
   int base=Math.max(Math.round(width*.174f),Math.min(spare,Math.round(available*.58f)));
   arm=visible?Math.min(width/4,Math.round(base*size/100f)):0;
   height=Math.min(available,Math.round(arm*1.42f));
   top=(available-height)*position/100;
   x=arm;y=0;w=width-2*arm;h=available;
  }else{
   int spare=available-Math.round(width/aspect);
   int base=Math.min(Math.max(spare,available/3),Math.round(width*.59f));
   height=visible?Math.min(Math.min(available/2,Math.round(width*.71f)),Math.round(base*size/100f)):0;
   arm=Math.min(width/2,Math.round(height/1.42f));
   int free=visible?Math.max(0,spare-height):0;
   top=available-height-free*(100-position)/100;
   x=0;y=0;w=width;h=top;
  }
  int edge=wide?0:(width-2*arm)/2;
  left=swap?width-arm-edge:edge;right=swap?edge:width-arm-edge;
 }
 static int axes(float x,float y,float z,float r,float hx,float hy,int zone,boolean analog){
  int v=0;
  if(!analog){if(Math.abs(x)>zone/100f)hx=x;if(Math.abs(y)>zone/100f)hy=y;}
  // Hat values are -1/0/1 either way; a stick standing in for the cross
  // now registers at 35% deflection instead of waiting for 50%.
  if(Math.abs(hx)>.35f)v|=hx<0?64:128;
  if(Math.abs(hy)>.35f)v|=hy<0?16:32;
  if(analog){
   float f=zone/100f;
   if(Math.abs(x)>f)v|=1<<(x<0?16:17);
   if(Math.abs(y)>f)v|=1<<(y<0?18:19);
   if(Math.abs(z)>f)v|=1<<(z<0?20:21);
   if(Math.abs(r)>f)v|=1<<(r<0?22:23);
  }
  return v;
 }
 static Multi.Key[] keys(int id,boolean action){return keys(id,action,false);}
 static Multi.Key[] keys(int id,boolean action,boolean nc){return keys(id,action,nc,0);}
 static Multi.Key[] keys(int id,boolean action,boolean nc,int machine){
  if(id==10){
   java.util.ArrayList<Multi.Key> out=new java.util.ArrayList<>();
   for(Multi.Key k:Multi.layoutAtari(machine)){
    if(k.mask==4||k.mask==8)continue;
    if((k.x>=400)==action)out.add(k);
   }
   return out.toArray(new Multi.Key[0]);
  }
  if(id==4){
   int b=Multi.BLUE,g=Multi.GREY;
   if(nc)return action?new Multi.Key[]{
    new Multi.Key(505,56,1024,"−",g),new Multi.Key(695,56,2048,"+",g),
    new Multi.Key(516,324,1,"B",g),new Multi.Key(680,226,256,"A",b),
    new Multi.Key(600,474,8192,"Agitar",g)
   }:new Multi.Key[]{new Multi.Key(99,60,512,"C",b),new Multi.Key(299,60,2,"Z",g),new Multi.Key(196,474,4096,"Agitar",g)};
   return action?new Multi.Key[]{new Multi.Key(505,56,2048,"ZR",g),new Multi.Key(695,56,8192,"R",g),
    new Multi.Key(600,174,512,"X",g),new Multi.Key(495,279,2,"Y",g),
    new Multi.Key(705,279,256,"A",b),new Multi.Key(600,384,1,"B",b)}
    :new Multi.Key[]{new Multi.Key(100,56,4096,"L",g),new Multi.Key(298,56,1024,"ZL",g)};
  }
  java.util.ArrayList<Multi.Key> out=new java.util.ArrayList<>();
  for(Multi.Key k:Multi.layout(id)){
   int x=k.x,y=k.y;
   if(k.mask==4||k.mask==8)continue;

   if(id==2&&k.mask==4096)x=292;
   if(id==2&&k.mask==1<<22)y=145;
   if(id==2&&k.mask==1<<23)y=268;
   if(id==2&&k.mask==1){x=624;y=374;}
   if(id==2&&k.mask==2){x=484;y=345;}
   if(id==8&&k.mask==2)x=475;
   if(id==8&&k.mask==256)x=725;
   if(id==3||id==4){
    if(k.mask==512){x=720;y=196;}
    if(k.mask==2){x=552;y=147;}
    if(k.mask==1){x=483;y=360;}
    if(k.mask==8192){x=716;y=366;}
   }
   if((x>=400)==action)out.add(new Multi.Key(x,y,k.mask,k.label,k.color));
  }
  return out.toArray(new Multi.Key[0]);
 }
}
