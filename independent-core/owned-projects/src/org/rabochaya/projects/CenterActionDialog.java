package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Command list entered from the map's center marker. */
final class CenterActionDialog {
 private static final int INK=0xffedf1e8;
 private final Activity activity;
 private final LinearLayout list;
 private final AlertDialog dialog;

 CenterActionDialog(Activity activity,String title){
  this.activity=activity;
  list=new LinearLayout(activity);
  list.setOrientation(LinearLayout.VERTICAL);
  ScrollView scroll=new ScrollView(activity);
  scroll.addView(list);
  dialog=WorkspaceUi.recordedSettingsDialog(activity,WorkspaceUi.recordedSettingsBuilder(activity)
    .setTitle(title).setView(scroll).setNegativeButton("Отмена",null));
 }

 void heading(String title){
  TextView heading=text(title,11,Typeface.NORMAL);
  heading.setPadding(dp(16),dp(6),dp(16),dp(4));
  list.addView(heading);
 }

 void command(String title,String description,String icon,Runnable action){
  LinearLayout row=new LinearLayout(activity);
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setMinimumHeight(dp(48));
  row.setPadding(dp(16),dp(5),dp(16),dp(5));
  row.setBackgroundResource(android.R.drawable.list_selector_background);
  android.widget.ImageView image=new android.widget.ImageView(activity);
  Drawable glyph=MapHud.controlIcon(activity,icon);
  image.setImageDrawable(glyph);
  LinearLayout.LayoutParams imageLayout=new LinearLayout.LayoutParams(dp(18),dp(18));
  imageLayout.rightMargin=dp(12);
  row.addView(image,imageLayout);
  LinearLayout copy=new LinearLayout(activity);
  copy.setOrientation(LinearLayout.VERTICAL);
  copy.addView(text(title,15,Typeface.NORMAL));
  copy.addView(text(description,11,Typeface.ITALIC));
  row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
  row.setContentDescription(title);
  row.setFocusable(true);
  row.setOnClickListener(v->{dialog.dismiss();action.run();});
  list.addView(row,new LinearLayout.LayoutParams(-1,-2));
 }

 void show(){WorkspaceUi.showDialog(activity,dialog);}

 private TextView text(String value,int size,int style){
  TextView text=new TextView(activity);
  text.setText(value);
  text.setTextSize(size);
  text.setTextColor(INK);
  text.setTypeface(WorkspaceUi.font(activity),style);
  return text;
 }
 private int dp(int value){return WorkspaceUi.dp(activity,value);}
}
