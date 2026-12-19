package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Local marks list docked beside the existing map. */
final class MapMarksPanel extends LinearLayout {
 static final String TITLE="Метки на экране";
 private static final String[] NAME_ORDER={"Имя (a–z)","Имя (z–a)"};
 private static final int PAPER=0xff212c1c, INK=0xffeff2e9;

 interface Actions {
  void close();
  void localMarks();
  boolean hidden(KmlProject.Feature feature);
  void toggle(KmlProject.Feature feature);
  void showAll();
  void hideAll();
  void center(KmlProject.Feature feature);
  WorkspaceUi.Item target(KmlProject.Feature feature);
  void details(KmlProject.Feature feature);
  void properties(KmlProject.Feature feature);
  void color(KmlProject.Feature feature);
  void points(KmlProject.Feature feature);
  void removeFromMap(KmlProject.Feature feature);
  void delete(KmlProject.Feature feature);
  String distance(KmlProject.Feature feature);
  void clear();
 }

 private final Activity owner;
 private final Actions actions;
 private final List<KmlProject.Feature> rows;
 private final ListView list;
 private final Rows adapter;
 private final int compactHeight;
 private boolean descending;
 private ImageButton sortButton;

 MapMarksPanel(Activity owner,List<KmlProject.Feature> features,Actions actions){
  super(owner);
  this.owner=owner;
  this.actions=actions;
  rows=new ArrayList<>(features);
  descending=owner.getPreferences(0).getBoolean("onscreen_marks_name_descending",false);
  sortRows();
  setOrientation(VERTICAL);
  setBackgroundColor(PAPER);
  setClickable(true);

  LinearLayout header=new LinearLayout(owner);
  header.setGravity(Gravity.CENTER_VERTICAL);
  header.setBackgroundColor(0xffc7c8c4);
  ImageView icon=new ImageView(owner);
  icon.setImageDrawable(MapHud.controlIcon(owner,"marks_list"));
  icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
  icon.setPadding(dp(6),dp(8),dp(6),dp(8));
  icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  header.addView(icon,new LayoutParams(dp(28),dp(36)));
  TextView title=label(TITLE,15,Color.WHITE);
  title.setTypeface(WorkspaceUi.font(owner),Typeface.ITALIC);
  title.setSingleLine(true);
  header.addView(title,new LayoutParams(0,-2,1));
  header.addView(control("files","Локальные метки",actions::localMarks),new LayoutParams(dp(36),dp(36)));
  if(!rows.isEmpty())header.addView(control("clear_marks","Убрать все",this::confirmClear),new LayoutParams(dp(36),dp(36)));
  header.addView(control("close","Закрыть панель меток",actions::close),new LayoutParams(dp(36),dp(36)));
  addView(header,new LayoutParams(-1,-2));

  LinearLayout group=new LinearLayout(owner);
  group.setGravity(Gravity.CENTER_VERTICAL);
  group.setPadding(dp(10),dp(6),dp(8),dp(3));
  LinearLayout labels=new LinearLayout(owner);
  labels.setOrientation(VERTICAL);
  labels.addView(label("МЕТКИ",13,INK));
  labels.addView(label(rows.size()+" элем.",11,INK));
  group.addView(labels,new LayoutParams(0,-2,1));
  if(!rows.isEmpty()){
   sortButton=control(descending?"sort_name_down":"sort_name","Сортировать по…",this::chooseSort);
   group.addView(sortButton,new LayoutParams(dp(36),dp(36)));
   group.addView(control("layer_handle","Меню меток",this::groupMenu),new LayoutParams(dp(36),dp(36)));
  }
  addView(group,new LayoutParams(-1,-2));

  list=new ListView(owner);
  list.setDivider(null);
  list.setCacheColorHint(Color.TRANSPARENT);
  adapter=new Rows();
  list.setAdapter(adapter);
  list.setOnItemClickListener((parent,view,position,id)->featureMenu(rows.get(position)));
  list.setOnItemLongClickListener((parent,view,position,id)->{
   featureMenu(rows.get(position));
   return true;
  });
  compactHeight=dp(Math.min(3,rows.size())*52);
  addView(list,new LayoutParams(-1,compactHeight));
 }

