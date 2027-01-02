package com.markys.arena;
import java.util.*;

class Pool extends Classic {
    static class Ball {
        float x,y,u,v;int id;
        Ball(float x,float y,int id){this.x=x;this.y=y;this.id=id;}
    }
    List<Ball> balls=new ArrayList<>();
    Ball cue=new Ball(400,716,0);
    int[] scores=new int[2];
    int turn;
    boolean aiming,rolling,scratch,scored;
    float dx,dy,originX,originY;
    Pool(){
        help="Sinuca livre 1×1 • Puxe para trás e solte. Encaçape 4 bolas para vencer.";
        balls.add(cue);
        for(int i=0;i<7;i++)balls.add(new Ball(400+(i%3-1)*53,190+i/3*50,i+1));
    }
    void tap(int x,int y){if(!rolling&&end.isEmpty()){aiming=true;originX=x;originY=y;drag(x,y);}}
    void drag(int x,int y){
        if(!aiming)return;
        dx=originX-x;dy=originY-y;
        float f=(float)Math.max(1,Math.hypot(dx,dy)/320);dx/=f;dy/=f;
    }
    void release(){
        if(!aiming)return;aiming=false;
        if(Math.hypot(dx,dy)<26){event(3,(int)cue.x,(int)cue.y);return;}
        cue.u=dx/19;cue.v=dy/19;rolling=true;scored=scratch=false;
        event(1,(int)cue.x,(int)cue.y);
    }
    boolean active(){return rolling;}
    void tick(){
        if(!rolling)return;
        boolean moving=false;
        for(int i=balls.size()-1;i>=0;i--){
            Ball b=balls.get(i);b.x+=b.u;b.y+=b.v;
            if((b.x<100||b.x>700)&&(b.y<116||b.y>884||Math.abs(b.y-500)<37)){
                balls.remove(i);
                if(b==cue){scratch=true;event(3,(int)b.x,(int)b.y);}
                else{scores[turn]++;scored=true;event(2,(int)b.x,(int)b.y);}
                continue;
            }
            if(b.x<86||b.x>714){b.x=Math.max(86,Math.min(714,b.x));b.u*=-.88f;}
            if(b.y<102||b.y>898){b.y=Math.max(102,Math.min(898,b.y));b.v*=-.88f;}
            b.u*=.978f;b.v*=.978f;
            if(Math.hypot(b.u,b.v)<.2)b.u=b.v=0;else moving=true;
        }
        for(int i=0;i<balls.size();i++)for(int j=0;j<i;j++){
            Ball a=balls.get(i),b=balls.get(j);
            float x=b.x-a.x,y=b.y-a.y,r=(float)Math.hypot(x,y);
            if(r>=48||r==0)continue;
            x/=r;y/=r;float delta=(48-r)/2;
            a.x-=delta*x;a.y-=delta*y;b.x+=delta*x;b.y+=delta*y;
            float push=Math.max(0,(a.u-b.u)*x+(a.v-b.v)*y)*.97f;
            a.u-=push*x;a.v-=push*y;b.u+=push*x;b.v+=push*y;
        }
        if(!moving){
            rolling=false;
            if(scratch){
                cue.u=cue.v=0;cue.y=730;
                boolean placed=false;
                for(cue.x=400;cue.x<=1600;cue.x+=60){
                    float x=120+(cue.x-400)%600,y=730-60*((int)(cue.x-400)/600);
                    boolean ok=true;for(Ball b:balls)if(Math.hypot(x-b.x,y-b.y)<50)ok=false;
                    if(ok){cue.x=x;cue.y=y;placed=true;break;}
                }
                if(!placed){cue.x=400;cue.y=730;}
                balls.add(cue);
            }
            if(scores[turn]>=4)end="Jogador "+(turn+1)+" venceu";
            if(!scored||scratch)turn=1-turn;
        }
    }
    void draw(Surface s){
        s.text("J"+(turn+1)+"     /     "+scores[0]+"   ×   "+scores[1]+"   •   Meta 4",400,32,40,white);
        s.box(26,60,748,890,44,0xff123a66);s.box(40,72,720,866,34,0xff0d2c50);
        s.box(62,78,676,844,28,0xff006451);
        for(int x:new int[]{68,732})for(int y:new int[]{88,500,912})s.dot(x,y,43,ink);
        if(aiming){
            for(int i=1;i<=8;i++)s.dot(cue.x+dx*i/8,cue.y+dy*i/8,5-i/3,0xcc66d9ff);
            s.line(cue.x-dx*.2f,cue.y-dy*.2f,cue.x-dx,cue.y-dy,12,0xff9fd8ff);
            float power=(float)Math.min(1,Math.hypot(dx,dy)/320);
            s.box(120,958,560,18,9,0xff16283f);
            s.box(120,958,560*power,18,9,power>.8?red:sky);
        }
        for(Ball b:balls){s.ball(b.x,b.y,24,b.id==0?white:b.id==7?navy:colors[b.id-1]);
            if(b.id>0)s.text(""+b.id,b.x,b.y,24,white);}
    }
}
