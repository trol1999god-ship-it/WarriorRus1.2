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
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/** Local marks list docked beside the existing map. */
final class MapMarksPanel extends LinearLayout {
 static final String TITLE="Метки на экране";
 private static final String[] ORDERS={
  "Тип (a–z)","Тип (z–a)","Имя (a–z)","Имя (z–a)","Дата (1–9)","Дата (9–1)",
  "Расстояние от центра экрана (1–9)","Расстояние от центра экрана (9–1)",
  "Высота (1–9)","Высота (9–1)","Иконка (1–9)"
 };
 private static final int PAPER=MultiCam.PANEL, INK=MultiCam.INK;

 interface Actions {
  void close();
  void localMarks();
  boolean hidden(KmlProject.Feature feature);
  void toggle(KmlProject.Feature feature);
  void setHidden(List<KmlProject.Feature> features,boolean hidden);
  void showAll();
  void hideAll();
  void center(KmlProject.Feature feature);
  WorkspaceUi.Item target(KmlProject.Feature feature);
  void share(KmlProject.Feature feature);
  WorkspaceUi.Item openWith(KmlProject.Feature feature);
  void details(KmlProject.Feature feature);
  void properties(KmlProject.Feature feature);
  void color(KmlProject.Feature feature);
  void points(KmlProject.Feature feature);
  void export(KmlProject.Feature feature);
  void moveToFolder(KmlProject.Feature feature);
  void removeFromMap(KmlProject.Feature feature);
  void delete(KmlProject.Feature feature);
  void exportSet(Element folder);
  void saveAll(List<KmlProject.Feature> features);
  double sortDistance(KmlProject.Feature feature);
  String distance(KmlProject.Feature feature);
  void clear();
 }

 private final Activity owner;
 private final Actions actions;
 private final List<Mark> topLevel=new ArrayList<>();
 private List<Mark> rows=topLevel;
 private final List<Mark> trail=new ArrayList<>();
 private final TextView groupName,groupCount;
 private final ListView list;
 private final Rows adapter;
 private boolean side;
 private int order;
 private ImageButton sortButton;

 MapMarksPanel(Activity owner,List<KmlProject.Feature> features,Actions actions){
  super(owner);
  this.owner=owner;
  this.actions=actions;
  Map<Element,Mark> groups=new IdentityHashMap<>();
  for(KmlProject.Feature feature:features){
   List<Mark> siblings=topLevel;
   for(Element folder:displayFolders(feature.element)){
    Mark group=groups.get(folder);
    if(group==null){
     group=new Mark(folder);
     groups.put(folder,group);
     siblings.add(group);
    }
    group.features.add(feature);
    siblings=group.children;
   }
   siblings.add(new Mark(feature));
  }
  int previous=owner.getPreferences(0).getBoolean("onscreen_marks_name_descending",false)?3:2;
  order=owner.getPreferences(0).getInt("onscreen_marks_order",previous);
  if(order<0||order>=ORDERS.length)order=previous;
  sortRows();
  setOrientation(VERTICAL);
  setBackground(WorkspaceUi.panel(owner,PAPER,MultiCam.EDGE,12));
  setClickable(true);

  LinearLayout header=new LinearLayout(owner);
  header.setGravity(Gravity.CENTER_VERTICAL);
  header.setBackground(MultiCam.header(owner));
  ImageView icon=new ImageView(owner);
  icon.setImageDrawable(MapHud.controlIcon(owner,"marks_list"));
  icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
  icon.setPadding(dp(6),dp(8),dp(6),dp(8));
  icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  header.addView(icon,new LayoutParams(dp(28),dp(36)));
  TextView title=label(TITLE,15,Color.WHITE);
  title.setTypeface(WorkspaceUi.font(owner),Typeface.BOLD);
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
  groupName=label("МЕТКИ",13,MultiCam.GOLD);
  groupCount=label(rows.size()+" элем.",11,INK);
  labels.addView(groupName);
  labels.addView(groupCount);
  group.addView(labels,new LayoutParams(0,-2,1));
  if(!rows.isEmpty()){
   sortButton=control(sortIcon(),"Сортировать по…",this::chooseSort);
   group.addView(sortButton,new LayoutParams(dp(36),dp(36)));
   group.addView(control("layer_handle","Меню меток",this::groupMenu),new LayoutParams(dp(36),dp(36)));
  }
  addView(group,new LayoutParams(-1,-2));

  list=new ListView(owner);
  list.setDivider(new android.graphics.drawable.ColorDrawable(MultiCam.LINE));
  list.setDividerHeight(1);
  list.setCacheColorHint(Color.TRANSPARENT);
  adapter=new Rows();
  list.setAdapter(adapter);
  list.setOnItemClickListener((parent,view,position,id)->open(rows.get(position)));
  list.setOnItemLongClickListener((parent,view,position,id)->{
   contextMenu(rows.get(position));
   return true;
  });
  addView(list,new LayoutParams(-1,compactHeight()));
 }