 void setOnSide(boolean side){list.setLayoutParams(side?new LayoutParams(-1,0,1):new LayoutParams(-1,compactHeight));}

 void refreshDistances(){
  for(int i=0;i<list.getChildCount();i++)((MarkRow)list.getChildAt(i)).refreshDistance();
 }

 private void sortRows(){
  Collator names=ObjectListing.listingCollator();
  Collections.sort(rows,(a,b)->descending?names.compare(b.name,a.name):names.compare(a.name,b.name));
 }

 private void chooseSort(){
  sortingDialog("Сортировать по…",false);
 }

 private void groupMenu(){
  sortingDialog("Метки",true);
 }

 private void sortingDialog(String title,boolean includeGroupActions){
  LinearLayout items=new LinearLayout(owner);
  items.setOrientation(VERTICAL);
  items.setPadding(dp(16),0,dp(16),0);
  ScrollView scroll=new ScrollView(owner);
  scroll.addView(items);
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(owner,
    WorkspaceUi.recordedSettingsBuilder(owner).setTitle(title).setView(scroll).setNegativeButton("Отмена",null));
  if(includeGroupActions){
   menuAction(items,dialog,"Убрать все","clear_marks",this::confirmClear);
   section(items,"ПОКАЗАТЬ");
   menuAction(items,dialog,"Показать все","eye",()->{actions.showAll();adapter.notifyDataSetChanged();});
   menuAction(items,dialog,"Скрыть все","eye_off",()->{actions.hideAll();adapter.notifyDataSetChanged();});
   section(items,"СОРТИРОВАТЬ ПО…");
  }
  for(int index=0;index<NAME_ORDER.length;index++){
   final boolean reverse=index==1;
   RadioButton order=new RadioButton(owner);
   order.setText(NAME_ORDER[index]);
   order.setTextColor(INK);
   order.setTextSize(16);
   order.setButtonTintList(null);
   order.setButtonDrawable(orderIndicator());
   order.setPadding(dp(12),0,0,0);
   order.setChecked(descending==reverse);
   order.setMinHeight(dp(42));
   order.setOnClickListener(v->{changeNameOrder(reverse);dialog.dismiss();});
   items.addView(order,new LayoutParams(-1,-2));
  }
  showMenu(dialog);
 }

 private void showMenu(AlertDialog dialog){
  WorkspaceUi.showDialog(owner,dialog);
  WorkspaceUi.fitRecordedDialogOnWideMap(owner,dialog);
  android.widget.Button cancel=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
  cancel.setCompoundDrawables(menuIcon("close",16),null,null,null);
  cancel.setCompoundDrawablePadding(dp(4));
 }

 private void section(LinearLayout list,String text){
  LinearLayout row=new LinearLayout(owner);
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setPadding(0,dp(6),0,0);
  row.addView(label(text,12,INK),new LayoutParams(-2,-2));
  View line=new View(owner);
  line.setBackgroundColor(0xff46513b);
  LayoutParams position=new LayoutParams(0,dp(1),1);
  position.leftMargin=dp(6);
  row.addView(line,position);
  list.addView(row,new LayoutParams(-1,-2));
 }

 private Drawable orderIndicator(){
  GradientDrawable border=circle(0xff34566e,16);
  border.setStroke(dp(1),0xffd0dce1);
  GradientDrawable base=circle(0xffe6edf2,16);
  LayerDrawable selected=new LayerDrawable(new Drawable[]{base,circle(0xff56b585,8)});
  int inset=dp(4);
  selected.setLayerInset(1,inset,inset,inset,inset);
  StateListDrawable indicator=new StateListDrawable();
  indicator.addState(new int[]{android.R.attr.state_checked},selected);
  indicator.addState(new int[0],border);
  return indicator;
 }

