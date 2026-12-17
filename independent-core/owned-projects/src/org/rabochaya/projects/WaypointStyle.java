package org.rabochaya.projects;

import android.graphics.Paint;
import org.w3c.dom.Element;

/** Local presentation of a waypoint's position and name. */
enum WaypointStyle {
 DEFAULT(" ","Местоположение, Имя (по умолчанию)",null),
 LOCATION("H","Местоположение",null),
 LOCATION_AND_NAME("F","Местоположение, Имя",null),
 NAME_AT_CENTER("C","Имя",Paint.Align.CENTER),
 NAME_AT_LEFT("L","Имя",Paint.Align.LEFT),
 NAME_AT_RIGHT("R","Имя",Paint.Align.RIGHT);

 static final String PROPERTY="style:wpt";
 final String code,title;
 final Paint.Align alignment;

 WaypointStyle(String code,String title,Paint.Align alignment){
  this.code=code;
  this.title=title;
  this.alignment=alignment;
 }

 static WaypointStyle read(Element waypoint){
  return read(FeatureEdits.property(waypoint,PROPERTY));
 }

 static WaypointStyle read(String code){
  for(WaypointStyle style:values())if(style.code.equals(code))return style;
  return DEFAULT;
 }

 boolean showsName(boolean global){
  return this!=LOCATION&&(this!=DEFAULT||global);
 }

 String accessibleTitle(){
  if(alignment==Paint.Align.CENTER)return "Имя по центру";
  if(alignment==Paint.Align.LEFT)return "Имя с выравниванием слева";
  if(alignment==Paint.Align.RIGHT)return "Имя с выравниванием справа";
  return title;
 }

 float nameOffsetX(float size){
  if(alignment==Paint.Align.LEFT)return size/2;
  if(alignment==Paint.Align.RIGHT)return -size/2;
  return 0;
 }
}
