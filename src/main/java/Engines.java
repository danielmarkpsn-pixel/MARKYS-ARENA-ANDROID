package com.markys.arena;
import android.app.*;
import android.net.Uri;
import android.content.*;
import java.util.*;
final class Engines {
 static String[] packages(int id){
  if(id==0)return new String[]{"com.neutronemulation.super_retro_16"};
  if(id==2)return new String[]{"com.androidemu.n64"};
  if(id==8)return new String[]{"ca.halsafar.genesisdroid"};
  if(id==12)return new String[]{"com.reicast.emulator"};
  if(id==13)return new String[]{"org.citra.citra_android"};
  if(id==14)return new String[]{"com.dsemu.drastic"};
  if(id==15)return new String[]{"com.seleuco.mame4droid"};
  if(id==7)return new String[]{"xyz.aethersx2.android"};
  if(id==6)return new String[]{"org.ppsspp.ppssppgold","org.ppsspp.ppsspp"};
  if(id==3||id==4)return new String[]{"org.dolphinemu.dolphinemu","org.dolphinemu.mmjr"};
  return new String[0];
 }
 static String name(int id){return id==7?"NetherSX2 / AetherSX2":id==6?"PPSSPP":"Dolphin";}
 static boolean manual(int id){return id==2||id==8||id==12;}
 static String title(int id,String p){
  if(p.equals("org.dolphinemu.mmjr"))return "Dolphin MMJR2";
  switch(id){
   case 0:return "SuperRetro16";case 2:return "N64oid";case 8:return "GENPlusDroid";
   case 12:return "Reicast";case 13:return "Citra";case 14:return "DraStic";case 15:return "MAME4droid 0.139u1";
   default:return name(id)+(p.endsWith("gold")?" Gold":"");
  }
 }
 static String description(Main m,int id){
  String p=selected(m,id);
  if(m.getPackageManager().getLaunchIntentForPackage(p)==null)return title(id,p)+" não instalado. É preciso instalar o aplicativo separadamente.";
  if(manual(id))return "Abra "+title(id,p)+" e selecione o jogo nele. Esta versão não anuncia abertura por URI de conteúdo.";
  if(id==7)return "Configure sua BIOS de PS2 e o vídeo no NetherSX2 antes de jogar. Os ajustes do Play! ficam separados.";
  return "A Arena envia o jogo para "+title(id,p)+". Vídeo, controles e saves são configurados no aplicativo externo.";
 }
 static String active(Main m,int i){if(i==0||i==2||i==8)return Identity.title[i];return Performance.vulkan(m.prefs,i)?name(i)+" · Vulkan":internal(i);}
 static String internal(int id){
  if(id==12)return "Flycast · OpenGL ES";
  if(id==13)return "Citra · OpenGL ES 3.2";
  if(id==14)return "melonDS · Software";
  if(id==15)return "MAME 2010 · 0.139";
  return id==7?"Play! · OpenGL ES · HLE":id==6?"PPSSPP · Software":"Dolphin · OpenGL ES";}
 static String selected(Main m,int i){return m.prefs.getString("engine."+i,"");}
 static String label(Main m,int i){
  String p=selected(m,i);return p.isEmpty()?active(m,i):title(i,p)+" ↗";
 }
 static void options(Main m,int i){
  ArrayList<String> labels=new ArrayList<>(),ids=new ArrayList<>();
  {labels.add(Lang.t("Interno")+" · "+active(m,i));ids.add("");}
  for(String p:packages(i)){
   Intent launcher=m.getPackageManager().getLaunchIntentForPackage(p);
   String title=title(i,p);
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
  if(m.getPackageManager().getLaunchIntentForPackage(pkg)==null){m.msg(description(m,id));options(m,id);return;}
  if(manual(id)){settings(m,id);return;}
  Uri uri=Uri.parse(key);
  Intent i=new Intent(Intent.ACTION_VIEW,uri).setPackage(pkg).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  i.setClipData(ClipData.newRawUri("game",uri));
  if(id==7)i.setClassName(pkg,pkg+".EmulationActivity").putExtra("bootPath",key);
  if(id==6)i.setClassName(pkg,"org.ppsspp.ppsspp.PpssppActivity");
  if(id==0)i.setClassName(pkg,"com.bubblezapgames.supergnes.IntentFilterActivity");
  if(id==14)i.setClassName(pkg,pkg+".DraSticActivity");
  if(id==15)i.setClassName(pkg,pkg+".MAME4droid");
  if(id==13)i.setClassName(pkg,pkg+".ui.main.MainActivity").putExtra("AutoStartFile",key);
  if(id==3||id==4)i.setClassName(pkg,"org.dolphinemu.dolphinemu.ui.main.MainActivity").putExtra("AutoStartFile",key);
  try{m.startActivity(i);m.prefs.edit().putString("recent."+id,key).apply();}
  catch(RuntimeException e){m.msg(Lang.t(title(id,pkg)+" não abriu. Confira o formato e a instalação."));options(m,id);}
 }
}
