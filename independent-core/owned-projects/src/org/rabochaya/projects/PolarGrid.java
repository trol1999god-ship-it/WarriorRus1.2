package org.rabochaya.projects;

import java.util.Locale;

/** UPS WGS 84 (EPSG:5041/5042) and the NGA MGRS polar 100 km grid. */
final class PolarGrid {
 private static final double ORIGIN=2_000_000;
 private static final int SQUARE=100_000;
 private static final String BANDS="ABYZ";
 private static final String[] COLUMNS={"JKLPQRSTUXYZ","ABCFGHJKLPQR","RSTUXYZ","ABCFGHJ"};
 private static final String[] ROWS={"ABCDEFGHJKLMNPQRSTUVWXYZ","ABCDEFGHJKLMNP"};
 private static final CrsTransform NORTH=projection(90), SOUTH=projection(-90);

 private PolarGrid(){}

 private static CrsTransform projection(double latitude){
  return new CrsTransform("stere",new double[]{6378137,6356752.314245179,latitude,0,
    .994,ORIGIN,ORIGIN,0,0},new double[0]);
 }

 static boolean applies(double latitude){return latitude< -80||latitude>=84;}

 static Coordinates.Grid forward(double latitude,double longitude){
  boolean north=latitude>=0;
  double[] position=(north?NORTH:SOUTH).forward(latitude,longitude);
  return new Coordinates.Grid(0,north,position[0],position[1]);
 }

 static Coordinates.Position inverse(Coordinates.Grid grid){
  Coordinates.Position position=(grid.north?NORTH:SOUTH).inverse(grid.easting,grid.northing);
  if(grid.north?position.lat<84-1e-8:position.lat> -80+1e-8)
   throw new IllegalArgumentException("Координаты вне полярной зоны UPS");
  return position;
 }

 static String mgrs(double latitude,double longitude,int precision){
  Coordinates.Grid grid=forward(latitude,longitude);
  int x=(int)Math.floor(grid.easting),y=(int)Math.floor(grid.northing);
  boolean east=x>=ORIGIN;
  int band=(grid.north?2:0)+(east?1:0);
  int base=grid.north?13:8;
  char column=COLUMNS[band].charAt(x/SQUARE-(east?20:base));
  char row=ROWS[grid.north?1:0].charAt(y/SQUARE-base);
  int unit=(int)Math.pow(10,5-precision);
  return String.format(Locale.US,"%c %c%c %0"+precision+"d %0"+precision+"d",
    BANDS.charAt(band),column,row,(x%SQUARE)/unit,(y%SQUARE)/unit);
 }

 static Coordinates.Position parseMgrs(String text){
  if(!text.matches("[ABYZ][A-Z]{2}([0-9]{2}){1,5}"))
   throw new IllegalArgumentException("MGRS UPS: пояс, квадрат и от 1 до 5 цифр E/N");
  int band=BANDS.indexOf(text.charAt(0));
  boolean north=band>=2;
  int base=north?13:8;
  int column=COLUMNS[band].indexOf(text.charAt(1));
  int row=ROWS[north?1:0].indexOf(text.charAt(2));
  if(column<0||row<0)throw new IllegalArgumentException("Квадрат не соответствует поясу UPS");
  int digits=(text.length()-3)/2;
  double unit=Math.pow(10,5-digits);
  double x=(column+((band&1)==1?20:base))*SQUARE+Integer.parseInt(text.substring(3,3+digits))*unit;
  double y=(row+base)*SQUARE+Integer.parseInt(text.substring(3+digits))*unit;
  CrsTransform projection=north?NORTH:SOUTH;
  double nearX=Math.max(x,Math.min(x+unit,ORIGIN)),nearY=Math.max(y,Math.min(y+unit,ORIGIN));
  double nearestLatitude=projection.inverse(nearX,nearY).lat;
  if(north?nearestLatitude<84-1e-8:nearestLatitude> -80+1e-8)
   throw new IllegalArgumentException("Квадрат вне полярной зоны UPS");
  return projection.inverse(x+unit/2,y+unit/2);
 }
}
