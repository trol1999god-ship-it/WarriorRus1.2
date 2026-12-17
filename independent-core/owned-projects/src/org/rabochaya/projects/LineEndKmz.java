package org.rabochaya.projects;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Portable KML Point placemarks and local PNGs for decorated line ends. */
public final class LineEndKmz {
 private static final String DIRECTORY="rk-line-ends/",MARKER="rk_generated_line_tip_v1";
 private static final int PNG_SIZE=48;

 public static KmlProject prepare(KmlProject original)throws IOException{
  if(decorated(original).isEmpty())return original;
  KmlProject copy=copy(original);
  String directory=entryDirectory(copy);
  KmlComponentStyle.Resolver style=new KmlComponentStyle.Resolver(copy.root().getOwnerDocument());
  Map<String,String> icons=new HashMap<>();
  for(KmlProject.Feature route:decorated(copy)){
   Map<String,String> properties=ObjectExchange.data(route.element);
   KmlComponentStyle line=style.resolve(route.element);
   int color=line.line==null?KmlComponentStyle.DEFAULT_COLOR:line.line;
   if((color>>>24)==0||line.width!=null&&line.width<=0)continue;
   orderRouteHeading(route.element);
   Element parent=(Element)route.element.getParentNode();
   if("kml".equals(ObjectExchange.tag(parent))){
    Element document=ObjectExchange.add(parent,"Document",null);
    document.appendChild(route.element);
    parent=document;
   }
   String id=route.element.getAttribute("id");
   if(id.isEmpty()){
    id="rk_"+UUID.randomUUID();
    route.element.setAttribute("id",id);
   }
   List<List<double[]>> parts=LineEnds.parts(route.shapes);
   for(boolean start:new boolean[]{true,false}){
    LineEnds.Symbol symbol=LineEnds.read(properties,start);
    if(symbol==LineEnds.Symbol.NONE)continue;
    LineEnds.Tip tip=LineEnds.at(parts,start);
    if(tip==null)continue;
    String href=addIcon(copy,directory,icons,symbol,tip.angle,color);
    Element marker=ObjectExchange.add(parent,"Placemark",null);
    String visibility=ObjectExchange.text(route.element,"visibility");
    if(!visibility.isEmpty())ObjectExchange.add(marker,"visibility",visibility);
    Element iconStyle=ObjectExchange.add(ObjectExchange.add(marker,"Style",null),"IconStyle",null);
    ObjectExchange.add(iconStyle,"scale","0.8");
    ObjectExchange.add(ObjectExchange.add(iconStyle,"Icon",null),"href",href);
    Element hotspot=ObjectExchange.add(iconStyle,"hotSpot",null);
    hotspot.setAttribute("x","0.5");
    hotspot.setAttribute("y","0.5");
    hotspot.setAttribute("xunits","fraction");
    hotspot.setAttribute("yunits","fraction");
    ObjectExchange.data(marker,MARKER,(start?"start:":"end:")+id);
    ObjectExchange.add(ObjectExchange.add(marker,"Point",null),"coordinates",tip.kmlCoordinates());
   }
  }
  long bytes=copy.xml().length;
  for(byte[] asset:copy.assets.values())bytes+=asset.length;
  if(bytes>32L*1024*1024)throw new IOException("Вложения и значки превышают допустимый размер KMZ");
  return copy;
 }

 public static KmlProject restore(KmlProject project)throws IOException{
  // Most archives have no portable marks.
  String directory=entryDirectory(project);
  boolean generated=false;
  for(String name:project.assets.keySet())if(name.startsWith(directory+DIRECTORY)){generated=true;break;}
  if(!generated)return project;
  // Peel off the exchange placemarks before applying the ordinary feature count limit.
  NodeList all=project.root().getOwnerDocument().getElementsByTagNameNS("*","Placemark");
  Map<String,Element> routes=new HashMap<>();
  List<Element> markers=new ArrayList<>();
  for(int index=0;index<all.getLength();index++){
   Element element=(Element)all.item(index);
   Map<String,String> values=ObjectExchange.data(element);
   if(values.containsKey(MARKER))markers.add(element);
   if(LineEnds.read(values,true)!=LineEnds.Symbol.NONE||LineEnds.read(values,false)!=LineEnds.Symbol.NONE)
    routes.put(element.getAttribute("id"),element);
  }
  Set<String> removableIcons=new HashSet<>();
  for(Element marker:markers){
   String link=ObjectExchange.data(marker).get(MARKER);
   if(link==null||ObjectExchange.child(marker,"name")!=null)continue;
   boolean start=link.startsWith("start:");
   if(!start&&!link.startsWith("end:"))continue;
   Element route=routes.get(link.substring(start?6:4));
   if(route==null||route.getParentNode()!=marker.getParentNode()
      ||LineEnds.read(ObjectExchange.data(route),start)==LineEnds.Symbol.NONE)continue;
   List<KmlProject.Geometry> shapes=new ArrayList<>();
   project.geometry(route,shapes);
   if(!RouteStroke.appliesTo(shapes))continue;
   LineEnds.Tip tip=LineEnds.at(LineEnds.parts(shapes),start);
   Element point=ObjectExchange.child(marker,"Point");
   if(tip==null||point==null||!tip.kmlCoordinates().equals(ObjectExchange.text(point,"coordinates")))continue;
   String href=iconHref(marker);
   if(!href.startsWith(DIRECTORY)||!href.endsWith(".png")||!project.assets.containsKey(directory+href))continue;
   marker.getParentNode().removeChild(marker);
   removableIcons.add(directory+href);
  }
  if(removableIcons.isEmpty())return project;
  NodeList hrefs=project.root().getOwnerDocument().getElementsByTagNameNS("*","href");
  for(int i=0;i<hrefs.getLength();i++){
   String href=hrefs.item(i).getTextContent().trim();
   while(href.startsWith("./"))href=href.substring(2);
   removableIcons.remove(directory+href);
  }
  KmlProject restored=copy(project);
  for(String path:removableIcons)restored.assets.remove(path);
  return restored;
 }

