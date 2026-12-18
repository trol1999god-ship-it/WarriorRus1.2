package org.rabochaya.projects;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Converts addressable, aligned Web Mercator raster tiles into the project's MBTiles format. */
final class RasterTileImport {
 private static final int MAX_TILES=20_000, MAX_TILE=1_048_576;
 private static final long MAX_BYTES=512L*1024*1024;
 private static final double HALF_WORLD=Math.PI*6378137.0;
 private static final Pattern PATH=Pattern.compile("(?:[^/]+/)*([0-9]{1,2})/([0-9]{1,8})/([0-9]{1,8})\\.(png|jpe?g|webp)",Pattern.CASE_INSENSITIVE);

 private RasterTileImport(){}

 static void zip(File input,File output,boolean tms,DeviceMapImport.Cancellation cancellation)throws IOException{
  try(ZipFile archive=new ZipFile(input);Writer target=new Writer(output)){
   if(archive.size()>40_000)throw new IOException("Слишком много записей в ZIP");
   Enumeration<? extends ZipEntry> files=archive.entries();
   while(files.hasMoreElements()){
    cancellation.check();
    ZipEntry file=files.nextElement();
    if(file.isDirectory())continue;
    String name=file.getName();
    if(name.length()>512||name.startsWith("/")||name.contains("\\")||name.contains("../")||name.contains("/./"))throw new IOException("Некорректный путь тайла ZIP");
    Matcher match=PATH.matcher(name);
    if(!match.matches())continue;
    int zoom=Integer.parseInt(match.group(1)),x=Integer.parseInt(match.group(2)),row=Integer.parseInt(match.group(3));
    position(zoom,x,row);
    if(file.getSize()<1||file.getSize()>MAX_TILE)throw new IOException("Недопустимый размер тайла ZIP");
    try(InputStream tile=archive.getInputStream(file)){
     ByteArrayOutputStream bytes=new ByteArrayOutputStream((int)file.getSize());
     byte[] buffer=new byte[8192];
     for(int n;(n=tile.read(buffer))!=-1;){
      if(n>MAX_TILE-bytes.size())throw new IOException("Тайл ZIP превышает 1 МиБ");
      bytes.write(buffer,0,n);
     }
     target.tile(zoom,x,tms?(1<<zoom)-1-row:row,bytes.toByteArray());
    }
   }
   target.commit(cancellation);
  }catch(RuntimeException invalid){throw new IOException("Не удалось импортировать тайлы ZIP",invalid);}
 }

 static void geopackage(File input,File output,DeviceMapImport.Cancellation cancellation)throws IOException{
  try(SQLiteDatabase db=SQLiteDatabase.openDatabase(input.getPath(),null,
      SQLiteDatabase.OPEN_READONLY|SQLiteDatabase.NO_LOCALIZED_COLLATORS)){
   for(String table:new String[]{"gpkg_contents","gpkg_tile_matrix_set","gpkg_tile_matrix","gpkg_spatial_ref_sys"})requirePhysical(db,table);
   String name=tileTable(db);
   requirePhysical(db,name);
   double left,top;
   try(Cursor set=db.rawQuery("SELECT m.min_x,m.max_y FROM gpkg_tile_matrix_set m JOIN gpkg_spatial_ref_sys s "+
      "ON s.srs_id=m.srs_id WHERE m.table_name=? AND upper(s.organization)='EPSG' AND s.organization_coordsys_id=3857",new String[]{name})){
    if(!set.moveToFirst()||set.isNull(0)||set.isNull(1))throw new IOException("Нужен растровый GeoPackage в EPSG:3857");
    left=set.getDouble(0);
    top=set.getDouble(1);
    if(set.moveToNext())throw new IOException("Несколько матриц для одной карты GeoPackage");
   }
   Map<Long,Matrix> matrices=matrices(db,name,left,top);
   String tiles="SELECT zoom_level,tile_column,tile_row,CASE WHEN length(tile_data) BETWEEN 1 AND "+MAX_TILE+
     " THEN tile_data END FROM "+quoted(name)+" LIMIT "+(MAX_TILES+1);
   try(Writer target=new Writer(output);Cursor pixel=db.rawQuery(tiles,null)){
    while(pixel.moveToNext()){
     cancellation.check();
     if(pixel.getType(0)!=Cursor.FIELD_TYPE_INTEGER||pixel.getType(1)!=Cursor.FIELD_TYPE_INTEGER||
        pixel.getType(2)!=Cursor.FIELD_TYPE_INTEGER||pixel.getType(3)!=Cursor.FIELD_TYPE_BLOB)throw new IOException("Недопустимая запись тайла GeoPackage");
     Matrix matrix=matrices.get(pixel.getLong(0));
     long x=pixel.getLong(1),y=pixel.getLong(2);
     if(matrix==null||x<0||y<0||x>=matrix.width||y>=matrix.height)throw new IOException("Тайл GeoPackage вне матрицы");
     target.tile(matrix.zoom,matrix.left+(int)x,matrix.top+(int)y,pixel.getBlob(3));
    }
    target.commit(cancellation);
   }
  }catch(RuntimeException invalid){throw new IOException("Не удалось импортировать GeoPackage",invalid);}
 }

