package com.markys.arena;
class CartridgeTest {
    public static void main(String[] args){
        byte[] data=new byte[16+16384];
        assert !Cartridge.valid(null);
        assert !Cartridge.valid(data);
        data[0]=78;data[1]=69;data[2]=83;data[3]=26;data[4]=1;
        assert Cartridge.valid(data);
        data[5]=1;assert !Cartridge.valid(data);data[5]=0;
        data[6]=4;assert !Cartridge.valid(data);
        assert Cartridge.buttons(87,205)==64;
        assert Cartridge.buttons(325,86)==144;
        assert Cartridge.buttons(550,255)==1;
        assert Cartridge.buttons(701,165)==256;
        assert Cartridge.buttons(300,450)==4;
        assert Cartridge.buttons(500,450)==8;
        assert Cartridge.buttons(206,205)==0;
        System.out.println("NES: header and controls OK");
    }
}
