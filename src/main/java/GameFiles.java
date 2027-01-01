package com.markys.arena;
import java.util.*;
final class GameFiles {
 static String identity(String value){return java.text.Normalizer.normalize(value.trim().toLowerCase(Locale.ROOT),java.text.Normalizer.Form.NFC);}
 static Set<String> select(Map<String,?> prefs){
  Set<String> games=new TreeSet<>();
  for(Map.Entry<String,?> entry:prefs.entrySet()){
   Object value=entry.getValue();
   if(entry.getKey().startsWith("content://")&&value instanceof String&&
      ((String)value).matches("(?s)(?:[0-9]|1[01]):.+"))games.add(entry.getKey());
  }
  Set<String> seen=new HashSet<>();
  games.removeIf(k->!seen.add(identity((String)prefs.get(k))));
  return games;
 }
}
