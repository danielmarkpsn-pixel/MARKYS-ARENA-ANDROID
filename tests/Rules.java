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
  Blocks check=new Blocks();check.hand[0]=5;assert check.snap(0,7.9f,7.9f)==54;assert check.snap(0,-1,2)==-1;check.cells[54]=1;assert check.snap(0,7.9f,7.9f)==-1;
  for(int t=0;t<Blocks.forms.length;t++){Blocks g=new Blocks();g.hand[0]=t;for(int x=0;x<80;x++)for(int y=0;y<80;y++){int pos=g.snap(0,x/10f,y/10f);assert pos>=0&&g.fits(0,pos);}}
  Blocks b=new Blocks();b.hand[0]=1;assert !b.place(0,7);assert b.score==0;
  for(int i=1;i<8;i++)b.cells[i]=b.cells[i*8]=1;
  b.hand[0]=0;assert b.place(0,0);assert b.score==41&&b.lines==2;
  assert Arrays.stream(b.cells).sum()==0;
  assert !b.place(0,0);Arrays.fill(b.cells,1);assert b.over();
  System.out.println("Damas + Puzzle Block OK");
 }
}
