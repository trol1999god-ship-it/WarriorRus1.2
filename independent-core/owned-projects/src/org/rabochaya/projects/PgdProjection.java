package org.rabochaya.projects;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Map;

import static org.rabochaya.projects.PgdArchive.require;
import static org.rabochaya.projects.PgdArchive.string;

/** PGD tile coordinates are fractional and can be negative. Geographic values use WGS 84 degrees. */
abstract class PgdProjection {
 abstract void geographic(double x,double y,double[] into);
 abstract void tile(double lon,double lat,double[] into);
 boolean axisAlignedWebMercator(){return false;}

 static PgdProjection read(byte[] bytes)throws IOException{
  try(DataInputStream data=new DataInputStream(new ByteArrayInputStream(bytes))){
   PgdProjection result=read(data,0);
   require(data.available()==0,"Лишние данные в описании геопривязки");
   return result;
  }
 }

 private static PgdProjection read(DataInputStream data,int depth)throws IOException{
  require(depth<=8,"Слишком глубоко вложенные преобразования координат");
  switch(data.readInt()){
   case 0x53484654: // SHFT
    PgdProjection base=read(data,depth+1);
    double sx=number(data),sy=number(data),dx=number(data),dy=number(data);
    require(sx!=0&&sy!=0,"Нулевой шаг геопривязки");
    return new Shift(base,sx,sy,dx,dy);
   case 0x4146494e: // AFIN
    return calibrated(data,6,false,depth);
   case 0x50524f4a: // PROJ
    return calibrated(data,9,false,depth);
   case 0x50524f50: // PROP
    return calibrated(data,9,true,depth);
   case 0x5050524f: // PPRO
    return projected(data);
   default:throw new IOException("PGD: неподдерживаемая геопривязка карты");
  }
 }

 private static PgdProjection calibrated(DataInputStream data,int coefficients,boolean projected,int depth)throws IOException{
  string(data);string(data); // Projection identifier and display name.
  double[] forward=matrix(data,coefficients),inverse=matrix(data,coefficients);
  int width=data.readInt(),height=data.readInt();
  require(width>0&&height>0,"Неверный масштаб калибровки");
  PgdProjection base=projected?read(data,depth+1):null;
  return new Calibrated(forward,inverse,width,height,base);
 }

 private static double[] matrix(DataInputStream data,int coefficients)throws IOException{
  double[] matrix=new double[9];
  matrix[8]=1;
  for(int i=0;i<coefficients;i++)matrix[i]=number(data);
  double determinant=matrix[0]*(matrix[4]*matrix[8]-matrix[5]*matrix[7])
    -matrix[1]*(matrix[3]*matrix[8]-matrix[5]*matrix[6])+matrix[2]*(matrix[3]*matrix[7]-matrix[4]*matrix[6]);
  require(finite(determinant)&&determinant!=0,"Вырожденная калибровка");
  return matrix;
 }

 private static double number(DataInputStream data)throws IOException{
  double value=data.readDouble();
  require(finite(value),"Нечисловое значение в геопривязке");
  return value;
 }

 private static PgdProjection projected(DataInputStream data)throws IOException{
  String method=string(data),crs=string(data);
  string(data); // Display name.
  double major=number(data),minor=number(data);
  String datum=string(data);
  string(data); // Ellipsoid name.
  Map<String,Object> parameters=PgdArchive.fields(data);
  double metres=number(data),radians=number(data);
  if("UTM_EPSG:7030".equalsIgnoreCase(crs)){
   double scale=parameter(parameters,"scale_factor",.9996);
   double meridian=parameter(parameters,"central_meridian",Double.NaN)*radians;
   double latitude=parameter(parameters,"latitude_of_origin",0)*radians;
   double east=parameter(parameters,"false_easting",500000);
   double north=parameter(parameters,"false_northing",0);
   require(("TRANSVERSE_MERCATOR".equals(method)||"EPSG:9807".equals(method))
     &&"EPSG:7030".equalsIgnoreCase(datum)&&Math.abs(major-6378137)<.01
     &&Math.abs(minor-6356752.314245)<.05&&metres==1&&radians>0&&scale>0
     &&Math.abs(meridian)<=Math.PI&&Math.abs(latitude)<Math.PI/2,
     "Неподдерживаемые параметры UTM в PGD");
   return new Transverse(new TransverseMercator(major,1-minor/major,scale),meridian,latitude,east,north);
  }
  boolean sphericalMethod=method.equals("EPSG:1024")||method.equals("EPSG:1026")||method.equals("MERCATOR_SPHERICAL");
  boolean mercatorMethod=method.equals("MERCATOR")||method.equals("EPSG:9804");
  boolean ellipsoid="EPSG:3395".equalsIgnoreCase(crs);
  boolean web="EPSG:3857".equalsIgnoreCase(crs)||"EPSG:102100".equalsIgnoreCase(crs)||"EPSG:900913".equalsIgnoreCase(crs)
    ||"EPSG:1024".equalsIgnoreCase(crs)&&sphericalMethod;
  require(web||ellipsoid,"Неподдерживаемая система координат карты: "+crs);
  require(Math.abs(major-6378137)<.01&&metres==1&&radians>0&&
    (ellipsoid?mercatorMethod&&Math.abs(minor-6356752.314245)<.05:
      sphericalMethod||(mercatorMethod&&Math.abs(minor-major)<.01)),"Неподдерживаемые параметры проекции карты");
  double scale=parameter(parameters,"scale_factor",1);
  double meridian=Math.toDegrees(parameter(parameters,"central_meridian",0)*radians);
  double east=parameter(parameters,"false_easting",0),north=parameter(parameters,"false_northing",0);
  require(scale>0&&parameter(parameters,"latitude_of_origin",0)==0,"Неподдерживаемый масштаб или начало проекции");
  return new Mercator(ellipsoid,major*scale,meridian,east,north);
 }

