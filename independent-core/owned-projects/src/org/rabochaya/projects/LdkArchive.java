package org.rabochaya.projects;

import java.io.IOException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Converts the observed LDK v1 archive and modern landmark records to the local KML model. */
final class LdkArchive {
 private static final int MAGIC=0x4c444b3a,NODE=0x00015555,LIST=0x00025555,TABLE=0x00045555;
 private static final int DATA=0x00105555,DATA_CONTINUATION=0x00205555;
 private static final int MAX_ENTRIES=10000,MAX_POSITIONS=100000;
 private static final String GX="http://www.google.com/kml/ext/2.2";
 private final byte[] archive;
 private final Set<Integer> offsets=new HashSet<>();
 private final SimpleDateFormat time=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",Locale.ROOT);
 private int locations;
 private int recordBytes;

 private LdkArchive(byte[] archive){
  this.archive=archive;
  time.setTimeZone(TimeZone.getTimeZone("UTC"));
 }

 static boolean matches(byte[] bytes){
  return bytes.length>=4&&ByteBuffer.wrap(bytes).getInt()==MAGIC;
 }

 static Document read(byte[] bytes)throws Exception{
  return new LdkArchive(bytes).read();
 }

 private Document read()throws Exception{
  try{
   ByteBuffer header=slice(0,48);
   require(header.getInt()==MAGIC&&header.getInt()==1,"Неизвестная версия LDK");
   Document doc=ObjectExchange.newDocument();
   node(address(header.getLong()),ObjectExchange.kml(doc),0);
   return doc;
  }catch(BufferUnderflowException failure){
   throw invalid("Недостаточно данных");
  }
 }

 private void node(int address,Element parent,int depth)throws IOException{
  require(depth<=32,"Слишком глубокое дерево");
  visit(address);
  ByteBuffer in=at(address);
  require(in.getInt()==NODE,"Некорректный узел");
  in.getInt();
  long metadata=in.getLong();
  in.getLong();
  if(depth>0){
   Map<String,String> group=new LinkedHashMap<>();
   if(metadata!=0){
    ByteBuffer data=record(address(metadata));
    group=properties(data,data.getInt());
    require(!data.hasRemaining(),"Некорректные свойства папки LDK");
   }
   parent=ObjectExchange.add(parent,"Folder",null);
   named(parent,group,"Папка");
  }
  List<Integer> children=new ArrayList<>(), files=new ArrayList<>();
  int indexType=in.getInt();
  if(indexType==TABLE){
   int childCount=count(in,MAX_ENTRIES);
   int fileCount=count(in,MAX_ENTRIES-childCount);
   entries(in,children,childCount);
   fileEntries(in,files,fileCount);
  }else{
   require(indexType==LIST,"Неизвестный индекс LDK");
   while(true){
    int total=count(in,MAX_ENTRIES);
    int childCount=count(in,total);
    int fileCount=count(in,total-childCount);
    require(childCount+fileCount<=MAX_ENTRIES-children.size()-files.size(),"Слишком большой индекс");
    long next=in.getLong();
    entries(in,children,childCount);
    skip(in,(total-childCount-fileCount)*12);
    fileEntries(in,files,fileCount);
    if(next==0)break;
    int offset=address(next);
    visit(offset);
    in=at(offset);
    require(in.getInt()==LIST,"Некорректное продолжение индекса");
   }
  }
  for(int child:children)node(child,parent,depth+1);
  for(int file:files)landmark(record(file),parent);
 }

 private void entries(ByteBuffer in,List<Integer> entries,int count)throws IOException{
  for(int index=0;index<count;index++){
   entries.add(address(in.getLong()));
   in.getInt();
  }
 }

 private void fileEntries(ByteBuffer in,List<Integer> files,int count)throws IOException{
  int start=files.size();
  entries(in,files,count);
  // Both index layouts store data entries starting at the end of the block.
  java.util.Collections.reverse(files.subList(start,files.size()));
 }

 private ByteBuffer record(int offset)throws IOException{
  visit(offset);
  ByteBuffer in=slice(offset,32);
  require(in.getInt()==DATA,"Некорректная запись LDK");
  in.getInt();
  long used=in.getLong(),capacity=in.getLong(),next=in.getLong();
  require(used>0&&used<=archive.length-recordBytes,"Неверная длина записи");
  recordBytes+=(int)used;
  require(capacity>0&&capacity<=archive.length-offset-32,"Неверный размер блока записи");
  if(used<=capacity)return slice(offset+32,(int)used);

  ByteBuffer result=ByteBuffer.allocate((int)used);
  result.put(slice(offset+32,(int)capacity));
  while(result.hasRemaining()){
   int continuation=address(next);
   visit(continuation);
   ByteBuffer block=slice(continuation,20);
   require(block.getInt()==DATA_CONTINUATION,"Некорректное продолжение записи");
   long size=block.getLong();
   next=block.getLong();
   require(size>0&&size<=archive.length-continuation-20,"Неверный размер продолжения записи");
   result.put(slice(continuation+20,(int)Math.min(size,result.remaining())));
  }
  result.flip();
  return result;
 }

