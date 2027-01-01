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
    int level,goal,pop,spark;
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
        records=host.getSharedPreferences("records",0);
        d=mode==0?null:new Draughts();b=d==null?new Blocks():null;
        if(mode==0){
            level=records.getInt("level",1);goal=120+15*(level-1);b.stage(level);
            sound=new android.media.SoundPool.Builder().setMaxStreams(3).build();
            pop=sound.load(host,getResources().getIdentifier("pop","raw",host.getPackageName()),1);
            spark=sound.load(host,getResources().getIdentifier("spark","raw",host.getPackageName()),1);
        }
        update();
    }
    boolean automatic(){return d!=null&&cpu&&d.side<0;}
    void update(){
        if(d!=null){
            finished=d.winner!=0;
            String text=finished?(d.winner==3?"Empate":d.winner==1?"Vitória das brancas":"Vitória das vermelhas"):
                (automatic()?"CPU":d.side==1?"Brancas":"Vermelhas")+
                (d.legal.get(0).count>0?"   •   Captura obrigatória":"   •   Sua vez");
            status.setText(text);
            if(!finished&&automatic())postDelayed(()->{
                if(isAttachedToWindow())move(d.computer());
            },480);
        }else{
            finished=b.won(goal)||b.over();
            int best=Math.max(b.score,records.getInt("blocks",0));
            if(best>records.getInt("blocks",0))records.edit().putInt("blocks",best).apply();
            status.setText("Fase "+level+"    •    "+b.score+" / "+goal+" pts   •   Cristais "+Long.bitCount(b.gems)+(b.streak>1?"   ×"+b.streak:""));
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
        d.play(m);selected=m.count>1?m.to:-1;update();
    }
    void tap(int pos){
        for(Draughts.Move m:d.legal)if(m.from==selected&&m.to==pos){move(m);return;}
        for(Draughts.Move m:d.legal)if(m.from==pos){selected=pos;invalidate();return;}
    }
    public boolean onTouchEvent(MotionEvent e){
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
            if(action==1&&hover>=0&&selected>=0&&b.place(selected,hover)){
                if(b.lines>0)flash=android.os.SystemClock.uptimeMillis();
                if(host.prefs.getBoolean("sfx",true))sound.play(b.lines>0?spark:pop,.7f,.7f,1,0,1+Math.min(4,b.lines)*.12f);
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
            paint.setColor(i==selected?0xff007bd1:(i+i/8)%2==0?0xff93b4cc:0xff112846);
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
    }
}
