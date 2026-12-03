package com.pinhaokan.collage.core;
final class BlendTest {
 static void check(boolean ok,String message){CoreTest.check(ok,message);}
 static void run(){
  Layout direct=Layout.preview(new int[][]{{100,100},{100,100}},Layout.Template.STACK);
  Layout blend=direct.withBlend(30);
  check(blend.height==170 && blend.cells[1].top==70,"Overlap shortens output without cropping");
  check(blend.cells[0].height()==100 && blend.cells[1].height()==100,"Both full photos retain geometry");
  check(blend.overlapBefore(1)==30 && blend.hasBlend(),"Transition follows adjacent bounds");
  check(direct.withBlend(0)==direct && !direct.hasBlend(),"Zero keeps direct output");
  Layout three=Layout.preview(new int[][]{{100,1000},{100,10},{100,1000}},Layout.Template.STACK).withBlend(30);
  check(three.height==2004 && three.cells[2].top>=three.cells[0].bottom,"Short middle photo never receives three layers");
  Layout tiny=Layout.preview(new int[][]{{10,1},{10,1}},Layout.Template.STACK).withBlend(30);
  check(tiny.height==2 && !tiny.hasBlend(),"One pixel sources cannot overlap");
  check(!Layout.preview(new int[][]{{100,100}},Layout.Template.STACK).withBlend(30).hasBlend(),"Single source remains unchanged");
  Layout pairs=Layout.preview(new int[][]{{100,200},{100,200}},Layout.Template.PAIRS);
  check(pairs.withBlend(30)==pairs,"Other templates ignore blend");
  Layout share=ExportSize.SHARE.apply(Layout.preview(new int[][]{{2000,3000},{2000,3000}},Layout.Template.STACK).withBlend(30));
  check(share.height==2560 && share.width==1004 && share.overlapBefore(1)==452,"Share scales overlaps with photo bounds");
  try{direct.withBlend(31);throw new AssertionError("Invalid percentage accepted");}catch(IllegalArgumentException expected){}
  System.out.println("PASS: blend overlap, full geometry, zero/single/template fallback, short middle, share scaling");
 }
}
