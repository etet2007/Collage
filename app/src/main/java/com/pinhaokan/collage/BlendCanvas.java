package com.pinhaokan.collage;
import android.graphics.*;
import com.pinhaokan.collage.core.Layout;
/** Output-coordinate blending shared by thumbnails, zoom tiles and bounded export strips. */
final class BlendCanvas {
 private BlendCanvas(){}
 @SuppressWarnings("deprecation")
 static int begin(Canvas canvas,Layout layout,int source){
  Layout.Cell cell=layout.cells[source];Rect visible=new Rect(cell.left,cell.top,cell.right,cell.bottom);
  if(!visible.intersect(canvas.getClipBounds()))return -1;
  // Keep the mask's clip away from fractional photo edges. A partially covered clip
  // applies DST_IN only partially and leaves a bright row at the incoming top edge.
  RectF bounds=new RectF(visible);Matrix device=canvas.getMatrix(),inverse=new Matrix();
  device.mapRect(bounds);bounds.set((float)Math.floor(bounds.left)-1,(float)Math.floor(bounds.top)-1,(float)Math.ceil(bounds.right)+1,(float)Math.ceil(bounds.bottom)+1);
  if(!device.invert(inverse))return -1;inverse.mapRect(bounds);
  // Bounds remain restricted to the visible source and viewport/strip, never the long output.
  int save=canvas.saveLayer(bounds,null);Paint white=new Paint();white.setColor(Color.WHITE);canvas.drawRect(cell.left,cell.top,cell.right,cell.bottom,white);return save;
 }
 static void end(Canvas canvas,Layout layout,int source,int save){
  if(save<0)return;
  int overlap=layout.overlapBefore(source);
  if(overlap>0){Layout.Cell cell=layout.cells[source];Paint mask=new Paint();mask.setShader(new LinearGradient(0,cell.top,0,cell.top+overlap,Color.TRANSPARENT,Color.BLACK,Shader.TileMode.CLAMP));mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));canvas.drawPaint(mask);}
  canvas.restoreToCount(save);
 }
}
