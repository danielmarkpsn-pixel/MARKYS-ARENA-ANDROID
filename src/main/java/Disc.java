package com.markys.arena;

import java.io.*;
import java.util.*;

final class Disc {
    static final int MB=1024*1024;
    static String ext(String name){
        if(name==null||name.lastIndexOf('.')<=0)return "";
        return name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
    }
    static boolean supported(int id,String name){
        if(name==null||name.lastIndexOf('.')<=0)return false;
        String ext=ext(name);
        if(id==12)return ext.equals("chd")||ext.equals("cdi")||ext.equals("gdi")||ext.equals("cue");
        if(id==13)return ext.matches("3ds|3dsx|cci|cxi|zcci|zcxi|app");
        if(id==14)return ext.matches("nds|dsi|ids");
        if(id==15)return name.matches("(?i)[a-z0-9_]{1,40}[.](zip|7z)");
        if(id==10)return Atari.formats.contains(ext)&&(" "+Atari.formats+" ").contains(" "+ext+" ");
        if(id==16)return ext.equals("gba");
        if(id==17)return ext.equals("gb");
        if(id==18)return ext.equals("gbc")||ext.equals("gb");
        return id==3&&ext.matches("iso|gcm|rvz")||id==4&&ext.matches("iso|wbfs|rvz")||id==7&&ext.matches("iso|chd|cso")||id==2&&ext.matches("n64|v64|z64")||id==5&&ext.matches("bin|chd|pbp|exe|cue")||
            id==11&&ext.matches("neo|cue|chd|zip")||id==6&&ext.matches("iso|cso|pbp")||id==8&&ext.matches("md|gen|bin|cue|chd|iso")||id==9&&ext.matches("sms|gg|sg")||id==0&&ext.matches("sfc|smc|fig|swc|bs|zip");
    }
    static long limit(int id){if(id==10)return 1536L*MB;if(id==16)return 64L*MB;if(id==17||id==18)return 16L*MB;if(id==13)return 8L*1024*MB;if(id==14)return 512L*MB;return id==3||id==4||id==7?10L*1024*MB: id==6?2000*MB: id==2?64*MB:id==15?4096L*MB:1536*MB;}
    // Arquivos de texto que apontam para trilhas irmãs (Dreamcast gdi/cue).
    static boolean sheet(int id,String ext){return ext.equals("cue")&&(id==12||id==11||id==10||id==5||id==8)||id==12&&ext.equals("gdi");}
    static void validate(int id,String ext,byte[] h,long length)throws IOException{
        if(length>limit(id)||length<(sheet(id,ext)?16:2048))throw new IOException("Tamanho incompatível");
        if(h==null||h.length<32||ext==null)throw new IOException("Arquivo ilegível ou incompleto");
        String magic=new String(h,0,8,java.nio.charset.StandardCharsets.ISO_8859_1);
        if(id==12){
            if(magic.equals("MComprHD")&&ext.equals("chd")||ext.equals("cdi")&&length>65536)return;
            if(sheet(id,ext)&&length<=MB){
                String text=new String(h,0,(int)Math.min(h.length,length),java.nio.charset.StandardCharsets.ISO_8859_1);
                if(ext.equals("cue")&&text.toUpperCase(Locale.ROOT).contains("FILE")&&text.toUpperCase(Locale.ROOT).contains("TRACK"))return;
                if(ext.equals("gdi")&&text.trim().matches("(?s)\\d+\\s*\\r?\\n.*"))return;
            }
        }
        if(id==13&&(magic.startsWith("3DSX")&&ext.equals("3dsx")||ext.equals("3ds")&&h.length>=260&&(new String(h,256,4,java.nio.charset.StandardCharsets.US_ASCII).equals("NCSD")||new String(h,256,4,java.nio.charset.StandardCharsets.US_ASCII).equals("NCCH"))))return;
        if(id==14&&ext.equals("nds")&&h.length>=64){
            java.nio.ByteBuffer b=java.nio.ByteBuffer.wrap(h).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            for(int off:new int[]{32,48}){
                long start=b.getInt(off)&0xffffffffL,len=b.getInt(off+12)&0xffffffffL;
                if(start<512||len==0||start+len>length)throw new IOException("NDS inválido");
            }
            return;
        }
        if(id==15&&ext.equals("zip")&&magic.startsWith("PK\003\004"))return;
        if(id==15&&ext.equals("7z")&&h.length>=6&&(h[0]&255)==0x37&&(h[1]&255)==0x7a&&(h[2]&255)==0xbc&&(h[3]&255)==0xaf&&(h[4]&255)==0x27&&(h[5]&255)==0x1c)return;
        if((id==3||id==4)&&h.length>=32){
            if(ext.equals("rvz")&&magic.startsWith("RVZ\1"))return;
            if(id==4&&ext.equals("wbfs")&&magic.startsWith("WBFS"))return;
            int off=id==3?28:24;
            int sig=java.nio.ByteBuffer.wrap(h).getInt(off);
            if((ext.equals("iso")||id==3&&ext.equals("gcm"))&&sig==(id==3?0xc2339f3d:0x5d1c9ea3))return;
        }
        if(id==7){
            if(ext.equals("chd")&&magic.equals("MComprHD"))return;
            if(ext.equals("cso")&&magic.startsWith("CISO"))return;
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
        if(id==11&&ext.equals("chd")&&magic.equals("MComprHD"))return;
        if(id==11&&ext.equals("cue")&&length<=MB){
            String text=new String(h,0,(int)Math.min(h.length,length),java.nio.charset.StandardCharsets.ISO_8859_1);
            if(text.toUpperCase(Locale.ROOT).contains("FILE")&&text.toUpperCase(Locale.ROOT).contains("TRACK"))return;
        }
        if(id==11&&ext.equals("neo")&&length>160L*MB)throw new IOException("Cartucho .neo acima de 160 MiB");
        if(id==11&&length>=4096&&magic.startsWith("NEO\1")){
            long total=4096;
            for(int i=4;i<28;i+=4)for(int j=0;j<4;j++)total+=(h[i+j]&255L)<<(8*j);
            if(total==length&&total>4096)return;
        }
        if(id==16&&length>=32768&&length<=64L*MB){
            // Logo Nintendo no cabeçalho do cartucho GBA (0x04..0x9F).
            int[] logo={0x24,0xff,0xae,0x51,0x69,0x9a,0xa2,0x21,0x3d,0x84};
            boolean ok=h.length>=14;for(int i=0;ok&&i<logo.length;i++)ok=(h[4+i]&255)==logo[i];
            if(ok)return;
        }
        if((id==17||id==18)&&length>=32768&&length<=16L*MB){
            // Logo Nintendo do Game Boy (0x104..0x133); o cabeçalho lido
            // aqui tem só 32 bytes, então a assinatura vai pelo tamanho
            // múltiplo de 32 KiB e o byte de tipo em 0x147 não está no
            // recorte — a validação forte é do Multi.cartridge.
            if(length%32768==0)return;
        }
        if(id==10){
            // Prateleira Atari: a máquina é detectada pelo arquivo; aqui só
            // barra vazio/gigante e ZIP/CHD/CUE com assinatura errada.
            if(ext.equals("zip")&&!magic.startsWith("PK\003\004"))throw new IOException("ZIP inválido");
            if(ext.equals("chd")&&!magic.equals("MComprHD"))throw new IOException("CHD inválido");
            if(ext.equals("cue")&&length<=MB){
                String text=new String(h,0,(int)Math.min(h.length,length),java.nio.charset.StandardCharsets.ISO_8859_1);
                if(!text.toUpperCase(Locale.ROOT).contains("FILE"))throw new IOException("CUE inválido");
            }
            if(length>=1024)return;
        }
        if(id==13&&(ext.matches("cci|cxi|app")&&h.length>=260&&(new String(h,256,4,java.nio.charset.StandardCharsets.US_ASCII).equals("NCSD")||new String(h,256,4,java.nio.charset.StandardCharsets.US_ASCII).equals("NCCH"))||ext.matches("zcci|zcxi")&&magic.startsWith("Z3DS")))return;
        if(id==14&&ext.matches("dsi|ids")&&length>=512)return;
        if(sheet(id,ext)&&length<=MB){
            String text=new String(h,0,(int)Math.min(h.length,length),java.nio.charset.StandardCharsets.ISO_8859_1);
            if(text.toUpperCase(Locale.ROOT).contains("FILE")&&text.toUpperCase(Locale.ROOT).contains("TRACK"))return;
        }
        if(id==8&&ext.equals("chd")&&magic.equals("MComprHD"))return;
        if(id==8&&ext.equals("iso")&&length>=34816&&length%2048==0)return;
        if(id==11&&ext.equals("zip")&&magic.startsWith("PK\003\004"))return;
        if(id==0&&ext.equals("zip")&&magic.startsWith("PK\003\004"))return;
        throw new IOException("Cabeçalho inválido ou formato não suportado");
    }
    // --- Citra: .3ds criptografado é recusado antes de copiar GBs. ---
    // NCSD: partições em 0x120 (offset/tamanho em unidades de 0x200).
    static long ncchOffset(byte[] ncsd){
        if(ncsd==null||ncsd.length<0x128)return -1;
        if(!new String(ncsd,256,4,java.nio.charset.StandardCharsets.US_ASCII).equals("NCSD"))return -1;
        long units=java.nio.ByteBuffer.wrap(ncsd).order(java.nio.ByteOrder.LITTLE_ENDIAN).getInt(0x120)&0xffffffffL;
        return units==0?-1:units*0x200L;
    }
    // NCCH: flags em 0x18F — bit0 fixed_key, bit2 no_crypto. Sem nenhum
    // dos dois, o conteúdo é criptografado e o Citra não abre.
    static boolean citraEncrypted(byte[] ncch){
        if(ncch==null||ncch.length<0x190)return false;
        if(!new String(ncch,256,4,java.nio.charset.StandardCharsets.US_ASCII).equals("NCCH"))return false;
        return (ncch[0x18f]&0x05)==0;
    }
    // --- Irmãos para staging (Arcade pai/clone/BIOS/samples/CHD e trilhas
    // DC/Neo Geo CD). Conjuntos de sistema/dispositivo mais comuns.
    static final Set<String> ARCADE_SYSTEM=new HashSet<>(Arrays.asList(
        "neogeo.zip","qsound.zip","midssio.zip","namcoc69.zip","namcoc70.zip",
        "namcoc74.zip","namcoc75.zip","namcoc76.zip","cchip.zip","decocass.zip",
        "playch10.zip","megaplay.zip","megatech.zip","stvbios.zip","skns.zip",
        "naomi.zip","naomigd.zip","awbios.zip","taitofx1.zip","konamigx.zip",
        "pgm.zip","cpzn1.zip","cpzn2.zip","sys573.zip","hng64.zip","zn1.zip","zn2.zip",
        "f355bios.zip","hikaru.zip","galgbios.zip","sys256.zip","chihiro.zip",
        "triforce.zip","taitotz.zip","konamigv.zip","konamigq.zip","coh3002c.zip"));
    // Prioridade de cópia do irmão: menor copia primeiro. -1 = não copiar.
    static int siblingRank(int id,String game,String sibling,boolean dir){
        if(sibling==null||game==null||sibling.equalsIgnoreCase(game))return -1;
        String low=sibling.toLowerCase(Locale.ROOT),stem=stem(game).toLowerCase(Locale.ROOT);
        if(id==15){
            if(dir)return low.equals(stem)||low.equals("samples")?2:-1;
            if(low.equals(stem+".chd"))return 1;
            if(!low.matches("[a-z0-9_]{1,40}[.](zip|7z)"))return -1;
            if(ARCADE_SYSTEM.contains(low))return 0;
            String other=stem(low);
            int common=0;
            while(common<Math.min(stem.length(),other.length())&&stem.charAt(common)==other.charAt(common))common++;
            return common>=3?3:4;
        }
        if(id==12||id==11||id==10){
            if(dir)return -1;
            String e=ext(low);
            if(e.matches("bin|raw|iso|wav|mp3|ogg"))return stem(low).startsWith(stem)||low.contains("track")?1:3;
            return -1;
        }
        return -1;
    }
    static String stem(String name){
        int i=name.lastIndexOf('.');return i>0?name.substring(0,i):name;
    }
    // Nomes de trilha citados num .cue (FILE "x" ...) ou .gdi (coluna do
    // arquivo, entre aspas quando tem espaço). Só nome simples, sem caminho.
    static List<String> references(String ext,String text){
        List<String> out=new ArrayList<>();
        if(text==null)return out;
        for(String line:text.split("\\r?\\n")){
            String name=null;
            java.util.regex.Matcher quoted=java.util.regex.Pattern.compile("\"([^\"]+)\"").matcher(line);
            if(ext.equals("cue")){
                if(line.trim().toUpperCase(Locale.ROOT).startsWith("FILE")&&quoted.find())name=quoted.group(1);
            }else if(ext.equals("gdi")){
                if(quoted.find())name=quoted.group(1);
                else{
                    String[] parts=line.trim().split("\\s+");
                    for(String part:parts)if(part.matches("(?i).+[.](bin|raw|iso|wav)"))name=part;
                }
            }
            if(name!=null){
                name=name.replace('\\','/');
                name=name.substring(name.lastIndexOf('/')+1);
                if(!name.isEmpty()&&!out.contains(name))out.add(name);
            }
        }
        return out;
    }
}
