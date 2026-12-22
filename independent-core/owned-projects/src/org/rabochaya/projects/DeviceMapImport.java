package org.rabochaya.projects;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** Copies explicitly selected maps into the project before publishing the new stack. */
final class DeviceMapImport {
 interface Cancellation {
  void check() throws IOException;
 }

 private DeviceMapImport(){}

 static final class Installed {
  final String layerId;
  final double[] bounds;
  Installed(String layerId,double[] bounds){this.layerId=layerId;this.bounds=bounds;}
 }

 static String name(Context context,Uri uri)throws IOException{
  if(uri==null||!"content".equals(uri.getScheme()))throw new IOException("Выберите локальный документ");
  try(Cursor row=context.getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
   if(row!=null&&row.moveToFirst()){
    String name=row.getString(0);
    if(name!=null&&!name.trim().isEmpty()&&name.length()<=255&&!name.contains("/")&&!name.contains("\\"))return name;
   }
  }catch(IllegalArgumentException unsupportedProjection){
   // Some local providers expose only the last segment, without OpenableColumns.
  }
  String path=uri.getLastPathSegment();
  if(path!=null){
   String leaf=path.substring(path.lastIndexOf('/')+1);
   if(leaf.length()<=255&&!leaf.contains("\\")&&(supports(leaf)||LocalMarksStorage.supported(leaf)))return leaf;
  }
  throw new IOException("Имя файла недоступно. Выберите файл через Файлы Android.");
 }

 static boolean isOzi(String name){return name.toLowerCase(Locale.ROOT).endsWith(".map");}
 static boolean isTileZip(String name){return name.toLowerCase(Locale.ROOT).endsWith(".zip");}
 static boolean isSQLiteFamily(String name){
  return name.toLowerCase(Locale.ROOT).matches(".*\\.(sqlitedb|sqlite3?|db3|db)");
 }
 static boolean supports(String name){
  return isSQLiteFamily(name)||name.toLowerCase(Locale.ROOT)
    .matches(".+\\.(mbtiles|gpkg|tiff?|pgd|map|zip)");
 }

 static Installed install(Context context,long project,MapCompositionSettings.Snapshot previous,
                     Uri map,String mapName,Uri image,String imageName,OziCalibration.Encoding encoding,
                     boolean overlay,boolean alternateRows,Cancellation cancellation)throws IOException{
  MapComposition.Layer layer=MapComposition.Layer.imported(mapName.substring(0,Math.min(mapName.length(),100)));
  MapComposition displayed=MapCompositionSettings.displayed(context,previous);
  if(!overlay)for(MapComposition.Layer existing:displayed.layers)
   if(existing.visible)displayed=displayed.visible(existing.id,false);
  MapComposition next=displayed.add(layer);
  String extension=mapName.toLowerCase(Locale.ROOT);
  boolean tiff=extension.endsWith(".tif")||extension.endsWith(".tiff");
  boolean ozi=isOzi(mapName);
  boolean tileZip=isTileZip(mapName),geopackage=extension.endsWith(".gpkg");
  boolean pgd=extension.endsWith(".pgd");
  boolean rmaps=alternateRows&&isSQLiteFamily(mapName);
  if(ozi&&image==null)throw new IOException("Выберите .map вместе с его изображением");
  File source=null,companion=null,output=null;
  try{
   source=File.createTempFile("device-map-",".tmp",context.getFilesDir());
   copy(context,map,source,ozi?OziCalibration.MAX_BYTES:Long.MAX_VALUE,cancellation);
   if(!rmaps&&isSQLiteFamily(mapName)){
    try(OfflineTiles verified=new OfflineTiles(source)){}
    catch(IOException unsupported){rmaps=true;}
   }
   if(tiff||ozi||tileZip||geopackage||rmaps||pgd){
    output=File.createTempFile("device-map-",".mbtiles",context.getFilesDir());
    if(tiff)GeoTiffImport.write(source,output,(done,total)->cancellation.check());
    else if(tileZip)RasterTileImport.zip(source,output,alternateRows,cancellation);
    else if(geopackage)RasterTileImport.geopackage(source,output,cancellation);
    else if(rmaps)RasterTileImport.rmaps(source,output,cancellation);
    else if(pgd)PgdMapImport.write(source,output,cancellation);
    else{
     companion=File.createTempFile("device-image-",".tmp",context.getFilesDir());
     copy(context,image,companion,Long.MAX_VALUE,cancellation);
     OziImport.write(source,companion,imageName,output,(done,total)->cancellation.check(),encoding);
    }
   }else output=source;
   double[] bounds;
   try(OfflineTiles verified=new OfflineTiles(output)){bounds=verified.bounds();}
   publish(context,project,previous,next,layer,output,cancellation);
   return new Installed(layer.id,bounds);
  }finally{
   if(companion!=null)companion.delete();
   if(output!=null&&output!=source)output.delete();
   if(source!=null)source.delete();
  }
 }

 private static void publish(Context context,long project,MapCompositionSettings.Snapshot previous,
                             MapComposition next,MapComposition.Layer layer,File input,
                             Cancellation cancellation)throws IOException{
  synchronized(MapCompositionSettings.class){
   cancellation.check();
   ProjectStore projects=new ProjectStore(context);
   try{if(!projects.exists(project))throw new IOException("Проект больше не существует");}
   finally{projects.close();}
   File target=LocalRasterStore.mapFile(context,project,layer.key);
   LocalRasterStore.replace(input,target,"absent");
   boolean committed=false;
   try{
    MapCompositionSettings.save(context,project,previous,next,true);
    committed=true;
   }finally{
    if(!committed)LocalRasterStore.remove(target);
   }
  }
 }

 private static void copy(Context context,Uri uri,File target,long limit,Cancellation cancellation)throws IOException{
  if(uri==null||!"content".equals(uri.getScheme()))throw new IOException("Выберите локальный документ");
  try(InputStream in=context.getContentResolver().openInputStream(uri)){
   if(in==null)throw new IOException("Не удалось открыть выбранный файл");
   copy(in,target,limit,cancellation);
  }
 }

 static void copy(InputStream in,File target,long limit,Cancellation cancellation)throws IOException{
  try(FileOutputStream out=new FileOutputStream(target)){
   byte[] buffer=new byte[65536];
   long size=0;
   for(int n;(n=in.read(buffer))!=-1;){
    cancellation.check();
    if(n>limit-size)throw new IOException("Файл превышает предел импорта");
    out.write(buffer,0,n);
    size+=n;
   }
   out.getFD().sync();
  }catch(IOException failure){
   if(failure.getMessage()!=null&&failure.getMessage().contains("ENOSPC"))
    throw new IOException("Недостаточно места для импорта карты",failure);
   throw failure;
  }
 }
}
