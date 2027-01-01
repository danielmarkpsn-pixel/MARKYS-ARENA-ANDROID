package com.markys.arena;
import java.util.*;
public final class Snake {
 final LinkedList<Integer> body=new LinkedList<>(Arrays.asList(136,135,134));
 int food=140, dir=1, next=1;
 boolean dead=false;
 int score(){return (body.size()-3)*10;}
 void turn(int d){if(d!=-dir) next=d;}
 void step(){
  if(dead)return;
  dir=next;
  int head=body.getFirst(), cell=head+dir;
  if(cell<0||cell>=256||Math.abs(cell%16-head%16)>1||
     (body.contains(cell)&&cell!=body.getLast())){
   dead=true;return;
  }
  body.addFirst(cell);
  if(cell!=food)body.removeLast();
  else if(body.size()==256)dead=true;
  else do{food=(int)(Math.random()*256);}while(body.contains(food));
 }
}
