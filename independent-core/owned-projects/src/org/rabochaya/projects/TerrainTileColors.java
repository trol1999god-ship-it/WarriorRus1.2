package org.rabochaya.projects;

import android.graphics.Bitmap;
import java.util.Arrays;

/** Turns a cached Terrarium tile into the selected DEM visualisation. */
final class TerrainTileColors {
 private TerrainTileColors(){}

 static Bitmap render(Bitmap raw,HgtHillshade.Style style,int zoom,int row){
  if(raw==null)return null;
  try{
   int width=raw.getWidth(),height=raw.getHeight();
   int[] pixels=new int[width*height];
   raw.getPixels(pixels,0,width,0,0,width,height);
   double[] elevation=new double[pixels.length];
   double low=Double.POSITIVE_INFINITY,high=Double.NEGATIVE_INFINITY;
   for(int i=0;i<pixels.length;i++){
    double metres=TerrainHeights.decode(pixels[i]);
    elevation[i]=metres;
    if(!Double.isNaN(metres)){low=Math.min(low,metres);high=Math.max(high,metres);}
   }
   if(low==Double.POSITIVE_INFINITY)return null;
   if(high-low<12){double middle=(high+low)/2;low=middle-6;high=middle+6;}
   double latitude=MapMath.lat((row+.5)/(1<<zoom));
   double pixelMetres=40075016.7*Math.cos(Math.toRadians(latitude))/((1<<zoom)*(double)width);
   Arrays.fill(pixels,0);
   for(int y=0;y<height;y++)for(int x=0;x<width;x++){
    int i=y*width+x;
    double metres=elevation[i];
    if(Double.isNaN(metres))continue;
    if(style==HgtHillshade.Style.DETAIL){
     pixels[i]=0xff000000|HgtHillshade.detailColor(metres,low,high);
    }else if(style==HgtHillshade.Style.HEIGHTS||style==HgtHillshade.Style.COVERAGE){
     pixels[i]=(style==HgtHillshade.Style.COVERAGE?0x98000000:0xff000000)|HgtHillshade.altitudeColor(metres);
    }else{
     double west=elevation[y*width+Math.max(0,x-1)],east=elevation[y*width+Math.min(width-1,x+1)];
     double north=elevation[Math.max(0,y-1)*width+x],south=elevation[Math.min(height-1,y+1)*width+x];
     double rise=Math.hypot(east-west,north-south)/(2*pixelMetres);
     if(Double.isNaN(rise))continue;
     if(style==HgtHillshade.Style.SLOPES){
      if(rise>=Math.tan(Math.PI/6))pixels[i]=0xe0ea704e;
     }else{
       int shade=HgtHillshade.terrainShade((east-west)/(2*pixelMetres),(north-south)/(2*pixelMetres));
      if(style==HgtHillshade.Style.SHADE)pixels[i]=shade;
      else{
       int color=HgtHillshade.altitudeColor(metres);
       int light=shade&255;
       int red=lit(color>>16&255,light),green=lit(color>>8&255,light),blue=lit(color&255,light);
       pixels[i]=0xff000000|red<<16|green<<8|blue;
      }
     }
    }
   }
   return Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888);
  }finally{raw.recycle();}
 }

 private static int lit(int color,int shade){return Math.min(255,color*(128+shade)/256);}
}
