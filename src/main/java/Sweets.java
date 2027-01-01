package com.markys.arena;

class Sweets extends Classic {
    int[] a=new int[64];
    long cleared;int chain;
    int moves=25,score,sel=-1;
    Sweets(){help="Troque vizinhos para alinhar 3 ou mais doces. Meta de 1.500 pontos.";generate();}
    int fresh(){return 1+(int)(Math.random()*6);}
    void generate(){
        do{
            for(int i=0;i<64;i++)do{a[i]=fresh();}
            while((i%8>=2&&a[i]==a[i-1]&&a[i]==a[i-2])||(i>=16&&a[i]==a[i-8]&&a[i]==a[i-16]));
        }while(!possible());
    }
    long match(){
        long mask=0;
        for(int i=0;i<64;i++){
            if(i%8>=2&&a[i]==a[i-1]&&a[i]==a[i-2])mask|=7L<<(i-2);
            if(i>=16&&a[i]==a[i-8]&&a[i]==a[i-16])mask|=0x10101L<<(i-16);
        }
        return mask;
    }
    void swap(int i,int j){int t=a[i];a[i]=a[j];a[j]=t;}
    boolean possible(){
        for(int i=0;i<64;i++)for(int j:new int[]{i+1,i+8})if(j<64&&(j==i+8||i%8<7)){
            swap(i,j);long m=match();swap(i,j);if(m!=0)return true;
        }
        return false;
    }
    void tap(int x,int y){
        if(y>=800)return;
        int j=y/100*8+x/100,i=sel;sel=j;
        if(i<0||Math.abs(i%8-j%8)+Math.abs(i/8-j/8)!=1)return;
        swap(i,j);sel=-1;
        if(match()==0){swap(i,j);return;}
        cleared=0;moves--;int combo=1;long mask;
        while((mask=match())!=0){
            cleared|=mask;chain=combo;score+=10*combo++*Long.bitCount(mask);
            for(int col=0;col<8;col++){
                int dest=56+col;
                for(int k=dest;k>=0;k-=8)if((mask&(1L<<k))==0){a[dest]=a[k];dest-=8;}
                for(;dest>=0;dest-=8)a[dest]=fresh();
            }
        }
        if(score>=1500)end="Meta alcançada!";
        else if(moves==0)end=score+" pontos";
        else if(!possible())generate();
    }
    void draw(Surface s){
        for(int i=0;i<64;i++){
            int x=i%8*100,y=i/8*100,n=a[i]-1;
            s.box(x+3,y+3,94,94,21,sel==i?gold:((i+i/8)%2==0?0x90112045:0x90292852));
            s.dot(x+50,y+55,41,0x55000000);
            s.sprite(n,x+50,y+50,sel==i?98:87,sel==i?-9:0);
        }
        s.box(8,830,784,150,32,0xef151535);
        s.text(score+" / 1500",205,887,44,white);s.text(moves+" jogadas",610,887,36,gold);
        s.box(42,937,716,15,7,0xff3a3556);s.box(42,937,Math.min(716,score*716/1500),15,7,sky);
    }
}
