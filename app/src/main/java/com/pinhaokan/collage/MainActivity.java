package com.pinhaokan.collage;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.util.*;
import android.view.*;
import android.widget.*;
import com.pinhaokan.collage.core.Layout;
import com.pinhaokan.collage.core.ExportSize;
import com.pinhaokan.collage.core.MomentsPlan;
import com.pinhaokan.collage.core.BlendSettings;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MainActivity extends Activity {
 private static final String ALL="全部相册";
 private static final int GREEN=Ui.ACCENT, INK=Ui.INK, BG=Ui.BG;
 private final ExecutorService io=Executors.newSingleThreadExecutor(), thumbnails=Executors.newFixedThreadPool(2);
 private final ArrayList<Photo> selected=new ArrayList<>();
 private final ArrayList<Photo> visible=new ArrayList<>();
 private List<Photo> photos=new ArrayList<>();
 private final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(12*1024*1024) {protected int sizeOf(String key,Bitmap value){return value.getAllocationByteCount();}};
 private android.content.SharedPreferences prefs;
 private LinearLayout root,body;
 private TextView status,summary;
 private Button next;
 private GridView galleryGrid;
 private String displayedGalleryKey;
 private Button albumButton,selectedButton;
 private LinearLayout selectionStrip;
 private final Map<String,Parcelable> galleryPositions=new HashMap<>();
 private PhotoViewer viewer;
 private PhotoAdapter photoAdapter;
 private String folder=ALL, search="", message="";
 private int momentsScroll;
 private boolean preview=false,moments=false,busy=false,loaded=false;
 private MomentsPlan momentsPlan;
 private Layout.Template singleTemplate=Layout.Template.STACK;
 private boolean blendEnabled;private int blendPercent=12;
 private AtomicBoolean canceled;
 private ProgressBar progress;
 private Uri lastSaved;
 private int generation=0,loadGeneration=0;

 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  prefs=getSharedPreferences("session",MODE_PRIVATE);singleTemplate=Layout.Template.restore(prefs.getString("single_template","STACK"));folder=prefs.getString("folder",ALL);
  // Selections and composition membership are scoped to this launch; migrate older saved sessions.
  prefs.edit().remove("selected").remove("moments_groups").remove("moments_templates").remove("moments_per_group").apply();
  draw(); if(hasAccess()) refresh();
  if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::handleBack);
 }
 private boolean hasAccess() {
  return checkSelfPermission(Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_IMAGES:Manifest.permission.READ_EXTERNAL_STORAGE)==PackageManager.PERMISSION_GRANTED
   || (Build.VERSION.SDK_INT>=34 && checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)==PackageManager.PERMISSION_GRANTED);
 }
 private void permission() {
  String[] requested=Build.VERSION.SDK_INT>=34?new String[]{Manifest.permission.READ_MEDIA_IMAGES,Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED}:
   new String[]{Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_IMAGES:Manifest.permission.READ_EXTERNAL_STORAGE};
  requestPermissions(requested,1);
 }
 @Override public void onRequestPermissionsResult(int code,String[] names,int[] results) {
  super.onRequestPermissionsResult(code,names,results);
  if(hasAccess()) refresh(); else {message="尚未获得照片权限。点击“授权 / 更新照片”后可继续。";draw();}
 }
 @Override protected void onResume() {super.onResume();if(prefs!=null && !busy && loaded) refresh();}
 private void refresh() {
  if(busy)return;
  int token=++loadGeneration; showStatus("正在读取相册…");
  io.execute(()->{
   try {
    List<Photo> found=Gallery.load(getContentResolver());
    runOnUiThread(()->{
     if(isDestroyed() || busy || token!=loadGeneration)return;
     List<String> old=new ArrayList<>();
     for(Photo p:selected)old.add(p.uri.toString());
     Map<String,Photo> byUri=new HashMap<>();for(Photo p:found)byUri.put(p.uri.toString(),p);
     selected.clear();for(String uri:old)if(byUri.containsKey(uri))selected.add(byUri.get(uri));
     int missing=old.size()-selected.size();photos=found;loaded=true;
     message=missing>0?"已移除 "+missing+" 张当前无法访问的照片；可重新授权或重新选择。":"";
     persist();draw();
    });
   } catch(Exception e) {runOnUiThread(()->{if(isDestroyed() || busy || token!=loadGeneration)return;message="读取相册失败："+error(e);draw();});}
  });
 }
 private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
 private TextView text(String value,int size,int color) {
  TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(4),0,dp(4));return t;
 }
 private Button button(String text,Runnable action){return Ui.button(this,text,action);}
 private LinearLayout.LayoutParams spacedButton(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1);p.leftMargin=dp(3);p.rightMargin=dp(3);return p;}
 private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 private void draw() {
  if(isDestroyed()) return;
  if(galleryGrid!=null && galleryGrid.isAttachedToWindow())galleryPositions.put(displayedGalleryKey,galleryGrid.onSaveInstanceState());
  galleryGrid=null;photoAdapter=null;summary=null;next=null;selectedButton=null;selectionStrip=null;
  generation++;
  root=vertical();root.setBackgroundColor(BG);root.setPadding(dp(8),0,dp(8),0);
  root.setOnApplyWindowInsetsListener((v,insets)->{
   android.graphics.Insets bars;
   if(Build.VERSION.SDK_INT>=30)bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   else bars=android.graphics.Insets.of(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
   v.setPadding(dp(8)+bars.left,bars.top,dp(8)+bars.right,bars.bottom);return insets;
  });
  setContentView(root);root.requestApplyInsets();
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(8),0,dp(4),0);
  if(preview || moments){header.addView(Ui.iconButton(this,R.drawable.ic_arrow_back,"返回选图",()->{preview=false;moments=false;draw();}),new LinearLayout.LayoutParams(dp(48),dp(48)));TextView title=text(moments?"朋友圈组图":"长图预览",24,INK);title.setTypeface(null,Typeface.BOLD);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));header.addView(button("切换",this::chooseOutput));}
  else {TextView title=text("选照片",26,INK);title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));header.addView(title,new LinearLayout.LayoutParams(0,-2,1));header.addView(Ui.iconButton(this,R.drawable.ic_search,"搜索相册",this::chooseAlbum),new LinearLayout.LayoutParams(dp(48),dp(48)));header.addView(Ui.iconButton(this,R.drawable.ic_more_vert,"更多",this::galleryMenu),new LinearLayout.LayoutParams(dp(48),dp(48)));}
  root.addView(header);
  status=text(message,13,GREEN);status.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE);root.addView(status);
  body=vertical();root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
  if(moments) drawMoments(); else if(preview) drawPreview(); else drawGallery();
 }
 private int galleryColumns(){return Math.max(3,Math.min(6,getResources().getConfiguration().screenWidthDp/120));}
 private String albumName(){if(folder.equals(ALL))return search.isEmpty()?"全部相册":"搜索结果";String f=folder;while(f.endsWith("/"))f=f.substring(0,f.length()-1);int slash=f.lastIndexOf('/');return slash<0?f:f.substring(slash+1);}
 private String galleryKey(){return folder+"\n"+search;}
 private void rememberGallery(){if(galleryGrid!=null && !preview && !moments)galleryPositions.put(displayedGalleryKey,galleryGrid.onSaveInstanceState());}
 private void showStatus(String value){status.setText(value);status.setVisibility(value.isEmpty()?View.GONE:View.VISIBLE);}
 private void drawGallery() {
  if(!hasAccess()){body.setPadding(dp(24),0,dp(24),0);body.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));TextView intro=text("把照片，连成故事",28,INK);intro.setTypeface(null,Typeface.BOLD);body.addView(intro);body.addView(text("把旅行与生活的照片拼成一张长图，或整理成朋友圈组图。",16,Ui.MUTED));body.addView(text("完整无白边 · 只在手机本地处理",13,GREEN));Button access=button("授权 / 更新照片",this::permission);Ui.style(access,true);LinearLayout.LayoutParams accessParams=new LinearLayout.LayoutParams(-1,dp(56));accessParams.topMargin=dp(24);body.addView(access,accessParams);body.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));return;}
  if(!loaded){body.setGravity(Gravity.CENTER);body.addView(new ProgressBar(this));body.addView(text("正在整理你的照片…",16,Ui.MUTED));return;}
  boolean partial=Build.VERSION.SDK_INT>=34 && checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES)!=PackageManager.PERMISSION_GRANTED;
  if(partial){Button add=button("仅显示已授权照片 · 添加照片",this::permission);body.addView(add);}
  LinearLayout albumRow=new LinearLayout(this);albumRow.setGravity(Gravity.CENTER_VERTICAL);albumRow.setPadding(dp(8),0,dp(8),dp(6));
  albumButton=button(albumName(),this::chooseAlbum);albumButton.setMaxLines(1);albumButton.setEllipsize(android.text.TextUtils.TruncateAt.END);albumButton.setCompoundDrawablesRelativeWithIntrinsicBounds(null,null,Ui.icon(this,R.drawable.ic_expand_more,Ui.MUTED),null);albumButton.setCompoundDrawablePadding(dp(12));albumRow.addView(albumButton,new LinearLayout.LayoutParams(0,dp(44),1));
  summary=text("",13,Ui.MUTED);summary.setGravity(Gravity.END);albumRow.addView(summary,new LinearLayout.LayoutParams(0,-2,1));body.addView(albumRow);
  displayedGalleryKey=galleryKey();galleryGrid=new GridView(this);galleryGrid.setNumColumns(galleryColumns());galleryGrid.setVerticalSpacing(dp(5));galleryGrid.setHorizontalSpacing(dp(5));galleryGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
  photoAdapter=new PhotoAdapter();galleryGrid.setAdapter(photoAdapter);galleryGrid.setOnItemClickListener((parent,v,position,id)->toggle(visible.get(position)));
  body.addView(galleryGrid,new LinearLayout.LayoutParams(-1,0,1));
  TextView empty=text("没有匹配照片，切换相册或通过更多更新授权。",16,INK);empty.setGravity(Gravity.CENTER);body.addView(empty,new LinearLayout.LayoutParams(-1,0,1));galleryGrid.setEmptyView(empty);
  LinearLayout bottom=new LinearLayout(this);bottom.setGravity(Gravity.CENTER_VERTICAL);bottom.setPadding(dp(12),dp(16),dp(12),dp(16));Ui.round(bottom,Ui.SURFACE,24);
  LinearLayout selectedInfo=vertical();selectedButton=button("已选 "+selected.size()+" 张",this::showSelected);selectedButton.setContentDescription("查看已选照片");selectedButton.setPadding(0,0,0,0);selectedButton.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);selectedInfo.addView(selectedButton,new LinearLayout.LayoutParams(-1,dp(32)));TextView hint=text("长按查看大图",11,Ui.MUTED);selectedInfo.addView(hint);selectedInfo.setContentDescription("查看已选照片列表");selectedInfo.setOnClickListener(v->showSelected());bottom.addView(selectedInfo,new LinearLayout.LayoutParams(dp(86),-2));
  HorizontalScrollView stripScroll=new HorizontalScrollView(this);stripScroll.setHorizontalScrollBarEnabled(false);selectionStrip=new LinearLayout(this);stripScroll.addView(selectionStrip);bottom.addView(stripScroll,new LinearLayout.LayoutParams(0,dp(44),1));
  next=button("下一步",()->{rememberGallery();chooseOutput();});next.setEnabled(!selected.isEmpty());Ui.style(next,true);next.setCompoundDrawablesRelativeWithIntrinsicBounds(null,null,Ui.icon(this,R.drawable.ic_arrow_forward,Ui.ON_ACCENT),null);next.setCompoundDrawablePadding(dp(4));LinearLayout.LayoutParams nextParams=new LinearLayout.LayoutParams(dp(104),dp(52));nextParams.leftMargin=dp(8);bottom.addView(next,nextParams);LinearLayout.LayoutParams bottomParams=new LinearLayout.LayoutParams(-1,-2);bottomParams.topMargin=dp(8);bottomParams.bottomMargin=dp(6);body.addView(bottom,bottomParams);
  filterPhotos();Parcelable saved=galleryPositions.get(galleryKey());if(saved!=null)galleryGrid.onRestoreInstanceState(saved);
 }
 private void galleryMenu(){PopupMenu menu=new PopupMenu(this,root.getChildAt(0));menu.getMenu().add("全选本相册").setOnMenuItemClickListener(i->{selectVisible();return true;});menu.getMenu().add("取消本相册选择").setOnMenuItemClickListener(i->{unselectVisible();return true;});menu.getMenu().add("授权 / 更新照片").setOnMenuItemClickListener(i->{permission();return true;});menu.getMenu().add("拼接说明").setOnMenuItemClickListener(i->{new AlertDialog.Builder(this).setTitle("完整无白边").setMessage("照片等比例缩放，完整显示、不裁剪，无间距与白边。逐张竖排始终可选，两横一竖可选择左右布局。优先缩小照片，避免放大。保存时可保持当前分辨率（JPEG质量100），或选择压缩分享版（最长边2560像素、质量90）。重新编码仍有少量有损变化。导出时请保持应用打开。本次打开期间保留选图，重新打开应用从空选图开始。\n\n点击选图，长按或点放大查看原图细节。").setPositiveButton("知道了",null).show();return true;});menu.show();}
 private void chooseAlbum(){
  LinearLayout panel=vertical();EditText query=new EditText(this);query.setSingleLine(true);query.setHint("搜索相册名称 / 路径");query.setText(search);panel.addView(query);
  panel.setPadding(dp(16),0,dp(16),dp(8));ListView list=new ListView(this);panel.addView(list,new LinearLayout.LayoutParams(-1,dp(360)));
  ArrayList<String> keys=new ArrayList<>();ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,new ArrayList<>());list.setAdapter(adapter);
  Runnable update=()->{String q=query.getText().toString().trim().toLowerCase(Locale.ROOT);TreeMap<String,Integer> counts=new TreeMap<>();Map<String,String> names=new HashMap<>();for(Photo photo:photos)if((photo.album+" "+photo.path).toLowerCase(Locale.ROOT).contains(q)){String key=photo.path.isEmpty()?photo.album:photo.path;counts.put(key,counts.getOrDefault(key,0)+1);names.put(key,photo.album);}keys.clear();keys.add(ALL);adapter.clear();adapter.add(q.isEmpty()?"全部相册 · "+photos.size()+" 张":"所有匹配照片");for(String key:counts.keySet()){keys.add(key);adapter.add(names.get(key)+" · "+counts.get(key)+" 张\n"+key);}adapter.notifyDataSetChanged();};
  query.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int d){}public void onTextChanged(CharSequence s,int a,int b,int c){update.run();}public void afterTextChanged(Editable e){}});update.run();
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("选择相册").setView(panel).setNegativeButton("取消",null).create();list.setOnItemClickListener((parent,v,pos,id)->{rememberGallery();folder=keys.get(pos);search=query.getText().toString();persist();dialog.dismiss();draw();});dialog.show();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
 }
 private void chooseOutput(){if(selected.isEmpty())return;new AlertDialog.Builder(this).setTitle("选择输出方式").setItems(new String[]{"一张长图 · 按选图顺序拼接","朋友圈组图 · 最多9张成品"},(d,which)->{preview=which==0;moments=which==1;draw();}).setNegativeButton("继续选图",null).show();}
 private void viewPhotos(List<Photo> items,int index,boolean allowSelection){if(items.isEmpty())return;if(viewer!=null)viewer.dismiss();viewer=new PhotoViewer(this,items,index,allowSelection?new PhotoViewer.Selection(){public int index(Photo p){return selectedIndex(p);}public void toggle(Photo p){MainActivity.this.toggle(p);}}:null);viewer.show();}
 private void showSelected(){
  if(selected.isEmpty()){Toast.makeText(this,"点击照片选择，长按可全屏查看",Toast.LENGTH_SHORT).show();return;}
  Dialog dialog=new Dialog(this,R.style.AppTheme);LinearLayout panel=vertical();panel.setBackgroundColor(BG);panel.setPadding(dp(16),dp(24),dp(16),dp(24));panel.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=Build.VERSION.SDK_INT>=30?insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()):android.graphics.Insets.of(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());v.setPadding(dp(8)+bars.left,bars.top,dp(8)+bars.right,bars.bottom);return insets;});TextView heading=text("整理照片",26,INK);heading.setTypeface(null,Typeface.BOLD);panel.addView(heading);panel.addView(text("按下方顺序拼接 · 点击缩略图查看原片",13,Ui.MUTED));ScrollView scroll=new ScrollView(this);LinearLayout rows=vertical();scroll.addView(rows);panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  Runnable[] undo={null};LinearLayout undoBar=new LinearLayout(this);TextView removed=text("",13,Ui.MUTED);undoBar.addView(removed,new LinearLayout.LayoutParams(0,-2,1));Button restore=button("撤销移除",()->{if(undo[0]!=null){Runnable action=undo[0];undo[0]=null;action.run();undoBar.setVisibility(View.GONE);}});undoBar.addView(restore,new LinearLayout.LayoutParams(dp(104),dp(48)));undoBar.setVisibility(View.GONE);panel.addView(undoBar);
  Runnable invalidateUndo=()->{undo[0]=null;undoBar.setVisibility(View.GONE);};
  Runnable[] redraw=new Runnable[1];redraw[0]=()->{rows.removeAllViews();for(int i=0;i<selected.size();i++){int index=i;Photo p=selected.get(i);LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setBaselineAligned(false);row.setPadding(dp(8),dp(8),dp(8),dp(8));Ui.round(row,Ui.SURFACE,16);ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);Ui.round(image,Ui.RAISED,10);image.setContentDescription("放大 "+p.name);row.addView(image,new LinearLayout.LayoutParams(dp(64),dp(64)));thumbnail(p,image,160);image.setOnClickListener(v->viewPhotos(new ArrayList<>(selected),index,false));TextView name=text((index+1)+". "+p.name,12,INK);name.setPadding(dp(8),0,dp(4),0);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));Button up=button("↑",()->{invalidateUndo.run();Collections.swap(selected,index,index-1);persist();redraw[0].run();});up.setContentDescription("上移 "+p.name);up.setEnabled(index>0);row.addView(up,new LinearLayout.LayoutParams(dp(48),dp(48)));Button down=button("↓",()->{invalidateUndo.run();Collections.swap(selected,index,index+1);persist();redraw[0].run();});down.setContentDescription("下移 "+p.name);down.setEnabled(index+1<selected.size());row.addView(down,new LinearLayout.LayoutParams(dp(48),dp(48)));Button remove=button("移除",()->{List<Photo> before=new ArrayList<>(selected);MomentsPlan plan=momentsPlan;List<List<String>> groups=plan==null?null:plan.snapshot();List<String> templates=plan==null?null:plan.templateSnapshot();List<BlendSettings> blends=plan==null?null:plan.blendSnapshot();int perGroup=plan==null?1:plan.perGroup();undo[0]=()->{selected.clear();selected.addAll(before);if(plan!=null){momentsPlan=MomentsPlan.restore(sourceIds(),perGroup,groups);momentsPlan.restoreTemplates(templates);momentsPlan.restoreBlends(blends);}persist();redraw[0].run();};selected.remove(index);persist();redraw[0].run();removed.setText("已移除 "+p.name);undoBar.setVisibility(View.VISIBLE);});row.addView(remove,new LinearLayout.LayoutParams(dp(64),dp(48)));Ui.spaceRow(row);LinearLayout.LayoutParams rowParams=new LinearLayout.LayoutParams(-1,-2);rowParams.topMargin=dp(8);rows.addView(row,rowParams);}if(selected.isEmpty())rows.addView(text("暂无已选照片，返回相册继续选择。",16,INK));};redraw[0].run();
  panel.addView(button("清空选图",()->new AlertDialog.Builder(this).setMessage("清空当前选图？").setNegativeButton("保留",null).setPositiveButton("清空",(d,w)->{invalidateUndo.run();selected.clear();persist();redraw[0].run();}).show()));Button done=button(preview || moments?"返回预览":"返回选图",dialog::dismiss);Ui.style(done,true);LinearLayout.LayoutParams doneParams=new LinearLayout.LayoutParams(-1,dp(52));doneParams.topMargin=dp(8);panel.addView(done,doneParams);dialog.setContentView(panel);dialog.setOnDismissListener(d->{if(!isDestroyed())draw();});rememberGallery();dialog.show();dialog.getWindow().setLayout(-1,-1);
 }
 private void filterPhotos() {
  visible.clear();String q=search.trim().toLowerCase(Locale.ROOT);
  // Searching can temporarily hide the remembered folder; the underlying record is retained.
  String active=folder;
  for(Photo p:photos)if((active.equals(ALL)||active.equals(p.path.isEmpty()?p.album:p.path)) && (p.album+" "+p.path).toLowerCase(Locale.ROOT).contains(q))visible.add(p);
  if(photoAdapter!=null)photoAdapter.notifyDataSetChanged();
  if(summary!=null)summary.setText("共 "+visible.size()+" 张");
  if(next!=null){next.setEnabled(!selected.isEmpty());next.setAlpha(selected.isEmpty()?0.45f:1f);next.setText("下一步");}if(selectedButton!=null)selectedButton.setText("已选 "+selected.size()+" 张");
  if(selectionStrip!=null){selectionStrip.removeAllViews();for(int i=0;i<Math.min(selected.size(),12);i++){final int index=i;ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);Ui.round(image,Ui.RAISED,8);image.setContentDescription("查看已选第 "+(i+1)+" 张");LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(36),dp(44));params.rightMargin=dp(4);selectionStrip.addView(image,params);thumbnail(selected.get(i),image,120);image.setOnClickListener(v->viewPhotos(new ArrayList<>(selected),index,false));}}
 }
 private int selectedIndex(Photo p){for(int i=0;i<selected.size();i++)if(selected.get(i).uri.equals(p.uri))return i;return -1;}
 private void toggle(Photo p){int index=selectedIndex(p);if(index>=0)selected.remove(index);else selected.add(p);persist();filterPhotos();}
 private void selectVisible() {
  Set<Uri> included=new HashSet<>();for(Photo p:selected)included.add(p.uri);
  int added=0;for(Photo p:visible)if(included.add(p.uri)){selected.add(p);added++;}
  selectionChanged();Toast.makeText(this,"已加入 "+added+" 张照片（按当前显示顺序）",Toast.LENGTH_SHORT).show();
 }
 private void unselectVisible() {
  Set<Uri> current=new HashSet<>();for(Photo p:visible)current.add(p.uri);
  selected.removeIf(p->current.contains(p.uri));selectionChanged();
 }
 private void selectionChanged(){persist();filterPhotos();}
 private void persist(){if(momentsPlan!=null)momentsPlan.reconcile(sourceIds());prefs.edit().putString("folder",folder).apply();}
 private List<String> sourceIds(){List<String> ids=new ArrayList<>();for(Photo p:selected)ids.add(p.uri.toString());return ids;}
 private List<Photo> photosFor(List<String> ids) {
  Map<String,Photo> byId=new HashMap<>();for(Photo p:selected)byId.put(p.uri.toString(),p);
  List<Photo> result=new ArrayList<>();for(String id:ids){Photo p=byId.get(id);if(p==null)throw new IllegalArgumentException("照片已无法访问，请重新选择");result.add(p);}return result;
 }
 private void ensureMoments() {
  if(momentsPlan!=null){momentsPlan.reconcile(sourceIds());return;}
  momentsPlan=new MomentsPlan(sourceIds(),Math.max(3,(selected.size()+8)/9));
 }
 private void drawMoments() {
  if(!loaded){body.addView(text("正在读取相册和恢复记录…",16,INK));return;}
  if(selected.isEmpty()){body.addView(text("先在相册一次选好全部照片，或使用全选当前目录。",17,INK));return;}
  ensureMoments();showStatus("正在读取原图尺寸…");int token=generation;List<Photo> snapshot=new ArrayList<>(selected);
  io.execute(()->{
   try {
    for(Photo p:snapshot)Exporter.inspect(getContentResolver(),p);
    runOnUiThread(()->{if(isDestroyed() || token!=generation)return;showStatus("");body.removeAllViews();
     MomentsEditor[] current=new MomentsEditor[1];
     MomentsEditor editor=new MomentsEditor(this,snapshot,momentsPlan,()->{momentsScroll=current[0].scrollPosition();persist();},this::exportMoments,this::thumbnail,p->{momentsScroll=current[0].scrollPosition();selected.removeIf(item->item.uri.equals(p.uri));persist();draw();Toast.makeText(this,"已从本次成图移除，原照片保留",Toast.LENGTH_SHORT).show();});current[0]=editor;body.addView(editor,new LinearLayout.LayoutParams(-1,-1));editor.restoreScroll(momentsScroll);});
   } catch(Exception e){runOnUiThread(()->{if(isDestroyed() || token!=generation)return;status.setText("无法读取原图："+error(e));body.addView(button("返回相册调整选图",()->{moments=false;draw();}));});}
  });
 }
 private void exportMoments() {
  List<List<Photo>> groups=new ArrayList<>();try{for(List<String> ids:momentsPlan.outputGroups())groups.add(photosFor(ids));}catch(IllegalArgumentException e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();return;}
  List<Layout.Template> templates=new ArrayList<>();for(int i=0;i<9;i++)if(!momentsPlan.group(i).isEmpty())templates.add(momentsPlan.template(i));
  List<Integer> blends=new ArrayList<>();for(int i=0;i<9;i++)if(!momentsPlan.group(i).isEmpty())blends.add(momentsPlan.blend(i).effectivePercent(momentsPlan.template(i),momentsPlan.group(i).size()));
  startExport(groups,true,templates,blends);
 }
 private void drawPreview() {
  if(selected.isEmpty()){body.addView(text("先到相册选择照片，再完整拼接。",18,INK));return;}
  showStatus("正在读取原图尺寸…");int token=generation;
  List<Photo> snapshot=new ArrayList<>(selected);
  io.execute(()->{
   try {
    int[][] sizes=new int[snapshot.size()][2];for(int i=0;i<snapshot.size();i++){Exporter.Source s=Exporter.inspect(getContentResolver(),snapshot.get(i));sizes[i]=new int[]{s.map.width,s.map.height};}
    Layout l=Layout.preview(sizes,singleTemplate);
    runOnUiThread(()->{if(!isDestroyed() && token==generation)showPreview(snapshot,l);});
   } catch(Exception e){runOnUiThread(()->{if(token==generation){status.setText("无法预览："+error(e));body.addView(button("返回选图，移除无法读取的照片",()->{preview=false;moments=false;draw();}));}});}
  });
 }
 private void showPreview(List<Photo> snapshot,Layout base) {
  singleTemplate=base.template;prefs.edit().putString("single_template",singleTemplate.name()).apply();
  body.removeAllViews();
  body.addView(new TemplatePicker(this,snapshot,base.template,this::thumbnail,t->{singleTemplate=t;prefs.edit().putString("single_template",t.name()).apply();draw();}));
  LinearLayout tools=new LinearLayout(this);Button expand=button("全屏查看",()->{if(viewer!=null)viewer.dismiss();viewer=new PhotoViewer(this,snapshot,"长图成品预览",base.template,activeBlend());viewer.show();});expand.setContentDescription("全屏查看长图 · 双指放大");Button organize=button("整理照片",this::showSelected);organize.setContentDescription("整理照片 · 调整顺序 / 移除");tools.addView(expand,new LinearLayout.LayoutParams(0,dp(48),1));tools.addView(organize,new LinearLayout.LayoutParams(0,dp(48),1));Ui.spaceRow(tools);body.addView(tools);
  ScrollView scroll=new ScrollView(this);CollagePreview collage=new CollagePreview(this,snapshot,base.withBlend(activeBlend()),0,this::thumbnail);collage.setContentDescription("长图成品预览");collage.setOnClickListener(v->expand.performClick());scroll.addView(collage);Button save=button("保存长图到相册",this::export);Ui.style(save,true);
  TextView limit=text("当前尺寸超过 JPEG 上限，保存时可选择压缩分享版。",13,Ui.MUTED);
  Runnable refresh=()->{Layout l=base.withBlend(activeBlend());showStatus(snapshot.size()+" 张照片 · "+l.width+" × "+l.height+" · "+(l.hasBlend()?"渐变融合":"完整无白边"));collage.updateLayout(l);limit.setVisibility(l.exportable()?View.GONE:View.VISIBLE);boolean canSave=l.exportable();if(!canSave)try{ExportSize.SHARE.apply(l);canSave=true;}catch(IllegalArgumentException ignored){}save.setEnabled(canSave);};
  body.addView(new SeamControls(this,base.template==Layout.Template.STACK && snapshot.size()>1,blendEnabled,blendPercent,(enabled,percent)->{blendEnabled=enabled;blendPercent=percent;refresh.run();}));
  body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body.addView(limit);body.addView(save,new LinearLayout.LayoutParams(-1,dp(56)));refresh.run();
 }
 private int activeBlend(){return blendEnabled && selected.size()>1 && singleTemplate==Layout.Template.STACK?blendPercent:0;}
 private void move(int from,int offset){Collections.swap(selected,from,from+offset);persist();draw();}
 private void export(){startExport(Collections.singletonList(new ArrayList<>(selected)),false,Collections.singletonList(singleTemplate));}
 private void startExport(List<List<Photo>> groups,boolean batch,List<Layout.Template> templates) {
  startExport(groups,batch,templates,Collections.nCopies(groups.size(),batch?0:activeBlend()));
 }
 private void startExport(List<List<Photo>> groups,boolean batch,List<Layout.Template> templates,List<Integer> blendPercents) {
  if(busy || groups.isEmpty())return;
  ExportSize[] modes=ExportSize.values();String[] labels=new String[modes.length];boolean[] allowed=new boolean[modes.length];
  for(int m=0;m<modes.length;m++){
   StringBuilder detail=new StringBuilder();allowed[m]=true;
   try{for(int i=0;i<groups.size();i++){Layout output=modes[m].apply(Layout.preview(CollagePreview.sizes(groups.get(i)),templates.get(i)).withBlend(blendPercents.get(i)));if(i>0)detail.append(" · ");if(batch)detail.append(i+1).append(": ");detail.append(output.width).append(" × ").append(output.height);}}
   catch(IllegalArgumentException e){allowed[m]=false;detail=new StringBuilder(e.getMessage());}
   labels[m]=modes[m].label+"\n"+(modes[m]==ExportSize.SHARE?"最长边 2560 像素 · JPEG 90\n":"JPEG 100\n")+detail;
  }
  int[] chosen={ExportSize.restore(getSharedPreferences("session",0).getString("export_size",null)).ordinal()};
  if(!allowed[chosen[0]] && allowed[1])chosen[0]=1;
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("选择导出尺寸")
   .setSingleChoiceItems(labels,chosen[0],(d,which)->{chosen[0]=which;((AlertDialog)d).getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(allowed[which]);})
   .setNegativeButton("取消",null).setPositiveButton("保存到相册",(d,w)->{ExportSize size=modes[chosen[0]];getSharedPreferences("session",0).edit().putString("export_size",size.name()).apply();performExport(groups,batch,templates,size,new ArrayList<>(blendPercents));}).create();
  dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(allowed[chosen[0]]);
 }
 private void performExport(List<List<Photo>> groups,boolean batch,List<Layout.Template> templates,ExportSize size,List<Integer> blendPercents) {
  if(busy || groups.isEmpty())return;
  busy=true;canceled=new AtomicBoolean();generation++;loadGeneration++;lastSaved=null;
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);root.removeAllViews();View space=new View(this);root.addView(space,new LinearLayout.LayoutParams(-1,0,1));TextView heading=text("正在保存长图",28,INK);heading.setGravity(Gravity.CENTER);root.addView(heading);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);root.addView(progress);
  status=text("准备原图…",17,INK);status.setGravity(Gravity.CENTER);status.setPadding(0,dp(16),0,dp(16));root.addView(status);
  root.addView(text(size.label+" · JPEG "+size.quality+(blendPercents.stream().noneMatch(value->value>0)?"。完整保留画面，等比例缩放，不裁剪。":"。渐变融合会混合重叠边缘，不裁剪。")+"请保持应用打开。"+(batch?"取消或失败会清理本批次全部成品。":""),15,INK));
  root.addView(button("取消导出",()->{canceled.set(true);status.setText("正在取消并清理临时文件…");}));root.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));
  AtomicBoolean cancelFlag=canceled;
  io.execute(()->{
   try {
    Exporter.Progress update=(percent,label)->runOnUiThread(()->{if(!isDestroyed()){progress.setProgress(percent);status.setText(label+" · "+percent+"%");}});
    ArrayList<Uri> uris=batch?Exporter.saveBatch(getContentResolver(),groups,templates,size,blendPercents,cancelFlag,update):new ArrayList<>(Collections.singletonList(Exporter.save(getContentResolver(),groups.get(0),templates.get(0),size,blendPercents.get(0),cancelFlag,update)));
    runOnUiThread(()->{if(isDestroyed())return;finishExport();lastSaved=uris.get(0);message=batch?"已保存 "+uris.size()+" 张：Pictures/朋友圈组图":"已保存到相册：Pictures/原尺寸长图";draw();
     new AlertDialog.Builder(this).setTitle(batch?"朋友圈长图已保存":"长图已保存").setMessage(message).setPositiveButton(batch?"查看第一张":"查看长图",(d,w)->openImage(uris.get(0)))
      .setNeutralButton(batch?"分享全部":"分享",(d,w)->{if(batch)shareMany(uris);else share(uris.get(0));}).setNegativeButton("完成",null).show();});
   } catch(Throwable e) {
    runOnUiThread(()->{if(isDestroyed())return;finishExport();message=e instanceof CancellationException?(e.getSuppressed().length==0?"已取消导出，已清理本次文件。":"已取消，但部分文件清理失败，请检查相册。"):"导出失败："+error(e);draw();new AlertDialog.Builder(this).setTitle("导出未完成").setMessage(message).setPositiveButton("知道了",null).show();});
   }
  });
 }
 private void shareMany(ArrayList<Uri> uris) {
  Intent intent=new Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/jpeg").putParcelableArrayListExtra(Intent.EXTRA_STREAM,uris).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  ClipData clip=ClipData.newRawUri("朋友圈长图",uris.get(0));for(int i=1;i<uris.size();i++)clip.addItem(new ClipData.Item(uris.get(i)));intent.setClipData(clip);
  try{startActivity(Intent.createChooser(intent,"分享朋友圈长图"));}catch(ActivityNotFoundException e){Toast.makeText(this,"图片已保存，当前没有可用的分享应用",Toast.LENGTH_LONG).show();}
 }
 private void finishExport(){busy=false;getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}
 private static String error(Throwable e){if(e instanceof OutOfMemoryError)return "可用内存不足，请减少照片数量；应用不会降低分辨率。";return e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();}
 private void openImage(Uri uri){try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"image/jpeg").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}catch(ActivityNotFoundException e){Toast.makeText(this,"长图已保存，当前没有可用的图片查看器",Toast.LENGTH_LONG).show();}}
 private void share(Uri uri){startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"分享长图"));}
 private void thumbnail(Photo p,ImageView view,int size) {
  String key=p.uri+"#"+size;view.setTag(key);Bitmap existing=cache.get(key);if(existing!=null){view.setImageBitmap(existing);return;}
  thumbnails.execute(()->{try{Bitmap bitmap=getContentResolver().loadThumbnail(p.uri,new Size(size,size),null);cache.put(key,bitmap);runOnUiThread(()->{if(!isDestroyed() && key.equals(view.getTag()))view.setImageBitmap(bitmap);});}catch(Exception ignored){runOnUiThread(()->{if(key.equals(view.getTag()))view.setContentDescription(p.name+"（缩略图无法读取）");});}});
 }
 private final class PhotoAdapter extends BaseAdapter {
  public int getCount(){return visible.size();}public Object getItem(int i){return visible.get(i);}public long getItemId(int i){return visible.get(i).uri.hashCode();}
  public View getView(int position,View convert,android.view.ViewGroup parent) {
   // Rebuilding recycled cards left the first GridView measurement cell detached after refresh.
   FrameLayout cell=new FrameLayout(MainActivity.this);
   Photo p=visible.get(position);int chosen=selectedIndex(p);
   ImageView image=new ImageView(MainActivity.this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);cell.addView(image,new FrameLayout.LayoutParams(-1,-1));
   TextView badge=text(chosen>=0?String.valueOf(chosen+1):"",14,Ui.ON_ACCENT);badge.setTypeface(null,Typeface.BOLD);badge.setGravity(Gravity.CENTER);Ui.round(badge,GREEN,18);badge.setVisibility(chosen>=0?View.VISIBLE:View.GONE);FrameLayout.LayoutParams badgeParams=new FrameLayout.LayoutParams(dp(30),dp(30),Gravity.TOP|Gravity.END);badgeParams.setMargins(dp(5),dp(5),dp(5),dp(5));cell.addView(badge,badgeParams);
   ImageButton expand=Ui.iconButton(MainActivity.this,R.drawable.ic_zoom_in,"全屏查看 "+p.name,()->viewPhotos(new ArrayList<>(visible),position,true));expand.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x3391f8cf),new android.graphics.drawable.InsetDrawable(Ui.shape(MainActivity.this,0x990b1717,24),dp(8)),null));cell.addView(expand,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.BOTTOM|Gravity.END));
   Ui.photoCell(cell,chosen>=0);cell.setContentDescription(p.name+(chosen>=0?"，已选第"+(chosen+1)+"张":"，未选择"));cell.setOnClickListener(v->toggle(p));expand.setFocusable(false);cell.setOnLongClickListener(v->{viewPhotos(new ArrayList<>(visible),position,true);return true;});
   cell.setLayoutParams(new AbsListView.LayoutParams(-1,Math.max(dp(96),(getResources().getDisplayMetrics().widthPixels-dp(16+(galleryColumns()-1)*5))/galleryColumns())));thumbnail(p,image,300);return cell;
  }
 }
 private void handleBack(){if(busy){Toast.makeText(this,"请先完成或取消导出",Toast.LENGTH_SHORT).show();}else if(preview || moments){preview=false;moments=false;draw();}else finish();}
 // API 33+ uses the registered platform OnBackInvokedCallback; legacy fallback for API 29–32.
 @android.annotation.SuppressLint("GestureBackNavigation")
 @Override public void onBackPressed(){handleBack();}
 @Override public void onConfigurationChanged(android.content.res.Configuration config){super.onConfigurationChanged(config);if(!busy)draw();}
 @Override protected void onDestroy(){if(viewer!=null)viewer.dismiss();if(canceled!=null)canceled.set(true);thumbnails.shutdownNow();io.shutdown();super.onDestroy();}
}
