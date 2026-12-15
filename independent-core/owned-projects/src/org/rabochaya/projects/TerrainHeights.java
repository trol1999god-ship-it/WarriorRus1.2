package org.rabochaya.projects;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Reads Mapzen Terrarium elevations on demand, through the private raster tile cache. */
final class TerrainHeights {
 static final int ZOOM=12;
 static final double MAX_LATITUDE=85.05112878;
 static final TileSource SOURCE=new TileSource(
   "Mapzen Terrain Tiles","https://elevation-tiles-prod.s3.amazonaws.com/terrarium/{z}/{x}/{y}.png",
   "Mapzen Terrain Tiles · https://github.com/tilezen/joerd/blob/master/docs/attribution.md",
   ZOOM,ZOOM,false);
 static final String ATTRIBUTION=
   "ArcticDEM terrain data DEM(s) were created from DigitalGlobe, Inc., imagery and funded under National Science Foundation awards 1043681, 1559691, and 1542736;\n"
   +"Australia terrain data © Commonwealth of Australia (Geoscience Australia) 2017;\n"
   +"Austria terrain data © offene Daten Österreichs – Digitales Geländemodell (DGM) Österreich;\n"
   +"Canada terrain data contains information licensed under the Open Government Licence – Canada;\n"
   +"Europe terrain data produced using Copernicus data and information funded by the European Union – EU-DEM layers;\n"
   +"Global ETOPO1 terrain data U.S. National Oceanic and Atmospheric Administration;\n"
   +"Mexico terrain data source: INEGI, Continental relief, 2016;\n"
   +"New Zealand terrain data Copyright 2011 Crown copyright (c) Land Information New Zealand and the New Zealand Government (All rights reserved);\n"
   +"Norway terrain data © Kartverket;\n"
   +"United Kingdom terrain data © Environment Agency copyright and/or database right 2015. All rights reserved;\n"
   +"United States 3DEP (formerly NED) and global GMTED2010 and SRTM terrain data courtesy of the U.S. Geological Survey.\n\n"
   +"https://github.com/tilezen/joerd/blob/master/docs/attribution.md";
 private static final long DEBOUNCE_MS=350;
 private final Context context;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final Runnable changed;
 private final Runnable start=this::start;
 private volatile OnlineTiles reader;
 private boolean closed;
 private Request wanted,active,loaded,failed;
 private Bitmap bitmap;

 private static final class Request implements OnlineTiles.Request {
  final int x,y;
  final boolean network;
  volatile boolean cancelled;

  Request(int x,int y,boolean network){this.x=x;this.y=y;this.network=network;}
  boolean matches(Request other){return sameTile(other)&&network==other.network;}
  boolean sameTile(Request other){return other!=null&&x==other.x&&y==other.y;}
  @Override public boolean cancelled(){return cancelled;}
 }

 TerrainHeights(Context context,Runnable changed){
  this.context=context.getApplicationContext();
  this.changed=changed;
 }

 void request(double lat,double lon,boolean network){
  if(closed)return;
  if(Double.isNaN(lat)||Double.isNaN(lon)||Math.abs(lat)>MAX_LATITUDE||Math.abs(lon)>180){
   pause();
   return;
  }
  Request next=new Request(tileIndex(MapMath.x(lon)),tileIndex(MapMath.y(lat)),network);
  if(next.matches(wanted))return;
  wanted=next;
  if(active!=null&&!next.matches(active))cancelActive();
  main.removeCallbacks(start);
  if(!next.sameTile(loaded)&&!next.matches(failed))main.postDelayed(start,DEBOUNCE_MS);
 }

 private void start(){
  if(closed||wanted==null||active!=null||wanted.sameTile(loaded)||wanted.matches(failed))return;
  Request job=wanted;
  active=job;
  worker.execute(()->{
   Bitmap result=null;
   try{
    if(!job.cancelled){
     if(reader==null)reader=new OnlineTiles(context,SOURCE);
     result=reader.tile(ZOOM,job.x,job.y,false,job);
     if(result==null&&job.network&&!job.cancelled)result=reader.tile(ZOOM,job.x,job.y,true,job);
    }
   }catch(IOException|RuntimeException unavailable){
    // Leave the height blank until a local model or a terrain tile is available.
   }
   Bitmap tile=result;
   main.post(()->complete(job,tile));
  });
 }

 private void complete(Request job,Bitmap tile){
  active=null;
  if(closed||job.cancelled||!job.matches(wanted)){
   if(tile!=null)tile.recycle();
   if(!closed&&wanted!=null){main.removeCallbacks(start);main.postDelayed(start,DEBOUNCE_MS);}
   return;
  }
  if(tile==null)failed=job;
  else{
   if(bitmap!=null)bitmap.recycle();
   bitmap=tile;
   loaded=job;
   failed=null;
  }
  changed.run();
 }

 double height(double lat,double lon){
  if(bitmap==null||Double.isNaN(lat)||Double.isNaN(lon)||Math.abs(lat)>MAX_LATITUDE||Math.abs(lon)>180)
   return Double.NaN;
  double x=MapMath.x(lon),y=MapMath.y(lat);
  if(tileIndex(x)!=loaded.x||tileIndex(y)!=loaded.y)return Double.NaN;
  int px=pixel(x,loaded.x,bitmap.getWidth()),py=pixel(y,loaded.y,bitmap.getHeight());
  int color=bitmap.getPixel(px,py);
  if((color>>>24)==0||(color&0xffffff)==0)return Double.NaN;
  return ((color>>16)&255)*256+((color>>8)&255)+(color&255)/256.0-32768;
 }

 private static int tileIndex(double world){
  return Math.min((1<<ZOOM)-1,Math.max(0,(int)Math.floor(world*(1<<ZOOM))));
 }

 private static int pixel(double world,int tile,int extent){
  return Math.min(extent-1,Math.max(0,(int)Math.floor((world*(1<<ZOOM)-tile)*extent)));
 }

 void pause(){
  wanted=null;
  failed=null;
  main.removeCallbacks(start);
  cancelActive();
 }

 private void cancelActive(){
  if(active==null||active.cancelled)return;
  active.cancelled=true;
  OnlineTiles current=reader;
  if(current!=null)current.interrupt();
 }

 void close(){
  closed=true;
  pause();
  if(bitmap!=null){bitmap.recycle();bitmap=null;}
  worker.execute(()->{if(reader!=null)reader.close();});
  worker.shutdown();
 }
}
