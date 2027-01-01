package com.markys.arena;
import java.io.*;
import java.nio.*;
import java.util.zip.*;
class FileArtTest {
 static FileArt db(int id)throws Exception{return new FileArt(new FileInputStream("src/main/assets/identify/"+id+".gz"));}
 static ByteArrayInputStream stream(byte[] b){return new ByteArrayInputStream(b);}
 public static void main(String[] args)throws Exception{
  for(int i=0;i<16;i++)assert !db(i).links.isEmpty();
  byte[] b=new byte[1024];
  System.arraycopy("RMCE01".getBytes("US-ASCII"),0,b,0,6);
  ByteBuffer.wrap(b).putInt(24,0x5d1c9ea3);
  FileArt wii=db(4);
  assert wii.identify(4,stream(b)).contains("Mario%20Kart");
  assert wii.gameTdb().endsWith("/US/RMCE01.png");
  b[24]=0;assert wii.identify(4,stream(b))==null;
  assert db(7).identify(7,stream("BOOT2 = cdrom0:/SLUS_200.01".getBytes("US-ASCII"))).contains("Tekken");
  byte[] dc=new byte[128];System.arraycopy("SEGA SEGAKATANA".getBytes(),0,dc,0,15);
  System.arraycopy("51000".getBytes(),0,dc,64,5);assert db(12).identify(12,stream(dc))!=null;
  CRC32 crc=new CRC32();crc.update(b);
  FileArt snes=db(0);
  String key=String.format("%08X",crc.getValue());
  snes.links.put("C"+key,"test.png");
  assert snes.identify(0,stream(b)).equals("test.png");
  byte[] header=new byte[b.length+512];System.arraycopy(b,0,header,512,b.length);
  assert snes.identify(0,stream(header)).equals("test.png");
  FileArt arcade=db(15);arcade.links.put("M"+key,"test.png");
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(ZipOutputStream zip=new ZipOutputStream(bytes)){zip.putNextEntry(new ZipEntry("unknown"));zip.write(b);}
  assert arcade.identify(15,stream(bytes.toByteArray())).equals("test.png");
  assert Disc.supported(12,"x.chd")&&!Disc.supported(12,"x.gdi");
  assert Disc.supported(13,"x.3ds")&&Disc.supported(14,"x.nds");
  assert Disc.supported(15,"set01.zip")&&!Disc.supported(15,"../set.zip");
  System.out.println("16 local indexes, disc IDs, serials, cartridge CRC and ZIP member CRC OK");
 }
}
