package com.pinhaokan.collage;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import com.pinhaokan.collage.core.Layout;

/** Full-screen original-photo viewer. Visible regions are decoded on demand, never a full giant bitmap. */
final class PhotoViewer extends Dialog {
 interface Selection {int index(Photo photo);void toggle(Photo photo);}
 private final Activity activity;private final java.util.List<Photo> photos;private final Selection selection;
 private final LinearLayout content;private final TextView title,hint;private final Button choose,previous,next;
 private final FrameLayout imageArea;private ZoomImage image;private int position;private boolean composed;private String composedTitle;private int blendPercent;private Layout.Template template=Layout.Template.STACK;
 PhotoViewer(Activity activity,java.util.List<Photo> photos,int position,Selection selection){
  super(activity,R.style.AppTheme);this.activity=activity;this.photos=new ArrayList<>(photos);this.position=position;this.selection=selection;
  content=new LinearLayout(activity);content.setOrientation(LinearLayout.VERTICAL);content.setBackgroundColor(Ui.BG);
  content.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets b=Build.VERSION.SDK_INT>=30?i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()):android.graphics.Insets.of(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());v.setPadding(b.left,b.top,b.right,b.bottom);return i;});
  LinearLayout top=new LinearLayout(activity);Button close=Ui.button(activity,"返回",this::dismiss);close.setContentDescription("关闭全屏预览");top.setPadding(Ui.dp(activity,8),Ui.dp(activity,8),Ui.dp(activity,8),Ui.dp(activity,8));top.addView(close,new LinearLayout.LayoutParams(Ui.dp(activity,72),Ui.dp(activity,48)));
  title=new TextView(activity);title.setTextColor(Color.WHITE);title.setTextSize(15);title.setGravity(Gravity.CENTER);top.addView(title,new LinearLayout.LayoutParams(0,-1,1));content.addView(top);
  imageArea=new FrameLayout(activity);content.addView(imageArea,new LinearLayout.LayoutParams(-1,0,1));
  hint=new TextView(activity);hint.setPadding(0,Ui.dp(activity,12),0,Ui.dp(activity,12));hint.setTextColor(Ui.MUTED);hint.setGravity(Gravity.CENTER);hint.setTextSize(12);content.addView(hint);
  LinearLayout zoom=new LinearLayout(activity);zoom.addView(Ui.button(activity,"放大",()->image.zoomIn()),new LinearLayout.LayoutParams(0,Ui.dp(activity,48),1));zoom.addView(Ui.button(activity,"还原",()->image.reset()),new LinearLayout.LayoutParams(0,Ui.dp(activity,48),1));Ui.spaceRow(zoom);zoom.setPadding(Ui.dp(activity,8),0,Ui.dp(activity,8),Ui.dp(activity,8));content.addView(zoom);
  LinearLayout bottom=new LinearLayout(activity);previous=Ui.button(activity,"上一张",()->page(-1));next=Ui.button(activity,"下一张",()->page(1));choose=Ui.button(activity,"选择",()->{selection.toggle(this.photos.get(this.position));updateSelection();});
  bottom.addView(previous,new LinearLayout.LayoutParams(0,Ui.dp(activity,48),1));if(selection!=null)bottom.addView(choose,new LinearLayout.LayoutParams(0,Ui.dp(activity,48),1));bottom.addView(next,new LinearLayout.LayoutParams(0,Ui.dp(activity,48),1));Ui.spaceRow(bottom);bottom.setPadding(Ui.dp(activity,8),0,Ui.dp(activity,8),Ui.dp(activity,8));Ui.style(choose,true);content.addView(bottom);
  setContentView(content);setOnDismissListener(d->{if(image!=null)image.release();});showPhoto();
 }
 PhotoViewer(Activity activity,java.util.List<Photo> photos,String title){this(activity,photos,title,Layout.Template.STACK);}
 PhotoViewer(Activity activity,java.util.List<Photo> photos,String title,Layout.Template template){this(activity,photos,title,template,0);}
 PhotoViewer(Activity activity,java.util.List<Photo> photos,String title,Layout.Template template,int blendPercent){this(activity,photos,0,null);this.blendPercent=blendPercent;this.template=template;composed=true;composedTitle=title;Button back=(Button)((LinearLayout)content.getChildAt(0)).getChildAt(0);back.setText("返回调整");back.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(activity,104),Ui.dp(activity,48)));previous.setVisibility(View.GONE);next.setVisibility(View.GONE);showPhoto();}
 @Override public void show(){super.show();getWindow().setLayout(-1,-1);getWindow().setStatusBarColor(Color.BLACK);getWindow().setNavigationBarColor(Color.BLACK);getWindow().getDecorView().setSystemUiVisibility(0);content.requestApplyInsets();}
 private void page(int delta){int target=position+delta;if(target<0 || target>=photos.size())return;position=target;showPhoto();}
 private void updateSelection(){if(selection!=null){int index=selection.index(photos.get(position));choose.setText(index>=0?"取消选择 · "+(index+1):"选择这张");}}
 private void showPhoto(){if(image!=null)image.release();imageArea.removeAllViews();Photo photo=photos.get(position);title.setText(composed?composedTitle:(position+1)+" / "+photos.size()+"\n"+photo.name);title.setMaxLines(2);previous.setEnabled(position>0);next.setEnabled(position+1<photos.size());updateSelection();hint.setText("正在读取清晰原图…");image=new ZoomImage(activity,composed?photos:Collections.singletonList(photo),composed?template:Layout.Template.STACK,composed?blendPercent:0,delta->page(delta),value->hint.setText(value));imageArea.addView(image,new FrameLayout.LayoutParams(-1,-1));}

 static final class ZoomImage extends View {
  interface Page {void change(int delta);}interface Status {void set(String message);}
  private static final class Layer {BitmapRegionDecoder decoder;Bitmap overview,detail;Rect detailRect;Matrix orientation;int rawWidth,rawHeight;}
  private final java.util.List<Layer> workerLayers=new ArrayList<>();private java.util.List<Layer> layers=Collections.emptyList();
  private final ExecutorService decoderThread=Executors.newSingleThreadExecutor();private final Handler handler=new Handler(Looper.getMainLooper());
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  private final ScaleGestureDetector pinch;private final GestureDetector gestures;private final Page page;private final Status status;
  private Layout composedLayout;private int width,height;private volatile int request;private float scale,fit,tx,ty;private volatile boolean released;private boolean hadPinch;private final Runnable update=this::loadDetail;
  ZoomImage(Context context,java.util.List<Photo> photos,Layout.Template template,Page page,Status status){this(context,photos,template,0,page,status);}
  ZoomImage(Context context,java.util.List<Photo> photos,Layout.Template template,int blendPercent,Page page,Status status){super(context);this.page=page;this.status=status;setContentDescription("图片预览，双指或双击缩放，拖动查看细节");setClickable(true);
   pinch=new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(ScaleGestureDetector d){hadPinch=true;zoom(scale*d.getScaleFactor(),d.getFocusX(),d.getFocusY());return true;}});
   gestures=new GestureDetector(context,new GestureDetector.SimpleOnGestureListener(){@Override public boolean onDown(MotionEvent e){return true;}@Override public boolean onDoubleTap(MotionEvent e){zoom(scale>fit*1.1f?fit:Math.min(maxScale(),fit*3),e.getX(),e.getY());return true;}@Override public boolean onScroll(MotionEvent a,MotionEvent b,float dx,float dy){if(!pinch.isInProgress() && scale>fit*1.01f){tx-=dx;ty-=dy;constrain();changed();}return true;}@Override public boolean onFling(MotionEvent a,MotionEvent b,float vx,float vy){if(!hadPinch && scale<=fit*1.01f && Math.abs(vx)>600 && Math.abs(vx)>Math.abs(vy)*1.5f)page.change(vx<0?1:-1);return true;}});
   decoderThread.execute(()->{try{
    java.util.List<Exporter.Source> sources=new ArrayList<>();int[][] sizes=new int[photos.size()][2];for(int i=0;i<photos.size();i++){Exporter.Source source=Exporter.inspect(context.getContentResolver(),photos.get(i));sources.add(source);sizes[i]=new int[]{source.map.width,source.map.height};}
    Layout layout=Layout.preview(sizes,template).withBlend(blendPercent);final int outputWidth=layout.width,outputHeight=layout.height;int index=0;
    for(Exporter.Source source:sources){if(released)return;Layer layer=new Layer();workerLayers.add(layer);layer.rawWidth=source.rawWidth;layer.rawHeight=source.rawHeight;
     // Three non-collinear pixel centers handle every EXIF orientation, including 1px-wide sources.
     float[] encoded={source.map.sourceX(0,0)+0.5f,source.map.sourceY(0,0)+0.5f,source.map.sourceX(1,0)+0.5f,source.map.sourceY(1,0)+0.5f,source.map.sourceX(0,1)+0.5f,source.map.sourceY(0,1)+0.5f};float[] upright={0.5f,0.5f,1.5f,0.5f,0.5f,1.5f};layer.orientation=new Matrix();layer.orientation.setPolyToPoly(encoded,0,upright,0,3);Layout.Cell cell=layout.cells[index++];layer.orientation.postScale(cell.width()/(float)source.map.width,cell.height()/(float)source.map.height);layer.orientation.postTranslate(cell.left,cell.top);
     try(InputStream in=context.getContentResolver().openInputStream(source.photo.uri)){layer.decoder=BitmapRegionDecoder.newInstance(in,false);}
     if(layer.decoder==null)throw new IOException("图片格式不支持分块放大");BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=1;int budget=Math.max(16384,1500000/photos.size());while((long)(layer.rawWidth/options.inSampleSize)*(layer.rawHeight/options.inSampleSize)>budget || Math.max(layer.rawWidth,layer.rawHeight)/options.inSampleSize>2048)options.inSampleSize*=2;
     layer.overview=layer.decoder.decodeRegion(new Rect(0,0,layer.rawWidth,layer.rawHeight),options);if(layer.overview==null)throw new IOException("无法解码图片");layer.overview=opaqueDetail(layer.overview);
    }
    handler.post(()->{if(released)return;layers=new ArrayList<>(workerLayers);composedLayout=layout;width=outputWidth;height=outputHeight;reset();status.set(width+" × "+height+" · 双指/双击缩放 · 拖动查看细节");});
   }catch(Exception|OutOfMemoryError e){handler.post(()->{if(!released)status.set("无法加载清晰图片，请返回重试："+(e.getMessage()==null?"内存不足":e.getMessage()));});}});
  }
  @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){if(width>0)reset();}
  float maxScale(){return Math.max(1,fit*8);}
  void reset(){if(width==0 || getWidth()==0 || getHeight()==0)return;fit=Math.min((float)getWidth()/width,(float)getHeight()/height);scale=fit;tx=(getWidth()-width*scale)/2;ty=(getHeight()-height*scale)/2;changed();}
  void zoomIn(){if(width>0)zoom(Math.min(maxScale(),Math.max(fit*2,scale*2)),getWidth()/2f,getHeight()/2f);}
  private void zoom(float target,float x,float y){if(fit<=0)return;float next=Math.max(fit,Math.min(maxScale(),target));float ratio=next/scale;tx=x-(x-tx)*ratio;ty=y-(y-ty)*ratio;scale=next;constrain();changed();}
  private void constrain(){float w=width*scale,h=height*scale;tx=w<=getWidth()?(getWidth()-w)/2:Math.min(0,Math.max(getWidth()-w,tx));ty=h<=getHeight()?(getHeight()-h)/2:Math.min(0,Math.max(getHeight()-h,ty));}
  private void changed(){invalidate();request++;handler.removeCallbacks(update);handler.postDelayed(update,120);}
  private Matrix transform(Layer layer){Matrix matrix=new Matrix(layer.orientation);matrix.postScale(scale,scale);matrix.postTranslate(tx,ty);return matrix;}
  @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);if(layers.isEmpty())return;paint.setColor(Color.WHITE);canvas.drawRect(tx,ty,tx+width*scale,ty+height*scale,paint);canvas.save();canvas.translate(tx,ty);canvas.scale(scale,scale);int index=0;for(Layer layer:layers){int source=index++;int blend=composedLayout.hasBlend()?BlendCanvas.begin(canvas,composedLayout,source):-1;if(composedLayout.hasBlend() && blend<0)continue;canvas.save();canvas.concat(layer.orientation);canvas.drawBitmap(layer.overview,null,new Rect(0,0,layer.rawWidth,layer.rawHeight),paint);if(layer.detail!=null)canvas.drawBitmap(layer.detail,null,layer.detailRect,paint);canvas.restore();if(blend>=0)BlendCanvas.end(canvas,composedLayout,source,blend);}canvas.restore();}
  private void loadDetail(){if(released || layers.isEmpty())return;
   for(Layer layer:layers){Matrix inverse=new Matrix();if(!transform(layer).invert(inverse))continue;RectF visible=new RectF(0,0,getWidth(),getHeight());inverse.mapRect(visible);Rect region=new Rect(Math.max(0,(int)Math.floor(visible.left)),Math.max(0,(int)Math.floor(visible.top)),Math.min(layer.rawWidth,(int)Math.ceil(visible.right)),Math.min(layer.rawHeight,(int)Math.ceil(visible.bottom)));if(region.isEmpty()){if(layer.detail!=null){layer.detail.recycle();layer.detail=null;}continue;}
    float[] matrixValues=new float[9];transform(layer).getValues(matrixValues);float effectiveScale=(float)Math.hypot(matrixValues[Matrix.MSCALE_X],matrixValues[Matrix.MSKEW_Y]);int sample=1;while(sample*2<=1f/effectiveScale)sample*=2;while((long)Math.max(1,region.width()/sample)*Math.max(1,region.height()/sample)>3000000)sample*=2;final int sampling=sample,token=request;
    decoderThread.execute(()->{if(released || token!=request || layer.decoder==null)return;try{BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=sampling;options.inMutable=true;Bitmap decoded=layer.decoder.decodeRegion(region,options);if(decoded==null)return;Bitmap bitmap=opaqueDetail(decoded);handler.post(()->{if(released || token!=request){bitmap.recycle();return;}Bitmap old=layer.detail;layer.detail=bitmap;layer.detailRect=region;invalidate();if(old!=null)old.recycle();});}catch(Exception|OutOfMemoryError e){handler.post(()->{if(!released && token==request)status.set("细节加载失败，可还原后重试");});}});
   }
  }
  // Composite alpha once in the tile, rather than painting an antialiased white
  // rectangle under it. That rectangle leaked bright hairlines along moving tile edges.
  private static Bitmap opaqueDetail(Bitmap decoded){
   if(!decoded.hasAlpha())return decoded;
   if(decoded.isMutable()){
    try{new Canvas(decoded).drawColor(Color.WHITE,PorterDuff.Mode.DST_OVER);decoded.setHasAlpha(false);return decoded;}catch(RuntimeException|OutOfMemoryError error){decoded.recycle();throw error;}
   }
   Bitmap opaque=null;try{opaque=Bitmap.createBitmap(decoded.getWidth(),decoded.getHeight(),Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(opaque);canvas.drawColor(Color.WHITE);canvas.drawBitmap(decoded,0,0,null);opaque.setHasAlpha(false);return opaque;}catch(RuntimeException|OutOfMemoryError error){if(opaque!=null)opaque.recycle();throw error;}finally{decoded.recycle();}
  }
  @Override public boolean onTouchEvent(MotionEvent event){if(event.getActionMasked()==MotionEvent.ACTION_DOWN)hadPinch=false;pinch.onTouchEvent(event);gestures.onTouchEvent(event);if(event.getActionMasked()==MotionEvent.ACTION_UP)performClick();return true;}
  @Override public boolean performClick(){super.performClick();return true;}
  void release(){if(released)return;released=true;handler.removeCallbacks(update);java.util.List<Layer> displayed=layers;layers=Collections.emptyList();for(Layer layer:displayed){if(layer.detail!=null){layer.detail.recycle();layer.detail=null;}}decoderThread.execute(()->{for(Layer layer:workerLayers){if(layer.overview!=null){layer.overview.recycle();layer.overview=null;}if(layer.decoder!=null){layer.decoder.recycle();layer.decoder=null;}}workerLayers.clear();});decoderThread.shutdown();}
  @Override protected void onDetachedFromWindow(){release();super.onDetachedFromWindow();}
 }
}
