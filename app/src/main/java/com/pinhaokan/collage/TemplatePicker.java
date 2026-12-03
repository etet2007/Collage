package com.pinhaokan.collage;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import com.pinhaokan.collage.core.Layout;
import java.util.*;
/** Applicable templates rendered with the user's photos, with a visible selected state. */
final class TemplatePicker extends HorizontalScrollView {
 interface Choose {void select(Layout.Template template);}
 TemplatePicker(Context context,List<Photo> photos,Layout.Template selected,CollagePreview.Thumbnails thumbnails,Choose choose){
  super(context);setHorizontalScrollBarEnabled(false);LinearLayout row=new LinearLayout(context);addView(row);int[][] sizes=CollagePreview.sizes(photos);
  for(Layout.Template template:Layout.available(sizes)){
   Layout layout;try{layout=Layout.preview(sizes,template);}catch(IllegalArgumentException e){continue;}
   LinearLayout card=new LinearLayout(context);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER);card.setPadding(dp(8),dp(8),dp(8),dp(4));
   GradientDrawable background=Ui.shape(context,Ui.SURFACE,12);background.setStroke(dp(template==selected?2:1),template==selected?Ui.ACCENT:Ui.RAISED);card.setBackground(background);
   card.setSelected(template==selected);card.setContentDescription("模板："+template.label+(template==selected?"，已选":""));card.setOnClickListener(v->choose.select(template));
   FrameLayout area=new FrameLayout(context);CollagePreview preview=new CollagePreview(context,photos,layout,dp(72),thumbnails);area.addView(preview,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));card.addView(area,new LinearLayout.LayoutParams(-1,dp(76)));
   TextView label=new TextView(context);label.setText((template==selected?"✓ ":"")+template.label);label.setTextColor(template==selected?Ui.ACCENT:Ui.INK);label.setTextSize(13);label.setGravity(Gravity.CENTER);card.addView(label,new LinearLayout.LayoutParams(-1,dp(28)));
   LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(120),-2);params.rightMargin=dp(8);row.addView(card,params);
  }
 }
 private int dp(int value){return Ui.dp(getContext(),value);}
}
