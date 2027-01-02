package com.markys.arena;

final class Multi {
    static native void configure(int flags);
    static native void options(String text);
    static native boolean attach(Object surface);
    static native boolean snapshot(int[] rgb);
    static native boolean state(String path,boolean write);
    static native int disc(int id,String path,String folder,boolean europe,Object surface);
    static native int open(int id,byte[] rom,String dir);
    static native int frame(int mask,int[] rgb,short[] sound,int[] size,boolean filter,int analog,int analogR,int tx,int ty);
    static native boolean startAudio(int rate,int ms);
    static native int writeAudio(short[] pcm,int count,int volume);
    static native void endAudio();
    static native byte[] save();
    static native boolean load(byte[] data);
    static native void close();
    static native void key(int code,boolean down);
    static native boolean rewindCapture();
    static native boolean rewindStep();
    static native int cheat(String codes);

    static byte[] cartridge(int id,byte[] data) throws java.io.IOException {
        if(data==null||data.length==0)throw new java.io.IOException("Arquivo vazio ou ilegível");
        int n=data.length;
        if(id==0&&n>4&&data[0]=='P'&&data[1]=='K'){ // cartucho SNES em ZIP: extrai o .sfc/.smc
            try(java.util.zip.ZipInputStream zip=new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(data))){
                java.util.zip.ZipEntry e;while((e=zip.getNextEntry())!=null){
                    String low=e.getName().toLowerCase(java.util.Locale.ROOT);
                    if(low.endsWith(".sfc")||low.endsWith(".smc")||low.endsWith(".fig")||low.endsWith(".swc")||low.endsWith(".bs")){data=zip.readAllBytes();n=data.length;break;}
                }
            }
        }
        if(id==0&&n%32768==512)data=java.util.Arrays.copyOfRange(data,512,n);
        n=data.length;
        if(id==0&&n>=32768&&n%32768==0)return data;
        if(id==1&&Cartridge.valid(data))return data;
        if(id==8&&n>=1024&&n%2==0&&data[256]=='S'&&data[257]=='E'&&data[258]=='G'&&data[259]=='A')return data;
        if(id==9&&n>=8192&&n<=4194304&&n%1024==0)return data;
        if(id==10&&n>=2048&&n<=524288&&n%1024==0)return data;
        if(id==16&&n>=32768&&n<=67108864){
            int[] logo={0x24,0xff,0xae,0x51,0x69,0x9a,0xa2,0x21,0x3d,0x84,0x82,0x0a};
            boolean ok=true;for(int i=0;i<logo.length;i++)ok&=(data[4+i]&255)==logo[i];
            if(ok)return data;
        }
        if((id==17||id==18)&&n>=32768&&n<=16777216&&n%32768==0){
            int[] logo={0xce,0xed,0x66,0x66,0xcc,0x0d,0x00,0x0b,0x03,0x73,0x00,0x83};
            boolean ok=true;for(int i=0;i<logo.length;i++)ok&=(data[260+i]&255)==logo[i];
            // 0x143: bit7 = Color; GB aceita qualquer, GBC pede Color ou
            // compatível (0x80/0xC0) — cartucho só-GB abre na prateleira GB.
            if(ok&&(id==17||(data[323]&128)!=0))return data;
        }
        throw new java.io.IOException("Cartucho incompatível");
    }
    static final class Key {
        final int x,y,rx,ry,mask,color;
        final String label;
        Key(int x,int y,int mask,String label,int color){
            this.x=x;this.y=y;this.mask=mask;this.label=label;this.color=color;
            rx=mask>=65536?39:mask==4||mask==8?90:label.length()==1&&Character.isDigit(label.charAt(0))?59:mask>=1024?72:59;
            ry=rx>60?42:rx;
        }
        boolean hit(float a,float b){
            if(rx>60)return Math.abs(x-a)<=rx&&Math.abs(y-b)<=ry;
            return Math.hypot(x-a,y-b)<=rx+4;
        }
    }
    static final int BLUE=0xff0076fa,GREY=0xff183458;
    static Key[] layout(int id){
        java.util.List<Key> k=new java.util.ArrayList<>();
        if(id==3||id==4){
            k.add(new Key(595,264,256,"A",BLUE));k.add(new Key(482,345,1,"B",0xffca3650));
            k.add(new Key(705,200,512,"X",GREY));k.add(new Key(563,130,2,"Y",GREY));
            k.add(new Key(110,55,1024,"L",GREY));k.add(new Key(690,55,2048,"R",GREY));
            k.add(new Key(707,363,8192,"Z",GREY));
        }else if(id==7||id==5||id==6||id==11){
            boolean ps=id!=11;
            k.add(new Key(598,158,512,ps?"△":"D",0xff007c68));
            k.add(new Key(496,257,2,ps?"□":"C",0xff9b327d));
            k.add(new Key(698,257,256,ps?"○":"B",0xffc52a44));
            k.add(new Key(598,356,1,ps?"×":"A",BLUE));
            if(id==6){k.add(new Key(129,55,1024,"L",GREY));k.add(new Key(671,55,2048,"R",GREY));}else if(ps){
                if(id==7){k.add(new Key(120,486,16384,"L3",GREY));k.add(new Key(680,486,32768,"R3",GREY));}
                k.add(new Key(96,52,1024,"L1",GREY));k.add(new Key(264,52,4096,"L2",GREY));
                k.add(new Key(536,52,8192,"R2",GREY));k.add(new Key(704,52,2048,"R1",GREY));
            }
        }else if(id==2){
            k.add(new Key(108,52,1024,"L",GREY));k.add(new Key(689,52,2048,"R",GREY));
            k.add(new Key(400,53,4096,"Z",GREY));
            k.add(new Key(482,310,2,"B",0xff008868));k.add(new Key(604,374,1,"A",BLUE));
            k.add(new Key(635,145,1<<22,"▲",0xffb58205));k.add(new Key(635,273,1<<23,"▼",0xffb58205));
            k.add(new Key(561,209,1<<20,"◀",0xffb58205));k.add(new Key(709,209,1<<21,"▶",0xffb58205));
        }else if(id==15){
            k.add(new Key(470,170,512,"4",0xff176be2));
            k.add(new Key(598,140,1024,"5",0xff008c77));
            k.add(new Key(718,170,2048,"6",0xffce3450));
            k.add(new Key(470,330,1,"1",BLUE));
            k.add(new Key(598,300,256,"2",0xffae6800));
            k.add(new Key(718,330,2,"3",GREY));
        }else if(id>=16){
            k.add(new Key(525,290,1,"B",GREY));
            k.add(new Key(679,207,256,"A",BLUE));
            if(id==16){k.add(new Key(129,55,1024,"L",GREY));k.add(new Key(671,55,2048,"R",GREY));}
        }else if(id==0||id>=12){
            k.add(new Key(598,158,512,"X",0xff176be2));
            k.add(new Key(496,257,2,"Y",0xff008c77));
            k.add(new Key(698,257,256,"A",0xffce3450));
            k.add(new Key(598,356,1,"B",0xffae6800));
            k.add(new Key(129,55,1024,"L",GREY));k.add(new Key(671,55,2048,"R",GREY));
        }else if(id==8){
            k.add(new Key(462,291,2,"A",GREY));k.add(new Key(590,249,1,"B",BLUE));
            k.add(new Key(718,207,256,"C",GREY));
        }else if(id==10)k.add(new Key(609,253,1,"●",0xffd52a43));
        else{
            k.add(new Key(525,290,1,id==9?"1":"B",GREY));
            k.add(new Key(679,207,256,id==9?"2":"A",BLUE));
        }
        if(id!=8&&id!=9&&id!=2)k.add(new Key(289,486,4,id==11||id==15?"FICHA":"SELECT",GREY));
        k.add(new Key(id==8||id==9||id==2?400:511,486,8,id==10?"RESET":id==9?"PAUSE":"START",GREY));
        return k.toArray(new Key[0]);
    }
    // Controles por máquina Atari (máscaras = ids joypad libretro).
    static Key[] layoutAtari(int machine){
        java.util.List<Key> k=new java.util.ArrayList<>();
        switch(machine){
         case Atari.M7800:
            k.add(new Key(525,290,1,"1",GREY));k.add(new Key(679,207,256,"2",BLUE));break;
         case Atari.LYNX:
            k.add(new Key(525,290,1,"B",GREY));k.add(new Key(679,207,256,"A",BLUE));
            k.add(new Key(129,55,1024,"OPT 1",GREY));k.add(new Key(671,55,2048,"OPT 2",GREY));break;
         case Atari.JAGUAR:
            k.add(new Key(470,330,1,"A",BLUE));k.add(new Key(598,300,256,"B",0xffae6800));
            k.add(new Key(718,330,2,"C",GREY));
            k.add(new Key(470,170,512,"4",0xff176be2));k.add(new Key(598,140,1024,"5",0xff008c77));
            k.add(new Key(718,170,2048,"6",0xffce3450));
            k.add(new Key(470,470,4096,"7",GREY));k.add(new Key(598,445,8192,"8",GREY));
            k.add(new Key(718,470,16384,"9",GREY));break;
         case Atari.M5200:
            k.add(new Key(525,290,1,"●",0xffd52a43));k.add(new Key(679,207,256,"●",GREY));break;
         case Atari.M800:case Atari.ST:
            k.add(new Key(609,253,1,"●",0xffd52a43));break;
         default:
            k.add(new Key(609,253,1,"●",0xffd52a43));break;
        }
        k.add(new Key(289,486,4,machine==Atari.M2600?"SELECT":machine==Atari.JAGUAR?"OPTION":"SELECT",GREY));
        k.add(new Key(511,486,8,machine==Atari.M2600?"RESET":machine==Atari.LYNX||machine==Atari.JAGUAR?"PAUSE":"START",GREY));
        return k.toArray(new Key[0]);
    }
    static int mask(Key[] keys,float x,float y){
        for(Key key:keys)if(key.hit(x,y))return key.mask;
        float dx=x-196,dy=y-265;
        if(Math.abs(dx)>186||Math.abs(dy)>165)return 0;
        return (dx< -48?64:dx>48?128:0)|(dy< -48?16:dy>48?32:0);
    }
}
