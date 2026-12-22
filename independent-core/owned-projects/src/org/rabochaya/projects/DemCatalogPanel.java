package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The catalog's elevation branch. Its previews and cache sizes use actual local data. */
final class DemCatalogPanel extends LinearLayout {
 interface Host {
  void manage();
  void open(double[] bounds);
 }

 private static final int TEXT=MultiCam.INK;
 private static final int[] DEFAULT_COLORS={0xff77c299,0xffcbdb89,0xffa3bb82,0xffd0d5da,0xffedc58b,0xff93adce};
 private final Activity owner;
 private final long project;
 private final Host host;
 private final DemMapCache cache;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final Map<HgtHillshade.Style,Bitmap> previews=new EnumMap<>(HgtHillshade.Style.class);
 private DemMapCache.Source source;
 private HgtHillshade.Style details;
 private boolean coverageExpanded=true,modelsExpanded=true,busy;
 private volatile boolean closed;
 private int generation;
 private String status;

 DemCatalogPanel(Activity owner,long project,Host host){
  super(owner);
  this.owner=owner;
  this.project=project;
  this.host=host;
  cache=new DemMapCache(owner,project);
  setOrientation(VERTICAL);
 }

 boolean busy(){return busy;}

 void refresh(){
  try{
   DemMapCache.Source latest=cache.inspect();
   if(latest==null||source==null||!latest.stamp.equals(source.stamp)){
    previews.clear();
    int current=++generation;
    if(latest!=null)worker.execute(()->loadPreviews(latest,current));
   }
   source=latest;
   status=null;
  }catch(IOException failure){
   source=null;
   previews.clear();
   generation++;
   status=failure.getMessage();
  }
  render();
 }

 private void loadPreviews(DemMapCache.Source latest,int current){
  Map<HgtHillshade.Style,Bitmap> loaded=new EnumMap<>(HgtHillshade.Style.class);
  for(HgtHillshade.Style style:HgtHillshade.Style.values()){
   if(closed||Thread.currentThread().isInterrupted())break;
   try{loaded.put(style,cache.preview(latest,style));}
   catch(IOException unavailable){break;}
  }
  owner.runOnUiThread(()->{
   if(closed||current!=generation){for(Bitmap image:loaded.values())image.recycle();return;}
   previews.putAll(loaded);
   if(!busy)render();
  });
 }

 boolean back(){
  if(details==null||busy)return false;
  details=null;
  render();
  return true;
 }

 void close(){
  closed=true;
  worker.shutdownNow();
 }

 private int dp(int value){return WorkspaceUi.dp(owner,value);}

 private TextView text(String value,int size,boolean bold){
  TextView label=new TextView(owner);
  label.setText(value);
  label.setTextColor(TEXT);
  label.setTextSize(size);
  label.setTypeface(WorkspaceUi.font(owner),bold?Typeface.BOLD:Typeface.NORMAL);
  label.setGravity(Gravity.CENTER_VERTICAL);
  return label;
 }

 private void line(String value,int size,boolean bold){
  TextView label=text(value,size,bold);
  label.setPadding(0,dp(6),0,dp(6));
  addView(label,new LayoutParams(-1,-2));
 }

 private void render(){
  removeAllViews();
  if(details!=null){renderDetails();return;}
  line("Высота над уровнем моря",19,true);
  CheckBox enabled=new CheckBox(owner);
  enabled.setText("Использовать данные высот");
  enabled.setTextColor(TEXT);
  enabled.setTypeface(WorkspaceUi.font(owner));
  enabled.setMinHeight(dp(44));
  enabled.setChecked(project>0&&DemActivity.usesHeights(owner,project));
  enabled.setEnabled(project>0&&!busy);
  enabled.setOnCheckedChangeListener((button,checked)->DemActivity.setUseHeights(owner,project,checked));
  addView(enabled,new LayoutParams(-1,-2));

  CheckBox automatic=new CheckBox(owner);
  automatic.setText("Автоматически загружать данные высот");
  automatic.setTextColor(TEXT);
  automatic.setTypeface(WorkspaceUi.font(owner));
  automatic.setMinHeight(dp(44));
  automatic.setChecked(project>0&&DemActivity.autoHeights(owner,project));
  automatic.setEnabled(project>0&&!busy);
  automatic.setOnCheckedChangeListener((button,checked)->DemActivity.setAutoHeights(owner,project,checked));
  addView(automatic,new LayoutParams(-1,-2));

  Button attribution=new Button(owner);
  attribution.setAllCaps(false);
  attribution.setText("Источники данных высот");
  attribution.setOnClickListener(v->WorkspaceUi.showDialog(owner,new android.app.AlertDialog.Builder(owner)
    .setTitle("Mapzen Terrain Tiles")
    .setMessage(TerrainHeights.ATTRIBUTION)
    .setPositiveButton("Закрыть",null)));
  addView(attribution,new LayoutParams(-1,-2));

  Button manage=new Button(owner);
  manage.setText("Управление DEM");
  manage.setTypeface(WorkspaceUi.font(owner));
  manage.setAllCaps(false);
  manage.setEnabled(project>0&&!busy);
  manage.setOnClickListener(v->host.manage());
  addView(manage,new LayoutParams(-1,dp(48)));
  if(status!=null)line(status,13,false);
  if(source==null&&status==null)line("Mapzen Terrain Tiles · тайлы видимой области",13,false);

  line("В окрестности 1 × 1 км синим показаны низины, красным — высоты. На обзорных масштабах шкала общая.",13,false);
  group("ВЫСОТА НАД УРОВНЕМ МОРЯ",coverageExpanded,()->{coverageExpanded=!coverageExpanded;render();});
  if(coverageExpanded)card(HgtHillshade.Style.COVERAGE);
  group("ЦИФРОВАЯ МОДЕЛЬ РЕЛЬЕФА (DEM)",modelsExpanded,()->{modelsExpanded=!modelsExpanded;render();});
  if(modelsExpanded)for(HgtHillshade.Style style:HgtHillshade.Style.values())
   if(style!=HgtHillshade.Style.COVERAGE)card(style);
 }

