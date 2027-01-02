package com.markys.arena;
import java.io.IOException;
class DiscTest {
    static void invalid(int id,String ext,byte[] header,long length){
        try{Disc.validate(id,ext,header,length);throw new AssertionError();}catch(IOException ok){}
    }
    public static void main(String[] args)throws Exception{
        for(int id:new int[]{2,5,11}){
            Multi.Key[] keys=Multi.layout(id);
            for(Multi.Key k:keys)assert Multi.mask(keys,k.x,k.y)==k.mask;
            invalid(id,"bad",new byte[32],4096);
        }
        assert Disc.supported(11,"game.zip")&&Disc.supported(11,"game.NEO"); // zip romset: reconhecido, ficha manda pro Arcade
        // Geolith: cartucho .neo (MVS/AES) e CD .cue/.chd; zip de jogo não abre.
        assert Disc.supported(11,"game.cue")&&Disc.supported(11,"game.CHD")&&Disc.sheet(11,"cue");
        byte[] neoCue="FILE \"track01.bin\" BINARY\n  TRACK 01 MODE1/2352\n".getBytes("US-ASCII");
        Disc.validate(11,"cue",neoCue,neoCue.length);
        byte[] neoChd=new byte[32];System.arraycopy("MComprHD".getBytes("US-ASCII"),0,neoChd,0,8);
        Disc.validate(11,"chd",neoChd,700L*Disc.MB);
        assert Disc.siblingRank(11,"game.cue","track01.bin",false)>=0;
        assert !Disc.supported(6,"iso")&&!Disc.supported(6,".iso")&&!Disc.supported(6,null);
        invalid(5,"chd",new byte[4],4096);invalid(5,"chd",null,4096);
        assert Disc.supported(6,"game.cso")&&Disc.supported(5,"game.cue");
        byte[] h=new byte[32];h[0]=-128;h[1]=55;h[2]=18;h[3]=64;
        Disc.validate(2,"z64",h,64L*Disc.MB);invalid(2,"z64",h,65L*Disc.MB);
        System.arraycopy("MComprHD".getBytes("US-ASCII"),0,h,0,8);
        Disc.validate(5,"chd",h,700L*Disc.MB);
        invalid(5,"chd",h,2L*1024*Disc.MB);
        h=new byte[32];h[0]=78;h[1]=69;h[2]=79;h[3]=1;h[6]=16;
        Disc.validate(11,"neo",h,4096+Disc.MB);invalid(11,"neo",h,4096);

        // Dreamcast: gdi/cue além de cdi/chd, com trilhas irmãs.
        assert Disc.supported(12,"game.gdi")&&Disc.supported(12,"game.CUE")&&Disc.supported(12,"game.cdi")&&!Disc.supported(12,"game.iso");
        byte[] cue="FILE \"track01.bin\" BINARY\n  TRACK 01 MODE2/2352\nFILE \"track02.raw\" BINARY\n  TRACK 02 AUDIO\n".getBytes("US-ASCII");
        Disc.validate(12,"cue",cue,cue.length);
        assert Disc.references("cue",new String(cue,"US-ASCII")).equals(java.util.Arrays.asList("track01.bin","track02.raw"));
        byte[] gdi="3\n1 0 4 2352 track01.bin 0\n2 45000 0 2352 \"track 02.raw\" 0\n3 45150 4 2352 track03.bin 0\n".getBytes("US-ASCII");
        Disc.validate(12,"gdi",gdi,gdi.length);
        assert Disc.references("gdi",new String(gdi,"US-ASCII")).equals(java.util.Arrays.asList("track01.bin","track 02.raw","track03.bin"));
        invalid(12,"cue","FILE \"x.bin\" BINARY\n".getBytes("US-ASCII"),64);
        // Citra: .3ds criptografado detectado pelo cabeçalho NCCH.
        byte[] ncsd=new byte[512],ncch=new byte[512];
        System.arraycopy("NCSD".getBytes("US-ASCII"),0,ncsd,256,4);
        java.nio.ByteBuffer.wrap(ncsd).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(0x120,8);
        assert Disc.ncchOffset(ncsd)==4096;
        System.arraycopy("NCCH".getBytes("US-ASCII"),0,ncch,256,4);
        assert Disc.citraEncrypted(ncch);
        ncch[0x18f]=0x04;assert !Disc.citraEncrypted(ncch);
        ncch[0x18f]=0x01;assert !Disc.citraEncrypted(ncch);
        ncch[0x18f]=0x20;assert Disc.citraEncrypted(ncch);
        Disc.validate(13,"3ds",ncsd,8L*Disc.MB);
        // Arcade moderno: staging sistema, CHD, samples, pai/clone.
        assert Disc.siblingRank(15,"kof97.zip","neogeo.zip",false)==0;
        assert Disc.siblingRank(15,"kinst.zip","kinst.chd",false)==1;
        assert Disc.siblingRank(15,"kinst.zip","kinst",true)==2;
        assert Disc.siblingRank(15,"kof97.zip","samples",true)==2;
        assert Disc.siblingRank(15,"kof97a.zip","kof97.zip",false)==3;
        assert Disc.siblingRank(15,"kof97.zip","pacman.zip",false)==4;
        assert Disc.siblingRank(15,"kof97.zip","kof97.zip",false)==-1;
        assert Disc.siblingRank(15,"kof97.zip","readme.txt",false)==-1;
        assert Disc.supported(15,"kof97.zip")&&Disc.supported(15,"kof97.7z")&&!Disc.supported(15,"../kof97.zip")&&!Disc.supported(15,"kof 97.zip");
        Disc.validate(15,"zip",new byte[]{'P','K',3,4,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0},8192);
        Disc.validate(15,"7z",new byte[]{0x37,0x7a,(byte)0xbc,(byte)0xaf,0x27,0x1c,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0},8192);
        // 6 botoes + ficha/start no layout arcade.
        int arcadeMask=0;for(Multi.Key k:Multi.layout(15))arcadeMask|=k.mask;
        assert (arcadeMask&0x0c0f)==0x0c0f&&(arcadeMask&4)!=0&&(arcadeMask&8)!=0:arcadeMask;
        assert Disc.siblingRank(12,"game.gdi","track01.bin",false)==1;
        // Game Boy: GBA/GB/GBC por logo Nintendo e tamanho de cartucho.
        assert Disc.supported(16,"game.gba")&&Disc.supported(17,"game.gb")&&Disc.supported(18,"game.gbc")&&Disc.supported(18,"game.gb");
        assert !Disc.supported(16,"game.gb")&&!Disc.supported(17,"game.gbc")&&!Disc.supported(18,"game.gba");
        byte[] gba=new byte[32768];int[] gbaLogo={0x24,0xff,0xae,0x51,0x69,0x9a,0xa2,0x21,0x3d,0x84,0x82,0x0a};
        for(int i=0;i<gbaLogo.length;i++)gba[4+i]=(byte)gbaLogo[i];
        assert Multi.cartridge(16,gba)==gba;
        Disc.validate(16,"gba",java.util.Arrays.copyOf(gba,32),32768);
        invalid(16,"gba",new byte[32],32768);
        byte[] gb=new byte[32768];int[] gbLogo={0xce,0xed,0x66,0x66,0xcc,0x0d,0x00,0x0b,0x03,0x73,0x00,0x83};
        for(int i=0;i<gbLogo.length;i++)gb[260+i]=(byte)gbLogo[i];
        assert Multi.cartridge(17,gb)==gb;
        try{Multi.cartridge(18,gb);throw new AssertionError();}catch(IOException ok){}
        gb[323]=(byte)0x80;assert Multi.cartridge(18,gb)==gb;
        Disc.validate(17,"gb",new byte[32],32768);Disc.validate(18,"gbc",new byte[32],32768);
        invalid(17,"gb",new byte[32],16384);
        int gbMask=0;for(Multi.Key k:Multi.layout(16))gbMask|=k.mask;
        assert (gbMask&0x0d0d)==0x0d0d:gbMask; // A B L R + SELECT START
        int dmgMask=0;for(Multi.Key k:Multi.layout(17))dmgMask|=k.mask;
        assert (dmgMask&0x010d)==0x010d&& (dmgMask&0x0c00)==0:dmgMask;
        // Layouts dos consoles 12-15 respondem no centro de cada tecla.
        for(int id=12;id<16;id++){
            Multi.Key[] keys=Multi.layout(id);
            assert keys.length>=8;
            for(Multi.Key k:keys)assert Multi.mask(keys,k.x,k.y)==k.mask;
        }
        System.out.println("Disc profiles OK");
    }
}
