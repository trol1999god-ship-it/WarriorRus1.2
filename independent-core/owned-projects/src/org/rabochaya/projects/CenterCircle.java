package org.rabochaya.projects;

import java.util.ArrayList;
import java.util.List;

/** Builds the ring from the WGS 84 direct geodesic, clockwise from north. */
final class CenterCircle {
 private static final double A=6378137.0;
 private static final double F=1/298.257223563;
 private static final double B=A*(1-F);

 private CenterCircle(){}

 static List<double[]> ring(double lon,double lat,double radius){
  if(!(radius>0)||Double.isInfinite(radius))throw new IllegalArgumentException("Введите положительное расстояние");
  int count=(int)Math.max(36,Math.min(360,Math.round(2*Math.PI*radius/10)));
  List<double[]> ring=new ArrayList<>(count+1);
  for(int i=0;i<count;i++)ring.add(destination(lon,lat,radius,2*Math.PI*i/count));
  ring.add(ring.get(0).clone());
  return ring;
 }

 private static double[] destination(double lon,double lat,double distance,double bearing){
  double reduced=Math.atan2((1-F)*Math.sin(Math.toRadians(lat)),Math.cos(Math.toRadians(lat)));
  double sinU=Math.sin(reduced),cosU=Math.cos(reduced);
  double sinBearing=Math.sin(bearing),cosBearing=Math.cos(bearing);
  double sigma1=Math.atan2(sinU,cosU*cosBearing);
  double sinAlpha=cosU*sinBearing,cosAlphaSquared=1-sinAlpha*sinAlpha;
  double uSquared=cosAlphaSquared*(A*A-B*B)/(B*B);
  double a=1+uSquared/16384*(4096+uSquared*(-768+uSquared*(320-175*uSquared)));
  double b=uSquared/1024*(256+uSquared*(-128+uSquared*(74-47*uSquared)));
  double arc=distance/(B*a),sigma=arc;
  for(int i=0;i<16;i++){
   double cos2M=Math.cos(2*sigma1+sigma),sinSigma=Math.sin(sigma),cosSigma=Math.cos(sigma);
   double delta=b*sinSigma*(cos2M+b/4*(cosSigma*(-1+2*cos2M*cos2M)
     -b/6*cos2M*(-3+4*sinSigma*sinSigma)*(-3+4*cos2M*cos2M)));
   double next=arc+delta;
   if(Math.abs(next-sigma)<1e-12){sigma=next;break;}
   sigma=next;
  }
  double cos2M=Math.cos(2*sigma1+sigma),sinSigma=Math.sin(sigma),cosSigma=Math.cos(sigma);
  double term=sinU*sinSigma-cosU*cosSigma*cosBearing;
  double destinationLat=Math.atan2(sinU*cosSigma+cosU*sinSigma*cosBearing,
    (1-F)*Math.hypot(sinAlpha,term));
  double lambda=Math.atan2(sinSigma*sinBearing,cosU*cosSigma-sinU*sinSigma*cosBearing);
  double c=F/16*cosAlphaSquared*(4+F*(4-3*cosAlphaSquared));
  double correction=(1-c)*F*sinAlpha*(sigma+c*sinSigma*(cos2M+c*cosSigma*(-1+2*cos2M*cos2M)));
  double destinationLon=lon+Math.toDegrees(lambda-correction);
  return new double[]{destinationLon-360*Math.floor((destinationLon+180)/360),Math.toDegrees(destinationLat),0};
 }
}