 private GradientDrawable circle(int color,int size){
  GradientDrawable drawable=new GradientDrawable();
  drawable.setShape(GradientDrawable.OVAL);
  drawable.setColor(color);
  drawable.setSize(dp(size),dp(size));
  return drawable;
 }

 private void menuAction(LinearLayout list,AlertDialog dialog,String text,String glyph,Runnable action){
  TextView row=label(text,16,INK);
  row.setMinHeight(dp(48));
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setCompoundDrawables(menuIcon(glyph,23),null,null,null);
  row.setCompoundDrawablePadding(dp(12));
  row.setOnClickListener(v->{dialog.dismiss();action.run();});
  list.addView(row,new LayoutParams(-1,-2));
 }

 private Drawable menuIcon(String glyph,int size){
  Drawable icon=MapHud.controlIcon(owner,glyph);
  icon.setBounds(0,0,dp(size),dp(size));
  return icon;
 }

 private void changeNameOrder(boolean reverse){
  descending=reverse;
  owner.getPreferences(0).edit().putBoolean("onscreen_marks_name_descending",descending).apply();
  sortButton.setImageDrawable(MapHud.controlIcon(owner,descending?"sort_name_down":"sort_name"));
  sortRows();
  adapter.notifyDataSetChanged();
  list.setSelection(0);
 }

 private void featureMenu(KmlProject.Feature feature){
  LinearLayout items=new LinearLayout(owner);
  items.setOrientation(VERTICAL);
  items.setPadding(dp(16),0,dp(16),0);
  ScrollView scroll=new ScrollView(owner);
  scroll.addView(items);
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(owner,
    WorkspaceUi.recordedSettingsBuilder(owner).setTitle(feature.name)
      .setView(scroll).setNegativeButton("Отмена",null));
  menuAction(items,dialog,"Центрировать","mark_center",()->{
   actions.center(feature);
   adapter.notifyDataSetChanged();
  });
  WorkspaceUi.Item target=actions.target(feature);
  if(target!=null)menuAction(items,dialog,target.title,"Убрать цель".equals(target.title)?"close":"center_target",target.action);
  menuAction(items,dialog,"Детали","layer_details",()->actions.details(feature));
  menuAction(items,dialog,"Убрать","close",()->actions.removeFromMap(feature));
  boolean hidden=actions.hidden(feature);
  menuAction(items,dialog,hidden?"Показать":"Скрыть",hidden?"eye":"eye_off",()->toggle(feature));
  section(items,"ИЗМЕНИТЬ");
  menuAction(items,dialog,"Изменить цвет","mark_color",()->actions.color(feature));
  menuAction(items,dialog,"Изменить свойства","layer_details",()->actions.properties(feature));
  if(WorkspaceUi.canEditManagerPoints(feature.element))
   menuAction(items,dialog,"Изменить точки","mark_line",()->actions.points(feature));
  menuAction(items,dialog,"Удалить","mark_delete",()->actions.delete(feature));
  showMenu(dialog);
 }

 private void confirmClear(){
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(owner,
    WorkspaceUi.recordedSettingsBuilder(owner).setTitle("Убрать все")
      .setIcon(MapHud.controlIcon(owner,"clear_marks"))
      .setMessage("Вы уверены?").setNegativeButton("Нет",null)
      .setPositiveButton("Да",(confirmation,which)->actions.clear()));
  WorkspaceUi.showDialog(owner,dialog);
  for(int which:new int[]{AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_POSITIVE}){
   Button button=dialog.getButton(which);
   button.setCompoundDrawables(menuIcon("marks_confirm",16),null,null,null);
   button.setCompoundDrawablePadding(dp(6));
  }
 }

