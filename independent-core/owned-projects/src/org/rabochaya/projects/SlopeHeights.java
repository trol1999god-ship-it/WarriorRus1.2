package org.rabochaya.projects;

import android.content.Context;
import android.graphics.Bitmap;
import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.concurrent.atomic.AtomicBoolean;

/** Bounded, sequential DEM reader for an explicitly requested profile. */
final class SlopeHeights implements DemProfile.Elevations,Closeable {
 private final Context context;
 private final AtomicBoolean cancelled;
 private final HgtRaster hgt;
 private int remaining;
 private OnlineTiles cache;
 private Bitmap tile;
 private int lastX=-1,lastY=-1,level;
 private boolean fromHgt,fromCache;

 SlopeHeights(Context context,long project,boolean automatic,AtomicBoolean cancelled)throws IOException{
  this.context=context.getApplicationContext();
  this.cancelled=cancelled;
  remaining=automatic?12:0;
  synchronized(LocalRasterStore.class){
   File file=DemActivity.file(context,project);
   hgt=file.isFile()?HgtRaster.owned(file,project):null;
  }
 }

 public double height(double lon,double lat)throws IOException{
  if(cancelled.get()||Thread.currentThread().isInterrupted())throw new InterruptedIOException();
  if(hgt!=null){
   double sample=hgt.height(lon,lat);
   if(!Double.isNaN(sample)){fromHgt=true;return sample;}
  }
  if(Math.abs(lat)>TerrainHeights.MAX_LATITUDE)return Double.NaN;
  if(cache==null)cache=new OnlineTiles(context,TerrainHeights.SOURCE);
  int max=TerrainHeights.ZOOM;
  double x=MapMath.x(lon),y=MapMath.y(lat);
  int tx=Math.max(0,Math.min((1<<max)-1,(int)(x*(1<<max))));
  int ty=Math.max(0,Math.min((1<<max)-1,(int)(y*(1<<max))));
  if(tx!=lastX||ty!=lastY){
   if(tile!=null)tile.recycle();
   tile=null;lastX=tx;lastY=ty;
   for(level=max;level>=0;level--){
    int col=tx>>(max-level),row=ty>>(max-level);
    boolean download=level==max&&remaining>0&&!cache.contains(level,col,row);
    if(download)remaining--;
    try{tile=cache.tile(level,col,row,download,cancelled::get);}
    catch(IOException failure){if(cancelled.get())throw failure;}
    if(tile!=null)break;
   }
  }
  if(tile==null)return Double.NaN;
  int px=sample(x,tx>>(max-level),tile.getWidth()),py=sample(y,ty>>(max-level),tile.getHeight());
  double value=TerrainHeights.decode(tile.getPixel(px,py));
  if(!Double.isNaN(value))fromCache=true;
  return value;
 }
 private int sample(double position,int index,int size){
  return Math.min(size-1,Math.max(0,(int)((position*(1<<level)-index)*size)));
 }
 String sources(){return fromCache?(fromHgt?"HGT + Mapzen Terrain Tiles":"Mapzen Terrain Tiles"):"HGT";}
 @Override public void close()throws IOException{
  if(tile!=null)tile.recycle();
  if(cache!=null)cache.close();
  if(hgt!=null)hgt.close();
 }
}