 private static final class Mark {
  final String name;
  final KmlProject.Feature feature;
  final Element folder;
  final List<Mark> children=new ArrayList<>();
  final List<KmlProject.Feature> features=new ArrayList<>();
  Mark(KmlProject.Feature feature){this.feature=feature;folder=null;name=feature.name;}
  Mark(Element folder){feature=null;this.folder=folder;name=ObjectTree.displayName(folder);}
 }

 private static List<Element> displayFolders(Element feature){
  List<Element> folders=new ArrayList<>();
  if(feature==null)return folders;
  Element pointSet=null;
  int archiveDepth=0;
  for(Node node=feature.getParentNode();node instanceof Element;node=node.getParentNode()){
   Element folder=(Element)node;
   if(ObjectTree.is(folder,"Folder")||ObjectTree.is(folder,"Document"))folders.add(folder);
   if(pointSet==null&&"1".equals(FeatureEdits.property(folder,CenterMark.POINT_SET)))pointSet=folder;
   if("1".equals(FeatureEdits.property(folder,ObjectProjectTransfer.MAP_ARCHIVE)))archiveDepth=folders.size();
  }
  if(archiveDepth>0){
   List<Element> archiveFolders=folders.subList(0,archiveDepth);
   Collections.reverse(archiveFolders);
   return archiveFolders;
  }
  return pointSet==null?Collections.emptyList():Collections.singletonList(pointSet);
 }

 private int compactHeight(){return dp(Math.min(3,rows.size())*60);}

 void setOnSide(boolean side){
  this.side=side;
  list.setLayoutParams(side?new LayoutParams(-1,0,1):new LayoutParams(-1,compactHeight()));
 }

 private void open(Mark mark){
  if(mark.feature!=null){featureMenu(mark.feature);return;}
  trail.add(mark);
  setRows(mark.children,mark.name);
 }

 private void contextMenu(Mark mark){
  if(mark.feature!=null){featureMenu(mark.feature);return;}
  CenterActionDialog menu=new CenterActionDialog(owner,mark.name);
  menu.command("Открыть",null,"mark_set",()->open(mark));
  menu.command("Экспортировать как…","KMZ","center_open_with",()->actions.exportSet(mark.folder));
  menu.show();
 }

 boolean back(){
  if(trail.isEmpty())return false;
  trail.remove(trail.size()-1);
  Mark parent=trail.isEmpty()?null:trail.get(trail.size()-1);
  setRows(parent==null?topLevel:parent.children,parent==null?"МЕТКИ":parent.name);
  return true;
 }

 private void setRows(List<Mark> next,String title){
  rows=next;
  groupName.setText(title);
  groupCount.setText(rows.size()+" элем.");
  sortRows();
  adapter.notifyDataSetChanged();
  list.setSelection(0);
  setOnSide(side);
 }

 void refreshDistances(){
  for(int i=0;i<list.getChildCount();i++)((MarkRow)list.getChildAt(i)).refreshDistance();
 }

 private void sortRows(){
  Collator names=ObjectListing.listingCollator();
  boolean descending=(order&1)!=0;
  Map<Mark,Double> values=new IdentityHashMap<>();
  Map<Mark,String> labels=new IdentityHashMap<>();
  if(order>=4&&order<=9)for(Mark mark:rows)values.put(mark,measurement(mark,order/2));
  if(order==10){
   Map<org.w3c.dom.Document,KmlComponentStyle.Resolver> styles=new IdentityHashMap<>();
   for(Mark mark:rows){
    if(mark.folder!=null){labels.put(mark,"0");continue;}
    Element feature=mark.feature.element;
    KmlComponentStyle.Resolver resolver=styles.get(feature.getOwnerDocument());
    if(resolver==null){
     resolver=new KmlComponentStyle.Resolver(feature.getOwnerDocument());
     styles.put(feature.getOwnerDocument(),resolver);
    }
    String href=resolver.resolve(feature).symbol.get("href");
    labels.put(mark,href==null||href.isEmpty()?type(mark):href);
   }
  }
  Collections.sort(rows,(a,b)->{
   int sorted;
   switch(order/2){
    case 0:sorted=names.compare(type(a),type(b));break;
    case 1:return descending?names.compare(b.name,a.name):names.compare(a.name,b.name);
    case 5:sorted=labels.get(a).compareTo(labels.get(b));break;
    default:
     double first=values.get(a),second=values.get(b);
     if(Double.isNaN(first)!=Double.isNaN(second))return Double.isNaN(first)?1:-1;
     sorted=Double.compare(first,second);
   }
   return sorted==0?names.compare(a.name,b.name):descending?-sorted:sorted;
  });
 }

