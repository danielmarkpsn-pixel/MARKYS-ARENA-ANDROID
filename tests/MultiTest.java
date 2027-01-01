package com.markys.arena;
class MultiTest {
    public static void main(String[] args)throws Exception{
        for(int id:new int[]{0,1,8,9,10}){
            Multi.Key[] keys=Multi.layout(id);
            for(Multi.Key k:keys)assert Multi.mask(keys,k.x,k.y)==k.mask;
            assert Multi.mask(keys,78,368)==96;
            assert Multi.mask(keys,196,265)==0;
            try{Multi.cartridge(id,new byte[23]);throw new AssertionError();}catch(java.io.IOException expected){}
        }
        try{Multi.cartridge(0,null);throw new AssertionError();}catch(java.io.IOException expected){}
        try{Multi.cartridge(8,new byte[100]);throw new AssertionError();}catch(java.io.IOException expected){}
        assert Multi.cartridge(0,new byte[33280]).length==32768;
        byte[] md=new byte[524288];System.arraycopy("SEGA".getBytes("US-ASCII"),0,md,256,4);
        assert Multi.cartridge(8,md)==md;
        assert Multi.cartridge(10,new byte[4096]).length==4096;
        assert Multi.cartridge(9,new byte[32768]).length==32768;
        System.out.println("ARM64 console profiles OK");
    }
}
