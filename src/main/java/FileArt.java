package com.markys.arena;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;
import static java.nio.charset.StandardCharsets.*;

final class FileArt {
 final Map<String,String> links=new HashMap<>();
 String disc;
 FileArt(InputStream data)throws IOException{
  try(BufferedReader reader=new BufferedReader(new InputStreamReader(new GZIPInputStream(data),UTF_8))){
   String row;
   while((row=reader.readLine())!=null){
    int i=row.indexOf('\t');
    if(i>0)links.put(row.substring(0,i),row.substring(i+1));
   }
  }
 }
 static byte[] read(InputStream in,int limit)throws IOException{
  byte[] b=new byte[limit];int pos=0,n;
  while(pos<limit&&(n=in.read(b,pos,limit-pos))>0)pos+=n;
  return pos==limit?b:Arrays.copyOf(b,pos);
 }
 static int word(byte[] a,int i){
  return (a[i]<<24)|((a[i+1]&255)<<16)|((a[i+2]&255)<<8)|(a[i+3]&255);
 }
 String byCrc(long c){return links.get(String.format(Locale.ROOT,"C%08X",c));}
 String identify(int id,InputStream in)throws IOException{
  disc=null;
  if(id==12){
   String tail="";
   for(int k=0;k<64;k++){
    byte[] b=read(in,65536);if(b.length==0)break;
    String data=tail+new String(b,ISO_8859_1);
    int at=data.indexOf("SEGA SEGAKATANA");
    if(at>=0&&at+74<=data.length())return links.get("D"+data.substring(at+64,at+74).replaceAll("[^A-Z0-9]",""));
    tail=data.substring(Math.max(0,data.length()-80));
   }
   return null;
  }
  if(id==15){
   BufferedInputStream buffer=new BufferedInputStream(in);buffer.mark(8);
   if(buffer.read()!='P'||buffer.read()!='K')return null;
   buffer.reset();
   CRC32 checksum=new CRC32();byte[] chunk=new byte[32768];String candidate=null;
   try(ZipInputStream zip=new ZipInputStream(buffer)){
    int budget=32*1024*1024;
    for(int k=0;k<128&&zip.getNextEntry()!=null;k++){
     checksum.reset();int n;
     while((n=zip.read(chunk))!=-1){
      budget-=n;if(budget<0)return candidate;
      checksum.update(chunk,0,n);
     }
     String hit=links.get(String.format(Locale.ROOT,"M%08X",checksum.getValue()));
     if(hit!=null&&candidate!=null&&!candidate.equals(hit))return null;
     if(hit!=null)candidate=hit;
    }
   }
   return candidate;
  }
  if(id==3||id==4){
   byte[] b=read(in,65536);
   if(b.length>12&&word(b,0)==0x57424653){
    int shift=b[8]&255;
    if(shift>=9&&shift<=24){
     int offset=1<<shift;
     if(offset>=b.length){
      long left=offset-b.length;
      while(left>0){long skipped=in.skip(left);if(skipped<=0)return null;left-=skipped;}
      b=read(in,32);
     }
    }
   }
   for(int i=0;i+32<=b.length;i++){
    if(word(b,i+(id==3?28:24))!=(id==3?0xc2339f3d:0x5d1c9ea3))continue;
    String code=new String(b,i,6,US_ASCII);
    if(code.matches("[A-Z0-9]{6}")){
     disc=code;return links.get("G"+code.substring(0,4));
    }
   }
   return null;
  }
  if(id==5||id==6||id==7||id==13){
   Pattern p=Pattern.compile(id==13?"CTR-[A-Z]-[A-Z0-9]{4}":id==6?"U[A-Z]{3}[-_ ]?[0-9]{5}":"(?:S|P)[A-Z]{3}[-_ ][0-9]{3}[.]?[0-9]{2}");
   String tail="";
   for(int i=0;i<64;i++){
    byte[] chunk=read(in,65536);if(chunk.length==0)break;
    String block=tail+new String(chunk,ISO_8859_1);
    Matcher m=p.matcher(block);
    while(m.find()){
     String key=m.group().replaceAll("[^A-Z0-9]","");
     String link=links.get("S"+key);if(link!=null)return link;
    }
    tail=block.substring(Math.max(0,block.length()-20));
   }
   return null;
  }
  CRC32 raw=new CRC32(),body=new CRC32(),normalized=new CRC32();
  int skip=id==0?512:id==1?16:id==11?4096:0,flip=0;
  String header=null;
  long length=0;byte[] buf=new byte[65536];
  for(;;){
   int n=0,r;
   while(n<buf.length&&(r=in.read(buf,n,buf.length-n))>0)n+=r;
   if(n==0)break;
   if(length==0&&n>=16){
    if(id==1&&word(buf,0)==0x4e45531a&&(buf[6]&4)!=0)skip+=512;
    if(id==2)flip=word(buf,0)==0x37804012?1:word(buf,0)==0x40123780?3:0;
   }
   raw.update(buf,0,n);
   int start=length==0?Math.min(n,skip):0;
   body.update(buf,start,n-start);
   if(flip>0&&n%4==0){
    for(int k=0;k<n;k++)if(k<(k^flip)){byte tmp=buf[k];buf[k]=buf[k^flip];buf[k^flip]=tmp;}
    normalized.update(buf,0,n);
   }
   if(length==0&&n>=24){
    if(id==2&&word(buf,0)==0x80371240)header=String.format(Locale.ROOT,"H%08X%08X",word(buf,16),word(buf,20));
    if(id==14)header="H"+new String(buf,12,4,US_ASCII);
   }
   length+=n;
   if(length>(id==14?512L:160L)*1024*1024)return null;
  }
  String match=byCrc(raw.getValue());
  if(match==null&&flip>0)match=byCrc(normalized.getValue());
  if(match==null&&skip>0&&length>skip)match=byCrc(body.getValue());
  return match!=null?match:length>=512&&header!=null?links.get(header):null;
 }
 String gameTdb(){
  if(disc==null)return null;
  char region=disc.charAt(3);
  String folder=region=='E'?"US":region=='J'?"JA":region=='K'?"KO":"EN";
  return "https://art.gametdb.com/wii/cover/"+folder+"/"+disc+".png";
 }
}
