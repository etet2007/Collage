package com.pinhaokan.collage.core;
import java.util.*;
final class MomentsPlanTest {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static List<String> ids(int n){List<String> list=new ArrayList<>();for(int i=1;i<=n;i++)list.add("photo"+i);return list;}
 static void run() {
  MomentsPlan p=new MomentsPlan(ids(9),3);check(p.outputGroups().size()==3,"9 photos / 3 should produce 3 long images");
  check(p.group(0).equals(Arrays.asList("photo1","photo2","photo3")),"Native selection order");
  p=new MomentsPlan(ids(27),3);check(p.outputGroups().size()==9 && p.unassigned().isEmpty(),"All27 photos used in9 groups");
  p=new MomentsPlan(ids(10),3);check(p.group(3).equals(Collections.singletonList("photo10")),"Incomplete last group preserved");
  try{new MomentsPlan(ids(28),3);throw new AssertionError("Photos silently dropped above9 groups");}catch(IllegalArgumentException expected){}
  try{new MomentsPlan(ids(3),0);throw new AssertionError("Zero group size accepted");}catch(IllegalArgumentException expected){}
  p=new MomentsPlan(ids(9),3);
  p.setGroup(0,Arrays.asList("photo1","photo4","photo3"));
  check(p.group(1).equals(Arrays.asList("photo5","photo6")),"Moving source must remove it from old group");
  check(p.unassigned().equals(Collections.singletonList("photo2")),"Removed source kept in unassigned pool");
  p.setGroup(1,Arrays.asList("photo2","photo5","photo6"));check(p.unassigned().isEmpty(),"Source reassignment");
  p.swapPhoto(0,0,1);check(p.group(0).equals(Arrays.asList("photo4","photo1","photo3")),"Within-image order");
  p.setTemplate(0,Layout.Template.LEFT);
  p.swapGroups(0,1);
  check(p.template(1)==Layout.Template.LEFT && p.template(0)==Layout.Template.STACK,"Template follows output group");check(p.group(0).equals(Arrays.asList("photo2","photo5","photo6")),"Output image order");
  List<List<String>> saved=p.snapshot();MomentsPlan restored=MomentsPlan.restore(ids(9),3,saved);
  restored.restoreTemplates(p.templateSnapshot());check(restored.template(1)==Layout.Template.LEFT,"Template restore");
  check(restored.snapshot().equals(saved),"Custom composition restore");
  restored.reconcile(Arrays.asList("photo1","photo2","photo4","new-photo"));
  check(restored.group(0).equals(Collections.singletonList("photo2")),"Removed photo cleaned");
  check(restored.unassigned().equals(Collections.singletonList("new-photo")),"New photo must not overwrite edited groups");
  List<List<String>> malformed=p.snapshot();malformed.get(2).add("photo1");
  try{MomentsPlan.restore(ids(9),3,malformed);throw new AssertionError("Duplicate restored source accepted");}catch(IllegalArgumentException expected){}
  p=new MomentsPlan(ids(10),3);List<List<String>> before=p.snapshot();
  try{p.regroup(1);throw new AssertionError("Excess groups accepted");}catch(IllegalArgumentException expected){}
  check(p.snapshot().equals(before),"Rejected regroup must not erase edits");
  before=p.snapshot();
  try{p.setGroup(0,Arrays.asList("photo1","unknown"));throw new AssertionError("Unknown source accepted");}catch(IllegalArgumentException expected){}
  check(p.snapshot().equals(before),"Rejected edit must not change groups");
  p=new MomentsPlan(ids(6),3);
  p.movePhoto("photo2",1);
  check(p.group(0).equals(Arrays.asList("photo1","photo3")),"Move retains other source photos");
  check(p.group(1).equals(Arrays.asList("photo4","photo5","photo6","photo2")),"Move appends to target");
  p.movePhoto("photo2",1);check(p.group(1).size()==4,"Dropping in same group is a no-op");
  p.movePhoto("photo1",8);check(p.group(8).equals(Collections.singletonList("photo1")),"Drop into empty slot");
  p.setGroup(0,Collections.emptyList());p.movePhoto("photo3",8);
  check(p.unassigned().isEmpty(),"Can move pending photo without losing any source");
  before=p.snapshot();
  try{p.movePhoto("unknown",0);throw new AssertionError("Unknown move accepted");}catch(IllegalArgumentException expected){}
  try{p.movePhoto("photo1",9);throw new AssertionError("Invalid target accepted");}catch(IllegalArgumentException expected){}
  check(p.snapshot().equals(before),"Rejected move is transactional");
  System.out.println("PASS: group counts, all photos retained, editing/moving, order, reconcile, restore and transactional rejection");
 }
}
