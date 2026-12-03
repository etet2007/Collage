package com.pinhaokan.collage;
import android.content.*;
import android.graphics.*;
import androidx.exifinterface.media.ExifInterface;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import com.pinhaokan.collage.core.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;
final class Exporter {
 interface Progress { void update(int percent,String text); }
 static final class Source {
  final Photo photo; final Orientation map; final int rawWidth,rawHeight;
  Source(Photo p,int w,int h,int exif) {photo=p;rawWidth=w;rawHeight=h;map=new Orientation(w,h,exif);}
 }
 static InputStream openSource(ContentResolver resolver,Photo photo) throws IOException {
  try{InputStream in=resolver.openInputStream(photo.uri);if(in==null)throw new IOException("无法读取原图："+photo.name);return in;}
  catch(FileNotFoundException|SecurityException e){throw new IOException("照片已删除或权限已变更："+photo.name,e);}
 }
 static Source inspect(ContentResolver resolver,Photo p) throws IOException {
  BitmapFactory.Options bounds=new BitmapFactory.Options(); bounds.inJustDecodeBounds=true;
  try(InputStream in=openSource(resolver,p)) {if(in==null) throw new IOException("无法读取："+p.name); BitmapFactory.decodeStream(in,null,bounds);}
  if(bounds.outWidth<=0 || bounds.outHeight<=0) throw new IOException("照片格式无法读取："+p.name);
  int exif=1;
  try(InputStream in=openSource(resolver,p)) {
   try { exif=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,1); }
   catch(IOException ignored) { /* Images without supported EXIF have normal raster orientation. */ }
  }
  Source s=new Source(p,bounds.outWidth,bounds.outHeight,exif); p.width=s.map.width;p.height=s.map.height;
  return s;
 }
 private static List<Source> prepare(ContentResolver resolver,List<Photo> photos,AtomicBoolean canceled) throws IOException {
  List<Source> sources=new ArrayList<>();for(Photo photo:photos){checkCancel(canceled);sources.add(inspect(resolver,photo));}return sources;
 }
 private static Layout geometry(List<Source> sources,Layout.Template template,ExportSize size,int blendPercent) {
  int[][] sizes=new int[sources.size()][2];for(int i=0;i<sources.size();i++){Source source=sources.get(i);sizes[i]=new int[]{source.map.width,source.map.height};}return size.apply(Layout.preview(sizes,template).withBlend(blendPercent));
 }
 private static String timestamp(){return new SimpleDateFormat("yyyyMMdd_HHmmss_SSS",Locale.US).format(new Date());}
 static Uri save(ContentResolver resolver,List<Photo> photos,AtomicBoolean canceled,Progress progress) throws IOException {
  return save(resolver,photos,Layout.Template.STACK,canceled,progress);
 }
 static Uri save(ContentResolver resolver,List<Photo> photos,Layout.Template template,AtomicBoolean canceled,Progress progress) throws IOException {
  return save(resolver,photos,template,ExportSize.FULL,canceled,progress);
 }
 static Uri save(ContentResolver resolver,List<Photo> photos,Layout.Template template,ExportSize size,AtomicBoolean canceled,Progress progress) throws IOException {
  return save(resolver,photos,template,size,0,canceled,progress);
 }
 static Uri save(ContentResolver resolver,List<Photo> photos,Layout.Template template,ExportSize size,int blendPercent,AtomicBoolean canceled,Progress progress) throws IOException {
  return savePrepared(resolver,prepare(resolver,photos,canceled),template,size,blendPercent,canceled,progress,"长图_"+timestamp(),"Pictures/原尺寸长图",true);
 }
 private static Uri savePrepared(ContentResolver resolver,List<Source> sources,Layout.Template template,ExportSize size,int blendPercent,AtomicBoolean canceled,Progress progress,String name,String folder,boolean publishImmediately) throws IOException {
  checkCancel(canceled);Layout layout=geometry(sources,template,size,blendPercent);
  ContentValues values=new ContentValues();
  values.put(MediaStore.Images.Media.DISPLAY_NAME,name+".jpg");
  values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");values.put(MediaStore.Images.Media.RELATIVE_PATH,folder);values.put(MediaStore.Images.Media.IS_PENDING,1);
  Uri target=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
  if(target==null) throw new IOException("无法创建文件，请检查剩余存储空间");
  try {
   try(ParcelFileDescriptor file=resolver.openFileDescriptor(target,"w")) {
    if(file==null) throw new IOException("无法写入相册");
    try(JpegWriter jpeg=new JpegWriter(file.getFd(),layout.width,layout.height,size.quality)) {
     boolean nativeStack=layout.template==Layout.Template.STACK && !layout.hasBlend();
     for(Layout.Cell cell:layout.cells){Source source=sources.get(cell.source);nativeStack &= source.map.width==cell.width() && source.map.height==cell.height();}
     if(nativeStack)writeNative(resolver,sources,layout,canceled,progress,jpeg);
     else ScaledRenderer.write(resolver,sources,layout,canceled,progress,jpeg);
     checkCancel(canceled);jpeg.finish();
    }
   }
   checkCancel(canceled);if(publishImmediately)publish(resolver,target);return target;
  } catch(Throwable failure){cleanup(resolver,target,failure);throw failure;}
 }
 private static void writeNative(ContentResolver resolver,List<Source> sources,Layout layout,AtomicBoolean canceled,Progress progress,JpegWriter jpeg) throws IOException {
     int[] row=new int[layout.width]; long completed=0; int lastProgress=-1;
     for(int index=0;index<sources.size();index++) {
      Source s=sources.get(index); checkCancel(canceled);
      try(InputStream in=openSource(resolver,s.photo)) {
       if(in==null) throw new IOException("照片已无法访问："+s.photo.name);
       @SuppressWarnings("deprecation") BitmapRegionDecoder decoder=BitmapRegionDecoder.newInstance(in,false);
       if(decoder==null) throw new IOException("此格式不支持原尺寸分块读取："+s.photo.name);
       try {
        BitmapFactory.Options options=new BitmapFactory.Options(); options.inSampleSize=1;options.inScaled=false;options.inPreferredConfig=Bitmap.Config.ARGB_8888; options.inPreferredColorSpace=ColorSpace.get(ColorSpace.Named.SRGB);
        // Bound the tile by pixels rather than a fixed number of rows. In particular,
        // 90-degree EXIF images otherwise decode the full encoded height repeatedly.
        int step=Math.max(1,2097152/s.map.width);
        for(int top=0;top<s.map.height;top+=step) {
         checkCancel(canceled); int bottom=Math.min(top+step,s.map.height);
         int x0=s.map.sourceX(0,top),x1=s.map.sourceX(s.map.width-1,bottom-1);
         int y0=s.map.sourceY(0,top),y1=s.map.sourceY(s.map.width-1,bottom-1);
         Rect region=new Rect(Math.min(x0,x1),Math.min(y0,y1),Math.max(x0,x1)+1,Math.max(y0,y1)+1);
         Bitmap block=decoder.decodeRegion(region,options);
         if(block==null) throw new IOException("原图解码失败："+s.photo.name);
         try {
          if(block.getWidth()!=region.width() || block.getHeight()!=region.height()) throw new IOException("解码器返回了缩小的图片，已停止导出");
          int[] pixels=new int[region.width()*region.height()]; block.getPixels(pixels,0,region.width(),0,0,region.width(),region.height());
          int left=(layout.width-s.map.width)/2;
          for(int y=top;y<bottom;y++) {
           checkCancel(canceled); Arrays.fill(row,0xffffffff);
           for(int x=0;x<s.map.width;x++) row[left+x]=pixels[(s.map.sourceY(x,y)-region.top)*region.width()+s.map.sourceX(x,y)-region.left];
           jpeg.row(row);completed++;
          }
         } finally {block.recycle();}
         int percent=(int)(completed*100/layout.height);
         if(percent!=lastProgress) {lastProgress=percent;progress.update(percent,"正在拼接 "+(index+1)+"/"+sources.size()+" · "+layout.width+" × "+layout.height);}
        }
       } finally {decoder.recycle();}
      }
     }
 }
 private static void publish(ContentResolver resolver,Uri target) throws IOException {
  ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.IS_PENDING,0);
  if(resolver.update(target,values,null,null)!=1)throw new IOException("图片保存到相册失败");
 }
 private static void cleanup(ContentResolver resolver,Uri target,Throwable failure) {
  try{resolver.delete(target,null,null);}catch(RuntimeException cleanupError){failure.addSuppressed(cleanupError);}
 }
 static ArrayList<Uri> saveBatch(ContentResolver resolver,List<List<Photo>> groups,AtomicBoolean canceled,Progress progress) throws IOException {
  return saveBatch(resolver,groups,Collections.nCopies(groups.size(),Layout.Template.STACK),canceled,progress);
 }
 static ArrayList<Uri> saveBatch(ContentResolver resolver,List<List<Photo>> groups,List<Layout.Template> templates,AtomicBoolean canceled,Progress progress) throws IOException {
  return saveBatch(resolver,groups,templates,ExportSize.FULL,canceled,progress);
 }
 static ArrayList<Uri> saveBatch(ContentResolver resolver,List<List<Photo>> groups,List<Layout.Template> templates,ExportSize size,AtomicBoolean canceled,Progress progress) throws IOException {
  return saveBatch(resolver,groups,templates,size,Collections.nCopies(groups.size(),0),canceled,progress);
 }
 static ArrayList<Uri> saveBatch(ContentResolver resolver,List<List<Photo>> groups,List<Layout.Template> templates,ExportSize size,List<Integer> blendPercents,AtomicBoolean canceled,Progress progress) throws IOException {
  if(templates.size()!=groups.size() || blendPercents.size()!=groups.size())throw new IllegalArgumentException("组合模板或渐变数量无效");
  for(Integer percent:blendPercents)if(percent==null || percent<0 || percent>30)throw new IllegalArgumentException("渐变宽度应为0至30%");
  if(groups.isEmpty() || groups.size()>9)throw new IllegalArgumentException("请选择1至9个非空组合");
  List<List<Source>> prepared=new ArrayList<>();Set<Uri> used=new HashSet<>();
  progress.update(0,"检查全部原图和组合尺寸…");
  for(List<Photo> group:groups){for(Photo p:group)if(!used.add(p.uri))throw new IllegalArgumentException("一张原片不能同时出现在不同组合中");prepared.add(prepare(resolver,group,canceled));}
  for(int i=0;i<prepared.size();i++)geometry(prepared.get(i),templates.get(i),size,blendPercents.get(i));
  ArrayList<Uri> outputs=new ArrayList<>();String batchName="朋友圈_"+timestamp();
  try {
   for(int i=0;i<prepared.size();i++) {
    checkCancel(canceled);final int index=i;
    Progress groupProgress=(percent,label)->progress.update(Math.min(99,(index*100+percent)/prepared.size()),"正在导出第 "+(index+1)+"/"+prepared.size()+" 张 · "+label);
    Uri uri=savePrepared(resolver,prepared.get(i),templates.get(i),size,blendPercents.get(i),canceled,groupProgress,batchName+String.format(Locale.US,"_%02d",i+1),"Pictures/朋友圈组图",false);outputs.add(uri);
   }
   checkCancel(canceled);
   for(Uri uri:outputs){checkCancel(canceled);publish(resolver,uri);}
   checkCancel(canceled);progress.update(100,"全部 "+outputs.size()+" 张长图已保存");return outputs;
  } catch(Throwable failure){for(Uri uri:outputs)cleanup(resolver,uri,failure);throw failure;}
 }
 private static void checkCancel(AtomicBoolean canceled) {if(canceled.get()) throw new CancellationException("已取消导出");}
}
