package org.rabochaya.projects;
import android.content.*;import android.database.*;import android.database.sqlite.*;import android.graphics.*;import java.io.*;import java.net.*;import javax.net.ssl.HttpsURLConnection;import java.util.*;
/** GET-only tile transport and durable private MBTiles cache. No project/attachment access. */
public final class OnlineTiles implements Closeable {
 interface Request { boolean cancelled(); }
 private static final Request KEEP=()->false;
 public static final long MAX_BYTES=256L*1024*1024;private static final int MAX_TILE=1048576;private final SQLiteDatabase db;public final TileSource source;private volatile boolean closed;private volatile HttpsURLConnection active;
 private static final java.util.regex.Pattern ARCGIS_TILE=java.util.regex.Pattern.compile(
   "/arcgis/rest/services/(?:[a-z0-9_]+/)+MapServer/tile/[0-9]+/[0-9]+/[0-9]+",
   java.util.regex.Pattern.CASE_INSENSITIVE);
 private static final String WORLD_IMAGERY_TILE=
   "https://services.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/";
 private volatile long esriDnsRetryAt;
 private final boolean readOnly;
 public OnlineTiles(Context context,TileSource source)throws IOException{this(context,source,false);}
 static OnlineTiles openSnapshot(Context context,TileSource source)throws IOException{
  return new OnlineTiles(context,source,true);
 }
 private OnlineTiles(Context context,TileSource source,boolean readOnly)throws IOException{
  this.source=source;
  this.readOnly=readOnly;
  File dir=TileCacheDirectory.directory(context),file=new File(dir,source.id+".mbtiles");
  if(readOnly){
   db=file.isFile()?SQLiteDatabase.openDatabase(file.getPath(),null,
     SQLiteDatabase.OPEN_READONLY|SQLiteDatabase.NO_LOCALIZED_COLLATORS):null;
   return;
  }
  if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Не удалось создать кеш");
  db=SQLiteDatabase.openOrCreateDatabase(file,null);
  db.execSQL("CREATE TABLE IF NOT EXISTS tiles(zoom_level INTEGER NOT NULL,tile_column INTEGER NOT NULL,tile_row INTEGER NOT NULL,tile_data BLOB NOT NULL,expires INTEGER NOT NULL,etag TEXT,modified TEXT,pinned INTEGER NOT NULL DEFAULT 0)");db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS tile_index ON tiles(zoom_level,tile_column,tile_row)");db.execSQL("CREATE TABLE IF NOT EXISTS metadata(name TEXT PRIMARY KEY,value TEXT)");putMeta("name",source.name);putMeta("attribution",source.attribution);putMeta("scheme","tms");putMeta("type","baselayer");}
 private void putMeta(String key,String value){ContentValues v=new ContentValues();v.put("name",key);v.put("value",value);db.insertWithOnConflict("metadata",null,v,SQLiteDatabase.CONFLICT_REPLACE);}
 public synchronized long[] stats(){try(Cursor c=db.rawQuery("SELECT count(*),coalesce(sum(length(tile_data)),0),coalesce(sum(pinned),0) FROM tiles",null)){c.moveToFirst();return new long[]{c.getLong(0),c.getLong(1),c.getLong(2)};}}
 private String[] args(int z,int x,int y){source.url(z,x,y);return new String[]{Integer.toString(z),Integer.toString(x),Long.toString(MapMath.tmsRow(z,y))};}
 public synchronized List<int[]> keys()throws IOException{ArrayList<int[]> result=new ArrayList<>();try(Cursor c=db.rawQuery("SELECT zoom_level,tile_column,tile_row FROM tiles ORDER BY zoom_level,tile_column,tile_row",null)){while(c.moveToNext()){if(result.size()>=20000)throw new IOException("Для одного экспорта выберите кеш до 20 000 тайлов");int z=c.getInt(0),x=c.getInt(1);long row=c.getLong(2);if(z<0||z>23||x<0||x>=(1<<z)||row<0||row>=(1L<<z))throw new IOException("Некорректный индекс кеша");result.add(new int[]{z,x,(int)MapMath.tmsRow(z,row)});}}return result;}
 public synchronized Bitmap tile(int z,int x,int y,boolean network)throws IOException{
  return tile(z,x,y,network,KEEP);
 }
 synchronized Bitmap tile(int z,int x,int y,boolean network,Request request)throws IOException{
  return db==null?null:decode(bytes(z,x,y,network&&!readOnly,false,request),esriBlankTile(source.url(z,x,y)));
 }
 private static Bitmap decode(byte[] data,boolean worldImagery){
  Bitmap bitmap=OfflineTiles.decode(data);
  if(bitmap!=null&&worldImagery&&ArcGisBlankTile.matches(bitmap)){bitmap.recycle();return null;}
  return bitmap;
 }
 private static boolean esriBlankTile(String url){
  return url.regionMatches(true,0,WORLD_IMAGERY_TILE,0,WORLD_IMAGERY_TILE.length())
    ||url.startsWith("https://services.arcgisonline.com/ArcGIS/rest/services/Reference/");
 }
 public synchronized boolean contains(int z,int x,int y){String[] key=args(z,x,y);try(Cursor c=db.rawQuery("SELECT 1 FROM tiles WHERE zoom_level=? AND tile_column=? AND tile_row=? AND typeof(tile_data)='blob' AND length(tile_data) BETWEEN 1 AND 1048576 LIMIT 1",key)){return c.moveToFirst();}}
 synchronized boolean fresh(int z,int x,int y){
  try(Cursor c=db.rawQuery("SELECT expires FROM tiles WHERE zoom_level=? AND tile_column=? AND tile_row=?",args(z,x,y))){
   return c.moveToFirst()&&c.getLong(0)>System.currentTimeMillis();
  }
 }
 public synchronized void download(int z,int x,int y)throws IOException{if(source.cacheOnly())throw new IOException("Поставщик завершил онлайн-доступ. Доступен сохранённый кеш.");if(!source.canDownload(z))throw new IOException("Источник разрешает только просмотр; выберите источник с разрешённым скачиванием");bytes(z,x,y,true,true,KEEP);}
 private void requireActive(Request request)throws IOException{
  if(closed||request.cancelled())throw new InterruptedIOException("Загрузка отменена");
 }
 private byte[] bytes(int z,int x,int y,boolean network,boolean pin,Request guard)throws IOException{
  requireActive(guard);network=network&&!source.cacheOnly();String[] key=args(z,x,y);byte[] old=null;long expires=0;String etag=null,modified=null;int pinned=0;
  try(Cursor c=db.rawQuery("SELECT tile_data,expires,etag,modified,pinned FROM tiles WHERE zoom_level=? AND tile_column=? AND tile_row=?",key)){if(c.moveToFirst()){old=c.getBlob(0);expires=c.getLong(1);etag=c.getString(2);modified=c.getString(3);pinned=c.getInt(4);}}
  String address=source.url(z,x,y);
  boolean rejectsBlank=esriBlankTile(address);
  if(network&&rejectsBlank&&old!=null){
   Bitmap cached=decode(old,true);
   if(cached==null){
    old=null;
    etag=null;
    modified=null;
    pinned=0;
   }else cached.recycle();
  }
  if(old!=null&&(!network||pin||expires>System.currentTimeMillis())){if(pin&&pinned==0){ContentValues v=new ContentValues();v.put("pinned",1);if(db.update("tiles",v,"zoom_level=? AND tile_column=? AND tile_row=?",key)!=1)throw new IOException("Не удалось закрепить тайл в кеше. Повторите загрузку");}return old;}if(!network)return old;
  try {
   URL request=new URL(address);
   if(source.isCatalogueLeaf()&&"elevation.nationalmap.gov".equals(request.getHost())
     &&"/arcgis/rest/services/3DEPElevation/ImageServer/exportImage".equals(request.getPath())
     &&request.getQuery()!=null&&request.getQuery().contains("Contour%2025")){
    request=new URL("https://carto.nationalmap.gov/arcgis/rest/services/contours/MapServer/export"
      +"?f=image&dpi=96&format=png32&transparent=true&bbox="+TileProjection.bbox(z,x,y)
      +"&bboxSR=3857&imageSR=3857&size=256,256");
    // Validators from the old ImageServer must not be used on the new MapServer.
    etag=null;
    modified=null;
   }
   int code=connectTile(request,etag,modified,guard);
   HttpsURLConnection connection=active;
   if("true".equalsIgnoreCase(connection.getHeaderField("blank-tile"))||rejectsBlank&&code==404){
    if(pin)throw new IOException("На этом уровне у карты нет тайла");
    return old;
   }
   if(code!=200&&!(code==304&&old!=null))throw new IOException("Сервер карты: HTTP "+code+". Повторите позже или проверьте источник");
   String control=connection.getHeaderField("Cache-Control");boolean noStore=control!=null&&control.toLowerCase(Locale.US).contains("no-store");if(pin&&noStore)throw new IOException("Сервер запрещает сохранять эти тайлы");byte[] result=old;
   if(code==200){long size=connection.getContentLength();if(size>MAX_TILE)throw new IOException("Тайл больше 1 МиБ");try(InputStream in=connection.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[16384];int n;while((n=in.read(buffer))!=-1){requireActive(guard);if(out.size()+n>MAX_TILE)throw new IOException("Тайл больше 1 МиБ");out.write(buffer,0,n);}result=out.toByteArray();}Bitmap checked=OfflineTiles.decode(result);if(checked==null)throw new IOException("Источник вернул не растровый тайл PNG/JPEG/WebP");
    boolean blank=rejectsBlank&&ArcGisBlankTile.matches(checked);
    checked.recycle();
    if(blank){
     if(pin)throw new IOException("На этом уровне у карты нет тайла");
     return old;
    }
   }
   requireActive(guard);if(noStore){db.delete("tiles","zoom_level=? AND tile_column=? AND tile_row=?",key);return result;}
   long now=System.currentTimeMillis(),until=expiry(control,connection.getExpiration(),now);ContentValues v=new ContentValues();v.put("zoom_level",z);v.put("tile_column",x);v.put("tile_row",MapMath.tmsRow(z,y));v.put("tile_data",result);v.put("expires",until);String newEtag=connection.getHeaderField("ETag"),newModified=connection.getHeaderField("Last-Modified");v.put("etag",newEtag!=null?newEtag:(code==304?etag:null));v.put("modified",newModified!=null?newModified:(code==304?modified:null));v.put("pinned",pin?1:pinned);
   db.beginTransaction();try{long[] totals=stats();long replaced=0;try(Cursor c=db.rawQuery("SELECT length(tile_data) FROM tiles WHERE zoom_level=? AND tile_column=? AND tile_row=?",key)){if(c.moveToFirst())replaced=c.getLong(0);}if(totals[1]-replaced+result.length>MAX_BYTES){
    if(!pin)return result;
    throw new IOException("Кеш источника заполнен (256 МиБ). Очистите его или уменьшите область");
   }requireActive(guard);if(db.insertWithOnConflict("tiles",null,v,SQLiteDatabase.CONFLICT_REPLACE)<0)throw new IOException("Не удалось записать тайл в кеш. Проверьте свободное место и повторите загрузку");db.setTransactionSuccessful();}finally{db.endTransaction();}return result;
  }catch(IOException e){if(old!=null&&!pin&&!guard.cancelled())return old;throw e;}finally{HttpsURLConnection connection=active;active=null;if(connection!=null)connection.disconnect();}
 }
 // Retain the catalogue URL as the cache key. Only the transport host can change.
 private int connectTile(URL url,String etag,String modified,Request guard)throws IOException{
  boolean hasEsriMirror=source.isCatalogueLeaf()&&"services.arcgisonline.com".equalsIgnoreCase(url.getHost())
    &&ARCGIS_TILE.matcher(url.getPath()).matches()
    &&url.getQuery()==null;
  if(url.getQuery()==null&&esriBlankTile(url.toExternalForm()))url=new URL(url.toExternalForm()+"?blankTile=false");
  if(!hasEsriMirror)return connect(url,etag,modified,guard);
  long now=android.os.SystemClock.elapsedRealtime();
  if(now>=esriDnsRetryAt){
   try{return connect(url,etag,modified,guard);}
   catch(UnknownHostException unresolved){
    HttpsURLConnection failed=active;
    active=null;
    if(failed!=null)failed.disconnect();
    esriDnsRetryAt=now+30000;
   }
  }
  return connect(new URL("https","server.arcgisonline.com",url.getFile()),etag,modified,guard);
 }
 private int connect(URL url,String etag,String modified,Request guard)throws IOException{
  requireActive(guard);
  HttpsURLConnection connection=(HttpsURLConnection)url.openConnection();
  active=connection;
  connection.setInstanceFollowRedirects(false);
  connection.setConnectTimeout(10000);
  connection.setReadTimeout(15000);
  connection.setRequestMethod("GET");
  connection.setDoOutput(false);
  connection.setRequestProperty("User-Agent","RabochayaKarta/26 (Android; interactive raster map)");
  connection.setRequestProperty("Accept","image/png,image/jpeg,image/webp,image/*;q=0.8");
  if(etag!=null)connection.setRequestProperty("If-None-Match",etag);
  if(modified!=null)connection.setRequestProperty("If-Modified-Since",modified);
  requireActive(guard);
  return connection.getResponseCode();
 }
 public static long expiry(String control,long expires,long now){if(control!=null){for(String part:control.toLowerCase(Locale.US).split(",")){String p=part.trim();if(p.equals("no-cache"))return now;}
   for(String part:control.toLowerCase(Locale.US).split(",")){String p=part.trim();if(p.startsWith("max-age="))try{long seconds=Long.parseLong(p.substring(8).replace("\"",""));return now+Math.max(0,Math.min(31536000,seconds))*1000;}catch(NumberFormatException ignored){}}
  }return expires>0?expires:now+7L*24*3600*1000;}
 void retryDns(){esriDnsRetryAt=0;}
 public void interrupt(){HttpsURLConnection connection=active;if(connection!=null)connection.disconnect();}
 public void cancel(){closed=true;HttpsURLConnection connection=active;if(connection!=null)connection.disconnect();}
 public synchronized void clear(){db.delete("tiles",null,null);db.execSQL("VACUUM");}
 public synchronized void close(){cancel();if(db!=null)db.close();}
}
