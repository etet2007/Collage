package com.pinhaokan.collage.core;
import java.util.*;
/** Shared output geometry. Full sources retain their ratio; optional overlaps mix their edges. */
public final class Layout {
 public enum Template {
  STACK("逐张竖排"),PAIRS("竖图并排"),LEFT("竖图在左"),RIGHT("竖图在右");
  public final String label;Template(String label){this.label=label;}
  public static Template restore(String value){try{return valueOf(value);}catch(IllegalArgumentException|NullPointerException e){return STACK;}}
 }
 public static final class Cell {
  public final int source,left,top,right,bottom;
  Cell(int source,int left,int top,int right,int bottom){this.source=source;this.left=left;this.top=top;this.right=right;this.bottom=bottom;}
  public int width(){return right-left;}public int height(){return bottom-top;}
 }
 public final int width,height;public final Cell[] cells;public final Template template;
 private Layout(int width,int height,Cell[] cells,Template template){this.width=width;this.height=height;this.cells=cells;this.template=template;}
 private static void validate(int[][] sizes){if(sizes.length==0)throw new IllegalArgumentException("请先选择照片");for(int[] s:sizes)if(s==null || s.length!=2 || s[0]<=0 || s[1]<=0)throw new IllegalArgumentException("照片尺寸无效");}
 public static List<Template> available(int[][] sizes){
  validate(sizes);List<Template> result=new ArrayList<>();result.add(Template.STACK);int landscape=0,portrait=0;
  for(int i=0;i<sizes.length;i++){if(sizes[i][0]>sizes[i][1])landscape++;if(sizes[i][0]<sizes[i][1])portrait++;}
  for(int i=1;i<sizes.length;i++)if(sizes[i-1][0]<sizes[i-1][1] && sizes[i][0]<sizes[i][1]){result.add(Template.PAIRS);break;}
  if(sizes.length==3 && landscape==2 && portrait==1){result.add(Template.LEFT);result.add(Template.RIGHT);}return result;
 }
 public static Template effective(int[][] sizes,Template requested){return available(sizes).contains(requested)?requested:Template.STACK;}
 public static Layout of(int[][] sizes){return of(sizes,Template.STACK);}
 /** Apply once to a direct STACK layout, before export scaling. */
 public Layout withBlend(int percent){
  if(percent<0 || percent>30)throw new IllegalArgumentException("渐变宽度应为0至30%");
  if(percent==0 || template!=Template.STACK || cells.length<2)return this;
  if(hasBlend())throw new IllegalStateException("请从直接拼接布局设置渐变");
  Cell[] mixed=new Cell[cells.length];int removed=0;
  for(int i=0;i<cells.length;i++){Cell c=cells[i];if(i>0){int shorter=Math.min(cells[i-1].height(),c.height());removed+=Math.min((shorter-1)/2,(int)((long)shorter*percent/100));}mixed[i]=new Cell(c.source,c.left,c.top-removed,c.right,c.bottom-removed);}
  return new Layout(width,height-removed,mixed,template);
 }
 public int overlapBefore(int source){return template==Template.STACK && source>0?Math.max(0,cells[source-1].bottom-cells[source].top):0;}
 public boolean hasBlend(){for(int i=1;i<cells.length;i++)if(overlapBefore(i)>0)return true;return false;}
 public Layout resize(int maxEdge){
  if(maxEdge<1)throw new IllegalArgumentException("导出尺寸无效");
  int longest=Math.max(width,height);if(longest<=maxEdge)return this;
  double ratio=maxEdge/(double)longest;int w=Math.max(1,(int)Math.round(width*ratio)),h=Math.max(1,(int)Math.round(height*ratio));Cell[] scaled=new Cell[cells.length];double rx=w/(double)width,ry=h/(double)height;
  for(int i=0;i<cells.length;i++){Cell c=cells[i];int left=(int)Math.round(c.left*rx),right=(int)Math.round(c.right*rx),top=(int)Math.round(c.top*ry),bottom=(int)Math.round(c.bottom*ry);
   if(right<=left || bottom<=top)throw new IllegalArgumentException("照片过多或比例过长，压缩后部分照片不足1像素，请减少照片或分组");
   scaled[i]=new Cell(c.source,left,top,right,bottom);
  }
  return new Layout(w,h,scaled,template);
 }
 public boolean exportable(){return width<=65500 && height<=65500;}
 public static Layout of(int[][] sizes,Template requested){Layout result=preview(sizes,requested);if(!result.exportable())throw new IllegalArgumentException("JPEG成品单边不能超过65500像素，请减少照片或分批拼接");return result;}
 public static Layout preview(int[][] sizes,Template requested){
  Template template=effective(sizes,requested);Cell[] cells=new Cell[sizes.length];
  if(template==Template.LEFT || template==Template.RIGHT){
   int portrait=-1;List<Integer> horizontal=new ArrayList<>();for(int i=0;i<sizes.length;i++){if(sizes[i][0]<sizes[i][1])portrait=i;else horizontal.add(i);}
   int a=horizontal.get(0),b=horizontal.get(1);double q1=sizes[a][1]/(double)sizes[a][0],q2=sizes[b][1]/(double)sizes[b][0],side=1/(q1+q2),pRatio=sizes[portrait][0]/(double)sizes[portrait][1];
   double naturalHeight=Math.min(sizes[portrait][1],Math.min(sizes[a][0]/side,sizes[b][0]/side));
   int h=dimension(Math.floor(naturalHeight));int pw=Math.max(1,(int)Math.floor(h*pRatio)),hw=Math.max(1,(int)Math.floor(h*side));int w=dimension((long)pw+hw);
   int split=Math.max(1,Math.min(h-1,(int)Math.round(h*q1/(q1+q2))));if(h<2)throw new IllegalArgumentException("照片尺寸过小，无法使用左右模板");
   int px=template==Template.LEFT?0:hw,hx=template==Template.LEFT?pw:0;
   cells[portrait]=new Cell(portrait,px,0,px+pw,h);cells[a]=new Cell(a,hx,0,hx+hw,split);cells[b]=new Cell(b,hx,split,hx+hw,h);
   return new Layout(w,h,cells,template);
  }
  List<int[]> rows=new ArrayList<>();double naturalWidth=Double.MAX_VALUE;
  for(int i=0;i<sizes.length;i++){
   int first=i;boolean pair=template==Template.PAIRS && i+1<sizes.length && sizes[i][0]<sizes[i][1] && sizes[i+1][0]<sizes[i+1][1];int last=pair?++i:first;
   rows.add(new int[]{first,last});double ratios=0,minHeight=Double.MAX_VALUE;for(int j=first;j<=last;j++){ratios+=sizes[j][0]/(double)sizes[j][1];minHeight=Math.min(minHeight,sizes[j][1]);}naturalWidth=Math.min(naturalWidth,ratios*minHeight);
  }
  int w=dimension(Math.floor(naturalWidth));long y=0;
  for(int[] row:rows){double ratios=0;for(int i=row[0];i<=row[1];i++)ratios+=sizes[i][0]/(double)sizes[i][1];int h=dimension(Math.max(1,Math.round(w/ratios)));int bottom=dimension(y+h);int split=row[0]==row[1]?w:Math.max(1,Math.min(w-1,(int)Math.round(w*(sizes[row[0]][0]/(double)sizes[row[0]][1])/ratios)));
   if(row[0]!=row[1] && w<2)throw new IllegalArgumentException("照片尺寸过小，无法并排");
   cells[row[0]]=new Cell(row[0],0,(int)y,split,bottom);if(row[0]!=row[1])cells[row[1]]=new Cell(row[1],split,(int)y,w,bottom);y=bottom;
  }
  return new Layout(w,(int)y,cells,template);
 }
 private static int dimension(double value){if(!Double.isFinite(value)||value>Integer.MAX_VALUE)throw new IllegalArgumentException("拼图尺寸过大，请减少照片或分批拼接");if(value<1)throw new IllegalArgumentException("照片尺寸过小，无法拼接");return (int)value;}
}
