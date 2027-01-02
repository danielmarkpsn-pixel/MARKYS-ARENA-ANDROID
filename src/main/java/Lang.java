package com.markys.arena;
import java.io.*;
import java.util.*;
import android.content.*;
import android.app.*;
final class Lang {
 static final String[] codes={"pt","en","es"};
 static int choice;
 static final Map<String,String[]> lines=new HashMap<>();
 // Fragmentos de frases montadas por concatenação (número, nome do console etc.),
 // que nunca casam com uma chave inteira do languages.txt. Ordem: mais longo primeiro.
 // {pt, en, es}
 static final String[][] fragments={
  {"Códigos aplicados: ","Cheats applied: ","Códigos aplicados: "},
  {"Espaço de save ","Save slot ","Espacio de guardado "},
  {"Motor da Arena   /   ","Arena engine   /   ","Motor de Arena   /   "},
  {"Perfis de compatibilidade","Compatibility profiles","Perfiles de compatibilidad"},
  {"Pastas prontas • save, snaps e capas. Capas encontradas: ","Folders ready • saves, screenshots and covers. Covers found: ","Carpetas listas • partidas, capturas y portadas. Portadas encontradas: "},
  {"  •  Combine 4 para dobrar pontos por 3 jogadas.","  •  Match 4 to double points for 3 moves.","  •  Combina 4 para duplicar puntos por 3 movimientos."},
  {"Esta pasta já pertence a ","This folder already belongs to ","Esta carpeta ya pertenece a "},
  {". Selecione uma pasta exclusiva.",". Choose a dedicated folder.",". Elige una carpeta exclusiva."},
  {" jogos   •   Abrir console   ›"," games   •   Open console   ›"," juegos   •   Abrir consola   ›"},
  {"   •   Captura obrigatória","   •   Must capture","   •   Captura obligatoria"},
  {"   •   save, snaps e capas","   •   saves, screenshots and covers","   •   partidas, capturas y portadas"},
  {" sem correspondência  •  "," unmatched  •  "," sin coincidencia  •  "},
  {"8 clássicos   •   19 plataformas","8 classics   •   19 platforms","8 clásicos   •   19 plataformas"},
  {"Use cartucho GBA. Save do jogo e relógio guardados no aparelho.","Use a GBA cartridge. Game save and clock kept on the device.","Usa un cartucho GBA. Partida y reloj guardados en el dispositivo."},
  {"Use cartucho GB. Save do jogo guardado no aparelho.","Use a GB cartridge. Game save kept on the device.","Usa un cartucho GB. Partida guardada en el dispositivo."},
  {"Use cartucho GBC ou GB compatível com cor. Save do jogo e relógio guardados no aparelho.","Use a GBC or color-compatible GB cartridge. Game save and clock kept on the device.","Usa un cartucho GBC o GB compatible con color. Partida y reloj guardados en el dispositivo."},
  {" • Jogos encontrados: "," • Games found: "," • Juegos encontrados: "},
  {"BIOS vinculada ao ","BIOS linked to ","BIOS vinculada a "},
  {"Extensão esperada: ","Expected extension: ","Extensión esperada: "},
  {" falhas de áudio"," audio glitches"," fallos de audio"},
  {" jogos vinculados"," linked games"," juegos vinculados"},
  {"Conectado   •   ","Connected   •   ","Conectado   •   "},
  {"Imagem original","Original image","Imagen original"},
  {"CONTROLES   /","CONTROLS   /","CONTROLES   /"},
  {"‹   Módulos","‹   Modules","‹   Módulos"},
  {" na coleção"," in collection"," en la colección"},
  {"   •   Sua vez","   •   Your turn","   •   Tu turno"},
  {" novas  •  "," new  •  "," nuevas  •  "},
  {"JOGOS    /","GAMES    /","JUEGOS    /"},
  {"‹   Voltar","‹   Back","‹   Volver"},
  {"Recorde   ","Best   ","Récord   "},
  {"Monte   ","Deck   ","Monte   "},
  {"Jogador ","Player ","Jugador "},
  {" jogadas"," moves"," movimientos"},
  {"  •  Xeque","  •  Check","  •  Jaque"},
  {" pontos"," points"," puntos"},
  {" venceu"," won"," ganó"},
  {" falhas"," errors"," fallos"},
  {"sem som","no sound","sin sonido"},
  {"Estéreo","Stereo","Estéreo"},
  {"SETOR  ","SECTOR  ","SECTOR  "},
  {"PULSO ","PULSE ","PULSO "},
  {"FASE ","LEVEL ","FASE "},
  {"Fase ","Level ","Fase "},
  {"Vermelhas","Red","Rojas"},
  {"Brancas","White","Blancas"},
  {"Pretas","Black","Negras"},
  {" jog."," moves"," mov."},
  {"ONDA ","WAVE ","OLEADA "},
  {"% DA META","% OF GOAL","% DE LA META"},
  {"COMBO ×","COMBO ×","COMBO ×"},
  {"  •  Meta ","  •  Goal ","  •  Meta "},
  {" pts e gelo zerado. Combine perto do gelo; 4 doces ativam ×2."," pts and zero ice. Match near the ice; 4 candies activate ×2."," pts y hielo en cero. Combina cerca del hielo; 4 dulces activan ×2."},
  {"  •  Destrua ","  •  Destroy ","  •  Destruye "},
  {" drones e o guardião"," drones and the guardian"," drones y al guardián"},
  {" drones"," drones"," drones"},
  {". Ondas a cada 10; pulso com 6 cargas.",". Waves every 10; pulse at 6 charges.",". Oleadas cada 10; pulso con 6 cargas."},
  {"Setor ","Sector ","Sector "},
  {"   •   Capturas ","   •   Captures ","   •   Capturas "},
  {"   •   Peças ","   •   Pieces ","   •   Piezas "},
  {"Placar  ","Score  ","Marcador  "},
  {"   •   Meta 4","   •   Goal 4","   •   Meta 4"},
  {"Cristais ","Crystals ","Cristales "},
  {"   •   Combo ×","   •   Combo ×","   •   Combo ×"},
  {"   •   Recorde ","   •   Best ","   •   Récord "}
 };
 static int valid(int i){return i>=0&&i<codes.length?i:0;}
 static void init(Context c){
  choice=valid(c.getSharedPreferences("arena",0).getInt("language",0));
  if(!lines.isEmpty())return;
  try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getAssets().open("languages.txt"),"UTF-8"))){
   String row;while((row=in.readLine())!=null){
    if(row.trim().isEmpty())continue;
    // split com limite 3: um "|" extra dentro da tradução fica no campo ES,
    // em vez de descartar a linha inteira em silêncio.
    String[] fields=row.split("[|]",3);
    if(fields.length==3&&!fields[0].isEmpty())
     lines.put(fields[0].replace("\uFEFF","").toLowerCase(Locale.ROOT),fields);
   }
  }catch(IOException ignored){}
 }
 static String code(){return codes[valid(choice)];}
 static String t(String s){
  int lang=valid(choice);
  if(lang==0||s==null)return s;
  String[] f=lines.get(s.toLowerCase(Locale.ROOT));
  if(f!=null){
   String out=f[lang];
   boolean shout=s.equals(s.toUpperCase(Locale.ROOT))&&!s.equals(s.toLowerCase(Locale.ROOT));
   return shout?out.toUpperCase(Locale.ROOT):out;
  }
  String out=s;
  for(String[] fragment:fragments)out=out.replace(fragment[0],fragment[lang]);
  if(lang==1)out=out.replaceAll("(\\d) de (\\d)","$1 of $2");
  return out;
 }
 static void choose(Main m){
  int current=valid(choice);
  new AlertDialog.Builder(m).setTitle(new String[]{"Idioma","Language","Idioma"}[current]).setSingleChoiceItems(new String[]{"Português","English","Español"},current,(d,i)->{
   choice=valid(i);m.prefs.edit().putInt("language",choice).apply();d.dismiss();m.show(m.page);
  }).show();
 }
}