 static void rmaps(File input,File output,DeviceMapImport.Cancellation cancellation)throws IOException{
  try(SQLiteDatabase db=SQLiteDatabase.openDatabase(input.getPath(),null,
      SQLiteDatabase.OPEN_READONLY|SQLiteDatabase.NO_LOCALIZED_COLLATORS)){
   requirePhysical(db,"tiles");
   // Classic RMaps/Big Planet uses inverted zoom and top-origin rows, selected explicitly.
   String tiles="SELECT x,y,z,s,CASE WHEN length(image) BETWEEN 1 AND "+MAX_TILE+
     " THEN image END FROM tiles LIMIT "+(MAX_TILES+1);
   try(Writer target=new Writer(output);Cursor pixel=db.rawQuery(tiles,null)){
    Long source=null;
    while(pixel.moveToNext()){
     cancellation.check();
     for(int i=0;i<4;i++)if(pixel.getType(i)!=Cursor.FIELD_TYPE_INTEGER)throw new IOException("Недопустимый адрес тайла RMaps");
     long x=pixel.getLong(0),y=pixel.getLong(1),z=pixel.getLong(2),current=pixel.getLong(3);
     if(z< -6||z>17||x<0||y<0||x>(1<<23)||y>(1<<23)||pixel.getType(4)!=Cursor.FIELD_TYPE_BLOB)
      throw new IOException("Недопустимая запись тайла RMaps");
     if(source==null)source=current;
     else if(source!=current)throw new IOException("В файле RMaps несколько источников тайлов");
     target.tile(17-(int)z,(int)x,(int)y,pixel.getBlob(4));
    }
    target.commit(cancellation);
   }
  }catch(RuntimeException invalid){throw new IOException("Нужна растровая таблица RMaps tiles(x,y,z,s,image)",invalid);}
 }

 private static String tileTable(SQLiteDatabase db)throws IOException{
  try(Cursor maps=db.rawQuery("SELECT table_name FROM gpkg_contents WHERE data_type='tiles' LIMIT 2",null)){
   if(!maps.moveToFirst())throw new IOException("GeoPackage не содержит растровых тайлов");
   String name=maps.getString(0);
   if(name==null||name.isEmpty()||name.length()>255||name.indexOf(0)>=0)throw new IOException("Недопустимое имя карты GeoPackage");
   if(maps.moveToNext())throw new IOException("В этом GeoPackage несколько растровых карт. Нужен файл с одной картой");
   return name;
  }
 }

 private static final class Matrix{
  final int zoom,left,top,width,height;
  Matrix(int zoom,int left,int top,int width,int height){this.zoom=zoom;this.left=left;this.top=top;this.width=width;this.height=height;}
 }

 private static Map<Long,Matrix> matrices(SQLiteDatabase db,String name,double left,double top)throws IOException{
  Map<Long,Matrix> matrices=new HashMap<>();
  boolean[] zooms=new boolean[24];
  try(Cursor row=db.rawQuery("SELECT zoom_level,matrix_width,matrix_height,tile_width,tile_height,pixel_x_size,pixel_y_size "+
      "FROM gpkg_tile_matrix WHERE table_name=? LIMIT 25",new String[]{name})){
   while(row.moveToNext()){
    long width=row.getLong(1),height=row.getLong(2),side=row.getLong(3);
    double span=side*row.getDouble(5),heightSpan=row.getLong(4)*row.getDouble(6);
    if(side!=256||row.getLong(4)!=256||!(span>0)||Math.abs(span-heightSpan)>span*1e-8)throw new IOException("Нужны квадратные тайлы GeoPackage 256 × 256 с одинаковым шагом");
    double level=Math.log(2*HALF_WORLD/span)/Math.log(2);
    long zoom=Math.round(level);
    if(!(Math.abs(level-zoom)<1e-7)||zoom<0||zoom>23||zooms[(int)zoom])throw new IOException("Матрица GeoPackage вне стандартной сетки Web Mercator");
    int total=1<<(int)zoom;
    int x=offset((left+HALF_WORLD)/span),y=offset((HALF_WORLD-top)/span);
    if(width<1||height<1||width>total-x||height>total-y)throw new IOException("Матрица GeoPackage вне мира Web Mercator");
    zooms[(int)zoom]=true;
    if(matrices.put(row.getLong(0),new Matrix((int)zoom,x,y,(int)width,(int)height))!=null)
     throw new IOException("Повторяющийся уровень GeoPackage");
   }
  }
  if(matrices.isEmpty())throw new IOException("Нет матрицы растровых тайлов GeoPackage");
  return matrices;
 }

