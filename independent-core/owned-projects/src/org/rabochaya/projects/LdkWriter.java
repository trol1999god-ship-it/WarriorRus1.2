package org.rabochaya.projects;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/** Serializes the LDK v1 landmark layouts supported by the local reader. */
final class LdkWriter {
 private static final int MAGIC=0x4c444b3a,NODE=0x15555,INDEX=0x25555,DATA=0x105555;
 private static final int HEADER=48,MAX_BYTES=4*1024*1024;
 private final ByteBuffer archive=ByteBuffer.allocate(MAX_BYTES);
 private final KmlComponentStyle.Resolver styles;
 private final boolean withFiles;
 private final Set<Element> branches=Collections.newSetFromMap(new IdentityHashMap<>());
 private final Random random=new Random();
 private final Set<Integer> ids=new HashSet<>();
 private int locations,blocks;

 private LdkWriter(Element root,Set<Element> selection,boolean withFiles){
  this.withFiles=withFiles;
  styles=new KmlComponentStyle.Resolver(root.getOwnerDocument());
  for(Element feature:selection)for(Node node=feature;node instanceof Element;node=node.getParentNode()){
   branches.add((Element)node);
   if(node==root)break;
  }
 }

 static byte[] write(Element root,Set<Element> selection)throws IOException{
  return write(root,selection,false);
 }

 static byte[] write(KmlProject snapshot)throws IOException{
  Element root=snapshot.root();
  Set<Element> selected=Collections.newSetFromMap(new IdentityHashMap<>());
  selected.addAll(ObjectExchange.features(root));
  boolean withFiles=!snapshot.assets.isEmpty();
  byte[] nativeLdk=write(root,selected,withFiles);
  if(!withFiles)return nativeLdk;
  ByteArrayOutputStream kmz=new ByteArrayOutputStream();
  KmzArchive.write(snapshot,snapshot.xml(),kmz);
  return LdkMedia.embed(nativeLdk,kmz.toByteArray());
 }

 private static byte[] write(Element root,Set<Element> selection,boolean withFiles)throws IOException{
  if(selection.isEmpty())throw new IOException("Нет меток для сохранения");
  LdkWriter writer=new LdkWriter(root,selection,withFiles);
  writer.archive.putInt(MAGIC).putInt(1).putLong(HEADER);
  writer.archive.position(HEADER);
  writer.node(root,0);
  return Arrays.copyOf(writer.archive.array(),writer.archive.position());
 }

 private void node(Element folder,int depth)throws IOException{
  countBlock();
  if(depth>32)throw new IOException("Слишком много уровней вложенности LDK");
  List<Element> children=new ArrayList<>(), files=new ArrayList<>();
  for(Element child:ObjectExchange.children(folder,null)){
   if(!branches.contains(child))continue;
   switch(ObjectExchange.tag(child)){
    case "Folder":case "Document":
     (pointSet(child)?files:children).add(child);
     break;
    case "Placemark":files.add(child);break;
    default:throw unsupported(child,"тип объекта");
   }
  }
  int node=archive.position(),capacity=Math.max(1,children.size()+files.size());
  reserve(48+12*capacity);
  archive.putInt(NODE).putInt(0).putLong(0).putLong(node+24L)
    .putInt(INDEX).putInt(capacity).putInt(children.size()).putInt(files.size()).putLong(0);
  int entries=archive.position();
  archive.position(entries+capacity*12);
  if(depth>0)archive.putLong(node+8,record(data(out->properties(out,properties(folder,null)))));
  for(int i=0;i<children.size();i++){
   int cell=entries+i*12;
   archive.putLong(cell,archive.position()).putInt(cell+8,id());
   node(children.get(i),depth+1);
  }
  for(int i=0;i<files.size();i++){
   int cell=entries+(capacity-1-i)*12;
   archive.putLong(cell,record(landmark(files.get(i)))).putInt(cell+8,id());
  }
 }

 private int record(byte[] data)throws IOException{
  countBlock();
  int position=archive.position();
  reserve(32+data.length);
  archive.putInt(DATA).putInt(0).putLong(data.length).putLong(data.length).putLong(0).put(data);
  return position;
 }

