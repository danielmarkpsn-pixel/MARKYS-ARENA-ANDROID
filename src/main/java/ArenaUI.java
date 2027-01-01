package com.markys.arena;
import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.content.Context;
import static com.markys.arena.Main.*;

final class ArenaUI {
 static Typeface face;
 static Typeface font(Context c){
  if(face==null)face=Typeface.create(new Typeface.Builder(c.getAssets(),"arena.ttf").setFontVariationSettings("'wght' 700").build(),Typeface.NORMAL);
  return face;
 }
 static int px(Context c,int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
 // Escala única MARKYS: espaçamento 4/8/12/16/24/32dp, raio 12 (tile) / 14 (botão) / 16 (card) / 24 (painel).
 static GradientDrawable skin(Context c,int from,int to,int edge,int radius){
  GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{from,to});
  d.setCornerRadius(px(c,radius));d.setStroke(px(c,1),edge);return d;
 }
 static GradientDrawable skin(Context c,int from,int to,int edge,int radius,int stroke){
  GradientDrawable d=skin(c,from,to,edge,radius);d.setStroke(px(c,stroke),edge);return d;
 }
 // Ripple + foco visível (borda gelo 2dp) + pressionado, para qualquer superfície clicável.
 static void pressable(View v){
  Context c=v.getContext();v.setClickable(true);v.setFocusable(true);
  GradientDrawable focus=new GradientDrawable();focus.setCornerRadius(px(c,16));
  focus.setStroke(px(c,2),0xff66d9ff);focus.setColor(0x1a009dff);
  StateListDrawable states=new StateListDrawable();
  states.addState(new int[]{android.R.attr.state_focused},focus);
  states.addState(new int[]{},new ColorDrawable(Color.TRANSPARENT));
  v.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33009dff),states,null));
 }
 static void style(TextView t,boolean primary){
  Context c=t.getContext();t.setGravity(Gravity.CENTER);t.setTypeface(font(c));t.setTextSize(16);
  t.setMinHeight(px(c,48));t.setFocusable(true);t.setClickable(true);
  t.setPadding(px(c,16),px(c,8),px(c,16),px(c,8));
  int[][] spec={{-android.R.attr.state_enabled},{android.R.attr.state_pressed},{android.R.attr.state_focused},{}};
  t.setTextColor(new android.content.res.ColorStateList(spec,
    new int[]{0xff7e93ab,WHITE,WHITE,WHITE}));
  StateListDrawable states=new StateListDrawable();
  states.addState(new int[]{-android.R.attr.state_enabled},skin(c,0xff16202e,0xff101824,0xff2a3a4e,14));
  states.addState(new int[]{android.R.attr.state_pressed},
    primary?skin(c,0xff0a84f5,0xff1758c4,0xff66d9ff,14):skin(c,0xff1a3d63,0xff102a49,0xff449aff,14));
  states.addState(new int[]{android.R.attr.state_focused},
    primary?skin(c,0xff0870da,0xff134ba8,0xff66d9ff,14,2):skin(c,0xff122d48,0xff0b1c33,0xff66d9ff,14,2));
  states.addState(new int[]{},
    primary?skin(c,0xff0870da,0xff134ba8,0xff449aff,14):skin(c,0xff122d48,0xff0b1c33,0xff2c5178,14));
  t.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),states,null));
 }
 static TextView line(Activity a,LinearLayout box,String text,int size,int color){
  TextView t=new TextView(a);t.setText(Lang.t(text));t.setTextColor(color);t.setTextSize(size);t.setGravity(17);
  t.setPadding(0,px(a,4),0,px(a,4));t.setTypeface(font(a));t.setLineSpacing(0,1.15f);box.addView(t,-1,-2);return t;
 }
 static void panel(Activity a,String game,String title,String desc,String yes,Runnable accept,String no,Runnable reject){
  if(a.isFinishing()||a.isDestroyed())return;
  Dialog dialog=new Dialog(a);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout box=new LinearLayout(a);box.setOrientation(1);int pad=px(a,24);box.setPadding(pad,pad,pad,pad);
  box.setBackground(skin(a,0xff133557,0xff061224,0xff356496,24));
  line(a,box,"MARKYS   /   ARENA",12,0xff66d9ff).setLetterSpacing(.17f);
  line(a,box,game,14,0xff93cfff);
  line(a,box,title,28,WHITE);
  line(a,box,desc,15,0xffc2d9ef).setPadding(0,px(a,4),0,px(a,16));
  TextView positive=line(a,box,yes,16,WHITE);style(positive,true);
  TextView negative=line(a,box,no,16,WHITE);style(negative,false);
  ((LinearLayout.LayoutParams)negative.getLayoutParams()).topMargin=px(a,8);
  positive.setOnClickListener(v->{dialog.dismiss();accept.run();});
  negative.setOnClickListener(v->{dialog.dismiss();reject.run();});
  ScrollView sc=new ScrollView(a);sc.addView(box);dialog.setContentView(sc);
  dialog.setCanceledOnTouchOutside(false);dialog.setOnCancelListener(d->{if(yes.equals("Continuar jogando"))accept.run();else if(!yes.equals("Contra a CPU"))reject.run();});
  Window w=dialog.getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setDimAmount(.76f);
  dialog.show();w.setLayout(Math.min(px(a,400),a.getResources().getDisplayMetrics().widthPixels-px(a,32)),-2);
  box.setAlpha(0);box.setTranslationY(px(a,8));box.animate().alpha(1).translationY(0).setDuration(165).start();
 }
 static void result(Activity a,String name,String outcome,String detail,String again,Runnable replay,Runnable leave){
  panel(a,name,outcome,detail,again,replay,"Voltar aos clássicos",leave);
 }
}
