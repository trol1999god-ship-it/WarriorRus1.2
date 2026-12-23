package org.rabochaya.maptests;
import android.app.*;import android.content.*;import android.database.sqlite.SQLiteDatabase;import android.graphics.*;import android.net.Uri;import android.os.Bundle;import android.view.accessibility.AccessibilityNodeInfo;import android.widget.TextView;import java.io.*;import java.lang.reflect.*;import java.security.MessageDigest;import java.util.*;
import android.view.View;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
/** Disposable emulator tests. Reflection targets actual installed production classes. */
public final class MapAndroidChecks extends Instrumentation {
 Bundle args;int checks;Class<?> codec,storeClass,tilesClass;Activity activity;long project;
 static final String XML="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><name>QA_MAP_PROJECT</name><Placemark id='qa_point'><name>QA_MAP_POINT</name><description>QA_PRIVATE_NOTE</description><Point><coordinates>10,10</coordinates></Point></Placemark><Placemark><name>QA_MAP_ROUTE</name><LineString><coordinates>-10,0 10,10</coordinates></LineString></Placemark><Placemark><name>QA_MAP_AREA</name><Polygon><outerBoundaryIs><LinearRing><coordinates>-5,-5 5,-5 5,5 -5,-5</coordinates></LinearRing></outerBoundaryIs></Polygon></Placemark></Document></kml>";
 public void onCreate(Bundle a){super.onCreate(a);args=a;start();}
 void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;}
 Object call(Object object,String name,Class<?>[] types,Object...values)throws Exception{return object.getClass().getMethod(name,types).invoke(object,values);}
 public void onStart(){Bundle b=new Bundle();try{ClassLoader cl=getTargetContext().getClassLoader();codec=Class.forName("org.rabochaya.projects.KmlProject",true,cl);storeClass=Class.forName("org.rabochaya.projects.ProjectStore",true,cl);tilesClass=Class.forName("org.rabochaya.projects.OfflineTiles",true,cl);String mode=args.getString("mode","flow");Bundle status=new Bundle();status.putString("stream","START "+mode+"\n");sendStatus(0,status);if(mode.equals("acceptance")||mode.equals("acceptance-resume"))new AcceptanceChecks(this).run(mode.endsWith("resume"));else if(mode.equals("markerlifecycle"))new MarkerLifecycleChecks(this).run();else if(mode.equals("iconlibrary"))new MarkerLifecycleChecks(this).iconLibrary();else if(mode.equals("ozf2"))new OziChecks(this).ozf2();else if(mode.equals("ozidata"))oziObjects();else if(mode.equals("markerlifecyclereopen"))new MarkerLifecycleChecks(this).reopen();else if(mode.equals("mapfavorites"))mapFavorites();else if(mode.equals("pgdmap"))pgdMap();else if(mode.equals("localmarks"))localMarksStorage();else if(mode.equals("kmzwriteback"))waypointExportFlow(true);else if(mode.equals("fieldfeedback")){fieldFeedback();viewportAndTerrain();}else if(mode.equals("ldksave"))ldkSaveWithFiles();else if(mode.equals("openwith"))openWith();else if(mode.equals("displayfeedback"))displayFeedback();else if(mode.equals("rasterstability"))rasterStability();else if(mode.equals("maptargetmenu")){mapTargetMenu();viewportAndTerrain();}else if(mode.equals("mapapplywarning"))new CompositionPresetChecks(this,new MapLayersChecks(this)).applyWarning();else if(mode.equals("maplayers")||mode.equals("maplayersreopen"))new MapLayersChecks(this).run(mode.endsWith("reopen"));else if(mode.equals("geometrycloseconfirm"))new GeometryCloseConfirmationChecks(this).run();else if(mode.equals("mappartconfirm"))new MapPartConfirmationChecks(this).run();else if(mode.equals("mapundorotation"))new MapUndoRotationChecks(this).run();else if(mode.equals("mapholeconfirm"))new MapHoleConfirmationChecks(this).run();else if(mode.equals("mapvertexconfirm"))new MapVertexConfirmationChecks(this).run();else if(mode.equals("geometrynewholeguards"))new NewHoleIntentChecks(this).run(true);else if(mode.equals("geometrynewhole"))new NewHoleIntentChecks(this).run(false);else if(mode.equals("vertexinsertion"))new VertexInsertionChecks(this).run();else if(mode.equals("geometryvertexconfirm"))new GeometryConfirmationChecks(this).run(false);else if(mode.equals("geometryholeconfirm"))new GeometryConfirmationChecks(this).run(true);else if(mode.equals("vertexscroll"))new VertexScrollChecks(this).run();else if(mode.equals("vertexrotation"))new VertexRotationChecks(this).run();else if(mode.equals("managerchooser"))new ManagerChooserChecks(this).run();else if(mode.equals("managerpasteconfirm"))new ManagerConfirmationChecks(this).run(true);else if(mode.equals("managerconfirm"))new ManagerConfirmationChecks(this).run(false);else if(mode.equals("managermove"))new ManagerMoveChecks(this).run();else if(mode.equals("managerforms"))new ManagerFormChecks(this).run();else if(mode.equals("managerrotation"))new ManagerRotationChecks(this).run();else if(mode.equals("managervisual"))new ManagerVisualChecks(this).run();else if(mode.equals("managercontext"))managerContext();else if(mode.equals("managercontextreopen"))managerContextReopen();else if(mode.equals("managerdescription"))managerDescription();else if(mode.equals("managerdescriptionreopen"))managerDescriptionReopen();else if(mode.equals("managerdates"))managerDates();else if(mode.equals("managerdatesreopen"))managerDatesReopen();else if(mode.equals("managervisibility"))managerVisibility();else if(mode.equals("managervisibilityreopen"))managerVisibilityReopen();else if(mode.equals("mapmenugroups"))mapMenuGroups();else if(mode.equals("mapscreenoptions"))mapScreenOptions();else if(mode.equals("mapsettingsoverview"))mapSettingsOverview();else if(mode.equals("mainmapmenu"))mainMapMenu();else if(mode.equals("explorerpaths"))explorerPaths();else if(mode.equals("explorerpanes"))explorerPanes();else if(mode.equals("managerfilters"))managerFilters();else if(mode.equals("managerfiltersreopen"))managerFiltersReopen();else if(mode.equals("objectformats"))formatsBeforeRestart();else if(mode.equals("objectformatsreopen"))formatsAfterRestart();else if(mode.equals("clipboard"))clipboardScreen();else if(mode.equals("clipboardreopen"))clipboardReopen();else if(mode.equals("objectmanager"))objectManager();else if(mode.equals("objectmanagerreopen"))objectManagerReopen();else if(mode.equals("geometrymap"))geometryMapScreen();else if(mode.equals("geometrymapreopen"))geometryMapReopen();else if(mode.equals("geometryedit"))geometryScreen();else if(mode.equals("geometrysplit"))geometrySplit();else if(mode.equals("gridstyle"))gridStyle();else if(mode.equals("mapcompass"))mapCompassSettings();else if(mode.equals("barometer"))barometerSettings();else if(mode.equals("displayunits"))displayUnits();else if(mode.equals("northreference"))northReference();else if(mode.equals("mapappearance"))mapAppearance();else if(mode.equals("maptwist"))mapTwist();else if(mode.equals("tiledetail"))tileDetail();else if(mode.equals("mapsnapshot"))mapSnapshot();else if(mode.equals("mappanel"))mapLayersPanel();else if(mode.equals("mapmarkspanel"))mapMarksPanel();else if(mode.equals("routestroke"))new RouteStrokeChecks(this).run();else if(mode.equals("kmlexplorer"))kmlExplorer();else if(mode.equals("geometryungroup"))geometryUngroup();else if(mode.equals("coordinates"))coordinateScreen();else if(mode.equals("catalogscreen"))catalogScreen();else if(mode.equals("demcatalog"))new DemCatalogChecks(this).run();else if(mode.equals("tilearchives"))new RasterTileImportChecks(this).run();else if(mode.equals("independence"))independence();else if(mode.equals("offlineformats"))offlineFormats();else if(mode.equals("svg"))new SvgChecks(this).run();else if(mode.equals("cacheexport"))cacheExport();else if(mode.equals("cachewrites"))cacheWrites();else if(mode.equals("binary"))binary();else if(mode.equals("liveproxy"))liveProxy();else if(mode.equals("live"))live();else if(mode.equals("catalog"))catalog();else if(mode.equals("online"))online();else if(mode.equals("onlinereopen"))onlineReopen();else if(mode.equals("launcher"))launcher();else if(mode.equals("flow"))flow();else if(mode.equals("editor"))editor();else if(mode.equals("stale"))stale();else if(mode.equals("videoprobe"))videoProbe();else if(mode.equals("drawing"))drawing();else if(mode.equals("drawingreopen"))drawingReopen();else if(mode.equals("media"))media();else if(mode.equals("mediareopen"))mediaReopen();else if(mode.equals("mediadelete"))mediaDelete();else if(mode.equals("reopen"))reopen();else if(mode.equals("delete"))delete();else throw new AssertionError("mode");capture(mode);b.putString("stream","PASS "+mode+": "+checks+" assertions\n");finish(Activity.RESULT_OK,b);}catch(Throwable t){StringWriter sw=new StringWriter();t.printStackTrace(new PrintWriter(sw));b.putString("stream","FAIL\n"+sw);finish(Activity.RESULT_CANCELED,b);}}
 AccessibilityNodeInfo find(AccessibilityNodeInfo n,String text,boolean exact){if(n==null)return null;CharSequence s=n.getText();if(UiText.matches(s,n.getClassName(),text,exact,Locale.getDefault()))return n;for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo r=find(n.getChild(i),text,exact);if(r!=null)return r;}return null;}
 AccessibilityNodeInfo waitText(String text)throws Exception{long end=System.currentTimeMillis()+45000;while(System.currentTimeMillis()<end){AccessibilityNodeInfo n=find(getUiAutomation().getRootInActiveWindow(),text,false);if(n!=null)return n;Thread.sleep(250);}reportActiveWindow(text);try{capture("missing-text");}catch(Exception ignored){}throw new AssertionError("UI missing "+text);}
 String diagnosticText(CharSequence text){if(text==null)return "null";String value=text.toString();return value.length()>200?value.substring(0,200)+"…":value;}
 void appendNodeState(AccessibilityNodeInfo node,StringBuilder text,int[] remaining){
  if(node==null||remaining[0]--<=0)return;
  text.append("\nclass=").append(node.getClassName()).append(" text=").append(diagnosticText(node.getText())).append(" description=").append(diagnosticText(node.getContentDescription())).append(" window=").append(node.getWindowId()).append(" focused=").append(node.isFocused()).append(" visible=").append(node.isVisibleToUser());
  for(int i=0;i<node.getChildCount()&&remaining[0]>0;i++)appendNodeState(node.getChild(i),text,remaining);
 }
 void reportActiveWindow(String expected){
  try{AccessibilityNodeInfo root=getUiAutomation().getRootInActiveWindow();StringBuilder text=new StringBuilder("UI_TIMEOUT expected=").append(diagnosticText(expected)).append(" rootClass=").append(root==null?null:root.getClassName());
   appendNodeState(root,text,new int[]{80});Bundle status=new Bundle();status.putString("stream",text+"\n");sendStatus(0,status);
  }catch(Exception e){Bundle status=new Bundle();status.putString("stream","UI_TIMEOUT diagnostics failed: "+e+"\n");sendStatus(0,status);}
 }
 boolean scrollNode(AccessibilityNodeInfo n,int action){if(n==null)return false;for(int i=0;i<n.getChildCount();i++)if(scrollNode(n.getChild(i),action))return true;return n.isScrollable()&&n.performAction(action);}
 boolean visibleText(String text){AccessibilityNodeInfo node=find(getUiAutomation().getRootInActiveWindow(),text,false);return node!=null&&node.isVisibleToUser();}
 void click(String text)throws Exception{if(find(getUiAutomation().getRootInActiveWindow(),text,false)==null){AccessibilityNodeInfo icon=findDescription(getUiAutomation().getRootInActiveWindow(),text);if(icon!=null){clickDescription(text);return;}if(text.equals("Создать")||text.equals("Все объекты")){
 if(!visibleText("Все метки"))clickDescription("Метки");
 click("Опции");
}else if(text.equals("Подложка")||text.equals("Кеш / онлайн")){
 if(!visibleText("Доступные карты"))clickDescription("Карты");
 click("Опции");
}else if(text.equals("Компас"))clickDescription("Ориентирование");else if(text.equals("К списку")){clickDescription("Меню");text="Выход";}}for(int i=0;i<16&&!visibleText(text);i++){if(!scrollNode(getUiAutomation().getRootInActiveWindow(),i<8?AccessibilityNodeInfo.ACTION_SCROLL_FORWARD:AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))break;Thread.sleep(300);}AccessibilityNodeInfo n=waitText(text),exact=find(getUiAutomation().getRootInActiveWindow(),text,true);if(exact!=null)n=exact;boolean accepted=false;for(int attempt=0;attempt<12;attempt++){if(n!=null&&n.refresh()&&n.isEnabled()&&n.isVisibleToUser()&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK)){accepted=true;break;}waitForIdleSync();Thread.sleep(150);AccessibilityNodeInfo root=getUiAutomation().getRootInActiveWindow();n=find(root,text,true);if(n==null)n=find(root,text,false);}if(!accepted)capture("click-failure");check(accepted,"click "+text);Thread.sleep(600);}
 File fixture()throws Exception{File f=new File(getTargetContext().getFilesDir(),"qa_map.kml");try(FileOutputStream out=new FileOutputStream(f)){out.write(XML.getBytes("UTF-8"));}return f;}
 File tiles(String name,boolean index,boolean raster)throws Exception{
  File f=new File(getTargetContext().getFilesDir(),name);if(f.exists())f.delete();SQLiteDatabase db=SQLiteDatabase.openOrCreateDatabase(f,null);db.execSQL("CREATE TABLE tiles(zoom_level INTEGER,tile_column INTEGER,tile_row INTEGER,tile_data BLOB)");if(index)db.execSQL("CREATE UNIQUE INDEX tile_index ON tiles(zoom_level,tile_column,tile_row)");db.beginTransaction();
  try {for(int x=0;x<4;x++)for(int tms=0;tms<4;tms++){Bitmap image=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(image);c.drawColor(Color.rgb(40+x*35,50+(3-tms)*35,90));Paint p=new Paint();p.setColor(Color.WHITE);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawRect(1,1,255,255,p);p.setTextSize(22);p.setStyle(Paint.Style.FILL);c.drawText("z2 x"+x+" y"+(3-tms),20,40,p);ByteArrayOutputStream out=new ByteArrayOutputStream();image.compress(Bitmap.CompressFormat.PNG,100,out);image.recycle();ContentValues row=new ContentValues();row.put("zoom_level",2);row.put("tile_column",x);row.put("tile_row",tms);row.put("tile_data",raster?out.toByteArray():new byte[]{1,2,3});db.insertOrThrow("tiles",null,row);}db.setTransactionSuccessful();}finally{db.endTransaction();db.close();}return f;
 }
 void reject(File f,String name)throws Exception{boolean rejected=false;try{Object source=tilesClass.getConstructor(File.class).newInstance(f);call(source,"close",new Class[]{});}catch(InvocationTargetException e){rejected=e.getCause() instanceof IOException;}check(rejected,name);}
 void result(final File file)throws Exception{final Method m=activity.getClass().getDeclaredMethod("onActivityResult",int.class,int.class,Intent.class);m.setAccessible(true);runOnMainSync(new Runnable(){public void run(){try{m.invoke(activity,4301,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(file)));}catch(Exception e){throw new RuntimeException(e);}}});}
 byte[] hash(File f)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}return d.digest();}
 Object map()throws Exception{Field f=activity.getClass().getDeclaredField("map");f.setAccessible(true);return f.get(activity);}
 void setViewport(final double x,final double y,final double z)throws Exception{runOnMainSync(new Runnable(){public void run(){try{call(map(),"restore",new Class[]{double.class,double.class,double.class},x,y,z);}catch(Exception e){throw new RuntimeException(e);}}});}
 void flow()throws Exception{
  File good=tiles("qa_valid.mbtiles",true,true);Object src=tilesClass.getConstructor(File.class).newInstance(good);Bitmap north=(Bitmap)call(src,"tile",new Class[]{int.class,int.class,int.class},2,0,0);Bitmap south=(Bitmap)call(src,"tile",new Class[]{int.class,int.class,int.class},2,0,3);
  check(north!=null&&north.getWidth()==256,"north raster decoded");check(Color.green(north.getPixel(128,128))<Color.green(south.getPixel(128,128)),"TMS row inversion north/south");north.recycle();south.recycle();call(src,"close",new Class[]{});
  File sparse=tiles("qa_sparse.mbtiles",true,true);SQLiteDatabase extra=SQLiteDatabase.openDatabase(sparse.getAbsolutePath(),null,0);extra.execSQL("INSERT INTO tiles SELECT 4,0,0,tile_data FROM tiles LIMIT 1");extra.close();Object sparseReader=tilesClass.getConstructor(File.class).newInstance(sparse);check(((Integer)call(sparseReader,"zoomFor",new Class[]{int.class},3))==2,"missing zoom level uses available overview");call(sparseReader,"close",new Class[]{});
  File xyz=tiles("qa_xyz.mbtiles",true,true);extra=SQLiteDatabase.openDatabase(xyz.getAbsolutePath(),null,0);extra.execSQL("CREATE TABLE metadata(name TEXT,value TEXT)");extra.execSQL("INSERT INTO metadata VALUES('scheme','xyz')");extra.close();Object xyzReader=tilesClass.getConstructor(File.class).newInstance(xyz);Bitmap xyzNorth=(Bitmap)call(xyzReader,"tile",new Class[]{int.class,int.class,int.class},2,0,0);check(Color.green(xyzNorth.getPixel(128,128))>120,"explicit XYZ reads row zero without TMS inversion");xyzNorth.recycle();call(xyzReader,"close",new Class[]{});
  reject(tiles("qa_noindex.mbtiles",false,true),"missing index rejected");reject(tiles("qa_vector.mbtiles",true,false),"non-raster data rejected");
  Intent i=new Intent(Intent.ACTION_VIEW);i.setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.ProjectsActivity");i.setDataAndType(Uri.fromFile(fixture()),"application/vnd.google-earth.kml+xml");i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivitySync(i);waitText("QA_MAP_POINT");
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());List rows=(List)call(store,"list",new Class[]{});project=rows.get(0).getClass().getField("id").getLong(rows.get(0));call(store,"close",new Class[]{});getTargetContext().getSharedPreferences("qa_maptests",0).edit().putLong("project",project).commit();
  ActivityMonitor monitor=addMonitor("org.rabochaya.projects.LocalMapActivity",null,false);click("Карта");activity=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(activity!=null,"manager map button opens owned map activity");stableMainMap();
  result(good);stableMainMap();Thread.sleep(2500);File copy=new File(getTargetContext().getFilesDir(),"local_basemap_"+project+".mbtiles");check(copy.isFile(),"private basemap copy exists");check(Arrays.equals(hash(good),hash(copy)),"copied basemap matches source");waitMapFeatureCount(3);
  byte[] before=hash(copy);result(new File(getTargetContext().getFilesDir(),"qa_vector.mbtiles"));waitText("Карта не заменена");check(Arrays.equals(before,hash(copy)),"invalid replacement preserves previous basemap");
  setViewport(.5,.5,3);Thread.sleep(1500);check(waitText("WGS 84: 0.000000, 0.000000")!=null,"center coordinates match viewport");
  click("+");double[] v=(double[])call(map(),"viewport",new Class[]{});check(Math.abs(v[2]-4)<1e-6,"zoom button updates viewport");click("−");
  final int[] location=new int[2];runOnMainSync(new Runnable(){public void run(){try{((android.view.View)map()).getLocationOnScreen(location);}catch(Exception e){throw new RuntimeException(e);}}});
  final List<double[]> delivered=Collections.synchronizedList(new ArrayList<double[]>());runOnMainSync(new Runnable(){public void run(){try{((android.view.View)map()).setOnTouchListener(new android.view.View.OnTouchListener(){public boolean onTouch(android.view.View v,android.view.MotionEvent e){delivered.add(new double[]{e.getActionMasked(),e.getX(),e.getY(),e.getRawX(),e.getEventTime()});return false;}});}catch(Exception e){throw new RuntimeException(e);}}});
  double[] beforePan=(double[])call(map(),"viewport",new Class[]{});long at=android.os.SystemClock.uptimeMillis();float sx=location[0]+200,sy=location[1]+200;
  sendPointerSync(android.view.MotionEvent.obtain(at,at,android.view.MotionEvent.ACTION_DOWN,sx,sy,0));sendPointerSync(android.view.MotionEvent.obtain(at,at+80,android.view.MotionEvent.ACTION_MOVE,sx+100,sy,0));sendPointerSync(android.view.MotionEvent.obtain(at,at+120,android.view.MotionEvent.ACTION_UP,sx+100,sy,0));Thread.sleep(700);waitForIdleSync();
  double[] afterPan=(double[])call(map(),"viewport",new Class[]{});StringBuilder trace=new StringBuilder();double startX=Double.NaN,endX=Double.NaN;synchronized(delivered){for(double[] e:delivered){trace.append(Arrays.toString(e));if(e[0]==0)startX=e[1];if(e[0]==1)endX=e[1];}}Bundle diagnostic=new Bundle();diagnostic.putString("stream","PAN before="+Arrays.toString(beforePan)+" after="+Arrays.toString(afterPan)+" delivered="+trace+"\n");sendStatus(0,diagnostic);check(!Double.isNaN(startX)&&!Double.isNaN(endX),"gesture DOWN and UP delivered");boolean panMatches=Math.abs((beforePan[0]-afterPan[0])-(endX-startX)/2048)<.00001;if(!panMatches)capture("pan_failure");check(panMatches,"finger pan follows actual delivered motion");
  runOnMainSync(new Runnable(){public void run(){try{final android.view.View w=(android.view.View)map();w.setOnTouchListener(null);call(w,"restore",new Class[]{double.class,double.class,double.class},.5,.5,3.0);long t=android.os.SystemClock.uptimeMillis();int[] actions={0,2,1};float[] xs={200,310,300};for(int k=0;k<3;k++){android.view.MotionEvent e=android.view.MotionEvent.obtain(t,t+k*50,actions[k],xs[k],200,0);e.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);w.dispatchTouchEvent(e);e.recycle();}}catch(Exception e){throw new RuntimeException(e);}}});double[] finalPan=(double[])call(map(),"viewport",new Class[]{});check(Math.abs((.5-finalPan[0])-100.0/2048)<.00001,"final UP coordinate corrects last MOVE prediction");
  setViewport(.5,.5,3);Thread.sleep(700);
  // Match exact projected marker pixel against rendered scene, away from the center focus dot.
  final Object view=map();final Bitmap[] scene=new Bitmap[1];runOnMainSync(new Runnable(){public void run(){android.view.View w=(android.view.View)view;scene[0]=Bitmap.createBitmap(w.getWidth(),w.getHeight(),Bitmap.Config.ARGB_8888);w.draw(new Canvas(scene[0]));}});
  int px=(int)(scene[0].getWidth()/2.0+10.0/360*2048),py=(int)(scene[0].getHeight()/2.0+(0.5-Math.log(Math.tan(Math.PI/4+Math.toRadians(10)/2))/(2*Math.PI)-.5)*2048);
  int color=scene[0].getPixel(px,py);check(Color.red(color)>180&&Color.green(color)>120,"marker aligns with Web Mercator basemap coordinates");scene[0].recycle();
  tapLocal(px,py);
  clickDescription("Открыть карточку · QA_MAP_POINT");
  waitText("МЕСТОПОЛОЖЕНИЕ");
  check(!visibleText("Дата"),"a point without creation metadata has no invented date");
  clickDescription("Детали");
  check(waitText("QA_PRIVATE_NOTE")!=null,"point card opens the local description");
  click("Закрыть");
  setViewport((10+180)/360.0,.5,4);Thread.sleep(600);
  SharedPreferences saved=activity.getPreferences(0);check(saved.getFloat("view_"+project+"_z",-1)==4,"viewport committed after interaction before Activity pause");
 }
 void inputs(final String... values)throws Exception{
  // Dismissed spinner/error popup windows may remain last in mViews during animation.
  // Wait for the actual focused form; never throw an assertion on the app's UI thread.
  long end=System.currentTimeMillis()+10000;final int[] count={-1};final boolean[] written={false};int retries=0;
  while(System.currentTimeMillis()<end){
   runOnMainSync(new Runnable(){public void run(){android.view.View root=activeDialogRoot();List<android.widget.EditText> fields=new ArrayList<>();collectInputs(root,fields);count[0]=fields.size();if(root.hasWindowFocus()&&count[0]==values.length){for(int i=0;i<values.length;i++)fields.get(i).setText(values[i]);written[0]=true;}}});
   if(written[0]){if(retries>0){Bundle message=new Bundle();message.putString("stream","INPUT_WAIT resolved after "+retries+" retries\n");sendStatus(0,message);}return;}
   retries++;Thread.sleep(100);waitForIdleSync();
  }
  capture("input_failure");throw new AssertionError("Expected focused form with "+values.length+" fields, found "+count[0]);
 }
 android.view.View activeDialogRoot(){try{Class<?> global=Class.forName("android.view.WindowManagerGlobal");Object instance=global.getMethod("getInstance").invoke(null);Field f=global.getDeclaredField("mViews");f.setAccessible(true);List views=(List)f.get(instance);for(int i=views.size()-1;i>=0;i--){android.view.View root=(android.view.View)views.get(i);if(root.isShown()&&root.hasWindowFocus())return root;}return views.isEmpty()?null:(android.view.View)views.get(views.size()-1);}catch(Exception e){throw new RuntimeException(e);}}
 void collectInputs(android.view.View v,List<android.widget.EditText> fields){if(v instanceof android.widget.EditText)fields.add((android.widget.EditText)v);if(v instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)v;for(int i=0;i<group.getChildCount();i++)collectInputs(group.getChildAt(i),fields);}}
 Object projectDocument()throws Exception{Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());try{return call(store,"load",new Class[]{long.class},project);}finally{call(store,"close",new Class[]{});}}
 List features()throws Exception{return (List)call(projectDocument(),"features",new Class[]{boolean.class},false);}
 Object feature(String name)throws Exception{for(Object f:features())if(name.equals(f.getClass().getField("name").get(f)))return f;throw new AssertionError("Missing "+name);}
 void geometryReady()throws Exception{long end=System.currentTimeMillis()+45000;final boolean[] ready={false};while(System.currentTimeMillis()<end){runOnMainSync(new Runnable(){public void run(){try{Field busy=activity.getClass().getDeclaredField("busy");busy.setAccessible(true);ready[0]=!busy.getBoolean(activity);}catch(Exception e){throw new RuntimeException(e);}}});if(ready[0])return;Thread.sleep(100);}throw new AssertionError("geometry editor never ready");}
 String geometryInput()throws Exception{final String[] value=new String[1];runOnMainSync(new Runnable(){public void run(){List<android.widget.EditText> fields=new ArrayList<>();collectInputs(activity.getWindow().getDecorView(),fields);if(fields.size()!=1)throw new AssertionError("geometry input field");value[0]=fields.get(0).getText().toString();}});return value[0];}
 String kmlCoordinate(Object document,String id)throws Exception{org.w3c.dom.Element root=(org.w3c.dom.Element)call(document,"root",new Class[]{});org.w3c.dom.NodeList nodes=root.getElementsByTagNameNS("*","*");for(int i=0;i<nodes.getLength();i++){org.w3c.dom.Element e=(org.w3c.dom.Element)nodes.item(i);if(id.equals(e.getAttribute("id"))){org.w3c.dom.NodeList coordinates=e.getElementsByTagNameNS("*","coordinates");if(coordinates.getLength()!=1)throw new AssertionError("Expected exactly one coordinates element in "+id);return coordinates.item(0).getTextContent();}}throw new AssertionError("Missing geometry DOM id "+id);}
 void openManagerFolder(final String title)throws Exception{
  final boolean[] found={false};runOnMainSync(new Runnable(){public void run(){found[0]=openFolderRow(activity.getWindow().getDecorView(),title);}});check(found[0],"open folder row "+title);Thread.sleep(300);
 }
 boolean openFolderRow(android.view.View view,String title){
  if(view instanceof android.widget.CheckBox&&((android.widget.CheckBox)view).getText().toString().startsWith(title+"\n")){
   android.view.ViewGroup row=(android.view.ViewGroup)view.getParent();for(int i=0;i<row.getChildCount();i++)if(row.getChildAt(i) instanceof android.widget.Button&&"Открыть".contentEquals(((android.widget.Button)row.getChildAt(i)).getText())){row.getChildAt(i).performClick();return true;}
  }
  if(view instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)view;for(int i=0;i<g.getChildCount();i++)if(openFolderRow(g.getChildAt(i),title))return true;}return false;
 }
 String treeToken(Object doc)throws Exception{return (String)staticCall("ObjectTree","token",new Class[]{org.w3c.dom.Element.class},call(doc,"root",new Class[]{}));}
 void managerAction(String label)throws Exception{click("Действия");click(label);}
 void classicManagerChecks()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;Activity classic=null;
  android.content.SharedPreferences prefs=context.getSharedPreferences("org.rabochaya.projects.ProjectsActivity",0);
  String href="attachments/keep.jpg";
  try{
   String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Folder id='classic'><name>QA_CLASSIC_FOLDER</name></Folder></Document></kml>";
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));
   assets(doc).put(href,new byte[]{1,2,3});
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_CLASSIC_PROJECT");
   prefs.edit().putLong("project",id).putString("folder","").commit();
   classic=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ProjectsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   waitText("QA_CLASSIC_FOLDER");click("+ Группа");inputs("QA_CLASSIC_STALE");
   doc=call(store,"load",new Class[]{long.class},id);
   staticCall("ObjectTree","rename",new Class[]{org.w3c.dom.Element.class,String.class,String.class,String.class},call(doc,"root",new Class[]{}),"0",treeToken(doc),"QA_CLASSIC_EXTERNAL");
   staticCall("ProjectWrites","savePreservingAssets",new Class[]{storeClass,long.class,codec},store,id,doc);
   String newer=treeToken(call(store,"load",new Class[]{long.class},id));
   click("Создать");waitText("QA_CLASSIC_EXTERNAL");
   check(newer.equals(treeToken(call(store,"load",new Class[]{long.class},id))),"stale classic edit keeps the other manager's write");
   click("+ Группа");inputs("QA_CLASSIC_SAVED");
   doc=call(store,"load",new Class[]{long.class},id);assets(doc).put(href,new byte[]{3,2,1});
   staticCall("ProjectWrites","savePreservingAssets",new Class[]{storeClass,long.class,codec},store,id,doc);
   click("Создать");waitText("QA_CLASSIC_SAVED");doc=call(store,"load",new Class[]{long.class},id);
   check(element(doc,"classic").getTextContent().equals("QA_CLASSIC_EXTERNAL"),"classic retry retains the newer folder");
   check(Arrays.equals(assets(doc).get(href),new byte[]{3,2,1}),"classic edit preserves the latest bytes of unreferenced local assets");
  }finally{
   if(classic!=null){Activity closing=classic;runOnMainSync(()->closing.finish());}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   prefs.edit().clear().commit();call(store,"close",new Class[]{});
  }
 }
 void managerAtomicChecks()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  try{
   String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Placemark id='direct'><name>Direct</name><Point><coordinates>1,2,3</coordinates></Point></Placemark></kml>";
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_DIRECT_ROOT");doc=call(store,"load",new Class[]{long.class},id);check(((org.w3c.dom.Element)call(doc,"root",new Class[]{})).getLocalName().equals("kml"),"direct feature import starts without Document wrapper");final long pid=id;final String token=treeToken(doc);
   final java.util.concurrent.CountDownLatch gate=new java.util.concurrent.CountDownLatch(1);final java.util.concurrent.atomic.AtomicInteger saved=new java.util.concurrent.atomic.AtomicInteger(),stale=new java.util.concurrent.atomic.AtomicInteger();final List<Throwable> errors=Collections.synchronizedList(new ArrayList<Throwable>());
   List<Thread> threads=new ArrayList<>();for(int i=0;i<2;i++){final int number=i;Thread thread=new Thread(new Runnable(){public void run(){Object own=null;try{own=storeClass.getConstructor(Context.class).newInstance(context);gate.await();staticCall("ObjectTreeWrites","apply",new Class[]{storeClass,long.class,String.class,List.class,String.class,String.class},own,pid,"create",Collections.singletonList(""),"Concurrent "+number,token);saved.incrementAndGet();}catch(Throwable e){Throwable cause=e;while(cause instanceof java.lang.reflect.InvocationTargetException&&cause.getCause()!=null)cause=cause.getCause();if(cause instanceof IllegalStateException&&cause.getMessage().contains("Проект изменился"))stale.incrementAndGet();else errors.add(cause);}finally{if(own!=null)try{call(own,"close",new Class[]{});}catch(Exception e){errors.add(e);}}}});threads.add(thread);thread.start();}gate.countDown();for(Thread thread:threads){thread.join(30000);check(!thread.isAlive(),"concurrent manager writer terminates");}check(errors.isEmpty(),"no unexpected transaction error: "+errors);check(saved.get()==1&&stale.get()==1,"only one concurrent writer with same token commits");
   doc=call(store,"load",new Class[]{long.class},id);org.w3c.dom.Element root=(org.w3c.dom.Element)call(doc,"root",new Class[]{});check(root.getLocalName().equals("Document"),"explicit mutation normalizes direct KML feature into Document");check(root.getElementsByTagNameNS("*","Folder").getLength()==1,"losing transaction leaves no partial folder");check(kmlCoordinate(doc,"direct").equals("1,2,3"),"normalization retains direct feature geometry and height");
  }finally{if(id>0)call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});}
 }

 Object objectClip(Object store)throws Exception{return staticCall("ObjectClipboardWrites","get",new Class[]{storeClass},store);}
 String clipStamp(Object clip)throws Exception{return (String)call(clip,"fingerprint",new Class[]{});}
 void captureClip(Object store,long id,boolean cut,List<String> keys,String token)throws Exception{staticCall("ObjectClipboardWrites","capture",new Class[]{storeClass,long.class,boolean.class,List.class,String.class},store,id,cut,keys,token);}
 Object pasteClip(Object store,long id,String destination,String token,String fingerprint)throws Exception{return staticCall("ObjectClipboardWrites","paste",new Class[]{storeClass,long.class,String.class,String.class,String.class},store,id,destination,token,fingerprint);}
 void clipboardAtomicChecks()throws Exception{
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());long id=-1,other=-1;SQLiteDatabase db=null;
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)("<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Placemark id='atomic'><name>Atomic</name><Point><coordinates>1,2,3</coordinates></Point></Placemark><Folder><name>Target</name></Folder></Document></kml>").getBytes("UTF-8"));
   staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"atomic"),"atomic.jpg","image/jpeg",new byte[]{3,2,1});id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_CLIP_ATOMIC");doc=call(store,"load",new Class[]{long.class},id);String token=treeToken(doc);byte[] xml=(byte[])call(doc,"xml",new Class[]{});captureClip(store,id,false,Arrays.asList("0"),token);Object clip=objectClip(store);String stamp=clipStamp(clip);db=(SQLiteDatabase)call(store,"getWritableDatabase",new Class[]{});
   db.execSQL("CREATE TRIGGER qa_clip_payload BEFORE INSERT ON payloads WHEN NEW.name<>'' BEGIN SELECT RAISE(ABORT,'qa clipboard payload failure'); END");boolean rejected=false;try{pasteClip(store,id,"1",token,stamp);}catch(java.lang.reflect.InvocationTargetException e){rejected=true;}finally{db.execSQL("DROP TRIGGER qa_clip_payload");}check(rejected,"injected payload insertion failure rejects copy");check(Arrays.equals(xml,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"failed copy rolls back XML replacement");check(clipStamp(objectClip(store)).equals(stamp),"failed copy retains exact clipboard");check(assets(call(store,"load",new Class[]{long.class},id)).size()==1,"failed copy retains all payloads");
   captureClip(store,id,true,Arrays.asList("0"),token);clip=objectClip(store);stamp=clipStamp(clip);db.execSQL("CREATE TRIGGER qa_clip_consume BEFORE DELETE ON object_clipboard BEGIN SELECT RAISE(ABORT,'qa clipboard consume failure'); END");rejected=false;try{pasteClip(store,id,"1",token,stamp);}catch(java.lang.reflect.InvocationTargetException e){rejected=true;}finally{db.execSQL("DROP TRIGGER qa_clip_consume");}check(rejected,"injected cut consumption failure rejects paste");check(Arrays.equals(xml,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"failed consumption rolls back already written project payloads");check(clipStamp(objectClip(store)).equals(stamp),"failed consumption preserves cut clipboard");check(!db.inTransaction(),"clipboard failures leave no open transaction");
   String oldStamp=stamp;captureClip(store,id,false,Arrays.asList("0"),token);rejected=false;try{pasteClip(store,id,"1",token,oldStamp);}catch(java.lang.reflect.InvocationTargetException e){rejected=e.getCause() instanceof IllegalStateException;}check(rejected,"confirmation cannot paste a replaced clipboard");check(Arrays.equals(xml,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"replaced clipboard rejection leaves project intact");
   other=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_CLIP_OTHER");Object second=call(store,"load",new Class[]{long.class},other);String otherToken=treeToken(second);rejected=false;try{pasteClip(store,other,"",otherToken,clipStamp(objectClip(store)));}catch(java.lang.reflect.InvocationTargetException e){rejected=e.getCause() instanceof IllegalStateException;}check(rejected,"clipboard refuses another project");check(treeToken(call(store,"load",new Class[]{long.class},other)).equals(otherToken),"another project remains intact");
   db.execSQL("UPDATE object_clipboard SET data=X'00' WHERE slot=1");rejected=false;try{objectClip(store);}catch(java.lang.reflect.InvocationTargetException e){rejected=e.getCause() instanceof IOException;}check(rejected,"corrupt clipboard rejected");staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);check(objectClip(store)==null,"corrupt clipboard can be cleared explicitly");
  }finally{if(db!=null){db.execSQL("DROP TRIGGER IF EXISTS qa_clip_payload");db.execSQL("DROP TRIGGER IF EXISTS qa_clip_consume");}staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);if(id>0)call(store,"remove",new Class[]{long.class},id);if(other>0)call(store,"remove",new Class[]{long.class},other);call(store,"close",new Class[]{});}
 }
 void openTransferProject(long id)throws Exception{
  if(activity!=null){Activity previous=activity;runOnMainSync(()->previous.finish());}
  Context context=getTargetContext();
  activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  geometryReady();
 }
 Object pasteAcross(Object store,long id,String folder,String token,String stamp)throws Exception{
  return staticCall("ObjectClipboardWrites","pasteAcrossProjects",new Class[]{storeClass,long.class,String.class,String.class,String.class},store,id,folder,token,stamp);
 }
 org.w3c.dom.Element definition(Object project,String tag,String id)throws Exception{
  org.w3c.dom.Element root=(org.w3c.dom.Element)call(project,"root",new Class[]{});
  org.w3c.dom.NodeList elements=root.getElementsByTagNameNS("*",tag);
  for(int i=0;i<elements.getLength();i++){
   org.w3c.dom.Element element=(org.w3c.dom.Element)elements.item(i);
   if(id.equals(element.getAttribute("id")))return element;
  }
  throw new AssertionError("Missing "+tag+" id "+id);
 }
 void crossProjectClipboardChecks()throws Exception{
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());long sid=-1,did=-1;
  SQLiteDatabase db=null;boolean handoff=false;
  try{
   String origin="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Style id='shared'><IconStyle><Icon><href>icons/symbol.svg</href></Icon></IconStyle></Style><StyleMap id='map'><Pair><key>normal</key><styleUrl>#shared</styleUrl></Pair></StyleMap><Document id='origin'><name>TRANSFER_LAYER</name><Folder id='nested'><name>TRANSFER_NESTED</name><Placemark id='pin'><name>TRANSFER_POINT</name><styleUrl>#map</styleUrl><Point><coordinates>1,2,3</coordinates></Point></Placemark></Folder></Document><Placemark id='other'><name>TRANSFER_OTHER</name><Point><coordinates>4,5,6</coordinates></Point></Placemark></Document></kml>";
   String target="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Style id='shared'><LabelStyle><scale>2</scale></LabelStyle></Style><Folder id='dest'><name>TRANSFER_DEST</name></Folder></Document></kml>";
   Object sourceDoc=codec.getMethod("parse",byte[].class).invoke(null,(Object)origin.getBytes("UTF-8"));
   Object destDoc=codec.getMethod("parse",byte[].class).invoke(null,(Object)target.getBytes("UTF-8"));
   codec.getField("entry").set(sourceDoc,"source/doc.kml");codec.getField("entry").set(destDoc,"target/doc.kml");
   byte[] svg="<svg xmlns='http://www.w3.org/2000/svg' width='16' height='16'><circle cx='8' cy='8' r='7'/></svg>".getBytes("UTF-8");
   assets(sourceDoc).put("source/icons/symbol.svg",svg);
   String note="Заметка href=\"manual.pdf\" и <span title='src=missing.png' data-src='draft.png'>текст</span>";
   staticCall("MediaLinks","setNote",new Class[]{org.w3c.dom.Element.class,String.class},element(sourceDoc,"pin"),note);
   byte[] photo={7,2,6};
   Object media=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},sourceDoc,element(sourceDoc,"pin"),"transfer.jpg","image/jpeg",photo);
   String href=value(media,"href");
   sid=(Long)call(store,"insert",new Class[]{codec,String.class},sourceDoc,"QA_TRANSFER_SOURCE");
   did=(Long)call(store,"insert",new Class[]{codec,String.class},destDoc,"QA_TRANSFER_TARGET");
   sourceDoc=call(store,"load",new Class[]{long.class},sid);
   byte[] before=(byte[])call(sourceDoc,"xml",new Class[]{});
   openTransferProject(sid);click("TRANSFER_LAYER");click("TRANSFER_OTHER");managerAction("Копировать");geometryReady();
   openTransferProject(did);openManagerFolder("TRANSFER_DEST");mapEvidence("manager-cross-copy","before","Вставить в эту папку","destination ready");managerAction("Вставить в эту папку");waitText("QA_TRANSFER_SOURCE");waitText("QA_TRANSFER_TARGET");click("Отмена");
   check(element(call(store,"load",new Class[]{long.class},did),"dest").getElementsByTagNameNS("*","Placemark").getLength()==0,"cancel cross-project copy");
   managerAction("Вставить в эту папку");click("Вставить");geometryReady();waitText("Изменения сохранены");
   destDoc=call(store,"load",new Class[]{long.class},did);
   org.w3c.dom.Element folder=element(destDoc,"dest"),layer=directElement(folder,"Document");
   org.w3c.dom.Element pin=directElement(directElement(layer,"Folder"),"Placemark");
   check(!"pin".equals(pin.getAttribute("id")),"cross-project copy uses a new id");
   String style=directElement(pin,"styleUrl").getTextContent().substring(1);
   org.w3c.dom.Element pair=directElement(definition(destDoc,"StyleMap",style),"Pair");
   org.w3c.dom.Element iconStyle=directElement(definition(destDoc,"Style",directElement(pair,"styleUrl").getTextContent().substring(1)),"IconStyle");
   check("icons/symbol.svg".equals(directElement(directElement(iconStyle,"Icon"),"href").getTextContent()),"shared StyleMap and Style copied and rebound");
   check(Arrays.equals(svg,assets(destDoc).get("target/icons/symbol.svg"))&&Arrays.equals(photo,assets(destDoc).get("target/"+href)),"nested KMZ destinations receive exact SVG and attachment bytes");
   check(links(destDoc,pin.getAttribute("id")).size()==1&&folder.getElementsByTagNameNS("*","Placemark").getLength()==2,"nested folder plus a separately selected point copied");
   check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},sid),"xml",new Class[]{})),"copy leaves source bytes identical");
   mapEvidence("manager-cross-copy","after","Вставить","folder, new IDs, SVG and attachment bytes verified");
   openTransferProject(sid);click("TRANSFER_LAYER");managerAction("Вырезать");geometryReady();
   String stamp=clipStamp(objectClip(store)), token=treeToken(destDoc);
   byte[] conflict={9,8};assets(destDoc).put("target/"+href,conflict);
   assets(destDoc).put("target/icons/symbol.svg",conflict);
   staticCall("ProjectWrites","savePreservingAssets",new Class[]{storeClass,long.class,codec},store,did,destDoc);
   String sourceAsset="source/"+href;
   for(byte[] damaged:new byte[][]{null,new byte[0]}){
    if(damaged==null)assets(sourceDoc).remove(sourceAsset);
    else assets(sourceDoc).put(sourceAsset,damaged);
    staticCall("ProjectWrites","savePreservingAssets",new Class[]{storeClass,long.class,codec},store,sid,sourceDoc);
    boolean blocked=false;
    try{pasteAcross(store,did,"0",token,stamp);}catch(InvocationTargetException e){blocked=e.getCause() instanceof IOException;}
    check(blocked,"missing or empty attachment blocks a cross-project cut");
    Object survivingSource=call(store,"load",new Class[]{long.class},sid);
    Object untouchedTarget=call(store,"load",new Class[]{long.class},did);
    check(Arrays.equals(before,(byte[])call(survivingSource,"xml",new Class[]{}))&&stamp.equals(clipStamp(objectClip(store))),"damaged attachment leaves source and cut clipboard intact");
    check(treeToken(untouchedTarget).equals(token)&&Arrays.equals(conflict,assets(untouchedTarget).get("target/"+href)),"damaged attachment leaves destination intact");
   }
   assets(sourceDoc).put(sourceAsset,photo);
   staticCall("ProjectWrites","savePreservingAssets",new Class[]{storeClass,long.class,codec},store,sid,sourceDoc);
   db=(SQLiteDatabase)call(store,"getWritableDatabase",new Class[]{});
   db.execSQL("CREATE TRIGGER qa_cross_abort BEFORE INSERT ON payloads WHEN NEW.project="+sid+" BEGIN SELECT RAISE(ABORT,'qa source write failure'); END");
   boolean rejected=false;
   try{pasteAcross(store,did,"0",token,stamp);}catch(InvocationTargetException e){rejected=true;}finally{db.execSQL("DROP TRIGGER qa_cross_abort");}
   check(rejected&&treeToken(call(store,"load",new Class[]{long.class},did)).equals(token),"failed source write rolls back destination");
   check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},sid),"xml",new Class[]{}))&&stamp.equals(clipStamp(objectClip(store))),"failed cross-project cut preserves source and clipboard");
   check(assets(call(store,"load",new Class[]{long.class},did)).size()==2,"rollback leaves no relocated files");
   openTransferProject(did);mapEvidence("manager-cross-move","before","Вставить в эту папку","injected source write failure rolled back");managerAction("Вставить в эту папку");click("Вставить");geometryReady();waitText("Изменения сохранены");
   openTransferProject(did);
   sourceDoc=call(store,"load",new Class[]{long.class},sid);destDoc=call(store,"load",new Class[]{long.class},did);
   check(element(destDoc,"dest").getElementsByTagNameNS("*","Document").getLength()==2&&managerField("folder").equals("0"),"cut and reopened destination persist nested layers");
   check(((List)call(sourceDoc,"features",new Class[]{boolean.class},false)).size()==1&&objectClip(store)==null,"successful cut keeps unrelated point and consumes clipboard");
   check(Arrays.equals(photo,assets(sourceDoc).get("source/"+href)),"cut preserves source payload bytes for shared references");
   org.w3c.dom.Element movedLayer=(org.w3c.dom.Element)element(destDoc,"dest").getElementsByTagNameNS("*","Document").item(1);
   org.w3c.dom.Element moved=directElement(directElement(movedLayer,"Folder"),"Placemark");
   String movedHref=value(link(destDoc,moved.getAttribute("id"),"transfer.jpg"),"href");
   String movedMap=directElement(moved,"styleUrl").getTextContent().substring(1);
   org.w3c.dom.Element movedPair=directElement(definition(destDoc,"StyleMap",movedMap),"Pair");
   org.w3c.dom.Element movedStyle=definition(destDoc,"Style",directElement(movedPair,"styleUrl").getTextContent().substring(1));
   String movedIcon=directElement(directElement(directElement(movedStyle,"IconStyle"),"Icon"),"href").getTextContent();
   check(movedHref.startsWith("attachments/rk-")&&!href.equals(movedHref)&&Arrays.equals(photo,assets(destDoc).get("target/"+movedHref)),"collision relocates attachment with correct data");
   String body=directElement(moved,"description").getTextContent();
   check(body.startsWith(note),"transfer leaves literal text and non-link HTML attributes intact");
   check(body.contains("href=\""+movedHref+"\"")&&body.contains("src=\""+movedHref+"\""),"description link and image source follow relocated attachment");
   check(!movedIcon.equals("icons/symbol.svg")&&Arrays.equals(svg,assets(destDoc).get("target/"+movedIcon)),"collision relocates SVG and updates its style");
   check(Arrays.equals(conflict,assets(destDoc).get("target/"+href))&&Arrays.equals(conflict,assets(destDoc).get("target/icons/symbol.svg")),"collision keeps both preexisting files byte-for-byte");
   mapEvidence("manager-cross-move","after","Вставить","destination reopened; collisions retain both icons and attachments");
   handoff=getTargetContext().getSharedPreferences("qa_cross_transfer",0).edit()
    .putLong("source",sid).putLong("destination",did).putString("moved",moved.getAttribute("id"))
    .putString("href",movedHref).putString("icon",movedIcon).putString("token",treeToken(destDoc)).commit();
   check(handoff,"cross-project move has a durable force-stop handoff");
  }finally{
   if(db!=null)db.execSQL("DROP TRIGGER IF EXISTS qa_cross_abort");
   if(activity!=null){Activity previous=activity;runOnMainSync(()->previous.finish());activity=null;}
   staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);
   if(!handoff&&sid>0)call(store,"remove",new Class[]{long.class},sid);
   if(!handoff&&did>0)call(store,"remove",new Class[]{long.class},did);
   call(store,"close",new Class[]{});
  }
 }
 void crossProjectClipboardAfterRestart()throws Exception{
  android.content.SharedPreferences state=getTargetContext().getSharedPreferences("qa_cross_transfer",0);
  long sid=state.getLong("source",-1),did=state.getLong("destination",-1);
  check(sid>0&&did>0,"cross-project force-stop handoff exists");
  String movedId=state.getString("moved",""),movedHref=state.getString("href","");
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());
  try{
   Object destDoc=call(store,"load",new Class[]{long.class},did);
   Object sourceDoc=call(store,"load",new Class[]{long.class},sid);
   check(((List)call(sourceDoc,"features",new Class[]{boolean.class},false)).size()==1,"removed object stays moved after force-stop");
   check(treeToken(destDoc).equals(state.getString("token","")),"destination KML remains identical after force-stop");
   check(Arrays.equals(assets(destDoc).get("target/"+movedHref),new byte[]{7,2,6}),"relocated attachment survives force-stop");
   check(assets(destDoc).get("target/"+state.getString("icon",""))!=null,"relocated SVG survives force-stop");
   openTransferProject(did);
   check(managerField("folder").equals("0"),"destination folder remains open after force-stop");
   mapEvidence("manager-cross-reopen","after","Файловый менеджер","committed transfer restored after force-stop");
   ByteArrayOutputStream kmz=new ByteArrayOutputStream();
   call(destDoc,"kmz",new Class[]{OutputStream.class},kmz);
   Object imported=codec.getMethod("read",InputStream.class,boolean.class)
     .invoke(null,new ByteArrayInputStream(kmz.toByteArray()),true);
   long importedId=(Long)call(store,"insert",new Class[]{codec,String.class},imported,"QA_TRANSFER_ROUNDTRIP");
   try{
    Object reopened=call(store,"load",new Class[]{long.class},importedId);
    check(treeToken(destDoc).equals(treeToken(reopened)),"KMZ roundtrip preserves folders, geometry and all style and HTML references");
    check(value(link(reopened,movedId,"transfer.jpg"),"href").equals(movedHref),"KMZ reimport resolves relocated attachment metadata");
    check(assets(reopened).keySet().equals(assets(destDoc).keySet()),"KMZ reimport preserves original and relocated member paths");
    for(String key:assets(destDoc).keySet())
     check(Arrays.equals(assets(destDoc).get(key),assets(reopened).get(key)),"KMZ reimport preserves bytes for "+key);
   }finally{call(store,"remove",new Class[]{long.class},importedId);}
  }finally{
   if(activity!=null){Activity previous=activity;runOnMainSync(()->previous.finish());activity=null;}
   call(store,"remove",new Class[]{long.class},sid);
   call(store,"remove",new Class[]{long.class},did);
   call(store,"close",new Class[]{});
   state.edit().clear().commit();
  }
 }
 org.w3c.dom.Element directElement(org.w3c.dom.Element parent,String tag){for(org.w3c.dom.Node n=parent.getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof org.w3c.dom.Element&&tag.equals(n.getLocalName()))return (org.w3c.dom.Element)n;throw new AssertionError("Missing child "+tag);}
 void uniqueIds(org.w3c.dom.Element root,Set<String> seen){String id=root.getAttribute("id");if(!id.isEmpty())check(seen.add(id),"copy identifiers unique "+id);for(org.w3c.dom.Node n=root.getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof org.w3c.dom.Element)uniqueIds((org.w3c.dom.Element)n,seen);}
 Object readExchange(InputStream stream,boolean zip)throws Exception{
  return staticCall("ObjectExchange","read",new Class[]{InputStream.class,boolean.class},stream,zip);
 }
 byte[] writeExchange(Object document,String format)throws Exception{
  return (byte[])staticCall("ObjectExchange","write",new Class[]{codec,String.class},document,format);
 }
 boolean awaitDescription(String label)throws Exception{
  long until=android.os.SystemClock.uptimeMillis()+6000;
  do{
   if(findDescription(getUiAutomation().getRootInActiveWindow(),label)!=null)return true;
   Thread.sleep(100);
  }while(android.os.SystemClock.uptimeMillis()<until);
  return false;
 }
 void oziObjects()throws Exception{
  String wpt="OziExplorer Waypoint File Version 1.1\nWGS 84\nReserved 2\ngarmin\n"
   +"-1,Точка,55.75,37.5,45000.25,12,1,0,0,0,Описание,,,,100\n";
  Object waypoints=readExchange(new ByteArrayInputStream(wpt.getBytes("windows-1251")),false);
  String geo=new String(writeExchange(waypoints,"geojson"),"UTF-8");
  check(geo.contains("Точка")&&geo.contains("Описание")&&geo.contains("30.48")&&geo.contains("ozi:symbol"),"WPT preserves names, descriptions, attributes and converts feet");
  String plt="OziExplorer Track Point File Version 2.1\nWGS 84\nAltitude is in Feet\nReserved 3\n"
   +"0,2,255,Сегменты,1,0,0,0\n1\n55,37,1,-777,45000.5\n56,38,0,100,45000.6\n"
   +"57,39,1,200,45001.5\n58,40,0,300,45001.6\n";
  Object track=readExchange(new ByteArrayInputStream(plt.getBytes("UTF-8")),false);
  String gpx=new String(writeExchange(track,"gpx"),"UTF-8");
  check(gpx.split("<trkseg>",-1).length==3&&gpx.contains("<ele>60.96</ele>"),"PLT segment breaks and altitude survive GPX export");
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  call(track,"kmz",new Class[]{OutputStream.class},out);
  Object restored=readExchange(new ByteArrayInputStream(out.toByteArray()),true);
  check(treeToken(track).equals(treeToken(restored)),"PLT import survives KMZ round trip");
  for(String broken:new String[]{wpt.replace("WGS 84","Pulkovo 1942"),plt.replace("58,40,0","91,40,0")}){
   boolean rejected=false;
   try{readExchange(new ByteArrayInputStream(broken.getBytes("UTF-8")),false);}
   catch(InvocationTargetException error){rejected=error.getCause() instanceof IOException;}
   check(rejected,"unsupported datum or malformed coordinates rejected");
  }
 }

 private void checkSavedGpxSplit(Object store)throws Exception{
  String gpx="<gpx xmlns='http://www.topografix.com/GPX/1/1' version='1.1' creator='QA'>"
      +"<trk><name>QA_GPX_SPLIT</name><trkseg>"
      +"<trkpt lon='10' lat='20'><ele>1</ele><time>2026-11-27T00:00:00Z</time></trkpt>"
      +"<trkpt lon='11' lat='21'><ele>2</ele><time>2026-11-27T00:00:10Z</time><name>QA_CHECKPOINT</name></trkpt>"
      +"<trkpt lon='12' lat='22'><ele>3</ele><time>2026-11-27T00:00:20Z</time></trkpt>"
      +"</trkseg></trk></gpx>";
  Object project=readExchange(new ByteArrayInputStream(gpx.getBytes("UTF-8")),false);
  long id=(Long)call(store,"insert",new Class[]{codec,String.class},project,"QA_GPX_SPLIT_PROJECT");
  try{
   Object saved=call(store,"load",new Class[]{long.class},id);
   org.w3c.dom.Element root=(org.w3c.dom.Element)call(saved,"root",new Class[]{});
   org.w3c.dom.Element feature=(org.w3c.dom.Element)root.getElementsByTagNameNS("*","Placemark").item(0);
   ClassLoader loader=getTargetContext().getClassLoader();
   Class<?> gpxCodec=Class.forName("org.rabochaya.projects.GpxExchange",true,loader);
   Method stats=gpxCodec.getDeclaredMethod("statistics",org.w3c.dom.Element.class,boolean.class);
   stats.setAccessible(true);
   Object values=stats.invoke(null,feature,true);
   Field events=values.getClass().getDeclaredField("events");events.setAccessible(true);
   List<?> labels=(List<?>)events.get(values);
   check(labels.size()==1,"named GPX sample is available as a local track event");
   Field label=labels.get(0).getClass().getDeclaredField("label");label.setAccessible(true);
   check("QA_CHECKPOINT".equals(label.get(labels.get(0))),"local event uses the saved point name");
   Class<?> edits=Class.forName("org.rabochaya.projects.GeometryEdits",true,loader);
   Object part=((List<?>)edits.getMethod("parts",org.w3c.dom.Element.class).invoke(null,feature)).get(0);
   String key=(String)part.getClass().getField("key").get(part);
   String token=(String)part.getClass().getField("token").get(part);
   Class<?> writes=Class.forName("org.rabochaya.projects.ObjectTreeWrites",true,loader);
   Method split=writes.getDeclaredMethod("splitLine",storeClass,long.class,String.class,String.class,String.class,int.class);
   split.setAccessible(true);
   split.invoke(null,store,id,feature.getAttribute("id"),key,token,1);
   Object updated=call(store,"load",new Class[]{long.class},id);
   String output=new String(writeExchange(updated,"gpx"),"UTF-8");
   String[] tracks=output.split("</trk>",-1);
   check(tracks.length==3,"two GPX tracks exported after saved split");
   check(tracks[0].contains("00:00:00Z")&&tracks[0].contains("00:00:10Z")&&!tracks[0].contains("00:00:20Z")
       &&!tracks[1].contains("00:00:00Z")&&tracks[1].contains("00:00:10Z")&&tracks[1].contains("00:00:20Z"),
       "each half keeps its timestamps and shares the split point");
  }finally{call(store,"remove",new Class[]{long.class},id);}
 }

 void formatsBeforeRestart()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{
   Object gpx,geo;
   try(InputStream src=getContext().getAssets().open("navigation-exchange.gpx")){gpx=readExchange(src,false);}
   try(InputStream src=getContext().getAssets().open("navigation-exchange.geojson")){geo=readExchange(src,false);}
   String gpxKml=new String((byte[])call(gpx,"xml",new Class[]{}),"UTF-8"),geoKml=new String((byte[])call(geo,"xml",new Class[]{}),"UTF-8");
   check(gpxKml.indexOf("<TimeStamp>")>=0&&gpxKml.indexOf("<TimeStamp>")<gpxKml.indexOf("<ExtendedData>"),"KML timestamp precedes extension data");
   check(geoKml.indexOf("<ExtendedData>")>=0&&geoKml.indexOf("<ExtendedData>")<geoKml.indexOf("<Point>"),"KML extension data precedes geometry");
   String roundGpx=new String(writeExchange(gpx,"gpx"),"UTF-8");
   check(roundGpx.contains("<rte>")&&roundGpx.contains("<trkseg>")&&roundGpx.contains("2026-01-01T08:02:00Z")&&roundGpx.contains("<sym>Flag</sym>"),"GPX keeps route, segments, time and symbol");
   check(roundGpx.split("<trkseg>",-1).length==3&&roundGpx.contains("<ele>9.25</ele>"),"GPX preserves two segments and elevation");
   org.json.JSONObject geoRound=new org.json.JSONObject(new String(writeExchange(geo,"geojson"),"UTF-8"));
   org.json.JSONArray f=geoRound.getJSONArray("features");
   check(f.length()==3&&f.getJSONObject(0).getInt("id")==17&&f.getJSONObject(0).getJSONObject("properties").getJSONObject("quality").getBoolean("verified"),"GeoJSON keeps typed ID and nested properties");
   check(f.getJSONObject(1).getJSONObject("geometry").getJSONArray("coordinates").getJSONArray(1).length()==2,"missing elevation stays missing");
   check(f.getJSONObject(2).getJSONObject("geometry").getJSONArray("coordinates").length()==2,"GeoJSON preserves polygon hole");
   Object areaReimport=readExchange(new ByteArrayInputStream(writeExchange(geo,"gpx")),false);
   check(new String(writeExchange(areaReimport,"geojson"),"UTF-8").contains("\"Polygon\""),"private GPX area extension restores its polygon");
   String temporal="<kml xmlns='http://www.opengis.net/kml/2.2' xmlns:gx='http://www.google.com/kml/ext/2.2'>"
       +"<Document><Placemark><name>QA_TEMPORAL</name><gx:MultiTrack><gx:Track>"
       +"<when>2026-01-01T08:01:00Z</when><when>2026-01-01T08:02:00Z</when><when>2026-01-01T08:03:00Z</when>"
       +"<gx:coord>30 50 7</gx:coord><gx:coord/><gx:coord>30.01 50.01 8</gx:coord>"
       +"</gx:Track><gx:Track><when>2026-01-01T08:04:00Z</when><gx:coord>31 51 9</gx:coord>"
       +"</gx:Track></gx:MultiTrack></Placemark></Document></kml>";
   Object temporalProject=readExchange(new ByteArrayInputStream(temporal.getBytes("UTF-8")),false);
   List<?> temporalFeatures=(List<?>)call(temporalProject,"features",new Class[]{boolean.class},true);
   check(temporalFeatures.size()==1,"temporal track is available on the local map");
   List<?> temporalShapes=(List<?>)temporalFeatures.get(0).getClass().getField("shapes").get(temporalFeatures.get(0));
   check(temporalShapes.size()==3,"map geometry keeps separate temporal segments and gaps");
   String temporalGpx=new String(writeExchange(temporalProject,"gpx"),"UTF-8");
   check(temporalGpx.split("<trkseg>",-1).length==4&&temporalGpx.contains("08:01:00Z")
       &&!temporalGpx.contains("08:02:00Z")&&temporalGpx.contains("08:03:00Z")
       &&temporalGpx.contains("08:04:00Z"),"temporal KML export retains time alignment and coordinate gaps");
   org.json.JSONObject temporalJson=new org.json.JSONObject(new String(writeExchange(temporalProject,"geojson"),"UTF-8"));
   org.json.JSONObject temporalGeometry=temporalJson.getJSONArray("features").getJSONObject(0).getJSONObject("geometry");
   check("GeometryCollection".equals(temporalGeometry.getString("type"))
       &&temporalGeometry.getJSONArray("geometries").length()==3,"GeoJSON keeps temporal track spatial gaps");
   ByteArrayOutputStream indexedKmz=new ByteArrayOutputStream();
   try(java.util.zip.ZipOutputStream archive=new java.util.zip.ZipOutputStream(indexedKmz)){
    String[] paths={"doc.kml","layers/objects.kml","layers/files/payload.txt"};
    String[] values={
     "<kml xmlns='http://www.opengis.net/kml/2.2'><Document><NetworkLink><Link><href>layers/objects.kml</href></Link></NetworkLink></Document></kml>",
     "<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Placemark><name>Linked layer</name><Point><coordinates>30,50</coordinates></Point></Placemark></Document></kml>",
     "Synthetic attachment"};
    for(int index=0;index<paths.length;index++){
     archive.putNextEntry(new java.util.zip.ZipEntry(paths[index]));
     archive.write(values[index].getBytes("UTF-8"));
     archive.closeEntry();
    }
   }
   Object linkedProject=readExchange(new ByteArrayInputStream(indexedKmz.toByteArray()),true);
   check("layers/objects.kml".equals(codec.getField("entry").get(linkedProject))
       &&((List<?>)call(linkedProject,"features",new Class[]{boolean.class},true)).size()==1,
       "KMZ local link resolves to an editable project layer");
   Map<?,?> linkedAssets=(Map<?,?>)codec.getField("assets").get(linkedProject);
   check(linkedAssets.containsKey("doc.kml")&&linkedAssets.containsKey("layers/files/payload.txt"),
       "KMZ local index and layer-relative attachment are preserved");
   checkSavedGpxSplit(store);
   int count=((List)call(store,"list",new Class[]{})).size();
   for(String invalid:new String[]{
     "{\"type\":\"Point\",\"coordinates\":[181,0]}",
     "<!DOCTYPE gpx [<!ENTITY x SYSTEM 'file:///etc/passwd'>]><gpx xmlns='http://www.topografix.com/GPX/1/1' version='1.1'>&x;</gpx>"
   }){
    boolean rejected=false;try{readExchange(new ByteArrayInputStream(invalid.getBytes("UTF-8")),false);}catch(InvocationTargetException e){rejected=e.getCause() instanceof IOException;}
    check(rejected,"invalid exchange input rejected before storage");
   }
   check(((List)call(store,"list",new Class[]{})).size()==count,"malformed data leaves store unchanged");
   File importFile=new File(context.getFilesDir(),"qa-import.gpx");
   try(InputStream in=getContext().getAssets().open("navigation-exchange.gpx");OutputStream out=new FileOutputStream(importFile)){
    byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
   }
   Activity importer=startActivitySync(new Intent(Intent.ACTION_VIEW).setClassName(context.getPackageName(),
     "org.rabochaya.projects.ProjectsActivity").setDataAndType(Uri.fromFile(importFile),"application/gpx+xml")
     .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   try{
    waitText("Тестовая метка");
    List rows=(List)call(store,"list",new Class[]{});
    check(rows.size()==count+1,"existing project importer commits the GPX as a new project");
    long importedId=rows.get(0).getClass().getField("id").getLong(rows.get(0));
    call(store,"remove",new Class[]{long.class},importedId);
   }finally{runOnMainSync(()->importer.finish());importFile.delete();}
   String schemaKml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document>"
    +"<Schema id='inventory'><SimpleField name='inventory' type='string'/><SimpleField name='quality' type='string'/></Schema>"
    +"<Placemark id='schema'><name>QA_SCHEMA_POINT</name><ExtendedData><Data name='quality'><value>reviewed</value></Data>"
    +"<SchemaData schemaUrl='#inventory'><SimpleData name='inventory'>0012</SimpleData><SimpleData name='quality'>raw</SimpleData>"
    +"</SchemaData></ExtendedData><Point><coordinates>2,3,17</coordinates></Point></Placemark></Document></kml>";
   Object schemaProject=readExchange(new ByteArrayInputStream(schemaKml.getBytes("UTF-8")),false);
   long schemaId=(Long)call(store,"insert",new Class[]{codec,String.class},schemaProject,"QA_SCHEMA");
   long id=(Long)call(store,"insert",new Class[]{codec,String.class},geo,"QA_FORMATS");
   Class[] signature={storeClass,long.class,org.w3c.dom.Element.class,String.class,String.class,String.class,List.class};
   Object created=staticCall("ObjectTreeWrites","saveMapFeature",signature,store,id,null,"Point","Lifecycle point","Before edit",Arrays.asList(new double[]{4.9,52.37,11}));
   org.w3c.dom.Element root=(org.w3c.dom.Element)call(created,"root",new Class[]{});
   org.w3c.dom.NodeList marks=root.getElementsByTagNameNS("*","Placemark");
   org.w3c.dom.Element fresh=(org.w3c.dom.Element)marks.item(marks.getLength()-1);
   String pointId=fresh.getAttribute("id");
   Object edited=staticCall("ObjectTreeWrites","saveMapFeature",signature,store,id,fresh,null,"Lifecycle edited","After edit",Arrays.asList(new double[]{4.91,52.38,19}));
   Object media=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},edited,element(edited,pointId),"fixture.jpg","image/jpeg",new byte[]{3,9,7});
   call(store,"saveDocument",new Class[]{long.class,codec},id,edited);
   staticCall("ObjectTreeWrites","saveMapFeature",signature,store,id,null,"LineString","Lifecycle route","Drawn route",
    Arrays.asList(new double[]{4.91,52.38,19},new double[]{4.93,52.4,23}));
   context.getSharedPreferences("qa_exchange",0).edit().putLong("project",id).putLong("schema",schemaId).putString("point",pointId).putString("href",value(media,"href")).commit();
  }finally{call(store,"close",new Class[]{});}
 }
 void formatsAfterRestart()throws Exception{
  Context context=getTargetContext();android.content.SharedPreferences state=context.getSharedPreferences("qa_exchange",0);
  long id=state.getLong("project",-1),schemaId=state.getLong("schema",-1);String point=state.getString("point",""),href=state.getString("href","");
  check(id>0,"format lifecycle kept a real process restart handoff");
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{
   Object schema=call(store,"load",new Class[]{long.class},schemaId);
   byte[] schemaExport=writeExchange(schema,"geojson");
   Object schemaRestored=readExchange(new ByteArrayInputStream(schemaExport),false);
   org.json.JSONObject properties=new org.json.JSONObject(new String(writeExchange(schemaRestored,"geojson"),"UTF-8"))
    .getJSONArray("features").getJSONObject(0).getJSONObject("properties");
   check(properties.getString("inventory").equals("0012"),"KML SchemaData survives force-stop, GeoJSON export and reimport");
   check(properties.getString("quality").equals("reviewed"),"explicit KML Data wins over a same-named SchemaData field");
   Object doc=call(store,"load",new Class[]{long.class},id);
   check(kmlCoordinate(doc,point).equals("4.91,52.38,19.0"),"edited height and position survive process restart");
   check(Arrays.equals(assets(doc).get(href),new byte[]{3,9,7}),"attachment survives process restart");
   ByteArrayOutputStream kmz=new ByteArrayOutputStream();call(doc,"kmz",new Class[]{OutputStream.class},kmz);
   Object nativeCopy=readExchange(new ByteArrayInputStream(kmz.toByteArray()),true);
   check(treeToken(doc).equals(treeToken(nativeCopy))&&Arrays.equals(assets(nativeCopy).get(href),new byte[]{3,9,7}),"KMZ roundtrip retains edited objects and attachment");
   for(String format:new String[]{"gpx","geojson"}){
    byte[] bytes=writeExchange(doc,format);Object imported=readExchange(new ByteArrayInputStream(bytes),false);
    long copy=(Long)call(store,"insert",new Class[]{codec,String.class},imported,"QA_FORMAT_REIMPORT");
    try{
     Object reopened=call(store,"load",new Class[]{long.class},copy);
     String content=new String(writeExchange(reopened,format),"UTF-8");
     check(content.contains("Lifecycle edited")&&content.contains("After edit")&&content.contains("19"),"reimport preserves edited data "+format);
     check(assets(reopened).isEmpty()&&!content.contains(href),"interchange keeps attachment paths private "+format);
     if(format.equals("gpx")){
      check(content.contains("<rte><name>Lifecycle route</name>")&&content.contains("<ele>23</ele>"),"route created on the map stays a GPX route with elevations after reimport");
     }else{
      org.json.JSONArray features=new org.json.JSONObject(content).getJSONArray("features");
      boolean foundRoute=false;
      for(int index=0;index<features.length();index++){
       org.json.JSONObject feature=features.getJSONObject(index);
       org.json.JSONObject props=feature.getJSONObject("properties");
       if(!"Lifecycle route".equals(props.optString("name")))continue;
       foundRoute="rte".equals(props.optString("rk:gpx-kind"))
        &&feature.getJSONObject("geometry").getJSONArray("coordinates").getJSONArray(1).getDouble(2)==23;
      }
      check(foundRoute,"GeoJSON reimport preserves created route type and elevation");
     }
     try(OutputStream out=new FileOutputStream(new File(context.getExternalFilesDir(null),"exported-exchange."+format))){out.write(bytes);}
    }finally{call(store,"remove",new Class[]{long.class},copy);}
   }
  }finally{if(schemaId>0)call(store,"remove",new Class[]{long.class},schemaId);call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});state.edit().clear().commit();}
 }
 void clipboardScreen()throws Exception{
  clipboardAtomicChecks();crossProjectClipboardChecks();Context context=getTargetContext();installTileFixture();int network=requests.get();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;boolean handoff=false;
  final android.content.ClipboardManager[] systemHolder=new android.content.ClipboardManager[1];runOnMainSync(new Runnable(){public void run(){systemHolder[0]=(android.content.ClipboardManager)getTargetContext().getSystemService(Context.CLIPBOARD_SERVICE);systemHolder[0].setPrimaryClip(ClipData.newPlainText("QA","QA_SYSTEM_UNTOUCHED"));}});android.content.ClipboardManager system=systemHolder[0];
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Folder id='clip_source'><name>CLIP_SOURCE</name><Style id='clip_style'><LineStyle><color>ff00ff00</color></LineStyle></Style><Placemark id='clip_one'><name>CLIP_ONE</name><styleUrl>#clip_style</styleUrl><MultiGeometry><LineString><altitudeMode>absolute</altitudeMode><coordinates>10,20,123 11,21,-4</coordinates></LineString><Polygon><outerBoundaryIs><LinearRing><coordinates>0,0,7 2,0,8 2,2,9 0,0,7</coordinates></LinearRing></outerBoundaryIs><innerBoundaryIs><LinearRing><coordinates>0.1,0.1,5 0.2,0.1,6 0.2,0.2,7 0.1,0.1,5</coordinates></LinearRing></innerBoundaryIs></Polygon></MultiGeometry></Placemark></Folder><Folder id='clip_dest'><name>CLIP_DEST</name></Folder></Document></kml>";
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));Object media=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"clip_one"),"keep.jpg","image/jpeg",new byte[]{1,2,3,4});String href=value(media,"href");id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_CLIP_PROJECT");project=id;doc=call(store,"load",new Class[]{long.class},id);byte[] before=(byte[])call(doc,"xml",new Class[]{});
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();click("CLIP_SOURCE");managerAction("Копировать");geometryReady();waitText("Выбор скопирован в буфер");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"copy capture does not mutate source project");check(!(Boolean)objectClip(store).getClass().getField("cut").get(objectClip(store)),"copy mode persisted privately");
   openManagerFolder("CLIP_DEST");managerAction("Вставить в эту папку");click("Отмена");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"cancelled copy paste leaves payloads intact");managerAction("Вставить в эту папку");click("Вставить");geometryReady();waitText("Изменения сохранены");
   doc=call(store,"load",new Class[]{long.class},id);org.w3c.dom.Element original=element(doc,"clip_source"),destination=element(doc,"clip_dest"),copy=directElement(destination,"Folder");check(!copy.getAttribute("id").equals("clip_source"),"copied folder has new persistent id");org.w3c.dom.Element point=directElement(copy,"Placemark"),style=directElement(copy,"Style");check(!point.getAttribute("id").equals("clip_one")&&!style.getAttribute("id").equals("clip_style"),"copied object and style have new ids");check(directElement(point,"styleUrl").getTextContent().equals("#"+style.getAttribute("id")),"copied style reference follows copied style");check(point.getElementsByTagNameNS("*","coordinates").item(0).getTextContent().equals("10,20,123 11,21,-4"),"copy preserves route altitude tuples");check(point.getElementsByTagNameNS("*","innerBoundaryIs").getLength()==1,"copy preserves polygon hole");String copiedId=point.getAttribute("id");check(links(doc,copiedId).size()==1&&value(link(doc,copiedId,"keep.jpg"),"href").equals(href),"copy retains media metadata and shared href");check(assets(doc).size()==1&&Arrays.equals(assets(doc).get(href),new byte[]{1,2,3,4}),"copy shares unchanged local payload without duplication");check(directElement(element(doc,"clip_one"),"styleUrl").getTextContent().equals("#clip_style"),"original style reference unchanged");
   check(managerField("folder").equals("1"),"copy paste keeps destination open");managerAction("Вставить в эту папку");click("Вставить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(element(doc,"clip_dest").getElementsByTagNameNS("*","Folder").getLength()==2,"copy clipboard can paste repeatedly after its own changes");uniqueIds((org.w3c.dom.Element)call(doc,"root",new Class[]{}),new HashSet<String>());
   managerAction("Очистить буфер");geometryReady();check(objectClip(store)==null,"explicit clipboard clear");click("Вверх");click("CLIP_SOURCE");before=(byte[])call(doc,"xml",new Class[]{});managerAction("Вырезать");geometryReady();waitText("Вырезание подготовлено");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"cut capture never removes originals");openManagerFolder("CLIP_DEST");managerAction("Вставить в эту папку");click("Вставить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(element(doc,"clip_source").getParentNode()==element(doc,"clip_dest"),"cut paste moves original id into target");check(managerField("folder").equals("0"),"cut paste follows destination after its index shifts");check(objectClip(store)==null,"successful cut consumes private clipboard");before=(byte[])call(doc,"xml",new Class[]{});managerAction("Вставить в эту папку");waitText("Буфер объектов пуст");click("Понятно");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"repeated cut paste cannot duplicate data");
   click("CLIP_SOURCE");managerAction("Копировать");geometryReady();Object current=call(store,"load",new Class[]{long.class},id);org.w3c.dom.Element r=(org.w3c.dom.Element)call(current,"root",new Class[]{});staticCall("ObjectTree","createFolder",new Class[]{org.w3c.dom.Element.class,String.class,String.class,String.class},r,"",treeToken(current),"CLIP_RECOVERY_DEST");staticCall("ProjectWrites","savePreservingAssets",new Class[]{storeClass,long.class,codec},store,id,current);String newer=treeToken(call(store,"load",new Class[]{long.class},id));managerAction("Вставить в эту папку");click("Вставить");geometryReady();waitText("Проект изменился после заполнения буфера");click("Понятно");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(newer),"stale clipboard paste refuses overwriting newer project");check(managerField("confirmationDraft")!=null,"failed paste retains guarded confirmation");click("Отмена");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(newer),"Cancel after rejected paste preserves newer project");managerAction("Перечитать список");geometryReady();click("CLIP_DEST");managerAction("Вырезать");geometryReady();
   doc=call(store,"load",new Class[]{long.class},id);String stamp=clipStamp(objectClip(store));context.getSharedPreferences("qa_clip_handoff",0).edit().putLong("project",id).putString("stamp",stamp).putString("token",treeToken(doc)).putString("href",href).commit();check(requests.get()==network,"clipboard operations make no network requests");check("QA_SYSTEM_UNTOUCHED".contentEquals(system.getPrimaryClip().getItemAt(0).getText()),"private clipboard never overwrites system clip");capture("clipboard-before-restart");handoff=true;
  }finally{if(!handoff){staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);if(id>0)call(store,"remove",new Class[]{long.class},id);}call(store,"close",new Class[]{});}
 }
 void clipboardReopen()throws Exception{
  crossProjectClipboardAfterRestart();
  Context context=getTargetContext();android.content.SharedPreferences prefs=context.getSharedPreferences("qa_clip_handoff",0);long id=prefs.getLong("project",-1);check(id>0,"clipboard force-stop handoff exists");Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{Object doc=call(store,"load",new Class[]{long.class},id);check(treeToken(doc).equals(prefs.getString("token","")),"force-stop retains committed XML");Object clip=objectClip(store);check(clip!=null&&clipStamp(clip).equals(prefs.getString("stamp","")),"force-stop retains exact cut clipboard");check((Boolean)clip.getClass().getField("cut").get(clip),"cut mode survives process stop");activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();openManagerFolder("CLIP_RECOVERY_DEST");managerAction("Вставить в эту папку");click("Вставить");geometryReady();waitText("Изменения сохранены");doc=call(store,"load",new Class[]{long.class},id);check(objectClip(store)==null,"recovered cut consumed atomically");org.w3c.dom.Element dest=element(doc,"clip_dest");check(dest.getParentNode() instanceof org.w3c.dom.Element&&((org.w3c.dom.Element)dest.getParentNode()).getElementsByTagNameNS("*","name").item(0).getTextContent().equals("CLIP_RECOVERY_DEST"),"recovered cut moves original destination group");check(element(doc,"clip_source").getParentNode()==dest,"recovered hierarchy retains original source");check(dest.getElementsByTagNameNS("*","Placemark").getLength()==3,"recovered hierarchy retains original and two copies");check(assets(doc).size()==1&&Arrays.equals(assets(doc).get(prefs.getString("href","")),new byte[]{1,2,3,4}),"recovered copies keep payload bytes");check(managerField("folder").equals("0"),"recovered paste remaps the open destination");final Activity pasted=activity;runOnMainSync(()->pasted.finish());activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();check(managerField("folder").equals("0"),"reopened manager uses the committed folder and revision");uniqueIds((org.w3c.dom.Element)call(doc,"root",new Class[]{}),new HashSet<String>());capture("clipboard-after-restart");
  }finally{staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);if(activity!=null){final Activity last=activity;runOnMainSync(new Runnable(){public void run(){last.finish();}});}call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});prefs.edit().clear().commit();}
 }

 List<String> managerKeys(final String field)throws Exception{final List<String> out=new ArrayList<>();runOnMainSync(new Runnable(){public void run(){try{Field f=activity.getClass().getDeclaredField(field);f.setAccessible(true);Collection data=(Collection)f.get(activity);for(Object value:data)out.add(value instanceof String?(String)value:(String)value.getClass().getField("key").get(value));}catch(Exception e){throw new RuntimeException(e);}}});return out;}
 Object managerField(String name)throws Exception{Field f=activity.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(activity);}
 void setListingForm(final String query,final int kind,final int visibility,final int sort,final boolean recursive,final boolean first)throws Exception{
  setListingForm(query,kind,visibility,sort,recursive,first,0);
 }
 void setListingForm(final String query,final int kind,final int visibility,final int sort,final boolean recursive,final boolean first,final int field)throws Exception{
  click("Поиск и фильтры");inputs(query);runOnMainSync(new Runnable(){public void run(){List<android.widget.Spinner> spinners=new ArrayList<>();List<android.widget.CheckBox> boxes=new ArrayList<>();listingWidgets(activeDialogRoot(),spinners,boxes);if(spinners.size()!=4||boxes.size()!=2)throw new AssertionError("listing controls missing");spinners.get(0).setSelection(field);spinners.get(1).setSelection(kind);spinners.get(2).setSelection(visibility);spinners.get(3).setSelection(sort);boxes.get(0).setChecked(recursive);boxes.get(1).setChecked(first);}});click("Применить");waitForIdleSync();
 }
 void listingWidgets(android.view.View v,List<android.widget.Spinner> spinners,List<android.widget.CheckBox> boxes){if(v instanceof android.widget.Spinner){spinners.add((android.widget.Spinner)v);return;}if(v instanceof android.widget.CheckBox)boxes.add((android.widget.CheckBox)v);if(v instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)v;for(int i=0;i<group.getChildCount();i++)listingWidgets(group.getChildAt(i),spinners,boxes);}}
 void resetListing()throws Exception{click("Поиск и фильтры");click("Сбросить");}
 Object dateQuery()throws Exception{Object options=managerField("viewOptions");return options.getClass().getField("dates").get(options);}
 void dateForm(final int mode,String from,String to)throws Exception{
  click("Даты KML");runOnMainSync(new Runnable(){public void run(){List<android.widget.Spinner> spinners=new ArrayList<>();List<android.widget.CheckBox> boxes=new ArrayList<>();listingWidgets(activeDialogRoot(),spinners,boxes);if(spinners.size()!=1)throw new AssertionError("date mode spinner missing");spinners.get(0).setSelection(mode);}});waitForIdleSync();inputs(from,to);
 }
 void setDates(int mode,String from,String to)throws Exception{dateForm(mode,from,to);click("Применить");waitForIdleSync();}
 void managerDates()throws Exception{
  Context context=getTargetContext();installTileFixture();int network=requests.get();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;boolean handoff=false;
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2' xmlns:gx='http://www.google.com/kml/ext/2.2'><Document><Style id='date_style'><LineStyle><color>ff123456</color></LineStyle></Style><Folder id='date_group'><name>D_GROUP</name><TimeStamp><when>2024-02-29</when></TimeStamp><Placemark><name>D_CHILD</name><Point><coordinates>1,2,3</coordinates></Point></Placemark></Folder><Placemark id='date_offset'><name>D_OFFSET</name><description>Северная переправа</description><styleUrl>#date_style</styleUrl><TimeStamp><when>2024-03-01T00:30:00+03:00</when></TimeStamp><Point><coordinates>10,20,123</coordinates></Point></Placemark><Placemark><name>D_DAY</name><TimeStamp><when>2024-03-01</when></TimeStamp><Point><coordinates>1,2,3</coordinates></Point></Placemark><Placemark id='date_span'><name>D_SPAN</name><TimeSpan><begin>2024-02-28</begin><end>2024-03-02</end></TimeSpan><LineString><coordinates>1,2,3 4,5,6</coordinates></LineString></Placemark><Placemark><name>D_OLD</name><TimeStamp><when>2023-12-31</when></TimeStamp><Point><coordinates>1,2,3</coordinates></Point></Placemark><Placemark><name>D_NONE</name><Point><coordinates>1,2,3</coordinates></Point></Placemark><Placemark><name>D_BAD</name><TimeStamp><when>2024-02-30</when></TimeStamp><Point><coordinates>1,2,3</coordinates></Point></Placemark><Placemark><name>D_OPEN_BEGIN</name><TimeSpan><begin>2024-03-02</begin></TimeSpan><Point><coordinates>1,2,3</coordinates></Point></Placemark><Placemark><name>D_OPEN_END</name><TimeSpan><end>2024-02-28</end></TimeSpan><Point><coordinates>1,2,3</coordinates></Point></Placemark><Placemark><name>D_MONTH</name><TimeStamp><when>2024-02</when></TimeStamp><Point><coordinates>1,2,3</coordinates></Point></Placemark><Placemark><name>D_YEAR</name><TimeStamp><when>2024</when></TimeStamp><Point><coordinates>1,2,3</coordinates></Point></Placemark><Folder id='date_dest'><name>D_DEST</name></Folder><Placemark><name>D_GX</name><gx:TimeStamp><when>2024-02-29</when></gx:TimeStamp><Point><coordinates>1,2,3</coordinates></Point></Placemark><Placemark><name>D_EMPTYSPAN</name><TimeSpan/><Point><coordinates>1,2,3</coordinates></Point></Placemark></Document></kml>";
  try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));Object media=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"date_offset"),"date.jpg","image/jpeg",new byte[]{8,4,2,1});String href=value(media,"href");id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_DATES");doc=call(store,"load",new Class[]{long.class},id);byte[] before=(byte[])call(doc,"xml",new Class[]{});String token=treeToken(doc);
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();check(managerKeys("visible").size()==14,"date default keeps all root rows including unrecognized dates");
   setListingForm("",0,0,0,true,false);setDates(1,"","");check(managerKeys("visible").equals(Arrays.asList("0","1","2","3","4","7","8","9","10")),"own valid KML dates recognized without child inheritance");setDates(3,"","");check(managerKeys("visible").equals(Arrays.asList("0/0","5","11","12")),"undated excludes unsupported/malformed and ignores gx/view time");setDates(4,"","");check(managerKeys("visible").equals(Arrays.asList("6","13")),"unrecognized date has separate filter");
   dateForm(2,"2024-02-30","2024-03-01");click("Применить");waitText("Несуществующая дата");check(dateQuery().getClass().getField("mode").getInt(dateQuery())==4,"invalid date leaves prior options and dialog intact");inputs("2024-03-02","2024-03-01");click("Применить");waitText("Начало периода позже конца");inputs("","");click("Применить");waitText("Укажите хотя бы одну границу периода");inputs("2024-02-29","2024-02-29");click("Применить");check(managerKeys("visible").equals(Arrays.asList("0","1","3","9","10")),"UTC day includes shifted instant partial month/year and intersecting span");
   setDates(2,"2024-03-01","2024-03-01");check(managerKeys("visible").equals(Arrays.asList("2","3","10")),"next day excludes prior UTC instant and February precision");setDates(2,"2024-03-02","");check(managerKeys("visible").equals(Arrays.asList("3","7","10")),"lower-only bound includes open beginning");setDates(2,"","2023-12-31");check(managerKeys("visible").equals(Arrays.asList("4","8")),"upper-only bound includes open end");
   click("Даты KML");click("Сбросить даты");check(managerKeys("visible").size()==15,"date reset retains recursive listing");setDates(2,"2024-02-29","2024-02-29");dateForm(2,"2025-01-01","2025-01-01");click("Отмена");check(managerKeys("visible").equals(Arrays.asList("0","1","3","9","10")),"cancelled date input keeps applied range");
   resetListing();openManagerFolder("D_GROUP");setDates(1,"","");check(managerKeys("visible").isEmpty(),"child never inherits folder date");click("Вверх");check(dateQuery().getClass().getField("mode").getInt(dateQuery())==0,"navigation clears date restriction");click("D_OFFSET");managerAction("Копировать");geometryReady();String fingerprint=clipStamp(objectClip(store));setDates(2,"2024-02-29","2024-02-29");setListingForm("переправа",2,0,1,true,false,1);check(managerKeys("visible").equals(Arrays.asList("1")),"description/type/recursive/sort combine without losing date filter");check(clipStamp(objectClip(store)).equals(fingerprint),"date and description filters preserve clipboard token");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"all date view changes leave persisted XML exactly unchanged");
   managerAction("Перенести выбранное");click("Корень проекта / D_DEST");click("Перенести");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(element(doc,"date_offset").getParentNode()==element(doc,"date_dest"),"date-filtered move targets source identity");check(managerKeys("visible").equals(Arrays.asList("10/0")),"filtered result rebuilds source path after move");check(directElement(directElement(element(doc,"date_offset"),"TimeStamp"),"when").getTextContent().equals("2024-03-01T00:30:00+03:00"),"date metadata and original offset preserved");check(kmlCoordinate(doc,"date_offset").equals("10,20,123")&&kmlCoordinate(doc,"date_span").equals("1,2,3 4,5,6"),"date-filtered write preserves geometry and altitude");check(directElement(element(doc,"date_offset"),"styleUrl").getTextContent().equals("#date_style"),"date-filtered write preserves shared style");check(links(doc,"date_offset").size()==1&&Arrays.equals(assets(doc).get(href),new byte[]{8,4,2,1}),"date-filtered write preserves media records and bytes");
   click("D_OFFSET");managerAction("Копировать");geometryReady();fingerprint=clipStamp(objectClip(store));setDates(2,"2025-01-01","2025-01-01");check(managerKeys("visible").isEmpty()&&managerKeys("selected").equals(Arrays.asList("10/0")),"date filter retains selection outside result");managerAction("Удалить выбранное");waitText("Выбранных строк вне списка: 1");click("Отмена");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(treeToken(doc)),"cancelled hidden-selection deletion preserves date object");
   setDates(2,"2024-02-29","2024-02-29");click("Даты KML");capture("manager-dates-dialog");click("Отмена");context.getSharedPreferences("qa_dates_handoff",0).edit().putLong("project",id).putString("token",treeToken(doc)).putString("clip",fingerprint).putString("href",href).commit();check(requests.get()==network,"date search and operations make no new network requests");capture("manager-dates-before-restart");handoff=true;
  }finally{if(!handoff){staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);if(id>0)call(store,"remove",new Class[]{long.class},id);}call(store,"close",new Class[]{});}
 }
 void managerDatesReopen()throws Exception{
  Context context=getTargetContext();android.content.SharedPreferences prefs=context.getSharedPreferences("qa_dates_handoff",0);long id=prefs.getLong("project",-1);check(id>0,"date force-stop handoff exists");Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{Object doc=call(store,"load",new Class[]{long.class},id);activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();Object dates=dateQuery();check(dates.getClass().getField("mode").getInt(dates)==2,"date mode survives force-stop");check(dates.getClass().getField("from").get(dates).equals("2024-02-29")&&dates.getClass().getField("to").get(dates).equals("2024-02-29"),"UTC range survives force-stop");check(managerKeys("visible").equals(Arrays.asList("10/0")),"date and description combined result survives process stop");check(managerKeys("selected").isEmpty(),"destructive selection not restored with date filters");check(treeToken(doc).equals(prefs.getString("token",""))&&clipStamp(objectClip(store)).equals(prefs.getString("clip","")),"reopening date view preserves XML and clipboard");check(Arrays.equals(assets(doc).get(prefs.getString("href","")),new byte[]{8,4,2,1}),"date view restart preserves attachment bytes");capture("manager-dates-after-restart");click("Даты KML");click("Сбросить даты");check(managerKeys("visible").equals(Arrays.asList("10/0")),"date-only reset retains description filter");check(dateQuery().getClass().getField("mode").getInt(dateQuery())==0,"date reset stored");resetListing();check(managerKeys("visible").size()==13,"full reset restores root including absent/unrecognized dates");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(prefs.getString("token","")),"date restoration and resets never write XML");
  }finally{staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);if(activity!=null){final Activity last=activity;runOnMainSync(new Runnable(){public void run(){last.finish();}});}call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});prefs.edit().clear().commit();}
 }

 void clickPreference(String title)throws Exception{
  for(int action:new int[]{AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD})
   for(int index=0;index<8&&!visibleText(title);index++){
    if(!scrollNode(getUiAutomation().getRootInActiveWindow(),action))break;
    Thread.sleep(300);
   }
  AccessibilityNodeInfo node=waitText(title);
  while(node!=null&&!node.isClickable())node=node.getParent();
  check(node!=null&&node.isEnabled()&&node.isVisibleToUser()
      &&node.performAction(AccessibilityNodeInfo.ACTION_CLICK),"click preference row "+title);
  waitForIdleSync();Thread.sleep(600);
 }
 void mapMenuGroups()throws Exception{
  Context ctx=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(ctx);
  long id=-1;
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MAP_MENU");
   activity=startActivitySync(new Intent().setClassName(ctx.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
      .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   stableMainMap();
   acknowledgeImmersiveEducation();
   clickDescription("Карты");
   waitText("Доступные карты");
   check(find(getUiAutomation().getRootInActiveWindow(),"Масштаб карты",true)==null,"compact map menu hides detail groups");
   click("Опции");
   click("Масштабная линейка");
   check(!activity.getPreferences(0).getBoolean("show_scale_bar",true),"map scale bar switch uses the saved display preference");
   check(visibleText("Масштабная линейка"),"scale bar switch leaves the expanded maps menu open");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   clickDescription("Карты");click("Опции");
   android.view.accessibility.AccessibilityNodeInfo row=waitText("Масштабная линейка");
   check(row.isCheckable()&&!row.isChecked(),"expanded menu restores the scale bar state");
   click("Масштаб карты");
   check(activity.getPreferences(0).getBoolean("show_scale_value",false),"map scale value is independent");
   check(visibleText("Масштаб карты"),"numeric scale switch leaves the expanded maps menu open");
   check(!visibleText("Название карты"),"map menu no longer offers the removed map name display");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   clickDescription("Карты");click("Опции");
   for(int move=0;move<4&&!visibleText("Информеры");move++){
    if(!scrollNode(getUiAutomation().getRootInActiveWindow(),AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))break;
    Thread.sleep(250);
   }
   waitText("Информеры");
   capture("expanded-map-menu");
   click("Настройки");
   waitText("Экран");
   clickPreference("Управление масштабом");
   waitText("Кнопки");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   waitText("Экран");
   boolean pinch=activity.getPreferences(0).getBoolean("zoom_pinch",true);
   clickPreference("Масштабирование жестом");
   waitForIdleSync();
   check(activity.getPreferences(0).getBoolean("zoom_pinch",true)!=pinch,"canvas gesture updates the map preference");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   clickDescription("Карты");click("Опции");click("Настройки");
   clickPreference("Масштабирование жестом");waitForIdleSync();
   check(activity.getPreferences(0).getBoolean("zoom_pinch",true)==pinch,"reopened category preserves gesture selection");
   int density=activity.getPreferences(0).getInt("grid_density",1);
   boolean labels=activity.getPreferences(0).getBoolean("grid_minor_labels",true);
   clickPreference("Вид координатных сеток");waitText("Уровень плотности");
   waitText("OK");
   mapEvidence("settings-grid-reference","after","Вид координатных сеток","reference headings, radio choices, labels and OK");
   click("Высокий");waitForIdleSync();
   check(activity.getPreferences(0).getInt("grid_density",1)==2,"reference grid density is saved immediately");
   click("Отобразить надписи на вспомогательных линиях");waitForIdleSync();
   check(activity.getPreferences(0).getBoolean("grid_minor_labels",true)!=labels,"reference minor labels save immediately");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   clickPreference("Вид координатных сеток");waitText("Уровень плотности");
   android.view.accessibility.AccessibilityNodeInfo high=waitText("Высокий");
   check(high.isCheckable()&&high.isChecked(),"grid density survives closing the editor");
   String[] densities={"Низкий","Средний","Высокий"};
   click(densities[density]);click("Отобразить надписи на вспомогательных линиях");
   click("OK");

   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);

  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }
 void explorerPaths()throws Exception{
  Context ctx=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(ctx);
  long id=-1;
  try{
   String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document>"
      +"<Folder><name>QA_PARENT</name><Folder><name>QA_CHILD</name></Folder></Folder></Document></kml>";
   Object project=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},project,"QA_PATHS");
   activity=startActivitySync(new Intent().setClassName(ctx.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity")
       .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   geometryReady();
   openManagerFolder("QA_PARENT");
   openManagerFolder("QA_CHILD");
   click("Корень проекта  ›  QA_PARENT  ›  QA_CHILD");
   waitText("Перейти к папке");
   click("QA_PARENT");
   check("0".equals(managerField("folder")),"breadcrumb selects the exact ancestor key");
   click("2 панели");
   clickDescription("Открыть · QA_CHILD");
   click("Корень проекта  ›  QA_PARENT  ›  QA_CHILD");
   waitText("Перейти к папке");click("Корень проекта");
   check("".equals(managerField("folder")),"left pane can jump directly to root");
   click("Куда · QA_PARENT");
   check("0".equals(managerField("folder")),"ancestor navigation keeps the other pane at its folder");
   capture("explorer-folder-paths");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }
 void explorerPanes()throws Exception{
  Context ctx=getTargetContext();
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document>"
     +"<Folder id='a'><name>QA_A</name><Placemark id='p'><name>QA_ITEM</name><Point><coordinates>12,50</coordinates></Point></Placemark></Folder>"
     +"<Folder id='b'><name>QA_B</name></Folder></Document></kml>";
  Object store=storeClass.getConstructor(Context.class).newInstance(ctx);
  long id=-1;
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_PANES");
   activity=startActivitySync(new Intent().setClassName(ctx.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity")
      .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   geometryReady();
   click("2 панели");
   clickDescription("Открыть · QA_A");
   clickDescription("Открыть · QA_B");
   check((Boolean)managerField("rightActive")&&"1".equals(managerField("folder")),"second pane owns its folder");
   check(waitText("Папка пуста.")!=null,"empty destination shows the reference caption");
   mapEvidence("explorer-empty-dual","after","Открыть · QA_B","empty destination beside populated source");
   click("Откуда · QA_A");
   click("QA_ITEM");
   click("Копировать →");
   waitText("Создать копии из буфера?");
   click("Отмена");
   check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(treeToken(doc)),"cancel leaves both folders unchanged");
   click("Откуда · QA_A");
   click("Копировать →");
   waitText("Создать копии из буфера?");
   click("Вставить");
   geometryReady();
   check((Boolean)managerField("rightActive")&&managerKeys("visible").size()==1,"copy appears in the destination pane");
   waitForIdleSync();
   check(find(getUiAutomation().getRootInActiveWindow(),"Папка пуста.",true)==null,
      "the empty caption clears when copying populates the destination");
   click("Откуда · QA_A");
   check(managerKeys("visible").size()==1&&"0".equals(managerField("folder")),"copy retains original source and path");
   click("Куда · QA_B");
   managerAction("Выбрать показанные");
   click("← Перенести");
   waitText("Перенести из буфера?");
   click("Вставить");
   geometryReady();
   check(!(Boolean)managerField("rightActive")&&managerKeys("visible").size()==2,"reverse cut returns to left folder");
   click("Куда · QA_B");
   check(managerKeys("visible").isEmpty(),"cut consumed exactly the selected copy");
   capture("explorer-two-panes");
   click("1 список");
   check(!(Boolean)managerField("dual")&&"0".equals(managerField("folder")),"single list retains left folder");
   setListingForm("QA_NO_MATCH",0,0,0,false,false);
   check(managerKeys("visible").isEmpty(),"search has no matches in the populated folder");
   waitForIdleSync();
   check(find(getUiAutomation().getRootInActiveWindow(),"Папка пуста.",true)==null,
      "filtered results do not describe the folder as empty");
   resetListing();
   click("Вверх");
   openManagerFolder("QA_B");
   check(waitText("Папка пуста.")!=null,"single list shows the same empty folder caption");
   mapEvidence("explorer-empty-single","after","Открыть · QA_B","empty folder in single list");
   click("Вверх");
   waitForIdleSync();
   check(find(getUiAutomation().getRootInActiveWindow(),"Папка пуста.",true)==null,
      "returning to the populated root clears the empty caption");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }
 void managerFilters()throws Exception{
  Context context=getTargetContext();installTileFixture();int network=requests.get();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;boolean handoff=false;
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Style id='filter_style'><LineStyle><color>ff00ff00</color></LineStyle></Style><Folder id='hidden'><name>Скрытая папка</name><visibility>0</visibility><Placemark id='hidden_point'><name>Ёлка</name><description><![CDATA[У <b>северного</b>&nbsp;моста &#x401;ж. <a href='https://private.invalid/url-secret'>Берег</a><script>script-secret</script>]]></description><visibility>1</visibility><Point><coordinates>1,2,3</coordinates></Point></Placemark><Placemark id='hidden_line'><name>Маршрут</name><LineString><coordinates>1,2 2,3</coordinates></LineString></Placemark></Folder><Placemark id='beta'><name>Бета</name><description>Северный мост</description><Point><coordinates>3,4,5</coordinates></Point></Placemark><Placemark id='alpha'><name>Альфа</name><styleUrl>#filter_style</styleUrl><Point><coordinates>10,20,123</coordinates></Point></Placemark><Placemark id='area'><name>Область</name><Polygon><outerBoundaryIs><LinearRing><coordinates>0,0 2,0 2,2 0,0</coordinates></LinearRing></outerBoundaryIs></Polygon></Placemark><Folder id='destination'><name>Назначение</name></Folder><Placemark id='alpha_line'><name>Альфа</name><LineString><coordinates>4,5 5,6</coordinates></LineString></Placemark><Placemark id='mixed'><name>Смешанный</name><MultiGeometry><Point><coordinates>1,2</coordinates></Point><LineString><coordinates>1,2 3,4</coordinates></LineString></MultiGeometry></Placemark></Document></kml>";
  try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));Object media=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"alpha"),"filter.jpg","image/jpeg",new byte[]{9,7,5,3});String href=value(media,"href");id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_FILTERS");doc=call(store,"load",new Class[]{long.class},id);byte[] before=(byte[])call(doc,"xml",new Class[]{});String token=treeToken(doc);
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();check(managerKeys("visible").equals(Arrays.asList("0","1","2","3","4","5","6")),"default list retains source keys/order");
   click("Действия");click("Включить быструю прокрутку");
   check(context.getSharedPreferences("object-manager-view",0).getBoolean("manager_fast_scroll",false),"manager applies the reference fast-scroll option");
setListingForm("северного моста еж",0,0,0,true,false,0);check(managerKeys("visible").isEmpty(),"name-only does not search description");setListingForm("северного моста еж",0,0,0,true,false,1);check(managerKeys("visible").equals(Arrays.asList("0/0")),"description matches inline HTML numeric entities and Russian e/yo");setListingForm("url-secret",0,0,0,true,false,1);check(managerKeys("visible").isEmpty(),"description search excludes link attributes");setListingForm("script-secret",0,0,0,true,false,2);check(managerKeys("visible").isEmpty(),"description search excludes scripts");setListingForm("берег",2,2,1,true,false,1);check(managerKeys("visible").equals(Arrays.asList("0/0")),"description combines with kind/inherited visibility");setListingForm("елка",0,0,0,true,false,2);check(managerKeys("visible").equals(Arrays.asList("0/0")),"combined scope includes name");click("Поиск и фильтры");inputs("cancelled");click("Отмена");check(managerKeys("visible").equals(Arrays.asList("0/0")),"cancel leaves committed search options");resetListing();check(((Integer)managerField("viewOptions").getClass().getField("searchField").get(managerField("viewOptions")))==0,"reset returns to name-only search");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"description search preserves entire persisted XML");click("Бета");mapEvidence("manager-filter","before","Поиск и фильтры","selection and unfiltered list");setListingForm("альфа",2,0,1,true,false);check(managerKeys("visible").equals(Arrays.asList("2")),"name/type filter excludes same-name line and retains source key");check(managerKeys("selected").equals(Arrays.asList("1")),"filter preserves previous hidden selection");waitText("Выбрано: 1 · вне списка: 1");mapEvidence("manager-filter","after","Поиск и фильтры","same-name line filtered out and previous selection retained");mapEvidence("manager-select","before","Выбрать показанные","one hidden selection");managerAction("Выбрать показанные");check(new HashSet<String>(managerKeys("selected")).equals(new HashSet<String>(Arrays.asList("1","2"))),"select shown adds only filtered rows");mapEvidence("manager-select","after","Выбрать показанные","one visible and one hidden selection");managerAction("Удалить выбранное");waitText("Выбранных строк вне списка: 1");waitText("Будет удалено объектов и папок: 2");click("Отмена");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"cancelled filtered deletion leaves XML intact");
   managerAction("Снять весь выбор");check(managerKeys("selected").isEmpty(),"clear all clears hidden and shown selection");
   SharedPreferences managerView=context.getSharedPreferences("object-manager-view",0);
   boolean preview=managerView.getBoolean("folder_preview",false);
   try{
    resetListing();
    click("Бета");
    managerAction("Режим отображения");click("Предварительный просмотр");waitText("Северный мост");
    check(managerView.getBoolean("folder_preview",false),"object manager preview mode persisted");
    check(managerKeys("selected").equals(Arrays.asList("1")),"preview retains the selected object");
    managerAction("Режим отображения");click("Список");
    check(!managerView.getBoolean("folder_preview",false),"object manager returns to list");
    longManagerRow("Бета",false);click("Изменить точки");waitText("Редактировать на карте");
    sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("Объекты проекта");geometryReady();
    check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
      "preview and cancelling the point editor leave the project unchanged");
    managerAction("Снять весь выбор");
   }finally{managerView.edit().putBoolean("folder_preview",preview).commit();}
   click("Альфа");managerAction("Сортировать по");click("Название Я–А");check(managerKeys("selected").equals(Arrays.asList("2")),"descending view sort retains selected original address");check(!managerKeys("visible").equals(Arrays.asList("0","1","2","3","4","5","6")),"descending sort changes display order");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"view operations never reorder persisted XML");setListingForm("альфа",2,0,1,true,false);managerAction("Перенести выбранное");click("Корень проекта / Назначение");click("Перенести");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(element(doc,"alpha").getParentNode()==element(doc,"destination"),"filtered/sorted move addresses original point");check(element(doc,"beta").getParentNode()==call(doc,"root",new Class[]{})&&element(doc,"alpha_line").getParentNode()==call(doc,"root",new Class[]{}),"filtered move leaves hidden selection cleared and same-name line untouched");check(kmlCoordinate(doc,"alpha").equals("10,20,123"),"filtered move retains altitude");check(value(link(doc,"alpha","filter.jpg"),"href").equals(href)&&Arrays.equals(assets(doc).get(href),new byte[]{9,7,5,3}),"filtered move retains attachment metadata and bytes");check(directElement(element(doc,"alpha"),"styleUrl").getTextContent().equals("#filter_style"),"filtered move retains style reference");check(managerKeys("visible").equals(Arrays.asList("3/0")),"recursive result rebases to saved source tree after move");
   click("Альфа");managerAction("Копировать");geometryReady();String stamp=clipStamp(objectClip(store));setListingForm("",0,0,3,false,true);check(clipStamp(objectClip(store)).equals(stamp),"sorting/filtering preserves clipboard identity");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(treeToken(doc)),"view options preserve clipboard source token");managerAction("Вставить в эту папку");click("Вставить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(((List)call(doc,"features",new Class[]{boolean.class},false)).size()==8,"copy from filtered result adds exactly one feature");check(assets(doc).size()==1&&Arrays.equals(assets(doc).get(href),new byte[]{9,7,5,3}),"filtered clipboard copy retains shared payload");
   setListingForm("",0,2,3,true,false);check(managerKeys("visible").equals(Arrays.asList("0","0/0","0/1")),"visibility filter includes hidden folder and inherited-hidden children");setListingForm("not-found",0,0,1,true,false);check(managerKeys("visible").isEmpty(),"empty results shown without losing tree");managerAction("Выбрать показанные");check(managerKeys("selected").isEmpty(),"select shown on empty result selects nothing");resetListing();check(managerKeys("visible").size()==7,"reset restores full current folder after copy");
   setListingForm("скрытая",1,0,2,true,false);openManagerFolder("Скрытая папка");Object options=managerField("viewOptions");check(options.getClass().getField("query").get(options).equals("")&&options.getClass().getField("kind").getInt(options)==0&&!options.getClass().getField("recursive").getBoolean(options),"opening search result resets filters for folder contents");check(managerField("folder").equals("0")&&managerKeys("visible").size()==2,"opening filtered folder navigates to its real children");setListingForm("северного моста еж",2,2,1,true,false,1);check(managerKeys("visible").equals(Arrays.asList("0/0")),"description filter handoff has source key");click("Ёлка");check(managerKeys("selected").size()==1,"handoff intentionally contains transient selection");doc=call(store,"load",new Class[]{long.class},id);context.getSharedPreferences("qa_filters_handoff",0).edit().putLong("project",id).putString("token",treeToken(doc)).putString("clip",clipStamp(objectClip(store))).putString("href",href).commit();check(requests.get()==network,"listing operations make no network requests");capture("manager-filters-before-restart");handoff=true;
  }finally{if(!handoff){staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);if(id>0)call(store,"remove",new Class[]{long.class},id);}call(store,"close",new Class[]{});}
 }
 android.view.View contextRowView(android.view.View view,String title,boolean openButton){
  if(view instanceof android.widget.CheckBox&&((android.widget.CheckBox)view).getText().toString().startsWith(title+"\n")){
   if(!openButton)return view;android.view.ViewGroup line=(android.view.ViewGroup)view.getParent();for(int i=0;i<line.getChildCount();i++){android.view.View child=line.getChildAt(i);if(child instanceof android.widget.Button&&((android.widget.Button)child).getText().toString().equals("Открыть"))return child;}return null;
  }
  if(view instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)view;for(int i=0;i<group.getChildCount();i++){android.view.View found=contextRowView(group.getChildAt(i),title,openButton);if(found!=null)return found;}}return null;
 }
 void longManagerRow(final String title,final boolean openButton)throws Exception{
  waitForIdleSync();final int[] xy=new int[2];final boolean[] ready={false};runOnMainSync(new Runnable(){public void run(){android.view.View target=contextRowView(activity.getWindow().getDecorView(),title,openButton);if(target!=null&&target.isShown()&&target.isEnabled()&&target.getWidth()>0&&target.getHeight()>0){target.getLocationOnScreen(xy);xy[0]+=target.getWidth()/2;xy[1]+=target.getHeight()/2;ready[0]=true;}}});check(ready[0],"long-press target found "+title);
  long time=android.os.SystemClock.uptimeMillis();android.view.MotionEvent down=android.view.MotionEvent.obtain(time,time,android.view.MotionEvent.ACTION_DOWN,xy[0],xy[1],0);down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);check(getUiAutomation().injectInputEvent(down,true),"real context DOWN injected");down.recycle();Thread.sleep(android.view.ViewConfiguration.getLongPressTimeout()+300);
  android.view.MotionEvent up=android.view.MotionEvent.obtain(time,android.os.SystemClock.uptimeMillis(),android.view.MotionEvent.ACTION_UP,xy[0],xy[1],0);up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);check(getUiAutomation().injectInputEvent(up,true),"real context UP injected");up.recycle();waitText("Действия с выбором");
 }
 void managerContext()throws Exception{
  Context context=getTargetContext();installTileFixture();int network=requests.get();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;boolean handoff=false;
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Style id='ctx_style'/><Folder id='ctx_group'><name>CTX_GROUP</name><Placemark id='ctx_child'><name>CTX_CHILD</name><Point><coordinates>1,2,3</coordinates></Point></Placemark></Folder><Placemark id='ctx_one'><name>CTX_ONE</name><description>CTX_NOTE</description><styleUrl>#ctx_style</styleUrl><Point><coordinates>10,20,123</coordinates></Point></Placemark><Placemark id='ctx_two'><name>CTX_TWO</name><Point><coordinates>30,40,456</coordinates></Point></Placemark></Document></kml>";
  try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));Object media=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"ctx_one"),"context.jpg","image/jpeg",new byte[]{6,4,2,1});String href=value(media,"href");id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_CONTEXT");doc=call(store,"load",new Class[]{long.class},id);String token=treeToken(doc);byte[] before=(byte[])call(doc,"xml",new Class[]{});
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();longManagerRow("CTX_ONE",false);check(managerKeys("selected").equals(Arrays.asList("1")),"long press selects unselected object exactly once without click toggle");waitText("Действия с выбором · 1 · вне списка 0");click("Отмена");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(token),"opening/cancelling context never writes XML");
   openManagerFolder("CTX_GROUP");click("CTX_CHILD");click("Вверх");check(new HashSet<String>(managerKeys("selected")).equals(new HashSet<String>(Arrays.asList("1","0/0"))),"fixture selection spans current root and hidden child");longManagerRow("CTX_ONE",false);waitText("Действия с выбором · 2 · вне списка 1");check(managerKeys("selected").size()==2,"long press of selected row retains hidden selection");capture("context-batch-menu");click("Переименовать выбранное");waitText("Выберите один объект");click("Понятно");check(managerKeys("selected").size()==2,"multi-selection rename refusal preserves selection");
   longManagerRow("CTX_ONE",false);click("Удалить выбранное");waitText("Выбранных строк вне списка: 1");click("Отмена");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"cancelled context delete preserves XML and hidden objects");longManagerRow("CTX_ONE",false);click("Копировать");geometryReady();Object clip=objectClip(store);check(new HashSet((List)clip.getClass().getField("keys").get(clip)).equals(new HashSet<String>(Arrays.asList("1","0/0"))),"context copy includes explicitly displayed hidden selection");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"context copy does not write XML");
   longManagerRow("CTX_TWO",false);waitText("Действия с выбором · 1 · вне списка 0");check(managerKeys("selected").equals(Arrays.asList("2")),"long press unselected row replaces earlier selection including hidden rows");click("Переименовать выбранное");check(dialogInput().equals("CTX_TWO"),"context rename targets held object");inputs("CTX_RENAMED");click("Сохранить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(element(doc,"ctx_two").getElementsByTagNameNS("*","name").item(0).getTextContent().equals("CTX_RENAMED"),"context rename committed to correct stable id");check(kmlCoordinate(doc,"ctx_two").equals("30,40,456"),"context rename preserves altitude");
   longManagerRow("CTX_ONE",false);click("Изменить описание");inputs("Context edited 😀");click("Сохранить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(sourceDescription(doc,"1").equals("Context edited 😀"),"description editor works from real context gesture");check(links(doc,"ctx_one").size()==1&&Arrays.equals(assets(doc).get(href),new byte[]{6,4,2,1}),"context description keeps attachment bytes");longManagerRow("CTX_ONE",false);click("Скрыть выбранные");click("Скрыть");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(!(Boolean)call(doc,"visible",new Class[]{org.w3c.dom.Element.class},element(doc,"ctx_one")),"context hide commits visibility");longManagerRow("CTX_ONE",false);click("Показать выбранные");click("Показать");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check((Boolean)call(doc,"visible",new Class[]{org.w3c.dom.Element.class},element(doc,"ctx_one")),"context show restores visibility");
   longManagerRow("CTX_GROUP",true);check(managerField("folder").equals(""),"long press on Open button does not navigate before menu choice");click("Открыть эту папку");check(managerField("folder").equals("0"),"context opens held folder");check(managerKeys("selected").equals(Arrays.asList("0")),"context folder action retains chosen folder selection");click("Вверх");longManagerRow("CTX_ONE",false);click("Вырезать");geometryReady();clip=objectClip(store);check(clip.getClass().getField("cut").getBoolean(clip),"context cut prepares private clipboard without removing source");check(((List)clip.getClass().getField("keys").get(clip)).equals(Arrays.asList("1")),"context cut stores only held row after selection replacement");doc=call(store,"load",new Class[]{long.class},id);check(kmlCoordinate(doc,"ctx_one").equals("10,20,123")&&kmlCoordinate(doc,"ctx_child").equals("1,2,3"),"context operations retain all tested geometry");check(requests.get()==network,"context actions issue no network requests");context.getSharedPreferences("qa_context_handoff",0).edit().putLong("project",id).putString("token",treeToken(doc)).putString("clip",clipStamp(clip)).putString("href",href).commit();capture("context-before-restart");handoff=true;
  }finally{if(!handoff&&id>0)call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});}
 }
 void managerContextReopen()throws Exception{
  Context context=getTargetContext();android.content.SharedPreferences prefs=context.getSharedPreferences("qa_context_handoff",0);long id=prefs.getLong("project",-1);check(id>0,"context process-stop handoff exists");Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{Object doc=call(store,"load",new Class[]{long.class},id);check(treeToken(doc).equals(prefs.getString("token","")),"context XML survives force-stop");check(clipStamp(objectClip(store)).equals(prefs.getString("clip","")),"context cut survives force-stop");check(sourceDescription(doc,"1").equals("Context edited 😀"),"context note survives force-stop");check(links(doc,"ctx_one").size()==1&&Arrays.equals(assets(doc).get(prefs.getString("href","")),new byte[]{6,4,2,1}),"context attachment survives force-stop");activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();check(managerKeys("selected").isEmpty(),"context destructive selection not restored");longManagerRow("CTX_GROUP",true);click("Открыть эту папку");managerAction("Вставить в эту папку");click("Вставить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(objectClip(store)==null,"restored cut consumed after paste");check(element(doc,"ctx_one").getParentNode()==element(doc,"ctx_group"),"restored context cut moves original into folder");check(kmlCoordinate(doc,"ctx_one").equals("10,20,123")&&links(doc,"ctx_one").size()==1,"restored context paste preserves geometry and media");capture("context-after-restart");
  }finally{staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);if(activity!=null){final Activity last=activity;runOnMainSync(new Runnable(){public void run(){last.finish();}});}call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});prefs.edit().clear().commit();}
 }

 String sourceDescription(Object doc,String key)throws Exception{return (String)staticCall("ObjectDescription","read",new Class[]{org.w3c.dom.Element.class,String.class,String.class},call(doc,"root",new Class[]{}),key,treeToken(doc));}
 Object descriptionWrite(Object store,long id,String key,String value,String token)throws Exception{return staticCall("ObjectTreeWrites","apply",new Class[]{storeClass,long.class,String.class,List.class,String.class,String.class},store,id,"description",Arrays.asList(key),value,token);}
 String dialogInput()throws Exception{final String[] text={null};runOnMainSync(new Runnable(){public void run(){List<android.widget.EditText> fields=new ArrayList<>();collectInputs(activeDialogRoot(),fields);if(fields.size()!=1)throw new AssertionError("one description input expected");text[0]=fields.get(0).getText().toString();}});return text[0];}
 String dialogInputError()throws Exception{final String[] text={null};runOnMainSync(new Runnable(){public void run(){List<android.widget.EditText> fields=new ArrayList<>();collectInputs(activeDialogRoot(),fields);if(fields.size()!=1)throw new AssertionError("one description field expected for validation");CharSequence error=fields.get(0).getError();text[0]=error==null?"":error.toString();}});return text[0];}
 void xmlSerializationChecks()throws Exception{
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2' xmlns:x='urn:foreign'><Document><Placemark id='de_unicode' x:value='😀'><name>😀 Name</name><description><![CDATA[😀 literal &#55357;&#56832; <b>HTML</b>]]></description><ExtendedData><x:data>𠀀</x:data></ExtendedData><Point><coordinates>1,2,3</coordinates></Point></Placemark><!--😀--><?passive 😀?></Document></kml>";
  Object original=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));String expected=element(original,"de_unicode").getTextContent();byte[] bytes=(byte[])call(original,"xml",new Class[]{});Object round=codec.getMethod("parse",byte[].class).invoke(null,(Object)bytes);check(element(round,"de_unicode").getTextContent().equals(expected),"Android serialization round-trips non-BMP XML and literal surrogate reference text");check(element(round,"de_unicode").getAttributeNS("urn:foreign","value").equals("😀"),"Android serialization retains supplementary attribute");check(element(original,"de_unicode").getTextContent().equals(expected),"serialization does not mutate original DOM");check(Arrays.equals(bytes,(byte[])call(original,"xml",new Class[]{})),"private Unicode placeholders never affect persisted bytes");
  for(int i=0;i<3;i++){round=codec.getMethod("parse",byte[].class).invoke(null,call(round,"xml",new Class[]{}));check(element(round,"de_unicode").getTextContent().equals(expected),"repeated Android XML round-trip retains exact text "+i);}
  org.w3c.dom.Element description=(org.w3c.dom.Element)element(original,"de_unicode").getElementsByTagNameNS("*","description").item(0);description.setTextContent("invalid\u0001");boolean refused=false;try{call(original,"xml",new Class[]{});}catch(InvocationTargetException error){refused=error.getCause() instanceof IOException;}check(refused,"invalid XML characters rejected before storage");description.setTextContent("invalid\ud800");refused=false;try{call(original,"xml",new Class[]{});}catch(InvocationTargetException error){refused=error.getCause() instanceof IOException;}check(refused,"isolated surrogate rejected before storage");
 }
 void descriptionAtomicChecks()throws Exception{
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());long id=-1;SQLiteDatabase db=null;
  try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)"<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Placemark id='de_atomic'><name>Atomic</name><description>NOTE</description><Point><coordinates>1,2,3</coordinates></Point></Placemark></Document></kml>".getBytes("UTF-8"));Object media=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"de_atomic"),"keep.jpg","image/jpeg",new byte[]{4,3,2,1});String href=value(media,"href");id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_DESCRIPTION_ATOMIC");doc=call(store,"load",new Class[]{long.class},id);String token=treeToken(doc),note=sourceDescription(doc,"0");byte[] before=(byte[])call(doc,"xml",new Class[]{});captureClip(store,id,false,Arrays.asList("0"),token);String fingerprint=clipStamp(objectClip(store));db=(SQLiteDatabase)call(store,"getWritableDatabase",new Class[]{});db.execSQL("CREATE TRIGGER qa_description_failure BEFORE INSERT ON payloads WHEN NEW.name<>'' BEGIN SELECT RAISE(ABORT,'qa description failure'); END");
   descriptionWrite(store,id,"0",note,token);check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"description no-op does not write payloads");check(clipStamp(objectClip(store)).equals(fingerprint),"description no-op retains private clipboard");boolean rejected=false;try{descriptionWrite(store,id,"0","changed",token);}catch(InvocationTargetException error){rejected=true;}finally{db.execSQL("DROP TRIGGER qa_description_failure");}check(rejected,"injected attachment payload failure rejects description write");doc=call(store,"load",new Class[]{long.class},id);check(Arrays.equals(before,(byte[])call(doc,"xml",new Class[]{})),"description payload failure rolls back prior XML write");check(Arrays.equals(assets(doc).get(href),new byte[]{4,3,2,1})&&clipStamp(objectClip(store)).equals(fingerprint),"rollback preserves attachment bytes and clipboard");check(!db.inTransaction(),"description rollback closes SQLite transaction");
   descriptionWrite(store,id,"0","CHANGED",token);doc=call(store,"load",new Class[]{long.class},id);String committed=treeToken(doc);check(!committed.equals(token)&&sourceDescription(doc,"0").equals("CHANGED"),"real description commit updates snapshot and source");rejected=false;try{descriptionWrite(store,id,"0","stale",token);}catch(InvocationTargetException error){rejected=error.getCause() instanceof IllegalStateException;}check(rejected,"description refuses stale snapshot");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(committed),"stale description does not overwrite commit");rejected=false;try{pasteClip(store,id,"",committed,fingerprint);}catch(InvocationTargetException error){rejected=error.getCause() instanceof IllegalStateException;}check(rejected,"real description edit invalidates selection clipboard");check(kmlCoordinate(doc,"de_atomic").equals("1,2,3")&&links(doc,"de_atomic").size()==1,"atomic edit preserves geometry and attachment record");
  }finally{if(db!=null)db.execSQL("DROP TRIGGER IF EXISTS qa_description_failure");staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);if(id>0)call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});}
 }
 void managerDescription()throws Exception{
  xmlSerializationChecks();descriptionAtomicChecks();Context context=getTargetContext();installTileFixture();int network=requests.get();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;boolean handoff=false;
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Style id='de_style'><LineStyle><color>ff00ff00</color></LineStyle></Style><Folder id='de_group'><name>DE_GROUP</name><description>GROUP NOTE</description><Placemark id='de_child'><name>DE_CHILD</name><Point><coordinates>1,2,3</coordinates></Point></Placemark></Folder><Placemark id='de_route'><name>DE_ROUTE</name><description><![CDATA[  <b>Initial &amp; note</b>]]></description><TimeStamp><when>2026-10-29</when></TimeStamp><styleUrl>#de_style</styleUrl><LineString><altitudeMode>absolute</altitudeMode><coordinates>10,20,123 11,21,-5</coordinates></LineString></Placemark><Placemark id='de_other'><name>DE_OTHER</name><Point><coordinates>5,6,7</coordinates></Point></Placemark></Document></kml>";
  try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));Object media=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"de_route"),"description.jpg","image/jpeg",new byte[]{8,6,4,2});String href=value(media,"href");id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_DESCRIPTION");doc=call(store,"load",new Class[]{long.class},id);String initial=sourceDescription(doc,"1"),geometry=kmlCoordinate(doc,"de_route");String token=treeToken(doc);byte[] before=(byte[])call(doc,"xml",new Class[]{});
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();managerAction("Изменить описание");waitText("Выберите один объект или папку");click("Понятно");click("DE_ROUTE");click("DE_OTHER");managerAction("Изменить описание");waitText("Выберите один объект или папку");click("Понятно");click("DE_OTHER");managerAction("Изменить описание");check(dialogInput().equals(initial),"dialog shows exact editable source without managed media block");capture("description-dialog");check(!dialogInput().contains("rk-media-"),"managed attachment markup is not editable");inputs("CANCELLED");click("Отмена");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"cancelled description leaves payloads unchanged");
   managerAction("Изменить описание");inputs("<!--rk-media-invalid-->");click("Сохранить");check(dialogInputError().contains("Служебные блоки вложений"),"invalid source reports error on actual EditText and leaves dialog open");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(token),"invalid reserved block stays in dialog without writes");String edited="<b>New note</b> & <a href='https://invalid.example/do-not-fetch'>link</a>\nВторая строка 😀";inputs(edited);click("Сохранить");geometryReady();waitText("Изменения сохранены");doc=call(store,"load",new Class[]{long.class},id);check(sourceDescription(doc,"1").equals(edited),"HTML source Unicode and newline saved through UI");check(kmlCoordinate(doc,"de_route").equals(geometry),"description UI preserves altitude geometry");check(links(doc,"de_route").size()==1&&Arrays.equals(assets(doc).get(href),new byte[]{8,6,4,2}),"UI save preserves managed link and bytes");check(element(doc,"de_route").getElementsByTagNameNS("*","when").item(0).getTextContent().equals("2026-10-29"),"description UI preserves KML date");check(element(doc,"de_route").getElementsByTagNameNS("*","styleUrl").item(0).getTextContent().equals("#de_style"),"description UI preserves shared style reference");
   setListingForm("new note",0,0,0,false,false,1);check(managerKeys("visible").equals(Arrays.asList("1")),"description search index refreshes after edit");click("DE_ROUTE");managerAction("Изменить описание");check(dialogInput().equals(edited),"editor reopens saved source");inputs("");click("Сохранить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(sourceDescription(doc,"1").isEmpty(),"empty source clears note");check(links(doc,"de_route").size()==1&&assets(doc).size()==1,"clearing note retains managed media");check(managerKeys("visible").isEmpty(),"cleared note disappears from active description search");resetListing();click("DE_GROUP");managerAction("Изменить описание");inputs("Folder changed");click("Сохранить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(sourceDescription(doc,"0").equals("Folder changed"),"folder description editable");check(kmlCoordinate(doc,"de_child").equals("1,2,3"),"folder description retains child geometry");
   click("DE_ROUTE");managerAction("Изменить описание");inputs("LOST UPDATE");Object newer=call(store,"load",new Class[]{long.class},id);staticCall("ObjectTree","rename",new Class[]{org.w3c.dom.Element.class,String.class,String.class,String.class},call(newer,"root",new Class[]{}),"2",treeToken(newer),"DE_OTHER_RENAMED");staticCall("ProjectWrites","savePreservingAssets",new Class[]{storeClass,long.class,codec},store,id,newer);String newerToken=treeToken(call(store,"load",new Class[]{long.class},id));click("Сохранить");geometryReady();waitText("Проект изменился");click("Понятно");check(dialogInput().equals("LOST UPDATE"),"failed stale save retains unsaved input");click("Отмена");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(newerToken),"stale dialog does not overwrite external update");managerAction("Перечитать список");geometryReady();click("DE_ROUTE");managerAction("Изменить описание");inputs("PERSISTED NOTE\n<b>passive</b>");click("Сохранить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(sourceDescription(doc,"1").equals("PERSISTED NOTE\n<b>passive</b>"),"final description committed before process stop");check(requests.get()==network,"description editor does not issue network requests");context.getSharedPreferences("qa_description_handoff",0).edit().putLong("project",id).putString("token",treeToken(doc)).putString("href",href).putString("geometry",geometry).commit();capture("description-before-restart");handoff=true;
  }finally{if(!handoff&&id>0)call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});}
 }
 void managerDescriptionReopen()throws Exception{
  Context context=getTargetContext();android.content.SharedPreferences prefs=context.getSharedPreferences("qa_description_handoff",0);long id=prefs.getLong("project",-1);check(id>0,"description force-stop handoff exists");Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{Object doc=call(store,"load",new Class[]{long.class},id);check(treeToken(doc).equals(prefs.getString("token","")),"force-stop preserves committed XML");check(sourceDescription(doc,"1").equals("PERSISTED NOTE\n<b>passive</b>"),"description source survives force-stop");check(sourceDescription(doc,"0").equals("Folder changed"),"folder description survives force-stop");check(kmlCoordinate(doc,"de_route").equals(prefs.getString("geometry","")),"geometry altitudes survive restart");check(links(doc,"de_route").size()==1&&Arrays.equals(assets(doc).get(prefs.getString("href","")),new byte[]{8,6,4,2}),"attachment record and bytes survive restart");activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();check(managerKeys("selected").isEmpty(),"destructive selection not restored");click("DE_ROUTE");managerAction("Изменить описание");check(dialogInput().equals("PERSISTED NOTE\n<b>passive</b>"),"restored UI reads saved passive source");click("Сохранить");geometryReady();check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(prefs.getString("token","")),"UI no-op save after restart retains token");capture("description-after-restart");
  }finally{if(activity!=null){final Activity last=activity;runOnMainSync(new Runnable(){public void run(){last.finish();}});}call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});prefs.edit().clear().commit();}
 }

 void managerFiltersReopen()throws Exception{
  Context context=getTargetContext();android.content.SharedPreferences prefs=context.getSharedPreferences("qa_filters_handoff",0);long id=prefs.getLong("project",-1);check(id>0,"filter process-stop handoff exists");Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{Object doc=call(store,"load",new Class[]{long.class},id);check(treeToken(doc).equals(prefs.getString("token","")),"process stop retains XML after view options");check(clipStamp(objectClip(store)).equals(prefs.getString("clip","")),"view state recovery preserves private clipboard");activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();check(context.getSharedPreferences("object-manager-view",0).getBoolean("manager_fast_scroll",false),"fast-scroll option survives process restart");Object options=managerField("viewOptions");check(managerField("folder").equals("0"),"unchanged project restores last folder");check(options.getClass().getField("query").get(options).equals("северного моста еж"),"description query survives force-stop");check(options.getClass().getField("kind").getInt(options)==2&&options.getClass().getField("visibility").getInt(options)==2&&options.getClass().getField("sort").getInt(options)==1&&options.getClass().getField("recursive").getBoolean(options),"filter/sort/scope survive force-stop");check(options.getClass().getField("searchField").getInt(options)==1,"description search field survives force-stop");check(managerKeys("visible").equals(Arrays.asList("0/0")),"restored result retains source address");check(managerKeys("selected").isEmpty(),"destructive selection deliberately not restored");waitText("Выбрано: 0 · вне списка: 0");capture("manager-filters-after-restart");resetListing();click("Вверх");check(managerKeys("visible").size()==7,"reset and up recover full root listing");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(prefs.getString("token","")),"view recovery/reset never writes project XML");check(Arrays.equals(assets(call(store,"load",new Class[]{long.class},id)).get(prefs.getString("href","")),new byte[]{9,7,5,3}),"view recovery preserves attachment bytes");
  }finally{staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);if(activity!=null){final Activity last=activity;runOnMainSync(new Runnable(){public void run(){last.finish();}});}call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});prefs.edit().clear().commit();}
 }

 Object visibilityWrite(Object store,long id,String operation,List<String> keys,String token)throws Exception{return staticCall("ObjectTreeWrites","apply",new Class[]{storeClass,long.class,String.class,List.class,String.class,String.class},store,id,operation,keys,"",token);}
 void visibilityAtomicChecks()throws Exception{
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());long id=-1;SQLiteDatabase db=null;
  try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)"<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Placemark id='vis_atomic'><name>Atomic</name><Point><coordinates>1,2,3</coordinates></Point></Placemark></Document></kml>".getBytes("UTF-8"));staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"vis_atomic"),"keep.jpg","image/jpeg",new byte[]{4,3,2,1});id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_VIS_ATOMIC");doc=call(store,"load",new Class[]{long.class},id);String token=treeToken(doc);byte[] before=(byte[])call(doc,"xml",new Class[]{});captureClip(store,id,false,Arrays.asList("0"),token);String fingerprint=clipStamp(objectClip(store));db=(SQLiteDatabase)call(store,"getWritableDatabase",new Class[]{});db.execSQL("CREATE TRIGGER qa_visibility_failure BEFORE INSERT ON payloads WHEN NEW.name<>'' BEGIN SELECT RAISE(ABORT,'qa visibility failure'); END");
   visibilityWrite(store,id,"show",Arrays.asList("0"),token);check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"no-op visibility performs no payload replacement");check(clipStamp(objectClip(store)).equals(fingerprint),"no-op keeps private clipboard valid");boolean rejected=false;try{visibilityWrite(store,id,"hide",Arrays.asList("0"),token);}catch(java.lang.reflect.InvocationTargetException e){rejected=true;}finally{db.execSQL("DROP TRIGGER qa_visibility_failure");}check(rejected,"injected visibility payload failure rejects write");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"failed batch visibility rolls back XML");check(assets(call(store,"load",new Class[]{long.class},id)).size()==1&&clipStamp(objectClip(store)).equals(fingerprint),"failed batch retains all assets and clipboard");check(!db.inTransaction(),"visibility failure leaves no transaction open");
   visibilityWrite(store,id,"hide",Arrays.asList("0"),token);doc=call(store,"load",new Class[]{long.class},id);check(!treeToken(doc).equals(token),"real visibility change updates XML snapshot");check(((List)call(doc,"features",new Class[]{boolean.class},true)).isEmpty(),"actual map reader respects saved visibility");String committed=treeToken(doc);rejected=false;try{pasteClip(store,id,"",committed,fingerprint);}catch(java.lang.reflect.InvocationTargetException e){rejected=e.getCause() instanceof IllegalStateException;}check(rejected,"real visibility change invalidates reference clipboard");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(committed),"rejected paste preserves visibility commit");
  }finally{if(db!=null)db.execSQL("DROP TRIGGER IF EXISTS qa_visibility_failure");staticCall("ObjectClipboardWrites","clear",new Class[]{storeClass},store);if(id>0)call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});}
 }
 int actualVisible(Object doc)throws Exception{return ((List)call(doc,"features",new Class[]{boolean.class},true)).size();}
 void openAllMarksProject()throws Exception{
  clickDescription("Метки");click("Все метки");waitText("Локальные метки");
  clickDescription("Действия папки");clickDescription("Объекты проекта");
 }
 void managerVisibility()throws Exception{
  visibilityAtomicChecks();Context context=getTargetContext();installTileFixture();int network=requests.get();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;boolean handoff=false;
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Style id='vis_style'><LineStyle><color>ff00ff00</color></LineStyle></Style><Folder id='vis_group'><name>VIS_GROUP</name><visibility>false</visibility><Placemark id='vis_child'><name>VIS_CHILD</name><styleUrl>#vis_style</styleUrl><Point><coordinates>10,20,123</coordinates></Point></Placemark><Placemark id='vis_hidden'><name>VIS_HIDDEN</name><visibility>0</visibility><LineString><altitudeMode>absolute</altitudeMode><coordinates>11,21,4 12,22,-5</coordinates></LineString></Placemark><Folder id='vis_nested'><name>VIS_NESTED</name><Placemark id='vis_polygon'><name>VIS_POLYGON</name><visibility>1</visibility><Polygon><outerBoundaryIs><LinearRing><coordinates>0,0,1 3,0,2 3,3,3 0,0,1</coordinates></LinearRing></outerBoundaryIs><innerBoundaryIs><LinearRing><coordinates>0.1,0.1,4 0.2,0.1,5 0.2,0.2,6 0.1,0.1,4</coordinates></LinearRing></innerBoundaryIs></Polygon></Placemark></Folder></Folder><Placemark id='vis_root'><name>VIS_ROOT</name><visibility>true</visibility><Point><coordinates>30,40,42</coordinates></Point></Placemark><Placemark id='vis_other'><name>VIS_OTHER</name><Point><coordinates>50,60,60</coordinates></Point></Placemark></Document></kml>";
  try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));Object media=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"vis_child"),"visibility.jpg","image/jpeg",new byte[]{5,6,7,8});String href=value(media,"href");id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_VISIBILITY");doc=call(store,"load",new Class[]{long.class},id);check(actualVisible(doc)==2,"map parser honors imported false and true boolean literals");check(!(Boolean)call(doc,"visible",new Class[]{org.w3c.dom.Element.class},element(doc,"vis_group")),"baseline visible ABI delegates to shared visibility reader");check(!(Boolean)call(doc,"effectivelyVisible",new Class[]{org.w3c.dom.Element.class},element(doc,"vis_child")),"map reader inherits false parent");String route=kmlCoordinate(doc,"vis_hidden"),point=kmlCoordinate(doc,"vis_child");byte[] before=(byte[])call(doc,"xml",new Class[]{});
   final Activity mapActivity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));activity=mapActivity;waitMapFeatureCount(2);ActivityMonitor monitor=addMonitor("org.rabochaya.projects.ObjectManagerActivity",null,false);openAllMarksProject();activity=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(activity!=null,"map opens visibility manager");geometryReady();openManagerFolder("VIS_GROUP");click("VIS_CHILD");managerAction("Показать выбранные");waitText("Собственная видимость выбранных элементов уже включена");waitText("останется скрыто выбранных элементов: 1");click("Понятно");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"showing inherited-hidden default child is a documented no-op");managerAction("Снять весь выбор");click("Вверх");click("VIS_GROUP");managerAction("Показать выбранные");waitText("видимыми строк и папок: 4");click("Отмена");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"cancelled show leaves XML untouched");managerAction("Показать выбранные");click("Показать");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(actualVisible(doc)==4,"showing folder reveals inherited-visible children only");check(!(Boolean)call(doc,"visible",new Class[]{org.w3c.dom.Element.class},element(doc,"vis_hidden")),"folder show preserves explicit hidden child");check(kmlCoordinate(doc,"vis_child").equals(point)&&kmlCoordinate(doc,"vis_hidden").equals(route),"visibility preserves coordinates and heights");check(element(doc,"vis_polygon").getElementsByTagNameNS("*","innerBoundaryIs").getLength()==1,"visibility preserves polygon hole");check(links(doc,"vis_child").size()==1&&value(link(doc,"vis_child","visibility.jpg"),"href").equals(href)&&Arrays.equals(assets(doc).get(href),new byte[]{5,6,7,8}),"visibility preserves attachment metadata and payload");check(directElement(element(doc,"vis_child"),"styleUrl").getTextContent().equals("#vis_style"),"visibility preserves style link");click("Закрыть");waitText("Локальные метки");sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);activity=mapActivity;waitMapFeatureCount(4);check(true,"returning map reloads visibility changes");capture("visibility-map-refreshed");
   monitor=addMonitor("org.rabochaya.projects.ObjectManagerActivity",null,false);openAllMarksProject();activity=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);geometryReady();click("VIS_ROOT");managerAction("Скрыть выбранные");waitText("скрытыми: 1");click("Скрыть");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(actualVisible(doc)==3,"hide selected root point only");click("VIS_GROUP");openManagerFolder("VIS_GROUP");click("VIS_HIDDEN");managerAction("Показать выбранные");waitText("Выбрано строк: 2");waitText("видимыми строк и папок: 1");click("Показать");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check((Boolean)call(doc,"visible",new Class[]{org.w3c.dom.Element.class},element(doc,"vis_hidden")),"explicitly selected child is not collapsed under selected folder");check(actualVisible(doc)==4,"selected folder and hidden child show correctly");click("Вверх");click("VIS_GROUP");managerAction("Скрыть выбранные");waitText("скрытыми: 5");click("Скрыть");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(actualVisible(doc)==1,"hiding group hides all descendants through inheritance");check((Boolean)call(doc,"visible",new Class[]{org.w3c.dom.Element.class},element(doc,"vis_hidden")),"hiding group preserves child own visible flag");check(((List)call(doc,"features",new Class[]{boolean.class},false)).size()==5,"visibility never deletes objects");
   click("VIS_OTHER");Object newer=call(store,"load",new Class[]{long.class},id);org.w3c.dom.Element root=(org.w3c.dom.Element)call(newer,"root",new Class[]{});staticCall("ObjectTree","createFolder",new Class[]{org.w3c.dom.Element.class,String.class,String.class,String.class},root,"",treeToken(newer),"VIS_EXTERNAL");staticCall("ProjectWrites","savePreservingAssets",new Class[]{storeClass,long.class,codec},store,id,newer);String newerToken=treeToken(call(store,"load",new Class[]{long.class},id));managerAction("Скрыть выбранные");click("Скрыть");geometryReady();waitText("Проект изменился");click("Понятно");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(newerToken),"stale visibility action refuses overwriting newer XML");check(managerField("confirmationDraft")!=null,"failed visibility retains guarded confirmation");click("Отмена");check(treeToken(call(store,"load",new Class[]{long.class},id)).equals(newerToken),"Cancel after rejected visibility retains newer XML");managerAction("Перечитать список");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(actualVisible(doc)==1,"stale hide leaves visible object unchanged");check(kmlCoordinate(doc,"vis_child").equals(point)&&kmlCoordinate(doc,"vis_hidden").equals(route),"batch operations preserve all tested height tuples");check(requests.get()==network,"batch visibility operations make no network requests");context.getSharedPreferences("qa_visibility_handoff",0).edit().putLong("project",id).putString("token",treeToken(doc)).putString("href",href).putString("route",route).putString("point",point).commit();capture("visibility-before-restart");handoff=true;
  }finally{if(!handoff&&id>0)call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});}
 }
 void managerVisibilityReopen()throws Exception{
  Context context=getTargetContext();android.content.SharedPreferences prefs=context.getSharedPreferences("qa_visibility_handoff",0);long id=prefs.getLong("project",-1);check(id>0,"visibility force-stop handoff exists");Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{Object doc=call(store,"load",new Class[]{long.class},id);check(treeToken(doc).equals(prefs.getString("token","")),"process stop preserves visibility XML");check(actualVisible(doc)==1,"saved visibility survives process stop");check(kmlCoordinate(doc,"vis_child").equals(prefs.getString("point",""))&&kmlCoordinate(doc,"vis_hidden").equals(prefs.getString("route","")),"restart preserves all tested altitude tuples");check(links(doc,"vis_child").size()==1&&Arrays.equals(assets(doc).get(prefs.getString("href","")),new byte[]{5,6,7,8}),"restart preserves attachment records and payload");final Activity mapActivity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));activity=mapActivity;waitMapFeatureCount(1);ActivityMonitor monitor=addMonitor("org.rabochaya.projects.ObjectManagerActivity",null,false);openAllMarksProject();activity=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);geometryReady();click("VIS_GROUP");managerAction("Показать выбранные");waitText("видимыми строк и папок: 5");click("Показать");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(actualVisible(doc)==4,"show after restart restores group children with retained own flags");check(!(Boolean)call(doc,"visible",new Class[]{org.w3c.dom.Element.class},element(doc,"vis_root")),"unselected hidden root point remains hidden");click("Закрыть");waitText("Локальные метки");sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);activity=mapActivity;waitMapFeatureCount(4);check(true,"map refreshes after restored manager visibility write");check(((List)call(doc,"features",new Class[]{boolean.class},false)).size()==5,"all objects retained after restore/show");capture("visibility-after-restart");
  }finally{if(activity!=null){final Activity last=activity;runOnMainSync(new Runnable(){public void run(){last.finish();}});}call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});prefs.edit().clear().commit();}
 }

 void objectManager()throws Exception{
  managerAtomicChecks();
  classicManagerChecks();
  Context context=getTargetContext();installTileFixture();int network=requests.get();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;boolean handoff=false;
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Style id='qa_shared'><LineStyle><color>ff00ff00</color></LineStyle></Style><Folder id='qa_source'><name>QA_SOURCE</name><Folder><name>QA_NESTED</name></Folder><Placemark id='qa_one'><name>QA_ONE</name><description>QA_NOTE</description><styleUrl>#qa_shared</styleUrl><LineString><altitudeMode>absolute</altitudeMode><coordinates>10,20,123 11,21,-4</coordinates></LineString></Placemark><Placemark id='qa_two'><name>QA_TWO</name><Point><coordinates>12,22,456</coordinates></Point></Placemark></Folder><Folder id='qa_dest'><name>QA_DEST</name></Folder></Document></kml>";
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));
   Object media1=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"qa_one"),"keep.jpg","image/jpeg",new byte[]{1,2,3,4});
   Object media2=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"qa_two"),"deleted.jpg","image/jpeg",new byte[]{9,8,7});
   String href1=value(media1,"href"),href2=value(media2,"href");id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MANAGER_PROJECT");project=id;
   doc=call(store,"load",new Class[]{long.class},id);
   String geometry=kmlCoordinate(doc,"qa_one"),oneXml=new String((byte[])call(doc,"xml",new Class[]{}),"UTF-8");check(oneXml.contains(href1)&&oneXml.contains("#qa_shared"),"fixture persists media and shared style");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();ActivityMonitor monitor=addMonitor("org.rabochaya.projects.ObjectManagerActivity",null,false);openAllMarksProject();activity=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(activity!=null,"map toolbar opens own object manager");geometryReady();waitText("QA_SOURCE");
   mapEvidence("manager-folder","before","Новая папка / группа","root folder list");
   managerAction("Новая папка / группа");inputs("QA_NEW");click("Сохранить");geometryReady();waitText("QA_NEW");
   mapEvidence("manager-folder","after","Сохранить","new folder listed");
   openManagerFolder("QA_SOURCE");click("QA_ONE");click("Вверх");openManagerFolder("QA_DEST");click("Вверх");check(waitText("Выбрано: 1")!=null,"selection survives folder navigation");openManagerFolder("QA_SOURCE");click("QA_TWO");click("Вверх");
   waitText("Выбрано: 2");mapEvidence("manager-move","before","Перенести выбранное","two selected rows across folders");
   String before=treeToken(call(store,"load",new Class[]{long.class},id));managerAction("Перенести выбранное");click("Корень проекта / QA_DEST");click("Отмена");check(before.equals(treeToken(call(store,"load",new Class[]{long.class},id))),"cancelled move leaves SQLite unchanged");
   managerAction("Перенести выбранное");click("Корень проекта / QA_DEST");click("Перенести");geometryReady();waitText("Изменения сохранены");
   doc=call(store,"load",new Class[]{long.class},id);check(element(doc,"qa_one").getParentNode()==element(doc,"qa_dest")&&element(doc,"qa_two").getParentNode()==element(doc,"qa_dest"),"batch move reparents both real objects");check(kmlCoordinate(doc,"qa_one").equals(geometry),"move preserves altitude tuples exactly");check(links(doc,"qa_one").size()==1&&value(link(doc,"qa_one","keep.jpg"),"href").equals(href1),"move preserves managed attachment record and relative href");check(Arrays.equals(assets(doc).get(href1),new byte[]{1,2,3,4}),"move preserves attachment bytes");check(new String((byte[])call(doc,"xml",new Class[]{}),"UTF-8").contains("#qa_shared"),"move preserves styleUrl");
   mapEvidence("manager-move","after","Перенести","both parents, attachment and geometry verified in SQLite");
   openManagerFolder("QA_DEST");click("QA_TWO");mapEvidence("manager-delete","before","Удалить выбранное","one object selected");before=treeToken(doc);managerAction("Удалить выбранное");waitText("Будет удалено объектов и папок: 1");click("Отмена");check(before.equals(treeToken(call(store,"load",new Class[]{long.class},id))),"cancelled deletion leaves SQLite unchanged");
   managerAction("Удалить выбранное");click("Удалить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(element(doc,"qa_dest").getElementsByTagNameNS("*","Placemark").getLength()==1,"confirmed deletion affects only selected object");check(assets(doc).size()==2&&Arrays.equals(assets(doc).get(href2),new byte[]{9,8,7}),"deletion retains even orphaned managed image bytes");check(kmlCoordinate(doc,"qa_one").equals(geometry),"delete preserves remaining geometry");
   mapEvidence("manager-delete","after","Удалить","target removed; unrelated assets and geometry preserved");
   check(managerField("folder").equals("1"),"deletion inside a folder keeps it open");click("Вверх");click("QA_NEW");managerAction("Переименовать выбранное");inputs("QA_RENAMED");click("Сохранить");geometryReady();waitText("QA_RENAMED");
   // An independent writer commits after the screen snapshot. Stale manager keys must not address shifted rows.
   Object current=call(store,"load",new Class[]{long.class},id);org.w3c.dom.Element r=(org.w3c.dom.Element)call(current,"root",new Class[]{});staticCall("ObjectTree","createFolder",new Class[]{org.w3c.dom.Element.class,String.class,String.class,String.class},r,"",treeToken(current),"QA_EXTERNAL");staticCall("ProjectWrites","savePreservingAssets",new Class[]{storeClass,long.class,codec},store,id,current);String newer=treeToken(call(store,"load",new Class[]{long.class},id));
   click("QA_SOURCE");managerAction("Перенести выбранное");click("Корень проекта / QA_DEST");click("Перенести");geometryReady();waitText("Проект изменился");check(newer.equals(treeToken(call(store,"load",new Class[]{long.class},id))),"stale manager transaction refuses overwriting newer project");click("Понятно");Object staleMove=managerField("moveDraft");check(staleMove!=null&&staleMove.getClass().getField("project").getLong(staleMove)==id&&!newer.equals(staleMove.getClass().getField("token").get(staleMove)),"rejected move retains original guarded confirmation");click("Отмена");check(newer.equals(treeToken(call(store,"load",new Class[]{long.class},id))),"Cancel of rejected move retains newer project");managerAction("Перечитать список");geometryReady();waitText("QA_EXTERNAL");check(managerKeys("selected").isEmpty(),"refresh clears stale selection");
   check(requests.get()==network,"all manager operations make no tile or object requests");doc=call(store,"load",new Class[]{long.class},id);
   context.getSharedPreferences("qa_manager_handoff",0).edit().putLong("project",id).putString("token",treeToken(doc)).putString("href1",href1).putString("href2",href2).putString("geometry",geometry).commit();mapEvidence("manager-reopen","before","Принудительная остановка","navigation and updated objects saved");handoff=true;
  }finally{if(!handoff&&id>0)call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});}
 }
 void objectManagerReopen()throws Exception{
  Context context=getTargetContext();android.content.SharedPreferences prefs=context.getSharedPreferences("qa_manager_handoff",0);long id=prefs.getLong("project",-1);check(id>0,"manager process-stop handoff exists");Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{Object doc=call(store,"load",new Class[]{long.class},id);check(treeToken(doc).equals(prefs.getString("token","")),"actual force-stop retains exact committed tree");check(kmlCoordinate(doc,"qa_one").equals(prefs.getString("geometry","")),"restart retains geometry and heights");check(element(doc,"qa_one").getParentNode()==element(doc,"qa_dest"),"restart retains moved parent");check(links(doc,"qa_one").size()==1,"restart retains media metadata");check(Arrays.equals(assets(doc).get(prefs.getString("href1","")),new byte[]{1,2,3,4}),"restart retains attached bytes");check(Arrays.equals(assets(doc).get(prefs.getString("href2","")),new byte[]{9,8,7}),"restart retains orphaned bytes");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.ObjectManagerActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));geometryReady();waitText("QA_RENAMED");waitText("QA_EXTERNAL");openManagerFolder("QA_DEST");waitText("QA_ONE");check(waitText("Выбрано: 0")!=null,"restarted manager begins without destructive selection");mapEvidence("manager-reopen","after","Повторное открытие","folder, exact XML and attachment bytes verified");
  }finally{if(activity!=null){final Activity last=activity;runOnMainSync(new Runnable(){public void run(){last.finish();}});}call(store,"remove",new Class[]{long.class},id);call(store,"close",new Class[]{});prefs.edit().clear().commit();}
 }

 void geometryUngroup()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  String xml="<kml><Document><Placemark id='group'><name>QA_POINTS</name><MultiGeometry>"
    +"<Point id='p1'><coordinates>1,2,3</coordinates></Point><Point id='p2'><coordinates>4,5,6</coordinates></Point>"
    +"</MultiGeometry></Placemark></Document></kml>";
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_GROUP");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.GeometryEditorActivity")
     .putExtra("project",id).putExtra("feature","group").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   geometryReady();
   click("Действия");click("Разгруппировать точки");click("Разгруппировать");geometryReady();
   doc=call(store,"load",new Class[]{long.class},id);
   org.w3c.dom.Element first=definition(doc,"Point","p1"),second=definition(doc,"Point","p2");
   check(first.getParentNode().getParentNode()!=second.getParentNode().getParentNode(),
     "ungroup persists separate objects and retains both point ids");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }
 void mapSnapshot()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  File output=new File(context.getCacheDir(),"qa-map-snapshot.png");output.delete();
  long previousProject=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  ActivityMonitor destination=null;
  try{
   String printFixture=XML.replace("<Placemark><name>QA_MAP_ROUTE","<Folder><name>QA_PRINT_GROUP</name><Placemark><name>QA_MAP_ROUTE")
     .replace("</Polygon></Placemark></Document>","<innerBoundaryIs><LinearRing><coordinates>"
       +"-2,1 -2,3 2,3 2,1 -2,1</coordinates></LinearRing></innerBoundaryIs></Polygon></Placemark></Folder></Document>");
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)printFixture.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MAP_SNAPSHOT");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
      .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();
   IntentFilter picker=new IntentFilter(Intent.ACTION_CREATE_DOCUMENT);
   picker.addCategory(Intent.CATEGORY_OPENABLE);picker.addDataType("image/png");
   destination=addMonitor(picker,new ActivityResult(Activity.RESULT_OK,
     new Intent().setData(Uri.fromFile(output))),true);
   clickDescription("Меню");click("Снимок экрана");
   waitText("Имя");waitText("JPEG (.jpg)");
   mapEvidence("snapshot-options","after","Снимок экрана","name, export format, area, and detail selectors");
   check(!visibleText("Масштаб карты"),"secondary readouts are collapsed at entry");
   click("Дополнительно");
   scrollNode(getUiAutomation().getRootInActiveWindow(),AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
   waitText("300 dpi");
   String[] options={"Масштаб карты","Масштабная линейка","Широта/Долгота (Град.)"};
   int lastTop=-1;
   for(String option:options){
    AccessibilityNodeInfo field=waitText(option);
    check(field.isChecked(),"snapshot defaults to including "+option);
    Rect bounds=new Rect();field.getBoundsInScreen(bounds);
    int top=bounds.top;
    check(top>lastTop,"snapshot options follow the recorded order");
    lastTop=top;
   }
   double[] viewport=(double[])call(map(),"viewport",new Class[]{});
   click("Отмена");stableMainMap();
   check(destination.getHits()==0&&!output.exists(),"cancelling snapshot options never opens the document picker");
   check(Arrays.equals(viewport,(double[])call(map(),"viewport",new Class[]{})),"cancel returns to the same map viewport");
   mapEvidence("snapshot-cancel","after","Отмена","original viewport restored without an export");

   clickDescription("Меню");click("Снимок экрана");
   clickDescription("Формат снимка");click("PNG (.png)");click("Сохранить");
   Bitmap withReadouts=awaitSnapshot(output);
   android.view.View scene=(android.view.View)((android.view.View)map()).getParent();
   check(withReadouts.getWidth()==scene.getWidth()&&withReadouts.getHeight()==scene.getHeight(),
     "PNG captures the visible map viewport: PNG "+withReadouts.getWidth()+"×"+withReadouts.getHeight()
       +", scene "+scene.getWidth()+"×"+scene.getHeight());
   check(destination.getHits()==1,"confirmation opens one document picker");
   try(DataInputStream png=new DataInputStream(new FileInputStream(output))){
    byte[] header=new byte[33];png.readFully(header);
    check(png.readInt()==9&&png.readInt()==0x70485973,"PNG includes a physical dimensions chunk");
    check(png.readInt()==11811&&png.readInt()==11811&&png.readUnsignedByte()==1,
      "PNG declares 300 DPI on both axes");
   }
   check(output.delete(),"first export removed before the second test");
   clickDescription("Меню");click("Снимок экрана");
   clickDescription("Формат снимка");click("PNG (.png)");
   click("Дополнительно");
   for(String option:options)click(option);
   inputs("QA snapshot");click("Сохранить");
   Bitmap withoutReadouts=awaitSnapshot(output);
   try{
    check(destination.getHits()==2,"second confirmation opens one document picker");
    check(withReadouts.getWidth()==withoutReadouts.getWidth()
      &&withReadouts.getHeight()==withoutReadouts.getHeight(),
      "editing the filename and dismissing the keyboard keeps the same capture bounds");
    boolean different=false;
    for(int y=0;y<Math.min(90,withReadouts.getHeight())&&!different;y++)
     for(int x=0;x<Math.min(120,withReadouts.getWidth());x++)
      if(withReadouts.getPixel(x,y)!=withoutReadouts.getPixel(x,y)){different=true;break;}
    check(different,"turning off the snapshot overlays changes the exported readout area");
   }finally{withReadouts.recycle();withoutReadouts.recycle();}
   checkSnapshotCdr(context,viewport,options);
   checkSnapshotJpeg(context,id,viewport,options);
   checkViewedCacheSnapshot(context,id,options);
  }finally{
   if(destination!=null)removeMonitor(destination);
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   output.delete();call(store,"close",new Class[]{});
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previousProject).commit();
  }
 }
 private void checkSnapshotCdr(Context context,double[] viewport,String[] overlays)throws Exception{
  File output=new File(context.getCacheDir(),"qa-map-print.cdr");
  output.delete();
  IntentFilter picker=new IntentFilter(Intent.ACTION_CREATE_DOCUMENT);
  picker.addCategory(Intent.CATEGORY_OPENABLE);
  picker.addDataType("application/vnd.corel-draw");
  ActivityMonitor destination=addMonitor(picker,new ActivityResult(Activity.RESULT_OK,
      new Intent().setData(Uri.fromFile(output))),true);
  try{
   cdrOptions(overlays,true);
   mapEvidence("snapshot-cdr-layers","after","Координатная сетка","CDR layer export options");
   click("Отмена");stableMainMap();
   check(destination.getHits()==0&&!output.exists(),"cancelling CDR does not open a destination");
   cdrOptions(overlays,true);
   click("Сохранить");
   try(java.util.zip.ZipFile zip=awaitCdr(output)){
    checkCdrPackage(zip,true);
    try(InputStream in=new FileInputStream(output);
        OutputStream out=new FileOutputStream(new File(context.getExternalFilesDir(null),"print-cdr-example.cdr"))){
     byte[] buffer=new byte[16384];
     for(int count;(count=in.read(buffer))!=-1;)out.write(buffer,0,count);
    }
   }
   check(output.delete(),"CDR fixture can be replaced");
   cdrOptions(overlays,false);
   click("Сохранить");
   try(java.util.zip.ZipFile zip=awaitCdr(output)){checkCdrPackage(zip,false);}
   check(destination.getHits()==2,"each confirmed CDR uses one explicit document picker");
   check(Arrays.equals(viewport,(double[])call(map(),"viewport",new Class[]{})),"CDR leaves map position intact");
  }finally{removeMonitor(destination);output.delete();}
 }
 private void selectFixtureSnapshotBounds(String bounds)throws Exception{
  String[] value=bounds.split(" ");
  double west=Double.parseDouble(value[0]),south=Double.parseDouble(value[1]);
  double east=Double.parseDouble(value[2]),north=Double.parseDouble(value[3]);
  double left=(west+180)/360,right=(east+180)/360;
  double top=(Double)staticCall("MapMath","y",new Class[]{double.class},north);
  double bottom=(Double)staticCall("MapMath","y",new Class[]{double.class},south);
  double[] original=(double[])call(map(),"viewport",new Class[]{});
  double cx=(left+right)/2,cy=(top+bottom)/2;
  setViewport(cx,cy,0);
  click("Выбрать участок на карте");waitText("Выбрать участок");
  Object currentMap=map();
  Method world=currentMap.getClass().getDeclaredMethod("world");
  world.setAccessible(true);
  float pixels=((Double)world.invoke(currentMap)).floatValue();
  runOnMainSync(()->{
   try{
    View selection=findSnapshotSelection(activity.getWindow().getDecorView());
    if(selection==null)throw new AssertionError("map crop is missing");
    Field field=selection.getClass().getDeclaredField("area");field.setAccessible(true);
    android.graphics.RectF frame=(android.graphics.RectF)field.get(selection);
    float width=selection.getWidth(),height=selection.getHeight();
    frame.set(Math.nextUp((float)(.5+(left-cx)*pixels/width)),Math.nextUp((float)(.5+(top-cy)*pixels/height)),
      Math.nextAfter((float)(.5+(right-cx)*pixels/width),Double.NEGATIVE_INFINITY),
      Math.nextAfter((float)(.5+(bottom-cy)*pixels/height),Double.NEGATIVE_INFINITY));
    selection.invalidate();
   }catch(ReflectiveOperationException e){throw new AssertionError(e);}
  });
  click("Выбрать участок");
  setViewport(original[0],original[1],original[2]);
 }

 private View findSnapshotSelection(View view){
  if(view.getClass().getSimpleName().equals("SnapshotSelection"))return view;
  if(view instanceof android.view.ViewGroup){
   android.view.ViewGroup children=(android.view.ViewGroup)view;
   for(int i=0;i<children.getChildCount();i++){
    View found=findSnapshotSelection(children.getChildAt(i));
    if(found!=null)return found;
   }
  }
  return null;
 }

 private void cdrOptions(String[] overlays,boolean withLayers)throws Exception{
  clickDescription("Меню");click("Снимок экрана");
  clickDescription("Формат снимка");click("CorelDRAW 18 (.cdr)");
  clickDescription("Область снимка");click("Указать границы");
  inputs("QA print.cdr");
  selectFixtureSnapshotBounds("-45 0 45 40");
  clickDescription("Детализация");click("Уровень 3");
  click("Дополнительно");
  for(String option:overlays)click(option);
  click("Скрыть дополнительные параметры");
  for(String option:new String[]{"Координатная сетка","Метки на экране"}){
   if(waitText(option).isChecked()!=withLayers)click(option);
  }
 }
 private java.util.zip.ZipFile awaitCdr(File file)throws Exception{
  long deadline=android.os.SystemClock.uptimeMillis()+15000;
  while(android.os.SystemClock.uptimeMillis()<deadline){
   if(file.isFile())try{return new java.util.zip.ZipFile(file);}catch(java.util.zip.ZipException incomplete){}
   Thread.sleep(100);
  }
  reportActiveWindow("сохранённый CDR");
  throw new AssertionError("CDR picker did not write a complete ZIP package");
 }
 private void checkCdrPackage(java.util.zip.ZipFile zip,boolean layers)throws Exception{
  byte[] root=cdrMember(zip,"content/root.dat");
  check(new String(root,0,4,"US-ASCII").equals("RIFF")&&new String(root,8,4,"US-ASCII").equals("CDRJ"),
    "native X8 RIFF signature");
  check(root[52]==8&&root[53]==7,"explicit CDR version 1800");
  byte[] page=cdrMember(zip,"content/data/page1.dat");
  byte[] bmp=cdrMember(zip,"content/data/Bitmaps.dat");
  java.nio.ByteBuffer images=java.nio.ByteBuffer.wrap(bmp).order(java.nio.ByteOrder.LITTLE_ENDIAN);
  boolean nativeSize=false;
  for(int at=0;at+118<=bmp.length;){
   nativeSize|=images.getInt(at+62)==512&&images.getInt(at+66)==249;
   int length=images.getInt(at+12)+8;
   if(length<118||length>bmp.length-at)throw new AssertionError("CDR bitmap record range");
   at+=length;
  }
  check(nativeSize,"CDR base raster keeps 512 × 249 pixels");
  check(hasCdrText(page,"Карта"),"separate map layer");
  check(hasCdrText(page,"Координатная сетка")==layers,"grid layer follows its checkbox");
  check(hasCdrText(page,"QA_PRINT_GROUP")==layers,"named set layer follows its checkbox");
  check(hasCdrText(page,"QA_MAP_POINT")==layers,"personal mark layer follows its checkbox");
  if(layers)check(new String(root,"ISO-8859-1").contains("txsm"),"CDR contains native text objects");
  check(hasCdrText(cdrMember(zip,"content/data/data1.dat"),"New Arial"),"CDR font table preserves requested typeface");
 }
 private static boolean hasCdrText(byte[] bytes,String value)throws Exception{
  byte[] words=value.getBytes("UTF-16LE");
  for(int at=0;at<=bytes.length-words.length;at++){
   int i=0;
   while(i<words.length&&bytes[at+i]==words[i])i++;
   if(i==words.length)return true;
  }
  return false;
 }
 private static byte[] cdrMember(java.util.zip.ZipFile zip,String name)throws IOException{
  try(InputStream input=zip.getInputStream(zip.getEntry(name));ByteArrayOutputStream data=new ByteArrayOutputStream()){
   byte[] buffer=new byte[16384];
   for(int count;(count=input.read(buffer))!=-1;)data.write(buffer,0,count);
   return data.toByteArray();
  }
 }
 private void checkSnapshotJpeg(Context context,long owner,double[] viewport,String[] overlays)throws Exception{
  File output=new File(context.getCacheDir(),"qa-map-print.jpg");output.delete();
  IntentFilter picker=new IntentFilter(Intent.ACTION_CREATE_DOCUMENT);
  picker.addCategory(Intent.CATEGORY_OPENABLE);picker.addDataType("image/jpeg");
  ActivityMonitor destination=addMonitor(picker,new ActivityResult(Activity.RESULT_OK,
    new Intent().setData(Uri.fromFile(output))),true);
  Bitmap withLayers=null,base=null;
  try{
   jpegOptions(overlays,true);
   mapEvidence("snapshot-jpeg-layers","after","Координатная сетка","grid and object switches for a print JPEG");
   click("Сохранить");
   withLayers=awaitSnapshot(output);
   try(OutputStream preview=new FileOutputStream(new File(context.getExternalFilesDir(null),"print-jpeg-example.jpg"))){
    preview.write(GeoTiffChecks.read(output));
   }
   check(withLayers.getWidth()==512&&withLayers.getHeight()==249,"JPEG dimensions come from selected bounds at level 3");
   try(DataInputStream jpeg=new DataInputStream(new FileInputStream(output))){
    check(jpeg.readUnsignedShort()==0xffd8&&jpeg.readUnsignedShort()==0xffe0,"export is a JPEG with JFIF metadata");
    check(jpeg.readUnsignedShort()>=16&&jpeg.readInt()==0x4a464946,"JFIF identifier retains actual JPEG bytes");
    jpeg.skipBytes(3);
    check(jpeg.readUnsignedByte()==1&&jpeg.readUnsignedShort()==300&&jpeg.readUnsignedShort()==300,"JPEG declares 300 DPI");
   }
   check(output.delete(),"JPEG fixture can be replaced in the next export");
   jpegOptions(overlays,false);click("Сохранить");
   base=awaitSnapshot(output);
   check(base.getWidth()==withLayers.getWidth()&&base.getHeight()==withLayers.getHeight(),"overlay choice leaves the same print extent");
   int markerX=313,markerY=192;
   boolean marker=false,distantGrid=false;
   for(int y=3;y<base.getHeight()-3;y++)for(int x=3;x<base.getWidth()-3;x++){
    int a=withLayers.getPixel(x,y),b=base.getPixel(x,y);
    int diff=Math.abs(Color.red(a)-Color.red(b))+Math.abs(Color.green(a)-Color.green(b))+Math.abs(Color.blue(a)-Color.blue(b));
    if(Math.abs(x-markerX)<10&&Math.abs(y-markerY)<12&&diff>60
       &&Color.red(a)>130&&Color.green(a)>100&&Color.blue(a)<135)marker=true;
    if(x<100&&diff>60)distantGrid=true;
   }
   check(marker&&distantGrid,"print JPEG includes grid lines and the visible point above them");
   check(destination.getHits()==2,"each JPEG opens one document picker");
   check(output.delete(),"ready for a larger native-resolution JPEG");
   base.recycle();base=null;
   withLayers.recycle();withLayers=null;
   checkLargeSnapshot(context,owner,overlays,output);
   check(destination.getHits()==3,"large JPEG uses the same explicit document picker");
   check(Arrays.equals(viewport,(double[])call(map(),"viewport",new Class[]{})),"JPEG region choices preserve camera state");
  }finally{
   if(withLayers!=null)withLayers.recycle();
   if(base!=null)base.recycle();
   removeMonitor(destination);output.delete();
  }
 }
 private void jpegOptions(String[] overlays,boolean withLayers)throws Exception{
  jpegOptions(overlays,withLayers,"-45 0 45 40",3);
 }
 private void jpegOptions(String[] overlays,boolean withLayers,String bounds,int zoom)throws Exception{
  clickDescription("Меню");click("Снимок экрана");
  clickDescription("Область снимка");click("Указать границы");
  inputs("QA print");
  selectFixtureSnapshotBounds(bounds);
  clickDescription("Детализация");click("Уровень "+zoom);
  click("Дополнительно");
  for(String option:overlays)click(option);
  click("Скрыть дополнительные параметры");
  if(withLayers)click("Координатная сетка");else click("Метки на экране");
 }
 private void checkLargeSnapshot(Context context,long owner,String[] overlays,File output)throws Exception{
  File tiles=new File(context.getFilesDir(),"local_basemap_"+owner+".mbtiles");
  Bitmap sample=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
  ByteArrayOutputStream png=new ByteArrayOutputStream();
  try{sample.eraseColor(0xff427763);sample.compress(Bitmap.CompressFormat.PNG,100,png);}
  finally{sample.recycle();}
  byte[] pixels=png.toByteArray();
  try(SQLiteDatabase db=SQLiteDatabase.openOrCreateDatabase(tiles.getPath(),null)){
   db.execSQL("CREATE TABLE tiles(zoom_level INTEGER,tile_column INTEGER,tile_row INTEGER,tile_data BLOB,"+
     "PRIMARY KEY(zoom_level,tile_column,tile_row))");
   db.beginTransaction();
   try{
    for(int y=4;y<12;y++)for(int x=0;x<16;x++)
     db.execSQL("INSERT INTO tiles VALUES(4,?,?,?)",new Object[]{x,15-y,pixels});
    db.setTransactionSuccessful();
   }finally{db.endTransaction();}
  }
  jpegOptions(overlays,false,"-180 -66.51326044 180 66.51326044",4);click("Сохранить");
  Bitmap large=awaitSnapshot(output);
  try{check(large.getWidth()==4096&&large.getHeight()==2048,"large export preserves all 8,388,608 native pixels");}
  finally{large.recycle();}
 }
 private void checkViewedCacheSnapshot(Context context,long owner,String[] overlays)throws Exception{
  Object source=source("snapshot-view-cache",false);
  Object initial=onlineCache(source);
  call(initial,"close",new Class[]{});
  String id=(String)source.getClass().getField("id").get(source);
  File cache=new File(new File(context.getFilesDir(),"tile-cache"),id+".mbtiles");
  try(SQLiteDatabase db=SQLiteDatabase.openDatabase(cache.getPath(),null,SQLiteDatabase.OPEN_READWRITE)){
   db.execSQL("INSERT INTO tiles VALUES(3,4,3,?,0,NULL,NULL,0)",new Object[]{snapshotTile(0xff17984a,false)});
   db.execSQL("INSERT INTO tiles VALUES(2,2,1,?,0,NULL,NULL,0)",new Object[]{snapshotTile(0xff264ed0,true)});
  }
  staticCall("OnlineMapSettings","setNetwork",new Class[]{Context.class,boolean.class},context,false);
  staticCall("OnlineMapSettings","save",new Class[]{Context.class,owned("TileSource"),long.class},context,source,owner);
  Activity previous=activity;
  runOnMainSync(previous::finish);
  activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
      .putExtra("project",owner).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  stableMainMap();
  byte[] before=GeoTiffChecks.read(cache);
  int networkBefore=requests.get();
  File output=new File(context.getCacheDir(),"qa-viewed-cache.jpg");
  File packageFile=new File(context.getCacheDir(),"qa-viewed-cache.mbtiles");
  boolean rejected=false;
  try{exportCache(source,packageFile,-1);}catch(InvocationTargetException e){rejected=e.getCause() instanceof IOException;}
  check(rejected&&!packageFile.exists(),"reusable MBTiles export retains the source restriction");
  IntentFilter picker=new IntentFilter(Intent.ACTION_CREATE_DOCUMENT);
  picker.addCategory(Intent.CATEGORY_OPENABLE);
  picker.addDataType("image/jpeg");
  picker.addDataType("application/vnd.corel-draw");
  ActivityMonitor destination=addMonitor(picker,new ActivityResult(Activity.RESULT_OK,
      new Intent().setData(Uri.fromFile(output))),true);
  try{
   jpegOptions(overlays,false,"0 -40 135 0",3);click("Сохранить");
   waitText("Покрытие из кеша");waitText("Участки без карты: 1.");
   click("Отмена");
   check(destination.getHits()==0&&!output.exists(),"cancel on partial coverage never creates a destination");
   jpegOptions(overlays,false,"0 -40 90 0",3);click("Сохранить");
   waitText("Участки меньшей детализации: 1.");click("Сохранить");
   Bitmap image=awaitSnapshot(output);
   try{
    check(image.getWidth()==512&&image.getHeight()==249,"parent tile preserves the requested JPEG dimensions");
    int exact=image.getPixel(128,128),fallback=image.getPixel(384,128);
    check(Color.green(exact)>130&&Color.blue(exact)<100&&Color.blue(fallback)>160&&Color.green(fallback)<110,
        "snapshot stitches the cached tile and the correct adjacent parent crop");
   }finally{image.recycle();}
   check(output.delete(),"replace test JPEG with CDR");
   jpegOptions(overlays,false,"0 -40 90 0",3);
   clickDescription("Формат снимка");click("CorelDRAW 18 (.cdr)");click("Сохранить");
   waitText("Покрытие из кеша");click("Сохранить");
   try(java.util.zip.ZipFile zip=awaitCdr(output)){
    check(hasCdrText(cdrMember(zip,"content/data/page1.dat"),"Карта"),"viewing cache can produce a native layered CDR");
   }
   check(destination.getHits()==2&&requests.get()==networkBefore,"JPEG and CDR read cached tiles without network calls");
   check(Arrays.equals(before,GeoTiffChecks.read(cache)),"printing preserves the viewing cache byte for byte");
  }finally{removeMonitor(destination);output.delete();packageFile.delete();}
 }
 private static byte[] snapshotTile(int color,boolean upperRightOnly){
  Bitmap sample=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
  try{
   sample.eraseColor(upperRightOnly?0xff402a30:color);
   if(upperRightOnly){
    Paint paint=new Paint();
    paint.setColor(color);
    new Canvas(sample).drawRect(128,0,256,128,paint);
   }
   ByteArrayOutputStream data=new ByteArrayOutputStream();
   sample.compress(Bitmap.CompressFormat.PNG,100,data);
   return data.toByteArray();
  }finally{sample.recycle();}
 }
 private Bitmap awaitSnapshot(File output)throws Exception{
  long deadline=android.os.SystemClock.uptimeMillis()+15000;
  Bitmap image=null;
  while(image==null&&android.os.SystemClock.uptimeMillis()<deadline){
   Thread.sleep(100);
   if(output.isFile())image=BitmapFactory.decodeFile(output.getPath());
  }
  check(image!=null,"explicit snapshot destination receives a valid image");
  return image;
 }
 void tileDetail()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  SharedPreferences prefs=context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0);
  boolean oldIndicators=prefs.getBoolean("tile_indicators",false);
  int oldDetail=prefs.getInt("map_tile_detail",0);
  boolean hadMode=prefs.contains("map_render_mode");
  int oldMode=prefs.getInt("map_render_mode",2);
  long previous=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  try{
   prefs.edit().remove("map_render_mode").putInt("map_tile_detail",1).putBoolean("tile_indicators",false).commit();
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_TILE_DETAIL");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
     .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();
   setViewport(.4,.43,10.4);
   double[] before=(double[])call(map(),"viewport",new Class[]{});
   Method world=map().getClass().getDeclaredMethod("world");world.setAccessible(true);
   double nativeWorld=256*Math.pow(2,10.4);
   check(Math.abs((Double)world.invoke(map())-nativeWorld)<.001,"legacy detail retains its existing screen scale");
   float density=context.getResources().getDisplayMetrics().density;
   int mode=density>=4?8:density>=3?7:density>=2?6:density>=1.5f?5:4;
   String ratio=mode==8?"8":mode==7?"6":mode==6?"4":mode==5?"3":"2";
   double multiplier=Double.parseDouble(ratio);
   clickDescription("Меню");click("Опции");click("Уровень детализации");click("(1:"+ratio+")");
   check(prefs.getInt("map_render_mode",-1)==mode,"selected reference coefficient is stored");
   check(Arrays.equals(before,(double[])call(map(),"viewport",new Class[]{})),"resolution preserves center and base map level");
   check(Math.abs((Double)world.invoke(map())-nativeWorld*multiplier)<.001,"coefficient scales the actual rendered scene");
   clickDescription("Меню");click("Опции");click("Уровень детализации");
   waitText("Отмена");
   mapEvidence("settings-resolution-reference","after","Уровень детализации","density-dependent choices and Cancel");
   click("Отмена");
   check(prefs.getInt("map_render_mode",-1)==mode,"cancel preserves the chosen coefficient");
   activity=recreateForStateCheck(activity);stableMainMap();
   world=map().getClass().getDeclaredMethod("world");world.setAccessible(true);
   double[] restoredView=(double[])call(map(),"viewport",new Class[]{});
   check(restoredView[0]==before[0]&&restoredView[1]==before[1]&&restoredView[2]==(double)(float)before[2],
       "recreated map preserves center and the supported float zoom storage");
   double restoredWorld=256*Math.pow(2,restoredView[2])*multiplier;
   check(Math.abs((Double)world.invoke(map())-restoredWorld)<.001,
       "recreated map restores display coefficient and viewport");
   clickDescription("Карты");click("Опции");click("Индикаторы загрузки карты");
   Field indicator=activity.getClass().getDeclaredField("tileCoverage");indicator.setAccessible(true);
   check(prefs.getBoolean("tile_indicators",false)&&((android.view.View)indicator.get(activity)).getVisibility()==android.view.View.VISIBLE,
       "visible tile indicators are available and persistent");
   capture("reference-resolution");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   call(store,"close",new Class[]{});
   SharedPreferences.Editor restore=prefs.edit().putInt("map_tile_detail",oldDetail).putBoolean("tile_indicators",oldIndicators);
   if(hadMode)restore.putInt("map_render_mode",oldMode);else restore.remove("map_render_mode");
   restore.commit();
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previous).commit();
  }
 }
 void mapTwist()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  SharedPreferences prefs=context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0);
  boolean oldManual=prefs.getBoolean("rotate_map_touch",true),oldMagnetic=prefs.getBoolean("rotate_map_compass",false);
  boolean oldPinch=prefs.getBoolean("zoom_pinch",true),oldSlider=prefs.getBoolean("zoom_slider",false),
      oldLongPress=prefs.getBoolean("long_press_map_only",false),oldTap=prefs.getBoolean("zoom_double_tap",false);
  boolean oldPitch=prefs.getBoolean("map_pitch",true);
  long previous=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  try{
   prefs.edit().putBoolean("rotate_map_touch",false).putBoolean("rotate_map_compass",false)
      .putBoolean("zoom_pinch",true).putBoolean("zoom_slider",false).putBoolean("long_press_map_only",false)
      .putBoolean("zoom_double_tap",false).putBoolean("map_pitch",false).commit();
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MAP_TWIST");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
     .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();
   clickDescription("Меню");click("Настройки");clickPreference("Поворот карты жестом");sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   setViewport(.5,.5,8);
   android.view.View surface=(android.view.View)map();
   Field bearing=surface.getClass().getDeclaredField("bearing");bearing.setAccessible(true);
   runOnMainSync(()->{
    float x=surface.getWidth()/2f,y=surface.getHeight()/2f;
    long now=android.os.SystemClock.uptimeMillis();
    twistEvent(surface,now,0,0,x-50,y,x+50,y);
    twistEvent(surface,now,1,5|(1<<8),x-50,y,x+50,y);
    twistEvent(surface,now,2,2,x,y-50,x,y+50);
    try{
     float during=bearing.getFloat(surface);
     check(during>270&&during<272,"rotation is smoothed with limited lag while the fingers move");
    }catch(IllegalAccessException error){throw new AssertionError(error);}
    twistEvent(surface,now,3,6|(1<<8),x,y-50,x,y+50);
    twistEvent(surface,now,4,1,x,y-50,x,y+50);
   });
   check(prefs.getBoolean("rotate_map_touch",false),"manual rotation is opt-in");
   check(Math.abs(prefs.getFloat("view_"+id+"_bearing",0)-270)<.01,"quarter-turn persisted");
   double[] center=(double[])call(surface,"viewport",new Class[]{});
   check(Math.abs(center[0]-.5)<1e-7&&Math.abs(center[1]-.5)<1e-7&&Math.abs(center[2]-8)<1e-7,
      "two-finger twist around the centre preserves map centre and scale");
   AccessibilityNodeInfo compass=findDescription(getUiAutomation().getRootInActiveWindow(),"Ориентирование");
   check(compass!=null,"bottom compass button is available after a twist");
   android.graphics.Rect compassBounds=new android.graphics.Rect();
   compass.getBoundsInScreen(compassBounds);
   float compassX=compassBounds.exactCenterX(),compassY=compassBounds.exactCenterY();
   long press=android.os.SystemClock.uptimeMillis();
   sendPointerSync(android.view.MotionEvent.obtain(press,press,0,compassX,compassY,0));
   Thread.sleep(android.view.ViewConfiguration.getLongPressTimeout()+200);
   sendPointerSync(android.view.MotionEvent.obtain(press,android.os.SystemClock.uptimeMillis(),1,compassX,compassY,0));
   waitText("Показывать компас");
   check(Math.abs(bearing.getFloat(surface)-270)<.01,"holding the compass opens orientation and preserves the visible angle");
   mapEvidence("compass-button-menu","after","Ориентирование","long press preserves the manual bearing");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   stableMainMap();
   press=android.os.SystemClock.uptimeMillis();
   sendPointerSync(android.view.MotionEvent.obtain(press,press,0,compassX,compassY,0));
   sendPointerSync(android.view.MotionEvent.obtain(press,android.os.SystemClock.uptimeMillis(),1,compassX,compassY,0));
   waitForIdleSync();
   check(bearing.getFloat(surface)==0&&prefs.getFloat("view_"+id+"_bearing",Float.NaN)==0,
       "a short tap resets both the visible and saved manual bearing to north");
   check(!visibleText("Показывать компас")&&Arrays.equals(center,(double[])call(surface,"viewport",new Class[]{})),
       "a short tap on a rotated map does not open a menu or move the map centre and scale");
   mapEvidence("compass-button-north","after","Ориентирование","short tap resets the map to north");
   clickDescription("Ориентирование");waitText("Показывать компас");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   clickDescription("Меню");click("Опции");click("Управление масштабом");click("Масштабирование жестом");
   setViewport(.5,.5,8);
   runOnMainSync(()->{
    float x=surface.getWidth()/2f,y=surface.getHeight()/2f;
    long now=android.os.SystemClock.uptimeMillis();
    twistEvent(surface,now,0,0,x-50,y,x+50,y);
    twistEvent(surface,now,1,5|(1<<8),x-50,y,x+50,y);
    twistEvent(surface,now,2,2,x-100,y,x+100,y);
    twistEvent(surface,now,3,6|(1<<8),x-100,y,x+100,y);
    twistEvent(surface,now,4,1,x-100,y,x+100,y);
   });
   double[] fixed=(double[])call(surface,"viewport",new Class[]{});
   check(!prefs.getBoolean("zoom_pinch",true)&&Math.abs(fixed[2]-8)<1e-7,
      "pinch setting blocks scale even in the twist handler");
   clickDescription("Меню");click("Опции");click("Управление масштабом");
   click("Инструмент масштабирования");click("Слайдер");
   Field slider=activity.getClass().getDeclaredField("zoomSlider");slider.setAccessible(true);
   check(prefs.getBoolean("zoom_slider",false)&&slider.get(activity) instanceof android.widget.SeekBar,
      "slider mode replaces the button controls and persists");
   clickDescription("Меню");click("Опции");click("Долгое нажатие на карту");click("Показать только карту");
   Field only=activity.getClass().getDeclaredField("mapOnly");only.setAccessible(true);
   runOnMainSync(()->{
    try{call(activity,"longPressed",new Class[]{double.class,double.class},0d,0d);}
    catch(Exception error){throw new IllegalStateException(error);}
   });
   check(only.getBoolean(activity),"long press activates map-only mode");
   runOnMainSync(()->activity.onBackPressed());
   check(!only.getBoolean(activity)&&!activity.isFinishing(),"Back restores chrome and keeps the map open");
   clickDescription("Меню");click("Опции");click("Управление масштабом");click("Быстрые двойные касания");
   setViewport(.5,.5,8);
   runOnMainSync(()->{
    float x=surface.getWidth()/2f,y=surface.getHeight()/2f;
    long now=android.os.SystemClock.uptimeMillis();
    twistEvent(surface,now,0,0,x,y,x,y);
    twistEvent(surface,now,1,1,x,y,x,y);
    twistEvent(surface,now,2,0,x,y,x,y);
    twistEvent(surface,now,3,1,x,y,x,y);
   });
   check(((double[])call(surface,"viewport",new Class[]{}))[2]==9,"double tap on one point zooms in");
   runOnMainSync(()->{
    float x=surface.getWidth()/2f,y=surface.getHeight()/2f;
    long now=android.os.SystemClock.uptimeMillis();
    twistEvent(surface,now,0,0,x-60,y,x,y);
    twistEvent(surface,now,1,1,x-60,y,x,y);
    twistEvent(surface,now,2,0,x+60,y,x,y);
    twistEvent(surface,now,3,1,x+60,y,x,y);
   });
   check(((double[])call(surface,"viewport",new Class[]{}))[2]==8,"double tap on different points zooms out");
   String pitchKey="view_"+id+"_pitch";
   runOnMainSync(()->threeFingerSwipe(surface,0,90));
   check(prefs.getFloat(pitchKey,0)<.01,"the perspective option still disables tilt gestures");
   clickDescription("Меню");click("Настройки");clickPreference("Перспективный вид карты");sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   runOnMainSync(()->{
    float x=surface.getWidth()/2f,y=surface.getHeight()/2f;
    long now=android.os.SystemClock.uptimeMillis();
    twistEvent(surface,now,0,0,x-50,y,x+50,y);
    twistEvent(surface,now,1,5|(1<<8),x-50,y,x+50,y);
    twistEvent(surface,now,2,2,x-50,y+100,x+50,y+100);
    check(prefs.getFloat(pitchKey,0)==0,"vertical movement of two fingers keeps the map flat");
    twistEvent(surface,now,3,2,x,y+50,x,y+150);
    twistEvent(surface,now,4,6|(1<<8),x,y+50,x,y+150);
    twistEvent(surface,now,5,1,x,y+50,x,y+150);
   });
   check(prefs.getFloat(pitchKey,0)==0&&Math.abs(bearing.getFloat(surface)-270)<.01,
      "a twist with vertical drift still rotates through the correct angle with zero tilt");
   double[] untilted=(double[])call(surface,"viewport",new Class[]{});
   runOnMainSync(()->threeFingerSwipe(surface,90,0));
   check(prefs.getFloat(pitchKey,0)==0,"a horizontal three-finger swipe leaves a flat map unchanged");
   runOnMainSync(()->threeFingerSwipe(surface,0,90));
   check(prefs.getFloat(pitchKey,0)>0,"a downward three-finger swipe tilts the map");
   check(Arrays.equals(untilted,(double[])call(surface,"viewport",new Class[]{}))
       &&Math.abs(bearing.getFloat(surface)-270)<.01,"tilt preserves the map centre, zoom and rotation");
   mapEvidence("map-three-finger-tilt","after","Свайп тремя пальцами вниз","map tilted at the same centre and zoom");
   runOnMainSync(()->threeFingerSwipe(surface,0,-90));
   check(prefs.getFloat(pitchKey,0)<.01,"an upward three-finger swipe restores a top-down view");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   call(store,"close",new Class[]{});
   prefs.edit().putBoolean("rotate_map_touch",oldManual).putBoolean("rotate_map_compass",oldMagnetic)
      .putBoolean("zoom_pinch",oldPinch).putBoolean("zoom_slider",oldSlider).putBoolean("long_press_map_only",oldLongPress)
      .putBoolean("zoom_double_tap",oldTap).putBoolean("map_pitch",oldPitch).commit();
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previous).commit();
  }
 }
 private void threeFingerSwipe(android.view.View surface,float dx,float dy){
  float x=surface.getWidth()/2f,y=surface.getHeight()/2f;
  long now=android.os.SystemClock.uptimeMillis();
  twistEvent(surface,now,0,0,x-45,y);
  twistEvent(surface,now,1,5|(1<<8),x-45,y,x,y);
  twistEvent(surface,now,2,5|(2<<8),x-45,y,x,y,x+45,y);
  twistEvent(surface,now,3,2,x-45+dx,y+dy,x+dx,y+dy,x+45+dx,y+dy);
  twistEvent(surface,now,4,6|(2<<8),x-45+dx,y+dy,x+dx,y+dy,x+45+dx,y+dy);
  twistEvent(surface,now,5,6|(1<<8),x-45+dx,y+dy,x+dx,y+dy);
  twistEvent(surface,now,6,1,x-45+dx,y+dy);
 }
 void twistEvent(android.view.View view,long now,int index,int action,float... positions) {
  int count=action==0||action==1?1:positions.length/2;
  android.view.MotionEvent.PointerProperties[] properties=new android.view.MotionEvent.PointerProperties[count];
  android.view.MotionEvent.PointerCoords[] coords=new android.view.MotionEvent.PointerCoords[count];
  for(int i=0;i<count;i++){
   properties[i]=new android.view.MotionEvent.PointerProperties();
   properties[i].id=i;
   properties[i].toolType=android.view.MotionEvent.TOOL_TYPE_FINGER;
   coords[i]=new android.view.MotionEvent.PointerCoords();
   coords[i].x=positions[i*2];
   coords[i].y=positions[i*2+1];
  }
  android.view.MotionEvent event=android.view.MotionEvent.obtain(now,now+index*16,action,count,properties,coords,0,0,1,1,0,0,
     android.view.InputDevice.SOURCE_TOUCHSCREEN,0);
  try{view.dispatchTouchEvent(event);}finally{event.recycle();}
 }
 void mapAppearance()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  SharedPreferences prefs=context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0);
  boolean hadNativeSize=prefs.contains("map_panel_size_mode"),hadNativeColor=prefs.contains("map_panel_background_argb");
  int nativeSize=prefs.getInt("map_panel_size_mode",3),nativeColor=prefs.getInt("map_panel_background_argb",0xf2232d1d);
  int oldSize=prefs.getInt("map_panel_size",0),oldColor=prefs.getInt("map_panel_color",0);
  boolean oldBorder=prefs.getBoolean("map_marker_borders",true),oldShadow=prefs.getBoolean("map_marker_shadows",true);
  boolean oldLocked=prefs.getBoolean("map_show_locked",false);
  long previousProject=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  try{
   prefs.edit().remove("map_panel_size_mode").remove("map_panel_background_argb").putInt("map_panel_size",0).putInt("map_panel_color",0).putBoolean("map_marker_borders",true)
     .putBoolean("map_marker_shadows",false).putBoolean("map_show_locked",false).commit();
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MAP_APPEARANCE");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
      .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();
   Field field=activity.getClass().getDeclaredField("coordinates");field.setAccessible(true);
   TextView panel=(TextView)field.get(activity);
   float originalSize=panel.getTextSize();
   clickDescription("Меню");click("Опции");click("Стиль статус-панелей");
   clickDescription("Размер статус-панелей");click("Крупный");clickDescription("Цвет фона");click("Светлый");
   click("Контуры меток");click("Тени от меток");click("Сохранить");
   check(panel.getTextSize()>originalSize&&prefs.getInt("map_panel_color",-1)==1,"status panel appearance applies immediately");
   check(!prefs.getBoolean("map_marker_borders",true)&&prefs.getBoolean("map_marker_shadows",false),
     "map marker style persists independently");
   clickDescription("Меню");click("Опции");click("Экран карты");click("На заблокированном экране");click("Закрыть");
   check(prefs.getBoolean("map_show_locked",false),"show while locked requires opt-in");
   if(android.os.Build.VERSION.SDK_INT<27)
    check((activity.getWindow().getAttributes().flags&android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)!=0,
      "Android 23 uses the map window flag without changing system keyguard");
   clickDescription("Карты");click("Опции");click("Настройки");
   clickPreference("Стиль статус-панелей");click("Очень мелкий");
   check(prefs.getInt("map_panel_size_mode",0)==1,"reference smallest size saves immediately");
   check(Math.abs(panel.getTextSize()-9*context.getResources().getDisplayMetrics().scaledDensity)<.01,
       "smallest size changes the actual map readout");
   click("Цвет");clickDescription("Красный");
   check(prefs.getInt("map_panel_background_argb",0)==0xffee1010,"short palette tap commits original red");
   click("Цвет");
   android.view.accessibility.AccessibilityNodeInfo blue=findDescription(getUiAutomation().getRootInActiveWindow(),"Синий");
   check(blue!=null&&blue.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_LONG_CLICK),
       "long palette tap edits the draft");
   waitForIdleSync();
   check(prefs.getInt("map_panel_background_argb",0)==0xffee1010,"long palette tap preserves committed color");
   click("Отмена");
   check(prefs.getInt("map_panel_background_argb",0)==0xffee1010,"cancel leaves saved color intact");
   click("Цвет");
   blue=findDescription(getUiAutomation().getRootInActiveWindow(),"Синий");
   check(blue!=null&&blue.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_LONG_CLICK),"edit blue draft");
   waitForIdleSync();
   android.view.View dialog=activeDialogRoot();
   int alphaId=context.getResources().getIdentifier("canvas_color_alpha","id",context.getPackageName());
   android.widget.SeekBar alpha=(android.widget.SeekBar)dialog.findViewById(alphaId);
   check(alpha!=null,"opacity control is available");
   runOnMainSync(()->alpha.setProgress(128));
   activity=recreateForStateCheck(activity);geometryReady();waitText("Цвет");
   click("Сохранить");
   check(prefs.getInt("map_panel_background_argb",0)==0x800064ff,"RGB and alpha draft survive activity recreation");
   field=activity.getClass().getDeclaredField("coordinates");field.setAccessible(true);
   panel=(TextView)field.get(activity);
   check(panel.getBackground() instanceof android.graphics.drawable.ColorDrawable
       &&((android.graphics.drawable.ColorDrawable)panel.getBackground()).getColor()==0x800064ff,
       "chosen ARGB reaches the map panel");
   capture("reference-panel-color");
   click("Цвет");click("Сбросить");
   int defaultColor=0xf2232d1d;
   check(prefs.getInt("map_panel_background_argb",0)==defaultColor,"color reset restores the original themed background");
   click("Крупный");click("Сбросить");
   check(prefs.getInt("map_panel_size_mode",0)==3
       &&prefs.getInt("map_panel_background_argb",0)==defaultColor,"panel reset restores size and background together");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   call(store,"close",new Class[]{});
   prefs.edit().putInt("map_panel_size",oldSize).putInt("map_panel_color",oldColor).putBoolean("map_marker_borders",oldBorder)
     .putBoolean("map_marker_shadows",oldShadow).putBoolean("map_show_locked",oldLocked).commit();
   SharedPreferences.Editor nativeRestore=prefs.edit();
   if(hadNativeSize)nativeRestore.putInt("map_panel_size_mode",nativeSize);else nativeRestore.remove("map_panel_size_mode");
   if(hadNativeColor)nativeRestore.putInt("map_panel_background_argb",nativeColor);else nativeRestore.remove("map_panel_background_argb");
   nativeRestore.commit();
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previousProject).commit();
  }
 }
 void northReference()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  SharedPreferences prefs=context.getSharedPreferences("display-units",0);
  int previous=prefs.getInt("north",0);
  long previousProject=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  try{
   prefs.edit().putInt("north",0).commit();
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_NORTH_REFERENCE");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
      .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();
   clickDescription("Меню");click("Опции");click("Единицы измерения");
   clickDescription("Направление на север");click("Координатный север");click("Сохранить");
   check(prefs.getInt("north",-1)==2,"grid north preference saved");
   Class<?> ref=context.getClassLoader().loadClass("org.rabochaya.projects.NorthReference");
   Method convergence=ref.getDeclaredMethod("gridConvergence",double.class,double.class);convergence.setAccessible(true);
   check(Math.abs((Double)convergence.invoke(null,56d,15d))<1e-5,"UTM grid matches geographic north at its central meridian");
   check(Double.isNaN((Double)convergence.invoke(null,85d,15d)),"unsupported polar grid reports unavailable");
   Method corrected=ref.getDeclaredMethod("corrected",double.class,double.class,double.class);corrected.setAccessible(true);
   check((Double)corrected.invoke(null,357d,8d,2d)==3d,"declination and convergence rotate the azimuth with wraparound");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   call(store,"close",new Class[]{});
   prefs.edit().putInt("north",previous).commit();
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previousProject).commit();
  }
 }
 void displayUnits()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  SharedPreferences prefs=context.getSharedPreferences("display-units",0);
  int oldDist=prefs.getInt("distance",0), oldBearing=prefs.getInt("bearing",0);
  int oldArea=prefs.getInt("area",0), oldSlope=prefs.getInt("slope",0);
  long previousProject=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  try{
   prefs.edit().putInt("distance",0).putInt("bearing",0).commit();
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_DISPLAY_UNITS");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
     .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();
   setViewport(.5,.5,10);
   check(awaitDescription("Масштаб карты: 10 км"),"metric scale stays compatible");
   clickDescription("Меню");click("Опции");click("Единицы измерения");
   clickDescription("Формат расстояния");click("Морской");
   clickDescription("Азимут");click("Грады");
   clickDescription("Формат площади");click("Гектары");
   clickDescription("Уклон");click("Коэффициент планирования");click("Сохранить");
   check(prefs.getInt("distance",-1)==5&&prefs.getInt("bearing",-1)==1,"distance and azimuth units persist");
   check(awaitDescription("Масштаб карты: 5 мор. ми"),"naval scale draws an integral native distance");
   check(prefs.getInt("area",-1)==1&&prefs.getInt("slope",-1)==2,"area and slope units persist");
   Class<?> math=context.getClassLoader().loadClass("org.rabochaya.projects.DisplayUnits");
   Method azimuth=math.getDeclaredMethod("bearing",double.class,int.class);azimuth.setAccessible(true);
   check(azimuth.invoke(null,90d,1).equals("100 gon")&&azimuth.invoke(null,90d,2).equals("1600 тыс."),
     "right angle reported consistently in gradians and mils");
   check(azimuth.invoke(null,359.999d,1).equals("0 gon")&&azimuth.invoke(null,359.999d,2).equals("0 тыс."),
     "rounded bearings wrap at the north boundary");
   Method heightFormat=math.getDeclaredMethod("elevation",double.class,int.class);heightFormat.setAccessible(true);
   check(heightFormat.invoke(null,30.48d,1).equals("100.0 фт")
       &&heightFormat.invoke(null,Double.NaN,1).equals("—"),"height format handles feet and missing samples");
   Object heightProject=codec.getMethod("parse",byte[].class).invoke(null,(Object)
       "<kml><Document><Placemark><Point><coordinates>1,2,30.48</coordinates></Point></Placemark></Document></kml>".getBytes("UTF-8"));
   Object heightPoint=((List<?>)call(heightProject,"features",new Class[]{boolean.class},true)).get(0);
   Method card=activity.getClass().getDeclaredMethod("cardText",heightPoint.getClass());card.setAccessible(true);
   prefs.edit().putInt("distance",1).commit();
   check(((String)card.invoke(activity,heightPoint)).contains("100.0 фт"),"point card uses chosen height units");
   Method slope=math.getDeclaredMethod("slope",double.class,double.class,int.class);slope.setAccessible(true);
   check(slope.invoke(null,100d,10d,0).equals("10.0 %")&&slope.invoke(null,100d,-10d,2).equals("10.0:1"),
     "slope uses true run and rise");
   Class<?> measure=context.getClassLoader().loadClass("org.rabochaya.projects.SurfaceMeasurement");
   Method area=measure.getDeclaredMethod("area",List.class);area.setAccessible(true);
   List<double[]> across=Arrays.asList(new double[]{179.5,0},new double[]{-179.5,0},
     new double[]{-179.5,1},new double[]{179.5,1});
   List<double[]> hole=Arrays.asList(new double[]{179.75,.25},new double[]{-179.75,.25},
     new double[]{-179.75,.75},new double[]{179.75,.75});
   double whole=(Double)area.invoke(null,Collections.singletonList(across));
   double perforated=(Double)area.invoke(null,Arrays.asList(across,hole));
   check(whole>1.23e10&&whole<1.24e10&&Math.abs(perforated/whole-.75)<.001,
     "surface calculation wraps the antimeridian and subtracts the inner ring");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   call(store,"close",new Class[]{});
   prefs.edit().putInt("distance",oldDist).putInt("bearing",oldBearing).putInt("area",oldArea).putInt("slope",oldSlope).commit();
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previousProject).commit();
  }
 }
 void barometerSettings()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  SharedPreferences prefs=context.getSharedPreferences("barometer-display",0);
  int oldUnit=prefs.getInt("unit",0);
  long previousProject=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  try{
   prefs.edit().putInt("unit",0).commit();
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_BAROMETER");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
     .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();
   clickDescription("Файловый менеджер");click("Барометр");waitText("Барометр");
   clickDescription("Давление");click("Миллиметры ртутного столба");
   check(prefs.getInt("unit",-1)==1,"pressure units saved");
   Class<?> math=context.getClassLoader().loadClass("org.rabochaya.projects.BarometerDialog");
   Field barometerField=activity.getClass().getDeclaredField("barometer");
   barometerField.setAccessible(true);
   Object barometer=barometerField.get(activity);
   Field pressure=math.getDeclaredField("pressure");
   pressure.setAccessible(true);
   Field calibrate=math.getDeclaredField("calibrate");
   calibrate.setAccessible(true);
   android.widget.Button calibrateButton=(android.widget.Button)calibrate.get(barometer);
   runOnMainSync(()->{
    try{pressure.setDouble(barometer,900d);}
    catch(IllegalAccessException error){throw new IllegalStateException(error);}
    calibrateButton.setEnabled(true);
   });
   click("Калибровать");
   waitText("Для получения точных показаний барометр необходимо откалибровать.");
   waitText("и введите значение высоты в качестве эталонного.");
   String[] elevationHint={null};
   runOnMainSync(()->{
    List<android.widget.EditText> fields=new ArrayList<>();
    collectInputs(activeDialogRoot(),fields);
    if(fields.size()==1)elevationHint[0]=fields.get(0).getHint().toString();
   });
   check("Текущая высота".equals(elevationHint[0]),"barometer calibration uses the reference elevation hint");
   mapEvidence("barometer-calibration","after","Калибровать","reference instructions and elevation field");
   inputs("1200");
   float previousBaseline=prefs.getFloat("sea_level_hpa",0);
   click("Отмена");
   check(prefs.getFloat("sea_level_hpa",0)==previousBaseline,"cancelled reference calibration text flow leaves baseline unchanged");
   click("Закрыть");
   Method convert=math.getDeclaredMethod("convert",double.class,int.class);convert.setAccessible(true);
   check(Math.abs((Double)convert.invoke(null,1013.25,1)-760)<.01,"standard atmosphere converts to 760 mmHg");
   check(Math.abs((Double)convert.invoke(null,1013.25,0)-1013.25)<.01
       &&Math.abs((Double)convert.invoke(null,1013.25,2)-29.92)<.01,"hPa and inHg preserve the selected pressure scale");
   Method baseline=math.getDeclaredMethod("seaLevel",double.class,double.class);baseline.setAccessible(true);
   Method height=math.getDeclaredMethod("elevation",double.class,double.class);height.setAccessible(true);
   double calibrated=(Double)baseline.invoke(null,900d,1200d);
   check(Math.abs((Double)height.invoke(null,900d,calibrated)-1200d)<.01,"manual elevation calibrates local pressure");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   call(store,"close",new Class[]{});
   prefs.edit().putInt("unit",oldUnit).commit();
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previousProject).commit();
  }
 }
 void mapCompassSettings()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  SharedPreferences prefs=context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0);
  boolean priorRotation=prefs.getBoolean("rotate_map_compass",false);
  boolean previousShow=prefs.getBoolean("show_map_compass",false);int previousCourse=prefs.getInt("map_compass_course",0);
  long previousProject=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  try{
   prefs.edit().putBoolean("rotate_map_compass",false).putBoolean("show_map_compass",false).putInt("map_compass_course",0).commit();
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MAP_COMPASS");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
     .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();
   clickDescription("Ориентирование");click("Показывать компас");
   Field panel=activity.getClass().getDeclaredField("compassPanel");panel.setAccessible(true);
   android.view.View readout=(android.view.View)panel.get(activity);
   check(readout.isShown()&&prefs.getBoolean("show_map_compass",false),"magnetic compass toggles on");
   clickDescription("Ориентирование");click("Показывать компас");
   check(!readout.isShown()&&!prefs.getBoolean("show_map_compass",true),"compass panel can be hidden");
   clickDescription("Ориентирование");click("Вращать карту по компасу");
   check(prefs.getBoolean("rotate_map_compass",false)&&!readout.isShown(),"rotation works independently of the compass panel");
   clickDescription("Ориентирование");click("Вращать карту по компасу");
   check(!prefs.getBoolean("rotate_map_compass",true),"rotation can be disabled");
   checkRotatedPan();
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   call(store,"close",new Class[]{});
   prefs.edit().putBoolean("rotate_map_compass",priorRotation).putBoolean("show_map_compass",previousShow).putInt("map_compass_course",previousCourse).commit();
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previousProject).commit();
  }
 }
 void checkRotatedPan()throws Exception{
  android.view.View surface=(android.view.View)map();
  setViewport(.5,.5,8);
  Method heading=surface.getClass().getDeclaredMethod("setBearing",double.class);heading.setAccessible(true);
  runOnMainSync(()->{try{heading.invoke(surface,90d);}catch(Exception failure){throw new AssertionError(failure);}});
  dragMapSurface(surface);
  double[] moved=(double[])call(surface,"viewport",new Class[]{});
  check(Math.abs(moved[0]-.5)<1e-7&&moved[1]<.5,"rightward pan at 90 degrees moves along the projected meridian");
  runOnMainSync(()->{try{heading.invoke(surface,0d);}catch(Exception failure){throw new AssertionError(failure);}});
 }

 void gridStyle()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  SharedPreferences settings=context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0);
  boolean hadGrid=settings.getBoolean("show_geographic_grid",false), priorLabels=settings.getBoolean("grid_minor_labels",false);
  int priorDensity=settings.getInt("grid_density",1), priorPattern=settings.getInt("grid_pattern",0);
  int priorStep=settings.getInt("grid_step_metres",0);
  long previousProject=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  try{
   settings.edit().putBoolean("show_geographic_grid",true).putBoolean("grid_minor_labels",false)
     .putInt("grid_density",1).putInt("grid_pattern",0).putInt("grid_step_metres",0).commit();
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_GRID_STYLE");
   final Intent intent=new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
     .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   activity=startActivitySync(intent);stableMainMap();
   clickDescription("Меню");click("Опции");click("Вид координатных сеток");
   clickDescription("Плотность линий");click("Плотная");
   clickDescription("Стиль линий");click("Штриховые");
   click("Отобразить надписи на вспомогательных линиях");click("Сохранить");
   check(settings.getInt("grid_density",-1)==2&&settings.getInt("grid_pattern",-1)==2
     &&settings.getBoolean("grid_minor_labels",false),"grid appearance persists all controls");
   final Activity previous=activity;runOnMainSync(previous::finish);waitForIdleSync();
   activity=startActivitySync(intent);stableMainMap();
   clickDescription("Меню");click("Опции");click("Вид координатных сеток");
   waitText("Плотная");waitText("Штриховые");
   click("Отобразить надписи на вспомогательных линиях");click("Отмена");
   check(settings.getBoolean("grid_minor_labels",false),"cancel preserves adopted grid appearance");
   String[] names={"1 × 1 км","2 × 2 км","5 × 5 км"};
   int[] metres={1000,2000,5000};
   for(int i=0;i<names.length;i++){
    clickDescription("Меню");click("Опции");click("Вид координатных сеток");
    clickDescription("Шаг координатной сетки");click(names[i]);click("Сохранить");
    check(settings.getInt("grid_step_metres",-1)==metres[i],"saved fixed grid step in metres");
    checkGridSpacing(metres[i]);
   }
   clickDescription("Меню");click("Опции");click("Вид координатных сеток");
   waitText("5 × 5 км");
   clickDescription("Шаг координатной сетки");click("1 × 1 км");click("Отмена");
   check(settings.getInt("grid_step_metres",-1)==5000,"cancel retains the previously saved step");
   clickDescription("Карты");click("Опции");click("Настройки");
   clickPreference("Вид координатных сеток");
   waitText("5 × 5 км");
   clickDescription("Шаг координатной сетки");click("Автоматически");click("OK");
   check(settings.getInt("grid_step_metres",-1)==0,"both settings routes use the same saved step");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   call(store,"close",new Class[]{});
   settings.edit().putBoolean("show_geographic_grid",hadGrid).putBoolean("grid_minor_labels",priorLabels)
     .putInt("grid_density",priorDensity).putInt("grid_pattern",priorPattern).putInt("grid_step_metres",priorStep).commit();
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previousProject).commit();
  }
 }
 private void checkGridSpacing(int metres)throws Exception{
  Class<?> areaType=owned("SnapshotArea");
  Constructor<?> bounds=areaType.getDeclaredConstructor(double.class,double.class,double.class,double.class,int.class);
  bounds.setAccessible(true);
  Object area=bounds.newInstance(13d,51.9d,13.3d,52.1d,13);
  SortedSet<Integer> east=new TreeSet<>(),north=new TreeSet<>();
  android.graphics.Canvas probe=new android.graphics.Canvas(){
   @Override public void drawText(String text,float x,float y,android.graphics.Paint paint){
    if(paint.getStyle()!=android.graphics.Paint.Style.FILL)return;
    if(text.endsWith(" E"))east.add(Integer.parseInt(text.substring(0,text.length()-2)));
    if(text.endsWith(" N"))north.add(Integer.parseInt(text.substring(0,text.length()-2)));
   }
  };
  Object view=map();
  Method overlays=view.getClass().getDeclaredMethod("snapshotOverlays",android.graphics.Canvas.class,
      areaType,boolean.class,boolean.class);
  overlays.setAccessible(true);
  runOnMainSync(()->{
   try{overlays.invoke(view,probe,area,false,true);}catch(ReflectiveOperationException e){throw new AssertionError(e);}
  });
  for(SortedSet<Integer> axis:Arrays.asList(east,north)){
   check(axis.size()>=2,"fixed grid has multiple lines in both directions");
   int previous=axis.first()-metres;
   for(int value:axis){
    check(value%metres==0&&value-previous==metres,"export grid follows the selected interval");
    previous=value;
   }
  }
 }
 void geometrySplit()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  String xml="<kml><Document><Placemark id='split_route'><name>QA_SPLIT</name>"
    +"<description>Сохранить описание</description><LineString><coordinates>10,20,1 11,21,2 12,22,3</coordinates></LineString>"
    +"</Placemark></Document></kml>";
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_SPLIT_PROJECT");
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.GeometryEditorActivity")
     .putExtra("project",id).putExtra("feature","split_route").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   geometryReady();
   byte[] before=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});
   click("Действия");click("Редактировать вершины");click("2. 21.0 11.0 2.0");click("Разделить здесь");click("Отмена");
   check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"cancelled split preserves project");
   click("Действия");click("Редактировать вершины");click("2. 21.0 11.0 2.0");click("Разделить здесь");click("Разделить");
   geometryReady();
   doc=call(store,"load",new Class[]{long.class},id);
   org.w3c.dom.Element parent=(org.w3c.dom.Element)call(doc,"root",new Class[]{});
   org.w3c.dom.NodeList lines=parent.getElementsByTagNameNS("*","coordinates");
   check(lines.getLength()==2,"split persists as two lines");
   check(lines.item(0).getTextContent().equals("10,20,1 11,21,2")&&lines.item(1).getTextContent().equals("11,21,2 12,22,3"),
     "both saved lines retain their original coordinate tuples");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }
 void geometryScreen()throws Exception{
  Context context=getTargetContext();installTileFixture();int network=requests.get();long oldSession=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;final String featureId="qa_geometry";
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Placemark id='qa_geometry'><name>QA_GEOMETRY</name><description><![CDATA[QA_NOTE <a href='attachments/keep.bin'>keep.bin</a>]]></description><Style><LineStyle><color>ff00ff00</color></LineStyle></Style><MultiGeometry><LineString id='qa_route'><altitudeMode>absolute</altitudeMode><coordinates>10,20,30 11,21,40</coordinates></LineString><Polygon id='qa_polygon'><outerBoundaryIs id='qa_outer'><LinearRing><coordinates>0,0 10,0 10,10 0,0</coordinates></LinearRing></outerBoundaryIs><innerBoundaryIs id='qa_hole'><LinearRing><coordinates>1,1,7 2,1,8 2,2,9 1,1,7</coordinates></LinearRing></innerBoundaryIs></Polygon></MultiGeometry></Placemark></Document></kml>";
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));Map payload=(Map)codec.getField("assets").get(doc);payload.put("attachments/keep.bin",new byte[]{7,8,9});id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_GEOMETRY_PROJECT");final Intent editor=new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.GeometryEditorActivity").putExtra("project",id).putExtra("feature",featureId).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   activity=startActivitySync(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();doc=call(store,"load",new Class[]{long.class},id);final Object feature=((List)call(doc,"features",new Class[]{boolean.class},false)).get(0);runOnMainSync(new Runnable(){public void run(){try{call(activity,"picked",new Class[]{feature.getClass()},feature);}catch(Exception e){throw new RuntimeException(e);}}});ActivityMonitor monitor=addMonitor("org.rabochaya.projects.GeometryEditorActivity",null,false);click("Координаты и контуры");activity=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(activity!=null,"map card opens real geometry editor");geometryReady();check(geometryInput().equals("20 10 30\n21 11 40"),"route editor uses latitude longitude altitude");
   byte[] beforeVertices=(byte[])call(doc,"xml",new Class[]{});
   click("Действия");click("Редактировать вершины");click("1. 20.0 10.0 30.0");click("Изменить координаты");inputs("91 0");click("Применить");check(geometryInput().equals("20 10 30\n21 11 40"),"invalid vertex dialog leaves editor input intact");check(find(getUiAutomation().getRootInActiveWindow(),"Применить",true)!=null,"invalid vertex dialog stays open");inputs("22 32 42");click("Применить");check(geometryInput().startsWith("22.0 32.0 42.0"),"selected vertex updated in unsaved text");
   click("Действия");click("Редактировать вершины");click("1. 22.0 32.0 42.0");click("Вставить после");inputs("23 33 43");click("Применить");check(geometryInput().split("\\n").length==3,"vertex insertion adds one row");
   String beforeMove=geometryInput();
   click("Действия");click("Редактировать вершины");click("2. 23.0 33.0 43.0");
   AccessibilityNodeInfo moveUp=waitText("Переместить вверх"),moveDown=waitText("Переместить вниз");
   check("Переместить вверх".contentEquals(moveUp.getText())
       &&"Переместить вниз".contentEquals(moveDown.getText()),"vertex menu displays both reference move labels");
   mapEvidence("vertex-move-menu","after","Вершина 2","both move actions in the middle vertex menu");
   click("Отмена");
   check(beforeMove.equals(geometryInput()),"cancelling the vertex menu retains unsaved vertex order");
   mapEvidence("vertex-move-return","after","Отмена","returned to unchanged geometry editor");
   click("Действия");click("Редактировать вершины");click("2. 23.0 33.0 43.0");
   click("Переместить вверх");
   check(geometryInput().startsWith("23.0 33.0 43.0"),"vertex move changes ordering");
   click("Действия");click("Редактировать вершины");click("1. 23.0 33.0 43.0");click("Удалить вершину");click("Отмена");check(geometryInput().split("\\n").length==3,"cancelled deletion retains vertex");
   click("Действия");click("Редактировать вершины");click("1. 23.0 33.0 43.0");click("Удалить вершину");click("Удалить");check(geometryInput().split("\\n").length==2,"confirmed deletion removes selected vertex");check(Arrays.equals(beforeVertices,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"vertex actions do not commit before save");
   String outerBefore=kmlCoordinate(doc,"qa_outer"),holeBefore=kmlCoordinate(doc,"qa_hole");inputs("22 32 42\n23 33 43\n24 34 44");click("Сохранить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(kmlCoordinate(doc,"qa_route").contains("32.0,22.0,42.0"),"route vertices saved to SQLite");check(kmlCoordinate(doc,"qa_outer").equals(outerBefore)&&kmlCoordinate(doc,"qa_hole").equals(holeBefore),"route edit preserves polygon and hole");check(Arrays.equals((byte[])((Map)codec.getField("assets").get(doc)).get("attachments/keep.bin"),new byte[]{7,8,9}),"editing preserves attachment payload");byte[] committed=(byte[])call(doc,"xml",new Class[]{});
   inputs("0 0");click("Сохранить");check(Arrays.equals(committed,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"invalid route leaves project unchanged");
   final String draft="25 35 45\n26 36 46";inputs(draft);click("Закрыть");click("Сохранить черновик");waitForIdleSync();activity=startActivitySync(editor);geometryReady();waitText("Восстановлен локальный черновик");check(geometryInput().equals(draft),"unsaved vertices restored from private draft");check(Arrays.equals(committed,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"draft recovery does not commit project automatically");click("Сохранить");geometryReady();
   clickDescription("Выбор геометрии и контура");click("Геометрия 0.1 · внутренний контур 1");inputs("3 3 5\n3 4 6\n4 4 7");click("Сохранить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(kmlCoordinate(doc,"qa_outer").equals(outerBefore),"hole edit preserves outer ring");check(kmlCoordinate(doc,"qa_hole").startsWith("3.0,3.0,5.0"),"selected hole updated");
   clickDescription("Выбор геометрии и контура");click("Геометрия 0.1 · внешний контур");click("Действия");click("Добавить внутренний контур");inputs("5 5\n5 6\n6 6");click("Сохранить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);List parts=(List)staticCall("GeometryEdits","parts",new Class[]{org.w3c.dom.Element.class},element(doc,featureId));check(parts.size()==4,"new polygon hole is separate part");byte[] holeBeforeDelete=(byte[])call(doc,"xml",new Class[]{});clickDescription("Выбор геометрии и контура");click("Геометрия 0.1 · внутренний контур 2");click("Действия");click("Удалить внутренний контур");click("Удалить контур");geometryReady();check(Arrays.equals(holeBeforeDelete,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"hole confirmation alone never writes KML before explicit Save");click("Сохранить");geometryReady();doc=call(store,"load",new Class[]{long.class},id);check(((List)staticCall("GeometryEdits","parts",new Class[]{org.w3c.dom.Element.class},element(doc,featureId))).size()==3,"only selected hole removed");
   clickDescription("Выбор геометрии и контура");click("Геометрия 0.0 · LineString");inputs("30 40\n31 41");Object current=call(store,"load",new Class[]{long.class},id);List currentParts=(List)staticCall("GeometryEdits","parts",new Class[]{org.w3c.dom.Element.class},element(current,featureId));Object part=currentParts.get(0);staticCall("GeometryEdits","replace",new Class[]{org.w3c.dom.Element.class,String.class,String.class,String.class},element(current,featureId),part.getClass().getField("key").get(part),part.getClass().getField("token").get(part),"40 50\n41 51");call(store,"saveDocument",new Class[]{long.class,codec},id,current);byte[] newer=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});click("Сохранить");geometryReady();waitText("Геометрия изменилась");check(Arrays.equals(newer,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"stale UI cannot overwrite newer geometry");check(geometryInput().equals("30 40\n31 41"),"conflicting input remains available");check(requests.get()==network,"geometry editor and draft operations make no network requests");capture("geometry-editor");
  }finally{
   if(activity!=null){final Activity last=activity;runOnMainSync(new Runnable(){public void run(){last.finish();}});waitForIdleSync();}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);staticCall("GeometryDraft","delete",new Class[]{File.class,long.class,String.class},new File(context.getFilesDir(),"geometry-drafts"),id,featureId);}call(store,"close",new Class[]{});context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",oldSession).commit();
  }
 }
 Object editorField(String name)throws Exception{Field f=activity.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(activity);}
 String editorText()throws Exception{final String[] s=new String[1];runOnMainSync(()->{try{s[0]=((android.widget.EditText)editorField("input")).getText().toString();}catch(Exception e){throw new RuntimeException(e);}});return s[0];}
 Object vertexState()throws Exception{return editorField("mapState");}
 int vertexCount()throws Exception{return (Integer)call(vertexState(),"size",new Class[]{});}
 double[] vertex(int index)throws Exception{return (double[])call(vertexState(),"point",new Class[]{int.class},index);}
 android.view.View mapSurface()throws Exception{return (android.view.View)call(editorField("mapCanvas"),"touchSurface",new Class[]{});}
 void mapEditorReady()throws Exception{long end=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<end){waitForIdleSync();if(editorField("mapCanvas")!=null){android.view.View v=mapSurface();if(v.getWidth()>80&&v.getHeight()>80)return;}Thread.sleep(100);}throw new AssertionError("map editor not laid out");}
 float[] vertexPixel(int index)throws Exception{final float[][] p=new float[1][];runOnMainSync(()->{try{p[0]=(float[])call(editorField("mapCanvas"),"screenVertex",new Class[]{int.class},index);}catch(Exception e){throw new RuntimeException(e);}});return p[0];}
 void mapTouch(float x,float y,float tx,float ty,boolean drag,boolean cancel)throws Exception{
  android.view.View surface=mapSurface();int[] at=new int[2];runOnMainSync(()->surface.getLocationOnScreen(at));long down=android.os.SystemClock.uptimeMillis();int[] actions=drag?new int[]{0,2,cancel?3:1}:new int[]{0,1};
  for(int i=0;i<actions.length;i++){android.view.MotionEvent e=android.view.MotionEvent.obtain(down,android.os.SystemClock.uptimeMillis(),actions[i],at[0]+(i==0?x:tx),at[1]+(i==0?y:ty),0);e.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);check(getUiAutomation().injectInputEvent(e,true),"map touchscreen "+actions[i]);e.recycle();Thread.sleep(90);}waitForIdleSync();Thread.sleep(150);
 }
 void dragVertex(int i,float dx,float dy,boolean cancel)throws Exception{float[] p=vertexPixel(i);mapTouch(p[0],p[1],p[0]+dx,p[1]+dy,true,cancel);}
 void addMapPoint(float x,float y)throws Exception{clickDescription("Добавить вершину на карте");android.view.View v=mapSurface();mapTouch(v.getWidth()*x,v.getHeight()*y,v.getWidth()*x,v.getHeight()*y,false,false);}
 void pinchVertex(int index)throws Exception{
  float[] point=vertexPixel(index);android.view.View surface=mapSurface();int[] at=new int[2];runOnMainSync(()->surface.getLocationOnScreen(at));long down=android.os.SystemClock.uptimeMillis();
  int minimumSpan=-1;try{Object config=android.view.ViewConfiguration.get(getTargetContext());minimumSpan=(Integer)config.getClass().getMethod("getScaledMinimumScalingSpan").invoke(config);}catch(NoSuchMethodException unavailable){}
  float width=surface.getWidth(),inset=8;
  check(point[0]>inset&&point[0]<width-inset&&point[1]>0&&point[1]<surface.getHeight(),"pinch begins on visible vertex within canvas");
  boolean right=point[0]<width/2;float room=right?width-inset-point[0]:point[0]-inset;
  float second=point[0]+(right?1:-1)*Math.min(100,room*.75f);
  float firstEnd=right?inset:width-inset,secondEnd=right?width-inset:inset;
  check(width-2*inset>Math.max(0,minimumSpan)+2*android.view.ViewConfiguration.get(getTargetContext()).getScaledTouchSlop(),"canvas permits pinch beyond platform minimum span");
  android.view.MotionEvent.PointerProperties[] props=new android.view.MotionEvent.PointerProperties[2];for(int i=0;i<2;i++){props[i]=new android.view.MotionEvent.PointerProperties();props[i].id=i;props[i].toolType=android.view.MotionEvent.TOOL_TYPE_FINGER;}
  // Crossing minSpan starts scaling with factor 1. Keep moving afterwards;
  // both complete pointer paths stay inside the actual canvas on each API.
  int moves=12;
  for(int step=0;step<moves+4;step++){
   int action=step==0?0:step==1?5|(1<<8):step==moves+2?6|(1<<8):step==moves+3?1:2;
   int count=step==0||step==moves+3?1:2;float fraction=step<2?0:Math.min(1,(step-1)/(float)moves);
   android.view.MotionEvent.PointerCoords[] coords=new android.view.MotionEvent.PointerCoords[count];
   for(int i=0;i<count;i++){coords[i]=new android.view.MotionEvent.PointerCoords();float from=i==0?point[0]:second,to=i==0?firstEnd:secondEnd;coords[i].x=at[0]+from+(to-from)*fraction;coords[i].y=at[1]+point[1];coords[i].pressure=1;coords[i].size=.1f;}
   android.view.MotionEvent event=android.view.MotionEvent.obtain(down,android.os.SystemClock.uptimeMillis(),action,count,props,coords,0,0,1,1,0,0,android.view.InputDevice.SOURCE_TOUCHSCREEN,0);check(getUiAutomation().injectInputEvent(event,true),"map pinch event "+step);event.recycle();Thread.sleep(120);
  }
  waitForIdleSync();Bundle status=new Bundle();status.putString("stream","MAP_PINCH vertex="+Arrays.toString(point)+" origin="+Arrays.toString(at)+" surface="+surface.getWidth()+"x"+surface.getHeight()+" minimumSpan="+minimumSpan+" endSpan="+(width-2*inset)+" moveSamples="+moves+" viewport="+Arrays.toString((double[])call(editorField("mapCanvas"),"viewport",new Class[]{}))+"\n");sendStatus(0,status);
 }
 void finishEditor()throws Exception{if(activity!=null){Activity last=activity;runOnMainSync(()->last.finish());waitForIdleSync();activity=null;}}
 void cleanMapFixture(Object store,long id,String feature)throws Exception{finishEditor();if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},getTargetContext(),id);staticCall("GeometryDraft","delete",new Class[]{File.class,long.class,String.class},new File(getTargetContext().getFilesDir(),"geometry-drafts"),id,feature);}getTargetContext().getSharedPreferences("qa_geometry_map",0).edit().clear().commit();}
 void geometryMapScreen()throws Exception{
  Context context=getTargetContext();installTileFixture();int network=requests.get();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;boolean handoff=false;String feature="qa_map_geometry";
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Placemark id='qa_map_geometry'><name>QA_MAP_GEOMETRY</name><description><![CDATA[QA_NOTE <a href='attachments/keep.bin'>keep.bin</a>]]></description><Style id='keep_style'/><MultiGeometry><LineString id='qa_map_route'><coordinates>10,20,30 11,21,40 12,22,50</coordinates></LineString><Polygon><outerBoundaryIs id='qa_map_outer'><LinearRing><coordinates>0,0,70 10,0,80 10,10,90 0,0,70</coordinates></LinearRing></outerBoundaryIs><innerBoundaryIs id='qa_map_hole'><LinearRing><coordinates>1,1,7 2,1,8 2,2,9 1,1,7</coordinates></LinearRing></innerBoundaryIs></Polygon></MultiGeometry></Placemark></Document></kml>";
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));assets(doc).put("attachments/keep.bin",new byte[]{4,5,6});Object managed=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,feature),"managed.bin","application/octet-stream",new byte[]{9,8,7});String managedHref=value(managed,"href"),managedPath=(String)staticCall("MediaLinks","path",new Class[]{codec,String.class},doc,managedHref);check(links(doc,feature).size()==1,"managed attachment exists in baseline fixture");id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MAP_GEOMETRY");Intent editor=new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.GeometryEditorActivity").putExtra("project",id).putExtra("feature",feature).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   byte[] original=(byte[])call(doc,"xml",new Class[]{});String outer=kmlCoordinate(doc,"qa_map_outer"),hole=kmlCoordinate(doc,"qa_map_hole");activity=startActivitySync(editor);geometryReady();String routeText=editorText();inputs("90 0\n89 1");click("Редактировать на карте");check(editorField("mapCanvas")==null&&editorText().equals("90 0\n89 1"),"polar coordinates are not silently clamped by map editor");inputs(routeText);click("Редактировать на карте");mapEditorReady();
   double[] view=(double[])call(editorField("mapCanvas"),"viewport",new Class[]{});clickDescription("Увеличить карту редактора");check(((double[])call(editorField("mapCanvas"),"viewport",new Class[]{}))[2]>view[2],"editor zoom button changes viewport");clickDescription("Уменьшить карту редактора");android.view.View surface=mapSurface();mapTouch(surface.getWidth()*.18f,surface.getHeight()*.20f,surface.getWidth()*.18f+35,surface.getHeight()*.20f,true,false);check(Math.abs(((double[])call(editorField("mapCanvas"),"viewport",new Class[]{}))[0]-view[0])>1e-7,"empty-space drag pans map");check(editorText().equals(routeText),"map pan leaves coordinates unchanged");clickDescription("Показать весь редактируемый контур");double zoom=((double[])call(editorField("mapCanvas"),"viewport",new Class[]{}))[2];pinchVertex(1);check(((double[])call(editorField("mapCanvas"),"viewport",new Class[]{}))[2]>zoom+.05,"pinch starting on vertex hands off to map zoom");check(editorText().equals(routeText)&&!(Boolean)call(vertexState(),"canUndo",new Class[]{}),"pan and pinch never create vertex edits");clickDescription("Показать весь редактируемый контур");
   dragVertex(1,36,-24,false);check(vertex(1)[2]==40&&vertex(0)[2]==30&&vertex(2)[2]==50,"drag preserves existing altitudes");check(!editorText().equals(routeText),"real drag changes coordinate text");check(Arrays.equals(original,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"drag never commits before Save");File drafts=new File(context.getFilesDir(),"geometry-drafts");check(staticCall("GeometryDraft","load",new Class[]{File.class,long.class,String.class},drafts,id,feature)!=null,"accepted drag writes local draft");
   clickDescription("Отменить действие с вершиной");check(editorText().equals(routeText),"undo returns exact input");check(staticCall("GeometryDraft","load",new Class[]{File.class,long.class,String.class},drafts,id,feature)==null,"undo to baseline clears superseded draft");dragVertex(1,30,-20,true);check(editorText().equals(routeText),"cancelled gesture leaves geometry intact");
   dragVertex(1,36,-24,false);String accepted=editorText();click("Координаты списком");check(geometryInput().equals(accepted),"list shows accepted map edits");click("Редактировать на карте");mapEditorReady();check((Boolean)call(vertexState(),"canUndo",new Class[]{}),"map/list switch retains undo");
   addMapPoint(.35f,.55f);check(vertexCount()==4&&vertex(2)[2]==0&&vertex(3)[2]==50,"insertion retains adjacent heights");clickDescription("Удалить выбранную вершину");click("Удалить");geometryReady();check(vertexCount()==3,"selected vertex removed");clickDescription("Отменить действие с вершиной");check(vertexCount()==4,"deletion undone");clickDescription("Отменить действие с вершиной");check(vertexCount()==3,"insertion undone independently");
   clickDescription("Удалить выбранную вершину");click("Удалить");geometryReady();check(vertexCount()==2,"two-vertex route remains valid");String minimum=editorText();clickDescription("Удалить выбранную вершину");click("Удалить");geometryReady();check(editorText().equals(minimum),"minimum route size enforced");clickDescription("Отменить действие с вершиной");check(vertexCount()==3,"route vertex restored");
   click("Сохранить");geometryReady();mapEditorReady();doc=call(store,"load",new Class[]{long.class},id);String route=kmlCoordinate(doc,"qa_map_route");check(!route.equals("10,20,30 11,21,40 12,22,50")&&route.contains(",40.0"),"edited route persisted in SQLite");check(kmlCoordinate(doc,"qa_map_outer").equals(outer)&&kmlCoordinate(doc,"qa_map_hole").equals(hole),"route save preserves polygon rings");check(Arrays.equals(assets(doc).get("attachments/keep.bin"),new byte[]{4,5,6}),"attachment bytes survive map save");check(links(doc,feature).size()==1&&value(links(doc,feature).get(0),"href").equals(managedHref)&&Arrays.equals(assets(doc).get(managedPath),new byte[]{9,8,7}),"managed attachment link and bytes survive map save");check(element(doc,feature).getElementsByTagNameNS("*","description").item(0).getTextContent().contains("attachments/keep.bin"),"imported relative HTML link retained");
   clickDescription("Выбор геометрии и контура");click("Геометрия 0.1 · внешний контур");mapEditorReady();dragVertex(0,25,-20,false);click("Сохранить");geometryReady();mapEditorReady();doc=call(store,"load",new Class[]{long.class},id);String changedOuter=kmlCoordinate(doc,"qa_map_outer");List parts=(List)staticCall("GeometryEdits","parts",new Class[]{org.w3c.dom.Element.class},element(doc,feature));Object part=parts.get(1);List ring=(List)staticCall("GeometryCoordinates","parse",new Class[]{String.class,String.class},part.getClass().getField("text").get(part),"Polygon");check(Arrays.equals((double[])ring.get(0),(double[])ring.get(ring.size()-1))&&((double[])ring.get(0))[2]==70,"first vertex and closing coordinate move together");check(kmlCoordinate(doc,"qa_map_route").equals(route)&&kmlCoordinate(doc,"qa_map_hole").equals(hole),"outer edit preserves adjacent geometry");
   byte[] beforeHole=(byte[])call(doc,"xml",new Class[]{});click("Действия");click("Добавить внутренний контур");mapEditorReady();check(vertexCount()==0,"new hole opens directly on map");addMapPoint(.62f,.52f);addMapPoint(.72f,.52f);click("Сохранить");check(Arrays.equals(beforeHole,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"two-point hole cannot be saved");addMapPoint(.72f,.65f);click("Сохранить");geometryReady();mapEditorReady();doc=call(store,"load",new Class[]{long.class},id);parts=(List)staticCall("GeometryEdits","parts",new Class[]{org.w3c.dom.Element.class},element(doc,feature));check(parts.size()==4,"new hole is a separate saved ring");check(kmlCoordinate(doc,"qa_map_route").equals(route)&&kmlCoordinate(doc,"qa_map_outer").equals(changedOuter)&&kmlCoordinate(doc,"qa_map_hole").equals(hole),"new hole preserves previous rings and route");Object selected=parts.get((Integer)editorField("current"));check((Boolean)selected.getClass().getField("hole").get(selected),"new saved hole remains selected");String savedHole=(String)selected.getClass().getField("text").get(selected);
   dragVertex(1,15,12,false);String draft=editorText();check(!draft.equals(savedHole),"unsaved map move remains a draft");capture("geometry-map-draft");click("Закрыть");click("Сохранить черновик");waitForIdleSync();activity=null;context.getSharedPreferences("qa_geometry_map",0).edit().putLong("project",id).putString("feature",feature).putString("draft",draft).putString("managed_href",managedHref).putString("managed_path",managedPath).putString("route",route).putString("outer",changedOuter).putString("hole",hole).commit();check(requests.get()==network,"map geometry editing remains local");handoff=true;
  }finally{if(!handoff)cleanMapFixture(store,id,feature);call(store,"close",new Class[]{});}
 }
 void geometryMapReopen()throws Exception{
  Context context=getTargetContext();installTileFixture();int network=requests.get();android.content.SharedPreferences prefs=context.getSharedPreferences("qa_geometry_map",0);long id=prefs.getLong("project",-1);String feature=prefs.getString("feature","");check(id>0&&!feature.isEmpty(),"handoff survived force-stop");Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{
   Object doc=call(store,"load",new Class[]{long.class},id);byte[] before=(byte[])call(doc,"xml",new Class[]{});Intent editor=new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.GeometryEditorActivity").putExtra("project",id).putExtra("feature",feature).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(editor);geometryReady();check(editorText().equals(prefs.getString("draft","")),"map draft survives real process restart");check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"recovery never auto-commits project");click("Редактировать на карте");mapEditorReady();check(!(Boolean)call(vertexState(),"canUndo",new Class[]{}),"new process starts a fresh undo session");click("Сохранить");geometryReady();mapEditorReady();doc=call(store,"load",new Class[]{long.class},id);check(kmlCoordinate(doc,"qa_map_route").equals(prefs.getString("route",""))&&kmlCoordinate(doc,"qa_map_outer").equals(prefs.getString("outer",""))&&kmlCoordinate(doc,"qa_map_hole").equals(prefs.getString("hole","")),"restart and save preserve adjacent shapes");check(Arrays.equals(assets(doc).get("attachments/keep.bin"),new byte[]{4,5,6}),"attachment survives process restart");check(links(doc,feature).size()==1&&value(links(doc,feature).get(0),"href").equals(prefs.getString("managed_href",""))&&Arrays.equals(assets(doc).get(prefs.getString("managed_path","")),new byte[]{9,8,7}),"managed attachment reference and payload survive process restart");List parts=(List)staticCall("GeometryEdits","parts",new Class[]{org.w3c.dom.Element.class},element(doc,feature));Object selected=parts.get((Integer)editorField("current"));List expected=(List)staticCall("GeometryCoordinates","parse",new Class[]{String.class,String.class},prefs.getString("draft",""),"Polygon"),actual=(List)staticCall("GeometryCoordinates","parse",new Class[]{String.class,String.class},selected.getClass().getField("text").get(selected),"Polygon");check(expected.size()==actual.size(),"recovered ring vertex count retained");for(int i=0;i<expected.size();i++)check(Arrays.equals((double[])expected.get(i),(double[])actual.get(i)),"recovered coordinate "+i);check(element(doc,feature).getElementsByTagNameNS("*","Style").getLength()==1,"style survives map editing");check(requests.get()==network,"draft reopen stays local");capture("geometry-map-reopened");
  }finally{cleanMapFixture(store,id,feature);call(store,"close",new Class[]{});}
 }

 void coordinateScreen()throws Exception{
  Context context=getTargetContext();installTileFixture();int requestsBefore=requests.get();long sessionBefore=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);android.content.SharedPreferences panels=context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0);boolean toolsBefore=panels.getBoolean("show_tools",true),coordinatesBefore=panels.getBoolean("show_coordinates",true);boolean labelsBefore=panels.getBoolean("show_labels",true),scaleBefore=panels.getBoolean("show_scale_bar",true);panels.edit().putBoolean("show_tools",true).putBoolean("show_coordinates",true).putBoolean("show_labels",true).putBoolean("show_scale_bar",true).commit();Object store=storeClass.getConstructor(Context.class).newInstance(context);android.content.SharedPreferences settings=context.getSharedPreferences("coordinate-display",0);Map<String,?> original=new HashMap<String,Object>(settings.getAll());long id=-1;
  try{
   settings.edit().clear().putInt("primary",0).putInt("secondary",3).putBoolean("show_secondary",true).commit();
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_COORDINATES");final Intent intent=new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(intent);stableMainMap();
   Field coordinateField=activity.getClass().getDeclaredField("coordinates");
   coordinateField.setAccessible(true);
   TextView coordinatePanel=(TextView)coordinateField.get(activity);
   boolean[] fullPanel={false};
   waitForIdleSync();
   runOnMainSync(()->{
    android.text.Layout layout=coordinatePanel.getLayout();
    fullPanel[0]=layout!=null&&layout.getLineCount()>=2
      &&layout.getLineEnd(layout.getLineCount()-1)==coordinatePanel.getText().length()
      &&layout.getHeight()<=coordinatePanel.getHeight()-coordinatePanel.getCompoundPaddingTop()-coordinatePanel.getCompoundPaddingBottom();
   });
   check(fullPanel[0],"first map layout displays both coordinate formats without clipping");
   waitText("Высота: —");
   setViewport(.5,.5,10);check(awaitDescription("Масштаб карты: 10 км"),"equator scale at zoom 10");
   setViewport(.5,.5,11);check(awaitDescription("Масштаб карты: 5 км"),"scale follows magnification");
   setViewport(.5,.25,11);check(awaitDescription("Масштаб карты: 2 км"),"scale follows the latitude at the centre");
   byte[] before=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});
   double wx=(Double)staticCall("MapMath","x",new Class[]{double.class},37.6),wy=(Double)staticCall("MapMath","y",new Class[]{double.class},55.75);setViewport(wx,wy,8);waitText("55.750000, 37.600000");waitText("UTM:");
   clickDescription("Настройки координат центра");
   waitText("Формат местоположения");
   waitText("Доп. формат местоположения");
   mapEvidence("coordinate-formats","before","Настройки координат центра","coordinate format dialog opened");
   clickDescription("Основной формат координат");
   waitText("Широта/Долгота (Град.)");
   waitText("Широта/Долгота (Град. Мин.)");
   waitText("Широта/Долгота (Град. Мин. Сек.)");
   mapEvidence("primary-location-formats","after","Основной формат координат","reference WGS 84 labels in primary list");
   click("MGRS · WGS 84");
   clickDescription("Дополнительный формат координат");
   waitText("Широта/Долгота (Град.)");
   waitText("Широта/Долгота (Град. Мин.)");
   waitText("Широта/Долгота (Град. Мин. Сек.)");
   mapEvidence("secondary-location-formats","after","Дополнительный формат координат","reference WGS 84 labels in secondary list");
   click("Широта/Долгота (Град. Мин. Сек.)");click("Сохранить");check(settings.getInt("primary",-1)==4&&settings.getInt("secondary",-1)==2,"UI persists both coordinate formats");waitText("MGRS:");waitText("55°45′00.00″ N");double[] viewport=(double[])call(map(),"viewport",new Class[]{});check(Math.abs(viewport[0]-wx)<1e-10&&Math.abs(viewport[1]-wy)<1e-10,"changing coordinate formats does not move map");
   final Activity first=activity;runOnMainSync(new Runnable(){public void run(){first.finish();}});waitForIdleSync();activity=startActivitySync(intent);waitText("MGRS:");waitText("55°45′00.00″ N");check(settings.getInt("primary",-1)==4,"format survives activity reopen");
   double markerX=(Double)staticCall("MapMath","x",new Class[]{double.class},10.0);
   double markerY=(Double)staticCall("MapMath","y",new Class[]{double.class},10.0);
   setViewport(markerX,markerY,10);
   check(awaitDescription("Масштаб карты: 10 км"),"scale bar visible before display change");
   Bitmap markerLabel=mapLabelCrop();
   try {
    clickDescription("Меню");click("Настройки");clickPreference("Информеры");
    click("Масштабная линейка");click("Названия меток");click("Закрыть");sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
    check(findDescription(getUiAutomation().getRootInActiveWindow(),"Масштаб карты: 10 км")==null,
      "hidden scale bar leaves the accessibility tree");
    Bitmap hiddenLabel=mapLabelCrop();
    try {
     check(!markerLabel.sameAs(hiddenLabel),"disabling labels changes rendered pixels near the point");
    } finally {
     hiddenLabel.recycle();
    }
    capture("display-controls-hidden");
    Activity hiddenOwner=activity;
    runOnMainSync(hiddenOwner::finish);waitForIdleSync();
    activity=startActivitySync(intent);stableMainMap();
    Bitmap restoredHidden=mapLabelCrop();
    try {
     check(findDescription(getUiAutomation().getRootInActiveWindow(),"Масштаб карты: 10 км")==null,
       "hidden scale bar survives reopening the map");
     check(!markerLabel.sameAs(restoredHidden),"marker names stay hidden after reopening");
    } finally {
     restoredHidden.recycle();
    }
    clickDescription("Меню");click("Настройки");clickPreference("Информеры");
    click("Масштабная линейка");click("Названия меток");click("Закрыть");sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
    check(awaitDescription("Масштаб карты: 10 км"),"scale bar returns without changing zoom");
    capture("display-controls-restored");
   } finally {
    markerLabel.recycle();
   }
   checkMapScreenOptions(intent,panels);
   checkMapGestureLockAndGrid(panels);
   checkExtendedMapDisplay(panels);
   setViewport(wx,wy,8);
   clickDescription("Метки");click("Поиск на карте");clickDescription("Критерий поиска");click("UTM · WGS 84");inputs("32 N 687071.44 6210141.33");click("Найти");viewport=(double[])call(map(),"viewport",new Class[]{});double latitude=(Double)staticCall("MapMath","lat",new Class[]{double.class},viewport[1]),longitude=(Double)staticCall("MapMath","lon",new Class[]{double.class},viewport[0]);check(Math.abs(latitude-56)<1e-7&&Math.abs(longitude-12)<1e-7,"manual UTM moves centre to published control point");
   double[] valid=viewport.clone();clickDescription("Метки");click("Поиск на карте");clickDescription("Критерий поиска");click("UTM · WGS 84");inputs("37 N 500000 -1");click("Найти");check(visibleText("Критерий поиска"),"invalid UTM keeps input dialog open");viewport=(double[])call(map(),"viewport",new Class[]{});check(Arrays.equals(valid,viewport),"invalid coordinate leaves viewport intact");click("Отмена");
   clickDescription("Метки");click("Поиск на карте");clickDescription("Критерий поиска");click("WGS 84 · градусы");inputs("85.1 0");click("Найти");check(Arrays.equals(valid,(double[])call(map(),"viewport",new Class[]{})),"out-of-map latitude is rejected rather than silently clamped");click("Отмена");
   click("Создать");click("Нарисовать маршрут");click("В центре");check(((List)call(map(),"drawingPoints",new Class[]{})).size()==1,"draft before blocked navigation");
   clickDescription("Метки");
   waitText("Поиск на карте");
   Field popupField=activity.getClass().getDeclaredField("popup");popupField.setAccessible(true);
   android.widget.PopupWindow draftMenu=(android.widget.PopupWindow)popupField.get(activity);
   Field dockField=activity.getClass().getDeclaredField("mapDock");dockField.setAccessible(true);
   android.view.View draftDock=(android.view.View)dockField.get(activity);
   runOnMainSync(()->checkMenuAbove(draftMenu,draftDock,"menu clears the dock during map drawing"));
   capture("map-drawing-menu");
   click("Поиск на карте");check(!visibleText("Критерий поиска"),"search cannot open editor while drawing");check(((List)call(map(),"drawingPoints",new Class[]{})).size()==1,"search leaves drawing vertices intact");click("Отмена");click("Отменить рисунок");
   check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"presentation, search guards and coordinate navigation preserve every object");check(requests.get()==requestsBefore,"coordinate operations and local map do not request internet tiles");capture("coordinate-formats");
   checkCoordinateCatalog(settings,wx,wy);
   check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"EPSG choices and navigation preserve KML");
   check(requests.get()==requestsBefore,"EPSG catalog and transformations are offline");
   checkReferenceMapMenu(intent,id);
  }finally{
   if(activity!=null){final Activity last=activity;runOnMainSync(new Runnable(){public void run(){last.finish();}});waitForIdleSync();}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}call(store,"close",new Class[]{});
   android.content.SharedPreferences.Editor restore=settings.edit().clear();for(Map.Entry<String,?> entry:original.entrySet()){Object value=entry.getValue();if(value instanceof Integer)restore.putInt(entry.getKey(),(Integer)value);else if(value instanceof Boolean)restore.putBoolean(entry.getKey(),(Boolean)value);else if(value instanceof String)restore.putString(entry.getKey(),(String)value);}restore.commit();panels.edit().putBoolean("show_tools",toolsBefore).putBoolean("show_coordinates",coordinatesBefore).putBoolean("show_labels",labelsBefore).putBoolean("show_scale_bar",scaleBefore).commit();context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",sessionBefore).commit();
  }
 }
 void checkCoordinateCatalog(SharedPreferences settings,double mapX,double mapY)throws Exception{
  setViewport(mapX,mapY,8);
  clickDescription("Меню");click("Настройки");waitText("Формат местоположения");
  clickPreference("Формат местоположения");inputs("28407");
  waitText("СК-42 / Гаусс — Крюгер");
  mapEvidence("epsg-catalog","after","СК-42 / Гаусс — Крюгер","country catalog resolves an EPSG zone to the common system");
  click("СК-42 / Гаусс — Крюгер");
  int primary=settings.getInt("primary",-1);
  check(primary>10000000,"the preference stores the automatic coordinate family");
  clickDescription("Закрыть настройки");stableMainMap();
  waitText("X=6181717.19 Y=7412206.44");
  clickDescription("Настройки координат центра");clickDescription("Дополнительный формат координат");
  click("Другие системы (EPSG)…");inputs("3857");click("WGS 84 / Pseudo-Mercator");click("Сохранить");
  check(settings.getInt("secondary",-1)==3857&&settings.getInt("primary",-1)==primary,"primary and secondary choices are independent");
  waitText("EPSG:3857:");
  mapEvidence("epsg-centre","after","СК-42 и EPSG:3857","both transformed coordinate lines on the map");

  setViewport(.42,.43,8);
  clickDescription("Метки");click("Поиск на карте");clickDescription("Критерий поиска");
  click("Другие системы (EPSG)…");inputs("28407");click("СК-42 / Гаусс — Крюгер");
  inputs("6181717,19 7412206,44");click("Найти");
  double[] viewport=(double[])call(map(),"viewport",new Class[]{});
  check(Math.abs(viewport[0]-mapX)<1e-8&&Math.abs(viewport[1]-mapY)<1e-8,"Gauss-Kruger X/Y input moves to the independent PROJ control");
 }
 void checkMapGestureLockAndGrid(SharedPreferences panels)throws Exception{
  final boolean before=panels.getBoolean("show_geographic_grid",false);
  final android.view.View surface=(android.view.View)map();
  double[] viewport=(double[])call(surface,"viewport",new Class[]{});
  try{
   clickDescription("Меню");click("Блокировать экран");
   dragMapSurface(surface);
   check(Arrays.equals(viewport,(double[])call(surface,"viewport",new Class[]{})),
     "locked map rejects a drag without moving the centre");
   clickDescription("Меню");click("Разблокировать экран");
   dragMapSurface(surface);
   check(!Arrays.equals(viewport,(double[])call(surface,"viewport",new Class[]{})),
     "unlocking restores pan gestures");
   clickDescription("Меню");click("Настройки");clickPreference("Информеры");click("Координатная сетка");click("Закрыть");sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   check(panels.getBoolean("show_geographic_grid",false)!=before,"grid setting saved");
   final boolean[] different={false};
   final Method grid=surface.getClass().getDeclaredMethod("setGeographicGridVisible",boolean.class);
   grid.setAccessible(true);
   runOnMainSync(()->{
    Bitmap shown=Bitmap.createBitmap(surface.getWidth(),surface.getHeight(),Bitmap.Config.ARGB_8888);
    Bitmap hidden=Bitmap.createBitmap(surface.getWidth(),surface.getHeight(),Bitmap.Config.ARGB_8888);
    try{
     grid.invoke(surface,true);surface.draw(new Canvas(shown));
     grid.invoke(surface,false);surface.draw(new Canvas(hidden));
     different[0]=!shown.sameAs(hidden);
    }catch(ReflectiveOperationException error){throw new AssertionError(error);}
    finally{shown.recycle();hidden.recycle();}
   });
   check(different[0],"geographic grid renders independently of the raster");
  }finally{
   panels.edit().putBoolean("show_geographic_grid",before).commit();
   Method grid=surface.getClass().getDeclaredMethod("setGeographicGridVisible",boolean.class);
   grid.setAccessible(true);
   runOnMainSync(()->{try{grid.invoke(surface,before);}catch(ReflectiveOperationException error){throw new AssertionError(error);}});
  }
 }
 void checkExtendedMapDisplay(SharedPreferences panels)throws Exception{
  String[] options={"Доп. координатная сетка","Круговая масштабная линейка"};
  String[] keys={"show_secondary_grid","show_radius_ruler","map_night_raster","map_confirm_exit"};
  boolean[] before=new boolean[keys.length];
  for(int i=0;i<keys.length;i++)before[i]=panels.getBoolean(keys[i],false);
  try{
   clickDescription("Меню");click("Настройки");clickPreference("Информеры");
   for(String option:options)click(option);
   click("Закрыть");sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   for(int i=0;i<options.length;i++)check(panels.getBoolean(keys[i],false)!=before[i],options[i]+" changes its display preference");
   clickDescription("Меню");click("Опции");click("Ночной режим");
   check(panels.getBoolean(keys[2],false)!=before[2],"night raster setting changes independently");
   clickDescription("Меню");click("Опции");click("Экран карты");
   if(!before[3])click("Подтверждать выход");
   click("Закрыть");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("Выйти из приложения?");click("Отмена");
   check(!activity.isFinishing(),"cancelling exit leaves the map active");
   android.view.View surface=(android.view.View)map();
   Method formats=surface.getClass().getDeclaredMethod("setGridFormats",int.class,int.class);
   formats.setAccessible(true);
   Method secondary=surface.getClass().getDeclaredMethod("setSecondaryGridVisible",boolean.class);
   secondary.setAccessible(true);
   final boolean[] different={false};
   runOnMainSync(()->{
    Bitmap shown=Bitmap.createBitmap(surface.getWidth(),surface.getHeight(),Bitmap.Config.ARGB_8888);
    Bitmap hidden=Bitmap.createBitmap(surface.getWidth(),surface.getHeight(),Bitmap.Config.ARGB_8888);
    try{
     formats.invoke(surface,0,3);
     secondary.invoke(surface,true);surface.draw(new Canvas(shown));
     secondary.invoke(surface,false);surface.draw(new Canvas(hidden));
     different[0]=!shown.sameAs(hidden);
    }catch(ReflectiveOperationException error){throw new AssertionError(error);}
    finally{shown.recycle();hidden.recycle();}
   });
   check(different[0],"secondary UTM projection renders independently");
  }finally{
   SharedPreferences.Editor restore=panels.edit();
   for(int i=0;i<keys.length;i++)restore.putBoolean(keys[i],before[i]);
   restore.commit();
  }
 }
 void dragMapSurface(android.view.View surface){
  runOnMainSync(()->{
   long now=android.os.SystemClock.uptimeMillis();
   float x=surface.getWidth()/2f,y=surface.getHeight()/2f;
   int[] actions={android.view.MotionEvent.ACTION_DOWN,android.view.MotionEvent.ACTION_MOVE,android.view.MotionEvent.ACTION_UP};
   for(int i=0;i<actions.length;i++){
    android.view.MotionEvent event=android.view.MotionEvent.obtain(now,now+16*i,actions[i],x+40*i,y,0);
    try{surface.dispatchTouchEvent(event);}finally{event.recycle();}
   }
  });
 }
 void mainMapMenu()throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  long previous=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  String[] keys={"show_geographic_grid","show_secondary_grid","show_radius_ruler","show_coordinates"};
  String[] fields={"geographicGridVisible","secondaryGridVisible","radiusRulerVisible"};
  Object[] before=new Object[keys.length];
  SharedPreferences prefs=null;
  long id=-1;
  try{
   Object fixture=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},fixture,"QA_MAIN_MENU");
   new MapLayersChecks(this).main(id);
   acknowledgeImmersiveEducation();
   prefs=activity.getPreferences(0);
   for(int i=0;i<keys.length;i++)before[i]=prefs.getAll().get(keys[i]);
   Object surface=map();
   double[] camera=(double[])call(surface,"viewport",new Class[]{});
   Field center=activity.getClass().getDeclaredField("coordinates");
   center.setAccessible(true);
   android.view.View readout=(android.view.View)center.get(activity);

   clickDescription("Меню");
   check(find(getUiAutomation().getRootInActiveWindow(),"Круговая масштабная линейка",true)==null,
     "compact menu hides the map option rows");
   mapEvidence("main-menu-compact","after","Меню","compact menu docks above the map controls");
   click("Опции");
   String[] toggles={"Координатная сетка: WGS 84 · градусы","Координатная сетка: UTM · WGS 84",
     "Круговая масштабная линейка"};
   for(int i=0;i<toggles.length;i++){
    boolean was=prefs.getBoolean(keys[i],false);
    click(toggles[i]);
    check(prefs.getBoolean(keys[i],false)!=was,"selection updates "+keys[i]);
    Field flag=surface.getClass().getDeclaredField(fields[i]);
    flag.setAccessible(true);
    check(flag.getBoolean(surface)==!was,"open map shows the new state from "+keys[i]);
    check(visibleText(toggles[i]),"option stays available after applying "+keys[i]);
   }
   mapEvidence("main-menu-expanded","after","Круговая масштабная линейка","grid and radius switches remain open");
   boolean wasVisible=readout.getVisibility()==android.view.View.VISIBLE;
   click("Координаты центра экрана");
   check(visibleText("Координаты центра экрана"),"changing the center readout leaves the menu open");
   check((readout.getVisibility()==android.view.View.VISIBLE)!=wasVisible,"informers switch updates the real center readout");
   mapEvidence("main-menu-readout-hidden","after","Координаты центра экрана","the HUD changes while the menu stays open");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   stableMainMap();
   check((readout.getVisibility()==android.view.View.VISIBLE)!=wasVisible,"closing the menu keeps the selected readout state");
   clickDescription("Меню");click("Опции");click("Координаты центра экрана");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   stableMainMap();
   check((readout.getVisibility()==android.view.View.VISIBLE)==wasVisible,"reopening restores the readout using the same switch");
   clickDescription("Меню");click("Опции");
   click("Экран карты");waitText("Режим погружения");click("Закрыть");
   stableMainMap();
   check(Arrays.equals(camera,(double[])call(surface,"viewport",new Class[]{})),"settings and popup preserve the viewport");
   mapEvidence("main-menu-return","after","Закрыть","technical settings close back to the same map");
  }finally{
   if(prefs!=null){
    SharedPreferences.Editor restore=prefs.edit();
    for(int i=0;i<keys.length;i++){
     if(before[i] instanceof Boolean)restore.putBoolean(keys[i],(Boolean)before[i]);else restore.remove(keys[i]);
    }
    restore.commit();
   }
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){
    call(store,"remove",new Class[]{long.class},id);
    staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);
   }
   call(store,"close",new Class[]{});
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previous).commit();
  }
 }

 void mapSettingsOverview()throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  SharedPreferences units=context.getSharedPreferences("display-units",0);
  SharedPreferences coords=context.getSharedPreferences("coordinate-display",0);
  boolean hadArea=units.contains("area"),hadSecondary=coords.contains("show_secondary");
  int oldArea=units.getInt("area",0);
  boolean oldSecondary=coords.getBoolean("show_secondary",true);
  long previous=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  long id=-1;
  SharedPreferences mapPrefs=null;
  boolean hadConfirm=false,oldConfirm=false;
  try{
   Object fixture=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},fixture,"QA_SETTINGS_OVERVIEW");
   new MapLayersChecks(this).main(id);
   acknowledgeImmersiveEducation();
   mapPrefs=activity.getPreferences(0);
   hadConfirm=mapPrefs.contains("map_confirm_exit");
   oldConfirm=mapPrefs.getBoolean("map_confirm_exit",false);
   double[] camera=(double[])call(map(),"viewport",new Class[]{});
   clickDescription("Меню");click("Настройки");waitText("Формат местоположения");
   android.preference.PreferenceFragment settings=(android.preference.PreferenceFragment)
      activity.getFragmentManager().findFragmentByTag("category_canvas");
   check(settings!=null,"main menu opens the settings fragment");
   android.preference.PreferenceScreen rows=settings.getPreferenceScreen();
   check(rows.getPreferenceCount()==3,"first three reference sections use one settings list");
   check("Единицы".contentEquals(rows.getPreference(0).getTitle())
       &&"Общее".contentEquals(rows.getPreference(1).getTitle())
       &&"Экран".contentEquals(rows.getPreference(2).getTitle()),"reference category order");
   android.preference.PreferenceGroup measures=(android.preference.PreferenceGroup)rows.getPreference(0);
   String[] names={"Формат местоположения","Доп. формат местоположения","Формат расстояния",
     "Формат площади","Азимут","Уклон","Давление","Направление на север"};
   for(int index=0;index<names.length;index++)
    check(names[index].contentEquals(measures.getPreference(index).getTitle()),"unit order "+names[index]);
   android.preference.PreferenceGroup general=(android.preference.PreferenceGroup)rows.getPreference(1);
   check("На заблокированном экране".contentEquals(general.getPreference(2).getTitle())
       &&"Подтверждать выход".contentEquals(general.getPreference(4).getTitle()),"technical toggles follow the video order");
   mapEvidence("settings-overview","after","Настройки","one list opens at its first units section");
   checkUnitDescriptions(settings,units);
   clickPreference("Формат площади");click("Отмена");
   check(units.getInt("area",0)==oldArea,"closing the unit editor does not change the stored choice");
   clickPreference("Формат площади");
   waitText("Гектары");
   mapEvidence("settings-unit-area","after","Формат площади","source and selected area units");
   click("Гектары");
   check(units.getInt("area",-1)==1,"one unit editor saves to the existing settings");
   clickPreference("Доп. формат местоположения");click("Нет");
   check(!coords.getBoolean("show_secondary",true),"secondary None uses the existing display switch");
   clickPreference("Подтверждать выход");
   check(mapPrefs.getBoolean("map_confirm_exit",false)!=oldConfirm,"technical toggle writes the map preference");
   mapEvidence("settings-general","after","Общее","technical settings in the same list");
   clickDescription("Закрыть настройки");stableMainMap();
   check(Arrays.equals(camera,(double[])call(map(),"viewport",new Class[]{})),"close returns to the same map viewport");
   clickDescription("Меню");click("Настройки");waitText("Формат местоположения");
   check(waitText("Гектары")!=null,"saved summary is visible after reopening");
   clickPreference("Вид координатных сеток");waitText("Уровень плотности");click("OK");
   waitText("Вид координатных сеток");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   mapEvidence("settings-overview-return","after","Назад","return from the unified settings to the map");
  }finally{
   if(hadArea)units.edit().putInt("area",oldArea).commit();else units.edit().remove("area").commit();
   if(hadSecondary)coords.edit().putBoolean("show_secondary",oldSecondary).commit();
   else coords.edit().remove("show_secondary").commit();
   if(mapPrefs!=null){
    if(hadConfirm)mapPrefs.edit().putBoolean("map_confirm_exit",oldConfirm).commit();
    else mapPrefs.edit().remove("map_confirm_exit").commit();
   }
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){
    call(store,"remove",new Class[]{long.class},id);
    staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);
   }
   call(store,"close",new Class[]{});
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previous).commit();
  }
 }

 void checkUnitDescriptions(android.preference.PreferenceFragment settings,SharedPreferences units)throws Exception{
  SharedPreferences barometer=getTargetContext().getSharedPreferences("barometer-display",0);
  Map<String,?> savedUnits=units.getAll(),savedPressure=barometer.getAll();
  String[] titles={"Формат расстояния","Формат площади","Азимут","Уклон","Давление","Направление на север"};
  String[][] hints={
    {"(м, км). Высота в метрах","(м, км). Высота в футах","(фт, ми). Высота в футах","(фт, ми). Высота в метрах",
     "(ми) с дробной частью. Высота в футах","(м, км, мор. ми). Высота в метрах"},
    {"(м²) и квадратные километры (км²)","1 га = 10 000 м²","(фт²) и квадратные мили (ми²)","1 акр ≈ 4 047 м²"},
    {"360°","400 gon","6 400 делений","С 45° В"},
    {"процентах (%)","градусах (°)","10:1"},
    {"1 гПа = 1 мбар","мм рт. ст.","дюйм рт. ст."},
    {"географический Северный полюс","сетке UTM","магнитная стрелка"}
  };
  for(int index=0;index<titles.length;index++){
   String title=titles[index];
   clickPreference(title);
   DialogFragment editor=(DialogFragment)settings.getChildFragmentManager().findFragmentByTag("editor");
   check(editor!=null,"settings opens unit chooser for "+title);
   android.widget.ListView list=((AlertDialog)editor.getDialog()).getListView();
   List<String> rendered=new ArrayList<>();
   runOnMainSync(()->{
    android.widget.ListAdapter choices=list.getAdapter();
    android.view.View reusable=null;
    for(int row=0;row<choices.getCount();row++){
     reusable=choices.getView(row,reusable,list);
     rendered.add(((TextView)reusable).getText().toString());
    }
   });
   check(rendered.size()==hints[index].length,"the original choice count is preserved for "+title);
   for(int row=0;row<hints[index].length;row++)
    check(rendered.get(row).contains("\n")&&rendered.get(row).contains(hints[index][row]),
      "unit caption for "+title+" row "+row);
   if(index==0){
    waitText("Футы и сухопутные мили");
    mapEvidence("settings-unit-distance","after",title,"actual distance and elevation units under each option");
   }
   click("Отмена");
  }
  check(savedUnits.equals(units.getAll())&&savedPressure.equals(barometer.getAll()),
    "closing the six choice dialogs preserves the existing unit preferences");
 }

 void mapScreenOptions()throws Exception{
  Context context=getTargetContext();
  installTileFixture();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  long previous=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  long id=-1;
  boolean oldConfirm=false,hadConfirm=false;
  SharedPreferences online=context.getSharedPreferences("online-map",0);
  Map<String,?> oldOnline=online.getAll();
  SharedPreferences prefs=null;
  try{
   Object fixture=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},fixture,"QA_MAP_SCREEN_OPTIONS");
   new MapLayersChecks(this).main(id);
   prefs=activity.getPreferences(0);
   oldConfirm=prefs.getBoolean("map_confirm_exit",false);
   hadConfirm=prefs.contains("map_confirm_exit");
   checkMapScreenOptions(activity.getIntent(),prefs);
   clickDescription("Меню");click("Опции");click("Экран карты");
   if(!oldConfirm)click("Подтверждать выход");
   click("Закрыть");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   waitText("Выйти из приложения?");click("Отмена");
   stableMainMap();
   check(!activity.isFinishing(),"cancel exits the confirmation and keeps the map open");
   check(!visibleText("Обзорная карта")&&!visibleText("видимых объектов"),"idle overview no longer exposes map title or count");
   mapEvidence("map-screen-settings-return","after","Отмена","same map after settings and cancelled exit");
   checkMapDockWhileBrowsing(prefs);
   online.edit().putBoolean("network",false).commit();
   setViewport(.5,.5,6);
   Field terrainSource=owned("TerrainHeights").getDeclaredField("SOURCE");
   terrainSource.setAccessible(true);
   Object terrainCache=onlineCache(terrainSource.get(null));
   try{
    Bitmap tile=onlineTile(terrainCache,12,2048,2048,true);
    check(tile!=null,"synthetic elevation is available for offline display");
    tile.recycle();
   }finally{call(terrainCache,"close",new Class[]{});}
   staticCall("OnlineMapSettings","save",new Class[]{Context.class,owned("TileSource"),long.class},
     context,source("map-credit",true),id);
   activity=recreateForStateCheck(activity);
   stableMainMap();waitText("QA synthetic tiles");
   AccessibilityNodeInfo readout=waitText("Высота: 470.5 м");
   check(readout.getText().toString().endsWith("\nВысота: 470.5 м"),
     "the elevation line shows only its value and unit after reading the cached terrain");
   Field notesField=activity.getClass().getDeclaredField("mapNotes");
   notesField.setAccessible(true);
   android.widget.LinearLayout notes=(android.widget.LinearLayout)notesField.get(activity);
   TextView credit=(TextView)notes.getChildAt(1);
   check(credit.getBackground()==null&&credit.getTextSize()<=8*context.getResources().getDisplayMetrics().scaledDensity
     &&android.graphics.Color.alpha(credit.getCurrentTextColor())<200,"provider text is small, transparent and unboxed");
   android.widget.FrameLayout.LayoutParams creditPosition=(android.widget.FrameLayout.LayoutParams)notes.getLayoutParams();
   check((creditPosition.gravity&android.view.Gravity.VERTICAL_GRAVITY_MASK)==android.view.Gravity.TOP
     &&(creditPosition.gravity&android.view.Gravity.HORIZONTAL_GRAVITY_MASK)==android.view.Gravity.LEFT,
     "attribution is positioned at the upper left");
   check(!visibleText("QA_TILE_SOURCE")&&!visibleText("только кеш"),"name and mode are omitted from the map");
   mapEvidence("map-raster-attribution","after","QA synthetic tiles","the terrain readout omits the provider label and the map retains its required credit");
  }finally{
   if(prefs!=null){
    if(hadConfirm)prefs.edit().putBoolean("map_confirm_exit",oldConfirm).commit();
    else prefs.edit().remove("map_confirm_exit").commit();
   }
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){
    call(store,"remove",new Class[]{long.class},id);
    staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);
   }
   restoreMapOnlinePreferences(online,oldOnline);
   call(store,"close",new Class[]{});
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previous).commit();
  }
 }
 void checkMapDockWhileBrowsing(SharedPreferences prefs)throws Exception{
  String toggle="Свернуть / развернуть инструменты";
  for(String[] panel:new String[][]{{"Карты","Карты на экране"},{"Метки","Метки на экране"}}){
   clickDescription(panel[0]);
   click(panel[1]);
   waitText(panel[1]);
   AccessibilityNodeInfo action=findDescription(getUiAutomation().getRootInActiveWindow(),panel[0]);
   check(action!=null&&action.isVisibleToUser()&&prefs.getBoolean("show_tools",true),
     "opening "+panel[1]+" leaves the map tools expanded");
   if("Метки".equals(panel[0])){
    mapEvidence("map-dock-expanded-with-marks","after",panel[1],"primary tools stay visible beside the panel");
    clickDescription(toggle);
    check(!prefs.getBoolean("show_tools",true),"explicit collapse saves the dock state while the panel is open");
    sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
    check(findDescription(getUiAutomation().getRootInActiveWindow(),"Карты")==null,
      "closing the panel preserves the explicit collapse");
    clickDescription(toggle);
   }else sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   stableMainMap();
   check(prefs.getBoolean("show_tools",true),"the tools are expanded after returning to the map");
  }
 }
 void checkMapScreenOptions(Intent intent,SharedPreferences panels)throws Exception{
  String[] keys={"map_hide_status","map_immersive","map_keep_screen_on"};
  boolean[] before=new boolean[keys.length];
  boolean[] present=new boolean[keys.length];
  for(int i=0;i<keys.length;i++){
   present[i]=panels.contains(keys[i]);
   before[i]=panels.getBoolean(keys[i],i<2);
  }
  acknowledgeImmersiveEducation();
  try{
   clickDescription("Меню");click("Опции");click("Экран карты");
   if("mapscreenoptions".equals(args.getString("mode"))){
    String[] summaries={
     "Для временного выхода из полноэкранного режима карты и отображения строки состояния коснитесь кнопки главного меню.",
     "Скрыть кнопки панели навигации устройства при отображении карты в полноэкранном режиме.",
     "Никогда не отключать экран в режиме просмотра карты.",
     "Запросить разрешение на выход.",
     "Для доступа к приложению разблокировка экрана не требуется."
    };
    for(String summary:summaries){
     for(int move=0;move<4&&!visibleText(summary);move++){
      if(!scrollNode(getUiAutomation().getRootInActiveWindow(),AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))break;
      Thread.sleep(250);
     }
     check(waitText(summary)!=null,"reference summary is present");
    }
    for(int move=0;move<4;move++){
     if(!scrollNode(getUiAutomation().getRootInActiveWindow(),AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))break;
     Thread.sleep(250);
    }
    mapEvidence("map-screen-settings","after","Экран карты","five technical settings and their reference descriptions");
   }
   if(!before[0])click("Скрыть строку состояния");
   if(!before[1])click("Режим погружения");
   if(!before[2])click("Экран всегда включён");
   click("Закрыть");waitForIdleSync();
   int mask=android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
     |android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
     |android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
   int keepAwake=android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
   check((mapDecorFlags()&mask)==mask,"map applies fullscreen and immersive flags");
   Field dockField=activity.getClass().getDeclaredField("mapDock");dockField.setAccessible(true);
   android.view.View dock=(android.view.View)dockField.get(activity);
   checkMapDockAtEdge(dock);
   if("mapscreenoptions".equals(args.getString("mode")))
    mapEvidence("map-dock-immersive","after","Режим погружения","the hidden Android bar leaves no reserved gap below the controls");
   check((activity.getWindow().getAttributes().flags&keepAwake)!=0,"map stays awake only with the option enabled");
   acknowledgeImmersiveEducation();
   clickDescription("Меню");waitText("Опции");
   check((mapDecorFlags()&mask)==0,"main menu temporarily reveals the system bars");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitForIdleSync();
   check((mapDecorFlags()&mask)==mask,"closing the main menu restores fullscreen");
   Activity previous=activity;
   runOnMainSync(previous::finish);waitForIdleSync();
   activity=startActivitySync(intent);stableMainMap();
   check((mapDecorFlags()&mask)==mask&&(activity.getWindow().getAttributes().flags&keepAwake)!=0,
     "map screen preferences survive reopening");
   acknowledgeImmersiveEducation();
   clickDescription("Меню");click("Опции");click("Экран карты");
   click("Скрыть строку состояния");click("Режим погружения");click("Экран всегда включён");
   click("Закрыть");waitForIdleSync();
   check((mapDecorFlags()&mask)==0&&(activity.getWindow().getAttributes().flags&keepAwake)==0,
     "clearing screen preferences restores system bars and normal timeout");
   checkMapDockAtEdge((android.view.View)dockField.get(activity));
   if("mapscreenoptions".equals(args.getString("mode")))
    mapEvidence("map-dock-android-bars","after","Экран карты","controls follow the resized viewport with Android navigation visible");
  }finally{
   SharedPreferences.Editor restore=panels.edit();
   for(int i=0;i<keys.length;i++){
    if(present[i])restore.putBoolean(keys[i],before[i]);else restore.remove(keys[i]);
   }
   restore.commit();
  }
 }
 private void checkMapDockAtEdge(android.view.View dock)throws Exception{
  android.view.View surface=stableMainMap();
  int edge=Math.round(2*activity.getResources().getDisplayMetrics().density);
  check(surface.getBottom()-dock.getBottom()==edge,"map tools sit at the current viewport edge");
 }
 void acknowledgeImmersiveEducation()throws Exception{
  if(android.os.Build.VERSION.SDK_INT!=35)return;
  long deadline=android.os.SystemClock.uptimeMillis()+3500;
  do{
   AccessibilityNodeInfo window=getUiAutomation().getRootInActiveWindow();
   if(window!=null&&window.getPackageName()!=null&&"com.android.systemui".contentEquals(window.getPackageName())
     &&find(window,"Viewing full screen",true)!=null){
    click("Got it");
    waitForIdleSync();
    return;
   }
   Thread.sleep(100);
  }while(android.os.SystemClock.uptimeMillis()<deadline);
 }
 int mapDecorFlags(){
  int[] flags={0};
  runOnMainSync(()->flags[0]=activity.getWindow().getDecorView().getSystemUiVisibility());
  return flags[0];
 }
 void kmlExplorer()throws Exception{
  Context context=getTargetContext();Object store=storeClass.getConstructor(Context.class).newInstance(context);
  Uri document=LifecycleFixtureProvider.KMZ;
  long project=-1;
  Activity owner=null,manager=null,host=null;
  try{
   Object fixture=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   project=(Long)call(store,"insert",new Class[]{codec,String.class},fixture,"QA_EXPLORER_MAP");
   try(java.util.zip.ZipOutputStream archive=new java.util.zip.ZipOutputStream(
       context.getContentResolver().openOutputStream(document,"wt"))){
    archive.putNextEntry(new java.util.zip.ZipEntry("doc.kml"));
    archive.write(("<kml xmlns='http://www.opengis.net/kml/2.2'><Document><name>QA_KMZ_EXPLORER</name>"
      +"<Placemark><name>QA_EXPLORER_POINT</name><Point><coordinates>1,2</coordinates></Point></Placemark>"
      +"</Document></kml>").getBytes("UTF-8"));
    archive.closeEntry();
    archive.putNextEntry(new java.util.zip.ZipEntry("assets/test.bin"));
    archive.write(new byte[]{1,4,9});
    archive.closeEntry();
   }
   owner=new MapLayersChecks(this).main(project);
   double[] camera=(double[])call(map(),"viewport",new Class[]{});
   clickDescription("Файловый менеджер");
   ActivityMonitor child=addMonitor("org.rabochaya.projects.KmlExplorerActivity",null,false);
   try{
    click("Работа в формате файлового менеджера");
    host=waitForMonitorWithTimeout(child,15000);
   }finally{removeMonitor(child);}
   check(host!=null,"map opens the in-app explorer activity");
   activity=host;
   android.webkit.WebView web=(android.webkit.WebView)editorField("explorer");
   awaitExplorer(web,"document.title==='Проводник KML' && document.querySelectorAll('section button').length>0");
   boolean[] offline={false};
   runOnMainSync(()->offline[0]=web.getSettings().getBlockNetworkLoads()
     &&!web.getSettings().getAllowFileAccess());
   check(offline[0],"WebView blocks network and arbitrary file paths");
   mapEvidence("kml-explorer-open","after","KML/KMZ","supplied page inside the map application");

   IntentFilter open=new IntentFilter(Intent.ACTION_OPEN_DOCUMENT);
   open.addCategory(Intent.CATEGORY_OPENABLE);
   open.addDataType("*/*");
   ActivityMonitor reader=addMonitor(open,new ActivityResult(Activity.RESULT_OK,new Intent().setData(document)),true);
   try{
    click("Открыть…");
    awaitExplorer(web,"document.querySelector('.status').textContent.includes('Открыт lifecycle-export.kmz')");
    check(reader.getHits()==1,"open requests exactly one Android document");
   }finally{removeMonitor(reader);}
   awaitExplorer(web,"panels.some(p=>p.file==='lifecycle-export.kmz'"
     +" && p.doc.documentElement.textContent.includes('QA_EXPLORER_POINT'))");
   check("true".equals(explorerJs(web,"panels.some(p=>p.assets.has('assets/test.bin'))")),
     "chosen KMZ is parsed in the supplied explorer");
   String kmzIndex="panels.findIndex(p=>p.file==='lifecycle-export.kmz')";
   String plainIndex="(1-"+kmzIndex+")";
   mapEvidence("kml-explorer-document","after","Открыть…","selected KMZ displayed");
   String kmz="application/vnd.google-earth.kmz";
   IntentFilter save=new IntentFilter(Intent.ACTION_CREATE_DOCUMENT);
   save.addCategory(Intent.CATEGORY_OPENABLE);
   save.addDataType(kmz);
   ActivityMonitor cancellation=addMonitor(save,new ActivityResult(Activity.RESULT_CANCELED,null),true);
   try{
    explorerJs(web,"window.qaSaveDone=false;save("+kmzIndex+",'KMZ').then(()=>{window.qaSaveDone=true});true");
    awaitExplorer(web,"window.qaSaveDone===true");
    check(cancellation.getHits()==1,"first save opens the chooser and can be cancelled");
   }finally{removeMonitor(cancellation);}
   ActivityMonitor writer=addMonitor(save,new ActivityResult(Activity.RESULT_OK,new Intent().setData(document)),true);
   try{
    explorerJs(web,"save("+kmzIndex+",'KMZ'); true");
    awaitExplorer(web,"document.querySelector('.status').textContent.includes('Сохранён файл')");
    check(writer.getHits()==1,"confirmed KMZ writes to the selected Android document");
   }finally{removeMonitor(writer);}
   Map<String,byte[]> saved=new HashMap<>();
   try(java.util.zip.ZipInputStream archive=new java.util.zip.ZipInputStream(context.getContentResolver().openInputStream(document))){
    for(java.util.zip.ZipEntry entry;(entry=archive.getNextEntry())!=null;){
     ByteArrayOutputStream data=new ByteArrayOutputStream();
     byte[] buffer=new byte[512];
     for(int count;(count=archive.read(buffer))!=-1;)data.write(buffer,0,count);
     saved.put(entry.getName(),data.toByteArray());
    }
   }
   check(saved.get("doc.kml")!=null&&new String(saved.get("doc.kml"),"UTF-8").contains("QA_EXPLORER_POINT"),
     "exported KMZ retains the KML object");
   check(Arrays.equals(saved.get("assets/test.bin"),new byte[]{1,4,9}),"KMZ attachment bytes survive");
   mapEvidence("kml-explorer-save","after","KMZ","saved file and preserved archive contents");
   Uri plain=LifecycleFixtureProvider.KML;
   IntentFilter saveKml=new IntentFilter(Intent.ACTION_CREATE_DOCUMENT);
   saveKml.addCategory(Intent.CATEGORY_OPENABLE);
   saveKml.addDataType("application/vnd.google-earth.kml+xml");
   ActivityMonitor kmlWriter=addMonitor(saveKml,new ActivityResult(Activity.RESULT_OK,new Intent().setData(plain)),true);
   try{
    explorerJs(web,"save("+plainIndex+",'KML'); true");
    awaitExplorer(web,"document.querySelector('.status').textContent.includes('lifecycle-explorer.kml')");
    check(kmlWriter.getHits()==1,"plain KML uses the same Android save path");
   }finally{removeMonitor(kmlWriter);}
   ActivityMonitor kmlReader=addMonitor(open,new ActivityResult(Activity.RESULT_OK,new Intent().setData(plain)),true);
   try{
    click("Открыть…");
    awaitExplorer(web,"document.querySelector('.status').textContent.includes('Открыт lifecycle-explorer.kml')");
    check(kmlReader.getHits()==1,"saved plain KML reopens in the embedded explorer");
   }finally{removeMonitor(kmlReader);}
   checkExplorerCreationDates(web,store,project);
   checkExplorerPanes(web,host);
   checkExplorerLdk(web,open,save);
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   activity=owner;
   stableMainMap();
   check(Arrays.equals(camera,(double[])call(map(),"viewport",new Class[]{})),"Back returns to the same map viewport");
  }finally{
   Activity explorer=host,fileManager=manager,mapOwner=owner;
   runOnMainSync(()->{
    if(explorer!=null&&!explorer.isFinishing())explorer.finish();
    if(fileManager!=null&&!fileManager.isFinishing())fileManager.finish();
    if(mapOwner!=null&&!mapOwner.isFinishing())mapOwner.finish();
   });
   if(project>0){
    call(store,"remove",new Class[]{long.class},project);
    staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,project);
   }
   call(store,"close",new Class[]{});
  }
 }

 private Activity openNativeFileManager()throws Exception{
  ActivityMonitor manager=addMonitor("org.rabochaya.projects.ObjectManagerActivity",null,false);
  try{
   clickDescription("Файловый менеджер");
   click("Объекты проекта");
   Activity opened=waitForMonitorWithTimeout(manager,15000);
   check(opened!=null&&"Проводник".contentEquals(waitText("Проводник").getText()),
     "the map opens the native file manager");
   waitText("1 список");waitText("2 панели");waitText("KML/KMZ");
   return opened;
  }finally{removeMonitor(manager);}
 }

 private void checkExplorerCreationDates(android.webkit.WebView web,Object store,long projectId)throws Exception{
  String kml="<kml xmlns='http://www.opengis.net/kml/2.2' xmlns:gx='http://www.google.com/kml/ext/2.2'>"
    +"<Document><Placemark><name>Дата · Метка</name><TimeStamp><when>2024-06-05T00:40:00+03:00</when></TimeStamp>"
    +"<Point><coordinates>1,2</coordinates></Point></Placemark>"
    +"<Placemark><name>Дата · Трек</name><ExtendedData><Data name='createdAt'><value>2024-06-05</value></Data></ExtendedData>"
    +"<gx:Track><when>2024-06-10T00:00:00Z</when><gx:coord>1 2 0</gx:coord></gx:Track></Placemark>"
    +"<Placemark><name>Дата · Область</name><ExtendedData><SchemaData schemaUrl='#creation'>"
    +"<SimpleData name='Дата и время создания'>05.06.2024, 21:15:32</SimpleData></SchemaData></ExtendedData>"
    +"<Polygon><outerBoundaryIs><LinearRing><coordinates>0,0 1,0 0,1 0,0</coordinates></LinearRing></outerBoundaryIs></Polygon></Placemark>"
    +"<Folder><name>Дата · Набор</name><ExtendedData><Data name='dateCreated'><value>2024-06-05</value></Data></ExtendedData>"
    +"<Placemark><name>Без даты · В наборе</name><Point><coordinates>1,2</coordinates></Point></Placemark>"
    +"<Placemark><name>Дата · Вложенная</name><TimeStamp><when>2024-06-05</when></TimeStamp></Placemark></Folder>"
    +"<Document><name>Слой</name><Folder><name>Папка в слое</name>"
    +"<Placemark><name>Дата · Измерение</name><TimeStamp><when>2024-06-05T23:59:59-05:00</when></TimeStamp>"
    +"<ExtendedData><Data name='createdAt'><value>неизвестно</value></Data></ExtendedData>"
    +"<LineString><coordinates>1,2 2,3</coordinates></LineString></Placemark></Folder></Document>"
    +"<Placemark><name>Без даты · Только точки трека</name><gx:Track><when>2024-06-05T12:00:00Z</when>"
    +"<gx:coord>1 2 0</gx:coord></gx:Track></Placemark>"
    +"<Placemark><name>Без даты · Только интервал</name><TimeSpan><begin>2024-06-01</begin><end>2024-06-30</end></TimeSpan></Placemark>"
    +"<Placemark><name>Другая дата · Приоритет</name><TimeStamp><when>2024-06-05</when></TimeStamp>"
    +"<ExtendedData><Data name='creationTime'><value>2024-06-06</value></Data></ExtendedData></Placemark>"
    +"<Placemark><name>Повреждённая дата</name><TimeStamp><when>2024-06-05Tgarbage</when></TimeStamp></Placemark>"
    +"</Document></kml>";
  explorerJs(web,"panels=[project("+org.json.JSONObject.quote(kml)+",'Даты.kml'),project()];active=0;draw();"+
    "window.qaOriginalDates=serialize(panels[0].doc);document.querySelector('.searchbar button').click();true");
  String scopedNames="[...document.querySelectorAll('article')[0].querySelectorAll('.item')].map(r=>r.title)";
  setExplorerDateRange(web,"2024-06-05","2024-06-05");
  awaitExplorer(web,scopedNames+".join('|')==='Дата · Метка|Дата · Трек|Дата · Область|Дата · Набор|Дата · Вложенная|Дата · Измерение'");
  check(true,"date boundaries include own local timestamps of nested points and measurements without inheriting parent dates");
  explorerJs(web,"document.querySelector('article .advanced input[type=checkbox]').click();true");
  awaitExplorer(web,scopedNames+".join('|')==='Дата · Метка|Дата · Трек|Дата · Область|Дата · Набор'");
  check(true,"nested date search can be restricted to the current folder");
  explorerJs(web,"document.querySelector('article .advanced input[type=checkbox]').click();true");
  awaitExplorer(web,scopedNames+".includes('Дата · Вложенная') && !"+scopedNames+".includes('Без даты · В наборе')");
  check(true,"recursive results include the child's own date and do not inherit dates from the set");
  setExplorerDateRange(web,"2024-06-10","2024-06-10");
  awaitExplorer(web,scopedNames+".length===0");
  check(true,"track sample dates do not masquerade as creation dates");
  setExplorerDateRange(web,"2024-06-06","2024-06-06");
  awaitExplorer(web,scopedNames+".join('|')==='Другая дата · Приоритет'");
  check("true".equals(explorerJs(web,"serialize(panels[0].doc)===window.qaOriginalDates")),
    "changing the date filter preserves every XML byte");
  setExplorerDateRange(web,"2024-06-05","2024-06-05");
  mapEvidence("kml-explorer-creation-date","after","Создано с / Создано по","creation date matches independent KML objects");
  explorerJs(web,"document.querySelector('article .advanced button').click();true");
  awaitExplorer(web,"!document.querySelector('article .advanced input[type=checkbox]').checked && "+scopedNames+".includes('Слой')");
  check(true,"reset clears both dates and restores the current folder listing");

  Class[] edit={storeClass,long.class,org.w3c.dom.Element.class,String.class,String.class,String.class,List.class};
  Object saved=staticCall("ObjectTreeWrites","saveMapFeature",edit,store,projectId,null,"Point","Дата · С карты","",Arrays.asList(new double[]{1,2,0}));
  org.w3c.dom.Element root=(org.w3c.dom.Element)call(saved,"root",new Class[]{});
  org.w3c.dom.NodeList features=root.getElementsByTagNameNS("*","Placemark");
  org.w3c.dom.Element point=(org.w3c.dom.Element)features.item(features.getLength()-1);
  org.w3c.dom.Node value=point.getElementsByTagNameNS("*","value").item(0);
  String stamp=value==null?"":value.getTextContent();
  check(stamp.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}[+-]\\d{2}:\\d{2}"),"map creation stores local date, time and offset");
  saved=staticCall("ObjectTreeWrites","saveMapFeature",edit,store,projectId,point,null,"Дата · С карты после правки","",null);
  String nativeKml=new String((byte[])call(saved,"xml",new Class[]{}),"UTF-8");
  explorerJs(web,"panels=[project("+org.json.JSONObject.quote(nativeKml)+",'Карта.kml'),project()];active=0;draw();"+
    "document.querySelector('.searchbar button').click();true");
  setExplorerDateRange(web,stamp.substring(0,10),stamp.substring(0,10));
  awaitExplorer(web,scopedNames+".includes('Дата · С карты после правки')");
  check("true".equals(explorerJs(web,"(()=>{const nodes=panels[0].root.querySelectorAll('Placemark');return creationDates(nodes[nodes.length-1])[0]=== "+org.json.JSONObject.quote(stamp)+"})()")),
    "editing a map object preserves its original creation timestamp and the Explorer can find it");

  explorerJs(web,"panels=[project(),project()];active=0;draw();document.querySelector('#kind').value='Folder';"+
    "document.querySelector('#add').click();document.querySelector('#name').value='Созданная папка';"+
    "document.querySelector('dialog form').requestSubmit();true");
  check("true".equals(explorerJs(web,"(()=>{const n=panels[0].root.querySelector('Folder');"+
    "return !!n && creationDates(n).length===1 && !!dateEdge(creationDates(n)[0],false)})()")),
    "newly created objects store a persistent creation date");
  check("true".equals(explorerJs(web,"(()=>{const n=panels[0].root.querySelector('Folder'),d=creationDates(n)[0];"+
    "return creationDates(project(serialize(panels[0].doc)).root.querySelector('Folder'))[0]===d})()")),
    "creation metadata survives KML serialization and reopening");
 }

 private void setExplorerDateRange(android.webkit.WebView web,String from,String to)throws Exception{
  explorerJs(web,"(()=>{const dates=document.querySelectorAll('article:first-child .advanced input[type=date]');"+
    "dates[0].value='"+from+"';dates[1].value='"+to+"';"+
    "for(const date of dates)date.dispatchEvent(new Event('input',{bubbles:true}));return true})()");
 }

 private void checkExplorerLdk(android.webkit.WebView web,IntentFilter open,IntentFilter save)throws Exception{
  ActivityMonitor reader=addMonitor(open,new ActivityResult(Activity.RESULT_OK,
    new Intent().setData(LifecycleFixtureProvider.LDK)),true);
  try{
   tapExplorer(web,"document.querySelectorAll('article')[1].querySelector('.tools button')");
   awaitExplorer(web,"panels[1].file==='lifecycle-linked-groups.ldk'");
   check(reader.getHits()==1,"LDK is selectable with the Android document picker");
  }finally{removeMonitor(reader);}
  check("true".equals(explorerJs(web,"panels[1].root.querySelector('Folder Placemark name').textContent==='QA_LDK_INSIDE'"
    +" && panels[1].root.querySelector('Folder > name').textContent==='QA_LDK_GROUP'"
    +" && Array.from(panels[1].root.children).filter(n=>n.localName==='Placemark')"
    +".map(n=>n.querySelector('name').textContent).join('|')==='QA_LDK_OUTSIDE|QA_LDK_LAST'")),
    "LDK keeps the folder and linked index points in archive order");
  ActivityMonitor corrupted=addMonitor(open,new ActivityResult(Activity.RESULT_OK,
    new Intent().setData(LifecycleFixtureProvider.BROKEN_LDK)),true);
  try{
   tapExplorer(web,"document.querySelectorAll('article')[1].querySelector('.tools button')");
   awaitExplorer(web,"document.querySelector('.status').textContent.includes('Повторяющийся или слишком большой индекс')");
   check(corrupted.getHits()==1&&"true".equals(explorerJs(web,"panels[1].file==='lifecycle-linked-groups.ldk'")),
     "damaged LDK index leaves the open document intact");
  }finally{removeMonitor(corrupted);}
  Uri destination=LifecycleFixtureProvider.KMZ;
  ActivityMonitor writer=addMonitor(save,new ActivityResult(Activity.RESULT_OK,new Intent().setData(destination)),true);
  try{
   explorerJs(web,"window.qaLdkDone=false;save(1,'KMZ').then(()=>{window.qaLdkDone=true});true");
   awaitExplorer(web,"window.qaLdkDone===true && document.querySelector('.status').textContent.includes('Сохранён файл')");
   check(writer.getHits()==1,"exporting the complete LDK document to KMZ requires a save action");
  }finally{removeMonitor(writer);}
  try(InputStream input=getTargetContext().getContentResolver().openInputStream(destination)){
   Object roundtrip=codec.getMethod("read",InputStream.class,boolean.class).invoke(null,input,true);
   org.w3c.dom.Element root=(org.w3c.dom.Element)codec.getMethod("root").invoke(roundtrip);
   check(root.getElementsByTagNameNS("*","Folder").getLength()==1
     &&root.getElementsByTagNameNS("*","Placemark").getLength()==3,
     "KMZ retains the imported LDK hierarchy");
   String contents=root.getTextContent();
   check(contents.contains("1.0,2.0,123.45")&&contents.contains("3.0,4.0,123.45")
     &&contents.contains("5.0,6.0,123.45")&&contents.contains("2024-01-01T00:00:00.000Z"),
     "KMZ retains LDK coordinates, altitude and date across linked blocks");
   org.w3c.dom.NodeList colors=root.getElementsByTagNameNS("*","IconStyle");
   check(colors.getLength()==3&&colors.item(0).getTextContent().equals("ff00ffff")
     &&colors.item(1).getTextContent().equals("80604020")&&colors.item(2).getTextContent().equals("ff563412"),
     "KMZ preserves named, translucent and opaque LDK point colors in KML channel order");
  }
  mapEvidence("kml-explorer-ldk","after","Открыть… → KMZ","synthetic LDK folder and linked index points saved together");
 }

 private void checkExplorerPanes(android.webkit.WebView web,Activity host)throws Exception{
  String ns="http://www.opengis.net/kml/2.2";
  StringBuilder left=new StringBuilder("<kml xmlns='"+ns+"'><Document>");
  for(int i=1;i<=16;i++)left.append("<Placemark><name>QA_LEFT_"+i+
    "</name><Point><coordinates>1,2</coordinates></Point></Placemark>");
  left.append("</Document></kml>");
  String right="<kml xmlns='"+ns+"'><Document><Folder><name>QA_DEST_FOLDER</name></Folder></Document></kml>";
  explorerJs(web,"panels=[project("+org.json.JSONObject.quote(left.toString())+
    ",'Левый проект.kml'),project("+org.json.JSONObject.quote(right)+",'Правый проект.kml')];active=0;draw();true");
  verifyExplorerPaneBounds(web,"portrait");
  mapEvidence("kml-explorer-portrait","after","Две панели","left and right panes simultaneously visible");

  tapExplorer(web,"document.querySelectorAll('article')[0].querySelectorAll('.item')[0]");
  tapExplorer(web,"document.querySelector('#copy')");
  tapExplorer(web,"document.querySelectorAll('article')[1].querySelector('.item')");
  tapExplorer(web,"document.querySelector('#paste')");
  awaitExplorer(web,"panels[1].doc.documentElement.textContent.includes('QA_LEFT_1')");
  check("true".equals(explorerJs(web,"panels[0].doc.documentElement.textContent.includes('QA_LEFT_1')")),
    "copy keeps the source and pastes inside the selected destination folder");

  tapExplorer(web,"document.querySelectorAll('article')[0].querySelectorAll('.item')[1]");
  tapExplorer(web,"document.querySelector('#cut')");
  tapExplorer(web,"document.querySelectorAll('article')[1].querySelector('.head strong')");
  tapExplorer(web,"document.querySelector('#paste')");
  awaitExplorer(web,"panels[1].doc.documentElement.textContent.includes('QA_LEFT_2')");
  check("true".equals(explorerJs(web,"!Array.from(panels[0].doc.getElementsByTagNameNS('*','name'))"+
    ".some(n=>n.textContent==='QA_LEFT_2')")),"cut and paste removes the selected object from its original file");

  explorerJs(web,"window.qaTouch=[];for(const type of ['pointerdown','pointerup','pointercancel'])"+
    "document.addEventListener(type,e=>window.qaTouch.push([type,e.pointerType,e.target.className]),true);true");
  dragExplorer(web,"[...document.querySelectorAll('article')[0].querySelectorAll('.item')]"+
    ".find(r=>r.title==='QA_LEFT_3').querySelector('.icon')","document.querySelectorAll('article .view')[1]");
  awaitExplorer(web,"Array.from(panels[1].doc.getElementsByTagNameNS('*','name'))"+
    ".some(n=>n.textContent==='QA_LEFT_3')");
  check("true".equals(explorerJs(web,"Array.from(panels[0].doc.getElementsByTagNameNS('*','name'))"+
    ".some(n=>n.textContent==='QA_LEFT_3')")),"touch drag between files follows the desktop copy rule");

  tapExplorer(web,"document.querySelectorAll('article')[0].querySelectorAll('.item')[0]");
  awaitExplorer(web,"panels[0].sel.size===1&&[...panels[0].sel].some(n=>title(n)==='QA_LEFT_1')");
  String rows="document.querySelectorAll('article')[0].querySelectorAll('.item')";
  String selected="[...panels[0].sel].map(title).join('|')";
  tapExplorer(web,"document.querySelector('#selectionMode')");
  awaitExplorer(web,"pressed(selectionMode)&&!document.querySelector('#touchCtrl')");
  tapExplorer(web,rows+"[2]");
  awaitExplorer(web,selected+"==='QA_LEFT_1|QA_LEFT_4'");
  tapExplorer(web,rows+"[2]");
  awaitExplorer(web,selected+"==='QA_LEFT_1'");
  check(true,"selection mode adds and removes individual rows by touch");

  tapExplorer(web,rows+"[0]");
  tapExplorer(web,rows+"[0]");
  tapExplorer(web,"document.querySelector('#selectRange')");
  awaitExplorer(web,"pressed(selectRange)&&pressed(selectionMode)");
  tapExplorer(web,rows+"[3]");
  awaitExplorer(web,selected+"==='QA_LEFT_1|QA_LEFT_3|QA_LEFT_4|QA_LEFT_5'&&!pressed(selectRange)");
  check(true,"range selects both endpoints and the intervening rows");
  tapExplorer(web,rows+"[1]");
  awaitExplorer(web,selected+"==='QA_LEFT_1|QA_LEFT_4|QA_LEFT_5'");
  mapEvidence("kml-explorer-selection","after","Режим выделения","individual rows can be removed after a range selection");
  tapExplorer(web,"document.querySelector('#selectionMode')");
  tapExplorer(web,rows+"[3]");
  awaitExplorer(web,selected+"==='QA_LEFT_5'&&!pressed(selectionMode)&&!pressed(selectRange)");
  check(true,"turning off selection mode restores exclusive taps");

  runOnMainSync(()->host.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
  awaitExplorer(web,"innerWidth>innerHeight");
  verifyExplorerPaneBounds(web,"landscape");
  check("true".equals(explorerJs(web,"panels[1].doc.documentElement.textContent.includes('QA_LEFT_2')")),
    "rotation retains both open documents and their unsaved edits");
  mapEvidence("kml-explorer-landscape","after","Две панели","the same documents remain open in landscape");
  runOnMainSync(()->host.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
  awaitExplorer(web,"innerHeight>innerWidth");
  explorerJs(web,"panels.forEach(p=>p.dirty=false);true");
 }

 private void verifyExplorerPaneBounds(android.webkit.WebView web,String orientation)throws Exception{
  awaitExplorer(web,"(()=>{const panes=[...document.querySelectorAll('article')];"+
    "if(panes.length!==2)return false;const a=panes[0].getBoundingClientRect(),b=panes[1].getBoundingClientRect();"+
    "return a.width>100&&b.width>100&&Math.abs(a.top-b.top)<2&&a.right<=b.left+1&&b.right<=innerWidth+1"+
    "&&panes.every(p=>p.querySelector('.view').clientHeight>=36)})()");
  check(true,"both independent pane lists fit side by side in "+orientation);
 }

 private float[] explorerPoint(android.webkit.WebView web,String element)throws Exception{
  String result=explorerJs(web,"(()=>{const element="+element+
    ";if(!element)return null;element.scrollIntoView({block:'nearest',inline:'nearest'});"+
    "const r=element.getBoundingClientRect();return [r.left+r.width/2,r.top+r.height/2,innerWidth]})()");
  org.json.JSONArray point=new org.json.JSONArray(result);
  int[] view={0,0,0};
  runOnMainSync(()->{
   int[] origin=new int[2];web.getLocationOnScreen(origin);view[0]=origin[0];view[1]=origin[1];view[2]=web.getWidth();
  });
  double scale=view[2]/point.getDouble(2);
  return new float[]{(float)(view[0]+point.getDouble(0)*scale),(float)(view[1]+point.getDouble(1)*scale)};
 }

 private void explorerPointer(long time,int action,float x,float y){
  android.view.MotionEvent.PointerProperties finger=new android.view.MotionEvent.PointerProperties();
  finger.id=0;finger.toolType=android.view.MotionEvent.TOOL_TYPE_FINGER;
  android.view.MotionEvent.PointerCoords point=new android.view.MotionEvent.PointerCoords();
  point.x=x;point.y=y;point.pressure=1;point.size=1;
  android.view.MotionEvent event=android.view.MotionEvent.obtain(time,android.os.SystemClock.uptimeMillis(),
    action,1,new android.view.MotionEvent.PointerProperties[]{finger},
    new android.view.MotionEvent.PointerCoords[]{point},0,0,1,1,0,0,
    android.view.InputDevice.SOURCE_TOUCHSCREEN,0);
  sendPointerSync(event);
  event.recycle();
 }

 private void tapExplorer(android.webkit.WebView web,String element)throws Exception{
  float[] at=explorerPoint(web,element);
  long time=android.os.SystemClock.uptimeMillis();
  explorerPointer(time,android.view.MotionEvent.ACTION_DOWN,at[0],at[1]);
  explorerPointer(time,android.view.MotionEvent.ACTION_UP,at[0],at[1]);
  waitForIdleSync();
 }

 private void dragExplorer(android.webkit.WebView web,String source,String destination)throws Exception{
  float[] from=explorerPoint(web,source),to=explorerPoint(web,destination);
  long time=android.os.SystemClock.uptimeMillis();
  explorerPointer(time,android.view.MotionEvent.ACTION_DOWN,from[0],from[1]);
  for(int step=1;step<=8;step++){
   Thread.sleep(25);
   explorerPointer(time,android.view.MotionEvent.ACTION_MOVE,
     from[0]+(to[0]-from[0])*step/8,from[1]+(to[1]-from[1])*step/8);
  }
  explorerPointer(time,android.view.MotionEvent.ACTION_UP,to[0],to[1]);
  waitForIdleSync();
 }

 private String explorerJs(android.webkit.WebView web,String script)throws Exception{
  java.util.concurrent.CountDownLatch completed=new java.util.concurrent.CountDownLatch(1);
  String[] value={null};
  runOnMainSync(()->web.evaluateJavascript(script,result->{value[0]=result;completed.countDown();}));
  if(!completed.await(10,java.util.concurrent.TimeUnit.SECONDS))throw new AssertionError("WebView script did not return");
  return value[0];
 }

 private void awaitExplorer(android.webkit.WebView web,String condition)throws Exception{
  long until=android.os.SystemClock.uptimeMillis()+20000;
  while(android.os.SystemClock.uptimeMillis()<until){
   if("true".equals(explorerJs(web,condition)))return;
   Thread.sleep(250);
  }
  throw new AssertionError("Explorer condition not reached: "+condition+"; "+explorerJs(web,"JSON.stringify({status:document.querySelector('.status')?.textContent,touch:window.qaTouch})"));
 }
 private void openWith()throws Exception{
  Context context=getTargetContext();
  String pkg=context.getPackageName();
  String binary="application/octet-stream";
  Uri kml=LifecycleFixtureProvider.KML,kmz=LifecycleFixtureProvider.KMZ,ldk=LifecycleFixtureProvider.LDK;
  for(String mime:new String[]{"application/vnd.google-earth.kml+xml","application/vnd.google-earth.kmz",
    "application/kml","application/kmz","application/vnd.google-earth.gpx+xml",
    "application/gpx+xml","application/geo+json","application/xml","application/zip",binary,"image/tiff",
    "application/vnd.geopackage+sqlite3","application/x-pgd"}){
   Intent view=new Intent(Intent.ACTION_VIEW).setDataAndType(kmz,mime).setPackage(pkg);
   android.content.pm.ResolveInfo entry=context.getPackageManager().resolveActivity(view,
     android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
   check(entry!=null&&"org.rabochaya.projects.OwnedHomeActivity".equals(entry.activityInfo.name),
     "Android offers Working Map for "+mime);
  }
  Intent unrelated=new Intent(Intent.ACTION_VIEW).setDataAndType(kmz,"application/pdf").setPackage(pkg);
  check(unrelated.resolveActivity(context.getPackageManager())==null,"Android does not offer a map reader for PDF");

  byte[] document=XML.replace("<Placemark><name>QA_MAP_ROUTE","<Placemark id='qa_route'><name>QA_MAP_ROUTE")
    .replace("</Document>","<Folder id='qa_folder'><name>QA папка</name></Folder></Document>").getBytes("UTF-8");
  ByteArrayOutputStream data=new ByteArrayOutputStream();
  try(java.util.zip.ZipOutputStream archive=new java.util.zip.ZipOutputStream(data)){
   archive.putNextEntry(new java.util.zip.ZipEntry("doc.kml"));
   archive.write(document);
   archive.closeEntry();
   archive.putNextEntry(new java.util.zip.ZipEntry("files/qa.txt"));
   archive.write(new byte[]{1,2,3});
   archive.closeEntry();
  }
  writeDeviceFixture(kml,document);
  writeDeviceFixture(kmz,data.toByteArray());
  long owner=(Long)staticCall("ProjectSession","current",new Class[]{Context.class},context);
  owner=openExternalFile(kml,"application/vnd.google-earth.kml+xml",owner);
  waitMapFeatureCount(3);
  verifyMarkCommands(owner);
  owner=openExternalFile(kmz,binary,owner);
  waitMapFeatureCount(3);
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  try{
   Object imported=call(store,"load",new Class[]{long.class},owner);
   check(java.util.Arrays.equals(new byte[]{1,2,3},(byte[])((Map<?,?>)codec.getField("assets").get(imported)).get("files/qa.txt")),
     "the external KMZ keeps the archive's embedded attachment");
  }finally{call(store,"close",new Class[]{});}
  mapEvidence("open-with-kmz","after","KMZ","an implicit content VIEW opens the archived marks on the map");
  owner=openExternalFile(ldk,binary,owner);
  waitMapFeatureCount(3);
  clickDescription("Метки");click("Метки на экране");
  String group=ldk.getLastPathSegment();
  waitText(group);
  check(!visibleText("QA_LDK_OUTSIDE")&&!visibleText("QA_LDK_LAST"),
    "an external LDK occupies one row in the on-screen marks list");
  click(group);waitText("QA_LDK_OUTSIDE");waitText("QA_LDK_GROUP");
  mapEvidence("open-with-ldk-group","after",group,"the archive retains its original nested groups");
  clickDescription("Закрыть панель меток");

  File map=tiles("open-with.mbtiles",true,true);
  try{writeDeviceFixture(LifecycleFixtureProvider.TILES,GeoTiffChecks.read(map));}
  finally{map.delete();}
  context.startActivity(externalView(LifecycleFixtureProvider.TILES,binary));
  waitText("device-map.mbtiles");click("Добавить как слой");
  stableMainMap(owner,30000);
  MapLayersChecks layers=new MapLayersChecks(this);
  assertDeviceMapLayer(layers,owner,1,"device-map.mbtiles");
  mapEvidence("open-with-raster","after","MBTiles","an external raster is added as a layer");

  context.startActivity(externalView(LifecycleFixtureProvider.TEXT,binary));
  waitText("Неподдерживаемый формат");
  click("Закрыть");
 }

 private void verifyMarkCommands(long owner)throws Exception{
  setViewport(.52,.48,5);
  clickDescription("Метки");click("Метки на экране");
  click("QA_MAP_POINT");click("Изменить свойства");
  clickDescription("Координаты метки");click("Переместить в центр");click("OK");
  stableMainMap(owner,15000);
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());
  try{
   Object project=call(store,"load",new Class[]{long.class},owner);
   String[] coordinate=kmlCoordinate(project,"qa_point").split(",");
   double centreLat=(Double)staticCall("MapMath","lat",new Class[]{double.class},.48d);
   check(Math.abs(Double.parseDouble(coordinate[0])-7.2)<1e-6&&
     Math.abs(Double.parseDouble(coordinate[1])-centreLat)<1e-6,"moving a point to the reticle updates only its position");
   waitText("QA_MAP_ROUTE");
   click("QA_MAP_ROUTE");click("Перенести в папку");
   click("Корень проекта / QA папка");click("Перенести");
   long until=SystemClock.uptimeMillis()+10000;
   boolean moved=false;
   do{
    project=call(store,"load",new Class[]{long.class},owner);
    moved=element(project,"qa_route").getParentNode()==element(project,"qa_folder");
    if(!moved)Thread.sleep(100);
   }while(!moved&&SystemClock.uptimeMillis()<until);
   check(moved,"moving a route from the map uses the intended destination folder");
   waitText("Изменения сохранены");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   stableMainMap(owner,15000);
   waitText("QA_MAP_ROUTE");click("QA_MAP_ROUTE");click("Экспортировать как…");
   waitText("KMZ файл.");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   stableMainMap(owner,15000);
   Element root=(Element)call(project,"root",new Class[]{});
   List<?> rows=(List<?>)staticCall("ObjectTree","rows",new Class[]{Element.class},root);
   Field rowElement=owned("ObjectTree$Row").getDeclaredField("element");
   Field rowKey=owned("ObjectTree$Row").getDeclaredField("key");
   rowElement.setAccessible(true);
   rowKey.setAccessible(true);
   String key=null;
   for(Object row:rows)if("qa_route".equals(((Element)rowElement.get(row)).getAttribute("id")))
    key=(String)rowKey.get(row);
   check(key!=null,"export selection identifies the moved route");
   String token=(String)staticCall("ObjectTree","token",new Class[]{Element.class},root);
   Method write=owned("MarkExport").getDeclaredMethod("write",codec,String.class,String.class,String.class);
   write.setAccessible(true);
   byte[] archive=(byte[])write.invoke(null,project,key,token,"kmz");
   Object exported=codec.getMethod("read",InputStream.class,boolean.class)
     .invoke(null,new ByteArrayInputStream(archive),true);
   List<?> features=(List<?>)call(exported,"features",new Class[]{boolean.class},false);
   check(features.size()==1&&"QA_MAP_ROUTE".equals(value(features.get(0),"name")),"KMZ exports only the selected route");
   ActivityMonitor share=addMonitor(new IntentFilter(Intent.ACTION_CHOOSER),null,true);
   try{
    click("QA_MAP_ROUTE");click("Поделиться");
    long deadline=SystemClock.uptimeMillis()+6000;
    while(share.getHits()==0&&SystemClock.uptimeMillis()<deadline)Thread.sleep(100);
    check(share.getHits()==1,"the selected route opens the explicit Android share chooser");
    Uri shared=Uri.parse("content://"+getTargetContext().getPackageName()+".mark-exports/QA_MAP_ROUTE.kmz");
    check("application/vnd.google-earth.kmz".equals(getTargetContext().getContentResolver().getType(shared)),
      "the saved share is exposed as a single KMZ file");
    try(InputStream input=getTargetContext().getContentResolver().openInputStream(shared)){
     Object sharedProject=codec.getMethod("read",InputStream.class,boolean.class).invoke(null,input,true);
     check(((List<?>)call(sharedProject,"features",new Class[]{boolean.class},false)).size()==1,
       "sharing keeps the selected route separate from the rest of the project");
    }
   }finally{removeMonitor(share);}
  }finally{call(store,"close",new Class[]{});}
 }

 private Intent externalView(Uri uri,String mime){
  return new Intent(Intent.ACTION_VIEW).setPackage(getTargetContext().getPackageName()).setDataAndType(uri,mime)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_GRANT_READ_URI_PERMISSION);
 }

 private long openExternalFile(Uri uri,String mime,long previous)throws Exception{
  getTargetContext().startActivity(externalView(uri,mime));
  long end=SystemClock.uptimeMillis()+15000;
  while(SystemClock.uptimeMillis()<end){
   long current=getTargetContext().getSharedPreferences("workspace-session",0).getLong("last_project",-1);
   if(current>0&&current!=previous){stableMainMap(current,15000);return current;}
   Thread.sleep(100);
  }
  reportActiveWindow(uri.toString());
  throw new AssertionError("External document did not open a project");
 }

 void fieldFeedback()throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  long id=-1;
  try{
   String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Folder><name>QA_POINT_SET</name>"
     +"<ExtendedData><Data name='rk-waypoint-set'><value>1</value></Data></ExtendedData>"
     +"<Placemark><name>QA_MEMBER_A</name><Point><coordinates>37.60,55.75,100</coordinates></Point></Placemark>"
     +"<Placemark><name>QA_MEMBER_B</name><Point><coordinates>37.65,55.75,104</coordinates></Point></Placemark>"
     +"</Folder><Placemark><name>QA_SINGLE</name><Point><coordinates>37.72,55.77,110</coordinates></Point>"
     +"</Placemark></Document></kml>";
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_FIELD_FEEDBACK");
   Activity owner=new MapLayersChecks(this).main(id);
   View surface=stableMainMap();
   double x=(Double)staticCall("MapMath","x",new Class[]{double.class},37.6);
   double y=(Double)staticCall("MapMath","y",new Class[]{double.class},55.75);
   setViewport(x,y,12);
   double[] base=(double[])call(surface,"viewport",new Class[]{});
   runOnMainSync(()->{
    float fx=surface.getWidth()*.30f,fy=surface.getHeight()*.36f;
    long now=SystemClock.uptimeMillis();
    twistEvent(surface,now,0,0,fx-30,fy,fx+30,fy);
    twistEvent(surface,now,1,5|(1<<8),fx-30,fy,fx+30,fy);
    twistEvent(surface,now,2,2,fx-65,fy-12,fx+65,fy-12);
    twistEvent(surface,now,3,6|(1<<8),fx-65,fy-12,fx+65,fy-12);
    twistEvent(surface,now,4,1,fx-65,fy-12,fx+65,fy-12);
   });
   double[] zoomed=(double[])call(surface,"viewport",new Class[]{});
   check(zoomed[2]>base[2]+.5&&zoomed[0]==base[0]&&zoomed[1]==base[1],
     "off-centre pinch changes scale while preserving the map coordinate under the reticle");
   setViewport(x,y,12);
   clickDescription("Ориентирование");
   waitText("Показывать компас");waitText("Вращать карту по компасу");
   check(!visibleText("Поворот карты жестом")&&!visibleText("Статус компаса"),"compass menu exposes just its two switches");
   mapEvidence("field-compass","after","Ориентирование","two compass switches");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   clickDescription("Меню");click("Опции");waitText("Ночной режим");
   check(!visibleText("Информеры"),"the main map options omit the informers group");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();

   clickDescription("Метки");click("Метки на экране");waitText("QA_POINT_SET");waitText("QA_SINGLE");
   check(!visibleText("QA_MEMBER_A")&&!visibleText("QA_MEMBER_B"),"point set occupies one row in the parent marks list");
   mapEvidence("field-point-set","after","Метки на экране","point set and independent waypoint are separate rows");
   click("QA_POINT_SET");waitText("QA_MEMBER_A");waitText("QA_MEMBER_B");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("QA_SINGLE");
   saveVisibleGroupsLdk(context,store,id);
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   ActivityMonitor local=addMonitor("org.rabochaya.projects.LocalMarksActivity",null,false);
   try{
    clickDescription("Метки");click("Все метки");
    check(waitForMonitorWithTimeout(local,15000)!=null,"All marks opens the native local marks library");
   }finally{removeMonitor(local);}
   waitText("Несортированные метки");
   waitText("Импортированные метки");waitText("Экспортированные метки");
   mapEvidence("field-all-marks","after","Все метки","native library with application folders");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);activity=owner;stableMainMap();

   clickDescription("Метки");click("Поиск на карте");
   clickDescription("Критерий поиска");click("WGS 84 · градусы");inputs("54.5 38.5","");
   click("Найти");stableMainMap();
   double[] entered=(double[])call(surface,"viewport",new Class[]{});
   check(Math.abs((Double)staticCall("MapMath","lat",new Class[]{double.class},entered[1])-54.5)<1e-7
     &&Math.abs((Double)staticCall("MapMath","lon",new Class[]{double.class},entered[0])-38.5)<1e-7,
     "coordinate search moves to the specified latitude and longitude");

   clickDescription("Меню");click("Снимок экрана");clickDescription("Область снимка");click("Указать границы");
   click("Выбрать участок на карте");waitText("Выбрать участок");
   check(awaitDescription("Рамка области снимка"),"the preview has a resizable map crop");
   mapEvidence("field-snapshot-crop","after","Выбрать участок","live map with shaded outside and clear crop");
   click("Выбрать участок");waitText("Изменить участок на карте");
   waitText("Подписи квадратов сетки");
   click("Отмена");stableMainMap();
   check(Arrays.equals(entered,(double[])call(surface,"viewport",new Class[]{})),"crop selection and cancellation preserve the camera");

   clickDescription("Метки");click("Поиск на карте");clickDescription("Критерий поиска");
   click("Спроектировать местоположение");inputs("0","1000");
   click("Найти");stableMainMap();
   double[] projected=(double[])call(surface,"viewport",new Class[]{});
   double projectedLat=(Double)staticCall("MapMath","lat",new Class[]{double.class},projected[1]);
   check(projectedLat>54.508&&projectedLat<54.510&&Math.abs(projected[0]-entered[0])<1e-10,
     "projection moves one kilometre toward geographic north from the reticle");
   groupedMarksOnMap(context,owner,store,id,projected);
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }

 private void ldkSaveWithFiles()throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  long id=-1;
  String name="QA группы с вложениями";
  File output=new File(context.getFilesDir(),"local-marks/Экспортированные метки/"+name+".ldk");
  try{
   String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Folder id='ldk_folder'><name>QA LDK группа</name>"
     +"<Folder id='ldk_set'><name>QA LDK набор</name><ExtendedData><Data name='rk-waypoint-set'><value>1</value></Data></ExtendedData>"
     +"<Placemark id='ldk_point'><name>QA LDK метка</name><Style><IconStyle><Icon><href>files/ldk-icon.png</href></Icon></IconStyle></Style>"
     +"<Point><coordinates>38.5,54.5,120</coordinates></Point></Placemark></Folder></Folder>"
     +"<Placemark id='ldk_hidden'><name>QA скрытый объект</name><visibility>0</visibility><Point><coordinates>38,54</coordinates></Point>"
     +"</Placemark></Document></kml>";
   Object document=codec.getMethod("parse",byte[].class).invoke(null,(Object)xml.getBytes("UTF-8"));
   ByteArrayOutputStream image=new ByteArrayOutputStream();
   Bitmap icon=Bitmap.createBitmap(12,12,Bitmap.Config.ARGB_8888);
   icon.eraseColor(Color.RED);icon.compress(Bitmap.CompressFormat.PNG,100,image);icon.recycle();
   byte[] png=image.toByteArray(),text="QA attachment with local contents".getBytes("UTF-8");
   assets(document).put("files/ldk-icon.png",png);
   Object media=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},
     document,element(document,"ldk_point"),"QA заметка.txt","text/plain",text);
   String href=value(media,"href");
   staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},
     document,element(document,"ldk_hidden"),"Скрытый файл.txt","text/plain",new byte[]{4,2});
   id=(Long)call(store,"insert",new Class[]{codec,String.class},document,"QA_LDK_FILES");
   byte[] original=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});
   Activity owner=new MapLayersChecks(this).main(id);
   stableMainMap();
   clickDescription("Метки");click("Метки на экране");waitText("QA LDK набор");
   clickDescription("Меню меток");click("Сохранить все");inputs(name);click("Отмена");
   check(!output.exists(),"cancelled native export leaves no partial file");
   clickDescription("Меню меток");click("Сохранить все");inputs(name);click("OK");
   waitText("Данные успешно сохранены.");waitText(name+".ldk");waitText("Открыть");waitText("Поделиться");
   mapEvidence("ldk-save-file","after","Сохранить все","LDK with attachment and icon saved");
   try(InputStream input=new FileInputStream(output)){
    Object reopened=staticCall("ObjectExchange","read",new Class[]{InputStream.class,boolean.class},input,false);
    check(((List)call(reopened,"features",new Class[]{boolean.class},false)).size()==1,"only the chosen on-screen feature is saved");
    check(kmlCoordinate(reopened,"ldk_point").equals("38.5,54.5,120"),"the attachment stays with its original point");
    check(assets(reopened).size()==2&&Arrays.equals(text,assets(reopened).get(href))&&
      Arrays.equals(png,assets(reopened).get("files/ldk-icon.png")),"attachment and icon survive byte-for-byte; hidden payload is excluded");
    check(links(reopened,"ldk_point").size()==1&&"QA заметка.txt".equals(value(link(reopened,"ldk_point","QA заметка.txt"),"name")),
      "the imported point retains the attachment name and link");
   }
   check(Arrays.equals(original,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
     "the export does not modify the source project");
   ActivityMonitor editor=addMonitor("org.rabochaya.projects.ObjectManagerActivity",null,false);
   try{
    click("Открыть");
    activity=waitForMonitorWithTimeout(editor,20000);
    check(activity!=null,"Open enters the native object manager");
    waitText("QA LDK группа");openManagerFolder("QA LDK группа");waitText("QA LDK набор");
    mapEvidence("ldk-open-group","after","Открыть","reopened group and nested point set");
   }finally{removeMonitor(editor);}
   if(activity!=null){Activity finished=activity;runOnMainSync(finished::finish);}
   waitText("Локальные метки");
   clickDescription("Закрыть локальные метки");activity=owner;stableMainMap();
  }finally{
   output.delete();
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }

 private void saveVisibleGroupsLdk(Context context,Object store,long id)throws Exception{
  String name="QA field save all";
  File output=new File(context.getFilesDir(),"local-marks/Экспортированные метки/"+name+".ldk");
  byte[] original=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});
  try{
   clickDescription("Меню меток");click("Сохранить все");inputs(name);click("Отмена");
   check(!output.exists(),"cancelled group save produces no file");
   clickDescription("Меню меток");click("Сохранить все");inputs(name);click("OK");
   waitText("Данные успешно сохранены.");waitText(name+".ldk");
   waitText("Открыть");waitText("Поделиться");
   try(InputStream input=new FileInputStream(output)){
    Object reopened=staticCall("ObjectExchange","read",new Class[]{InputStream.class,boolean.class},input,false);
    check(((List)call(reopened,"features",new Class[]{boolean.class},false)).size()==3,"all three landmarks reopen from LDK");
    org.w3c.dom.Element root=(org.w3c.dom.Element)call(reopened,"root",new Class[]{});
    org.w3c.dom.Element group=directElement(root,"Folder");
    check(group!=null&&"QA_POINT_SET".equals(directElement(group,"name").getTextContent())
      &&group.getElementsByTagNameNS("*","Placemark").getLength()==2,"LDK reopens the two member points as one group");
   }
   check(Arrays.equals(original,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
     "saving groups leaves the source project unchanged");
   mapEvidence("field-save-all-ldk","after","Сохранить все","LDK file, open and share commands");
   click("OK");waitText("QA_SINGLE");
  }finally{output.delete();}
 }

 private void groupedMarksOnMap(Context context,Activity owner,Object store,long id,double[] viewport)throws Exception{
  String name="QA field groups.kmz";
  File input=new File(context.getFilesDir(),"local-marks/Импортированные метки/"+name);
  String icon="files/qa-icon.png";
  ByteArrayOutputStream png=new ByteArrayOutputStream();
  Bitmap sample=Bitmap.createBitmap(8,8,Bitmap.Config.ARGB_8888);
  sample.eraseColor(Color.RED);
  sample.compress(Bitmap.CompressFormat.PNG,100,png);
  sample.recycle();
  byte[] image=png.toByteArray();
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Style id='qa_icon'>"
    +"<IconStyle><Icon><href>"+icon+"</href></Icon></IconStyle></Style>"
    +"<Folder><name>QA layer</name><Folder><name>QA subfolder</name>"
    +"<Placemark><name>QA archive point</name><styleUrl>#qa_icon</styleUrl>"
    +"<Point><coordinates>38.5,54.5,12</coordinates></Point></Placemark></Folder></Folder></Document></kml>";
  try{
   try(java.util.zip.ZipOutputStream archive=new java.util.zip.ZipOutputStream(new FileOutputStream(input))){
    archive.putNextEntry(new java.util.zip.ZipEntry("doc.kml"));
    archive.write(xml.getBytes("UTF-8"));archive.closeEntry();
    archive.putNextEntry(new java.util.zip.ZipEntry(icon));
    archive.write(image);archive.closeEntry();
   }
   byte[] original=hash(input);
   clickDescription("Метки");click("Все метки");click("Импортированные метки");
   check(waitText(name).performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK),"the KMZ file has an action menu");
   clickDescription("Показать на карте");waitText("Метки на экране");waitText(name);
   activity=owner;
   check(!visibleText("QA archive point"),"the archive is one row on the map");
   click(name);click("QA layer");click("QA subfolder");waitText("QA archive point");
   mapEvidence("field-file-groups","after","Показать на карте","a file keeps nested groups in on-screen marks");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("QA subfolder");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("QA layer");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText(name);
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);View map=stableMainMap();
   check(Arrays.equals(viewport,(double[])call(map,"viewport",new Class[]{})),"opening an archive preserves the camera");
   Object loaded=call(store,"load",new Class[]{long.class},id);
   check(Arrays.equals(image,assets(loaded).get(icon))&&Arrays.equals(original,hash(input)),
     "adding a KMZ retains the icon payload and leaves the original unchanged");
  }finally{input.delete();}
 }

 void mapMarksPanel()throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  long id=-1;
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MARKS_PANEL");
   byte[] original=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});
   Activity owner=new MapLayersChecks(this).main(id);
   owner.getPreferences(0).edit().putInt("onscreen_marks_order",2).commit();
   setViewport(.5,.5,2);
   android.view.View viewport=stableMainMap();
   int width=viewport.getWidth(),height=viewport.getHeight();
   double[] camera=(double[])call(map(),"viewport",new Class[]{});
   verifyMarksDock(viewport,camera);
   clickDescription("Метки");click("Метки на экране");waitText("3 элем.");
   check(viewport==map()&&owner==activity,"marks panel stays in the same map activity");
   check(width>height?viewport.getWidth()*2==width&&viewport.getHeight()==height:
     viewport.getWidth()==width&&viewport.getHeight()<height,"marks panel uses the appropriate dock for the window");
   Rect area=new Rect(),route=new Rect();
   waitText("QA_MAP_AREA").getBoundsInScreen(area);
   waitText("QA_MAP_ROUTE").getBoundsInScreen(route);
   check(area.top<route.top,"initial name order is ascending");
   waitText("1568,52 км");
   mapEvidence("onscreen-marks","after","Метки на экране","marks and map stay in one window");
   double nearX=(Double)staticCall("MapMath","x",new Class[]{double.class},10.0);
   double nearY=(Double)staticCall("MapMath","y",new Class[]{double.class},9.996466);
   setViewport(nearX,nearY,camera[2]);
   waitText("393 м");
   mapEvidence("onscreen-marks-metres","after","Метки на экране","distance from the screen centre updates in whole metres");
   setViewport(camera[0],camera[1],camera[2]);
   waitText("1568,52 км");

   clickDescription("Сортировать по…");waitText("Имя (z–a)");
   check(waitText("Имя (a–z)").isChecked()&&!waitText("Имя (z–a)").isChecked(),
     "sort shortcut highlights the active order only");
   mapEvidence("onscreen-marks-sort","after","Сортировать по…","confirmed name sorting choices");
   click("Имя (z–a)");
   waitText("QA_MAP_AREA").getBoundsInScreen(area);
   waitText("QA_MAP_ROUTE").getBoundsInScreen(route);
   check(route.top<area.top,"name sorting changes row order in place");
   click("QA_MAP_POINT");waitText("Центрировать");
   check(Arrays.equals(camera,(double[])call(map(),"viewport",new Class[]{})),"opening a row menu does not center the map");
   Rect center=new Rect(),details=new Rect(),hide=new Rect();
   waitText("Центрировать").getBoundsInScreen(center);
   waitText("Детали").getBoundsInScreen(details);
   waitText("Скрыть").getBoundsInScreen(hide);
   check(center.bottom<=details.top&&details.bottom<=hide.top,"supported row actions keep their reference order");
   if(width>height){
    waitForIdleSync();
    check(activeDialogRoot().getWidth()<=width*3/4,"wide mark menu shares the compact dialog width");
   }
   mapEvidence("onscreen-mark-menu","after","QA_MAP_POINT","mark menu is over the current panel");
   click("Отмена");waitText("3 элем.");
   check(Arrays.equals(camera,(double[])call(map(),"viewport",new Class[]{})),"cancelling the mark menu preserves the camera");
   click("QA_MAP_POINT");
   click("Детали");waitText("QA_PRIVATE_NOTE");click("Закрыть");waitText("3 элем.");

   Field drawn=viewport.getClass().getDeclaredField("features");drawn.setAccessible(true);
   clickDescription("Скрыть · QA_MAP_POINT");waitText("QA_MAP_POINT");
   check(((List)drawn.get(viewport)).size()==2,"hidden marks stay listed and leave the renderer and hit test");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitFullMarksMap(viewport);
   clickDescription("Метки");click("Метки на экране");
   click("QA_MAP_POINT");click("Показать");waitText("3 элем.");
   check(((List)drawn.get(viewport)).size()==3,"show restores the selected mark");
   clickDescription("Меню меток");waitText("Скрыть все");
   check(waitText("Имя (z–a)").isChecked()&&!waitText("Имя (a–z)").isChecked(),
     "group menu shows the selected sort from the separate shortcut");
   if(width>height){
    waitForIdleSync();
    check(activeDialogRoot().getWidth()<=width*3/4,"wide group dialog remains compact over the map");
   }
   mapEvidence("onscreen-marks-group","after","Метки","separate group menu with bulk hide and name sorting");
   click("Имя (a–z)");
   waitText("QA_MAP_AREA").getBoundsInScreen(area);
   waitText("QA_MAP_ROUTE").getBoundsInScreen(route);
   check(area.top<route.top,"group menu applies the same name sort in the existing panel");
   clickDescription("Меню меток");click("Скрыть все");waitText("3 элем.");
   check(((List)drawn.get(viewport)).isEmpty(),"bulk hide keeps all rows while hiding their map geometry");
   clickDescription("Меню меток");click("Показать все");waitText("3 элем.");
   check(((List)drawn.get(viewport)).size()==3,"bulk show restores all marks in the panel");
   clickDescription("Меню меток");click("Убрать все");waitText("Вы уверены?");
   runOnMainSync(()->{
    android.view.View dialog=activeDialogRoot();
    for(int buttonId:new int[]{android.R.id.button2,android.R.id.button1}){
     android.view.View choice=dialog.findViewById(buttonId);
     check(choice instanceof android.widget.Button&&((android.widget.Button)choice).getCompoundDrawables()[0]!=null,
       "clear marks confirmation choice has an icon");
    }
   });
   mapEvidence("onscreen-marks-clear","after","Убрать все","confirmation before removing marks from the map display");
   click("Нет");waitText("3 элем.");
   check(((List)drawn.get(viewport)).size()==3,"cancellation keeps the displayed marks");
   clickDescription("Убрать все");waitText("Вы уверены?");click("Да");waitFullMarksMap(viewport);
   check(((List)drawn.get(viewport)).isEmpty()&&!visibleText("Метки на экране"),"confirmation removes the marks from the screen and closes the panel");
   check(Arrays.equals(camera,(double[])call(map(),"viewport",new Class[]{})),"the sequence preserves map position and zoom");
   check(Arrays.equals(original,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"display commands leave local KML unchanged");
   mapEvidence("onscreen-marks-return","after","Убрать все","map returns at the same camera with no displayed marks");
   verifyOnScreenMarkEditing(owner,id,store,original);
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){
    call(store,"remove",new Class[]{long.class},id);
    staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);
   }
   call(store,"close",new Class[]{});
  }
 }

 private void verifyMarksDock(View viewport,double[] camera)throws Exception{
  clickDescription("Метки");
  int bottom=Integer.MIN_VALUE;
  for(String row:new String[]{"Все метки","Метки на экране","Новая метка","Поиск на карте","Опции"}){
   Rect bounds=new Rect();
   waitText(row).getBoundsInScreen(bounds);
   check(bounds.top>=bottom,"order of the collapsed marks menu: "+row);
   bottom=bounds.bottom;
  }
  mapEvidence("marks-dock","after","Метки","collapsed mark actions and their recorded order");
  click("Опции");
  check(!waitText("Линия до цели").isEnabled()&&!waitText("Статус цели").isEnabled(),
    "target settings are inactive until a target is set");
  click("Названия меток");
  Field labels=viewport.getClass().getDeclaredField("labelsVisible");labels.setAccessible(true);
  check(!labels.getBoolean(viewport)&&!waitText("Названия меток").isChecked(),
    "label visibility changes while the marks menu stays open");
  click("Названия меток");
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  clickDescription("Метки");click("Метки на экране");
  click("QA_MAP_POINT");click("Задать цель");
  double[] target=(double[])editorField("localTarget");
  check(Arrays.equals(target,new double[]{10,10})&&Arrays.equals(camera,(double[])call(map(),"viewport",new Class[]{})),
    "the mark acts as the target and the camera stays put");
  clickDescription("Закрыть панель меток");waitFullMarksMap(viewport);
  clickDescription("Метки");click("Опции");
  click("Линия до цели");click("Статус цели");
  Field line=viewport.getClass().getDeclaredField("localTargetLine");line.setAccessible(true);
  check(!line.getBoolean(viewport)&&((View)editorField("targetStatus")).getVisibility()==View.GONE,
    "both target settings control their own visible element and leave the target set");
  check(editorField("localTarget")!=null,"the switches retain the selected target");
  mapEvidence("marks-dock-options","after","Метки","live label, target line and target status controls");
  click("Линия до цели");click("Статус цели");
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  clickDescription("Метки");click("Метки на экране");
  click("QA_MAP_POINT");click("Убрать цель");
  check(editorField("localTarget")==null,"the same mark action removes its target");
  clickDescription("Закрыть панель меток");waitFullMarksMap(viewport);
 }

 private void verifyOnScreenMarkEditing(Activity previous,long id,Object store,byte[] original)throws Exception{
  runOnMainSync(previous::finish);
  Activity owner=new MapLayersChecks(this).main(id);
  clickDescription("Метки");click("Метки на экране");
  check(waitText("QA_MAP_POINT").performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK),
    "holding a mark name opens the mark actions");
  waitText("Изменить цвет");
  click("Изменить свойства");
  waitText("Изменить свойства");
  check(!visibleText("WGS 84: широта долгота"),"properties open with coordinates collapsed");
  mapEvidence("onscreen-mark-properties","after","Изменить свойства","point name, coordinate disclosure and property actions");
  clickDescription("Координаты метки");
  click("Ещё…");click("Комментарий");
  inputs("QA_CANCELLED_POINT","21 31 88","draft comment","draft description");
  click("Отмена");
  check(Arrays.equals(original,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
    "cancelling mark properties keeps the exact KML");
  click("QA_MAP_POINT");click("Изменить цвет");
  android.view.View decor=owner.getWindow().getDecorView();
  if(decor.getWidth()>decor.getHeight()){
   waitForIdleSync();
   check(activeDialogRoot().getWidth()<=decor.getWidth()*3/4,
     "the color picker has the same compact width as the wide mark menu");
  }
  clickDescription("Красный");
  mapEvidence("onscreen-mark-color","after","Изменить цвет","reference color controls with a selected swatch");
  click("Отмена");
  check(Arrays.equals(original,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
    "cancelling the color picker keeps the exact KML");
  click("QA_MAP_POINT");click("Изменить цвет");clickDescription("Красный");click("OK");
  waitText("3 элем.");
  byte[] colored=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});
  check(new String(colored,"UTF-8").contains("ff0000ff"),"the chosen red is written to KML");
  click("QA_MAP_POINT");click("Изменить свойства");clickDescription("Координаты метки");
  click("Ещё…");click("Комментарий");click("Ещё…");click("Ключевые слова");
  inputs("QA_EDITED_POINT","21 31 88","QA comment","QA keywords","edited description");
  mapEvidence("onscreen-mark-extra-fields","after","Изменить свойства","comment and keywords as independent fields");
  click("OK");
  waitText("QA_EDITED_POINT");
  byte[] edited=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});
  String xml=new String(edited,"UTF-8");
  check(xml.contains("31.0,21.0,88.0")&&xml.contains("edited description")&&xml.contains("ff0000ff"),
    "name, coordinates and description persist alongside the saved color");
  check(xml.contains("name=\"comment\"><value>QA comment")&&xml.contains("name=\"keywords\"><value>QA keywords"),
    "comment and keywords are written as separate KML properties");
  click("QA_EDITED_POINT");click("Изменить свойства");waitText("QA comment");waitText("QA keywords");click("Отмена");
  edited=verifyWaypointAppearance(id,store,edited);
  click("QA_MAP_ROUTE");
  ActivityMonitor geometry=addMonitor("org.rabochaya.projects.GeometryEditorActivity",null,false);
  try{
   click("Изменить точки");
   check(waitForMonitorWithTimeout(geometry,15000)!=null,"the route action opens the vertex editor");
  }finally{removeMonitor(geometry);}
  waitText("Координаты и контуры");
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  activity=owner;
  waitText("QA_EDITED_POINT");
  check(Arrays.equals(edited,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
    "returning from the vertex editor without a change keeps the saved data");
  click("QA_EDITED_POINT");click("Убрать");waitText("2 элем.");
  check(!visibleText("QA_EDITED_POINT")&&Arrays.equals(edited,(byte[])call(
    call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
    "removing a mark from the screen keeps it in the local project");
  click("QA_MAP_ROUTE");click("Удалить");waitText("Вы уверены?");
  mapEvidence("onscreen-mark-delete","after","Удалить","explicit confirmation for deleting a project object");
  click("Нет");waitText("2 элем.");
  check(Arrays.equals(edited,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
    "cancelling deletion keeps all local objects");
  click("QA_MAP_ROUTE");click("Удалить");click("Да");waitText("1 элем.");
  String remaining=new String((byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{}),"UTF-8");
  check(!remaining.contains("QA_MAP_ROUTE")&&remaining.contains("QA_EDITED_POINT")&&remaining.contains("QA_MAP_AREA"),
    "deletion affects only the confirmed object");
 }

 private byte[] verifyWaypointAppearance(long id,Object store,byte[] before)throws Exception{
  File category=new File(getTargetContext().getFilesDir(),"user-icons/QA Marks");
  File sample=new File(category,"QA-symbol.svg");
  byte[] icon="<svg xmlns='http://www.w3.org/2000/svg' width='24' height='24'><rect x='2' y='2' width='20' height='20' fill='#00ff00'/></svg>".getBytes("UTF-8");
  check(category.mkdirs(),"create the synthetic icon category");
  try{
   try(FileOutputStream file=new FileOutputStream(sample)){file.write(icon);}
   click("QA_EDITED_POINT");click("Изменить свойства");clickDescription("Иконка");click("QA Marks");
   mapEvidence("onscreen-mark-icon-picker","after","Иконка","select a local icon from an installed folder");
   click("QA-symbol.svg");waitText("QA-symbol.svg");
   click("Ещё…");click("Стиль");
   for(String choice:new String[]{"Местоположение, Имя (по умолчанию)","Местоположение","Местоположение, Имя",
       "Имя по центру","Имя с выравниванием слева","Имя с выравниванием справа"})
    check(awaitDescription(choice),"available waypoint style: "+choice);
   mapEvidence("onscreen-mark-style","after","Стиль","six positions and name treatments from v26.1");
   clickDescription("Имя по центру");click("Отмена");
   check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
     "cancelling the parent form preserves the previous icon and style");

   click("QA_EDITED_POINT");click("Изменить свойства");clickDescription("Иконка");click("QA Marks");click("QA-symbol.svg");
   click("Ещё…");click("Стиль");clickDescription("Местоположение, Имя");click("OK");waitText("QA_EDITED_POINT");
   Object withIcon=call(store,"load",new Class[]{long.class},id);
   Element stored=centerMarkElement(withIcon,"QA_EDITED_POINT");
   String href=stored.getElementsByTagNameNS("*","href").item(0).getTextContent();
   boolean attached=false;
   for(Map.Entry<String,byte[]> file:assets(withIcon).entrySet())if(file.getKey().endsWith(href))attached=Arrays.equals(file.getValue(),icon);
   check(attached,"choosing an icon copies the original SVG bytes to the project");
   String xml=new String((byte[])call(withIcon,"xml",new Class[]{}),"UTF-8");
   check(xml.contains("name=\"style:wpt\"><value>F")&&xml.contains("ff0000ff"),
     "the explicit name style is stored and the existing icon tint is retained");

   click("QA_EDITED_POINT");click("Изменить свойства");waitText("QA-symbol.svg");clickDescription("Иконка");click("Нет");
   click("Ещё…");click("Стиль");clickDescription("Местоположение");click("OK");waitText("QA_EDITED_POINT");
   Object reset=call(store,"load",new Class[]{long.class},id);
   Element point=centerMarkElement(reset,"QA_EDITED_POINT");
   check(point.getElementsByTagNameNS("*","href").item(0).getTextContent().isEmpty(),"choosing no icon uses the default glyph");
   byte[] after=(byte[])call(reset,"xml",new Class[]{});
   check(new String(after,"UTF-8").contains("name=\"style:wpt\"><value>H"),"location-only style survives saving");
   return after;
  }finally{sample.delete();category.delete();}
 }

 private void waitFullMarksMap(android.view.View viewport)throws Exception{
  android.view.View root=(android.view.View)editorField("root");
  long deadline=android.os.SystemClock.uptimeMillis()+6000;
  boolean[] filled={false};
  do{
   runOnMainSync(()->filled[0]=viewport.isAttachedToWindow()&&viewport.getWidth()==root.getWidth()
     &&viewport.getHeight()==root.getHeight());
   if(filled[0]&&editorField("marksPanel")==null&&!visibleText("Метки на экране")){
    check(true,"closing marks restores the map across the available window");
    return;
   }
   Thread.sleep(100);
  }while(android.os.SystemClock.uptimeMillis()<deadline);
  mapEvidence("onscreen-marks-return-failed","after","Назад","return layout incomplete");
  throw new AssertionError("Map "+viewport.getWidth()+"x"+viewport.getHeight()+" root "
    +root.getWidth()+"x"+root.getHeight()+" marks attached="+(editorField("marksPanel")!=null));
 }

 void mapLayersPanel()throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  SharedPreferences online=context.getSharedPreferences("online-map",0);
  boolean hadNetwork=online.contains("network"),network=online.getBoolean("network",false);
  long previous=context.getSharedPreferences("workspace-session",0).getLong("last_project",-1);
  long id=-1;
  try{
   online.edit().putBoolean("network",false).commit();
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MAP_LAYERS_PANEL");
   MapLayersChecks layers=new MapLayersChecks(this);
   Object snapshot=layers.stored(id);
   Object base=staticCall("MapComposition$Layer","bundled",new Class[]{});
   Object half=call(base,"opacity",new Class[]{int.class},50);
   Object street=staticCall("MapComposition$Layer","catalog",new Class[]{String.class},"ESRI_WORLD_STREETS");
   Object places=staticCall("MapComposition$Layer","catalog",new Class[]{String.class},"ESRI_PLACES_LAYER");
   String placesName="ESRI Places Layer — названия и границы";
   Object source=call(street,"source",new Class[]{});
   layers.fill(source,Color.BLUE);
   Object stack=owned("MapComposition").getConstructor(long.class,List.class)
     .newInstance(id,Arrays.asList(half,street,places));
   staticCall("MapCompositionSettings","save",
     new Class[]{Context.class,long.class,owned("MapCompositionSettings$Snapshot"),owned("MapComposition"),boolean.class},
     context,id,snapshot,stack,true);
   Activity owner=layers.main(id);
   setViewport(.5,.5,2);
   android.view.View baseline=stableMainMap();
   int fullWidth=baseline.getWidth();
   int fullHeight=baseline.getHeight();
   boolean side=fullWidth>fullHeight;
   double[] viewport=(double[])call(map(),"viewport",new Class[]{});
   byte[] original=layers.encoded(stack);
   byte[] projectBefore=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});

   clickDescription("Карты");
   String[] visible={"Доступные карты","Карты на экране","Сохранить участок карты",
     "Избранные карты и наборы карт","Избранные карты и наборы карт не созданы","Опции"};
   int lastTop=-1;
   for(String label:visible){
    waitText(label);
    AccessibilityNodeInfo row=find(getUiAutomation().getRootInActiveWindow(),label,true);
    check(row!=null&&row.isVisibleToUser(),"collapsed maps menu contains "+label);
    Rect bounds=new Rect();row.getBoundsInScreen(bounds);
    check(bounds.top>lastTop,"recorded order for "+label);
    lastTop=bounds.top;
   }
   check(!visibleText("Подложка")&&!visibleText("Кеш / онлайн"),"additional actions stay behind options");
   mapEvidence("onscreen-maps-menu","after","Карты","three map actions, empty favorites and collapsed options");
   click("Опции");waitText("Подложка");waitText("Кеш / онлайн");
   mapEvidence("onscreen-maps-options","after","Опции","existing additional map actions remain accessible");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   check(Arrays.equals(viewport,(double[])call(map(),"viewport",new Class[]{})),"dismissed options preserve the map");
   clickDescription("Карты");click("Карты на экране");
   waitText("Карты на экране");waitText("50 % непрозрачн.");
   android.graphics.Rect top=new android.graphics.Rect(),bottom=new android.graphics.Rect();
   AccessibilityNodeInfo window=getUiAutomation().getRootInActiveWindow();
   find(window,"ESRI — улицы",true).getBoundsInScreen(top);
   find(window,"Базовая карта",true).getBoundsInScreen(bottom);
   check(top.bottom<=bottom.top,"the top layer appears before the base card");
   check(baseline==map()&&activity==owner,"the panel reuses the same map viewport");
   if(side){
    int[] mapPosition=new int[2];
    baseline.getLocationOnScreen(mapPosition);
    check(Math.abs(baseline.getWidth()*2-fullWidth)<=1&&baseline.getHeight()==fullHeight
      &&top.left>=mapPosition[0]+baseline.getWidth(),"landscape panel fills the right half");
   }else{
    check(baseline.getWidth()==fullWidth&&baseline.getHeight()<fullHeight,
      "portrait panel docks below the map");
   }
   check(Arrays.equals(viewport,(double[])call(map(),"viewport",new Class[]{})),
     "reducing the map's visible area preserves geographic center and zoom");
   mapEvidence("onscreen-layers","after","Карты на экране",side?"layers dock beside the map":"layers dock below the map");

   clickDescription("Меню слоя · ESRI — улицы");waitText("Убрать");
   runOnMainSync(()->{
    android.view.View menu=activeDialogRoot();
    for(String label:Arrays.asList("Детали","Убрать","Переместить вверх","Непрозрачность","Отмена")){
     ArrayList<android.view.View> matches=new ArrayList<>();
     menu.findViewsWithText(matches,label,android.view.View.FIND_VIEWS_WITH_TEXT);
     boolean icon=false;
     for(android.view.View view:matches){
      if(view instanceof android.widget.TextView){
       android.widget.TextView text=(android.widget.TextView)view;
       if(label.equalsIgnoreCase(text.getText().toString())&&text.getCompoundDrawables()[0]!=null)icon=true;
      }
     }
     check(icon,"layer menu label has its own icon: "+label);
    }
   });
   mapEvidence("onscreen-layer-menu","after","ESRI — улицы","selected layer menu is above the map panel");
   click("Отмена");waitText("Карты на экране");
   check(Arrays.equals(original,layers.encoded(layers.f(layers.stored(id),"composition"))),
     "closing the layer menu leaves the exact stack intact");

   String opacityTitle="Непрозрачность · ESRI — улицы";
   clickDescription("Меню слоя · ESRI — улицы");click("Непрозрачность");waitText(opacityTitle);
   android.widget.SeekBar preview=layers.seek((android.view.View)editorField("layersPanel"));
   check(preview!=null&&baseline==map()&&baseline.getWidth()==fullWidth&&!visibleText("Карты на экране"),
     "opacity uses the full width under the same map");
   layers.pixel(Color.BLUE);
   runOnMainSync(()->preview.setProgress(37));waitText("37 %");
   int[] previewPixel={0};
   runOnMainSync(()->{
    Bitmap bitmap=Bitmap.createBitmap(baseline.getWidth(),baseline.getHeight(),Bitmap.Config.ARGB_8888);
    baseline.draw(new Canvas(bitmap));
    previewPixel[0]=bitmap.getPixel(35,45);
    bitmap.recycle();
   });
   check(previewPixel[0]!=Color.BLUE&&Arrays.equals(original,layers.encoded(layers.f(layers.stored(id),"composition"))),
     "moving the slider changes the raster preview without saving the draft");
   mapEvidence("onscreen-layer-opacity","after",opacityTitle,"opacity draft is shown below the full-width map");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("Карты на экране");
   check(Arrays.equals(original,layers.encoded(layers.f(layers.stored(id),"composition"))),
     "Back returns to the cards without applying the opacity draft");
   layers.pixel(Color.BLUE);

   clickDescription(opacityTitle);waitText(opacityTitle);
   android.widget.SeekBar apply=layers.seek((android.view.View)editorField("layersPanel"));
   runOnMainSync(()->apply.setProgress(37));
   clickDescription("Применить непрозрачность");waitText("37 % непрозрачн.");
   List adjusted=(List)layers.f(layers.f(layers.stored(id),"composition"),"layers");
   check(Integer.valueOf(37).equals(layers.f(adjusted.get(1),"opacity")),"confirmation saves the selected opacity");
   clickDescription(opacityTitle);waitText(opacityTitle);
   android.widget.SeekBar restore=layers.seek((android.view.View)editorField("layersPanel"));
   runOnMainSync(()->restore.setProgress(100));
   clickDescription("Применить непрозрачность");waitText("Карты на экране");
   check(Arrays.equals(original,layers.encoded(layers.f(layers.stored(id),"composition"))),
     "restoring opacity restores the original composition bytes");

   clickDescription("Скрыть слой · "+placesName);
   Object hidden=((List)layers.f(layers.f(layers.stored(id),"composition"),"layers")).get(2);
   check(Boolean.FALSE.equals(layers.f(hidden,"visible")),"eye hides the selected layer in the composition");
   mapEvidence("onscreen-layer-hidden","after",placesName,"layer card retains its position with a crossed eye");
   clickDescription("Показать слой · "+placesName);
   check(Arrays.equals(original,layers.encoded(layers.f(layers.stored(id),"composition"))),
     "restoring visibility restores the original stack bytes");

   click("ESRI — улицы");click("Переместить вверх");waitText("Карты на экране");
   List reordered=(List)layers.f(layers.f(layers.stored(id),"composition"),"layers");
   check(layers.f(street,"id").equals(layers.f(reordered.get(2),"id")),"Move up places a layer above its immediate neighbour");
   click(placesName);click("Переместить вверх");waitText("Карты на экране");
   check(Arrays.equals(original,layers.encoded(layers.f(layers.stored(id),"composition"))),
     "moving the other layer up restores the original order");

   click("ESRI — улицы");click("Убрать");waitText("Базовая карта");
   Object saved=layers.f(layers.stored(id),"composition");
   List remaining=(List)layers.f(saved,"layers");
   check(remaining.size()==2&&layers.f(half,"id").equals(layers.f(remaining.get(0),"id"))
     &&Integer.valueOf(50).equals(layers.f(remaining.get(0),"opacity")),"remove keeps the base id and opacity");
   check(!visibleText("ESRI — улицы"),"removed card disappears from the open panel");
   check(Arrays.equals(viewport,(double[])call(map(),"viewport",new Class[]{})),"removing a layer preserves the camera");
   layers.cacheRetained(source,Color.BLUE);
   check(Arrays.equals(projectBefore,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
     "removing a layer leaves KML bytes intact");
   mapEvidence("onscreen-layer-removed","after","Убрать","remaining base card and map after removal");

   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   check(!visibleText("Карты на экране")&&((android.view.View)map()).getHeight()==fullHeight
     &&((android.view.View)map()).getWidth()==fullWidth
     &&Arrays.equals(viewport,(double[])call(map(),"viewport",new Class[]{})),
     "Back closes only the panel and keeps the map position");
   clickDescription("Карты");click("Карты на экране");
   clickDescription("Закрыть панель карт");stableMainMap();
   check(!visibleText("Карты на экране"),"the close control also returns to the map");
   mapEvidence("onscreen-layer-return","after","Закрыть панель карт","normal map controls restored");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){
    call(store,"remove",new Class[]{long.class},id);
    staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);
   }
   call(store,"close",new Class[]{});
   if(hadNetwork)online.edit().putBoolean("network",network).commit();
   else online.edit().remove("network").commit();
   context.getSharedPreferences("workspace-session",0).edit().putLong("last_project",previous).commit();
  }
 }
 void mapTargetMenu()throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  SharedPreferences prefs=context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0);
  long id=-1;
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)
       ("<kml xmlns='http://www.opengis.net/kml/2.2'><Document>"
         +"<Folder id='center_qa_folder'><name>QA_MARK_FOLDER</name></Folder>"
         +"</Document></kml>").getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MAP_TARGET_MENU");
   File rawDem=File.createTempFile("center-qa-",".hgt",context.getCacheDir());
   try{
    byte[] row=new byte[1201*2];
    for(int col=0;col<1201;col++){
     int elevation=100+col;
     row[col*2]=(byte)(elevation>>>8);row[col*2+1]=(byte)elevation;
    }
    try(FileOutputStream file=new FileOutputStream(rawDem)){
     for(int line=0;line<1201;line++)file.write(row);
    }
    File ownedDem=(File)staticCall("DemActivity","file",new Class[]{Context.class,long.class},context,id);
    staticCall("HgtRaster","prepare",new Class[]{File.class,String.class,File.class,long.class},
      rawDem,"N00E000.hgt",ownedDem,id);
   }finally{rawDem.delete();}
   prefs.edit().putBoolean("long_press_map_only",false).commit();
   Activity owner=new MapLayersChecks(this).main(id);
   android.view.View surface=stableMainMap();
   setViewport(.5,.5,4);
   double[] before=(double[])call(surface,"viewport",new Class[]{});
   String targetKey="target_"+id+"_lat";
   int[] position=new int[2];
   runOnMainSync(()->surface.getLocationOnScreen(position));
   float x=position[0]+surface.getWidth()*.7f,y=position[1]+surface.getHeight()*.6f;
   long started=android.os.SystemClock.uptimeMillis();
   android.view.MotionEvent down=android.view.MotionEvent.obtain(started,started,
       android.view.MotionEvent.ACTION_DOWN,x,y,0);
   down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
   try{check(getUiAutomation().injectInputEvent(down,true),"long press begins on the map");}
   finally{down.recycle();}
   Thread.sleep(android.view.ViewConfiguration.getLongPressTimeout()+200);
   android.view.MotionEvent up=android.view.MotionEvent.obtain(started,android.os.SystemClock.uptimeMillis(),
       android.view.MotionEvent.ACTION_UP,x,y,0);
   up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
   try{check(getUiAutomation().injectInputEvent(up,true),"long press is released");}
   finally{up.recycle();}
   check("Задать цель".contentEquals(waitText("Задать цель").getText()),"target action matches the reference caption");
   mapEvidence("map-target-menu","after","Долгое нажатие","target action in map context menu");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   check(stableMainMap()==surface&&activity==owner&&!prefs.contains(targetKey),
       "Back returns to the same map without creating a target");
   check(Arrays.equals(before,(double[])call(surface,"viewport",new Class[]{})),"Back preserves the viewport");
   mapEvidence("map-target-return","after","Назад","map restored without a target");

   float reticleOffset=18*context.getResources().getDisplayMetrics().density;
   tapLocal(surface.getWidth()/2f+reticleOffset,surface.getHeight()/2f);
   waitText("Новая метка…");
   check(!prefs.contains(targetKey),"the larger touch area opens the center menu without creating a target");
   Field popupField=owner.getClass().getDeclaredField("popup");popupField.setAccessible(true);
   android.widget.PopupWindow centerPopup=(android.widget.PopupWindow)popupField.get(owner);
   int[] menuBounds=new int[4];
   runOnMainSync(()->{
    android.view.View content=centerPopup.getContentView();
    content.getLocationOnScreen(menuBounds);
    menuBounds[2]=content.getWidth();menuBounds[3]=content.getHeight();
    surface.getLocationOnScreen(position);
    for(String label:Arrays.asList("Задать цель","Новая метка…","Инструменты…")){
     ArrayList<android.view.View> matches=new ArrayList<>();
     content.findViewsWithText(matches,label,android.view.View.FIND_VIEWS_WITH_TEXT);
     check(matches.size()==1&&matches.get(0) instanceof TextView
       &&((TextView)matches.get(0)).getCompoundDrawables()[0]!=null,"center action has its reference icon: "+label);
    }
   });
   check(Math.abs(menuBounds[0]+menuBounds[2]/2f-position[0]-surface.getWidth()/2f)<=1
       &&menuBounds[1]+menuBounds[3]<position[1]+surface.getHeight()/2f,
       "short tap opens a popup centered immediately above the reticle");
   mapEvidence("map-center-menu","after","Короткое нажатие","centered popup opened without applying an action");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   check(stableMainMap()==surface&&!prefs.contains(targetKey),"Back closes the center menu without setting a target");

   tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
   click("Новая метка…");waitText("ЛОКАЛЬНЫЕ МЕТКИ");
   check(findDescription(getUiAutomation().getRootInActiveWindow(),"Путевая точка")!=null,
     "new mark opens a list of mark types");
   mapEvidence("map-center-new-mark","after","Новая метка…","chooser opened above the unchanged map");
   clickDescription("Путевая точка");waitText("Координаты центра экрана");
   check(waitText("Необязательно")!=null&&waitText("Unsorted placemarks")!=null,
     "point form shows the optional name and original default destination");
   mapEvidence("map-center-point","after","Путевая точка","point form at the selected center");
   click("Отмена");stableMainMap();
   Object saved=call(store,"load",new Class[]{long.class},id);
   check(((List)call(saved,"features",new Class[]{boolean.class},false)).isEmpty(),
       "cancelling new point keeps the project empty");
   byte[] original=(byte[])call(saved,"xml",new Class[]{});

   String[] captions={"Путь","Область"};
   String[] geometry={"LineString","Polygon"};
   for(int i=0;i<captions.length;i++){
    tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
    click("Новая метка…");clickCenterCreationCommand(captions[i]);
    waitText("Unsorted placemarks");click("OK");waitText("В центре");
    check(geometry[i].equals(call(surface,"drawingType",new Class[]{})),"the selected mark starts the correct draft");
    List<double[]> points=(List<double[]>)call(surface,"drawingPoints",new Class[]{});
    check(points.isEmpty(),"entering the drawing tool does not fix a vertex before the first action");
    click("В центре");
    points=(List<double[]>)call(surface,"drawingPoints",new Class[]{});
    check(points.size()==1&&Arrays.equals(points.get(0),new double[]{0,0,0}),
      "the first vertex comes from the explicit center action");
    sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);click("Отменить рисунок");
    check(stableMainMap()==surface&&call(surface,"drawingType",new Class[]{})==null,
      "cancelling the draft returns to the same map");
   }

   tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
   click("Инструменты…");waitText("Инструменты");
   mapEvidence("map-center-tools","after","Инструменты…","separate tools chooser");
   clickDescription("Поиск на карте");waitText("Найти");click("Отмена");
   check(stableMainMap()==surface,"cancelling search returns to the same map");

   setViewport(.5,.5,14);
   tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
   click("Инструменты…");clickDescription("Измерение");waitText("Измерение 1");
   check(waitText("1 точ.").getText().toString().contains("0"),"measurement starts with one fixed point and zero distance");
   setViewport(.50002,.49999,14);
   check(visibleText("1 точ."),"moving the reticle updates the preview without adding a fixed point");
   mapEvidence("map-center-measure-preview","after","Сдвиг карты","live segment from the first point to the reticle");
   click("ПОЗИЦИЯ");
   check(!waitText("2 точ.").getText().toString().contains("0,0 м"),"position fixes the new point and updates total distance");
   mapEvidence("map-center-measure-fixed","after","ПОЗИЦИЯ","two fixed points and total distance");
   click("УДАЛИТЬ");waitText("1 точ.");
   double[] measuredViewport=(double[])call(surface,"viewport",new Class[]{});
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   check(stableMainMap()==surface&&!visibleText("Измерение 1")
       &&Arrays.equals(measuredViewport,(double[])call(surface,"viewport",new Class[]{})),
     "Back closes measurement and keeps the current viewport");
   check(Arrays.equals(original,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
       "cancelling mark and measurement modes preserves the original project bytes");
   setViewport(before[0],before[1],before[2]);

   tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
   click("Задать цель");waitText("До цели от центра");
   check(prefs.contains(targetKey)&&Double.longBitsToDouble(prefs.getLong(targetKey,-1))==0,
       "choosing the target action uses the center coordinates");
   waitText("Азимут до цели: —");
   String initialDistance=waitText("До цели от центра").getText().toString().split("\n")[0];
   long drag=android.os.SystemClock.uptimeMillis();
   float startX=position[0]+surface.getWidth()*.45f,endX=position[0]+surface.getWidth()*.75f;
   float dragY=position[1]+surface.getHeight()*.6f;
   sendPointerSync(android.view.MotionEvent.obtain(drag,drag,0,startX,dragY,0));
   sendPointerSync(android.view.MotionEvent.obtain(drag,drag+80,2,endX,dragY,0));
   sendPointerSync(android.view.MotionEvent.obtain(drag,drag+120,1,endX,dragY,0));
   waitText("Азимут до цели: 90.0°");
   double[] shifted=(double[])call(surface,"viewport",new Class[]{});
   check(shifted[0]<before[0]&&shifted[1]==before[1]&&prefs.getLong(targetKey,-1)==0
       &&!waitText("До цели от центра").getText().toString().startsWith(initialDistance),
     "swipe moves the center west and updates distance and east bearing without moving the target");
   double shiftedLon=(Double)staticCall("MapMath","lon",new Class[]{double.class},shifted[0]);
   Object overlap=codec.getMethod("parse",byte[].class).invoke(null,(Object)
     ("<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Placemark><name>QA_OVERLAP</name>"
       +"<Point><coordinates>"+shiftedLon+",0</coordinates></Point></Placemark></Document></kml>").getBytes("UTF-8"));
   List<?> overlaid=(List<?>)call(overlap,"features",new Class[]{boolean.class},false);
   Method showFeatures=surface.getClass().getDeclaredMethod("showFeatures",List.class);showFeatures.setAccessible(true);
   runOnMainSync(()->{
    try{showFeatures.invoke(surface,overlaid);}
    catch(Exception failure){throw new AssertionError(failure);}
   });
   tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
   waitText("Убрать цель");waitText("Новая метка…");
   check(findDescription(getUiAutomation().getRootInActiveWindow(),"Центрировать")!=null
       &&findDescription(getUiAutomation().getRootInActiveWindow(),"Задать цель")!=null,
     "active target keeps the reticle menu accessible above a marker with both target shortcuts");
   mapEvidence("map-active-target-menu","after","Короткое нажатие","remove target, center, retarget and new mark");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   check(stableMainMap()==surface&&prefs.contains(targetKey)
       &&Arrays.equals(shifted,(double[])call(surface,"viewport",new Class[]{})),
     "dismissing the reticle menu keeps the active target and viewport");
   tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);clickDescription("Центрировать");
   waitText("Азимут до цели: —");
   check(Arrays.equals(before,(double[])call(surface,"viewport",new Class[]{})),"centering returns to the target at the same zoom");
   setViewport(shifted[0],shifted[1],shifted[2]);
   tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);clickDescription("Задать цель");
   waitText("Азимут до цели: —");
   String targetLonKey="target_"+id+"_lon";
   check(Math.abs(Double.longBitsToDouble(prefs.getLong(targetLonKey,0))-shiftedLon)<1e-8,
     "active target can be moved to the current center from its shortcut");
   tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
   waitText("Убрать цель");
   check(findDescription(getUiAutomation().getRootInActiveWindow(),"Центрировать")==null,
     "center shortcut is absent when the target is already at the reticle");
   click("Убрать цель");stableMainMap();
   Field drawnTarget=surface.getClass().getDeclaredField("localTarget");drawnTarget.setAccessible(true);
   check(!prefs.contains(targetKey)&&!prefs.contains(targetLonKey)&&drawnTarget.get(surface)==null
       &&!visibleText("До цели от центра")&&Arrays.equals(shifted,(double[])call(surface,"viewport",new Class[]{})),
     "remove target clears the line and status and preserves the viewport");
   runOnMainSync(()->{
    try{showFeatures.invoke(surface,Collections.emptyList());}
    catch(Exception failure){throw new AssertionError(failure);}
   });
   setViewport(before[0],before[1],before[2]);

   clickDescription("Меню");waitText("Скрыть кнопки меню");
   android.widget.PopupWindow mainPopup=(android.widget.PopupWindow)popupField.get(owner);
   Field dockField=owner.getClass().getDeclaredField("mapDock");dockField.setAccessible(true);
   android.view.View dock=(android.view.View)dockField.get(owner);
   int[] dockPosition=new int[2];
   runOnMainSync(()->{
    dock.getLocationOnScreen(dockPosition);
    mainPopup.getContentView().getLocationOnScreen(menuBounds);
    menuBounds[3]=mainPopup.getContentView().getHeight();
   });
   check(menuBounds[1]+menuBounds[3]<=dockPosition[1],"lower left menu remains above the dock");
   mapEvidence("map-main-entry","after","Меню","lower left entry opens the main menu above the dock");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();

   clickDescription("Карты");click("Карты на экране");waitText("Карты на экране");
   mapEvidence("map-layer-entry","after","Карты на экране","map opens its lower layer panel");
   clickDescription("Закрыть панель карт");
   stableMainMap();
   check(Arrays.equals(before,(double[])call(map(),"viewport",new Class[]{})),
       "returning from the layer manager preserves the map viewport");

   setViewport(.52,.5,14);
   android.view.View updatedSurface=stableMainMap();
   tapLocal(updatedSurface.getWidth()/2f,updatedSurface.getHeight()/2f);
   click("Новая метка…");clickDescription("Путевая точка");waitText("Координаты центра экрана");
   clickDescription("Папка меток");click("QA_MARK_FOLDER");
   click("OK");updatedSurface=waitMapFeatureCount(1);
   Object withPoint=call(store,"load",new Class[]{long.class},id);
   org.w3c.dom.Element folder=element(withPoint,"center_qa_folder");
   org.w3c.dom.Element point=directElement(folder,"Placemark");
   check(point!=null&&"Путевая точка".equals(directElement(point,"name").getTextContent()),
      "the optional name works and the point is saved in the selected folder");
   String[] actual=directElement(directElement(point,"Point"),"coordinates").getTextContent().split(",");
   check(Math.abs(Double.parseDouble(actual[0])-7.2)<1e-8&&Double.parseDouble(actual[1])==0,
      "waypoint is stored at the reticle, with longitude and latitude intact");
   waypointCardFlow(updatedSurface,store,id,withPoint);

   setViewport(.5,.5,14);
   tapLocal(updatedSurface.getWidth()/2f,updatedSurface.getHeight()/2f);
   click("Новая метка…");clickDescription("Маршрут");waitText("Unsorted placemarks");
   mapEvidence("map-center-route-form","after","Маршрут","optional name and destination before route drawing");
   inputs("QA_CENTER_ROUTE");click("OK");
   waitText("Управление метками · QA_CENTER_ROUTE");waitText("1 точ.");
   AccessibilityNodeInfo finish=findDescription(getUiAutomation().getRootInActiveWindow(),"Сохранить и закрыть");
   check(finish!=null&&!finish.isEnabled(),"one point is insufficient to save a route");
   setViewport(.50003,.49999,14);click("ПУТЕВАЯ ТОЧКА");waitText("2 точ.");
   mapEvidence("map-center-route-draft","after","ПУТЕВАЯ ТОЧКА","route with two explicit positions");
   clickDescription("Сохранить и закрыть");updatedSurface=waitMapFeatureCount(2);
   Object withRoute=call(store,"load",new Class[]{long.class},id);
   String savedRoute=new String((byte[])call(withRoute,"xml",new Class[]{}),"UTF-8");
   check(savedRoute.contains("QA_CENTER_ROUTE")&&savedRoute.contains("rk-exchange-gpx-kind")
     &&savedRoute.contains("<value>rte</value>"),"route is saved as a KML line with its route kind");
   check(!visibleText("Управление метками"),"route completion restores normal map controls");

   setViewport(.5002,.4998,14);
   tapLocal(updatedSurface.getWidth()/2f,updatedSurface.getHeight()/2f);
   click("Инструменты…");clickDescription("Измерение");waitText("Измерение 1");
   setViewport(.50023,.49978,14);click("ПОЗИЦИЯ");waitText("2 точ.");
   clickDescription("Сохранить и закрыть");waitMapFeatureCount(3);
   Object withMeasure=call(store,"load",new Class[]{long.class},id);
   String xml=new String((byte[])call(withMeasure,"xml",new Class[]{}),"UTF-8");
   check(xml.contains("Измерение 1")&&xml.contains("rk-measurement"),
     "finishing measurement leaves an identifiable local object");
   check(!visibleText("ПОЗИЦИЯ"),"measurement completion exits the editing panel");
   mapEvidence("map-center-measure-saved","after","Сохранить и закрыть","saved measurement on the normal map");

   setViewport(.5005,.4996,14);
   updatedSurface=stableMainMap();
   tapLocal(updatedSurface.getWidth()/2f,updatedSurface.getHeight()/2f);
   click("Инструменты…");clickDescription("Уклон");waitText("Уклон 1");
   setViewport(.50055,.4996,14);
   mapEvidence("map-center-slope-preview","after","Сдвиг карты","slope preview in the synthetic local DEM");
   click("ПОЗИЦИЯ");waitText("2 точ.");
   clickDescription("Сохранить и закрыть");waitMapFeatureCount(4);
   Object withSlope=call(store,"load",new Class[]{long.class},id);
   List<?> records=(List<?>)call(withSlope,"features",new Class[]{boolean.class},false);
   org.w3c.dom.Element slope=null;
   for(Object record:records)if("Уклон 1".equals(record.getClass().getField("name").get(record))){
    slope=(org.w3c.dom.Element)record.getClass().getField("element").get(record);
   }
   check(slope!=null&&directElement(slope,"ExtendedData").getTextContent().contains("1"),
     "slope is saved as a local line object");
   String[] slopePoints=directElement(directElement(slope,"LineString"),"coordinates")
     .getTextContent().trim().split("\\s+");
   check(slopePoints.length==2
      &&Math.abs(Double.parseDouble(slopePoints[0].split(",")[2])-316)<.1
      &&Math.abs(Double.parseDouble(slopePoints[1].split(",")[2])-337.6)<.1,
     "slope vertices preserve the interpolated endpoint heights of the local DEM");
   centerShortcuts(store,id);
   centerPointSets(store,id);
   centerAdditionalMarks(store,id);
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   call(store,"close",new Class[]{});
  }
  waypointExportFlow();
 }

 private void waypointExportFlow()throws Exception{
  waypointExportFlow(false);
 }

 private void waypointExportFlow(boolean fromKmz)throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  long id=-1;
  try{
   String kml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document>"
     +"<Style id='chosen'><IconStyle><color>ff00ccff</color><Icon><href>icons/point.svg</href></Icon></IconStyle></Style>"
     +"<Folder><name>QA_EXPORT_FOLDER</name><Placemark><name>QA_EXPORT_POINT</name><description>Выбранная метка</description>"
     +"<styleUrl>#chosen</styleUrl><ExtendedData><Data name='createdAt'><value>2026-01-02T03:04:05+03:00</value>"
     +"</Data></ExtendedData><Point><coordinates>7.2,0,148</coordinates></Point></Placemark></Folder>"
     +"<Placemark><name>QA_OTHER_POINT</name><Point><coordinates>10,0</coordinates></Point></Placemark>"
     +"<Placemark><name>QA_PLAIN_POINT</name><Point><coordinates>11,0,50</coordinates></Point></Placemark></Document></kml>";
   Object document=codec.getMethod("parse",byte[].class).invoke(null,(Object)kml.getBytes("UTF-8"));
   byte[] icon="<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16'><circle cx='8' cy='8' r='7'/></svg>".getBytes("UTF-8");
   byte[] attachment="Содержимое вложения".getBytes("UTF-8");
   Map<String,byte[]> assets=(Map<String,byte[]>)codec.getField("assets").get(document);
   assets.put("icons/point.svg",icon);
   Object item=staticCall("MediaLinks","add",new Class[]{codec,Element.class,String.class,String.class,byte[].class},
     document,centerMarkElement(document,"QA_EXPORT_POINT"),"Заметка.txt","text/plain",attachment);
   String href=(String)item.getClass().getField("href").get(item);
   staticCall("MediaLinks","add",new Class[]{codec,Element.class,String.class,String.class,byte[].class},
     document,centerMarkElement(document,"QA_OTHER_POINT"),"Другой.txt","text/plain",new byte[]{9});
   id=(Long)call(store,"insert",new Class[]{codec,String.class},document,"QA_WAYPOINT_EXPORT");
   if(fromKmz){
    Object reopened=localKmzWriteBack(document,id,icon,href,attachment);
    call(store,"remove",new Class[]{long.class},id);
    id=(Long)call(store,"insert",new Class[]{codec,String.class},reopened,"QA_UPDATED_KMZ");
   }
   byte[] original=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});
   Activity owner=fromKmz?startKmzFixtureMap(id):new MapLayersChecks(this).main(id);
   View surface=stableMainMap();
   float offset=72*context.getResources().getDisplayMetrics().density;
   setViewport(.52-offset/(256.0*(1<<14)),.5,14);
   double[] viewport=(double[])call(surface,"viewport",new Class[]{});
   float x=surface.getWidth()/2f+offset,y=surface.getHeight()/2f;
   tapLocal(x,y);clickDescription("Открыть карточку · QA_EXPORT_POINT");
   if(fromKmz){
    expandWaypointCard(surface);
    waitText("02.01.2026 03:04:05");
    mapEvidence("waypoint-kmz-card","after","Предпросмотр карты","the edited KMZ point opens its card and shows the saved time");
   }
   clickDescription("Экспортировать как…");
   waitText("KML файл.");waitText("KMZ файл.");
   mapEvidence("waypoint-export-formats","after","Экспортировать как…","local waypoint export formats");
   click("Отмена");stableMainMap();

   tapLocal(x,y);clickDescription("Открыть карточку · QA_EXPORT_POINT");clickDescription("Экспортировать как…");
   click("KML файл.");waitText("Выберите KMZ");click("Закрыть");stableMainMap();
   Uri target=LifecycleFixtureProvider.KMZ;
   IntentFilter action=new IntentFilter(Intent.ACTION_CREATE_DOCUMENT);
   action.addCategory(Intent.CATEGORY_OPENABLE);
   action.addDataType("application/vnd.google-earth.kmz");
   ActivityMonitor save=addMonitor(action,new ActivityResult(Activity.RESULT_OK,new Intent().setData(target)),true);
   try{
    tapLocal(x,y);clickDescription("Открыть карточку · QA_EXPORT_POINT");clickDescription("Экспортировать как…");
    click("KMZ файл.");stableMainMap();
    check(save.getHits()==1,"saving the selected waypoint uses the local KMZ document picker");
   }finally{removeMonitor(save);}
   try(InputStream input=context.getContentResolver().openInputStream(target)){
    Object output=codec.getMethod("read",InputStream.class,boolean.class).invoke(null,input,true);
    check(((List<?>)call(output,"features",new Class[]{boolean.class},false)).size()==1,
      "the resulting KMZ contains exactly one point");
    Element point=centerMarkElement(output,"QA_EXPORT_POINT");
    check(point.getTextContent().contains("7.2,0,148")&&point.getTextContent().contains(fromKmz?"Описание после правки KMZ":"Выбранная метка")
        &&point.getTextContent().contains("2026-01-02T03:04:05+03:00")&&point.getTextContent().contains("#chosen"),
      "the KMZ retains the selected position, altitude, description, creation time and style reference");
    Element exportedRoot=(Element)call(output,"root",new Class[]{});
    check(exportedRoot.getTextContent().contains("ff00ccff")&&exportedRoot.getTextContent().contains("Заметка.txt"),
      "the KMZ retains the style and attachment name");
    Map<?,?> contents=(Map<?,?>)codec.getField("assets").get(output);
    check(contents.size()==2&&Arrays.equals(icon,(byte[])contents.get("icons/point.svg"))
      &&Arrays.equals(attachment,(byte[])contents.get(href)),
      "the archive includes the exact icon and attachment bytes and omits the other point's attachment");
   }
   check(Arrays.equals(original,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
    "export leaves the source project unchanged");
   check(Arrays.equals(viewport,(double[])call(map(),"viewport",new Class[]{})),"export returns to the original viewport");

   setViewport((11+180)/360.0-offset/(256.0*(1<<14)),.5,14);
   Uri plain=LifecycleFixtureProvider.KML;
   IntentFilter plainAction=new IntentFilter(Intent.ACTION_CREATE_DOCUMENT);
   plainAction.addCategory(Intent.CATEGORY_OPENABLE);
   plainAction.addDataType("application/vnd.google-earth.kml+xml");
   ActivityMonitor savePlain=addMonitor(plainAction,new ActivityResult(Activity.RESULT_OK,new Intent().setData(plain)),true);
   try{
    tapLocal(x,y);clickDescription("Открыть карточку · QA_PLAIN_POINT");
    clickDescription("Экспортировать как…");click("KML файл.");stableMainMap();
    check(savePlain.getHits()==1,"saving a waypoint without local assets uses the KML document picker");
   }finally{removeMonitor(savePlain);}
   try(InputStream input=context.getContentResolver().openInputStream(plain)){
    Object output=codec.getMethod("read",InputStream.class,boolean.class).invoke(null,input,false);
    check(((List<?>)call(output,"features",new Class[]{boolean.class},false)).size()==1
      &&centerMarkElement(output,"QA_PLAIN_POINT").getTextContent().contains("11,0,50"),
      "plain KML contains only the chosen unadorned waypoint");
   }
   setViewport(viewport[0],viewport[1],viewport[2]);
   if(fromKmz)return;
   Activity manager=openNativeFileManager();
   mapEvidence("native-file-manager","after","Работа в формате файлового менеджера","native manager with a separate KML/KMZ entry");
   ActivityMonitor explorer=addMonitor("org.rabochaya.projects.KmlExplorerActivity",null,false);
   try{
    click("KML/KMZ");check(waitForMonitorWithTimeout(explorer,15000)!=null,"KML/KMZ opens the separate embedded editor");
    sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("Проводник");
   }finally{removeMonitor(explorer);}
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   activity=owner;stableMainMap();
   check(manager.isFinishing()&&Arrays.equals(viewport,(double[])call(map(),"viewport",new Class[]{})),
    "Back from the native manager returns to the same map viewport");
  }finally{
   if(activity!=null){Activity owner=activity;runOnMainSync(owner::finish);}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }

 private Activity startKmzFixtureMap(long project)throws Exception{
  Context context=getTargetContext();
  String mapClass="org.rabochaya.projects.LocalMapActivity";
  ActivityMonitor opening=addMonitor(mapClass,null,false);
  try{
   context.startActivity(new Intent().setClassName(context.getPackageName(),mapClass)
     .putExtra("project",project).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   activity=waitForMonitorWithTimeout(opening,15000);
   check(activity!=null,"KMZ fixture opens its map activity");
  }finally{removeMonitor(opening);}
  stableMainMap(project,15000);
  return activity;
 }

 private Object localKmzWriteBack(Object document,long project,byte[] icon,String mediaPath,byte[] attachment)throws Exception{
  Context context=getTargetContext();
  String name="qa-roundtrip.kmz";
  Activity owner=startKmzFixtureMap(project);
  clickDescription("Метки");click("Метки на экране");waitText("Метки на экране");
  clickDescription("Локальные метки");waitText("Несортированные метки");
  File source=new File(context.getFilesDir(),"local-marks/Несортированные метки/"+name);
  Activity manager=null;
  try{
   byte[] xml=(byte[])call(document,"xml",new Class[]{});
   Method archiveWrite=owned("KmzArchive").getDeclaredMethod("write",codec,byte[].class,OutputStream.class);
   archiveWrite.setAccessible(true);
   try(OutputStream output=new FileOutputStream(source)){
    archiveWrite.invoke(null,document,xml,output);
   }
   byte[] original=hash(source);
   byte[] originalArchive=new byte[(int)source.length()];
   try(DataInputStream input=new DataInputStream(new FileInputStream(source))){input.readFully(originalArchive);}
   libraryRow("Несортированные метки",false);
   ActivityMonitor opening=addMonitor("org.rabochaya.projects.ObjectManagerActivity",null,false);
   try{libraryRow(name,true);clickDescription("Редактировать исходный KMZ");manager=waitForMonitorWithTimeout(opening,15000);}finally{removeMonitor(opening);}
   check(manager!=null,"local KMZ opens in the project editor with its original file attached");
   activity=manager;geometryReady();
   openManagerFolder("QA_EXPORT_FOLDER");
   click("QA_EXPORT_POINT");managerAction("Изменить описание");inputs("Описание после правки KMZ");click("Сохранить");geometryReady();
   check(Arrays.equals(original,hash(source)),"an edit changes the project while the KMZ remains byte-identical until explicit save");
   click("Сохранить в KMZ");waitText("Сохранить в исходный KMZ?");click("Отмена");
   check(Arrays.equals(original,hash(source)),"cancel leaves the original KMZ byte-identical");
   click("Сохранить в KMZ");click("Сохранить");waitText("KMZ сохранён");
   mapEvidence("local-kmz-saved","after","Сохранить в KMZ","existing KMZ saved from its linked editor");
   Object reopened;
   try(InputStream input=new FileInputStream(source)){
    reopened=codec.getMethod("read",InputStream.class,boolean.class).invoke(null,input,true);
   }
   Element point=centerMarkElement(reopened,"QA_EXPORT_POINT");
   check(point.getTextContent().contains("Описание после правки KMZ")&&point.getTextContent().contains("7.2,0,148")
       &&point.getTextContent().contains("2026-01-02T03:04:05+03:00")&&point.getTextContent().contains("#chosen"),
       "reopened original KMZ retains the edited description, point position, height, date and style reference");
   check("QA_EXPORT_FOLDER".equals(directElement((Element)point.getParentNode(),"name").getTextContent())
       &&((List<?>)call(reopened,"features",new Class[]{boolean.class},false)).size()==3,
       "save retains the original folder and other points");
   check(Arrays.equals(assets(reopened).get("icons/point.svg"),icon)
       &&Arrays.equals(assets(reopened).get(mediaPath),attachment),"reopened KMZ retains exact icon and attachment bytes");
   kmzProviderRollback(originalArchive,reopened);
   byte[] saved=hash(source);
   click("Сохранить в KMZ");click("Сохранить");waitText("KMZ сохранён");
   check(Arrays.equals(saved,hash(source)),"retry with the same project leaves the saved file byte-identical");
   // Simulate another editor replacing the original after this screen opened it.
   assets(document).put("changed-by-other-editor.txt",new byte[]{7,8,9});
   try(OutputStream output=new FileOutputStream(source)){
    archiveWrite.invoke(null,document,xml,output);
   }
   byte[] external=hash(source);
   click("Сохранить в KMZ");click("Сохранить");waitText("Исходный KMZ изменился.");
   check(Arrays.equals(external,hash(source)),"save refuses to overwrite an externally modified KMZ");
   click("Понятно");click("Закрыть");waitText(name);
   clickDescription("Закрыть локальные метки");activity=owner;stableMainMap();
   return reopened;
  }finally{
   source.delete();
   if(manager!=null){
    Activity opened=manager;
    runOnMainSync(opened::finish);
    Object store=storeClass.getConstructor(Context.class).newInstance(context);
    try{call(store,"remove",new Class[]{long.class},opened.getIntent().getLongExtra("project",-1));}
    finally{call(store,"close",new Class[]{});}
   }
   runOnMainSync(owner::finish);
  }
 }

 private void kmzProviderRollback(byte[] original,Object edited)throws Exception{
  Uri target=LifecycleFixtureProvider.KMZ_INTERRUPT;
  writeDeviceFixture(target,original);
  Class<?> storage=owned("LocalMarksStorage"),entry=owned("LocalMarksStorage$Entry");
  Constructor<?> constructor=storage.getDeclaredConstructor(Context.class);
  Method restore=storage.getDeclaredMethod("restore",String.class);
  Method open=storage.getDeclaredMethod("openKmz",entry);
  Method save=storage.getDeclaredMethod("saveKmz",entry,byte[].class,codec);
  constructor.setAccessible(true);restore.setAccessible(true);open.setAccessible(true);save.setAccessible(true);
  Object files=constructor.newInstance(getTargetContext()),document=restore.invoke(files,target.toString());
  Object snapshot=open.invoke(files,document);
  Field revision=snapshot.getClass().getDeclaredField("revision");revision.setAccessible(true);
  byte[] version=(byte[])revision.get(snapshot);
  try{
   save.invoke(files,document,version,edited);
   throw new AssertionError("The provider should have failed after truncating its document");
  }catch(InvocationTargetException failure){
   check(failure.getCause().getMessage().contains("Исходный файл сохранён"),"failed provider write reports successful rollback");
  }
  try(DataInputStream input=new DataInputStream(getTargetContext().getContentResolver().openInputStream(target))){
   byte[] restored=new byte[original.length];input.readFully(restored);
   check(Arrays.equals(restored,original)&&input.read()==-1,"rollback restores every byte of the original document");
  }
  save.invoke(files,document,version,edited);
  try(InputStream input=getTargetContext().getContentResolver().openInputStream(target)){
   Object saved=codec.getMethod("read",InputStream.class,boolean.class).invoke(null,input,true);
   check(centerMarkElement(saved,"QA_EXPORT_POINT").getTextContent().contains("Описание после правки KMZ"),
     "retry saves the edited KMZ through the same provider");
  }
 }

 private void clickCenterCreationCommand(String label)throws Exception{
  for(int step=0;step<5;step++){
   AccessibilityNodeInfo node=findDescription(getUiAutomation().getRootInActiveWindow(),label);
   if(node!=null&&node.isVisibleToUser())break;
   if(!scrollNode(getUiAutomation().getRootInActiveWindow(),AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))break;
   Thread.sleep(250);
  }
  clickDescription(label);
 }

 private void centerAdditionalMarks(Object store,long id)throws Exception{
  Object initial=call(store,"load",new Class[]{long.class},id);
  int count=((List<?>)call(initial,"features",new Class[]{boolean.class},false)).size();
  byte[] before=(byte[])call(initial,"xml",new Class[]{});
  setViewport(.65,.5,14);
  clickDescription("Метки");click("Новая метка");waitText("ЛОКАЛЬНЫЕ МЕТКИ");
  runOnMainSync(()->{
   View root=activeDialogRoot();
   int previous=Integer.MIN_VALUE;
   for(String label:new String[]{"Путевая точка","Фототочка","Аудиоточка","Набор точек","Маршрут","Путь","Область","Круг","Текст"}){
    ArrayList<View> rows=new ArrayList<>();
    root.findViewsWithText(rows,label,View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
    check(rows.size()==1,"creation item has a separate role: "+label);
    int[] position=new int[2];
    rows.get(0).getLocationOnScreen(position);
    check(position[1]>previous,"reference order for "+label);
    previous=position[1];
   }
  });
  mapEvidence("map-mark-types","after","Новая метка","ordered catalogue of the reference creation actions");
  clickCenterCreationCommand("Круг");
  waitText("Расстояние");waitText("100");
  inputs("0");click("OK");waitText("Расстояние");
  click("Отмена");
  check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
    "invalid and cancelled circles leave the project byte-identical");
  openCreationAtReticle("Круг");
  waitText("100");inputs("0.1");
  clickDescription("Единица расстояния");click("км");
  clickDescription("Папка меток");click("QA_MARK_FOLDER");
  mapEvidence("map-mark-circle","after","Круг","distance, explicit unit, and destination");
  click("OK");waitMapFeatureCount(++count);
  Object withCircle=call(store,"load",new Class[]{long.class},id);
  Element circle=centerMarkElement(withCircle,"0.1 км");
  check("center_qa_folder".equals(((Element)circle.getParentNode()).getAttribute("id")),
    "circle is saved in the selected folder");
  Element container=directElement(directElement(circle,"Polygon"),"outerBoundaryIs");
  String[] ring=directElement(directElement(container,"LinearRing"),"coordinates").getTextContent().split("\\s+");
  check(ring.length==64&&ring[0].equals(ring[ring.length-1]),"100 m circle has 63 geodesic vertices and a closed KML ring");
  String[] north=ring[0].split(",");
  check(Math.abs(Double.parseDouble(north[0])-54)<1e-8
    &&Math.abs(Double.parseDouble(north[1])-.000904369477)<1e-9,"circle starts 100 m north on WGS 84");
  setViewport(.66,.5,14);openCreationAtReticle("Круг");
  waitText("0.1");waitText("км");click("Отмена");

  openCreationAtReticle("Текст");
  waitText("Координаты центра экрана");
  click("OK");waitText("Координаты центра экрана");
  inputs("QA_CENTER_TEXT");
  mapEvidence("map-mark-text","after","Текст","text and position before local recording");
  click("OK");waitMapFeatureCount(++count);
  Object withText=call(store,"load",new Class[]{long.class},id);
  Element text=centerMarkElement(withText,"QA_CENTER_TEXT");
  check(directElement(text,"Point")!=null&&"0".equals(directElement(
    directElement(directElement(text,"Style"),"IconStyle"),"scale").getTextContent()),
    "text is a georeferenced label with a hidden point glyph");

  String audioAction=android.provider.MediaStore.Audio.Media.RECORD_SOUND_ACTION;
  setViewport(.67,.5,14);
  ActivityMonitor cancel=addMonitor(new IntentFilter(audioAction),new ActivityResult(Activity.RESULT_CANCELED,null),true);
  try{
   openCreationAtReticle("Аудиоточка");
   check(cancel.getHits()==1,"audio point starts the system recording action");
  }finally{removeMonitor(cancel);}
  waitMapFeatureCount(count);
  Intent recording=new Intent().setData(LifecycleFixtureProvider.AUDIO).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  ActivityMonitor record=addMonitor(new IntentFilter(audioAction),new ActivityResult(Activity.RESULT_OK,recording),true);
  try{
   openCreationAtReticle("Аудиоточка");
   check(record.getHits()==1,"returning a recording creates the local audio point");
  }finally{removeMonitor(record);}
  waitMapFeatureCount(++count);
  Object withAudio=call(store,"load",new Class[]{long.class},id);
  Element audio=centerMarkElement(withAudio,"Аудиоточка");
  byte[] audioBytes=null;
  for(Map.Entry<String,byte[]> entry:assets(withAudio).entrySet())if(entry.getKey().endsWith(".wav"))audioBytes=entry.getValue();
  check(directElement(audio,"Point")!=null&&Arrays.equals(audioBytes,LifecycleFixtureProvider.audioBytes()),
    "the recorder payload is saved byte for byte with the point");
  mapEvidence("map-mark-audio","after","Аудиоточка","audio point recorded in the local project");

  for(String kind:new String[]{"Путь","Область"}){
   boolean area="Область".equals(kind);
   String name=area?"QA_CENTER_AREA":"QA_CENTER_PATH";
   setViewport(area?.69:.68,.5,14);
   openCreationAtReticle(kind);
   waitText("Unsorted placemarks");inputs(name);
   clickDescription("Папка меток");click("QA_MARK_FOLDER");click("OK");
   click("В центре");
   setViewport(area?.6902:.6802,.4999,14);click("В центре");
   if(area){setViewport(.6902,.4998,14);click("В центре");}
   click("Сохранить и закрыть");waitMapFeatureCount(++count);
   Object withShape=call(store,"load",new Class[]{long.class},id);
   Element shape=centerMarkElement(withShape,name);
   check(directElement(shape,area?"Polygon":"LineString")!=null
     &&"center_qa_folder".equals(((Element)shape.getParentNode()).getAttribute("id")),
     "named geometry keeps the selected type and folder");
  }
 }

 private Element centerMarkElement(Object document,String name)throws Exception{
  for(Object feature:(List<?>)call(document,"features",new Class[]{boolean.class},false)){
   if(name.equals(feature.getClass().getField("name").get(feature)))
    return (Element)feature.getClass().getField("element").get(feature);
  }
  throw new AssertionError("Missing saved mark "+name);
 }

 private void openCreationAtReticle(String kind)throws Exception{
  View surface=stableMainMap();
  tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
  click("Новая метка…");clickCenterCreationCommand(kind);
 }
 private void expandWaypointCard(View surface)throws Exception{
  if(surface.getWidth()<=surface.getHeight())return;
  check(awaitDescription("Предпросмотр карты"),"the compact point sheet has a map preview");
  View compact=activeDialogRoot();
  int compactHeight=compact.getHeight();
  check(compactHeight<surface.getHeight()*3/4,"the point sheet starts below the map centre in a wide window");
  mapEvidence("waypoint-compact-card","after","Открыть карточку","compact card leaves the upper map visible");
  Rect preview=new Rect();
  findDescription(getUiAutomation().getRootInActiveWindow(),"Предпросмотр карты").getBoundsInScreen(preview);
  int travel=Math.round(36*getTargetContext().getResources().getDisplayMetrics().density);
  String command="input swipe "+preview.centerX()+" "+preview.centerY()+" "
    +preview.centerX()+" "+(preview.centerY()-travel)+" 250";
  try(InputStream result=new ParcelFileDescriptor.AutoCloseInputStream(getUiAutomation().executeShellCommand(command))){
   while(result.read()!=-1){ /* Wait for the injected gesture to finish. */ }
  }
  long end=SystemClock.uptimeMillis()+5000;
  while(compact.getHeight()<=compactHeight&&SystemClock.uptimeMillis()<end)Thread.sleep(100);
  check(compact.getHeight()>surface.getHeight()*3/4,"an upward gesture expands the point sheet");
 }

 private void waypointCardFlow(View surface,Object store,long id,Object document)throws Exception{
  String callout="Открыть карточку · Путевая точка";
  float offset=72*getTargetContext().getResources().getDisplayMetrics().density;
  float markerX=surface.getWidth()/2f+offset,markerY=surface.getHeight()/2f;
  setViewport(.52-offset/(256.0*(1<<14)),.5,14);
  double[] viewport=(double[])call(surface,"viewport",new Class[]{});
  tapLocal(markerX,markerY);
  check(awaitDescription(callout)&&!visibleText("МЕСТОПОЛОЖЕНИЕ"),
    "first tap selects the point and opens only its callout");
  int[] origin=new int[2];
  runOnMainSync(()->surface.getLocationOnScreen(origin));
  Rect bounds=new Rect();
  findDescription(getUiAutomation().getRootInActiveWindow(),callout).getBoundsInScreen(bounds);
  check(bounds.bottom<origin[1]+markerY&&Math.abs(bounds.exactCenterX()-origin[0]-markerX)<2,
    "the callout is anchored over the selected point");
  mapEvidence("map-point-callout","after","Путевая точка","first tap shows the anchored callout");
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  check(stableMainMap()==surface&&findDescription(getUiAutomation().getRootInActiveWindow(),callout)==null,
    "Back closes the callout on the same map");

  tapLocal(markerX,markerY);
  clickDescription(callout);
  expandWaypointCard(surface);
  waitText("МЕСТОПОЛОЖЕНИЕ");
  check(awaitDescription("Изменить свойства")&&awaitDescription("Детали"),
    "the expanded card has location, properties and details actions");
  Element point=centerMarkElement(document,"Путевая точка");
  Element extended=directElement(point,"ExtendedData");
  String stamp="";
  for(Node node=extended.getFirstChild();node!=null;node=node.getNextSibling()){
   if(node instanceof Element&&"createdAt".equals(((Element)node).getAttribute("name")))
    stamp=directElement((Element)node,"value").getTextContent();
  }
  check(stamp.length()>=19,"the test waypoint has its own saved creation timestamp");
  String date=stamp.substring(8,10)+"."+stamp.substring(5,7)+"."+stamp.substring(0,4)
    +" "+stamp.substring(11,19);
  check(waitText("Дата")!=null&&date.contentEquals(waitText(date).getText()),
    "the card displays the saved creation date and time");
  AccessibilityNodeInfo preview=findDescription(getUiAutomation().getRootInActiveWindow(),"Предпросмотр карты");
  check(preview!=null&&preview.isVisibleToUser(),"the card displays the map preview");
  preview.getBoundsInScreen(bounds);
  Bitmap image=getUiAutomation().takeScreenshot();
  check(image!=null,"the preview rendered to the screen");
  try{
   int color=image.getPixel(bounds.centerX(),bounds.centerY());
   check(Color.red(color)>180&&Color.green(color)>120&&Color.blue(color)<150,
     "the selected waypoint is centered in the preview even when it is off-center on the map");
  }finally{image.recycle();}
  mapEvidence("map-point-card","after","Открыть карточку","expanded point card");
  clickDescription("Буфер обмена");
  check(awaitDescription("Формат местоположения"),"waypoint clipboard opens its coordinate choices");
  mapEvidence("map-point-copy","after","Буфер обмена","clipboard options refer to the selected waypoint");
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  check(awaitDescription("Буфер обмена"),"Back from clipboard options leaves the waypoint card open");
  clickDescription("Буфер обмена");
  clickDescription("Широта · Долгота");
  ClipData[] copied=new ClipData[1];
  runOnMainSync(()->{
   ClipboardManager clipboard=(ClipboardManager)activity.getSystemService(Context.CLIPBOARD_SERVICE);
   copied[0]=clipboard.getPrimaryClip();
  });
  check(copied[0]!=null&&"0.000000,7.200000".contentEquals(copied[0].getItemAt(0).getText()),
    "the clipboard contains the waypoint coordinates when the reticle is elsewhere");
  check(awaitDescription("Буфер обмена"),"copying coordinates returns to the waypoint card");
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  check(stableMainMap()==surface&&!visibleText("МЕСТОПОЛОЖЕНИЕ")
    &&Arrays.equals(viewport,(double[])call(surface,"viewport",new Class[]{})),
    "Back from the point card preserves the viewport");
  mapEvidence("map-point-return","after","Назад","original viewport restored");
  tapLocal(markerX,markerY);
  clickDescription(callout);
  clickDescription("Удалить");
  waitText("Вы уверены?");
  mapEvidence("map-point-delete","after","Удалить","quick action requests confirmation before deleting the waypoint");
  click("Нет");
  check(stableMainMap()==surface&&Arrays.equals(viewport,(double[])call(surface,"viewport",new Class[]{})),
    "cancelling quick deletion returns to the same viewport");
  Object saved=call(store,"load",new Class[]{long.class},id);
  check(Arrays.equals((byte[])call(document,"xml",new Class[]{}),(byte[])call(saved,"xml",new Class[]{})),
    "opening the card, copying coordinates and cancelling deletion keep the original project unchanged");
 }
 private void displayFeedback()throws Exception{
  installTileFixture();
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  long id=-1;
  try{
   Object document=codec.getMethod("parse",byte[].class).invoke(null,(Object)("<kml xmlns='http://www.opengis.net/kml/2.2'>"
     +"<Document><Placemark><name>QA метка</name><Point><coordinates>50.4,39.797,120</coordinates>"
     +"</Point></Placemark></Document></kml>").getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},document,"QA_DISPLAY_FEEDBACK");
   Object source=owned("TileSource").getConstructor(String.class,String.class,String.class,int.class,int.class,boolean.class)
     .newInstance("QA imagery","https://services.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}",
       "QA tiles",2,3,false);
   Object cache=onlineCache(source);
   try{Bitmap parent=onlineTile(cache,2,2,1,true);check(parent!=null,"previous level saved to disk");parent.recycle();}
   finally{call(cache,"close",new Class[]{});}
   staticCall("OnlineMapSettings","save",new Class[]{Context.class,owned("TileSource"),long.class},context,source,id);
   staticCall("OnlineMapSettings","setNetwork",new Class[]{Context.class,boolean.class},context,true);
   context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0).edit()
     .putString("view_"+id+"_x","0.64").putString("view_"+id+"_y","0.38")
     .putFloat("view_"+id+"_z",23).putInt("map_render_mode",2).commit();
   fixtureMissingImagery=true;
   Intent intent=new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
     .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   activity=startActivitySync(intent);
   stableMainMap();
   MapLayersChecks layers=new MapLayersChecks(this);
   layers.pixelNearCenter(Color.rgb(25,90,220));
   check(((double[])call(map(),"viewport",new Class[]{}))[2]==23,"screen reaches the full zoom with older raster");
   Object view=map();
   Field missing=view.getClass().getDeclaredField("missing");
   missing.setAccessible(true);
   boolean[] unavailable={false};
   long deadline=android.os.SystemClock.uptimeMillis()+5000;
   do{
    runOnMainSync(()->{
     try{unavailable[0]=!((java.util.Set<?>)missing.get(view)).isEmpty();}
     catch(IllegalAccessException failure){throw new AssertionError(failure);}
    });
    if(unavailable[0])break;
    Thread.sleep(25);
   }while(android.os.SystemClock.uptimeMillis()<deadline);
   check(unavailable[0],"last source level reports missing imagery");
   check(tileRequests("/World_Imagery/MapServer/tile/3/").size()==1,"only the last source level is requested at full zoom");
   cache=onlineCache(source);
   try{
    check(!(Boolean)call(cache,"contains",new Class[]{int.class,int.class,int.class},3,5,3),
      "provider poster was rejected and not cached");
   }finally{call(cache,"close",new Class[]{});}
   layers.pixelNearCenter(Color.rgb(25,90,220));
   mapEvidence("display-parent-at-max","after","Масштаб 23","previous real raster read from disk at maximum zoom");

   fixtureDelay=2000;
   setViewport(.57,.38,23);
   layers.pixelNearCenter(Color.rgb(25,90,220));
   layers.pixelNearCenter(Color.rgb(129,214,128));
   fixtureDelay=0;

   clickDescription("Меню");click("Опции");waitText("Ночной режим");
   for(String removed:new String[]{"Настройки координат центра","Кеш / онлайн","Экран карты","Управление масштабом",
     "Долгое нажатие на карту","Вид координатных сеток","Единицы измерения","Стиль статус-панелей","Уровень детализации",
     "Цель на карте","Предварительная обработка треков","Проекты и файлы KML/KMZ","Новый проект"})
    check(!visibleText(removed),"map options omit "+removed);
   mapEvidence("display-map-options","after","Опции","remaining map toggles");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   View surface=stableMainMap();
   double centreX=(50.4+180)/360d;
   double centreY=(Double)staticCall("MapMath","y",new Class[]{double.class},39.797d);
   float offset=74;
   setViewport(centreX-offset/(256d*4096),centreY,12);
   tapLocal(surface.getWidth()/2f+offset,surface.getHeight()/2f);
   clickDescription("Открыть карточку · QA метка");
   for(String title:new String[]{"Центрировать","Задать цель","Экспорт","Детали","Убрать","Скрыть","Удалить"}){
    AccessibilityNodeInfo button=find(getUiAutomation().getRootInActiveWindow(),title,true);
    check(button!=null&&button.isVisibleToUser(),"quick action has its visible label: "+title);
   }
   mapEvidence("display-point-actions","after","Предпросмотр карты","large labelled waypoint actions");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  }finally{
   fixtureDelay=0;
   fixtureMissingImagery=false;
   if(activity!=null){runOnMainSync(activity::finish);activity=null;}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }

 private void rasterStability()throws Exception{
  Context context=getTargetContext();
  installTileFixture();
  fixtureWideTiles=true;
  final String streetPath="/World_Street_Map/MapServer/tile/";
  final String labelsPath="/Reference/World_Boundaries_and_Places/MapServer/tile/";
  final double x=.57,y=.42;
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  long id=-1;
  try{
   Object empty=codec.getMethod("parse",byte[].class).invoke(null,(Object)
    "<kml xmlns='http://www.opengis.net/kml/2.2'><Document/></kml>".getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},empty,"QA_RASTER_STABILITY");
   context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0).edit().putInt("map_render_mode",2)
    .putString("view_"+id+"_x",Double.toString(x)).putString("view_"+id+"_y",Double.toString(y))
    .putFloat("view_"+id+"_z",4).commit();
   MapLayersChecks layers=new MapLayersChecks(this);
   Object previous=layers.stored(id);
   Object street=staticCall("MapComposition$Layer","catalog",new Class[]{String.class},"ESRI_WORLD_STREETS");
   Object labels=staticCall("MapComposition$Layer","catalog",new Class[]{String.class},"ESRI_PLACES_LAYER");
   Object stack=owned("MapComposition").getConstructor(long.class,List.class)
    .newInstance(id,Arrays.asList(street,labels));
   staticCall("MapCompositionSettings","save",
     new Class[]{Context.class,long.class,owned("MapCompositionSettings$Snapshot"),owned("MapComposition"),boolean.class},
     context,id,previous,stack,true);
   staticCall("OnlineMapSettings","setNetwork",new Class[]{Context.class,boolean.class},context,true);
   layers.main(id);
   View surface=stableMainMap();
   Set<String> high=visibleRasterUrls(surface,x,y,4);
   awaitRasterFrame(surface,4,high.size()*2);
   check(high.size()*2*512*512*4>16*1024*1024,"visible rasters exceed the former memory limit");
   List<String> streets=tileRequests(streetPath+4+"/");
   List<String> labelsLoaded=tileRequests(labelsPath+4+"/");
   check(streets.size()==high.size()&&streets.get(0).endsWith("/4/6/9"),"every visible base tile loads after the reticle");
   check(new HashSet<>(labelsLoaded).size()==high.size()&&labelsLoaded.size()==high.size()+1,
     "every visible label tile arrives, including the edge that first returned HTTP 503");
   layers.pixelNearCenter(Color.rgb(112,56,137));
   mapEvidence("raster-visible-complete","after","Масштаб 4","both layers remain complete above the former bitmap-cache limit");

   fixtureHoldCoarseLabels=true;
   setViewport(x,y,3);
   layers.pixelNearCenter(Color.rgb(25,90,220));
   fixtureHoldCoarseLabels=false;
   Set<String> low=visibleRasterUrls(surface,x,y,3);
   awaitRasterFrame(surface,3,low.size()*2);
   layers.pixelNearCenter(Color.rgb(16,152,137));
   check(new HashSet<>(tileRequests(labelsPath+3+"/")).size()==low.size(),
     "zooming out requests and draws the labels of the new level");
   mapEvidence("raster-labels-zoom-out","after","Масштаб 3","the labels follow the lower display zoom");
  }finally{
   fixtureWideTiles=false;
   fixtureHoldCoarseLabels=false;
   if(activity!=null){runOnMainSync(activity::finish);activity=null;}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }

 private void awaitRasterFrame(View surface,int zoom,int expected)throws Exception{
  Field frame=surface.getClass().getDeclaredField("lastFrameTiles");
  frame.setAccessible(true);
  long deadline=SystemClock.uptimeMillis()+12000;
  int actual;
  do{
   Map<?,?> tiles=(Map<?,?>)frame.get(surface);
   actual=0;
   for(Object key:tiles.keySet())if(((String)key).split("/")[2].equals(String.valueOf(zoom)))actual++;
   if(actual==expected)break;
   Thread.sleep(100);
  }while(SystemClock.uptimeMillis()<deadline);
  check(actual==expected,"all "+expected+" visible tiles of z"+zoom+" are retained, found "+actual);
 }

 private void viewportAndTerrain()throws Exception{
  activity=null;
  installTileFixture();
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  SharedPreferences display=context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0);
  display.edit().putInt("map_render_mode",2).commit();
  context.getSharedPreferences("display-units",0).edit().putInt("distance",0).commit();
  long id=-1;
  try{
   Object document=codec.getMethod("parse",byte[].class).invoke(null,(Object)
    "<kml xmlns='http://www.opengis.net/kml/2.2'><Document/></kml>".getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},document,"QA_VISIBLE_TILE_WINDOW");
   Object source=owned("TileSource").getConstructor(String.class,String.class,String.class,int.class,int.class,boolean.class)
     .newInstance("QA_TILE_SOURCE","https://tiles.example.org/viewport-only/{z}/{x}/{y}.png","QA synthetic tiles",0,7,false);
   staticCall("OnlineMapSettings","save",new Class[]{Context.class,owned("TileSource"),long.class},context,source,id);
   staticCall("OnlineMapSettings","setNetwork",new Class[]{Context.class,boolean.class},context,true);
   fixtureDelay=2200;
   Intent intent=new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.LocalMapActivity")
    .putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   activity=startActivitySync(intent);
   android.view.View surface=stableMainMap();
   long deadline=android.os.SystemClock.uptimeMillis()+10000;
   while(tileRequests("/viewport-only/").isEmpty()&&android.os.SystemClock.uptimeMillis()<deadline)Thread.sleep(25);
   List<String> first=tileRequests("/viewport-only/");
   check(first.size()==1,"only the active raster request has started");
   double[] oldView=(double[])call(surface,"viewport",new Class[]{});
   Set<String> previous=visibleRasterUrls(surface,oldView[0],oldView[1],(int)Math.floor(oldView[2]));
   check(previous.size()>1&&previous.contains(first.get(0)),"the old view has an active tile and tiles waiting for download");
   setViewport(.74,.40,6);
   fixtureDelay=0;
   Set<String> visible=visibleRasterUrls(surface,.74,.40,6);
   Set<String> expected=new HashSet<>(previous);
   expected.addAll(visible);
   deadline=android.os.SystemClock.uptimeMillis()+15000;
   while(!tileRequests("/viewport-only/").containsAll(expected)&&android.os.SystemClock.uptimeMillis()<deadline)
    Thread.sleep(25);
   List<String> requestsAfterPan=tileRequests("/viewport-only/");
   check(requestsAfterPan.size()==expected.size()&&new HashSet<>(requestsAfterPan).equals(expected),
     "all requests belong to visible tiles in either the old or the new viewport and use their displayed levels");
   check(new HashSet<>(requestsAfterPan.subList(1,1+visible.size())).equals(visible),
     "the new viewport has priority over old queued tiles once the in-flight request ends");
   check(requestsAfterPan.get(1).endsWith("/viewport-only/6/47/25.png"),
     "the first request in the new viewport is the tile beneath the reticle");

   Object cache=onlineCache(source);
   try{
    long cacheDeadline=android.os.SystemClock.uptimeMillis()+5000;
    while(!containsRasterTiles(cache,expected)&&android.os.SystemClock.uptimeMillis()<cacheDeadline)Thread.sleep(25);
    check(containsRasterTiles(cache,expected),"both viewports are cached, including the tile in flight at the moment of panning");
   }finally{call(cache,"close",new Class[]{});}
   check(tileRequests("/viewport-only/").size()==expected.size(),"the queue does not request unseen tiles");
   fixtureDelay=1800;
   setViewport(.74,.40,7);
   final int[] pixel={0};
   runOnMainSync(()->{
    Bitmap snapshot=Bitmap.createBitmap(surface.getWidth(),surface.getHeight(),Bitmap.Config.ARGB_8888);
    try{
     surface.draw(new Canvas(snapshot));
     pixel[0]=snapshot.getPixel(surface.getWidth()/2+28,surface.getHeight()/2);
    }finally{snapshot.recycle();}
   });
   check(Color.blue(pixel[0])>180,"the cached parent fills the map before the finer tile finishes");
   fixtureDelay=0;
   setViewport(.74,.40,6);
   waitText("Высота: 470.5 м");
   tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);click("Задать цель");
   waitText("Высота цели: 470.5 м");
   int terrainRequests=tileRequests("/terrarium/").size();
   setViewport(.746,.405,6);
   Thread.sleep(550);
   waitText("Высота цели: 470.5 м");
   check(tileRequests("/terrarium/").size()==terrainRequests,"moving the map keeps the height of the fixed target");
   mapEvidence("map-target-height","after","Задать цель","cached terrain height belongs to the selected target");

   runOnMainSync(activity::finish);
   staticCall("OnlineMapSettings","setNetwork",new Class[]{Context.class,boolean.class},context,false);
   int allRequests=requests.get();
   activity=startActivitySync(intent);
   stableMainMap();
   waitText("Высота цели: 470.5 м");
   check(requests.get()==allRequests,"the target height is restored from the private terrain cache with networking off");
  }finally{
   fixtureDelay=0;
   if(activity!=null){runOnMainSync(activity::finish);activity=null;}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }

 private Set<String> visibleRasterUrls(android.view.View surface,double cx,double cy,int z){
  int n=1<<z;
  double worldSize=256.0*n;
  double halfWidth=surface.getWidth()/2.0/worldSize,halfHeight=surface.getHeight()/2.0/worldSize;
  int x0=(int)Math.floor((cx-halfWidth)*n),x1=(int)Math.ceil((cx+halfWidth)*n)-1;
  int y0=Math.max(0,(int)Math.floor((cy-halfHeight)*n)),y1=Math.min(n-1,(int)Math.ceil((cy+halfHeight)*n)-1);
  Set<String> visible=new HashSet<>();
  for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++)
   visible.add("https://tiles.example.org/viewport-only/"+z+"/"+((x%n+n)%n)+"/"+y+".png");
  return visible;
 }

 private boolean containsRasterTiles(Object cache,Set<String> urls)throws Exception{
  for(String url:urls){
   String[] key=url.substring(url.indexOf("/viewport-only/")+"/viewport-only/".length(),url.length()-4).split("/");
   if(!(Boolean)call(cache,"contains",new Class[]{int.class,int.class,int.class},
     Integer.parseInt(key[0]),Integer.parseInt(key[1]),Integer.parseInt(key[2])))return false;
  }
  return true;
 }

 private List<String> tileRequests(String path){
  List<String> result=new ArrayList<>();
  synchronized(requested){for(String url:requested)if(url.contains(path))result.add(url);}
  return result;
 }

 private void openCenterPointSetForm()throws Exception{
  android.view.View surface=stableMainMap();
  // Earlier steps leave a waypoint directly under the reticle.
  setViewport(.505,.495,14);
  tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
  click("Новая метка…");
  clickDescription("Набор точек");
  waitText("Необязательно");
 }

 private void centerPointSets(Object store,long id)throws Exception{
  Object initial=call(store,"load",new Class[]{long.class},id);
  byte[] before=(byte[])call(initial,"xml",new Class[]{});
  openCenterPointSetForm();
  mapEvidence("map-center-point-set-form","after","Набор точек","group name and local destination");
  click("Отмена");stableMainMap();
  check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
    "cancelling the set form leaves the project unchanged");

  openCenterPointSetForm();inputs("QA_POINT_SET");click("OK");
  waitText("Управление метками · QA_POINT_SET");
  waitText("0 точ.");
  setViewport(.502,.498,14);
  click("ПУТЕВАЯ ТОЧКА");waitText("Необязательно");click("Отмена");waitText("0 точ.");
  click("ПУТЕВАЯ ТОЧКА");inputs("QA_SET_FIRST");click("OK");waitText("1 точ.");
  setViewport(.5021,.4982,14);
  click("ПУТЕВАЯ ТОЧКА");inputs("QA_SET_UNDONE");click("OK");waitText("2 точ.");
  click("УДАЛИТЬ");waitText("1 точ.");
  setViewport(.5022,.4983,14);
  click("ПУТЕВАЯ ТОЧКА");inputs("QA_SET_SECOND");click("OK");waitText("2 точ.");
  mapEvidence("map-center-point-set-draft","after","ПУТЕВАЯ ТОЧКА","two separately named waypoints at the reticle");
  double[] viewport=(double[])call(map(),"viewport",new Class[]{});
  clickDescription("Сохранить и закрыть");android.view.View surface=waitMapFeatureCount(8);
  check(Arrays.equals(viewport,(double[])call(surface,"viewport",new Class[]{})),
    "saving the set returns to the same viewport");
  Object saved=call(store,"load",new Class[]{long.class},id);
  org.w3c.dom.Element root=(org.w3c.dom.Element)call(saved,"root",new Class[]{});
  org.w3c.dom.NodeList folders=root.getElementsByTagNameNS("*","Folder");
  org.w3c.dom.Element set=null;
  for(int i=0;i<folders.getLength();i++){
   org.w3c.dom.Element candidate=(org.w3c.dom.Element)folders.item(i);
   if("QA_POINT_SET".equals(directElement(candidate,"name").getTextContent()))set=candidate;
  }
  check(set!=null&&(Boolean)call(saved,"visible",new Class[]{org.w3c.dom.Element.class},set),
    "named set is stored as a visible group");
  org.w3c.dom.NodeList groupData=directElement(set,"ExtendedData").getElementsByTagNameNS("*","Data");
  boolean typed=false;
  for(int i=0;i<groupData.getLength();i++){
   org.w3c.dom.Element data=(org.w3c.dom.Element)groupData.item(i);
   if("rk-waypoint-set".equals(data.getAttribute("name")))typed="1".equals(data.getTextContent());
  }
  check(typed,"saved group retains its point set type");
  org.w3c.dom.NodeList children=set.getElementsByTagNameNS("*","Placemark");
  check(children.getLength()==2,"the cancelled and deleted waypoints are absent");
  String[] names={"QA_SET_FIRST","QA_SET_SECOND"};
  double[][] positions={{.502,.498},{.5022,.4983}};
  for(int i=0;i<names.length;i++){
   org.w3c.dom.Element point=(org.w3c.dom.Element)children.item(i);
   check(names[i].equals(directElement(point,"name").getTextContent()),"waypoint name and order are retained");
   String[] coordinates=directElement(directElement(point,"Point"),"coordinates").getTextContent().split(",");
   double lon=(Double)staticCall("MapMath","lon",new Class[]{double.class},positions[i][0]);
   double lat=(Double)staticCall("MapMath","lat",new Class[]{double.class},positions[i][1]);
   check(Math.abs(Double.parseDouble(coordinates[0])-lon)<1e-8
       &&Math.abs(Double.parseDouble(coordinates[1])-lat)<1e-8,"each waypoint keeps its own coordinates");
   check("createdAt".equals(directElement(directElement(point,"ExtendedData"),"Data").getAttribute("name")),
     "each saved waypoint carries creation metadata");
  }
  mapEvidence("map-center-point-set-saved","after","Сохранить и закрыть","the two points are on the normal map");
  byte[] after=(byte[])call(saved,"xml",new Class[]{});
  openCenterPointSetForm();inputs("QA_EMPTY_POINT_SET");click("OK");waitText("0 точ.");
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
  check(Arrays.equals(after,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
    "Back discards an empty point set");
 }

 private void centerShortcuts(Object store,long id)throws Exception{
  android.view.View surface=stableMainMap();
  setViewport(.502,.498,14);
  double[] viewport=(double[])call(surface,"viewport",new Class[]{});
  byte[] before=(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});
  tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
  waitText("Новая метка…");
  for(String action:new String[]{"Быстрая путевая точка","Фототочка","Информация","Открыть с помощью"}){
   AccessibilityNodeInfo button=findDescription(getUiAutomation().getRootInActiveWindow(),action);
   check(button!=null&&button.isClickable(),"independent reticle shortcut "+action);
  }
  mapEvidence("map-center-shortcuts","after","Короткое нажатие","four distinct icon hit areas");
  clickDescription("Информация");waitText("Склонен.");waitText("Высота");
  mapEvidence("map-center-information","after","Информация","local coordinate and magnetic data");
  click("Копировать");clickDescription("Geo URI");
  String[] copied={null};
  runOnMainSync(()->{
   ClipboardManager clipboard=(ClipboardManager)activity.getSystemService(Context.CLIPBOARD_SERVICE);
   android.content.ClipData clip=clipboard.getPrimaryClip();
   if(clip!=null)copied[0]=clip.getItemAt(0).getText().toString();
  });
  check(copied[0]!=null&&copied[0].startsWith("geo:")&&copied[0].endsWith("?z=14"),
    "copy uses the reticle position and current zoom");
  click("Закрыть");surface=stableMainMap();
  check(Arrays.equals(viewport,(double[])call(surface,"viewport",new Class[]{})),"coordinate information preserves viewport");

  tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
  clickDescription("Открыть с помощью");waitText("Проложить маршрут");
  check(!visibleText("OpenStreetMaps"),"site section is initially collapsed");
  clickDescription("Сайт");waitText("OpenStreetMaps");
  mapEvidence("map-center-open-with","after","Сайт","explicit application and site choices");
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);surface=stableMainMap();
  check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
    "viewing coordinate menus leaves project bytes unchanged");

  tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
  ActivityMonitor cancelPhoto=addMonitor(new IntentFilter(android.provider.MediaStore.ACTION_IMAGE_CAPTURE),
    new ActivityResult(Activity.RESULT_CANCELED,null),true);
  try{
   clickDescription("Фототочка");surface=stableMainMap();
   check(cancelPhoto.getHits()==1,"photo shortcut requests the system camera");
   check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),
     "camera cancellation leaves the project unchanged");
  }finally{removeMonitor(cancelPhoto);}

  tapLocal(surface.getWidth()/2f,surface.getHeight()/2f);
  clickDescription("Быстрая путевая точка");surface=waitMapFeatureCount(5);
  check(!visibleText("Необязательно"),"fast waypoint saves immediately without the creation form");
  check(Arrays.equals(viewport,(double[])call(surface,"viewport",new Class[]{})),
    "fast waypoint keeps the map at the reticle");
  Object withFastPoint=call(store,"load",new Class[]{long.class},id);
  List<?> afterFast=(List<?>)call(withFastPoint,"features",new Class[]{boolean.class},false);
  boolean atReticle=false;
  for(Object item:afterFast){
   if(!"Путевая точка".equals(item.getClass().getField("name").get(item)))continue;
   org.w3c.dom.Element node=(org.w3c.dom.Element)item.getClass().getField("element").get(item);
   org.w3c.dom.Element geometry=directElement(node,"Point");
   String[] values=directElement(geometry,"coordinates").getTextContent().split(",");
   double lon=(Double)staticCall("MapMath","lon",new Class[]{double.class},viewport[0]);
   double lat=(Double)staticCall("MapMath","lat",new Class[]{double.class},viewport[1]);
   if(Math.abs(Double.parseDouble(values[0])-lon)<1e-10
       &&Math.abs(Double.parseDouble(values[1])-lat)<1e-10)atReticle=true;
  }
  check(atReticle,"fast waypoint stores both reticle coordinates");
  mapEvidence("map-center-fast-waypoint","after","Быстрая путевая точка","new waypoint visible on the same map");

  Context context=getTargetContext();
  String name="center-photo-"+UUID.randomUUID()+".jpg";
  File removed=new File(context.getCacheDir(),name);
  check(removed.createNewFile(),"writable private camera output");
  Uri output=Uri.parse("content://"+context.getPackageName()+".camera/"+name);
  Bitmap sample=Bitmap.createBitmap(32,32,Bitmap.Config.ARGB_8888);
  sample.eraseColor(Color.BLUE);
  try(OutputStream out=context.getContentResolver().openOutputStream(output)){
   check(out!=null&&sample.compress(Bitmap.CompressFormat.JPEG,90,out),"camera output URI accepts JPEG data");
  }finally{sample.recycle();}
  byte[] cameraHash=hash(removed);
  Bundle cameraResult=new Bundle();
  cameraResult.putString("name",name);
  cameraResult.putDouble("lon",3);
  cameraResult.putDouble("lat",4);
  Field pending=activity.getClass().getDeclaredField("pendingCenterPhoto");pending.setAccessible(true);
  Method result=activity.getClass().getDeclaredMethod("onActivityResult",int.class,int.class,Intent.class);
  result.setAccessible(true);
  runOnMainSync(()->{
   try{pending.set(activity,cameraResult);result.invoke(activity,4305,Activity.RESULT_OK,null);}
   catch(ReflectiveOperationException error){throw new RuntimeException(error);}
  });
  waitMapFeatureCount(6);
  Object saved=call(store,"load",new Class[]{long.class},id);
  List<?> marks=(List<?>)call(saved,"features",new Class[]{boolean.class},false);
  Object photo=null;
  for(Object mark:marks)if("Фототочка".equals(mark.getClass().getField("name").get(mark)))photo=mark;
  check(photo!=null,"successful camera result creates one photo waypoint");
  org.w3c.dom.Element element=(org.w3c.dom.Element)photo.getClass().getField("element").get(photo);
  check(directElement(directElement(element,"Point"),"coordinates").getTextContent().equals("3.0,4.0,0.0"),
    "photo waypoint uses coordinates saved at camera entry");
  Map<String,byte[]> savedAssets=assets(saved);
  check(savedAssets.size()==1&&Arrays.equals(cameraHash,
    MessageDigest.getInstance("SHA-256").digest(savedAssets.values().iterator().next())),
    "photo and waypoint are saved together with the original JPEG bytes");
  check(!removed.exists(),"the temporary output is removed after photo save");
 }
 void mapFavorites()throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  SharedPreferences presets=context.getSharedPreferences("map-compositions",0);
  Map<String,?> originalPresets=presets.getAll();
  long id=-1;
  Activity mapOwner=null, manager=null;
  try{
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MAP_FAVORITES");
   mapOwner=new MapLayersChecks(this).main(id);
   stableMainMap();
   ActivityMonitor monitor=addMonitor("org.rabochaya.projects.MapLayersActivity",null,false);
   try{
    clickDescription("Карты");click("Избранные карты и наборы карт");
    manager=waitForMonitorWithTimeout(monitor,15000);
   }finally{removeMonitor(monitor);}
   check(manager!=null,"map opens the layer manager and favorites");
   activity=manager;
   waitText("Сохранить в избранные");
   mapEvidence("map-favorites","after","Избранные карты и наборы карт","save action from the map menu");
   click("Сохранить в избранные");waitText("Сохранить набор слоёв");
   mapEvidence("map-favorites-name","after","Сохранить в избранные","opens the existing preset name editor");
   inputs("QA_CANCELLED_FAVORITE");
   click("Отмена");
   click("Избранные карты и наборы карт");
   waitText("Сохранить в избранные");
   check(find(getUiAutomation().getRootInActiveWindow(),"QA_CANCELLED_FAVORITE",false)==null,
      "cancelled preset is absent on reopening from the layer manager");
   mapEvidence("layer-favorites","after","Избранные карты и наборы карт","same save action from the layer manager");
   click("Отмена");click("К карте");
   activity=mapOwner;
   stableMainMap();
   check(presets.getAll().equals(originalPresets),"cancel returns to the map without saving a preset");
  }finally{
   Activity layerOwner=manager;
   Activity originalMap=mapOwner;
   runOnMainSync(()->{
    if(layerOwner!=null&&!layerOwner.isFinishing())layerOwner.finish();
    if(originalMap!=null&&!originalMap.isFinishing())originalMap.finish();
   });
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}
   call(store,"close",new Class[]{});
  }
 }
 void checkReferenceMapMenu(Intent mapIntent,long id)throws Exception{
  final String cacheSwitch="Использовать только сохранённый кэш карты";
  final String favorites="Избранные карты и наборы карт";
  Context context=getTargetContext();
  SharedPreferences online=context.getSharedPreferences("online-map",0);
  Map<String,?> previous=online.getAll();
  try{
   check(!visibleText("Обзорная карта"),"overview map has no persistent title readout");
   stableMainMap();

   clickDescription("Карты");click(favorites);
   waitText("Сохранить в избранные");capture("reference-map-favorites");
   click("Отмена");click("К карте");stableMainMap();

   online.edit().putBoolean("network",true).commit();
   clickDescription("Карты");click("Опции");
   AccessibilityNodeInfo row=waitText(cacheSwitch);
   check(row!=null&&row.isCheckable()&&!row.isChecked(),"cache-only action exposes its actual current state");
   click(cacheSwitch);
   clickDescription("Карты");click("Опции");
   row=waitText(cacheSwitch);
   check(row!=null&&row.isChecked(),"map menu marks cache-only mode");
   capture("reference-map-cache-only");sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();

   int before=requests.get();
   staticCall("OnlineMapSettings","select",new Class[]{Context.class,String.class,long.class},context,"ESRI_WORLD_IMAGERY",id);
   check(!online.getBoolean("network",true),"choosing a catalogue source preserves cache-only mode");
   Object synthetic=source("reference-menu",true);
   staticCall("OnlineMapSettings","save",new Class[]{Context.class,owned("TileSource"),long.class},context,synthetic,id);
   check(!online.getBoolean("network",true),"saving an XYZ source preserves cache-only mode");
   Activity old=activity;
   runOnMainSync(old::finish);waitForIdleSync();
   activity=startActivitySync(mapIntent);stableMainMap();
   waitText("QA synthetic tiles");
   check(find(getUiAutomation().getRootInActiveWindow(),"QA_TILE_SOURCE",false)==null,"hidden online name survives reopening");
   check(requests.get()==before,"cache-only map still shows attribution without tile transport");
   capture("reference-map-hidden-name-with-credit");

   clickDescription("Карты");click("Сохранить участок карты");
   waitText("Включите загрузку тайлов из интернета");
   click("Загружать тайлы из интернета");click("К карте");stableMainMap();
   clickDescription("Карты");click("Сохранить участок карты");
   waitText("Область для скачивания");
   capture("reference-map-single-area");
   click("Отмена");click("К карте");stableMainMap();
  }finally{
   restoreMapOnlinePreferences(online,previous);
  }
 }
 private void restoreMapOnlinePreferences(SharedPreferences online,Map<String,?> previous){
  SharedPreferences.Editor restore=online.edit().clear();
  for(Map.Entry<String,?> entry:previous.entrySet()){
   Object value=entry.getValue();
   if(value instanceof String)restore.putString(entry.getKey(),(String)value);
   else if(value instanceof Boolean)restore.putBoolean(entry.getKey(),(Boolean)value);
   else if(value instanceof Integer)restore.putInt(entry.getKey(),(Integer)value);
  }
  restore.commit();
 }
 Bitmap mapLabelCrop()throws Exception{
  android.view.View surface=(android.view.View)map();
  Bitmap crop=Bitmap.createBitmap(120,30,Bitmap.Config.ARGB_8888);
  runOnMainSync(()->{
   Canvas canvas=new Canvas(crop);
   canvas.translate(-surface.getWidth()/2f-14,-surface.getHeight()/2f+42);
   surface.draw(canvas);
  });
  return crop;
 }
 Activity launchWorkspace(long expectedProject)throws Exception{
  Context context=getTargetContext();
  context.startActivity(new Intent().setClassName(context.getPackageName(),"org.rabochaya.projects.OwnedHomeActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  stableMainMap(expectedProject,45000);
  check(activity.getIntent().getLongExtra("project",-1)==expectedProject,"launcher opens the expected project directly");
  return activity;
 }
 android.view.View findMainMap(android.view.View root){if(root.getClass().getName().equals("org.rabochaya.projects.LocalMapView"))return root;if(root instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)root;for(int i=0;i<group.getChildCount();i++){android.view.View found=findMainMap(group.getChildAt(i));if(found!=null)return found;}}return null;}
 android.view.View stableMainMap()throws Exception{
  return stableMainMap(activity.getIntent().getLongExtra("project",-1),15000);
 }
 android.view.View waitMapFeatureCount(int expected)throws Exception{
  android.view.View view=stableMainMap();
  Field field=activity.getClass().getDeclaredField("features");
  field.setAccessible(true);
  int actual=((List<?>)field.get(activity)).size();
  check(actual==expected,"map loaded "+expected+" visible objects, found "+actual);
  return view;
 }
 android.view.View stableMainMap(long expectedProject,long timeout)throws Exception{
  long end=System.currentTimeMillis()+timeout;android.view.View previous=null;int stable=0;
  while(System.currentTimeMillis()<end){final android.view.View[] current=new android.view.View[1];runOnMainSync(()->{try{
   android.view.View root=activeDialogRoot();if(root==null)return;android.view.View view=findMainMap(root);if(view==null)return;
   Context owner=view.getContext();while(owner instanceof ContextWrapper&&!(owner instanceof Activity))owner=((ContextWrapper)owner).getBaseContext();
   if(!(owner instanceof Activity)||!owner.getClass().getName().equals("org.rabochaya.projects.LocalMapActivity"))return;Activity live=(Activity)owner;
   if(live.isFinishing()||live.isDestroyed()||live.getWindow().getDecorView()!=root||live.getIntent().getLongExtra("project",-1)!=expectedProject)return;
   Field busy=live.getClass().getDeclaredField("busy"),field=live.getClass().getDeclaredField("map");busy.setAccessible(true);field.setAccessible(true);
   if(!busy.getBoolean(live)&&view==field.get(live)&&view.isAttachedToWindow()&&view.isShown()&&view.hasWindowFocus()&&view.getWidth()>0&&view.getHeight()>0){
    if(activity!=null&&activity!=live){Bundle status=new Bundle();status.putString("stream","MAIN_MAP_REBOUND previous="+activity+" finishing="+activity.isFinishing()+" destroyed="+activity.isDestroyed()+" current="+live+" project="+expectedProject+" root="+root+"\n");sendStatus(0,status);}activity=live;current[0]=view;
   }
  }catch(Exception e){throw new RuntimeException(e);}});
   if(current[0]!=null&&current[0]==previous){if(++stable>=3)return current[0];}else stable=0;previous=current[0];Thread.sleep(100);
  }reportMainMapState();throw new AssertionError("current main map never became stable and attached");
 }
 void reportMainMapState(){
  final String[] state=new String[1];
  runOnMainSync(()->{try{
   if(activity==null){state[0]="no map activity observed";return;}
   Field busy=activity.getClass().getDeclaredField("busy");busy.setAccessible(true);
   android.view.View view=(android.view.View)map();
   state[0]="activity="+activity+" finishing="+activity.isFinishing()+" destroyed="+activity.isDestroyed()+" busy="+busy.getBoolean(activity)
    +" decorFocus="+activity.getWindow().getDecorView().hasWindowFocus()+" map="+view;
   if(view!=null)state[0]+=" attached="+view.isAttachedToWindow()+" shown="+view.isShown()+" focus="+view.hasWindowFocus()+" size="+view.getWidth()+"x"+view.getHeight();
   android.view.View top=activeDialogRoot();state[0]+=" activeRoot="+top+" activeRootFocus="+(top!=null&&top.hasWindowFocus())+" mapRoot="+(view==null?null:view.getRootView());
  }catch(Exception e){state[0]="main map diagnostics failed: "+e;}});
  Bundle status=new Bundle();status.putString("stream","MAIN_MAP_STATE "+state[0]+"\n");sendStatus(0,status);
 }
 void checkCompactMapDock()throws Exception {
  Activity owner=activity;
  float density=owner.getResources().getDisplayMetrics().density;
  Field dockField=owner.getClass().getDeclaredField("mapDock");dockField.setAccessible(true);
  android.widget.LinearLayout dock=(android.widget.LinearLayout)dockField.get(owner);
  android.view.View mapView=(android.view.View)map();
  double[] camera=(double[])call(mapView,"viewport",new Class[]{});
  Field zoomField=owner.getClass().getDeclaredField("zoomButtons");zoomField.setAccessible(true);
  android.view.View zoom=(android.view.View)zoomField.get(owner);
  Field statusField=owner.getClass().getDeclaredField("mapNotes");statusField.setAccessible(true);
  android.view.View status=(android.view.View)statusField.get(owner);
  int fullWidth=mapView.getWidth();
  Field toggleField=dock.getClass().getDeclaredField("toggle");toggleField.setAccessible(true);
  android.view.View toggle=(android.view.View)toggleField.get(dock);
  checkMapControlBounds(dock,zoom,status);
  capture("map-resize-wide");
  clickDescription("Карты");
  waitText("Карты на экране");
  Field popupField=owner.getClass().getDeclaredField("popup");popupField.setAccessible(true);
  android.widget.PopupWindow mapMenu=(android.widget.PopupWindow)popupField.get(owner);
  runOnMainSync(()->owner.getWindow().setLayout(Math.round(290*density),-1));
  try {
   Thread.sleep(500);
   runOnMainSync(()->{
    android.widget.HorizontalScrollView scroll=(android.widget.HorizontalScrollView)dock.getChildAt(0);
    android.widget.LinearLayout tools=(android.widget.LinearLayout)scroll.getChildAt(0);
    check(tools.getChildCount()==5,"dock contains exactly five primary tools");
    int bottomInset=Math.round(2*density);
    check(dock.getHeight()==Math.round(48*density)&&mapView.getBottom()-dock.getBottom()==bottomInset,
        "dock retains 48 dp controls at the map edge");
    for(int i=0;i<tools.getChildCount();i++){
     android.widget.ImageButton button=(android.widget.ImageButton)tools.getChildAt(i);
     check(button.getWidth()>=Math.round(48*density)&&button.getHeight()>=Math.round(48*density)
       &&button.getDrawable()!=null,"primary map tool retains artwork and a full hit target");
    }
    check(tools.getChildAt(0).getWidth()>=Math.round(48*density),"compact map retains a 48 dp tool target");
    check(scroll.canScrollHorizontally(1),"compact map can reach tools beyond the window");
    check(mapView.getWidth()-dock.getWidth()>=Math.round(48*density),"expanded dock leaves map visible beside it");
    scroll.scrollTo(tools.getWidth(),0);
    android.graphics.Rect visible=new android.graphics.Rect();
    check(tools.getChildAt(tools.getChildCount()-1).getGlobalVisibleRect(visible)&&visible.width()>=Math.round(48*density),"last tool reachable at compact width");
    check(toggle.getGlobalVisibleRect(visible)&&visible.width()>=Math.round(48*density)
      &&toggle.getBottom()<=dock.getTop()&&(status.getHeight()==0||toggle.getRight()<status.getLeft()),
      "narrow dock disclosure is above the toolbar and does not obscure attribution");
    check(mapMenu.isShowing()&&mapMenu.getWidth()<=mapView.getWidth()-Math.round(16*density),
      "open map menu fits the narrowed window without dismissal");
    checkMenuAbove(mapMenu,toggle,"open menu clears the disclosure and toolbar after resize");
   });
   check(mapView.getWidth()<fullWidth,"map receives a narrower window");
   check(Arrays.equals(camera,(double[])call(mapView,"viewport",new Class[]{})),"compact resize holds center and zoom");
   Field coordinateField=owner.getClass().getDeclaredField("coordinates");
   coordinateField.setAccessible(true);
   android.widget.TextView compactCoordinates=(android.widget.TextView)coordinateField.get(owner);
   waitText("Карты на экране");
   capture("map-resize-menu-compact");
   int[] lineCount={0};
   String[] coordinateLayout={null};
   runOnMainSync(()->{
    android.text.Layout layout=compactCoordinates.getLayout();
    lineCount[0]=compactCoordinates.getLineCount();
    float[] lineWidths=new float[lineCount[0]];
    for(int line=0;line<lineWidths.length;line++)lineWidths[line]=layout.getLineWidth(line);
    coordinateLayout[0]="windowPx="+mapView.getWidth()+" textPx="+compactCoordinates.getTextSize()
      +" contentPx="+(layout==null?0:layout.getWidth())+" linesPx="+Arrays.toString(lineWidths);
   });
   runOnMainSync(mapMenu::dismiss);
   capture("map-resize-compact");
   check(lineCount[0]==3,"default coordinate formats and height fit on three lines at compact width: "+coordinateLayout[0]);
   checkMapControlBounds(dock,zoom,status);
   runOnMainSync(()->owner.getWindow().setLayout(Math.round(320*density),-1));
   Thread.sleep(350);
   runOnMainSync(()->{
    android.widget.HorizontalScrollView scroll=(android.widget.HorizontalScrollView)dock.getChildAt(0);
    android.widget.LinearLayout tools=(android.widget.LinearLayout)scroll.getChildAt(0);
    android.graphics.Rect visible=new android.graphics.Rect();
    for(int i=0;i<tools.getChildCount();i++)
     check(tools.getChildAt(i).getGlobalVisibleRect(visible)&&visible.width()>=Math.round(48*density),
       "all five primary map actions fit a 320 dp window");
   });
   capture("map-resize-five-tools");
  } finally {
   runOnMainSync(()->{mapMenu.dismiss();owner.getWindow().setLayout(-1,-1);});
   stableMainMap();
  }
  check(mapView.getWidth()==fullWidth,"map returns to full width");
  check(Arrays.equals(camera,(double[])call(mapView,"viewport",new Class[]{})),"return to full width holds center and zoom");
  checkMapControlBounds(dock,zoom,status);
  capture("map-resize-restored");
 }
 void checkMenuAbove(android.widget.PopupWindow menu,android.view.View control,String reason) {
  android.view.View content=menu.getContentView();
  int[] menuPosition=new int[2], controlPosition=new int[2];
  content.getLocationOnScreen(menuPosition);
  control.getLocationOnScreen(controlPosition);
  check(menuPosition[1]+content.getHeight()<=controlPosition[1],reason);
 }
 void checkMapControlBounds(android.view.View dock,android.view.View zoom,android.view.View status) {
  android.graphics.Rect[] bounds=new android.graphics.Rect[3];
  runOnMainSync(()->{
   bounds[0]=new android.graphics.Rect(dock.getLeft(),dock.getTop(),dock.getRight(),dock.getBottom());
   bounds[1]=new android.graphics.Rect(zoom.getLeft(),zoom.getTop(),zoom.getRight(),zoom.getBottom());
   bounds[2]=new android.graphics.Rect(status.getLeft(),status.getTop(),status.getRight(),status.getBottom());
  });
  check(bounds[0].bottom==bounds[1].bottom,"zoom and shortcuts share the bottom inset: "+bounds[0]+" / "+bounds[1]);
  check(bounds[0].right<=bounds[1].left,"tool buttons do not overlap zoom targets");
  check(bounds[2].height()==0||bounds[2].bottom<bounds[0].top&&bounds[2].bottom<bounds[1].top,
    "upper-left attribution clears both control areas");
 }
 void waitForMapOrientation(int orientation)throws Exception {
  long until=android.os.SystemClock.uptimeMillis()+15000;
  while(android.os.SystemClock.uptimeMillis()<until){
   waitForIdleSync();
   if(activity.getResources().getConfiguration().orientation==orientation)return;
   Thread.sleep(100);
  }
  throw new AssertionError("Map window did not change orientation");
 }
 void mapWriteConflict(Object store,long project)throws Exception {
  Object loaded=call(store,"load",new Class[]{long.class},project);
  org.w3c.dom.Element old=element(loaded,"qa_point");
  Object newer=call(store,"load",new Class[]{long.class},project);
  org.w3c.dom.Element current=element(newer,"qa_point");
  current.setAttribute("revision","newer");
  byte[] payload={8,5,3,1};
  assets(newer).put("icons/retained.bin",payload);
  staticCall("ProjectWrites","savePreservingAssets",new Class[]{storeClass,long.class,codec},store,project,newer);
  Class<?>[] signature={storeClass,long.class,org.w3c.dom.Element.class,String.class,String.class,String.class,List.class};
  try {
   staticCall("ObjectTreeWrites","saveMapFeature",signature,store,project,old,null,"Stale", "",null);
   throw new AssertionError("stale feature edit was saved");
  }catch(InvocationTargetException rejected){
   check(rejected.getCause() instanceof IllegalStateException,"map write refuses a stale feature");
  }
  Object unchanged=call(store,"load",new Class[]{long.class},project);
  check("newer".equals(element(unchanged,"qa_point").getAttribute("revision")),"stale write preserves newer feature");
  org.w3c.dom.Element fresh=element(unchanged,"qa_point");
  Object saved=staticCall("ObjectTreeWrites","saveMapFeature",signature,store,project,fresh,null,"QA_MAP_POINT","QA_PRIVATE_NOTE",null);
  check(Arrays.equals(payload,assets(saved).get("icons/retained.bin")),"map write preserves other project payloads");
 }
 int overviewPixel(android.view.View surface,int x,int y){
  int[] result=new int[1];
  runOnMainSync(()->{
   Bitmap frame=Bitmap.createBitmap(surface.getWidth(),surface.getHeight(),Bitmap.Config.ARGB_8888);
   try{surface.draw(new Canvas(frame));result[0]=frame.getPixel(x,y);}
   finally{frame.recycle();}
  });
  return result[0];
 }
 void appendMapTree(AccessibilityNodeInfo node,org.xmlpull.v1.XmlSerializer xml,int[] remaining)throws IOException{
  if(node==null||remaining[0]--<=0)return;
  Rect bounds=new Rect();
  node.getBoundsInScreen(bounds);
  xml.startTag(null,"node");
  xml.attribute(null,"class",diagnosticText(node.getClassName()));
  xml.attribute(null,"bounds",bounds.toShortString());
  xml.attribute(null,"text",diagnosticText(node.getText()));
  xml.attribute(null,"content-desc",diagnosticText(node.getContentDescription()));
  xml.attribute(null,"clickable",Boolean.toString(node.isClickable()));
  xml.attribute(null,"visible",Boolean.toString(node.isVisibleToUser()));
  for(int i=0;i<node.getChildCount()&&remaining[0]>0;i++)appendMapTree(node.getChild(i),xml,remaining);
  xml.endTag(null,"node");
 }
 void mapEvidence(String step,String phase,String target,String result)throws Exception{
  String name="dock-"+step+"-"+phase;
  capture(name);
  String marker=step+" "+phase+" target="+target+" result="+result;
  AccessibilityNodeInfo root=getUiAutomation().getRootInActiveWindow();
  check(root!=null,"window available for "+name);
  File directory=getTargetContext().getExternalFilesDir(null);
  org.xmlpull.v1.XmlSerializer xml=android.util.Xml.newSerializer();
  try(OutputStream out=new FileOutputStream(new File(directory,name+".xml"))){
   xml.setOutput(out,"UTF-8");
   xml.startDocument("UTF-8",true);
   xml.startTag(null,"hierarchy");
   xml.attribute(null,"step",step);
   xml.attribute(null,"phase",phase);
   xml.attribute(null,"target",target);
   xml.attribute(null,"result",result);
   appendMapTree(root,xml,new int[]{160});
   xml.endTag(null,"hierarchy");
   xml.endDocument();
  }
  android.util.Log.i("RK_MAP_UI",marker);
 }
 void dockDestination(String step,String target,String expected)throws Exception{
  mapEvidence(step,"before",target,"ready");
  clickDescription(target);
  check(waitText(expected)!=null,"destination opens for "+target);
  mapEvidence(step,"after",target,expected);
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  stableMainMap();
 }
 void emptyOverview(Object store)throws Exception{
  Context context=getTargetContext();
  byte[] kml="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><name>QA_EMPTY_OVERVIEW</name></Document></kml>".getBytes("UTF-8");
  Object document=codec.getMethod("parse",byte[].class).invoke(null,(Object)kml);
  long id=(Long)call(store,"insert",new Class[]{codec,String.class},document,"QA_EMPTY_OVERVIEW");
  try{
   staticCall("ProjectSession","remember",new Class[]{Context.class,long.class},context,id);
   Activity fresh=launchWorkspace(id);
   android.view.View overview=(android.view.View)map();
   double[] view=(double[])call(overview,"viewport",new Class[]{});
   int width=overview.getWidth(),height=overview.getHeight();
   check(fresh.getIntent().getLongExtra("project",-1)==id,"fresh overview opens empty project");
   check(view[0]==.5&&view[1]==.5&&view[2]>=2&&256*Math.pow(2,view[2])+1e-8>=height,"first overview fits the measured canvas height");
   int color=0xff253020;
   long deadline=android.os.SystemClock.uptimeMillis()+10000;
   while(overviewPixel(overview,width*4/5,4)==color&&android.os.SystemClock.uptimeMillis()<deadline)Thread.sleep(100);
   check(overviewPixel(overview,width*4/5,4)!=color,"first overview paints raster at the top edge");
   Field coordinatesField=fresh.getClass().getDeclaredField("coordinates");coordinatesField.setAccessible(true);
   TextView coordinates=(TextView)coordinatesField.get(fresh);
   Field zoomField=fresh.getClass().getDeclaredField("zoomButtons");zoomField.setAccessible(true);
   android.widget.LinearLayout zoom=(android.widget.LinearLayout)zoomField.get(fresh);
   int target=Math.round(48*fresh.getResources().getDisplayMetrics().density);
   check(!coordinates.getIncludeFontPadding()&&coordinates.getPaddingTop()<=target/8,"coordinates use compact vertical padding");
   for(int i=0;i<zoom.getChildCount();i++){
    android.view.View button=zoom.getChildAt(i);
    check(button.getWidth()>=target&&button.getHeight()>=target&&button.getBackground() instanceof android.graphics.drawable.InsetDrawable,
      "zoom keeps a 48dp target around smaller artwork");
   }
   capture("empty-overview");
   setViewport(.5,.5,2);
   mapEvidence("zoom-in","before","+","z=2");
   clickDescription("+");
   check(((double[])call(map(),"viewport",new Class[]{}))[2]==3,"zoom button increases scale");
   mapEvidence("zoom-in","after","+","z=3");
   mapEvidence("zoom-out","before","−","z=3");
   clickDescription("−");
   check(((double[])call(map(),"viewport",new Class[]{}))[2]==2,"zoom button restores z=2");
   mapEvidence("zoom-out","after","−","z=2");
   runOnMainSync(fresh::finish);
   waitForIdleSync();
   Activity reopened=launchWorkspace(id);
   double[] restored=(double[])call(map(),"viewport",new Class[]{});
   check(reopened!=fresh&&restored[0]==.5&&restored[1]==.5&&restored[2]==2,"reopening retains the saved z=2 camera");
   check(waitMapFeatureCount(0)!=null,"reopened overview stays empty");
   android.view.View saved=(android.view.View)map();
   if(saved.getHeight()>1040){
    check(overviewPixel(saved,64,4)==color&&overviewPixel(saved,67,4)==color,"outside the saved world stays neutral, without a grid");
   }
   capture("saved-overview-z2");
   Bundle status=new Bundle();
   status.putString("stream","OVERVIEW viewport="+width+"x"+height+" initial="+Arrays.toString(view)+" restored="+Arrays.toString(restored)+"\n");
   sendStatus(0,status);
  }finally{
   if(activity!=null){Activity current=activity;runOnMainSync(current::finish);waitForIdleSync();}
   call(store,"remove",new Class[]{long.class},id);
   staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);
  }
 }
 void referenceWorkspaceActions(Context context)throws Exception{
  clickDescription("Меню");click("Опции");click("Настройки координат центра");
  waitText("Формат местоположения");
  waitText("Доп. формат местоположения");
  click("Отмена");stableMainMap();

  clickDescription("Карты");click("Опции");click("Масштаб карты");
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  Field scaleField=activity.getClass().getDeclaredField("scaleValue");
  scaleField.setAccessible(true);
  android.widget.TextView scale=(android.widget.TextView)scaleField.get(activity);
  String before=scale.getText().toString();
  check(scale.isShown()&&before.startsWith("1 : "),"numeric map scale is visible");
  double[] viewport=(double[])call(map(),"viewport",new Class[]{});
  setViewport(viewport[0],viewport[1],viewport[2]+1);
  check(!before.contentEquals(scale.getText()),"numeric map scale tracks zoom");
  clickDescription("Карты");click("Опции");click("Масштаб карты");
  sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
  check(!scale.isShown(),"numeric map scale can be hidden independently");

  clickDescription("Метки");click("Метки на экране");click("QA_MAP_POINT");
  waitText("Путевая точка");click("Закрыть");stableMainMap();
  setViewport(viewport[0],viewport[1],viewport[2]);

  SharedPreferences classic=context.getSharedPreferences("org.rabochaya.projects.ProjectsActivity",0);
  int sort=classic.getInt("folder_sort",0);
  try{
   openAllMarksProject();
   click("Проекты, импорт и экспорт");
   waitText("QA_MAP_POINT");
   boolean preview=classic.getBoolean("folder_preview",false);
   try{
    click("Ещё");click("Режим отображения");click("Предварительный просмотр");
    waitText("QA_PRIVATE_NOTE");
    check(classic.getBoolean("folder_preview",false),"classic preview mode persisted");
    click("Ещё");click("Мультивыбор");waitText("Объекты проекта");waitText("Корень проекта · показано:");
    sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("QA_PRIVATE_NOTE");
    click("Ещё");click("Режим отображения");click("Список");
    check(!classic.getBoolean("folder_preview",false),"classic returns to list");
    waitText("QA_MAP_POINT");
   }finally{classic.edit().putBoolean("folder_preview",preview).commit();}
   click("Ещё");click("Сортировать по");click("Название А–Я");
   android.graphics.Rect first=new android.graphics.Rect(),second=new android.graphics.Rect();
   waitText("QA_MAP_AREA").getBoundsInScreen(first);
   waitText("QA_MAP_POINT").getBoundsInScreen(second);
   check(first.top<second.top,"classic manager sorts its folder without leaving it");
   check(classic.getInt("folder_sort",0)==1,"classic manager remembers chosen ordering");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("Локальные KML/KMZ");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("Объекты проекта");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("Локальные метки");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
  }finally{classic.edit().putInt("folder_sort",sort).commit();}
 }
 private android.view.View workspaceButton(android.view.View root,String description){
  if(description.contentEquals(root.getContentDescription()==null?"":root.getContentDescription()))return root;
  if(root instanceof android.view.ViewGroup){
   android.view.ViewGroup group=(android.view.ViewGroup)root;
   for(int index=0;index<group.getChildCount();index++){
    android.view.View child=workspaceButton(group.getChildAt(index),description);
    if(child!=null)return child;
   }
  }
  return null;
 }
 private void checkWorkspaceGlyphs(Context context)throws Exception{
  android.view.View root=activity.getWindow().getDecorView();
  String[][] controls={{"Меню","menu"},{"Карты","maps"},{"Метки","marks"},{"Ориентирование","compass"},{"+","plus"},{"−","minus"},{"Свернуть / развернуть координаты","collapse"}};
  for(String[] control:controls){
   android.widget.ImageButton button=(android.widget.ImageButton)workspaceButton(root,control[0]);
   check(button!=null&&button.getDrawable() instanceof android.graphics.drawable.BitmapDrawable,
       "workspace renders the saved bitmap for "+control[0]);
   HudReferenceChecks.check(context,control[1],((android.graphics.drawable.BitmapDrawable)button.getDrawable()).getBitmap());
  }
  android.widget.ImageButton files=(android.widget.ImageButton)workspaceButton(root,"Файловый менеджер");
  check(files!=null&&!(files.getDrawable() instanceof android.graphics.drawable.BitmapDrawable),
      "file manager keeps its own folder glyph");
 }
 void checkMenuImage(String name)throws Exception{
  final Bitmap[] image={null};
  runOnMainSync(()->{
   android.view.View view=workspaceButton(activity.getWindow().getDecorView(),"Меню");
   if(!(view instanceof android.widget.ImageButton))return;
   android.graphics.drawable.Drawable drawn=((android.widget.ImageButton)view).getDrawable();
   if(drawn instanceof android.graphics.drawable.BitmapDrawable)image[0]=((android.graphics.drawable.BitmapDrawable)drawn).getBitmap();
  });
  check(image[0]!=null,"main menu bitmap is available for "+name);
  HudReferenceChecks.check(activity,name,image[0]);
 }
 void launcher()throws Exception{
  Context context=getTargetContext();installTileFixture();int networkBefore=requests.get();Object store=storeClass.getConstructor(Context.class).newInstance(context);long id=-1;
  android.content.SharedPreferences prefs=context.getSharedPreferences("workspace-session",0);long previous=prefs.getLong("last_project",-1);long legacyPrevious=context.getSharedPreferences("org.rabochaya.projects.OwnedHomeActivity",0).getLong("last_project",-1);boolean toolsPrevious=context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0).getBoolean("show_tools",true);boolean coordinatesPrevious=context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0).getBoolean("show_coordinates",true);context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0).edit().putBoolean("show_coordinates",true).putBoolean("show_tools",true).commit();
  try{
   emptyOverview(store);
   Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_WORKSPACE");
   staticCall("ProjectSession","remember",new Class[]{Context.class,long.class},context,id);
   int count=((List)call(store,"list",new Class[]{})).size();byte[] before=(byte[])call(doc,"xml",new Class[]{});
   launchWorkspace(id);check(activity.getIntent().getLongExtra("project",-1)==id,"launcher restores selected project");
   checkMenuImage("menu");
   clickDescription("Меню");click("Блокировать экран");checkMenuImage("menu_locked");
   clickDescription("Меню");click("Разблокировать экран");checkMenuImage("menu");
   for(String label:new String[]{"Меню","Карты","Метки","Файловый менеджер","Ориентирование"})check(findDescription(getUiAutomation().getRootInActiveWindow(),label)!=null,"workspace exposes "+label);
   Object overview=Class.forName("org.rabochaya.projects.BundledTiles",true,context.getClassLoader()).getConstructor(android.content.res.AssetManager.class).newInstance(context.getAssets());
   for(int z=1;z<=3;z++){int n=1<<z;for(int x=0;x<n;x++)for(int y=0;y<n;y++){Bitmap tile=(Bitmap)call(overview,"tile",new Class[]{int.class,int.class,int.class},z,x,y);check(tile!=null&&tile.getWidth()==256&&tile.getHeight()==256,"bundled overview tile decodes "+z+"/"+x+"/"+y);tile.recycle();}}
   checkWorkspaceGlyphs(context);
   clickDescription("Меню");click("Скрыть кнопки меню");
   check(!context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0).getBoolean("show_tools",true),
       "menu action saves collapsed map dock");
   check(findDescription(getUiAutomation().getRootInActiveWindow(),"Меню")==null,"collapsed map dock hides the menu button");
   clickDescription("Свернуть / развернуть инструменты");
   check(findDescription(getUiAutomation().getRootInActiveWindow(),"Меню")!=null,"disclosure restores the menu button");
   capture("workspace-overlay");
   dockDestination("menu","Меню","Скрыть кнопки меню");
   dockDestination("maps","Карты","Карты на экране");
   dockDestination("orientation","Ориентирование","Показывать компас");
   dockDestination("files","Файловый менеджер","Работа в формате файлового менеджера");
   referenceWorkspaceActions(context);

   android.view.View mapView=(android.view.View)map();int height=mapView.getHeight();
   mapEvidence("collapse","before","Свернуть / развернуть инструменты","five tools visible");
   clickDescription("Свернуть / развернуть инструменты");check(findDescription(getUiAutomation().getRootInActiveWindow(),"Карты")==null,"collapse hides toolbar");
   Field dockField=activity.getClass().getDeclaredField("mapDock");dockField.setAccessible(true);
   android.view.View dock=(android.view.View)dockField.get(activity);
   check(dock.getWidth()==Math.round(48*activity.getResources().getDisplayMetrics().density)&&mapView.getHeight()==height,"collapsed dock keeps one target and full map height");
   mapEvidence("collapse","after","Свернуть / развернуть инструменты","single target and full map height");
   clickDescription("Свернуть / развернуть инструменты");check(findDescription(getUiAutomation().getRootInActiveWindow(),"Карты")!=null,"expand restores toolbar");
   clickDescription("Свернуть / развернуть координаты");check(!context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0).getBoolean("show_coordinates",true),"coordinate collapse persisted");
   setViewport(.4,.45,5);final Activity first=activity;runOnMainSync(new Runnable(){public void run(){first.finish();}});waitForIdleSync();launchWorkspace(id);
   final Activity reopened=activity;activity=first;stableMainMap();check(activity==reopened&&activity!=first,"stale finished launcher Activity resolves to the live reopened map");
   double[] view=(double[])call(map(),"viewport",new Class[]{});check(Math.abs(view[0]-.4)<1e-8&&Math.abs(view[1]-.45)<1e-8&&Math.abs(view[2]-5)<1e-8,"viewport restored after launcher reopen");
   check(((List)call(store,"list",new Class[]{})).size()==count,"repeat launcher does not create duplicate project");
   check(requests.get()==networkBefore,"local workspace reopen and overview do not request internet tiles");
   check(Arrays.equals(before,(byte[])call(call(store,"load",new Class[]{long.class},id),"xml",new Class[]{})),"launch and viewport preserve all object XML");
   clickDescription("Свернуть / развернуть координаты");
   mapEvidence("marks","before","Метки","ready");
   clickDescription("Метки");waitText("Поиск на карте");
   mapEvidence("marks","after","Метки","search action visible");
   mapEvidence("search","before","Поиск на карте","ready");
   click("Поиск на карте");inputs("qa_map_point");click("Найти");click("QA_MAP_POINT");waitText("QA_PRIVATE_NOTE");waitText("Путевая точка");
   mapEvidence("search","after","Поиск на карте","matching point and private note opened");
   click("Закрыть");
   checkCompactMapDock();
   clickDescription("Метки");click("Создать");click("Метка");inputs("QA_WORKSPACE_SECOND","Local note","21 31");
   Activity editorOwner=activity;
   try {
    check(getUiAutomation().setRotation(UiAutomation.ROTATION_FREEZE_90),"rotate with open point editor");
    waitForMapOrientation(android.content.res.Configuration.ORIENTATION_LANDSCAPE);
    List<android.widget.EditText> draftFields=new ArrayList<>();
    runOnMainSync(()->collectInputs(activeDialogRoot(),draftFields));
    check(activity==editorOwner&&!editorOwner.isDestroyed()&&draftFields.size()==3
      &&"QA_WORKSPACE_SECOND".contentEquals(draftFields.get(0).getText())
      &&"Local note".contentEquals(draftFields.get(1).getText())
      &&"21 31".contentEquals(draftFields.get(2).getText()),"map editor preserves all uncommitted fields on rotation");
   } finally {
    getUiAutomation().setRotation(UiAutomation.ROTATION_FREEZE_0);
    waitForMapOrientation(android.content.res.Configuration.ORIENTATION_PORTRAIT);
    getUiAutomation().setRotation(UiAutomation.ROTATION_UNFREEZE);
   }
   click("Сохранить");waitMapFeatureCount(4);
   mapWriteConflict(store,id);
   check(((List)call(call(store,"load",new Class[]{long.class},id),"features",new Class[]{boolean.class},false)).size()==4,"new toolbar retains marker creation and existing objects");
   capture("before-longpress");final android.view.View target=stableMainMap();setViewport(.5,.5,4);waitForIdleSync();check(target==(android.view.View)map()&&target.isAttachedToWindow(),"long press uses current attached map, not a replaced view");final int[] position=new int[2];final List<double[]> touchTrace=Collections.synchronizedList(new ArrayList<double[]>());runOnMainSync(new Runnable(){public void run(){target.getLocationOnScreen(position);target.setOnTouchListener(new android.view.View.OnTouchListener(){public boolean onTouch(android.view.View v,android.view.MotionEvent e){touchTrace.add(new double[]{e.getActionMasked(),e.getX(),e.getY()});return false;}});}});check(target.getWidth()>0&&target.getHeight()>0,"long press targets a laid out map");
   final long touchTime=android.os.SystemClock.uptimeMillis();android.view.MotionEvent down=android.view.MotionEvent.obtain(touchTime,touchTime,android.view.MotionEvent.ACTION_DOWN,position[0]+target.getWidth()*.7f,position[1]+target.getHeight()*.6f,0);down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);check(getUiAutomation().injectInputEvent(down,true),"touchscreen DOWN injected");down.recycle();
   Thread.sleep(android.view.ViewConfiguration.getLongPressTimeout()+300);waitText("Создать метку здесь");
   android.view.MotionEvent up=android.view.MotionEvent.obtain(touchTime,android.os.SystemClock.uptimeMillis(),android.view.MotionEvent.ACTION_UP,position[0]+target.getWidth()*.7f,position[1]+target.getHeight()*.6f,0);up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);check(getUiAutomation().injectInputEvent(up,true),"touchscreen UP injected");up.recycle();
   click("Создать метку здесь");List<android.widget.EditText> markerFields=new ArrayList<>();final String[] initial=new String[1];runOnMainSync(new Runnable(){public void run(){collectInputs(activeDialogRoot(),markerFields);initial[0]=markerFields.get(2).getText().toString();}});
   String[] coordinate=initial[0].split(" ");double expectedLon=(target.getWidth()*.2)/4096*360;Bundle trace=new Bundle();StringBuilder events=new StringBuilder();synchronized(touchTrace){for(double[] e:touchTrace)events.append(Arrays.toString(e));}trace.putString("stream","LONG_PRESS coordinates="+initial[0]+" expectedLon="+expectedLon+" size="+target.getWidth()+"x"+target.getHeight()+" viewport="+Arrays.toString((double[])call(target,"viewport",new Class[]{}))+" events="+events+"\n");sendStatus(0,trace);runOnMainSync(new Runnable(){public void run(){target.setOnTouchListener(null);}});check(!touchTrace.isEmpty(),"real long-press touch reached the current map");check(Math.abs(Double.parseDouble(coordinate[1])-expectedLon)<.001,"long press uses touched position rather than map centre");click("Отмена");
   final Activity last=activity;runOnMainSync(new Runnable(){public void run(){last.finish();}});waitForIdleSync();
   prefs.edit().putLong("last_project",Long.MAX_VALUE).commit();context.getSharedPreferences("org.rabochaya.projects.OwnedHomeActivity",0).edit().putLong("last_project",id).commit();
   check(((Long)staticCall("ProjectSession","current",new Class[]{Context.class},context))==id,"missing bookmark recovers older launcher bookmark");
   check(((List)call(store,"list",new Class[]{})).size()==count,"missing bookmark recovery preserves project count");
  }finally{
   if(activity!=null){final Activity current=activity;runOnMainSync(new Runnable(){public void run(){current.finish();}});waitForIdleSync();}
   if(id>0){call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);}call(store,"close",new Class[]{});
   prefs.edit().putLong("last_project",previous).commit();context.getSharedPreferences("org.rabochaya.projects.OwnedHomeActivity",0).edit().putLong("last_project",legacyPrevious).commit();context.getSharedPreferences("org.rabochaya.projects.LocalMapActivity",0).edit().putBoolean("show_coordinates",coordinatesPrevious).putBoolean("show_tools",toolsPrevious).commit();
  }
 }
 void editor()throws Exception{
  project=getTargetContext().getSharedPreferences("qa_maptests",0).getLong("project",-1);
  Intent i=new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",project).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(i);waitMapFeatureCount(3);
  click("Создать");click("Метка");inputs("QA_CREATED_ONE","QA_SAVED_NOTE","91 0");click("Сохранить");
  check(find(getUiAutomation().getRootInActiveWindow(),"Новый объект",true)!=null,"invalid coordinate keeps editor open");check(features().size()==3,"invalid coordinate leaves SQLite unchanged");
  inputs("QA_CREATED_ONE","QA_SAVED_NOTE","20 30 42");click("Сохранить");waitMapFeatureCount(4);
  click("Создать");click("Метка");inputs("QA_CREATED_TWO","QA_SECOND_NOTE","21 31");click("Сохранить");waitMapFeatureCount(5);check(features().size()==5,"two sequential new markers persist without crash");
  click("Создать");click("Маршрут");inputs("QA_CREATED_ROUTE","QA_ROUTE_NOTE","0 -60\n0 60");click("Сохранить");waitMapFeatureCount(6);
  click("Создать");click("Область");inputs("QA_CREATED_AREA","QA_AREA_NOTE","-10 -10\n-10 10\n10 10");click("Сохранить");waitMapFeatureCount(7);
  final Object f=feature("QA_CREATED_ONE");runOnMainSync(new Runnable(){public void run(){try{call(activity,"picked",new Class[]{f.getClass()},f);}catch(Exception e){throw new RuntimeException(e);}}});
  check(waitText("QA_SAVED_NOTE")!=null,"created point description available");click("Изменить свойства");clickDescription("Координаты метки");inputs("QA_EDITED_ONE","22 32 84","QA_EDITED_NOTE");click("OK");waitMapFeatureCount(7);
  Object edited=feature("QA_EDITED_ONE");List shapes=(List)edited.getClass().getField("shapes").get(edited);Object geometry=shapes.get(0);List rings=(List)geometry.getClass().getField("rings").get(geometry);double[] c=(double[])((List)rings.get(0)).get(0);check(c[0]==32&&c[1]==22&&c[2]==84,"edited point coordinates persisted in KML order");
  Object document=projectDocument();ByteArrayOutputStream out=new ByteArrayOutputStream();call(document,"kmz",new Class[]{OutputStream.class},out);Object parsed=codec.getMethod("read",InputStream.class,boolean.class).invoke(null,new ByteArrayInputStream(out.toByteArray()),true);check(((List)call(parsed,"features",new Class[]{boolean.class},false)).size()==7,"edited project KMZ roundtrip retains all seven objects");
  // Exercise actual midpoint hit selection, far from route endpoints and outside other areas.
  setViewport(.5,.5,3);final android.view.View view=(android.view.View)map();final int[] at=new int[2];runOnMainSync(new Runnable(){public void run(){view.getLocationOnScreen(at);}});long t=android.os.SystemClock.uptimeMillis();float x=at[0]+view.getWidth()/2f-40f/360*2048,y=at[1]+view.getHeight()/2f;
  sendPointerSync(android.view.MotionEvent.obtain(t,t,0,x,y,0));sendPointerSync(android.view.MotionEvent.obtain(t,t+100,1,x,y,0));check(waitText("QA_ROUTE_NOTE")!=null,"route midpoint tap opens its description");click("Закрыть");setViewport((10+180)/360.0,.5,4);
 }
 void stale()throws Exception{
  project=getTargetContext().getSharedPreferences("qa_maptests",0).getLong("project",-1);
  Intent i=new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.ProjectsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivitySync(i);waitText("QA_EDITED_ONE");ActivityMonitor monitor=addMonitor("org.rabochaya.projects.LocalMapActivity",null,false);click("Карта");activity=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);waitMapFeatureCount(7);
  final Object f=feature("QA_EDITED_ONE");runOnMainSync(new Runnable(){public void run(){try{call(activity,"picked",new Class[]{f.getClass()},f);}catch(Exception e){throw new RuntimeException(e);}}});click("Изменить");inputs("QA_EDITED_REFRESH","QA_REFRESHED","22 32 84");click("Сохранить");waitMapFeatureCount(7);click("К списку");check(waitText("QA_EDITED_REFRESH")!=null,"same manager activity reloads metadata edited by child map");
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());try{Object doc=call(store,"load",new Class[]{long.class},project);Object changed=call(doc,"byId",new Class[]{String.class},((org.w3c.dom.Element)f.getClass().getField("element").get(f)).getAttribute("id"));Class.forName("org.rabochaya.projects.FeatureEdits",true,getTargetContext().getClassLoader()).getMethod("metadata",org.w3c.dom.Element.class,String.class,String.class).invoke(null,changed,"QA_EDITED_ONE","QA_EDITED_NOTE");call(store,"saveDocument",new Class[]{long.class,codec},project,doc);}finally{call(store,"close",new Class[]{});}
 }
 Class<?> owned(String name)throws Exception{return Class.forName("org.rabochaya.projects."+name,true,getTargetContext().getClassLoader());}
 Object staticCall(String type,String method,Class<?>[] types,Object...values)throws Exception{return owned(type).getMethod(method,types).invoke(null,values);}
 org.w3c.dom.Element element(Object document,String id)throws Exception{return (org.w3c.dom.Element)call(document,"byId",new Class[]{String.class},id);}
 Map<String,byte[]> assets(Object document)throws Exception{return (Map<String,byte[]>)codec.getField("assets").get(document);}
 List links(Object document,String id)throws Exception{return (List)staticCall("MediaLinks","list",new Class[]{org.w3c.dom.Element.class},element(document,id));}
 String value(Object item,String field)throws Exception{return (String)item.getClass().getField(field).get(item);}
 Object link(Object doc,String point,String name)throws Exception{for(Object item:links(doc,point))if(name.equals(value(item,"name")))return item;throw new AssertionError("Missing media "+name);}
 Object mediaDocument()throws Exception{Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());try{return call(store,"load",new Class[]{long.class},getTargetContext().getSharedPreferences("qa_media",0).getLong("project",-1));}finally{call(store,"close",new Class[]{});}}
 void mediaResult(final File file)throws Exception{final Method m=activity.getClass().getDeclaredMethod("onActivityResult",int.class,int.class,Intent.class);m.setAccessible(true);runOnMainSync(new Runnable(){public void run(){try{m.invoke(activity,4401,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(file)));}catch(Exception e){throw new RuntimeException(e);}}});}
 File assetFixture(String name)throws Exception{File f=new File(getTargetContext().getExternalFilesDir(null),name);try(InputStream in=getContext().getAssets().open(name);FileOutputStream out=new FileOutputStream(f)){byte[] buffer=new byte[16384];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);}return f;}
 void openAttachment(String name,String ready)throws Exception{
  final Activity panel=activity;ActivityMonitor monitor=addMonitor("org.rabochaya.projects.MediaPlaybackActivity",null,false);click(name);click("Открыть");final Activity preview=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(preview!=null,"in-app preview opened for "+name);waitText(ready);
  if(name.endsWith(".png")){Field f=preview.getClass().getDeclaredField("bitmap");f.setAccessible(true);Bitmap b=(Bitmap)f.get(preview);check(b!=null&&Color.blue(b.getPixel(b.getWidth()/2,b.getHeight()/2))>200,"private photo decoded correctly");}
  else if(name.endsWith(".wav")){Field f=preview.getClass().getDeclaredField("audio");f.setAccessible(true);final android.media.MediaPlayer player=(android.media.MediaPlayer)f.get(preview);check(player.getDuration()>=1900,"audio prepared from private file");Thread.sleep(500);check(player.getCurrentPosition()>0,"audio playback advances");}
  else {Field f=preview.getClass().getDeclaredField("video");f.setAccessible(true);android.widget.VideoView v=(android.widget.VideoView)f.get(preview);check(v.getDuration()>=1900,"video prepared from private file");verifyVideoFrame(preview,name);}
  capture(name.endsWith(".png")?"photo":name.endsWith(".wav")?"audio":"video");
  Field temp=preview.getClass().getDeclaredField("temporary");temp.setAccessible(true);File file=(File)temp.get(preview);if(file!=null)check(file.getCanonicalPath().startsWith(getTargetContext().getCacheDir().getCanonicalPath()+File.separator),"preview temporary stays private");runOnMainSync(new Runnable(){public void run(){preview.finish();}});waitForIdleSync();Thread.sleep(500);if(file!=null)check(!file.exists(),"closing media removes temporary copy");activity=panel;
 }
 Activity recreateForStateCheck(Activity old)throws Exception{
  java.util.concurrent.CountDownLatch resumed=new java.util.concurrent.CountDownLatch(1);
  Activity[] result=new Activity[1];
  Application.ActivityLifecycleCallbacks callback=new Application.ActivityLifecycleCallbacks(){
   public void onActivityCreated(Activity activity,Bundle state){}
   public void onActivityStarted(Activity activity){}
   public void onActivityResumed(Activity activity){
    if(activity!=old&&activity.getClass()==old.getClass()){result[0]=activity;resumed.countDown();}
   }
   public void onActivityPaused(Activity activity){}
   public void onActivityStopped(Activity activity){}
   public void onActivitySaveInstanceState(Activity activity,Bundle state){}
   public void onActivityDestroyed(Activity activity){}
  };
  Application application=old.getApplication();
  runOnMainSync(()->{application.registerActivityLifecycleCallbacks(callback);old.recreate();});
  boolean recreated;
  try{recreated=resumed.await(45,java.util.concurrent.TimeUnit.SECONDS);}
  finally{runOnMainSync(()->application.unregisterActivityLifecycleCallbacks(callback));}
  check(recreated&&result[0]!=null,"activity resumed after window recreation");
  return result[0];
 }
 void media()throws Exception{
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());long id;
  try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.replace("QA_MAP_PROJECT","QA_MEDIA_PROJECT").getBytes("UTF-8"));id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_MEDIA_PROJECT");}finally{call(store,"close",new Class[]{});}getTargetContext().getSharedPreferences("qa_media",0).edit().putLong("project",id).commit();
  Intent intent=new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(intent);stableMainMap();Object doc=mediaDocument();List all=(List)call(doc,"features",new Class[]{boolean.class},false);final Object point=all.get(0);runOnMainSync(new Runnable(){public void run(){try{call(activity,"picked",new Class[]{point.getClass()},point);}catch(Exception e){throw new RuntimeException(e);}}});ActivityMonitor monitor=addMonitor("org.rabochaya.projects.AttachmentsActivity",null,false);click("Вложения");activity=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(activity!=null,"map card opens own attachment panel");waitText("Вложений: 0");
  Bitmap blue=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);blue.eraseColor(Color.BLUE);File photo1=new File(getTargetContext().getExternalFilesDir(null),"qa_photo1.png"),photo2=new File(getTargetContext().getExternalFilesDir(null),"qa_photo2.png");for(File f:new File[]{photo1,photo2})try(FileOutputStream out=new FileOutputStream(f)){blue.compress(Bitmap.CompressFormat.PNG,100,out);}blue.recycle();
  File audio=assetFixture("qa_audio.wav"),video=assetFixture("qa_video.mp4");int count=0;for(File file:new File[]{photo1,photo2,audio,video}){mediaResult(file);waitText("Вложений: "+(++count));}
  doc=mediaDocument();check(links(doc,"qa_point").size()==4&&assets(doc).size()==4,"four media attachments and their bytes saved in SQLite");
  String description=(String)codec.getMethod("text",org.w3c.dom.Element.class,String.class).invoke(null,element(doc,"qa_point"),"description");check(description.contains("<a href=\"attachments/")&&description.contains("<img src=\"attachments/"),"standard relative HTML media links added for KMZ consumers");
  click("qa_photo1.png");click("Убрать из объекта");
  activity=recreateForStateCheck(activity);
  waitText("Убрать это вложение из объекта?");
  click("Отмена");waitText("Вложений: 4");
  check(links(mediaDocument(),"qa_point").size()==4,"recreating confirmation does not remove the attachment");
  openAttachment("qa_photo1.png","Фото готово");openAttachment("qa_audio.wav","Аудио готово");openAttachment("qa_video.mp4","Видео готово");
  File huge=new File(getTargetContext().getExternalFilesDir(null),"qa_too_large.mp4");try(FileOutputStream out=new FileOutputStream(huge)){byte[] bytes=new byte[16384];for(int k=0;k<512;k++)out.write(bytes);out.write(1);}mediaResult(huge);waitText("Вложение не добавлено");check(assets(mediaDocument()).size()==4&&links(mediaDocument(),"qa_point").size()==4,"oversized input preserves earlier files and links");
  store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());SQLiteDatabase db=(SQLiteDatabase)call(store,"getWritableDatabase",new Class[]{});byte[] before=(byte[])call(mediaDocument(),"xml",new Class[]{});
  try{db.execSQL("CREATE TRIGGER qa_atomic_failure BEFORE INSERT ON payloads WHEN NEW.name<>'' BEGIN SELECT RAISE(ABORT,'qa atomic failure'); END");mediaResult(photo1);waitText("Вложение не добавлено: qa atomic failure");Object after=mediaDocument();check(Arrays.equals(before,(byte[])call(after,"xml",new Class[]{}))&&assets(after).size()==4,"SQLite transaction failure rolls back XML and all attachment rows");}finally{db.execSQL("DROP TRIGGER IF EXISTS qa_atomic_failure");call(store,"close",new Class[]{});}
  store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());try{doc=call(store,"load",new Class[]{long.class},id);org.w3c.dom.Element original=element(doc,"qa_point"),copy=(org.w3c.dom.Element)original.cloneNode(true);org.w3c.dom.NodeList children=copy.getElementsByTagName("*");for(int n=0;n<children.getLength();n++)((org.w3c.dom.Element)children.item(n)).removeAttribute("id");copy.setAttribute("id","qa_media_copy");codec.getMethod("child",org.w3c.dom.Element.class,String.class).invoke(null,copy,"name");((org.w3c.dom.Element)codec.getMethod("child",org.w3c.dom.Element.class,String.class).invoke(null,copy,"name")).setTextContent("QA_MEDIA_COPY");((org.w3c.dom.Element)call(doc,"root",new Class[]{})).appendChild(copy);staticCall("FeatureEdits","metadata",new Class[]{org.w3c.dom.Element.class,String.class,String.class},original,"QA_MEDIA_EDITED","QA_MEDIA_NEW_NOTE");call(store,"saveDocument",new Class[]{long.class,codec},id,doc);}finally{call(store,"close",new Class[]{});}
  doc=mediaDocument();check(links(doc,"qa_point").size()==4&&links(doc,"qa_media_copy").size()==4&&assets(doc).size()==4,"duplication shares bytes without losing links; editing notes keeps media");
  click("qa_photo1.png");click("Убрать из объекта");click("Убрать");waitText("Вложений: 3");doc=mediaDocument();check(links(doc,"qa_point").size()==3&&assets(doc).size()==4,"removing from original keeps file referenced by duplicate");
  final Activity panel=activity;runOnMainSync(new Runnable(){public void run(){panel.finish();}});waitForIdleSync();check(stableMainMap()!=null,"returning from attachments reloads map");
 }
 void mediaReopen()throws Exception{
  long id=getTargetContext().getSharedPreferences("qa_media",0).getLong("project",-1);Object doc=mediaDocument();check(links(doc,"qa_point").size()==3&&links(doc,"qa_media_copy").size()==4&&assets(doc).size()==4,"media links and shared file persist after process stop");
  for(String name:new String[]{"qa_photo1.png","qa_photo2.png","qa_audio.wav","qa_video.mp4"}){Object item=link(doc,"qa_media_copy",name);String path=(String)staticCall("MediaLinks","path",new Class[]{codec,String.class},doc,value(item,"href"));byte[] bytes=assets(doc).get(path);File file=new File(getTargetContext().getExternalFilesDir(null),name);MessageDigest digest=MessageDigest.getInstance("SHA-256");check(Arrays.equals(digest.digest(bytes),hash(file)),"persisted media matches source "+name);}
  ByteArrayOutputStream exported=new ByteArrayOutputStream();call(doc,"kmz",new Class[]{OutputStream.class},exported);Object parsed=codec.getMethod("read",InputStream.class,boolean.class).invoke(null,new ByteArrayInputStream(exported.toByteArray()),true);check(assets(parsed).size()==4&&links(parsed,"qa_media_copy").size()==4,"KMZ roundtrip preserves shared attachment records");for(String key:assets(doc).keySet())check(Arrays.equals(assets(doc).get(key),assets(parsed).get(key)),"KMZ payload bytes intact");
  Intent i=new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.AttachmentsActivity").putExtra("project",id).putExtra("feature","qa_media_copy").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(i);waitText("Вложений: 4");openAttachment("qa_photo2.png","Фото готово");
 }
 void mediaDelete()throws Exception{
  long id=getTargetContext().getSharedPreferences("qa_media",0).getLong("project",-1);Intent i=new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.AttachmentsActivity").putExtra("project",id).putExtra("feature","qa_media_copy").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(i);waitText("Вложений: 4");click("qa_photo1.png");click("Убрать из объекта");click("Убрать");waitText("Вложений: 3");check(assets(mediaDocument()).size()==3,"last reference removal deletes only unused private payload");
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());try{Object doc=call(store,"load",new Class[]{long.class},id);org.w3c.dom.Element original=element(doc,"qa_point");original.getParentNode().removeChild(original);call(store,"saveDocument",new Class[]{long.class,codec},id,doc);check(assets(call(store,"load",new Class[]{long.class},id)).size()==3,"deleting one duplicated point preserves shared media");doc=call(store,"load",new Class[]{long.class},id);org.w3c.dom.Element copy=element(doc,"qa_media_copy");copy.getParentNode().removeChild(copy);call(store,"saveDocument",new Class[]{long.class,codec},id,doc);check(assets(call(store,"load",new Class[]{long.class},id)).isEmpty(),"deleting last point collects owned unreferenced payloads");call(store,"remove",new Class[]{long.class},id);SQLiteDatabase db=(SQLiteDatabase)call(store,"getWritableDatabase",new Class[]{});try(android.database.Cursor c=db.rawQuery("SELECT count(*) FROM payloads WHERE project=?",new String[]{Long.toString(id)})){c.moveToFirst();check(c.getInt(0)==0,"deleting project cascades all SQLite payload rows");}}finally{call(store,"close",new Class[]{});}
  for(String name:new String[]{"qa_photo1.png","qa_photo2.png","qa_audio.wav","qa_video.mp4"})check(new File(getTargetContext().getExternalFilesDir(null),name).isFile(),"source media not deleted "+name);
 }
 void tapLocal(float x,float y)throws Exception{final android.view.View v=(android.view.View)map();int[] at=new int[2];runOnMainSync(new Runnable(){public void run(){v.getLocationOnScreen(at);}});long t=android.os.SystemClock.uptimeMillis();sendPointerSync(android.view.MotionEvent.obtain(t,t,0,at[0]+x,at[1]+y,0));sendPointerSync(android.view.MotionEvent.obtain(t,t+120,1,at[0]+x,at[1]+y,0));Thread.sleep(300);}
 List<double[]> draft()throws Exception{return (List<double[]>)call(map(),"drawingPoints",new Class[]{});}
 void drawing()throws Exception{
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());long id;
  try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)"<kml xmlns='http://www.opengis.net/kml/2.2'><Document><name>QA_DRAW_PROJECT</name></Document></kml>".getBytes("UTF-8"));id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_DRAW_PROJECT");}finally{call(store,"close",new Class[]{});}getTargetContext().getSharedPreferences("qa_drawing",0).edit().putLong("project",id).commit();
  Intent i=new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(i);stableMainMap();setViewport(.5,.5,4);click("Создать");click("Нарисовать маршрут");
  android.view.View view=(android.view.View)map();tapLocal(view.getWidth()/2f-100,view.getHeight()/2f);click("В центре");tapLocal(view.getWidth()/2f+100,view.getHeight()/2f+50);check(draft().size()==3,"map taps and center button add three draft vertices");click("Шаг назад");check(draft().size()==2,"undo removes only last draft vertex");List<double[]> expected=draft();check(expected.get(0)[0]<-8&&expected.get(0)[0]>-10&&Math.abs(expected.get(1)[0])<1e-8&&Math.abs(expected.get(1)[1])<1e-8,"draft coordinates match map projection and center");
  final Activity old=activity;final Activity[] recreated=new Activity[1];final java.util.concurrent.CountDownLatch ready=new java.util.concurrent.CountDownLatch(1);final Application.ActivityLifecycleCallbacks callbacks=new Application.ActivityLifecycleCallbacks(){public void onActivityCreated(Activity a,Bundle b){}public void onActivityStarted(Activity a){}public void onActivityResumed(Activity a){if(a!=old&&a.getClass()==old.getClass()){recreated[0]=a;ready.countDown();}}public void onActivityPaused(Activity a){}public void onActivityStopped(Activity a){}public void onActivitySaveInstanceState(Activity a,Bundle b){}public void onActivityDestroyed(Activity a){}};runOnMainSync(new Runnable(){public void run(){old.getApplication().registerActivityLifecycleCallbacks(callbacks);old.recreate();}});boolean delivered=ready.await(45,java.util.concurrent.TimeUnit.SECONDS);runOnMainSync(new Runnable(){public void run(){old.getApplication().unregisterActivityLifecycleCallbacks(callbacks);}});activity=recreated[0];check(delivered&&activity!=null&&activity!=old,"Activity recreation performed");ActivityMonitor monitor;waitText("Рисование: вершин 2");List<double[]> restored=draft();check(restored.size()==2&&Arrays.equals(expected.get(0),restored.get(0))&&Arrays.equals(expected.get(1),restored.get(1)),"unfinished drawing survives Activity recreation");
  click("Записать");final List<android.widget.EditText> fields=new ArrayList<>();runOnMainSync(new Runnable(){public void run(){collectInputs(activeDialogRoot(),fields);fields.get(0).setText("QA_DRAWN_ROUTE");fields.get(1).setText("QA_DRAWN_NOTE");}});check(fields.get(2).getText().toString().trim().split("[\r\n]+").length==2,"drawn route prefilled in coordinate editor");click("Сохранить");stableMainMap();check(call(map(),"drawingType",new Class[]{})==null,"saving ends drawing mode");
  setViewport(.5,.5,4);click("Создать");click("Нарисовать область");click("В центре");setViewport(.51,.5,4);click("В центре");setViewport(.51,.49,4);click("В центре");click("Записать");fields.clear();runOnMainSync(new Runnable(){public void run(){collectInputs(activeDialogRoot(),fields);fields.get(0).setText("QA_DRAWN_AREA");fields.get(1).setText("QA_AREA_DRAWN_NOTE");}});click("Сохранить");stableMainMap();
  click("Создать");click("Нарисовать маршрут");click("В центре");click("К списку");click("Продолжить рисование");check(draft().size()==1,"back cancellation keeps unfinished draft");click("Отмена");click("Отменить рисунок");check(call(map(),"drawingType",new Class[]{})==null,"explicit discard clears draft");
  clickDescription("Ориентирование");click("Показывать компас");
  monitor=addMonitor("org.rabochaya.projects.CompassActivity",null,false);
  final View compassPanel=(View)editorField("compassPanel");
  runOnMainSync(compassPanel::performClick);Activity compass=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(compass!=null,"map opens own compass");check(waitText("Магнитный азимут")!=null,"real Android sensor callbacks update magnetic heading");Field h=compass.getClass().getDeclaredField("heading");h.setAccessible(true);double heading=h.getDouble(compass);check(!Double.isNaN(heading)&&heading>=0&&heading<360,"magnetic heading finite and normalized");capture("compass");final Activity c=compass;runOnMainSync(new Runnable(){public void run(){c.finish();}});waitForIdleSync();stableMainMap();
 }
 void drawingReopen()throws Exception{
  long id=getTargetContext().getSharedPreferences("qa_drawing",0).getLong("project",-1);Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());try{Object doc=call(store,"load",new Class[]{long.class},id);List features=(List)call(doc,"features",new Class[]{boolean.class},false);check(features.size()==2,"saved route and area survive process stop; cancelled draft not saved");for(Object f:features){String name=(String)f.getClass().getField("name").get(f);Object geometry=((List)f.getClass().getField("shapes").get(f)).get(0);List ring=(List)((List)geometry.getClass().getField("rings").get(geometry)).get(0);if(name.equals("QA_DRAWN_AREA"))check(ring.size()==4&&Arrays.equals((double[])ring.get(0),(double[])ring.get(3)),"drawn polygon is closed with exactly three original vertices");else check(name.equals("QA_DRAWN_ROUTE")&&ring.size()==2,"drawn route retains two undo-adjusted vertices");}call(store,"remove",new Class[]{long.class},id);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},getTargetContext(),id);}finally{call(store,"close",new Class[]{});}
 }
 void verifyVideoFrame(final Activity preview,String fixture)throws Exception{
  final Field field=preview.getClass().getDeclaredField("video");field.setAccessible(true);boolean blue=false;String last="";long deadline=System.currentTimeMillis()+15000;
  while(System.currentTimeMillis()<deadline){final android.graphics.Rect rect=new android.graphics.Rect();runOnMainSync(new Runnable(){public void run(){try{((android.view.View)field.get(preview)).getGlobalVisibleRect(rect);}catch(Exception e){throw new RuntimeException(e);}}});Bitmap screen=getUiAutomation().takeScreenshot();if(screen!=null){if(rect.width()>0&&rect.height()>0){int pixel=screen.getPixel(Math.min(screen.getWidth()-1,rect.centerX()),Math.min(screen.getHeight()-1,rect.centerY()));blue=Color.blue(pixel)>180&&Color.red(pixel)<80&&Color.green(pixel)<80;}try(FileOutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),"probe_"+fixture+".png"))){screen.compress(Bitmap.CompressFormat.PNG,100,out);}screen.recycle();}AccessibilityNodeInfo error=find(getUiAutomation().getRootInActiveWindow(),"Не удалось воспроизвести видео",false);if(error!=null){last=error.getText().toString();break;}if(blue)break;Thread.sleep(250);}
  check(blue,"decoded blue video frame actually displayed: "+fixture+" "+last);
 }
 void videoProbe()throws Exception{
  final String fixture=args.getString("video_asset","qa_video.mp4");File source=assetFixture(fixture);byte[] bytes;try(InputStream in=new FileInputStream(source);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[16384];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);bytes=out.toByteArray();}
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());long id;Object item;
  try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_VIDEO_PROBE");item=staticCall("MediaLinks","add",new Class[]{codec,org.w3c.dom.Element.class,String.class,String.class,byte[].class},doc,element(doc,"qa_point"),fixture,fixture.endsWith(".webm")?"video/webm":"video/mp4",bytes);call(store,"saveDocument",new Class[]{long.class,codec},id,doc);}finally{call(store,"close",new Class[]{});}
  Intent intent=new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.MediaPlaybackActivity").putExtra("project",id).putExtra("feature","qa_point").putExtra("attachment",value(item,"id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(intent);waitText("Видео готово");verifyVideoFrame(activity,fixture);final Activity preview=activity;runOnMainSync(new Runnable(){public void run(){preview.finish();}});store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());try{call(store,"remove",new Class[]{long.class},id);}finally{call(store,"close",new Class[]{});}
 }
 void reopen()throws Exception{project=getTargetContext().getSharedPreferences("qa_maptests",0).getLong("project",-1);check(project>0,"project id retained");Intent i=new Intent();i.setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.LocalMapActivity");i.putExtra("project",project).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(i);stableMainMap();waitMapFeatureCount(7);check(waitText("Центр WGS 84: 0.000000, 10.000000")!=null,"center survives process stop");double[] v=(double[])call(map(),"viewport",new Class[]{});check(Math.abs(v[2]-4)<1e-6,"zoom survives process stop");check(feature("QA_EDITED_ONE")!=null&&feature("QA_CREATED_TWO")!=null,"created and edited markers survive process stop");Thread.sleep(2500);}
 void delete()throws Exception{project=getTargetContext().getSharedPreferences("qa_maptests",0).getLong("project",-1);Intent i=new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.ProjectsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivitySync(i);waitText("QA_MAP_POINT");click("Ещё");click("Удалить проект");click("Удалить");waitText("Локальные KML/KMZ");check(!new File(getTargetContext().getFilesDir(),"local_basemap_"+project+".mbtiles").exists(),"project deletion removes only its private basemap copy");check(new File(getTargetContext().getFilesDir(),"qa_valid.mbtiles").isFile(),"project deletion retains original map source");Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());check(!((Boolean)call(store,"exists",new Class[]{long.class},project)),"project removed from SQLite");call(store,"close",new Class[]{});}
 void capture(String mode)throws Exception{waitForIdleSync();Thread.sleep(1500);File directory=getTargetContext().getExternalFilesDir(null);if(directory==null||(!directory.isDirectory()&&!directory.mkdirs()))throw new IOException("QA shared storage unavailable; screenshot cannot be retained");Bitmap b=getUiAutomation().takeScreenshot();if(b==null)throw new IOException("QA screenshot unavailable");try{try(FileOutputStream out=new FileOutputStream(new File(directory,"map_"+mode+".png"))){if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("QA screenshot encoding failed");}}finally{b.recycle();}}
 static final java.util.concurrent.atomic.AtomicInteger requests=new java.util.concurrent.atomic.AtomicInteger();static volatile boolean failNetwork, esriDnsFailure, allDnsFailure, fixtureMissingImagery;static volatile int fixtureDelay;static volatile boolean fixtureWideTiles,fixtureHoldCoarseLabels;static final List<String> requested=Collections.synchronizedList(new ArrayList<String>());static volatile boolean conditionalSeen;
 byte[] onlineRaster()throws Exception{Bitmap b=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);b.eraseColor(Color.rgb(25,90,220));ByteArrayOutputStream out=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.PNG,100,out);b.recycle();return out.toByteArray();}
 private static byte[] solidTile(int size,int color){
  Bitmap bitmap=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
  bitmap.eraseColor(color);
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  bitmap.compress(Bitmap.CompressFormat.PNG,100,bytes);
  bitmap.recycle();
  return bytes.toByteArray();
 }
 void installTileFixture()throws Exception{final byte[] png=onlineRaster();
  final byte[] wideBase=solidTile(512,Color.rgb(25,90,220));
  final byte[] wideLabels=solidTile(512,Color.argb(96,255,0,0));
  final byte[] coarseLabels=solidTile(512,Color.argb(96,0,255,0));
  final java.util.concurrent.atomic.AtomicBoolean retryEdge=new java.util.concurrent.atomic.AtomicBoolean();
  Bitmap blank=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
  blank.eraseColor(Color.rgb(204,204,204));
  Paint whiteText=new Paint(Paint.ANTI_ALIAS_FLAG);whiteText.setColor(Color.WHITE);whiteText.setTextSize(15);
  Canvas poster=new Canvas(blank);poster.drawText("Map data not",80,121,whiteText);poster.drawText("yet available",80,137,whiteText);
  ByteArrayOutputStream blankOut=new ByteArrayOutputStream();blank.compress(Bitmap.CompressFormat.PNG,100,blankOut);blank.recycle();
  final byte[] noData=blankOut.toByteArray();Bitmap alphaImage=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);alphaImage.eraseColor(Color.argb(96,255,0,0));ByteArrayOutputStream alphaOut=new ByteArrayOutputStream();alphaImage.compress(Bitmap.CompressFormat.PNG,100,alphaOut);alphaImage.recycle();final byte[] overlay=alphaOut.toByteArray();Bitmap gradientImage=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);for(int y=0;y<256;y++)for(int x=0;x<256;x++)gradientImage.setPixel(x,y,Color.rgb(40,y,120));ByteArrayOutputStream gradientOut=new ByteArrayOutputStream();gradientImage.compress(Bitmap.CompressFormat.PNG,100,gradientOut);gradientImage.recycle();final byte[] gradient=gradientOut.toByteArray();Bitmap terrainImage=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);terrainImage.eraseColor(Color.rgb(129,214,128));ByteArrayOutputStream terrainOut=new ByteArrayOutputStream();terrainImage.compress(Bitmap.CompressFormat.PNG,100,terrainOut);terrainImage.recycle();final byte[] terrain=terrainOut.toByteArray();java.net.URL.setURLStreamHandlerFactory(new java.net.URLStreamHandlerFactory(){public java.net.URLStreamHandler createURLStreamHandler(String protocol){if(!protocol.equals("https"))return null;return new java.net.URLStreamHandler(){protected java.net.URLConnection openConnection(java.net.URL url)throws IOException{return new javax.net.ssl.HttpsURLConnection(url){final java.util.Map<String,String> headers=new java.util.HashMap<String,String>();public void setRequestProperty(String key,String value){headers.put(key.toLowerCase(java.util.Locale.US),value);}public String getRequestProperty(String key){return headers.get(key.toLowerCase(java.util.Locale.US));}
  public void connect()throws IOException{if(failNetwork)throw new IOException("QA_OFFLINE");if(allDnsFailure||(esriDnsFailure&&"services.arcgisonline.com".equals(url.getHost())))throw new java.net.UnknownHostException(url.getHost());if(!getRequestMethod().equals("GET")||getDoOutput())throw new AssertionError("only GET without body");if(getRequestProperty("User-Agent")==null||!getRequestProperty("User-Agent").startsWith("RabochayaKarta/26"))throw new AssertionError("identified user agent");if(url.toString().contains("QA_PRIVATE_NOTE")||url.toString().contains("QA_MAP_POINT"))throw new AssertionError("private object leaked");requested.add(url.toString());requests.incrementAndGet();try{if(fixtureDelay>0)Thread.sleep(fixtureDelay);}catch(InterruptedException e){throw new IOException(e);}connected=true;}
  public int getResponseCode()throws IOException{connect();String path=url.getPath();
   if(fixtureWideTiles&&path.contains("/Reference/")){
    if(path.endsWith("/tile/4/6/7")&&retryEdge.compareAndSet(false,true))return 503;
    long limit=SystemClock.uptimeMillis()+6000;
    while(path.contains("/tile/3/")&&fixtureHoldCoarseLabels&&SystemClock.uptimeMillis()<limit)
     try{Thread.sleep(25);}catch(InterruptedException interrupted){throw new IOException(interrupted);}
   }if(path.startsWith("/denied"))return 429;if(path.startsWith("/redirect"))return 302;if(path.startsWith("/revalidate")&&"qa-etag".equals(getRequestProperty("If-None-Match"))){conditionalSeen=true;return 304;}return 200;}
  public String getHeaderField(String name){if(name.equalsIgnoreCase("Cache-Control"))return url.getPath().startsWith("/no-store")?"no-store":url.getPath().startsWith("/revalidate")?"max-age=0":"max-age=604800";if(name.equalsIgnoreCase("ETag"))return "qa-etag";if(name.equalsIgnoreCase("Location"))return "https://leak.invalid/private";return null;}
  byte[] raster(){
   if(fixtureWideTiles){
    if(url.getPath().contains("/Reference/"))return url.getPath().contains("/tile/3/")?coarseLabels:wideLabels;
    if(url.getPath().contains("/World_Street_Map/"))return wideBase;
   }
   if(fixtureMissingImagery&&url.getPath().contains("/World_Imagery/MapServer/tile/3/"))
    return url.getPath().endsWith("/3/3/4")?terrain:noData;
   if(url.getPath().startsWith("/terrarium/"))return terrain;
   return url.getHost().contains("yandex")?gradient:url.getPath().contains("/Reference/")?overlay:png;
  }
  public int getContentLength(){return url.getPath().startsWith("/large")?1048577:raster().length;}
  public InputStream getInputStream(){return new ByteArrayInputStream(url.getPath().startsWith("/invalid")?new byte[]{1,2,3}:raster());}
  public void disconnect(){connected=false;}public boolean usingProxy(){return false;}public String getCipherSuite(){return "QA_FIXTURE";}public java.security.cert.Certificate[] getLocalCertificates(){return null;}public java.security.cert.Certificate[] getServerCertificates(){return new java.security.cert.Certificate[0];}
 };}};}});}
 Object source(String path,boolean downloads)throws Exception{return owned("TileSource").getConstructor(String.class,String.class,String.class,int.class,int.class,boolean.class).newInstance("QA_TILE_SOURCE","https://tiles.example.org/"+path+"/{z}/{x}/{y}.png","QA synthetic tiles",0,6,downloads);}
 Object onlineCache(Object source)throws Exception{return owned("OnlineTiles").getConstructor(Context.class,owned("TileSource")).newInstance(getTargetContext(),source);}
 Bitmap onlineTile(Object cache,int z,int x,int y,boolean network)throws Exception{return (Bitmap)call(cache,"tile",new Class[]{int.class,int.class,int.class,boolean.class},z,x,y,network);}
 void expectTileFailure(Object cache,String text)throws Exception{boolean rejected=false;try{onlineTile(cache,2,1,1,true);}catch(InvocationTargetException e){rejected=e.getCause() instanceof IOException&&e.getCause().getMessage().contains(text);}check(rejected,text);}
 AccessibilityNodeInfo findDescription(AccessibilityNodeInfo node,String description){if(node==null)return null;if(node.getContentDescription()!=null&&description.contentEquals(node.getContentDescription()))return node;for(int i=0;i<node.getChildCount();i++){AccessibilityNodeInfo found=findDescription(node.getChild(i),description);if(found!=null)return found;}return null;}
 void clickDescription(String description)throws Exception{long end=System.currentTimeMillis()+15000;while(System.currentTimeMillis()<end){AccessibilityNodeInfo node=findDescription(getUiAutomation().getRootInActiveWindow(),description);if(node!=null&&node.performAction(AccessibilityNodeInfo.ACTION_CLICK)){checks++;Thread.sleep(600);waitForIdleSync();return;}Thread.sleep(100);}capture("missing-control");throw new AssertionError("click accessible control "+description);}
 void catalogScreen()throws Exception{
  installTileFixture();Object imagery=staticCall("MapCatalog","find",new Class[]{String.class},"ESRI_WORLD_IMAGERY"),cache=onlineCache(imagery);call(cache,"clear",new Class[]{});
  try{
   int count=requests.get();
   esriDnsFailure=true;
   Bitmap preview=onlineTile(cache,3,4,3,true);
   check(preview!=null,"World Imagery resolves through the official mirror after DNS failure");
   preview.recycle();
   check(requests.get()==count+1&&requested.get(count).equals("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/3/3/4"),"fallback changes only the host");
   preview=onlineTile(cache,3,4,3,false);
   check(preview!=null&&requests.get()==count+1,"fallback raster uses the original cache entry offline");
   preview.recycle();
  }finally{esriDnsFailure=false;call(cache,"close",new Class[]{});}
  Object labels=staticCall("MapCatalog","find",new Class[]{String.class},"ESRI_PLACES_LAYER");
  Object labelsCache=onlineCache(labels);
  try{
   esriDnsFailure=true;
   int count=requests.get();
   Bitmap tile=onlineTile(labelsCache,3,4,3,true);
   check(tile!=null,"Esri reference overlay resolves through the same official host");
   tile.recycle();
   check(requests.get()==count+1&&requested.get(count).contains(
     "server.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/"),"nested service path is preserved");
  }finally{esriDnsFailure=false;call(labelsCache,"clear",new Class[]{});call(labelsCache,"close",new Class[]{});}
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());try{Object document=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));project=(Long)call(store,"insert",new Class[]{codec,String.class},document,"QA_CATALOG_SCREEN");}finally{call(store,"close",new Class[]{});}
  staticCall("OnlineMapSettings","select",new Class[]{Context.class,String.class,long.class},getTargetContext(),"GMAPS",project);getTargetContext().getSharedPreferences("catalog-ui",0).edit().clear().commit();int before=requests.get();File directory=new File(getTargetContext().getFilesDir(),"tile-cache");int files=directory.list().length;
  final Intent intent=new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.MapCatalogActivity").putExtra("project",project).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);activity=startActivitySync(intent);waitText("54 источника");clickDescription("ESRI Community Maps");waitText("Кеш: 1 тайлов");check(requests.get()==before,"browsing catalogue makes no tile requests");check(directory.list().length==files,"cache statistics do not create empty databases for untouched maps");check("GMAPS".equals(getTargetContext().getSharedPreferences("online-map",0).getString("catalog","")),"expanding group does not change selected source");
  ActivityMonitor monitor=addMonitor("org.rabochaya.projects.MapCatalogActivity",null,false);runOnMainSync(new Runnable(){public void run(){activity.recreate();}});Activity reopened=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(reopened!=null,"catalogue recreates after configuration change");activity=reopened;waitText("Кеш: 1 тайлов");check(getTargetContext().getSharedPreferences("catalog-ui",0).getBoolean("expanded_ESRI Community Maps",false),"expanded groups survive activity recreation");
  clickDescription("Действия каталога");click("Показать только карты с кешем");waitText("Показаны карты с сохранёнными тайлами");check(findDescription(getUiAutomation().getRootInActiveWindow(),"Google Maps")==null,"cached-only filter hides group without cache");check(findDescription(getUiAutomation().getRootInActiveWindow(),"ESRI Community Maps")!=null,"cached-only filter retains cached group");
  clickDescription("Действия каталога");click("Свернуть все группы");check(findDescription(getUiAutomation().getRootInActiveWindow(),"Действия: ESRI — спутник")==null,"collapse all hides cards without removing data");clickDescription("ESRI Community Maps");waitText("Кеш: 1 тайлов");clickDescription("Действия: ESRI — спутник");click("Сведения об источнике");waitText("Масштабы:");click("Закрыть");check(requests.get()==before,"details and cache filter stay offline");capture("catalogscreen-restored");
  File imageryCache=new File(directory,imagery.getClass().getField("id").get(imagery)+".mbtiles");
  byte[] beforeCancel=hash(imageryCache);
  clickDescription("Действия: ESRI — спутник");
  waitText("Очистить кэш");
  mapEvidence("catalog-cache-action","after","Действия: ESRI — спутник","reference cache action");
  click("Очистить кэш");
  String question="Удалить все сохранённые данные этой карты?";
  String message=waitText(question).getText().toString();
  check(question.equals(message.split("\n",2)[0]),"cache confirmation starts with the exact reference question");
  mapEvidence("catalog-cache-confirmation","after","Очистить кэш","reference confirmation text");
  click("Отмена");
  waitText("Кеш: 1 тайлов");
  check(Arrays.equals(beforeCancel,hash(imageryCache)),"cancelling cache clear preserves identical cache bytes");
  cache=onlineCache(imagery);
  try{
   check((Boolean)call(cache,"contains",new Class[]{int.class,int.class,int.class},3,4,3),
      "the same cached tile remains at z=3, x=4, y=3");
  }finally{call(cache,"close",new Class[]{});}
  check(requests.get()==before,"cancelling cache clear does not fetch another tile");
  clickDescription("ESRI — спутник");waitForIdleSync();check("ESRI_WORLD_IMAGERY".equals(getTargetContext().getSharedPreferences("online-map",0).getString("catalog","")),"map card selects original source identifier");check(requests.get()==before,"selection alone in catalogue does not download tiles");
  activity=startActivitySync(new Intent(intent).putExtra("layer_pick",true));
  waitText("Кеш: 1 тайлов");
  clickDescription("Действия: ESRI — спутник");
  waitText("Добавить как слой");
  mapEvidence("catalog-layer-action","after","Действия: ESRI — спутник","reference action in the layer picker");
  click("Отмена");
  clickDescription("Закрыть онлайн-карты");
  check(requests.get()==before,"returning from layer source actions stays offline");
  final Activity panel=startActivitySync(new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.OnlineMapActivity").putExtra("project",project).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));activity=panel;monitor=addMonitor("org.rabochaya.projects.MapCatalogActivity",null,false);click("Все исходные карты и наборы");activity=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(activity!=null,"cache screen opens restored catalogue");waitText("Кеш: 1 тайлов");clickDescription("Действия: ESRI — спутник");monitor=addMonitor("org.rabochaya.projects.CacheExportActivity",null,false);click("Экспорт кеша MBTiles");final Activity exporter=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(exporter!=null,"card export action reaches actual exporter");activity=exporter;check(!waitText("Сохранить MBTiles").isEnabled(),"restricted source visibly blocks the file picker");check(requests.get()==before,"export action opening has no network side effects");cache=onlineCache(imagery);check(((long[])call(cache,"stats",new Class[]{}))[0]==1,"catalogue actions preserve cached tile");call(cache,"close",new Class[]{});runOnMainSync(new Runnable(){public void run(){exporter.finish();panel.finish();}});
  allDnsFailure=true;
  activity=startActivitySync(new Intent().setClassName(getTargetContext().getPackageName(),
    "org.rabochaya.projects.LocalMapActivity").putExtra("project",project).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  stableMainMap();
  setViewport(.5,.5,2);
  check(awaitDescription("Ошибка загрузки карты"),"network failure is indicated by a compact control");
  check(waitText("Source: Esri")!=null,"tile errors preserve provider attribution");
  capture("catalog-dns-notice");
  clickDescription("Ошибка загрузки карты");
  waitText("Не удалось найти сервер карты");
  int beforeRetry=requests.get();
  allDnsFailure=false;
  click("Повторить");
  long deadline=android.os.SystemClock.uptimeMillis()+8000;
  while(requests.get()==beforeRetry&&android.os.SystemClock.uptimeMillis()<deadline)Thread.sleep(100);
  check(requests.get()>beforeRetry,"retry requests missing tiles again without changing source");
  check(findDescription(getUiAutomation().getRootInActiveWindow(),"Ошибка загрузки карты")==null,"resolved failure leaves no overlay");
  capture("catalog-dns-recovered");
  Context context=getTargetContext();
  staticCall("OnlineMapSettings","select",new Class[]{Context.class,String.class,long.class},context,"USGSIMGTOPO",project);
  monitor=addMonitor("org.rabochaya.projects.OnlineMapActivity",null,false);
  clickDescription("Карты");
  click("Кеш / онлайн");
  activity=waitForMonitorWithTimeout(monitor,45000);
  removeMonitor(monitor);
  check(activity!=null,"selected retired source opens through the real map menu");
  waitText("Поставщик завершил онлайн-доступ");
  check(!waitText("Загружать тайлы из интернета").isEnabled(),"retired source disables its website toggle");
  check(find(getUiAutomation().getRootInActiveWindow(),"Скачать область в кеш",true)==null,"retired service offers no download action");
  click("Показать выбранную карту");
  stableMainMap();
  capture("catalog-retired-cache-only");
  catalogDeviceMaps(project);


 }
 void catalogDeviceMaps(long owner)throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  MapLayersChecks layers=new MapLayersChecks(this);
  File input=tiles("catalog-device-fixture.mbtiles",true,true);
  try{
   staticCall("OnlineMapSettings","select",new Class[]{Context.class,String.class,long.class},
     context,"ESRI_WORLD_STREETS",owner);
   context.getSharedPreferences("online-map",0).edit().putBoolean("network",false).commit();
   Object online=staticCall("MapCatalog","find",new Class[]{String.class},"ESRI_WORLD_STREETS");
   layers.fill(online,Color.BLUE);
   layers.main(owner);
   setViewport(.5,.5,2);
   layers.pixel(Color.BLUE);
   byte[] original=(byte[])call(call(store,"load",new Class[]{long.class},owner),"xml",new Class[]{});
   int calls=requests.get();

   openDeviceMapCatalogue();
   click("Высота над уровнем моря");waitText("Управление DEM");
   mapEvidence("catalog-tree-dem","after","Высота над уровнем моря","local DEM branch");
   Activity catalog=activity;
   ActivityMonitor dem=addMonitor("org.rabochaya.projects.DemActivity",null,false);
   try{
    click("Управление DEM");
    check(waitForMonitorWithTimeout(dem,10000)!=null,"elevation branch reaches actual HGT management");
   }finally{removeMonitor(dem);}
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   activity=catalog;
   waitText("Управление DEM");
   click("Память устройства");waitText("Выбрать файл карты");
   mapEvidence("catalog-tree-storage","after","Память устройства","file chooser and format actions");
   click("Онлайн-карты");waitText("Показаны карты с сохранёнными тайлами");
   mapEvidence("catalog-tree-online","after","Онлайн-карты","current catalog and cache");
   click("Память устройства");

   Bitmap image=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
   ByteArrayOutputStream png=new ByteArrayOutputStream();
   try{image.eraseColor(Color.MAGENTA);image.compress(Bitmap.CompressFormat.PNG,100,png);}
   finally{image.recycle();}
   try(SQLiteDatabase tiles=SQLiteDatabase.openDatabase(input.getPath(),null,0)){
    tiles.execSQL("UPDATE tiles SET tile_data=?",new Object[]{png.toByteArray()});
   }
   byte[] map=GeoTiffChecks.read(input);
   writeDeviceFixture(LifecycleFixtureProvider.TILES,map);
   pickDeviceMap("Выбрать файл карты",new Intent().setData(LifecycleFixtureProvider.TILES));
   click("Добавить как слой");
   stableMainMap(owner,15000);
   layers.pixel(Color.MAGENTA);
   Object stacked=layers.f(layers.stored(owner),"composition");
   List stack=(List)layers.f(stacked,"layers");
   check(stack.size()==2&&"ESRI_WORLD_STREETS".equals(layers.f(stack.get(0),"key")),"file is stacked above the previous online source");
   String imported=(String)layers.f(stack.get(1),"key");
   File copied=new File(context.getFilesDir(),"local_overlay_"+owner+"_"+imported+".mbtiles");
   check(Arrays.equals(map,GeoTiffChecks.read(copied)),"local map has a separate validated project copy");
   clickDescription("Карты");click("Карты на экране");waitText("Карты на экране");
   clickDescription("Скрыть слой · device-map.mbtiles");
   layers.pixel(Color.BLUE);
   clickDescription("Показать слой · device-map.mbtiles");
   layers.pixel(Color.MAGENTA);
   clickDescription("Непрозрачность · device-map.mbtiles");
   waitText("Непрозрачность · device-map.mbtiles");
   android.widget.SeekBar opacity=layers.seek((android.view.View)editorField("layersPanel"));
   runOnMainSync(()->opacity.setProgress(50));
   layers.pixel(Color.rgb(128,0,255));
   clickDescription("Применить непрозрачность");
   waitText("50 % непрозрачн.");
   layers.pixel(Color.rgb(128,0,255));
   mapEvidence("catalog-device-overlay","after","device-map.mbtiles","local layer and online map are separate");
   clickDescription("Непрозрачность · device-map.mbtiles");
   waitText("Непрозрачность · device-map.mbtiles");
   android.widget.SeekBar restore=layers.seek((android.view.View)editorField("layersPanel"));
   runOnMainSync(()->restore.setProgress(100));
   clickDescription("Применить непрозрачность");
   waitText("Карты на экране");
   clickDescription("Закрыть панель карт");

   openDeviceMapCatalogue();
   click("Память устройства");
   writeDeviceFixture(LifecycleFixtureProvider.INVALID_MAP,new byte[]{1,2,3});
   byte[] before=layers.encoded(layers.f(layers.stored(owner),"composition"));
   pickDeviceMap("Выбрать файл карты",new Intent().setData(LifecycleFixtureProvider.INVALID_MAP));
   click("Добавить как слой");waitText("Недопустимый размер MBTiles");
   check(Arrays.equals(before,layers.encoded(layers.f(layers.stored(owner),"composition"))),
     "invalid file preserves the complete working stack");
   click("Закрыть");
   writeDeviceFixture(LifecycleFixtureProvider.TIFF,GeoTiffFixtures.image(true,4326,1,1,true));
   pickDeviceMap("Выбрать файл карты",new Intent().setData(LifecycleFixtureProvider.TIFF));
   click("Добавить как слой");stableMainMap(owner,15000);
   assertDeviceMapLayer(layers,owner,2,"device-map.tif");

   openDeviceMapCatalogue();
   click("Память устройства");
   writeDeviceFixture(LifecycleFixtureProvider.OZI,
     OziFixtures.map("device-map.png",256,256,new double[]{.001,0,2,0,-.001,1}).getBytes("UTF-8"));
   writeDeviceFixture(LifecycleFixtureProvider.OZI_IMAGE,png.toByteArray());
   ClipData pair=ClipData.newRawUri("image",LifecycleFixtureProvider.OZI_IMAGE);
   pair.addItem(new ClipData.Item(LifecycleFixtureProvider.OZI));
   Intent oziResult=new Intent();
   oziResult.setClipData(pair);
   pickDeviceMap("Выбрать карту OziExplorer",oziResult);
   click("Добавить как слой");stableMainMap(owner,15000);
   assertDeviceMapLayer(layers,owner,3,"device-map.map");
   layers.main(owner);
   setViewport(.5,.5,2);
   layers.pixel(Color.MAGENTA);
   openDeviceMapCatalogue();
   click("Память устройства");
   pickDeviceMap("Выбрать файл карты",new Intent().setData(LifecycleFixtureProvider.TIFF));
   click("Открыть отдельно");stableMainMap(owner,15000);
   List after=(List)layers.f(layers.f(layers.stored(owner),"composition"),"layers");
   check(after.size()==5&&Boolean.FALSE.equals(layers.f(after.get(0),"visible"))
     &&Boolean.TRUE.equals(layers.f(after.get(4),"visible"))&&copied.isFile(),
     "opening separately hides previous layers while retaining their files");
   double[] closeup=(double[])call(map(),"viewport",new Class[]{});
   double lon=(Double)staticCall("MapMath","lon",new Class[]{double.class},closeup[0]);
   check(lon>2&&lon<2.04,"separate opening fits the actual GeoTIFF extent");
   check(requests.get()==calls,"local catalogue branches and imports make no tile requests with network off");
   context.getSharedPreferences("online-map",0).edit().remove("network").commit();
   openDeviceMapCatalogue();
   clickDescription("Действия: ESRI — спутник");
   mapEvidence("catalog-add-online-overlay","after","Добавить как слой","the main catalogue offers adding an online map to the stack");
   click("Добавить как слой");stableMainMap(owner,15000);
   check(context.getSharedPreferences("online-map",0).getBoolean("network",false),
     "adding the first online layer enables viewing tile requests");
   List withOnline=(List)layers.f(layers.f(layers.stored(owner),"composition"),"layers");
   check(withOnline.size()==6&&"ESRI_WORLD_IMAGERY".equals(layers.f(withOnline.get(5),"key"))
     &&Boolean.TRUE.equals(layers.f(withOnline.get(4),"visible")),"adding an online source retains the visible local map");
   Activity manager=layers.manager();
   ActivityMonitor layerCatalog=addMonitor("org.rabochaya.projects.MapCatalogActivity",null,false);
   try{
    click("Добавить слой");click("Из каталога");
    activity=waitForMonitorWithTimeout(layerCatalog,15000);
    check(activity!=null,"the layer manager opens the catalogue for device maps");
   }finally{removeMonitor(layerCatalog);}
   click("Память устройства");
   pickDeviceMap("Выбрать файл карты",new Intent().setData(LifecycleFixtureProvider.TILES));
   check(!visibleText("Открыть отдельно"),"the layer picker only adds to the current composition");
   click("Добавить как слой");
   activity=manager;
   waitText("device-map.mbtiles");
   assertDeviceMapLayer(layers,owner,6,"device-map.mbtiles");
   check(Arrays.equals(original,(byte[])call(call(store,"load",new Class[]{long.class},owner),"xml",new Class[]{})),
     "catalogue import and reopening leave project objects unchanged");
  }finally{input.delete();call(store,"close",new Class[]{});}
 }

 void openDeviceMapCatalogue()throws Exception{
  ActivityMonitor monitor=addMonitor("org.rabochaya.projects.MapCatalogActivity",null,false);
  try{
   clickDescription("Карты");click("Доступные карты");
   activity=waitForMonitorWithTimeout(monitor,10000);
   check(activity!=null,"real map menu opens the available maps tree");
   waitText("Доступные карты");
  }finally{removeMonitor(monitor);}
 }

 void writeDeviceFixture(Uri uri,byte[] content)throws IOException{
  try(OutputStream output=getTargetContext().getContentResolver().openOutputStream(uri,"wt")){
   if(output==null)throw new IOException("Synthetic file unavailable");
   output.write(content);
  }
 }

 void pickDeviceMap(String label,Intent result)throws Exception{
  IntentFilter local=new IntentFilter(Intent.ACTION_OPEN_DOCUMENT);
  local.addCategory(Intent.CATEGORY_OPENABLE);
  local.addDataType("*/*");
  ActivityMonitor picker=addMonitor(local,new ActivityResult(Activity.RESULT_OK,result),true);
  try{
   click(label);
   if(label.equals("Выбрать файл карты")){
    waitText("Карты на устройстве");
    clickDescription("Действия папки");clickDescription("Файлы Android");
   }else click("Файлы Android");
   waitText("Добавить как слой");
   check(picker.getHits()==1,"catalogue receives a document chosen through Android storage");
  }finally{removeMonitor(picker);}
 }

 // A label in the native library is a TextView. The ListView row owns both gestures.
 private void libraryRow(String name,boolean hold)throws Exception{
  AccessibilityNodeInfo row=waitText(name);
  while(row!=null&&!(hold?row.isLongClickable():row.isClickable()))row=row.getParent();
  int action=hold?AccessibilityNodeInfo.ACTION_LONG_CLICK:AccessibilityNodeInfo.ACTION_CLICK;
  check(row!=null&&row.isEnabled()&&row.isVisibleToUser()&&row.performAction(action),
    (hold?"hold ":"tap ")+name+" in the file list");
  Thread.sleep(600);
  waitForIdleSync();
 }

 // Same fictional landscape as the approved tablet concept, only in the test APK.
 private void multiCamScreens()throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  long id=-1;
  try{
   Object doc;
   try(InputStream input=getContext().getAssets().open("multicam.kml")){
    ByteArrayOutputStream data=new ByteArrayOutputStream();
    byte[] buffer=new byte[4096];
    for(int count;(count=input.read(buffer))!=-1;)data.write(buffer,0,count);
    doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)data.toByteArray());
   }
   id=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"Долина реки");
   File tiles=new File(context.getFilesDir(),"local_basemap_"+id+".mbtiles");
   try(InputStream input=getContext().getAssets().open("multicam.jpg");
       SQLiteDatabase db=SQLiteDatabase.openOrCreateDatabase(tiles,null)){
    Bitmap image=BitmapFactory.decodeStream(input);
    db.execSQL("CREATE TABLE tiles(zoom_level INTEGER,tile_column INTEGER,tile_row INTEGER,tile_data BLOB,PRIMARY KEY(zoom_level,tile_column,tile_row))");
    for(int y=0;y<4;y++)for(int x=0;x<6;x++){
     Bitmap tile=Bitmap.createBitmap(image,x*256,y*256,256,256);
     ByteArrayOutputStream data=new ByteArrayOutputStream();
     tile.compress(Bitmap.CompressFormat.JPEG,95,data);
     db.execSQL("INSERT INTO tiles VALUES(16,?,?,?)",new Object[]{32765+x,32769-y,data.toByteArray()});
     tile.recycle();
    }
    image.recycle();
   }
   Activity owner=new MapLayersChecks(this).main(id);
   setViewport(.5,.5,16);
   View surface=stableMainMap();
   float x=surface.getWidth()/2f,y=surface.getHeight()/2f;
   Method shorten=owned("LocalMapView").getDeclaredMethod("shortName",String.class);
   shorten.setAccessible(true);
   check("12345678901234567🗺…".equals(shorten.invoke(null,"12345678901234567🗺ABC")),"long map text ends on a complete Unicode code point");
   mapEvidence("mc-01-map","after","Карта","local fixture at zoom 16");
   tapLocal(x,y);waitText("Новая метка…");
   mapEvidence("mc-02-center","after","Прицел","three primary actions");
   click("Новая метка…");waitText("Путевая точка");
   mapEvidence("mc-03-create","after","Новая метка","local creation commands");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   tapLocal(x,y);click("Инструменты…");waitText("Измерение");
   mapEvidence("mc-04-tools","after","Инструменты","measurement and coordinate actions");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   clickDescription("Метки");click("Опции");waitText("Названия меток");
   mapEvidence("mc-05-options","after","Метки","expanded dock");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   double[] centre=(double[])call(map(),"viewport",new Class[]{});
   check(activity==owner&&Math.abs(centre[0]-.5)<1e-7&&Math.abs(centre[1]-.5)<1e-7,"menus retain the map centre");
   tapLocal(x+291,y-42);
   clickDescription("Открыть карточку · Мост");waitText("Центрировать");
   expandWaypointCard(surface);waitText("МЕСТОПОЛОЖЕНИЕ");
   mapEvidence("mc-06-card","after","Мост","labelled waypoint shortcuts");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);stableMainMap();
   clickDescription("Метки");click("Метки на экране");waitText("Мост");
   mapEvidence("mc-07-list","after","Метки на экране","single points and a route");
   click("Мост");waitText("Центрировать");
   mapEvidence("mc-08-context","after","Мост","selected waypoint commands");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("Метки на экране");
  }finally{
   if(activity!=null){Activity current=activity;runOnMainSync(current::finish);activity=null;}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }

 void localMarksStorage()throws Exception{
  multiCamScreens();
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  long id=-1;
  Activity library=null;
  try{
   Object document=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   id=(Long)call(store,"insert",new Class[]{codec,String.class},document,"QA_LOCAL_MARKS_LIBRARY");
   Activity owner=new MapLayersChecks(this).main(id);
   double[] viewport;
   ActivityMonitor editor=addMonitor("org.rabochaya.projects.KmlExplorerActivity",null,false);
   try{
    clickDescription("Файловый менеджер");click("Работа в формате файлового менеджера");
    activity=waitForMonitorWithTimeout(editor,15000);
    check(activity!=null,"explicit utility entry opens the embedded two-pane editor directly");
    android.webkit.WebView web=(android.webkit.WebView)editorField("explorer");
    awaitExplorer(web,"document.querySelectorAll('section article').length===2");
    mapEvidence("marks-utility","after","Проводник KML","isolated offline two-pane utility");
    sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
    activity=owner;stableMainMap();
   }finally{removeMonitor(editor);}
   ActivityMonitor marks=addMonitor("org.rabochaya.projects.LocalMarksActivity",null,false);
   try{
    clickDescription("Метки");click("Метки на экране");waitText("Метки на экране");
    viewport=(double[])call(map(),"viewport",new Class[]{});
    clickDescription("Локальные метки");
    library=waitForMonitorWithTimeout(marks,15000);
   }finally{removeMonitor(marks);}
   check(library!=null,"the on-screen marks panel opens the native local marks library");
   waitText("Несортированные метки");waitText("Импортированные метки");waitText("Экспортированные метки");
   mapEvidence("local-marks-root","after","Локальные метки","app-owned mark folders");
   click("Выбрать проводник");waitText("Файлы Android");waitText("Другой файловый менеджер");
   mapEvidence("marks-storage-choice","after","Выбрать проводник","native tree or one explicit file");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("Несортированные метки");
   ActivityMonitor tree=addMonitor(new IntentFilter(Intent.ACTION_OPEN_DOCUMENT_TREE),
     new ActivityResult(Activity.RESULT_CANCELED,null),true);
   try{
    click("АКТИВИРОВАТЬ");waitText("Импортированные метки");
    check(tree.getHits()==1,"device folder access requires an explicit Android grant");
    clickDescription("Меню локальных меток");waitText("Медиафайлы");
    mapEvidence("mc-storage","after","Локальные метки","four storage locations");
    clickDescription("Медиафайлы");
    check(tree.getHits()==2,"the media root requests its own Android folder grant");
   }finally{removeMonitor(tree);}
   library.getPreferences(0).edit().putString("mediaTree",LifecycleFixtureProvider.MAP_TREE.toString()).commit();
   clickDescription("Меню локальных меток");clickDescription("Медиафайлы");
   waitText("QA-folder");check(!visibleText("readme.txt")&&!visibleText("device-map.mbtiles"),"mark browser filters unsupported files");
   check(library.getPreferences(0).getString("deviceTree",null)==null,
     "the chosen media folder is separate from the device folder");
   clickDescription("Меню локальных меток");clickDescription("Мои метки");
   libraryRow("Несортированные метки",false);waitText("Метки текущего проекта");
   ActivityMonitor projectMarks=addMonitor("org.rabochaya.projects.ObjectManagerActivity",null,false);
   try{
    click("Метки текущего проекта");
    check(waitForMonitorWithTimeout(projectMarks,12000)!=null,"unsorted draft marks open the current project");
    waitText("QA_MAP_POINT");
    sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
    waitText("Метки текущего проекта");
   }finally{removeMonitor(projectMarks);}
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);

   libraryRow("Импортированные метки",false);
   createLocalMarksFolder("QA исходная");
   libraryRow("QA исходная",false);
   createLocalMarksFolder("QA вложенная");
   libraryRow("QA вложенная",false);
   byte[] content=XML.getBytes("UTF-8");
   writeDeviceFixture(LifecycleFixtureProvider.KML,content);
   IntentFilter open=new IntentFilter(Intent.ACTION_OPEN_DOCUMENT);
   open.addCategory(Intent.CATEGORY_OPENABLE);open.addDataType("*/*");
   ActivityMonitor importFile=addMonitor(open,new ActivityResult(Activity.RESULT_OK,
     new Intent().setData(LifecycleFixtureProvider.KML)),true);
   String file="lifecycle-explorer.kml";
   try{
    clickDescription("Действия папки");clickDescription("Импортировать");waitText(file);
    check(importFile.getHits()==1,"library import uses the explicitly selected document");
   }finally{removeMonitor(importFile);}
   File folder=new File(context.getFilesDir(),"local-marks/Импортированные метки/QA исходная");
   File source=new File(folder,"QA вложенная/"+file);
   File destination=new File(folder,file);
   check(source.isFile(),"the file was saved in the selected nested app folder");
   libraryRow(file,false);waitText("Открыть отдельно");waitText("Показать на карте");
   mapEvidence("marks-open-choice","after","Показать на карте","a file opens without entering the two-pane utility");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText(file);
   libraryRow(file,true);
   waitText("Вырезать");mapEvidence("mc-09-file","after","Файл","separate copy and cut glyphs");
   clickDescription("Вырезать");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("QA вложенная");
   clickDescription("Действия папки");waitText("Вставить здесь");
   mapEvidence("mc-10-folder","after","Папка","paste with active clipboard");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   click("Вставить здесь");waitText(file);
   File expected=new File(context.getFilesDir(),"qa-local-marks-original.kml");
   try(FileOutputStream fileOutput=new FileOutputStream(expected)){fileOutput.write(content);}
   check(!source.exists()&&destination.isFile()&&Arrays.equals(hash(expected),hash(destination)),
     "moving a local file keeps every byte and removes its old copy");
   mapEvidence("local-marks-moved","after","Вставить здесь","verified file in its new folder");
   clickDescription("Действия папки");clickDescription("Расположение папки");
   waitText(destination.getParentFile().getCanonicalPath());
   click("Закрыть");
   IntentFilter save=new IntentFilter(Intent.ACTION_CREATE_DOCUMENT);
   save.addCategory(Intent.CATEGORY_OPENABLE);
   save.addDataType("application/vnd.google-earth.kml+xml");
   ActivityMonitor export=addMonitor(save,new ActivityResult(Activity.RESULT_OK,
     new Intent().setData(LifecycleFixtureProvider.COPY_KML)),true);
   try{
    libraryRow(file,true);
    clickDescription("Сохранить копию…");waitText("Копия сохранена");
    try(InputStream input=context.getContentResolver().openInputStream(LifecycleFixtureProvider.COPY_KML)){
     byte[] saved=new byte[content.length];new DataInputStream(input).readFully(saved);
     check(export.getHits()==1&&Arrays.equals(saved,content)&&input.read()==-1,"external copy preserves the exact file bytes");
    }
    check(destination.isFile()&&Arrays.equals(hash(expected),hash(destination)),"saving a copy preserves the local file");
    mapEvidence("local-marks-copy","after","Копия сохранена","file copied through the Android create-document picker");
   }finally{removeMonitor(export);}

   library.getPreferences(0).edit().putString("deviceTree",LifecycleFixtureProvider.MAP_TREE.toString()).commit();
   clickDescription("Закрыть локальные метки");
   activity=owner;stableMainMap();
   // LocalMapActivity.settled stores x and y as double strings and zoom as a float.
   double[] returned=(double[])call(map(),"viewport",new Class[]{});
   check(viewport[0]==returned[0]&&viewport[1]==returned[1],"the native library retains the exact map centre");
   check(returned[2]==viewport[2]||returned[2]==(double)(float)viewport[2],
     "restored zoom must match the saved precision: "+viewport[2]+" -> "+returned[2]);
   openDeviceMapCatalogue();
   click("Память устройства");click("Выбрать файл карты");
   waitText("Карты на устройстве");waitText("device-map.mbtiles");check(!visibleText("readme.txt"),"map browser hides unrelated documents");
   mapEvidence("device-map-library","after","Память устройства","embedded browser shows all sibling files from its remembered folder");
   libraryRow("QA-folder",false);waitText("second-map.mbtiles");
   libraryRow("second-map.mbtiles",false);waitText("Добавить как слой");click("Отмена");
   check(waitText("Выбрать файл карты")!=null,"the selected file returns directly to the existing map import flow");
   click("Выбрать файл карты");waitText("second-map.mbtiles");waitText("neighbor-map.mbtiles");
   mapEvidence("device-map-return-folder","after","Выбрать файл карты","the same subfolder and its neighboring maps reopen");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("device-map.mbtiles");
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitText("Выбрать файл карты");
  }finally{
   Activity child=library;
   if(child!=null)runOnMainSync(child::finish);
   if(activity!=null){Activity current=activity;runOnMainSync(current::finish);}
   if(id>0)call(store,"remove",new Class[]{long.class},id);
   call(store,"close",new Class[]{});
  }
 }

 private void createLocalMarksFolder(String name)throws Exception{
  clickDescription("Действия папки");clickDescription("Создать папку");inputs(name);click("OK");waitText(name);
 }

 void assertDeviceMapLayer(MapLayersChecks composition,long project,int index,String name)throws Exception{
  List stack=(List)composition.f(composition.f(composition.stored(project),"composition"),"layers");
  check(stack.size()==index+1&&name.equals(composition.f(stack.get(index),"name")),"converted map retains its own layer and display name");
  String key=(String)composition.f(stack.get(index),"key");
  File file=new File(getTargetContext().getFilesDir(),"local_overlay_"+project+"_"+key+".mbtiles");
  Object reader=tilesClass.getConstructor(File.class).newInstance(file);
  call(reader,"close",new Class[]{});
  check(file.isFile(),"converted map is readable as an independent local raster");
 }

 void pgdMap()throws Exception{
  Context context=getTargetContext();
  Object store=storeClass.getConstructor(Context.class).newInstance(context);
  MapLayersChecks layers=new MapLayersChecks(this);
  File fixture=new File(context.getFilesDir(),"qa-synthetic.pgd");
  long owner=-1;
  try{
   Object document=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));
   owner=(Long)call(store,"insert",new Class[]{codec,String.class},document,"QA_PGD_MAP");
   byte[] original=(byte[])call(call(store,"load",new Class[]{long.class},owner),"xml",new Class[]{});
   staticCall("OnlineMapSettings","select",new Class[]{Context.class,String.class,long.class},context,"ESRI_WORLD_STREETS",owner);
   context.getSharedPreferences("online-map",0).edit().putBoolean("network",false).commit();
   layers.fill(staticCall("MapCatalog","find",new Class[]{String.class},"ESRI_WORLD_STREETS"),Color.BLUE);
   Activity mapActivity=layers.main(owner);
   setViewport(.625,.375,2);layers.pixelNearCenter(Color.BLUE);

   PgdFixture.write(fixture,pgdPng(Color.MAGENTA),false,"EPSG:1024");
   byte[] source=GeoTiffChecks.read(fixture);
   writeDeviceFixture(LifecycleFixtureProvider.PGD,source);
   openDeviceMapCatalogue();click("Память устройства");
   pickDeviceMap("Выбрать файл карты",new Intent().setData(LifecycleFixtureProvider.PGD));
   click("Добавить как слой");stableMainMap(owner,15000);
   assertDeviceMapLayer(layers,owner,1,"device-map.pgd");
   List stack=(List)layers.f(layers.f(layers.stored(owner),"composition"),"layers");
   check("ESRI_WORLD_STREETS".equals(layers.f(stack.get(0),"key")),"PGD preserves the cached online basemap");
   String imported=(String)layers.f(stack.get(1),"key");
   File copied=new File(context.getFilesDir(),"local_overlay_"+owner+"_"+imported+".mbtiles");
   Object reader=tilesClass.getConstructor(File.class).newInstance(copied);
   try{
    Bitmap detail=(Bitmap)call(reader,"tile",new Class[]{int.class,int.class,int.class},6,20,19);
    check(detail!=null&&detail.getPixel(120,120)==Color.MAGENTA,"same raster is stored at the finer PGD zoom and its own address");
    detail.recycle();
    check(call(reader,"tile",new Class[]{int.class,int.class,int.class},2,2,2)==null,"the image is not mirrored into the row below");
    Bitmap coarse=(Bitmap)call(reader,"tile",new Class[]{int.class,int.class,int.class},2,2,1);
    check(coarse!=null&&coarse.getPixel(120,120)==Color.MAGENTA,"coarse tile is stored at the expected north-origin address");
    coarse.recycle();
   }finally{call(reader,"close",new Class[]{});}
   setViewport(.625,.375,2);layers.pixelNearCenter(Color.MAGENTA);

   clickDescription("Карты");click("Карты на экране");waitText("Карты на экране");
   mapEvidence("pgd-map-layer","after","device-map.pgd","PGD overlay on a cached online basemap");
   clickDescription("Скрыть слой · device-map.pgd");layers.pixelNearCenter(Color.BLUE);
   clickDescription("Показать слой · device-map.pgd");layers.pixelNearCenter(Color.MAGENTA);
   sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
   activity=mapActivity;stableMainMap(owner,15000);

   try(InputStream input=context.getContentResolver().openInputStream(LifecycleFixtureProvider.PGD)){
    byte[] stored=new byte[source.length];new DataInputStream(input).readFully(stored);
    check(Arrays.equals(source,stored)&&input.read()==-1,"selected PGD file remains byte-identical");
   }
   byte[] converted=hash(copied);
   PgdFixture.write(fixture,pgdPng(Color.CYAN),true);
   writeDeviceFixture(LifecycleFixtureProvider.PGD,GeoTiffChecks.read(fixture));
   openDeviceMapCatalogue();click("Память устройства");
   pickDeviceMap("Выбрать файл карты",new Intent().setData(LifecycleFixtureProvider.PGD));
   click("Добавить как слой");stableMainMap(owner,15000);
   setViewport((12.128+180)/360d,(Double)staticCall("MapMath","y",new Class[]{double.class},44.872d),11);
   layers.pixelNearCenter(Color.CYAN);
   assertDeviceMapLayer(layers,owner,2,"device-map.pgd");

   PgdFixture.write(fixture,pgdPng(Color.GREEN),false,"UTM_EPSG:7030");
   writeDeviceFixture(LifecycleFixtureProvider.PGD,GeoTiffChecks.read(fixture));
   openDeviceMapCatalogue();click("Память устройства");
   pickDeviceMap("Выбрать файл карты",new Intent().setData(LifecycleFixtureProvider.PGD));
   click("Добавить как слой");stableMainMap(owner,15000);
   Object grid=owned("Coordinates$Grid").getConstructor(int.class,boolean.class,double.class,double.class)
     .newInstance(36,true,500000d,5200000d);
   Object position=staticCall("Coordinates","fromUtm",new Class[]{grid.getClass()},grid);
   double utmLat=position.getClass().getField("lat").getDouble(position);
   setViewport((33+180)/360d,(Double)staticCall("MapMath","y",new Class[]{double.class},utmLat),16);
   layers.pixelNearCenter(Color.GREEN);
   assertDeviceMapLayer(layers,owner,3,"device-map.pgd");
   mapEvidence("pgd-utm-layer","after","UTM_EPSG:7030","UTM raster over the original map");

   openDeviceMapCatalogue();click("Память устройства");
   mapEvidence("pgd-library","after","Память устройства","explicit file choices and imported maps");
   pickDeviceMap("Выбрать файл карты",new Intent().setData(LifecycleFixtureProvider.PGD));
   click("Открыть отдельно");stableMainMap(owner,15000);
   setViewport((33+180)/360d,(Double)staticCall("MapMath","y",new Class[]{double.class},utmLat),16);
   layers.pixelNearCenter(Color.GREEN);
   List solo=(List)layers.f(layers.f(layers.stored(owner),"composition"),"layers");
   int visible=0;
   for(Object entry:solo)if(Boolean.TRUE.equals(layers.f(entry,"visible")))visible++;
   check(visible==1&&solo.size()==5,"separate PGD view retains other maps and displays only one");
   writeDeviceFixture(LifecycleFixtureProvider.PGD,new byte[48]);
   openDeviceMapCatalogue();click("Память устройства");
   pickDeviceMap("Выбрать файл карты",new Intent().setData(LifecycleFixtureProvider.PGD));
   click("Добавить как слой");waitText("Неверная сигнатура");click("Закрыть");
   check(Arrays.equals(converted,hash(copied)),"invalid PGD leaves the previous layer intact");
   check(((List)layers.f(layers.f(layers.stored(owner),"composition"),"layers")).size()==5,"invalid PGD does not create a layer");
   check(Arrays.equals(original,(byte[])call(call(store,"load",new Class[]{long.class},owner),"xml",new Class[]{})),
     "map import leaves the existing point and its properties unchanged");
  }finally{
   if(activity!=null){Activity current=activity;runOnMainSync(current::finish);}
   if(owner>0){call(store,"remove",new Class[]{long.class},owner);staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,owner);}
   call(store,"close",new Class[]{});
   fixture.delete();
  }
 }

 private byte[] pgdPng(int color){
  ByteArrayOutputStream png=new ByteArrayOutputStream();
  Bitmap image=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
  try{image.eraseColor(color);check(image.compress(Bitmap.CompressFormat.PNG,100,png),"test raster encoded");}
  finally{image.recycle();}
  return png.toByteArray();
 }

 void independence()throws Exception{
  String apk=getTargetContext().getApplicationInfo().sourceDir;dalvik.system.DexFile dex=new dalvik.system.DexFile(apk);int count=0;try{Enumeration<String> all=dex.entries();while(all.hasMoreElements()){String name=all.nextElement();check(name.startsWith("org.rabochaya.projects."),"APK class belongs to independent implementation: "+name);count++;}}finally{dex.close();}check(count>100,"independent class catalogue not empty");
  try(java.util.zip.ZipFile zip=new java.util.zip.ZipFile(apk)){Enumeration<? extends java.util.zip.ZipEntry> entries=zip.entries();while(entries.hasMoreElements()){String name=entries.nextElement().getName();check(!name.endsWith(".so")&&!name.endsWith(".aqx"),"no legacy native engine or AQX assets: "+name);}}
  android.content.pm.PackageInfo info=getTargetContext().getPackageManager().getPackageInfo(getTargetContext().getPackageName(),android.content.pm.PackageManager.GET_PERMISSIONS);check(info.requestedPermissions.length==1&&"android.permission.INTERNET".equals(info.requestedPermissions[0]),"only INTERNET permission; no location, storage or background service permissions");Intent launch=getTargetContext().getPackageManager().getLaunchIntentForPackage(getTargetContext().getPackageName());check(launch!=null&&launch.getComponent().getClassName().equals("org.rabochaya.projects.OwnedHomeActivity"),"launcher enters own code");
 }
 void offlineFormats()throws Exception{
  new GeoTiffChecks(this).run();new OziChecks(this).run();new HgtHillshadeChecks(this).run();new KmlComponentStyleChecks(this).run();
  File file=tiles("qa_formats.mbtiles",true,true);SQLiteDatabase db=SQLiteDatabase.openDatabase(file.getAbsolutePath(),null,0);
  db.execSQL("CREATE TABLE metadata(name TEXT,value TEXT)");db.execSQL("INSERT INTO metadata VALUES('scheme','xyz')");db.execSQL("UPDATE tiles SET tile_row=-tile_row-1");db.execSQL("UPDATE tiles SET tile_row=4+tile_row");db.close();
  Object reader=tilesClass.getConstructor(File.class).newInstance(file);Bitmap north=(Bitmap)call(reader,"tile",new Class[]{int.class,int.class,int.class},2,0,0),south=(Bitmap)call(reader,"tile",new Class[]{int.class,int.class,int.class},2,0,3);check(Color.green(north.getPixel(128,128))<Color.green(south.getPixel(128,128)),"XYZ orientation matches TMS after explicit conversion");north.recycle();south.recycle();call(reader,"close",new Class[]{});
  db=SQLiteDatabase.openDatabase(file.getAbsolutePath(),null,0);db.execSQL("UPDATE metadata SET value='unknown'");db.close();reject(file,"unknown MBTiles scheme rejected");
  file=tiles("qa_normalized.mbtiles",true,true);db=SQLiteDatabase.openDatabase(file.getAbsolutePath(),null,0);
  db.execSQL("CREATE TABLE map AS SELECT zoom_level,tile_column,tile_row,cast(tile_column as text)||'/'||cast(tile_row as text) AS tile_id FROM tiles");db.execSQL("CREATE UNIQUE INDEX map_index ON map(zoom_level,tile_column,tile_row)");db.execSQL("CREATE TABLE images AS SELECT cast(tile_column as text)||'/'||cast(tile_row as text) AS tile_id,tile_data FROM tiles");db.execSQL("CREATE UNIQUE INDEX image_index ON images(tile_id)");db.execSQL("DROP TABLE tiles");db.execSQL("CREATE VIEW tiles AS SELECT 0 AS zoom_level,0 AS tile_column,0 AS tile_row,X'00' AS tile_data");db.close();
  reader=tilesClass.getConstructor(File.class).newInstance(file);north=(Bitmap)call(reader,"tile",new Class[]{int.class,int.class,int.class},2,0,0);check(north!=null&&Color.green(north.getPixel(128,128))==50,"normalized map/images read using own JOIN, ignoring incorrect imported view");north.recycle();call(reader,"close",new Class[]{});
  db=SQLiteDatabase.openDatabase(file.getAbsolutePath(),null,0);db.execSQL("DROP INDEX image_index");db.close();reject(file,"normalized file without image index rejected");
  file=tiles("qa_z23.mbtiles",true,true);db=SQLiteDatabase.openDatabase(file.getAbsolutePath(),null,0);db.execSQL("INSERT INTO tiles SELECT 23,0,8388607,tile_data FROM tiles LIMIT 1");db.close();reader=tilesClass.getConstructor(File.class).newInstance(file);check((Integer)call(reader,"zoomFor",new Class[]{int.class},23)==23,"offline zoom23 supported");north=(Bitmap)call(reader,"tile",new Class[]{int.class,int.class,int.class},23,0,0);check(north!=null,"zoom23 TMS inversion decodes tile");north.recycle();call(reader,"close",new Class[]{});
 }
 int exportCache(Object source,File destination,final int cancelAt)throws Exception{
  Class<?> progress=owned("CacheExport$Progress");Object listener=Proxy.newProxyInstance(progress.getClassLoader(),new Class[]{progress},new InvocationHandler(){public Object invoke(Object p,Method m,Object[] a)throws Throwable{if(m.getName().equals("update")&&cancelAt>=0&&(Integer)a[0]>=cancelAt)throw new IOException("QA_CANCEL");return null;}});
  return (Integer)staticCall("CacheExport","write",new Class[]{Context.class,owned("TileSource"),File.class,progress},getTargetContext(),source,destination,listener);
 }
 Object offlineExportFixture(boolean ellipsoid)throws Exception{
  Class<?> type=owned("TileSource");
  if(ellipsoid){
   String[] levels=new String[24];
   levels[8]="https://yandex.qa.example.org/{z}/{x}/{y}.png";
   Method builtin=type.getDeclaredMethod("builtin",String.class,String.class,String[].class,boolean.class,boolean.class);
   builtin.setAccessible(true);
   return builtin.invoke(null,"QA ellipsoid","QA",levels,true,true);
  }
  Object sources=Array.newInstance(type,3);
  Array.set(sources,0,source("export-background",true));
  Array.set(sources,1,source("Reference/export-overlay-1",true));
  Array.set(sources,2,source("Reference/export-overlay-2",true));
  Method composite=type.getDeclaredMethod("composite",String.class,sources.getClass());
  composite.setAccessible(true);
  return composite.invoke(null,"QA layers",sources);
 }
 void checkRestrictedCacheExport(File output)throws Exception{
  Object restricted=staticCall("MapCatalog","find",new Class[]{String.class},"GMAPS"),cache=onlineCache(restricted);
  try{
   int zoom=restricted.getClass().getField("minZoom").getInt(restricted);
   Bitmap image=onlineTile(cache,zoom,0,0,true);
   check(image!=null,"restricted provider still displays existing interactive tile path");
   if(image!=null)image.recycle();
   long[] cached=(long[])call(cache,"stats",new Class[]{});
   int network=requests.get();
   byte[] original=hash(output);
   boolean refused=false;
   try{exportCache(restricted,output,-1);}catch(InvocationTargetException e){refused=e.getCause() instanceof IOException&&e.getCause().getMessage().startsWith("Офлайн-экспорт");}
   check(refused&&Arrays.equals(original,hash(output)),"restricted export leaves the existing destination untouched");
   check(Arrays.equals(cached,(long[])call(cache,"stats",new Class[]{}))&&requests.get()==network,"restricted export preserves the cache and issues no request");
  }finally{call(cache,"close",new Class[]{});}
 }
 void cacheExport()throws Exception{
  installTileFixture();Object src=source("export",true),cache=onlineCache(src);call(cache,"clear",new Class[]{});call(cache,"download",new Class[]{int.class,int.class,int.class},2,1,1);call(cache,"close",new Class[]{});int before=requests.get();
  File file=new File(getTargetContext().getFilesDir(),"qa_export.mbtiles");check(exportCache(src,file,-1)==1,"one cached tile exported to MBTiles");check(requests.get()==before,"cache export never calls network");Object reader=tilesClass.getConstructor(File.class).newInstance(file);Bitmap tile=(Bitmap)call(reader,"tile",new Class[]{int.class,int.class,int.class},2,1,1);check(tile!=null&&Color.blue(tile.getPixel(128,128))>200,"exported raster reopens through ordinary offline reader");tile.recycle();call(reader,"close",new Class[]{});
  SQLiteDatabase db=SQLiteDatabase.openDatabase(file.getAbsolutePath(),null,SQLiteDatabase.OPEN_READONLY);try(android.database.Cursor c=db.rawQuery("PRAGMA integrity_check",null)){c.moveToFirst();check("ok".equals(c.getString(0)),"export SQLite integrity");}try(android.database.Cursor c=db.rawQuery("SELECT count(*) FROM sqlite_master WHERE type='table' AND name NOT IN ('tiles','metadata','android_metadata')",null)){c.moveToFirst();check(c.getInt(0)==0,"export contains only tile tables and SQLite locale metadata, no user objects");}db.close();
  File cancelled=new File(getTargetContext().getFilesDir(),"qa_cancel_export.mbtiles");boolean rejected=false;try{exportCache(src,cancelled,1);}catch(InvocationTargetException e){rejected=e.getCause() instanceof IOException;}check(rejected&&!cancelled.exists(),"cancelled export removes incomplete output");cache=onlineCache(src);check(((long[])call(cache,"stats",new Class[]{}))[0]==1,"cancel leaves source cache intact");call(cache,"close",new Class[]{});
  checkRestrictedCacheExport(file);
  Object hybrid=offlineExportFixture(false);for(Object leaf:(Object[])call(hybrid,"leafs",new Class[]{})){cache=onlineCache(leaf);call(cache,"clear",new Class[]{});call(cache,"download",new Class[]{int.class,int.class,int.class},3,4,3);call(cache,"close",new Class[]{});}before=requests.get();file=new File(getTargetContext().getFilesDir(),"qa_export_hybrid.mbtiles");check(exportCache(hybrid,file,-1)==1,"three source layers flattened to one output tile");check(requests.get()==before,"composite export stays offline");reader=tilesClass.getConstructor(File.class).newInstance(file);tile=(Bitmap)call(reader,"tile",new Class[]{int.class,int.class,int.class},3,4,3);int color=tile.getPixel(128,128);check(Color.red(color)>140&&Color.blue(color)<150,"export preserves both alpha overlays above base");tile.recycle();call(reader,"close",new Class[]{});
  Object yandex=offlineExportFixture(true);double worldY=(Double)staticCall("MapMath","y",new Class[]{double.class},55.0);int targetY=(int)Math.floor(worldY*256);cache=onlineCache(yandex);call(cache,"clear",new Class[]{});for(int y=targetY-2;y<=targetY+2;y++)call(cache,"download",new Class[]{int.class,int.class,int.class},8,150,y);call(cache,"close",new Class[]{});file=new File(getTargetContext().getFilesDir(),"qa_export_yandex.mbtiles");before=requests.get();check(exportCache(yandex,file,-1)>0,"Yandex cache reprojected to standard MBTiles");check(requests.get()==before,"Yandex reprojection uses only disk cache");reader=tilesClass.getConstructor(File.class).newInstance(file);tile=(Bitmap)call(reader,"tile",new Class[]{int.class,int.class,int.class},8,150,targetY);double lat=(Double)staticCall("MapMath","lat",new Class[]{double.class},(targetY+128.5/256)/256);double nativeY=(Double)staticCall("TileProjection","y",new Class[]{double.class,boolean.class},lat,true);int expected=(int)((nativeY*256-Math.floor(nativeY*256))*256);check(tile!=null&&Math.abs(Color.green(tile.getPixel(128,128))-expected)<5,"Yandex exported pixel aligns with Web Mercator");tile.recycle();call(reader,"close",new Class[]{});
  staticCall("OnlineMapSettings","save",new Class[]{Context.class,owned("TileSource"),long.class},getTargetContext(),src,1L);activity=startActivitySync(new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.CacheExportActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));waitText("Сохранить MBTiles");final File uiFile=new File(getTargetContext().getFilesDir(),"qa_ui_export.mbtiles");final Method receive=activity.getClass().getDeclaredMethod("onActivityResult",int.class,int.class,Intent.class);receive.setAccessible(true);runOnMainSync(new Runnable(){public void run(){try{receive.invoke(activity,4401,Activity.RESULT_OK,new Intent().setData(Uri.fromFile(uiFile)));}catch(Exception e){throw new RuntimeException(e);}}});waitText("Сохранено: 1 тайлов");check(uiFile.isFile()&&uiFile.length()>100,"export activity writes selected destination");
  Object empty=source("export-empty",true);cache=onlineCache(empty);call(cache,"clear",new Class[]{});call(cache,"close",new Class[]{});file=new File(getTargetContext().getFilesDir(),"qa_empty_export.mbtiles");rejected=false;try{exportCache(empty,file,-1);}catch(InvocationTargetException e){rejected=e.getCause() instanceof IOException;}check(rejected&&!file.exists(),"empty cache export reports error without output");
  new CompositionExportChecks(this).run();
 }
 void cacheWrites()throws Exception{
  Context context=getTargetContext();
  SharedPreferences storage=context.getSharedPreferences("online-map",0);
  String cachePath=storage.getString("tile_cache_directory",null);
  try{
   storage.edit().remove("tile_cache_directory").commit();
   Method directory=owned("TileCacheDirectory").getDeclaredMethod("directory",Context.class);
   directory.setAccessible(true);
   check(new File(context.getFilesDir(),"tile-cache").equals(directory.invoke(null,context)),
       "default cache path preserves existing installations");
   storage.edit().putString("tile_cache_directory","/missing-removable-test/cache").commit();
   boolean rejected=false;
   try{directory.invoke(null,context);}
   catch(InvocationTargetException error){rejected=error.getCause() instanceof IOException;}
   check(rejected,"detached cache volume does not silently redirect or create arbitrary paths");
  }finally{
   SharedPreferences.Editor restore=storage.edit();
   if(cachePath==null)restore.remove("tile_cache_directory");else restore.putString("tile_cache_directory",cachePath);
   restore.commit();
  }
  installTileFixture();Object src=source("write-failure",true),cache=onlineCache(src);
  for(String key:new String[]{"USGSIMGTOPO","OSMMPQ","OSMOMSCTR","OSMOMSHYB","OSMOMSAB"}){
   Object retired=staticCall("MapCatalog","find",new Class[]{String.class},key);
   Object retiredCache=onlineCache(retired);
   try{
    int before=requests.get();
    check(onlineTile(retiredCache,4,4,3,true)==null&&requests.get()==before,"retired catalogue source remains cache-only: "+key);
    boolean denied=false;
    try{call(retiredCache,"download",new Class[]{int.class,int.class,int.class},4,4,3);}
    catch(InvocationTargetException failure){denied=failure.getCause() instanceof IOException;}
    check(denied&&requests.get()==before,"area download cannot contact retired endpoint");
    File dbFile=new File(getTargetContext().getFilesDir(),"tile-cache/"+retired.getClass().getField("id").get(retired)+".mbtiles");
    try(SQLiteDatabase writable=SQLiteDatabase.openDatabase(dbFile.getPath(),null,SQLiteDatabase.OPEN_READWRITE)){
     writable.execSQL("INSERT INTO tiles(zoom_level,tile_column,tile_row,tile_data,expires) VALUES(4,4,12,?,0)",new Object[]{onlineRaster()});
    }
    Bitmap cached=onlineTile(retiredCache,4,4,3,true);
    check(cached!=null&&requests.get()==before,"old cache remains readable with the network toggle on");
    cached.recycle();
   }finally{call(retiredCache,"close",new Class[]{});}
  }
  Object contours=staticCall("MapCatalog","find",new Class[]{String.class},"USGSCTL");
  Object contourCache=onlineCache(contours);
  try{
   int before=requests.get();
   Bitmap contour=onlineTile(contourCache,12,850,1549,true);
   check(contour!=null&&requests.get()==before+1
     &&requested.get(before).startsWith("https://carto.nationalmap.gov/arcgis/rest/services/contours/MapServer/export?")
     &&requested.get(before).contains("transparent=true"),"USGS contours fetch matching Web Mercator imagery as a transparent overlay");
   contour.recycle();
   contour=onlineTile(contourCache,12,850,1549,false);
   check(contour!=null&&requests.get()==before+1,"live contour survives in the same source cache offline");
   contour.recycle();
  }finally{call(contourCache,"close",new Class[]{});}
  for(String key:new String[]{"OSMHOT","OSMFR"}){
   Object restricted=staticCall("MapCatalog","find",new Class[]{String.class},key);
   check(!(Boolean)call(restricted,"canDownload",new Class[]{int.class},4),"OSM France service remains available for viewing with no bulk downloads");
  }
  Field field=owned("OnlineTiles").getDeclaredField("db");field.setAccessible(true);SQLiteDatabase db=(SQLiteDatabase)field.get(cache);
  call(cache,"clear",new Class[]{});
  try{
   db.execSQL("CREATE TRIGGER qa_ignore_insert BEFORE INSERT ON tiles BEGIN SELECT RAISE(IGNORE); END");
   boolean rejected=false;try{call(cache,"download",new Class[]{int.class,int.class,int.class},2,1,1);}catch(InvocationTargetException e){rejected=e.getCause() instanceof IOException;}
   check(rejected,"ignored SQLite insert must fail the download");
   check(((long[])call(cache,"stats",new Class[]{}))[0]==0,"failed insert cannot create a saved tile");
   check(!db.inTransaction(),"failed cache write ends transaction");
   db.execSQL("DROP TRIGGER qa_ignore_insert");
   Bitmap b=onlineTile(cache,2,1,1,true);check(b!=null,"retry after failed insert succeeds");b.recycle();
   db.execSQL("CREATE TRIGGER qa_ignore_pin BEFORE UPDATE ON tiles BEGIN SELECT RAISE(IGNORE); END");
   int before=requests.get();rejected=false;try{call(cache,"download",new Class[]{int.class,int.class,int.class},2,1,1);}catch(InvocationTargetException e){rejected=e.getCause() instanceof IOException;}
   check(rejected,"ignored pin update must fail the download");
   check(((long[])call(cache,"stats",new Class[]{}))[2]==0,"failed pin not reported as downloaded");
   check(requests.get()==before,"pin failure does not redownload saved raster");
   db.execSQL("DROP TRIGGER qa_ignore_pin");call(cache,"download",new Class[]{int.class,int.class,int.class},2,1,1);
   check(((long[])call(cache,"stats",new Class[]{}))[2]==1,"retry pins previously saved tile");
  }finally{db.execSQL("DROP TRIGGER IF EXISTS qa_ignore_insert");db.execSQL("DROP TRIGGER IF EXISTS qa_ignore_pin");call(cache,"close",new Class[]{});}
  cache=onlineCache(src);try{Bitmap b=onlineTile(cache,2,1,1,false);check(b!=null,"successful retry survives cache reopen offline");b.recycle();check(((long[])call(cache,"stats",new Class[]{}))[2]==1,"pin survives cache reopen");}finally{call(cache,"close",new Class[]{});}
 }
 void online()throws Exception{
  installTileFixture();check(getTargetContext().checkCallingOrSelfPermission("android.permission.INTERNET")==android.content.pm.PackageManager.PERMISSION_GRANTED,"main APK has INTERNET permission");
  Object source=source("fresh",true),cache=onlineCache(source);call(cache,"clear",new Class[]{});int before=requests.get();Bitmap image=onlineTile(cache,2,1,1,true);check(image!=null&&Color.blue(image.getPixel(100,100))>200,"GET raster decoded");image.recycle();check(requests.get()==before+1,"one request on cache miss");image=onlineTile(cache,2,1,1,true);image.recycle();check(requests.get()==before+1,"fresh tile reused without network");call(cache,"close",new Class[]{});
  cache=onlineCache(source);failNetwork=true;image=onlineTile(cache,2,1,1,false);check(image!=null,"disk cache survives reader close and offline mode");image.recycle();check(onlineTile(cache,2,0,0,false)==null,"offline cache miss performs no request");check(requests.get()==before+1,"offline mode makes zero network calls");failNetwork=false;
  call(cache,"download",new Class[]{int.class,int.class,int.class},2,1,1);long[] n=(long[])call(cache,"stats",new Class[]{});check(n[0]==1&&n[2]==1,"area download pins existing tile without redownload");call(cache,"close",new Class[]{});
  Object other=onlineCache(source("separate",true));check(onlineTile(other,2,1,1,false)==null,"different source keeps independent cache");call(other,"close",new Class[]{});
  Object revalidate=onlineCache(source("revalidate",true));call(revalidate,"clear",new Class[]{});image=onlineTile(revalidate,2,1,1,true);image.recycle();image=onlineTile(revalidate,2,1,1,true);check(image!=null&&conditionalSeen,"expired tile revalidated with ETag and 304");image.recycle();failNetwork=true;image=onlineTile(revalidate,2,1,1,true);check(image!=null,"network failure retains cached tile");image.recycle();failNetwork=false;call(revalidate,"close",new Class[]{});
  Object noStore=onlineCache(source("no-store",true));image=onlineTile(noStore,2,1,1,true);check(image!=null,"no-store response displayed");image.recycle();check(((long[])call(noStore,"stats",new Class[]{}))[0]==0,"no-store response not persisted");boolean pinRejected=false;try{call(noStore,"download",new Class[]{int.class,int.class,int.class},2,1,1);}catch(InvocationTargetException e){pinRejected=e.getCause() instanceof IOException;}check(pinRejected,"bulk download respects no-store");call(noStore,"close",new Class[]{});
  for(String[] entry:new String[][]{{"invalid","не растровый"},{"large","1 МиБ"},{"denied","429"},{"redirect","302"}}){Object broken=onlineCache(source(entry[0],true));expectTileFailure(broken,entry[1]);check(((long[])call(broken,"stats",new Class[]{}))[0]==0,"failed tile not cached: "+entry[0]);call(broken,"close",new Class[]{});}
  Object osm=owned("TileSource").getMethod("osm").invoke(null),protectedCache=onlineCache(osm);boolean blocked=false;before=requests.get();try{call(protectedCache,"download",new Class[]{int.class,int.class,int.class},2,1,1);}catch(InvocationTargetException e){blocked=e.getCause() instanceof IOException;}check(blocked&&requests.get()==before,"OSM area download blocked before request");call(protectedCache,"close",new Class[]{});
  long now=123456789;check((Long)staticCall("OnlineTiles","expiry",new Class[]{String.class,long.class,long.class},null,0L,now)==now+604800000L,"default cache retention seven days");check((Long)staticCall("OnlineTiles","expiry",new Class[]{String.class,long.class,long.class},"max-age=15",0L,now)==now+15000,"Cache-Control honoured");
  Object store=storeClass.getConstructor(Context.class).newInstance(getTargetContext());try{Object doc=codec.getMethod("parse",byte[].class).invoke(null,(Object)XML.getBytes("UTF-8"));project=(Long)call(store,"insert",new Class[]{codec,String.class},doc,"QA_ONLINE_PROJECT");}finally{call(store,"close",new Class[]{});}getTargetContext().getSharedPreferences("qa_online",0).edit().putLong("project",project).commit();
  Object uiSource=source("ui",true);Object resetCache=onlineCache(uiSource);call(resetCache,"clear",new Class[]{});call(resetCache,"close",new Class[]{});staticCall("OnlineMapSettings","save",new Class[]{Context.class,owned("TileSource"),long.class},getTargetContext(),uiSource,project);
  activity=startActivitySync(new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",project).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();setViewport(.5,.5,2);Thread.sleep(4000);waitText("QA synthetic tiles");final Bitmap[] scene=new Bitmap[1];runOnMainSync(new Runnable(){public void run(){try{android.view.View view=(android.view.View)map();scene[0]=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);view.draw(new Canvas(scene[0]));}catch(Exception e){throw new RuntimeException(e);}}});check(Color.blue(scene[0].getPixel(50,50))>180,"online raster visible under KML objects");scene[0].recycle();capture("online-map");
  ActivityMonitor monitor=addMonitor("org.rabochaya.projects.OnlineMapActivity",null,false);click("Кеш / онлайн");Activity panel=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(panel!=null,"map opens source/cache screen");activity=panel;
  // A tiny 2-level area exercises actual UI parsing, count confirmation, writer and result.
  click("Скачать область в кеш");inputs("5","5","6","6","3","4");click("Рассчитать");waitText("2 тайлов");click("Скачать");waitText("Готово.");click("Объём кеша");waitText("для областей: 2");check(true,"UI area download persists both zoom levels");
  // Cancellation leaves completed tiles and previous-area action resumes missing ones.
  click("Скачать область в кеш");inputs("20","20","40","40","5","6");click("Рассчитать");click("Скачать");Thread.sleep(900);click("Отменить загрузку");waitText("Отменено.");Object uiCache=onlineCache(uiSource);long[] partial=(long[])call(uiCache,"stats",new Class[]{});check(partial[2]>=2,"cancellation preserves completed area tiles");call(uiCache,"close",new Class[]{});
  click("Продолжить предыдущую область");click("Рассчитать");click("Скачать");waitText("Готово.");uiCache=onlineCache(uiSource);long[] full=(long[])call(uiCache,"stats",new Class[]{});check(full[2]>partial[2],"resume fills remaining area tiles");call(uiCache,"close",new Class[]{});capture("online-cache");
  // Switch via the real UI; revisit downloaded area without any transport requests.
  click("Загружать тайлы из интернета");click("Показать выбранную карту");stableMainMap();failNetwork=true;before=requests.get();Thread.sleep(2000);check(requests.get()==before,"offline map mode never calls transport");
  SharedPreferences prefs=getTargetContext().getSharedPreferences("online-map",0);check(!prefs.getBoolean("network",true),"network choice persisted");
  for(String url:requested)check(!url.contains("QA_PRIVATE_NOTE")&&!url.contains("QA_MAP_POINT")&&!url.contains("leak.invalid"),"request restricted to selected tile URL");
 }
 void onlineReopen()throws Exception{
  installTileFixture();failNetwork=true;project=getTargetContext().getSharedPreferences("qa_online",0).getLong("project",-1);check(project>0,"online project retained after process restart");Object source=staticCall("OnlineMapSettings","source",new Class[]{Context.class},getTargetContext()),cache=onlineCache(source);Bitmap image=onlineTile(cache,3,4,3,false);check(image!=null&&Color.blue(image.getPixel(100,100))>200,"downloaded level 3 survives process restart");image.recycle();image=onlineTile(cache,4,8,7,false);check(image!=null,"downloaded level 4 survives process restart");image.recycle();long[] stats=(long[])call(cache,"stats",new Class[]{});check(stats[2]>2,"resumed area persisted");call(cache,"close",new Class[]{});
  activity=startActivitySync(new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",project).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));stableMainMap();setViewport(.515,.485,3);Thread.sleep(2500);check(requests.get()==0,"cold offline map uses disk cache without requests");check(features().size()==3,"KML objects remain local and intact");capture("offline-cached-map");
 }
 void catalog()throws Exception{
  getTargetContext().getSharedPreferences("online-map",0).edit().putBoolean("network",false).commit();installTileFixture();List entries=(List)staticCall("MapCatalog","entries",new Class[]{});check(entries.size()==57,"all 54 original sources and 3 composites bundled");int leaves=0,composites=0;
  for(Object entry:entries){Object s=entry.getClass().getField("source").get(entry);Object[] children=(Object[])call(s,"leafs",new Class[]{});if(children.length>1){composites++;continue;}leaves++;int z=s.getClass().getField("minZoom").getInt(s);Object cache=onlineCache(s);call(cache,"clear",new Class[]{});Bitmap image=onlineTile(cache,z,0,0,true);boolean cacheOnly=(Boolean)call(s,"cacheOnly",new Class[]{});check(cacheOnly?image==null:image!=null,"original source availability: "+entry.getClass().getField("key").get(entry));if(image!=null)image.recycle();call(cache,"close",new Class[]{});}
  check(leaves==54&&composites==3,"no source or ready-made mapset omitted");
  project=getTargetContext().getSharedPreferences("qa_online",0).getLong("project",-1);Object hybrid=staticCall("MapCatalog","find",new Class[]{String.class},"ESRI_IMAGERY_LABELS");for(Object leaf:(Object[])call(hybrid,"leafs",new Class[]{})){Object cache=onlineCache(leaf);call(cache,"clear",new Class[]{});call(cache,"close",new Class[]{});}
  activity=startActivitySync(new Intent().setClassName(getTargetContext().getPackageName(),"org.rabochaya.projects.LocalMapActivity").putExtra("project",project).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));final Activity resumedMap=activity;stableMainMap();ActivityMonitor monitor=addMonitor("org.rabochaya.projects.OnlineMapActivity",null,false);click("Кеш / онлайн");Activity panel=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);check(panel!=null,"catalogue accessible in main map flow");activity=panel;
  click("Все исходные карты и наборы");click("ESRI Community Maps");click("ESRI — спутник, дороги и названия · набор слоёв");waitText("Карта выбрана.");check(!(Boolean)staticCall("OnlineMapSettings","network",new Class[]{Context.class},getTargetContext()),"selection preserves cache-only mode");click("Загружать тайлы из интернета");click("Показать выбранную карту");stableMainMap(project,15000);
  // The original map activity is resumed; find it via lifecycle rather than starting another.
  activity=resumedMap;setViewport(.5,.5,3);Thread.sleep(4000);
  Object selected=staticCall("OnlineMapSettings","source",new Class[]{Context.class},getTargetContext());check(((Object[])call(selected,"leafs",new Class[]{})).length==3,"composite choice persists all constituent layers");for(String expected:new String[]{"World_Imagery","World_Transportation","World_Boundaries_and_Places"}){boolean seen=false;for(String url:requested)if(url.contains(expected))seen=true;check(seen,"renderer requests mapset constituent "+expected);}final Bitmap[] composed=new Bitmap[1];runOnMainSync(new Runnable(){public void run(){try{android.view.View v=(android.view.View)map();composed[0]=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);v.draw(new Canvas(composed[0]));}catch(Exception e){throw new RuntimeException(e);}}});int color=composed[0].getPixel(50,50);check(Color.red(color)>140&&Color.blue(color)<150,"both transparent reference layers blend over satellite base");composed[0].recycle();capture("catalog-hybrid");
  // The catalog composition is blocked for manual offline download.
  monitor=addMonitor("org.rabochaya.projects.OnlineMapActivity",null,false);click("Кеш / онлайн");activity=waitForMonitorWithTimeout(monitor,45000);removeMonitor(monitor);click("Скачать область в кеш");waitText("Этот источник разрешает только просмотр");click("Закрыть");capture("catalog-cache");
  click("Все исходные карты и наборы");click("Яндекс Карты");click("Яндекс — схема");click("Показать выбранную карту");stableMainMap(project,15000);activity=resumedMap;double cy=(Double)staticCall("MapMath","y",new Class[]{double.class},55.0);setViewport(.6,cy,8);Thread.sleep(4500);final Bitmap[] warped=new Bitmap[1];runOnMainSync(new Runnable(){public void run(){try{android.view.View v=(android.view.View)map();warped[0]=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);v.draw(new Canvas(warped[0]));}catch(Exception e){throw new RuntimeException(e);}}});double sphericalY=cy+(50-warped[0].getHeight()/2.0)/65536.0;double latitude=(Double)staticCall("MapMath","lat",new Class[]{double.class},sphericalY),ey=(Double)staticCall("TileProjection","y",new Class[]{double.class,boolean.class},latitude,true);int expectedGreen=(int)((ey*256-Math.floor(ey*256))*256);int actualGreen=Color.green(warped[0].getPixel(50,50));check(Math.abs(expectedGreen-actualGreen)<9,"Yandex EPSG:3395 raster rows align with WGS84 viewport: expected "+expectedGreen+" actual "+actualGreen);warped[0].recycle();capture("catalog-yandex");
 }
 void liveProxy()throws Exception{
  final int port=Integer.parseInt(args.getString("proxyport"));final java.net.ProxySelector previous=java.net.ProxySelector.getDefault();
  java.net.ProxySelector.setDefault(new java.net.ProxySelector(){public List<java.net.Proxy> select(java.net.URI uri){return Collections.singletonList(new java.net.Proxy(java.net.Proxy.Type.HTTP,new java.net.InetSocketAddress("10.0.2.2",port)));}public void connectFailed(java.net.URI uri,java.net.SocketAddress address,IOException e){}});
  try{live();}finally{java.net.ProxySelector.setDefault(previous);}
 }
 void live()throws Exception{Object source=owned("TileSource").getMethod("osm").invoke(null),cache=onlineCache(source);try{call(cache,"clear",new Class[]{});Bitmap b=onlineTile(cache,0,0,0,true);check(b!=null&&b.getWidth()>0,"real Android23 HTTPS GET decodes OSM world tile without trust overrides");b.recycle();check(((long[])call(cache,"stats",new Class[]{}))[0]==1,"real response saved to disk");b=onlineTile(cache,0,0,0,false);check(b!=null,"real tile reopens in offline mode");b.recycle();}finally{call(cache,"close",new Class[]{});}}
 void binary()throws Exception{StringBuilder value=new StringBuilder();for(byte b:hash(new File(getTargetContext().getApplicationInfo().sourceDir)))value.append(String.format(java.util.Locale.US,"%02x",b&255));check(value.toString().equals(args.getString("sha")),"installed APK bytes match final delivered file");check(getTargetContext().getPackageManager().getPackageInfo(getTargetContext().getPackageName(),0).versionCode==Integer.parseInt(args.getString("version","27")),"expected versionCode installed");check(((getTargetContext().getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0)=="true".equals(args.getString("debug_qa","false")),"installed manifest matches explicit QA debug profile");}
}
