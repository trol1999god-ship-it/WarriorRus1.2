package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/** Map composition controls beside a wide viewport or below a narrow viewport. */
final class MapLayersPanel extends LinearLayout {
 interface Actions {
  void close();
  void manage(String layerId);
  void favorites();
  void save(MapComposition next);
 }

 static final String TITLE="Карты на экране";
 static final String MANAGE="Слои карты";
 private static final String FAVORITES="Избранные карты и наборы карт";
 private static final int PAPER=0xfff0f3e7;
 private static final int INK=0xff23271f;
 private static final int STRIP=0xffb6bab1;
 private final Activity owner;
 private final Actions actions;
 private final boolean editable;
 private final MapComposition composition;
 private final ScrollView scroll;
 private final int compactHeight;

 MapLayersPanel(Activity owner,MapComposition composition,boolean editable,Actions actions) {
  super(owner);
  this.owner=owner;
  this.composition=composition;
  this.editable=editable;
  this.actions=actions;
  setOrientation(VERTICAL);
  setBackgroundColor(0xff26301e);
  setClickable(true);

  LinearLayout header=new LinearLayout(owner);
  header.setGravity(Gravity.CENTER_VERTICAL);
  header.setBackgroundColor(STRIP);
  android.widget.ImageView layers=new android.widget.ImageView(owner);
  layers.setImageDrawable(MapHud.controlIcon(owner,"maps"));
  layers.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
  layers.setPadding(dp(5),dp(8),dp(5),dp(8));
  layers.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  layers.setClickable(false);
  layers.setFocusable(false);
  layers.setBackgroundColor(Color.TRANSPARENT);
  header.addView(layers,new LayoutParams(dp(28),dp(32)));
  TextView title=label(TITLE,15,Color.WHITE);
  title.setTypeface(WorkspaceUi.font(owner),Typeface.ITALIC);
  title.setSingleLine(true);
  title.setEllipsize(android.text.TextUtils.TruncateAt.END);
  header.addView(title,new LayoutParams(0,-2,1));
  ImageButton manager=MapHud.button(owner,"maps",MANAGE,()->actions.manage(null));
  manager.setBackgroundColor(Color.TRANSPARENT);
  MapHud.insetButton(owner,manager,5,11);
  header.addView(manager,new LayoutParams(dp(40),dp(36)));
  button(header,"▮",FAVORITES,0xff8a601b,actions::favorites);
  button(header,"×","Закрыть панель карт",0xff8d2c20,actions::close);
  addView(header,new LayoutParams(-1,-2));

  scroll=new ScrollView(owner);
  LinearLayout rows=new LinearLayout(owner);
  rows.setOrientation(VERTICAL);
  rows.setPadding(dp(8),dp(3),dp(8),dp(3));
  scroll.addView(rows,new android.widget.FrameLayout.LayoutParams(-1,-2));
  if(composition.layers.isEmpty()){
   TextView empty=label("Подложек нет. Объекты остаются на карте.",13,Color.WHITE);
   empty.setPadding(dp(4),dp(4),dp(4),dp(4));
   rows.addView(empty,new LayoutParams(-1,-2));
  }
  for(int i=composition.layers.size()-1;i>=0;i--)addLayer(rows,composition.layers.get(i));
  compactHeight=dp(Math.max(32,Math.min(3,composition.layers.size())*54+6));
  addView(scroll,new LayoutParams(-1,compactHeight));
 }

 void setOnSide(boolean side){
  scroll.setLayoutParams(side?new LayoutParams(-1,0,1):new LayoutParams(-1,compactHeight));
 }

 private int dp(int value){return WorkspaceUi.dp(owner,value);}

 private TextView label(String name,int size,int color){
  TextView text=new TextView(owner);
  text.setText(name);
  text.setTextSize(size);
  text.setTypeface(WorkspaceUi.font(owner));
  text.setTextColor(color);
  return text;
 }

 private void button(LinearLayout row,String glyph,String description,int color,Runnable action){
  Button button=new Button(owner);
  button.setText(glyph);
  button.setTextColor(color);
  button.setTextSize(20);
  button.setContentDescription(description);
  button.setMinWidth(0);
  button.setMinimumWidth(0);
  button.setPadding(0,0,0,0);
  button.setBackgroundColor(Color.TRANSPARENT);
  button.setOnClickListener(v->action.run());
  row.addView(button,new LayoutParams(dp(36),dp(36)));
 }

 private String name(MapComposition.Layer layer){
  return "bundled".equals(layer.kind)?"Базовая карта":layer.name;
 }

