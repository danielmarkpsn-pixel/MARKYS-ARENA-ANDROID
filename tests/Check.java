package com.markys.arena;
class Check {
 public static void main(String[] args){
  Snake s=new Snake();
  s.turn(-1);s.step();assert s.body.getFirst()==137;
  for(int i=0;i<3;i++)s.step();
  assert s.score()==10&&s.body.size()==4&&!s.body.contains(s.food);
  for(int i=0;i<4;i++)s.step();assert s.dead;
  s=new Snake();s.turn(-16);s.step();assert s.body.getFirst()==120;
  s.turn(-1);s.step();s.turn(16);s.step();assert !s.dead;
  s=new Snake();s.body.addLast(133);s.body.addLast(132);s.turn(-16);s.step();s.turn(-1);s.step();s.turn(16);s.step();assert s.dead;
  System.out.println("OK");
 }
}
