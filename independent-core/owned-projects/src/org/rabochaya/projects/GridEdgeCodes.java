package org.rabochaya.projects;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Boundary labels derived from the same projected lines as the printed grid. */
final class GridEdgeCodes {
 private final TreeMap<Float,Long> left=new TreeMap<>(),right=new TreeMap<>(),
   top=new TreeMap<>(),bottom=new TreeMap<>();
 private final int width,height;
 private boolean easting,enabled;
 private long value;
 private float lastX,lastY;

 GridEdgeCodes(int width,int height){this.width=width;this.height=height;}

 void line(boolean east,double coordinate,boolean selected){
  easting=east;
  value=Math.round(coordinate);
  enabled=selected;
 }

 void point(float x,float y,boolean connected){
  if(enabled&&connected){
   if(easting){
    intersection(lastY,y,lastX,x,0,width,top);
    intersection(lastY,y,lastX,x,height,width,bottom);
   }else{
    intersection(lastX,x,lastY,y,0,height,left);
    intersection(lastX,x,lastY,y,width,height,right);
   }
  }
  lastX=x;
  lastY=y;
 }

 private void intersection(float a,float b,float u,float v,int at,int limit,TreeMap<Float,Long> edge){
  if(a==b||(a<at&&b<at)||(a>at&&b>at))return;
  float position=u+(v-u)*(at-a)/(b-a);
  if(position>0&&position<limit)edge.put(position,value);
 }

 void draw(Canvas canvas,Cdr18Writer.Layer layer,Typeface font){
  Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  paint.setTypeface(Typeface.create(font,Typeface.BOLD));
  float cellWidth=spacing(top,bottom),cellHeight=spacing(left,right);
  annotate(canvas,layer,paint,left,false,false,cellWidth);
  annotate(canvas,layer,paint,right,false,true,cellWidth);
  annotate(canvas,layer,paint,top,true,false,cellHeight);
  annotate(canvas,layer,paint,bottom,true,true,cellHeight);
 }

 private float spacing(TreeMap<Float,Long> first,TreeMap<Float,Long> second){
  TreeMap<Float,Long> edge=first.size()>=second.size()?first:second;
  return edge.size()<2?0:(edge.lastKey()-edge.firstKey())/(edge.size()-1);
 }

 private void annotate(Canvas canvas,Cdr18Writer.Layer layer,Paint paint,
                       TreeMap<Float,Long> edge,boolean horizontal,boolean far,float transverse){
  // The incomplete end cells on each edge are the four corner squares.
  List<Float> positions=new ArrayList<>(edge.keySet());
  if(transverse<=0)return;
  for(int i=1;i<positions.size();i++){
   float start=positions.get(i-1),end=positions.get(i),along=end-start;
   long coordinate=edge.get(horizontal?start:end);
   String digits=Long.toString(Math.abs(coordinate));
   if(digits.length()<4)continue;
   String code=digits.substring(2,4);
   float w=horizontal?along:transverse,h=horizontal?transverse:along;
   float pad=Math.max(2,Math.min(w,h)*.06f);
   paint.setTextSize(Math.min(w,h)*.30f);
   float textWidth=paint.measureText(code);
   if(textWidth+pad>w/2)paint.setTextSize(paint.getTextSize()*(w/2-pad)/Math.max(1,textWidth));
   if(paint.getTextSize()<6)continue;
   Paint.FontMetrics metrics=paint.getFontMetrics();
   float x=horizontal?start+pad:far?width-pad-paint.measureText(code):pad;
   float y=horizontal?(far?height-pad-metrics.descent:pad-metrics.ascent):end-pad-metrics.descent;
   if(layer!=null){
    layer.items.add(Cdr18Writer.text(code,x,y+metrics.ascent,paint.getTextSize(),0xff000000));
   }else{
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(Math.max(1.3f,paint.getTextSize()/15f));
    paint.setColor(0xfffaf7ec);
    canvas.drawText(code,x,y,paint);
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(0xff000000);
    canvas.drawText(code,x,y,paint);
   }
  }
 }
}