 private static double parameter(Map<String,Object> fields,String name,double fallback)throws IOException{
  Object value=fields.get(name);
  if(value==null)return fallback;
  require(value instanceof Number&&finite(((Number)value).doubleValue()),"Неверный параметр проекции: "+name);
  return ((Number)value).doubleValue();
 }

 static boolean finite(double value){return !Double.isNaN(value)&&!Double.isInfinite(value);}

 private static final class Shift extends PgdProjection {
  final PgdProjection base;
  final double sx,sy,dx,dy;

  Shift(PgdProjection base,double sx,double sy,double dx,double dy){
   this.base=base;this.sx=sx;this.sy=sy;this.dx=dx;this.dy=dy;
  }
  @Override void geographic(double x,double y,double[] into){base.geographic((x-dx)/sx,(y-dy)/sy,into);}
  @Override void tile(double lon,double lat,double[] into){
   base.tile(lon,lat,into);
   into[0]=into[0]*sx+dx;into[1]=into[1]*sy+dy;
  }
  @Override boolean axisAlignedWebMercator(){return base.axisAlignedWebMercator();}
 }

 private static final class Calibrated extends PgdProjection {
  final double[] forward,inverse;
  final int width,height;
  final PgdProjection base;

  Calibrated(double[] forward,double[] inverse,int width,int height,PgdProjection base){
   this.forward=forward;this.inverse=inverse;this.width=width;this.height=height;this.base=base;
  }
  @Override void geographic(double x,double y,double[] into){
   apply(forward,x*width,y*height,into);
   if(base!=null)base.geographic(into[0],into[1],into);
  }
  @Override void tile(double lon,double lat,double[] into){
   if(base!=null){
    base.tile(lon,lat,into);
    lon=into[0];lat=into[1];
   }
   apply(inverse,lon,lat,into);
   into[0]/=width;into[1]/=height;
  }
  private static void apply(double[] matrix,double x,double y,double[] into){
   double divisor=matrix[6]*x+matrix[7]*y+matrix[8];
   into[0]=(matrix[0]*x+matrix[1]*y+matrix[2])/divisor;
   into[1]=(matrix[3]*x+matrix[4]*y+matrix[5])/divisor;
  }
 }

 private static final class Mercator extends PgdProjection {
  final boolean ellipsoid;
  final double radius,meridian,east,north;

  Mercator(boolean ellipsoid,double radius,double meridian,double east,double north){
   this.ellipsoid=ellipsoid;this.radius=radius;this.meridian=meridian;this.east=east;this.north=north;
  }
  @Override void geographic(double x,double y,double[] into){
   into[0]=meridian+Math.toDegrees((x-east)/radius);
   into[1]=ellipsoid?TileProjection.latitude((1-(y-north)/(radius*Math.PI))/2,true):
     Math.toDegrees(Math.atan(Math.sinh((y-north)/radius)));
  }
  @Override void tile(double lon,double lat,double[] into){
   into[0]=east+radius*Math.toRadians(lon-meridian);
   into[1]=north+radius*Math.PI*(1-2*TileProjection.y(lat,ellipsoid));
  }
  @Override boolean axisAlignedWebMercator(){return !ellipsoid;}
 }

 private static final class Transverse extends PgdProjection {
  final TransverseMercator projection;
  final double meridian,origin,east,north;

  Transverse(TransverseMercator projection,double meridian,double latitude,double east,double north){
   this.projection=projection;
   this.meridian=meridian;
   this.origin=projection.forward(latitude,0)[1];
   this.east=east;this.north=north;
  }

  @Override void geographic(double x,double y,double[] into){
   double[] value=projection.inverse(x-east,y-north+origin);
   into[0]=Math.toDegrees(Math.IEEEremainder(value[0]+meridian,2*Math.PI));
   into[1]=Math.toDegrees(value[1]);
  }

  @Override void tile(double lon,double lat,double[] into){
   double[] value=projection.forward(Math.toRadians(lat),Math.IEEEremainder(Math.toRadians(lon)-meridian,2*Math.PI));
   into[0]=value[0]+east;
   into[1]=value[1]-origin+north;
  }
 }
}
