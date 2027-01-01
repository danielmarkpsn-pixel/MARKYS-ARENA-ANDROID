package com.markys.arena;
import java.util.*;

class SpaceAttack extends Classic {
    List<float[]> foes=new ArrayList<>(),shots=new ArrayList<>();
    List<float[]> sparks=new ArrayList<>();
    int x=400,target=400,time,hp=3,kills;
    boolean running;
    SpaceAttack(){help="Arraste para pilotar. Tiro automático. Destrua 30 drones.";}
    void tap(int x,int y){running=true;drag(x,y);}
    void drag(int x,int y){target=Math.min(750,Math.max(50,x));}
    boolean active(){return running;}
    void tick(){
        if(!running)return;
        x+=Math.max(-18,Math.min(18,target-x));
        if(time%10==0)shots.add(new float[]{x,830});
        if(time%Math.max(23,55-kills)==0)foes.add(new float[]{60+(float)Math.random()*680,108,time%2});
        time++;for(float[] a:sparks){a[0]+=a[2];a[1]+=a[3];a[4]--;}sparks.removeIf(a->a[4]<=0);
        for(float[] p:shots)p[1]-=17;
        shots.removeIf(p->p[1]<0);
        for(int i=foes.size()-1;i>=0;i--){
            float[] e=foes.get(i);e[1]+=3+kills*.12f;e[0]=Math.max(48,Math.min(752,e[0]+(float)Math.sin(time*.045+e[1]*.008)*(1+e[2])));
            boolean hit=false;
            for(float[] p:shots)if(Math.abs(e[0]-p[0])<41&&Math.abs(e[1]-p[1])<36){
                shots.remove(p);hit=true;kills++;
                for(int j=0;j<14;j++)sparks.add(new float[]{e[0],e[1],(float)Math.sin(j*2.4)*(3+j%5),(float)Math.cos(j*2.4)*(3+j%5),15});
                break;
            }
            if(hit||e[1]>875){foes.remove(i);if(!hit)hp--;}
        }
        if(hp<=0||kills>=30){running=false;end=hp<=0?"Fim • "+kills+" drones":"Setor protegido";}
    }
    void draw(Surface s){
        for(int i=0;i<96;i++)s.dot(i*317%800,(i*149+time*(1+i%3))%1000,1+i%3,0xff548ac4);
        for(float[] a:sparks)s.dot(a[0],a[1],a[4]/3,a[4]>8?white:gold);
        for(float[] p:shots){s.box(p[0]-11,p[1],22,46,10,0x3531baff);s.box(p[0]-4,p[1],8,34,4,sky);}
        for(float[] e:foes){
            s.dot(e[0],e[1],46,0x35ff335c);
            s.sprite(7+(int)e[2],e[0],e[1],92,(float)Math.sin(time*.05)*9);
        }
        for(int side:new int[]{-1,1}){
            s.line(x+side*21,908,x+side*21,961+time%18,13,0x8859ceff);
            s.line(x+side*21,908,x+side*21,941+time%18,6,white);
        }
        s.sprite(6,x,882,131,Math.max(-14,Math.min(14,(target-x)/6)));
        s.box(16,12,768,68,22,0xe6081731);
        for(int i=0;i<3;i++)s.box(44+57*i,37,48,17,7,hp>i?sky:0xff3c4058);
        s.text("WAVE  0"+Math.min(3,1+kills/10),397,48,30,white);
        s.text(kills+" / 30",673,48,35,gold);
        s.box(22,86,756*kills/30f,5,2,sky);
        if(!running&&end.isEmpty())button(s,"Toque para decolar",450);
    }
}
