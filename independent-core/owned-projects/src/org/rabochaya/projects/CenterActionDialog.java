package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Command list entered from the map's center marker. */
final class CenterActionDialog {
 private static final int INK=MultiCam.INK;
 private final Activity activity;
 private final LinearLayout list;
 private LinearLayout commands;
 private final AlertDialog dialog;

 CenterActionDialog(Activity activity,String title){
  this.activity=activity;
  list=new LinearLayout(activity);
  list.setOrientation(LinearLayout.VERTICAL);
  commands=list;
  list.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
  android.graphics.drawable.GradientDrawable line=new android.graphics.drawable.GradientDrawable();
  line.setColor(MultiCam.LINE);
  line.setSize(1,1);
  list.setDividerDrawable(line);
  list.setDividerPadding(dp(14));
  ScrollView scroll=new ScrollView(activity);
  scroll.addView(list);
  dialog=WorkspaceUi.recordedSettingsDialog(activity,WorkspaceUi.recordedSettingsBuilder(activity)
    .setTitle(title).setView(scroll).setNegativeButton("Отмена",null));
 }

 CenterActionDialog titleIcon(String glyph){
  dialog.setIcon(MultiCam.icon(activity,glyph));
  return this;
 }

 void heading(String title){
  TextView heading=text(title,12,Typeface.BOLD);
  heading.setTextColor(MultiCam.GOLD);
  heading.setLetterSpacing(.075f);
  heading.setPadding(dp(16),dp(6),dp(16),dp(4));
  list.addView(heading);
 }

 void section(String title,String preference){
  TextView heading=text("",13,Typeface.NORMAL);
  heading.setGravity(Gravity.CENTER_VERTICAL);
  heading.setMinHeight(dp(42));
  heading.setPadding(dp(16),0,dp(16),0);
  heading.setBackgroundResource(android.R.drawable.list_selector_background);
  heading.setContentDescription(title);
  list.addView(heading,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout group=new LinearLayout(activity);
  group.setOrientation(LinearLayout.VERTICAL);
  list.addView(group,new LinearLayout.LayoutParams(-1,-2));
  commands=group;
  android.content.SharedPreferences prefs=activity.getPreferences(0);
  setExpanded(heading,group,title,prefs.getBoolean(preference,false));
  heading.setOnClickListener(v->{
   boolean expanded=group.getVisibility()!=View.VISIBLE;
   prefs.edit().putBoolean(preference,expanded).apply();
   setExpanded(heading,group,title,expanded);
  });
 }

 private void setExpanded(TextView heading,LinearLayout group,String title,boolean expanded){
  heading.setText((expanded?"▾  ":"▸  ")+title);
  group.setVisibility(expanded?View.VISIBLE:View.GONE);
 }

 View command(String title,String description,String icon,Runnable action){
  return command(title,description,icon,false,action);
 }

 void subcommand(String title,String icon,Runnable action){
  command(title,null,icon,true,action);
 }

 private View command(String title,String description,String icon,boolean nested,Runnable action){
  LinearLayout row=new LinearLayout(activity);
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setMinimumHeight(dp(48));
  row.setPadding(dp(nested?44:16),dp(5),dp(16),dp(5));
  row.setBackgroundResource(android.R.drawable.list_selector_background);
  android.widget.ImageView image=new android.widget.ImageView(activity);
  Drawable glyph=MapHud.controlIcon(activity,MultiCam.action(title,icon));
  image.setImageDrawable(glyph);
  LinearLayout.LayoutParams imageLayout=new LinearLayout.LayoutParams(dp(25),dp(25));
  imageLayout.rightMargin=dp(12);
  row.addView(image,imageLayout);
  LinearLayout copy=new LinearLayout(activity);
  copy.setOrientation(LinearLayout.VERTICAL);
  copy.addView(text(title,nested?15:17,nested||description==null?Typeface.NORMAL:Typeface.BOLD));
  if(description!=null){
   TextView hint=text(description,13,Typeface.NORMAL);
   hint.setTextColor(MultiCam.SUB);
   copy.addView(hint);
  }
  row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
  row.setContentDescription(title);
  row.setFocusable(true);
  row.setOnClickListener(v->{dialog.dismiss();action.run();});
  commands.addView(row,new LinearLayout.LayoutParams(-1,-2));
  return row;
 }

 void show(){
  WorkspaceUi.showDialog(activity,dialog);
  int width=activity.getResources().getDisplayMetrics().widthPixels;
  dialog.getWindow().setLayout(Math.min(width,dp(502)),android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
 }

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
