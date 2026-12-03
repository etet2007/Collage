package com.pinhaokan.collage.core;
/** Maps upright output pixels back to the unmodified encoded raster. */
public final class Orientation {
 public final int width,height;
 private final int sourceWidth,sourceHeight,exif;
 public Orientation(int w,int h,int o) {
  sourceWidth=w; sourceHeight=h; exif=o;
  width=o>=5 && o<=8 ? h:w; height=o>=5 && o<=8 ? w:h;
 }
 public int sourceX(int x,int y) {
  switch(exif) {
   case 2: case 3: return sourceWidth-1-x;
   case 5: case 6: return y;
   case 7: case 8: return sourceWidth-1-y;
   default: return x;
  }
 }
 public int sourceY(int x,int y) {
  switch(exif) {
   case 3: case 4: return sourceHeight-1-y;
   case 5: case 8: return x;
   case 6: case 7: return sourceHeight-1-x;
   default: return y;
  }
 }
}