 private void group(String title,boolean expanded,Runnable toggle){
  String origin=source==null?"Mapzen Terrain Tiles":"Ориентировочные данные из SRTM HGT";
  TextView header=text((expanded?"▴   ":"▾   ")+title+"\n     "+origin,13,false);
  header.setPadding(0,dp(12),0,dp(7));
  header.setMinHeight(dp(46));
  header.setEnabled(!busy);
  header.setOnClickListener(v->toggle.run());
  addView(header,new LayoutParams(-1,-2));
 }

 private void artwork(FrameLayout surface,HgtHillshade.Style style){
  surface.setBackgroundColor(DEFAULT_COLORS[style.ordinal()]);
  Bitmap bitmap=previews.get(style);
  if(bitmap==null)return;
  ImageView image=new ImageView(owner);
  image.setImageBitmap(bitmap);
  image.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  image.setScaleType(ImageView.ScaleType.CENTER_CROP);
  surface.addView(image,new FrameLayout.LayoutParams(-1,-1));
 }

 private void card(HgtHillshade.Style style){
  FrameLayout card=new FrameLayout(owner);
  artwork(card,style);
  View veil=new View(owner);
  veil.setBackgroundColor(0x8c1a2118);
  card.addView(veil,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout row=new LinearLayout(owner);
  row.setPadding(dp(6),dp(5),0,dp(5));
  row.setGravity(Gravity.CENTER_VERTICAL);
  if(style.overlay){
   ImageView icon=new ImageView(owner);
   icon.setImageDrawable(MapHud.controlIcon(owner,"layers"));
   row.addView(icon,new LayoutParams(dp(19),dp(19)));
  }
  LinearLayout labels=new LinearLayout(owner);
  labels.setOrientation(VERTICAL);
  int titleSize=getResources().getConfiguration().screenWidthDp<360?14:16;
  TextView title=text(style.title,titleSize,false);
  title.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
  labels.addView(title,new LayoutParams(-1,-2));
  TextView bytes=text(source==null?"Mapzen Terrain Tiles":"Кэш "+size(cache.cached(source,style).length()),12,false);
  bytes.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
  labels.addView(bytes,new LayoutParams(-1,-2));
  row.addView(labels,new LayoutParams(0,-2,1));
  TextView menu=text("⋮",23,true);
  menu.setGravity(Gravity.CENTER);
  menu.setContentDescription("Действия: "+style.title);
  menu.setEnabled(!busy);
  menu.setOnClickListener(v->actions(style));
  row.addView(menu,new LayoutParams(dp(42),dp(48)));
  card.addView(row,new FrameLayout.LayoutParams(-1,-2));
  card.setEnabled(!busy);
  card.setOnClickListener(v->show(style,style.overlay));
  LayoutParams position=new LayoutParams(-1,-2);
  position.bottomMargin=dp(8);
  addView(card,position);
 }

 private static String size(long bytes){
  if(bytes<1024)return bytes+" Б";
  double kib=bytes/1024.0;
  return kib<1024?String.format(Locale.forLanguageTag("ru"),"%.1f КиБ",kib)
    :String.format(Locale.forLanguageTag("ru"),"%.2f МиБ",kib/1024);
 }

 private void actions(HgtHillshade.Style style){
  String[] labels={"Показать","Добавить как слой","Детали","Очистить кэш"};
  String[] icons={"layers","apply","layer_details","close"};
  ArrayAdapter<String> rows=new ArrayAdapter<String>(owner,android.R.layout.select_dialog_item,labels){
   @Override public View getView(int position,View convert,ViewGroup parent){
    TextView row=(TextView)super.getView(position,convert,parent);
    row.setTypeface(WorkspaceUi.font(owner),position==0?Typeface.BOLD:Typeface.NORMAL);
    Drawable icon=MapHud.controlIcon(owner,icons[position]);
    icon.setBounds(0,0,dp(22),dp(22));
    row.setCompoundDrawables(icon,null,null,null);
    row.setCompoundDrawablePadding(dp(12));
    return row;
   }
  };
  WorkspaceUi.showDialog(owner,new AlertDialog.Builder(owner).setTitle(style.title)
    .setAdapter(rows,(dialog,which)->{
     if(which==2){details=style;render();}
     else if(which==3)confirmClear(style);
     else show(style,which==1);
    }).setNegativeButton("Отмена",null));
 }

 private void renderDetails(){
  line("Карты",19,true);
  FrameLayout picture=new FrameLayout(owner);
  artwork(picture,details);
  addView(picture,new LayoutParams(-1,dp(110)));
  line("ИНФОРМАЦИЯ",13,true);
  line("Имя  "+details.title,15,true);
  line("ФАЙЛЫ",13,true);
  if(source==null)line("Источник  Mapzen Terrain Tiles",14,false);
  else{
   line("Источник  "+source.name,14,false);
   line("Сетка  "+source.samples+" × "+source.samples,14,false);
   line("Размер модели  "+size(source.bytes),14,false);
   File rendered=cache.cached(source,details);
   if(rendered.isFile()){
    line("Файл кэша  "+rendered.getName(),14,false);
    line("Размер кэша  "+size(rendered.length()),14,false);
   }else line("Кэш  0 Б",14,false);
  }
  Button back=new Button(owner);
  back.setText("Назад");
  back.setAllCaps(false);
  back.setOnClickListener(v->back());
  addView(back,new LayoutParams(-1,dp(48)));
 }

 private void confirmClear(HgtHillshade.Style style){
  WorkspaceUi.showDialog(owner,new AlertDialog.Builder(owner).setTitle("Очистить кэш?")
    .setMessage(style.title)
    .setPositiveButton("Очистить",(d,w)->{
     try{cache.clear(style);status=null;}
     catch(IOException failure){status=failure.getMessage();}
     render();
    }).setNegativeButton("Отмена",null));
 }

 private void show(HgtHillshade.Style style,boolean overlay){
  if(busy)return;
  if(project<=0)return;
  final MapCompositionSettings.Snapshot previous;
  try{previous=MapCompositionSettings.load(owner,project);}
  catch(IOException failure){status=failure.getMessage();render();return;}
  if(source==null){
   try{showTerrain(style,overlay,previous);}
   catch(IOException|IllegalArgumentException failure){status=failure.getMessage();render();}
   return;
  }
  DemMapCache.Source selected=source;
  busy=true;
  status="Построение карты DEM…";
  render();
  worker.execute(()->{
   String error=null;
   double[] bounds=null;
   try{bounds=cache.show(selected,style,overlay,previous,()->{
    if(closed||Thread.currentThread().isInterrupted())throw new IOException("Построение отменено");
   });}
   catch(Exception failure){error=failure.getMessage()==null?"Построение DEM не завершено":failure.getMessage();}
   final String failed=error;
   final double[] extent=bounds;
   owner.runOnUiThread(()->{
    if(closed)return;
    busy=false;
    if(failed!=null){details=null;status=failed;render();}
    else host.open(extent);
   });
  });
 }
 private void showTerrain(HgtHillshade.Style style,boolean overlay,MapCompositionSettings.Snapshot previous)throws IOException{
  MapComposition.Layer requested=MapComposition.Layer.terrain(style);

  MapComposition next=MapCompositionSettings.displayed(owner,previous);
  boolean present=false;
  for(MapComposition.Layer layer:next.layers){
   if(layer.id.equals(requested.id)){
    present=true;
    next=next.visible(layer.id,true);
   }else if(!overlay&&layer.visible)next=next.visible(layer.id,false);
  }
  if(!present)next=next.add(requested);
  else next=next.move(requested.id,next.layers.size()-1);
  MapCompositionSettings.save(owner,project,previous,next,true);
  if(style!=HgtHillshade.Style.COVERAGE)OnlineMapSettings.enableForFirstLayer(owner);
  host.open(null);
 }
}
