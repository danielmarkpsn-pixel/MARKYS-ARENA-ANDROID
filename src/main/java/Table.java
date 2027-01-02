package com.markys.arena;
import android.graphics.*;
import android.view.*;
import android.widget.TextView;
import android.content.SharedPreferences;
import static com.markys.arena.Main.*;

final class Table extends View {
    final int[] palette={PANEL,BLUE,0xffffb635,0xff9761ff,0xffff5168,0xff00c8bc};
    final Paint paint=new Paint(3);
    final Main host;
    final TextView status;
    final SharedPreferences records;
    final boolean cpu;
    final Draughts d;
    final Blocks b;
    int selected=-1,hover=-1;
    float ox,oy,u;
    int level,goal,pop,spark,burst,damage,cpuLevel=2;final java.util.List<float[]> sparks=new java.util.ArrayList<>();String banner="";long bannerUntil;int milestone;
    long flash;
    boolean tray;
    android.media.SoundPool sound;
    protected void onDetachedFromWindow(){
        if(sound!=null)sound.release();
        super.onDetachedFromWindow();
    }
    boolean finished,reported;final int mode;
    Table(Main host,TextView status,int mode){
        super(host);this.mode=mode;this.host=host;this.status=status;cpu=mode==1;
        // Mesmo fundo do app desde o primeiro quadro: sem troca de cor.
        setBackgroundColor(BG);
        records=host.getSharedPreferences("records",0);
        d=mode==0?null:new Draughts();b=d==null?new Blocks():null;
        cpuLevel=records.getInt("damas.cpu",2);
        if(mode==0){
            level=records.getInt("level",1);goal=120+15*(level-1);b.stage(level);
        }
        // Som real nos dois modos (Puzzle e Damas), respeitando o SFX.
        sound=new android.media.SoundPool.Builder().setMaxStreams(4).build();
        pop=sound.load(host,getResources().getIdentifier("pop","raw",host.getPackageName()),1);
        spark=sound.load(host,getResources().getIdentifier("spark","raw",host.getPackageName()),1);
        burst=sound.load(host,getResources().getIdentifier("burst","raw",host.getPackageName()),1);
        damage=sound.load(host,getResources().getIdentifier("damage","raw",host.getPackageName()),1);
        update();
    }
    boolean automatic(){return d!=null&&cpu&&d.side<0;}
    void play(int tone,float volume,float rate){
        if(sound!=null&&host.prefs.getBoolean("sfx",true))sound.play(tone,volume,volume,1,0,rate);
    }
    void spawn(float x,float y,int color,int count){
        for(int i=0;i<count;i++){
            double a=Math.random()*Math.PI*2,v=.02+Math.random()*.05;
            sparks.add(new float[]{x,y,(float)(Math.cos(a)*v),(float)(Math.sin(a)*v-.02),24,color});
        }
    }
    void showBanner(String text){banner=text;bannerUntil=android.os.SystemClock.uptimeMillis()+1500;invalidate();}
    void update(){
        if(d!=null){
            finished=d.winner!=0;
            int mine=0,foe=0;
            for(int c:d.cells){if(c>0&&c<=2)mine++;else if(c<0)foe++;}
            String text=finished?(d.winner==3?"Empate":d.winner==1?"Vitória das brancas":"Vitória das vermelhas"):
                (automatic()?"CPU":d.side==1?"Brancas":"Vermelhas")+
                (d.legal.get(0).count>0?"   •   Captura obrigatória":"   •   Sua vez")+
                "   •   Peças "+mine+"×"+foe+(cpu?"   •   CPU "+new String[]{"","Fácil","Médio","Difícil"}[cpuLevel]:"");
            status.setText(text);
            if(!finished&&automatic())postDelayed(()->{
                if(isAttachedToWindow())move(d.computer(cpuLevel));
            },480);
        }else{
            finished=b.won(goal)||b.over();
            int best=Math.max(b.score,records.getInt("blocks",0));
            if(best>records.getInt("blocks",0))records.edit().putInt("blocks",best).apply();
            status.setText("Fase "+level+"    •    "+b.score+" / "+goal+" pts   •   Cristais "+Long.bitCount(b.gems)+(b.streak>1?"   •   Combo ×"+b.streak:"")+"   •   Recorde "+best);
        }
        if(finished&&!reported){
            reported=true;post(()->{
             if(isAttachedToWindow()&&b!=null&&b.won(goal)){
                 records.edit().putInt("level",level%Blocks.LIMIT+1).apply();
                 ArenaUI.result(host,"Puzzle Block",level==Blocks.LIMIT?"Campanha concluída":"Vitória",status.getText().toString(),level==Blocks.LIMIT?"Recomeçar":"Próxima fase",()->host.openTable(0),()->host.show(1));return;
             }
             if(isAttachedToWindow())host.finished(d==null?"Puzzle Block":"Damas",d==null?"Fim de jogo":d.winner==3?"Empate":cpu&&d.winner!=1?"Derrota":"Vitória",status.getText().toString(),()->host.openTable(mode));
            });
        }
        invalidate();
    }
    void move(Draughts.Move m){
        boolean capture=m.count>0,king=Math.abs(d.cells[m.from])==2;
        d.play(m);selected=m.count>1?m.to:-1;
        play(capture?burst:pop,capture?.8f:.55f,capture?1.1f:.95f);
        if(capture)spawn(m.to%8+.5f,m.to/8+.5f,0xff66d9ff,18);
        if(!king&&Math.abs(d.cells[m.to])==2){play(spark,.85f,1.3f);showBanner("DAMA!");}
        if(d.winner!=0)play(d.winner==1?spark:damage,.9f,d.winner==1?1.4f:.7f);
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        update();
    }
    void tap(int pos){
        for(Draughts.Move m:d.legal)if(m.from==selected&&m.to==pos){move(m);return;}
        for(Draughts.Move m:d.legal)if(m.from==pos){selected=pos;play(pop,.4f,1.15f);invalidate();return;}
        play(damage,.35f,.8f);
    }
    long downAt;
    public boolean onTouchEvent(MotionEvent e){
        if(e.getActionMasked()==0)downAt=android.os.SystemClock.uptimeMillis();
        if(d!=null&&cpu&&e.getActionMasked()==1&&android.os.SystemClock.uptimeMillis()-downAt>650){
            cpuLevel=cpuLevel%3+1;
            records.edit().putInt("damas.cpu",cpuLevel).apply();
            play(spark,.7f,1.2f);
            showBanner("CPU "+new String[]{"","Fácil","Médio","Difícil"}[cpuLevel]);
            update();return true;
        }
        if(finished||automatic()||u<=0)return true;
        float x=(e.getX()-ox)/u,y=(e.getY()-oy)/u;
        int pos=x>=0&&x<8&&y>=0&&y<8?(int)x+8*(int)y:-1;
        int action=e.getActionMasked();
        if(d!=null){if(action==0&&pos>=0)tap(pos);return true;}
        if(action==0)tray=y>=8;
        if(action==0&&y>=8&&y<10.5&&x>=0&&x<8){
            int slot=(int)(x*3/8);
            selected=b.hand[slot]>=0?slot:-1;
        }
        if(action==0||action==2)hover=y<8?b.snap(selected,x,y-(tray?.85f:0)):-1;
        if(action==1&&tray&&(y>=8||x<0||x>=8||y<0))hover=-1;
        if(action==1||action==3){
            if(action==1&&selected>=0&&hover<0)play(damage,.4f,.75f);
            if(action==1&&hover>=0&&selected>=0&&b.place(selected,hover)){
                if(b.lines>0){
                    flash=android.os.SystemClock.uptimeMillis();
                    for(int i=0;i<64;i++)if((b.clearedMask&(1L<<i))!=0)
                        spawn(i%8+.5f,i/8+.5f,palette[1+i%5],5);
                    if(b.streak>1)showBanner("COMBO ×"+b.streak);
                    if(b.gemsCleared>0&&b.gems==0)showBanner("CRISTAIS LIMPOS!");
                }
                play(b.lines>0?spark:pop,.7f,1+Math.min(4,b.lines)*.12f);
                int mark=goal==0?0:b.score*4/goal;
                if(mark>milestone&&mark<4){milestone=mark;showBanner(mark*25+"% DA META");}
                selected=-1;performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);update();
            }
            hover=-1;
        }
        invalidate();return true;
    }
    void block(Canvas c,float x,float y,float size,int color){
        paint.setColor(0xff040b18);c.drawRoundRect(x+size*.04f,y+size*.1f,x+size*.96f,y+size,size*.17f,size*.17f,paint);
        paint.setColor(color);
        if(color!=PANEL)paint.setShader(new LinearGradient(x,y,x+size*.2f,y+size,new int[]{0xfff3faff,color,color,0xff192944},new float[]{0,.21f,.67f,1},Shader.TileMode.CLAMP));
        c.drawRoundRect(x+size*.04f,y+size*.04f,x+size*.96f,y+size*.96f,size*.17f,size*.17f,paint);
        paint.setShader(null);
        if(color!=PANEL){
            paint.setColor(0x50ffffff);
            c.drawRoundRect(x+size*.16f,y+size*.09f,x+size*.84f,y+size*.17f,size*.04f,size*.04f,paint);
        }
    }
    void drawFx(Canvas c){
        if(!sparks.isEmpty()){
            for(int i=sparks.size()-1;i>=0;i--){
                float[] q=sparks.get(i);q[0]+=q[2];q[1]+=q[3];q[3]+=.004f;q[4]--;
                if(q[4]<=0)sparks.remove(i);
                else{paint.setColor((int)q[5]);paint.setAlpha((int)(255*q[4]/24));
                    c.drawCircle(q[0]*u,q[1]*u,u*.07f*q[4]/24,paint);}
            }
            paint.setAlpha(255);postInvalidateOnAnimation();
        }
        long now=android.os.SystemClock.uptimeMillis();
        if(!banner.isEmpty()&&now<bannerUntil){
            float fade=Math.min(1,(bannerUntil-now)/300f);
            paint.setColor(Color.argb((int)(225*fade),7,24,46));
            c.drawRoundRect(u*.7f,u*3.4f,u*7.3f,u*4.6f,u*.3f,u*.3f,paint);
            paint.setColor(Color.argb((int)(255*fade),102,217,255));
            paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(u*.52f);
            paint.setTypeface(ArenaUI.font(host));
            c.drawText(Lang.t(banner),4*u,4.18f*u,paint);
            postInvalidateOnAnimation();
        }
    }
    protected void onDraw(Canvas c){
        float height=d!=null?8:10.5f;
        u=Math.min((getWidth()-host.dp(18))/8f,getHeight()/height);
        if(u<=0)return;
        ox=(getWidth()-8*u)/2;oy=(getHeight()-height*u)/2;
        if(b!=null){
            int accent=new int[]{0xff084485,0xff473580,0xff006360,0xff80345a}[(level-1)/5%4];
            paint.setShader(new RadialGradient(getWidth()*.5f,oy+u*4,u*7,accent,BG,Shader.TileMode.CLAMP));
            c.drawPaint(paint);paint.setShader(null);
        }
        c.translate(ox,oy);
        for(int i=0;i<64;i++){
            float x=i%8*u,y=i/8*u;
            if(d==null){block(c,x,y,u,palette[b.cells[i]]);
                if((b.gems&(1L<<i))!=0){
                    c.save();c.rotate(45,x+u/2,y+u/2);
                    paint.setColor(0xffffd360);c.drawRoundRect(x+.27f*u,y+.27f*u,x+.73f*u,y+.73f*u,u*.07f,u*.07f,paint);
                    paint.setColor(0xff813455);c.drawRect(x+.36f*u,y+.36f*u,x+.64f*u,y+.64f*u,paint);
                    paint.setColor(0xfffffff2);c.drawCircle(x+.42f*u,y+.42f*u,u*.08f,paint);c.restore();
                }continue;}
            paint.setColor(i==selected?0xff007bd1:(i==d.lastFrom||i==d.lastTo)?0xff1d5f96:(i+i/8)%2==0?0xff93b4cc:0xff112846);
            c.drawRect(x,y,x+u,y+u,paint);
            x+=u/2;y+=u/2;
            int piece=d.cells[i];
            if(piece!=0&&piece!=9){
                paint.setColor(0x99000000);c.drawCircle(x,y+.06f*u,.41f*u,paint);
                paint.setShader(new RadialGradient(x-u*.14f,y-u*.18f,u*.6f,
                    piece>0?WHITE:0xffff9579,piece>0?0xff9eafca:0xffb40f32,Shader.TileMode.CLAMP));
                c.drawCircle(x,y,.4f*u,paint);paint.setShader(null);
                paint.setColor(0x55000000);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(u*.035f);
                c.drawCircle(x,y,.3f*u,paint);paint.setStyle(Paint.Style.FILL);
                if(Math.abs(piece)==2){
                    paint.setColor(piece>0?BG:WHITE);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(u*.48f);
                    c.drawText("♛",x,y+.16f*u,paint);
                }
            }
        }
        if(d!=null){
            if(!finished&&!automatic())for(Draughts.Move m:d.legal){
                paint.setColor(0xff00d9ff);
                if(m.from==selected)c.drawCircle((m.to%8+.5f)*u,(m.to/8+.5f)*u,.15f*u,paint);
                else if(selected<0)c.drawCircle((m.from%8+.5f)*u,(m.from/8+.87f)*u,.07f*u,paint);
            }
            drawFx(c);
            return;
        }
        paint.setColor(BLUE);c.drawRoundRect(0,u*8.08f,u*8*Math.min(goal,b.score)/goal,u*8.17f,4,4,paint);
        float elapsed=(android.os.SystemClock.uptimeMillis()-flash)/520f;
        if(elapsed<1){
            for(int j=0;j<40;j++){
                paint.setColor(palette[1+j%5]);paint.setAlpha((int)(255*(1-elapsed)));
                c.drawCircle((float)(4+elapsed*5*Math.cos(j*2.4))*u,(float)(4+elapsed*5*Math.sin(j*2.4))*u,u*.1f,paint);
            }
            postInvalidateOnAnimation();
        }
        for(int i=0;i<3;i++){
            int type=b.hand[i];if(type<0)continue;
            float x=(i+.5f)*8*u/3,y=u*9.3f;
            paint.setColor(i==selected?0xff144f88:PANEL);
            c.drawRoundRect(x-u*1.24f,y-u,x+u*1.24f,y+u,u*.25f,u*.25f,paint);
            int w=1,h=1;
            for(int a:Blocks.forms[type]){w=Math.max(w,a%4+1);h=Math.max(h,a/4+1);}
            float size=.44f*u;
            for(int a:Blocks.forms[type]){
                block(c,x+(a%4-w*.5f)*size,y+(a/4-h*.5f)*size,size,palette[type%5+1]);
                if(i==selected&&hover>=0&&hover%8+a%4<8&&hover/8+a/4<8)
                    block(c,(hover%8+a%4)*u,(hover/8+a/4)*u,u,b.fits(i,hover)?0xaa00d9ff:0xaaff3555);
            }
        }
        drawFx(c);
    }
}
