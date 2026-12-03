package com.pinhaokan.collage.core;
final class ExportSizeTest {
 static void run(){
  Layout large=Layout.preview(new int[][]{{4000,3000},{4000,3000}},Layout.Template.STACK);
  Layout small=large.resize(2560);
  CoreTest.check(small.width==1707 && small.height==2560,"Sharing output must bound the longest edge: "+small.width+"x"+small.height);
  CoreTest.check(small.cells[0].bottom==small.cells[1].top && small.cells[1].bottom==2560,"Scaled rows must meet without gaps");
  Layout pairs=Layout.preview(new int[][]{{3000,4000},{3000,4000},{3000,4000}},Layout.Template.PAIRS).resize(2560);long covered=0;for(Layout.Cell c:pairs.cells)covered+=(long)c.width()*c.height();CoreTest.check(covered==(long)pairs.width*pairs.height,"Portrait pairs compressed without gaps");
  Layout tiny=Layout.of(new int[][]{{800,600}});CoreTest.check(tiny.resize(2560)==tiny,"Small images must not be enlarged");
  for(Layout.Template t:Layout.available(new int[][]{{4000,3000},{3000,4000},{4000,3000}})){
   Layout a=Layout.preview(new int[][]{{4000,3000},{3000,4000},{4000,3000}},t).resize(2560);
   CoreTest.check(Math.max(a.width,a.height)<=2560,"Every template must obey output limit");
   long area=0;for(Layout.Cell c:a.cells){CoreTest.check(c.width()>0 && c.height()>0,"No photo may disappear");area+=(long)c.width()*c.height();}
   CoreTest.check(area==(long)a.width*a.height,"Cells must cover compressed canvas");
  }
  CoreTest.check(Layout.preview(new int[][]{{4000,40000},{4000,40000}},Layout.Template.STACK).resize(2560).exportable(),"Compression must allow oversized layouts");
  Layout narrow=Layout.preview(new int[][]{{2,40000},{2,40000}},Layout.Template.STACK).resize(2560);CoreTest.check(narrow.width==1 && narrow.cells[0].right==1 && narrow.cells[1].bottom==2560,"Very narrow canvas must retain its edge");
  try{Layout.preview(new int[][]{{1,1},{1,100000}},Layout.Template.STACK).resize(2560);throw new AssertionError("Collapsed photo accepted");}catch(IllegalArgumentException expected){}
  System.out.println("PASS: bounded export size, no upscaling, shared cell edges, templates and oversized input");
 }
}