 private static int offset(double value)throws IOException{
  long nearest=Math.round(value);
  if(!(Math.abs(value-nearest)<1e-6)||nearest<0||nearest>(1<<23))
   throw new IOException("GeoPackage не выровнен по глобальной сетке тайлов");
  return (int)nearest;
 }

 private static void requirePhysical(SQLiteDatabase db,String table)throws IOException{
  try(Cursor row=db.rawQuery("SELECT type,sql FROM sqlite_master WHERE name=?",new String[]{table})){
   if(!row.moveToFirst()||!"table".equals(row.getString(0))||row.isNull(1)||
       !row.getString(1).trim().toUpperCase(Locale.ROOT).startsWith("CREATE TABLE"))
    throw new IOException("Нет физической таблицы: "+table);
  }
 }

 private static String quoted(String name){return "\""+name.replace("\"","\"\"")+"\"";}

 private static void position(int z,int x,int y)throws IOException{
  if(z<0||z>23||x<0||y<0||x>=(1<<z)||y>=(1<<z))throw new IOException("Координаты тайла вне допустимого уровня");
 }

 static final class Writer implements AutoCloseable{
  final SQLiteDatabase db;
  final SQLiteStatement insert;
  int count;
  long size;

  Writer(File file){
   db=SQLiteDatabase.openOrCreateDatabase(file,null);
   try{
    db.execSQL("CREATE TABLE metadata(name TEXT PRIMARY KEY,value TEXT)");
    db.execSQL("INSERT INTO metadata VALUES('scheme','xyz')");
    db.execSQL("CREATE TABLE tiles(zoom_level INTEGER,tile_column INTEGER,tile_row INTEGER,tile_data BLOB,"+
      "PRIMARY KEY(zoom_level,tile_column,tile_row))");
    insert=db.compileStatement("INSERT INTO tiles VALUES(?,?,?,?)");
    db.beginTransaction();
   }catch(RuntimeException failure){db.close();throw failure;}
  }

  void tile(int z,int x,int y,byte[] pixels)throws IOException{
   position(z,x,y);
   if(++count>MAX_TILES||pixels==null||pixels.length==0||pixels.length>MAX_TILE||pixels.length>MAX_BYTES-size)
    throw new IOException("Превышен предел размера или количества тайлов");
   BitmapFactory.Options probe=new BitmapFactory.Options();
   probe.inJustDecodeBounds=true;
   BitmapFactory.decodeByteArray(pixels,0,pixels.length,probe);
   if(probe.outWidth!=256||probe.outHeight!=256||
      !("image/png".equals(probe.outMimeType)||"image/jpeg".equals(probe.outMimeType)||"image/webp".equals(probe.outMimeType)))
    throw new IOException("Нужен растровый тайл PNG, JPEG или WebP 256 × 256");
   insert.bindLong(1,z);
   insert.bindLong(2,x);
   insert.bindLong(3,y);
   insert.bindBlob(4,pixels);
   insert.executeInsert();
   size+=pixels.length;
  }

  void commit(DeviceMapImport.Cancellation cancellation)throws IOException{
   cancellation.check();
   if(count==0)throw new IOException("В файле нет тайлов z/x/y");
   db.setTransactionSuccessful();
  }

  void bounds(double west,double south,double east,double north){
   db.execSQL("INSERT INTO metadata VALUES('bounds',?)",new Object[]{
      String.format(Locale.US,"%.12f,%.12f,%.12f,%.12f",west,south,east,north)});
  }

  @Override public void close(){
   try{db.endTransaction();}
   finally{insert.close();db.close();}
  }
 }
}
