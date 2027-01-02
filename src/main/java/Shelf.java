package com.markys.arena;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import java.util.*;

// Apresentação dos jogos (rodada layout 2027-01-02): grade compacta com a capa
// sempre dentro do card, lista densa e carrossel com foco central + snap.
// Princípios dos repos integrados: escala 4/8/12 (UI UX Pro Max), entrada em
// cascata 30ms ease-out (Design Motion/Emil), sem genérico (Taste/Hallmark/
// Unslop) — identidade Electric Blue manda.
class Shelf{
 static int contentDp(Main m){
  int w=Math.round(m.getResources().getDisplayMetrics().widthPixels/
   m.getResources().getDisplayMetrics().density);
  return Math.min(w,540)-32;
 }
 static void enter(View v,int pos){
  v.setAlpha(0f);v.setTranslationY(v.getResources().getDisplayMetrics().density*10);
  v.animate().alpha(1f).translationY(0).setStartDelay(Math.min(pos,12)*30L)
   .setDuration(220).setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
 }
 static LinearLayout tile(Main m,int id,String uri,String name,int coverH,boolean big){
  LinearLayout tile=m.box(false);
  android.graphics.drawable.GradientDrawable shell=m.fill(Identity.tint(id,22),Main.PANEL);
  shell.setStroke(m.dp(1),Identity.tint(id,40));shell.setCornerRadius(m.dp(16));
  tile.setBackground(shell);tile.setPadding(m.dp(6),m.dp(6),m.dp(6),m.dp(4));
  ArenaUI.pressable(tile);tile.setContentDescription(Folders.stem(name));
  FrameLayout box=new FrameLayout(m);
  android.graphics.drawable.GradientDrawable inset=new android.graphics.drawable.GradientDrawable(
   android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
   new int[]{0xff0a1a30,0xff050d1a});
  inset.setCornerRadius(m.dp(12));inset.setStroke(m.dp(1),0xff1e3a5c);
  box.setBackground(inset);box.setClipToOutline(true);
  box.setOutlineProvider(new ViewOutlineProvider(){
   public void getOutline(View v,Outline o){o.setRoundRect(0,0,v.getWidth(),v.getHeight(),m.dp(12));}});
  ImageView cover=new ImageView(m);cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
  cover.setPadding(m.dp(6),m.dp(6),m.dp(6),m.dp(6));
  cover.setImageResource(m.getResources().getIdentifier("console_"+id,"drawable",m.getPackageName()));
  box.addView(cover,new FrameLayout.LayoutParams(-1,-1));
  TextView star=m.star(uri);star.setTextSize(big?26:22);
  star.setMinWidth(m.dp(44));star.setMinHeight(m.dp(44));
  android.graphics.drawable.GradientDrawable chip=new android.graphics.drawable.GradientDrawable();
  chip.setShape(android.graphics.drawable.GradientDrawable.OVAL);chip.setColor(0xb3050d1a);
  chip.setStroke(m.dp(1),0x66337aae);star.setBackground(chip);
  FrameLayout.LayoutParams sp=new FrameLayout.LayoutParams(m.dp(44),m.dp(44),Gravity.TOP|Gravity.END);
  sp.setMargins(0,m.dp(4),m.dp(4),0);box.addView(star,sp);
  tile.addView(box,new LinearLayout.LayoutParams(-1,coverH));
  String path=Covers.local(m,id,name);
  if(path!=null)m.loadCover(cover,path);
  TextView caption=m.label(Folders.stem(name),big?16:13,Main.WHITE);
  caption.setMinLines(2);caption.setMaxLines(2);
  caption.setEllipsize(android.text.TextUtils.TruncateAt.END);
  caption.setGravity(Gravity.CENTER);caption.setPadding(m.dp(2),m.dp(6),m.dp(2),m.dp(2));
  tile.addView(caption);
  tile.setOnClickListener(v->m.entry(uri));
  return tile;
 }
 static void render(Main m,int id,List<String> games){
  String key="display."+id;int mode=m.prefs.getInt(key,0);
  LinearLayout modes=m.box(true);m.add(modes);
  String[] names={"Grade","Lista","Carrossel"};
  for(int j=0;j<3;j++) {
   final int n=j;TextView button=m.label(names[j],14,Main.WHITE);ArenaUI.style(button,j==mode);
   button.setAutoSizeTextTypeUniformWithConfiguration(11,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
   button.setOnClickListener(v->{m.prefs.edit().putInt(key,n).apply();m.browse(id);});
   button.setSelected(j==mode);button.setContentDescription(names[j]+(j==mode?", selecionado":""));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,m.dp(48),1);lp.setMargins(m.dp(4),0,m.dp(4),m.dp(12));modes.addView(button,lp);
  }
  if(mode==1){
   int pos=0;
   for(String uri:games){
    String name=m.prefs.getString(uri,"").split(":",2)[1];
    m.libraryItem(uri,name,id,m.canPlay(id,name));
    enter(m.list.getChildAt(m.list.getChildCount()-1),pos++);
   }
   return;
  }
  int content=contentDp(m);
  if(mode==0){
   int cols=Math.max(2,Math.min(4,content/112));
   int tileW=(content-(cols-1)*8)/cols;
   int coverH=m.dp(Math.round((tileW-12)*1.28f));
   LinearLayout row=null;int pos=0;
   for(String uri:games){
    String name=m.prefs.getString(uri,"").split(":",2)[1];
    if(pos%cols==0){row=m.box(true);m.add(row);}
    LinearLayout tile=tile(m,id,uri,name,coverH,false);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
    lp.setMargins(pos%cols==0?0:m.dp(4),0,pos%cols==cols-1?0:m.dp(4),m.dp(8));
    row.addView(tile,lp);enter(tile,pos);pos++;
   }
   if(pos%cols!=0)for(int k=pos%cols;k<cols;k++)
    row.addView(new Space(m),new LinearLayout.LayoutParams(0,1,1));
   return;
  }
  int itemDp=Math.round(content*.62f);
  int coverH=m.dp(Math.round((itemDp-12)*1.28f));
  HorizontalScrollView swipe=new HorizontalScrollView(m);
  swipe.setHorizontalScrollBarEnabled(false);swipe.setClipToPadding(false);
  int side=m.dp((content-itemDp)/2);
  LinearLayout row=m.box(true);row.setPadding(side,0,side,0);
  swipe.addView(row);m.add(swipe);
  TextView counter=m.label(games.isEmpty()?"":"1 / "+games.size(),13,Main.SOFT);
  counter.setGravity(Gravity.CENTER);m.add(counter);
  List<View> items=new ArrayList<>();
  int pos=0;
  for(String uri:games){
   String name=m.prefs.getString(uri,"").split(":",2)[1];
   LinearLayout tile=tile(m,id,uri,name,coverH,true);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(m.dp(itemDp),-2);
   lp.setMargins(m.dp(6),m.dp(4),m.dp(6),m.dp(8));row.addView(tile,lp);
   items.add(tile);enter(tile,pos);pos++;
  }
  int step=m.dp(itemDp+12);
  Runnable focus=()->{
   int center=swipe.getScrollX()+swipe.getWidth()/2;
   for(int i=0;i<items.size();i++){
    View v=items.get(i);int c=side+i*step+m.dp(itemDp)/2;
    float d=Math.min(1f,Math.abs(center-c)/(float)step);
    float s=1f-.10f*d;v.setScaleX(s);v.setScaleY(s);v.setAlpha(1f-.35f*d);
   }
   int idx=step==0?0:Math.max(0,Math.min(items.size()-1,Math.round(swipe.getScrollX()/(float)step)));
   if(!items.isEmpty())counter.setText((idx+1)+" / "+items.size());
  };
  swipe.getViewTreeObserver().addOnScrollChangedListener(focus::run);
  swipe.post(focus);
  swipe.setOnTouchListener((v,e)->{
   if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL){
    int idx=step==0?0:Math.max(0,Math.min(items.size()-1,Math.round(swipe.getScrollX()/(float)step)));
    swipe.postDelayed(()->swipe.smoothScrollTo(idx*step,0),60);
   }
   return false;
  });
  for(int i=0;i<items.size();i++){
   final int idx=i;
   items.get(i).setOnFocusChangeListener((v,has)->{
    if(has)swipe.smoothScrollTo(idx*step,0);
   });
  }
 }
}
