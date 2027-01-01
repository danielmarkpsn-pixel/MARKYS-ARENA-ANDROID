package com.markys.arena;
class DeckTest {
 public static void main(String[] args){
  int count=0;
  assert DeckPlan.axes(1,-1,0,0,0,0,24,false)==144;
  assert DeckPlan.axes(.4f,0,0,0,0,0,24,false)==128;
  assert DeckPlan.axes(.3f,0,0,0,0,0,24,false)==0;
  assert DeckPlan.axes(0,0,0,0,-1,1,24,true)==96;
  assert DeckPlan.axes(.2f,0,0,0,0,0,24,true)==0;
  assert DeckPlan.axes(.2f,0,0,0,0,0,10,true)==(2<<16);
  assert PadGeometry.direction(20,0,10)!=0&&PadGeometry.direction(20,0,45)==0;
  int nc=0;
  for(boolean side:new boolean[]{true,false})for(Multi.Key k:DeckPlan.keys(4,side,true)){
   assert Multi.mask(DeckPlan.keys(4,side,true),k.x,k.y)==k.mask;
   assert k.mask!=4&&k.mask!=8;
   nc|=k.mask;
  }
  assert nc==0x3f03;
  for(int id=0;id<12;id++){
   int expected=0,actual=0;
   for(Multi.Key k:Multi.layout(id))expected|=k.mask;
   for(boolean action:new boolean[]{false,true}){
    Multi.Key[] keys=DeckPlan.keys(id,action);
    for(Multi.Key k:keys){
     actual|=k.mask;int x=k.x-(action?400:0);
     assert x-k.rx>=0&&x+k.rx<=400&&k.y-k.ry>=0&&k.y+k.ry<=568:id+" "+k.label;
     assert Multi.mask(keys,k.x,k.y)==k.mask;
     for(Multi.Key b:keys)if(b!=k){
      double dx=Math.abs(k.x-b.x),dy=Math.abs(k.y-b.y);
      boolean separate=dx>=k.rx+b.rx||dy>=k.ry+b.ry;
      if(k.rx<=60&&b.rx<=60)separate=Math.hypot(dx,dy)>=k.rx+b.rx;
      assert separate:id+" "+k.label+" "+b.label;
     }
    }
   }
   assert actual==(id==4?0x3f03:expected&~12):id+" "+actual;
   for(int[] s:new int[][]{{320,480},{360,720},{412,840},{640,265},{820,325},{960,400},{1024,700},{768,960}})
   for(int size:new int[]{80,100,120})for(int pos:new int[]{0,50,100})
   for(boolean swap:new boolean[]{false,true})for(boolean visible:new boolean[]{false,true}){
    DeckPlan d=new DeckPlan(s[0],s[1],size,pos,swap,visible,id==6);
    assert d.h>0&&d.w>0&&d.top>=0&&d.top+d.height<=s[1];
    if(!visible)assert d.w==s[0]&&d.h==s[1];
    else{
     assert Math.abs(d.left-d.right)>=d.arm;
     for(int edge:new int[]{d.left,d.right})assert edge>=0&&edge+d.arm<=s[0]&&(edge+d.arm<=d.x||edge>=d.x+d.w||d.top>=d.h);
    }
    count++;
   }
  }
  System.out.println(count+" deck layouts OK");
 }
}
