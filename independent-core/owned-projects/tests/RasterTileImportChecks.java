package org.rabochaya.maptests;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.net.Uri;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Storage imports meet at the same renderer and must retain north/south tile addressing. */
final class RasterTileImportChecks {
 private final MapAndroidChecks m;

 RasterTileImportChecks(MapAndroidChecks m){this.m=m;}

 void run()throws Exception{
  Context context=m.getTargetContext();
  Object store=m.storeClass.getConstructor(Context.class).newInstance(context);
  long project=-1;
  File database=File.createTempFile("device-map-custom-",".db",context.getFilesDir());
  try{
   Object document=m.codec.getMethod("parse",byte[].class).invoke(null,(Object)MapAndroidChecks.XML.getBytes("UTF-8"));
   project=(Long)m.call(store,"insert",new Class[]{m.codec,String.class},document,"QA_TILE_IMPORT");
   byte[] original=(byte[])m.call(m.call(store,"load",new Class[]{long.class},project),"xml",new Class[]{});
   context.getSharedPreferences("online-map",0).edit().putBoolean("network",false).commit();
   MapLayersChecks layers=new MapLayersChecks(m);
   layers.main(project);
   byte[] pixel=raster();

   byte[] xyz=zip("atlas/2/2/2.png",pixel);
   m.writeDeviceFixture(LifecycleFixtureProvider.TILE_ARCHIVE,xyz);
   chooseWithFileManager(context);
   m.mapEvidence("tile-archive-rows","after","Схема строк тайлов ZIP","XYZ/TMS are explicit choices");
   apply(project);
   tile(layers,project,1,"tile-archive.zip");

   m.writeDeviceFixture(LifecycleFixtureProvider.TILE_ARCHIVE,zip("2/2/1.png",pixel));
   choose(LifecycleFixtureProvider.TILE_ARCHIVE);
   m.clickDescription("Схема строк тайлов ZIP");
   m.click("TMS · строки снизу вверх");
   apply(project);
   tile(layers,project,2,"tile-archive.zip");

   gpkg(database,pixel);
   m.writeDeviceFixture(LifecycleFixtureProvider.GEOPACKAGE,GeoTiffChecks.read(database));
   choose(LifecycleFixtureProvider.GEOPACKAGE);
   apply(project);
   tile(layers,project,3,"raster-fixture.gpkg");

   if(!database.delete())throw new AssertionError("Synthetic package cleanup failed");
   rmaps(database,pixel);
   m.writeDeviceFixture(LifecycleFixtureProvider.RMAPS,GeoTiffChecks.read(database));
   choose(LifecycleFixtureProvider.RMAPS);
   m.clickDescription("Формат SQLite-карты");
   m.click("RMaps / Big Planet · масштаб 17 − z");
   m.mapEvidence("tile-sqlite-format","after","Формат SQLite-карты","RMaps convention is selected explicitly");
   m.clickDescription("Формат SQLite-карты");
   m.click("Растровый MBTiles");
   apply(project);
   tile(layers,project,4,"rmaps-fixture.sqlitedb");
   List stack=(List)layers.f(layers.f(layers.stored(project),"composition"),"layers");
   String retainedId=(String)layers.f(stack.get(4),"id");
   m.openDeviceMapCatalogue();
   m.click("Память устройства");
   m.click("rmaps-fixture.sqlitedb");m.click("Убрать с экрана");
   m.waitText("Карта убрана с экрана");
   m.click("rmaps-fixture.sqlitedb");apply(project);
   stack=(List)layers.f(layers.f(layers.stored(project),"composition"),"layers");
   m.check(stack.size()==5&&retainedId.equals(layers.f(stack.get(4),"id")),
     "returning the map from the device catalogue reuses its installed file");

   byte[] before=layers.encoded(layers.f(layers.stored(project),"composition"));
   m.writeDeviceFixture(LifecycleFixtureProvider.TILE_ARCHIVE,zip("../2/2/2.png",pixel));
   choose(LifecycleFixtureProvider.TILE_ARCHIVE);
   m.click("Добавить как слой");
   m.waitText("Некорректный путь тайла ZIP");
   m.click("Закрыть");
   m.check(Arrays.equals(before,layers.encoded(layers.f(layers.stored(project),"composition"))),
     "invalid archive retains every installed layer");
   m.check(Arrays.equals(original,(byte[])m.call(m.call(store,"load",new Class[]{long.class},project),"xml",new Class[]{})),
     "tile conversion preserves KML bytes");
  }finally{
   new ManagerVisualChecks(m).finish();
   if(project>0){
    m.call(store,"remove",new Class[]{long.class},project);
    m.staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,project);
   }
   m.call(store,"close",new Class[]{});
   database.delete();
  }
 }

 private void choose(Uri uri)throws Exception{
  m.openDeviceMapCatalogue();
  m.click("Память устройства");
  m.pickDeviceMap("Выбрать файл карты",new Intent().setData(uri));
 }

 private void chooseWithFileManager(Context context)throws Exception{
  m.openDeviceMapCatalogue();
  m.click("Память устройства");
  SharedPreferences compositions=context.getSharedPreferences("map-compositions",0);
  Map<String,?> before=compositions.getAll();
  openFileManagers();
  m.waitText(DeviceMapPickerFixture.LABEL);
  long back=SystemClock.uptimeMillis();
  for(int action:new int[]{KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP})
   m.getUiAutomation().injectInputEvent(new KeyEvent(back,SystemClock.uptimeMillis(),action,KeyEvent.KEYCODE_BACK,0),true);
  m.waitText("Выбрать файл карты");
  m.check(before.equals(compositions.getAll()),
    "closing the Android chooser keeps the current map stack");

  openFileManagers();
  Rect target=new Rect();
  m.waitText(DeviceMapPickerFixture.LABEL).getBoundsInScreen(target);
  m.mapEvidence("device-file-managers","after",DeviceMapPickerFixture.LABEL,
    "OS chooser offers an installed GET_CONTENT-only file manager");
  long down=SystemClock.uptimeMillis();
  for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
   MotionEvent tap=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,target.exactCenterX(),target.exactCenterY(),0);
   tap.setSource(InputDevice.SOURCE_TOUCHSCREEN);
   try{m.getUiAutomation().injectInputEvent(tap,true);}
   finally{tap.recycle();}
  }
  m.waitText("Добавить как слой");
 }

 private void openFileManagers()throws Exception{
  m.click("Выбрать файл карты");
  m.waitText("Файлы Android");
  m.click("Другой файловый менеджер");
 }

 private void apply(long project)throws Exception{
  m.click("Добавить как слой");
  m.stableMainMap(project,20000);
 }

 private void tile(MapLayersChecks layers,long project,int index,String name)throws Exception{
  List stack=(List)layers.f(layers.f(layers.stored(project),"composition"),"layers");
  m.check(stack.size()==index+1&&name.equals(layers.f(stack.get(index),"name")),"map is independently registered as a layer");
  String key=(String)layers.f(stack.get(index),"key");
  File stored=new File(m.getTargetContext().getFilesDir(),"local_overlay_"+project+"_"+key+".mbtiles");
  Object raster=m.tilesClass.getConstructor(File.class).newInstance(stored);
  Bitmap sample=(Bitmap)m.call(raster,"tile",new Class[]{int.class,int.class,int.class},2,2,2);
  try{
   m.check(sample!=null&&sample.getPixel(100,100)==Color.MAGENTA,"source pixel keeps the expected XYZ location");
   m.check(m.call(raster,"tile",new Class[]{int.class,int.class,int.class},2,2,1)==null,"north/south orientation is unambiguous");
  }finally{
   if(sample!=null)sample.recycle();
   m.call(raster,"close",new Class[]{});
  }
 }

 private static byte[] raster()throws Exception{
  Bitmap image=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
  try(ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
   image.eraseColor(Color.MAGENTA);
   image.compress(Bitmap.CompressFormat.PNG,100,bytes);
   return bytes.toByteArray();
  }finally{image.recycle();}
 }

 private static byte[] zip(String path,byte[] image)throws Exception{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(ZipOutputStream file=new ZipOutputStream(bytes)){
   file.putNextEntry(new ZipEntry(path));
   file.write(image);
   file.closeEntry();
  }
  return bytes.toByteArray();
 }

 private static void gpkg(File file,byte[] tile){
  try(SQLiteDatabase db=SQLiteDatabase.openOrCreateDatabase(file,null)){
   db.execSQL("CREATE TABLE gpkg_contents(table_name TEXT,data_type TEXT)");
   db.execSQL("CREATE TABLE gpkg_spatial_ref_sys(srs_id INTEGER,organization TEXT,organization_coordsys_id INTEGER)");
   db.execSQL("CREATE TABLE gpkg_tile_matrix_set(table_name TEXT,srs_id INTEGER,min_x REAL,max_y REAL)");
   db.execSQL("CREATE TABLE gpkg_tile_matrix(table_name TEXT,zoom_level INTEGER,matrix_width INTEGER,matrix_height INTEGER,"+
     "tile_width INTEGER,tile_height INTEGER,pixel_x_size REAL,pixel_y_size REAL)");
   db.execSQL("INSERT INTO gpkg_contents VALUES('map tiles','tiles')");
   db.execSQL("INSERT INTO gpkg_spatial_ref_sys VALUES(3857,'EPSG',3857)");
   db.execSQL("INSERT INTO gpkg_tile_matrix_set VALUES('map tiles',3857,0,0)");
   double scale=2*Math.PI*6378137.0/1024;
   db.execSQL("INSERT INTO gpkg_tile_matrix VALUES('map tiles',9,1,1,256,256,?,?)",new Object[]{scale,scale});
   db.execSQL("CREATE TABLE \"map tiles\"(zoom_level INTEGER,tile_column INTEGER,tile_row INTEGER,tile_data BLOB)");
   db.execSQL("INSERT INTO \"map tiles\" VALUES(9,0,0,?)",new Object[]{tile});
  }
 }

 private static void rmaps(File file,byte[] tile){
  try(SQLiteDatabase db=SQLiteDatabase.openOrCreateDatabase(file,null)){
   db.execSQL("CREATE TABLE tiles(x INTEGER,y INTEGER,z INTEGER,s INTEGER,image BLOB)");
   db.execSQL("INSERT INTO tiles VALUES(2,2,15,0,?)",new Object[]{tile});
  }
 }
}
