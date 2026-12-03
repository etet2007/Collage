package com.pinhaokan.collage.core;
import java.util.*;
final class MomentsBlendTest {
 static void check(boolean b,String m){CoreTest.check(b,m);}
 static void run(){
  MomentsPlan p=new MomentsPlan(Arrays.asList("a","b","c","d"),2);
  check(p.blend(0).effectivePercent(p.template(0),2)==0,"Default remains direct");
  p.setBlend(0,true,30);p.setBlend(1,true,10);
  check(p.blend(0).percent==30 && p.blend(1).percent==10,"Group widths independent");
  p.swapGroups(0,1);check(p.blend(1).percent==30 && p.group(1).equals(Arrays.asList("a","b")),"Blend follows output move");
  p.setTemplate(1,Layout.Template.PAIRS);check(p.blend(1).effectivePercent(p.template(1),2)==0,"Non-stack temporarily ignores blend");
  p.setTemplate(1,Layout.Template.STACK);check(p.blend(1).effectivePercent(p.template(1),2)==30,"Returning to stack restores width");
  check(p.blend(1).effectivePercent(p.template(1),1)==0,"Single source ignores blend");
  List<BlendSettings> saved=p.blendSnapshot();p.setBlend(1,false,5);p.restoreBlends(saved);check(p.blend(1).enabled && p.blend(1).percent==30,"Undo snapshot independent of later edits");
  try{p.setBlend(0,true,31);throw new AssertionError("Invalid accepted");}catch(IllegalArgumentException expected){}
  p.regroup(2);check(!p.blend(0).enabled && !p.blend(1).enabled && p.blend(0).percent==12,"Regroup resets effects");
  System.out.println("PASS: per-group blend defaults, independent widths, swap, template/single fallback, snapshots, regroup");
 }
}
