package org.rabochaya.projects;
import android.app.*;import android.content.*;import android.net.Uri;import android.os.*;import android.widget.*;import android.view.*;import java.io.*;import java.util.*;import java.util.concurrent.*;
import org.w3c.dom.Element;
/** Own raster map viewer with local MBTiles or explicit online sources. */
public final class LocalMapActivity extends Activity implements LocalMapView.Listener {
 private static final int SNAPSHOT_DPI=300;
 private static final int CAPTURE_CENTER_PHOTO=4305;
 private static final int CAPTURE_CENTER_AUDIO=4306;
 private static final int LOCAL_MARKS=4307;
 static final String EXTERNAL_MAP_NAME="external_map_name";
 private static final int IMPORT_MAP=4301,IMPORT_TIFF=4302,IMPORT_OZI=4303,EXPORT_MAP_SNAPSHOT=4304,DEM=4602,CATALOG=4502,LAYERS=4503;private PopupWindow popup;private boolean mapInputLocked,mapOnly;private FrameLayout mapScene;private final IdentityHashMap<View,Integer> chromeAccessibility=new IdentityHashMap<>();private String pendingMapSnapshot;
 private boolean layersPanelOpen;
 private MapLayersPanel layersPanel;
 private boolean marksPanelOpen;
 private MapMarksPanel marksPanel;
 private MarksPresentation marksPresentation=new MarksPresentation();
 private static final class MarksPresentation {
  final Set<String> hidden=new HashSet<>();
  final Set<String> removed=new HashSet<>();
 }
 @Override public Object onRetainNonConfigurationInstance(){return marksPresentation;}
 private Runnable snapshotAfterDialog;
 private int snapshotViewportWidth,snapshotViewportHeight;
 private MagneticHeading mapCompass;
 private BarometerDialog barometer;
 private TextView compassArrow,compassCourse;
 private LinearLayout compassPanel;
 private boolean mapForeground;
 private double compassHeading=Double.NaN;
 private String compassReason="ожидаются данные датчиков";
 private int headingAccuracy;
 private final NorthReference northReference=new NorthReference();private double[] creationPoint;private LinearLayout zoomButtons;private SeekBar zoomSlider;private boolean draggingZoomSlider;private MapDock mapDock;private long projectId;private LinearLayout root;private TextView coordinates,targetStatus,tileCoverage;private double[] localTarget;private TextView status,tileNotice,scaleValue;private LinearLayout mapNotes;private String tileIssue;private MapScaleView mapScale;private LocalMapView map;private HgtRaster dem;private List<KmlProject.Feature> features;private KmlSymbolAssets symbolAssets;
 private boolean busy,refreshOnResume,refreshMapOnResume;private volatile boolean disposed;private final ExecutorService worker=Executors.newSingleThreadExecutor();private long lastError;private LinearLayout drawingRow;private String pendingDrawType;private ArrayList<double[]> pendingDrawPoints;
 private Bundle pendingEdit;
 private EditForm activeEdit;
 private Dialog waypointCard;
 private CenterLineDraft centerLine;
 private TerrainHeights terrainHeights;
 private Bundle pendingCenterLine;
 private Bundle pendingCenterPhoto;
 private Bundle pendingCenterAudio;
 private CenterMark drawingMark;
 private boolean drawingFromCenter;
 private static final class EditForm {
  final AlertDialog dialog;final String id,type,token;final EditText name,note,coords;
  final Map<String,EditText> extra;
  final TextView waypointStyle;
  final TextView waypointIcon;
  final RouteStrokeField routeStroke;
  EditForm(AlertDialog dialog,String id,String type,String token,EditText name,EditText note,EditText coords,Map<String,EditText> extra,TextView waypointStyle,TextView waypointIcon,RouteStrokeField routeStroke){
   this.dialog=dialog;this.id=id;this.type=type;this.token=token;this.name=name;this.note=note;this.coords=coords;
   this.extra=extra;
   this.waypointStyle=waypointStyle;
   this.waypointIcon=waypointIcon;
   this.routeStroke=routeStroke;
  }
  Bundle snapshot(long project){
   String title=name.getText().toString(),description=note.getText().toString();
   String positions=coords==null?null:coords.getText().toString();
   // Keep the activity state comfortably below the Binder transaction limit.
   long size=(long)title.length()+description.length()+(positions==null?0:positions.length());
   if(size>200000)return null;
   Bundle state=new Bundle();
   state.putLong("project",project);state.putString("id",id);state.putString("type",type);state.putString("token",token);
   state.putString("name",title);state.putString("note",description);state.putString("coords",positions);
   state.putBoolean("note_open",note.isShown());
   state.putBoolean("coords_open",coords!=null&&coords.isShown());
   Bundle extraState=new Bundle();
   for(Map.Entry<String,EditText> field:extra.entrySet()){
    String value=field.getValue().getText().toString();
    size+=value.length();
    if(size>200000)return null;
    extraState.putString(field.getKey(),value);
    extraState.putBoolean(field.getKey()+"_open",field.getValue().isShown());
   }
   state.putBundle("extra",extraState);
   if(waypointStyle!=null){state.putString("waypoint_style",((WaypointStyle)waypointStyle.getTag()).code);
    state.putBoolean("waypoint_style_open",waypointStyle.isShown());}
   if(waypointIcon!=null&&waypointIcon.getTag() instanceof WaypointIcons.Selection){
    WaypointIcons.Selection icon=(WaypointIcons.Selection)waypointIcon.getTag();
    state.putString("waypoint_icon",icon.name);
    state.putByteArray("waypoint_svg",icon.svg);
   }
   if(routeStroke!=null)routeStroke.saveDraft(state);
   return state;
  }
 }
 public static void open(Activity parent,long project){Intent i=new Intent(parent,LocalMapActivity.class);i.putExtra("project",project);parent.startActivity(i);}
 protected void onCreate(Bundle state){super.onCreate(state);terrainHeights=new TerrainHeights(this,this::refreshElevationReadout);mapCompass=new MagneticHeading(this,this::displayCompassReading);projectId=getIntent().getLongExtra("project",-1);Object retained=getLastNonConfigurationInstance();if(retained instanceof MarksPresentation)marksPresentation=(MarksPresentation)retained;root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(MapHud.BAR);
  root.addOnLayoutChangeListener((view,left,top,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{
   if(right-left!=oldRight-oldLeft||bottom-top!=oldBottom-oldTop)layoutMapPanels();
  });
  setContentView(root);WorkspaceUi.systemBars(this);applyMapScreenOptions(false);if(state!=null){pendingMapSnapshot=state.getString("pending_map_snapshot");mapInputLocked=state.getBoolean("map_input_locked");mapOnly=state.getBoolean("map_only");layersPanelOpen=state.getBoolean("map_layers_open");marksPanelOpen=state.getBoolean("map_marks_open");pendingEdit=state.getBundle("map_edit");pendingDrawType=state.getString("drawing_type");drawingFromCenter=state.getBoolean("drawing_from_center");pendingCenterLine=state.getBundle("center_line");pendingCenterPhoto=state.getBundle("center_photo");Object saved=state.getSerializable("drawing_points");if(saved instanceof ArrayList)pendingDrawPoints=(ArrayList<double[]>)saved;
   pendingCenterAudio=state.getBundle("center_audio");
   Bundle savedDrawing=state.getBundle("center_drawing_mark");
   if(savedDrawing!=null)drawingMark=CenterMark.restore(savedDrawing);
  }load();}
 private TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTypeface(WorkspaceUi.font(this));t.setTextColor(0xffffffff);t.setTextSize(size);t.setPadding(14,10,14,10);return t;}
 private void button(LinearLayout row,String name,final Runnable action){Button b=WorkspaceUi.button(this,name,()->{if(!busy)action.run();});b.setTextSize(12);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,(int)(50*getResources().getDisplayMetrics().density),1);p.setMargins(2,2,2,2);row.addView(b,p);}
 private File mapFile(){return LocalRasterStore.mapFile(this,projectId,"");}
 private void message(String s){root.removeAllViews();root.addView(label(s,17));}
 private void load(){busy=true;message("Открытие локальной карты…");worker.execute(()->{ProjectStore store=new ProjectStore(this);try{final KmlProject snapshot=store.load(projectId);final List<KmlProject.Feature> f=snapshot.features(true);final KmlSymbolAssets icons=new KmlSymbolAssets(snapshot.root().getOwnerDocument(),snapshot.entry,snapshot.assets);runOnUiThread(()->{if(!disposed){features=f;symbolAssets=icons;busy=false;ProjectSession.remember(this,projectId);show(true);restoreEditForm();openExternalMap();}});}catch(final Exception e){runOnUiThread(()->{if(!disposed){busy=false;message("Не удалось открыть проект: "+e.getMessage());LinearLayout row=new LinearLayout(this);root.addView(row);button(row,"К списку",()->finish());}});}finally{store.close();}});}
 private void show(boolean restore){
  if(waypointCard!=null)waypointCard.dismiss();
  if(centerLine!=null){pendingCenterLine=centerLine.state();centerLine=null;}
  if(disposed)return;if(map!=null){saveView();map.close();map=null;}closeDem();try{File terrain=DemActivity.file(this,projectId);if(terrain.isFile()&&DemActivity.usesHeights(this,projectId))dem=HgtRaster.owned(terrain,projectId);}catch(IOException e){error("DEM недоступен: "+e.getMessage());}root.removeAllViews();root.setOrientation(LinearLayout.VERTICAL);layersPanel=null;marksPanel=null;
  boolean onlineMode=OnlineMapSettings.active(this,projectId);TileSource source=onlineMode?OnlineMapSettings.source(this):null;
  MapComposition composition=null;String compositionError="";try{if(MapCompositionSettings.active(this,projectId))composition=MapCompositionSettings.load(this,projectId).composition;}catch(Exception e){compositionError="Состав карт не прочитан: "+e.getMessage();}
  onlineTerrainVisible=false;
  if(composition!=null)for(MapComposition.Layer layer:composition.layers)
   if(layer.visible&&layer.opacity>0&&layer.terrainStyle()!=null)onlineTerrainVisible=true;
  FrameLayout scene=new FrameLayout(this){
   private boolean touchMapOnly;
   @Override protected boolean drawChild(android.graphics.Canvas canvas,View child,long time){
    return (!mapOnly||child==map||child==mapNotes)&&super.drawChild(canvas,child,time);
   }
   @Override public boolean dispatchTouchEvent(MotionEvent event){
    if(event.getActionMasked()==MotionEvent.ACTION_DOWN)touchMapOnly=mapOnly;
    return touchMapOnly&&map!=null?map.dispatchTouchEvent(event):super.dispatchTouchEvent(event);
   }
  };
  mapScene=scene;
  chromeAccessibility.clear();
  root.addView(scene,new LinearLayout.LayoutParams(-1,0,1));
  map=new LocalMapView(this,features,mapFile(),this,source,OnlineMapSettings.network(this),composition);scene.addView(map,new FrameLayout.LayoutParams(-1,-1));if(symbolAssets!=null)map.setSymbols(symbolAssets);
  map.autoTerrain(DemActivity.usesHeights(this,projectId)&&DemActivity.autoHeights(this,projectId));
  map.showFeatures(visibleMapFeatures());
  map.restoreManualBearing(getPreferences(0).getFloat("view_"+projectId+"_bearing",0));
  map.setManualRotation(getPreferences(0).getBoolean("rotate_map_touch",true));
  applyZoomGestureSettings();
  map.restorePitch(getPreferences(0).getFloat("view_"+projectId+"_pitch",0));
  map.setPitchEnabled(getPreferences(0).getBoolean("map_pitch",true));
  map.setTrackPreprocessing(getPreferences(0).getBoolean("preprocess_gpx_tracks",false));
  applyTrackAnnotations();
  applyDisplayResolution();
  int control=MultiCam.dockSize(this),edge=MultiCam.edge(this),dockHeight=control;
  LinearLayout mapReadout=new LinearLayout(this);
  mapReadout.setOrientation(LinearLayout.VERTICAL);
  LinearLayout coordinateBar=new LinearLayout(this);
  FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.LEFT);
  cp.setMargins(edge,edge,edge,0);scene.addView(mapReadout,cp);
  mapReadout.addView(coordinateBar,new LinearLayout.LayoutParams(-2,-2));
  createCompassPanel(scene,edge);
  coordinates=label("Координаты центра · WGS 84",11);coordinates.setBackground(MapHud.panel(this));coordinates.setTextColor(MapHud.INK);coordinates.setContentDescription("Настройки координат центра");coordinates.setOnClickListener(v->coordinateOptions());coordinates.setVisibility(getPreferences(0).getBoolean("show_coordinates",true)?View.VISIBLE:View.GONE);
  coordinates.setIncludeFontPadding(false);
  coordinates.setTypeface(WorkspaceUi.font(this),android.graphics.Typeface.BOLD);
  coordinates.setLineSpacing(WorkspaceUi.dp(this,3),1f);
  coordinates.setPadding(WorkspaceUi.dp(this,12),WorkspaceUi.dp(this,8),WorkspaceUi.dp(this,12),WorkspaceUi.dp(this,8));
  coordinateBar.addView(coordinates,new LinearLayout.LayoutParams(-2,-2,1));
  targetStatus=label("",11);
  targetStatus.setBackground(MapHud.panel(this));
  targetStatus.setTextColor(MapHud.INK);
  targetStatus.setVisibility(View.GONE);
  targetStatus.setOnClickListener(view->targetMenu());
  mapReadout.addView(targetStatus,new LinearLayout.LayoutParams(-2,-2));
  tileCoverage=label("",11);
  tileCoverage.setTextColor(MapHud.INK);
  tileCoverage.setBackground(MapHud.panel(this));
  mapReadout.addView(tileCoverage,new LinearLayout.LayoutParams(-2,-2));
  applyTileIndicators();
  applyTarget();
  ImageButton collapse=MapHud.button(this,"collapse","Свернуть / развернуть координаты",
    ()->setCenterReadoutVisible(coordinates.getVisibility()!=View.VISIBLE));
  MapHud.insetButton(this,collapse,8,15);
  coordinateBar.addView(collapse,new LinearLayout.LayoutParams(control,control));
  mapScale=new MapScaleView(this);
  mapScale.setVisibility(getPreferences(0).getBoolean("show_scale_bar",true)?View.VISIBLE:View.GONE);
  map.setLabelsVisible(getPreferences(0).getBoolean("show_labels",true));
  map.setGeographicGridVisible(getPreferences(0).getBoolean("show_geographic_grid",false));
  map.setGridFormats(CoordinateSettings.primary(this),CoordinateSettings.secondary(this));
  applyGridAppearance();
  map.setSecondaryGridVisible(getPreferences(0).getBoolean("show_secondary_grid",false));
  map.setRadiusRulerVisible(getPreferences(0).getBoolean("show_radius_ruler",false));
  map.setNightRaster(getPreferences(0).getBoolean("map_night_raster",false));
  LinearLayout.LayoutParams scaleLayout=new LinearLayout.LayoutParams(-2,-2);
  scaleLayout.topMargin=edge;mapReadout.addView(mapScale,scaleLayout);
  scaleValue=label("",11);
  scaleValue.setTextColor(MapHud.INK);
  scaleValue.setBackground(MapHud.panel(this));
  scaleValue.setPadding(edge,WorkspaceUi.dp(this,2),edge,WorkspaceUi.dp(this,2));
  scaleValue.setVisibility(getPreferences(0).getBoolean("show_scale_value",false)?View.VISIBLE:View.GONE);
  mapReadout.addView(scaleValue,new LinearLayout.LayoutParams(-2,-2));
  setupMapNotes(source,composition,compositionError);
  int bottom=MultiCam.bottom(this);
  FrameLayout.LayoutParams statusLayout=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.LEFT);
  statusLayout.setMargins(edge,edge,edge,0);
  LinearLayout notes=mapNotes;
  scene.addView(notes,statusLayout);
  mapReadout.addOnLayoutChangeListener((view,left,top,right,readoutBottom,oldLeft,oldTop,oldRight,oldBottom)->{
   FrameLayout.LayoutParams space=(FrameLayout.LayoutParams)notes.getLayoutParams();
   if(space.topMargin!=readoutBottom+edge){
    space.topMargin=readoutBottom+edge;
    notes.setLayoutParams(space);
   }
  });
  zoomButtons=new LinearLayout(this);
  zoomButtons.setOrientation(LinearLayout.VERTICAL);
  zoomButtons.setBackground(MultiCam.pattern(this,182,12));
  zoomButtons.setVisibility(getPreferences(0).getBoolean("show_zoom",true)?View.VISIBLE:View.GONE);
  FrameLayout.LayoutParams zoomLayout=new FrameLayout.LayoutParams(control,-2,Gravity.BOTTOM|Gravity.RIGHT);
  zoomLayout.setMargins(0,0,edge,bottom);
  scene.addView(zoomButtons,zoomLayout);
  rebuildZoomControls();
  tileIssue=null;
  tileNotice=label("!",14);
  tileNotice.setTextColor(MapHud.INK);
  tileNotice.setGravity(Gravity.CENTER);
  tileNotice.setPadding(0,0,0,0);
  tileNotice.setContentDescription("Ошибка загрузки карты");
  tileNotice.setBackground(new android.graphics.drawable.InsetDrawable(MapHud.panel(this),WorkspaceUi.dp(this,9)));
  tileNotice.setVisibility(View.GONE);
  tileNotice.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Загрузка карты")
    .setMessage(tileIssue).setNegativeButton("Закрыть",null)
    .setPositiveButton("Повторить",(d,w)->{tileNotice.setVisibility(View.GONE);map.retryTiles();}).show());
  FrameLayout.LayoutParams noticeLayout=new FrameLayout.LayoutParams(control,control,Gravity.BOTTOM|Gravity.RIGHT);
  noticeLayout.setMargins(0,0,edge,bottom+2*dockHeight);
  scene.addView(tileNotice,noticeLayout);
  zoomButtons.addOnLayoutChangeListener((view,left,top,right,edgeBottom,oldLeft,oldTop,oldRight,oldBottom)->{
   int height=edgeBottom-top;
   int zoomBottom=((FrameLayout.LayoutParams)zoomButtons.getLayoutParams()).bottomMargin;
   if(noticeLayout.bottomMargin!=zoomBottom+height){
    noticeLayout.bottomMargin=zoomBottom+height;
    tileNotice.setLayoutParams(noticeLayout);
   }
  });
  mapDock=new MapDock(this,scene,zoomButtons,this::orientationMenu,
    dockAction("Меню",this::mainMenu),dockAction("Карты",this::mapsMenu),dockAction("Метки",this::marksMenu),
    dockAction("Файловый менеджер",this::filesMenu),dockAction("Ориентирование",this::compassTapped));
  updateMapInputLock();
  applyMapAppearance();
  applyMapOnly();
  drawingRow=null;if(pendingDrawType!=null&&pendingDrawPoints!=null){String type=pendingDrawType;ArrayList<double[]> points=pendingDrawPoints;pendingDrawType=null;pendingDrawPoints=null;if(("LineString".equals(type)||"Polygon".equals(type))&&points.size()<=2000){startDrawing(type);for(double[] c:points)if(c!=null&&c.length>=2)map.addDrawingPoint(c[0],c[1]);}}
  if(restore){SharedPreferences p=getPreferences(0);String key="view_"+projectId+"_";if(p.contains(key+"x"))try{map.restore(Double.parseDouble(p.getString(key+"x",".5")),Double.parseDouble(p.getString(key+"y",".5")),p.getFloat(key+"z",2));}catch(RuntimeException ignored){}}
  if(layersPanelOpen)showMapLayersPanel();
  if(marksPanelOpen)showMapMarksPanel();
  if(pendingCenterLine!=null){
   Bundle state=pendingCenterLine;
   pendingCenterLine=null;
   openCenterLine(CenterMark.restore(state),state.getDoubleArray("positions"),state.getParcelableArrayList("waypoints"));
  }
  if(pendingCenterPhoto!=null&&pendingCenterPhoto.getBoolean("ready"))finishCenterPhoto(RESULT_OK);
  saveRecordedAudio();
 }
 @Override public void centerTapped(){
  if(busy||mapOnly||mapInputLocked||map==null||centerLine!=null)return;
  double[] viewport=map.viewport();
  double lat=MapMath.lat(viewport[1]),lon=MapMath.lon(viewport[0]);
  CenterLocationActions location=new CenterLocationActions(this,lat,lon,viewport[2]);
  if(popup!=null)popup.dismiss();
  popup=WorkspaceUi.centerMenu(this,map,centerTargetAction(lat,lon),
      WorkspaceUi.Item.withIcon("Новая метка…","center_new_mark",()->centerMarks(lat,lon))
        .withShortcuts(
          WorkspaceUi.Item.withIcon("Быстрая путевая точка","center_pin",()->quickCenterPoint(lat,lon)),
          WorkspaceUi.Item.withIcon("Фототочка","center_camera",()->captureCenterPhoto(lat,lon))),
      WorkspaceUi.Item.withIcon("Инструменты…","center_tools",()->centerTools(lat,lon,location))
        .withShortcuts(
          WorkspaceUi.Item.withIcon("Информация","center_info",()->location.information(centerElevation(lon,lat))),
          WorkspaceUi.Item.withIcon("Открыть с помощью","center_open_with",location::openWith)));
 }

 private WorkspaceUi.Item centerTargetAction(double lat,double lon){
  WorkspaceUi.Item set=WorkspaceUi.Item.withIcon("Задать цель","center_target",()->setTarget(lat,lon));
  double[] target=localTarget;
  if(target==null)return set;
  WorkspaceUi.Item remove=WorkspaceUi.Item.withIcon("Убрать цель","close",this::clearTarget);
  if(DemProfile.metres(lon,lat,target[0],target[1])<.01)return remove;
  return remove.withShortcuts(WorkspaceUi.Item.withIcon("Центрировать","mark_center",
    ()->map.restore(MapMath.x(target[0]),MapMath.y(target[1]),map.viewport()[2])),set);
 }

 private void centerMarks(double lat,double lon){
  CenterActionDialog menu=new CenterActionDialog(this,"Новая метка");
  menu.heading("ЛОКАЛЬНЫЕ МЕТКИ");
  menu.command("Путевая точка","Создать путевую точку на карте.","center_new_mark",
    ()->showCenterMarkForm(CenterMark.Kind.POINT,lat,lon));
  menu.subcommand("Фототочка","center_camera",()->captureCenterPhoto(lat,lon));
  menu.subcommand("Аудиоточка","center_audio",()->captureCenterAudio(lat,lon));
  menu.command("Набор точек","Создать набор путевых точек на карте.","mark_set",
    ()->showCenterMarkForm(CenterMark.Kind.SET,lat,lon));
  menu.command("Маршрут","Проложить маршрут на карте по заданным точкам.","mark_line",
    ()->showCenterMarkForm(CenterMark.Kind.ROUTE,lat,lon));
  menu.command("Путь","Начертить путь на карте.","mark_path",()->showCenterMarkForm(CenterMark.Kind.PATH,lat,lon));
  menu.command("Область","Начертить область на карте.","mark_create_area",()->showCenterMarkForm(CenterMark.Kind.AREA,lat,lon));
  menu.command("Круг","Создать круговую область с заданным радиусом.","mark_circle",()->showCenterMarkForm(CenterMark.Kind.CIRCLE,lat,lon));
  menu.command("Текст","Добавить текст на карту.","mark_text",()->showCenterMarkForm(CenterMark.Kind.TEXT,lat,lon));
  menu.heading("ИНСТРУМЕНТЫ");
  centerToolCommands(menu,lat,lon);
  menu.show();
 }

 private void centerTools(double lat,double lon,CenterLocationActions location){
  CenterActionDialog menu=new CenterActionDialog(this,"Инструменты");
  centerToolCommands(menu,lat,lon);
  menu.heading("КООРДИНАТЫ ЦЕНТРА ЭКРАНА");
  menu.command("Информация",null,"center_info",()->location.information(centerElevation(lon,lat)));
  menu.command("Открыть с помощью",null,"center_open_with",location::openWith);
  menu.command("Поделиться",null,"center_open_with",location::share);
  menu.command("Копировать",null,"center_copy",location::copyChoices);
  menu.show();
 }

 private void centerToolCommands(CenterActionDialog menu,double lat,double lon){
  menu.command("Поиск на карте","Искать названия, координаты и прочее.","center_search",this::search);
  menu.command("Измерение","Измерить расстояние и азимут между точками.","center_measure",
    ()->startCenterTool(CenterMark.Kind.MEASURE,lat,lon));
  menu.command("Уклон","Рассчитать уклоны между точками.","center_slope",
    ()->startCenterTool(CenterMark.Kind.SLOPE,lat,lon));
 }

 private void showCenterMarkForm(CenterMark.Kind kind,double lat,double lon){
  if(busy||!canLeave())return;
  busy=true;
  worker.execute(()->{
   ProjectStore store=new ProjectStore(this);
   try{
    List<ObjectTree.Row> rows=ObjectTree.rows(store.load(projectId).root());
    runOnUiThread(()->{
     if(disposed)return;
     busy=false;
     CenterMarkDialog chooser=new CenterMarkDialog(this);
     if(kind==CenterMark.Kind.CIRCLE){
      chooser.showCircle(rows,(dialog,mark,radius)->{
       double[] viewport=map.viewport();
       saveCenterMark(mark,CenterCircle.ring(MapMath.lon(viewport[0]),MapMath.lat(viewport[1]),radius),dialog);
      });
     }else chooser.show(kind,rows,(dialog,mark)->{
      switch(kind){
       case ROUTE:dialog.dismiss();openCenterLine(mark,new double[]{lon,lat,0},null);break;
       case SET:dialog.dismiss();openCenterLine(mark,new double[0],null);break;
       case PATH:
       case AREA:
        if(!canMoveMap())return;
        dialog.dismiss();
        closeMapLayersPanel();
        drawingMark=mark;
        drawingFromCenter=true;
        startDrawing(mark.kind.geometry);
        break;
       default:saveCenterMark(mark,Collections.singletonList(new double[]{lon,lat,0}),dialog);
      }
     });
    });
   }catch(Exception failure){
    runOnUiThread(()->{if(!disposed){busy=false;error(failure.getMessage());}});
   }finally{store.close();}
  });
 }

 private void startCenterTool(CenterMark.Kind kind,double lat,double lon){
  Set<String> names=new HashSet<>();
  for(KmlProject.Feature feature:features)names.add(feature.name);
  int number=1;
  while(names.contains(kind.label+" "+number))number++;
  double elevation=kind==CenterMark.Kind.SLOPE?slopeElevation(lon,lat):0;
  openCenterLine(new CenterMark(kind,kind.label+" "+number,"",null),new double[]{lon,lat,elevation},null);
 }

 private double slopeElevation(double lon,double lat){
  double local=centerElevation(lon,lat);
  return Double.isNaN(local)?onlineElevation(lat,lon):local;
 }

 void slopeProfile(List<double[]> vertices){
  if(!DemActivity.usesHeights(this,projectId)){error("Включите использование данных высот");return;}
  if(vertices.size()<2){error("Укажите конец линии");return;}
  List<double[]> points=new ArrayList<>(vertices);
  boolean network=DemActivity.autoHeights(this,projectId)&&OnlineMapSettings.network(this);
  LinearLayout body=new LinearLayout(this);
  body.setOrientation(LinearLayout.VERTICAL);
  int margin=WorkspaceUi.dp(this,16);
  body.setPadding(margin,margin,margin,margin);
  TextView info=label("Чтение высот…",15);
  info.setTextColor(MultiCam.INK);
  body.addView(info);
  ScrollView scroll=new ScrollView(this);
  scroll.addView(body);
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
    .setTitle("Профиль высот").setView(scroll).setPositiveButton("Закрыть",null));
  java.util.concurrent.atomic.AtomicBoolean cancelled=new java.util.concurrent.atomic.AtomicBoolean();
  dialog.setOnDismissListener(d->cancelled.set(true));
  WorkspaceUi.showDialog(this,dialog);
  worker.execute(()->{
   try(SlopeHeights model=new SlopeHeights(this,projectId,network,cancelled)){
    DemProfile profile=DemProfile.trace(model,points,257);
    String sources=model.sources();
    runOnUiThread(()->{
     if(disposed||!dialog.isShowing())return;
     int units=DisplayUnits.distanceMode(this);
     double rise=profile.difference();
     String slope=Double.isNaN(rise)?"Нет данных в начале или конце линии":
      String.format(Locale.getDefault(),"Уклон %+.1f°    Перепад %s%s",profile.angle(),rise>0?"+":"",DisplayUnits.elevation(rise,units));
     info.setText(profile.valid==0?"Нет высот вдоль линии. Проверьте кэш DEM или подключите HGT.":
       slope+"\nДлина "+DisplayUnits.distance(profile.length,units)+"    Мин. "+DisplayUnits.elevation(profile.min,units)
       +"    Макс. "+DisplayUnits.elevation(profile.max,units));
     if(profile.valid>0){
      body.addView(new DemProfileView(this,profile),new LinearLayout.LayoutParams(-1,WorkspaceUi.dp(this,182)));
      TextView source=label(sources+(profile.valid<profile.height.length?" · Пробелы на графике — нет данных":""),13);
      source.setTextColor(MultiCam.SUB);
      body.addView(source);
     }
    });
   }catch(IOException|RuntimeException failure){
    runOnUiThread(()->{if(!disposed&&dialog.isShowing())info.setText(failure.getMessage());});
   }
  });
 }

 private double centerElevation(double lon,double lat){
  if(dem==null)return Double.NaN;
  try{return dem.height(lon,lat);}
  catch(IOException unreadable){return Double.NaN;}
 }

 private void quickCenterPoint(double lat,double lon){
  if(busy||!canLeave())return;
  saveCenterMark(new CenterMark(CenterMark.Kind.POINT,"Путевая точка","",null),
    Collections.singletonList(new double[]{lon,lat,0}),null);
 }

 private void captureCenterPhoto(double lat,double lon){
  if(busy||pendingCenterPhoto!=null||!canLeave())return;
  Bundle capture=new Bundle();
  try{
   String name=CenterPhotoProvider.prepare(this);
   capture.putString("name",name);
   capture.putDouble("lat",lat);
   capture.putDouble("lon",lon);
   pendingCenterPhoto=capture;
   Uri output=CenterPhotoProvider.uri(this,name);
   Intent intent=new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
     .putExtra(android.provider.MediaStore.EXTRA_OUTPUT,output)
     .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
   intent.setClipData(ClipData.newRawUri("Фототочка",output));
   startActivityForResult(intent,CAPTURE_CENTER_PHOTO);
  }catch(ActivityNotFoundException|IOException|SecurityException failure){
   finishCenterPhoto(RESULT_CANCELED);
   error("Не удалось открыть камеру: "+failure.getMessage());
  }
 }

 private void finishCenterPhoto(int result){
  Bundle capture=pendingCenterPhoto;
  if(capture==null)return;
  String name=capture.getString("name");
  File file=CenterPhotoProvider.file(this,name);
  if(result==RESULT_OK&&(map==null||busy)){
   capture.putBoolean("ready",true);
   return;
  }
  pendingCenterPhoto=null;
  revokeUriPermission(CenterPhotoProvider.uri(this,name),
    Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
  if(result!=RESULT_OK){file.delete();return;}
  CenterMark mark=new CenterMark(CenterMark.Kind.POINT,"Фототочка","",null);
  List<double[]> points=Collections.singletonList(new double[]{capture.getDouble("lon"),capture.getDouble("lat"),0});
  saveCenterMark(mark,points,null,file,null);
 }

 private void captureCenterAudio(double lat,double lon){
  if(busy||pendingCenterAudio!=null||!canLeave())return;
  pendingCenterAudio=new Bundle();
  pendingCenterAudio.putDoubleArray("position",new double[]{lon,lat,0});
  try{
   startActivityForResult(new Intent(android.provider.MediaStore.Audio.Media.RECORD_SOUND_ACTION),CAPTURE_CENTER_AUDIO);
  }catch(ActivityNotFoundException|SecurityException failure){
   pendingCenterAudio=null;
   error("Не удалось открыть приложение для записи звука");
  }
 }

 private void finishCenterAudio(int result,Intent data){
  if(pendingCenterAudio==null)return;
  if(result!=RESULT_OK){pendingCenterAudio=null;return;}
  Uri audio=data==null?null:data.getData();
  if(audio==null||!"content".equals(audio.getScheme())){
   pendingCenterAudio=null;
   error("Запись не получена");
   return;
  }
  pendingCenterAudio.putParcelable("audio",audio);
  saveRecordedAudio();
 }

 private void saveRecordedAudio(){
  if(pendingCenterAudio==null||map==null||busy)return;
  Uri audio=pendingCenterAudio.getParcelable("audio");
  if(audio==null)return;
  double[] position=pendingCenterAudio.getDoubleArray("position");
  pendingCenterAudio=null;
  CenterMark mark=new CenterMark(CenterMark.Kind.POINT,"Аудиоточка","",null);
  saveCenterMark(mark,Collections.singletonList(position),null,null,audio);
 }
 private void openCenterLine(CenterMark mark,double[] positions,ArrayList<Bundle> waypoints){
  if(map==null||!canLeave()||!canMoveMap())return;
  closeMapMarksPanel();
  closeMapLayersPanel();
  centerLine=new CenterLineDraft(this,map,mark,positions,waypoints,this::slopeElevation,
    this::showPointSetWaypoint,this::saveCenterDraft);
  map.setCenterLine(centerLine);
  mapDock.setMeasurementOpen(true);
  root.addView(centerLine,new LinearLayout.LayoutParams(-1,-2));
 }

 private void showPointSetWaypoint(){
  CenterLineDraft draft=centerLine;
  double[] viewport=map.viewport();
  double lon=MapMath.lon(viewport[0]),lat=MapMath.lat(viewport[1]);
  double elevation=centerElevation(lon,lat);
  long createdAt=System.currentTimeMillis();
  new CenterMarkDialog(this).showWaypointName((dialog,mark)->{
   draft.addWaypoint(new CenterMark.Waypoint(mark.name,
     new double[]{lon,lat,Double.isNaN(elevation)?0:elevation},createdAt));
   dialog.dismiss();
  });
 }

 private void saveCenterDraft(){
  if(busy)return;
  if(centerLine.emptySet())closeCenterLine();
  else saveCenterMark(centerLine.mark,centerLine.geometry(),null);
 }

 private void closeCenterLine(){
  root.removeView(centerLine);
  centerLine=null;
  map.setCenterLine(null);
  mapDock.setMeasurementOpen(false);
 }

 private void saveCenterMark(CenterMark mark,List<double[]> points,AlertDialog editor){
  saveCenterMark(mark,points,editor,null,null);
 }

 private void saveCenterMark(CenterMark mark,List<double[]> points,AlertDialog editor,File photo,Uri audio){
  if(busy)return;
  List<CenterMark.Waypoint> waypoints=mark.kind==CenterMark.Kind.SET?centerLine.waypoints():Collections.emptyList();
  busy=true;
  if(editor!=null){
   editor.setCancelable(false);
   editor.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
   editor.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
  }
  if(centerLine!=null)centerLine.setSaving(true);
  worker.execute(()->{
   ProjectStore store=new ProjectStore(this);
   try{
    CenterMarkMedia media=photo!=null?CenterMarkMedia.photo(photo):audio!=null?CenterMarkMedia.audio(this,audio):null;
    KmlProject snapshot=ObjectTreeWrites.saveCenterMark(store,projectId,mark,points,media,waypoints);
    List<KmlProject.Feature> updated=snapshot.features(true);
    KmlSymbolAssets icons=new KmlSymbolAssets(snapshot.root().getOwnerDocument(),snapshot.entry,snapshot.assets);
    runOnUiThread(()->{
     if(disposed)return;
     if(editor!=null)editor.dismiss();
     if(centerLine!=null)closeCenterLine();
     if(drawingMark==mark){map.cancelDrawing();drawingMark=null;drawingFromCenter=false;}
     busy=false;
     features=updated;
     symbolAssets=icons;
     show(true);
     if(mark.kind==CenterMark.Kind.SLOPE)slopeProfile(points);
    });
   }catch(Exception failure){
    runOnUiThread(()->{
     if(disposed)return;
     busy=false;
     if(editor!=null){
      editor.setCancelable(true);
      editor.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
      editor.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
     }
     if(centerLine!=null)centerLine.setSaving(false);
     WorkspaceUi.showDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
       .setTitle("Не удалось сохранить").setMessage(failure.getMessage()).setPositiveButton("OK",null));
    });
   }finally{
    if(photo!=null)photo.delete();
    store.close();
   }
  });
 }

 public void longPressed(double lat,double lon){if(busy||centerLine!=null)return;if(mapOnly||getPreferences(0).getBoolean("long_press_map_only",true)){mapOnly=!mapOnly;applyMapOnly();return;}menu(String.format(Locale.US,"%.6f, %.6f",lat,lon),item("Задать цель",()->setTarget(lat,lon)),item("Создать метку здесь",()->{creationPoint=new double[]{lon,lat};editObject(null,"Point");}),item("Начать маршрут здесь",()->{startDrawing("LineString");map.addDrawingPoint(lon,lat);}),item("Начать область здесь",()->{startDrawing("Polygon");map.addDrawingPoint(lon,lat);}),item("В центр карты",()->{double[] v=map.viewport();map.restore(MapMath.x(lon),MapMath.y(lat),v[2]);}));}
 private void rebuildZoomControls(){
  zoomButtons.removeAllViews();
  zoomSlider=null;
  draggingZoomSlider=false;
  int width=MultiCam.dockSize(this);
  if(getPreferences(0).getBoolean("zoom_slider",false)){
   int length=width*4;
   FrameLayout sliderFrame=new FrameLayout(this);
   SeekBar slider=new SeekBar(this);
   zoomSlider=slider;
   slider.setMax(230);
   slider.setContentDescription("Слайдер масштаба карты");
   slider.setProgress((int)Math.round(map.viewport()[2]*10));
   slider.setRotation(-90);
   slider.setEnabled(!mapInputLocked);
   sliderFrame.addView(slider,new FrameLayout.LayoutParams(length,width,Gravity.CENTER));
   zoomButtons.addView(sliderFrame,new LinearLayout.LayoutParams(width,length));
   slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar bar,int level,boolean fromUser){
     if(fromUser)map.zoomFromSlider(level/10d,!draggingZoomSlider);
    }
    public void onStartTrackingTouch(SeekBar bar){draggingZoomSlider=true;}
    public void onStopTrackingTouch(SeekBar bar){
     draggingZoomSlider=false;
     map.zoomFromSlider(bar.getProgress()/10d,true);
    }
   });
  }
  if(zoomButtonControlsEnabled()){
   zoomButtons.addView(zoomButton("plus","+",1),new LinearLayout.LayoutParams(width,width));
   zoomButtons.addView(zoomButton("minus","−",-1),new LinearLayout.LayoutParams(width,width));
  }
 }

 private boolean zoomButtonControlsEnabled(){
  SharedPreferences prefs=getPreferences(0);
  return prefs.getBoolean("zoom_buttons",!prefs.getBoolean("zoom_slider",false));
 }
 private ImageButton zoomButton(String icon, String label, int step) {
  ImageButton button=MapHud.button(this,icon,label,()->map.step(step));
  button.setEnabled(!mapInputLocked);
  button.setOnLongClickListener(view->{
   if(mapInputLocked||!getPreferences(0).getBoolean("zoom_hold_detail",false))return false;
   changeTileDetail(step);
   return true;
  });
  MapHud.insetButton(this,button,3,11);
  return button;
 }
 private WorkspaceUi.Item dockAction(String title,Runnable action){return item(title,()->{if(!busy)action.run();});}
 private WorkspaceUi.Item item(String title,Runnable action){return new WorkspaceUi.Item(title,action);}
 private void menu(String title,WorkspaceUi.Item...items){if(popup!=null)popup.dismiss();popup=WorkspaceUi.menu(this,(View)mapDock.getParent(),mapDock,title,items);}
 private boolean canLeave(){if(centerLine!=null)return false;if(map!=null&&map.drawingType()!=null){error("Завершите или отмените рисунок");return false;}return true;}
 private void mainMenu() {
  if (popup != null) popup.dismiss();
  snapshotViewportWidth=mapScene.getWidth();
  snapshotViewportHeight=mapScene.getHeight();
  applyMapScreenOptions(true);
  SharedPreferences prefs=getPreferences(0);
  popup = WorkspaceUi.recordedDockMenu(this, (View) mapDock.getParent(), mapDock, "Рабочая карта",
    () -> applyMapScreenOptions(false),
    item("Скрыть кнопки меню",mapDock::hideButtons),
    item(mapInputLocked ? "Разблокировать экран" : "Блокировать экран", this::toggleMapInputLock),
    item("Снимок экрана",this::mapSnapshotOptions),
    item("Настройки",()->openCanvasPreferences(true)),
    item("Выход",this::onBackPressed),
    WorkspaceUi.Item.options(),
    WorkspaceUi.Item.heading("Опции",null,null),
    WorkspaceUi.Item.inlineToggle("Координатная сетка: "+CoordinateSettings.name(this,CoordinateSettings.primary(this)),
      prefs.getBoolean("show_geographic_grid",false),
      ()->setPrimaryGridVisible(!prefs.getBoolean("show_geographic_grid",false))),
    WorkspaceUi.Item.inlineToggle("Координатная сетка: "+CoordinateSettings.name(this,CoordinateSettings.secondary(this)),
      prefs.getBoolean("show_secondary_grid",false),
      ()->setSecondaryGridVisible(!prefs.getBoolean("show_secondary_grid",false))),
    WorkspaceUi.Item.inlineToggle("Круговая масштабная линейка",prefs.getBoolean("show_radius_ruler",false),
      ()->setRadiusRulerVisible(!prefs.getBoolean("show_radius_ruler",false))),
    WorkspaceUi.Item.toggle("Ночной режим",prefs.getBoolean("map_night_raster",false),()->{
     boolean enabled=!prefs.getBoolean("map_night_raster",false);
     prefs.edit().putBoolean("map_night_raster",enabled).apply();
     map.setNightRaster(enabled);
    }));
 }
 private void toggleMapInputLock() {
  if (!canLeave()) return;
  mapInputLocked = !mapInputLocked;
  updateMapInputLock();
  Toast.makeText(this, mapInputLocked ? "Жесты карты заблокированы" : "Жесты карты разблокированы",
    Toast.LENGTH_SHORT).show();
 }
 private boolean canMoveMap() {
  if (!mapInputLocked) return true;
  error("Разблокируйте экран в меню карты");
  return false;
 }
 private void updateMapInputLock() {
  map.setInputLocked(mapInputLocked);
  mapDock.setMenuLocked(mapInputLocked);
  for(int i=0;i<zoomButtons.getChildCount();i++)zoomButtons.getChildAt(i).setEnabled(!mapInputLocked);
  if(zoomSlider!=null)zoomSlider.setEnabled(!mapInputLocked);
 }
 private void setCenterReadoutVisible(boolean visible){
  getPreferences(0).edit().putBoolean("show_coordinates",visible).apply();
  coordinates.setVisibility(visible?View.VISIBLE:View.GONE);
 }
 private void setPrimaryGridVisible(boolean visible){
  getPreferences(0).edit().putBoolean("show_geographic_grid",visible).apply();
  map.setGeographicGridVisible(visible);
 }
 private void setSecondaryGridVisible(boolean visible){
  getPreferences(0).edit().putBoolean("show_secondary_grid",visible).apply();
  map.setSecondaryGridVisible(visible);
 }
 private void setRadiusRulerVisible(boolean visible){
  getPreferences(0).edit().putBoolean("show_radius_ruler",visible).apply();
  map.setRadiusRulerVisible(visible);
 }
 private void longPressOptions(){WorkspaceUi.showDialog(this,longPressOptionsDialog());}
 private AlertDialog longPressOptionsDialog(){
  SharedPreferences prefs=getPreferences(0);
  return new AlertDialog.Builder(this).setTitle("Долгое нажатие на карту")
      .setSingleChoiceItems(new String[]{"Контекстное меню","Показать только карту"},
          prefs.getBoolean("long_press_map_only",true)?1:0,(dialog,index)->{
           prefs.edit().putBoolean("long_press_map_only",index==1).apply();
           dialog.dismiss();
          }).setNegativeButton("Отмена",null).create();
 }

 private void applyMapOnly(){
  if(mapScene==null)return;
  for(int i=0;i<mapScene.getChildCount();i++){
   View child=mapScene.getChildAt(i);
   if(child==map||child==mapNotes)continue;
   if(mapOnly){
    if(!chromeAccessibility.containsKey(child))chromeAccessibility.put(child,child.getImportantForAccessibility());
    child.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
   }else{
    Integer importance=chromeAccessibility.remove(child);
    if(importance!=null)child.setImportantForAccessibility(importance);
   }
  }
  if(status!=null)status.setVisibility(!mapOnly&&status.length()>0?View.VISIBLE:View.GONE);
  if(layersPanel!=null)layersPanel.setVisibility(mapOnly?View.GONE:View.VISIBLE);
  if(marksPanel!=null)marksPanel.setVisibility(mapOnly?View.GONE:View.VISIBLE);
  applyMapScreenOptions(false);
  mapScene.invalidate();
 }

 private void zoomOptions(){
  SharedPreferences prefs=getPreferences(0);
  menu("Управление масштабом",item("Инструмент масштабирования",this::chooseZoomControl),
      WorkspaceUi.Item.toggle("Масштабирование жестом",prefs.getBoolean("zoom_pinch",true),
          ()->toggleZoomGesture("zoom_pinch",true)),
      WorkspaceUi.Item.toggle("Подгонять масштаб к ближайшему уровню",prefs.getBoolean("zoom_snap",false),
          ()->toggleZoomGesture("zoom_snap",false)),
      WorkspaceUi.Item.toggle("Быстрые двойные касания",prefs.getBoolean("zoom_double_tap",true),
          ()->toggleZoomGesture("zoom_double_tap",true)),
      WorkspaceUi.Item.toggle("Масштабировать кнопками громкости",prefs.getBoolean("zoom_volume",true),
          ()->toggleZoomGesture("zoom_volume",true)),
      WorkspaceUi.Item.toggle("Удерживание +/- меняет детализацию",prefs.getBoolean("zoom_hold_detail",false),
          ()->toggleZoomGesture("zoom_hold_detail",false)));
 }

 private void chooseZoomControl(){
  SharedPreferences prefs=getPreferences(0);
  WorkspaceUi.showDialog(this,new AlertDialog.Builder(this).setTitle("Управление масштабом")
      .setSingleChoiceItems(new String[]{"Кнопки","Слайдер"},prefs.getBoolean("zoom_slider",false)?1:0,
          (dialog,index)->{
           prefs.edit().putBoolean("zoom_slider",index==1).remove("zoom_buttons").apply();
           rebuildZoomControls();
           if(mapDock!=null)mapDock.layoutControls();
           dialog.dismiss();
          }).setNegativeButton("Отмена",null));
 }

 private AlertDialog canvasZoomDialog(){
  SharedPreferences prefs=getPreferences(0);
  LinearLayout form=coordinateForm();
  addZoomCheck(form,"Кнопки","zoom_buttons",zoomButtonControlsEnabled());
  addZoomCheck(form,"Слайдер","zoom_slider",prefs.getBoolean("zoom_slider",false));
  form.addView(coordinateCaption("Двойное касание карты в одной точке для увеличения масштаба.\nДвойное касание карты в разных точках для уменьшения масштаба."));
  addZoomCheck(form,"Масштабировать кнопками громкости","zoom_volume",prefs.getBoolean("zoom_volume",true));
  addZoomCheck(form,"Автоматическая подгонка масштаба к ближайшему уровню при масштабировании жестом или слайдером","zoom_snap",prefs.getBoolean("zoom_snap",false));
  addZoomCheck(form,"Изменять уровень детализации карты удерживанием кнопок масштабирования +/-","zoom_hold_detail",prefs.getBoolean("zoom_hold_detail",false));
  ScrollView scroll=new ScrollView(this);
  scroll.setId(canvasViewId("canvas_zoom_scroll"));
  scroll.addView(form);
  return new AlertDialog.Builder(this).setTitle("Управление масштабом").setView(scroll)
      .setPositiveButton("Закрыть",null).create();
 }
 private void addZoomCheck(LinearLayout form,String label,String key,boolean selected){
  CheckBox box=new CheckBox(this);
  box.setText(label);
  box.setChecked(selected);
  form.addView(box);
  box.setOnCheckedChangeListener((button,enabled)->{
   SharedPreferences prefs=getPreferences(0);
   SharedPreferences.Editor edit=prefs.edit();
   // Old installations store only the slider flag. Preserve their current buttons choice.
   if("zoom_slider".equals(key)&&!prefs.contains("zoom_buttons"))
    edit.putBoolean("zoom_buttons",zoomButtonControlsEnabled());
   edit.putBoolean(key,enabled).apply();
   if(map==null)return;
   if("zoom_slider".equals(key)||"zoom_buttons".equals(key)){
    rebuildZoomControls();
    if(mapDock!=null)mapDock.layoutControls();
   }else applyZoomGestureSettings();
  });
 }

 private void toggleZoomGesture(String key,boolean initial){
  SharedPreferences prefs=getPreferences(0);
  prefs.edit().putBoolean(key,!prefs.getBoolean(key,initial)).apply();
  applyZoomGestureSettings();
 }

 private void applyZoomGestureSettings(){
  SharedPreferences prefs=getPreferences(0);
  map.setZoomGestures(prefs.getBoolean("zoom_pinch",true),prefs.getBoolean("zoom_snap",false),
      prefs.getBoolean("zoom_double_tap",true));
 }

 private void toggleTrackPreprocessing(){
  SharedPreferences prefs=getPreferences(0);
  boolean enabled=!prefs.getBoolean("preprocess_gpx_tracks",false);
  prefs.edit().putBoolean("preprocess_gpx_tracks",enabled).apply();
  map.setTrackPreprocessing(enabled);
 }

 private static final String[] MAP_SCREEN_KEYS={"map_hide_status", "map_immersive", "map_keep_screen_on", "map_confirm_exit", "map_show_locked"};

 private static final String GRID_STEP_LABEL="Шаг координатной сетки";
 private static final int[] GRID_STEPS={0,1000,2000,5000};
 private static final String[] GRID_STEP_NAMES={"Автоматически","1 × 1 км","2 × 2 км","5 × 5 км"};
 private static final String GRID_STEP_KEY="grid_step_metres";

 private Spinner gridStepChoice(LinearLayout form,SharedPreferences prefs) {
  int saved=prefs.getInt(GRID_STEP_KEY,0);
  int selected=0;
  for(int i=1;i<GRID_STEPS.length;i++)if(GRID_STEPS[i]==saved)selected=i;
  return gridChoice(form,GRID_STEP_LABEL,GRID_STEP_NAMES,selected);
 }

 private void applyGridAppearance() {
  SharedPreferences prefs=getPreferences(0);
  map.setGridAppearance(prefs.getInt("grid_density",1),prefs.getInt("grid_pattern",0),
    prefs.getBoolean("grid_minor_labels",true),prefs.getInt(GRID_STEP_KEY,0));
 }
 private void gridAppearance(){WorkspaceUi.showDialog(this,gridAppearanceDialog());}
 private AlertDialog canvasGridDialog(){
  SharedPreferences prefs=getPreferences(0);
  AlertDialog.Builder builder=WorkspaceUi.recordedSettingsBuilder(this);
  Context theme=builder.getContext();
  LinearLayout form=new LinearLayout(theme);
  form.setOrientation(LinearLayout.VERTICAL);
  form.setPadding(WorkspaceUi.dp(this,16),WorkspaceUi.dp(this,8),WorkspaceUi.dp(this,16),0);
  form.addView(canvasGridSection(theme,"Уровень плотности"));
  android.widget.RadioGroup density=new android.widget.RadioGroup(theme);
  String[] titles={"Низкий","Средний","Высокий"};
  String[] ids={"canvas_grid_low","canvas_grid_medium","canvas_grid_high"};
  int selected=Math.max(0,Math.min(2,prefs.getInt("grid_density",1)));
  for(int index=0;index<titles.length;index++){
   android.widget.RadioButton button=new android.widget.RadioButton(theme);
   button.setMinHeight(WorkspaceUi.dp(this,36));
   button.setId(canvasViewId(ids[index]));
   button.setText(titles[index]);
   density.addView(button);
   button.setChecked(index==selected);
  }
  density.setOnCheckedChangeListener((group,checkedId)->{
   for(int index=0;index<ids.length;index++){
    if(checkedId==canvasViewId(ids[index])){
     prefs.edit().putInt("grid_density",index).apply();
     if(map!=null)applyGridAppearance();
     return;
    }
   }
  });
  form.addView(density);
  form.addView(canvasGridSection(theme,GRID_STEP_LABEL));
  Spinner step=gridStepChoice(form,prefs);
  step.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
   @Override public void onNothingSelected(AdapterView<?> parent){}
   @Override public void onItemSelected(AdapterView<?> parent,View view,int position,long id){
    int metres=GRID_STEPS[position];
    if(metres==prefs.getInt(GRID_STEP_KEY,0))return;
    prefs.edit().putInt(GRID_STEP_KEY,metres).apply();
    if(map!=null)applyGridAppearance();
   }
  });
  form.addView(canvasGridSection(theme,"Опции"));
  CheckBox labels=new CheckBox(theme);
  labels.setMinHeight(WorkspaceUi.dp(this,36));
  labels.setId(canvasViewId("canvas_grid_labels"));
  labels.setText("Отобразить надписи на вспомогательных линиях");
  labels.setChecked(prefs.getBoolean("grid_minor_labels",true));
  labels.setOnCheckedChangeListener((button,enabled)->{
   prefs.edit().putBoolean("grid_minor_labels",enabled).apply();
   if(map!=null)applyGridAppearance();
  });
  form.addView(labels);
  ScrollView viewport=new ScrollView(theme);
  viewport.addView(form);
  return WorkspaceUi.recordedSettingsDialog(this,builder.setTitle("Вид координатных сеток")
    .setView(viewport).setPositiveButton("OK",null));
 }
 private TextView canvasGridSection(Context theme,String title){
  TextView section=new TextView(theme);
  section.setText(title);
  section.setTextSize(12);
  section.setTextColor(MultiCam.SUB);
  section.setPadding(0,WorkspaceUi.dp(this,6),0,0);
  return section;
 }
 private AlertDialog gridAppearanceDialog(){
  SharedPreferences prefs=getPreferences(0);
  LinearLayout form=coordinateForm();
  form.addView(coordinateCaption("Плотность линий"));
  Spinner density=gridChoice(form,"Плотность линий",new String[]{"Редкая","Обычная","Плотная"},prefs.getInt("grid_density",1));
  form.addView(coordinateCaption(GRID_STEP_LABEL));
  Spinner step=gridStepChoice(form,prefs);
  form.addView(coordinateCaption("Стиль линий"));
  Spinner pattern=gridChoice(form,"Стиль линий",new String[]{"По типу сетки","Сплошные","Штриховые"},prefs.getInt("grid_pattern",0));
  CheckBox labels=new CheckBox(this);
  labels.setText("Отобразить надписи на вспомогательных линиях");
  labels.setChecked(prefs.getBoolean("grid_minor_labels",true));
  form.addView(labels);
  density.setId(canvasViewId("canvas_grid_density"));
  pattern.setId(canvasViewId("canvas_grid_pattern"));
  labels.setId(canvasViewId("canvas_grid_labels"));
  ScrollView viewport=new ScrollView(this);
  viewport.addView(form);
  return new AlertDialog.Builder(this).setTitle("Вид координатных сеток")
   .setView(viewport).setPositiveButton("Сохранить",(dialog,which)->{
     prefs.edit().putInt("grid_density",density.getSelectedItemPosition())
       .putInt(GRID_STEP_KEY,GRID_STEPS[step.getSelectedItemPosition()])
       .putInt("grid_pattern",pattern.getSelectedItemPosition())
       .putBoolean("grid_minor_labels",labels.isChecked()).apply();
     if(map!=null)applyGridAppearance();
   }).setNegativeButton("Отмена",null).create();
 }
 private Spinner gridChoice(LinearLayout form,String label,String[] choices,int selected) {
  Spinner spinner=new Spinner(this);
  spinner.setContentDescription(label);
  ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);
  adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
  spinner.setAdapter(adapter);
  spinner.setSelection(Math.max(0,Math.min(choices.length-1,selected)));
  form.addView(spinner);
  return spinner;
 }

 private void displayUnits() {
  LinearLayout form=coordinateForm();
  form.addView(coordinateCaption("Формат расстояния"));
  Spinner distances=gridChoice(form,"Формат расстояния",DisplayUnits.DISTANCE,DisplayUnits.distanceMode(this));
  form.addView(coordinateCaption("Азимут"));
  Spinner bearings=gridChoice(form,"Азимут",DisplayUnits.BEARING,DisplayUnits.bearingMode(this));
  form.addView(coordinateCaption("Формат площади"));
  Spinner areas=gridChoice(form,"Формат площади",DisplayUnits.AREA,DisplayUnits.areaMode(this));
  form.addView(coordinateCaption("Уклон"));
  Spinner slopes=gridChoice(form,"Уклон",DisplayUnits.SLOPE,DisplayUnits.slopeMode(this));
  form.addView(coordinateCaption("Направление на север"));
  Spinner north=gridChoice(form,"Направление на север",NorthReference.NAMES,DisplayUnits.northMode(this));
  ScrollView scroll=new ScrollView(this);
  scroll.addView(form);
  WorkspaceUi.showDialog(this,new AlertDialog.Builder(this).setTitle("Единицы измерения")
    .setView(scroll).setPositiveButton("Сохранить",(dialog,which)->{
     DisplayUnits.prefs(this).edit().putInt("distance",distances.getSelectedItemPosition())
       .putInt("bearing",bearings.getSelectedItemPosition()).putInt("area",areas.getSelectedItemPosition())
       .putInt("slope",slopes.getSelectedItemPosition()).putInt("north",north.getSelectedItemPosition()).apply();
     refreshCoordinates();
     map.invalidate();
     refreshCompassPanel();
    }).setNegativeButton("Отмена",null));
 }
 private void tileDetail(){WorkspaceUi.showDialog(this,tileDetailDialog());}
 private int displayResolutionMode(){
  SharedPreferences prefs=getPreferences(0);
  int fallback=MapDisplayResolution.defaultMode(getResources().getDisplayMetrics().density);
  int mode=prefs.getInt("map_render_mode",fallback);
  return mode>=0&&mode<=8?mode:fallback;
 }
 private void applyDisplayResolution(){
  SharedPreferences prefs=getPreferences(0);
  if(!prefs.contains("map_render_mode")&&prefs.contains("map_tile_detail"))
   map.setTileDetail(prefs.getInt("map_tile_detail",0));
  else map.setDisplayResolution(displayResolutionMode());
 }
 private AlertDialog tileDetailDialog(){
  float density=getResources().getDisplayMetrics().density;
  int[] modes=MapDisplayResolution.availableModes(density);
  CharSequence[] choices=new CharSequence[modes.length];
  boolean legacy=getPreferences(0).contains("map_tile_detail")&&!getPreferences(0).contains("map_render_mode");
  int selected=-1;
  for(int index=0;index<modes.length;index++){
   int mode=modes[index];
   choices[index]=android.text.Html.fromHtml(MapDisplayResolution.title(density,mode)
       +" <small>("+MapDisplayResolution.description(density,mode)+")</small>");
   if(!legacy&&mode==displayResolutionMode())selected=index;
  }
  return WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
   .setTitle("Уровень детализации")
   .setSingleChoiceItems(choices,selected,(dialog,index)->{
     setDisplayResolutionMode(modes[index]);
     dialog.dismiss();
   }).setNegativeButton("Отмена",null));
 }
 private void setDisplayResolutionMode(int mode){
  getPreferences(0).edit().putInt("map_render_mode",mode).apply();
  if(map!=null){
   map.setDisplayResolution(mode);
   double[] view=map.viewport();
   center(MapMath.lat(view[1]),MapMath.lon(view[0]),view[2]);
  }
 }
 private void changeTileDetail(int detail){
  int[] modes=MapDisplayResolution.availableModes(getResources().getDisplayMetrics().density);
  int mode=displayResolutionMode()-Integer.signum(detail);
  setDisplayResolutionMode(Math.max(modes[modes.length-1],Math.min(modes[0],mode)));
 }

 @Override public boolean dispatchKeyEvent(KeyEvent event){
  int key=event.getKeyCode();
  if((key==KeyEvent.KEYCODE_VOLUME_UP||key==KeyEvent.KEYCODE_VOLUME_DOWN)
      &&map!=null&&!busy&&!mapInputLocked&&!canvasPreferencesOpen()&&getPreferences(0).getBoolean("zoom_volume",true)){
   if(event.getAction()==KeyEvent.ACTION_DOWN)map.step(key==KeyEvent.KEYCODE_VOLUME_UP?1:-1);
   return true;
  }
  return super.dispatchKeyEvent(event);
 }

 private static final float[] MARKER_SIZES={.8f,1f,1.25f,1.5f};
 private static final int[] MARKER_COLORS={KmlComponentStyle.DEFAULT_COLOR,0xff7edbff,0xffffb438,0xffff7180,0xffb4e88b};

 private void mapAppearance(){WorkspaceUi.showDialog(this,mapAppearanceDialog(true));}
 private AlertDialog mapAppearanceDialog(boolean markerControls){
  SharedPreferences prefs=getPreferences(0);
  LinearLayout form=coordinateForm();
  form.addView(coordinateCaption("Размер статус-панелей"));
  Spinner size=gridChoice(form,"Размер статус-панелей",new String[]{"Обычный","Средний","Крупный"},prefs.getInt("map_panel_size",0));
  form.addView(coordinateCaption("Цвет фона"));
  Spinner color=gridChoice(form,"Цвет фона",new String[]{"Синий","Светлый","Тёмный"},prefs.getInt("map_panel_color",0));
  size.setId(canvasViewId("canvas_panel_size"));
  color.setId(canvasViewId("canvas_panel_color"));
  LinearLayout markerForm=coordinateForm();
  if(markerControls)form.addView(markerForm);
  CheckBox borders=new CheckBox(this),shadows=new CheckBox(this);
  borders.setText("Контуры меток");borders.setChecked(prefs.getBoolean("map_marker_borders",true));markerForm.addView(borders);
  shadows.setText("Тени от меток");shadows.setChecked(prefs.getBoolean("map_marker_shadows",true));markerForm.addView(shadows);
  markerForm.addView(coordinateCaption("Размер меток"));
  Spinner markers=gridChoice(markerForm,"Размер меток",new String[]{"Мелкий","Обычный","Средний","Крупный"},
      prefs.getInt("map_marker_size",1));
  markerForm.addView(coordinateCaption("Цвет меток"));
  Spinner markerColor=gridChoice(markerForm,"Цвет меток",new String[]{"По умолчанию","Голубой","Янтарный","Коралловый","Салатовый"},
      prefs.getInt("map_marker_color",0));
  ScrollView scroll=new ScrollView(this);scroll.addView(form);
  return new AlertDialog.Builder(this).setTitle("Стиль статус-панелей")
   .setView(scroll).setPositiveButton("Сохранить",(dialog,which)->{
    SharedPreferences.Editor edit=prefs.edit().remove(CanvasPanelStyle.SIZE_MODE).remove(CanvasPanelStyle.BACKGROUND_ARGB).putInt("map_panel_size",size.getSelectedItemPosition()).putInt("map_panel_color",color.getSelectedItemPosition());
    if(markerControls)edit.putInt("map_marker_size",markers.getSelectedItemPosition()).putInt("map_marker_color",markerColor.getSelectedItemPosition())
       .putBoolean("map_marker_borders",borders.isChecked()).putBoolean("map_marker_shadows",shadows.isChecked());
    edit.apply();
    if(map!=null)applyMapAppearance();
   }).setNegativeButton("Отмена",null).create();
 }
 private android.graphics.drawable.Drawable statusBackground(int theme){
  if(theme==0)return WorkspaceUi.panel(this);
  return WorkspaceUi.panel(this,theme==1?0xf2eaf5ff:0xf2151b22,theme==1?0xff5b86a7:0xff708497,6);
 }
 int panelDefaultBackground(){return CanvasPanelStyle.DEFAULT_BACKGROUND;}
 int panelBackgroundColor(){
  SharedPreferences prefs=getPreferences(0);
  int theme=prefs.getInt("map_panel_color",0);
  int legacy=theme==1?0xf2eaf5ff:theme==2?0xf2151b22:WorkspaceUi.PANEL;
  return CanvasPanelStyle.backgroundColor(prefs,legacy);
 }
 private android.graphics.drawable.Drawable panelBackground(){
  SharedPreferences prefs=getPreferences(0);
  if(!prefs.contains(CanvasPanelStyle.BACKGROUND_ARGB)&&!prefs.contains("map_panel_color"))
   return MapHud.panel(this);
  if(prefs.contains(CanvasPanelStyle.BACKGROUND_ARGB))
   return new android.graphics.drawable.ColorDrawable(panelBackgroundColor());
  return statusBackground(prefs.getInt("map_panel_color",0));
 }
 void mapPanelStyleChanged(){if(map!=null)applyMapAppearance();}
 private boolean stockReadout;
 private void applyMapAppearance(){
  SharedPreferences prefs=getPreferences(0);
  int size=CanvasPanelStyle.textSize(prefs);
  int background=panelBackgroundColor();
  int ink=(android.graphics.Color.red(background)*299+android.graphics.Color.green(background)*587
      +android.graphics.Color.blue(background)*114)<128000?MapHud.INK:0xff172014;
  for(TextView view:new TextView[]{coordinates,targetStatus,tileCoverage,scaleValue}){
   boolean stock=!prefs.contains(CanvasPanelStyle.BACKGROUND_ARGB)&&!prefs.contains("map_panel_color");
   if(view==coordinates&&stockReadout!=stock){
    stockReadout=stock;
    String value=view.getText().toString();
    view.setText(stock?MultiCam.readout(value):value);
   }
   view.setBackground(stock&&view==coordinates?MultiCam.pattern(this,55,11):panelBackground());
   view.setTextColor(ink);
   view.setTextSize(size);
  }
  mapScale.setAppearance(size-1,ink,panelBackground());
  compassPanel.setBackground(panelBackground());
  compassArrow.setTextColor(ink);
  compassCourse.setTextColor(ink);
  compassCourse.setTextSize(size+1);
  int markerSize=Math.max(0,Math.min(MARKER_SIZES.length-1,prefs.getInt("map_marker_size",1)));
  int markerColor=Math.max(0,Math.min(MARKER_COLORS.length-1,prefs.getInt("map_marker_color",0)));
  map.setMarkerDefaults(MARKER_SIZES[markerSize],MARKER_COLORS[markerColor]);
  map.setMarkerAppearance(prefs.getBoolean("map_marker_borders",true),prefs.getBoolean("map_marker_shadows",true));
 }
 private static boolean screenOption(SharedPreferences preferences, int index) {
  return preferences.getBoolean(MAP_SCREEN_KEYS[index], index == 0 || index == 1);
 }
 static final String[][] MAP_SCREEN_LABELS={
    {"Скрыть строку состояния",
     "Для временного выхода из полноэкранного режима карты и отображения строки состояния коснитесь кнопки главного меню."},
    {"Режим погружения",
     "Скрыть кнопки панели навигации устройства при отображении карты в полноэкранном режиме."},
    {"Экран всегда включён",
     "Никогда не отключать экран в режиме просмотра карты."},
    {"Подтверждать выход",
     "Запросить разрешение на выход."},
    {"На заблокированном экране",
     "Для доступа к приложению разблокировка экрана не требуется."}
  };
 boolean screenOption(int index){return screenOption(getPreferences(0),index);}
 void setScreenOption(int index,boolean enabled){
  getPreferences(0).edit().putBoolean(MAP_SCREEN_KEYS[index],enabled).apply();
 }
 private void screenOptions(){
  LinearLayout list=new LinearLayout(this);
  list.setOrientation(LinearLayout.VERTICAL);
  int horizontal=WorkspaceUi.dp(this,18),vertical=WorkspaceUi.dp(this,7);
  for(int index=0;index<MAP_SCREEN_LABELS.length;index++){
   String title=MAP_SCREEN_LABELS[index][0],summary=MAP_SCREEN_LABELS[index][1];
   android.text.SpannableString text=new android.text.SpannableString(title+"\n"+summary);
   int begin=title.length()+1;
   text.setSpan(new android.text.style.RelativeSizeSpan(.85f),begin,text.length(),0);
   text.setSpan(new android.text.style.ForegroundColorSpan(MultiCam.SUB),begin,text.length(),0);
   CheckBox control=new CheckBox(this);
   control.setText(text);
   control.setTextSize(16);
   control.setGravity(Gravity.CENTER_VERTICAL);
   control.setMinHeight(WorkspaceUi.dp(this,52));
   control.setPadding(horizontal,vertical,horizontal,vertical);
   control.setChecked(screenOption(index));
   int option=index;
   control.setOnCheckedChangeListener((row,enabled)->setScreenOption(option,enabled));
   list.addView(control,new LinearLayout.LayoutParams(-1,-2));
  }
  ScrollView scroll=new ScrollView(this);
  scroll.addView(list,new FrameLayout.LayoutParams(-1,-2));
  AlertDialog settings=new AlertDialog.Builder(this).setTitle("Экран карты").setView(scroll)
    .setPositiveButton("Закрыть",null).create();
  settings.setOnDismissListener(dialog->applyMapScreenOptions(false));
  WorkspaceUi.showDialog(this,settings);
 }

 private void applyMapScreenOptions(boolean mainMenuOpen) {
  SharedPreferences preferences = getPreferences(0);
  Window window = getWindow();
  boolean showLocked=screenOption(preferences, 4);
  if(showLocked)window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
  else window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
  int keepAwake = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
  if (screenOption(preferences, 2)) window.addFlags(keepAwake);
  else window.clearFlags(keepAwake);

  int mask = View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
  int flags = window.getDecorView().getSystemUiVisibility() & ~mask;
  if(canvasPreferencesOpen())mainMenuOpen=true;
  if(mapOnly&&!mainMenuOpen)flags|=View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
  else if (!mainMenuOpen && screenOption(preferences, 0)) {
   flags |= View.SYSTEM_UI_FLAG_FULLSCREEN;
   if (screenOption(preferences, 1))
    flags |= View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
  }
  window.getDecorView().setSystemUiVisibility(flags);
 }
 private void compositionFont(View view){WorkspaceUi.applyFont(this,view);}
 int canvasViewId(String name){return getResources().getIdentifier(name,"id",getPackageName());}
 private boolean canvasPreferencesOpen(){
  return getFragmentManager().findFragmentByTag(CanvasPreferences.TAG)!=null;
 }
 private void openCanvasPreferences(){openCanvasPreferences(false);}
 private void openCanvasPreferences(boolean overview){
  if(!canLeave()||canvasPreferencesOpen())return;
  getFragmentManager().beginTransaction()
    .add(android.R.id.content,CanvasPreferences.create(overview),CanvasPreferences.TAG)
    .addToBackStack(CanvasPreferences.TAG).commit();
 }
 void refreshSettingsUnits(){
  if(map==null)return;
  map.setGridFormats(CoordinateSettings.primary(this),CoordinateSettings.secondary(this));
  refreshCoordinates();
  map.invalidate();
  refreshCompassPanel();
 }
 void setCanvasPreferencesVisible(boolean visible){
  if(root!=null)root.setVisibility(visible?View.INVISIBLE:View.VISIBLE);
  applyMapScreenOptions(visible);
 }
 void applyCanvasGesture(String key,boolean enabled){
  getPreferences(0).edit().putBoolean(key,enabled).apply();
  if(map==null)return;
  switch(key){
   case "zoom_pinch":applyZoomGestureSettings();break;
   case "rotate_map_touch":map.setManualRotation(enabled);break;
   case "map_pitch":map.setPitchEnabled(enabled);break;
   default:throw new IllegalArgumentException(key);
  }
 }
 AlertDialog canvasEditor(String key){
  switch(key){
   case "Canvas_Render3":return tileDetailDialog();
   case "Map_Box_TxtSize":return mapAppearanceDialog(false);
   case "Canvas_Grds":return canvasGridDialog();
   case "Canvas_Hud":return displayDialog();
   case "Canvas_LPAction":return longPressOptionsDialog();
   case "Zoom_Ctrl_Type":return canvasZoomDialog();
   default:throw new IllegalArgumentException(key);
  }
 }
 private void mapsMenu(){
  if(popup!=null)popup.dismiss();
  SharedPreferences prefs=getPreferences(0);
  boolean cacheOnly=!OnlineMapSettings.network(this);
  ArrayList<WorkspaceUi.Item> rows=new ArrayList<>();
  rows.add(WorkspaceUi.Item.withIcon("Доступные карты","maps",this::openMapCatalog));
  rows.add(WorkspaceUi.Item.withIcon(MapLayersPanel.TITLE,"layers",this::showMapLayersPanel));
  rows.add(WorkspaceUi.Item.withIcon("Сохранить участок карты","maps",this::saveMapArea));
  rows.add(WorkspaceUi.Item.heading("Избранные карты и наборы карт","bookmark",()->openMapLayers(true)));
  try{
   if(MapCompositionSettings.loadPresets(this,projectId).presets.entries.isEmpty())
    rows.add(WorkspaceUi.Item.note("Избранные карты и наборы карт не созданы"));
  }catch(IOException ignored){
   // The existing favorites screen handles a failed load when the user opens it.
  }
  Collections.addAll(rows,WorkspaceUi.Item.options(),
    WorkspaceUi.Item.heading("Опции",null,null),
    item("Настройки",this::openCanvasPreferences),
    WorkspaceUi.Item.toggle("Использовать только сохранённый кэш карты",cacheOnly,()->setCacheOnly(!cacheOnly)),
    item("Подложка",this::chooseMap),
    WorkspaceUi.Item.toggle("Индикаторы загрузки карты",prefs.getBoolean("tile_indicators",false),this::toggleTileIndicators),
    item("Кеш / онлайн",this::onlineSettings),
    item("Экспорт кеша MBTiles",()->{if(canLeave()){refreshMapOnResume=true;startActivity(new Intent(this,CacheExportActivity.class).putExtra("project",projectId));}}),
    item("Показать область DEM",this::showDemCoverage),
    WorkspaceUi.Item.heading("Информеры",null,null),
    WorkspaceUi.Item.inlineToggle("Масштаб карты",scaleValue.getVisibility()==View.VISIBLE,
      ()->showScaleValue(scaleValue.getVisibility()!=View.VISIBLE)),
    WorkspaceUi.Item.inlineToggle("Масштабная линейка",mapScale.getVisibility()==View.VISIBLE,
      ()->setScaleBarVisible(mapScale.getVisibility()!=View.VISIBLE)));
  popup=WorkspaceUi.recordedDockMenu(this,(View)mapDock.getParent(),mapDock,"Карты",
    rows.toArray(new WorkspaceUi.Item[0]));
 }

 private void toggleTileIndicators(){
  SharedPreferences prefs=getPreferences(0);
  prefs.edit().putBoolean("tile_indicators",!prefs.getBoolean("tile_indicators",false)).apply();
  applyTileIndicators();
 }

 private void applyTileIndicators(){
  boolean enabled=getPreferences(0).getBoolean("tile_indicators",false);
  map.setTileIndicators(enabled);
  tileCoverage.setVisibility(enabled?View.VISIBLE:View.GONE);
 }

 @Override public void tileCoverage(int ready,int stored,int loading,int missing){
  TextView panel=tileCoverage;
  if(panel==null||panel.getVisibility()!=View.VISIBLE)return;
  String next="Тайлы: на диске "+stored+" из "+ready+" готовых\nЗагрузка "+loading+" · нет "+missing;
  if(next.contentEquals(panel.getText()))return;
  panel.post(()->{
   if(panel==tileCoverage&&panel.getVisibility()==View.VISIBLE&&!next.contentEquals(panel.getText()))
    panel.setText(next);
  });
 }

 private void openMapCatalog(){
  openMapCatalog(null,null);
 }
 private void openMapCatalog(Uri file,String name){
  if(!canLeave())return;
  refreshMapOnResume=true;
  startActivityForResult(new Intent(this,MapCatalogActivity.class).setData(file)
    .putExtra("project",projectId).putExtra(EXTERNAL_MAP_NAME,name)
    .putExtra(MapCatalogActivity.AVAILABLE_MAPS,true),CATALOG);
 }
 private void openExternalMap(){
  Intent incoming=getIntent();
  Uri uri=incoming.getData();
  String name=incoming.getStringExtra(EXTERNAL_MAP_NAME);
  if(uri==null||name==null)return;
  incoming.setData(null).removeExtra(EXTERNAL_MAP_NAME);
  if(name.toLowerCase(Locale.ROOT).endsWith(".hgt")){
   startActivityForResult(new Intent(this,DemActivity.class).setData(uri)
     .putExtra("project",projectId),DEM);
  }else openMapCatalog(uri,name);
 }
 private void showMapLayersPanel(){
  if(!canLeave()||mapScene==null)return;
  closeMapMarksPanel();
  closeMapLayersPanel();
  final MapCompositionSettings.Snapshot snapshot;
  final MapComposition displayed;
  try{
   snapshot=MapCompositionSettings.load(this,projectId);
   displayed=MapCompositionSettings.displayed(this,snapshot);
  }catch(Exception failure){
   error("Состав карт не прочитан: "+failure.getMessage());
   return;
  }
  layersPanelOpen=true;
  MapLayersPanel panel=new MapLayersPanel(this,displayed,
    MapCompositionSettings.displayedStackEditable(snapshot),new MapLayersPanel.Actions(){
     public void close(){closeMapLayersPanel();}
     public void manage(String layerId){
      if(layerId==null)closeMapLayersPanel();
      openMapLayers(false,layerId);
     }
     public void favorites(){openMapLayers(true);}
     public void opacityPreview(String layerId,int value){map.previewOpacity(layerId,value);}
     public void opacityLayoutChanged(){layoutMapPanels();}
     public void save(MapComposition next){
      try{
       MapCompositionSettings.save(LocalMapActivity.this,projectId,snapshot,next,true);
      }catch(IOException failure){
       error(failure.getMessage());
       showMapLayersPanel();
       return;
      }
      show(true);
     }
    });
  layersPanel=panel;
  root.addView(panel,new LinearLayout.LayoutParams(-1,-2));
  layoutMapPanels();
  panel.setVisibility(mapOnly?View.GONE:View.VISIBLE);
 }

 private void closeMapLayersPanel(){
  layersPanelOpen=false;
  if(layersPanel==null)return;
  if(layersPanel.editingOpacity()&&map!=null)map.previewOpacity(null,100);
  root.removeView(layersPanel);
  layersPanel=null;
  layoutMapPanels();
 }

 private void layoutMapPanels(){
  if(mapScene==null)return;
  View panel=layersPanel==null?marksPanel:layersPanel;
  boolean side=panel!=null&&(layersPanel==null||!layersPanel.editingOpacity())&&root.getWidth()>root.getHeight();
  int orientation=side?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL;
  if(root.getOrientation()==orientation)return;
  root.setOrientation(orientation);
  mapScene.setLayoutParams(side?new LinearLayout.LayoutParams(0,-1,1):
    new LinearLayout.LayoutParams(-1,0,1));
  if(panel==null)return;
  panel.setLayoutParams(side?new LinearLayout.LayoutParams(0,-1,1):
    new LinearLayout.LayoutParams(-1,-2));
  if(layersPanel!=null)layersPanel.setOnSide(side);
  else marksPanel.setOnSide(side);
 }

 private void openMapLayers(boolean favorites){openMapLayers(favorites,null);}
 private void openMapLayers(boolean favorites,String layerId){
  if(!canLeave())return;
  refreshMapOnResume=true;
  Intent intent=new Intent(this,MapLayersActivity.class).putExtra("project",projectId);
  if(favorites)intent.putExtra(MapLayersActivity.OPEN_PRESETS,true);
  if(layerId!=null)intent.putExtra(MapLayersActivity.FOCUS_LAYER,layerId);
  startActivityForResult(intent,LAYERS);
 }
 private void setCacheOnly(boolean cacheOnly){
  if(!canLeave())return;
  OnlineMapSettings.setNetwork(this,!cacheOnly);
  show(true);
 }
 private void setScaleBarVisible(boolean visible){
  getPreferences(0).edit().putBoolean("show_scale_bar",visible).apply();
  mapScale.setVisibility(visible?View.VISIBLE:View.GONE);
 }
 private void showScaleValue(boolean visible){
  getPreferences(0).edit().putBoolean("show_scale_value",visible).apply();
  scaleValue.setVisibility(visible?View.VISIBLE:View.GONE);
  if(visible)refreshCoordinates();
 }
 private void marksMenu(){
  if(popup!=null)popup.dismiss();
  SharedPreferences prefs=getPreferences(0);
  List<WorkspaceUi.Item> rows=new ArrayList<>();
  rows.add(WorkspaceUi.Item.withIcon("Все метки","mark_set",this::openLocalMarks));
  if(localTarget!=null||hasMarksOnScreen())
   rows.add(WorkspaceUi.Item.withIcon(MapMarksPanel.TITLE,"marks_list",this::showMapMarksPanel));
  Collections.addAll(rows,WorkspaceUi.Item.withIcon("Новая метка","center_new_mark",()->{
     if(!canLeave())return;
     double[] viewport=map.viewport();
     centerMarks(MapMath.lat(viewport[1]),MapMath.lon(viewport[0]));
    }),WorkspaceUi.Item.withIcon("Поиск на карте","center_search",this::search),WorkspaceUi.Item.options(),
    WorkspaceUi.Item.heading("Опции",null,null),
    WorkspaceUi.Item.inlineToggle("Названия меток",prefs.getBoolean("show_labels",true),
      ()->setMarkLabelsVisible(!prefs.getBoolean("show_labels",true))),
    WorkspaceUi.Item.inlineToggle("Линия до цели",prefs.getBoolean("show_target_line",true),
      localTarget==null?null:()->toggleTargetOption("show_target_line",true)),
    WorkspaceUi.Item.heading("Информеры",null,null),
    WorkspaceUi.Item.inlineToggle("Статус цели",prefs.getBoolean("show_target_status",true),
      localTarget==null?null:()->toggleTargetOption("show_target_status",true)),
    item("Создать",this::newObject),
    item("Время движения по треку",this::trackMovementTime),
    item("Стиль треков",this::trackStyle),item("Все объекты",()->map.fit()));
  popup=WorkspaceUi.recordedDockMenu(this,(View)mapDock.getParent(),mapDock,"Метки",rows.toArray(new WorkspaceUi.Item[0]));
 }

 private boolean hasMarksOnScreen(){
  for(KmlProject.Feature feature:features)if(!marksPresentation.removed.contains(markId(feature)))return true;
  return false;
 }

 private void setMarkLabelsVisible(boolean visible){
  getPreferences(0).edit().putBoolean("show_labels",visible).apply();
  map.setLabelsVisible(visible);
 }

 private String markId(KmlProject.Feature feature){return feature.element.getAttribute("id");}

 private List<KmlProject.Feature> visibleMapFeatures(){
  if(marksPresentation.hidden.isEmpty()&&marksPresentation.removed.isEmpty())return features;
  List<KmlProject.Feature> visible=new ArrayList<>();
  for(KmlProject.Feature feature:features){
   String id=markId(feature);
   if(!marksPresentation.hidden.contains(id)&&!marksPresentation.removed.contains(id))visible.add(feature);
  }
  return visible;
 }

 private void showMapMarksPanel(){
  if(!canLeave()||map==null)return;
  closeMapLayersPanel();
  closeMapMarksPanel();
  List<KmlProject.Feature> rows=new ArrayList<>();
  for(KmlProject.Feature feature:features)if(!marksPresentation.removed.contains(markId(feature)))rows.add(feature);
  marksPanel=new MapMarksPanel(this,rows,new MapMarksPanel.Actions(){
   public void close(){closeMapMarksPanel();}
   public void localMarks(){openLocalMarks();}
   public boolean hidden(KmlProject.Feature feature){return marksPresentation.hidden.contains(markId(feature));}
   public void toggle(KmlProject.Feature feature){
    String id=markId(feature);
    if(!marksPresentation.hidden.remove(id))marksPresentation.hidden.add(id);
    map.showFeatures(visibleMapFeatures());
   }
   public void setHidden(List<KmlProject.Feature> group,boolean hidden){
    for(KmlProject.Feature feature:group){
     if(hidden)marksPresentation.hidden.add(markId(feature));
     else marksPresentation.hidden.remove(markId(feature));
    }
    map.showFeatures(visibleMapFeatures());
   }
   public void hideAll(){setHidden(rows,true);}
   public void showAll(){setHidden(rows,false);}
   public void center(KmlProject.Feature feature){if(canMoveMap())map.focus(feature);}
   public WorkspaceUi.Item target(KmlProject.Feature feature){
    double[] point=singleMarkPoint(feature);
    if(point==null)return null;
    if(localTarget!=null&&point[0]==localTarget[0]&&point[1]==localTarget[1])return item("Убрать цель",LocalMapActivity.this::clearTarget);
    return item("Задать цель",()->setTarget(point[1],point[0]));
   }
   public void details(KmlProject.Feature feature){picked(feature);}
   public void properties(KmlProject.Feature feature){editObject(feature,null);}
   public void color(KmlProject.Feature feature){changeMarkColor(feature);}
   public void points(KmlProject.Feature feature){editMarkPoints(feature);}
   public void share(KmlProject.Feature feature){shareMark(feature);}
   public WorkspaceUi.Item openWith(KmlProject.Feature feature){
    double[] point=singleMarkPoint(feature);
    if(point==null)return null;
    return item("Открыть с помощью…",()->new CenterLocationActions(LocalMapActivity.this,
      point[1],point[0],map.viewport()[2]).openWith());
   }
   public void export(KmlProject.Feature feature){exportMark(feature);}
   public void moveToFolder(KmlProject.Feature feature){moveMarkToFolder(feature);}
   public void removeFromMap(KmlProject.Feature feature){
    marksPresentation.removed.add(markId(feature));
    marksPresentation.hidden.remove(markId(feature));
    map.showFeatures(visibleMapFeatures());
    showMapMarksPanel();
   }
   public void delete(KmlProject.Feature feature){confirmMarkDeletion(feature);}
   public void exportSet(Element folder){exportLocalSet(folder);}
   public void saveAll(List<KmlProject.Feature> selected){saveLocalLdk(selected);}
   public double sortDistance(KmlProject.Feature feature){
    return map.distanceFromCenter(feature);
   }
   public String distance(KmlProject.Feature feature){
    double[] point=singleMarkPoint(feature);
    if(point==null)return "";
    double[] center=map.viewport();
    return DisplayUnits.marksDistance(DemProfile.metres(MapMath.lon(center[0]),MapMath.lat(center[1]),point[0],point[1]),
      DisplayUnits.distanceMode(LocalMapActivity.this));
   }
   public void clear(){
    for(KmlProject.Feature feature:rows)marksPresentation.removed.add(markId(feature));
    marksPresentation.hidden.clear();
    map.showFeatures(visibleMapFeatures());
    closeMapMarksPanel();
   }
  });
  marksPanelOpen=true;
  root.addView(marksPanel,new LinearLayout.LayoutParams(-1,-2));
  layoutMapPanels();
  marksPanel.setVisibility(mapOnly?View.GONE:View.VISIBLE);
 }

 private static double[] singleMarkPoint(KmlProject.Feature feature){
  if(feature.shapes.size()!=1)return null;
  KmlProject.Geometry shape=feature.shapes.get(0);
  return "Point".equals(shape.type)&&!shape.rings.isEmpty()&&!shape.rings.get(0).isEmpty()?shape.rings.get(0).get(0):null;
 }

 private void closeMapMarksPanel(){
  marksPanelOpen=false;
  if(marksPanel==null)return;
  root.removeView(marksPanel);
  marksPanel=null;
  layoutMapPanels();
 }
 private void trackMovementTime(){
  if(!canLeave())return;
  List<KmlProject.Feature> tracks=new ArrayList<>();
  for(KmlProject.Feature feature:visibleMapFeatures()){
   if(feature.element==null)continue;
   boolean temporal="trk".equals(ObjectExchange.data(feature.element).get(ObjectExchange.KIND));
   for(KmlProject.Geometry shape:feature.shapes)temporal|=shape.temporalTrack;
   if(temporal)tracks.add(feature);
  }
  if(tracks.isEmpty()){
   WorkspaceUi.showDialog(this,new AlertDialog.Builder(this).setTitle("Время движения по треку")
       .setMessage("На карте нет видимых сохранённых треков")
       .setPositiveButton("Закрыть",null));
   return;
  }
  featureList("Время движения по треку",tracks);
 }

 private void trackStyle(){
  SharedPreferences prefs=getPreferences(0);
  menu("Стиль треков",WorkspaceUi.Item.toggle("Границы времени записи трека",
    prefs.getBoolean("track_time_bounds",false),()->toggleTrackAnnotation("track_time_bounds")),
    WorkspaceUi.Item.toggle("Показать события",
    prefs.getBoolean("track_events",false),()->toggleTrackAnnotation("track_events")));
 }

 private void toggleTrackAnnotation(String key){
  SharedPreferences prefs=getPreferences(0);
  prefs.edit().putBoolean(key,!prefs.getBoolean(key,false)).apply();
  applyTrackAnnotations();
 }

 private void applyTrackAnnotations(){
  SharedPreferences prefs=getPreferences(0);
  map.setTrackAnnotations(prefs.getBoolean("track_time_bounds",false),prefs.getBoolean("track_events",false));
 }

 private void createCompassPanel(FrameLayout scene,int edge) {
  compassPanel=new LinearLayout(this);
  compassPanel.setOrientation(LinearLayout.VERTICAL);
  compassPanel.setGravity(Gravity.CENTER);
  compassPanel.setBackground(MapHud.panel(this));
  compassPanel.setOnClickListener(v->openCompass());
  compassArrow=label("↑",20);
  compassCourse=label("—",12);
  for(TextView readout:new TextView[]{compassArrow,compassCourse}){
   readout.setPadding(edge,0,edge,0);
   readout.setTextColor(MapHud.INK);
   compassPanel.addView(readout);
  }
  FrameLayout.LayoutParams position=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT);
  position.setMargins(0,edge,edge,0);
  scene.addView(compassPanel,position);
  refreshCompassPanel();
  syncCompass();
 }
 private void toggleMapCompass(){
  SharedPreferences prefs=getPreferences(0);
  prefs.edit().putBoolean("show_map_compass",!prefs.getBoolean("show_map_compass",false)).apply();
  syncCompass();
 }
 private void syncCompass(){
  boolean show=getPreferences(0).getBoolean("show_map_compass",false);
  if(compassPanel!=null)compassPanel.setVisibility(show?View.VISIBLE:View.GONE);
  boolean rotate=getPreferences(0).getBoolean("rotate_map_compass",false);
  if(map!=null)map.setCompassRotation(rotate,compassHeading);
  if(mapForeground&&(show||rotate))mapCompass.start();
  else{
   mapCompass.stop();
   displayCompassReading(Double.NaN,0,"компас на карте выключен");
  }
 }
 private void displayCompassReading(double heading,int accuracy,String reason){
  compassHeading=heading;
  if(map!=null&&getPreferences(0).getBoolean("rotate_map_compass",false)&&!Double.isNaN(heading))
   map.setBearing(heading);
  compassReason=reason;
  headingAccuracy=accuracy;
  refreshCompassPanel();
 }
 private NorthReference.Reading selectedHeading(){
  double[] viewport=map==null?null:map.viewport();
  return northReference.at(compassHeading,DisplayUnits.northMode(this),
    viewport==null?Double.NaN:MapMath.lat(viewport[1]),viewport==null?Double.NaN:MapMath.lon(viewport[0]));
 }
 private String compassStatus(){
  if(Double.isNaN(compassHeading))return compassReason;
  NorthReference.Reading reading=selectedHeading();
  return reading.label+": "+DisplayUnits.bearing(reading.degrees,DisplayUnits.bearingMode(this))
    +(headingAccuracy==android.hardware.SensorManager.SENSOR_STATUS_UNRELIABLE?" · нужна калибровка":"");
 }
 private void openCompass(){
  Intent intent=new Intent(this,CompassActivity.class);
  if(map!=null){
   double[] viewport=map.viewport();
   intent.putExtra("map_lat",MapMath.lat(viewport[1])).putExtra("map_lon",MapMath.lon(viewport[0]));
  }
  startActivity(intent);
 }
 private void refreshCompassPanel(){
  if(compassPanel==null)return;
  boolean available=!Double.isNaN(compassHeading);
  int format=getPreferences(0).getInt("map_compass_course",0);
  compassArrow.setVisibility(available&&format!=2?View.VISIBLE:View.GONE);
  double selected=available?selectedHeading().degrees:0;
  compassArrow.setRotation((float)-selected);
  compassCourse.setVisibility(!available||format!=1?View.VISIBLE:View.GONE);
  compassCourse.setText(available?DisplayUnits.bearing(selected,DisplayUnits.bearingMode(this)):"—");
  compassPanel.setContentDescription("Компас на карте · "+compassStatus());
 }
 private void toggleCompassRotation() {
  SharedPreferences prefs=getPreferences(0);
  prefs.edit().putBoolean("rotate_map_compass",!prefs.getBoolean("rotate_map_compass",false)).apply();
  syncCompass();
 }
 private void showBarometer(){
  barometer=new BarometerDialog(this);
  barometer.show();
 }
 private void compassTapped(){
  if(map==null)return;
  if(!map.isRotated()){orientationMenu();return;}
  if(!canMoveMap())return;
  map.restoreManualBearing(0);
  if(getPreferences(0).getBoolean("rotate_map_compass",false))toggleCompassRotation();
  saveView();
 }
 private void orientationMenu(){
  if(busy)return;
  menu("Ориентирование",
    WorkspaceUi.Item.toggle("Показывать компас",getPreferences(0).getBoolean("show_map_compass",false),this::toggleMapCompass),
    WorkspaceUi.Item.toggle("Вращать карту по компасу",getPreferences(0).getBoolean("rotate_map_compass",false),this::toggleCompassRotation));
 }
 private void showDemCoverage(){if(!canLeave()||map==null||!canMoveMap())return;try{double[] view;synchronized(LocalRasterStore.class){ProjectStore store=new ProjectStore(this);try{if(!store.exists(projectId))throw new IOException("Проект удалён");}finally{store.close();}try(HgtRaster owned=HgtRaster.owned(DemActivity.file(this,projectId),projectId)){view=owned.mapViewport(map.getWidth(),map.getHeight());}}map.restore(view[0],view[1],view[2]);saveView();}catch(IOException e){error("Область DEM недоступна: "+e.getMessage());}}
 private void filesMenu(){
  menu("Файловый менеджер",
   WorkspaceUi.Item.withIcon("Локальные метки","marks_list",this::openLocalMarks),
   item("Барометр",this::showBarometer),
   WorkspaceUi.Item.withIcon("Объекты проекта","project",()->{
    if(canLeave()){refreshOnResume=true;ObjectManagerActivity.openFileManager(this,projectId);}
   }),
   WorkspaceUi.Item.withIcon("Работа в формате файлового менеджера","files",()->{
   if(canLeave()){
    refreshOnResume=true;
    startActivity(new Intent(this,KmlExplorerActivity.class));
   }
  }));
 }
 private void openLocalMarks(){
  if(!canLeave())return;
  startActivityForResult(LocalMarksActivity.library(this,projectId),LOCAL_MARKS);
 }

 private void saveLocalLdk(List<KmlProject.Feature> selected){
  if(busy||!canLeave()||selected.isEmpty())return;
  Element first=selected.get(0).element;
  Element document=first.getOwnerDocument().getDocumentElement();
  Element root=KmlProject.child(document,"Document");
  if(root==null)root=document;
  Set<Element> included=Collections.newSetFromMap(new IdentityHashMap<>());
  for(KmlProject.Feature feature:selected)included.add(feature.element);
  List<String> keys=new ArrayList<>();
  for(ObjectTree.Row row:ObjectTree.rows(root))if(included.contains(row.element))keys.add(row.key);
  if(keys.size()!=included.size()){error("Список меток изменился");return;}
  String version=ObjectTree.token(root);
  EditText label=new EditText(this);
  label.setSingleLine(true);
  label.setHint("Необязательно");
  AlertDialog save=WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
    .setTitle("Сохранить все").setMessage("Имя").setView(label)
    .setNegativeButton("Отмена",null).setPositiveButton("OK",null));
  WorkspaceUi.showDialog(this,save);
  save.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   if(busy)return;
   String entered=label.getText().toString().trim();
   String name=entered.isEmpty()?"Метки "+new java.text.SimpleDateFormat("yyyy-MM-dd HHmmss",Locale.ROOT)
     .format(new Date()):entered;
   busy=true;
   save.setCancelable(false);
   save.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
   save.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
   worker.execute(()->{
    ProjectStore store=new ProjectStore(this);
    try{
     KmlProject selectedProject=ObjectProjectTransfer.extractMarks(store.load(projectId),keys,version);
     byte[] archive=LdkWriter.write(selectedProject);
     LocalMarksStorage.Entry file=new LocalMarksStorage(this).exportedLdk(name,archive);
     runOnUiThread(()->{
      if(disposed)return;
      busy=false;
      save.dismiss();
      ldkSaved(file.name);
     });
    }catch(IOException|RuntimeException failure){
     runOnUiThread(()->{
      if(disposed)return;
      busy=false;
      save.setCancelable(true);
      save.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
      save.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
      label.setError(failure.getMessage());
     });
    }finally{store.close();}
   });
  });
 }

 private void ldkSaved(String name){
  WorkspaceUi.showDialog(this,WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
   .setTitle("Данные успешно сохранены.").setMessage(name)
   .setNegativeButton("Поделиться",(dialog,which)->shareSavedMarks(name))
   .setNeutralButton("Открыть",(dialog,which)->startActivityForResult(LocalMarksActivity.library(this,projectId)
     .putExtra("exports",true).putExtra("open_export",name),LOCAL_MARKS))
   .setPositiveButton("OK",null)));
 }

 private void exportLocalSet(Element folder){
  if(busy||!canLeave())return;
  Element root=KmlProject.child(folder.getOwnerDocument().getDocumentElement(),"Document");
  if(root==null)root=folder.getOwnerDocument().getDocumentElement();
  String key=null;
  for(ObjectTree.Row row:ObjectTree.rows(root))if(row.element==folder){key=row.key;break;}
  if(key==null){error("Выбранный набор больше не доступен");return;}
  String selectedKey=key,version=ObjectTree.token(root);
  EditText label=new EditText(this);
  label.setSingleLine(true);
  label.setHint("Имя");
  String name=ObjectTree.displayName(folder).replace('/','_').replace('\\','_');
  if("1".equals(FeatureEdits.property(folder,ObjectProjectTransfer.MAP_ARCHIVE))&&LocalMarksStorage.supported(name))
   name=name.substring(0,name.lastIndexOf('.'));
  label.setText(name);
  AlertDialog save=WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
    .setTitle("Экспортировать как…").setMessage("KMZ · "+LocalMarksStorage.EXPORTED).setView(label)
    .setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null));
  WorkspaceUi.showDialog(this,save);
  save.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   String fileName=label.getText().toString().trim();
   if(fileName.isEmpty()){label.setError("Введите имя файла");return;}
   if(busy)return;
   busy=true;
   save.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
   save.setCancelable(false);
   save.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
   worker.execute(()->{
    ProjectStore store=new ProjectStore(this);
    try{
     KmlProject copy=ObjectProjectTransfer.extract(store.load(projectId),selectedKey,version);
     LocalMarksStorage.Entry file=new LocalMarksStorage(this).exportedKmz(fileName,copy);
     runOnUiThread(()->{
      if(disposed)return;
      busy=false;
      save.dismiss();
      WorkspaceUi.showDialog(this,WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
       .setTitle("Данные успешно сохранены.").setMessage(file.name)
       .setNeutralButton("Открыть",(d,w)->startActivityForResult(LocalMarksActivity.library(this,projectId)
          .putExtra("exports",true),LOCAL_MARKS)).setPositiveButton("OK",null)));
     });
    }catch(IOException|RuntimeException failure){
     runOnUiThread(()->{
      if(disposed)return;
      busy=false;
      save.setCancelable(true);
      save.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
      save.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
      label.setError(failure.getMessage());
     });
    }finally{store.close();}
   });
  });
 }
 private void manager(boolean all){if(!canLeave())return;refreshOnResume=true;if(!all){ObjectManagerActivity.open(this,projectId);return;}getSharedPreferences("org.rabochaya.projects.ProjectsActivity",0).edit().putLong("project",all?-1:projectId).putString("folder","").commit();startActivity(new Intent().setClassName(this,"org.rabochaya.projects.ProjectsActivity"));}
 private void setupMapNotes(TileSource source,MapComposition composition,String compositionError){
  LinkedHashSet<String> credits=new LinkedHashSet<>();
  if(composition!=null){
   for(MapComposition.Layer layer:composition.layers){
    if(!layer.visible||layer.opacity<=0)continue;
    TileSource raster=layer.source();
    if(raster!=null&&!raster.attribution.isEmpty())credits.add(raster.attribution);
   }
  }else if(source!=null&&!source.attribution.isEmpty())credits.add(source.attribution);
  mapNotes=new LinearLayout(this);
  mapNotes.setOrientation(LinearLayout.VERTICAL);
  status=mapNote("",11);
  mapNotes.addView(status,new LinearLayout.LayoutParams(-2,-2));
  setMapFeedback(compositionError);
  TextView attribution=mapNote(android.text.TextUtils.join("\n",credits),8);
  attribution.setTextColor(0xa6ffffff);
  attribution.setShadowLayer(1,0,1,0x99000000);
  attribution.setVisibility(credits.isEmpty()?View.GONE:View.VISIBLE);
  mapNotes.addView(attribution,new LinearLayout.LayoutParams(-2,-2));
 }
 private TextView mapNote(String text,int size){
  TextView note=label(text,size);
  note.setPadding(0,0,0,0);
  note.setIncludeFontPadding(false);
  note.setTextColor(0xe6ffffff);
  note.setShadowLayer(WorkspaceUi.dp(this,2),0,1,0xe6000000);
  return note;
 }
 private void setMapFeedback(String text){
  if(status==null)return;
  status.setText(text);
  status.setVisibility(!mapOnly&&!text.isEmpty()?View.VISIBLE:View.GONE);
 }
 private static final int[] TARGET_COLORS={0xffffb438,0xff7edbff,0xffff7180,0xffb4e88b};

 private String targetKey(){return "target_"+projectId;}

 private void setTarget(double lat,double lon){
  getPreferences(0).edit().putLong(targetKey()+"_lat",Double.doubleToLongBits(lat))
      .putLong(targetKey()+"_lon",Double.doubleToLongBits(lon)).apply();
  applyTarget();
 }

 private void clearTarget(){
  getPreferences(0).edit().remove(targetKey()+"_lat").remove(targetKey()+"_lon").apply();
  applyTarget();
 }

 private void targetMenu(){
  SharedPreferences prefs=getPreferences(0);
  List<WorkspaceUi.Item> options=new ArrayList<>();
  options.add(WorkspaceUi.Item.toggle("Статус цели",prefs.getBoolean("show_target_status",true),
      ()->toggleTargetOption("show_target_status",true)));
  options.add(WorkspaceUi.Item.toggle("Линия до цели",prefs.getBoolean("show_target_line",true),
      ()->toggleTargetOption("show_target_line",true)));
  options.add(item("Цвет цели",this::targetColor));
  if(localTarget!=null)options.add(item("Убрать цель",this::clearTarget));
  menu("Цель на карте",options.toArray(new WorkspaceUi.Item[0]));
 }

 private void toggleTargetOption(String key,boolean defaultValue){
  SharedPreferences prefs=getPreferences(0);
  prefs.edit().putBoolean(key,!prefs.getBoolean(key,defaultValue)).apply();
  applyTarget();
 }

 private void targetColor(){
  SharedPreferences prefs=getPreferences(0);
  WorkspaceUi.showDialog(this,new AlertDialog.Builder(this).setTitle("Цвет цели")
      .setSingleChoiceItems(new String[]{"Янтарный","Голубой","Коралловый","Салатовый"},
          targetColorIndex(prefs),(dialog,index)->{
           prefs.edit().putInt("target_color",index).apply();
           dialog.dismiss();
           applyTarget();
          }).setNegativeButton("Отмена",null));
 }

 private int targetColorIndex(SharedPreferences prefs){
  return Math.max(0,Math.min(TARGET_COLORS.length-1,prefs.getInt("target_color",0)));
 }

 private void applyTarget(){
  SharedPreferences prefs=getPreferences(0);
  String key=targetKey();
  localTarget=null;
  if(prefs.contains(key+"_lat")&&prefs.contains(key+"_lon")){
   double lat=Double.longBitsToDouble(prefs.getLong(key+"_lat",0));
   double lon=Double.longBitsToDouble(prefs.getLong(key+"_lon",0));
   if(Math.abs(lat)<=90&&Math.abs(lon)<=180)localTarget=new double[]{lon,lat};
  }
  map.setLocalTarget(localTarget,prefs.getBoolean("show_target_line",true),TARGET_COLORS[targetColorIndex(prefs)]);
  targetStatus.setVisibility(localTarget!=null&&prefs.getBoolean("show_target_status",true)?View.VISIBLE:View.GONE);
  double[] viewport=map.viewport();
  updateElevationSource(MapMath.lat(viewport[1]),MapMath.lon(viewport[0]));
  refreshTargetDistance(MapMath.lat(viewport[1]),MapMath.lon(viewport[0]));
 }

 private void refreshTargetDistance(double lat,double lon){
  if(localTarget==null||targetStatus==null||targetStatus.getVisibility()!=View.VISIBLE)return;
  int mode=DisplayUnits.distanceMode(this);
  double local=centerElevation(localTarget[0],localTarget[1]);
  double height=Double.isNaN(local)?onlineElevation(localTarget[1],localTarget[0]):local;
  double distance=DemProfile.metres(lon,lat,localTarget[0],localTarget[1]);
  String azimuth=distance<.01?"—":CenterMark.bearing(new double[]{lon,lat},localTarget[0],localTarget[1],
    DisplayUnits.bearingMode(this));
  String text="До цели от центра: "+DisplayUnits.distance(distance,mode)
    +"\nАзимут до цели: "+azimuth
    +"\nВысота цели: "+(Double.isNaN(height)?"—":DisplayUnits.elevation(height,mode));
  if(!text.contentEquals(targetStatus.getText()))targetStatus.setText(text);
 }

 private AlertDialog displayDialog(){
  SharedPreferences preferences = getPreferences(0);
  String[] options = {"Координаты центра", "Кнопки масштаба", "Масштабная линейка", "Названия меток", "Координатная сетка", "Доп. координатная сетка", "Круговая масштабная линейка"};
  String[] keys = {"show_coordinates", "show_zoom", "show_scale_bar", "show_labels", "show_geographic_grid", "show_secondary_grid", "show_radius_ruler"};
  boolean[] checked = new boolean[options.length];
  for (int i = 0; i < keys.length; i++) checked[i] = preferences.getBoolean(keys[i], i < 4);
  AlertDialog.Builder displayDialog=new AlertDialog.Builder(this).setTitle("Информеры")
    .setMultiChoiceItems(options, checked, (dialog, item, visible) -> {
     int visibility = visible ? View.VISIBLE : View.GONE;
     if(item==2){setScaleBarVisible(visible);return;}
     switch (item) {
      case 0:
       setCenterReadoutVisible(visible);
       break;
      case 1:
       preferences.edit().putBoolean(keys[item],visible).apply();
       zoomButtons.setVisibility(visibility);
       mapDock.layoutControls();
       break;
      case 3:
       setMarkLabelsVisible(visible);
       break;
      case 4:
       setPrimaryGridVisible(visible);
       break;
      case 5:
       setSecondaryGridVisible(visible);
       break;
      case 6:
       setRadiusRulerVisible(visible);
       break;
      default:
       throw new IllegalArgumentException("Unknown map display option " + item);
     }
    })
    .setNeutralButton("Координаты",(dialog, item)->coordinateOptions())
    .setPositiveButton("Закрыть",null);
  return displayDialog.create();
 }
 private void newProject(){if(!canLeave())return;final EditText name=new EditText(this);name.setTextColor(MultiCam.INK);name.setBackgroundColor(MultiCam.TILE);final AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Новый проект").setView(name).setPositiveButton("Создать",null).setNegativeButton("Отмена",null).create();dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{String title=name.getText().toString().trim();if(title.isEmpty()||title.length()>1000){name.setError("Название: от 1 до 1000 символов");return;}busy=true;dialog.dismiss();worker.execute(()->{try{final long id=ProjectSession.create(this,title);runOnUiThread(()->{if(!disposed){LocalMapActivity.open(this,id);finish();}});}catch(final Exception e){runOnUiThread(()->{if(!disposed){busy=false;error("Не удалось создать проект: "+e.getMessage());}});}});}));dialog.show();}
 private TextView coordinateCaption(String text){TextView label=new TextView(this);label.setText(text);label.setTextColor(MultiCam.INK);label.setTypeface(WorkspaceUi.font(this));return label;}
 private CoordinatePicker coordinateSpinner(LinearLayout form,int selected,String description,String[] names){
  CoordinatePicker picker=new CoordinatePicker(this,selected,description,names,false,true);
  form.addView(picker,new LinearLayout.LayoutParams(-1,-2));
  return picker;
 }
 private LinearLayout coordinateForm(){LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);int pad=WorkspaceUi.dp(this,16);form.setPadding(pad,pad,pad,pad);form.setBackgroundColor(MultiCam.TILE);return form;}
 private void refreshCoordinates(){if(map!=null){double[] v=map.viewport();center(MapMath.lat(v[1]),MapMath.lon(v[0]),v[2]);}}
 private void coordinateOptions(){
  LinearLayout form=coordinateForm();
  String[] names=CoordinateSettings.locationFormatNames();
  form.addView(coordinateCaption("Формат местоположения"));final CoordinatePicker primary=coordinateSpinner(form,CoordinateSettings.primary(this),"Основной формат координат",names);form.addView(coordinateCaption("Доп. формат местоположения"));final CoordinatePicker secondary=coordinateSpinner(form,CoordinateSettings.secondary(this),"Дополнительный формат координат",names);final CheckBox enabled=new CheckBox(this);enabled.setText("Показывать дополнительные координаты");enabled.setTextColor(MultiCam.INK);enabled.setTypeface(WorkspaceUi.font(this));enabled.setChecked(CoordinateSettings.prefs(this).getBoolean("show_secondary",true));form.addView(enabled);
  ScrollView scroll=new ScrollView(this);scroll.addView(form);new AlertDialog.Builder(this).setTitle("Координаты центра карты").setView(scroll).setPositiveButton("Сохранить",(d,w)->{CoordinateSettings.prefs(this).edit().putInt("primary",primary.choice()).putInt("secondary",secondary.choice()).putBoolean("show_secondary",enabled.isChecked()).commit();map.setGridFormats(CoordinateSettings.primary(this),CoordinateSettings.secondary(this));refreshCoordinates();}).setNegativeButton("Отмена",null).setNeutralButton("Копировать",(d,w)->{if(map!=null){double[] v=map.viewport();android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(clipboard!=null){int selected=primary.choice();double lat=MapMath.lat(v[1]),lon=MapMath.lon(v[0]);String text=CoordinateSettings.name(this,selected)+": "+CoordinateSettings.display(this,lat,lon,selected);if(enabled.isChecked()){int second=secondary.choice();text+="\n"+CoordinateSettings.name(this,second)+": "+CoordinateSettings.display(this,lat,lon,second);}clipboard.setPrimaryClip(ClipData.newPlainText("Координаты центра карты",text));Toast.makeText(this,"Координаты скопированы",Toast.LENGTH_SHORT).show();}}}).show();
 }
 private void search(){
  if(!canLeave()||!canMoveMap())return;
  AlertDialog.Builder builder=WorkspaceUi.recordedSettingsBuilder(this);
  Context theme=builder.getContext();
  LinearLayout form=new LinearLayout(theme);
  form.setOrientation(LinearLayout.VERTICAL);
  int pad=WorkspaceUi.dp(this,16);
  form.setPadding(pad,0,pad,0);
  TextView criterion=new TextView(theme);
  criterion.setText("Критерий поиска");
  criterion.setTextColor(MultiCam.INK);
  form.addView(criterion);
  int selected=getPreferences(0).getInt("map_search_format",-1);
  if(selected>Coordinates.MGRS&&CoordinateSettings.catalog(this).get(selected)==null
      &&CoordinateSettings.catalog(this).family(selected)==null)selected=-1;
  CoordinatePicker format=new CoordinatePicker(this,selected,"Критерий поиска",Coordinates.names(),true,true);
  form.addView(format,new LinearLayout.LayoutParams(-1,-2));
  EditText first=new EditText(theme),second=new EditText(theme);
  first.setSingleLine(true);second.setSingleLine(true);
  first.setTypeface(WorkspaceUi.font(this));second.setTypeface(WorkspaceUi.font(this));
  form.addView(first,new LinearLayout.LayoutParams(-1,-2));
  form.addView(second,new LinearLayout.LayoutParams(-1,-2));
  CheckBox single=new CheckBox(theme);
  single.setText("Единое поле (для копирования/вставки)");
  single.setChecked(getPreferences(0).getBoolean("map_search_single",true));
  form.addView(single);
  int distanceMode=DisplayUnits.distanceMode(this);
  Spinner distanceUnits=new Spinner(theme);
  ArrayAdapter<String> units=new ArrayAdapter<>(theme,android.R.layout.simple_spinner_item,
    DisplayUnits.distanceEntryUnits(distanceMode));
  units.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
  distanceUnits.setAdapter(units);
  distanceUnits.setContentDescription("Единица расстояния");
  form.addView(distanceUnits,new LinearLayout.LayoutParams(-1,-2));
  Runnable fields=()->{
   int choice=format.choice();
   boolean project=choice==CoordinatePicker.PROJECT;
   double[] center=map.viewport();
   CoordinateCatalog.Entry entry=choice<=Coordinates.MGRS?null:
     CoordinateSettings.catalog(this).resolve(choice,MapMath.lat(center[1]),MapMath.lon(center[0]));
   boolean pair=choice>=0&&choice!=Coordinates.UTM&&choice!=Coordinates.MGRS;
   boolean split=pair&&!single.isChecked();
   single.setVisibility(pair?View.VISIBLE:View.GONE);
   second.setVisibility(split||project?View.VISIBLE:View.GONE);
   distanceUnits.setVisibility(project?View.VISIBLE:View.GONE);
   String axis1=entry==null?"Широта":entry.first,axis2=entry==null?"Долгота":entry.second;
   second.setHint(project?"Расстояние":axis2);
   if(project)first.setHint("Азимут от истинного севера, °");
   else if(choice<0)first.setHint("Поиск по имени");
   else if(choice==Coordinates.UTM)first.setHint("Зона или UPS · N/S · E · N");
   else if(choice==Coordinates.MGRS)first.setHint("15S WC 80817 51205");
   else first.setHint(split?axis1:axis1+" "+axis2);
  };
  single.setOnCheckedChangeListener((button,checked)->fields.run());
  format.onChange(choice->{first.setError(null);second.setError(null);fields.run();});
  fields.run();
  ScrollView scroll=new ScrollView(theme);
  scroll.addView(form);
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(this,builder.setTitle("Поиск на карте").setView(scroll)
    .setPositiveButton("Найти",null).setNegativeButton("Отмена",null));
  WorkspaceUi.showDialog(this,dialog);
  WorkspaceUi.fitRecordedDialogOnWideMap(this,dialog);
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   int choice=format.choice();
   String input=first.getText().toString().trim();
   if(choice==-1){
    if(input.isEmpty()){first.setError("Введите название");return;}
    String query=input.toLowerCase(Locale.ROOT);
    ArrayList<KmlProject.Feature> found=new ArrayList<>();
    for(KmlProject.Feature feature:visibleMapFeatures())
     if(feature.name.toLowerCase(Locale.ROOT).contains(query))found.add(feature);
    if(found.isEmpty()){first.setError("Не найдено");return;}
    saveSearch(choice,single.isChecked());
    dialog.dismiss();
    featureList("Основные результаты",found);
   }else try{
    double[] center=map.viewport();
    double latitude=MapMath.lat(center[1]),longitude=MapMath.lon(center[0]);
    Coordinates.Position target;
    if(choice==CoordinatePicker.PROJECT){
     double azimuth=Coordinates.number(input);
     double distance=Coordinates.number(second.getText().toString().trim());
     double metres=DisplayUnits.distanceEntryMetres(distance,distanceMode,distanceUnits.getSelectedItemPosition()==1);
     if(!(azimuth>=0&&azimuth<=360))throw new IllegalArgumentException("Введите азимут от 0 до 360°");
     if(!(metres>0&&metres<=Math.PI*6378137))throw new IllegalArgumentException("Введите положительное расстояние до половины окружности Земли");
     double[] destination=CenterCircle.destination(longitude,latitude,metres,Math.toRadians(azimuth));
     target=new Coordinates.Position(destination[1],destination[0]);
    }else{
     if(second.getVisibility()==View.VISIBLE)input+=";"+second.getText().toString().trim();
     target=CoordinateSettings.parse(this,input,choice,latitude,longitude);
    }
    if(Math.abs(target.lat)>85.05112878)throw new IllegalArgumentException("Широта вне покрытия карты");
    map.restore(MapMath.x(target.lon),MapMath.y(target.lat),center[2]);
    saveSearch(choice,single.isChecked());
    dialog.dismiss();
   }catch(IllegalArgumentException invalid){
    first.setError("Неверный формат местоположения\n"+invalid.getMessage());
   }
  });
 }

 private void saveSearch(int format,boolean singleField){
  getPreferences(0).edit().putInt("map_search_format",format).putBoolean("map_search_single",singleField).apply();
 }
 private void featureList(String title,List<KmlProject.Feature> objects){
  AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(title).setNegativeButton("Закрыть",null);
  if(objects.isEmpty())dialog.setMessage("На карте нет видимых объектов");
  else {
   String[] names=new String[objects.size()];
   for(int index=0;index<names.length;index++)names[index]=objects.get(index).name;
   dialog.setItems(names,(window,index)->{
    KmlProject.Feature feature=objects.get(index);
    if(!mapInputLocked)map.focus(feature);
    picked(feature);
   });
  }
  WorkspaceUi.showDialog(this,dialog);
 }
 private void saveView(){if(map!=null){double[] v=map.viewport();settled(v[0],v[1],v[2]);}}
 public void settled(double x,double y,double zoom){String key="view_"+projectId+"_";getPreferences(0).edit().putString(key+"x",Double.toString(x)).putString(key+"y",Double.toString(y)).putFloat(key+"z",(float)zoom).putFloat(key+"bearing",map==null?0:map.manualBearing()).putFloat(key+"pitch",map==null?0:map.manualPitch()).commit();}
 protected void onResume(){super.onResume();mapForeground=true;syncCompass();if(refreshOnResume&&!busy){refreshOnResume=false;refreshMapOnResume=false;load();}else if(refreshMapOnResume&&!busy){refreshMapOnResume=false;show(true);}if(map!=null){map.suspend(false);refreshElevationReadout();}}
 protected void onPause(){if(barometer!=null){barometer.dismiss();barometer=null;}mapForeground=false;terrainHeights.pause();mapCompass.stop();if(popup!=null)popup.dismiss();saveView();if(map!=null)map.suspend(true);super.onPause();}
 protected void onDestroy(){disposed=true;terrainHeights.close();if(waypointCard!=null)waypointCard.dismiss();if(activeEdit!=null)activeEdit.dialog.dismiss();closeDem();if(map!=null)map.close();worker.shutdown();super.onDestroy();}
 private void chooseMap(){if(map!=null&&map.drawingType()!=null){error("Завершите или отмените рисунок");return;}AlertDialog chooser=new AlertDialog.Builder(this).setTitle("Подложка карты").setItems(new String[]{"Онлайн-карта и кеш","Открыть MBTiles","Показать сохранённый MBTiles","Убрать MBTiles","Импорт GeoTIFF","Импорт Ozi (.map + изображение)","Создать рельеф из DEM"},(d,w)->{if(w==0)onlineSettings();else if(w==1)pick();else if(w==2){OnlineMapSettings.use(this,projectId,false);show(true);}else if(w==3)removeMap();else if(w==4)pickTiff();else if(w==5)pickOzi();else confirmHillshade();}).setNegativeButton("Отмена",null).create();chooser.setOnShowListener(dlg->compositionFont(chooser.getWindow().getDecorView()));chooser.show();}
 private void saveMapArea(){
  if(!canLeave())return;
  if(MapCompositionSettings.active(this,projectId)){
   refreshMapOnResume=true;
   Intent intent=new Intent(this,CompositionDownloadActivity.class).putExtra("project",projectId);
   if(map!=null)intent.putExtra("bounds",map.bounds()).putExtra("zoom",map.viewport()[2]);
   startActivity(intent);
  }else if(OnlineMapSettings.active(this,projectId))openOnlineSettings(true);
  else error("Для сохранения участка выберите онлайн-карту или включите состав карт");
 }
 private void onlineSettings(){openOnlineSettings(false);}
 private void openOnlineSettings(boolean area){
  if(!canLeave())return;
  refreshMapOnResume=true;
  Intent intent=new Intent(this,OnlineMapActivity.class).putExtra("project",projectId);
  if(area)intent.putExtra(OnlineMapActivity.OPEN_AREA,true);
  if(map!=null)intent.putExtra("bounds",map.bounds()).putExtra("zoom",map.viewport()[2]);
  startActivity(intent);
 }
 private void pick(){if(map!=null&&map.drawingType()!=null){error("Завершите или отмените рисунок");return;}Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("*/*");intent.addCategory(Intent.CATEGORY_OPENABLE);intent.putExtra(Intent.EXTRA_LOCAL_ONLY,true);startActivityForResult(intent,IMPORT_MAP);}
 private void pickTiff(){if(!canLeave())return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true);startActivityForResult(i,IMPORT_TIFF);}
 private void pickOzi(){if(!canLeave())return;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);startActivityForResult(i,IMPORT_OZI);}
 private String selectedName(Uri uri)throws IOException{if(!"content".equals(uri.getScheme())&&!"file".equals(uri.getScheme()))throw new IOException("Выберите локальные файлы");String name=null;if("content".equals(uri.getScheme()))try(android.database.Cursor cursor=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(cursor!=null&&cursor.moveToFirst())name=cursor.getString(0);}if(name==null&&"file".equals(uri.getScheme()))name=new File(uri.getPath()).getName();if(name==null||name.isEmpty()||name.length()>255||name.indexOf('/')>=0||name.indexOf('\\')>=0)throw new IOException("Не удалось определить имя выбранного файла");return name;}
 private void selectedOzi(Intent intent){if(!canLeave())return;try{ClipData clip=intent.getClipData();if(clip==null||clip.getItemCount()!=2)throw new IOException("Выберите одновременно два файла: .map и его PNG/JPEG/BMP/GIF/OZF2");Uri first=clip.getItemAt(0).getUri(),second=clip.getItemAt(1).getUri();if(first==null||second==null||first.equals(second))throw new IOException("Нужны два разных локальных файла");String firstName=selectedName(first),secondName=selectedName(second);boolean firstMap=firstName.toLowerCase(Locale.ROOT).endsWith(".map"),secondMap=secondName.toLowerCase(Locale.ROOT).endsWith(".map");if(firstMap==secondMap)throw new IOException("Нужны один .map и одно изображение");final Uri calibration=firstMap?first:second,image=firstMap?second:first;final String imageName=firstMap?secondName:firstName;final CheckBox legacy=new CheckBox(this);legacy.setText("Кодировка .map: Windows-1251 (явно)");legacy.setTextColor(MultiCam.INK);legacy.setMinHeight((int)(48*getResources().getDisplayMetrics().density));legacy.setChecked(false);AlertDialog confirm=new AlertDialog.Builder(this).setTitle("Импорт Ozi").setView(legacy).setMessage("Явно выбраны .map и "+imageName+". По умолчанию UTF-8/ASCII; Windows-1251 только по явному выбору ниже. WGS 84 / Latitude–Longitude, affine по минимум 3 точкам, MSF=1, полный PNG/JPEG, raw BMP24/32 (INFO40, без alpha), один полный статический GIF или незашифрованный OZF2. .map до 128 КиБ; GIF до 16 МиБ / 4 млн пикселей, декодирование до 15 секунд, остальные изображения до 512 МиБ. Результат до 512 МиБ / 20 000 тайлов. Только после успешной проверки будет заменён приватный MBTiles этого проекта. Исходные файлы и объекты сохранятся.").setPositiveButton("Импортировать",(d,w)->importOzi(calibration,image,imageName,legacy.isChecked()?OziCalibration.Encoding.WINDOWS1251:OziCalibration.Encoding.UTF8)).setNegativeButton("Отмена",null).create();confirm.setOnShowListener(d->compositionFont(confirm.getWindow().getDecorView()));confirm.show();}catch(Exception e){error(e.getMessage());}}
 private void copyRasterInput(Uri uri,File destination,long limit)throws IOException{try(InputStream in=getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(destination)){if(in==null)throw new IOException("Не удалось открыть выбранный файл");byte[] buffer=new byte[65536];long count=0;int n;while((n=in.read(buffer))!=-1){if(disposed)throw new IOException("Импорт отменён");if(n>limit-count)throw new IOException("Выбранный файл превышает предел импорта");count+=n;out.write(buffer,0,n);}out.getFD().sync();}}
 private void importOzi(final Uri calibration,final Uri image,final String imageName,final OziCalibration.Encoding encoding){final String expected;try{expected=LocalRasterStore.stamp(mapFile());}catch(IOException e){error(e.getMessage());return;}busy=true;setMapFeedback("Проверка и преобразование Ozi…");worker.execute(()->{File mapSource=null,imageSource=null,prepared=null;String failure=null;double[] bounds=null;try{mapSource=File.createTempFile("ozi-calibration-",".map",getFilesDir());imageSource=File.createTempFile("ozi-image-",".tmp",getFilesDir());copyRasterInput(calibration,mapSource,OziCalibration.MAX_BYTES);copyRasterInput(image,imageSource,Long.MAX_VALUE);try(OziRaster raster=new OziRaster(mapSource,imageSource,imageName,encoding)){GeoRasterTransform t=raster.transform();bounds=new double[]{t.west,t.south,t.east,t.north};}prepared=File.createTempFile("ozi-map-",".mbtiles",getFilesDir());OziImport.write(mapSource,imageSource,imageName,prepared,(done,total)->{if(disposed)throw new IOException("Импорт отменён");},encoding);try(OfflineTiles checked=new OfflineTiles(prepared)){}synchronized(LocalRasterStore.class){if(disposed)throw new IOException("Импорт отменён");ProjectStore store=new ProjectStore(this);try{store.load(projectId);}finally{store.close();}LocalRasterStore.replace(prepared,mapFile(),expected);prepared=null;}}catch(Exception e){failure=e.getMessage();}finally{if(mapSource!=null)mapSource.delete();if(imageSource!=null)imageSource.delete();if(prepared!=null)prepared.delete();}importFinished(failure,bounds);});}
 private void confirmHillshade(){if(!canLeave())return;final long owner=projectId;try{final String sourceStamp,targetStamp;synchronized(LocalRasterStore.class){if(!DemActivity.file(this,owner).isFile())throw new IOException("Сначала установите DEM этого проекта");try(HgtRaster source=HgtRaster.owned(DemActivity.file(this,owner),owner)){}sourceStamp=LocalRasterStore.stamp(DemActivity.file(this,owner));targetStamp=LocalRasterStore.stamp(mapFile());}AlertDialog confirm=new AlertDialog.Builder(this).setTitle("Создать рельеф DEM").setMessage("Из установленного HGT будет создана серая отмывка: свет с азимута 315°, высота света 45°, без увеличения высот. WGS84, метры SRTM; прозрачные ячейки при NoData. \n\n«Создать» заменит сохранённую локальную карту этого проекта. Исходный DEM, объекты, вложения и кеш сохранятся. До 512 МиБ / 20 000 тайлов. В составе карт локальный слой добавляется явно.").setPositiveButton("Создать",(d,w)->buildHillshade(owner,sourceStamp,targetStamp)).setNegativeButton("Отмена",null).create();confirm.setOnShowListener(d->compositionFont(confirm.getWindow().getDecorView()));confirm.show();}catch(Exception e){error("Рельеф не создан: "+e.getMessage());}}
 private void buildHillshade(final long owner,final String sourceStamp,final String targetStamp){if(busy||disposed||projectId!=owner)return;busy=true;setMapFeedback("Построение рельефа HGT…");worker.execute(()->{File prepared=null;String failure=null;double[] bounds=null;File source=DemActivity.file(this,owner),target=new File(getFilesDir(),"local_basemap_"+owner+".mbtiles");try{synchronized(LocalRasterStore.class){if(disposed||projectId!=owner)throw new IOException("Построение отменено");if(!LocalRasterStore.stamp(source).equals(sourceStamp))throw new IOException("DEM изменён после подтверждения");if(!LocalRasterStore.stamp(target).equals(targetStamp))throw new IOException("Карта изменена после подтверждения");try(HgtRaster dem=HgtRaster.owned(source,owner)){bounds=new double[]{dem.west,dem.south,dem.west+1,dem.south+1};}}prepared=File.createTempFile("hgt-shade-",".mbtiles",getFilesDir());HgtHillshadeImport.write(source,owner,prepared,(done,total)->{if(disposed)throw new IOException("Построение отменено");});try(OfflineTiles checked=new OfflineTiles(prepared)){}synchronized(LocalRasterStore.class){if(disposed||projectId!=owner)throw new IOException("Построение отменено");if(!LocalRasterStore.stamp(source).equals(sourceStamp))throw new IOException("DEM изменён при построении");try(HgtRaster dem=HgtRaster.owned(source,owner)){}ProjectStore store=new ProjectStore(this);try{if(!store.exists(owner))throw new IOException("Проект удалён");}finally{store.close();}LocalRasterStore.replace(prepared,target,targetStamp);prepared=null;}}catch(Exception e){failure=e.getMessage();}finally{if(prepared!=null)prepared.delete();}importFinished(failure,bounds);});}
 private Runnable cancelSnapshotSelection;
 private boolean onlineTerrainVisible;

 private interface SnapshotPicked {void accept(double[] bounds,android.graphics.RectF fraction);}

 private void selectSnapshotArea(AlertDialog options,android.graphics.RectF previous,SnapshotPicked selected){
  if(map==null||mapScene==null||cancelSnapshotSelection!=null)return;
  LocalMapView source=map;
  FrameLayout scene=mapScene,layer=new FrameLayout(this);
  SnapshotSelection selection=new SnapshotSelection(this,previous);
  layer.addView(selection,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout commands=new LinearLayout(this);
  commands.setGravity(Gravity.RIGHT);
  Button cancel=new Button(this),confirm=new Button(this);
  cancel.setText("Отмена");
  confirm.setText("Выбрать участок");
  commands.addView(cancel);commands.addView(confirm);
  layer.addView(commands,new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.RIGHT));
  Runnable close=()->{
   cancelSnapshotSelection=null;
   scene.removeView(layer);
   source.snapshotSelection(false);
   if(!disposed&&!isFinishing()&&map==source)options.show();
   else options.dismiss();
  };
  cancelSnapshotSelection=close;
  cancel.setOnClickListener(v->close.run());
  confirm.setOnClickListener(v->{
   android.graphics.RectF fraction=selection.fraction();
   selected.accept(source.snapshotBounds(fraction),fraction);
   close.run();
  });
  options.hide();
  source.snapshotSelection(true);
  scene.addView(layer,new FrameLayout.LayoutParams(-1,-1));
  layer.bringToFront();
 }

 private void mapSnapshotOptions() {
  if(busy||map==null||pendingMapSnapshot!=null)return;
  AlertDialog.Builder builder=new AlertDialog.Builder(this);
  Context theme=builder.getContext();
  LinearLayout form=new LinearLayout(theme);
  form.setOrientation(LinearLayout.VERTICAL);
  int margin=WorkspaceUi.dp(this,20);
  form.setPadding(margin,0,margin,0);
  TextView nameLabel=new TextView(theme);
  nameLabel.setText("Имя");
  form.addView(nameLabel);
  EditText name=new EditText(theme);
  name.setSingleLine(true);
  name.setHint("Необязательно");
  name.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xffd1b53c));
  form.addView(name,new LinearLayout.LayoutParams(-1,-2));
  form.addView(snapshotCaption(theme,"Формат"));
  Spinner format=snapshotChoice(form,"Формат снимка",new String[]{"JPEG (.jpg)","PNG (.png)","CorelDRAW 18 (.cdr)"});
  form.addView(snapshotCaption(theme,"Область"));
  Spinner extent=snapshotChoice(form,"Область снимка",new String[]{"Текущий экран","Указать границы"});
  double[] visibleBounds=map.bounds();
  double[][] chosenBounds={null};
  android.graphics.RectF[] chosenFrame={null};
  Button boundary=new Button(theme);
  boundary.setText("Выбрать участок на карте");
  int boundaryPosition=form.getChildCount();
  extent.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
   public void onNothingSelected(AdapterView<?> parent){}
   public void onItemSelected(AdapterView<?> parent,View view,int position,long id){
    if(position==1&&boundary.getParent()==null)form.addView(boundary,boundaryPosition);
    else if(position==0)form.removeView(boundary);
   }
  });
  form.addView(snapshotCaption(theme,"Детализация"));
  String[] levels=new String[25];
  levels[0]="Как на экране";
  for(int z=0;z<=23;z++)levels[z+1]="Уровень "+z;
  Spinner depth=snapshotChoice(form,"Детализация",levels);
  CheckBox grid=snapshotOption(form,"Координатная сетка");
  grid.setChecked(map.hasCoordinateGrid());
  CheckBox codes=snapshotOption(form,"Подписи квадратов сетки");
  codes.setChecked(false);
  CheckBox marks=snapshotOption(form,"Метки на экране");
  Button more=new Button(theme);
  more.setText("Дополнительно");
  form.addView(more);
  LinearLayout extra=new LinearLayout(theme);
  extra.setOrientation(LinearLayout.VERTICAL);
  extra.setVisibility(View.GONE);
  form.addView(extra);
  CheckBox scale=snapshotOption(extra,"Масштаб карты");
  CheckBox ruler=snapshotOption(extra,"Масштабная линейка");
  CheckBox location=snapshotOption(extra,"Широта/Долгота (Град.)");
  more.setOnClickListener(v->{
   boolean expanded=extra.getVisibility()==View.VISIBLE;
   extra.setVisibility(expanded?View.GONE:View.VISIBLE);
   more.setText(expanded?"Дополнительно":"Скрыть дополнительные параметры");
  });
  TextView info=new TextView(theme);
  info.setText("300 dpi");
  info.setPadding(0,WorkspaceUi.dp(this,12),0,WorkspaceUi.dp(this,8));
  form.addView(info);
  form.setFocusableInTouchMode(true);
  form.requestFocus();
  ScrollView scroll=new ScrollView(theme);
  scroll.addView(form);
  Runnable[] confirmed={null};
  AlertDialog dialog=builder.setTitle("Снимок экрана")
    .setView(scroll).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",null).create();
  dialog.setOnDismissListener(closed->{
   if(confirmed[0]==null||disposed||isFinishing())return;
   snapshotAfterDialog=confirmed[0];
   captureSnapshotAfterDialog();
  });
  boundary.setOnClickListener(v->selectSnapshotArea(dialog,chosenFrame[0],(values,frame)->{
   chosenBounds[0]=values;
   chosenFrame[0]=frame;
   boundary.setText("Изменить участок на карте");
  }));
  dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
  WorkspaceUi.showDialog(this,dialog);
  android.graphics.drawable.GradientDrawable panel=new android.graphics.drawable.GradientDrawable(
    android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
    new int[]{MultiCam.PANEL,MultiCam.PAPER});
  panel.setCornerRadius(WorkspaceUi.dp(this,8));
  panel.setStroke(WorkspaceUi.dp(this,1),MultiCam.EDGE);
  dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(
    panel,WorkspaceUi.dp(this,16)));
  dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(0xffe4e8dd);
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xffe4e8dd);
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   SnapshotArea area=null;
   boolean cdr=format.getSelectedItemPosition()==2;
   boolean custom=extent.getSelectedItemPosition()==1;
   int zoom=depth.getSelectedItemPosition()-1;
   try{
    if(custom||zoom>=0||cdr||codes.isChecked()){
     if(custom&&chosenBounds[0]==null){
      info.setText("Выберите участок на карте");
      return;
     }
     double[] values=custom?chosenBounds[0]:visibleBounds;
     if(zoom<0)zoom=LocalMapView.requestedTileZoom(map.displayZoom(),0);
     area=new SnapshotArea(values[0],values[1],values[2],values[3],zoom);
    }
   }catch(IllegalArgumentException invalid){
    info.setText(invalid.getMessage());
    return;
   }
   SnapshotArea selected=area;
   String filename=name.getText().toString().trim();
   boolean jpeg=format.getSelectedItemPosition()==0,drawScale=scale.isChecked(),drawRuler=ruler.isChecked(),
     drawLocation=location.isChecked(),drawGrid=grid.isChecked(),drawMarks=marks.isChecked(),drawCodes=codes.isChecked();
   confirmed[0]=cdr?()->exportCdrSnapshot(filename,selected,drawScale,drawRuler,drawLocation,drawGrid,drawMarks,drawCodes):
       ()->exportMapSnapshot(filename,jpeg,selected,drawScale,drawRuler,drawLocation,drawGrid,drawMarks,drawCodes);
   dialog.dismiss();
  });
 }

 private TextView snapshotCaption(Context theme,String title){
  TextView label=new TextView(theme);
  label.setText(title);
  return label;
 }

 private Spinner snapshotChoice(LinearLayout form,String label,String[] values){
  Context theme=form.getContext();
  Spinner spinner=new Spinner(theme,Spinner.MODE_DROPDOWN);
  spinner.setContentDescription(label);
  spinner.setBackgroundTintList(android.content.res.ColorStateList.valueOf(MultiCam.SUB));
  android.graphics.drawable.GradientDrawable popup=new android.graphics.drawable.GradientDrawable();
  popup.setColor(0xff293322);
  popup.setCornerRadius(WorkspaceUi.dp(this,6));
  spinner.setPopupBackgroundDrawable(popup);
  ArrayAdapter<String> rows=new ArrayAdapter<String>(theme,android.R.layout.simple_spinner_item,values){
   @Override public View getView(int position,View convertView,ViewGroup parent){
    TextView row=(TextView)super.getView(position,convertView,parent);
    row.setTextColor(0xfff1f3eb);
    return row;
   }
   @Override public View getDropDownView(int position,View convertView,ViewGroup parent){
    TextView row=(TextView)super.getDropDownView(position,convertView,parent);
    row.setTextColor(0xfff1f3eb);
    return row;
   }
  };
  rows.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
  spinner.setAdapter(rows);
  form.addView(spinner,new LinearLayout.LayoutParams(-1,-2));
  return spinner;
 }

 @Override public void onWindowFocusChanged(boolean focused) {
  super.onWindowFocusChanged(focused);
  if(focused)captureSnapshotAfterDialog();
 }

 private void captureSnapshotAfterDialog(){
  View scene=mapScene;
  if(snapshotAfterDialog==null||scene==null||!scene.hasWindowFocus())return;
  Runnable capture=snapshotAfterDialog;
  snapshotAfterDialog=null;
  applyMapScreenOptions(false);
  int viewportWidth=snapshotViewportWidth,viewportHeight=snapshotViewportHeight;
  long layoutDeadline=SystemClock.uptimeMillis()+1000;
  ViewTreeObserver observer=scene.getViewTreeObserver();
  observer.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
   @Override public boolean onPreDraw(){
    boolean ready=!disposed&&!isFinishing()&&scene==mapScene;
    // On API 23 focus can return one layout before the temporary status bar disappears.
    if(ready&&scene.getWidth()==viewportWidth&&scene.getHeight()<viewportHeight
      &&SystemClock.uptimeMillis()<layoutDeadline){
     scene.postInvalidateOnAnimation();
     return true;
    }
    if(observer.isAlive())observer.removeOnPreDrawListener(this);
    if(ready)capture.run();
    return true;
   }
  });
  scene.invalidate();
 }

 private CheckBox snapshotOption(LinearLayout form,String label) {
  CheckBox option=new CheckBox(form.getContext());
  option.setButtonTintList(android.content.res.ColorStateList.valueOf(0xffd8e6cb));
  option.setText(label);
  option.setChecked(true);
  form.addView(option,new LinearLayout.LayoutParams(-1,-2));
  return option;
 }

 private void drawMapSnapshot(android.graphics.Canvas canvas,int width,
                              boolean scale,boolean ruler,boolean location,boolean grid,boolean marks) {
  // Render the export overlays with their own layout, independent of the live HUD preferences.
  View readout=(View)scaleValue.getParent();
  float alpha=readout.getAlpha();
  try {
   readout.setAlpha(0);
   map.snapshotScreen(canvas,mapScene,marks,grid);
  }finally{
   readout.setAlpha(alpha);
  }
  double[] viewport=map.viewport();
  drawSnapshotReadouts(canvas,width,readout.getLeft(),readout.getTop(),MapMath.lat(viewport[1]),
    MapMath.lon(viewport[0]),map.displayZoom(),scale,ruler,location);
 }

 private void drawSnapshotReadouts(android.graphics.Canvas canvas,int width,int left,int top,
                                    double lat,double lon,double zoom,boolean scale,boolean ruler,boolean location){
  LinearLayout overlays=snapshotReadouts(width-left,lat,lon,zoom,scale,ruler,location);
  canvas.save();
  canvas.translate(left,top);
  overlays.draw(canvas);
  canvas.restore();
 }

 private LinearLayout snapshotReadouts(int width,double lat,double lon,double zoom,
                                        boolean scale,boolean ruler,boolean location){
  LinearLayout overlays=new LinearLayout(this);
  overlays.setOrientation(LinearLayout.VERTICAL);
  if(location)overlays.addView(snapshotLabel(Coordinates.format(lat,lon,Coordinates.DD)),
    new LinearLayout.LayoutParams(-2,-2));
  if(scale)overlays.addView(snapshotLabel(scaleText(lat,zoom,SNAPSHOT_DPI)),
    new LinearLayout.LayoutParams(-2,-2));
  if(ruler){
   MapScaleView exportRuler=new MapScaleView(this);
   exportRuler.update(lat,zoom);
   overlays.addView(exportRuler,new LinearLayout.LayoutParams(-2,-2));
  }
  overlays.measure(View.MeasureSpec.makeMeasureSpec(Math.max(0,width),
    View.MeasureSpec.AT_MOST),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
  overlays.layout(0,0,overlays.getMeasuredWidth(),overlays.getMeasuredHeight());
  return overlays;
 }

 private TextView snapshotLabel(String text) {
  TextView label=label(text,11);
  label.setBackground(MapHud.panel(this));
  int edge=WorkspaceUi.dp(this,4),vertical=WorkspaceUi.dp(this,2);
  label.setPadding(edge,vertical,edge,vertical);
  label.setTextColor(MapHud.INK);
  return label;
 }

 private void exportCdrSnapshot(String name,SnapshotArea area,boolean scale,boolean ruler,
                                boolean location,boolean grid,boolean marks,boolean codes){
  if(busy||map==null||pendingMapSnapshot!=null)return;
  Runtime memory=Runtime.getRuntime();
  long available=memory.maxMemory()-memory.totalMemory()+memory.freeMemory();
  if(4L*area.width*area.height>available-20L*1024*1024){
   error("Для этой области и глубины недостаточно памяти. Уменьшите область или уровень детализации");
   return;
  }
  final MapComposition composition;
  final List<Cdr18Writer.Layer> layers;
  final android.graphics.Bitmap readouts;
  final boolean night=map.printNightRaster();
  try{
   composition=MapCompositionSettings.displayed(this,MapCompositionSettings.load(this,projectId));
   layers=map.printableLayers(area,grid,marks,codes);
   LinearLayout hud=snapshotReadouts(Math.max(0,area.width-12),MapMath.lat((area.top+area.bottom)/2),
       MapMath.lon((area.left+area.right)/2),area.zoom,scale,ruler,location);
   if(hud.getWidth()>0&&hud.getHeight()>0){
    readouts=android.graphics.Bitmap.createBitmap(hud.getWidth(),hud.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
    hud.draw(new android.graphics.Canvas(readouts));
   }else readouts=null;
  }catch(IOException|RuntimeException|OutOfMemoryError failure){
   error(failure.getMessage()==null?"Не удалось подготовить слои CDR":failure.getMessage());
   return;
  }
  busy=true;
  worker.execute(()->{
   File file=null;
   android.graphics.Bitmap raster=null;
   try{
    CompositionCacheExport.Snapshot snapshot=CompositionCacheExport.snapshot(this,composition,area,(done,total)->{
     if(disposed)throw new IOException("Создание снимка отменено");
    });
    raster=snapshot.bitmap;
    android.graphics.Canvas canvas=new android.graphics.Canvas(raster);
    if(night)canvas.drawColor(0x99091826);
    if(readouts!=null)canvas.drawBitmap(readouts,6,6,null);
    android.graphics.Bitmap background=raster;
    Cdr18Writer.Layer base=new Cdr18Writer.Layer("Карта");
    base.items.add(Cdr18Writer.image(0,0,area.width,area.height,false,(row,argb)->{
     if(disposed)throw new IOException("Создание снимка отменено");
     background.getPixels(argb,0,area.width,0,row,area.width,1);
    }));
    String source=composition.attributions();
    if(!source.isEmpty())base.items.add(Cdr18Writer.text(source,3,area.height-3,8,0xffeeeeee));
    layers.add(0,base);
    ByteArrayOutputStream styles=new ByteArrayOutputStream();
    try(InputStream asset=getAssets().open("cdr18/document.cdss")){
     byte[] buffer=new byte[4096];
     for(int count;(count=asset.read(buffer))!=-1;)styles.write(buffer,0,count);
    }
    file=File.createTempFile("map-snapshot-",".cdr",getCacheDir());
    try(OutputStream output=new BufferedOutputStream(new FileOutputStream(file))){
     Cdr18Writer.write(output,area.width,area.height,layers,styles.toByteArray());
    }
    final File ready=file;
    runOnUiThread(()->snapshotDestination(ready,name,".cdr","application/vnd.corel-draw",snapshot.coverageNotice()));
   }catch(IOException|RuntimeException|OutOfMemoryError failure){
    if(file!=null)file.delete();
    runOnUiThread(()->{
     if(!disposed){
      busy=false;
      error(failure.getMessage()==null?"Не удалось записать CDR":failure.getMessage());
     }
    });
   }finally{
    if(raster!=null)raster.recycle();
    if(readouts!=null)readouts.recycle();
   }
  });
 }

 private void snapshotDestination(File ready,String name,String extension,String mime,String coverage){
  if(disposed||isFinishing()){ready.delete();return;}
  if(!coverage.isEmpty()){
   boolean[] accepted={false};
   AlertDialog partial=new AlertDialog.Builder(this).setTitle("Покрытие из кеша").setMessage(coverage)
       .setPositiveButton("Сохранить",(dialog,which)->{
        accepted[0]=true;
        snapshotDestination(ready,name,extension,mime,"");
       }).setNegativeButton("Отмена",null).create();
   partial.setOnDismissListener(dialog->{if(!accepted[0]){ready.delete();busy=false;}});
   WorkspaceUi.showDialog(this,partial);
   return;
  }
  busy=false;
  pendingMapSnapshot=ready.getName();
  Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
      .setType(mime).putExtra(Intent.EXTRA_TITLE,mapSnapshotFileName(name,extension));
  intent.putExtra(Intent.EXTRA_LOCAL_ONLY,true);
  try{startActivityForResult(intent,EXPORT_MAP_SNAPSHOT);}
  catch(ActivityNotFoundException failure){pendingMapSnapshot=null;ready.delete();error("Не найден выбор места сохранения");}
 }

 private void exportMapSnapshot(String name,boolean jpeg,SnapshotArea area,boolean scaleLabel,boolean ruler,
                                boolean location,boolean grid,boolean marks,boolean codes) {
  if(busy||map==null||pendingMapSnapshot!=null)return;
  View scene=(View)map.getParent();
  int width=area==null?scene.getWidth():area.width,height=area==null?scene.getHeight():area.height;
  if(width<1||height<1){error("Карта ещё открывается");return;}
  if(area!=null){
   Runtime memory=Runtime.getRuntime();
   long available=memory.maxMemory()-memory.totalMemory()+memory.freeMemory();
   long buffers=8L*width*height;
   if(buffers>available-20L*1024*1024){
    error("Для этой области и глубины недостаточно памяти. Уменьшите область или уровень детализации");
    return;
   }
  }
  double scale=area==null?Math.min(1,Math.sqrt(8_000_000d/(width*(double)height))):1;
  final MapComposition composition;
  try{
   composition=area==null?null:MapCompositionSettings.displayed(this,MapCompositionSettings.load(this,projectId));
  }catch(IOException failure){error(failure.getMessage());return;}
  android.graphics.Bitmap buffer=null;
  try{
   buffer=android.graphics.Bitmap.createBitmap(Math.max(1,(int)(width*scale)),
     Math.max(1,(int)(height*scale)),android.graphics.Bitmap.Config.ARGB_8888);
   android.graphics.Canvas canvas=new android.graphics.Canvas(buffer);
   if(area==null){
    canvas.scale((float)scale,(float)scale);
    drawMapSnapshot(canvas,width,scaleLabel,ruler,location,grid,marks);
   }else{
    map.snapshotOverlays(canvas,area,marks,grid,codes);
    drawSnapshotReadouts(canvas,width,6,6,MapMath.lat((area.top+area.bottom)/2),
      MapMath.lon((area.left+area.right)/2),area.zoom,scaleLabel,ruler,location);
    if(!composition.attributions().isEmpty()){
     TextView credit=new TextView(this);
     credit.setText(composition.attributions());
     credit.setTextSize(8);
     credit.setTextColor(0xbbffffff);
     credit.setShadowLayer(1,0,1,0xff000000);
     credit.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.AT_MOST),
       View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
     credit.layout(0,0,credit.getMeasuredWidth(),credit.getMeasuredHeight());
     canvas.save();canvas.translate(3,Math.max(0,height-credit.getMeasuredHeight()));credit.draw(canvas);canvas.restore();
    }
   }
  }catch(RuntimeException|OutOfMemoryError failure){
   if(buffer!=null)buffer.recycle();
   error("Не удалось создать снимок карты");return;
  }
  final android.graphics.Bitmap image=buffer;
  String extension=jpeg?".jpg":".png";
  busy=true;
  worker.execute(()->{
   File file=null;
   android.graphics.Bitmap raster=image;
   try{
    String coverage="";
    if(area!=null){
     CompositionCacheExport.Snapshot snapshot=CompositionCacheExport.snapshot(this,composition,area,(done,total)->{
      if(disposed)throw new IOException("Создание снимка отменено");
     });
     raster=snapshot.bitmap;
     coverage=snapshot.coverageNotice();
     new android.graphics.Canvas(raster).drawBitmap(image,0,0,null);
    }
    file=File.createTempFile("map-snapshot-",extension,getCacheDir());
    try(OutputStream output=new FileOutputStream(file)){
     android.graphics.Bitmap.CompressFormat type=jpeg?android.graphics.Bitmap.CompressFormat.JPEG:android.graphics.Bitmap.CompressFormat.PNG;
     if(!raster.compress(type,jpeg?95:100,output))throw new IOException("Не удалось записать снимок");
    }
    final File ready=file;
    final String notice=coverage;
    runOnUiThread(()->snapshotDestination(ready,name,extension,jpeg?"image/jpeg":"image/png",notice));
   }catch(IOException|RuntimeException|OutOfMemoryError failure){
    if(file!=null)file.delete();
    runOnUiThread(()->{if(!disposed){busy=false;error(failure.getMessage()==null?"Не удалось создать снимок карты":failure.getMessage());}});
   }finally{
    if(raster!=image)raster.recycle();
    image.recycle();
   }
  });
 }

 private static String mapSnapshotFileName(String name,String extension) {
  String base=name.replaceFirst("(?i)[.](jpe?g|png|cdr)$","");
  return (base.isEmpty()?"Рабочая карта":base)+extension;
 }

 private static void copySnapshotPng(InputStream input,OutputStream output) throws IOException {
  // Android writes the PNG signature and IHDR without physical pixel dimensions.
  byte[] header=new byte[33];
  new DataInputStream(input).readFully(header);
  output.write(header);
  DataOutputStream png=new DataOutputStream(output);
  int pixelsPerMetre=(int)Math.round(SNAPSHOT_DPI/0.0254);
  byte[] dimensions=java.nio.ByteBuffer.allocate(13)
    .put(new byte[]{'p','H','Y','s'}).putInt(pixelsPerMetre).putInt(pixelsPerMetre).put((byte)1).array();
  java.util.zip.CRC32 crc=new java.util.zip.CRC32();
  crc.update(dimensions,0,dimensions.length);
  png.writeInt(9);
  png.write(dimensions);
  png.writeInt((int)crc.getValue());
  byte[] buffer=new byte[65536];
  for(int count;(count=input.read(buffer))!=-1;)png.write(buffer,0,count);
 }

 private void finishMapSnapshot(int result,Intent intent) {
  String name=pendingMapSnapshot;
  pendingMapSnapshot=null;
  if(name==null||!name.matches("map-snapshot-[-0-9]+[.](png|jpg|cdr)"))return;
  File source=new File(getCacheDir(),name);
  if(result!=RESULT_OK||intent==null||intent.getData()==null){source.delete();return;}
  Uri destination=intent.getData();
  if(!"content".equals(destination.getScheme())&&!"file".equals(destination.getScheme())){
   source.delete();error("Выберите файл для снимка");return;
  }
  worker.execute(()->{
   try(InputStream input=new FileInputStream(source);OutputStream output=getContentResolver().openOutputStream(destination,"w")){
    if(output==null)throw new IOException("Не удалось открыть файл снимка");
    if(name.endsWith(".jpg"))SnapshotJpeg.copyWithDensity(input,output,SNAPSHOT_DPI);
    else if(name.endsWith(".png"))copySnapshotPng(input,output);
    else {
     byte[] buffer=new byte[65536];
     for(int count;(count=input.read(buffer))!=-1;)output.write(buffer,0,count);
    }
   }catch(IOException|SecurityException failure){
    runOnUiThread(()->{if(!disposed)error("Снимок не сохранён: "+failure.getMessage());});
    return;
   }finally{source.delete();}
   runOnUiThread(()->{if(!disposed)Toast.makeText(this,"Снимок карты сохранён",Toast.LENGTH_SHORT).show();});
  });
 }
 protected void onActivityResult(int request,int result,Intent intent){super.onActivityResult(request,result,intent);if(request==LOCAL_MARKS){
  if(result==RESULT_OK&&!busy){
   if(intent!=null&&intent.getBooleanExtra(LocalMarksActivity.SHOW_ON_MAP,false))marksPanelOpen=true;
   load();
  }
  return;
 }if(request==CAPTURE_CENTER_AUDIO){finishCenterAudio(result,intent);return;}if(request==CAPTURE_CENTER_PHOTO){finishCenterPhoto(result);return;}if(request==EXPORT_MAP_SNAPSHOT){finishMapSnapshot(result,intent);return;}if(request==DEM){if(result==RESULT_OK)show(true);return;}if(request==LAYERS){refreshMapOnResume=false;if(result==RESULT_OK){show(true);if(intent!=null)fitImportedBounds(intent.getDoubleArrayExtra(MapCatalogActivity.RASTER_BOUNDS),true);}return;}if(request==CATALOG){if(result==RESULT_OK){refreshMapOnResume=false;int action=intent==null?0:intent.getIntExtra(MapCatalogActivity.RESULT_ACTION,0);if(action==MapCatalogActivity.ACTION_SETTINGS)onlineSettings();else if(action==MapCatalogActivity.ACTION_EXPORT){refreshMapOnResume=true;startActivity(new Intent(this,CacheExportActivity.class).putExtra("project",projectId));}else{show(true);if(intent!=null)fitImportedBounds(intent.getDoubleArrayExtra(MapCatalogActivity.RASTER_BOUNDS),intent.getBooleanExtra(MapCatalogActivity.RASTER_OVERLAY,false));}}return;}if(request==IMPORT_OZI&&result==RESULT_OK&&intent!=null&&!busy){selectedOzi(intent);return;}if(request==IMPORT_TIFF&&result==RESULT_OK&&intent!=null&&intent.getData()!=null&&!busy){final Uri selected=intent.getData();AlertDialog confirm=new AlertDialog.Builder(this).setTitle("Импорт GeoTIFF").setMessage("Локальная копия заменит сохранённый MBTiles этого проекта после успешной проверки. Поддержаны RGB/gray8 strips/tiles: raw или Deflate, EPSG:4326/3857, без DEM. Поворот/скос: raw strips или TIFF tiles. Исходный файл и объекты сохраняются.").setPositiveButton("Импортировать",(d,w)->importMap(selected,true)).setNegativeButton("Отмена",null).create();confirm.setOnShowListener(d->compositionFont(confirm.getWindow().getDecorView()));confirm.show();return;}if(request!=IMPORT_MAP||result!=RESULT_OK||intent==null||intent.getData()==null||busy)return;importMap(intent.getData());}
 private void importMap(final Uri uri){importMap(uri,false);}
 private void importMap(final Uri uri,final boolean tiff){
  if(!"content".equals(uri.getScheme())&&!"file".equals(uri.getScheme())){error("Выберите локальный файл");return;}
  final String expected;try{expected=LocalRasterStore.stamp(mapFile());}catch(IOException e){error(e.getMessage());return;}busy=true;setMapFeedback(tiff?"Преобразование GeoTIFF…":"Копирование и проверка MBTiles…");worker.execute(()->{
   File temp=null,inputTiff=null;String failure=null;double[] rasterBounds=null;
   try {
    temp=File.createTempFile("local-map-import-",".tmp",getFilesDir());
    try(InputStream in=getContentResolver().openInputStream(uri)){
     if(in==null)throw new IOException("Не удалось открыть файл");
     DeviceMapImport.copy(in,temp,Long.MAX_VALUE,()->{if(disposed)throw new IOException("Импорт отменён");});
    }
    if(tiff){inputTiff=temp;try(GeoTiffRaster bounds=new GeoTiffRaster(inputTiff)){GeoRasterTransform t=bounds.transform;rasterBounds=new double[]{t.west,t.south,t.east,t.north};}temp=File.createTempFile("geotiff-map-",".mbtiles",getFilesDir());GeoTiffImport.write(inputTiff,temp,(done,total)->{if(disposed)throw new IOException("Импорт отменён");});}
    try(OfflineTiles checked=new OfflineTiles(temp)){}
    if(disposed)throw new IOException("Импорт отменён");
    synchronized(LocalRasterStore.class){if(disposed)throw new IOException("Импорт отменён");ProjectStore check=new ProjectStore(this);try{check.load(projectId);}finally{check.close();}LocalRasterStore.replace(temp,mapFile(),expected);temp=null;}
   }catch(Exception e){failure=e.getMessage();}finally{if(temp!=null)temp.delete();if(inputTiff!=null)inputTiff.delete();}
   importFinished(failure,rasterBounds);
  });
 }
 private void importFinished(final String failed,final double[] importedBounds){runOnUiThread(()->{if(disposed)return;busy=false;if(failed!=null){error(failed);setMapFeedback("Карта не заменена: "+failed);}else {OnlineMapSettings.use(this,projectId,false);show(true);fitImportedBounds(importedBounds);Toast.makeText(this,importedBounds!=null&&MapCompositionSettings.active(this,projectId)?"Карта сохранена. При необходимости добавьте локальный слой в «Слои карты».":"Локальная карта сохранена",Toast.LENGTH_LONG).show();}});}
 private void fitImportedBounds(double[] bounds){fitImportedBounds(bounds,false);}
 private void fitImportedBounds(double[] bounds,boolean overlay){
  LocalMapView importedView=map;
  if(bounds==null||bounds.length!=4||importedView==null)return;
  importedView.post(()->{
   if(disposed||map!=importedView)return;
   double[] fit=GeoRasterTransform.viewport(bounds[0],bounds[1],bounds[2],bounds[3],importedView.getWidth(),importedView.getHeight());
   if(overlay){
    double[] current=importedView.viewport();
    double lon=MapMath.lon(current[0]),lat=MapMath.lat(current[1]);
    if(lon>=bounds[0]&&lon<=bounds[2]&&lat>=bounds[1]&&lat<=bounds[3]&&current[2]>=fit[2]-2)return;
   }
   importedView.restore(fit[0],fit[1],fit[2]);
   saveView();
  });
 }
 public static void cleanupDeletedProject(final Context context,long project){context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0).edit().remove("view_"+project+"_bearing").remove("view_"+project+"_pitch").apply();DemActivity.cleanup(context,project);MapCompositionSettings.removeDeletedProject(context,project);LocalRasterStore.removeImported(context,project);CompositionDownloadSettings.removeDeletedProject(context,project);File file=new File(context.getFilesDir(),"local_basemap_"+project+".mbtiles");if(!LocalRasterStore.remove(file)&&context instanceof Activity)((Activity)context).runOnUiThread(()->Toast.makeText(context,"Проект удалён, но приватную копию карты удалить не удалось",Toast.LENGTH_LONG).show());OnlineMapSettings.prefs(context).edit().remove("project_"+project).commit();String key="view_"+project+"_";context.getSharedPreferences(LocalMapActivity.class.getName(),0).edit().remove(key+"x").remove(key+"y").remove(key+"z").commit();}
 private void removeMap(){if(map!=null&&map.drawingType()!=null){error("Завершите или отмените рисунок");return;}if(!mapFile().isFile()){error("Локальная подложка не выбрана");return;}final String original;try{original=LocalRasterStore.stamp(mapFile());}catch(IOException e){error(e.getMessage());return;}new AlertDialog.Builder(this).setMessage("Удалить приватную копию подложки? Объекты проекта и исходный MBTiles сохранятся.").setPositiveButton("Убрать",(d,w)->{saveView();if(map!=null){map.close();map=null;}try{LocalRasterStore.remove(mapFile(),original);}catch(IOException e){error(e.getMessage());}show(true);}).setNegativeButton("Отмена",null).show();}
 private void closeDem(){if(dem!=null){try{dem.close();}catch(IOException ignored){}dem=null;}}
 private static String scaleText(double lat,double zoom,double dpi) {
  double ratio=MapScaleView.metresPerPixel(lat,zoom)*dpi/0.0254;
  return String.format(Locale.US,"1 : %,.0f",Math.max(1,ratio)).replace(',', '\u00a0');
 }
 private void updateElevationSource(double lat,double lon){
  if(!mapForeground||projectId<=0||!DemActivity.usesHeights(this,projectId))return;
  double lookupLat=localTarget==null?lat:localTarget[1];
  double lookupLon=localTarget==null?lon:localTarget[0];
  if(Double.isNaN(centerElevation(lookupLon,lookupLat))){
   boolean network=DemActivity.autoHeights(this,projectId)&&OnlineMapSettings.network(this);
   if(onlineTerrainVisible&&localTarget==null&&map!=null)
    terrainHeights.request(lookupLat,lookupLon,map.terrainZoom(),false);
   else terrainHeights.request(lookupLat,lookupLon,network);
  }else terrainHeights.clearRequest();
 }

 @Override public void terrainTileAvailable(int z,int x,int y){
  terrainHeights.tileAvailable(z,x,y);
 }

 private double onlineElevation(double lat,double lon){
  return projectId>0&&DemActivity.usesHeights(this,projectId)
    ?terrainHeights.height(lat,lon):Double.NaN;
 }

 private void refreshElevationReadout(){
  if(disposed||map==null)return;
  double[] view=map.viewport();
  center(MapMath.lat(view[1]),MapMath.lon(view[0]),view[2]);
 }

 public void center(double lat,double lon,double zoom) {
  updateElevationSource(lat,lon);
  if(marksPanel!=null)marksPanel.refreshDistances();
  refreshTargetDistance(lat,lon);
  if(zoomSlider!=null&&!draggingZoomSlider)zoomSlider.setProgress((int)Math.round(zoom*10));
  TextView panel = coordinates;
  if (panel == null) return;
  double displayZoom=map==null?zoom:map.displayZoom();
  if (mapScale != null) mapScale.update(lat, displayZoom);
  if (scaleValue != null && scaleValue.getVisibility()==View.VISIBLE){
   // Use the physical x-axis density, with Android's logical density as fallback.
   android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
   double dpi=metrics.xdpi>0 && !Float.isInfinite(metrics.xdpi)?metrics.xdpi:metrics.densityDpi;
   String scale=scaleText(lat,displayZoom,dpi);
   if(!scale.contentEquals(scaleValue.getText())){
    scaleValue.setText(scale);
    scaleValue.setContentDescription("Масштаб карты: "+scale);
    if(scaleValue.isInLayout())scaleValue.post(scaleValue::requestLayout);
   }
  }
  String text = CoordinateSettings.panel(this, lat, lon, zoom);
  double local=centerElevation(lon,lat);
  double height=Double.isNaN(local)?onlineElevation(lat,lon):local;
  if(Double.isNaN(height))text+=dem==null?"\nВысота: —":"\nDEM: нет данных";
  else text+=(Double.isNaN(local)?"\nВысота: ":"\nDEM: ")
    +DisplayUnits.elevation(height,DisplayUnits.distanceMode(this));
  if (text.contentEquals(panel.getText())) return;
  panel.setText(stockReadout?MultiCam.readout(text):text);
  // The initial viewport is calculated during layout, after the panel was measured.
  if (panel.isInLayout()) panel.post(panel::requestLayout);
 }
 private String cardText(KmlProject.Feature feature){
  StringBuilder text=new StringBuilder();
  String note=android.text.Html.fromHtml(MediaLinks.note(feature.element)).toString();
  if(!note.isEmpty())text.append(note).append("\n\n");
  TrackStatistics track=GpxExchange.statistics(feature.element);
  if(track!=null)appendTrackStatistics(text,track);
  else for(KmlProject.Geometry geometry:feature.shapes){
   if("Point".equals(geometry.type)){
    double[] point=geometry.rings.get(0).get(0);
    text.append("Путевая точка\nШирота: ").append(point[1])
      .append("\nДолгота: ").append(point[0]).append("\nВысота: ")
      .append(point.length>2?DisplayUnits.elevation(point[2],DisplayUnits.distanceMode(this)):"—").append('\n');
   }else{
    int points=0;
    for(List<double[]> ring:geometry.rings)points+=ring.size();
    Map<String,String> data=feature.element==null?Collections.emptyMap():ObjectExchange.data(feature.element);
    boolean measurement="1".equals(data.get(CenterMark.MEASUREMENT));
    boolean slope="1".equals(data.get(CenterMark.SLOPE));
    String type=measurement?"Измерение":slope?"Уклон":"Polygon".equals(geometry.type)?"Область":"Путь";
    text.append(type).append("\nТочек: ").append(points).append("\n");
    if(measurement||slope){
     double metres=0;
     for(List<double[]> ring:geometry.rings){
      for(int i=1;i<ring.size();i++){
       double[] first=ring.get(i-1),second=ring.get(i);
       metres+=DemProfile.metres(first[0],first[1],second[0],second[1]);
      }
     }
     text.append("Длина: ").append(DisplayUnits.distance(metres,DisplayUnits.distanceMode(this))).append('\n');
    }
    if("Polygon".equals(geometry.type))text.append("Площадь: ")
      .append(DisplayUnits.area(SurfaceMeasurement.area(geometry.rings),DisplayUnits.areaMode(this))).append("\n");
   }
  }
  if(track==null){
   TrackStatistics kmlTrack=KmlTrackStatistics.read(feature.element);
   if(kmlTrack!=null)appendTrackStatistics(text,kmlTrack);
  }
  return text.append("\nВложения: ").append(MediaLinks.list(feature.element).size()).toString();
 }
 private void appendTrackStatistics(StringBuilder text,TrackStatistics track){
  int mode=DisplayUnits.distanceMode(this);
  text.append("Трек\nСегментов: ").append(track.segments)
      .append("\nТочек: ").append(track.points)
      .append("\nДлина: ").append(DisplayUnits.distance(track.distance,mode)).append('\n');
  if(track.elevationLegs>0)text.append("Набор: ").append(DisplayUnits.elevation(track.gain,mode))
      .append("\nСпуск: ").append(DisplayUnits.elevation(track.loss,mode)).append('\n');
  if(track.timedLegs==0)text.append("Нет последовательных меток времени\n");
  else{
   text.append("Время по меткам: ").append(trackDuration(track.timedMillis))
       .append("\nВремя движения по изменению координат: ").append(trackDuration(track.movingMillis))
       .append("\nИнтервалы с временем: ").append(track.timedLegs).append('/').append(track.legs).append('\n');
  }
 }
 private static String trackDuration(long millis){
  long seconds=millis/1000;
  return String.format(Locale.US,"%d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60);
 }
 @Override public void pickedOnMap(KmlProject.Feature feature){
  if(busy||mapOnly||map==null)return;
  double[] point=singleMarkPoint(feature);
  if(point==null){picked(feature);return;}
  LocalMapView anchor=map;
  WaypointMapCard card=new WaypointMapCard(this,anchor,feature,point);
  if(popup!=null)popup.dismiss();
  popup=card.callout(()->{
   if(busy||map!=anchor||!visibleMapFeatures().contains(feature))return;
   showWaypointCard(card,feature,point);
  });
 }
 private void showWaypointCard(WaypointMapCard card,KmlProject.Feature feature,double[] point){
  String id=markId(feature);
  boolean isTarget=localTarget!=null&&point[0]==localTarget[0]&&point[1]==localTarget[1];
  List<WorkspaceUi.Item> actions=Arrays.asList(
    WorkspaceUi.Item.withIcon("Центрировать","mark_center",()->{if(canMoveMap())map.focus(feature);}),
    WorkspaceUi.Item.withIcon(isTarget?"Убрать цель":"Задать цель",isTarget?"close":"center_target",
      ()->{if(isTarget)clearTarget();else setTarget(point[1],point[0]);}),
    WorkspaceUi.Item.withIcon("Экспортировать как…","center_open_with",()->exportMark(feature)),
    WorkspaceUi.Item.withIcon("Детали","layer_details",()->picked(feature)),
    WorkspaceUi.Item.withIcon("Убрать","close",()->{
     marksPresentation.removed.add(id);
     marksPresentation.hidden.remove(id);
     map.showFeatures(visibleMapFeatures());
     if(marksPanelOpen)showMapMarksPanel();
    }),
    WorkspaceUi.Item.withIcon("Скрыть","eye_off",()->{
     marksPresentation.hidden.add(id);
     map.showFeatures(visibleMapFeatures());
     if(marksPanelOpen)showMapMarksPanel();
    }));
  Runnable edit=()->editObject(feature,null);
  WorkspaceUi.Item delete=WorkspaceUi.Item.withIcon("Удалить","mark_delete",()->confirmMarkDeletion(feature));
  List<WorkspaceUi.Item> edits=Arrays.asList(
    WorkspaceUi.Item.withIcon("Изменить цвет","mark_color",()->changeMarkColor(feature)),
    WorkspaceUi.Item.withIcon("Изменить свойства","mark_edit",edit),
    WorkspaceUi.Item.withIcon("Перенести в папку","files",()->moveMarkToFolder(feature)),
    delete);
  Dialog opened=card.sheet(actions,edits,edit,delete);
  waypointCard=opened;
  opened.setOnDismissListener(dialog->{if(waypointCard==opened)waypointCard=null;});
 }
 public void picked(KmlProject.Feature feature){
  if(busy)return;
  TextView message=label(cardText(feature),16);
  message.setBackgroundColor(MapHud.BAR);
  message.setTextColor(MapHud.INK);
  message.setTextIsSelectable(true);
  LinearLayout content=new LinearLayout(this);
  content.setOrientation(LinearLayout.VERTICAL);
  content.addView(message);
  ScrollView scroll=new ScrollView(this);
  scroll.addView(content);
  String id=feature.element.getAttribute("id");
  AlertDialog card=new AlertDialog.Builder(this).setTitle(feature.name).setView(scroll)
    .setPositiveButton("Закрыть",null).setNeutralButton("Изменить свойства",(dialog,which)->editObject(feature,null))
    .setNegativeButton("Вложения",(dialog,which)->{
     if(!canLeave())return;
     refreshOnResume=true;
     startActivity(new Intent(this,AttachmentsActivity.class).putExtra("project",projectId).putExtra("feature",id));
    }).create();
  if(feature.element!=null&&"1".equals(ObjectExchange.data(feature.element).get(CenterMark.SLOPE))
      &&!feature.shapes.isEmpty()&&!feature.shapes.get(0).rings.isEmpty())
   content.addView(WorkspaceUi.button(this,"Профиль высот",()->slopeProfile(feature.shapes.get(0).rings.get(0))));
  content.addView(WorkspaceUi.button(this,"Координаты и контуры",()->{
   if(!canLeave())return;
   card.dismiss();
   editMarkPoints(feature);
  }));
  content.addView(WorkspaceUi.button(this,"Изменить цвет",()->{
   if(!canLeave())return;
   card.dismiss();
   changeMarkColor(feature);
  }));
  content.addView(WorkspaceUi.button(this,"Экспортировать как…",()->{
   card.dismiss();
   exportMark(feature);
  }));
  content.addView(WorkspaceUi.button(this,"Поделиться",()->{
   card.dismiss();
   shareMark(feature);
  }));
  content.addView(WorkspaceUi.button(this,"Перенести в папку",()->{
   card.dismiss();
   moveMarkToFolder(feature);
  }));
  WorkspaceUi.showDialog(this,card);
 }
 private void exportMark(KmlProject.Feature feature){
  if(canLeave())FormatExportActivity.openMark(this,projectId,feature);
 }
 private void shareMark(KmlProject.Feature feature){
  if(busy||!canLeave())return;
  Element root=KmlProject.child(feature.element.getOwnerDocument().getDocumentElement(),"Document");
  if(root==null)root=feature.element.getOwnerDocument().getDocumentElement();
  for(ObjectTree.Row row:ObjectTree.rows(root))if(row.element==feature.element){
   String revision=ObjectTree.token(root);
   String name=feature.name.replace('/','_').replace('\\','_').replaceAll("\\p{Cntrl}","_");
   if(name.isEmpty()||name.startsWith("."))name="Метка"+name;
   String filename=name.substring(0,Math.min(name.length(),100));
   busy=true;
   worker.execute(()->{
    ProjectStore store=new ProjectStore(this);
    try{
     KmlProject mark=MarkExport.selected(store.load(projectId),row.key,revision);
     LocalMarksStorage.Entry saved=new LocalMarksStorage(this).exportedKmz(filename,mark);
     runOnUiThread(()->{
      busy=false;
      if(!disposed)shareSavedMarks(saved.name);
     });
    }catch(Exception failure){
     runOnUiThread(()->{busy=false;if(!disposed)error(failure.getMessage());});
    }finally{store.close();}
   });
   return;
  }
  error("Выбранный объект больше не доступен");
 }
 private void shareSavedMarks(String name){
  Uri uri=MarksExportProvider.uri(this,name);
  Intent send=new Intent(Intent.ACTION_SEND).setType(LocalMarksStorage.mime(name))
    .putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  send.setClipData(ClipData.newRawUri(name,uri));
  try{startActivity(Intent.createChooser(send,"Поделиться"));}
  catch(ActivityNotFoundException unavailable){error("Android не нашёл приложение для отправки");}
 }
 private void moveMarkToFolder(KmlProject.Feature feature){
  if(busy||!canLeave())return;
  refreshOnResume=true;
  ObjectManagerActivity.moveMark(this,projectId,feature.element);
 }
 private void editMarkPoints(KmlProject.Feature feature){
  if(!canLeave())return;
  refreshOnResume=true;
  GeometryEditorActivity.open(this,projectId,feature.element.getAttribute("id"));
 }
 private void confirmMarkDeletion(KmlProject.Feature feature){
  if(busy||!canLeave())return;
  AlertDialog confirm=WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
    .setTitle("Удалить «"+feature.name+"»").setIcon(MapHud.controlIcon(this,"mark_delete"))
    .setMessage("Вы уверены?").setNegativeButton("Нет",null).setPositiveButton("Да",(dialog,choice)->{
     if(busy)return;
     busy=true;
     worker.execute(()->{
      ProjectStore store=new ProjectStore(this);
      try{
       ObjectTreeWrites.deleteMapFeature(store,projectId,feature.element);
       runOnUiThread(()->{
        if(disposed)return;
        marksPresentation.removed.remove(markId(feature));
        marksPresentation.hidden.remove(markId(feature));
        load();
       });
      }catch(Exception failure){
       runOnUiThread(()->{if(!disposed){busy=false;error(failure.getMessage());}});
      }finally{store.close();}
     });
    }));
  WorkspaceUi.showDialog(this,confirm);
 }
 private void changeMarkColor(KmlProject.Feature feature){
  if(busy||!canLeave()||feature.shapes.isEmpty())return;
  boolean point="Point".equals(feature.shapes.get(0).type);
  String operation=point?"component-icon":"component-line";
  KmlComponentStyle style=new KmlComponentStyle.Resolver(feature.element.getOwnerDocument()).resolve(feature.element);
  Integer selected=point?style.icon:style.line;
  int index=Math.max(0,Math.min(MARKER_COLORS.length-1,getPreferences(0).getInt("map_marker_color",0)));
  int fallback=MARKER_COLORS[index];
  new MarkColorDialog(this,selected==null?fallback:selected,fallback).show(color->{
   if(busy)return;
   busy=true;
   worker.execute(()->{
    ProjectStore store=new ProjectStore(this);
    try{
     ObjectTreeWrites.colorMapFeature(store,projectId,feature.element,operation,color);
     runOnUiThread(()->{if(!disposed)load();});
    }catch(Exception failure){
     runOnUiThread(()->{if(!disposed){busy=false;error(failure.getMessage());}});
    }finally{store.close();}
   });
  });
 }
 private void newObject(){if(!canLeave())return;new AlertDialog.Builder(this).setTitle("Создать объект").setItems(new String[]{"Метка","Маршрут","Область","Нарисовать маршрут","Нарисовать область"},(d,w)->{if(w<3)editObject(null,new String[]{"Point","LineString","Polygon"}[w]);else startDrawing(w==3?"LineString":"Polygon");}).setNegativeButton("Отмена",null).show();}
 private void startDrawing(String type){
  if(map==null||centerLine!=null||!canMoveMap())return;
  closeMapMarksPanel();
  map.beginDrawing(type);
  if(drawingRow!=null)root.removeView(drawingRow);
  drawingRow=new LinearLayout(this);
  root.addView(drawingRow,1);
  button(drawingRow,"В центре",()->map.addDrawingCenter());
  button(drawingRow,"Шаг назад",()->map.undoDrawing());
  button(drawingRow,drawingMark==null?"Записать":"Сохранить и закрыть",()->{
   try{
    List<double[]> points=FeatureEdits.coordinates(drawingCoordinates(),map.drawingType());
    if(drawingMark==null)editObject(null,map.drawingType());
    else saveCenterMark(drawingMark,points,null);
   }catch(IllegalArgumentException invalid){error(invalid.getMessage());}
  });
  button(drawingRow,"Отмена",()->discardDrawing(false));
 }
 private String drawingCoordinates(){StringBuilder text=new StringBuilder();for(double[] c:map.drawingPoints()){if(text.length()>0)text.append('\n');text.append(c[1]).append(' ').append(c[0]).append(' ').append(c[2]);}return text.toString();}
 public void draftChanged(int count){if(status!=null&&count>=0)setMapFeedback("Рисование: вершин "+count+" · касайтесь карты или добавляйте в центре");}
 private void discardDrawing(boolean leave){new AlertDialog.Builder(this).setMessage("Отменить несохранённый рисунок?").setPositiveButton("Отменить рисунок",(d,w)->{map.cancelDrawing();drawingMark=null;drawingFromCenter=false;if(drawingRow!=null){root.removeView(drawingRow);drawingRow=null;}setMapFeedback("");if(leave)requestMapExit();}).setNegativeButton("Продолжить рисование",null).show();}
 private void requestMapExit() {
  if (!getPreferences(0).getBoolean(MAP_SCREEN_KEYS[3],false)) {
   finish();
   return;
  }
  WorkspaceUi.showDialog(this,new AlertDialog.Builder(this).setMessage("Выйти из приложения?")
    .setPositiveButton("Выйти",(dialog,which)->finish()).setNegativeButton("Отмена",null));
 }
 public void onBackPressed(){if(cancelSnapshotSelection!=null){cancelSnapshotSelection.run();return;}if(canvasPreferencesOpen()){getFragmentManager().popBackStackImmediate();applyMapScreenOptions(false);return;}if(centerLine!=null){if(!busy){if(centerLine.mark.kind==CenterMark.Kind.SET)saveCenterDraft();else closeCenterLine();}return;}if(marksPanelOpen){if(marksPanel==null||!marksPanel.back())closeMapMarksPanel();return;}if(layersPanelOpen){if(layersPanel!=null&&layersPanel.cancelOpacity())return;closeMapLayersPanel();return;}if(mapOnly){mapOnly=false;applyMapOnly();return;}if(map!=null&&map.drawingType()!=null)discardDrawing(!drawingFromCenter);else requestMapExit();}
 protected void onSaveInstanceState(Bundle state){
  state.putBoolean("map_input_locked",mapInputLocked);
  state.putBoolean("map_only",mapOnly);
  state.putBoolean("map_layers_open",layersPanelOpen);
  state.putBoolean("map_marks_open",marksPanelOpen);
  state.putString("pending_map_snapshot",pendingMapSnapshot);
  if(pendingCenterPhoto!=null)state.putBundle("center_photo",pendingCenterPhoto);
  if(pendingCenterAudio!=null)state.putBundle("center_audio",pendingCenterAudio);
  if(drawingMark!=null)state.putBundle("center_drawing_mark",drawingMark.state());
  if(centerLine!=null&&!busy)state.putBundle("center_line",centerLine.state());
  else if(pendingCenterLine!=null)state.putBundle("center_line",pendingCenterLine);
  if(activeEdit!=null&&!busy&&activeEdit.dialog.isShowing())state.putBundle("map_edit",activeEdit.snapshot(projectId));
  else if(pendingEdit!=null)state.putBundle("map_edit",pendingEdit);
  if(map!=null&&map.drawingType()!=null){state.putString("drawing_type",map.drawingType());state.putBoolean("drawing_from_center",drawingFromCenter);state.putSerializable("drawing_points",new ArrayList<double[]>(map.drawingPoints()));}super.onSaveInstanceState(state);}

 private EditText field(LinearLayout form,String hint,String value,boolean multiline,boolean properties){
  TextView caption=new TextView(this);caption.setText(hint);caption.setTypeface(WorkspaceUi.font(this));
  caption.setTextColor(properties?MultiCam.INK:WorkspaceUi.TEXT);form.addView(caption);
  EditText input=new EditText(this);
  input.setText(value);
  input.setTextColor(properties?MultiCam.INK:MultiCam.INK);
  input.setHintTextColor(properties?0xffc7d0bc:MultiCam.SUB);
  if(properties)input.setBackgroundTintList(android.content.res.ColorStateList.valueOf(MultiCam.GOLD));
  else input.setBackgroundColor(MultiCam.TILE);
  input.setSingleLine(!multiline);
  input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|(multiline?android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE:0));
  input.setTypeface(WorkspaceUi.font(this));
  form.addView(input,new LinearLayout.LayoutParams(-1,-2));
  return input;
 }
 private LinearLayout editFields(){
  LinearLayout fields=new LinearLayout(this);
  fields.setOrientation(LinearLayout.VERTICAL);
  return fields;
 }
 private TextView markPropertyAction(String title,String glyph,Runnable action){
  TextView row=label(title,14);
  int inset=WorkspaceUi.dp(this,8),size=WorkspaceUi.dp(this,18);
  row.setGravity(Gravity.CENTER_VERTICAL);
  row.setPadding(inset,0,inset,0);
  row.setMinHeight(WorkspaceUi.dp(this,42));
  row.setBackground(WorkspaceUi.panel(this,MultiCam.TILE,MultiCam.LINE,2));
  android.graphics.drawable.Drawable icon=MapHud.controlIcon(this,glyph);
  icon.setBounds(0,0,size,size);
  row.setCompoundDrawables(icon,null,null,null);
  row.setCompoundDrawablePadding(inset);
  if(action!=null)row.setOnClickListener(v->action.run());
  return row;
 }
 private void restoreEditForm(){
  Bundle state=pendingEdit;
  pendingEdit=null;
  if(state==null||state.getLong("project",-1)!=projectId)return;
  String type=state.getString("type"),id=state.getString("id");
  if(id==null){
   if("Point".equals(type)||"LineString".equals(type)||"Polygon".equals(type))editObject(null,type,state);
   return;
  }
  for(KmlProject.Feature feature:features){
   if(id.equals(feature.element.getAttribute("id"))&&ObjectTree.nodeToken(feature.element).equals(state.getString("token"))){
    editObject(feature,null,state);
    return;
   }
  }
  Toast.makeText(this,"Объект изменился. Откройте его заново",Toast.LENGTH_SHORT).show();
 }
 private void editObject(KmlProject.Feature feature,String createType){editObject(feature,createType,null);}
 private void editObject(final KmlProject.Feature feature,final String createType,Bundle state){
  if(busy||map==null)return;
  boolean properties=feature!=null;
  final boolean point=feature!=null&&feature.shapes.size()==1&&"Point".equals(feature.shapes.get(0).type)&&KmlProject.child(feature.element,"Point")!=null;
  LinearLayout form=editFields();
  int horizontal=WorkspaceUi.dp(this,properties?20:18),vertical=WorkspaceUi.dp(this,12);
  form.setPadding(horizontal,vertical,horizontal,vertical);
  if(!properties)form.setBackgroundColor(MultiCam.PAPER);
  final EditText name=field(form,properties?"Имя":"Название",
    state!=null?state.getString("name",""):feature==null?"":feature.name,false,properties);
  LinearLayout noteFields=editFields();
  final EditText note=field(noteFields,"Описание",state!=null?state.getString("note",""):feature==null?"":MediaLinks.note(feature.element),true,properties);
  if(!properties)form.addView(noteFields);
  String initial="";
  if(point){
   double[] c=feature.shapes.get(0).rings.get(0).get(0);
   initial=c[1]+" "+c[0]+(c.length>2?" "+c[2]:"");
  }
  else if("Point".equals(createType)){double[] v=map.viewport();initial=String.format(Locale.US,"%.8f %.8f",MapMath.lat(v[1]),MapMath.lon(v[0]));}
  if(feature==null&&"Point".equals(createType)&&creationPoint!=null){initial=String.format(Locale.US,"%.8f %.8f",creationPoint[1],creationPoint[0]);creationPoint=null;}
  if(feature==null&&map.drawingType()!=null&&map.drawingType().equals(createType))initial=drawingCoordinates();
  final String originalCoordinates=initial;
  if(state!=null)initial=state.getString("coords","");
  LinearLayout coordinateFields=editFields();
  final EditText coords=point||feature==null?field(coordinateFields,
    "WGS 84: широта долгота [высота], одна вершина в строке",initial,true,properties):null;
  if(coords!=null)coords.setMinLines(feature==null&&!"Point".equals(createType)?4:2);
  if(point){
   double[] coordinate=feature.shapes.get(0).rings.get(0).get(0);
   TextView position=markPropertyAction(CoordinateSettings.display(this,coordinate[1],coordinate[0],CoordinateSettings.primary(this)),
     "mark_center",()->coordinateFields.setVisibility(coordinateFields.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));
   position.setContentDescription("Координаты метки");
   form.addView(position);
   coordinateFields.addView(markPropertyAction("Переместить в центр","mark_center",()->{
    double[] center=map.viewport();
    String altitude=coordinate.length>2?" "+coordinate[2]:"";
    coords.setText(String.format(Locale.US,"%.8f %.8f%s",MapMath.lat(center[1]),MapMath.lon(center[0]),altitude));
   }));
   coordinateFields.setVisibility(state!=null&&state.getBoolean("coords_open")?View.VISIBLE:View.GONE);
  }
  if(coords!=null)form.addView(coordinateFields);
  final Map<String,EditText> extra=new LinkedHashMap<>();
  final Map<String,Runnable> moreActions=new LinkedHashMap<>();
  final TextView waypointIcon=point?waypointIconField(form,feature,state):null;
  final TextView waypointStyle=point?waypointStyleField(form,feature,state,moreActions):null;
  final RouteStrokeField routeStroke;
  if(properties&&RouteStroke.appliesTo(feature.shapes)){
   KmlComponentStyle style=new KmlComponentStyle.Resolver(feature.element.getOwnerDocument()).resolve(feature.element);
   int colorIndex=Math.max(0,Math.min(MARKER_COLORS.length-1,getPreferences(0).getInt("map_marker_color",0)));
   routeStroke=new RouteStrokeField(this,form,feature,style.line==null?MARKER_COLORS[colorIndex]:style.line,state);
   moreActions.put("Стиль",routeStroke::chooseStyle);
  }else routeStroke=null;
  if(point){
   addMarkTextProperty(form,feature,state,extra,moreActions,"Комментарий","comment");
   addMarkTextProperty(form,feature,state,extra,moreActions,"Ключевые слова","keywords");
  }
  if(properties){
   form.addView(noteFields);
   noteFields.setVisibility(state!=null?state.getBoolean("note_open")?View.VISIBLE:View.GONE:
     note.length()>0?View.VISIBLE:View.GONE);
   moreActions.put("Описание",()->{noteFields.setVisibility(View.VISIBLE);note.requestFocus();});
   form.addView(markPropertyAction("Ещё…","layer_handle",()->{
    String[] choices=moreActions.keySet().toArray(new String[0]);
    AlertDialog more=WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
      .setTitle("Ещё…").setItems(choices,(dialog,choice)->moreActions.get(choices[choice]).run())
      .setNegativeButton("Отмена",null));
    WorkspaceUi.showDialog(this,more);
   }));
  }
  ScrollView scroll=new ScrollView(this);scroll.addView(form);
  AlertDialog.Builder builder=(properties?WorkspaceUi.recordedSettingsBuilder(this):new AlertDialog.Builder(this))
    .setTitle(properties?"Изменить свойства":"Новый объект").setView(scroll)
    .setPositiveButton(properties?"OK":"Сохранить",null).setNegativeButton("Отмена",null);
  final AlertDialog dialog=properties?WorkspaceUi.recordedSettingsDialog(this,builder):builder.create();
  activeEdit=new EditForm(dialog,feature==null?null:feature.element.getAttribute("id"),createType,
    feature==null?null:ObjectTree.nodeToken(feature.element),name,note,coords,extra,waypointStyle,waypointIcon,routeStroke);
  dialog.setOnDismissListener(d->{if(activeEdit!=null&&activeEdit.dialog==dialog)activeEdit=null;});
  WorkspaceUi.showDialog(this,dialog);
  if(properties)WorkspaceUi.fitRecordedDialogOnWideMap(this,dialog);
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   if(busy)return;
   final String title=name.getText().toString().trim(),description=note.getText().toString();
   if(title.isEmpty()||title.length()>1000){name.setError("Название: от 1 до 1000 символов");return;}
   if(description.length()>100000){note.setError("Описание: до 100 000 символов");return;}
   Map<String,String> changedProperties=new LinkedHashMap<>();
   for(Map.Entry<String,EditText> property:extra.entrySet()){
    String value=property.getValue().getText().toString();
    if(value.length()>100000){property.getValue().setError("Не более 100 000 символов");return;}
    if(!value.equals(FeatureEdits.property(feature.element,property.getKey())))
     changedProperties.put(property.getKey(),value);
   }
   if(waypointStyle!=null){
    WaypointStyle chosen=(WaypointStyle)waypointStyle.getTag();
    if(chosen!=WaypointStyle.read(feature.element))changedProperties.put(WaypointStyle.PROPERTY,chosen.code);
   }
   if(routeStroke!=null)routeStroke.collectChanges(changedProperties);
   WaypointIcons.Selection icon=waypointIcon==null?null:(WaypointIcons.Selection)waypointIcon.getTag();
   final List<double[]> points;
   try{points=coords==null||point&&originalCoordinates.contentEquals(coords.getText())?null:
      FeatureEdits.coordinates(coords.getText().toString(),feature==null?createType:"Point");}
   catch(IllegalArgumentException invalid){coords.setError(invalid.getMessage());return;}
   busy=true;setMapFeedback("Сохранение объекта…");
   dialog.setCancelable(false);
   dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
   dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
   worker.execute(()->{ProjectStore store=new ProjectStore(this);try{
    final KmlProject snapshot=ObjectTreeWrites.saveMapFeature(
      store,projectId,feature==null?null:feature.element,createType,title,description,points,changedProperties,icon);
    final List<KmlProject.Feature> updated=snapshot.features(true);
    final KmlSymbolAssets icons=new KmlSymbolAssets(snapshot.root().getOwnerDocument(),snapshot.entry,snapshot.assets);
    runOnUiThread(()->{if(!disposed){dialog.dismiss();if(map!=null&&map.drawingType()!=null)map.cancelDrawing();drawingFromCenter=false;features=updated;symbolAssets=icons;busy=false;show(true);Toast.makeText(this,"Объект сохранён",Toast.LENGTH_SHORT).show();}});
   }catch(final Exception failure){runOnUiThread(()->{if(!disposed){
    busy=false;
    dialog.setCancelable(true);
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
    name.setError("Не удалось сохранить: "+failure.getMessage());
    error("Не удалось сохранить: "+failure.getMessage());
   }});}finally{store.close();}});
  });
 }

 private TextView waypointIconField(LinearLayout form,KmlProject.Feature feature,Bundle state){
  String current=FeatureEdits.property(feature.element,"icon");
  TextView icon=markPropertyAction(current.isEmpty()?"Иконка":current,"center_new_mark",null);
  icon.setContentDescription("Иконка");
  if(state!=null&&state.containsKey("waypoint_icon")){
   WaypointIcons.Selection draft=new WaypointIcons.Selection(state.getString("waypoint_icon"),state.getByteArray("waypoint_svg"));
   icon.setTag(draft);
   icon.setText(draft.name.isEmpty()?"Иконка":draft.name);
  }
  icon.setOnClickListener(v->{
   try{new WaypointIcons(this,selection->{
    icon.setText(selection.name.isEmpty()?"Иконка":selection.name);
    icon.setTag(selection);
   }).show("");}
   catch(IOException unavailable){error(unavailable.getMessage());}
  });
  form.addView(icon);
  return icon;
 }

 private TextView waypointStyleField(LinearLayout form,KmlProject.Feature feature,Bundle state,Map<String,Runnable> actions){
  WaypointStyle current=state==null?WaypointStyle.read(feature.element):WaypointStyle.read(state.getString("waypoint_style"));
  LinearLayout fields=editFields();
  fields.addView(label("Стиль",12));
  TextView button=markPropertyAction(current.title,"marks_list",null);
  button.setTag(current);
  button.setOnClickListener(v->{
   CenterActionDialog style=new CenterActionDialog(this,"Стиль");
   for(WaypointStyle option:WaypointStyle.values()){
    View row=style.command(option.title,null,
     option.alignment==null?"waypoint_style_location":"waypoint_style_"+option.code,()->{
      button.setText(option.title);
      button.setTag(option);
     });
    row.setContentDescription(option.accessibleTitle());
   }
   style.show();
  });
  fields.addView(button);
  fields.setVisibility((state==null?current!=WaypointStyle.DEFAULT:state.getBoolean("waypoint_style_open"))?View.VISIBLE:View.GONE);
  form.addView(fields);
  actions.put("Стиль",()->{fields.setVisibility(View.VISIBLE);button.performClick();});
  return button;
 }

 private void addMarkTextProperty(LinearLayout form,KmlProject.Feature feature,Bundle state,Map<String,EditText> extra,
     Map<String,Runnable> actions,String caption,String key){
  Bundle previous=state==null?null:state.getBundle("extra");
  String current=FeatureEdits.property(feature.element,key);
  LinearLayout slot=editFields();
  form.addView(slot);
  LinearLayout fields=editFields();
  EditText input=field(fields,caption,previous==null?current:previous.getString(key,current),false,true);
  input.setHint("Необязательно");
  if(previous==null?!current.isEmpty():previous.getBoolean(key+"_open"))slot.addView(fields);
  extra.put(key,input);
  actions.put(caption,()->{if(fields.getParent()==null)slot.addView(fields);input.requestFocus();});
 }
 @Override public void tileError(String message){
  tileIssue=message;
  if(tileNotice!=null)tileNotice.setVisibility(View.VISIBLE);
 }
 public void error(String text){String warning=text==null?"Ошибка локальной карты":text;setMapFeedback(warning);long now=System.currentTimeMillis();if(now-lastError>5000){Toast.makeText(this,warning,Toast.LENGTH_LONG).show();lastError=now;}}
}
