package com.pinhaokan.collage;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
/** Injects physical touches rather than performClick, to catch interception/recycled-cell bugs. */
public final class SelectionInstrumentation extends Instrumentation {
 private Activity activity;private final List<Uri> fixtures=new ArrayList<>();private SharedPreferences prefs;private String lastTouch="";
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 private void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 private void main(Runnable r){Throwable[] error={null};runOnMainSync(()->{try{r.run();}catch(Throwable e){error[0]=e;}});if(error[0]!=null)throw new AssertionError(error[0]);}
 private View find(View v,String label){if(label.equals(v.getContentDescription())||v instanceof TextView && label.equals(((TextView)v).getText().toString()))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View found=find(g.getChildAt(i),label);if(found!=null)return found;}}return null;}
 private View window(String label){List<View> roots=android.view.inspector.WindowInspector.getGlobalWindowViews();for(int i=roots.size()-1;i>=0;i--){View v=find(roots.get(i),label);if(v!=null && v.isShown())return v;}return null;}
 private void waitLabel(String label){for(int i=0;i<60;i++){boolean[] found={false};main(()->found[0]=window(label)!=null);if(found[0])return;SystemClock.sleep(100);}capture("selection-repro-failure");throw new AssertionError("Missing: "+label+" after touch "+lastTouch);}
 private void touch(String label){lastTouch=label;waitLabel(label);float[] xy={0,0};main(()->{View v=window(label);int[] at=new int[2];v.getLocationOnScreen(at);check(v.isAttachedToWindow(),"Touch target must remain attached: "+label);xy[0]=at[0]+v.getWidth()*.4f;xy[1]=at[1]+v.getHeight()*.4f;});long time=SystemClock.uptimeMillis();MotionEvent down=MotionEvent.obtain(time,time,MotionEvent.ACTION_DOWN,xy[0],xy[1],0),up=MotionEvent.obtain(time,time+60,MotionEvent.ACTION_UP,xy[0],xy[1],0);down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);check(getUiAutomation().injectInputEvent(down,true),"Touch down");check(getUiAutomation().injectInputEvent(up,true),"Touch up");down.recycle();up.recycle();SystemClock.sleep(200);waitForIdleSync();}
 private void expectCount(int count){waitLabel("已选 "+count+" 张");}
 private void launch(){activity=startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));waitLabel("下一步");}
 private void close(){main(()->activity.finish());activity=null;SystemClock.sleep(200);}
 private void capture(String name){Bitmap b=getUiAutomation().takeScreenshot();try(OutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}catch(IOException e){throw new AssertionError(e);}finally{b.recycle();}}
 private void fixture(int i) throws IOException {ContentValues v=new ContentValues();v.put("_display_name","selection_"+i+".png");v.put("mime_type","image/png");v.put("relative_path","Pictures/SelectionTest/");Uri uri=getTargetContext().getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);fixtures.add(uri);Bitmap b=Bitmap.createBitmap(300,200,Bitmap.Config.ARGB_8888);b.eraseColor(Color.rgb(50+i*30,120,180));try(OutputStream out=getTargetContext().getContentResolver().openOutputStream(uri)){b.compress(Bitmap.CompressFormat.PNG,100,out);}b.recycle();}
 @Override public void onStart(){Bundle result=new Bundle();int code=-1;prefs=getTargetContext().getSharedPreferences("session",0);Map<String,?> original=new HashMap<>(prefs.getAll());try{
  for(int i=0;i<3;i++)fixture(i);prefs.edit().clear().putString("folder","Pictures/SelectionTest/").commit();launch();expectCount(0);
  for(int i=2;i>=0;i--){String name="selection_"+i+".png";for(int repeat=0;repeat<3;repeat++){touch(name+"，未选择");expectCount(1);touch(name+"，已选第1张");expectCount(0);}}
  result.putString("touch_path","PASS: physical select/cancel/reselect on every gallery photo");
  touch("selection_0.png，未选择");touch("全屏查看 selection_0.png");touch("取消选择 · 1");touch("选择这张");touch("关闭全屏预览");expectCount(1);touch("更多");touch("取消本相册选择");expectCount(0);touch("selection_0.png，未选择");expectCount(1);
  touch("selection_1.png，未选择");touch("下一步");touch("朋友圈组图 · 最多9张成品");touch("选入照片");touch("selection_0.png，选入");touch("selection_0.png，未选入");touch("应用组合");touch("选入照片");touch("selection_0.png，选入");touch("应用组合");waitLabel("待分配 1 张 · 拖到下方组合");touch("选入照片");touch("selection_0.png，未选入");touch("应用组合");touch("返回选图");expectCount(2);capture("selection-01-reselected");
  result.putString("paths","PASS: fullscreen cancel/reselect, album unselect/reselect, group dialog uncheck/recheck and pending source reassignment");
  close();prefs.edit().putString("selected",fixtures.get(0).toString()).putString("moments_groups","[[\""+fixtures.get(0)+"\"]]").commit();launch();expectCount(0);check(prefs.getString("selected","").isEmpty(),"Selected URIs must not persist");capture("selection-02-fresh-launch");result.putString("stream","PASS: physical touches select/cancel/reselect, fullscreen, whole-album deselection, group pending reassignment, fresh activity starts empty\n");
 }catch(Throwable e){result.putString("stream","FAIL: "+android.util.Log.getStackTraceString(e));code=0;}finally{if(activity!=null)close();for(Uri uri:fixtures)getTargetContext().getContentResolver().delete(uri,null,null);SharedPreferences.Editor edit=prefs.edit().clear();for(Map.Entry<String,?> e:original.entrySet()){Object v=e.getValue();if(v instanceof String)edit.putString(e.getKey(),(String)v);else if(v instanceof Integer)edit.putInt(e.getKey(),(Integer)v);else if(v instanceof Boolean)edit.putBoolean(e.getKey(),(Boolean)v);else if(v instanceof Long)edit.putLong(e.getKey(),(Long)v);else if(v instanceof Float)edit.putFloat(e.getKey(),(Float)v);}edit.commit();}finish(code,result);}
}
