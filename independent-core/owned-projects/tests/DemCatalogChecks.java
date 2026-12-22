package org.rabochaya.maptests;

import android.app.Instrumentation;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.SystemClock;
import android.view.KeyEvent;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/** The installed HGT supplies the catalog's previews and independently rendered map layers. */
final class DemCatalogChecks {
 private final MapAndroidChecks m;

 DemCatalogChecks(MapAndroidChecks m){this.m=m;}

 void run()throws Exception{
  Context context=m.getTargetContext();
  Object store=m.storeClass.getConstructor(Context.class).newInstance(context);
  long project=-1;
  File raw=new File(context.getFilesDir(),"N10E005.hgt");
  File temporary=File.createTempFile("dem-catalog-",".rkdem",context.getFilesDir());
  try{
   Object document=m.codec.getMethod("parse",byte[].class).invoke(null,(Object)MapAndroidChecks.XML.getBytes("UTF-8"));
   project=(Long)m.call(store,"insert",new Class[]{m.codec,String.class},document,"QA_DEM_CATALOG");
   byte[] original=(byte[])m.call(m.call(store,"load",new Class[]{long.class},project),"xml",new Class[]{});
   fixture(raw);
   HgtHillshadeChecks hgt=new HgtHillshadeChecks(m);
   File installed=hgt.dem(project);
   hgt.prepare(raw,temporary,project);
   hgt.replace(temporary,installed);
   byte[] elevations=m.hash(installed);
   verifyStyles(installed,project);

   MapLayersChecks layers=new MapLayersChecks(m);
   m.staticCall("OnlineMapSettings","select",new Class[]{Context.class,String.class,long.class},
     context,"ESRI_WORLD_STREETS",project);
   context.getSharedPreferences("online-map",0).edit().putBoolean("network",false).commit();
   Object online=m.staticCall("MapCatalog","find",new Class[]{String.class},"ESRI_WORLD_STREETS");
   layers.fill(online,Color.BLUE);
   layers.main(project);
   int requests=m.requests.get();
   java.lang.reflect.Method profile=m.owned("LocalMapActivity").getDeclaredMethod("slopeProfile",List.class);
   profile.setAccessible(true);
   m.runOnMainSync(()->{
    try{profile.invoke(m.activity,Arrays.asList(new double[]{5.49,10.5},new double[]{5.51,10.5}));}
    catch(Exception e){throw new RuntimeException(e);}
   });
   m.waitText("Уклон +");m.waitText("Перепад +");
   m.mapEvidence("dem-slope-profile","after","Профиль высот","positive signed slope and real HGT graph");
   m.click("Закрыть");m.stableMainMap();

   open();
   String sensitive="DEM Высоты (мельчайшие перепады высот)";
   m.waitText("DEM Высоты");
   awaitPreviews();
   m.mapEvidence("dem-catalog","after","Высота над уровнем моря","two groups show actual DEM styles");
   m.click("ЦИФРОВАЯ МОДЕЛЬ РЕЛЬЕФА (DEM)");
   m.check(!m.visibleText("DEM Высоты"),"hiding the model group collapses its cards");
   m.click("ЦИФРОВАЯ МОДЕЛЬ РЕЛЬЕФА (DEM)");
   m.waitText("DEM Высоты");

   String relief="DEM Затенение склонов (слой)";
   m.clickDescription("Действия: "+relief);
   m.mapEvidence("dem-actions","after",relief,"generated DEM card exposes its four actions");
   m.click("Детали");m.waitText("N10E005.hgt");
   m.mapEvidence("dem-details","after",relief,"details show the real HGT source");
   m.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
   m.clickDescription("Действия: "+relief);
   m.click("Добавить как слой");m.stableMainMap(project,120000);
   List stack=stack(layers,project);
   m.check(stack.size()==2&&"ESRI_WORLD_STREETS".equals(layers.f(stack.get(0),"key"))&&relief.equals(layers.f(stack.get(1),"name")),
     "hillshade overlays the current online map");
   File retained=new File(context.getFilesDir(),"local_overlay_"+project+"_"+layers.f(stack.get(1),"key")+".mbtiles");
   m.check(retained.isFile(),"the active DEM layer has a validated project file");
   byte[] beforeClear=m.hash(retained);

   open();
   m.clickDescription("Действия: "+relief);
   m.click("Очистить кэш");m.waitText("Очистить кэш?");
   m.click("Отмена");
   m.clickDescription("Действия: "+relief);
   m.click("Очистить кэш");m.click("Очистить");
   String prefix="dem-preview-"+project+"-SHADE_";
   File[] sources=context.getCacheDir().listFiles((dir,name)->name.startsWith(prefix));
   m.check(sources!=null&&sources.length==0&&Arrays.equals(beforeClear,m.hash(retained)),
     "clearing generated cache preserves the displayed map");
   m.clickDescription("Действия: "+sensitive);
   m.click("Показать");m.stableMainMap(project,120000);
   stack=stack(layers,project);
   m.check(stack.size()==3&&Boolean.FALSE.equals(layers.f(stack.get(0),"visible"))
     &&Boolean.TRUE.equals(layers.f(stack.get(2),"visible")),"showing one style keeps other layers available");
   double[] viewport=(double[])m.call(m.map(),"viewport",new Class[]{});
   m.check(Math.abs(viewport[0]-(5.5+180)/360)<.001,"showing a DEM fits the HGT bounds");
   m.waitText("DEM:");
   open();
   m.click("Использовать данные высот");
   m.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
   m.stableMainMap(project,15000);
   m.check(!m.visibleText("DEM:"),"disabling elevation data hides the centre elevation");
   m.check(Arrays.equals(elevations,m.hash(installed))&&Arrays.equals(original,(byte[])m.call(
     m.call(store,"load",new Class[]{long.class},project),"xml",new Class[]{})),"rendering DEM preserves HGT and KML");
   m.check(m.requests.get()==requests,"DEM actions use the installed source without tile requests");
   m.check(installed.delete(),"removing the synthetic HGT enables testing the terrain tile source");
   Field terrain=m.owned("HgtHillshade").getDeclaredField("TERRARIUM");
   terrain.setAccessible(true);
   layers.fill(terrain.get(null),Color.rgb(128,12,0));
   m.staticCall("OnlineMapSettings","select",new Class[]{Context.class,String.class,long.class},
     context,"ESRI_WORLD_STREETS",project);
   layers.main(project);
   m.setViewport(.5,.5,2);
   open();
   m.clickDescription("Действия: "+sensitive);m.click("Добавить как слой");
   m.stableMainMap(project,15000);
   stack=stack(layers,project);
   m.check(stack.size()==2&&"terrain".equals(layers.f(stack.get(1),"kind")),
     "the detailed DEM can be activated without a manually imported HGT");
   java.lang.reflect.Method render=m.owned("HgtHillshade").getDeclaredMethod("overlay",m.owned("HgtHillshade$Style"),
     double.class,double.class,double.class,double.class,double.class);
   render.setAccessible(true);
   Object detail=m.owned("HgtHillshade$Style").getEnumConstants()[5];
   int colour=(Integer)render.invoke(null,detail,12.,-500.,3000.,0.,0.);
   m.check(Color.alpha(colour)>0&&Color.alpha(colour)<200,"coarse DEM leaves the underlying image visible");
   layers.pixel(layers.blend(Color.BLUE,colour,Math.round(Color.alpha(colour)*100/255f)));
   m.check(m.requests.get()==requests,"the elevation colours reuse the existing private cache offline");
  }finally{
   new ManagerVisualChecks(m).finish();
   if(project>0){
    m.call(store,"remove",new Class[]{long.class},project);
    m.staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,project);
   }
   m.call(store,"close",new Class[]{});
   temporary.delete();
   raw.delete();
  }
 }

 private List stack(MapLayersChecks layers,long project)throws Exception{
  return (List)layers.f(layers.f(layers.stored(project),"composition"),"layers");
 }

 private void awaitPreviews()throws Exception{
  Field catalog=m.activity.getClass().getDeclaredField("demCatalog");
  catalog.setAccessible(true);
  Object panel=catalog.get(m.activity);
  Field images=panel.getClass().getDeclaredField("previews");
  images.setAccessible(true);
  Map<?,?> previews=(Map<?,?>)images.get(panel);
  Field heightsField=m.owned("HgtHillshade$Style").getDeclaredField("HEIGHTS");
  heightsField.setAccessible(true);
  Object heights=heightsField.get(null);
  AtomicBoolean ready=new AtomicBoolean();
  long deadline=SystemClock.elapsedRealtime()+8000;
  do{
   m.runOnMainSync(()->{
    Bitmap bitmap=(Bitmap)previews.get(heights);
    if(previews.size()==6&&bitmap!=null){
     // The fixture is a uniform incline with a step at the centre.
     int x=bitmap.getWidth()/2,y=bitmap.getHeight()/2;
     int bottom=bitmap.getPixel(x-1,y),top=bitmap.getPixel(x,y);
     ready.set(Color.blue(bottom)>Color.red(bottom)&&Color.red(top)>Color.blue(top));
    }
   });
   if(!ready.get())SystemClock.sleep(50);
  }while(!ready.get()&&SystemClock.elapsedRealtime()<deadline);
  m.check(ready.get(),"six previews include actual HGT elevation colours before evidence capture");
 }

 private void open()throws Exception{
  Instrumentation.ActivityMonitor opened=m.addMonitor("org.rabochaya.projects.MapCatalogActivity",null,false);
  try{
   m.clickDescription("Карты");m.click("Доступные карты");
   m.activity=m.waitForMonitorWithTimeout(opened,10000);
   m.check(m.activity!=null,"real available maps entry opens the elevation catalog");
  }finally{m.removeMonitor(opened);}
  m.click("Высота над уровнем моря");
 }

 private void verifyStyles(File hgt,long project)throws Exception{
  Class<?> style=m.owned("HgtHillshade$Style");
  Constructor<?> renderer=m.owned("HgtHillshade").getDeclaredConstructor(File.class,long.class,style);
  renderer.setAccessible(true);
  int ordinary=0,detail=0;
  for(Object mode:style.getEnumConstants()){
   String name=mode.toString();
   Object raster=renderer.newInstance(hgt,project,mode);
   try{
    int colour=(Integer)m.call(raster,"color",new Class[]{double.class,double.class},5.4999,10.5);
    int outside=(Integer)m.call(raster,"color",new Class[]{double.class,double.class},4.9,10.5);
    m.check(colour!=Color.TRANSPARENT&&outside==Color.TRANSPARENT,"DEM "+name+" renders real coverage and preserves NoData");
    if("COVERAGE".equals(name))m.check(Color.alpha(colour)<255,"coverage draws a transparent overlay");
    if("SLOPES".equals(name))m.check((Integer)m.call(raster,"color",new Class[]{double.class,double.class},
      5.2,10.5)==Color.TRANSPARENT,"gentle terrain is excluded from the steep slope layer");
    m.check(Color.alpha(colour)<200,"opacity is capped for "+name);
    if("HEIGHTS".equals(name)){
     ordinary=(Integer)m.call(raster,"color",new Class[]{double.class,double.class},5.4991,10.5);
     int summit=(Integer)m.call(raster,"color",new Class[]{double.class,double.class},5.5009,10.5);
     m.check(Color.blue(ordinary)>Color.red(ordinary)&&Color.red(summit)>Color.blue(summit),"the local valley is blue and the summit is red");
    }
    if("DETAIL".equals(name))detail=(Integer)m.call(raster,"color",new Class[]{double.class,double.class},5.4991,10.5);
   }finally{m.call(raster,"close",new Class[]{});}
  }
  m.check(ordinary!=detail,"detail colours are stretched over the local elevation range");
 }

 private void fixture(File file)throws Exception{
  try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)))){
   for(int y=0;y<=1200;y++)for(int x=0;x<=1200;x++)
    out.writeShort(x+y-1200+(x>=600?600:0));
  }
 }
}
