package com.markys.arena;

import java.io.*;
import java.util.Locale;

final class Disc {
    static final int MB=1024*1024;
    static boolean supported(int id,String name){
        if(name==null||name.lastIndexOf('.')<=0)return false;
        String ext=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
        return id==3&&ext.matches("iso|gcm|rvz")||id==4&&ext.matches("iso|wbfs|rvz")||id==7&&ext.matches("iso|chd")||id==2&&ext.matches("n64|v64|z64")||id==5&&ext.matches("bin|chd|pbp|exe")||
            id==11&&ext.equals("neo")||id==6&&ext.matches("iso|cso|pbp");
    }
    static long limit(int id){return id==3||id==4||id==7?10L*1024*MB: id==6?2000*MB: id==2?64*MB:id==11?160*MB:1536*MB;}
    static void validate(int id,String ext,byte[] h,long length)throws IOException{
        if(length>limit(id)||length<2048)throw new IOException("Tamanho incompatível");
        if(h==null||h.length<32||ext==null)throw new IOException("Arquivo ilegível ou incompleto");
        String magic=new String(h,0,8,java.nio.charset.StandardCharsets.ISO_8859_1);
        if((id==3||id==4)&&h.length>=32){
            if(ext.equals("rvz")&&magic.startsWith("RVZ\1"))return;
            if(id==4&&ext.equals("wbfs")&&magic.startsWith("WBFS"))return;
            int off=id==3?28:24;
            int sig=java.nio.ByteBuffer.wrap(h).getInt(off);
            if((ext.equals("iso")||id==3&&ext.equals("gcm"))&&sig==(id==3?0xc2339f3d:0x5d1c9ea3))return;
        }
        if(id==7){
            if(ext.equals("chd")&&magic.equals("MComprHD"))return;
            if(ext.equals("iso")&&length>=34816&&length%2048==0&&h.length>=32774&&
               new String(h,32769,5,java.nio.charset.StandardCharsets.US_ASCII).equals("CD001"))return;
        }
        if(id==2){
            int sig=((h[0]&255)<<24)|((h[1]&255)<<16)|((h[2]&255)<<8)|(h[3]&255);
            if(length>=4096&&length%4==0&&(sig==0x80371240||sig==0x37804012||sig==0x40123780))return;
        }
        if(id==6){
            if(ext.equals("iso")&&length>=34816&&length%2048==0)return;
            if(ext.equals("cso")&&magic.startsWith("CISO"))return;
            if(ext.equals("pbp")&&magic.startsWith("\0PBP"))return;
        }
        if(id==5){
            if(ext.equals("bin")&&length%2352==0&&h[0]==0&&h[1]==-1&&h[11]==0)return;
            if(ext.equals("chd")&&magic.equals("MComprHD"))return;
            if(ext.equals("pbp")&&magic.startsWith("\0PBP"))return;
            if(ext.equals("exe")&&magic.equals("PS-X EXE"))return;
        }
        if(id==11&&length>=4096&&magic.startsWith("NEO\1")){
            long total=4096;
            for(int i=4;i<28;i+=4)for(int j=0;j<4;j++)total+=(h[i+j]&255L)<<(8*j);
            if(total==length&&total>4096)return;
        }
        throw new IOException("Cabeçalho inválido ou formato não suportado");
    }
}
