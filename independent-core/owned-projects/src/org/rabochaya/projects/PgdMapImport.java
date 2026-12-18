package org.rabochaya.projects;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.rabochaya.projects.PgdArchive.key;
import static org.rabochaya.projects.PgdArchive.require;
import static org.rabochaya.projects.PgdArchive.x;
import static org.rabochaya.projects.PgdArchive.y;

/** Publishes a PGD raster through the same local tile layer as other device maps. */
final class PgdMapImport {
 private static final int MAX_TILES=20_000,SIDE=256;
 private static final double MAX_LAT=85.0511287798066;
 private static final double EPSILON=1e-6;

 private PgdMapImport(){}

 static void write(File input,File output,DeviceMapImport.Cancellation cancellation)throws IOException{
  try(PgdArchive archive=new PgdArchive(input)){
   Map<Integer,Plan> zooms=new LinkedHashMap<>();
   for(PgdArchive.Level level:archive.levels(cancellation::check)){
    Plan plan=new Plan(level,cancellation);
    Plan previous=zooms.get(plan.zoom);
    if(previous==null||plan.density>previous.density)zooms.put(plan.zoom,plan);
   }
   try(RasterTileImport.Writer writer=new RasterTileImport.Writer(output)){
    Box bounds=new Box();
    for(Plan plan:zooms.values()){
     if(plan.aligned){
      for(Map.Entry<Long,Long> tile:plan.level.tiles.entrySet()){
       cancellation.check();
       writer.tile(plan.zoom,plan.offsetX+x(tile.getKey()),plan.offsetY+y(tile.getKey()),archive.image(tile.getValue()));
      }
     }else{
      rasterize(archive,plan,writer,cancellation);
     }
     for(Box tile:plan.footprints){bounds.add(tile.left,tile.top);bounds.add(tile.right,tile.bottom);}
    }
    writer.bounds(Math.max(0,bounds.left)*360-180,MapMath.lat(bounds.bottom),
      Math.min(1,bounds.right)*360-180,MapMath.lat(bounds.top));
    writer.commit(cancellation);
   }
  }catch(RuntimeException invalid){throw new IOException("Не удалось импортировать карту PGD: "+invalid.getMessage(),invalid);}
 }

 private static final class Plan {
  final PgdArchive.Level level;
  final List<Box> footprints=new ArrayList<>();
  final double density;
  final int zoom,world,offsetX,offsetY;
  final boolean aligned;

  Plan(PgdArchive.Level level,DeviceMapImport.Cancellation cancellation)throws IOException{
   this.level=level;
   double finest=0;
   double[] xy=new double[2],reverse=new double[2];
   for(long tile:level.tiles.keySet()){
    cancellation.check();
    Box extent=footprint(level.projection,x(tile),y(tile),xy,reverse);
    footprints.add(extent);
    finest=Math.max(finest,Math.max(level.width/(extent.right-extent.left),level.height/(extent.bottom-extent.top)));
   }
   density=finest;
   require(PgdProjection.finite(density)&&density>0,"Неверный масштаб карты");
   zoom=(int)Math.max(0,Math.min(23,Math.round(Math.log(density/SIDE)/Math.log(2))));
   world=1<<zoom;
   long first=level.tiles.keySet().iterator().next();
   double[] origin=worldPoint(level.projection,x(first),y(first));
   double[] diagonal=worldPoint(level.projection,x(first)+1.0,y(first)+1.0);
   double left=origin[0]*world-x(first),top=origin[1]*world-y(first);
   long ox=Math.round(left),oy=Math.round(top);
   aligned=level.width==SIDE&&level.height==SIDE&&level.projection.axisAlignedWebMercator()
     &&Math.abs(left-ox)<EPSILON&&Math.abs(top-oy)<EPSILON
     &&Math.abs((diagonal[0]-origin[0])*world-1)<EPSILON&&Math.abs((diagonal[1]-origin[1])*world-1)<EPSILON;
   offsetX=(int)ox;offsetY=(int)oy;
  }

  Set<Long> destinationTiles(int budget)throws IOException{
   Set<Long> destination=new LinkedHashSet<>();
   for(Box box:footprints){
    int left=(int)Math.floor(Math.max(0,box.left)*world),right=(int)Math.ceil(Math.min(1,box.right)*world);
    int top=(int)Math.floor(Math.max(0,box.top)*world),bottom=(int)Math.ceil(Math.min(1,box.bottom)*world);
    require((long)Math.max(0,right-left)*Math.max(0,bottom-top)<=budget,"Слишком большая область после преобразования карты");
    for(int row=top;row<bottom;row++)for(int col=left;col<right;col++){
     destination.add(key(col,row));
     require(destination.size()<=budget,"Превышен предел 20 000 тайлов после преобразования карты");
    }
   }
   return destination;
  }
 }

 private static final class Box {
  double left=Double.POSITIVE_INFINITY,top=Double.POSITIVE_INFINITY;
  double right=Double.NEGATIVE_INFINITY,bottom=Double.NEGATIVE_INFINITY;
  void add(double x,double y){
   left=Math.min(left,x);right=Math.max(right,x);top=Math.min(top,y);bottom=Math.max(bottom,y);
  }
 }

