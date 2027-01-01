package com.markys.arena;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.graphics.Bitmap;
import java.util.*;
import java.io.*;

final class Folders {
 static final String ROOT="dir.output", BIOS="dir.bios";
 static String game(int i){return "dir.games."+i;}
 interface Visitor{void see(Uri file,String name,boolean dir)throws IOException;}
 static Uri root(Uri u){return DocumentsContract.buildDocumentUriUsingTree(u,DocumentsContract.getTreeDocumentId(u));}
 static void list(ContentResolver cr,Uri parent,Visitor visitor)throws IOException{
  Uri query=DocumentsContract.buildChildDocumentsUriUsingTree(parent,DocumentsContract.getDocumentId(parent));
  String[] cols={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE};
  try(Cursor c=cr.query(query,cols,null,null,null)){
   if(c==null)throw new IOException();
   while(c.moveToNext())if(c.getString(0)!=null&&c.getString(1)!=null)
    visitor.see(DocumentsContract.buildDocumentUriUsingTree(parent,c.getString(0)),c.getString(1),Document.MIME_TYPE_DIR.equals(c.getString(2)));
  }
 }
 static Uri sub(ContentResolver cr,Uri parent,String child)throws IOException{
  Uri[] hit={null};
  list(cr,parent,(u,n,dir)->{if(n.equalsIgnoreCase(child)){if(!dir)throw new IOException();hit[0]=u;}});
  Uri out=hit[0]==null?DocumentsContract.createDocument(cr,parent,Document.MIME_TYPE_DIR,child):hit[0];
  if(out==null)throw new IOException();return out;
 }
 static void scan(ContentResolver cr,Uri tree,boolean deep,Visitor visitor)throws IOException{
  ArrayDeque<Uri> todo=new ArrayDeque<>();HashSet<Uri> seen=new HashSet<>();todo.add(root(tree));
  while(!todo.isEmpty()){
   Uri d=todo.removeFirst();if(!seen.add(d))continue;
   if(seen.size()>4096)throw new IOException("Muitas subpastas. Escolha uma pasta menor ou desligue Pesquisar subpastas.");
   list(cr,d,(u,n,dir)->{if(dir){if(deep)todo.add(u);}else visitor.see(u,n,false);});
  }
 }
 static String stem(String n){int i=n.lastIndexOf('.');return i>0?n.substring(0,i):n;}
 static final java.util.regex.Pattern TITLE_BAD=java.util.regex.Pattern.compile("[^\\p{L}0-9 _.-]");
 static String title(String n){return TITLE_BAD.matcher(stem(n)).replaceAll("_");}
 static void output(Context ctx,SharedPreferences prefs,File state,Bitmap snap,String game)throws IOException{
  // Confere a origem antes de truncar a cópia anterior na pasta save.
  if(snap==null&&(state==null||!state.isFile()||state.length()==0))
   throw new IOException("Estado salvo não encontrado no aparelho.");
  ContentResolver cr=ctx.getContentResolver();
  String selected=prefs.getString(ROOT,null);if(selected==null)throw new IOException("Pasta da Arena não escolhida.");
  Uri dir=sub(cr,root(Uri.parse(selected)),snap==null?"save":"snaps");
  String prefix=title(game);
  if(prefix.length()>38){prefix=prefix.substring(0,38);if(Character.isHighSurrogate(prefix.charAt(37)))prefix=prefix.substring(0,37);}
  String name=prefix+"-"+(snap==null?state.getName():System.currentTimeMillis()+".png");
  Uri[] hit={null};
  if(snap==null)list(cr,dir,(u,n,isDir)->{if(!isDir&&n.equals(name))hit[0]=u;});
  Uri dest=hit[0]!=null?hit[0]:DocumentsContract.createDocument(cr,dir,snap==null?"application/octet-stream":"image/png",name);
  if(dest==null)throw new IOException();
  try(OutputStream out=cr.openOutputStream(dest,"wt")){
   if(out==null)throw new IOException();
   if(snap!=null){if(!snap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();}
   else try(InputStream in=new FileInputStream(state)){
    byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
   }
  }
 }
}
