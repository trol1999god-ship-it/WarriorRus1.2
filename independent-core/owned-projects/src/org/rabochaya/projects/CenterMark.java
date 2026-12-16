package org.rabochaya.projects;

import android.os.Bundle;

/** Project destination and metadata shared by the center-marker creation tools. */
final class CenterMark {
 static final String MEASUREMENT="rk-measurement";
 static final String SLOPE="rk-slope";
 static final String POINT_SET="rk-waypoint-set";
 static final String UNSORTED="Unsorted placemarks";

 enum Kind {
  POINT("Путевая точка","Point","center_new_mark",0),
  SET("Набор точек","Folder","mark_set",0),
  ROUTE("Маршрут","LineString","mark_line",0xff325caa),
  PATH("Путь","LineString","mark_path",0),
  AREA("Область","Polygon","mark_area",0),
  CIRCLE("Круг","Polygon","mark_circle",0),
  TEXT("Текст","Point","mark_text",0),
  MEASURE("Измерение","LineString","center_measure",0xffdb748a),
  SLOPE("Уклон","LineString","center_slope",0xfff2f2f2);

  final String label,geometry,icon;
  final int color;
  Kind(String label,String geometry,String icon,int color){
   this.label=label;this.geometry=geometry;this.icon=icon;this.color=color;
  }
 }

 static final class Waypoint {
  final String name;
  final double[] position;
  final long createdAt;

  Waypoint(String name,double[] position,long createdAt){
   this.name=name;
   this.position=position;
   this.createdAt=createdAt;
  }

  Bundle state(){
   Bundle data=new Bundle();
   data.putString("name",name);
   data.putDoubleArray("position",position);
   data.putLong("created_at",createdAt);
   return data;
  }

  static Waypoint restore(Bundle data){
   return new Waypoint(data.getString("name"),data.getDoubleArray("position"),data.getLong("created_at"));
  }
 }

 final Kind kind;
 final String name,folder,folderToken;
 final long createdAt;

 CenterMark(Kind kind,String name,String folder,String folderToken){
  this(kind,name,folder,folderToken,System.currentTimeMillis());
 }

 private CenterMark(Kind kind,String name,String folder,String folderToken,long createdAt){
  this.kind=kind;
  this.name=name;
  this.folder=folder;
  this.folderToken=folderToken;
  this.createdAt=createdAt;
 }

 Bundle state(){
  Bundle data=new Bundle();
  data.putString("kind",kind.name());
  data.putString("name",name);
  data.putString("folder",folder);
  data.putString("folder_token",folderToken);
  data.putLong("created_at",createdAt);
  return data;
 }

 static CenterMark restore(Bundle state){
  return new CenterMark(Kind.valueOf(state.getString("kind")),state.getString("name"),
    state.getString("folder"),state.getString("folder_token"),state.getLong("created_at",System.currentTimeMillis()));
 }

 static String bearing(double[] from,double lon,double lat,int mode){
  double a=Math.toRadians(from[1]),b=Math.toRadians(lat),delta=Math.toRadians(lon-from[0]);
  double angle=Math.toDegrees(Math.atan2(Math.sin(delta)*Math.cos(b),
    Math.cos(a)*Math.sin(b)-Math.sin(a)*Math.cos(b)*Math.cos(delta)));
  if(mode!=0)return DisplayUnits.bearing(angle,mode);
  long tenths=Math.round(((angle+360)%360)*10)%3600;
  return String.format(java.util.Locale.US,"%.1f°",tenths/10.0);
 }
}
