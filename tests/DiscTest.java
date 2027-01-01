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
        assert !Disc.supported(11,"game.zip")&&Disc.supported(11,"game.NEO");
        assert !Disc.supported(6,"iso")&&!Disc.supported(6,".iso")&&!Disc.supported(6,null);
        invalid(5,"chd",new byte[4],4096);invalid(5,"chd",null,4096);
        assert Disc.supported(6,"game.cso")&&!Disc.supported(5,"game.cue");
        byte[] h=new byte[32];h[0]=-128;h[1]=55;h[2]=18;h[3]=64;
        Disc.validate(2,"z64",h,64L*Disc.MB);invalid(2,"z64",h,65L*Disc.MB);
        System.arraycopy("MComprHD".getBytes("US-ASCII"),0,h,0,8);
        Disc.validate(5,"chd",h,700L*Disc.MB);
        invalid(5,"chd",h,2L*1024*Disc.MB);
        h=new byte[32];h[0]=78;h[1]=69;h[2]=79;h[3]=1;h[6]=16;
        Disc.validate(11,"neo",h,4096+Disc.MB);invalid(11,"neo",h,4096);
        System.out.println("Disc profiles OK");
    }
}
