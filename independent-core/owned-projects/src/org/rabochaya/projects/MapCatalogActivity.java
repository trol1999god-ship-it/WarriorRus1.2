package org.rabochaya.projects;
import android.net.Uri;
import android.app.*;import android.content.*;import android.database.*;import android.database.sqlite.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.view.*;import android.widget.*;import java.io.*;import java.util.*;import java.util.concurrent.*;
/** Grouped online catalogue restored in owned code; browsing never requests tiles. */
public final class MapCatalogActivity extends Activity {
 public static final String RESULT_ACTION="catalog_action";public static final int ACTION_SETTINGS=1,ACTION_EXPORT=2;
 static final String AVAILABLE_MAPS="available_maps";
 static final String RASTER_BOUNDS="raster_bounds";
 static final String RASTER_OVERLAY="raster_overlay";
 static final String INSTALLED_LAYER="installed_layer";
 private static final String[] SECTIONS={"Онлайн-карты","Высота над уровнем моря","Память устройства"};
 private static final int PICK_MAP=4511,PICK_OZI=4512,OPEN_DEM=4513,PICK_OZI_IMAGE=4514;
 private long project;
 private LinearLayout list,onlinePane,sectionBody;
 private ScrollView scroll,sectionPane;
 private DemCatalogPanel demCatalog;
 private TextView state,menuButton,actionsButton;
 private final Button[] bookmarks=new Button[SECTIONS.length];
 private SharedPreferences prefs;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final Map<String,long[]> cache=new HashMap<>();
 private CatalogPreviews previews;
 private volatile boolean disposed;
 private int generation,restoreY,section;
 private boolean loading=true,layerPick,availableMaps,importing;
 private String memoryStatus="";

 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);
  previews=new CatalogPreviews(getAssets());
  project=getIntent().getLongExtra("project",-1);
  layerPick=getIntent().getBooleanExtra("layer_pick",false);
  availableMaps=layerPick||getIntent().getBooleanExtra(AVAILABLE_MAPS,false);
  prefs=getSharedPreferences("catalog-ui",0);
  restoreY=saved==null?0:saved.getInt("scroll",0);
  section=saved==null||!availableMaps?0:saved.getInt("section",0);
  WorkspaceUi.systemBars(this);
  build();
  scan();
  if(saved==null&&getIntent().getData()!=null)openExternalMap();
 }
 private int dp(float value){return (int)(value*getResources().getDisplayMetrics().density+.5f);}
 private TextView label(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTypeface(WorkspaceUi.font(this));t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
 private TextView icon(String text,String description,Runnable run){TextView v=label(text,25,Color.WHITE);v.setGravity(Gravity.CENTER);v.setContentDescription(description);v.setMinHeight(dp(48));v.setFocusable(true);v.setOnClickListener(w->run.run());return v;}
 private void build(){
  LinearLayout root=new LinearLayout(this);
  root.setOrientation(LinearLayout.VERTICAL);
  root.setBackgroundColor(MapHud.BAR);
  setContentView(root);
  LinearLayout header=new LinearLayout(this);
  header.setGravity(Gravity.CENTER_VERTICAL);
  header.setBackground(MultiCam.header(this));
  root.addView(header,new LinearLayout.LayoutParams(-1,dp(66)));
  menuButton=icon("☰","Меню онлайн-карт",availableMaps?this::sections:this::menu);
  header.addView(menuButton,new LinearLayout.LayoutParams(dp(48),-1));
  TextView title=label(layerPick?"Добавить слой":availableMaps?"Доступные карты":"Онлайн-карты",22,Color.WHITE);
  title.setPadding(dp(9),0,0,0);
  header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  TextView close=icon("×",availableMaps&&!layerPick?"Закрыть доступные карты":"Закрыть онлайн-карты",this::finish);
  close.setTextColor(MultiCam.DANGER);
  header.addView(close,new LinearLayout.LayoutParams(dp(44),-1));
  actionsButton=icon("⋮","Действия каталога",this::menu);
  header.addView(actionsButton,new LinearLayout.LayoutParams(dp(44),-1));

  LinearLayout panes=new LinearLayout(this);
  root.addView(panes,new LinearLayout.LayoutParams(-1,0,1));
  if(availableMaps)addTree(panes);
  FrameLayout details=new FrameLayout(this);
  panes.addView(details,new LinearLayout.LayoutParams(0,-1,1));
  onlinePane=new LinearLayout(this);
  onlinePane.setOrientation(LinearLayout.VERTICAL);
  details.addView(onlinePane,new FrameLayout.LayoutParams(-1,-1));
  addCacheMeter();
  state=label("Чтение локального кеша…",12,MultiCam.SUB);
  state.setPadding(dp(16),0,dp(16),dp(6));
  onlinePane.addView(state);
  scroll=new ScrollView(this);
  onlinePane.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  list=new LinearLayout(this);
  list.setOrientation(LinearLayout.VERTICAL);
  scroll.addView(list);
  if(availableMaps){
   sectionPane=new ScrollView(this);
   sectionPane.setBackgroundColor(MultiCam.PAPER);
   details.addView(sectionPane,new FrameLayout.LayoutParams(-1,-1));
   sectionBody=new LinearLayout(this);
   sectionBody.setOrientation(LinearLayout.VERTICAL);
   sectionBody.setPadding(dp(12),dp(12),dp(12),dp(12));
   sectionPane.addView(sectionBody);
   showSection(section);
  }
  render();
 }
 private void sections(){
  if(importing||demCatalog!=null&&demCatalog.busy())return;
  CenterActionDialog menu=new CenterActionDialog(this,"Доступные карты").titleIcon("map");
  menu.heading("ОНЛАЙН-КАРТЫ");
  menu.command("Установленные карты",null,"map",()->showSection(0));
  if(!layerPick)menu.command("Высота над уровнем моря",null,"slope",()->showSection(1));
  menu.heading("КАРТЫ НА УСТРОЙСТВЕ");
  menu.command("Память устройства",null,"device",()->{showSection(2);pickFile(false);});
  menu.command("Мои загрузки",null,"down",()->openRoot("downloads"));
  menu.command("Медиафайлы",null,"media",()->openRoot("media"));
  menu.show();
 }
 private void openRoot(String key){
  showSection(2);
  startActivityForResult(LocalMarksActivity.mapPicker(this).putExtra("root",key),PICK_MAP);
 }
 private void addTree(LinearLayout panes){
  ScrollView treeScroll=new ScrollView(this);
  treeScroll.setBackgroundColor(MultiCam.PANEL);
  int width=dp(Math.min(180,getResources().getConfiguration().screenWidthDp*.39f));
  panes.addView(treeScroll,new LinearLayout.LayoutParams(width,-1));
  LinearLayout tree=new LinearLayout(this);
  tree.setOrientation(LinearLayout.VERTICAL);
  tree.setPadding(dp(4),dp(9),dp(4),dp(9));
  treeScroll.addView(tree);
  String[] icons={"maps","slope","files"};
  for(int index=0;index<SECTIONS.length;index++){
   final int destination=index;
   Button row=new Button(this);
   bookmarks[index]=row;
   row.setText(SECTIONS[index]);
   row.setTypeface(WorkspaceUi.font(this));
   row.setAllCaps(false);
   row.setTextSize(13);
   row.setTextColor(MultiCam.INK);
   row.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
   row.setPadding(dp(6),dp(6),dp(5),dp(6));
   row.setMinHeight(dp(48));
   Drawable glyph=MapHud.controlIcon(this,icons[index]);
   glyph.setBounds(0,0,dp(17),dp(17));
   row.setCompoundDrawables(glyph,null,null,null);
   row.setCompoundDrawablePadding(dp(5));
   row.setOnClickListener(v->{if(!importing&&(demCatalog==null||!demCatalog.busy()))showSection(destination);});
   tree.addView(row,new LinearLayout.LayoutParams(-1,-2));
   if(layerPick&&index==1)row.setVisibility(View.GONE);
  }
  View divider=new View(this);
  divider.setBackgroundColor(MultiCam.LINE);
  panes.addView(divider,new LinearLayout.LayoutParams(dp(1),-1));
 }
 private void addCacheMeter(){
  LinearLayout storage=new LinearLayout(this);
  storage.setGravity(Gravity.CENTER_VERTICAL);
  storage.setPadding(dp(12),dp(8),dp(8),dp(8));
  onlinePane.addView(storage,new LinearLayout.LayoutParams(-1,dp(50)));
  long total=getFilesDir().getTotalSpace(),used=Math.max(0,total-getFilesDir().getUsableSpace());
  FrameLayout meter=new FrameLayout(this);
  meter.setBackgroundColor(MultiCam.TILE);
  storage.addView(meter,new LinearLayout.LayoutParams(0,dp(18),1));
  ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
  bar.setMax(1000);
  bar.setProgress(total>0?(int)(used*1000.0/total):0);
  bar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff63b950));
  meter.addView(bar,new FrameLayout.LayoutParams(-1,-1));
  TextView amount=label(String.format(Locale.US,"%.1f / %.1f ГиБ",used/1073741824.0,total/1073741824.0),11,WorkspaceUi.TEXT);
  amount.setGravity(Gravity.CENTER);
  meter.addView(amount,new FrameLayout.LayoutParams(-1,-1));
  storage.addView(icon("⚙","Кеш и загрузка",()->returnAction(null,ACTION_SETTINGS)),new LinearLayout.LayoutParams(dp(46),dp(40)));
 }
 private void showSection(int destination){
  section=destination;
  boolean online=section==0;
  onlinePane.setVisibility(online?View.VISIBLE:View.GONE);
  sectionPane.setVisibility(online?View.GONE:View.VISIBLE);
  menuButton.setVisibility(online||availableMaps?View.VISIBLE:View.GONE);
  actionsButton.setVisibility(online?View.VISIBLE:View.GONE);
  for(int i=0;i<bookmarks.length;i++){
   boolean selected=i==section;
   bookmarks[i].setSelected(selected);
   bookmarks[i].setBackground(WorkspaceUi.panel(this,selected?MultiCam.TILE:MultiCam.PANEL,selected?MultiCam.GOLD:MultiCam.PANEL,3));
  }
  if(online)return;
  sectionBody.removeAllViews();
  if(section==1){
   if(demCatalog==null)demCatalog=new DemCatalogPanel(this,project,new DemCatalogPanel.Host(){
    public void manage(){startActivityForResult(new Intent(MapCatalogActivity.this,DemActivity.class).putExtra("project",project),OPEN_DEM);}
    public void open(double[] bounds){setResult(RESULT_OK,new Intent().putExtra(RASTER_BOUNDS,bounds));finish();}
   });
   sectionBody.addView(demCatalog,new LinearLayout.LayoutParams(-1,-2));
   demCatalog.refresh();
  }else{
   sectionText(SECTIONS[section],19);
   if(!memoryStatus.isEmpty())sectionText(memoryStatus,14);
   sectionButton("Выбрать файл карты",()->pickFile(false));
   sectionButton("Файлы Android",()->openFilePicker(false,false));
   sectionButton("Другой файловый менеджер",()->openFilePicker(false,true));
   sectionButton("Выбрать карту OziExplorer",()->pickFile(true));
   sectionText("PGD, растровые MBTiles, RMaps / Big Planet, GeoPackage, GeoTIFF, ZIP XYZ/TMS и OziExplorer (.map с PNG, JPEG, BMP, GIF или OZF2)",13);
   if(project>0)try{
    MapCompositionSettings.Snapshot saved=MapCompositionSettings.load(this,project);
    for(MapComposition.Layer layer:MapCompositionSettings.importedMaps(this,saved))
     sectionButton(layer.name,()->savedMapActions(layer));
   }catch(IOException failure){sectionText(failure.getMessage(),13);}
  }
  sectionPane.scrollTo(0,0);
 }
 private void savedMapActions(MapComposition.Layer layer){
  try{
   MapCompositionSettings.Snapshot before=MapCompositionSettings.load(this,project);
   MapComposition stack=MapCompositionSettings.displayed(this,before);
   boolean attached=false;
   for(MapComposition.Layer row:stack.layers)if(layer.id.equals(row.id)){attached=true;break;}
   final boolean inStack=attached;
   AlertDialog.Builder chooser=new AlertDialog.Builder(this).setTitle(layer.name)
    .setNegativeButton("Отмена",null);
   if(!layerPick)chooser.setNeutralButton("Открыть отдельно",(d,w)->reuseMap(before,stack,layer,inStack,false));
   chooser.setPositiveButton("Добавить как слой",(d,w)->reuseMap(before,stack,layer,inStack,true));
   if(inStack&&!layerPick)chooser.setItems(new String[]{"Убрать с экрана"},(d,w)->{
    try{
     MapCompositionSettings.save(this,project,before,stack.remove(layer.id),true);
     setResult(RESULT_OK);
     memoryStatus="Карта убрана с экрана";
     showSection(2);
    }catch(IOException|IllegalArgumentException failure){memoryError(failure.getMessage());}
   });
   WorkspaceUi.showDialog(this,chooser);
  }catch(IOException failure){memoryError(failure.getMessage());}
 }
 private void reuseMap(MapCompositionSettings.Snapshot before,MapComposition stack,MapComposition.Layer layer,
                       boolean inStack,boolean overlay){
  importing=true;
  memoryStatus="Чтение карты…";
  showSection(2);
  worker.execute(()->{
   try(OfflineTiles file=new OfflineTiles(LocalRasterStore.mapFile(this,project,layer.key))){
    double[] bounds=file.bounds();
    MapComposition next=inStack?stack.visible(layer.id,true):stack.add(layer.visible(true));
    if(inStack)next=next.move(layer.id,next.layers.size()-1);
    if(!overlay)for(MapComposition.Layer other:next.layers)
     if(!other.id.equals(layer.id)&&other.visible)next=next.visible(other.id,false);
    if(disposed)return;
    MapCompositionSettings.save(this,project,before,next,true);
    runOnUiThread(()->{
     if(disposed)return;
     finishMapSelection(layer.id,bounds,overlay);
    });
   }catch(IOException|RuntimeException failure){
    runOnUiThread(()->{if(!disposed){importing=false;memoryError(failure.getMessage());}});
   }
  });
 }
 private void sectionText(String text,int size){
  TextView row=label(text,size,MultiCam.INK);
  row.setPadding(0,dp(6),0,dp(6));
  sectionBody.addView(row,new LinearLayout.LayoutParams(-1,-2));
 }
 private void sectionButton(String text,Runnable action){
  Button button=new Button(this);
  button.setText(text);
  button.setTypeface(WorkspaceUi.font(this));
  String glyph=text.equals("Файлы Android")?"device":text.equals("Другой файловый менеджер")?"openwith":text.startsWith("Выбрать")?"folder":"map";
  MultiCam.leading(this,button,glyph,24);
  button.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
  button.setPadding(dp(16),dp(8),dp(16),dp(8));
  button.setAllCaps(false);
  button.setMinHeight(dp(48));
  button.setEnabled(project>0&&!importing);
  button.setOnClickListener(v->action.run());
  sectionBody.addView(button,new LinearLayout.LayoutParams(-1,-2));
 }
 private void pickFile(boolean ozi){
  if(!ozi){
   startActivityForResult(LocalMarksActivity.mapPicker(this),PICK_MAP);
   return;
  }
  WorkspaceUi.showDialog(this,new AlertDialog.Builder(this).setTitle("Открыть файл через")
    .setItems(new String[]{"Файлы Android","Другой файловый менеджер"},(dialog,choice)->openFilePicker(ozi,choice==1))
    .setNegativeButton("Отмена",null));
 }
 private void openFilePicker(boolean ozi,boolean manager){
  Intent picker=new Intent(manager?Intent.ACTION_GET_CONTENT:Intent.ACTION_OPEN_DOCUMENT)
    .setType("*/*").addCategory(Intent.CATEGORY_OPENABLE)
    .putExtra(Intent.EXTRA_LOCAL_ONLY,true).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,ozi);
  if(manager)picker=Intent.createChooser(picker,"Выберите файловый менеджер");
  try{startActivityForResult(picker,ozi?PICK_OZI:PICK_MAP);}
  catch(ActivityNotFoundException failure){memoryError("В системе нет средства выбора файлов");}
 }
 private void openExternalMap(){
  Uri file=getIntent().getData();
  String name=getIntent().getStringExtra(LocalMapActivity.EXTERNAL_MAP_NAME);
  showSection(2);
  try{
   if(DeviceMapImport.isOzi(name)){
    Intent picker=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
      .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true);
    startActivityForResult(picker,PICK_OZI_IMAGE);
   }else confirmImport(file,name,null,null);
  }catch(Exception failure){memoryError(failure.getMessage());}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==OPEN_DEM){showSection(section);return;}
  if((request!=PICK_MAP&&request!=PICK_OZI&&request!=PICK_OZI_IMAGE)||result!=RESULT_OK||data==null||importing)return;
  try{
   if(request==PICK_OZI_IMAGE){
    Uri image=data.getData();
    confirmImport(getIntent().getData(),getIntent().getStringExtra(LocalMapActivity.EXTERNAL_MAP_NAME),
      image,DeviceMapImport.name(this,image));
   }else if(request==PICK_OZI){
    ClipData pair=data.getClipData();
    if(pair==null||pair.getItemCount()!=2)throw new IOException("Выберите одновременно .map и его изображение");
    Uri first=pair.getItemAt(0).getUri(),second=pair.getItemAt(1).getUri();
    String firstName=DeviceMapImport.name(this,first),secondName=DeviceMapImport.name(this,second);
    boolean firstMap=DeviceMapImport.isOzi(firstName);
    if(firstMap==DeviceMapImport.isOzi(secondName))throw new IOException("Нужны один файл .map и одно изображение");
    confirmImport(firstMap?first:second,firstMap?firstName:secondName,firstMap?second:first,firstMap?secondName:firstName);
   }else{
    ClipData selection=data.getClipData();
    if(selection!=null&&selection.getItemCount()>1)throw new IOException("Выберите один файл карты");
    Uri uri=data.getData();
    if(uri==null&&selection!=null&&selection.getItemCount()==1)uri=selection.getItemAt(0).getUri();
    String name=DeviceMapImport.name(this,uri);
    if(!DeviceMapImport.supports(name))throw new IOException("Формат карты не поддерживается: "+name);
    if(DeviceMapImport.isOzi(name)){
     getIntent().setData(uri).putExtra(LocalMapActivity.EXTERNAL_MAP_NAME,name);
     openExternalMap();
     return;
    }
    confirmImport(uri,name,null,null);
   }
  }catch(Exception failure){memoryError(failure.getMessage());}
 }
 private void confirmImport(Uri map,String name,Uri image,String imageName)throws IOException{
  MapCompositionSettings.Snapshot before=MapCompositionSettings.load(this,project);
  AlertDialog.Builder chooser=new AlertDialog.Builder(this).setTitle(name).setNegativeButton("Отмена",null);
  CheckBox legacy=new CheckBox(this);
  Spinner scheme=new Spinner(this);
  if(image!=null){
   legacy.setText("Кодировка .map: Windows-1251");
   chooser.setView(legacy);
  }else if(DeviceMapImport.isTileZip(name)){
   ArrayAdapter<String> rows=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
     new String[]{"XYZ · строки сверху вниз","TMS · строки снизу вверх"});
   scheme.setAdapter(rows);
   scheme.setContentDescription("Схема строк тайлов ZIP");
   chooser.setView(scheme);
  }else if(DeviceMapImport.isSQLiteFamily(name)){
   ArrayAdapter<String> rows=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
     new String[]{"Растровый MBTiles","RMaps / Big Planet · масштаб 17 − z"});
   scheme.setAdapter(rows);
   scheme.setContentDescription("Формат SQLite-карты");
   chooser.setView(scheme);
  }
  chooser.setPositiveButton("Добавить как слой",(d,w)->importMap(before,map,name,image,imageName,legacy.isChecked(),true,scheme.getSelectedItemPosition()==1));
  if(!layerPick)chooser.setNeutralButton("Открыть отдельно",
    (d,w)->importMap(before,map,name,image,imageName,legacy.isChecked(),false,scheme.getSelectedItemPosition()==1));
  WorkspaceUi.showDialog(this,chooser);
 }
 private void importMap(MapCompositionSettings.Snapshot before,Uri map,String name,Uri image,String imageName,boolean legacy,boolean overlay,boolean alternateRows){
  importing=true;
  memoryStatus="Чтение карты…";
  showSection(2);
  worker.execute(()->{
   String error=null;
   DeviceMapImport.Installed installed=null;
   try{
    installed=DeviceMapImport.install(this,project,before,map,name,image,imageName,
      legacy?OziCalibration.Encoding.WINDOWS1251:OziCalibration.Encoding.UTF8,overlay,alternateRows,()->{
       if(disposed)throw new IOException("Импорт отменён");
      });
   }catch(Exception failure){error=failure.getMessage()==null?"Не удалось открыть выбранную карту":failure.getMessage();}
   final String failure=error;
   final DeviceMapImport.Installed result=installed;
   runOnUiThread(()->{
    if(disposed)return;
    importing=false;
    if(failure!=null){memoryError(failure);return;}
    finishMapSelection(result.layerId,result.bounds,overlay);
   });
  });
 }
 private void finishMapSelection(String id,double[] bounds,boolean overlay){
  setResult(RESULT_OK,new Intent().putExtra(RASTER_BOUNDS,bounds).putExtra(RASTER_OVERLAY,overlay)
    .putExtra(INSTALLED_LAYER,id));
  finish();
 }
 private void memoryError(String message){
  memoryStatus=message==null?"Не удалось открыть выбранную карту":message;
  showSection(2);
  WorkspaceUi.showDialog(this,new AlertDialog.Builder(this).setTitle("Не удалось открыть карту")
    .setMessage(memoryStatus).setPositiveButton("Закрыть",null));
 }
 private void render(){if(disposed)return;int y=Math.max(restoreY,scroll.getScrollY());restoreY=0;list.removeAllViews();boolean only=prefs.getBoolean("cached_only",false);String selected=OnlineMapSettings.prefs(this).getString("catalog","");int shown=0;
  for(String group:CatalogIndex.groups()){
   ArrayList<MapCatalog.Entry> entries=new ArrayList<>();for(MapCatalog.Entry e:CatalogIndex.entries(group)){long[] n=cache.get(e.key);if(!only||loading||(n!=null&&n[0]>0))entries.add(e);}if(entries.isEmpty())continue;shown+=entries.size();MapCatalog.Entry current=CatalogIndex.find(selected);boolean open=prefs.getBoolean("expanded_"+group,current!=null&&current.group.equals(group));
   LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);heading.setPadding(dp(12),dp(10),dp(12),dp(10));heading.setMinimumHeight(dp(62));TextView arrow=label(open?"⬆":"⬇",24,WorkspaceUi.MUTED);heading.addView(arrow,new LinearLayout.LayoutParams(dp(36),dp(44)));LinearLayout names=new LinearLayout(this);names.setOrientation(LinearLayout.VERTICAL);TextView title=label(group.toUpperCase(Locale.ROOT),18,-1);names.addView(title);if(open){TextView copyright=label(entries.get(0).source.attribution,12,MultiCam.SUB);copyright.setMaxLines(2);names.addView(copyright);}heading.addView(names,new LinearLayout.LayoutParams(0,-2,1));heading.setContentDescription(group);heading.setOnClickListener(v->{prefs.edit().putBoolean("expanded_"+group,!open).commit();render();});list.addView(heading);View line=new View(this);line.setBackgroundColor(WorkspaceUi.MUTED);list.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
   if(open)for(MapCatalog.Entry e:entries)card(e,selected.equals(e.key));
  }
  if(shown==0){TextView empty=label("В кеше пока нет сохранённых карт",17,-1);empty.setPadding(dp(20),dp(24),dp(20),dp(24));list.addView(empty);}if(!loading)state.setText(only?"Показаны карты с сохранёнными тайлами":"54 источника · 3 набора · только локальные сведения о кеше");scroll.post(()->{if(!disposed)scroll.scrollTo(0,y);});
 }
 private void card(final MapCatalog.Entry e,boolean selected){
  FrameLayout card=new FrameLayout(this);LinearLayout.LayoutParams outer=new LinearLayout.LayoutParams(-1,dp(76));outer.setMargins(dp(12),dp(6),dp(12),dp(8));list.addView(card,outer);Bitmap bitmap=previews.get(e.key);if(bitmap!=null){ImageView image=new ImageView(this);image.setImageBitmap(bitmap);image.setScaleType(ImageView.ScaleType.CENTER_CROP);card.addView(image,new FrameLayout.LayoutParams(-1,-1));}else card.setBackgroundColor(WorkspaceUi.PANEL);
  View veil=new View(this);veil.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0x121a2118,0xd91a2118}));card.addView(veil,new FrameLayout.LayoutParams(-1,-1));LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(4),dp(2),dp(4));card.addView(row,new FrameLayout.LayoutParams(-1,-1));LinearLayout text=new LinearLayout(this);text.setOrientation(LinearLayout.VERTICAL);text.setGravity(Gravity.END);TextView title=label((selected?"✓ ":"")+e.source.name,19,WorkspaceUi.TEXT);title.setGravity(Gravity.END);title.setMaxLines(2);text.addView(title);long[] n=cache.get(e.key);String cacheText=loading?"Кеш: проверка…":n==null?"Кеш: недоступен":n[0]==0?"Кеш: нет":String.format(Locale.US,"Кеш: %d тайлов · %.1f МиБ",n[0],n[1]/1048576.0);TextView detail=label(e.source.cacheOnly()?"Только кеш · "+cacheText:cacheText,12,WorkspaceUi.TEXT);detail.setGravity(Gravity.END);text.addView(detail);row.addView(text,new LinearLayout.LayoutParams(0,-2,1));text.setContentDescription(e.source.name);text.setOnClickListener(v->choose(e));card.setOnClickListener(v->choose(e));TextView more=icon("☰","Действия: "+e.source.name,()->actions(e));more.setTextColor(WorkspaceUi.TEXT);row.addView(more,new LinearLayout.LayoutParams(dp(48),dp(48)));
 }
 private void choose(MapCatalog.Entry e){if(!layerPick)OnlineMapSettings.select(this,e.key,project);setResult(RESULT_OK,new Intent().putExtra("catalog",e.key));finish();}
 private void returnAction(MapCatalog.Entry e,int action){if(layerPick){Toast.makeText(this,"Кеш и загрузка доступны в меню карты",Toast.LENGTH_SHORT).show();return;}if(e!=null)OnlineMapSettings.select(this,e.key,project);setResult(RESULT_OK,new Intent().putExtra(RESULT_ACTION,action));finish();}
 private void menu(){String[] choices={"Кеш и загрузка","Развернуть все группы","Свернуть все группы",prefs.getBoolean("cached_only",false)?"Показать все карты":"Показать только карты с кешем"};new AlertDialog.Builder(this).setTitle("Онлайн-карты").setItems(choices,(d,w)->{if(w==0)returnAction(null,ACTION_SETTINGS);else if(w==3){prefs.edit().putBoolean("cached_only",!prefs.getBoolean("cached_only",false)).commit();render();}else{SharedPreferences.Editor edit=prefs.edit();for(String g:CatalogIndex.groups())edit.putBoolean("expanded_"+g,w==1);edit.commit();render();}}).setNegativeButton("Закрыть",null).show();}
 private void layerFont(View view){if(view instanceof TextView)((TextView)view).setTypeface(WorkspaceUi.font(this));if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++)layerFont(((ViewGroup)view).getChildAt(i));}
 private void layerDialog(AlertDialog dialog){dialog.setOnShowListener(v->{layerFont(dialog.getWindow().getDecorView());dialog.getWindow().getDecorView().post(()->layerFont(dialog.getWindow().getDecorView()));});dialog.show();}
 private void layerActions(MapCatalog.Entry e){layerDialog(new AlertDialog.Builder(this).setTitle(e.source.name).setItems(new String[]{"Добавить как слой","Сведения об источнике"},(d,w)->{if(w==0)choose(e);else layerDialog(new AlertDialog.Builder(this).setTitle(e.source.name).setMessage(e.source.attribution+(e.source.cacheOnly()?"\nПоставщик завершил онлайн-доступ. Доступен сохранённый кеш.":"")+"\nМасштабы: "+e.source.minZoom+"–"+e.source.maxZoom+"\nСлоёв: "+e.source.leafs().length).setPositiveButton("Закрыть",null).create());}).setNegativeButton("Отмена",null).create());}
 private void actions(MapCatalog.Entry e){
  if(layerPick){layerActions(e);return;}
  if(availableMaps){
   String[] names={"Показать","Добавить как слой","Детали","Очистить кэш","Кеш и загрузка","Экспорт кеша MBTiles"};
   layerDialog(new AlertDialog.Builder(this).setTitle(e.source.name).setItems(names,(dialog,choice)->{
    switch(choice){
     case 0:choose(e);break;
     case 1:addOnlineLayer(e);break;
     case 2:sourceDetails(e,"Детали");break;
     case 3:confirmClear(e);break;
     case 4:returnAction(e,ACTION_SETTINGS);break;
     case 5:returnAction(e,ACTION_EXPORT);break;
    }
   }).setNegativeButton("Отмена",null).create());
   return;
  }
  String[] names={"Открыть карту","Кеш и загрузка","Экспорт кеша MBTiles","Сведения об источнике","Очистить кэш"};
  new AlertDialog.Builder(this).setTitle(e.source.name).setItems(names,(dialog,choice)->{
   switch(choice){
    case 0:choose(e);break;
    case 1:returnAction(e,ACTION_SETTINGS);break;
    case 2:returnAction(e,ACTION_EXPORT);break;
    case 3:sourceDetails(e,e.source.name);break;
    case 4:confirmClear(e);break;
   }
  }).setNegativeButton("Закрыть",null).show();
 }
 private void sourceDetails(MapCatalog.Entry entry,String title){
  layerDialog(new AlertDialog.Builder(this).setTitle(title).setMessage(entry.source.attribution
    +(entry.source.cacheOnly()?"\nПоставщик завершил онлайн-доступ. Доступен сохранённый кеш.":"")
    +"\nМасштабы: "+entry.source.minZoom+"–"+entry.source.maxZoom+"\nСлоёв: "+entry.source.leafs().length)
    .setPositiveButton("Закрыть",null).create());
 }
 private void addOnlineLayer(MapCatalog.Entry entry){
  try{
   MapCompositionSettings.Snapshot before=MapCompositionSettings.load(this,project);
   MapComposition.Layer layer=MapComposition.Layer.catalog(entry.key);
   MapComposition next=MapCompositionSettings.displayed(this,before).add(layer);
   MapCompositionSettings.save(this,project,before,next,true);
   OnlineMapSettings.enableForFirstLayer(this);
   setResult(RESULT_OK,new Intent().putExtra(INSTALLED_LAYER,layer.id));
   finish();
  }catch(IOException|IllegalArgumentException failure){
   WorkspaceUi.showDialog(this,new AlertDialog.Builder(this).setMessage(failure.getMessage())
     .setPositiveButton("Закрыть",null));
  }
 }
 private void confirmClear(MapCatalog.Entry e){new AlertDialog.Builder(this).setTitle("Очистить кэш?").setMessage("Удалить все сохранённые данные этой карты?\n\n«"+e.source.name+"». Общие слои используются и другими наборами. Объекты, вложения и импортированные карты сохранятся.").setPositiveButton("Очистить",(d,w)->{state.setText("Очистка кеша…");worker.execute(()->{String error=null;try{for(TileSource leaf:e.source.leafs()){if(disposed)return;try(OnlineTiles tiles=new OnlineTiles(this,leaf)){tiles.clear();}}}catch(Exception failure){error=failure.getMessage();}final String message=error;runOnUiThread(()->{if(disposed)return;if(message!=null)new AlertDialog.Builder(this).setMessage("Не удалось очистить кеш: "+message).setPositiveButton("Закрыть",null).show();scan();});});}).setNegativeButton("Отмена",null).show();}
 private void scan(){final int revision=++generation;loading=true;worker.execute(()->{Map<String,long[]> values=new HashMap<>(),leaves=new HashMap<>();for(MapCatalog.Entry e:MapCatalog.entries()){if(disposed)return;long[] total=new long[2];boolean valid=true;for(TileSource leaf:e.source.leafs()){long[] n;if(leaves.containsKey(leaf.id))n=leaves.get(leaf.id);else{n=readStats(leaf);leaves.put(leaf.id,n);}if(n==null){valid=false;break;}total[0]+=n[0];total[1]+=n[1];}values.put(e.key,valid?total:null);}runOnUiThread(()->{if(disposed||revision!=generation)return;cache.clear();cache.putAll(values);loading=false;render();});});}
 private long[] readStats(TileSource source){File file;try{file=new File(TileCacheDirectory.directory(this),source.id+".mbtiles");}catch(IOException unavailable){return new long[]{0,0};}if(!file.exists())return new long[]{0,0};try(SQLiteDatabase db=SQLiteDatabase.openDatabase(file.getAbsolutePath(),null,SQLiteDatabase.OPEN_READONLY);Cursor c=db.rawQuery("SELECT count(*),coalesce(sum(length(tile_data)),0) FROM tiles",null)){if(c.moveToFirst())return new long[]{c.getLong(0),c.getLong(1)};}catch(Exception ignored){}return null;}
 protected void onSaveInstanceState(Bundle out){out.putInt("section",section);out.putInt("scroll",scroll.getScrollY());super.onSaveInstanceState(out);}
 @Override public void onBackPressed(){if(section==1&&demCatalog!=null&&demCatalog.back())return;super.onBackPressed();}
 protected void onDestroy(){disposed=true;if(demCatalog!=null)demCatalog.close();worker.shutdown();super.onDestroy();}
}
