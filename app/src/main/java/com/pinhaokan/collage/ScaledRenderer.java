package com.pinhaokan.collage;
import android.content.ContentResolver;
import android.graphics.*;
import com.pinhaokan.collage.core.Layout;
import java.io.*;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;
/** Bounded output strips and overlapping source regions; never allocates the whole output. */
final class ScaledRenderer {
 private static void cancel(AtomicBoolean flag){if(flag.get())throw new CancellationException("已取消导出");}
 static Matrix transform(Exporter.Source s,Layout.Cell cell){
  float[] raw={s.map.sourceX(0,0)+.5f,s.map.sourceY(0,0)+.5f,s.map.sourceX(1,0)+.5f,s.map.sourceY(1,0)+.5f,s.map.sourceX(0,1)+.5f,s.map.sourceY(0,1)+.5f};float[] upright={.5f,.5f,1.5f,.5f,.5f,1.5f};
  Matrix m=new Matrix();m.setPolyToPoly(raw,0,upright,0,3);m.postScale(cell.width()/(float)s.map.width,cell.height()/(float)s.map.height);m.postTranslate(cell.left,cell.top);return m;
 }
 static void write(ContentResolver resolver,List<Exporter.Source> sources,Layout layout,AtomicBoolean canceled,Exporter.Progress progress,JpegWriter jpeg) throws IOException {
  int step=Math.max(1,Math.min(128,1048576/layout.width));Bitmap strip=Bitmap.createBitmap(layout.width,Math.min(step,layout.height),Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(strip);Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);int[] row=new int[layout.width];
  BitmapRegionDecoder[] decoders=new BitmapRegionDecoder[sources.size()];Matrix[] matrices=new Matrix[sources.size()],inverses=new Matrix[sources.size()];
  for(Layout.Cell c:layout.cells){matrices[c.source]=transform(sources.get(c.source),c);inverses[c.source]=new Matrix();matrices[c.source].invert(inverses[c.source]);}
  try {
   for(int top=0;top<layout.height;top+=step){cancel(canceled);int bottom=Math.min(layout.height,top+step);strip.eraseColor(Color.WHITE);
    for(Layout.Cell cell:layout.cells){int i=cell.source;if(cell.bottom<=top){if(decoders[i]!=null){decoders[i].recycle();decoders[i]=null;}continue;}if(cell.top>=bottom)continue;cancel(canceled);Exporter.Source s=sources.get(i);
     if(decoders[i]==null){try(InputStream in=Exporter.openSource(resolver,s.photo)){decoders[i]=BitmapRegionDecoder.newInstance(in,false);}if(decoders[i]==null)throw new IOException("此格式不支持分块读取："+s.photo.name);}
     float shrink=Math.min(cell.width()/(float)s.map.width,cell.height()/(float)s.map.height);int sample=1;while(sample<=32768 && sample*2<=1f/shrink)sample*=2;
     RectF raw=new RectF(cell.left,Math.max(top,cell.top),cell.right,Math.min(bottom,cell.bottom));inverses[i].mapRect(raw);int pad=2*sample;
     // Align sampled tiles to the same pixel lattice so consecutive output strips share filter neighbors.
     Rect region=new Rect(Math.max(0,((int)Math.floor(raw.left)-pad)/sample*sample),Math.max(0,((int)Math.floor(raw.top)-pad)/sample*sample),Math.min(s.rawWidth,((int)Math.ceil(raw.right)+pad+sample-1)/sample*sample),Math.min(s.rawHeight,((int)Math.ceil(raw.bottom)+pad+sample-1)/sample*sample));
     BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=sample;options.inScaled=false;options.inPreferredConfig=Bitmap.Config.ARGB_8888;options.inPreferredColorSpace=ColorSpace.get(ColorSpace.Named.SRGB);
     Bitmap block=decoders[i].decodeRegion(region,options);if(block==null)throw new IOException("照片解码失败："+s.photo.name);
     try{canvas.save();canvas.translate(0,-top);if(!layout.hasBlend())canvas.clipRect(cell.left,cell.top,cell.right,cell.bottom);int layer=layout.hasBlend()?BlendCanvas.begin(canvas,layout,i):-1;canvas.save();canvas.concat(matrices[i]);canvas.drawBitmap(block,null,region,paint);canvas.restore();if(layer>=0)BlendCanvas.end(canvas,layout,i,layer);canvas.restore();}finally{block.recycle();}
    }
    for(int y=0;y<bottom-top;y++){cancel(canceled);strip.getPixels(row,0,layout.width,0,y,layout.width,1);jpeg.row(row);}progress.update((int)((long)bottom*100/layout.height),"正在完整拼接 · "+layout.width+" × "+layout.height);
   }
  }finally{for(BitmapRegionDecoder decoder:decoders)if(decoder!=null)decoder.recycle();strip.recycle();}
 }
}
