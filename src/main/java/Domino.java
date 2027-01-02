package com.markys.arena;
import java.util.*;

class Domino extends Classic {
    List<Integer> hand=new ArrayList<>(),bot=new ArrayList<>(),deck=new ArrayList<>();
    LinkedList<Integer> line=new LinkedList<>();
    int sel=-1,passes=0,youPoints,cpuPoints,rounds;
    Domino(){
        for(int i=0;i<=6;i++)for(int j=i;j<=6;j++)deck.add(i*10+j);
        Collections.shuffle(deck);
        for(int i=0;i<7;i++){hand.add(deck.remove(0));bot.add(deck.remove(0));}
        help="Escolha uma pedra e toque na ponta. Meta da partida: 100 pts no placar.";
    }
    boolean fits(int p,boolean left){
        if(line.isEmpty())return true;
        int n=left?line.getFirst()/10:line.getLast()%10;
        return n==p/10||n==p%10;
    }
    int option(List<Integer> h){
        for(int p:h)if(fits(p,true)||fits(p,false))return p;
        return -1;
    }
    int sum(List<Integer> h){int v=0;for(int p:h)v+=p/10+p%10;return v;}
    void put(List<Integer> h,int p,boolean left){
        if(p<0){
            if(++passes==2){
                rounds++;
                if(sum(hand)<sum(bot))youPoints+=sum(bot)-sum(hand);
                else if(sum(bot)<sum(hand))cpuPoints+=sum(hand)-sum(bot);
                end=sum(hand)==sum(bot)?"Empate":sum(hand)<sum(bot)?"Você venceu":"CPU venceu";
                event(end.equals("Você venceu")?4:3,400,300);
            }
            return;
        }
        passes=0;h.remove(Integer.valueOf(p));
        event(h==hand?1:2,400,300);
        if(!line.isEmpty()&&(left?p%10!=line.getFirst()/10:p/10!=line.getLast()%10))p=p%10*10+p/10;
        if(left)line.addFirst(p);else line.addLast(p);
        if(h.isEmpty()){
            rounds++;
            if(h==hand)youPoints+=sum(bot);else cpuPoints+=sum(hand);
            end=h==hand?"Você venceu":"CPU venceu";
            event(h==hand?4:3,400,300);
        }
    }
    int botChoice(){
        // The CPU sheds its heaviest playable tile instead of the first fit,
        // so it stops handing the player free endgame points.
        int best=-1;
        for(int p:bot)if((fits(p,true)||fits(p,false))&&(best<0||p/10+p%10>best/10+best%10))best=p;
        return best;
    }
    void tap(int x,int y){
        if(!end.isEmpty()||y<390)return;
        // Buying or passing is forced when nothing fits: one tap anywhere
        // below the table does it, no need to hit the button exactly.
        if(y>=550&&option(hand)>=0){
            int i=x/100+8*((y-550)/145);
            if(i<hand.size()){sel=hand.get(i);event(fits(sel,true)||fits(sel,false)?1:3,x,y);}
            return;
        }
        if(option(hand)<0){
            if(!deck.isEmpty()){hand.add(deck.remove(0));return;}
            put(hand,-1,false);
        }else{
            if(sel<0||!fits(sel,x<400))return;
            put(hand,sel,x<400);
        }
        sel=-1;if(!end.isEmpty())return;
        while(option(bot)<0&&!deck.isEmpty())bot.add(deck.remove(0));
        int p=botChoice();put(bot,p,p>=0&&fits(p,true));
    }
    void half(Surface s,int n,int x,int y,int r){
        if(n%2==1)s.dot(x,y,r,ink);
        for(int i:new int[]{-1,1}){
            if(n>=2)s.dot(x+3*r*i,y+3*r*i,r,ink);
            if(n>=4)s.dot(x+3*r*i,y-3*r*i,r,ink);
            if(n==6)s.dot(x+3*r*i,y,r,ink);
        }
    }
    void draw(Surface s){
        s.text("CPU   "+bot.size()+"     /     Monte   "+deck.size(),400,45,38,white);
        s.box(60,58,680,14,7,0xff16283f);
        s.box(60,58,680f*Math.min(100,youPoints)/100,14,7,sky);
        s.text("Placar  "+youPoints+" × "+cpuPoints+"  /  100",400,392,30,sky);
        int i=0;
        for(int p:line){
            int x=12+i%7*112,y=100+i/7*67;
            s.box(x,y,106,57,8,white);s.line(x+53,y+5,x+53,y+52,2,navy);
            half(s,p/10,x+26,y+28,5);half(s,p%10,x+79,y+28,5);i++;
        }
        if(option(hand)<0)button(s,deck.isEmpty()?"Passar":"Comprar pedra",417);
        else for(int k=0;k<2;k++){
            boolean left=k==0;
            s.box(10+400*k,410,380,102,22,sel>=0&&fits(sel,left)?0xff0073ce:navy);
            s.text(line.isEmpty()?"Abrir mesa":left?"‹   "+line.getFirst()/10:line.getLast()%10+"   ›",200+400*k,461,40,white);
        }
        i=0;
        for(int p:hand){
            int x=50+i%8*100,y=620+i/8*145;
            s.box(x-40,y-67,80,134,12,p==sel?gold:fits(p,true)||fits(p,false)?white:0xff768ca7);
            half(s,p/10,x,y-33,7);half(s,p%10,x,y+33,7);s.line(x-30,y,x+30,y,2,navy);i++;
        }
    }
}
