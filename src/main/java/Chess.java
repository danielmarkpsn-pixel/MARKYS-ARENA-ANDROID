package com.markys.arena;
import java.util.*;

class Chess extends Classic {
    // Pawn, knight, bishop, rook, queen, king. Positive pieces start below.
    int[] a=new int[64];
    int side=1,sel=-1,ep=-1,promotion=-1,half=0,lastFrom=-1,lastTo=-1,captures;
    long moved;
    Map<String,Integer> repeats=new HashMap<>();
    Chess(){
        int[] back={4,2,3,5,6,3,2,4};
        for(int i=0;i<8;i++){a[i]=-back[i];a[i+8]=-1;a[i+48]=1;a[i+56]=back[i];}
        help="Dois jogadores • Toque na peça e no destino. Meta: xeque-mate.";
        record();
    }
    boolean reaches(int i,int j,boolean attack){
        if(i==j||a[i]==0)return false;
        int dx=j%8-i%8,dy=j/8-i/8,x=Math.abs(dx),y=Math.abs(dy);
        int kind=Math.abs(a[i]),s=Integer.signum(a[i]);
        if(kind==1){
            if(x==1&&dy==-s)return attack||a[j]!=0||j==ep;
            return !attack&&x==0&&a[j]==0&&(dy==-s||
                (dy==-2*s&&i/8==(s==1?6:1)&&a[i-8*s]==0));
        }
        if(kind==2)return x*y==2;
        if(kind==6)return Math.max(x,y)==1;
        if(x==y?kind==4:(x*y!=0||kind==3))return false;
        int step=Integer.signum(dx)+8*Integer.signum(dy);
        for(int k=i+step;k!=j;k+=step)if(a[k]!=0)return false;
        return true;
    }
    boolean attacked(int j){
        for(int i=0;i<64;i++)if(a[i]*side<0&&reaches(i,j,true))return true;
        return false;
    }
    boolean check(){
        for(int i=0;i<64;i++)if(a[i]==side*6)return attacked(i);
        return true;
    }
    boolean legal(int i,int j){
        if(a[i]*side<=0||a[j]*side>0||Math.abs(a[j])==6)return false;
        if(!reaches(i,j,false)){
            if(a[i]!=6*side||i!=(side==1?60:4)||Math.abs(j-i)!=2)return false;
            int rook=j>i?i+3:i-4;
            if((moved&((1L<<i)|(1L<<rook)))!=0||a[rook]!=4*side||check())return false;
            for(int k=Math.min(i,rook)+1;k<Math.max(i,rook);k++)if(a[k]!=0)return false;
            if(!legal(i,(i+j)/2))return false;
        }
        int[] save=a;a=a.clone();shift(i,j);boolean ok=!check();a=save;return ok;
    }
    void shift(int i,int j){
        if(j==ep&&Math.abs(a[i])==1&&i%8!=j%8)a[j+8*side]=0;
        if(Math.abs(a[i])==6&&Math.abs(i-j)==2){
            int rook=j>i?i+3:i-4;a[(i+j)/2]=a[rook];a[rook]=0;
        }
        a[j]=a[i];a[i]=0;
    }
    int record(){
        long rights=0;
        for(int k:new int[]{4,60})for(int r:new int[]{k-4,k+3})
            if((moved&((1L<<k)|(1L<<r)))==0)rights|=1L<<r;
        int target=-1;
        if(ep>=0)for(int i=0;i<64;i++)if(a[i]==side&&legal(i,ep))target=ep;
        return repeats.merge(Arrays.toString(a)+":"+side+":"+rights+":"+target,1,Integer::sum);
    }
    void finish(){
        side=-side;promotion=-1;sel=-1;
        boolean any=false;int material=0;
        for(int i=0;i<64;i++){
            int p=Math.abs(a[i]);
            if(p!=0&&p!=6)material+=p==2||p==3?1:2;
            if(!any&&a[i]*side>0)for(int j=0;j<64;j++)if(legal(i,j)){any=true;break;}
        }
        if(!any)end=check()?(side==1?"Mate • Pretas vencem":"Mate • Brancas vencem"):"Empate por afogamento";
        else if(half>=100||material<2||record()>=3)end="Empate";
    }
    void tap(int x,int y){
        if(!end.isEmpty())return;
        if(promotion>=0){
            if(y>=840){a[promotion]=side*(5-x/200);finish();}
            return;
        }
        if(y>=800)return;
        int j=x/100+8*(y/100);
        if(a[j]*side>0){sel=j;event(1,x,y);return;}
        if(sel<0||!legal(sel,j)){event(3,x,y);return;}
        boolean pawn=Math.abs(a[sel])==1;
        if(a[j]!=0)captures++;
        lastFrom=sel;lastTo=j;
        event(a[j]!=0?2:1,x,y);
        half=pawn||a[j]!=0?0:half+1;
        moved|=(1L<<sel)|(1L<<j);
        shift(sel,j);ep=pawn&&Math.abs(sel-j)==16?(sel+j)/2:-1;
        if(pawn&&(j<8||j>=56))promotion=j;else finish();
    }
    void draw(Surface s){
        for(int i=0;i<64;i++){
            int x=i%8*100,y=i/8*100;
            s.box(x,y,100,100,0,i==sel?0xff0089cc:(i==lastFrom||i==lastTo)?0xff1d7fc4:(i+i/8)%2==0?0xffa2bfd4:0xff42628b);
            if(a[i]==side*6&&check())s.box(x+4,y+4,92,92,10,0x66ff5068);
            if(i%8==0)s.text(""+(8-i/8),x+14,y+20,22,(i+i/8)%2==0?0xff42628b:0xffa2bfd4);
            if(i>=56)s.text("abcdefgh".substring(i%8,i%8+1),x+86,y+86,22,(i+i/8)%2==0?0xff42628b:0xffa2bfd4);
            if(a[i]!=0){
                String piece=" ♟♞♝♜♛♚".substring(Math.abs(a[i]),Math.abs(a[i])+1);
                s.text(piece,x+50,y+53,78,0x77000000);s.text(piece,x+50,y+49,78,a[i]>0?white:ink);
            }
            if(sel>=0&&promotion<0&&legal(sel,i))s.dot(x+50,y+50,13,gold);
        }
        if(promotion>=0)for(int i=0;i<4;i++){
            s.box(12+200*i,845,176,110,22,0xff0d2c50);
            s.text(new String[]{"Dama","Torre","Bispo","Cavalo"}[i],100+200*i,900,38,sky);
        }
        else{
            int material=0;int[] value={0,1,3,3,5,9,0};
            for(int piece:a)material+=Integer.signum(piece)*value[Math.abs(piece)];
            s.text((side==1?"Brancas":"Pretas")+(check()?"  •  Xeque":"")+
                (material!=0?"   •   "+(material>0?"Brancas +"+material:"Pretas +"+-material):"")+
                "   •   Capturas "+captures,400,900,40,sky);
        }
    }
}