 private void addLayer(LinearLayout rows,MapComposition.Layer layer){
  LinearLayout card=new LinearLayout(owner);
  card.setOrientation(HORIZONTAL);
  card.setGravity(Gravity.CENTER_VERTICAL);
  GradientDrawable background=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
    new int[]{0xfff8f8ee,PAPER,0xffe6eef3});
  background.setStroke(dp(1),0xff8b9985);
  card.setBackground(background);
  card.setPadding(dp(10),dp(2),dp(8),dp(2));
  LayoutParams position=new LayoutParams(-1,dp(48));
  position.bottomMargin=dp(6);
  rows.addView(card,position);

  TextView visibility=label(layer.visible?"●":"○",14,0xff3983a6);
  visibility.setGravity(Gravity.CENTER);
  if("bundled".equals(layer.kind))visibility.setVisibility(INVISIBLE);
  card.addView(visibility,new LayoutParams(dp(22),-1));
  LinearLayout text=new LinearLayout(owner);
  text.setOrientation(VERTICAL);
  text.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
  card.addView(text,new LayoutParams(0,-1,1));
  TextView title=label(name(layer),16,INK);
  title.setTypeface(WorkspaceUi.font(owner),Typeface.BOLD);
  title.setMaxLines(1);
  title.setEllipsize(android.text.TextUtils.TruncateAt.END);
  title.setGravity(Gravity.RIGHT);
  text.addView(title,new LayoutParams(-1,-2));
  TextView opacity=label(layer.opacity+"% непрозрачн.",12,INK);
  opacity.setGravity(Gravity.RIGHT);
  text.addView(opacity,new LayoutParams(-1,-2));
  TextView handle=label("≡",17,0xff687b82);
  handle.setGravity(Gravity.CENTER);
  card.addView(handle,new LayoutParams(dp(32),-1));
  View.OnClickListener open=v->layerMenu(layer);
  title.setOnClickListener(open);
  card.setOnClickListener(open);
 }

 private void layerMenu(MapComposition.Layer layer){
  AlertDialog.Builder builder=new AlertDialog.Builder(owner,android.R.style.Theme_Material_Dialog_Alert);
  LinearLayout list=new LinearLayout(builder.getContext());
  list.setOrientation(VERTICAL);
  ScrollView scroll=new ScrollView(builder.getContext());
  scroll.addView(list,new android.widget.FrameLayout.LayoutParams(-1,-2));
  AlertDialog dialog=builder.setTitle(name(layer)).setView(scroll).setNegativeButton("Отмена",null).create();
  action(list,dialog,"Детали",()->actions.manage(layer.id));
  if(editable){
   section(list,"Упорядочить");
   action(list,dialog,"Убрать",()->actions.save(composition.remove(layer.id)));
   section(list,"Изменить");
   TextView hint=label("Для сохранения изменений создайте/обновите избранную карту или набор карт.",
     13,0xffe6ebdf);
   hint.setPadding(dp(20),dp(4),dp(20),dp(4));
   list.addView(hint,new LayoutParams(-1,-2));
   action(list,dialog,"Непрозрачность",()->opacity(layer));
  }
  WorkspaceUi.showDialog(owner,dialog);
  GradientDrawable panel=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
    new int[]{0xff35402b,0xff222b1c});
  panel.setCornerRadius(dp(8));
  panel.setStroke(dp(1),0xff444f39);
  dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(panel,dp(16)));
 }

 private void action(LinearLayout list,AlertDialog dialog,String text,Runnable action){
  TextView row=label(text,16,0xffedf1e8);
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setMinHeight(dp(48));
  row.setPadding(dp(18),0,dp(18),0);
  row.setOnClickListener(v->{dialog.dismiss();action.run();});
  list.addView(row,new LayoutParams(-1,-2));
 }

 private void section(LinearLayout list,String text){
  TextView title=label(text.toUpperCase(java.util.Locale.ROOT),12,0xffe6ebdf);
  title.setPadding(dp(12),dp(7),dp(12),0);
  list.addView(title,new LayoutParams(-1,-2));
 }

 private void opacity(MapComposition.Layer layer){
  SeekBar slider=new SeekBar(owner);
  slider.setMax(100);
  slider.setProgress(layer.opacity);
  slider.setContentDescription("Непрозрачность: "+name(layer));
  WorkspaceUi.showDialog(owner,new AlertDialog.Builder(owner).setTitle("Непрозрачность")
    .setView(slider).setNegativeButton("Отмена",null).setPositiveButton("OK",(d,w)->{
     if(slider.getProgress()!=layer.opacity)actions.save(composition.opacity(layer.id,slider.getProgress()));
    }));
 }
}
