package com.markys.arena;
import android.app.*;
import android.net.Uri;
import android.content.*;
import java.util.*;
final class Engines {
 static String[] packages(int id){
  if(id==7)return new String[]{"xyz.aethersx2.android"};
  if(id==6)return new String[]{"org.ppsspp.ppssppgold","org.ppsspp.ppsspp"};
  if(id==3||id==4)return new String[]{"org.dolphinemu.dolphinemu"};
  return new String[0];
 }
 static String name(int id){return id==7?"NetherSX2 / AetherSX2":id==6?"PPSSPP":"Dolphin";}
 static String active(Main m,int i){return Performance.vulkan(m.prefs,i)?name(i)+" · Vulkan":internal(i);}
 static String internal(int id){return id==7?"Play! · OpenGL ES · HLE":id==6?"PPSSPP · Software":"Dolphin · OpenGL ES";}
 static String selected(Main m,int i){return m.prefs.getString("engine."+i,"");}
 static String label(Main m,int i){
  String p=selected(m,i);return p.isEmpty()?active(m,i):name(i)+(p.endsWith("gold")?" Gold":"")+" ↗";
 }
 static void options(Main m,int i){
  ArrayList<String> labels=new ArrayList<>(),ids=new ArrayList<>();
  labels.add(Lang.t("Interno")+" · "+active(m,i));ids.add("");
  for(String p:packages(i)){
   Intent launcher=m.getPackageManager().getLaunchIntentForPackage(p);
   String title=name(i)+(p.endsWith("gold")?" Gold":"");
   labels.add(title+" ↗"+(launcher==null?" · "+Lang.t("Não instalado"):""));ids.add(p);
  }
  new AlertDialog.Builder(m).setTitle(Identity.title[i]+"   /   "+Lang.t("Motor")).setSingleChoiceItems(labels.toArray(new String[0]),ids.indexOf(selected(m,i)),(d,w)->{
    String p=ids.get(w);
    if(!p.isEmpty()&&m.getPackageManager().getLaunchIntentForPackage(p)==null){m.msg(Lang.t("Não instalado"));return;}
    m.prefs.edit().putString("engine."+i,p).apply();d.dismiss();m.systemMenu(i);
  }).setNegativeButton(Lang.t("Voltar"),null).show();
 }
 static void settings(Main m,int i){
  String p=selected(m,i);
  if(p.isEmpty()){options(m,i);return;}
  Intent launch=m.getPackageManager().getLaunchIntentForPackage(p);
  if(launch==null){m.msg(Lang.t(name(i)+" não está mais disponível. Escolha o motor Interno ou reinstale o aplicativo."));options(m,i);return;}
  try{m.startActivity(launch);}catch(RuntimeException ex){m.msg(Lang.t(name(i)+" não abriu. Confira se está instalado ou escolha o motor Interno."));options(m,i);}
 }
 static void play(Main m,int id,String key,String title){
  String pkg=selected(m,id);if(pkg.isEmpty()){m.internal(id,key,title);return;}
  if(!Arrays.asList(packages(id)).contains(pkg)){m.msg(Lang.t("Motor salvo não está mais disponível. Escolha outro motor."));options(m,id);return;}
  Uri uri=Uri.parse(key);
  Intent i=new Intent(Intent.ACTION_VIEW,uri).setPackage(pkg).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  i.setClipData(ClipData.newRawUri("game",uri));
  if(id==7)i.setClassName(pkg,pkg+".EmulationActivity").putExtra("bootPath",key);
  if(id==6)i.setClassName(pkg,"org.ppsspp.ppsspp.PpssppActivity");
  if(id==3||id==4)i.setClassName(pkg,pkg+".ui.main.MainActivity").putExtra("AutoStartFile",key);
  try{m.startActivity(i);m.prefs.edit().putString("recent."+id,key).apply();}
  catch(RuntimeException e){m.msg(Lang.t(name(id)+" não abriu. Confira se está instalado ou escolha o motor Interno para jogar aqui."));options(m,id);}
 }
}
