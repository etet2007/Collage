package com.pinhaokan.collage;
import android.content.Context;
import android.graphics.Canvas;
import android.view.*;
import android.widget.ImageView;
import com.pinhaokan.collage.core.Layout;
import java.util.*;
/** Thumbnail geometry uses the exact same rounded boundaries as the exported image. */
final class CollagePreview extends ViewGroup {
 interface Thumbnails {void load(Photo photo,ImageView target,int size);}
 private Layout layout;private final int maxHeight;
 CollagePreview(Context context,List<Photo> photos,Layout layout,int maxHeight,Thumbnails thumbnails){
  super(context);this.layout=layout;this.maxHeight=maxHeight;setBackgroundColor(android.graphics.Color.WHITE);
  for(Photo p:photos){ImageView image=new ImageView(context);image.setScaleType(ImageView.ScaleType.FIT_XY);image.setContentDescription(p.name+"的完整缩略图");addView(image);thumbnails.load(p,image,720);}
 }
 void updateLayout(Layout layout){this.layout=layout;requestLayout();invalidate();}
 static int[][] sizes(List<Photo> photos){int[][] sizes=new int[photos.size()][2];for(int i=0;i<photos.size();i++){Photo p=photos.get(i);sizes[i]=new int[]{p.width,p.height};}return sizes;}
 private int x(int value){return (int)Math.round(value*(double)getMeasuredWidth()/layout.width);}
 private int y(int value){return (int)Math.round(value*(double)getMeasuredHeight()/layout.height);}
 @Override protected void dispatchDraw(Canvas canvas){
  if(!layout.hasBlend()){super.dispatchDraw(canvas);return;}
  canvas.save();canvas.scale(getWidth()/(float)layout.width,getHeight()/(float)layout.height);
  for(Layout.Cell c:layout.cells){int save=BlendCanvas.begin(canvas,layout,c.source);if(save<0)continue;
   // Child geometry is measured in preview pixels. Draw it in output coordinates.
   canvas.save();canvas.translate(c.left,c.top);canvas.scale(c.width()/(float)getChildAt(c.source).getWidth(),c.height()/(float)getChildAt(c.source).getHeight());getChildAt(c.source).draw(canvas);canvas.restore();BlendCanvas.end(canvas,layout,c.source,save);
  }canvas.restore();
 }
 @Override protected void onMeasure(int widthSpec,int heightSpec){int width=Math.max(1,MeasureSpec.getSize(widthSpec));double scale=width/(double)layout.width;if(maxHeight>0)scale=Math.min(scale,maxHeight/(double)layout.height);setMeasuredDimension(Math.max(1,(int)Math.round(layout.width*scale)),Math.max(1,(int)Math.round(layout.height*scale)));for(Layout.Cell c:layout.cells)getChildAt(c.source).measure(MeasureSpec.makeMeasureSpec(Math.max(1,x(c.right)-x(c.left)),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(Math.max(1,y(c.bottom)-y(c.top)),MeasureSpec.EXACTLY));}
 @Override protected void onLayout(boolean changed,int l,int t,int r,int b){for(Layout.Cell c:layout.cells)getChildAt(c.source).layout(x(c.left),y(c.top),x(c.right),y(c.bottom));}
}
