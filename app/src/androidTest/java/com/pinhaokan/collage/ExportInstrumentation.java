package com.pinhaokan.collage;
import android.app.Instrumentation;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
/** Runs against the real Android decoder and real MediaStore, without mocks. */
public final class ExportInstrumentation extends Instrumentation {
 private final List<Uri> created=new ArrayList<>();
 private ContentResolver resolver;
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 private void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 private Uri insert(String name,String mime,byte[] data) throws IOException {
  ContentValues v=new ContentValues();v.put("_display_name",name);v.put("mime_type",mime);v.put("relative_path","Pictures/CollageTest");
  Uri uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);if(uri==null)throw new IOException("insert");created.add(uri);
  try(OutputStream out=resolver.openOutputStream(uri)){out.write(data);}return uri;
 }
 private Photo png(String name,int width,int height,int color) throws IOException {
  Bitmap b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);b.eraseColor(color);
  ByteArrayOutputStream data=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.PNG,100,data);b.recycle();
  Uri uri=insert(name,"image/png",data.toByteArray());return new Photo(uri,name,"CollageTest","Pictures/CollageTest/",width,height);
 }
 private void near(int actual,int expected,String message) {
  for(int shift:new int[]{16,8,0})check(Math.abs(((actual>>>shift)&255)-((expected>>>shift)&255))<=4,message+": "+Integer.toHexString(actual)+" != "+Integer.toHexString(expected));
 }
 private void jpegContract(Uri uri) throws IOException {jpegContract(uri,true);}
 private void jpegContract(Uri uri,boolean full) throws IOException {
  check("image/jpeg".equals(resolver.getType(uri)),"Expected JPEG MIME instead of PNG");
  try(InputStream in=resolver.openInputStream(uri)) {
   DataInputStream d=new DataInputStream(in);check(d.readUnsignedShort()==0xffd8,"JPEG signature");boolean quant=false,frame=false;
   while(true) {
    int prefix=d.readUnsignedByte();check(prefix==255,"JPEG marker prefix");int marker;do{marker=d.readUnsignedByte();}while(marker==255);
    if(marker==0xda)break;
    int length=d.readUnsignedShort()-2;byte[] payload=new byte[length];d.readFully(payload);
    if(marker==0xdb) {int i=0;while(i<length){check((payload[i++]&0xf0)==0,"8-bit quantization");for(int j=0;j<64;j++){int q=payload[i++]&255;if(full)check(q==1,"Quality 100 quantization");else if(j==0)check(q==3,"Quality 90 quantization");}}quant=true;}
    if(marker==0xc0){check(payload[5]==3,"RGB JPEG components");for(int i=0;i<3;i++)check((payload[7+i*3]&255)==0x11,"No chroma subsampling");frame=true;}
   }
   check(quant && frame,"Baseline quality-100 JPEG headers");
  }
 }
 private Bitmap read(Uri uri) throws IOException {try(InputStream in=resolver.openInputStream(uri)){return BitmapFactory.decodeStream(in);}}
 private android.view.View described(android.view.View v,String description) {
  if(description.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()))return v;
  if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++){android.view.View found=described(g.getChildAt(i),description);if(found!=null)return found;}}
  return null;
 }
 private android.view.accessibility.AccessibilityNodeInfo textNode(android.view.accessibility.AccessibilityNodeInfo node,String text) {
  if(node==null)return null;if(text.contentEquals(node.getText()==null?"":node.getText()))return node;
  for(int i=0;i<node.getChildCount();i++){android.view.accessibility.AccessibilityNodeInfo found=textNode(node.getChild(i),text);if(found!=null)return found;}return null;
 }
 private android.view.accessibility.AccessibilityNodeInfo visibleText(String text) {
  for(int i=0;i<30;i++){android.view.accessibility.AccessibilityNodeInfo node=textNode(getUiAutomation().getRootInActiveWindow(),text);if(node!=null)return node;android.os.SystemClock.sleep(100);}return null;
 }
 private void clickDialog(String text) {
  waitForIdleSync();android.view.accessibility.AccessibilityNodeInfo node=visibleText(text);check(node!=null,"Visible dialog control: "+text);check(node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK),"Click dialog control: "+text);waitForIdleSync();
 }
 private void editorPreview(Photo a,Photo b) {
  android.app.Activity activity=startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));waitForIdleSync();
  com.pinhaokan.collage.core.MomentsPlan plan=new com.pinhaokan.collage.core.MomentsPlan(Arrays.asList(a.uri.toString(),b.uri.toString()),2);
  MomentsEditor[] current=new MomentsEditor[1];
  try {runOnMainSync(()->{
   MomentsEditor editor=new MomentsEditor(activity,Arrays.asList(a,b),plan,()->{},()->{},(p,v,size)->{
    try{v.setImageBitmap(resolver.loadThumbnail(p.uri,new android.util.Size(size,size),null));}catch(IOException e){throw new RuntimeException(e);}
   });
   int width=900;editor.measure(android.view.View.MeasureSpec.makeMeasureSpec(width,1073741824),android.view.View.MeasureSpec.makeMeasureSpec(1800,1073741824));editor.layout(0,0,width,1800);
   android.view.View preview=described(editor,"组合 1 成品预览");check(preview!=null,"Group must show composed preview");
   Bitmap bitmap=Bitmap.createBitmap(preview.getWidth(),preview.getHeight(),Bitmap.Config.ARGB_8888);preview.draw(new Canvas(bitmap));
   near(bitmap.getPixel(bitmap.getWidth()/2,bitmap.getHeight()/5),0xff336699,"Preview first source");
   near(bitmap.getPixel(1,bitmap.getHeight()*4/5),0xffcc9944,"Preview fills both edges");
   near(bitmap.getPixel(bitmap.getWidth()/2,bitmap.getHeight()*4/5),0xffcc9944,"Preview source order");bitmap.recycle();
   check(described(editor,"移动 wide.png 到其他组合")!=null,"Photo has direct move action");
   current[0]=editor;activity.setContentView(editor);preview.performClick();
  });
  check(visibleText("组合 1 · 成品预览")!=null,"Tap opens large composed preview");clickDialog("返回调整");
  runOnMainSync(()->described(current[0],"移动 wide.png 到其他组合").performClick());clickDialog("组合 9 · 0 张");
  check(plan.group(8).equals(Collections.singletonList(a.uri.toString())) && plan.group(0).equals(Collections.singletonList(b.uri.toString())),"Direct move into empty group retains both photos");
  }finally{runOnMainSync(activity::finish);}
 }
 private Photo marked(String name,int w,int h) throws IOException {
  Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);b.eraseColor(0xff336699);Canvas c=new Canvas(b);Paint p=new Paint();p.setColor(0xffcc4422);c.drawRect(0,0,w/5f,h,p);p.setColor(0xff22aa55);c.drawRect(w*4/5f,0,w,h,p);p.setColor(0xff7744aa);c.drawRect(w/5f,0,w*4/5f,h/5f,p);p.setColor(0xffddaa22);c.drawRect(w/5f,h*4/5f,w*4/5f,h,p);
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.PNG,100,bytes);b.recycle();Uri uri=insert(name,"image/png",bytes.toByteArray());return new Photo(uri,name,"CollageTest","Pictures/CollageTest/",w,h);
 }
 private void templateExports() throws IOException {
  Photo a=marked("template_3_2.png",1500,1000),b=marked("template_16_9.png",1600,900),p=marked("template_portrait.png",800,1200);List<Photo> items=Arrays.asList(a,b,p);
  for(com.pinhaokan.collage.core.Layout.Template template:com.pinhaokan.collage.core.Layout.available(CollagePreview.sizes(items))){
   com.pinhaokan.collage.core.Layout layout=com.pinhaokan.collage.core.Layout.of(CollagePreview.sizes(items),template);Uri uri=Exporter.save(resolver,items,template,new AtomicBoolean(),(percent,label)->{});created.add(uri);jpegContract(uri);Bitmap actual=read(uri);check(actual.getWidth()==layout.width && actual.getHeight()==layout.height,"Template output dimensions");
   for(com.pinhaokan.collage.core.Layout.Cell cell:layout.cells){near(actual.getPixel(cell.left+3,cell.top+cell.height()/2),0xffcc4422,"Left source edge retained "+template);near(actual.getPixel(cell.right-4,cell.top+cell.height()/2),0xff22aa55,"Right source edge retained "+template);near(actual.getPixel(cell.left+cell.width()/2,cell.top+3),0xff7744aa,"Top source edge retained");near(actual.getPixel(cell.left+cell.width()/2,cell.bottom-4),0xffddaa22,"Bottom source edge retained");
    for(int y=cell.top+128;y<cell.bottom-4;y+=128)near(actual.getPixel(cell.left+4,y),0xffcc4422,"Output strip has no white seam");
   }
   actual.recycle();
  }
  Photo second=marked("template_portrait2.png",600,900);Uri paired=Exporter.save(resolver,Arrays.asList(p,second,a),com.pinhaokan.collage.core.Layout.Template.PAIRS,new AtomicBoolean(),(percent,label)->{});created.add(paired);Bitmap pair=read(paired);check(pair.getWidth()==1200,"Paired portraits use available source height");near(pair.getPixel(3,100),0xffcc4422,"Pair starts at left edge");near(pair.getPixel(pair.getWidth()-4,100),0xff22aa55,"Pair ends at right edge");pair.recycle();
  Photo third=marked("template_portrait3.png",800,1200);List<List<Photo>> mixed=Arrays.asList(items,Arrays.asList(second,third));List<com.pinhaokan.collage.core.Layout.Template> templates=Arrays.asList(com.pinhaokan.collage.core.Layout.Template.LEFT,com.pinhaokan.collage.core.Layout.Template.PAIRS);ArrayList<Uri> batch=Exporter.saveBatch(resolver,mixed,templates,new AtomicBoolean(),(percent,label)->{});created.addAll(batch);for(int i=0;i<batch.size();i++){Bitmap frame=read(batch.get(i));com.pinhaokan.collage.core.Layout expected=com.pinhaokan.collage.core.Layout.of(CollagePreview.sizes(mixed.get(i)),templates.get(i));check(frame.getWidth()==expected.width && frame.getHeight()==expected.height,"Batch uses each chosen template");frame.recycle();}
  gradientSeams();
  int before=countOutputs();AtomicBoolean flag=new AtomicBoolean();try{Exporter.save(resolver,items,com.pinhaokan.collage.core.Layout.Template.LEFT,flag,(percent,label)->flag.set(true));throw new AssertionError("Scaled cancel ignored");}catch(java.util.concurrent.CancellationException expected){}check(countOutputs()==before,"Canceled scaled output cleanup");
  // Exercise every EXIF transform through the scaled path, comparing quadrant colors to source coordinates.
  for(int exif=1;exif<=8;exif++){
   Bitmap raw=Bitmap.createBitmap(80,120,Bitmap.Config.ARGB_8888);for(int y=0;y<120;y++)for(int x=0;x<80;x++)raw.setPixel(x,y,(x<40?(y<60?0xffcc4422:0xff22aa55):(y<60?0xff7744aa:0xffddaa22)));
   File f=new File(getTargetContext().getCacheDir(),"scaled-exif.jpg");try(OutputStream out=new FileOutputStream(f)){raw.compress(Bitmap.CompressFormat.JPEG,100,out);}androidx.exifinterface.media.ExifInterface metadata=new androidx.exifinterface.media.ExifInterface(f);metadata.setAttribute(androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,String.valueOf(exif));metadata.saveAttributes();byte[] bytes;try(InputStream in=new FileInputStream(f)){bytes=in.readAllBytes();}check(f.delete(),"EXIF temporary cleanup");Uri original=insert("scaled_exif_"+exif+".jpg","image/jpeg",bytes);Photo photo=new Photo(original,"scaled EXIF","CollageTest","",80,120);Exporter.Source source=Exporter.inspect(resolver,photo);Photo narrow=png("exif_partner.png",source.map.width/2,20,0xff112233);List<Photo> both=Arrays.asList(photo,narrow);com.pinhaokan.collage.core.Layout layout=com.pinhaokan.collage.core.Layout.of(CollagePreview.sizes(both));Uri result=Exporter.save(resolver,both,new AtomicBoolean(),(percent,label)->{});created.add(result);Bitmap actual=read(result);
   com.pinhaokan.collage.core.Layout.Cell cell=layout.cells[0];for(int y:new int[]{cell.height()/4,cell.height()*3/4})for(int x:new int[]{cell.width()/4,cell.width()*3/4})near(actual.getPixel(x,y),raw.getPixel(source.map.sourceX(x*2,y*2),source.map.sourceY(x*2,y*2)),"Scaled EXIF "+exif);actual.recycle();raw.recycle();
  }
 }
 private void gradientSeams() throws IOException {
  Bitmap b=Bitmap.createBitmap(1025,2051,Bitmap.Config.ARGB_8888);for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++)b.setPixel(x,y,Color.rgb(30+x*150/1025,30+y*180/2051,60+(x+y)*100/3076));ByteArrayOutputStream bytes=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.PNG,100,bytes);Uri source=insert("gradient.png","image/png",bytes.toByteArray());Photo p=new Photo(source,"gradient","test","",1025,2051),q=png("gradient_partner.png",256,100,0xff112233);Uri uri=Exporter.save(resolver,Arrays.asList(p,q),new AtomicBoolean(),(percent,label)->{});created.add(uri);Bitmap actual=read(uri);com.pinhaokan.collage.core.Layout layout=com.pinhaokan.collage.core.Layout.of(CollagePreview.sizes(Arrays.asList(p,q)));com.pinhaokan.collage.core.Layout.Cell cell=layout.cells[0];Bitmap expected=Bitmap.createBitmap(cell.width(),cell.height(),Bitmap.Config.ARGB_8888);new Canvas(expected).drawBitmap(b,null,new Rect(0,0,expected.getWidth(),expected.getHeight()),new Paint(Paint.FILTER_BITMAP_FLAG));for(int y=124;y<cell.height()-5;y+=128)for(int dy=0;dy<9;dy++)for(int x:new int[]{4,128,250})near(actual.getPixel(x,y+dy),expected.getPixel(x,y+dy),"Gradient continuous across sampled tile boundary");b.recycle();expected.recycle();actual.recycle();
 }
 private void compressedExports() throws Exception {
  for(int[] dims:new int[][]{{800,2561},{1,4000}}){Photo edge=png("share_rounding_"+dims[0]+".png",dims[0],dims[1],0xff336699);Uri output=Exporter.save(resolver,Collections.singletonList(edge),com.pinhaokan.collage.core.Layout.Template.STACK,com.pinhaokan.collage.core.ExportSize.SHARE,new AtomicBoolean(),(p,t)->{});created.add(output);Bitmap image=read(output);check(image.getWidth()==dims[0] && image.getHeight()==2560,"Compressed height with unchanged rounded width");image.recycle();}

  Photo a=png("share_large_a.png",4000,3000,0xff336699),b=png("share_large_b.png",4000,3000,0xffcc9944);
  Uri uri=Exporter.save(resolver,Arrays.asList(a,b),com.pinhaokan.collage.core.Layout.Template.STACK,com.pinhaokan.collage.core.ExportSize.SHARE,new AtomicBoolean(),(p,t)->{});created.add(uri);jpegContract(uri,false);
  Bitmap image=read(uri);check(image.getWidth()==1707 && image.getHeight()==2560,"Sharing longest edge and aspect ratio");near(image.getPixel(0,1279),0xff336699,"Compressed first edge");near(image.getPixel(1706,1280),0xffcc9944,"Compressed shared boundary");near(image.getPixel(1706,2559),0xffcc9944,"Compressed bottom edge");image.recycle();
  Photo portrait=png("share_portrait.png",3000,4000,0xff557733);List<Photo> trio=Arrays.asList(a,b,portrait);com.pinhaokan.collage.core.Layout expectedLayout=com.pinhaokan.collage.core.ExportSize.SHARE.apply(com.pinhaokan.collage.core.Layout.preview(CollagePreview.sizes(trio),com.pinhaokan.collage.core.Layout.Template.LEFT));Uri side=Exporter.save(resolver,trio,com.pinhaokan.collage.core.Layout.Template.LEFT,com.pinhaokan.collage.core.ExportSize.SHARE,new AtomicBoolean(),(p,t)->{});created.add(side);jpegContract(side,false);Bitmap sideImage=read(side);check(sideImage.getWidth()==expectedLayout.width && sideImage.getHeight()==expectedLayout.height,"Compressed side template size");int[] colors={0xff336699,0xffcc9944,0xff557733};for(com.pinhaokan.collage.core.Layout.Cell cell:expectedLayout.cells)near(sideImage.getPixel((cell.left+cell.right)/2,(cell.top+cell.bottom)/2),colors[cell.source],"Compressed side template source order");sideImage.recycle();
  int before=countOutputs();AtomicBoolean canceled=new AtomicBoolean();try{Exporter.saveBatch(resolver,Arrays.asList(Collections.singletonList(a),Collections.singletonList(b)),Arrays.asList(com.pinhaokan.collage.core.Layout.Template.STACK,com.pinhaokan.collage.core.Layout.Template.STACK),com.pinhaokan.collage.core.ExportSize.SHARE,canceled,(p,t)->{if(p>=50)canceled.set(true);});throw new AssertionError("Compressed batch cancellation ignored");}catch(java.util.concurrent.CancellationException expected){}check(countOutputs()==before,"Compressed batch cancellation cleanup");
  exportOptionsUi(a,b);
 }
 private android.view.View optionView(String text){for(android.view.View window:android.view.inspector.WindowInspector.getGlobalWindowViews()){android.view.View found=optionView(window,text);if(found!=null && found.isShown())return found;}return null;}
 private android.view.View optionView(android.view.View v,String text){if(v instanceof android.widget.TextView && ((android.widget.TextView)v).getText().toString().startsWith(text))return v;if(v instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)v;for(int i=0;i<group.getChildCount();i++){android.view.View found=optionView(group.getChildAt(i),text);if(found!=null)return found;}}return null;}
 private void optionClick(String text){runOnMainSync(()->{android.view.View view=optionView(text);check(view!=null,"Export option control "+text);if(!view.performClick()){android.view.View parent=(android.view.View)view.getParent();while(!(parent instanceof android.widget.AdapterView))parent=(android.view.View)parent.getParent();android.widget.AdapterView<?> list=(android.widget.AdapterView<?>)parent;check(list.performItemClick(view,list.getPositionForView(view),0),"Option selection");}});waitForIdleSync();}
 private void openOptions(android.app.Activity activity,List<List<Photo>> groups,boolean batch)throws Exception{java.lang.reflect.Method start=MainActivity.class.getDeclaredMethod("startExport",List.class,boolean.class,List.class);start.setAccessible(true);Throwable[] failure={null};runOnMainSync(()->{try{start.invoke(activity,groups,batch,Collections.nCopies(groups.size(),com.pinhaokan.collage.core.Layout.Template.STACK));}catch(Throwable e){failure[0]=e;}});if(failure[0]!=null)throw new AssertionError(failure[0]);waitForIdleSync();}
 private void exportOptionsUi(Photo a,Photo b)throws Exception {
  android.content.SharedPreferences prefs=getTargetContext().getSharedPreferences("session",0);String old=prefs.getString("export_size",null);android.app.Activity activity=startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));android.os.SystemClock.sleep(1000);waitForIdleSync();
  try{
   prefs.edit().remove("export_size").commit();List<List<Photo>> single=Collections.singletonList(Arrays.asList(a,b));openOptions(activity,single,false);check(((android.widget.CheckedTextView)optionView("保持当前分辨率")).isChecked(),"First export defaults to full resolution");check(optionView("压缩分享版")!=null,"Single export offers compression");int before=countOutputs();optionClick("压缩分享版");optionClick("取消");check(!prefs.contains("export_size") && countOutputs()==before,"Canceled size dialog must not save preference or file");
   openOptions(activity,single,false);optionClick("压缩分享版");android.os.SystemClock.sleep(300);Bitmap screenshot=getUiAutomation().takeScreenshot();try(OutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),"export-size-options.png"))){screenshot.compress(Bitmap.CompressFormat.PNG,100,out);}finally{screenshot.recycle();}optionClick("保存到相册");check(visibleText("长图已保存")!=null,"Compressed UI export completion");java.lang.reflect.Field last=MainActivity.class.getDeclaredField("lastSaved");last.setAccessible(true);Uri output=(Uri)last.get(activity);created.add(output);jpegContract(output,false);check("SHARE".equals(prefs.getString("export_size","")),"Remember confirmed export size");clickDialog("完成");
   openOptions(activity,Arrays.asList(Collections.singletonList(a),Collections.singletonList(b)),true);android.widget.CheckedTextView[] checked={null};runOnMainSync(()->checked[0]=(android.widget.CheckedTextView)optionView("压缩分享版"));check(checked[0].isChecked(),"Batch remembers share mode");optionClick("保存到相册");check(visibleText("朋友圈长图已保存")!=null,"Batch compression UI completion");try(android.database.Cursor c=resolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,new String[]{"_id"},"relative_path=?",new String[]{"Pictures/朋友圈组图/"},"_id DESC")){check(c!=null && c.moveToFirst(),"Batch output");for(int n=0;n<2;n++){Uri item=android.content.ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,c.getLong(0));created.add(item);jpegContract(item,false);Bitmap bitmap=read(item);check(bitmap.getWidth()==2560 && bitmap.getHeight()==1920,"Compressed batch dimensions");bitmap.recycle();if(n==0)check(c.moveToNext(),"Second batch output");}}clickDialog("完成");
   runOnMainSync(activity::finish);activity=startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));android.os.SystemClock.sleep(1000);openOptions(activity,single,false);check(((android.widget.CheckedTextView)optionView("压缩分享版")).isChecked(),"Compression choice survives launch");optionClick("保持当前分辨率");optionClick("取消");check("SHARE".equals(prefs.getString("export_size","")),"Canceled change preserves previous mode");
  }finally{android.app.Activity host=activity;runOnMainSync(host::finish);if(old==null)prefs.edit().remove("export_size").commit();else prefs.edit().putString("export_size",old).commit();}
 }
 private int countOutputs() {
  try(android.database.Cursor c=resolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,new String[]{"_id"},"relative_path IN (?,?)",new String[]{"Pictures/原尺寸长图/","Pictures/朋友圈组图/"},null)){return c==null?0:c.getCount();}
 }
 @Override public void onStart() {
  resolver=getTargetContext().getContentResolver();Bundle result=new Bundle();int resultCode=-1;
  try {
   try {new JpegWriter(-1,2,2);throw new AssertionError("Invalid file descriptor accepted");}catch(IOException expected){}
   File temporary=new File(getTargetContext().getCacheDir(),"jpeg-contract.jpg");
   try(android.os.ParcelFileDescriptor fd=android.os.ParcelFileDescriptor.open(temporary,android.os.ParcelFileDescriptor.MODE_CREATE|android.os.ParcelFileDescriptor.MODE_TRUNCATE|android.os.ParcelFileDescriptor.MODE_READ_WRITE)) {
    JpegWriter writer=new JpegWriter(fd.getFd(),2,2);
    try {
     try{writer.row(new int[]{0});throw new AssertionError("Wrong row width accepted");}catch(IOException expected){}
     writer.row(new int[]{0x00000000,0xffffffff});
     try{writer.finish();throw new AssertionError("Incomplete JPEG accepted");}catch(IOException expected){}
     writer.row(new int[]{0xffffffff,0xffffffff});writer.finish();
     try{writer.row(new int[]{0xffffffff,0xffffffff});throw new AssertionError("Extra JPEG row accepted");}catch(IOException expected){}
    } finally {writer.close();writer.close();}
    try{writer.row(new int[]{0xffffffff,0xffffffff});throw new AssertionError("Closed writer accepted");}catch(IOException expected){}
   }
   Bitmap flattened=BitmapFactory.decodeFile(temporary.getAbsolutePath());check(flattened.getWidth()==2 && flattened.getHeight()==2,"Native row writer dimensions");near(flattened.getPixel(0,0),0xffffffff,"Transparent source must flatten to white");flattened.recycle();check(temporary.delete(),"Temporary JPEG cleanup");
   Photo a=png("wide.png",1600,900,0xff336699),b=png("narrow.png",1000,1200,0xffcc9944);
   editorPreview(a,b);
   Uri output=Exporter.save(resolver,Arrays.asList(a,b),new AtomicBoolean(),(p,s)->{});created.add(output);jpegContract(output);
   Bitmap joined=read(output);check(joined.getWidth()==1000 && joined.getHeight()==1763,"Shared width scaled dimensions");
   near(joined.getPixel(0,560),0xff336699,"First source full width");near(joined.getPixel(0,565),0xffcc9944,"Second source left edge");near(joined.getPixel(999,1762),0xffcc9944,"Second source right edge");joined.recycle();
   templateExports();
   compressedExports();
   int[][] indices={{0,1,2,3,4,5},{2,1,0,5,4,3},{5,4,3,2,1,0},{3,4,5,0,1,2},{0,3,1,4,2,5},{3,0,4,1,5,2},{5,2,4,1,3,0},{2,5,1,4,0,3}};
   for(int o=1;o<=8;o++) {
    byte[] data;try(InputStream in=getContext().getAssets().open("exif_"+o+".jpg");ByteArrayOutputStream bytes=new ByteArrayOutputStream()){byte[] buffer=new byte[1024];int n;while((n=in.read(buffer))!=-1)bytes.write(buffer,0,n);data=bytes.toByteArray();}
    Uri original=insert("orientation_"+o+".jpg","image/jpeg",data);Bitmap source=read(original);
    Photo p=new Photo(original,"orientation","CollageTest","Pictures/CollageTest/",3,2);
    Uri rotated=Exporter.save(resolver,Collections.singletonList(p),new AtomicBoolean(),(percent,s)->{});created.add(rotated);Bitmap actual=read(rotated);
    check(actual.getWidth()==(o<5?3:2) && actual.getHeight()==(o<5?2:3),"EXIF dimensions "+o);
    for(int i=0;i<6;i++) {int index=indices[o-1][i];near(actual.getPixel(i%actual.getWidth(),i/actual.getWidth()),source.getPixel(index%3,index/3),"EXIF pixel "+o+" at "+i);}
    actual.recycle();source.recycle();
   }
   try {Exporter.save(resolver,Arrays.asList(a,b),new AtomicBoolean(true),(p,s)->{});throw new AssertionError("Cancellation ignored");}catch(java.util.concurrent.CancellationException expected){}
   int before=countOutputs();AtomicBoolean midCancel=new AtomicBoolean();
   try {Exporter.save(resolver,Arrays.asList(a,b),midCancel,(percent,s)->midCancel.set(true));throw new AssertionError("Mid-export cancellation ignored");}catch(java.util.concurrent.CancellationException expected){}
   check(countOutputs()==before,"Canceled export left a pending file");
   Photo tall=png("tall.png",2,40000,0xff112233);
   before=countOutputs();
   try{Exporter.save(resolver,Arrays.asList(tall,tall),new AtomicBoolean(),(percent,label)->{});throw new AssertionError("JPEG height silently scaled");}catch(IllegalArgumentException expected){check(expected.getMessage().contains("65500"),"Actionable JPEG dimension limit");}
   check(countOutputs()==before,"Too-large JPEG created an output");
   Uri failedOriginal=insert("unsupported.png","image/png",new byte[]{0,1,2});
   try {Exporter.save(resolver,Collections.singletonList(new Photo(failedOriginal,"bad","test","",0,0)),new AtomicBoolean(),(p,s)->{});throw new AssertionError("Corrupt image accepted");}catch(IOException expected){}
   List<List<Photo>> groups=new ArrayList<>();List<Integer> colors=new ArrayList<>();
   for(int g=0;g<9;g++){List<Photo> members=new ArrayList<>();for(int j=0;j<3;j++){int i=g*3+j;int color=0xff000000|((20+i*7)<<16)|((50+i*5)<<8)|(90+i*3);colors.add(color);members.add(png("batch_"+i+".png",8,8,color));}groups.add(members);}
   ArrayList<Uri> batch=Exporter.saveBatch(resolver,groups,new AtomicBoolean(),(percent,label)->{});created.addAll(batch);check(batch.size()==9,"Expected9 batch JPEG files");
   String prefix=null;
   for(int i=0;i<batch.size();i++) {
    jpegContract(batch.get(i));Bitmap frame=read(batch.get(i));check(frame.getWidth()==8 && frame.getHeight()==24,"Batch native dimensions");
    for(int j=0;j<3;j++)near(frame.getPixel(4,j*8+4),colors.get(i*3+j),"Batch source order "+i+"/"+j);frame.recycle();
    try(android.database.Cursor c=resolver.query(batch.get(i),new String[]{"_display_name","is_pending"},null,null,null)) {check(c!=null && c.moveToFirst(),"Batch item exists");String name=c.getString(0);check(name.endsWith(String.format(java.util.Locale.US,"_%02d.jpg",i+1)),"Batch numbered filename");String p=name.substring(0,name.length()-7);if(prefix==null)prefix=p;else check(prefix.equals(p),"One shared batch prefix");check(c.getInt(1)==0,"Batch published");}
   }
   before=countOutputs();AtomicBoolean batchCancel=new AtomicBoolean();
   try{Exporter.saveBatch(resolver,groups.subList(0,2),batchCancel,(percent,label)->{if(percent>=60)batchCancel.set(true);});throw new AssertionError("Batch cancel ignored");}catch(java.util.concurrent.CancellationException expected){}
   check(countOutputs()==before,"Canceled batch left partial outputs");
   Photo rollbackA=png("rollbackA.png",8,8,0xff334455),rollbackB=png("rollbackB.png",8,8,0xff556677);
   List<List<Photo>> failing=Arrays.asList(Collections.singletonList(rollbackA),Collections.singletonList(rollbackB));before=countOutputs();
   try{Exporter.saveBatch(resolver,failing,new AtomicBoolean(),(percent,label)->{if(percent==50){resolver.delete(rollbackB.uri,null,null);created.remove(rollbackB.uri);}});throw new AssertionError("Later source failure ignored");}catch(IOException expected){}
   check(countOutputs()==before,"Failed batch left first completed output");
   result.putString("stream","PASS: compression dimensions+quality90+batch+UI choice/persistence/cancel, template exports+edges+strips+EXIF scaling, composed preview pixels/order/no white margins + enlarged dialog + direct move to empty group; batch9 JPEG sources/order/numbering, cancel+later-failure rollback; JPEG quality100/4:4:4 headers, real MediaStore save, 1000x1763 full-width scaling, all 8 EXIF pixel mappings, cancellation, corrupt image rejection, mid-export cleanup, native lifecycle/errors, alpha flattening, JPEG height-limit rejection\n");
  } catch(Throwable e){result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));resultCode=0;}
  finally {for(Uri uri:created)resolver.delete(uri,null,null);}
  finish(resultCode,result);
 }
}
