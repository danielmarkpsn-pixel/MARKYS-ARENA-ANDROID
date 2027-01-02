package com.markys.arena;
import java.util.*;
import java.util.regex.*;
import java.net.*;
import java.io.*;

final class ArtIndex {
 static final String[] systems={"Nintendo - Super Nintendo Entertainment System","Nintendo - Nintendo Entertainment System","Nintendo - Nintendo 64","Nintendo - GameCube","Nintendo - Wii","Sony - PlayStation","Sony - PlayStation Portable","Sony - PlayStation 2","Sega - Mega Drive - Genesis","Sega - Master System - Mark III","Atari - 2600","SNK - Neo Geo","Sega - Dreamcast","Nintendo - Nintendo 3DS","Nintendo - Nintendo DS","MAME","Nintendo - Game Boy Advance","Nintendo - Game Boy","Nintendo - Game Boy Color"};
 static String base(int id){return "https://thumbnails.libretro.com/"+systems[id].replace(" ","%20")+"/Named_Boxarts/";}
 // Prateleira Atari única: um catálogo de capas por máquina.
 static final String[] atariSystems={"Atari - 2600","Atari - 5200","Atari - 7800","Atari - 8-bit","Atari - Lynx","Atari - Jaguar","Atari - ST"};
 static String atariBase(int machine){return "https://thumbnails.libretro.com/"+atariSystems[machine].replace(" ","%20")+"/Named_Boxarts/";}
 static String atariBox(int machine){return machine==0?"box/10.gz":"box/10-"+machine+".gz";}
 static String norm(String s){
  return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFD).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
 }
 static String simple(String s){return norm(s.replaceAll("\\s*[(](USA|World|Europe|Japan|Brazil|Australia|En|Rev |Disc |[A-Z][a-z],).*","").replaceAll("\\[[^]]*\\]",""));}
 final Map<String,String> full=new HashMap<>(),shortNames=new HashMap<>();
 final Map<String,String> regional=new HashMap<>();
 static String clean(String s){
  return s.replaceAll("(?i)\\[(?:[^]]*)\\]|\\((?:rev |disc |disk |v[0-9]|en,|pt-br|beta|proto)[^)]*\\)","")
   .replaceAll("(?i)^([A-Z]{4}[-_ ]?\\d{3}[.]?\\d{2}|[0-9]{4}) +[-_] +","")
   .replaceAll("(?i)\\(U\\)","(USA)").replaceAll("(?i)\\(E\\)","(Europe)").replaceAll("(?i)\\(J\\)","(Japan)").trim();
 }
 static void put(Map<String,String> m,String key,String link){
  if(key.isEmpty())return;String old=m.putIfAbsent(key,link);if(old!=null&&!link.equals(old))m.put(key,"");
 }
 ArtIndex(String html)throws IOException{
  Matcher match=Pattern.compile("href=\"([^\":/?#]+[.]png)\"").matcher(html);
  while(match.find()){
   String link=match.group(1);
   try{
    String title=URLDecoder.decode(link.substring(0,link.length()-4).replace("+","%2B"),"UTF-8");
    put(full,norm(title),link);
    String regionKey=clean(title);regional.putIfAbsent(norm(regionKey),link);put(shortNames,simple(title),link);
   }catch(IllegalArgumentException ignored){}
  }
  if(full.isEmpty())throw new IOException("Catálogo vazio");
 }
 final Map<String,String> codes=new HashMap<>();
 void loadCodes(InputStream stream)throws IOException{
  try(BufferedReader in=new BufferedReader(new InputStreamReader(new java.util.zip.GZIPInputStream(stream),"UTF-8"))){
   for(String line;(line=in.readLine())!=null;){
    String[] fields=line.split("\\t",3);
    if(fields.length==3)codes.put(fields[0],fields[1]+fields[2]);
   }
  }
 }
 String resolve(int id,String file,int region){
  String match=find(file,region);if(match!=null||codes.isEmpty())return match;
  Matcher m=Pattern.compile(id==7?"(?<![A-Z0-9])[A-Z]{4}[-_ ]?[0-9]{3}[.]?[0-9]{2}(?![A-Z0-9])":"(?<![A-Z0-9])[A-Z0-9]{6}(?![A-Z0-9])").matcher(file.toUpperCase(Locale.ROOT));
  while(m.find()){
   String data=codes.get(m.group().replaceAll("[^A-Z0-9]",""));
   if(data!=null)return find(data.substring(1),data.charAt(0)-'0');
  }
  return null;
 }
 static final String[] region={"USA","Europe","Japan","Brazil","World"};
 String find(String name,int preference){
  String value=full.get(norm(name));
  if(value==null){
   name=clean(name);
   value=full.get(norm(name));
   if(value==null)value=regional.get(norm(name));
  }
  if(value==null&&norm(name).equals(simple(name))){
   value=full.get(norm(name+region[preference]));
   if(value==null)value=regional.get(norm(name+region[preference]));
   if(value==null)value=shortNames.get(simple(name));
  }
  return value==null||value.isEmpty()?null:value;
 }
}
