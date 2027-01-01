package com.markys.arena;
import java.util.*;
class GameFilesTest{
 public static void main(String[] args){
  Map<String,Object> values=new HashMap<>();
  values.put("best",300);values.put("content://bad","13:broken");values.put("content://invalid",false);
  for(int i=0;i<12;i++){
   values.put("volume."+i,100);values.put("smooth."+i,true);values.put("pad."+i,false);
   values.put("content://doc/"+i,i+":Test:1.bin");
  }
  values.put("content://other","0:test:1.BIN");
  Set<String> games=GameFiles.select(values);
  assert games.size()==12;for(int i=0;i<12;i++)assert games.contains("content://doc/"+i);
  System.out.println("Game library after controller settings OK");
 }
}
