package com.pinhaokan.collage.core;
/** Immutable launch-local effect setting, safe to retain in undo snapshots. */
public final class BlendSettings {
 public static final BlendSettings OFF=new BlendSettings(false,12);
 public final boolean enabled;public final int percent;
 public BlendSettings(boolean enabled,int percent){if(percent<0 || percent>30)throw new IllegalArgumentException("渐变宽度应为0至30%");this.enabled=enabled;this.percent=percent;}
 public int effectivePercent(Layout.Template template,int count){return enabled && count>1 && template==Layout.Template.STACK?percent:0;}
}