 private byte[] landmark(Element feature)throws IOException{
  if(pointSet(feature)){
   List<Element> members=new ArrayList<>();
   for(Element member:ObjectExchange.children(feature,null)){
    if(!branches.contains(member))continue;
    if(!"Placemark".equals(ObjectExchange.tag(member)))throw unsupported(feature,"вложенная папка в наборе точек");
    members.add(member);
   }
   if(members.isEmpty())throw unsupported(feature,"пустой набор точек");
   double[] first=point(members.get(0));
   Map<String,Object> technical=locationHeader(first);
   technical.put("sze",(long)members.size());
   Date created=creation(feature);
   if(created!=null)technical.put("dte",created.getTime());
   return landmark('f',11,technical,properties(feature,null),out->{
    out.writeInt(members.size());
    for(Element member:members){
     metadata(out,properties(member,"Point"));
     position(out,point(member),creation(member));
    }
   });
  }
  List<Element> geometries=ObjectExchange.geometries(feature,true);
  if(geometries.size()!=1)throw unsupported(feature,"несколько отдельных геометрий");
  Element geometry=geometries.get(0);
  switch(ObjectExchange.tag(geometry)){
   case "Point":
    return landmark('e',10,null,properties(feature,"Point"),out->position(out,point(feature),creation(feature)));
   case "LineString":{
    List<double[]> points=ObjectExchange.positions(geometry);
    if(points.size()<2)throw unsupported(feature,"меньше двух вершин линии");
    if("trk".equals(ObjectExchange.data(feature).get(ObjectExchange.KIND)))return track(feature,geometry);
    Map<String,Object> technical=locationHeader(points.get(0));
    technical.put("sze",(long)points.size());
    return landmark('g',12,technical,properties(feature,"LineString"),out->{
     out.writeInt(points.size());
     for(int i=0;i<points.size();i++){
      metadata(out,numberedProperties(feature,"ldk.route."+i+"."));
      position(out,points.get(i),null);
     }
    });
   }
   case "Track":case "MultiTrack":case "MultiGeometry":
    return track(feature,geometry);
   case "Polygon":{
    List<Element> outer=ObjectExchange.children(geometry,"outerBoundaryIs");
    if(outer.size()!=1||!ObjectExchange.children(geometry,"innerBoundaryIs").isEmpty())
     throw unsupported(feature,"вложенные контуры области");
    Element ring=ObjectExchange.child(outer.get(0),"LinearRing");
    if(ring==null)throw unsupported(feature,"контур области отсутствует");
    List<double[]> points=ObjectExchange.positions(ring);
    if(points.size()>3&&Arrays.equals(points.get(0),points.get(points.size()-1)))points.remove(points.size()-1);
    if(points.size()<3)throw unsupported(feature,"меньше трёх вершин области");
    return landmark('i',13,locationHeader(points.get(0)),properties(feature,"Polygon"),out->{
     out.writeInt(1);out.writeInt(-1);out.writeInt(points.size());
     for(double[] point:points)position(out,point,null);
     out.writeInt(0);
    });
   }
   default:throw unsupported(feature,"тип геометрии");
  }
 }

