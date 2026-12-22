package org.rabochaya.projects;

import android.graphics.Bitmap;
import java.io.IOException;
import java.util.Arrays;

/** The centre tile and any halo samples come exclusively from the elevation cache. */
final class TerrainTileColors {
 private TerrainTileColors(){}

 static Bitmap render(Bitmap raw,HgtHillshade.Style style,int zoom,int column,int row,OnlineTiles cache){
  if(raw==null)return null;
  try{
   int width=raw.getWidth(),height=raw.getHeight(),n=1<<zoom;
   double latitude=MapMath.lat((row+.5)/n);
   double pixelMetres=40075016.7*Math.cos(Math.toRadians(latitude))/(n*(double)width);
   int radius=HgtHillshade.local(style)?HgtHillshade.radius(pixelMetres):0;
   int pad=Math.min(Math.min(width,height),Math.max(1,radius));
   int w=width+2*pad,h=height+2*pad;
   double[] z=new double[w*h];
   Arrays.fill(z,Double.NaN);
   int[] pixels=new int[width*height];
   for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
    if(row+dy<0||row+dy>=n)continue;
    Bitmap tile=raw;
    if(dx!=0||dy!=0){
     if(cache==null)continue;
     try{tile=cache.tile(zoom,(column+dx+n)%n,row+dy,false);}
     catch(IOException missing){continue;}
    }
    if(tile==null)continue;
    try{
     if(tile.getWidth()!=width||tile.getHeight()!=height)continue;
     int x0=dx<0?width-pad:0,y0=dy<0?height-pad:0;
     int cols=dx==0?width:pad,rows=dy==0?height:pad;
     tile.getPixels(pixels,0,cols,x0,y0,cols,rows);
     for(int y=0;y<rows;y++)for(int x=0;x<cols;x++)
      z[(pad+y+y0+dy*height)*w+pad+x+x0+dx*width]=TerrainHeights.decode(pixels[y*cols+x]);
    }finally{if(tile!=raw)tile.recycle();}
   }
   double[] low=radius==0?null:HgtHillshade.extreme(z,w,h,radius,radius,false);
   double[] high=radius==0?null:HgtHillshade.extreme(z,w,h,radius,radius,true);
   Arrays.fill(pixels,0);
   boolean populated=false;
   for(int y=0;y<height;y++)for(int x=0;x<width;x++){
    int i=(y+pad)*w+x+pad;
    double v=z[i];
    if(Double.isNaN(v))continue;
    populated=true;
    double p=gradient(z[i-1],v,z[i+1],pixelMetres),q=gradient(z[i+w],v,z[i-w],pixelMetres);
    // At overview zoom one pixel spans more than the local radius. Keep a fixed
    // regional scale instead of pretending neighbouring pixels are within 500 m.
    pixels[y*width+x]=HgtHillshade.overlay(style,v,low==null?-500:low[i],high==null?3000:high[i],p,q);
   }
   return populated?Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888):null;
  }finally{raw.recycle();}
 }
 private static double gradient(double a,double b,double c,double spacing){
  if(Double.isNaN(a))return Double.isNaN(c)?0:(c-b)/spacing;
  return Double.isNaN(c)?(b-a)/spacing:(c-a)/(2*spacing);
 }
}
