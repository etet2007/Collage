package com.pinhaokan.collage;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageButton;
import android.view.View;

/** Shared native visual language for gallery, editing, dialogs and fullscreen controls. */
final class Ui {
 static final int BG=0xff111717,SURFACE=0xff1e2828,RAISED=0xff2a3535,INK=0xfff2f6f4,MUTED=0xffa5b3b0,ACCENT=0xff91f8cf,ON_ACCENT=0xff092f24;
 private Ui() {}
 static int dp(Context context,int value){return Math.round(value*context.getResources().getDisplayMetrics().density);}
 static GradientDrawable shape(Context context,int color,int radius){GradientDrawable shape=new GradientDrawable();shape.setColor(color);shape.setCornerRadius(dp(context,radius));return shape;}
 static void round(View view,int color,int radius){view.setBackground(shape(view.getContext(),color,radius));view.setClipToOutline(true);}
 static Button button(Context context,String text,Runnable action) {
  Button button=new Button(context);button.setText(text);button.setAllCaps(false);button.setTextSize(14);button.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
  button.setGravity(Gravity.CENTER);button.setIncludeFontPadding(false);
  button.setMinWidth(0);button.setMinimumWidth(0);button.setMinHeight(dp(context,48));button.setMinimumHeight(dp(context,48));
  button.setPadding(dp(context,12),0,dp(context,12),0);button.setElevation(0);button.setStateListAnimator(null);
  style(button,false);button.setOnClickListener(v->action.run());
  if(text.equals("↑") || text.equals("↓")){button.setText("");Drawable arrow=icon(context,text.equals("↑")?R.drawable.ic_arrow_upward:R.drawable.ic_arrow_downward,INK);arrow.setTintList(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{0xff586863,INK}));button.setCompoundDrawablesRelativeWithIntrinsicBounds(arrow,null,null,null);button.setPadding(dp(context,12),0,dp(context,12),0);}
  return button;
 }
 static void style(Button button,boolean primary){
  button.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{MUTED,primary?ON_ACCENT:INK}));
  StateListDrawable states=new StateListDrawable();states.addState(new int[]{-android.R.attr.state_enabled},shape(button.getContext(),RAISED,primary?28:14));states.addState(new int[]{},shape(button.getContext(),primary?ACCENT:SURFACE,primary?28:14));
  button.setBackgroundTintList(null);button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3391f8cf),states,null));
 }
 /** Draw selection above the photo on the same rounded contour, without resizing content. */
 static void photoCell(android.widget.FrameLayout cell,boolean selected){
  cell.setPadding(0,0,0,0);round(cell,SURFACE,8);
  if(selected){GradientDrawable border=shape(cell.getContext(),android.graphics.Color.TRANSPARENT,8);border.setStroke(dp(cell.getContext(),2),ACCENT);cell.setForeground(border);}else cell.setForeground(null);
 }

 static void spaceRow(android.widget.LinearLayout row){for(int i=0;i<row.getChildCount();i++){android.widget.LinearLayout.LayoutParams p=(android.widget.LinearLayout.LayoutParams)row.getChildAt(i).getLayoutParams();p.leftMargin=dp(row.getContext(),3);p.rightMargin=dp(row.getContext(),3);row.getChildAt(i).setLayoutParams(p);}}
 static Drawable icon(Context c,int resource,int color){Drawable d=c.getDrawable(resource).mutate();d.setTint(color);return d;}
 static ImageButton iconButton(Context c,int resource,String label,Runnable action){ImageButton b=new ImageButton(c);b.setImageDrawable(icon(c,resource,INK));b.setContentDescription(label);b.setPadding(dp(c,12),dp(c,12),dp(c,12),dp(c,12));b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3391f8cf),shape(c,BG,24),null));b.setOnClickListener(v->action.run());return b;}
}
