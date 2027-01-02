package com.markys.arena;
import java.util.*;
class GameFilesTest{
 public static void main(String[] args){
  Map<String,Object> values=new HashMap<>();
  values.put("best",300);values.put("content://bad","19:broken");values.put("content://invalid",false);
  for(int i=0;i<19;i++){
   values.put("volume."+i,100);values.put("smooth."+i,true);values.put("pad."+i,false);
   values.put("content://doc/"+i,i+":Test:1.bin");
  }
  values.put("content://other","0:test:1.BIN");
  Set<String> games=GameFiles.select(values);
  assert games.size()==19;for(int i=0;i<19;i++)assert games.contains("content://doc/"+i);
  // Parser manual equivale ao regex antigo, inclusive bordas.
  assert GameFiles.linked("0:a")&&GameFiles.linked("11:a\nb")&&GameFiles.linked("9:a:b");
  assert GameFiles.linked("15:a")&&GameFiles.linked("18:a")&&!GameFiles.linked("19:a")&&!GameFiles.linked("00:a")&&!GameFiles.linked("01:a");
  assert !GameFiles.linked("1:")&&!GameFiles.linked(":a")&&!GameFiles.linked("a:b");
  assert GameFiles.identity("  SÓLO.BIN ").equals(GameFiles.identity("sólo.bin"));
  assert GameFiles.identity("plain.bin").equals("plain.bin");
  System.out.println("Game library after controller settings OK");
 }
}
