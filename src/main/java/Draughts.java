package com.markys.arena;
import java.util.*;

final class Draughts {
    int[] cells=new int[64];
    int side=1, quiet=0, winner=0;
    List<Move> legal;
    Map<String,Integer> history=new HashMap<>();
    static class Move {
        final int from,to,victim,count;
        Move(int a,int b,int v,int n){from=a;to=b;victim=v;count=n;}
    }
    Draughts(){
        for(int i=0;i<64;i++)if((i+i/8)%2==1)
            cells[i]=i<24?-1:i>=40?1:0;
        refresh();
    }
    void refresh(){
        legal=options(-1);
        if(legal.isEmpty()){winner=-side;return;}
        String key=side+Arrays.toString(cells);
        if(history.merge(key,1,Integer::sum)>=3||quiet>=40)winner=3;
    }
    // A captured piece blocks its square until the sequence ends.
    List<Move> options(int only){
        List<Move> all=new ArrayList<>();
        int max=0;
        for(int a=0;a<64;a++){
            if((only>=0&&only!=a)||cells[a]*side<=0||Math.abs(cells[a])>2)continue;
            boolean king=Math.abs(cells[a])==2;
            for(int dx:new int[]{-1,1})for(int dy:new int[]{-1,1}){
                int victim=-1;
                for(int x=a%8+dx,y=a/8+dy;x>=0&&x<8&&y>=0&&y<8;x+=dx,y+=dy){
                    int b=y*8+x;
                    if(cells[b]!=0){
                        if(victim>=0||cells[b]*side>0||Math.abs(cells[b])>2)break;
                        victim=b;continue;
                    }
                    int count=0;
                    if(victim>=0){
                        int old=cells[victim];
                        cells[victim]=9;cells[b]=cells[a];cells[a]=0;
                        List<Move> tail=options(b);
                        count=1+(tail.isEmpty()?0:tail.get(0).count);
                        cells[a]=cells[b];cells[b]=0;cells[victim]=old;
                    }else if(only>=0||(!king&&dy!= -side)){
                        if(!king)break;
                        continue;
                    }
                    if(count>max){max=count;all.clear();}
                    if(count==max)all.add(new Move(a,b,victim,count));
                    if(!king)break;
                }
            }
        }
        return all;
    }
    void play(Move move){
        if(winner!=0||!legal.contains(move))return;
        int b=move.to;
        cells[b]=cells[move.from];cells[move.from]=0;
        if(move.victim>=0)cells[move.victim]=9;
        if(move.count>1){legal=options(b);return;}
        for(int i=0;i<64;i++)if(cells[i]==9)cells[i]=0;
        quiet=move.count==0&&Math.abs(cells[b])==2?quiet+1:0;
        if(b/8==(side==1?0:7))cells[b]=side*2;
        side=-side;refresh();
    }
    Move computer(){
        Move choice=null;double best=-1000;
        for(Move m:legal){
            double value=m.count*10+(Math.abs(cells[m.from])==1&&m.to/8==7?6:0)
                -Math.abs(m.to%8-3.5)*.25+Math.random();
            if(value>best){choice=m;best=value;}
        }
        return choice;
    }
}
