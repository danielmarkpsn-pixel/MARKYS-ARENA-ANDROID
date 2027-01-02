package com.markys.arena;
import java.util.*;
final class GameFiles {
 static String identity(String value){
  String text=value.trim().toLowerCase(Locale.ROOT);
  // ASCII já está em NFC: evita o Normalizer (caro) no caso comum.
  for(int i=0;i<text.length();i++)if(text.charAt(i)>=128)
   return java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFC);
  return text;
 }
 // Equivale a "(?s)(?:[0-9]|1[0-8]):.+" sem compilar regex a cada entrada:
 // files() é chamado na thread principal várias vezes por tela.
 static boolean linked(String value){
  int colon=value.indexOf(':');
  if(colon<1||colon>2||colon==value.length()-1)return false;
  for(int i=0;i<colon;i++)if(value.charAt(i)<'0'||value.charAt(i)>'9')return false;
  return colon==1||value.charAt(0)=='1'&&value.charAt(1)<='8';
 }
 static Set<String> select(Map<String,?> prefs){
  Set<String> games=new TreeSet<>();
  for(Map.Entry<String,?> entry:prefs.entrySet()){
   Object value=entry.getValue();
   if(entry.getKey().startsWith("content://")&&value instanceof String&&
      linked((String)value))games.add(entry.getKey());
  }
  Set<String> seen=new HashSet<>();
  games.removeIf(k->!seen.add(identity((String)prefs.get(k))));
  return games;
 }
}
