package com.markys.arena;
class RoutesTest {
    public static void main(String[] args)throws Exception{
        java.util.HashSet<String> names=new java.util.HashSet<>();
        java.util.HashSet<Integer> colors=new java.util.HashSet<>();
        for(int i=0;i<19;i++){
            assert names.add(Identity.title[i])&&colors.add(Identity.ink[i]);
            assert new java.io.File("src/main/res/drawable-nodpi/console_"+i+".webp").isFile();
            assert Identity.hasBios(i)==(i==5||i==7||i==8||i==9||i==10||i==11||i==12||i==13||i==14);
            assert Identity.accepts(i,"NEOGEO.ZIP")==(i==11);
            assert Identity.accepts(i,"scph1001.bin")==(i==5||i==7); // tamanho separa: PS1 512KiB, PS2 4MiB
            assert Identity.accepts(i,"SCPH1001.ZIP")==(i==5);
            assert !Identity.accepts(i,"other.zip");
            assert Identity.gpu(i)==(i==3||i==4||i==6||i==7||i==13);
        }
        assert Identity.title[4].equals("Wii");
        assert !Identity.biosKey(5).equals(Identity.biosKey(11));
        assert Disc.supported(3,"game.GCM")&&!Disc.supported(4,"game.gcm");
        assert Disc.supported(4,"game.wbfs")&&!Disc.supported(3,"game.wbfs");
        assert Disc.supported(7,"game.chd")&&Disc.supported(7,"game.cso")&&!Disc.supported(7,"game.zip");
        assert Identity.accepts(7,"SCPH39001.BIN")&&Identity.accepts(7,"ps2_bios.bin")&&!Identity.accepts(7,"jogo.bin")&&!Identity.accepts(7,"SCPH39001.zip");
        boolean l3=false,r3=false;for(Multi.Key k:Multi.layout(7)){l3|=k.mask==16384;r3|=k.mask==32768;}
        assert l3&&r3;

        for(Multi.Key key:Multi.layout(6))assert Multi.mask(Multi.layout(6),key.x,key.y)==key.mask;
        Disc.validate(6,"iso",new byte[32],1800L*Disc.MB);
        Disc.validate(6,"cso",java.util.Arrays.copyOf("CISO0000".getBytes("US-ASCII"),32),8192);
        Disc.validate(6,"pbp",java.util.Arrays.copyOf("\0PBP0000".getBytes("US-ASCII"),32),8192);
        assert Identity.title[16].equals("Game Boy Advance")&&Identity.title[17].equals("Game Boy")&&Identity.title[18].equals("Game Boy Color");
        assert Disc.supported(8,"game.cue")&&Disc.supported(8,"game.chd")&&Disc.supported(9,"game.gg")&&Disc.supported(9,"game.sg");
        assert Disc.supported(13,"game.cci")&&Disc.supported(13,"game.cxi")&&!Disc.supported(13,"game.cia");
        assert Disc.supported(14,"game.dsi")&&Disc.supported(5,"game.cue")&&Disc.supported(0,"game.zip");
        assert Identity.accepts(5,"SCPH5502.BIN")&&Identity.accepts(8,"bios_CD_U.bin")&&Identity.accepts(12,"dc_boot.bin")&&Identity.accepts(13,"aes_keys.txt")&&Identity.accepts(14,"dsi_nand.bin")&&Identity.accepts(9,"bios.gg");
        assert Disc.supported(16,"game.GBA")&&!Disc.supported(16,"game.gb");
        assert Disc.supported(17,"game.gb")&&!Disc.supported(17,"game.gbc");
        assert Disc.supported(18,"game.gbc")&&Disc.supported(18,"game.gb");
        System.out.println("19 routes / PSP and Game Boy formats and buttons OK");
    }
}
