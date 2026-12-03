package com.pinhaokan.collage.core;
/** App-defined export profiles. Existing callers retain full resolution and quality. */
public enum ExportSize {
 FULL("保持当前分辨率",100),SHARE("压缩分享版",90);
 public final String label;public final int quality;
 ExportSize(String label,int quality){this.label=label;this.quality=quality;}
 public Layout apply(Layout layout){Layout output=this==SHARE?layout.resize(2560):layout;if(!output.exportable())throw new IllegalArgumentException("JPEG成品单边不能超过65500像素，请选择压缩分享版或减少照片");return output;}
 public static ExportSize restore(String value){try{return valueOf(value);}catch(IllegalArgumentException|NullPointerException e){return FULL;}}
}
