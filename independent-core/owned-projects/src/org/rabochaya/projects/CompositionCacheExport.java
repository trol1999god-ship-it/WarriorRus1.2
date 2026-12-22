package org.rabochaya.projects;
import android.content.*;import android.database.sqlite.*;import android.graphics.*;import java.io.*;import java.util.*;
/** Offline-only image snapshot of the saved project composition; no KML or tile downloads. */
public final class CompositionCacheExport {
 private static final long MAX_BYTES=512L*1024*1024;
 private CompositionCacheExport(){}
 private static final class Group implements Closeable {
  final MapComposition.Layer model;OnlineTiles[] readers;TileSource[] sources;OfflineTiles local;BundledTiles bundled;
  Group(Context context,long project,MapComposition.Layer layer)throws IOException{this(context,project,layer,false);}
  Group(Context context,long project,MapComposition.Layer layer,boolean snapshot)throws IOException{
   model=layer;
   try{
    if("local".equals(layer.kind))local=new OfflineTiles(LocalRasterStore.mapFile(context,project,layer.key));
    else if("bundled".equals(layer.kind))bundled=new BundledTiles(context.getAssets());
    else{
     TileSource source=layer.source();
     if(source==null)throw new IOException("Источник отсутствует в каталоге: "+layer.name);
     sources=source.leafs();
     readers=new OnlineTiles[sources.length];
     for(int i=0;i<sources.length;i++)readers[i]=snapshot?
       OnlineTiles.openSnapshot(context,sources[i]):new OnlineTiles(context,sources[i]);
    }
   }catch(Exception e){
    close();
    if(e instanceof IOException)throw (IOException)e;
    throw new IOException("Не удалось открыть слой: "+layer.name,e);
   }
  }
  public void close(){if(local!=null)local.close();if(readers!=null)for(OnlineTiles r:readers)if(r!=null)r.close();}
  void keys(TreeMap<String,int[]> keys)throws IOException{if(readers!=null){for(int i=0;i<readers.length;i++)for(int[] key:readers[i].keys()){int z=key[0],n=1<<z,first=key[2],last=first;if(sources[i].ellipsoid){first=Math.max(0,(int)Math.floor(MapMath.y(TileProjection.latitude(key[2]/(double)n,true))*n+1e-9));last=Math.min(n-1,(int)Math.ceil(MapMath.y(TileProjection.latitude((key[2]+1.0)/n,true))*n-1e-9)-1);}for(int y=first;y<=last;y++)add(keys,z,key[1],y);}}else if(local!=null){for(int[] key:local.keys())add(keys,key[0],key[1],key[2]);}else for(int z=1;z<=3;z++)for(int x=0;x<(1<<z);x++)for(int y=0;y<(1<<z);y++)add(keys,z,x,y);}
  Bitmap render(int z,int x,int y)throws IOException{return render(z,x,y,null);}
  Bitmap render(int z,int x,int y,boolean[] detail)throws IOException{if(model.terrainStyle()!=null)return renderTerrain(z,x,y,detail);
   if(readers!=null)return CacheExport.render(readers,sources,z,x,y,detail);int sourceZoom=local!=null?local.zoomFor(z):bundled.zoomFor(z),sourceN=1<<sourceZoom,n=1<<z;double left=x/(double)n,top=y/(double)n,right=(x+1.0)/n,bottom=(y+1.0)/n;int firstX=Math.max(0,(int)Math.floor(left*sourceN)),lastX=Math.min(sourceN-1,(int)Math.ceil(right*sourceN)-1),firstY=Math.max(0,(int)Math.floor(top*sourceN)),lastY=Math.min(sourceN-1,(int)Math.ceil(bottom*sourceN)-1);if((long)(lastX-firstX+1)*(lastY-firstY+1)>32)throw new IOException("Для этого сочетания уровней нужно больше 32 исходных тайлов на выходной тайл");Bitmap result=null;try{Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);for(int sy=firstY;sy<=lastY;sy++)for(int sx=firstX;sx<=lastX;sx++){Bitmap tile=local!=null?local.tile(sourceZoom,sx,sy):bundled.tile(sourceZoom,sx,sy);if(tile==null)continue;if(detail!=null&&sourceZoom==z)detail[0]=true;try{if(result==null)result=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(result);float px=(float)((sx/(double)sourceN-left)*n*256),py=(float)((sy/(double)sourceN-top)*n*256),size=(float)(n/(double)sourceN*256);canvas.drawBitmap(tile,null,new RectF(px,py,px+size,py+size),paint);}finally{tile.recycle();}}return result;}catch(IOException|RuntimeException e){if(result!=null)result.recycle();throw e;}}
  private Bitmap renderTerrain(int zoom,int x,int y,boolean[] detail)throws IOException{
   int sourceZoom=readers[0].source.zoomFor(zoom),shift=zoom-sourceZoom;
   int row=y>>shift;
   Bitmap tile=TerrainTileColors.render(readers[0].tile(sourceZoom,x>>shift,row,false),model.terrainStyle(),sourceZoom,x>>shift,row,readers[0]);
   if(tile==null)return null;
   if(shift==0){if(detail!=null)detail[0]=true;return tile;}
   try{
    int scale=1<<shift,mask=scale-1;
    float left=-(x&mask)*256f,top=-(y&mask)*256f,size=256f*scale;
    Bitmap result=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
    new Canvas(result).drawBitmap(tile,null,new RectF(left,top,left+size,top+size),new Paint(Paint.FILTER_BITMAP_FLAG));
    return result;
   }finally{tile.recycle();}
  }
 }
 private static void add(TreeMap<String,int[]> keys,int z,int x,int y)throws IOException{keys.put(z+"/"+x+"/"+y,new int[]{z,x,y});if(keys.size()>20000)throw new IOException("Экспорт ограничен 20 000 выходных тайлов");}
 private static void meta(SQLiteDatabase db,String name,String value){ContentValues row=new ContentValues();row.put("name",name);row.put("value",value);db.insertOrThrow("metadata",null,row);}
 public static int write(Context context,MapComposition composition,File destination,CacheExport.Progress progress)throws IOException{requireExportAllowed(composition);return RasterExportFile.replace(destination,tmp->prepared(context,composition,tmp,progress));}
 static void requireExportAllowed(MapComposition composition)throws IOException{
  if(composition==null)throw new IllegalArgumentException("Нужен состав карт");
  for(MapComposition.Layer layer:composition.layers){
   if(!layer.visible||layer.opacity==0||"local".equals(layer.kind)||"bundled".equals(layer.kind))continue;
   TileSource source=layer.source();
   if(source==null)throw new IOException("Источник недоступен: "+layer.name);
   TileSource.requireExportAllowed(source);
  }
 }
 static final class Snapshot {
  final Bitmap bitmap;
  final int coarserTiles,missingTiles;
  Snapshot(Bitmap bitmap,int coarserTiles,int missingTiles){
   this.bitmap=bitmap;this.coarserTiles=coarserTiles;this.missingTiles=missingTiles;
  }
  String coverageNotice(){
   String text=coarserTiles>0?"Участки меньшей детализации: "+coarserTiles+".":"";
   if(missingTiles>0)text+=(text.isEmpty()?"":"\n")+"Участки без карты: "+missingTiles+".";
   return text;
  }
 }

 /** A static image reads the viewing cache. The reusable MBTiles export has its own source permission. */
 static Snapshot snapshot(Context context,MapComposition composition,SnapshotArea area,
                        CacheExport.Progress progress)throws IOException{
  ArrayList<Group> groups=new ArrayList<>();
  Bitmap result=null;
  try{
   for(MapComposition.Layer layer:composition.layers)
    if(layer.visible&&layer.opacity>0)groups.add(new Group(context,composition.project,layer,true));
   int side=1<<area.zoom;
   int left=(int)Math.floor(area.left*side),right=(int)Math.ceil(area.right*side);
   int top=(int)Math.floor(area.top*side),bottom=(int)Math.ceil(area.bottom*side);
   result=Bitmap.createBitmap(area.width,area.height,Bitmap.Config.ARGB_8888);
   result.eraseColor(0xff253020);
   Canvas canvas=new Canvas(result);
   Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
   int total=(right-left)*(bottom-top),done=0,coarser=0,missing=0;
   boolean[] detailPresent=new boolean[1];
   for(int y=top;y<bottom;y++)for(int x=left;x<right;x++){
    progress.update(done++,total);
    int wrapped=x%side;
    float px=(float)(x*256d-area.left*area.world),py=(float)(y*256d-area.top*area.world);
    boolean covered=false,lowerDetail=false;
    for(Group group:groups){
     detailPresent[0]=false;
     Bitmap tile=group.render(area.zoom,wrapped,y,detailPresent);
     if(tile==null)tile=coarserTile(group,area.zoom,wrapped,y);
     if(tile==null)continue;
     covered=true;
     lowerDetail|=!detailPresent[0];
     try{
      paint.setAlpha(Math.round(group.model.opacity*255f/100f));
      canvas.drawBitmap(tile,null,new RectF(px,py,px+256,py+256),paint);
     }finally{tile.recycle();}
    }
    if(!covered)missing++;
    else if(lowerDetail)coarser++;
   }
   if(missing==total)throw new IOException("В кеше нет тайлов для этой области. Откройте её на карте или выберите другую область.");
   progress.update(total,total);
   Snapshot ready=new Snapshot(result,coarser,missing);
   result=null;
   return ready;
  }finally{
   if(result!=null)result.recycle();
   for(Group group:groups)group.close();
  }
 }
 private static Bitmap coarserTile(Group group,int zoom,int x,int y)throws IOException{
  int minimum=group.local!=null?group.local.minZoom:0;
  if(group.sources!=null){
   minimum=zoom;
   for(TileSource source:group.sources)minimum=Math.min(minimum,source.minZoom);
  }
  for(int shift=1;shift<=8&&zoom-shift>=minimum;shift++){
   Bitmap parent=group.render(zoom-shift,x>>shift,y>>shift);
   if(parent==null)continue;
   try{
    Bitmap child=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);
    int scale=1<<shift,mask=scale-1;
    float left=-(x&mask)*256f,top=-(y&mask)*256f,size=256f*scale;
    new Canvas(child).drawBitmap(parent,null,new RectF(left,top,left+size,top+size),new Paint(Paint.FILTER_BITMAP_FLAG));
    return child;
   }finally{parent.recycle();}
  }
  return null;
 }
 private static int prepared(Context context,MapComposition composition,File destination,CacheExport.Progress progress)throws IOException{ArrayList<Group> groups=new ArrayList<>();SQLiteDatabase out=null;boolean complete=false;try{TreeMap<String,int[]> keys=new TreeMap<>();for(MapComposition.Layer layer:composition.layers)if(layer.visible&&layer.opacity>0){Group group=new Group(context,composition.project,layer);groups.add(group);group.keys(keys);}if(keys.isEmpty())throw new IOException("В видимых слоях нет сохранённых тайлов");progress.update(0,keys.size());if(destination.exists()&&!destination.delete())throw new IOException("Не удалось подготовить временный экспорт");out=SQLiteDatabase.openOrCreateDatabase(destination,null);out.execSQL("CREATE TABLE metadata(name TEXT PRIMARY KEY,value TEXT)");out.execSQL("CREATE TABLE tiles(zoom_level INTEGER NOT NULL,tile_column INTEGER NOT NULL,tile_row INTEGER NOT NULL,tile_data BLOB NOT NULL,PRIMARY KEY(zoom_level,tile_column,tile_row))");meta(out,"name","Композиция слоёв");meta(out,"attribution",composition.attributions());meta(out,"format","png");meta(out,"type","baselayer");meta(out,"version","1.3");meta(out,"scheme","tms");int count=0,done=0,min=24,max=-1;long bytes=0;double[] bounds={180,90,-180,-90};out.beginTransaction();try{Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);for(int[] key:keys.values()){progress.update(done,keys.size());Bitmap result=null;try{for(Group group:groups){Bitmap layer=group.render(key[0],key[1],key[2]);if(layer==null)continue;try{if(result==null)result=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888);paint.setAlpha(Math.round(group.model.opacity*255f/100f));new Canvas(result).drawBitmap(layer,0,0,paint);}finally{layer.recycle();}}if(result!=null){ByteArrayOutputStream encoded=new ByteArrayOutputStream();if(!result.compress(Bitmap.CompressFormat.PNG,100,encoded))throw new IOException("Не удалось сохранить изображение тайла");byte[] data=encoded.toByteArray();bytes+=data.length;if(bytes>MAX_BYTES)throw new IOException("Экспорт больше 512 МиБ");ContentValues row=new ContentValues();row.put("zoom_level",key[0]);row.put("tile_column",key[1]);row.put("tile_row",MapMath.tmsRow(key[0],key[2]));row.put("tile_data",data);out.insertOrThrow("tiles",null,row);count++;double n=1<<key[0];bounds[0]=Math.min(bounds[0],key[1]/n*360-180);bounds[1]=Math.min(bounds[1],MapMath.lat((key[2]+1.0)/n));bounds[2]=Math.max(bounds[2],(key[1]+1.0)/n*360-180);bounds[3]=Math.max(bounds[3],MapMath.lat(key[2]/n));min=Math.min(min,key[0]);max=Math.max(max,key[0]);}}finally{if(result!=null)result.recycle();}done++;}if(count==0)throw new IOException("Нет читаемых растровых тайлов");meta(out,"bounds",String.format(Locale.US,"%.9f,%.9f,%.9f,%.9f",bounds[0],bounds[1],bounds[2],bounds[3]));meta(out,"minzoom",Integer.toString(min));meta(out,"maxzoom",Integer.toString(max));out.setTransactionSuccessful();}finally{out.endTransaction();}out.close();out=null;progress.update(keys.size(),keys.size());complete=true;return count;}catch(Exception e){if(e instanceof IOException)throw (IOException)e;throw new IOException("Не удалось экспортировать состав карт: "+e.getMessage(),e);}finally{if(out!=null)out.close();for(Group group:groups)group.close();if(!complete)destination.delete();}}
}
