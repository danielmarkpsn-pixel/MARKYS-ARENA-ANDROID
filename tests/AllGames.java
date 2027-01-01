package com.markys.arena;

class AllGames {
    static void move(Chess c,int i,int j){
        assert c.legal(i,j):i+" -> "+j;
        c.tap(i%8*100,i/8*100);c.tap(j%8*100,j/8*100);
    }
    static int count(Chess c,int depth){
        if(depth==0)return 1;
        int n=0;
        for(int i=0;i<64;i++)if(c.a[i]*c.side>0)for(int j=0;j<64;j++)if(c.legal(i,j)){
            Chess d=new Chess();d.a=c.a.clone();d.side=c.side;d.moved=c.moved;d.ep=c.ep;
            move(d,i,j);n+=count(d,depth-1);
        }
        return n;
    }
    public static void main(String[] args){
        Chess c=new Chess();assert count(c,3)==8902;
        move(c,53,45);move(c,12,28);move(c,54,38);move(c,3,39);
        assert c.end.contains("Mate");
        c=new Chess();move(c,52,36);move(c,8,16);move(c,36,28);move(c,11,27);move(c,28,19);assert c.a[27]==0;
        c=new Chess();c.a[61]=c.a[62]=0;move(c,60,62);assert c.a[61]==4;
        for(int trial=0;trial<60;trial++){
            Domino d=new Domino();
            for(int k=0;k<100&&d.end.isEmpty();k++){
                int p=d.option(d.hand);
                if(p>=0){int i=d.hand.indexOf(p);d.tap(i%8*100+40,600+i/8*145);}
                d.tap(d.fits(p,true)?100:600,460);
                assert d.hand.size()+d.deck.size()+d.line.size()+d.bot.size()==28;
                for(int j=1;j<d.line.size();j++)assert d.line.get(j-1)%10==d.line.get(j)/10;
            }
            assert !d.end.isEmpty();
            Sweets sw=new Sweets();assert sw.match()==0&&sw.possible();
            outer:for(int i=0;i<64;i++)for(int j:new int[]{i+1,i+8})if(j<64&&(j==i+8||i%8<7)){
                sw.tap(i%8*100,i/8*100);sw.tap(j%8*100,j/8*100);if(sw.score>0)break outer;
            }
            assert sw.moves==24&&sw.match()==0&&sw.score>=30;
        }
        Pool p=new Pool();p.tap(400,500);p.drag(400,820);p.release();
        for(int i=0;i<2000&&p.rolling;i++)p.tick();
        assert !p.rolling&&p.balls.contains(p.cue)&&p.balls.size()+p.scores[0]+p.scores[1]==8;
        for(int i=1;i<=Blocks.LIMIT;i++){Blocks b=new Blocks();b.stage(i);assert !b.over()&&b.gems!=0; b.score=2000;assert !b.won(100);}
        Sweets frost=new Sweets();frost.ice=1L<<8;frost.score=4000;frost.thaw(1L<<7);assert !frost.won();frost.thaw(1L<<9);assert frost.won();
        for(int level=1;level<=Sweets.LIMIT;level++){Sweets candy=new Sweets();candy.stage(level);assert candy.goal==1500+110*(level-1);int left=candy.moves;candy.tap(700,870);assert candy.moves==left+4&&candy.bombs==0;}
        for(int level=1;level<=SpaceAttack.LIMIT;level++){SpaceAttack pilot=new SpaceAttack();pilot.stage(level);pilot.kills=pilot.goal-1;pilot.charge=6;pilot.foes.add(new float[]{400,200,0});pilot.tap(700,940);if(level%3==0){assert pilot.duel()&&pilot.end.isEmpty();while(pilot.boss>0){pilot.charge=6;pilot.tap(700,940);}}assert pilot.won()&&!pilot.end.isEmpty()&&pilot.kills==pilot.goal;}
        SpaceAttack sp=new SpaceAttack();sp.tap(2,1);
        for(int i=0;i<10000&&sp.active();i++)sp.tick();assert !sp.end.isEmpty();
        // Pulse button never steers; a drone leaking far away deals no damage.
        SpaceAttack guard=new SpaceAttack();guard.tap(400,500);
        int shipX=guard.x;guard.tap(680,950);assert guard.target==400&&guard.x==shipX;
        guard.foes.add(new float[]{700,874,0});
        for(int i=0;i<5;i++)guard.tick();
        assert guard.hp==3;
        // Snake double turn inside one tick is queued, not lost.
        Snake snake=new Snake();
        snake.turn(-16);snake.turn(-1);snake.step();
        assert snake.dir==-16&&!snake.dead;snake.step();
        assert snake.dir==-1&&!snake.dead;
        Snake reverse=new Snake();reverse.turn(-1);reverse.step();
        assert reverse.dir==1&&!reverse.dead;
        // Domino CPU sheds its heaviest playable tile.
        Domino shed=new Domino();shed.line.add(66);
        shed.bot.clear();shed.bot.add(61);shed.bot.add(66);shed.bot.add(10);
        assert shed.botChoice()==66;
        // Pool: a tiny pull cancels instead of firing an accidental shot.
        Pool gentle=new Pool();gentle.tap(400,500);gentle.drag(400,520);gentle.release();
        assert !gentle.rolling;
        for(int id:new int[]{1,3,4,6,7})assert !Classic.create(id).help.isEmpty();
        System.out.println("5 arcade games OK");
    }
}
