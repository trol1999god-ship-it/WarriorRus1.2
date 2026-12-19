package org.rabochaya.projects;
/** Ellipsoidal Mercator used by Yandex; viewport and KML remain WGS84/Web Mercator. */
public final class TileProjection {
 private static final double E=.08181919084262149;
 public static double y(double latitude,boolean ellipsoid){if(!ellipsoid)return MapMath.y(latitude);double p=Math.toRadians(MapMath.clamp(latitude,-85.05112878,85.05112878)),s=Math.sin(p);return (1-(Math.log(Math.tan(Math.PI/4+p/2))-E/2*Math.log((1+E*s)/(1-E*s)))/Math.PI)/2;}
 public static double latitude(double y,boolean ellipsoid){if(!ellipsoid)return MapMath.lat(y);double t=Math.exp(Math.PI*(1-2*y)),p=2*Math.atan(t)-Math.PI/2;for(int i=0;i<12;i++){double s=Math.sin(p);p=2*Math.atan(t*Math.pow((1+E*s)/(1-E*s),E/2))-Math.PI/2;}return Math.toDegrees(p);}
 public static String quadkey(int z,int x,int y){StringBuilder q=new StringBuilder();for(int i=z-1;i>=0;i--)q.append(((x>>i)&1)+2*((y>>i)&1));return q.toString();}
 public static String bbox(int z,int x,int y){double h=20037508.342789244,span=2*h/(1<<z);return decimal(-h+x*span)+","+decimal(h-(y+1)*span)+","+decimal(-h+(x+1)*span)+","+decimal(h-y*span);}
 private static String decimal(double x){return String.format(java.util.Locale.US,"%.8f",x);}

 /** Convex tile in screen coordinates, in perimeter order. Edge-only contact has no visible area. */
 static boolean intersectsViewport(float[] tile,int width,int height){
  if(width<=0||height<=0)return false;
  float minX=tile[0],maxX=minX,minY=tile[1],maxY=minY;
  for(int i=2;i<8;i+=2){
   minX=Math.min(minX,tile[i]);
   maxX=Math.max(maxX,tile[i]);
   minY=Math.min(minY,tile[i+1]);
   maxY=Math.max(maxY,tile[i+1]);
  }
  if(maxX<=0||maxY<=0||minX>=width||minY>=height)return false;
  for(int i=0;i<8;i+=2){
   int next=(i+2)%8;
   double nx=tile[i+1]-tile[next+1],ny=tile[next]-tile[i];
   if(nx==0&&ny==0)continue;
   double low=nx*tile[0]+ny*tile[1],high=low;
   for(int j=2;j<8;j+=2){
    double dot=nx*tile[j]+ny*tile[j+1];
    low=Math.min(low,dot);
    high=Math.max(high,dot);
   }
   double left=nx*width,right=ny*height;
   double screenLow=Math.min(0,left)+Math.min(0,right);
   double screenHigh=Math.max(0,left)+Math.max(0,right);
   if(high<=screenLow||low>=screenHigh)return false;
  }
  return true;
 }
}
