package com.markys.arena;
import java.util.Random;

final class Blocks {
    // Offsets in a 4-column local grid.
    static final int[][] forms={{0},{0,1},{0,4},{0,1,2},{0,4,8},{0,1,4,5},
        {0,4,8,9},{0,1,2,5},{0,4,5},{0,1,2,3},{0,4,8,12},{0,1,5,6},{1,4,5,6}};
    final int[] cells=new int[64], hand=new int[3];
    final Random random=new Random();
    int score,lines;long clearedMask;int gemsCleared;
    static final int LIMIT=50;
    long gems;
    int streak;
    boolean won(int goal){return score>=goal&&gems==0;}
    void stage(int level){
        Random map=new Random(7919L*level);
        int count=2+(level-1)/6;
        for(int i=0;i<count;i++){
            int p;
            do{p=map.nextInt(64);}while(cells[p]!=0);
            gems|=1L<<p;cells[p]=1+i%5;
        }
        // No completed row or column on entry.
        for(int i=0;i<8;i++){
            for(long lane:new long[]{255L<<(8*i),0x0101010101010101L<<i}){
                if((lane&gems)==lane){int p=Long.numberOfTrailingZeros(lane);cells[p]=0;gems&=~(1L<<p);}
            }
        }
        deal();
    }
    Blocks(){deal();}
    void deal(){
        for(int i=0;i<3;i++)hand[i]=random.nextInt(forms.length);
        // Fair deal: at least two of the three pieces must fit the current
        // board, so a run does not die purely on an unlucky draw while other
        // forms would still fit. The third piece stays fully random.
        java.util.List<Integer> fitting=new java.util.ArrayList<>();
        for(int t=0;t<forms.length;t++)
            for(int p=0;p<64;p++)if(fitsForm(t,p)){fitting.add(t);break;}
        int have=0;
        for(int i=0;i<3;i++)for(int p=0;p<64;p++)if(fits(i,p)){have++;break;}
        for(int i=0;i<3&&have<2&&!fitting.isEmpty();i++){
            boolean fits=false;
            for(int p=0;p<64;p++)if(fits(i,p)){fits=true;break;}
            if(!fits){hand[i]=fitting.get(random.nextInt(fitting.size()));have++;}
        }
    }
    boolean fitsForm(int type,int pos){
        for(int offset:forms[type]){
            int x=pos%8+offset%4,y=pos/8+offset/4;
            if(x>=8||y>=8||cells[y*8+x]!=0)return false;
        }
        return true;
    }
    boolean fits(int slot,int pos){
        if(slot<0||slot>=3||hand[slot]<0||pos<0||pos>=64)return false;
        for(int offset:forms[hand[slot]]){
            int x=pos%8+offset%4,y=pos/8+offset/4;
            if(x>=8||y>=8||cells[y*8+x]!=0)return false;
        }
        return true;
    }
    int snap(int slot,float x,float y){
        if(slot<0||slot>=3||hand[slot]<0||x<0||x>=8||y<0||y>=8)return -1;
        int width=1,height=1;
        for(int a:forms[hand[slot]]){width=Math.max(width,a%4+1);height=Math.max(height,a/4+1);}
        x=Math.max(0,Math.min(8-width,x-width*.5f));
        y=Math.max(0,Math.min(8-height,y-height*.5f));
        float best=1.44f;int pos=-1;
        for(int k=0;k<64;k++){
            float dx=x-k%8,dy=y-k/8,d=dx*dx+dy*dy;
            if(d<best&&fits(slot,k)){pos=k;best=d;}
        }
        return pos;
    }
    boolean place(int slot,int pos){
        if(!fits(slot,pos))return false;
        int type=hand[slot];
        for(int d:forms[type])cells[pos+d%4+8*(d/4)]=1+type%5;
        hand[slot]=-1;
        int rows=255,cols=255;
        for(int i=0;i<64;i++)if(cells[i]==0){
            rows&=~(1<<(i/8));cols&=~(1<<(i%8));
        }
        lines=Integer.bitCount(rows)+Integer.bitCount(cols);
        clearedMask=0;
        for(int i=0;i<64;i++)if(((rows>>(i/8)|cols>>(i%8))&1)!=0){
            clearedMask|=1L<<i;
            if((gems&(1L<<i))!=0)gemsCleared++;
            cells[i]=0;gems&=~(1L<<i);
        }
        streak=lines==0?0:streak+1;
        score+=Math.max(0,streak-1)*8;
        score+=forms[type].length+15*lines*lines;
        if(hand[0]+hand[1]+hand[2]==-3)deal();
        return true;
    }
    boolean over(){
        for(int i=0;i<3;i++)for(int p=0;p<64;p++)if(fits(i,p))return false;
        return true;
    }
}
