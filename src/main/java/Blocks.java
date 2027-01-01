package com.markys.arena;
import java.util.Random;

final class Blocks {
    // Offsets in a 4-column local grid.
    static final int[][] forms={{0},{0,1},{0,4},{0,1,2},{0,4,8},{0,1,4,5},
        {0,4,8,9},{0,1,2,5},{0,4,5},{0,1,2,3},{0,4,8,12},{0,1,5,6},{1,4,5,6}};
    final int[] cells=new int[64], hand=new int[3];
    final Random random=new Random();
    int score,lines;
    Blocks(){deal();}
    void deal(){for(int i=0;i<3;i++)hand[i]=random.nextInt(forms.length);}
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
        float best=.81f;int pos=-1;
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
        for(int i=0;i<64;i++)if(((rows>>(i/8)|cols>>(i%8))&1)!=0)cells[i]=0;
        score+=forms[type].length+10*lines*lines;
        if(hand[0]+hand[1]+hand[2]==-3)deal();
        return true;
    }
    boolean over(){
        for(int i=0;i<3;i++)for(int p=0;p<64;p++)if(fits(i,p))return false;
        return true;
    }
}
