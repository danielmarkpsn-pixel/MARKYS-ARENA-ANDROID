package com.markys.arena;
import android.graphics.*;
import android.view.*;
import static com.markys.arena.Main.*;

final class Arcade extends View implements Classic.Surface {
    final Classic game;
    Canvas canvas;
    final Paint p=new Paint(3);
    float scale,left,top;
    final Paint backdrop=new Paint(3);
    int startX,startY;boolean swipe;

    boolean paused,reported;final int index;final Main host;
    long last;
    int pickups; Bitmap art;android.media.SoundPool effects;int[] tones=new int[5];
    int hits,damage=3,points,frame=-1;
    long flash,burst;
    final Rect source=new Rect();final RectF dest=new RectF();
    void play(int n,float volume,float rate){
        if(effects!=null&&host.prefs.getBoolean("sfx",true))effects.play(tones[n],volume,volume,1,0,rate);
    }
    protected void onDetachedFromWindow(){
        if(effects!=null){effects.release();effects=null;}super.onDetachedFromWindow();
    }
    public void sprite(int id,float x,float y,float side,float angle){
        int cell=art.getWidth()/3,l=id%3*cell,t=id/3*cell;
        source.set(l,t,l+cell,t+cell);float r=side/2;
        dest.set(x-r,y-r,x+r,y+r);p.setColor(Color.WHITE);
        canvas.save();canvas.rotate(angle,x,y);canvas.drawBitmap(art,source,dest,p);canvas.restore();
    }
    Arcade(Main host,int id){
        super(host);this.host=host;index=id;game=Classic.create(id);
        int stage=host.prefs.getInt("stage."+id,1);
        if(id==6)((Sweets)game).stage(stage);
        if(id==7)((SpaceAttack)game).stage(stage);
        p.setTextAlign(Paint.Align.CENTER);p.setTypeface(ArenaUI.font(host));
        if(id==6||id==7){
         art=host.atlas("arcade_icons");
         effects=new android.media.SoundPool.Builder().setMaxStreams(6).setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_GAME).build()).build();
         String[] files={"pulse","burst","pop","spark","damage"};
         for(int j=0;j<files.length;j++)tones[j]=effects.load(host,getResources().getIdentifier(files[j],"raw",host.getPackageName()),1);
        }
        int tone=id==7?0xff1a2257:0xff44255a;
        backdrop.setShader(new RadialGradient(385,370,700,tone,id==8?0xff05231e:0xff070e1b,Shader.TileMode.CLAMP));
    }
    void pause(){if(game.active()){paused=true;game.release();invalidate();}}
    public boolean onTouchEvent(MotionEvent e){
        if(!game.end.isEmpty()||scale<=0)return true;
        int action=e.getActionMasked();
        if(paused){if(action==0){paused=false;last=0;invalidate();}return true;}
        int x=(int)((e.getX()-left)/scale),y=(int)((e.getY()-top)/scale);
        if(action==0&&game instanceof Sweets)play(2,.32f,.89f);
        if(action==0){startX=x;startY=y;swipe=false;}
        if(action==2&&game instanceof Sweets&&!swipe&&startY>=0&&startY<800&&startX>=0&&startX<800&&((Sweets)game).sel==startY/100*8+startX/100){
            int dx=x-startX,dy=y-startY;
            if(Math.max(Math.abs(dx),Math.abs(dy))>45){
                swipe=true;int col=startX/100,row=startY/100;
                if(Math.abs(dx)>Math.abs(dy))col+=Integer.signum(dx);else row+=Integer.signum(dy);
                if(col>=0&&col<8&&row>=0&&row<8)game.tap(col*100+50,row*100+50);
            }
        }
        if(action==0&&x>=0&&x<800&&y>=0&&y<1000)game.tap(x,y);
        if(action==2)game.drag(x,y);
        if(action==1){if(game instanceof Pool)game.drag(x,y);game.release();}
        if(action==3&&game instanceof Pool)((Pool)game).aiming=false;
        invalidate();return true;
    }
    protected void onDraw(Canvas c){
        scale=Math.min(getWidth()/800f,getHeight()/1000f);
        if(scale<=0)return;
        left=(getWidth()-800*scale)/2;top=(getHeight()-1000*scale)/2;
        canvas=c;c.save();c.translate(left,top);c.scale(scale,scale);c.clipRect(0,0,800,1000);
        if(game.active()&&!paused&&game.end.isEmpty()){
            long now=android.os.SystemClock.uptimeMillis();
            if(last==0||now-last>100)last=now-16;
            while(now-last>=16&&game.active()&&game.end.isEmpty()){game.tick();last+=16;}
            postInvalidateOnAnimation();
        }else last=0;
        c.drawRect(0,0,800,1000,backdrop);
        if(game instanceof SpaceAttack){
            dot(135,280,201,0x1545afff);dot(135,280,185,0x2545afff);
            p.setShader(new RadialGradient(233,180,270,new int[]{0xff336caa,0xffb65234,0xff763dc9,0xff00aca9}[(((SpaceAttack)game).level-1)%4],0xff090e28,Shader.TileMode.CLAMP));
            dot(135,280,172,WHITE);p.setShader(null);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(9);p.setColor(0x557dceff);
            c.save();c.rotate(-26,135,280);c.drawArc(-120,232,390,328,0,180,false,p);c.restore();p.setStyle(Paint.Style.FILL);
        }
        game.draw(this);
        long clock=android.os.SystemClock.uptimeMillis();
        if(game instanceof SpaceAttack){
            SpaceAttack sp=(SpaceAttack)game;
            if(frame/10!=(sp.time+9)/10&&sp.time>0)play(0,.17f,1);
            frame=sp.time+9;
            if(pickups!=sp.pickups){pickups=sp.pickups;play(3,.8f,1.4f);}
            if(hits!=sp.kills){play(1,.72f,1);hits=sp.kills;}
            if(damage!=sp.hp){play(4,.8f,1);damage=sp.hp;flash=clock;}
            if(clock-flash<180){p.setColor(Color.argb((int)((180-clock+flash)/2),255,40,80));c.drawRect(0,0,800,1000,p);}
        }
        if(game instanceof Sweets){
            Sweets sw=(Sweets)game;
            if(points!=sw.score){burst=clock;points=sw.score;play(3,.78f,Math.min(1.65f,.86f+sw.chain*.13f));}
            float ratio=(clock-burst)/460f;
            if(burst>0&&ratio<1){
              for(int k=0;k<64;k++)if((sw.cleared&(1L<<k))!=0)for(int j=0;j<8;j++)
               dot(k%8*100+50+(float)Math.cos(j*.785)*82*ratio,k/8*100+50+(float)Math.sin(j*.785)*82*ratio,8*(1-ratio),j%2==0?0xffffd778:WHITE);
              if(sw.chain>1)text("COMBO  × "+sw.chain,400,788-ratio*75,44,0xffffd778);
              postInvalidateOnAnimation();
            }
        }
        if(!game.end.isEmpty()&&!reported){
            reported=true;post(()->{
                if(!isAttachedToWindow())return;
                String outcome=game.end.contains("Empate")?"Empate":game.end.contains("CPU venceu")?"Derrota":"Fim de partida";
                if(index==6||index==7){
                    Sweets sw=index==6?(Sweets)game:null;
                    SpaceAttack sp=index==7?(SpaceAttack)game:null;
                    int level=sw!=null?sw.level:sp.level,limit=sw!=null?Sweets.LIMIT:SpaceAttack.LIMIT;
                    boolean win=sw!=null?sw.won():sp.won();
                    String detail="Fase "+level+" / "+limit+"   •   "+(sw!=null?sw.score+" de "+sw.goal+" pts • Gelo "+Long.bitCount(sw.ice):sp.kills+" de "+sp.goal+" drones"+(sp.boss>0?" • Guardião "+sp.boss:""));
                    if(win)host.prefs.edit().putInt("stage."+index,level%limit+1).apply();
                    play(win?3:4,.9f,win?1.45f:.7f);
                    ArenaUI.result(host,host.games[index],win?(level==limit?"Campanha concluída":"Vitória"):"Derrota",detail,win?(level==limit?"Recomeçar":"Próxima fase"):"Tentar novamente",()->host.openClassic(index),()->host.show(1));
                    return;
                }
                String detail=game.end;
                host.finished(host.games[index],outcome,detail,()->host.openClassic(index));
            });
        }
        if(paused&&game.end.isEmpty()){
            box(25,415,750,170,35,0xf016253c);text(paused?"Toque para continuar":game.end,400,500,45,SKY);
        }
        c.restore();canvas=null;
    }
    static final int SKY=0xff42d8ff;
    public void box(float x,float y,float w,float h,float r,int color){
        p.setColor(color);canvas.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    public void dot(float x,float y,float r,int color){p.setColor(color);canvas.drawCircle(x,y,r,p);}
    public void ball(float x,float y,float r,int color){
        p.setShader(new RadialGradient(x-r*.34f,y-r*.46f,r*1.62f,new int[]{WHITE,color,0xff071423},new float[]{0,.34f,1},Shader.TileMode.CLAMP));
        dot(x,y,r,color);p.setShader(null);
    }
    public void line(float x,float y,float xx,float yy,float w,int color){
        p.setColor(color);p.setStrokeWidth(w);canvas.drawLine(x,y,xx,yy,p);
    }
    public void text(String s,float x,float y,float size,int color){
        p.setColor(color);p.setTextSize(size);canvas.drawText(Lang.t(s),x,y-(p.ascent()+p.descent())/2,p);
    }
}
