package org.rabochaya.projects;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathDashPathEffect;
import android.graphics.PathEffect;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Line styles stored in a placemark's local metadata. */
final class RouteStroke {
 static final String PROPERTY="dashes";
 static final RouteStroke SOLID=new RouteStroke("0",null,0,0);

 // The preview list uses this order, including both colours for each of the first three dash patterns.
 private static final String[] PRESETS={"0","-1","-2","-3","-4","11","11|#FFFF00","11|#00FFFF",
   "53","53|#FFFF00","53|#00FFFF","5212","5212|#FFFF00","5212|#00FFFF",
   "12","22","23","33","73","93","7212","9212","521212","721212","921212"};

 private final String code;
 private final float[] intervals;
 private final int direction,gapColor;
 private float effectWidth;
 private PathEffect primaryEffect,whiteArrow;

 private RouteStroke(String code,float[] intervals,int direction,int gapColor){
  this.code=code;
  this.intervals=intervals;
  this.direction=direction;
  this.gapColor=gapColor;
 }

 static boolean appliesTo(List<KmlProject.Geometry> shapes){
  if(shapes.isEmpty())return false;
  for(KmlProject.Geometry shape:shapes)if(!"LineString".equals(shape.type))return false;
  return true;
 }

 static RouteStroke read(Map<String,String> properties){
  return parse(properties.containsKey(PROPERTY)?properties.get(PROPERTY):properties.get("ldk."+PROPERTY));
 }

 static RouteStroke[] presets(){
  RouteStroke[] result=new RouteStroke[PRESETS.length];
  for(int index=0;index<result.length;index++)result[index]=parse(PRESETS[index]);
  return result;
 }

 static RouteStroke parse(String value){
  if(value==null||value.length()>128)return SOLID;
  String[] fields=value.trim().split("\\|",2);
  String pattern=fields[0];
  if(pattern.equalsIgnoreCase("A"))pattern="-1";
  if(pattern.length()==2&&pattern.charAt(0)=='-'&&pattern.charAt(1)>='1'&&pattern.charAt(1)<='4')
   return new RouteStroke(pattern,null,pattern.charAt(1)-'0',0);
  if(!pattern.matches("[1-9]{2,64}")||pattern.length()%2!=0)return SOLID;
  float[] intervals=new float[pattern.length()];
  for(int index=0;index<intervals.length;index++)intervals[index]=pattern.charAt(index)-'0';
  Integer gap=fields.length==2?KmlComponentStyle.color(LdkArchive.kmlColor(fields[1])):null;
  return new RouteStroke(pattern,intervals,0,gap==null?0:gap|Color.BLACK);
 }

 String serialized(){
  return gapColor==0?code:code+String.format(Locale.ROOT,"|#%06X",gapColor&0xffffff);
 }

 boolean hasGaps(){return intervals!=null;}
 int gapColor(){return gapColor;}

 RouteStroke withGapColor(Integer selected){
  return new RouteStroke(code,intervals,direction,selected==null?0:selected|Color.BLACK);
 }

 void draw(Canvas canvas,Path path,Paint paint){
  draw(canvas,path,paint,paint.getStrokeWidth());
 }

 void draw(Canvas canvas,Path path,Paint paint,float arrowUnit){
  if(this==SOLID){canvas.drawPath(path,paint);return;}
  float width=paint.getStrokeWidth();
  if(width<0.01f){canvas.drawPath(path,paint);return;}
  prepareEffects(intervals==null?arrowUnit:width);
  int color=paint.getColor();
  Paint.Cap cap=paint.getStrokeCap();
  PathEffect previous=paint.getPathEffect();
  try{
   paint.setStrokeCap(Paint.Cap.BUTT);
   if(intervals==null||gapColor!=0)canvas.drawPath(path,paint);
   paint.setPathEffect(primaryEffect);
   if(gapColor!=0)paint.setColor(gapColor);
   else if(direction>=3)paint.setColor(Color.WHITE);
   canvas.drawPath(path,paint);
   if(whiteArrow!=null){
    paint.setColor(Color.WHITE);
    paint.setPathEffect(whiteArrow);
    canvas.drawPath(path,paint);
   }
  }finally{
   paint.setPathEffect(previous);
   paint.setStrokeCap(cap);
   paint.setColor(color);
  }
 }

 private void prepareEffects(float width){
  if(effectWidth==width)return;
  effectWidth=width;
  if(intervals!=null){
   float[] scaled=intervals.clone();
   for(int index=0;index<scaled.length;index++)scaled[index]*=width;
   primaryEffect=new DashPathEffect(scaled,0);
   return;
  }
  boolean forward=(direction%2)==1;
  float outline=width*1.3f;
  if(direction<=2){
   primaryEffect=arrows(forward,outline,true,(forward?1:-1)*.2f*(outline-width),width*12);
   whiteArrow=arrows(forward,width,true,0,width*12);
  }else primaryEffect=arrows(forward,outline,false,0,width*5);
 }

 private static PathEffect arrows(boolean forward,float width,boolean large,float offset,float spacing){
  Path arrow=new Path();
  float halfHeight=large?1.5f*width:.5f*width;
  float length=2.5f*halfHeight;
  if(forward){
   arrow.moveTo(large?halfHeight/2:0,0);
   arrow.lineTo(0,-halfHeight);
   arrow.lineTo(length,0);
   arrow.lineTo(0,halfHeight);
  }else{
   arrow.moveTo(0,0);
   float tailHeight=large?halfHeight:length/2;
   arrow.lineTo(length,-tailHeight);
   if(large)arrow.lineTo(length-halfHeight/2,0);
   arrow.lineTo(length,tailHeight);
  }
  arrow.close();
  arrow.offset(offset-length/2,0);
  return new PathDashPathEffect(arrow,2*spacing,spacing,PathDashPathEffect.Style.ROTATE);
 }
}
