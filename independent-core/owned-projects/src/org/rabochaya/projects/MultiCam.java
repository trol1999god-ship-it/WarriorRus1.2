package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

/** Visual tokens and artwork shared by the tablet mockups. No input or navigation handling. */
final class MultiCam {
 static final int PAPER=0xff1a2118, PANEL=0xfa22291d, TILE=0xff3e4935;
 static final int INK=0xfffafbf2, SUB=0xffd3d9cd, GOLD=0xfff9d684, DANGER=0xffff9994;
 static final int LINE=0x26f5fff1, EDGE=0x66ecdaaa;
 private MultiCam(){}

 // Labels disambiguate legacy shared glyphs (copy/cut, details/rename, export/open).
 static String action(String label,String fallback){
  switch(label){
   case "Задать цель":return "target";
   case "Профиль высот":return "slope";
   case "Убрать цель":return "remove";
   case "Новая метка":case "Новая метка…":return "new";
   case "Быстрая путевая точка":return "quick";
   case "Путевая точка":return "waypoint";
   case "Маршрут":return "route";
   case "Путь":return "path";
   case "Круг":return "circle";
   case "Область":return "area";
   case "Набор точек":return "set";
   case "Текст":return "text";
   case "Показать на карте":return "filemap";
   case "Мои метки":return "my";
   case "Мои загрузки":return "down";
   case "Медиафайлы":return "media";
   case "Память устройства":return "device";
   case "Локальные метки":return "folder";
   case "Открыть":return "open";
   case "Поделиться":return "share";
   case "Экспорт":case "Экспортировать как…":return "export";
   case "Детали":return "details";
   case "Изменить свойства":case "Свойства":return "props";
   case "Перенести в папку":return "move";
   case "Вырезать":return "cut";
   case "Копировать":return "copy";
   case "Вставить здесь":case "Вставить":return "paste";
   case "Сохранить копию…":return "save";
   case "Сохранить все":return "saveall";
   case "Переименовать":return "edit";
   case "Создать папку":return "foldernew";
   case "Импортировать":return "import";
   case "Расположение папки":return "place";
   case "Объекты проекта":case "Метки текущего проекта":return "project";
   case "Убрать":return "remove";
   case "Скрыть":case "Скрыть все":return "hide";
   case "Удалить":return "delete";
   case "Все метки":return "all";
   case "Названия меток":return "label";
   case "Линия до цели":return "line";
   case "Статус цели":return "status";
   case "Время движения по треку":return "clock";
   case "Стиль треков":return "style";
   case "Все объекты":return "fit";
   case "Создать":return "create";
   case "Отмена":return "cancel";
   case "Инструменты":return "tools";
   case "Поиск на карте":return "search";
   case "Карты":return "map";
   case "Метки":return "pin";
   case "Метки на экране":return "screen";
   case "Настройки":return "options";
   default:return fallback;
  }
 }

 private static String asset(String key){
  switch(key){
   case "maps":return "map";
   case "marks":case "center_pin":return "pin";
   case "files":return "folder";
   case "layers":return "project";
   case "collapse":return "north";
   case "expand":return "next";
   case "center_new_mark":return "new";
   case "center_target":return "target";
   case "center_info":return "info";
   case "center_camera":return "camera";
   case "center_audio":return "audio";
   case "center_open_with":return "openwith";
   case "center_copy":case "clipboard":return "copy";
   case "center_measure":return "ruler";
   case "center_slope":return "slope";
   case "center_tools":return "tools";
   case "center_search":return "search";
   case "marks_list":return "screen";
   case "mark_set":return "set";
   case "mark_edit":return "props";
   case "mark_center":return "center";
   case "mark_color":return "color";
   case "mark_delete":return "delete";
   case "mark_line":return "route";
   case "mark_area":case "mark_create_area":return "area";
   case "mark_circle":return "circle";
   case "mark_path":return "path";
   case "mark_text":return "text";
   case "layer_handle":return "dots";
   case "layer_details":return "details";
   case "eye_off":return "hide";
   case "clear_marks":return "clear";
   case "close":return "x";
   default:return key;
  }
 }

 static Drawable icon(Activity a,String key){
  if(key==null)return null;
  int id=a.getResources().getIdentifier("mc_"+asset(key),"drawable",a.getPackageName());
  return id==0?null:a.getDrawable(id);
 }

 static void leading(Activity a,TextView view,String key,int size){
  Drawable d=icon(a,key);
  if(d==null)return;
  int side=WorkspaceUi.dp(a,size);
  d.setBounds(0,0,side,side);
  view.setCompoundDrawables(d,null,null,null);
  view.setCompoundDrawablePadding(WorkspaceUi.dp(a,11));
 }

