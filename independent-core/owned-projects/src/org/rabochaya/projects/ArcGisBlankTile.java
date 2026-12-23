package org.rabochaya.projects;

import android.graphics.Bitmap;
import android.graphics.Color;

/** Recognizes the monochrome World Imagery missing-data poster already cached by older builds. */
final class ArcGisBlankTile {
 private ArcGisBlankTile(){}

 static boolean matches(Bitmap bitmap){
  if(bitmap.getWidth()!=256||bitmap.getHeight()!=256)return false;
  int gray=Color.red(bitmap.getPixel(0,0));
  if(gray<195||gray>215)return false;
  for(int x:new int[]{0,64,128,192,255})for(int y:new int[]{0,64,192,255})
   if(!background(bitmap.getPixel(x,y),gray))return false;
  int highlights=0;
  int[] row=new int[256];
  for(int y=0;y<256;y++){
   bitmap.getPixels(row,0,row.length,0,y,256,1);
   for(int x=0;x<256;x++){
    int pixel=row[x];
    if(background(pixel,gray))continue;
    if(x<40||x>=216||y<78||y>=178||!monochrome(pixel))return false;
    if(Color.red(pixel)>=235)highlights++;
   }
  }
  return highlights>=30&&highlights<=2400;
 }

 private static boolean background(int pixel,int gray){
  return monochrome(pixel)&&Math.abs(Color.red(pixel)-gray)<=4;
 }

 private static boolean monochrome(int pixel){
  int gray=Color.red(pixel);
  return Color.alpha(pixel)==255&&Math.abs(Color.green(pixel)-gray)<=2&&Math.abs(Color.blue(pixel)-gray)<=2;
 }
}
