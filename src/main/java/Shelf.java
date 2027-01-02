package com.markys.arena;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.net.Uri;
import java.util.*;
class Shelf{
 static void render(Main m,int id,List<String> games){
  String key="display."+id;int mode=m.prefs.getInt(key,0);
  LinearLayout modes=m.box(true);m.add(modes);
  String[] names={"Grade","Lista","Carrossel"};
  for(int j=0;j<3;j++){
   final int n=j;TextView button=m.label(names[j],14,Main.WHITE);ArenaUI.style(button,j==mode);
   button.setAutoSizeTextTypeUniformWithConfiguration(11,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
   button.setOnClickListener(v->{m.prefs.edit().putInt(key,n).apply();m.browse(id);});
   button.setSelected(j==mode);button.setContentDescription(names[j]+(j==mode?", selecionado":""));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,m.dp(48),1);lp.setMargins(m.dp(4),0,m.dp(4),m.dp(12));modes.addView(button,lp);
  }
  LinearLayout row=null;HorizontalScrollView swipe=null;
  if(mode==2){swipe=new HorizontalScrollView(m);row=m.box(true);swipe.addView(row);m.add(swipe);}
  int pos=0;
  for(String uri:games){
   String name=m.prefs.getString(uri,"").split(":",2)[1];
   if(mode==1){m.libraryItem(uri,name,id,m.canPlay(id,name));continue;}
   if(mode==0&&pos%2==0){row=m.box(true);m.add(row);}
   LinearLayout tile=m.box(false);
   android.graphics.drawable.GradientDrawable shell=m.fill(Identity.tint(id,22),Main.PANEL);
   shell.setStroke(m.dp(1),Identity.tint(id,40));tile.setBackground(shell);tile.setPadding(m.dp(8),m.dp(8),m.dp(8),m.dp(8));
   ArenaUI.pressable(tile);tile.setContentDescription(Folders.stem(name));
   ImageView cover=new ImageView(m);cover.setScaleType(ImageView.ScaleType.FIT_CENTER);cover.setPadding(m.dp(4),m.dp(4),m.dp(4),m.dp(4));
   cover.setImageResource(m.getResources().getIdentifier("console_"+id,"drawable",m.getPackageName()));
   tile.addView(cover,-1,m.dp(mode==0?184:260));String path=Covers.local(m,id,name);
   if(path!=null)m.loadCover(cover,path);
   TextView caption=m.label(Folders.stem(name),15,Main.WHITE);caption.setMinLines(2);caption.setMaxLines(2);
   caption.setEllipsize(android.text.TextUtils.TruncateAt.END);caption.setGravity(17);caption.setPadding(m.dp(4),m.dp(8),m.dp(4),m.dp(4));
   tile.addView(caption);
   TextView star=m.star(uri);star.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
   tile.addView(star,-1,m.dp(48));
   tile.setOnClickListener(v->m.entry(uri));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(mode==0?0:m.dp(212),-2,mode==0?1:0);
   lp.setMargins(m.dp(4),0,m.dp(4),m.dp(12));row.addView(tile,lp);pos++;
  }
  if(mode==0&&pos%2==1)row.addView(new Space(m),new LinearLayout.LayoutParams(0,1,1));
 }
}
