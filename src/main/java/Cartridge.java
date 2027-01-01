package com.markys.arena;
final class Cartridge {
    static boolean valid(byte[] rom){
        if(rom==null||rom.length<16||rom.length>8388608||rom[0]!=78||rom[1]!=69||rom[2]!=83||rom[3]!=26)return false;
        int prg=rom[4]&255,chr=rom[5]&255;
        if((rom[7]&12)==8){
            prg|=(rom[9]&15)<<8;chr|=(rom[9]&240)<<4;
        }
        int required=16+((rom[6]&4)!=0?512:0)+16384*prg+8192*chr;
        return prg>0&&rom.length>=required;
    }
    static int buttons(float x,float y){
        if(y>=400&&y<=510)return Math.abs(x-300)<98?4:Math.abs(x-500)<98?8:0;
        if(Math.hypot(x-550,y-255)<90)return 1;
        if(Math.hypot(x-701,y-165)<90)return 256;
        float dx=x-206,dy=y-205;
        if(Math.abs(dx)>198||Math.abs(dy)>190)return 0;
        return (dx< -55?64:dx>55?128:0)|(dy< -55?16:dy>55?32:0);
    }
}
