package com.markys.arena;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.*;
import android.media.*;
import android.os.Bundle;
import android.util.AtomicFile;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;
import java.util.concurrent.*;
import java.util.concurrent.locks.LockSupport;

public class Nes extends Activity {
    static native int open(byte[] rom,String dir);
    static native void configureAudio(boolean filter,boolean pop);
    static native int frame(int mask,int[] rgb,short[] sound);
    static native byte[] save();
    static native boolean load(byte[] data);
    static native void close();
    static final ExecutorService worker=Executors.newSingleThreadExecutor();
    volatile boolean done,background=true,paused,ready;
    volatile int touches,buttons,physical,axesMask;
    final ConcurrentLinkedQueue<Integer> requests=new ConcurrentLinkedQueue<>();
    int id;boolean multi;int machine; // máquina Atari detectada (plataforma 10)
    boolean vulkan;
    int vkGeneration;
    void fallback(){
        // Vulkan falhou no meio: grava OpenGL ES e reabre o mesmo jogo
        // sozinho — nunca volta silencioso ao menu nem fecha o app.
        prefs.edit().remove("per."+id+"."+getIntent().getDataString()).putBoolean("vk."+id,false).remove("vk.pending."+id).commit();
        note("Vulkan falhou neste aparelho. Reabrindo com OpenGL ES.");
        runOnUiThread(()->{if(!done){startActivity(getIntent());finish();}});
    }
    void failDialog(String message){
        runOnUiThread(()->{
            if(done)return;
            new android.app.AlertDialog.Builder(this)
              .setTitle(Identity.title[id])
              .setMessage(Lang.t(message))
              .setPositiveButton(Lang.t("Voltar"),(d,w)->finish())
              .setOnCancelListener(d->finish()).show();
        });
    }
    SurfaceView screen;
    Pad pad;
    Deck stage;
    Pad actions;
    boolean swap,haptics;
    int reach,deckSize,dead;
    LinearLayout bar;
    boolean nc,full;
    volatile int aux,thumb,thumbR,external,externalR,triggerMask;
    View effect;
    static int pair(float x,float y){
        return (Math.round(Math.max(-1,Math.min(1,x))*32767)&65535)|(Math.round(Math.max(-1,Math.min(1,y))*32767)<<16);
    }
    void setFull(boolean enabled){
        full=enabled;bar.setVisibility(full?View.GONE:View.VISIBLE);
        pad.setVisibility(bar.getVisibility());actions.setVisibility(bar.getVisibility());
        loading.setVisibility(full||ready&&!prefs.getBoolean("meter."+id,Performance.gc(id))?View.GONE:View.VISIBLE);
        getWindow().getDecorView().setSystemUiVisibility(full?5894:0);stage.requestLayout();
    }
    TextView hold(String label,int mask){
        TextView v=key(label,()->{});v.setTextSize(12);v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setOnTouchListener((button,e)->{
            int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN&&!paused){aux|=mask;button.setBackgroundColor(Identity.tint(id,45));}
            if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){aux&=~mask;button.setBackgroundColor(Color.TRANSPARENT);}
            return true;
        });return v;
    }
    void releasePads(){aux=thumb=thumbR=external=externalR=triggerMask=0;turbo=rewindHeld=false;pad.release();actions.release();}
    // Segurar pra agir (TURBO acelera, VOLTAR volta no tempo — padrão SNES).
    TextView holdAction(String label,java.util.function.Consumer<Boolean> set){
        TextView v=key(label,()->{});v.setTextSize(12);v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setOnTouchListener((button,e)->{
            int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN&&!paused){set.accept(true);button.setBackgroundColor(Identity.tint(id,45));}
            if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){set.accept(false);button.setBackgroundColor(Color.TRANSPARENT);}
            return true;
        });return v;
    }
    class Deck extends ViewGroup {
        Deck(){super(Nes.this);setMotionEventSplittingEnabled(true);setBackgroundColor(Main.BG);}
        DeckPlan plan;
        void measurePanel(View v,int w,int h){
            v.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));
        }
        protected void onMeasure(int ws,int hs){
            int w=MeasureSpec.getSize(ws),h=MeasureSpec.getSize(hs);
            setMeasuredDimension(w,h);
            plan=new DeckPlan(w,h,deckSize,reach,swap,pad.getVisibility()==VISIBLE,id==6);
            measurePanel(screen,plan.w,plan.h);measurePanel(effect,plan.w,plan.h);
            measurePanel(pad,plan.arm,plan.height);measurePanel(actions,plan.arm,plan.height);
        }
        protected void onLayout(boolean changed,int l,int t,int r,int b){
            DeckPlan p=plan;
            screen.layout(p.x,p.y,p.x+p.w,p.y+p.h);effect.layout(p.x,p.y,p.x+p.w,p.y+p.h);
            pad.layout(p.left,p.top,p.left+p.arm,p.top+p.height);
            actions.layout(p.right,p.top,p.right+p.arm,p.top+p.height);
        }
    }
    View preview;
    class Preview extends View {
        final SeekBar size,position;
        final Switch flip;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Preview(SeekBar size,SeekBar position,Switch flip){
            super(Nes.this);this.size=size;this.position=position;this.flip=flip;
            setContentDescription("Prévia da área de jogo e dos controles");
        }
        protected void onDraw(Canvas c){
            int ww=stage.getWidth(),hh=stage.getHeight();
            if(ww==0||hh==0)return;
            DeckPlan p=new DeckPlan(ww,hh,size.getProgress(),position.getProgress(),flip.isChecked(),true,id==6);
            float scale=Math.min((getWidth()-dp(8))/(float)ww,(getHeight()-dp(8))/(float)hh);
            c.translate((getWidth()-ww*scale)/2,(getHeight()-hh*scale)/2);c.scale(scale,scale);
            float unit=Math.min(ww,hh)/40f;
            paint.setColor(0xff040810);c.drawRoundRect(0,0,ww,hh,unit,unit,paint);
            float ratio=id==6?16f/9:id==16?3f/2:id>=17?10f/9:4f/3;
            float w=Math.min(p.w,p.h*ratio),h=w/ratio,cx=p.x+p.w*.5f,cy=p.h*.5f;
            paint.setColor(Identity.tint(id,38));c.drawRoundRect(cx-w/2,cy-h/2,cx+w/2,cy+h/2,unit,unit,paint);
            paint.setColor(Main.WHITE);paint.setTextSize(Math.min(w/6,h/4));paint.setTextAlign(Paint.Align.CENTER);
            c.drawText(id==6?"16∶9":id==16?"3∶2":id>=17?"10∶9":"4∶3",cx,cy-(paint.ascent()+paint.descent())/2,paint);
            for(int j=0;j<2;j++){
                float x=j==0?p.left:p.right;
                float y=p.top,r=p.arm*.12f;
                paint.setColor(Identity.tint(id,18));c.drawRoundRect(x+unit/2,y,x+p.arm-unit/2,y+p.height,unit,unit,paint);
                x+=p.arm*.5f;y+=p.height*.5f;
                paint.setColor(Identity.ink[id]);
                if(j==0){c.drawRect(x-r*2,y-r*.65f,x+r*2,y+r*.65f,paint);c.drawRect(x-r*.65f,y-r*2,x+r*.65f,y+r*2,paint);}
                else for(int k=0;k<4;k++){c.drawCircle(x,y-r*1.6f,r*.8f,paint);c.rotate(90,x,y);}
            }
        }
    }
    SeekBar adjustment(LinearLayout group,String caption,int min,int max,int initial){
        TextView text=caption("",14,Main.WHITE);
        group.addView(text);
        SeekBar seek=new SeekBar(this);seek.setMin(min);seek.setMax(max);
        android.content.res.ColorStateList color=android.content.res.ColorStateList.valueOf(Identity.ink[id]);
        seek.setThumbTintList(color);seek.setProgressTintList(color);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int value,boolean user){text.setText(Lang.t(caption)+"    "+value+"%");if(preview!=null)preview.invalidate();}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        seek.setProgress(initial);text.setText(Lang.t(caption)+"    "+initial+"%");group.addView(seek,-1,dp(44));return seek;
    }
    TextView pause;
    AtomicFile state;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView key(String name,Runnable action){
        TextView b=new TextView(this);b.setText(Lang.t(name));b.setGravity(17);b.setTextSize(14);b.setTextColor(Main.WHITE);
        b.setOnClickListener(v->action.run());return b;
    }
    volatile boolean smooth;
    volatile int volume;
    android.content.SharedPreferences prefs;
    boolean defaultSmooth(){return Identity.gpu(id)||id==2||id==5||id==6;}
    TextView caption(String text,int size,int color){
        TextView t=new TextView(this);t.setText(Lang.t(text));t.setTextSize(size);t.setTextColor(color);
        t.setPadding(0,dp(5),0,dp(5));return t;
    }
    boolean exiting;
    public void onBackPressed(){if(full)toggle();else askExit();}
    void askExit(){
        if(exiting||paused)return;
        if(!ready){finish();return;}
        paused=true;releasePads();axesMask=physical=0;
        new android.app.AlertDialog.Builder(this)
          .setTitle(Identity.title[id]+"   /   Sair da partida?")
          .setMessage("Salvar substitui o progresso gravado deste jogo. Se a gravação falhar, a partida permanece aberta.")
          .setNeutralButton(Lang.t("Retomar"),null)
          .setNegativeButton(Lang.t("Sair sem salvar"),(d,w)->{exiting=true;finish();})
          .setPositiveButton(Lang.t("Salvar e sair"),(d,w)->{exiting=true;requests.offer(3);})
          .setOnDismissListener(d->{if(!exiting)paused=false;}).show();
    }
    // Ícones do menu lateral da pausa: traço profissional na cor do console.
    class RailIcon extends View{
        final int kind;int color;
        RailIcon(int kind,int color){super(Nes.this);this.kind=kind;this.color=color;}
        protected void onDraw(Canvas c){
            Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);pen.setColor(color);pen.setStrokeWidth(dp(2));
            pen.setStyle(Paint.Style.STROKE);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
            float u=Math.min(getWidth(),getHeight())/24f;c.translate(getWidth()/2f,getHeight()/2f);c.scale(u,u);c.translate(-12,-12);
            if(kind==0){ // partida: play dentro de moldura
                c.drawRoundRect(3,4,21,20,3,3,pen);Path play=new Path();play.moveTo(10,8);play.lineTo(16,12);play.lineTo(10,16);play.close();
                pen.setStyle(Paint.Style.FILL);c.drawPath(play,pen);
            }else if(kind==1){ // controles: gamepad
                Path g=new Path();g.moveTo(7,7);g.lineTo(17,7);g.cubicTo(21,7,22.5f,18,19,16.5f);g.lineTo(15.5f,14);g.lineTo(8.5f,14);g.lineTo(5,16.5f);
                g.cubicTo(1.5f,18,3,7,7,7);c.drawPath(g,pen);
                c.drawLine(7,10.5f,10,10.5f,pen);c.drawLine(8.5f,9,8.5f,12,pen);
                pen.setStyle(Paint.Style.FILL);c.drawCircle(15.5f,10,1.1f,pen);c.drawCircle(18,12,1.1f,pen);
            }else{ // vídeo e áudio: tela + onda
                c.drawRoundRect(2.5f,5,16,17,2,2,pen);c.drawLine(7,20.5f,12,20.5f,pen);
                Path wave=new Path();wave.moveTo(18.5f,9);wave.quadTo(21,12,18.5f,15);c.drawPath(wave,pen);
            }
        }
    }
    TextView menuButton(String name,boolean primary,Runnable action){
        TextView b=key(name,action);ArenaUI.style(b,primary);b.setTextSize(15);
        b.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);b.setPadding(dp(16),dp(8),dp(16),dp(8));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(52));lp.bottomMargin=dp(8);b.setLayoutParams(lp);
        return b;
    }
    TextView paneTitle(String name,int ink){
        TextView t=caption(name,13,ink);t.setLetterSpacing(.12f);t.setTypeface(ArenaUI.font(this));
        t.setPadding(0,dp(4),0,dp(10));return t;
    }
    // Menu dentro do jogo: lateral por botão, uma categoria por vez.
    // Pausa de verdade antes de abrir; abrir/fechar não roda o motor.
    void toggle(){
        if(paused||done)return;
        paused=true;axesMask=physical=0;releasePads();
        int ink=Identity.ink[id];
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).create();
        // Controles da partida (estado aplicado ao fechar, como antes).
        Switch controls=new Switch(this),flip=new Switch(this),feedback=new Switch(this),analog=new Switch(this);
        controls.setText(Lang.t("Mostrar controles  •  desligue para tela cheia"));controls.setChecked(pad.getVisibility()==View.VISIBLE);
        flip.setText(Lang.t("Direcional à direita"));flip.setChecked(swap);
        feedback.setText(Lang.t("Resposta tátil"));feedback.setChecked(haptics);
        analog.setText(Lang.t("Usar manche no lugar da cruz"));analog.setChecked(pad.stick);
        boolean canStick=id==2||id==6||id==10||id==12||id==13||id==15||Identity.gpu(id);
        analog.setVisibility(canStick?View.VISIBLE:View.GONE);
        // Painel Partida
        LinearLayout game=new LinearLayout(this);game.setOrientation(LinearLayout.VERTICAL);
        game.setPadding(dp(18),dp(16),dp(18),dp(16));
        game.addView(paneTitle("PARTIDA",ink));
        TextView gameName=caption(getIntent().getStringExtra("name"),17,Main.WHITE);
        gameName.setTypeface(ArenaUI.font(this));gameName.setMaxLines(2);
        gameName.setEllipsize(android.text.TextUtils.TruncateAt.END);game.addView(gameName);
        game.addView(caption(Identity.title[id]+"    •    "+(id==6?"16∶9":id==16?"3∶2":id>=17?"10∶9":"4∶3")+"    •    "+(vulkan?"Vulkan":Identity.gpu(id)?"OpenGL ES":"Imagem original"),13,ink));
        TextView resume=menuButton("▶   Retomar partida",true,dialog::dismiss);game.addView(resume);
        game.addView(menuButton("Salvar partida",false,()->{requests.offer(1);dialog.dismiss();}));
        game.addView(menuButton("Carregar partida",false,()->{requests.offer(2);dialog.dismiss();}));
        if(id==0){
            TextView slots=caption("ESPAÇO DE SAVE   •   "+Lang.t("atual")+" "+(slot+1),13,ink);slots.setLetterSpacing(.09f);game.addView(slots);
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
            for(int s=0;s<4;s++){final int chosen=s;
                TextView b=key(String.valueOf(s+1),()->{slot=chosen;slots.setText("ESPAÇO DE SAVE   •   "+Lang.t("atual")+" "+(slot+1));note("Espaço de save "+(slot+1));});
                ArenaUI.style(b,s==slot);b.setTextSize(15);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMargins(s==0?0:dp(4),dp(4),s==3?0:dp(4),dp(8));
                row.addView(b,lp);
            }
            game.addView(row);
            game.addView(menuButton("Códigos (cheats) deste jogo   ›",false,()->{
                String cheatKey="cheat."+getIntent().getDataString();
                EditText input=new EditText(this);input.setMinLines(4);input.setGravity(Gravity.TOP);
                input.setHint("XXXX-XXXX");input.setText(prefs.getString(cheatKey,""));
                input.setTextColor(Main.WHITE);input.setHintTextColor(Main.SOFT);
                new android.app.AlertDialog.Builder(this).setTitle(Lang.t("Códigos (cheats) deste jogo"))
                  .setMessage(Lang.t("Um código por linha: Game Genie (XXXX-XXXX), Pro Action Replay (8 dígitos) ou endereço:valor. Apague tudo pra desligar."))
                  .setView(input)
                  .setNegativeButton(Lang.t("Cancelar"),null)
                  .setPositiveButton(Lang.t("Aplicar"),(d,w)->{
                      prefs.edit().putString(cheatKey,input.getText().toString()).apply();
                      requests.offer(6);
                  }).show();
            }));
        }
        game.addView(menuButton("Capturar tela   •   PNG",false,()->{
            if(!prefs.contains(Folders.ROOT)){note("Escolha a pasta da Arena em Biblioteca > Pastas da Arena.");return;}
            requests.offer(4);
        }));
        TextView exit=menuButton("Sair do jogo",false,()->{dialog.dismiss();screen.postDelayed(this::askExit,120);});
        exit.setTextColor(0xffff8a8a);game.addView(exit);
        // Painel Controles
        LinearLayout padPane=new LinearLayout(this);padPane.setOrientation(LinearLayout.VERTICAL);
        padPane.setPadding(dp(18),dp(16),dp(18),dp(16));
        padPane.addView(paneTitle("CONTROLES",ink));
        LinearLayout settings=new LinearLayout(this);settings.setOrientation(LinearLayout.VERTICAL);
        for(Switch sw:new Switch[]{controls,flip,feedback,analog}){sw.setTextColor(Main.WHITE);sw.setMinHeight(dp(52));padPane.addView(sw);}
        padPane.addView(settings);
        settings.setVisibility(controls.isChecked()?View.VISIBLE:View.GONE);
        controls.setOnCheckedChangeListener((b,v)->settings.setVisibility(v?View.VISIBLE:View.GONE));
        SeekBar sizing=adjustment(settings,"Tamanho",80,120,deckSize);
        SeekBar vertical=adjustment(settings,"Posição vertical",0,100,reach);
        preview=new Preview(sizing,vertical,flip);
        settings.addView(preview,3,new LinearLayout.LayoutParams(-1,dp(122)));
        flip.setOnCheckedChangeListener((v,checked)->{if(preview!=null)preview.invalidate();});
        SeekBar neutral=adjustment(settings,"Zona neutra do manche",10,45,dead);
        neutral.setVisibility(canStick?View.VISIBLE:View.GONE);
        settings.getChildAt(settings.getChildCount()-2).setVisibility(canStick?View.VISIBLE:View.GONE);
        padPane.addView(menuButton("Restaurar padrão",false,()->{controls.setChecked(true);analog.setChecked(true);flip.setChecked(false);feedback.setChecked(false);sizing.setProgress(100);vertical.setProgress(60);neutral.setProgress(24);}));
        // Painel Vídeo e áudio (volume aqui; módulos abrem só eles, sem geral repetido)
        LinearLayout media=new LinearLayout(this);media.setOrientation(LinearLayout.VERTICAL);
        media.setPadding(dp(18),dp(16),dp(18),dp(16));
        media.addView(paneTitle("VÍDEO E ÁUDIO",ink));
        TextView level=caption("Volume   "+volume+"%",15,Main.WHITE);media.addView(level);
        SeekBar slider=new SeekBar(this);slider.setMax(100);slider.setProgress(volume);
        android.content.res.ColorStateList accent=android.content.res.ColorStateList.valueOf(ink);
        slider.setProgressTintList(accent);slider.setThumbTintList(accent);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int v,boolean fromUser){volume=v;level.setText("Volume   "+v+"%");}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        media.addView(slider,-1,dp(48));
        if(!stats.isEmpty())media.addView(caption(stats,14,ink));
        media.addView(menuButton("Gráficos   ›",false,()->new Performance(this,id,controls,"Gráficos")));
        media.addView(menuButton("Áudio   ›",false,()->new Performance(this,id,controls,"Áudio")));
        media.addView(caption("Filtro, renderer e latência valem ao reabrir o jogo. O volume vale na hora.",13,Main.SOFT));
        // Lateral + conteúdo
        LinearLayout[] panes={game,padPane,media};
        String[] names={"Partida","Controles","Vídeo e áudio"};
        FrameLayout content=new FrameLayout(this);
        for(LinearLayout pane:panes){
            ScrollView scroll=new ScrollView(this);scroll.addView(pane);
            scroll.setVisibility(pane==game?View.VISIBLE:View.GONE);content.addView(scroll,-1,-1);
        }
        LinearLayout rail=new LinearLayout(this);rail.setOrientation(LinearLayout.VERTICAL);
        rail.setBackgroundColor(Identity.tint(id,14));rail.setPadding(dp(8),dp(14),dp(8),dp(14));
        ImageView icon=new ImageView(this);
        icon.setImageResource(getResources().getIdentifier("console_"+id,"drawable",getPackageName()));
        icon.setContentDescription(Identity.title[id]);
        LinearLayout.LayoutParams iconLp=new LinearLayout.LayoutParams(dp(52),dp(52));iconLp.gravity=Gravity.CENTER_HORIZONTAL;
        rail.addView(icon,iconLp);
        TextView pauseLabel=caption(Lang.t("PAUSA"),11,ink);pauseLabel.setGravity(17);pauseLabel.setLetterSpacing(.14f);
        rail.addView(pauseLabel,-1,dp(28));
        LinearLayout[] railButtons=new LinearLayout[3];
        for(int k=0;k<3;k++){final int chosen=k;
            LinearLayout button=new LinearLayout(this);button.setOrientation(LinearLayout.VERTICAL);button.setGravity(17);
            button.setPadding(dp(4),dp(10),dp(4),dp(10));button.setMinimumHeight(dp(76));
            RailIcon glyph=new RailIcon(k,ink);button.addView(glyph,dp(30),dp(30));
            TextView label=caption(names[k],12,Main.WHITE);label.setGravity(17);label.setTypeface(ArenaUI.font(this));
            button.addView(label);
            button.setContentDescription(Lang.t(names[k]));ArenaUI.pressable(button);
            button.setOnClickListener(v->{
                for(int j=0;j<3;j++){
                    content.getChildAt(j).setVisibility(j==chosen?View.VISIBLE:View.GONE);
                    android.graphics.drawable.GradientDrawable pill=new android.graphics.drawable.GradientDrawable();
                    pill.setCornerRadius(dp(14));
                    pill.setColor(j==chosen?Identity.tint(id,42):Color.TRANSPARENT);
                    if(j==chosen)pill.setStroke(dp(1),ink);
                    railButtons[j].setBackground(pill);railButtons[j].setSelected(j==chosen);
                }
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);
            rail.addView(button,lp);railButtons[k]=button;
        }
        railButtons[0].performClick();
        LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.HORIZONTAL);
        android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TL_BR,new int[]{Identity.tint(id,20),Main.BG});
        bg.setCornerRadius(dp(24));bg.setStroke(dp(1),Identity.tint(id,44));shell.setBackground(bg);
        shell.setClipToOutline(true);
        shell.addView(rail,new LinearLayout.LayoutParams(dp(104),-1));
        shell.addView(content,new LinearLayout.LayoutParams(0,-1,1));
        dialog.setView(shell);
        dialog.setOnDismissListener(d->{
            preview=null;setFull(!controls.isChecked());pad.setVisibility(controls.isChecked()?View.VISIBLE:View.GONE);
            actions.setVisibility(pad.getVisibility());
            swap=flip.isChecked();haptics=feedback.isChecked();pad.stick=analog.isChecked();
            deckSize=sizing.getProgress();reach=vertical.getProgress();dead=neutral.getProgress();
            releasePads();stage.requestLayout();
            prefs.edit().putBoolean("swap."+id,swap).putBoolean("haptic."+id,haptics)
                .putInt("size."+id,deckSize).putInt("reach."+id,reach).putInt("dead."+id,dead)
                .putInt("volume."+id,volume)
                .putBoolean("pad."+id,controls.isChecked()).putBoolean("stick."+id,pad.stick).apply();
            touches=axesMask=physical=0;pad.invalidate();paused=false;
        });
        dialog.show();
        Window side=dialog.getWindow();side.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        // Celular na horizontal: menu em tela cheia de verdade.
        android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
        boolean landscape=dm.widthPixels>dm.heightPixels;
        side.setLayout(landscape?WindowManager.LayoutParams.MATCH_PARENT:Math.min(dp(620),dm.widthPixels-dp(12)),WindowManager.LayoutParams.MATCH_PARENT);
        side.setDimAmount(landscape?0f:.46f);shell.setTranslationX(dp(96));shell.animate().translationX(0).setDuration(180).start();
        dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        resume.requestFocus();
    }
    public void onCreate(Bundle bundle){
        super.onCreate(bundle);Lang.init(this);id=getIntent().getIntExtra("system",1);multi=id!=1;machine=id==10?Math.max(0,Atari.byName(getIntent().getStringExtra("name"))):0;
        // Console de TV (e PSP) abre em paisagem: tela e controles giram
        // juntos. Portáteis de tela dupla/vertical seguem o sensor.
        boolean tv=id==0||id==2||id==3||id==4||id==5||id==6||id==7||id==8||id==9||id==11||id==12||id==15||(id==10&&machine!=Atari.LYNX);
        setRequestedOrientation(tv?android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            :android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR);
        prefs=getSharedPreferences("arena",0);smooth=false;nc=id==4&&prefs.getBoolean("wii."+getIntent().getDataString(),false);
        swap=prefs.getBoolean("swap."+id,false);haptics=prefs.getBoolean("haptic."+id,false);
        deckSize=prefs.getInt("size."+id,100);reach=prefs.getInt("reach."+id,60);dead=prefs.getInt("dead."+id,24);
        volume=prefs.getInt("volume."+id,100);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Main.BG);
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        bar=new LinearLayout(this);bar.setBackgroundColor(Identity.tint(id,17));
        ImageView mark=new ImageView(this);
        mark.setImageResource(getResources().getIdentifier("console_"+id,"drawable",getPackageName()));
        mark.setContentDescription(Identity.title[id]);mark.setPadding(dp(7),dp(7),dp(7),dp(7));
        if(prefs.getBoolean("mark."+id,true))bar.addView(mark,dp(42),dp(48));
        pause=key("Menu",this::toggle);pause.setTextColor(Identity.ink[id]);
        java.util.List<TextView> strip=new java.util.ArrayList<>();
        strip.add(key("‹ Sair",this::askExit));strip.add(pause);
        for(Multi.Key k:(id==10?Multi.layoutAtari(machine):Multi.layout(id)))if(k.mask==4||k.mask==8)strip.add(hold(id==4?(nc?(k.mask==4?"2":"1"):(k.mask==4?"−":"+")):k.label,k.mask));
        if(id==10&&Atari.keyboard(machine))strip.add(key("Teclado",this::keyboard));
        if(id==0){strip.add(holdAction("VOLTAR",on->rewindHeld=on));strip.add(holdAction("TURBO",on->turbo=on));}
        for(TextView v:strip)
            bar.addView(v,new LinearLayout.LayoutParams(0,dp(48),1));
        root.addView(bar,-1,-2);
        loading=key("Preparando  •  "+Identity.title[id],()->{});loading.setTextColor(Identity.ink[id]);root.addView(loading,-1,dp(32));stage=new Deck();
        root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));
        screen=new SurfaceView(this);
        screen.getHolder().addCallback(new SurfaceHolder.Callback(){
            public void surfaceCreated(SurfaceHolder h){generation++;}
            public void surfaceChanged(SurfaceHolder h,int f,int w,int height){generation++;}
            public void surfaceDestroyed(SurfaceHolder h){generation++;}
        });
        pad=new Pad(false);actions=new Pad(true);pad.stick=nc||prefs.getBoolean("stick."+id,true);pad.setVisibility(prefs.getBoolean("pad."+id,true)?View.VISIBLE:View.GONE);actions.setVisibility(pad.getVisibility());stage.addView(screen);
        screen.setOnClickListener(v->{if(full)toggle();});
        if(id==13||id==14||id==4||(id==0&&prefs.getBoolean("snes.mouse",false)))screen.setOnTouchListener((v,e)->{
            Rect r=touchArea;int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN&&full&&e.getY()<r.centerY()){toggle();return true;}
            if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL||!r.contains((int)e.getX(),(int)e.getY())){
                penX=penY=-32768;return true;
            }
            penX=Math.round(65534f*(e.getX()-r.left)/r.width())-32767;
            penY=Math.round(65534f*(e.getY()-r.top)/r.height())-32767;
            return true;
        });
        int fx=prefs.getInt("fx."+id,0);
        smooth=fx==3||fx==4; // Suave/HQ do SNES: bilinear de alta qualidade
        effect=new View(this);
        if(fx==1||fx==2||fx==4){
            Bitmap tile=Bitmap.createBitmap(4,4,Bitmap.Config.ARGB_8888);
            for(int j=0;j<4;j++){tile.setPixel(j,3,fx==4?0x24000000:0x40000000);if(fx==2)tile.setPixel(3,j,0x30000000);}
            android.graphics.drawable.BitmapDrawable grid=new android.graphics.drawable.BitmapDrawable(getResources(),tile);
            grid.setTileModeXY(Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);effect.setBackground(grid);
        }
        stage.addView(effect);stage.addView(pad);stage.addView(actions);layoutStage();
        setContentView(root);setFull(pad.getVisibility()!=View.VISIBLE);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        worker.execute(this::play);
    }
    void layoutStage(){stage.requestLayout();}
    public void onConfigurationChanged(Configuration cfg){super.onConfigurationChanged(cfg);generation++;releasePads();layoutStage();}
    protected void onResume(){super.onResume();background=false;}
    protected void onPause(){penX=penY=-32768;background=true;axesMask=physical=triggerMask=0;releasePads();if(ready&&!done)requests.offer(5);super.onPause();}
    protected void onDestroy(){done=true;super.onDestroy();}
    volatile boolean turbo,rewindHeld;
    volatile int slot;
    volatile boolean quiet;
    void note(String s){if(quiet)return;String m=Lang.t(s);runOnUiThread(()->{if(!done)Toast.makeText(this,m,Toast.LENGTH_SHORT).show();});}
    int gameProfile;
    int latency(){return gameProfile==2?160:gameProfile==1?60:Performance.latency(prefs,id);}
    volatile Rect touchArea=new Rect();
    volatile int penX=-32768,penY=-32768;
    File staged;
    File cartDir;
    // .3ds criptografado: recusa humana lendo só os cabeçalhos, antes de
    // copiar GBs para o cache.
    void checkCitra()throws Exception{
        try(InputStream in=getContentResolver().openInputStream(getIntent().getData())){
            if(in==null)throw new IOException();
            byte[] head=readFully(in,512);
            String magic=head.length>=260?new String(head,256,4,java.nio.charset.StandardCharsets.US_ASCII):"";
            byte[] ncch=null;
            if(magic.equals("NCCH"))ncch=head;
            else if(magic.equals("NCSD")){
                long offset=Disc.ncchOffset(head);
                if(offset>512)skipFully(in,offset-512);
                if(offset>=512)ncch=readFully(in,512);
            }
            if(ncch!=null&&Disc.citraEncrypted(ncch))
                throw new IOException("Este .3ds está criptografado e o Arena 3D Duplo não abre. Use a versão descriptografada (decrypted) do seu dump ou um .3dsx.");
        }
    }
    static byte[] readFully(InputStream in,int count)throws IOException{
        byte[] out=new byte[count];int done=0;
        while(done<count){
            int n=in.read(out,done,count-done);
            if(n<0)break;done+=n;
        }
        return done==count?out:java.util.Arrays.copyOf(out,done);
    }
    static void skipFully(InputStream in,long count)throws IOException{
        while(count>0){
            long skipped=in.skip(count);
            if(skipped<=0){
                if(in.read()<0)break;skipped=1;
            }
            count-=skipped;
        }
    }
    // Irmãos da pasta do usuário: pai/clone, BIOS de sistema, samples e
    // CHD do Arcade (o motor lê a pasta do conjunto encenado e a pasta
    // persistente platform-15/mame) e trilhas do Dreamcast/Neo Geo CD
    // citadas no .gdi/.cue. Só cópia para o cache, com teto.
    static final class Sibling{
        android.net.Uri uri;String name;boolean dir;long size=-1;
    }
    java.util.List<Sibling> listSiblings(android.net.Uri parent)throws IOException{
        java.util.List<Sibling> out=new java.util.ArrayList<>();
        Folders.list(getContentResolver(),parent,(uri,name,dir)->{
            Sibling s=new Sibling();s.uri=uri;s.name=name;s.dir=dir;
            try(android.database.Cursor c=getContentResolver().query(uri,
                new String[]{android.provider.OpenableColumns.SIZE},null,null,null)){
                if(c!=null&&c.moveToFirst()&&!c.isNull(0))s.size=c.getLong(0);
            }catch(Exception ignored){}
            out.add(s);
        });
        return out;
    }
    java.util.List<Sibling> findSiblings(String game){
        android.net.Uri data=getIntent().getData();
        try{
            if(data!=null&&android.provider.DocumentsContract.isTreeUri(data)){
                String docId=android.provider.DocumentsContract.getDocumentId(data);
                int slash=docId.lastIndexOf('/');
                if(slash>0){
                    android.net.Uri parent=android.provider.DocumentsContract.buildDocumentUriUsingTree(
                        data,docId.substring(0,slash));
                    java.util.List<Sibling> found=listSiblings(parent);
                    for(Sibling s:found)if(s.name.equalsIgnoreCase(game))return found;
                }
            }
        }catch(Exception ignored){}
        String linked=prefs.getString(Folders.game(id),null);
        if(linked==null)return java.util.Collections.emptyList();
        try{
            java.util.ArrayDeque<android.net.Uri> todo=new java.util.ArrayDeque<>();
            java.util.HashSet<android.net.Uri> seen=new java.util.HashSet<>();
            todo.add(Folders.root(android.net.Uri.parse(linked)));
            while(!todo.isEmpty()&&seen.size()<512){
                android.net.Uri dir=todo.removeFirst();
                if(!seen.add(dir))continue;
                java.util.List<Sibling> children;
                try{children=listSiblings(dir);}catch(Exception e){continue;}
                for(Sibling s:children){
                    if(s.dir)todo.add(s.uri);
                    else if(s.name.equalsIgnoreCase(game))return children;
                }
            }
        }catch(Exception ignored){}
        return java.util.Collections.emptyList();
    }
    long copySibling(Sibling s,File dest,long cap){
        try{
            if(s.size>cap)return 0;
            if(dest.isFile()&&s.size>=0&&dest.length()==s.size)return 0;
            File parent=dest.getParentFile();
            if(parent!=null&&!parent.isDirectory()&&!parent.mkdirs())return 0;
            File tmp=new File(parent,dest.getName()+".part");
            long total=0;
            try(InputStream in=getContentResolver().openInputStream(s.uri);
                OutputStream out=new BufferedOutputStream(new FileOutputStream(tmp))){
                if(in==null)return 0;
                byte[] buffer=new byte[128*1024];int n;
                while((n=in.read(buffer))!=-1){
                    total+=n;
                    if(total>cap||done){tmp.delete();return 0;}
                    out.write(buffer,0,n);
                }
            }
            if(dest.exists()&&!dest.delete()){tmp.delete();return 0;}
            return tmp.renameTo(dest)?total:0;
        }catch(Exception e){return 0;}
    }
    void stageSiblings(File dir,File folder,String game,String ext){
        try{
            java.util.List<Sibling> siblings=findSiblings(game);
            if(siblings.isEmpty()){
                if(Disc.sheet(id,ext))note("Trilhas do disco não encontradas na pasta do jogo.");
                return;
            }
            long cap=id==15?4096L*Disc.MB:1536L*Disc.MB,used=0;
            if(Disc.sheet(id,ext)){
                String text=new String(java.nio.file.Files.readAllBytes(staged.toPath()),
                    java.nio.charset.StandardCharsets.ISO_8859_1);
                for(String ref:Disc.references(ext,text)){
                    Sibling hit=null;
                    for(Sibling s:siblings)if(!s.dir&&s.name.equalsIgnoreCase(ref))hit=s;
                    if(hit==null){note("Trilha não encontrada: "+ref);continue;}
                    progress("Preparando trilha  •  "+ref);
                    used+=copySibling(hit,new File(dir,ref),cap-used);
                }
                return;
            }
            if(id!=15)return;
            siblings.sort((a,b)->{
                int ra=Disc.siblingRank(id,game,a.name,a.dir),rb=Disc.siblingRank(id,game,b.name,b.dir);
                return ra!=rb?ra-rb:a.name.compareToIgnoreCase(b.name);
            });
            String stem=Disc.stem(game).toLowerCase(java.util.Locale.ROOT);
            for(Sibling s:siblings){
                int rank=Disc.siblingRank(id,game,s.name,s.dir);
                if(rank<0||used>=cap)continue;
                String low=s.name.toLowerCase(java.util.Locale.ROOT);
                if(s.dir){
                    for(Sibling child:listSiblings(s.uri)){
                        if(child.dir)continue;
                        String childLow=child.name.toLowerCase(java.util.Locale.ROOT);
                        if(low.equals(stem)&&childLow.endsWith(".chd")){
                            progress("Preparando  •  "+child.name);
                            used+=copySibling(child,new File(new File(dir,stem),childLow),cap-used);
                        }else if(low.equals("samples")&&childLow.equals(stem+".zip")){
                            stageSamples(child,folder,stem,cap-used);
                        }
                    }
                    continue;
                }
                progress("Preparando  •  "+low);
                used+=copySibling(s,new File(dir,low),cap-used);
                if(rank==0)copySibling(s,new File(new File(folder,"mame/bios"),low),cap);
                if(low.equals(stem+".zip"))stageSamples(s,folder,stem,cap);
            }
        }catch(Exception ignored){}
    }
    void stageSamples(Sibling s,File folder,String stem,long cap){
        copySibling(s,new File(new File(folder,"mame/samples"),stem+".zip"),cap);
    }
    // VMU/SRAM: o núcleo pode gravar na pasta de saves (persistente) ou ao
    // lado do disco no cache (volátil). Sincroniza os dois lados: antes de
    // abrir leva o persistente ao cache; ao fechar traz de volta.
    void syncFiles(File folder,File dir,boolean toCache,java.util.function.Predicate<String> wanted){
        try{
            File from=toCache?folder:dir,to=toCache?dir:folder;
            File[] files=from.listFiles();
            if(files==null)return;
            for(File f:files){
                if(!f.isFile()||!wanted.test(f.getName().toLowerCase(java.util.Locale.ROOT)))continue;
                File dest=new File(to,f.getName());
                if(dest.isFile()&&dest.lastModified()>=f.lastModified()&&dest.length()==f.length())continue;
                try(InputStream in=new FileInputStream(f);
                    OutputStream out=new BufferedOutputStream(new FileOutputStream(dest))){
                    byte[] buffer=new byte[65536];int n;
                    while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
                }
                dest.setLastModified(f.lastModified());
            }
        }catch(Exception ignored){}
    }
    // VMU compartilhado de antes do preset por jogo vira o VMU deste jogo.
    void migrateVmu(File folder,String tag){
        try{
            File shared=new File(folder,"vmu_save_A1.bin");
            File own=new File(folder,tag+"_vmu_save_A1.bin");
            if(shared.isFile()&&!own.exists()){
                try(InputStream in=new FileInputStream(shared);
                    OutputStream out=new BufferedOutputStream(new FileOutputStream(own))){
                    byte[] buffer=new byte[65536];int n;
                    while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
                }
            }
        }catch(Exception ignored){}
    }
    void syncVmu(File folder,File dir,boolean toCache){
        syncFiles(folder,dir,toCache,name->name.contains("vmu")&&name.endsWith(".bin"));
    }
    void syncSram(File folder,File dir,String tag,boolean toCache){
        syncFiles(folder,dir,toCache,name->name.equals(tag+".srm")||name.equals(tag+".sav"));
    }
    void copyAssets(String path,File dest)throws Exception{
        String[] list=getAssets().list(path);
        if(list!=null&&list.length>0){dest.mkdirs();for(String n:list)copyAssets(path+"/"+n,new File(dest,n));return;}
        if(dest.exists()&&dest.length()>0)return;
        dest.getParentFile().mkdirs();
        try(InputStream src=getAssets().open(path);OutputStream out=new FileOutputStream(dest)){
            byte[] buf=new byte[32768];int read;while((read=src.read(buf))!=-1)out.write(buf,0,read);
        }
    }
    int mount()throws Exception{
        String name=getIntent().getStringExtra("name");
        if(name==null||!Disc.supported(id,name))throw new IOException();
        String ext=name.substring(name.lastIndexOf('.')+1).toLowerCase(java.util.Locale.ROOT);
        File folder=new File(getFilesDir(),"platform-"+id);
        if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException();
        if(id==3||id==4){
            progress("Preparando "+Identity.title[id]);
            DolphinAssets.prepare(folder,getAssets().open("dolphin-sys.zip"),prefs.getBoolean("mmjr."+id,false)?getAssets().open("mmjr.profile"):null);
        }
        if(id==6)copyAssets("PPSSPP",new File(folder,"PPSSPP")); // assets completos, sem enxugar
        if(id==7){
            // BIOS obrigatória: <system>/pcsx2/bios (armsx2_bios=auto).
            // Memory cards e ajustes persistem em platform-7/pcsx2.
            for(String sub:new String[]{"pcsx2/bios","pcsx2/memcards","pcsx2/cheats","pcsx2/inis","memcards"})new File(folder,sub).mkdirs();
            File[] bios=new File(folder,"pcsx2/bios").listFiles();
            boolean ready=false;if(bios!=null)for(File f:bios)if(f.isFile()&&f.length()==4194304)ready=true;
            if(!ready)throw new IOException("BIOS do PS2 não vinculada. Vincule a BIOS do seu console (SCPH*.BIN de 4 MiB) em Consoles > PlayStation 2 > Selecionar BIOS.");
        }
        if(id==13&&(ext.equals("3ds")||ext.equals("cci")||ext.equals("cxi")))checkCitra();
        staged=File.createTempFile("arena-", "."+ext,getCacheDir());
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        byte[] header=new byte[id==7?34816:id>=12||id==10?8192:32],buffer=new byte[128*1024];
        long length=0;
        try(InputStream in=getContentResolver().openInputStream(getIntent().getData());
            OutputStream out=new BufferedOutputStream(new FileOutputStream(staged))){
            if(in==null)throw new IOException();
            int n;
            while((n=in.read(buffer))!=-1){
                if(done||length+n>Disc.limit(id))throw new IOException();
                if(length<header.length)System.arraycopy(buffer,0,header,(int)length,Math.min(n,header.length-(int)length));
                hash.update(buffer,0,n);out.write(buffer,0,n);length+=n;
                if(length>=(1L<<24)&&length%(1L<<24)<n)progress("Preparando  •  "+(length/Disc.MB)+" MB");
            }
        }
        Disc.validate(id,ext,header,length);if(id==10)machine=Atari.detect(name,header,length);
        StringBuilder tag=new StringBuilder("disc-"+id+"-");
        boolean europe=id==11&&new File(folder,"neogeo.zip").exists()&&Bios.europe(new File(folder,"neogeo.zip"));if(europe)tag.append("eu-");
        // Estado por modo: save MVS antigo mantém a tag; AES/CD ganham a sua,
        // sem apagar nem tentar abrir estado de outro modo.
        if(id==11&&(ext.equals("cue")||ext.equals("chd")))tag.append("cd-");
        else if(id==11&&!new File(folder,"neogeo.zip").exists())tag.append("aes-");
        // Troca de motor: estado antigo preservado com a tag velha,
        // nunca apagado nem forçado no motor novo.
        if(id==14)tag.append("ds2-");if(id==13)tag.append("az1-");
        for(byte b:hash.digest())tag.append(String.format("%02x",b&255));
        if(id>=12||id==2||id==5||id==8||id==10||id==11){
            File dir=new File(getCacheDir(),"disc-"+id);
            if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
            // Arcade: o motor identifica o jogo pelo nome curto do arquivo.
            File stable=new File(dir,id==15?name.toLowerCase(java.util.Locale.ROOT):tag+"."+ext);
            if(!staged.renameTo(stable))throw new IOException();
            staged=stable;
            if(id==12)new File(folder,"dc").mkdirs();
            if(id==15)for(String sub:new String[]{"mame/cfg","mame/nvram","mame/states","mame/samples","mame/bios","mame/roms"})
                new File(folder,sub).mkdirs();
            if(id==12||id==15||id==11||id==10||id==5||id==8)stageSiblings(dir,folder,name,ext);
            if(id==12){migrateVmu(folder,tag.toString());syncVmu(folder,dir,true);}
            if(id==14)syncSram(folder,dir,tag.toString(),true);
        }
        state=new AtomicFile(new File(getFilesDir(),tag+".state"));
        if(done)return 0;
        progress("Iniciando "+Identity.title[id]);
        if(vulkan){
            for(int k=0;k<100&&!done&&!screen.getHolder().getSurface().isValid();k++)Thread.sleep(20);
            if(done)return 0;
            vkGeneration=generation;
            prefs.edit().putBoolean("vk.pending."+id,true).commit();
        }
        int timing=launchDisc(folder,europe);
        if(id==10&&timing==0)throw new IOException(machine==Atari.LYNX?"Não abriu. Confira o cartucho Lynx e a lynxboot.img vinculada em Consoles > Atari > Selecionar BIOS.":"Não abriu este arquivo Atari. Confira se é da máquina certa (2600/5200/7800/800/Lynx/Jaguar/ST) e se a BIOS opcional vinculada está íntegra — nada foi apagado.");
        if(id==15&&timing==0)throw new IOException("Não abriu este conjunto. O Arena Fliperama usa conjuntos atuais (0.289): confira o nome curto original do ZIP/7Z e se pai, BIOS, samples e CHD estão na mesma pasta. Conjunto antigo (0.139) não abre aqui — nada foi apagado.");
        return timing;
    }
    int launchDisc(File folder,boolean europe)throws Exception{
        return Multi.disc(id,staged.getAbsolutePath(),folder.getAbsolutePath(),europe,vulkan?screen.getHolder().getSurface():null);
    }
    volatile int generation;
    volatile String stats="";
    TextView loading;
    void progress(String message){String m=Lang.t(message);runOnUiThread(()->loading.setText(m));}
    byte[] read() throws Exception {
        try(InputStream in=getContentResolver().openInputStream(getIntent().getData());
            ByteArrayOutputStream out=new ByteArrayOutputStream()){
            if(in==null)throw new IOException();
            byte[] buffer=new byte[32768];int n;
            while((n=in.read(buffer))!=-1){
                if(out.size()+n>(id==16?67108864:id>=17?16777216:8388608)||done)throw new IOException();
                out.write(buffer,0,n);
            }
            byte[] bytes=Multi.cartridge(id,out.toByteArray());
            StringBuilder id=new StringBuilder(multi?"system-"+this.id+"-":"nes-");
            for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))id.append(String.format("%02x",b&255));
            state=new AtomicFile(new File(getFilesDir(),id+".state"));
            // Pasta persistente por jogo: SRAM/bateria não mora mais no cache.
            cartDir=new File(new File(getFilesDir(),"platform-"+this.id),id.toString());
            if(!cartDir.isDirectory())cartDir.mkdirs();
            return bytes;
        }
    }
    void backup(AtomicFile state){
        if(!prefs.contains(Folders.ROOT)){note("Partida salva");return;}
        try{
            Folders.output(this,prefs,state.getBaseFile(),null,getIntent().getStringExtra("name"));
            note("Partida salva • Cópia em save");
        }catch(Exception e){note("Salvo no aparelho. Confira o acesso à pasta save.");}
    }
    AtomicFile slotFile(){
        if(id!=0||slot==0)return state;
        return new AtomicFile(new File(state.getBaseFile().getAbsolutePath()+".slot"+slot));
    }
    boolean process(int command){
        AtomicFile state=slotFile();
        try{
            if((id>=12&&id<=15)||id==6||id==10||Identity.gpu(id)){
                boolean ok=Multi.state(state.getBaseFile().getAbsolutePath(),command==1);
                if(ok&&command==1){backup(state);return true;}
                note(ok?(command==1?"Partida salva":"Partida restaurada"):(command==1?"Falha ao salvar. Confira o espaço livre.":"Sem estado compatível."));return ok;
            }
            if(command==2){byte[] data=state.readFully();note((multi?Multi.load(data):load(data))?"Partida restaurada":"Estado incompatível");return false;}
            byte[] data=multi?Multi.save():save();if(data==null)throw new IOException();
            FileOutputStream out=state.startWrite();
            try{out.write(data);state.finishWrite(out);}
            catch(IOException e){state.failWrite(out);throw e;}
            backup(state);return true;
        }catch(IOException|RuntimeException e){note(command==2?"Sem partida salva":"Falha ao salvar");return false;}
    }
    AudioTrack audio(int rate){
        int format=AudioFormat.ENCODING_PCM_16BIT,channels=AudioFormat.CHANNEL_OUT_STEREO;
        try{
            AudioTrack track=new AudioTrack(AudioManager.STREAM_MUSIC,rate,channels,format,
                Math.max(4*((rate*latency()+999)/1000),AudioTrack.getMinBufferSize(rate,channels,format)),AudioTrack.MODE_STREAM);
            if(track.getState()==AudioTrack.STATE_INITIALIZED)return track;
            track.release();
        }catch(RuntimeException ignored){}
        note("Áudio indisponível");return null;
    }
    void play(){
        AudioTrack sound=null;boolean live=false;int drops=0;
        try{
            System.loadLibrary(multi?"arena_multi":"arena_nes");
            if(prefs.getBoolean("vk.pending."+id,false)){
                prefs.edit().remove("per."+id+"."+getIntent().getDataString()).putBoolean("vk."+id,false).remove("vk.pending."+id).commit();
                note("Vulkan interrompido. Motor padrão restaurado.");
            }
            gameProfile=Identity.gpu(id)?prefs.getInt("per."+id+"."+getIntent().getDataString(),0):0;
            vulkan=multi&&gameProfile!=2&&(gameProfile==3||Performance.vulkan(prefs,id))&&getPackageManager().hasSystemFeature("android.hardware.vulkan.version");
            String gameName=getIntent().getStringExtra("name");String gameExt=gameName==null?"":Disc.ext(gameName);
            int flags=Performance.flags(prefs,id)|(id==7?Performance.upscale(prefs)<<13:0)|(id==4?(nc?128:64):0)
                |((Performance.gc(id)||id==6||id==13)?Performance.scale(prefs,id)<<15:0)
                |(id==0&&prefs.getBoolean("snes.lle",false)?131072:0)
                |(id==0?Math.max(0,Math.min(2,prefs.getInt("snes.motor",0)))<<21:0)
                |(id==0?Math.max(0,Math.min(3,prefs.getInt("snes.superfx",0)))<<23:0)
                |(id==0?Math.max(0,Math.min(2,prefs.getInt("snes.region",0)))<<25:0)
                |(id==0&&prefs.getBoolean("snes.gamma",false)?1<<27:0)
                |(id==0&&prefs.getBoolean("snes.crop",false)?1<<28:0)
                |(id==0&&prefs.getBoolean("snes.mouse",false)?1<<29:0)
                |(id==9?(gameExt.equals("gg")?1<<18:gameExt.equals("sg")?2<<18:0):0)
                |(id==6&&prefs.getBoolean("psp.software",false)?1048576:0);
            if(multi){Multi.configure(flags|(vulkan?4096:0));Multi.options(Performance.optionsText(prefs,id));}else configureAudio(prefs.getBoolean("nes.audioFilter",true),prefs.getBoolean("nes.dmcPop",true));
            boolean direct=vulkan||gameProfile==1||(gameProfile==0&&Performance.direct(prefs,id)),meter=prefs.getBoolean("meter."+id,Performance.gc(id));
            int bound=-1,frames=0,shown=0;long start=0;
            boolean disc=Identity.gpu(id)||id==2||id==5||id==6||id==10||(id>=11&&id<=15)||(id==8&&(gameExt.equals("cue")||gameExt.equals("chd")||gameExt.equals("iso")));
            int timing=disc?mount():multi?Multi.open(id,read(),cartDir.getAbsolutePath()):open(read(),cartDir.getAbsolutePath());
            if(vulkan&&timing==0&&!done){
                // Vulkan não subiu neste aparelho: tenta OpenGL ES na
                // mesma abertura, sem voltar ao menu. Fica gravado.
                prefs.edit().putBoolean("vk."+id,false).remove("vk.pending."+id).commit();
                vulkan=false;direct=gameProfile==1||(gameProfile==0&&Performance.direct(prefs,id));
                note("Vulkan não abriu neste aparelho. Tentando OpenGL ES.");
                if(multi)Multi.configure(flags);
                timing=disc?mount():0;
            }
            if(vulkan)bound=vkGeneration;
            if(timing==0&&Identity.gpu(id)){failDialog(Performance.gc(id)
                ?"Não abriu este jogo. Confira o disco (iso/gcm/rvz no GameCube, iso/wbfs/rvz no Wii) e o espaço livre. Nada foi apagado."
                :"Não abriu este jogo. Confira o disco, a BIOS vinculada e o espaço livre. Nada foi apagado.");return;}
            if(timing==0)throw new IOException();
            ready=true;runOnUiThread(()->{loading.setText(Lang.t("Iniciando…"));loading.setVisibility(meter&&!full?View.VISIBLE:View.GONE);});
            if(id==0&&!prefs.getString("cheat."+getIntent().getDataString(),"").trim().isEmpty())requests.offer(6);
            int rate=multi?timing>>>14:48000;
            long period=100000000000L/(multi?timing&16383:timing);
            int[] rgb=new int[1024*768],size=new int[3];short[] pcm=new short[65536];
            Bitmap image=Bitmap.createBitmap(1024,768,Bitmap.Config.ARGB_8888);
            SurfaceHolder holder=screen.getHolder();int appliedVolume=-1;
            Paint brush=new Paint(smooth?Paint.FILTER_BITMAP_FLAG:0);
            Rect src=new Rect(),dst=new Rect();
            boolean useAA=gameProfile!=2&&prefs.getBoolean("aa."+id,true); // AAudio com ritmo dinâmico é o padrão de todos os motores
            if(useAA&&!multi)System.loadLibrary("arena_multi");
            if(!useAA)sound=audio(rate);
            short[] lead=new short[2*(rate*latency()/2000)];
            boolean registered=false;long next=0;int emptyFrames=0;boolean redraw=false;
            while(!done){
                Integer cmd;
                while((cmd=requests.poll())!=null){
                    if(cmd==4){
                        if(src.isEmpty()){note("Aguarde o primeiro quadro.");continue;}
                        try{
                            if(vulkan){
                                Bitmap copy=Bitmap.createBitmap(screen.getWidth(),screen.getHeight(),Bitmap.Config.ARGB_8888);
                                android.view.PixelCopy.request(screen,copy,status->new Thread(()->{
                                    try{
                                        if(status!=android.view.PixelCopy.SUCCESS)throw new Exception();
                                        Folders.output(this,prefs,null,copy,getIntent().getStringExtra("name"));
                                        note("Captura salva em snaps");
                                    }catch(Exception ex){note("Captura indisponível");}finally{copy.recycle();}
                                }).start(),new android.os.Handler(getMainLooper()));
                                continue;
                            }
                            if(direct){
                                if(!Multi.snapshot(rgb)){note("Captura indisponível");continue;}
                                image.setPixels(rgb,0,src.width(),0,0,src.width(),src.height());
                            }
                            Bitmap shot=Bitmap.createBitmap(image,0,0,src.width(),src.height());
                            Folders.output(this,prefs,null,shot,getIntent().getStringExtra("name"));
                            if(shot!=image)shot.recycle();note("Captura salva em snaps");
                        }catch(Exception e){note("Não foi possível salvar a captura.");}
                        continue;
                    }
                    if(cmd==6){
                        int applied=multi?Multi.cheat(prefs.getString("cheat."+getIntent().getDataString(),"")):-1;
                        note(applied<0?"Códigos indisponíveis neste motor":applied==0?"Códigos desligados":"Códigos aplicados: "+applied);
                        continue;
                    }
                    if(cmd==3){
                        if(process(1)){runOnUiThread(this::finish);return;}
                        runOnUiThread(()->{exiting=false;paused=false;});
                    }else if(cmd==5){quiet=true;process(1);quiet=false;}
                    else{process(cmd);if(cmd==2)redraw=true;}
                }
                if(background||paused&&!redraw||!holder.getSurface().isValid()){
                    if(live){Multi.endAudio();live=false;}
                    if(sound!=null&&sound.getPlayState()==AudioTrack.PLAYSTATE_PLAYING){sound.pause();sound.flush();}
                    start=0;frames=shown=0;next=0;LockSupport.parkNanos(16000000);continue;
                }
                redraw=false;
                if(direct&&generation!=bound){
                    int current=generation;
                    if(!Multi.attach(holder.getSurface())){
                        if(!holder.getSurface().isValid()||current!=generation)continue;
                        if(vulkan){fallback();return;}
                        direct=false;note("Usando modo de compatibilidade.");
                    }else bound=current;
                }
                int mask=aux|touches|buttons|physical|axesMask|triggerMask;
                if(id==12)mask=(mask&~0xc00)|((mask&1024)!=0?4096:0)|((mask&2048)!=0?8192:0);
                // SNES: VOLTAR segura e volta no tempo (passo a cada 4
                // quadros); captura a cada 20 quadros, ~16 s guardados.
                if(id==0&&rewindHeld&&frames%4==0)Multi.rewindStep();
                int info=multi?Multi.frame(mask,rgb,pcm,size,false,thumb!=0?thumb:external,thumbR!=0?thumbR:externalR,penX,penY):frame(mask,rgb,pcm);
                if(id==0&&turbo&&!rewindHeld){
                    // TURBO: dois quadros extras por quadro da tela (3×),
                    // som só do último pra não virar ruído.
                    Multi.frame(mask,rgb,pcm,size,false,thumb!=0?thumb:external,thumbR!=0?thumbR:externalR,penX,penY);
                    info=Multi.frame(mask,rgb,pcm,size,false,thumb!=0?thumb:external,thumbR!=0?thumbR:externalR,penX,penY);
                }
                if(id==0&&!rewindHeld&&prefs.getBoolean("snes.rewind",true)&&frames%20==0)Multi.rewindCapture();
                int w=multi?size[0]:info>>>20,h=multi?size[1]:(info>>12)&255,n=multi?info:info&4095;
                if(multi&&w>0&&h>0&&w*h>rgb.length){
                    rgb=new int[w*h];
                    Bitmap grown=Bitmap.createBitmap(Math.max(w,image.getWidth()),Math.max(h,image.getHeight()),Bitmap.Config.ARGB_8888);
                    image.recycle();image=grown;
                }
                if(vulkan&&!registered&&size[2]==0&&++emptyFrames>900){fallback();return;}
                if(!vulkan&&(Identity.gpu(id)||(id>=12&&id<=15))&&(w==0||h==0)&&++emptyFrames>900){note("Sem imagem. Tente outro formato de disco.");runOnUiThread(this::finish);return;}
                if(n>0&&useAA&&!paused){
                    if(!live)live=Multi.startAudio(rate,latency());
                    if(!live||(drops=Multi.writeAudio(pcm,n,volume))<0){
                        if(live)Multi.endAudio();live=useAA=false;sound=audio(rate);note("AAudio indisponível. Usando AudioTrack.");
                    }
                }
                if(n>0&&sound!=null&&!paused){
                    if(appliedVolume!=volume){appliedVolume=volume;sound.setVolume(appliedVolume/100f);}
                    if(sound.getPlayState()!=AudioTrack.PLAYSTATE_PLAYING){
                        sound.write(lead,0,lead.length,AudioTrack.WRITE_NON_BLOCKING);
                        sound.play();
                    }
                    for(int offset=0;offset<n&&!done;){
                        int sent=sound.write(pcm,offset,n-offset,AudioTrack.WRITE_BLOCKING);
                        if(sent<=0){sound.release();sound=null;note("Saída de áudio interrompida");break;}
                        offset+=sent;
                    }
                }
                if(direct&&size[2]<0){
                    if(bound!=generation||!holder.getSurface().isValid()){bound=-1;continue;}
                    if(vulkan){fallback();return;}
                    note("Falha de vídeo. Selecione Compatibilidade no perfil.");runOnUiThread(this::finish);return;
                }
                if(direct&&size[2]==1)src.set(0,0,w,h);
                if(!direct&&w>0&&h>0){
                    image.setPixels(rgb,0,w,0,0,w,h);src.set(0,0,w,h);
                    Canvas c=holder.lockCanvas();
                    if(c!=null)try{
                        c.drawColor(Color.BLACK);
                        int x=c.getWidth()/2,y=c.getHeight()/2,u=Math.min(x/4,y/3);
                        if(id>=12||(id==10&&machine>=Atari.LYNX)){
                            float k=Math.min((2f*x)/w,(2f*y)/h);
                            int dx=Math.round(w*k/2),dy=Math.round(h*k/2);
                            dst.set(x-dx,y-dy,x+dx,y+dy);
                            if(!touchArea.equals(dst))touchArea=new Rect(dst);
                        }else if(id==6){int q=Math.min(x/16,y/9);dst.set(x-16*q,y-9*q,x+16*q,y+9*q);}else dst.set(x-4*u,y-3*u,x+4*u,y+3*u);
                        if(!touchArea.equals(dst))touchArea=new Rect(dst);
                        brush.setFilterBitmap(smooth);c.drawBitmap(image,src,dst,brush);
                    }finally{holder.unlockCanvasAndPost(c);}
                }
                long now=System.nanoTime();
                if(start==0)start=now;
                if(vulkan&&!registered&&size[2]==1)prefs.edit().remove("vk.pending."+id).apply();
                if(!registered&&(direct?size[2]==1:w>0&&h>0)){
                    registered=true;prefs.edit().putString("recent."+id,getIntent().getDataString()).apply();
                }
                frames++;if(direct?size[2]==1:w>0)shown++;
                if(now-start>=1000000000L){
                    stats=(vulkan?"Vulkan  •  ":direct?"GPU  •  ":"")+Math.round(shown*1e9/(now-start))+" fps  ·  "+Math.round(100.0*frames*period/(now-start))+"%  ·  "+(useAA?"AAudio · "+drops+" cortes":sound==null?"sem som":sound.getUnderrunCount()+" falhas de áudio");
                    if(meter)progress(stats);
                    start=now;frames=shown=0;
                }
                if(now-next>period*3)next=now;
                next+=period;LockSupport.parkNanos(next-System.nanoTime());
            }
        }catch(Exception|UnsatisfiedLinkError e){
            note(e instanceof UnsatisfiedLinkError?"Motor indisponível. Verifique o suporte ARM64."
                :e instanceof IOException&&e.getMessage()!=null&&e.getMessage().length()>10?e.getMessage()
                :"Confira o formato do jogo e o espaço livre no aparelho.");
            runOnUiThread(this::finish);
        }finally{
            if(vulkan)prefs.edit().remove("vk.pending."+id).apply();
            if(live)Multi.endAudio();if(ready){if(multi)Multi.close();else close();}
            if(ready&&staged!=null&&staged.getParentFile()!=null){
                File folder=new File(getFilesDir(),"platform-"+id);
                if(id==12)syncVmu(folder,staged.getParentFile(),false);
                if(id==14&&state!=null)syncSram(folder,staged.getParentFile(),
                    state.getBaseFile().getName().replace(".state",""),false);
            }
            if(staged!=null)staged.delete();if(sound!=null)sound.release();
        }
    }
    public boolean onGenericMotionEvent(MotionEvent event){
        if(event.isFromSource(InputDevice.SOURCE_JOYSTICK)){
            float x=event.getAxisValue(MotionEvent.AXIS_X),y=event.getAxisValue(MotionEvent.AXIS_Y);
            external=(Identity.gpu(id)||id==12||id==13||id==15||id==2||id==6)?PadGeometry.analog(x*86,y*86,dead):0;
            externalR=id==7?PadGeometry.analog(event.getAxisValue(MotionEvent.AXIS_Z)*86,event.getAxisValue(MotionEvent.AXIS_RZ)*86,dead):0;
            axesMask=DeckPlan.axes(event.getAxisValue(MotionEvent.AXIS_X),event.getAxisValue(MotionEvent.AXIS_Y),
                event.getAxisValue(MotionEvent.AXIS_Z),event.getAxisValue(MotionEvent.AXIS_RZ),
                event.getAxisValue(MotionEvent.AXIS_HAT_X),event.getAxisValue(MotionEvent.AXIS_HAT_Y),
                dead,Identity.gpu(id)||id==12||id==13||id==15||id==2||id==6);
            int lt=Math.round(Math.max(0,Math.min(1,event.getAxisValue(MotionEvent.AXIS_LTRIGGER)))*15);
            int rt=Math.round(Math.max(0,Math.min(1,event.getAxisValue(MotionEvent.AXIS_RTRIGGER)))*15);
            triggerMask=(lt<<24)|(rt<<28);
            if(lt>0)axesMask|=4096;if(rt>0)axesMask|=8192;
            pad.invalidate();actions.invalidate();return true;
        }
        return super.onGenericMotionEvent(event);
    }
    static int retroKey(int android){
        if(android>=KeyEvent.KEYCODE_A&&android<=KeyEvent.KEYCODE_Z)return 97+android-KeyEvent.KEYCODE_A;
        if(android>=KeyEvent.KEYCODE_0&&android<=KeyEvent.KEYCODE_9)return 48+android-KeyEvent.KEYCODE_0;
        switch(android){
            case KeyEvent.KEYCODE_SPACE:return 32;
            case KeyEvent.KEYCODE_ENTER:return 13;
            case KeyEvent.KEYCODE_DEL:return 8;
            case KeyEvent.KEYCODE_ESCAPE:return 27;
            case KeyEvent.KEYCODE_TAB:return 9;
            case KeyEvent.KEYCODE_SHIFT_LEFT:case KeyEvent.KEYCODE_SHIFT_RIGHT:return 304;
            case KeyEvent.KEYCODE_CTRL_LEFT:case KeyEvent.KEYCODE_CTRL_RIGHT:return 306;
            case KeyEvent.KEYCODE_ALT_LEFT:case KeyEvent.KEYCODE_ALT_RIGHT:return 308;
            case KeyEvent.KEYCODE_F1:return 282;case KeyEvent.KEYCODE_F2:return 283;
            case KeyEvent.KEYCODE_F3:return 284;case KeyEvent.KEYCODE_F4:return 285;
            case KeyEvent.KEYCODE_F5:return 286;case KeyEvent.KEYCODE_F6:return 287;
            case KeyEvent.KEYCODE_F7:return 288;case KeyEvent.KEYCODE_F8:return 289;
            case KeyEvent.KEYCODE_F9:return 290;case KeyEvent.KEYCODE_F10:return 291;
            case KeyEvent.KEYCODE_PERIOD:return 46;case KeyEvent.KEYCODE_COMMA:return 44;
            case KeyEvent.KEYCODE_MINUS:return 45;case KeyEvent.KEYCODE_EQUALS:return 61;
            case KeyEvent.KEYCODE_SLASH:return 47;case KeyEvent.KEYCODE_SEMICOLON:return 59;
            case KeyEvent.KEYCODE_APOSTROPHE:return 39;case KeyEvent.KEYCODE_LEFT_BRACKET:return 91;
            case KeyEvent.KEYCODE_RIGHT_BRACKET:return 93;case KeyEvent.KEYCODE_BACKSLASH:return 92;
            default:return 0;
        }
    }
    // Teclado touch honesto pros computadores Atari e keypad do 5200:
    // cada tecla manda down/up de verdade pro motor (callback libretro).
    void keyboard(){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);
        panel.setBackgroundColor(0xff0a1626);panel.setPadding(dp(10),dp(10),dp(10),dp(10));
        String[] rows=machine==Atari.M5200
            ?new String[]{"123","456","789","*0#"}
            :new String[]{"1234567890","QWERTYUIOP","ASDFGHJKL","ZXCVBNM"};
        for(String row:rows){
            LinearLayout line=new LinearLayout(this);
            for(char c:row.toCharArray()){
                TextView key=key(String.valueOf(c),()->{});
                key.setTextSize(16);key.setGravity(17);key.setMinHeight(dp(52));
                final int code=Character.toLowerCase(c);
                key.setOnTouchListener((v,e)->{
                    int a=e.getActionMasked();
                    if(a==MotionEvent.ACTION_DOWN){if(ready)Multi.key(code,true);v.setBackgroundColor(Identity.tint(id,45));}
                    if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){if(ready)Multi.key(code,false);v.setBackgroundColor(Color.TRANSPARENT);}
                    return true;
                });
                line.addView(key,new LinearLayout.LayoutParams(0,dp(52),1));
            }
            panel.addView(line);
        }
        LinearLayout special=new LinearLayout(this);
        String[][] keys={{"ESC","27"},{"TAB","9"},{"ESPAÇO","32"},{"ENTER","13"},{"⌫","8"},{"F1","282"},{"F2","283"},{"F3","284"},{"F4","285"}};
        for(String[] entry:keys){
            TextView key=key(entry[0],()->{});key.setTextSize(13);key.setGravity(17);
            final int code=Integer.parseInt(entry[1]);
            key.setOnTouchListener((v,e)->{
                int a=e.getActionMasked();
                if(a==MotionEvent.ACTION_DOWN&&ready)Multi.key(code,true);
                if((a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL)&&ready)Multi.key(code,false);
                return true;
            });
            special.addView(key,new LinearLayout.LayoutParams(0,dp(52),1));
        }
        panel.addView(special);
        new android.app.AlertDialog.Builder(this).setTitle(Atari.machine[machine]+"   /   "+Lang.t("Teclado"))
            .setView(panel).setNegativeButton(Lang.t("Fechar"),null).show();
    }
    public boolean dispatchKeyEvent(KeyEvent event){
        if(id==10&&Atari.keyboard(machine)){
            int code=retroKey(event.getKeyCode());
            if(code>0){if(ready)Multi.key(code,event.getAction()==0);return true;}
        }
        int mask=0;
        switch(event.getKeyCode()){
            case KeyEvent.KEYCODE_BUTTON_MODE:if(event.getAction()==0)toggle();return true;
            case KeyEvent.KEYCODE_DPAD_UP:mask=16;break;
            case KeyEvent.KEYCODE_DPAD_DOWN:mask=32;break;
            case KeyEvent.KEYCODE_DPAD_LEFT:mask=64;break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:mask=128;break;
            case KeyEvent.KEYCODE_BUTTON_L2:mask=4096;break;
            case KeyEvent.KEYCODE_BUTTON_R2:mask=8192;break;
            case KeyEvent.KEYCODE_BUTTON_X:mask=(id==7||id==5||id==6)?2:512;break;
            case KeyEvent.KEYCODE_BUTTON_Y:mask=(id==7||id==5||id==6)?512:2;break;
            case KeyEvent.KEYCODE_BUTTON_L1:mask=1024;break;
            case KeyEvent.KEYCODE_BUTTON_R1:mask=2048;break;
            case KeyEvent.KEYCODE_BUTTON_A:mask=id==10||id==7||id==2||id==5||id==6?1:256;break;
            case KeyEvent.KEYCODE_BUTTON_B:mask=(id==7||id==5||id==6)?256:id==2?2:1;break;
            case KeyEvent.KEYCODE_BUTTON_START:mask=8;break;
            case KeyEvent.KEYCODE_BUTTON_SELECT:mask=4;break;
            case KeyEvent.KEYCODE_BUTTON_THUMBL:mask=16384;break;
            case KeyEvent.KEYCODE_BUTTON_THUMBR:mask=32768;break;
            default:return super.dispatchKeyEvent(event);
        }
        if(event.getAction()==0)physical|=mask;else physical&=~mask;
        pad.invalidate();actions.invalidate();return true;
    }
    class Pad extends View {
        final Paint pen=new Paint(3);
        boolean stick=true;
        final Multi.Key[] keys;final boolean action;
        final PadGeometry geo=new PadGeometry();
        int owner=-1,ownerR=-1;
        float dx,dy,dxR,dyR;
        boolean joystick(){return !action&&(id==2||id==6||id==10||id==12||id==13||id==15||Identity.gpu(id))&&stick;}
        void release(){owner=-1;ownerR=-1;if(!action)thumb=0;if(action)thumbR=0;dx=dy=dxR=dyR=0;if(action)buttons=0;else touches=0;invalidate();}
        protected void onSizeChanged(int w,int h,int oldW,int oldH){geo.scale=Math.min(w/400f,h/568f);geo.left=w/2f-(action?600:200)*geo.scale;geo.top=h/2f-284*geo.scale;release();}
        Pad(boolean side){super(Nes.this);action=side;keys=DeckPlan.keys(id,side,nc,machine);pen.setTextAlign(Paint.Align.CENTER);pen.setTypeface(Typeface.DEFAULT_BOLD);}
        final Path dpad=new Path();
        final Paint rubber=new Paint(Paint.ANTI_ALIAS_FLAG);
        final CornerPathEffect bevel=new CornerPathEffect(10);
        final Shader surface=new LinearGradient(-70,-150,70,140,0xff555968,0xff151822,Shader.TileMode.CLAMP);
        final Shader well=new RadialGradient(0,10,43,new int[]{0xff343744,0xff171a24,0xff525764},null,Shader.TileMode.CLAMP);
        {
            dpad.moveTo(-49,-145);dpad.lineTo(49,-145);dpad.lineTo(49,-49);dpad.lineTo(145,-49);
            dpad.lineTo(145,49);dpad.lineTo(49,49);dpad.lineTo(49,145);dpad.lineTo(-49,145);
            dpad.lineTo(-49,49);dpad.lineTo(-145,49);dpad.lineTo(-145,-49);dpad.lineTo(-49,-49);dpad.close();
        }
        void cross(Canvas c){
            c.save();c.translate(196,265);
            int bits=touches|physical|axesMask;
            rubber.setColor(0xff060913);c.drawCircle(0,0,159,rubber);
            rubber.setPathEffect(bevel);c.translate(0,7);c.drawPath(dpad,rubber);
            c.translate(((bits&128)!=0?3:0)-((bits&64)!=0?3:0),-9+((bits&32)!=0?3:0)-((bits&16)!=0?3:0));
            rubber.setShader(surface);c.drawPath(dpad,rubber);rubber.setShader(null);
            rubber.setStyle(Paint.Style.STROKE);rubber.setColor(0xff737986);rubber.setStrokeWidth(2);c.drawPath(dpad,rubber);
            rubber.setStyle(Paint.Style.FILL);rubber.setPathEffect(null);
            rubber.setShader(well);c.drawCircle(0,0,43,rubber);rubber.setShader(null);
            for(int i=0;i<4;i++){
                boolean held=(bits&(i==0?16:i==1?128:i==2?32:64))!=0;
                rubber.setColor(held?Identity.ink[0]:0xff121520);
                for(int n=0;n<3;n++){
                    float y=-121+n*15,w=22+n*3;
                    c.drawRoundRect(-w,y,w,y+6,3,3,rubber);
                }
                c.rotate(90);
            }
            c.restore();
        }
        void face(Canvas c,float x,float y,int rx,int ry,int color,String label,int mask){
            boolean held=((touches|buttons|physical|axesMask)&mask)!=0;
            int r=rx==ry?rx:22;
            pen.setColor(held?Identity.ink[id]:Identity.tint(id,34));
            c.drawRoundRect(x-rx-2,y-ry-2,x+rx+2,y+ry+2,r,r,pen);
            pen.setShader(new LinearGradient(x,y-ry,x,y+ry,held?Main.WHITE:color==Multi.BLUE?Identity.tint(id,64):color,held?Identity.ink[id]:0xff081426,Shader.TileMode.CLAMP));
            c.drawRoundRect(x-rx,y-ry,x+rx,y+ry,r,r,pen);pen.setShader(null);
            pen.setTextSize(label.length()>1?26:40);pen.setColor(held?Main.BG:Main.WHITE);
            c.drawText(label,x,y-(pen.ascent()+pen.descent())/2,pen);
        }
        protected void onDraw(Canvas c){
            c.translate(geo.left,geo.top);c.scale(geo.scale,geo.scale);
            float center=action?600:196;
            pen.setColor(Identity.tint(id,12));
            c.drawRoundRect(center-192,3,center+192,564,42,42,pen);
            pen.setColor(Identity.tint(id,44));
            c.drawRoundRect(center-42,553,center+42,558,3,3,pen);
            boolean shoulders=false,bottom=false;
            for(Multi.Key k:keys){if(k.y<100)shoulders=true;if(k.y>460)bottom=true;}
            if(!shoulders||!bottom){
                pen.setTextSize(22);pen.setLetterSpacing(.14f);pen.setColor(Identity.ink[id]);
                pen.setTextSize(Math.min(22f,22f*324/Math.max(1,pen.measureText(Identity.title[id]))));c.drawText(action?"ARENA":Identity.title[id],center,!shoulders?64:512,pen);pen.setLetterSpacing(0);
            }
            if(!action){
            pen.setColor(Identity.tint(id,17));
            c.drawCircle(196,265,160,pen);
            if(joystick()){
                if(owner<0){
                    int ax=(((physical|axesMask)>>16)&3),ay=(((physical|axesMask)>>18)&3);
                    dx=ax==1?-60:ax==2?60:0;dy=ay==1?-60:ay==2?60:0;
                }
                int ink=Identity.ink[id];
                pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(3);
                pen.setColor(Identity.tint(id,48));c.drawCircle(196,265,152,pen);
                for(int i=0;i<24;i++){
                    pen.setColor(i%3==0?ink:Identity.tint(id,37));
                    c.drawLine(196,118,196,i%3==0?133:124,pen);c.rotate(15,196,265);
                }
                pen.setStyle(Paint.Style.FILL);
                float x=196+dx,y=265+dy;
                pen.setColor(Main.BG);c.drawCircle(x,y+6,67,pen);pen.setColor(ink);c.drawCircle(x,y,65,pen);
                pen.setShader(new LinearGradient(x,y-65,x,y+65,Identity.tint(id,52),Main.BG,Shader.TileMode.CLAMP));
                c.drawCircle(x,y,61,pen);pen.setShader(null);pen.setColor(ink);c.drawCircle(x,y,10,pen);
            }else{
            cross(c);
            }
            }
            if(action&&id==7){
                int ink=Identity.ink[id];
                pen.setColor(Identity.tint(id,17));c.drawCircle(480,470,72,pen);
                pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(3);pen.setColor(Identity.tint(id,48));
                c.drawCircle(480,470,68,pen);pen.setStyle(Paint.Style.FILL);
                pen.setColor(Main.BG);c.drawCircle(480+dxR,476+dyR,34,pen);
                pen.setColor(ink);c.drawCircle(480+dxR,470+dyR,32,pen);
                pen.setShader(new LinearGradient(480+dxR,438+dyR,480+dxR,502+dyR,Identity.tint(id,52),Main.BG,Shader.TileMode.CLAMP));
                c.drawCircle(480+dxR,470+dyR,28,pen);pen.setShader(null);
                pen.setColor(ink);c.drawCircle(480+dxR,470+dyR,6,pen);
            }
            for(Multi.Key k:keys)face(c,k.x,k.y,k.rx,k.ry,k.color,k.label,k.mask);
        }
        public boolean onTouchEvent(MotionEvent e){
            int act=e.getActionMasked(),bits=0,j=e.getActionIndex();
            if(paused||geo.scale<=0||act==MotionEvent.ACTION_CANCEL||act==MotionEvent.ACTION_UP){release();return true;}
            if(act==MotionEvent.ACTION_DOWN||act==MotionEvent.ACTION_POINTER_DOWN){
                float x=geo.x(e.getX(j)),y=geo.y(e.getY(j));
                if(!action&&owner<0&&Math.hypot(x-196,y-265)<=160)owner=e.getPointerId(j);
                if(action&&id==7&&ownerR<0&&Math.hypot(x-480,y-470)<=86)ownerR=e.getPointerId(j);
            }
            if(act==MotionEvent.ACTION_POINTER_UP&&e.getPointerId(j)==owner){owner=-1;if(!action)thumb=0;dx=dy=0;}
            if(act==MotionEvent.ACTION_POINTER_UP&&e.getPointerId(j)==ownerR){ownerR=-1;thumbR=0;dxR=dyR=0;}
            for(int i=0;i<e.getPointerCount();i++){
                if(act==MotionEvent.ACTION_POINTER_UP&&i==j)continue;
                float x=geo.x(e.getX(i)),y=geo.y(e.getY(i));
                if(owner==e.getPointerId(i)){
                    float factor=86f/Math.max(86f,(float)Math.hypot(x-196,y-265));
                    dx=(x-196)*factor;dy=(y-265)*factor;
                    if(joystick()){
                        bits|=PadGeometry.direction(dx,dy,dead);
                        thumb=PadGeometry.analog(dx,dy,dead);
                    }else bits|=PadGeometry.cross(dx,dy);
                }
                else if(action&&id==7&&ownerR==e.getPointerId(i)){
                    float factor=56f/Math.max(56f,(float)Math.hypot(x-480,y-470));
                    dxR=(x-480)*factor;dyR=(y-470)*factor;
                    thumbR=PadGeometry.analog(dxR*86/56,dyR*86/56,dead);
                }
                else if(x>=(action?400:0)&&x<(action?800:400)&&y>=0&&y<568)bits|=PadGeometry.maskAll(keys,x,y)&~240;
            }
            int previous=action?buttons:touches;
            if(haptics&&(bits&~previous)!=0&&(!joystick()||previous==0))performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            if(action)buttons=bits;else touches=bits;
            invalidate();return true;
        }
    }
}
