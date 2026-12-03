package com.pinhaokan.collage.core;
import java.util.*;
final class TemplateTest {
 static void check(boolean ok,String message){CoreTest.check(ok,message);}
 static void run() {
  int[][] sizes={{1500,1000},{1600,900},{800,1200}};
  for(Layout.Template t:Layout.Template.values()) {
   if(!Layout.available(sizes).contains(t))continue;
   Layout l=Layout.of(sizes,t);coverage(l);
   for(Layout.Cell c:l.cells){int[] s=sizes[c.source];check(Math.abs(c.width()/(double)c.height()-s[0]/(double)s[1])<.006,"Ratio preserved "+t);check(c.width()<=s[0]+1 && c.height()<=s[1]+1,"No upscaling");}
   if(t==Layout.Template.LEFT)check(l.cells[2].left==0,"Portrait left");
   if(t==Layout.Template.RIGHT)check(l.cells[2].right==l.width,"Portrait right");
  }
  Layout p=Layout.of(new int[][]{{600,900},{800,1200},{1200,800},{500,1000}},Layout.Template.PAIRS);coverage(p);check(p.cells[0].top==p.cells[1].top && p.cells[0].right==p.cells[1].left,"Adjacent portraits share a row");check(p.cells[3].width()==p.width,"Odd portrait fills row");
  check(Layout.available(new int[][]{{10,10},{10,20},{10,20}}).equals(Arrays.asList(Layout.Template.STACK,Layout.Template.PAIRS)),"Square isn't landscape");
  check(Layout.effective(new int[][]{{20,10}},Layout.Template.LEFT)==Layout.Template.STACK,"Invalid template falls back");
  int[][] huge={{4000,3000},{4000,3000},{2000,64000}};check(!Layout.preview(huge,Layout.Template.STACK).exportable(),"Too tall default still has preview");check(Layout.of(huge,Layout.Template.LEFT).exportable(),"Compact template remains exportable");
  Random r=new Random(42);
  for(int i=0;i<100;i++){int[][] a={{100+r.nextInt(1000),50},{100+r.nextInt(1000),70},{60,100+r.nextInt(1000)}};for(Layout.Template t:Layout.available(a))coverage(Layout.of(a,t));}
  System.out.println("PASS: templates, coverage, aspect ratios, no upscaling, odd portrait, fallback");
 }
 static void coverage(Layout l){long area=0;for(Layout.Cell c:l.cells){check(c.left>=0 && c.top>=0 && c.right<=l.width && c.bottom<=l.height && c.width()>0 && c.height()>0,"Cell bounds");area+=(long)c.width()*c.height();}check(area==(long)l.width*l.height,"No blank space");for(int i=0;i<l.cells.length;i++)for(int j=0;j<i;j++){Layout.Cell a=l.cells[i],b=l.cells[j];check(Math.min(a.right,b.right)<=Math.max(a.left,b.left)||Math.min(a.bottom,b.bottom)<=Math.max(a.top,b.top),"No overlap");}}
}