 private byte[] track(Element feature,Element geometry)throws IOException{
  List<Element> segments="MultiGeometry".equals(ObjectExchange.tag(geometry))||
    "MultiTrack".equals(ObjectExchange.tag(geometry))?ObjectExchange.geometries(geometry,true):
    Collections.singletonList(geometry);
  if(segments.isEmpty())throw unsupported(feature,"пустой трек");
  List<List<double[]>> points=new ArrayList<>();
  List<List<Date>> times=new ArrayList<>();
  for(Element segment:segments){
   String type=ObjectExchange.tag(segment);
   if("LineString".equals(type)||"Point".equals(type)){
    points.add(ObjectExchange.positions(segment));times.add(Collections.emptyList());
   }else if("Track".equals(type)){
    List<Element> coords=ObjectExchange.children(segment,"coord"),when=ObjectExchange.children(segment,"when");
    if(coords.isEmpty()||coords.size()!=when.size())throw unsupported(feature,"время трека");
    List<double[]> track=new ArrayList<>();
    List<Date> dates=new ArrayList<>();
    for(int i=0;i<coords.size();i++){
     String[] parts=coords.get(i).getTextContent().trim().split("\\s+");
     if(parts.length!=3)throw unsupported(feature,"высота трека");
     track.add(new double[]{Coordinates.number(parts[0]),Coordinates.number(parts[1]),Coordinates.number(parts[2])});
     Date date=KmlTimeFilter.instant(when.get(i).getTextContent());
     if(date==null||date.getTime()<0)throw unsupported(feature,"время трека");
     dates.add(date);
    }
    points.add(track);times.add(dates);
   }else throw unsupported(feature,"составная геометрия трека");
  }
  return landmark('h',14,locationHeader(points.get(0).get(0)),properties(feature,"LineString"),out->{
   out.writeInt(0);
   out.writeInt(points.size());
   for(int i=0;i<points.size();i++){
    metadata(out,numberedProperties(feature,"ldk.segment."+i+"."));
    List<double[]> segment=points.get(i);
    List<Date> when=times.get(i);
    out.writeInt(segment.size());
    for(int j=0;j<segment.size();j++)position(out,segment.get(j),when.isEmpty()?null:when.get(j));
   }
  });
 }

 private byte[] landmark(int kind,int family,Map<String,Object> technical,Map<String,Object> user,Write body)
   throws IOException{
  byte[] header=data(out->{if(technical!=null)metadata(out,technical);metadata(out,user);});
  return data(out->{
   out.writeByte(kind);out.writeInt(0x50500001|(family<<8));out.writeInt(technical==null?0:header.length);
   out.write(header);body.write(out);
  });
 }

 private static boolean pointSet(Element feature){return "1".equals(ObjectExchange.data(feature).get(CenterMark.POINT_SET));}

 private static double[] point(Element feature)throws IOException{
  List<Element> shapes=ObjectExchange.geometries(feature);
  if(shapes.size()!=1||!"Point".equals(ObjectExchange.tag(shapes.get(0))))throw unsupported(feature,"ожидалась точка");
  List<double[]> coordinates=ObjectExchange.positions(shapes.get(0));
  if(coordinates.size()!=1)throw unsupported(feature,"ожидалась одна координата");
  return coordinates.get(0);
 }

 private Map<String,Object> properties(Element feature,String kind)throws IOException{
  Map<String,String> ext=ObjectExchange.data(feature);
  for(String key:ext.keySet()){
   if(!withFiles&&MediaLinks.isItemId(key))
    throw unsupported(feature,"недоступно содержимое вложения");
   if("ldk.picture".equals(key)||"ldk.audio".equals(key))
    throw unsupported(feature,"внешние вложения исходного LDK недоступны");
  }
  KmlComponentStyle style=styles.resolve(feature);
  String href=style.symbol.get("href");
  if(!withFiles&&href!=null&&!href.isEmpty())throw unsupported(feature,"файл значка недоступен");
  Map<String,Object> fields=new LinkedHashMap<>();
  String label=ObjectExchange.text(feature,"name");
  String description=ObjectExchange.text(feature,"description");
  if(description.matches("(?is).*<[^>]*\\b(?:href|src)\\s*=.*")){
   if(!withFiles)throw unsupported(feature,"ссылки в описании, доступен экспорт KMZ");
   description=ObjectExchange.description(feature);
   if(description.matches("(?is).*<[^>]*\\b(?:href|src)\\s*=.*"))
    description=description.replaceAll("(?is)<[^>]*>","");
  }
  if(!label.isEmpty())fields.put("name",label);
  if(!description.isEmpty())fields.put("comment",description);
  for(String key:new String[]{"icon","style:wpt","activity","dashes","creator_orig"}){
   String value=ext.get("ldk."+key);
   if(value!=null)fields.put(key,value);
  }
  Integer color="Point".equals(kind)?style.icon:"LineString".equals(kind)?style.line:
    "Polygon".equals(kind)?style.polygon:null;
  if(color!=null)fields.put("color",String.format(Locale.ROOT,"#%08x",color));
  return fields;
 }

