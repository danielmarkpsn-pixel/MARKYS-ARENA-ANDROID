package com.markys.arena;

class Sweets extends Classic {
    static final int[] scene={0x90292852,0x90337184,0x90843865,0x905255a6};
    int[] a=new int[64];
    long cleared;int chain;
    int level=1,goal=1500,buff,bombs=1,types=5,bad=-1;long badAt;
    static final int LIMIT=60;
    long ice;
    boolean won(){return score>=goal&&ice==0;}
    void thaw(long mask){
        long area=mask|(mask<<8)|(mask>>>8)|((mask&0x7f7f7f7f7f7f7f7fL)<<1)|((mask&0xfefefefefefefefeL)>>>1);
        score+=60*Long.bitCount(ice&area);
        ice&=~area;
    }
    void stage(int n){
        level=n;goal=1500+110*(n-1);moves=25+(n-1)/3;
        // Dificuldade de verdade por fase: 5 doces no começo, 6 a partir da
        // fase 12 (menos combinações), gelo e meta crescendo junto.
        int wanted=n>=12?6:5;
        if(wanted!=types){types=wanted;generate();}
        bad=-1;
        java.util.Random layout=new java.util.Random(991L*n);
        ice=0;
        for(int i=0;i<2+(n-1)/5;i++){
            int p;do{p=layout.nextInt(32);}while((ice&(1L<<p))!=0);
            ice|=(1L<<p)|(1L<<(63-p));
        }
        help="Fase "+level+"  •  Meta "+goal+" pts e gelo zerado. Combine perto do gelo; 4 doces ativam ×2.";
    }
    int moves=25,score,sel=-1;
    Sweets(){help="Troque vizinhos para alinhar 3 ou mais doces. Meta de 1.500 pontos.";generate();}
    int fresh(){return 1+(int)(Math.random()*types);}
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
        if(!end.isEmpty())return;
        if(y>=800){
            if(y>=830&&y<=930&&x>=590&&x<=790&&bombs>0&&moves>0){bombs--;moves+=4;sel=-1;event(4,690,880);}
            return;
        }
        int j=y/100*8+x/100,i=sel;sel=j;
        if(i<0||Math.abs(i%8-j%8)+Math.abs(i/8-j/8)!=1){event(1,x,y);return;}
        swap(i,j);sel=-1;
        if(match()==0){swap(i,j);bad=j;badAt=System.currentTimeMillis();event(3,x,y);return;}
        bad=-1;event(2,x,y);
        boolean doubled=buff>0;if(doubled)buff--;cleared=0;moves--;int combo=1;long mask;
        while((mask=match())!=0){
            thaw(mask);cleared|=mask;chain=combo;int count=Long.bitCount(mask);
            score+=(doubled?20:10)*combo++*count;
            if(count>=4)buff=3;
            if(count>=5)bombs=Math.min(3,bombs+1);
            for(int col=0;col<8;col++){
                int dest=56+col;
                for(int k=dest;k>=0;k-=8)if((mask&(1L<<k))==0){a[dest]=a[k];dest-=8;}
                for(;dest>=0;dest-=8)a[dest]=fresh();
            }
        }
        if(won())end="Meta alcançada!";
        else if(moves==0)end=score+" pontos";
        else if(!possible())generate();
    }
    void draw(Surface s){
        for(int i=0;i<64;i++){
            int x=i%8*100,y=i/8*100,n=a[i]-1;
            s.box(x+3,y+3,94,94,21,sel==i?gold:((i+i/8)%2==0?0x90112045:scene[(level-1)/6%scene.length]));
            s.dot(x+50,y+55,41,0x55000000);
            s.sprite(n,x+50,y+50,sel==i?98:87,sel==i?-9:0);
            if(bad==i&&System.currentTimeMillis()-badAt<420){
                s.line(x+22,y+22,x+78,y+78,9,red);s.line(x+78,y+22,x+22,y+78,9,red);
            }
            if((ice&(1L<<i))!=0){
                s.box(x+4,y+4,92,92,20,0x6737eaff);
                for(int k:new int[]{1,-1}){
                    s.line(x+50+k*40,y+50+k*15,x+50+k*40,y+50+k*37,6,white);
                    s.line(x+50+k*40,y+50+k*37,x+50+k*10,y+50+k*37,6,sky);
                }
            }
        }
        s.box(8,830,784,150,32,0xef151535);
        s.text("FASE "+level+"    "+score+" / "+goal,199,880,32,white);
        s.text("GELO   "+Long.bitCount(ice),199,914,24,sky);
        s.text(moves+" jog.",490,875,30,moves<=5?red:gold);
        if(buff>0)s.text("×2   •   "+buff,490,911,23,sky);
        s.box(610,843,165,72,20,bombs>0?0xff006ece:navy);
        s.text("+4   ×"+bombs,692,879,30,white);
        s.box(42,937,716,15,7,0xff16283f);s.box(42,937,Math.min(716,score*716/goal),15,7,sky);
        // Marcas de estrela na barra: meta, meta com folga de jogadas.
        for(int mark:new int[]{358,537,716})s.box(42+mark-2,933,4,23,2,white);
    }
}
