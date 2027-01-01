package com.markys.arena;
import java.util.*;
public class Rules {
 public static void main(String[] args){
  Draughts d=new Draughts();assert d.legal.size()==7;
  Arrays.fill(d.cells,0);d.cells[42]=1;d.cells[33]=d.cells[35]=d.cells[21]=-1;
  d.refresh();assert d.legal.size()==1&&d.legal.get(0).count==2;
  d.play(d.legal.get(0));assert d.side==1&&d.legal.get(0).to==14;
  d.play(d.legal.get(0));assert d.side==-1&&d.cells[35]==0&&d.cells[21]==0;
  d=new Draughts();Arrays.fill(d.cells,0);d.cells[10]=1;d.refresh();d.play(d.legal.get(0));
  assert d.winner==1&&d.cells[1]==2;
  d=new Draughts();Arrays.fill(d.cells,0);d.cells[56]=2;d.cells[35]=-1;d.refresh();
  assert d.legal.size()==4;
  for(int i=0;i<80;i++){
   d=new Draughts();int turns=0;
   while(d.winner==0&&turns++<1000){
    Draughts.Move m=d.computer();assert m!=null;d.play(m);
   }
   assert d.winner!=0;
  }
  Blocks b=new Blocks();b.hand[0]=1;assert !b.place(0,7);assert b.score==0;
  for(int i=1;i<8;i++)b.cells[i]=b.cells[i*8]=1;
  b.hand[0]=0;assert b.place(0,0);assert b.score==41&&b.lines==2;
  assert Arrays.stream(b.cells).sum()==0;
  assert !b.place(0,0);Arrays.fill(b.cells,1);assert b.over();
  System.out.println("Damas + Puzzle Block OK");
 }
}
