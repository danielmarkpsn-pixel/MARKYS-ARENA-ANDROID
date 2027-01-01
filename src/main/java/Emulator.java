package com.seleuco.mame4droid;
import java.nio.ByteBuffer;

// Binary callback contract for the unmodified ARM64 JNI library.
public final class Emulator {
 public interface Sink {
  void video(int w,int h,int visibleWidth,int visibleHeight);
  void frame(ByteBuffer b);
  void openAudio(int rate,boolean stereo);
  void pcm(byte[] buffer,int len);
  void closeAudio();
 }
 public static volatile Sink sink;
 public static native void init(String libs,String files);
 public static native void runT();
 public static native void setPadData(int player,long mask);
 public static native void setValue(int key,int index,int value);
 public static native int getValue(int key,int index);
 public static native void setValueStr(int key,int index,String value);
 static void changeVideo(int w,int h,int vw,int vh){sink.video(w,h,vw,vh);}
 static void bitblt(ByteBuffer buffer){sink.frame(buffer);}
 static void initAudio(int rate,boolean stereo){sink.openAudio(rate,stereo);}
 static void writeAudio(byte[] data,int size){sink.pcm(data,size);}
 static void endAudio(){sink.closeAudio();}
 // Only private staged files are opened. Network play and native SAF are disabled.
 static int safOpenFile(String path,String mode){return -1;}
 static int safReadDir(String path,int id){return 0;}
 static String safGetNextDirEntry(int id){return null;}
 static void safCloseDir(int id){}
 static void netplayWarn(String message){}
}