 private static Box footprint(PgdProjection projection,int x,int y,double[] point,double[] reverse)throws IOException{
  Box box=new Box();
  for(int dx=0;dx<=1;dx++)for(int dy=0;dy<=1;dy++){
   projection.geographic(x+dx,y+dy,point);
   require(PgdProjection.finite(point[0])&&PgdProjection.finite(point[1])&&
     Math.abs(point[0])<=180+EPSILON&&Math.abs(point[1])<=MAX_LAT+EPSILON,
     "Покрытие карты выходит за диапазон Web Mercator");
   projection.tile(point[0],point[1],reverse);
   require(Math.abs(reverse[0]-x-dx)<1e-3&&Math.abs(reverse[1]-y-dy)<1e-3,
     "Геопривязка не прошла проверку обратного преобразования");
   box.add(MapMath.x(point[0]),MapMath.y(point[1]));
  }
  require(box.right>box.left&&box.bottom>box.top,"Пустые границы тайла");
  return box;
 }

 private static double[] worldPoint(PgdProjection projection,double x,double y){
  double[] point=new double[2];
  projection.geographic(x,y,point);
  return new double[]{MapMath.x(point[0]),MapMath.y(point[1])};
 }

 private static void rasterize(PgdArchive archive,Plan plan,RasterTileImport.Writer writer,
   DeviceMapImport.Cancellation cancellation)throws IOException{
  SourcePixels source=new SourcePixels(archive,plan.level);
  int[] tile=new int[SIDE*SIDE];
  double[] xy=new double[2];
  double[] longitude=new double[SIDE];
  for(long index:plan.destinationTiles(MAX_TILES-writer.count)){
   int column=x(index),row=y(index);
   for(int px=0;px<SIDE;px++)longitude[px]=((column+(px+.5)/SIDE)/plan.world)*360-180;
   boolean populated=false;
   for(int py=0;py<SIDE;py++){
    if((py&15)==0)cancellation.check();
    double latitude=MapMath.lat((row+(py+.5)/SIDE)/plan.world);
    for(int px=0;px<SIDE;px++){
     plan.level.projection.tile(longitude[px],latitude,xy);
     int argb=source.color(xy[0],xy[1]);
     populated|=(argb>>>24)!=0;
     tile[py*SIDE+px]=argb;
    }
   }
   if(populated)writer.tile(plan.zoom,column,row,png(tile));
  }
 }

 private static byte[] png(int[] pixels)throws IOException{
  Bitmap bitmap=Bitmap.createBitmap(pixels,SIDE,SIDE,Bitmap.Config.ARGB_8888);
  try{
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,bytes))throw new IOException("Не удалось записать растр PGD");
   return bytes.toByteArray();
  }finally{bitmap.recycle();}
 }

 private static final class SourcePixels {
  final PgdArchive archive;
  final PgdArchive.Level level;
  final int cacheSize;
  final Map<Long,int[]> cache=new LinkedHashMap<>(16,.75f,true);
  int lastX=Integer.MIN_VALUE,lastY=Integer.MIN_VALUE;
  int[] lastPixels;

  SourcePixels(PgdArchive archive,PgdArchive.Level level){
   this.archive=archive;this.level=level;
   cacheSize=Math.min(32,(8*1024*1024)/(4*level.width*level.height));
  }

  int color(double x,double y)throws IOException{
   if(!PgdProjection.finite(x)||!PgdProjection.finite(y)||Math.abs(x)>1e8||Math.abs(y)>1e8)return 0;
   int column=(int)Math.floor(x),row=(int)Math.floor(y);
   if(lastX!=column||lastY!=row){
    lastPixels=lookup(key(column,row));
    lastX=column;lastY=row;
   }
   if(lastPixels==null)return 0;
   int px=Math.min(level.width-1,(int)((x-column)*level.width));
   int py=Math.min(level.height-1,(int)((y-row)*level.height));
   return lastPixels[py*level.width+px];
  }

  private int[] lookup(long key)throws IOException{
   int[] pixels=cache.get(key);
   if(pixels!=null)return pixels;
   Long offset=level.tiles.get(key);
   if(offset==null)return null;
   byte[] image=archive.image(offset);
   BitmapFactory.Options probe=new BitmapFactory.Options();
   probe.inJustDecodeBounds=true;
   BitmapFactory.decodeByteArray(image,0,image.length,probe);
   require(probe.outWidth==level.width&&probe.outHeight==level.height,"Размер тайла отличается от описания уровня");
   Bitmap bitmap=BitmapFactory.decodeByteArray(image,0,image.length);
   require(bitmap!=null,"Неподдерживаемое изображение тайла");
   try{
    pixels=new int[level.width*level.height];
    bitmap.getPixels(pixels,0,level.width,0,0,level.width,level.height);
   }finally{bitmap.recycle();}
   if(cache.size()>=cacheSize)cache.remove(cache.keySet().iterator().next());
   cache.put(key,pixels);
   return pixels;
  }
 }
}