 static boolean tablet(Activity a){
  android.content.res.Configuration config=a.getResources().getConfiguration();
  return config.screenWidthDp>=1100&&config.screenHeightDp>=700;
 }
 static int dockSize(Activity a){return WorkspaceUi.dp(a,tablet(a)?66:MapHud.TOUCH_DP);}
 static int edge(Activity a){return WorkspaceUi.dp(a,tablet(a)?22:4);}
 static int bottom(Activity a){return WorkspaceUi.dp(a,tablet(a)?20:2);}

 static CharSequence readout(String value){
  android.text.SpannableString styled=new android.text.SpannableString(value);
  for(int start=0;start<value.length();){
   int end=value.indexOf('\n',start),colon=value.indexOf(':',start);
   if(colon>start&&(end<0||colon<end))
    styled.setSpan(new android.text.style.ForegroundColorSpan(GOLD),start,colon,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
   if(end<0)break;
   start=end+1;
  }
  return styled;
 }

 static Drawable button(Activity a){
  return new RippleDrawable(ColorStateList.valueOf(0x40f9d684),
    WorkspaceUi.panel(a,0xf420281b,EDGE,10),null);
 }

 static void dialog(Activity a,AlertDialog d){
  View decor=d.getWindow().getDecorView();
  int titleId=a.getResources().getIdentifier("alertTitle","id","android");
  View title=titleId==0?null:decor.findViewById(titleId);
  if(title instanceof TextView){
   TextView text=(TextView)title;
   text.setTextColor(INK);
   text.setTypeface(WorkspaceUi.font(a),Typeface.BOLD);
   View icon=decor.findViewById(android.R.id.icon);
   if(icon==null||icon.getVisibility()!=View.VISIBLE)leading(a,text,action(text.getText().toString(),null),26);
   int topId=a.getResources().getIdentifier("topPanel","id","android");
   View top=topId==0?null:decor.findViewById(topId);
   if(top!=null){
    top.setBackground(header(a));
    top.setPadding(top.getPaddingLeft(),top.getPaddingTop(),top.getPaddingRight(),WorkspaceUi.dp(a,12));
   }
  }
  for(int id:new int[]{AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEUTRAL}){
   Button button=d.getButton(id);
   if(button==null||button.getVisibility()!=View.VISIBLE)continue;
   button.setTextColor(INK);
   button.setAllCaps(false);
   if(id==AlertDialog.BUTTON_NEGATIVE){
    button.setBackground(WorkspaceUi.panel(a,TILE,LINE,9));
    button.setPadding(WorkspaceUi.dp(a,12),0,WorkspaceUi.dp(a,12),0);
   }
   leading(a,button,action(button.getText().toString(),null),20);
  }
 }

 private static Bitmap pattern;
 static Drawable header(Activity a){return pattern(a,146,12);}
 static Drawable pattern(Activity a,int strength,int radius){
  if(pattern==null){
   int id=a.getResources().getIdentifier("mc_pattern","drawable",a.getPackageName());
   pattern=BitmapFactory.decodeResource(a.getResources(),id);
  }
  return new Camo(pattern,a.getResources().getDisplayMetrics().density,strength,radius);
 }

 /** A repeating fabric at fixed dp scale with a darker edge behind the text. */
 private static final class Camo extends Drawable {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  private final BitmapShader texture;
  private final RectF rect=new RectF();
  private final float radius;
  private final int strength;
  private Shader mask;
  private int opacity=255;
  Camo(Bitmap art,float density,int strength,int radius){
   this.radius=radius*density;
   this.strength=strength;
   texture=new BitmapShader(art,Shader.TileMode.MIRROR,Shader.TileMode.MIRROR);
   Matrix scale=new Matrix();
   float factor=475*density/art.getWidth();
   scale.setScale(factor,factor);
   texture.setLocalMatrix(scale);
  }
  @Override protected void onBoundsChange(Rect b){
   rect.set(b);
   mask=new LinearGradient(b.left,0,b.left+Math.max(1,b.width()),0,0xd91a2118,0x001a2118,Shader.TileMode.CLAMP);
  }
  @Override public void draw(Canvas c){
   paint.setShader(null);paint.setColor(0xff384332);paint.setAlpha(opacity);
   c.drawRoundRect(rect,radius,radius,paint);
   paint.setShader(texture);paint.setAlpha(strength*opacity/255);
   c.drawRoundRect(rect,radius,radius,paint);
   paint.setShader(mask);paint.setAlpha(opacity);
   c.drawRoundRect(rect,radius,radius,paint);
  }
  @Override public void setAlpha(int alpha){opacity=alpha;invalidateSelf();}
  @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
  @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 }
}