 private void landmark(ByteBuffer in,Element parent)throws IOException{
  int type=in.get()&255,signature=in.getInt(),headerLength=in.getInt();
  int family=type==0x68?14:type==0x69?13:type-0x65+10;
  require(type>=0x65&&type<=0x69&&signature==(0x50500001|(family<<8)),"Неподдерживаемый тип или версия объекта LDK");
  require(headerLength>=0&&headerLength<=in.remaining(),"Неверная длина заголовка");
  int headerStart=in.position();
  Map<String,String> technical=type==0x65?new LinkedHashMap<>():metadata(in);
  Map<String,String> user=metadata(in);
  require(type==0x65?headerLength==0:in.position()==headerStart+headerLength,"Неизвестная разметка заголовка");

  if(type==0x65){
   Element point=feature(parent,user,technical,"Путевая точка");
   point(point,location(in),user.get("color"));
  }else if(type==0x66){
   Element set=ObjectExchange.add(parent,"Folder",null);
   named(set,user,"Набор точек");
   ObjectExchange.data(set,"rk-waypoint-set","1");
   technical(set,technical);
   for(Waypoint item:waypoints(in))point(feature(set,item.metadata,null,"Путевая точка"),item.location,item.metadata.get("color"));
  }else if(type==0x67){
   List<Waypoint> waypoints=waypoints(in);
   require(waypoints.size()>=2,"В маршруте меньше двух точек");
   List<Location> route=new ArrayList<>(waypoints.size());
   for(Waypoint item:waypoints)route.add(item.location);
   Element feature=feature(parent,user,technical,"Маршрут");
   style(feature,"LineStyle",user.get("color"),3);
   ObjectExchange.data(feature,ObjectExchange.KIND,"rte");
   for(int index=0;index<waypoints.size();index++)
    for(Map.Entry<String,String> entry:waypoints.get(index).metadata.entrySet())
     ObjectExchange.data(feature,"ldk.route."+index+"."+entry.getKey(),entry.getValue());
   geometry(feature,"LineString",route,false);
  }else if(type==0x68){
   List<Waypoint> attached=waypoints(in);
   int segments=count(in,MAX_ENTRIES);
   require(segments>0,"В треке нет сегментов");
   Element target=parent;
   if(!attached.isEmpty()){
    target=ObjectExchange.add(parent,"Folder",null);
    ObjectExchange.add(target,"name",name(user,"Трек"));
   }
   Element track=feature(target,user,technical,"Трек");
   style(track,"LineStyle",user.get("color"),5);
   Element multi=ObjectExchange.add(track,"MultiGeometry",null);
   for(int index=0;index<segments;index++){
    Map<String,String> metadata=metadata(in);
    for(Map.Entry<String,String> entry:metadata.entrySet())
     ObjectExchange.data(track,"ldk.segment."+index+"."+entry.getKey(),entry.getValue());
    List<Location> points=positions(in);
    require(!points.isEmpty(),"В треке есть пустой сегмент");
    trackSegment(multi,points);
   }
   for(Waypoint item:attached)point(feature(target,item.metadata,null,"Путевая точка"),item.location,item.metadata.get("color"));
  }else{
   require(in.getInt()==1&&in.getInt()==-1,"Вложенные или составные контуры LDK пока не поддерживаются");
   List<Location> contour=positions(in);
   require(contour.size()>=3&&in.getInt()==0,"Неподдерживаемая граница области LDK");
   Element area=feature(parent,user,technical,"Область");
   style(area,"PolyStyle",user.get("color"),3);
   Element polygon=ObjectExchange.add(area,"Polygon",null);
   geometry(ObjectExchange.add(polygon,"outerBoundaryIs",null),"LinearRing",contour,true);
  }
  require(!in.hasRemaining(),"Дополнительные данные объекта LDK пока не поддерживаются");
 }

 private static Map<String,String> metadata(ByteBuffer in)throws IOException{
  int fields=in.getInt();
  Map<String,String> result=properties(in,fields);
  if(fields>=0)in.getInt();
  int extensions=in.getInt();
  require(extensions==-1||extensions==0,"Расширенные свойства LDK пока не поддерживаются");
  return result;
 }

