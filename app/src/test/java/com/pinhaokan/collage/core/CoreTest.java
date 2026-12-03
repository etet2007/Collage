package com.pinhaokan.collage.core;
public final class CoreTest {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 public static void main(String[] args) {
  Layout l=Layout.of(new int[][]{{3,2},{2,3}});
  check(l.width==2 && l.height==4,"Stack must use a shared width without upscaling");
  try{Layout.of(new int[][]{{100,40000},{100,30000}});throw new AssertionError("JPEG height limit accepted");}catch(IllegalArgumentException expected){}
  try{Layout.of(new int[][]{{65501,1}});throw new AssertionError("JPEG width limit accepted");}catch(IllegalArgumentException expected){}
  l=Layout.of(new int[][]{{65500,65500}});check(l.width==65500 && l.height==65500,"JPEG boundary refused");
  try{Layout.of(new int[][]{{1,Integer.MAX_VALUE},{1,1}});throw new AssertionError("Overflow accepted");}catch(IllegalArgumentException expected){}
  try{Layout.of(new int[0][]);throw new AssertionError("Empty accepted");}catch(IllegalArgumentException expected){}
  String[] wanted={"ABCDEF","CBAFED","FEDCBA","DEFABC","ADBECF","DAEBFC","FCEBDA","CFBEAD"};
  for(int o=1;o<=8;o++) {
   Orientation m=new Orientation(3,2,o);StringBuilder s=new StringBuilder();
   for(int y=0;y<m.height;y++)for(int x=0;x<m.width;x++)s.append("ABCDEF".charAt(m.sourceY(x,y)*3+m.sourceX(x,y)));
   check(wanted[o-1].equals(s.toString()),"EXIF "+o+": "+s);
  }
  ExportSizeTest.run();
  TemplateTest.run();
  BlendTest.run();
  MomentsPlanTest.run();
  MomentsBlendTest.run();
  System.out.println("PASS: scaled stack sizes, JPEG limits/boundary, overflow, empty input, all8 EXIF mappings");
 }
}
