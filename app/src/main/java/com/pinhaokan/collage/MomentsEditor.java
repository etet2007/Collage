package com.pinhaokan.collage;
import android.app.*;
import android.content.ClipData;
import android.view.*;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import com.pinhaokan.collage.core.*;
import java.util.*;
/** Editing an output never changes the original files or silently discards selected sources. */
final class MomentsEditor extends LinearLayout {
 interface Thumbnails {void load(Photo photo,ImageView target,int size);}
 private final Activity activity;
 private final List<Photo> sources;
 private final Map<String,Photo> byId=new HashMap<>();
 private final MomentsPlan plan;
 private final Runnable changed;
 private final java.util.function.Consumer<Photo> remove;
 private final Thumbnails thumbnails;
 private AlertDialog activeDialog;
 private PhotoViewer fullScreen;
 private ScrollView scroll;
 private LinearLayout cards,pendingPanel;
 private TextView summary;
 private Button export,addGroup;
 private final LinearLayout[] groupCards=new LinearLayout[MomentsPlan.MAX_GROUPS];
 private final TextView[] dimensionLabels=new TextView[MomentsPlan.MAX_GROUPS];
 private final boolean[] groupValid=new boolean[MomentsPlan.MAX_GROUPS];
 private final List<List<String>> renderedGroups=new ArrayList<>(Collections.nCopies(MomentsPlan.MAX_GROUPS,null));
 private final Layout.Template[] renderedTemplates=new Layout.Template[MomentsPlan.MAX_GROUPS];
 private final BlendSettings[] renderedBlends=new BlendSettings[MomentsPlan.MAX_GROUPS];
 private List<String> renderedPending;
 private int scrollDirection;
 private final Runnable autoScroll=new Runnable(){public void run(){if(scrollDirection!=0){scroll.scrollBy(0,scrollDirection*dp(12));postDelayed(this,30);}}};
 int scrollPosition(){return scroll.getScrollY();}
 void restoreScroll(int y){scroll.post(()->scroll.scrollTo(0,y));}
 private static final int GREEN=Ui.ACCENT,INK=Ui.INK;
 MomentsEditor(Activity activity,List<Photo> sources,MomentsPlan plan,Runnable changed,Runnable save,Thumbnails thumbnails) {
  this(activity,sources,plan,changed,save,thumbnails,null);
 }
 MomentsEditor(Activity activity,List<Photo> sources,MomentsPlan plan,Runnable changed,Runnable save,Thumbnails thumbnails,java.util.function.Consumer<Photo> remove) {
  super(activity);this.activity=activity;this.sources=sources;this.plan=plan;this.changed=changed;this.thumbnails=thumbnails;this.remove=remove;
  for(Photo p:sources)byId.put(p.uri.toString(),p);
  setOrientation(VERTICAL);
  summary=label("",16,GREEN);addView(summary);
  LinearLayout settings=new LinearLayout(activity);settings.setGravity(Gravity.CENTER_VERTICAL);settings.setBaselineAligned(false);
  settings.addView(label("每组张数",14,INK));EditText count=new EditText(activity);count.setInputType(InputType.TYPE_CLASS_NUMBER);count.setSingleLine();count.setText(String.valueOf(plan.perGroup()));
  settings.addView(count,new LinearLayout.LayoutParams(dp(64),dp(48)));
  settings.addView(button("重新自动分组",()->regroup(count.getText().toString())),new LinearLayout.LayoutParams(0,dp(48),1));addView(settings);
  addView(label("点击成品放大预览 · 照片可移动或移除，原照片保留",12,Ui.MUTED));
  scroll=new ScrollView(activity);cards=new LinearLayout(activity);cards.setOrientation(VERTICAL);scroll.addView(cards);addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  scroll.setOnDragListener((v,event)->{
   if(!(event.getLocalState() instanceof Photo))return false;
   if(event.getAction()==DragEvent.ACTION_DRAG_LOCATION)edgeScroll(event.getY());
   if(event.getAction()==DragEvent.ACTION_DRAG_ENDED)stopScroll();
   return true;
  });
  pendingPanel=new LinearLayout(activity);pendingPanel.setOrientation(VERTICAL);cards.addView(pendingPanel);
  addGroup=button("添加组合",()->{});cards.addView(addGroup);
  export=button("",save);Ui.style(export,true);LinearLayout.LayoutParams exportParams=new LinearLayout.LayoutParams(-1,dp(52));exportParams.topMargin=dp(8);addView(export,exportParams);
  refreshLocal();
 }
 private void notifyChanged(){refreshLocal();changed.run();}
 private void refreshLocal(){
  int y=scroll.getScrollY();List<String> pending=plan.unassigned();
  if(!pending.equals(renderedPending)){pendingPanel.removeAllViews();if(!pending.isEmpty()){pendingPanel.addView(label("待分配 "+pending.size()+" 张 · 拖到下方组合",14,0xffffb594));for(String id:pending)pendingPanel.addView(photoRow(byId.get(id)));}renderedPending=new ArrayList<>(pending);}
  pendingPanel.setVisibility(pending.isEmpty()?GONE:VISIBLE);
  int index=1,ordinal=0;boolean valid=true;
  for(int i=0;i<MomentsPlan.MAX_GROUPS;i++){
   List<String> group=plan.group(i);
   if(!group.equals(renderedGroups.get(i)) || plan.template(i)!=renderedTemplates[i] || plan.blend(i)!=renderedBlends[i]){
    if(groupCards[i]!=null)cards.removeView(groupCards[i]);
    groupCards[i]=renderCard(i);renderedGroups.set(i,plan.group(i));renderedTemplates[i]=plan.template(i);renderedBlends[i]=plan.blend(i);
   }
   LinearLayout card=groupCards[i];if(card==null)continue;
   if(cards.indexOfChild(card)!=index){if(card.getParent()!=null)cards.removeView(card);cards.addView(card,index);}index++;ordinal++;valid &= groupValid[i];
   if(dimensionLabels[i]!=null)dimensionLabels[i].setText("第 "+ordinal+" 张拼接尺寸 · "+dimensionLabels[i].getTag());
  }
  int empty=-1;for(int i=0;i<MomentsPlan.MAX_GROUPS;i++)if(plan.group(i).isEmpty()){empty=i;break;}
  final int target=empty;addGroup.setVisibility(empty<0?GONE:VISIBLE);addGroup.setOnClickListener(v->{if(target>=0)edit(target);});
  summary.setText("已选 "+sources.size()+" 张 · 将输出 "+plan.outputCount()+" 张长图（最多9张）");export.setText("保存 "+plan.outputCount()+" 张朋友圈长图");export.setEnabled(valid && pending.isEmpty() && plan.outputCount()>0);
  scroll.post(()->scroll.scrollTo(0,y));
 }
 private LinearLayout renderCard(int i) {
   final int slot=i;List<String> group=plan.group(i);if(group.isEmpty())return null;LinearLayout card=new LinearLayout(activity);card.setOrientation(VERTICAL);card.setPadding(dp(12),dp(12),dp(12),dp(12));Ui.round(card,Ui.SURFACE,20);
   LinearLayout.LayoutParams cardParams=new LinearLayout.LayoutParams(-1,-2);cardParams.bottomMargin=dp(10);card.setLayoutParams(cardParams);dimensionLabels[slot]=null;groupValid[slot]=true;
   card.setOnDragListener((v,event)->{
    if(!(event.getLocalState() instanceof Photo))return false;
    switch(event.getAction()) {
     case DragEvent.ACTION_DRAG_ENTERED:Ui.round(card,0xff33594d,20);break;
     case DragEvent.ACTION_DRAG_LOCATION:
      int[] cardAt=new int[2],scrollAt=new int[2];card.getLocationOnScreen(cardAt);scroll.getLocationOnScreen(scrollAt);edgeScroll(cardAt[1]-scrollAt[1]+event.getY());break;
     case DragEvent.ACTION_DRAG_EXITED:Ui.round(card,Ui.SURFACE,20);break;
     case DragEvent.ACTION_DROP:stopScroll();movePhoto((Photo)event.getLocalState(),slot);break;
     case DragEvent.ACTION_DRAG_ENDED:Ui.round(card,Ui.SURFACE,20);stopScroll();break;
    }
    return true;
   });
   LinearLayout heading=new LinearLayout(activity);heading.setGravity(Gravity.CENTER_VERTICAL);heading.setBaselineAligned(false);TextView title=label("组合 "+(i+1)+" · "+group.size()+" 张原片",16,INK);title.setTypeface(null,Typeface.BOLD);
   heading.addView(title,new LinearLayout.LayoutParams(0,-2,1));heading.addView(button("选入照片",()->edit(slot)),new LinearLayout.LayoutParams(dp(96),dp(48)));card.addView(heading);
   try {
    int[][] sizes=new int[group.size()][2];for(int j=0;j<group.size();j++){Photo p=byId.get(group.get(j));sizes[j]=new int[]{p.width,p.height};}
    Layout.Template chosen=Layout.effective(sizes,plan.template(slot));plan.setTemplate(slot,chosen);
    List<Photo> items=new ArrayList<>();for(String id:group)items.add(byId.get(id));
    card.addView(new TemplatePicker(activity,items,chosen,thumbnails::load,t->{plan.setTemplate(slot,t);notifyChanged();}));
    Layout base=Layout.preview(sizes,chosen);Layout layout=base.withBlend(plan.blend(slot).effectivePercent(chosen,items.size()));
    CollagePreview preview=new CollagePreview(activity,items,layout,dp(180),thumbnails::load);preview.setContentDescription("组合 "+(slot+1)+" 成品预览");preview.setOnClickListener(v->preview(slot));
    TextView limit=label("",13,0xffffb594);
    BlendSettings blend=plan.blend(slot);SeamControls controls=new SeamControls(activity,chosen==Layout.Template.STACK && items.size()>1,blend.enabled,blend.percent,(enabled,percent)->{plan.setBlend(slot,enabled,percent);renderedBlends[slot]=plan.blend(slot);updateEffect(slot,base,preview,limit);changed.run();});controls.setContentDescription("组合 "+(slot+1)+" 接缝设置");card.addView(controls);card.addView(limit);
    FrameLayout previewArea=new FrameLayout(activity);Ui.round(previewArea,Ui.BG,12);previewArea.addView(preview,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));card.addView(previewArea,new LinearLayout.LayoutParams(-1,-2));
    card.addView(button("放大预览",()->preview(slot)));dimensionLabels[slot]=label("",13,GREEN);card.addView(dimensionLabels[slot]);updateEffect(slot,base,preview,limit);
   } catch(IllegalArgumentException e){groupValid[slot]=false;card.addView(label(e.getMessage(),13,0xffffb594));}
   LinearLayout order=new LinearLayout(activity);order.setBaselineAligned(false);Button previous=button("成品前移",()->{plan.swapGroups(slot,slot-1);notifyChanged();});previous.setEnabled(i>0);
   Button next=button("成品后移",()->{plan.swapGroups(slot,slot+1);notifyChanged();});next.setEnabled(i<8);
   LinearLayout.LayoutParams previousParams=new LinearLayout.LayoutParams(0,dp(48),1);previousParams.rightMargin=dp(4);LinearLayout.LayoutParams nextParams=new LinearLayout.LayoutParams(0,dp(48),1);nextParams.leftMargin=dp(4);order.addView(previous,previousParams);order.addView(next,nextParams);LinearLayout.LayoutParams orderParams=new LinearLayout.LayoutParams(-1,dp(48));orderParams.topMargin=dp(4);orderParams.bottomMargin=dp(4);card.addView(order,orderParams);
   for(int j=0;j<group.size();j++) {
    final int position=j;Photo p=byId.get(group.get(j));LinearLayout row=photoRow(p);
    Button up=button("↑",()->{plan.swapPhoto(slot,position,position-1);notifyChanged();});up.setContentDescription("上移 "+p.name);up.setEnabled(j>0);
    Button down=button("↓",()->{plan.swapPhoto(slot,position,position+1);notifyChanged();});down.setContentDescription("下移 "+p.name);down.setEnabled(j<group.size()-1);
    LinearLayout.LayoutParams upParams=new LinearLayout.LayoutParams(dp(48),dp(48));upParams.rightMargin=dp(8);LinearLayout actions=(LinearLayout)row.findViewWithTag("photo_actions");actions.addView(up,upParams);actions.addView(down,new LinearLayout.LayoutParams(dp(48),dp(48)));card.addView(row);
   }
  return card;
 }

 private void updateEffect(int slot,Layout base,CollagePreview preview,TextView limit){
  Layout layout=base.withBlend(plan.blend(slot).effectivePercent(plan.template(slot),plan.group(slot).size()));preview.updateLayout(layout);groupValid[slot]=true;
  limit.setVisibility(layout.exportable()?GONE:VISIBLE);
  if(!layout.exportable())try{ExportSize.SHARE.apply(layout);limit.setText("当前尺寸超过 JPEG 上限，保存时请选择压缩分享版。");}catch(IllegalArgumentException error){groupValid[slot]=false;limit.setText(error.getMessage());}
  String dimensions=layout.width+" × "+layout.height+" 像素";dimensionLabels[slot].setTag(dimensions);int ordinal=0;for(int i=0;i<=slot;i++)if(!plan.group(i).isEmpty())ordinal++;dimensionLabels[slot].setText("第 "+ordinal+" 张拼接尺寸 · "+dimensions);
  boolean valid=plan.outputCount()>0 && plan.unassigned().isEmpty();for(int i=0;i<MomentsPlan.MAX_GROUPS;i++)if(!plan.group(i).isEmpty())valid &= groupValid[i];export.setEnabled(valid);
 }

 private int dp(int size){return Math.round(size*getResources().getDisplayMetrics().density);}
 private TextView label(String text,int size,int color){TextView t=new TextView(activity);t.setText(text);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(4),dp(3),dp(4),dp(3));return t;}
 private Button button(String text,Runnable action){return Ui.button(activity,text,action);}
 private List<String> ids(){List<String> ids=new ArrayList<>();for(Photo p:sources)ids.add(p.uri.toString());return ids;}
 private void regroup(String value) {
  try {
   int size=Integer.parseInt(value.trim());new MomentsPlan(ids(),size);
   showDialog(new AlertDialog.Builder(activity).setTitle("重新自动分组？").setMessage("将按当前选图顺序、每组"+size+"张重新分配全部照片，替换当前组合和顺序。")
    .setNegativeButton("保留当前组合",null).setPositiveButton("重新分组",(d,w)->{plan.regroup(size);notifyChanged();}).create());
  } catch(IllegalArgumentException e){String message=e instanceof NumberFormatException?"请输入大于0的每组张数":e.getMessage();showDialog(new AlertDialog.Builder(activity).setMessage(message).setPositiveButton("知道了",null).create());}
 }
 private void showDialog(AlertDialog dialog){if(activeDialog!=null)activeDialog.dismiss();activeDialog=dialog;dialog.setOnDismissListener(d->{if(activeDialog==dialog)activeDialog=null;});dialog.show();}
 @Override protected void onDetachedFromWindow(){stopScroll();if(activeDialog!=null)activeDialog.dismiss();if(fullScreen!=null)fullScreen.dismiss();super.onDetachedFromWindow();}
 private void edgeScroll(float y) {
  int direction=y<dp(72)?-1:y>scroll.getHeight()-dp(72)?1:0;
  if(direction!=scrollDirection){removeCallbacks(autoScroll);scrollDirection=direction;if(direction!=0)post(autoScroll);}
 }
 private void stopScroll(){scrollDirection=0;removeCallbacks(autoScroll);}
 private LinearLayout photoRow(Photo p) {
  LinearLayout container=new LinearLayout(activity);container.setOrientation(VERTICAL);container.setPadding(0,dp(4),0,dp(4));LinearLayout row=new LinearLayout(activity);row.setGravity(Gravity.CENTER_VERTICAL);row.setBaselineAligned(false);container.addView(row);
  ImageView image=new ImageView(activity);image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setContentDescription(p.name+"，长按拖动");row.addView(image,new LinearLayout.LayoutParams(dp(48),dp(48)));thumbnails.load(p,image,160);
  Ui.round(image,Ui.RAISED,8);TextView name=label(p.name,12,INK);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
  View.OnLongClickListener drag=v->v.startDragAndDrop(ClipData.newPlainText("照片",p.name),new View.DragShadowBuilder(image),p,0);
  image.setOnLongClickListener(drag);name.setOnLongClickListener(drag);
  if(remove!=null){Button discard=button("移除",()->remove.accept(p));discard.setContentDescription("从成图移除 "+p.name);row.addView(discard,new LinearLayout.LayoutParams(dp(64),dp(48)));}
  LinearLayout actions=new LinearLayout(activity);actions.setTag("photo_actions");actions.setGravity(Gravity.END);actions.setBaselineAligned(false);container.addView(actions);
  Button move=button("移到…",()->chooseTarget(p));move.setContentDescription("移动 "+p.name+" 到其他组合");LinearLayout.LayoutParams moveParams=new LinearLayout.LayoutParams(0,dp(48),1);moveParams.rightMargin=dp(8);actions.addView(move,moveParams);return container;
 }
 private void movePhoto(Photo photo,int target) {
  if(plan.group(target).contains(photo.uri.toString()))return;
  plan.movePhoto(photo.uri.toString(),target);Toast.makeText(activity,"已移到组合 "+(target+1),Toast.LENGTH_SHORT).show();notifyChanged();
 }
 private void chooseTarget(Photo photo) {
  LinearLayout choices=new LinearLayout(activity);choices.setOrientation(VERTICAL);
  LinearLayout source=photoRowForDialog(photo);choices.addView(source);
  for(int i=0;i<MomentsPlan.MAX_GROUPS;i++) {
   final int slot=i;List<String> group=plan.group(i);Button option=button("组合 "+(i+1)+" · "+group.size()+" 张"+(group.contains(photo.uri.toString())?"（当前）":""),()->{activeDialog.dismiss();movePhoto(photo,slot);});
   option.setEnabled(!group.contains(photo.uri.toString()));choices.addView(option);
   if(!group.isEmpty()){
    LinearLayout strip=new LinearLayout(activity);strip.setPadding(dp(8),0,dp(8),dp(8));
    for(int j=0;j<Math.min(4,group.size());j++){Photo p=byId.get(group.get(j));ImageView image=new ImageView(activity);image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setContentDescription(p.name);LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(48),dp(48));params.rightMargin=dp(4);strip.addView(image,params);thumbnails.load(p,image,160);}
    if(group.size()>4)strip.addView(label("+"+(group.size()-4),13,INK));strip.setOnClickListener(v->{activeDialog.dismiss();movePhoto(photo,slot);});strip.setEnabled(!group.contains(photo.uri.toString()));choices.addView(strip);
   }
  }
  ScrollView container=new ScrollView(activity);container.addView(choices);showDialog(new AlertDialog.Builder(activity).setTitle("将照片移到哪个组合？").setView(container).setNegativeButton("取消",null).create());
 }
 private LinearLayout photoRowForDialog(Photo photo) {
  LinearLayout row=new LinearLayout(activity);row.setGravity(Gravity.CENTER_VERTICAL);ImageView image=new ImageView(activity);image.setScaleType(ImageView.ScaleType.CENTER_CROP);row.addView(image,new LinearLayout.LayoutParams(dp(64),dp(64)));thumbnails.load(photo,image,160);row.addView(label(photo.name,14,INK),new LinearLayout.LayoutParams(0,-2,1));return row;
 }
 private void preview(int slot) {
  List<Photo> items=new ArrayList<>();for(String id:plan.group(slot))items.add(byId.get(id));
  if(fullScreen!=null)fullScreen.dismiss();fullScreen=new PhotoViewer(activity,items,"组合 "+(slot+1)+" · 成品预览",plan.template(slot),plan.blend(slot).effectivePercent(plan.template(slot),items.size()));fullScreen.show();
 }
 private void edit(int slot) {
  List<String> current=plan.group(slot);Set<String> chosen=new HashSet<>(current);boolean[] checked=new boolean[sources.size()];String[] labels=new String[sources.size()];
  Map<String,Integer> owners=new HashMap<>();for(int i=0;i<9;i++)for(String id:plan.group(i))owners.put(id,i+1);
  for(int i=0;i<sources.size();i++){Photo p=sources.get(i);String id=p.uri.toString();checked[i]=chosen.contains(id);labels[i]=(i+1)+". "+p.name+"（"+(owners.containsKey(id)?"组合"+owners.get(id):"待分配")+"）";}
  LinearLayout options=new LinearLayout(activity);options.setOrientation(VERTICAL);options.addView(label("点击选择，长按查看大图。其他组的照片会移入；取消的照片保留为待分配。",13,Ui.MUTED));
  GridView grid=new GridView(activity);grid.setNumColumns(3);grid.setVerticalSpacing(dp(4));grid.setHorizontalSpacing(dp(4));
  BaseAdapter adapter=new BaseAdapter(){public int getCount(){return sources.size();}public Object getItem(int i){return sources.get(i);}public long getItemId(int i){return i;}public android.view.View getView(int i,android.view.View recycled,android.view.ViewGroup parent){Photo photo=sources.get(i);FrameLayout cell=new FrameLayout(activity);ImageView image=new ImageView(activity);image.setScaleType(ImageView.ScaleType.CENTER_CROP);cell.addView(image,new FrameLayout.LayoutParams(-1,-1));thumbnails.load(photo,image,240);TextView badge=label((checked[i]?"✓ 选入 · ":"")+(owners.containsKey(photo.uri.toString())?"组合"+owners.get(photo.uri.toString()):"待分配"),12,0xffffffff);badge.setBackgroundColor(checked[i]?0xff1d6049:0xbb1e2828);cell.addView(badge,new FrameLayout.LayoutParams(-1,dp(30),Gravity.BOTTOM));cell.setContentDescription(photo.name+(checked[i]?"，选入":"，未选入"));cell.setOnClickListener(v->{checked[i]=!checked[i];notifyDataSetChanged();});cell.setOnLongClickListener(v->{if(fullScreen!=null)fullScreen.dismiss();fullScreen=new PhotoViewer(activity,sources,i,null);fullScreen.show();return true;});Ui.photoCell(cell,checked[i]);cell.setLayoutParams(new AbsListView.LayoutParams(-1,dp(116)));return cell;}};
  grid.setAdapter(adapter);options.addView(grid,new LinearLayout.LayoutParams(-1,dp(380)));
  showDialog(new AlertDialog.Builder(activity).setTitle("组合 "+(slot+1)+" · 选入照片").setView(options)
   .setNegativeButton("取消",null).setPositiveButton("应用组合",(d,w)->{
    Set<String> wanted=new HashSet<>();for(int i=0;i<sources.size();i++)if(checked[i])wanted.add(sources.get(i).uri.toString());
    List<String> ordered=new ArrayList<>();for(String id:current)if(wanted.remove(id))ordered.add(id);for(Photo p:sources)if(wanted.remove(p.uri.toString()))ordered.add(p.uri.toString());
    try{plan.setGroup(slot,ordered);notifyChanged();}catch(IllegalArgumentException e){Toast.makeText(activity,"选图记录已变化，请重新调整来源",Toast.LENGTH_LONG).show();}
   }).create());
 }
}
