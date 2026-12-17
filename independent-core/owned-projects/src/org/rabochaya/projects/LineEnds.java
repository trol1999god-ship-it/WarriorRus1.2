package org.rabochaya.projects;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Decorations attached to the ordered endpoints of a line feature. */
final class LineEnds {
 static final String START="rk_line_start",END="rk_line_end";
 static final float DIAMETER=20;

 enum Symbol {
  NONE("Без значка"), ARROW("Стрелка"), OPEN_ARROW("Открытая стрелка"),
  DOT("Круг"), RING("Кольцо"), SQUARE("Квадрат"), DIAMOND("Ромб"), BAR("Поперечная черта");

  final String label;
  final String code;
  private final Path outline;

  Symbol(String label){
   this.label=label;
   code=name().toLowerCase(java.util.Locale.ROOT);
   outline=new Path();
   switch(name()){
    case "ARROW": polygon(10,0,-8,-6,-5,0,-8,6);break;
    case "OPEN_ARROW": outline.moveTo(-7,-6);outline.lineTo(9,0);outline.lineTo(-7,6);break;
    case "DOT": case "RING": outline.addCircle(0,0,6.5f,Path.Direction.CW);break;
    case "SQUARE": outline.addRect(-6,-6,6,6,Path.Direction.CW);break;
    case "DIAMOND": polygon(8,0,0,-6,-8,0,0,6);break;
    case "BAR": outline.moveTo(0,-8);outline.lineTo(0,8);break;
   }
  }

  private void polygon(float... pos){
   outline.moveTo(pos[0],pos[1]);
   for(int i=2;i<pos.length;i+=2)outline.lineTo(pos[i],pos[i+1]);
   outline.close();
  }

  static Symbol read(String code){
   for(Symbol symbol:values())if(symbol.code.equals(code))return symbol;
   return NONE;
  }

  boolean directional(){return this==ARROW||this==OPEN_ARROW||this==BAR;}

  void draw(Canvas canvas,Paint paint,float x,float y,float angle,float size,int color){
   if(this==NONE)return;
   int saved=canvas.save();
   canvas.translate(x,y);
   if(directional())canvas.rotate(angle);
   canvas.scale(size/DIAMETER,size/DIAMETER);
   boolean outlineOnly=this==OPEN_ARROW||this==RING||this==BAR;
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(outlineOnly?4f:2f);
   paint.setColor(color & 0xff000000);
   canvas.drawPath(outline,paint);
   paint.setStrokeWidth(2f);
   paint.setStyle(outlineOnly?Paint.Style.STROKE:Paint.Style.FILL);
   paint.setColor(color);
   canvas.drawPath(outline,paint);
   canvas.restoreToCount(saved);
  }
 }

 static Symbol read(Map<String,String> values,boolean start){
  return Symbol.read(values.get(start?START:END));
 }

 static List<List<double[]>> parts(KmlProject.Feature feature){
  List<List<double[]>> parts=new ArrayList<>();
  for(KmlProject.Geometry shape:feature.shapes)parts.addAll(shape.rings);
  return parts;
 }

 static Tip at(List<List<double[]>> parts,boolean start){
  for(int p=0;p<parts.size();p++){
   List<double[]> points=parts.get(start?p:parts.size()-1-p);
   if(points.size()<2)continue;
   double[] edge=points.get(start?0:points.size()-1);
   double x=MapMath.x(edge[0]),y=MapMath.y(edge[1]);
   for(int i=1;i<points.size();i++){
    double[] adjacent=points.get(start?i:points.size()-1-i);
    double dx=MapMath.delta(x,MapMath.x(adjacent[0])),dy=y-MapMath.y(adjacent[1]);
    if(dx==0&&dy==0)continue;
    double origin=MapMath.x(points.get(0)[0]);
    double span=0;
    if(!start){
     for(int j=1;j<points.size();j++)
      span+=MapMath.delta(MapMath.x(points.get(j)[0]),MapMath.x(points.get(j-1)[0]));
    }
    return new Tip(edge,origin,span,(float)Math.toDegrees(Math.atan2(dy,dx)));
   }
  }
  return null;
 }

 static final class Tip {
  final double[] coordinates;
  final double origin,span;
  final float angle;

  Tip(double[] coordinates,double origin,double span,float angle){
   this.coordinates=coordinates;
   this.origin=origin;
   this.span=span;
   this.angle=angle;
  }

  String kmlCoordinates(){
   return coordinates[0]+","+coordinates[1]+(coordinates.length>2?","+coordinates[2]:"");
  }
 }

 private LineEnds(){}
}
