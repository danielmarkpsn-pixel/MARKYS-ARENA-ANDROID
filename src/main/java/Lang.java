package com.markys.arena;
import java.io.*;
import java.util.*;
import android.content.*;
import android.app.*;
final class Lang {
 static final String[] codes={"pt","en","es"};
 static int choice;
 static final Map<String,String[]> lines=new HashMap<>();
 static void init(Context c){
  choice=c.getSharedPreferences("arena",0).getInt("language",0);
  if(!lines.isEmpty())return;
  try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getAssets().open("languages.txt"),"UTF-8"))){
   String row;while((row=in.readLine())!=null){String[] fields=row.split("[|]");if(fields.length==3)lines.put(fields[0].toLowerCase(Locale.ROOT),fields);}
  }catch(IOException ignored){}
 }
 static String code(){return codes[choice];}
 static String t(String s){
  if(choice==0||s==null)return s;
  String[] f=lines.get(s.toLowerCase(Locale.ROOT));
  if(f!=null)return s.equals(s.toUpperCase(Locale.ROOT))?f[choice].toUpperCase(Locale.ROOT):f[choice];
  return s.replace("‹   Módulos",choice==1?"‹   Modules":"‹   Módulos").replace(" na coleção",choice==1?" in collection":" en la colección").replace(" jogos vinculados",choice==1?" linked games":" juegos vinculados").replace(" jogadas",choice==1?" moves":" movimientos").replace("JOGOS    /",choice==1?"GAMES    /":"JUEGOS    /").replace("8 clássicos   •   12 consoles",choice==1?"8 classics   •   12 consoles":"8 clásicos   •   12 consolas");
 }
 static void choose(Main m){
  new AlertDialog.Builder(m).setTitle(new String[]{"Idioma","Language","Idioma"}[choice]).setSingleChoiceItems(new String[]{"Português","English","Español"},choice,(d,i)->{
   choice=i;m.prefs.edit().putInt("language",i).apply();d.dismiss();m.show(m.page);
  }).show();
 }
}
