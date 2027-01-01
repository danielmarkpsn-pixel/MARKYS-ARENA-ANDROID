package com.markys.arena;
import java.util.Locale;
class DeckSheet{
 static void svg(String s,Object...a){System.out.printf(Locale.US,s+"\n",a);}
 static String hex(int n){return String.format("#%06x",n&0xffffff);}
 static void box(double x,double y,double w,double h,double r,String col){
  svg("<rect x='%f' y='%f' width='%f' height='%f' rx='%f' fill='%s'/>",x,y,w,h,r,col);
 }
 static void text(double x,double y,int size,String col,String s){
  svg("<text x='%f' y='%f' font-size='%d' fill='%s'>%s</text>",x,y,size,col,s);
 }
 static void face(int x,int y,int rx,int ry,String s,String col){
  box(x-rx-2,y-ry-2,rx*2+4,ry*2+4,rx==ry?rx:22,col);
  box(x-rx,y-ry,rx*2,ry*2,rx==ry?rx:22,"url(#key)");
  text(x,y+(s.length()>1?9:13),s.length()>1?26:38,"white",s);
 }
 static void display(int id,int w,int h,int x,int y,boolean flip){
  String ink=hex(Identity.ink[id]);DeckPlan p=new DeckPlan(w,h,100,60,flip,true,id==6);
  svg("<g transform='translate(%d %d)'>",x,y);
  box(-5,-5,w+10,h+10,20,"#1b3651");box(0,0,w,h,16,"#050b13");
  double a=id==6?16./9:4./3,vw=Math.min(p.w,p.h*a),vh=vw/a,cx=p.x+p.w*.5,cy=p.h*.5;
  box(cx-vw/2,cy-vh/2,vw,vh,0,"url(#glass)");
  text(cx,cy-8,18,ink,"ÁREA DE JOGO");text(cx,cy+22,16,"white",id==6?"16 ∶ 9":"4 ∶ 3");
  for(int j=0;j<2;j++){
   boolean action=j==1;double sc=Math.min(p.arm/400.,p.height/568.);
   int center=action?600:196;
   svg("<g transform='translate(%f %f) scale(%f)'>",(action?p.right:p.left)+p.arm*.5-(action?600:200)*sc,p.top+p.height*.5-284*sc,sc);
   box(center-192,3,384,561,42,hex(Identity.tint(id,12)));
   box(center-42,553,84,5,2,ink);
   if(!action){
    box(36,105,320,320,160,hex(Identity.tint(id,17)));
    if(id==6){
     svg("<circle cx='196' cy='265' r='152' fill='none' stroke='%s' stroke-width='3'/>",ink);
     for(int i=0;i<24;i++)svg("<path transform='rotate(%d 196 265)' d='M196 118v%d' stroke='%s' stroke-width='4'/>",15*i,i%3==0?15:6,ink);
     face(196,265,65,65,"●",ink);
    }else{
     face(196,161,52,52,"▲",ink);face(196,369,52,52,"▼",ink);
     face(92,265,52,52,"◀",ink);face(300,265,52,52,"▶",ink);
    }
   }
   for(Multi.Key k:DeckPlan.keys(id,action))face(k.x,k.y,k.rx,k.ry,k.label,k.color==Multi.GREY?"#3f5871":k.color==Multi.BLUE?ink:hex(k.color));
   svg("</g>");
  }svg("</g>");
 }
 public static void main(String[] args){
  svg("<svg xmlns='http://www.w3.org/2000/svg' width='1320' height='1000'><defs><linearGradient id='glass' x2='0' y2='1'><stop stop-color='#123864'/><stop offset='1' stop-color='#071a31'/></linearGradient><linearGradient id='key' x2='0' y2='1'><stop stop-color='#304867'/><stop offset='1' stop-color='#071327'/></linearGradient></defs><g font-family='DejaVu Sans' font-weight='bold' text-anchor='middle'>");
  box(0,0,1320,1000,0,"#08111f");
  text(660,55,28,"#f0f6ff","MARKYS  /  ARENA     •     Controles por console");
  text(660,91,17,"#98b5d3","Estudo de distribuição   ·   Área útil abaixo da barra de jogo");
  text(447,151,18,"#5bf1da","PULSO    /    PSP     •     Direcional à esquerda");
  display(6,810,330,42,175,false);
  text(447,578,18,"#6baaff","NEXO    /    PS2     •     Direcional à direita");
  display(7,810,330,42,605,true);
  text(1085,151,18,"#bda1ff","PRISMA    /    Super Nintendo");
  display(0,380,760,895,175,false);
  svg("</g></svg>");
 }
}