 private static Map<String,String> properties(ByteBuffer in,int fields)throws IOException{
  require(fields>=-1&&fields<=500,"Неверное количество свойств");
  Map<String,String> result=new LinkedHashMap<>();
  for(int index=0;index<fields;index++){
   String key=string(in,count(in,1000));
   int kind=in.getInt();
   String value;
   switch(kind){
    case -1:value=Boolean.toString(in.get()!=0);break;
    case -2:value=Long.toString(in.getLong());break;
    case -3:value=Double.toString(in.getDouble());break;
    default:
     require(kind>=0&&kind<=100000,"Двоичные или неизвестные свойства LDK пока не поддерживаются");
     value=string(in,kind);
   }
   require(result.put(key,value)==null,"Дублирующееся свойство LDK");
  }
  return result;
 }

 private static String string(ByteBuffer in,int length)throws IOException{
  require(length<=in.remaining(),"Недостаточно данных для строки");
  ByteBuffer bytes=in.slice();
  bytes.limit(length);
  String value=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(bytes).toString();
  skip(in,length);
  return value;
 }

 private static final class Location {
  double lon,lat,alt=Double.NaN;
  long date=Long.MIN_VALUE;
  String coordinates(){
   return lon+","+lat+(Double.isNaN(alt)?"":","+alt);
  }
  boolean dated(){return date>=0&&date<253402300800000L;}
 }

 private Location location(ByteBuffer in)throws IOException{
  require(++locations<=MAX_POSITIONS,"Слишком много координат");
  int size=in.getInt();
  require(size>=8&&size<=in.remaining()&&size<=256,"Неверный размер координаты");
  ByteBuffer data=in.slice();
  data.limit(size);
  skip(in,size);
  Location point=new Location();
  point.lon=data.getInt()/1e7;
  point.lat=data.getInt()/1e7;
  require(Math.abs(point.lon)<=180&&Math.abs(point.lat)<=90,"Координата вне диапазона");
  while(data.hasRemaining()){
   switch(data.get()&255){
    case 'e':
     int millimetres=data.getInt();
     if(millimetres!=Integer.MIN_VALUE)point.alt=millimetres/1000.0;
     break;
    case 't':point.date=data.getLong();break;
    case 'a':case 'p':case 'v':skip(data,4);break;
    case 'b':skip(data,1);break;
    case 'n':skip(data,2);break;
    case 's':skip(data,8);break;
    default:throw invalid("Неподдерживаемый атрибут координаты");
   }
  }
  return point;
 }

 private static final class Waypoint {
  final Map<String,String> metadata;
  final Location location;
  Waypoint(Map<String,String> metadata,Location location){this.metadata=metadata;this.location=location;}
 }

 private List<Waypoint> waypoints(ByteBuffer in)throws IOException{
  int count=count(in,MAX_POSITIONS-locations);
  List<Waypoint> points=new ArrayList<>(count);
  for(int index=0;index<count;index++)points.add(new Waypoint(metadata(in),location(in)));
  return points;
 }

 private List<Location> positions(ByteBuffer in)throws IOException{
  int count=count(in,MAX_POSITIONS-locations);
  List<Location> points=new ArrayList<>(count);
  for(int index=0;index<count;index++)points.add(location(in));
  return points;
 }

 private static String name(Map<String,String> metadata,String fallback){
  String name=metadata.get("name");
  return name==null||name.trim().isEmpty()?fallback:name;
 }

 private static void named(Element element,Map<String,String> metadata,String fallback){
  ObjectExchange.add(element,"name",name(metadata,fallback));
  String description=metadata.get("desc");
  if(description==null)description=metadata.get("comment");
  if(description!=null)ObjectExchange.add(element,"description",description);
  for(Map.Entry<String,String> entry:metadata.entrySet())
   ObjectExchange.data(element,"ldk."+entry.getKey(),entry.getValue());
 }

 private static Element feature(Element parent,Map<String,String> user,Map<String,String> technical,String fallback){
  Element point=ObjectExchange.add(parent,"Placemark",null);
  point.setAttribute("id","rk_ldk_"+java.util.UUID.randomUUID());
  named(point,user,fallback);
  technical(point,technical);
  return point;
 }

 private static void technical(Element parent,Map<String,String> attributes){
  if(attributes!=null)for(Map.Entry<String,String> entry:attributes.entrySet())
   ObjectExchange.data(parent,"ldk.header."+entry.getKey(),entry.getValue());
 }

 private void point(Element element,Location location,String color){
  style(element,"IconStyle",color,0);
  if(location.dated())ObjectExchange.data(element,"createdAt",time.format(new Date(location.date)));
  geometry(element,"Point",java.util.Collections.singletonList(location),false);
 }

 private static void style(Element feature,String component,String storedColor,int width){
  String color=kmlColor(storedColor);
  if(color==null)return;
  Element style=ObjectExchange.add(feature,"Style",null);
  feature.insertBefore(style,ObjectExchange.child(feature,"ExtendedData"));
  if("PolyStyle".equals(component)){
   Element outline=ObjectExchange.add(style,"LineStyle",null);
   ObjectExchange.add(outline,"color","ff"+color.substring(2));
   ObjectExchange.add(outline,"width",Integer.toString(width));
  }
  Element part=ObjectExchange.add(style,component,null);
  ObjectExchange.add(part,"color",color);
  if("LineStyle".equals(component))ObjectExchange.add(part,"width",Integer.toString(width));
 }

