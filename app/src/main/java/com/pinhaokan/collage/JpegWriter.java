package com.pinhaokan.collage;
import java.io.IOException;
/** One-row-at-a-time baseline JPEG, configurable quality and 4:4:4 color sampling. */
final class JpegWriter implements AutoCloseable {
 static {System.loadLibrary("collage_jpeg");}
 private long handle;
 JpegWriter(int fd,int width,int height) throws IOException {this(fd,width,height,100);}
 JpegWriter(int fd,int width,int height,int quality) throws IOException {if(quality<1 || quality>100)throw new IllegalArgumentException("JPEG质量无效");handle=create(fd,width,height,quality);}
 void row(int[] pixels) throws IOException {write(handle,pixels);}
 void finish() throws IOException {complete(handle);}
 public void close(){if(handle!=0){dispose(handle);handle=0;}}
 private static native long create(int fd,int width,int height,int quality) throws IOException;
 private static native void write(long handle,int[] pixels) throws IOException;
 private static native void complete(long handle) throws IOException;
 private static native void dispose(long handle);
}
