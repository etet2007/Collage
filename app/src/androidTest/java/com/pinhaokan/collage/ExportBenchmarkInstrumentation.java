package com.pinhaokan.collage;
import android.app.Instrumentation;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
/** Same deterministic 4K JPEG sources, warmup + median. Deletes every output and fixture. */
public final class ExportBenchmarkInstrumentation extends Instrumentation {
 private Bundle arguments;private final List<Uri> cleanup=new ArrayList<>();
 @Override public void onCreate(Bundle args){super.onCreate(args);arguments=args==null?new Bundle():args;start();}
 private Photo fixture(ContentResolver resolver,int index)throws Exception {
  int w=3840,h=2160;Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);int[] row=new int[w];
  for(int y=0;y<h;y++){for(int x=0;x<w;x++){int n=((x*17+y*31+index*47)^(x*y))&31;int r=(x*180/w+n)&255,g=(y*190/h+n)&255,blue=((x+y)*110/(w+h)+n+45)&255;row[x]=Color.rgb(r,g,blue);}b.setPixels(row,0,w,0,y,w,1);}
  Canvas c=new Canvas(b);Paint p=new Paint();p.setColor(Color.WHITE);p.setTextSize(240);c.drawText("4K EXPORT "+index,250,700,p);
  ContentValues v=new ContentValues();boolean png="png".equals(arguments.getString("format"));v.put("_display_name","benchmark_"+index+(png?".png":".jpg"));v.put("mime_type",png?"image/png":"image/jpeg");v.put("relative_path","Pictures/CollageBenchmark/");Uri uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);cleanup.add(uri);try(OutputStream out=resolver.openOutputStream(uri)){if(!b.compress(png?Bitmap.CompressFormat.PNG:Bitmap.CompressFormat.JPEG,95,out))throw new IOException("fixture JPEG");}finally{b.recycle();}if("6".equals(arguments.getString("exif"))){try(ParcelFileDescriptor fd=resolver.openFileDescriptor(uri,"rw")){androidx.exifinterface.media.ExifInterface exif=new androidx.exifinterface.media.ExifInterface(fd.getFileDescriptor());exif.setAttribute(androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,"6");exif.saveAttributes();}}return new Photo(uri,"benchmark_"+index,"CollageBenchmark","Pictures/CollageBenchmark/",w,h);
 }
 @Override public void onStart(){ContentResolver resolver=getTargetContext().getContentResolver();Bundle result=new Bundle();int code=-1;try{
  List<Photo> sources=Arrays.asList(fixture(resolver,1),fixture(resolver,2));long[] samples=new long[3];
  for(int run=0;run<4;run++){long start=SystemClock.elapsedRealtime();Uri output=Exporter.save(resolver,sources,new AtomicBoolean(),(percent,label)->{});long elapsed=SystemClock.elapsedRealtime()-start;cleanup.add(output);
   try(InputStream in=resolver.openInputStream(output)){BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeStream(in,null,bounds);boolean rotated="6".equals(arguments.getString("exif"));if(bounds.outWidth!=(rotated?2160:3840) || bounds.outHeight!=(rotated?7680:4320))throw new AssertionError("Output lost original dimensions");}
   resolver.delete(output,null,null);cleanup.remove(output);if(run>0)samples[run-1]=elapsed;System.out.println("BENCHMARK "+arguments.getString("label","baseline")+" run="+run+" ms="+elapsed);
  }
  Arrays.sort(samples);result.putLong("median_ms",samples[1]);result.putString("samples_ms",Arrays.toString(samples));result.putString("case","2x3840x2160 "+arguments.getString("format","jpeg")+" EXIF="+arguments.getString("exif","1")+" -> JPEG100/444");String budget=arguments.getString("max_ms");if(budget!=null && samples[1]>Long.parseLong(budget))throw new AssertionError("Export still slow: median "+samples[1]+"ms > "+budget+"ms");
 }catch(Throwable e){code=0;result.putString("failure",e.toString());}finally{for(Uri uri:cleanup)resolver.delete(uri,null,null);}finish(code,result);}
}