 private static Map<String,Object> numberedProperties(Element feature,String prefix){
  Map<String,Object> properties=new LinkedHashMap<>();
  for(Map.Entry<String,String> item:ObjectExchange.data(feature).entrySet())
   if(item.getKey().startsWith(prefix))properties.put(item.getKey().substring(prefix.length()),item.getValue());
  return properties;
 }

 private static Map<String,Object> locationHeader(double[] point){
  Map<String,Object> fields=new LinkedHashMap<>();
  fields.put("lon",Math.round(point[0]*1e7));
  fields.put("lat",Math.round(point[1]*1e7));
  return fields;
 }

 private static Date creation(Element point){
  String text=ObjectExchange.data(point).get("createdAt");
  Date date=text==null?null:KmlTimeFilter.instant(text.replaceFirst("([+-]\\d{2})(\\d{2})$","$1:$2"));
  return date==null?KmlTimeFilter.read(point).instant():date;
 }

 private void position(DataOutputStream out,double[] point,Date time)throws IOException{
  if(++locations>100000)throw new IOException("Слишком много координат LDK");
  if(!(Math.abs(point[0])<=180&&Math.abs(point[1])<=90))
   throw new IOException("Координата вне диапазона LDK");
  long altitude=point.length<3?Integer.MIN_VALUE:Math.round(point[2]*1000);
  boolean haveHeight=point.length>2;
  if(haveHeight&&(Double.isNaN(point[2])||altitude<=Integer.MIN_VALUE||altitude>Integer.MAX_VALUE))
   throw new IOException("Высота вне диапазона LDK");
  if(time!=null&&(time.getTime()<0||time.getTime()>=253402300800000L))
   throw new IOException("Дата вне диапазона LDK");
  out.writeInt(8+(haveHeight?5:0)+(time==null?0:9));
  out.writeInt((int)Math.round(point[0]*1e7));out.writeInt((int)Math.round(point[1]*1e7));
  if(haveHeight){out.writeByte('e');out.writeInt((int)altitude);}
  if(time!=null){out.writeByte('t');out.writeLong(time.getTime());}
 }

 private static void metadata(DataOutputStream out,Map<String,Object> fields)throws IOException{
  properties(out,fields);out.writeInt(fields.size());out.writeInt(-1);
 }

 private static void properties(DataOutputStream out,Map<String,Object> fields)throws IOException{
  if(fields.size()>500)throw new IOException("Слишком много свойств LDK");
  out.writeInt(fields.size());
  for(Map.Entry<String,Object> item:fields.entrySet()){
   string(out,item.getKey(),1000);
   Object value=item.getValue();
   if(value instanceof Long){out.writeInt(-2);out.writeLong((Long)value);}
   else string(out,(String)value,100000);
  }
 }

 private static void string(DataOutputStream out,String value,int limit)throws IOException{
  byte[] bytes=value.getBytes(StandardCharsets.UTF_8);
  if(bytes.length>limit)throw new IOException("Слишком длинное свойство LDK");
  out.writeInt(bytes.length);out.write(bytes);
 }

 private interface Write{void write(DataOutputStream out)throws IOException;}
 private byte[] data(Write writer)throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(DataOutputStream out=new DataOutputStream(bytes)){writer.write(out);}
  if(bytes.size()>MAX_BYTES)throw new IOException("Запись LDK превышает 4 МиБ");
  return bytes.toByteArray();
 }

 private void reserve(int bytes)throws IOException{
  if(archive.remaining()<bytes)throw new IOException("Файл LDK превышает 4 МиБ");
 }

 private void countBlock()throws IOException{
  if(++blocks>10000)throw new IOException("Слишком много блоков LDK");
 }

 private int id(){
  int candidate;
  do{candidate=random.nextInt(Integer.MAX_VALUE-1)+1;}while(!ids.add(candidate));
  return candidate;
 }

 private static IOException unsupported(Element feature,String item){
  return new IOException(ObjectTree.displayName(feature)+" — LDK: "+item);
 }
}
