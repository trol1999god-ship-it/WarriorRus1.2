package org.rabochaya.projects;

import android.content.Context;
import android.graphics.Bitmap;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Project DEM previews and generated rasters built from the installed HGT. */
final class DemMapCache {
 static final class Source {
  final File file;
  final String stamp,name;
  final long bytes;
  final int samples,west,south;

  Source(File file,String stamp,HgtRaster terrain){
   this.file=file;
   this.stamp=stamp;
   name=terrain.name;
   bytes=file.length();
   samples=terrain.samples;
   west=terrain.west;
   south=terrain.south;
  }
 }

 private final Context context;
 private final long project;

 DemMapCache(Context context,long project){
  this.context=context;
  this.project=project;
 }

 Source inspect()throws IOException{
  if(project<=0)return null;
  File path=DemActivity.file(context,project);
  synchronized(LocalRasterStore.class){
   if(!path.isFile())return null;
   try(HgtRaster raster=HgtRaster.owned(path,project)){
    return new Source(path,LocalRasterStore.stamp(path),raster);
   }
  }
 }

 Bitmap preview(Source source,HgtHillshade.Style style)throws IOException{
  int width=156,height=76;
  int[] pixels=new int[width*height];
  try(HgtHillshade raster=new HgtHillshade(source.file,project,style)){
   for(int y=0;y<height;y++)for(int x=0;x<width;x++)
    pixels[y*width+x]=raster.color(source.west+(x+.5)/width,source.south+1-(y+.5)/height);
  }
  expectCurrent(source);
  return Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888);
 }

 File cached(Source source,HgtHillshade.Style style){
  return new File(context.getCacheDir(),prefix(project)+style.name()+"_"+key(source,style)+".mbtiles");
 }

 private static String prefix(long project){return "dem-preview-"+project+"-";}

 private String key(Source source,HgtHillshade.Style style){
  return UUID.nameUUIDFromBytes(("dem-v1/"+project+"/"+style.name()+"/"+source.stamp)
    .getBytes(StandardCharsets.UTF_8)).toString();
 }

 void clear(HgtHillshade.Style style)throws IOException{
  synchronized(LocalRasterStore.class){
   File[] entries=context.getCacheDir().listFiles((dir,name)->name.startsWith(prefix(project)+style.name()+"_"));
   if(entries!=null)for(File entry:entries)
    if(!LocalRasterStore.remove(entry))throw new IOException("Не удалось очистить кэш DEM");
  }
 }

 static void cleanup(Context context,long project){
  synchronized(LocalRasterStore.class){
   File[] entries=context.getCacheDir().listFiles((dir,name)->name.startsWith(prefix(project)));
   if(entries!=null)for(File file:entries)LocalRasterStore.remove(file);
  }
 }

 private void expectCurrent(Source source)throws IOException{
  if(!source.stamp.equals(LocalRasterStore.stamp(source.file)))throw new IOException("DEM изменена. Откройте её заново");
 }

 double[] show(Source source,HgtHillshade.Style style,boolean overlay,MapCompositionSettings.Snapshot previous,
               DeviceMapImport.Cancellation cancellation)throws IOException{
  MapComposition.Layer requested=MapComposition.Layer.imported(key(source,style),style.title);
  MapComposition next=MapCompositionSettings.displayed(context,previous);
  boolean present=false;
  for(MapComposition.Layer layer:next.layers){
   if(layer.id.equals(requested.id)){
    present=true;
    next=next.visible(layer.id,true);
   }else if(!overlay&&layer.visible)next=next.visible(layer.id,false);
  }
  if(!present){
   if(next.layers.size()>=MapComposition.MAX_LAYERS)throw new IOException("Достигнут предел слоёв карты");
   next=next.add(requested);
  }else if(overlay)next=next.move(requested.id,next.layers.size()-1);

  File permanent=LocalRasterStore.mapFile(context,project,requested.key);
  File temporary=null;
  try{
   if(!permanent.isFile()){
    File cached=prepare(source,style,cancellation);
    temporary=File.createTempFile("dem-layer-",".mbtiles",context.getFilesDir());
    try(FileInputStream in=new FileInputStream(cached)){DeviceMapImport.copy(in,temporary,OfflineTiles.MAX_FILE,cancellation);}
    try(OfflineTiles verified=new OfflineTiles(temporary)){}
   }
   synchronized(MapCompositionSettings.class){
    synchronized(LocalRasterStore.class){
     cancellation.check();
     expectCurrent(source);
     ProjectStore store=new ProjectStore(context);
     try{if(!store.exists(project))throw new IOException("Проект больше не существует");}
     finally{store.close();}
     boolean published=false;
     if(!permanent.isFile()){
      if(temporary==null)throw new IOException("Карта больше не найдена");
      LocalRasterStore.replace(temporary,permanent,"absent");
      published=true;
     }
     try{MapCompositionSettings.save(context,project,previous,next,true);}
     catch(IOException failure){
      if(published)LocalRasterStore.remove(permanent);
      throw failure;
     }
    }
   }
  }finally{if(temporary!=null)temporary.delete();}
  if(overlay)return null;
  return new double[]{source.west,source.south,source.west+1,source.south+1};
 }

 private File prepare(Source source,HgtHillshade.Style style,DeviceMapImport.Cancellation cancellation)throws IOException{
  expectCurrent(source);
  File target=cached(source,style);
  if(target.isFile())return target;
  File temporary=File.createTempFile("dem-render-",".mbtiles",context.getCacheDir());
  try{
   try(HgtHillshade raster=new HgtHillshade(source.file,project,style)){
    RasterMapImport.write(new RasterMapImport.Source(){
     public GeoRasterTransform transform(){return raster.transform();}
     public int color(double lon,double lat)throws IOException{return raster.color(lon,lat);}
    },temporary,(done,total)->cancellation.check(),style.title,true);
   }
   synchronized(LocalRasterStore.class){
    cancellation.check();
    expectCurrent(source);
    if(!target.isFile())LocalRasterStore.replace(temporary,target,"absent");
   }
   return target;
  }finally{temporary.delete();}
 }
}
