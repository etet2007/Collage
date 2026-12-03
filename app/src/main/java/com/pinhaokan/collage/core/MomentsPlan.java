package com.pinhaokan.collage.core;
import java.util.*;
/** Nine editable slots. Each source belongs to at most one output; unused sources stay visible. */
public final class MomentsPlan {
 public static final int MAX_GROUPS=9;
 private List<String> sources;
 private final List<List<String>> groups=new ArrayList<>();
 private int perGroup;
 private final List<Layout.Template> templates=new ArrayList<>(Collections.nCopies(MAX_GROUPS,Layout.Template.STACK));
 private final List<BlendSettings> blends=new ArrayList<>(Collections.nCopies(MAX_GROUPS,BlendSettings.OFF));
 public BlendSettings blend(int slot){return blends.get(slot);}
 public void setBlend(int slot,boolean enabled,int percent){blends.set(slot,new BlendSettings(enabled,percent));}
 public List<BlendSettings> blendSnapshot(){return new ArrayList<>(blends);}
 public void restoreBlends(List<BlendSettings> saved){for(int i=0;i<MAX_GROUPS;i++)blends.set(i,i<saved.size() && saved.get(i)!=null?saved.get(i):BlendSettings.OFF);}
 public Layout.Template template(int slot){return templates.get(slot);}
 public void setTemplate(int slot,Layout.Template template){templates.set(slot,template==null?Layout.Template.STACK:template);}
 public List<String> templateSnapshot(){List<String> result=new ArrayList<>();for(Layout.Template t:templates)result.add(t.name());return result;}
 public void restoreTemplates(List<String> saved){for(int i=0;i<MAX_GROUPS;i++)templates.set(i,i<saved.size()?Layout.Template.restore(saved.get(i)):Layout.Template.STACK);}
 public MomentsPlan(List<String> sources,int perGroup) {
  this.sources=validatedSources(sources);
  for(int i=0;i<MAX_GROUPS;i++)groups.add(new ArrayList<>());
  regroup(perGroup);
 }
 private MomentsPlan(List<String> sources,int perGroup,List<List<String>> saved) {
  this.sources=validatedSources(sources);
  if(perGroup<=0 || saved.size()!=MAX_GROUPS)throw new IllegalArgumentException("分组记录无效");
  this.perGroup=perGroup;Set<String> known=new HashSet<>(sources),used=new HashSet<>();
  for(List<String> slot:saved) {
   List<String> kept=new ArrayList<>();
   for(String id:slot)if(known.contains(id)){if(!used.add(id))throw new IllegalArgumentException("分组记录中有重复照片");kept.add(id);}
   groups.add(kept);
  }
 }
 public static MomentsPlan restore(List<String> sources,int perGroup,List<List<String>> groups){return new MomentsPlan(sources,perGroup,groups);}
 private static List<String> validatedSources(List<String> source) {
  LinkedHashSet<String> unique=new LinkedHashSet<>();
  for(String id:source)if(id==null || id.isEmpty() || !unique.add(id))throw new IllegalArgumentException("来源照片无效或重复");
  return new ArrayList<>(unique);
 }
 public List<String> group(int i){return new ArrayList<>(groups.get(i));}
 public int outputCount(){int count=0;for(List<String> group:groups)if(!group.isEmpty())count++;return count;}
 public List<List<String>> outputGroups() {
  if(!unassigned().isEmpty())throw new IllegalArgumentException("还有照片待分配，请先调整来源或重新自动分组");
  List<List<String>> result=new ArrayList<>();for(List<String> group:groups)if(!group.isEmpty())result.add(new ArrayList<>(group));return result;
 }
 public List<List<String>> snapshot(){List<List<String>> copy=new ArrayList<>();for(List<String> group:groups)copy.add(new ArrayList<>(group));return copy;}
 public List<String> unassigned() {
  Set<String> used=new HashSet<>();for(List<String> group:groups)used.addAll(group);
  List<String> result=new ArrayList<>();for(String id:sources)if(!used.contains(id))result.add(id);return result;
 }
 public void setGroup(int i,List<String> selected) {
  if(i<0 || i>=MAX_GROUPS)throw new IllegalArgumentException("分组序号无效");
  List<String> chosen=validatedSources(selected);Set<String> known=new HashSet<>(sources);
  if(!known.containsAll(chosen))throw new IllegalArgumentException("照片不在当前选图中");
  Set<String> moved=new HashSet<>(chosen);for(List<String> slot:groups)slot.removeIf(moved::contains);
  groups.set(i,chosen);
 }
 public void movePhoto(String id,int target) {
  if(target<0 || target>=MAX_GROUPS || !sources.contains(id))throw new IllegalArgumentException("照片或目标组合无效");
  if(groups.get(target).contains(id))return;
  for(List<String> slot:groups)slot.remove(id);
  groups.get(target).add(id);
 }
 public void swapPhoto(int group,int from,int to){Collections.swap(groups.get(group),from,to);}
 public void swapGroups(int from,int to){Collections.swap(groups,from,to);Collections.swap(templates,from,to);Collections.swap(blends,from,to);}
 public void reconcile(List<String> selected) {
  List<String> valid=validatedSources(selected);Set<String> known=new HashSet<>(valid);
  for(List<String> slot:groups)slot.removeIf(id->!known.contains(id));sources=valid;
 }
 public void regroup(int size) {
  if(size<=0)throw new IllegalArgumentException("每组张数必须大于0");
  if(((long)sources.size()+size-1)/size>MAX_GROUPS)throw new IllegalArgumentException("最多输出9张长图；当前照片请设置每组至少"+((sources.size()+8)/9)+"张");
  Collections.fill(blends,BlendSettings.OFF);Collections.fill(templates,Layout.Template.STACK);for(List<String> slot:groups)slot.clear();for(int i=0;i<sources.size();i++)groups.get(i/size).add(sources.get(i));perGroup=size;
 }
 public int perGroup(){return perGroup;}
}
