package com.markys.arena;
import java.util.*;

class SpaceAttack extends Classic {
    List<float[]> foes=new ArrayList<>(),shots=new ArrayList<>();
    List<float[]> sparks=new ArrayList<>();
    int x=400,target=400,time,hp=3,kills;
    int level=1,goal=30,triple,shield,charge,pulse,pickups,leaks;
    List<float[]> loot=new ArrayList<>();
    static final int LIMIT=30;
    int boss,maxBoss,cycle,aim,grace;
    float bx=400;
    boolean duel(){return kills>=goal&&boss>0;}
    boolean won(){return hp>0&&kills>=goal&&boss==0;}
    void stage(int n){level=n;goal=22+n;boss=maxBoss=n%3==0?10+n:0;help="Setor "+n+"  •  Destrua "+goal+" drones"+(boss>0?" e o guardião":"")+". Ondas a cada 10; pulso com 6 cargas.";}
    void explode(float[] e){
        kills++;charge=Math.min(6,charge+1);
        if(kills%4==0)loot.add(new float[]{e[0],e[1],kills%8});
        for(int j=0;j<26;j++)sparks.add(new float[]{e[0],e[1],(float)Math.sin(j*2.4)*(3+j%9),(float)Math.cos(j*2.4)*(3+j%9),22});
    }
    void check(){if(hp<=0||won()){running=false;end=hp<=0?"Fim • "+kills+" drones":"Setor protegido";}}
    boolean running;
    SpaceAttack(){help="Arraste para pilotar. Tiro automático. Destrua 30 drones.";}
    void tap(int x,int y){
        if(!end.isEmpty())return;
        if(y>=918&&x>=570){
            // The pulse button never steers the ship, charged or not.
            if(charge==6&&duel()){
                strike(6);pulse=18;charge=0;check();
            }else if(charge==6&&!foes.isEmpty()){
                for(float[] e:foes)explode(e);
                foes.clear();pulse=18;charge=0;check();
            }
            return;
        }
        running=true;drag(x,y);}
    void drag(int x,int y){target=Math.min(750,Math.max(50,x));}
    boolean active(){return running;}
    void strike(int amount){
        boss=Math.max(0,boss-amount);
        if(boss==0)event(4,(int)bx,195);
        for(int i=0;i<(boss==0?84:12);i++)sparks.add(new float[]{bx,195,(float)Math.sin(i*2.4)*(3+i%11),(float)Math.cos(i*2.4)*(3+i%11),24});
    }
    int period(){return boss*2>maxBoss?118:89;}
    void guardian(){
        foes.clear();
        bx=400+245*(float)Math.sin(time*(.018+level*.00025));
        if(grace>0)grace--;
        if(cycle==0)aim=x;
        if(cycle>=48&&cycle<63&&grace==0&&Math.abs(x-aim)<74){
            if(shield>0)shield--;else hp--;
            grace=28;
        }
        cycle=(cycle+1)%period();
        for(int j=shots.size()-1;j>=0&&boss>0;j--){
            float[] p=shots.get(j);
            if(Math.abs(p[0]-bx)<100&&Math.abs(p[1]-196)<52){
                shots.remove(j);strike(1);charge=Math.min(6,charge+1);
            }
        }
        check();
    }
    void tick(){
        if(!running)return;
        x+=Math.max(-24,Math.min(24,target-x));
        if(triple>0)triple--;if(pulse>0)pulse--;
        if(time%10==0){
            shots.add(new float[]{x,830});
            if(triple>0)for(int side:new int[]{-1,1})shots.add(new float[]{x+side*52,850});
        }
        for(int j=loot.size()-1;j>=0;j--){
            float[] item=loot.get(j);item[1]+=6;
            if(Math.abs(x-item[0])<77&&Math.abs(item[1]-868)<60){
                if(item[2]==0)shield=1;else triple=360;
                loot.remove(j);pickups++;
            }else if(item[1]>980)loot.remove(j);
        }
        if(!duel()&&time%Math.max(26,54-kills/2-level)==0){
            float center=154+(float)Math.random()*492;
            // A partir do setor 6, drone blindado (2 tiros, anel dourado).
            boolean armored=level>=6&&(time/97)%4==0;
            foes.add(new float[]{center,108,armored?2:(time/7)%2,armored?2:1});
            if(level>=4&&kills%5==3)foes.add(new float[]{center+(center>400?-122:122),80,1,1});
        }
        time++;for(float[] a:sparks){a[0]+=a[2];a[1]+=a[3];a[4]--;}sparks.removeIf(a->a[4]<=0);
        for(float[] p:shots)p[1]-=17;
        shots.removeIf(p->p[1]<0);
        if(duel()){guardian();return;}
        for(int i=foes.size()-1;i>=0;i--){
            float[] e=foes.get(i);e[1]+=3+level*.105f+kills*.047f+(kills/10)*.22f;e[0]=Math.max(48,Math.min(752,e[0]+(float)Math.sin(time*.045+e[1]*.008)*(1+e[2])));
            boolean hit=false;
            for(float[] p:shots)if(Math.abs(e[0]-p[0])<41&&Math.abs(e[1]-p[1])<36){
                shots.remove(p);
                if(e.length>3&&e[3]>1){e[3]--;event(1,(int)e[0],(int)e[1]);
                    for(int j=0;j<10;j++)sparks.add(new float[]{e[0],e[1],(float)Math.sin(j*2.4)*4,(float)Math.cos(j*2.4)*4,12});
                    break;}
                hit=true;explode(e);
                for(int j=0;j<14;j++)sparks.add(new float[]{e[0],e[1],(float)Math.sin(j*2.4)*(3+j%5),(float)Math.cos(j*2.4)*(3+j%5),15});
                break;
            }
            // A collision costs hull/shield at once. A drone that slips
            // past far from the ship is forgiven three times; every fourth
            // breach costs hull/shield, so parking cannot stall the sector.
            if(hit)foes.remove(i);
            else if(e[1]>875){
                foes.remove(i);
                if(Math.abs(e[0]-x)<70||++leaks%4==0){if(shield>0)shield--;else hp--;}
            }
        }
        check();
    }
    void draw(Surface s){
        if(level%3==0)for(int i=0;i<12;i++){float y=(i*193+time*3)%1250-150;s.line(i*117%850,y,i*117%850-55,y+120,3,0x604abfff);}
        if(level%3==2)for(int i=0;i<15;i++){float y=(i*237+time*2)%1100-50;int px=i*179%800;s.dot(px,y,9+i,0xff344068);s.dot(px+3,y+4,8+i,0xff192341);}
        for(int i=0;i<96;i++)s.dot(i*317%800,(i*149+time*(1+i%3))%1000,1+i%3,0xff548ac4);
        if(duel()){
            if(cycle>0&&cycle<64){
                boolean fire=cycle>48;
                s.line(aim,180,aim,916,fire?100:96,fire?0xcaff304d:0x44ff304d);
                s.line(aim,180,aim,916,fire?19:3,fire?white:red);
                if(!fire)s.text("!",aim,768,48,gold);
            }
            for(int side:new int[]{-1,1}){
                s.line(bx,166,bx+side*112,225,39,0xff6b438f);
                s.line(bx,166,bx+side*112,225,8,gold);
                s.dot(bx+side*112,225,16,red);
            }
            s.sprite(8,bx,193,156,0);
            s.dot(bx,193,19+time%9,0x98ff2244);s.dot(bx,193,11,white);
            s.box(190,106,420,11,5,navy);s.box(190,106,420f*boss/maxBoss,11,5,red);
        }
        for(float[] item:loot){
            s.dot(item[0],item[1],38,item[2]==0?sky:gold);
            s.dot(item[0],item[1],32,navy);
            s.text(item[2]==0?"◈":"×3",item[0],item[1],28,white);
        }
        if(shield>0)s.dot(x,882,85,0x6026c8ff);
        if(pulse>0)s.dot(x,882,70*(19-pulse),0x4545ceff);
        for(float[] a:sparks)s.dot(a[0],a[1],a[4]/3,a[4]>8?white:gold);
        for(float[] p:shots){s.box(p[0]-11,p[1],22,46,10,0x3531baff);s.box(p[0]-4,p[1],8,34,4,sky);}
        for(float[] e:foes){
            s.dot(e[0],e[1],46,e[2]==2?0x55ffc64d:0x35ff335c);
            s.sprite(7+(e[2]==2?1:(int)e[2]),e[0],e[1],92,(float)Math.sin(time*.05)*9);
            if(e[2]==2&&e.length>3&&e[3]>1){
                s.dot(e[0]-14,e[1]-52,7,gold);s.dot(e[0]+14,e[1]-52,7,gold);
            }
        }
        for(int side:new int[]{-1,1}){
            s.line(x+side*21,908,x+side*21,961+time%18,13,0x8859ceff);
            s.line(x+side*21,908,x+side*21,941+time%18,6,white);
        }
        s.sprite(6,x,882,131,Math.max(-14,Math.min(14,(target-x)/6)));
        s.box(16,12,768,68,22,0xe6081731);
        for(int i=0;i<3;i++)s.box(44+57*i,37,48,17,7,hp>i?sky:0xff3c4058);
        s.text("SETOR  "+level,397,48,30,white);
        s.text(duel()?"CHEFE "+boss:kills+" / "+goal,673,48,35,gold);
        s.box(22,86,756f*Math.min(goal,kills)/goal,5,2,sky);
        s.box(570,918,219,68,22,charge==6?0xff266cee:navy);
        s.text("PULSO "+charge+"/6",680,952,26,charge==6?white:sky);
        if(triple>0)s.text("×3   "+(1+triple/60)+"s",104,955,30,gold);
        if(!running&&end.isEmpty())button(s,"Toque para decolar",450);
    }
}
