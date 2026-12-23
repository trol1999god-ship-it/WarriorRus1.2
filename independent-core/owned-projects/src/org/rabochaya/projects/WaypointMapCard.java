package org.rabochaya.projects;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Point callout and scrollable details opened from the map. */
final class WaypointMapCard {
 private static final int PANEL=MultiCam.PAPER, INK=MultiCam.INK;
 private final Activity owner;
 private final LocalMapView map;
 private final KmlProject.Feature feature;
 private final double[] point;

 WaypointMapCard(Activity owner,LocalMapView map,KmlProject.Feature feature,double[] point){
  this.owner=owner;
  this.map=map;
  this.feature=feature;
  this.point=point;
 }

 PopupWindow callout(Runnable open){
  float[] anchor=map.featureAnchor(point);
  int margin=dp(4);
  LinearLayout column=column();
  LinearLayout bubble=new LinearLayout(owner);
  bubble.setGravity(Gravity.CENTER_VERTICAL);
  bubble.setBackground(WorkspaceUi.panel(owner,PANEL,PANEL,4));
  bubble.setPadding(dp(9),dp(7),dp(11),dp(7));
  Drawable pin=icon("center_pin",20);
  TextView glyph=text("",14,Typeface.NORMAL);
  glyph.setCompoundDrawables(pin,null,null,null);
  bubble.addView(glyph,new LinearLayout.LayoutParams(dp(26),-2));
  LinearLayout labels=column();
  TextView title=text(feature.name,16,Typeface.NORMAL);
  title.setSingleLine(true);
  title.setEllipsize(TextUtils.TruncateAt.END);
  labels.addView(title);
  String elevation=elevation();
  if(!elevation.isEmpty())labels.addView(text(elevation,11,Typeface.ITALIC));
  bubble.addView(labels,new LinearLayout.LayoutParams(-2,-2));
  bubble.setContentDescription("Открыть карточку · "+feature.name);
  bubble.setMinimumWidth(dp(86));
  bubble.setMinimumHeight(dp(48));
  int limit=Math.max(1,Math.min(dp(232),map.getWidth()-2*margin));
  bubble.measure(View.MeasureSpec.makeMeasureSpec(limit,View.MeasureSpec.AT_MOST),
    View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
  int width=bubble.getMeasuredWidth(),height=bubble.getMeasuredHeight(),tailHeight=dp(13);
  int left=Math.max(margin,Math.min(map.getWidth()-width-margin,Math.round(anchor[0]-width/2f)));
  boolean above=anchor[1]>=height+tailHeight+dp(8);
  int top=Math.round(above?anchor[1]-height-tailHeight-dp(5):anchor[1]+dp(5));
  float tip=anchor[0]-left;
  View tail=new View(owner){
   final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
   final Path triangle=new Path();
   @Override protected void onDraw(Canvas canvas){
    float base=Math.max(dp(8),Math.min(getWidth()-dp(8),tip));
    float tipX=Math.max(0,Math.min(getWidth(),tip));
    float broad=above?0:getHeight();
    triangle.rewind();
    triangle.moveTo(base-dp(8),broad);
    triangle.lineTo(base+dp(8),broad);
    triangle.lineTo(tipX,above?getHeight():0);
    triangle.close();
    paint.setColor(PANEL);
    canvas.drawPath(triangle,paint);
   }
  };
  if(!above)column.addView(tail,new LinearLayout.LayoutParams(-1,tailHeight));
  column.addView(bubble,new LinearLayout.LayoutParams(-1,height));
  if(above)column.addView(tail,new LinearLayout.LayoutParams(-1,tailHeight));
  PopupWindow popup=new PopupWindow(column,width,height+tailHeight,true);
  popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
  popup.setOutsideTouchable(true);
  bubble.setOnClickListener(v->{popup.dismiss();open.run();});
  popup.showAsDropDown(map,left,top-map.getHeight(),Gravity.LEFT);
  return popup;
 }

 Dialog sheet(List<WorkspaceUi.Item> pointActions,List<WorkspaceUi.Item> editActions,Runnable edit,WorkspaceUi.Item delete){
  Dialog card=new Dialog(owner);
  card.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout layout=column();
  layout.setBackgroundColor(PANEL);
  Window window=card.getWindow();
  int fullHeight=Math.max(dp(100),map.getHeight()-dp(16));
  boolean wide=map.getWidth()>map.getHeight();
  int initialHeight=wide?Math.min(fullHeight,Math.max(dp(260),map.getHeight()/2)):fullHeight;
  ScrollView scroll=new ScrollView(owner){
   private boolean compact=initialHeight<fullHeight;
   private float downY;

   @Override public boolean dispatchTouchEvent(MotionEvent event){
    if(event.getActionMasked()==MotionEvent.ACTION_DOWN)downY=event.getRawY();
    if(compact&&event.getActionMasked()==MotionEvent.ACTION_MOVE&&downY-event.getRawY()>dp(12)){
     compact=false;
     window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,fullHeight);
     // Keep the content at its top when the gesture first expands the sheet.
     MotionEvent cancel=MotionEvent.obtain(event);
     cancel.setAction(MotionEvent.ACTION_CANCEL);
     super.dispatchTouchEvent(cancel);
     cancel.recycle();
     return true;
    }
    return super.dispatchTouchEvent(event);
   }
  };
  LinearLayout body=column();
  scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
  layout.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

  View grip=new View(owner);
  grip.setBackground(WorkspaceUi.panel(owner,0xffd8dbd4,0xffd8dbd4,4));
  LinearLayout.LayoutParams gripSize=new LinearLayout.LayoutParams(dp(28),dp(5));
  gripSize.gravity=Gravity.CENTER_HORIZONTAL;
  gripSize.topMargin=dp(10);
  body.addView(grip,gripSize);

  LinearLayout header=new LinearLayout(owner);
  header.setGravity(Gravity.CENTER_VERTICAL);
  header.setBackground(MultiCam.header(owner));
  header.setPadding(dp(14),dp(10),dp(8),dp(10));
  TextView pin=text("",16,Typeface.NORMAL);
  pin.setCompoundDrawables(icon("center_pin",24),null,null,null);
  header.addView(pin,new LinearLayout.LayoutParams(dp(40),-2));
  LinearLayout names=column();
  names.addView(text("Локальные метки",14,Typeface.ITALIC));
  names.addView(text(feature.name,20,Typeface.BOLD_ITALIC));
  header.addView(names,new LinearLayout.LayoutParams(0,-2,1));
  TextView editButton=text("",16,Typeface.NORMAL);
  editButton.setContentDescription("Изменить свойства");
  editButton.setGravity(Gravity.CENTER);
  editButton.setBackground(MultiCam.button(owner));
  editButton.setPadding(dp(12),0,0,0);
  editButton.setCompoundDrawables(icon("mark_edit",20),null,null,null);
  editButton.setOnClickListener(view->{card.dismiss();edit.run();});
  header.addView(editButton,new LinearLayout.LayoutParams(dp(44),dp(44)));
  body.addView(header,new LinearLayout.LayoutParams(-1,-2));
  body.addView(mapPreview(),new LinearLayout.LayoutParams(-1,dp(MultiCam.tablet(owner)?184:112)));

  addShortcuts(body,card,pointActions,delete);

  LinearLayout location=section(body,"МЕСТОПОЛОЖЕНИЕ");
  WorkspaceUi.Item copy=WorkspaceUi.Item.withIcon("Буфер обмена","clipboard",()->
    new CenterLocationActions(owner,point[1],point[0],map.viewport()[2]).copyChoices());
  location.addView(shortcut(copy,copy.action),new LinearLayout.LayoutParams(dp(36),dp(40)));
  LinearLayout details=column();
  details.setPadding(dp(10),dp(5),dp(10),dp(8));
  addValue(details,"Координаты",CoordinateSettings.display(owner,point[1],point[0],CoordinateSettings.primary(owner)));
  if(CoordinateSettings.prefs(owner).getBoolean("show_secondary",true))
   addValue(details,"",CoordinateSettings.display(owner,point[1],point[0],CoordinateSettings.secondary(owner)));
  if(!elevation().isEmpty())addValue(details,"Высота",elevation());
  String date=creationDate();
  if(!date.isEmpty())addValue(details,"Дата",date);
  body.addView(details,new LinearLayout.LayoutParams(-1,-2));
  section(body,"ПУТЕВАЯ ТОЧКА");
  for(WorkspaceUi.Item action:pointActions)addAction(body,card,action);
  section(body,"ИЗМЕНИТЬ");
  for(WorkspaceUi.Item action:editActions)addAction(body,card,action);

  TextView close=text("ЗАКРЫТЬ",13,Typeface.BOLD);
  close.setGravity(Gravity.CENTER_VERTICAL);
  close.setPadding(dp(12),0,dp(20),0);
  close.setCompoundDrawables(icon("close",16),null,null,null);
  close.setCompoundDrawablePadding(dp(8));
  close.setOnClickListener(v->card.dismiss());
  LinearLayout.LayoutParams closeSize=new LinearLayout.LayoutParams(-2,dp(44));
  closeSize.gravity=Gravity.END;
  if(wide)body.addView(close,closeSize);
  else layout.addView(close,closeSize);
  card.setContentView(layout);
  window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
  window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
  window.setDimAmount(.35f);
  window.setGravity(Gravity.BOTTOM);
  card.show();
  window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,initialHeight);
  return card;
 }

 private View mapPreview(){
  View preview=new View(owner){
   @Override protected void onDraw(Canvas canvas){
    map.drawWaypointPreview(canvas,point,getWidth(),getHeight());
   }
  };
  preview.setContentDescription("Предпросмотр карты");
  return preview;
 }

 private void addAction(LinearLayout body,Dialog dialog,WorkspaceUi.Item item){
  TextView row=text(item.title,16,Typeface.NORMAL);
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setPadding(dp(18),0,dp(14),0);
  row.setCompoundDrawables(icon(MultiCam.action(item.title,item.icon),23),null,null,null);
  row.setCompoundDrawablePadding(dp(13));
  row.setOnClickListener(v->{if(item.dismissOnAction)dialog.dismiss();item.action.run();});
  body.addView(row,new LinearLayout.LayoutParams(-1,dp(MultiCam.tablet(owner)?54:48)));
 }

 private void addShortcuts(LinearLayout body,Dialog card,List<WorkspaceUi.Item> actions,WorkspaceUi.Item delete){
  int count=actions.size()+1;
  int width=Math.max(1,map.getWidth()-dp(20));
  int columns=Math.max(2,Math.min(count,width/dp(94)));
  int cell=Math.min(dp(133),width/columns);
  LinearLayout row=null;
  for(int index=0;index<count;index++){
   if(index%columns==0){
    row=new LinearLayout(owner);
    row.setGravity(Gravity.CENTER_HORIZONTAL);
    body.addView(row,new LinearLayout.LayoutParams(-1,-2));
   }
   WorkspaceUi.Item action=index<actions.size()?actions.get(index):delete;
   TextView button=text("Экспортировать как…".equals(action.title)?"Экспорт":action.title,13,Typeface.NORMAL);
   button.setContentDescription(action.title);
   button.setGravity(Gravity.CENTER);
   button.setPadding(dp(4),dp(7),dp(4),dp(6));
   button.setCompoundDrawables(null,icon(MultiCam.action(action.title,action.icon),30),null,null);
   button.setCompoundDrawablePadding(dp(4));
   button.setMinHeight(dp(74));
   boolean danger=action==delete;
   button.setBackground(WorkspaceUi.panel(owner,danger?0xff392a23:MultiCam.TILE,danger?0x66ff7875:MultiCam.LINE,10));
   if(danger)button.setTextColor(MultiCam.DANGER);
   button.setOnClickListener(v->{if(action.dismissOnAction)card.dismiss();action.action.run();});
   LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(cell-dp(6),-1);
   size.setMargins(dp(3),dp(5),dp(3),dp(5));
   row.addView(button,size);
  }
 }

 private ImageButton shortcut(WorkspaceUi.Item action,Runnable onClick){
  ImageButton button=new ImageButton(owner);
  button.setContentDescription(action.title);
  button.setBackground(WorkspaceUi.panel(owner,MultiCam.TILE,MultiCam.LINE,7));
  button.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
  button.setPadding(dp(10),dp(10),dp(10),dp(10));
  button.setImageDrawable(MapHud.controlIcon(owner,action.icon));
  button.setOnClickListener(v->onClick.run());
  return button;
 }

 private LinearLayout section(LinearLayout body,String title){
  LinearLayout row=new LinearLayout(owner);
  row.setGravity(Gravity.CENTER_VERTICAL);
  int gap=dp(MultiCam.tablet(owner)?18:8);
  row.setPadding(gap,gap,gap,dp(4));
  TextView label=text(title,12,Typeface.BOLD);
  label.setLetterSpacing(.07f);
  label.setTextColor(MultiCam.GOLD);
  row.addView(label,new LinearLayout.LayoutParams(-2,-2));
  LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(0,dp(1),1);
  line.leftMargin=dp(8);
  row.addView(divider(),line);
  body.addView(row,new LinearLayout.LayoutParams(-1,-2));
  return row;
 }

 private View divider(){
  View line=new View(owner);
  line.setBackgroundColor(0x33b8bfaa);
  return line;
 }

 private void addValue(LinearLayout body,String heading,String value){
  LinearLayout row=new LinearLayout(owner);
  if(MultiCam.tablet(owner))row.setPadding(dp(20),dp(6),0,dp(6));
  TextView label=text(heading,14,Typeface.NORMAL);
  label.setGravity(Gravity.RIGHT);
  label.setPadding(0,0,dp(8),0);
  row.addView(label,new LinearLayout.LayoutParams(dp(112),-2));
  row.addView(text(value,15,Typeface.BOLD),new LinearLayout.LayoutParams(0,-2,1));
  body.addView(row,new LinearLayout.LayoutParams(-1,-2));
 }

 private String elevation(){
  if(point.length<3||Double.isNaN(point[2])||Double.isInfinite(point[2]))return "";
  return (point[2]>0?"+":"")+DisplayUnits.elevation(point[2],DisplayUnits.distanceMode(owner));
 }

 private String creationDate(){
  if(feature.element==null)return "";
  String saved=ObjectExchange.data(feature.element).get("createdAt");
  if(saved==null)return "";
  saved=saved.trim();
  Date date=KmlTimeFilter.instant(saved);
  if(date==null)return "";
  String suffix=saved.substring(saved.length()-6);
  SimpleDateFormat format=new SimpleDateFormat("dd.MM.yyyy HH:mm:ss",Locale.ROOT);
  format.setTimeZone(TimeZone.getTimeZone(suffix.matches("[+-][0-9]{2}:[0-9]{2}")?"GMT"+suffix:"UTC"));
  return format.format(date);
 }

 private Drawable icon(String name,int size){
  Drawable drawable=MapHud.controlIcon(owner,name);
  drawable.setBounds(0,0,dp(size),dp(size));
  return drawable;
 }

 private TextView text(String value,int size,int style){
  TextView view=new TextView(owner);
  view.setText(value);
  view.setTextColor(INK);
  view.setTextSize(size);
  view.setTypeface(WorkspaceUi.font(owner),style);
  return view;
 }

 private LinearLayout column(){
  LinearLayout column=new LinearLayout(owner);
  column.setOrientation(LinearLayout.VERTICAL);
  return column;
 }

 private int dp(int value){return WorkspaceUi.dp(owner,value);}
}
