package com.pinhaokan.collage;
import android.content.Context;
import android.view.View;
import android.widget.*;
/** Compact local-effect controls; dragging refreshes the image, not the controls or source inspection. */
final class SeamControls extends LinearLayout {
 interface Changed {void update(boolean enabled,int percent);}
 SeamControls(Context context,boolean supported,boolean enabled,int percent,Changed changed){
  super(context);setOrientation(VERTICAL);
  RadioGroup modes=new RadioGroup(context);modes.setOrientation(HORIZONTAL);
  RadioButton direct=new RadioButton(context),blend=new RadioButton(context);direct.setId(View.generateViewId());blend.setId(View.generateViewId());direct.setText("直接拼接");blend.setText("渐变融合");direct.setTextColor(Ui.INK);blend.setTextColor(Ui.INK);direct.setMinHeight(Ui.dp(context,48));blend.setMinHeight(Ui.dp(context,48));modes.addView(direct,new LayoutParams(0,-2,1));modes.addView(blend,new LayoutParams(0,-2,1));modes.check(supported && enabled?blend.getId():direct.getId());blend.setEnabled(supported);addView(modes);
  LinearLayout options=new LinearLayout(context);options.setOrientation(VERTICAL);TextView label=new TextView(context);label.setTextColor(Ui.INK);label.setTextSize(13);label.setText("过渡宽度："+percent+"%");options.addView(label);
  SeekBar width=new SeekBar(context);width.setMax(30);width.setProgress(percent);width.setContentDescription("渐变过渡宽度");options.addView(width,new LayoutParams(-1,Ui.dp(context,48)));
  TextView warning=new TextView(context);warning.setText("重叠边缘会混合，成品稍短；人物和文字可能重影。");warning.setTextColor(Ui.MUTED);warning.setTextSize(12);options.addView(warning);addView(options);options.setVisibility(supported && enabled?VISIBLE:GONE);
  if(!supported){TextView hint=new TextView(context);hint.setText("渐变适用于至少两张照片的逐张竖排");hint.setTextColor(Ui.MUTED);hint.setTextSize(12);addView(hint);}
  modes.setOnCheckedChangeListener((group,id)->{boolean active=id==blend.getId();options.setVisibility(active?VISIBLE:GONE);changed.update(active,width.getProgress());});
  width.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int value,boolean user){label.setText("过渡宽度："+value+"%");changed.update(modes.getCheckedRadioButtonId()==blend.getId(),value);}});
 }
}
