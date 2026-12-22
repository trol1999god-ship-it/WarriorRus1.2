package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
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
  void opacityPreview(String layerId,int value);
  void opacityLayoutChanged();
  void save(MapComposition next);
 }

 static final String TITLE="Карты на экране";
 static final String MANAGE="Слои карты";
 private static final String FAVORITES="Избранные карты и наборы карт";
 private static final int PAPER=MultiCam.TILE;
 private static final int INK=MultiCam.INK;
 private final Activity owner;
 private final Actions actions;
 private final boolean editable;
 private final MapComposition composition;
 private final CatalogPreviews previews;
 private final LinearLayout header;
 private final ScrollView scroll;
 private final int compactHeight;
 private LinearLayout opacityBar;

 MapLayersPanel(Activity owner,MapComposition composition,boolean editable,Actions actions) {
  super(owner);
  this.owner=owner;
  this.composition=composition;
  this.editable=editable;
  this.actions=actions;
  previews=new CatalogPreviews(owner.getAssets());
  setOrientation(VERTICAL);
  setBackground(WorkspaceUi.panel(owner,MultiCam.PANEL,MultiCam.EDGE,12));
  setClickable(true);

  header=new LinearLayout(owner);
  header.setGravity(Gravity.CENTER_VERTICAL);
  header.setBackground(MultiCam.header(owner));
  ImageView layers=new ImageView(owner);
  layers.setImageDrawable(MapHud.controlIcon(owner,"layers"));
  layers.setScaleType(ImageView.ScaleType.FIT_CENTER);
  layers.setPadding(dp(5),dp(6),dp(5),dp(6));
  layers.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  layers.setClickable(false);
  layers.setFocusable(false);
  layers.setBackgroundColor(Color.TRANSPARENT);
  header.addView(layers,new LayoutParams(dp(28),dp(32)));
  TextView title=label(TITLE,15,Color.WHITE);
  title.setTypeface(WorkspaceUi.font(owner),Typeface.BOLD);
  title.setSingleLine(true);
  title.setEllipsize(android.text.TextUtils.TruncateAt.END);
  header.addView(title,new LayoutParams(0,-2,1));
  ImageButton manager=MapHud.button(owner,"maps",MANAGE,()->actions.manage(null));
  manager.setBackgroundColor(Color.TRANSPARENT);
  MapHud.insetButton(owner,manager,5,11);
  header.addView(manager,new LayoutParams(dp(40),dp(36)));
  header.addView(control("bookmark",FAVORITES,actions::favorites),new LayoutParams(dp(36),dp(36)));
  header.addView(control("close","Закрыть панель карт",actions::close),new LayoutParams(dp(36),dp(36)));
  addView(header,new LayoutParams(-1,-2));

  scroll=new ScrollView(owner);
  LinearLayout rows=new LinearLayout(owner);
  rows.setOrientation(VERTICAL);
  rows.setPadding(dp(10),dp(8),dp(10),dp(3));
  scroll.addView(rows,new android.widget.FrameLayout.LayoutParams(-1,-2));
  if(composition.layers.isEmpty()){
   TextView empty=label("Подложек нет. Объекты остаются на карте.",13,Color.WHITE);
   empty.setPadding(dp(4),dp(4),dp(4),dp(4));
   rows.addView(empty,new LayoutParams(-1,-2));
  }
  for(int i=composition.layers.size()-1;i>=0;i--)addLayer(rows,composition.layers.get(i),i);
  compactHeight=dp(Math.max(32,Math.min(3,composition.layers.size())*66+10));
  addView(scroll,new LayoutParams(-1,compactHeight));
 }

 void setOnSide(boolean side){
  scroll.setLayoutParams(side?new LayoutParams(-1,0,1):new LayoutParams(-1,compactHeight));
 }

 boolean editingOpacity(){return opacityBar!=null;}

 boolean cancelOpacity(){
  if(!editingOpacity())return false;
  removeView(opacityBar);
  opacityBar=null;
  actions.opacityPreview(null,100);
  header.setVisibility(VISIBLE);
  scroll.setVisibility(VISIBLE);
  actions.opacityLayoutChanged();
  return true;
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

 private String name(MapComposition.Layer layer){
  return "bundled".equals(layer.kind)?"Базовая карта":layer.name;
 }

 private ImageView control(String glyph,String description,Runnable action){
  ImageView icon=action==null?new ImageView(owner):new ImageButton(owner);
  icon.setImageDrawable(MapHud.controlIcon(owner,glyph));
  icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
  icon.setContentDescription(description);
  icon.setBackgroundColor(Color.TRANSPARENT);
  icon.setPadding(dp(8),dp(8),dp(8),dp(8));
  if(action!=null)icon.setOnClickListener(v->action.run());
  return icon;
 }

 private void addLayer(LinearLayout rows,MapComposition.Layer layer,int index){
  boolean base="bundled".equals(layer.kind);
  LinearLayout card=new LinearLayout(owner);
  card.setGravity(Gravity.CENTER_VERTICAL);
  card.setMinimumHeight(dp(56));
  GradientDrawable background=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
    new int[]{MultiCam.PAPER,PAPER,MultiCam.PANEL});
  background.setStroke(dp(1),MultiCam.LINE);
  Bitmap bitmap=base||"catalog".equals(layer.kind)?previews.get(layer.key):null;
  if(bitmap==null)card.setBackground(background);
  else{
   BitmapDrawable preview=new BitmapDrawable(owner.getResources(),bitmap);
   preview.setGravity(Gravity.FILL);
   preview.setAlpha(56);
   LayerDrawable surface=new LayerDrawable(new Drawable[]{background,preview}){
    @Override public int getMinimumHeight(){return 0;}
   };
   int inset=dp(1);
   surface.setLayerInset(1,inset,inset,inset,inset);
   card.setBackground(surface);
  }
  card.setPadding(dp(5),dp(7),dp(5),dp(7));
  LayoutParams position=new LayoutParams(-1,-2);
  position.bottomMargin=dp(9);
  rows.addView(card,position);

  if(!base){
   String description=(layer.visible?"Скрыть слой · ":"Показать слой · ")+name(layer);
   ImageView visibility=control(layer.visible?"eye":"eye_off",description,editable?
     ()->actions.save(composition.visible(layer.id,!layer.visible)):null);
   card.addView(visibility,new LayoutParams(dp(32),dp(32)));
  }
  LinearLayout text=new LinearLayout(owner);
  text.setOrientation(VERTICAL);
  text.setGravity(Gravity.RIGHT);
  card.addView(text,new LayoutParams(0,-2,1));
  TextView title=label(name(layer),18,INK);
  title.setMaxLines(2);
  title.setEllipsize(android.text.TextUtils.TruncateAt.END);
  title.setGravity(Gravity.RIGHT);
  text.addView(title,new LayoutParams(-1,-2));
  TextView opacity=label(layer.opacity+" % непрозрачн.",12,INK);
  opacity.setTypeface(WorkspaceUi.font(owner),Typeface.BOLD);
  opacity.setGravity(Gravity.RIGHT);
  text.addView(opacity,new LayoutParams(-1,-2));
  if(!base&&editable){
   ImageView drop=control("opacity","Непрозрачность · "+name(layer),()->opacity(layer));
   card.addView(drop,new LayoutParams(dp(36),dp(36)));
  }
  ImageView handle=control("layer_handle","Меню слоя · "+name(layer),()->layerMenu(layer,index));
  card.addView(handle,new LayoutParams(dp(32),dp(32)));
  View.OnClickListener open=v->layerMenu(layer,index);
  title.setOnClickListener(open);
  card.setOnClickListener(open);
 }

 private void layerMenu(MapComposition.Layer layer,int index){
  AlertDialog.Builder builder=WorkspaceUi.recordedSettingsBuilder(owner);
  LinearLayout list=new LinearLayout(builder.getContext());
  list.setOrientation(VERTICAL);
  ScrollView scroll=new ScrollView(builder.getContext());
  scroll.addView(list,new android.widget.FrameLayout.LayoutParams(-1,-2));
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(owner,
    builder.setTitle(name(layer)).setView(scroll).setNegativeButton("Отмена",null));
  action(list,dialog,"Детали","layer_details",()->actions.manage(layer.id));
  if(editable){
   section(list,"Упорядочить");
   action(list,dialog,"Убрать","close",()->actions.save(composition.remove(layer.id)));
   int top=composition.layers.size()-1;
   if(index+1<top)action(list,dialog,"Переместить в начало списка","layer_move_first",()->actions.save(composition.move(layer.id,top)));
   if(index<top)action(list,dialog,"Переместить вверх","layer_move_up",()->actions.save(composition.move(layer.id,index+1)));
   if(index>0)action(list,dialog,"Переместить вниз","layer_move_down",()->actions.save(composition.move(layer.id,index-1)));
   if(index>1)action(list,dialog,"Переместить в конец списка","layer_move_last",()->actions.save(composition.move(layer.id,0)));
   section(list,"Изменить");
   TextView hint=label("Для сохранения изменений создайте/обновите избранную карту или набор карт.",
     13,0xffe6ebdf);
   hint.setPadding(dp(26),dp(4),dp(16),dp(4));
   hint.setCompoundDrawables(menuIcon("layer_info",16),null,null,null);
   hint.setCompoundDrawablePadding(dp(4));
   list.addView(hint,new LayoutParams(-1,-2));
   action(list,dialog,"Непрозрачность","opacity",()->opacity(layer));
  }
  WorkspaceUi.showDialog(owner,dialog);
  View decor=owner.getWindow().getDecorView();
  if(decor.getWidth()>decor.getHeight()){
   dialog.getWindow().setLayout(decor.getWidth()*2/3+dp(32),ViewGroup.LayoutParams.WRAP_CONTENT);
  }
  Button cancel=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
  cancel.setCompoundDrawables(menuIcon("close",16),null,null,null);
  cancel.setCompoundDrawablePadding(dp(4));
 }

 private void action(LinearLayout list,AlertDialog dialog,String text,String glyph,Runnable action){
  TextView row=label(text,16,MultiCam.INK);
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setMinHeight(dp(48));
  row.setPadding(dp(16),0,dp(16),0);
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

 private void section(LinearLayout list,String text){
  LinearLayout row=new LinearLayout(owner);
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setPadding(dp(6),dp(6),dp(6),0);
  row.addView(label(text.toUpperCase(java.util.Locale.ROOT),12,0xffe6ebdf),new LayoutParams(-2,-2));
  View line=new View(owner);
  line.setBackgroundColor(0xff46513b);
  LayoutParams position=new LayoutParams(0,dp(1),1);
  position.leftMargin=dp(6);
  row.addView(line,position);
  list.addView(row,new LayoutParams(-1,-2));
 }

 private void opacity(MapComposition.Layer layer){
  if(editingOpacity())return;
  opacityBar=new LinearLayout(owner);
  opacityBar.setOrientation(VERTICAL);
  LinearLayout toolbar=new LinearLayout(owner);
  toolbar.setGravity(Gravity.CENTER_VERTICAL);
  toolbar.setBackground(MultiCam.header(owner));
  toolbar.addView(control("opacity",null,null),new LayoutParams(dp(32),dp(36)));
  TextView title=label("Непрозрачность · "+name(layer),15,Color.WHITE);
  title.setTypeface(WorkspaceUi.font(owner),Typeface.BOLD);
  title.setSingleLine(true);
  title.setEllipsize(android.text.TextUtils.TruncateAt.END);
  toolbar.addView(title,new LayoutParams(0,-2,1));

  SeekBar slider=new SeekBar(owner,null,android.R.attr.seekBarStyle);
  slider.setMax(100);
  slider.setProgress(layer.opacity);
  slider.setContentDescription("Непрозрачность слоя");
  ColorStateList gold=ColorStateList.valueOf(MultiCam.GOLD);
  slider.setProgressTintList(gold);
  slider.setThumbTintList(gold);
  slider.setPadding(dp(18),0,dp(18),0);
  toolbar.addView(control("apply","Применить непрозрачность",()->{
   int value=slider.getProgress();
   cancelOpacity();
   if(value!=layer.opacity)actions.save(composition.opacity(layer.id,value));
  }),new LayoutParams(dp(36),dp(36)));
  opacityBar.addView(toolbar,new LayoutParams(-1,-2));

  FrameLayout values=new FrameLayout(owner);
  values.setPadding(dp(14),0,dp(14),0);
  TextView low=label("0 %",11,Color.WHITE),high=label("100 %",11,Color.WHITE);
  TextView value=label(layer.opacity+" %",15,Color.WHITE);
  values.addView(low,new FrameLayout.LayoutParams(-2,-2,Gravity.LEFT|Gravity.BOTTOM));
  values.addView(value,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
  values.addView(high,new FrameLayout.LayoutParams(-2,-2,Gravity.RIGHT|Gravity.BOTTOM));
  opacityBar.addView(values,new LayoutParams(-1,dp(24)));
  opacityBar.addView(slider,new LayoutParams(-1,dp(36)));
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){
    value.setText(progress+" %");
    actions.opacityPreview(layer.id,progress);
   }
   public void onStartTrackingTouch(SeekBar bar){}
   public void onStopTrackingTouch(SeekBar bar){}
  });
  header.setVisibility(GONE);
  scroll.setVisibility(GONE);
  addView(opacityBar,new LayoutParams(-1,-2));
  actions.opacityLayoutChanged();
 }
}