 private static String kmlColor(String value){
  if(value==null)return null;
  String argb;
  if(value.matches("#[a-fA-F0-9]{6}"))argb="ff"+value.substring(1);
  else if(value.matches("#[a-fA-F0-9]{8}"))argb=value.substring(1);
  else{
   String rgb=namedColor(value.toLowerCase(Locale.ROOT));
   if(rgb==null)return null;
   argb="ff"+rgb;
  }
  return (argb.substring(0,2)+argb.substring(6,8)+argb.substring(4,6)+argb.substring(2,4))
    .toLowerCase(Locale.ROOT);
 }

 private static String namedColor(String name){
  switch(name){
   case "black":return "000000";
   case "blue":return "0064ff";
   case "brown":return "a52a2a";
   case "cyan":return "00ffff";
   case "darkblue":return "0000a0";
   case "darkcyan":return "008b8b";
   case "darkgray":case "darkgrey":return "444444";
   case "darkgreen":return "006400";
   case "darkmagenta":return "8b008b";
   case "darkred":return "8b0000";
   case "darkyellow":case "gold":return "ffd700";
   case "fuchsia":case "magenta":return "ff00ff";
   case "gray":case "grey":return "888888";
   case "green":return "008000";
   case "lightblue":return "add8e6";
   case "lightcyan":return "e0ffff";
   case "lightgray":case "lightgrey":return "cccccc";
   case "lightgreen":return "90ee90";
   case "lightyellow":return "ffffe0";
   case "lime":return "00ff00";
   case "limegreen":return "32cd32";
   case "maroon":return "800000";
   case "navy":return "000080";
   case "olive":return "808000";
   case "orange":return "ffa500";
   case "purple":return "800080";
   case "red":return "ee1010";
   case "silver":return "c0c0c0";
   case "teal":return "008080";
   case "white":return "ffffff";
   case "yellow":return "ffff00";
   default:return null;
  }
 }

 private void trackSegment(Element multi,List<Location> points){
  for(Location point:points){
   if(!point.dated()||Double.isNaN(point.alt)||points.size()<2){
    geometry(multi,points.size()==1?"Point":"LineString",points,false);
    return;
   }
  }
  Document doc=multi.getOwnerDocument();
  Element track=doc.createElementNS(GX,"gx:Track");
  multi.appendChild(track);
  for(Location point:points){
   Element when=doc.createElementNS(ObjectExchange.KML,"when");
   when.setTextContent(time.format(new Date(point.date)));
   track.appendChild(when);
  }
  for(Location point:points){
   Element coordinate=doc.createElementNS(GX,"gx:coord");
   coordinate.setTextContent(point.coordinates().replace(',',' '));
   track.appendChild(coordinate);
  }
 }

 private static void geometry(Element parent,String type,List<Location> points,boolean close){
  StringBuilder values=new StringBuilder();
  for(Location point:points){
   if(values.length()>0)values.append(' ');
   values.append(point.coordinates());
  }
  String first=points.get(0).coordinates();
  if(close&&!first.equals(points.get(points.size()-1).coordinates()))values.append(' ').append(first);
  ObjectExchange.add(ObjectExchange.add(parent,type,null),"coordinates",values.toString());
 }

 private void visit(int offset)throws IOException{
  require(offsets.size()<MAX_ENTRIES&&offsets.add(offset),"Повторяющийся или слишком большой индекс");
 }

 private int address(long offset)throws IOException{
  require(offset>=48&&offset<archive.length,"Адрес вне архива");
  return (int)offset;
 }

 private ByteBuffer at(int offset)throws IOException{
  return slice(offset,archive.length-offset);
 }

 private ByteBuffer slice(int offset,int size)throws IOException{
  require(offset>=0&&size>=0&&offset<=archive.length-size,"Границы записи выходят за файл");
  return ByteBuffer.wrap(archive,offset,size).slice();
 }

 private static int count(ByteBuffer in,int limit)throws IOException{
  int value=in.getInt();
  require(value>=0&&value<=limit,"Недопустимое количество элементов");
  return value;
 }

 private static void skip(ByteBuffer in,int length)throws IOException{
  require(length>=0&&length<=in.remaining(),"Недостаточно данных в записи");
  in.position(in.position()+length);
 }

 private static void require(boolean valid,String message)throws IOException{
  if(!valid)throw invalid(message);
 }

 private static IOException invalid(String message){return new IOException("LDK: "+message);}
}