 private String type(Mark mark){
  if(mark.folder!=null)return "Папка";
  String kind=FeatureEdits.property(mark.feature.element,ObjectExchange.KIND);
  if("rte".equals(kind))return "Маршрут";
  if("trk".equals(kind))return "Трек";
  if(mark.feature.shapes.isEmpty())return "";
  switch(mark.feature.shapes.get(0).type){
   case "Point":return "Точка";
   case "LineString":return "Путь";
   case "Polygon":return "Область";
   default:return mark.feature.shapes.get(0).type;
  }
 }

 private double measurement(Mark mark,int kind){
  if(kind==2){
   Element element=mark.folder==null?mark.feature.element:mark.folder;
   String created=FeatureEdits.property(element,"createdAt");
   Date time=created.isEmpty()?null:KmlTimeFilter.instant(created.replaceFirst("([+-]\\d{2})(\\d{2})$","$1:$2"));
   if(time==null)time=KmlTimeFilter.read(element).instant();
   return time==null?Double.NaN:time.getTime();
  }
  if(mark.feature==null||mark.feature.shapes.isEmpty())return Double.NaN;
  if(kind==4){
   KmlProject.Geometry shape=mark.feature.shapes.get(0);
   if(shape.rings.isEmpty()||shape.rings.get(0).isEmpty())return Double.NaN;
   double[] point=shape.rings.get(0).get(0);
   return point.length>2?point[2]:Double.NaN;
  }
  return actions.sortDistance(mark.feature);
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
   menuAction(items,dialog,"Сохранить все","center_copy",()->{
    List<KmlProject.Feature> selected=new ArrayList<>();
    for(Mark mark:rows){
     if(mark.feature!=null)selected.add(mark.feature);
     else selected.addAll(mark.features);
    }
    actions.saveAll(selected);
   });
   menuAction(items,dialog,"Убрать все","clear_marks",this::confirmClear);
   section(items,"ПОКАЗАТЬ");
   menuAction(items,dialog,"Показать все","eye",()->{actions.showAll();adapter.notifyDataSetChanged();});
   menuAction(items,dialog,"Скрыть все","eye_off",()->{actions.hideAll();adapter.notifyDataSetChanged();});
   section(items,"СОРТИРОВАТЬ ПО…");
  }
  for(int index=0;index<ORDERS.length;index++){
   final int selection=index;
   RadioButton order=new RadioButton(owner);
   order.setText(ORDERS[index]);
   order.setTextColor(INK);
   order.setTextSize(16);
   order.setButtonTintList(null);
   order.setButtonDrawable(orderIndicator());
   order.setPadding(dp(12),0,0,0);
   order.setChecked(this.order==selection);
   order.setMinHeight(dp(42));
   order.setOnClickListener(v->{changeOrder(selection);dialog.dismiss();});
   items.addView(order,new LayoutParams(-1,-2));
  }
  showMenu(dialog);
 }

 private void showMenu(AlertDialog dialog){
  WorkspaceUi.showDialog(owner,dialog);
  WorkspaceUi.fitRecordedDialogOnWideMap(owner,dialog);
  android.widget.Button cancel=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
  cancel.setCompoundDrawables(menuIcon("cancel",20),null,null,null);
  cancel.setCompoundDrawablePadding(dp(4));
 }

 private void section(LinearLayout list,String text){
  LinearLayout row=new LinearLayout(owner);
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setPadding(0,dp(6),0,0);
  row.addView(label(text,12,MultiCam.GOLD),new LayoutParams(-2,-2));
  View line=new View(owner);
  line.setBackgroundColor(0xff46513b);
  LayoutParams position=new LayoutParams(0,dp(1),1);
  position.leftMargin=dp(6);
  row.addView(line,position);
  list.addView(row,new LayoutParams(-1,-2));
 }

 private Drawable orderIndicator(){
  GradientDrawable border=circle(MultiCam.TILE,16);
  border.setStroke(dp(1),0xffd0dce1);
  GradientDrawable base=circle(0xffe6edf2,16);
  LayerDrawable selected=new LayerDrawable(new Drawable[]{base,circle(MultiCam.GOLD,8)});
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
  row.setCompoundDrawables(menuIcon(MultiCam.action(text,glyph),23),null,null,null);
  row.setCompoundDrawablePadding(dp(12));
  row.setOnClickListener(v->{dialog.dismiss();action.run();});
  list.addView(row,new LayoutParams(-1,-2));
 }

 private Drawable menuIcon(String glyph,int size){
  Drawable icon=MapHud.controlIcon(owner,glyph);
  icon.setBounds(0,0,dp(size),dp(size));
  return icon;
 }

 private String sortIcon(){return (order&1)!=0?"sort_name_down":"sort_name";}

 private void changeOrder(int selection){
  order=selection;
  owner.getPreferences(0).edit().putInt("onscreen_marks_order",selection).apply();
  sortButton.setImageDrawable(MapHud.controlIcon(owner,sortIcon()));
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
  menuAction(items,dialog,"Поделиться","center_copy",()->actions.share(feature));
  WorkspaceUi.Item openWith=actions.openWith(feature);
  if(openWith!=null)menuAction(items,dialog,openWith.title,"center_open_with",openWith.action);
  menuAction(items,dialog,"Экспортировать как…","center_open_with",()->actions.export(feature));
  menuAction(items,dialog,"Детали","layer_details",()->actions.details(feature));
  menuAction(items,dialog,"Убрать","close",()->actions.removeFromMap(feature));
  boolean hidden=actions.hidden(feature);
  menuAction(items,dialog,hidden?"Показать":"Скрыть",hidden?"eye":"eye_off",()->toggle(feature));
  section(items,"ИЗМЕНИТЬ");
  menuAction(items,dialog,"Изменить цвет","mark_color",()->actions.color(feature));
  menuAction(items,dialog,"Изменить свойства","layer_details",()->actions.properties(feature));
  if(WorkspaceUi.canEditManagerPoints(feature.element))
   menuAction(items,dialog,"Изменить точки","mark_line",()->actions.points(feature));
  menuAction(items,dialog,"Перенести в папку","files",()->actions.moveToFolder(feature));
  menuAction(items,dialog,"Удалить","mark_delete",()->actions.delete(feature));
  String shape=feature.shapes.isEmpty()?"":feature.shapes.get(0).type;
  dialog.setIcon(MultiCam.icon(owner,"Point".equals(shape)?"pin":"Polygon".equals(shape)?"area":"route"));
  showMenu(dialog);
  dialog.getWindow().setLayout(Math.min(owner.getResources().getDisplayMetrics().widthPixels,dp(502)),-2);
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
  button.setBackground(new android.graphics.drawable.InsetDrawable(MultiCam.button(owner),dp(2)));
  button.setOnClickListener(v->run.run());
  return button;
 }

 private final class Rows extends BaseAdapter {
  @Override public int getCount(){return rows.size();}
  @Override public Mark getItem(int position){return rows.get(position);}
  @Override public long getItemId(int position){return position;}
  @Override public View getView(int position,View convert,ViewGroup parent){
   Mark feature=getItem(position);
   MarkRow row=convert instanceof MarkRow?(MarkRow)convert:new MarkRow();
   row.bind(feature);
   return row;
  }
 }

 private final class MarkRow extends LinearLayout {
  private final ImageView icon;
  private final TextView name,distance;
  private final ImageButton eye;
  private Mark mark;

  MarkRow(){
   super(owner);
   setMinimumHeight(dp(60));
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
   name.setOnClickListener(view->open(mark));
   name.setOnLongClickListener(view->{contextMenu(mark);return true;});
   body.addView(name,new LayoutParams(-1,-2));
   distance=label("",11,INK);
   distance.setGravity(Gravity.RIGHT);
   distance.setPadding(0,0,dp(12),0);
   body.addView(distance,new LayoutParams(-1,-2));
   eye=control("eye","",this::toggleVisibility);
   eye.setPadding(dp(9),dp(9),dp(9),dp(9));
   addView(eye,new LayoutParams(dp(40),dp(40)));
  }

  void bind(Mark mark){
   this.mark=mark;
   KmlProject.Feature feature=mark.feature;
   String shape=feature==null||feature.shapes.isEmpty()?"":feature.shapes.get(0).type;
   icon.setImageDrawable(MapHud.controlIcon(owner,feature==null?"mark_set":"Point".equals(shape)?"marks":"Polygon".equals(shape)?"mark_area":"mark_line"));
   name.setText(mark.name);
   refreshDistance();
   boolean hidden=hidden();
   eye.setImageDrawable(MapHud.controlIcon(owner,hidden?"eye_off":"eye"));
   eye.setContentDescription((hidden?"Показать · ":"Скрыть · ")+mark.name);
  }

  private boolean hidden(){
   if(mark.feature!=null)return actions.hidden(mark.feature);
   for(KmlProject.Feature feature:mark.features)if(!actions.hidden(feature))return false;
   return true;
  }

  private void toggleVisibility(){
   if(mark.feature!=null){toggle(mark.feature);return;}
   actions.setHidden(mark.features,!hidden());
   adapter.notifyDataSetChanged();
  }

  void refreshDistance(){
   String next=mark.feature==null?"":actions.distance(mark.feature);
   if(!next.contentEquals(distance.getText()))distance.setText(next);
   int visibility=next.isEmpty()?GONE:VISIBLE;
   if(distance.getVisibility()!=visibility)distance.setVisibility(visibility);
  }
 }
}