 private void toggle(KmlProject.Feature feature){
  actions.toggle(feature);
  adapter.notifyDataSetChanged();
 }

 private int dp(int value){return WorkspaceUi.dp(owner,value);}

 private TextView label(String name,int size,int color){
  TextView text=new TextView(owner);
  text.setText(name);
  text.setTextSize(size);
  text.setTextColor(color);
  text.setTypeface(WorkspaceUi.font(owner));
  return text;
 }

 private ImageButton control(String icon,String name,Runnable run){
  ImageButton button=new ImageButton(owner);
  button.setImageDrawable(MapHud.controlIcon(owner,icon));
  button.setScaleType(ImageView.ScaleType.FIT_CENTER);
  button.setPadding(dp(7),dp(7),dp(7),dp(7));
  button.setContentDescription(name);
  button.setBackgroundColor(Color.TRANSPARENT);
  button.setOnClickListener(v->run.run());
  return button;
 }

 private final class Rows extends BaseAdapter {
  @Override public int getCount(){return rows.size();}
  @Override public KmlProject.Feature getItem(int position){return rows.get(position);}
  @Override public long getItemId(int position){return position;}
  @Override public View getView(int position,View convert,ViewGroup parent){
   KmlProject.Feature feature=getItem(position);
   MarkRow row=convert instanceof MarkRow?(MarkRow)convert:new MarkRow();
   row.bind(feature);
   return row;
  }
 }

 private final class MarkRow extends LinearLayout {
  private final ImageView icon;
  private final TextView name,distance;
  private final ImageButton eye;
  private KmlProject.Feature feature;

  MarkRow(){
   super(owner);
   setMinimumHeight(dp(52));
   setPadding(dp(10),0,dp(16),0);
   setGravity(Gravity.CENTER_VERTICAL);
   icon=new ImageView(owner);
   icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
   icon.setPadding(dp(8),dp(4),dp(8),dp(4));
   icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
   addView(icon,new LayoutParams(dp(48),dp(42)));
   LinearLayout body=new LinearLayout(owner);
   body.setOrientation(VERTICAL);
   LayoutParams textPosition=new LayoutParams(0,-2,1);
   textPosition.leftMargin=dp(8);
   addView(body,textPosition);
   name=label("",16,INK);
   name.setMaxLines(2);
   name.setEllipsize(android.text.TextUtils.TruncateAt.END);
   name.setOnClickListener(view->featureMenu(feature));
   name.setOnLongClickListener(view->{featureMenu(feature);return true;});
   body.addView(name,new LayoutParams(-1,-2));
   distance=label("",11,INK);
   distance.setGravity(Gravity.RIGHT);
   distance.setPadding(0,0,dp(12),0);
   body.addView(distance,new LayoutParams(-1,-2));
   eye=control("eye","",()->toggle(feature));
   eye.setPadding(dp(9),dp(9),dp(9),dp(9));
   addView(eye,new LayoutParams(dp(40),dp(40)));
  }

  void bind(KmlProject.Feature feature){
   this.feature=feature;
   String shape=feature.shapes.isEmpty()?"":feature.shapes.get(0).type;
   icon.setImageDrawable(MapHud.controlIcon(owner,"Point".equals(shape)?"marks":"Polygon".equals(shape)?"mark_area":"mark_line"));
   name.setText(feature.name);
   refreshDistance();
   boolean hidden=actions.hidden(feature);
   eye.setImageDrawable(MapHud.controlIcon(owner,hidden?"eye_off":"eye"));
   eye.setContentDescription((hidden?"Показать · ":"Скрыть · ")+feature.name);
  }

  void refreshDistance(){
   String next=actions.distance(feature);
   if(!next.contentEquals(distance.getText()))distance.setText(next);
   int visibility=next.isEmpty()?GONE:VISIBLE;
   if(distance.getVisibility()!=visibility)distance.setVisibility(visibility);
  }
 }
}