 private static String iconHref(Element marker){
  Element style=ObjectExchange.child(marker,"Style");
  Element iconStyle=style==null?null:ObjectExchange.child(style,"IconStyle");
  Element icon=iconStyle==null?null:ObjectExchange.child(iconStyle,"Icon");
  return icon==null?"":ObjectExchange.text(icon,"href");
 }

 private static void orderRouteHeading(Element route){
  // Some saved projects append name or description after their geometry.
  Element name=ObjectExchange.child(route,"name");
  if(name!=null&&route.getFirstChild()!=name)route.insertBefore(name,route.getFirstChild());
  Element description=ObjectExchange.child(route,"description");
  if(description==null)return;
  for(Element child:ObjectExchange.children(route,null)){
   switch(ObjectExchange.tag(child)){
    case "name": case "visibility": case "open": case "author": case "link": case "address":
    case "AddressDetails": case "phoneNumber": case "Snippet": case "description": break;
    default: route.insertBefore(description,child);return;
   }
  }
 }

 private static List<KmlProject.Feature> decorated(KmlProject project)throws IOException{
  List<KmlProject.Feature> result=new ArrayList<>();
  for(KmlProject.Feature route:project.features(false)){
   if(!RouteStroke.appliesTo(route.shapes))continue;
   Map<String,String> properties=ObjectExchange.data(route.element);
   if(LineEnds.read(properties,true)!=LineEnds.Symbol.NONE||LineEnds.read(properties,false)!=LineEnds.Symbol.NONE)
    result.add(route);
  }
  return result;
 }

 private static KmlProject copy(KmlProject project)throws IOException{
  KmlProject copy=KmlProject.parse(project.xml());
  copy.entry=project.entry;
  copy.assets.putAll(project.assets);
  return copy;
 }

 private static String entryDirectory(KmlProject project){
  return project.entry.substring(0,project.entry.lastIndexOf('/')+1);
 }

 private static String addIcon(KmlProject project,String directory,Map<String,String> icons,
                               LineEnds.Symbol symbol,float angle,int color)throws IOException{
  int heading=symbol.directional()?Math.round(angle):0;
  String key=symbol.code+"_"+Integer.toHexString(color)+"_"+heading;
  String href=icons.get(key);
  if(href!=null)return href;
  Bitmap image=Bitmap.createBitmap(PNG_SIZE,PNG_SIZE,Bitmap.Config.ARGB_8888);
  byte[] png;
  try{
   // Rotate the PNG itself so readers that ignore IconStyle heading still point along the route.
   symbol.draw(new Canvas(image),new Paint(Paint.ANTI_ALIAS_FLAG),PNG_SIZE/2f,PNG_SIZE/2f,heading,36,color);
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   if(!image.compress(Bitmap.CompressFormat.PNG,100,bytes))throw new IOException("Не удалось создать значок линии");
   png=bytes.toByteArray();
  }finally{image.recycle();}
  href=DIRECTORY+key+".png";
  for(int suffix=2;project.assets.containsKey(directory+href)&&!Arrays.equals(project.assets.get(directory+href),png);suffix++)
   href=DIRECTORY+key+"_"+suffix+".png";
  if(!project.assets.containsKey(directory+href)&&project.assets.size()>=255)
   throw new IOException("Слишком много вложений KMZ для значков линии");
  project.assets.put(directory+href,png);
  icons.put(key,href);
  return href;
 }

 private LineEndKmz(){}
}
