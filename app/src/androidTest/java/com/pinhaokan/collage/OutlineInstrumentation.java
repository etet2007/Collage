package com.pinhaokan.collage;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.widget.*;
import java.io.*;
/** GPU test of the photo-cell styling shared by the real gallery and group picker. */
public final class OutlineInstrumentation extends Instrumentation {
 public void onCreate(Bundle args){super.onCreate(args);start();}
 public void onStart(){Bundle result=new Bundle();int code=-1;Activity activity=null;try{
  activity=startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));SystemClock.sleep(1200);waitForIdleSync();final Activity host=activity;FrameLayout[] cells=new FrameLayout[2];
  runOnMainSync(()->{LinearLayout root=new LinearLayout(host);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Ui.BG);root.setPadding(Ui.dp(host,24),Ui.dp(host,64),0,0);for(int i=0;i<2;i++){FrameLayout cell=new FrameLayout(host);ImageView image=new ImageView(host);Bitmap b=Bitmap.createBitmap(200,200,Bitmap.Config.ARGB_8888);b.eraseColor(0xff346ac4);image.setImageBitmap(b);image.setScaleType(ImageView.ScaleType.CENTER_CROP);cell.addView(image,new FrameLayout.LayoutParams(-1,-1));Ui.photoCell(cell,i==0);LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(Ui.dp(host,120),Ui.dp(host,120));params.bottomMargin=Ui.dp(host,16);root.addView(cell,params);cells[i]=cell;}host.setContentView(root);});
  SystemClock.sleep(300);waitForIdleSync();int[] xy=new int[2];runOnMainSync(()->cells[0].getLocationOnScreen(xy));Bitmap shot=getUiAutomation().takeScreenshot();try(FileOutputStream out=new FileOutputStream(new File(host.getExternalFilesDir(null),"outline-component.png"))){shot.compress(Bitmap.CompressFormat.PNG,100,out);}
  int w=cells[0].getWidth(),d=Ui.dp(host,3);int[][] points={{d,d},{w-1-d,d},{d,w-1-d},{w-1-d,w-1-d}};
  for(int[] p:points){int c=shot.getPixel(xy[0]+p[0],xy[1]+p[1]);if(Math.abs(Color.red(c)-Color.red(Ui.ACCENT))>16 || Math.abs(Color.green(c)-Color.green(Ui.ACCENT))>16 || Math.abs(Color.blue(c)-Color.blue(Ui.ACCENT))>16)throw new AssertionError("Rounded selection stroke missing at "+java.util.Arrays.toString(p)+": "+Integer.toHexString(c));}
  int[] other=new int[2];runOnMainSync(()->cells[1].getLocationOnScreen(other));int corner=shot.getPixel(other[0],other[1]);if(corner!=Ui.BG)throw new AssertionError("Unselected photo leaks outside rounded corner: "+Integer.toHexString(corner));shot.recycle();int[] selectedWidth={0};runOnMainSync(()->{selectedWidth[0]=cells[0].getChildAt(0).getWidth();Ui.photoCell(cells[0],false);});SystemClock.sleep(150);waitForIdleSync();int[] clearedWidth={0};runOnMainSync(()->clearedWidth[0]=cells[0].getChildAt(0).getWidth());if(selectedWidth[0]!=clearedWidth[0] || cells[0].getForeground()!=null)throw new AssertionError("Clearing selection must remove the stroke without resizing the photo");result.putString("result","PASS: GPU-rendered selection stroke continuous at four corners; unselected photo clipped; deselection removes stroke without resizing image");
 }catch(Throwable e){code=0;result.putString("failure",e.toString());}finally{if(activity!=null){final Activity host=activity;runOnMainSync(host::finish);}}finish(code,result);}
}
