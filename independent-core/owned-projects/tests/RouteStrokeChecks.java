package org.rabochaya.maptests;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

final class RouteStrokeChecks {
 private final MapAndroidChecks qa;
 RouteStrokeChecks(MapAndroidChecks qa){this.qa=qa;}

 void run()throws Exception{
  Context context=qa.getTargetContext();
  Object store=qa.storeClass.getConstructor(Context.class).newInstance(context);
  long id=-1;
  final String coordinates="-2,0,10 2,0,20";
  String fixture="<kml xmlns='http://www.opengis.net/kml/2.2'><Document><Placemark id='qa_stroke'><name>QA_ROUTE_STYLE</name>"
   +"<Style><LineStyle><color>ffff0000</color><width>5</width></LineStyle></Style>"
   +"<LineString><coordinates>"+coordinates+"</coordinates></LineString></Placemark></Document></kml>";
  try{
   Object project=qa.codec.getMethod("parse",byte[].class).invoke(null,(Object)fixture.getBytes("UTF-8"));
   qa.assets(project).put("local/attachment.bin",new byte[]{34,56});
   id=(Long)qa.call(store,"insert",new Class[]{qa.codec,String.class},project,"QA_ROUTE_STYLE_PROJECT");
   byte[] original=xml(store,id);
   new MapLayersChecks(qa).main(id);
   qa.setViewport(.5,.5,7);
   qa.clickDescription("Метки");qa.click("Метки на экране");
   openProperties();
   openSamples();
   qa.runOnMainSync(()->{
    ListView samples=findList(qa.activeDialogRoot());
    qa.check(samples!=null&&samples.getAdapter().getCount()==25,"all 25 line samples are available");
   });
   qa.mapEvidence("route-style-picker","after","Стиль","25 image-only line strokes in recorded order");
   qa.clickDescription("Образец линии 2");
   qa.waitText("Изменить свойства");
   qa.check(qa.findDescription(qa.getUiAutomation().getRootInActiveWindow(),"Цвет промежутков штриха")==null,"arrows have no dash gap swatch");
   qa.clickDescription("Стиль линии");
   qa.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
   qa.waitText("Изменить свойства");
   qa.click("Отмена");
   qa.waitText("QA_ROUTE_STYLE");
   qa.check(Arrays.equals(original,xml(store,id)),"back from the chooser and cancelling the form leave the exact project bytes");

   openProperties();
   openSamples();
   qa.clickDescription("Образец линии 6");
   qa.clickDescription("Цвет промежутков штриха");
   qa.click("Отмена");
   qa.waitText("Изменить свойства");
   qa.click("OK");
   qa.waitText("QA_ROUTE_STYLE");
   String dashed=new String(xml(store,id),"UTF-8");
   qa.check(dashed.contains("name=\"dashes\"><value>11</value>"),"cancelling the color picker retains unpainted gaps");

   openProperties();
   qa.clickDescription("Цвет промежутков штриха");
   qa.clickDescription("Красный");
   qa.waitText("Изменить свойства");
   qa.check(dashed.equals(new String(xml(store,id),"UTF-8")),"confirming a color only updates the draft");
   qa.mapEvidence("route-style-properties","after","Изменить свойства","pattern preview with its separate gap colour control");
   qa.click("OK");
   qa.waitText("QA_ROUTE_STYLE");
   String saved=new String(xml(store,id),"UTF-8");
   qa.check(saved.contains("name=\"dashes\"><value>11|#FF0000</value>"),"chosen dash and color persisted");
   qa.check(saved.contains(coordinates)&&saved.contains("ffff0000"),"style edit preserves coordinates, heights and the primary color");
   qa.clickDescription("Закрыть панель меток");
   qa.waitForIdleSync();
   assertSnapshotPattern();
   qa.mapEvidence("route-style-map","after","Карта","saved route in its original viewport");

   qa.clickDescription("Метки");qa.click("Метки на экране");
   openProperties();
   qa.clickDescription("Цвет промежутков штриха");
   qa.click("Сбросить");qa.click("OK");
   qa.waitText("QA_ROUTE_STYLE");
   qa.check(new String(xml(store,id),"UTF-8").contains("name=\"dashes\"><value>11</value>"),
    "reset clears the gap color while keeping the dash pattern");
   verifyLineEnds(store,id,coordinates);
  }finally{
   if(qa.activity!=null){Activity owner=qa.activity;qa.runOnMainSync(owner::finish);}
   if(id>0){
    qa.call(store,"remove",new Class[]{long.class},id);
    qa.staticCall("LocalMapActivity","cleanupDeletedProject",new Class[]{Context.class,long.class},context,id);
   }
   qa.call(store,"close",new Class[]{});
  }
 }

 private byte[] xml(Object store,long id)throws Exception{
  return (byte[])qa.call(qa.call(store,"load",new Class[]{long.class},id),"xml",new Class[]{});
 }

 private void openProperties()throws Exception{
  qa.click("QA_ROUTE_STYLE");qa.click("Изменить свойства");qa.waitText("Изменить свойства");
 }

 private void openSamples()throws Exception{
  qa.click("Ещё…");qa.click("Стиль");qa.waitText("Стиль");
 }

 private void verifyLineEnds(Object store,long id,String coordinates)throws Exception{
  byte[] before=xml(store,id);
  openProperties();
  chooseEnd("Начало линии","Круг");
  chooseEnd("Конец линии","Стрелка");
  qa.click("Отмена");
  qa.waitText("QA_ROUTE_STYLE");
  qa.check(Arrays.equals(before,xml(store,id)),"cancelling line ends retains the original project");

  openProperties();
  chooseEnd("Начало линии","Круг");
  chooseEnd("Конец линии","Стрелка");
  qa.mapEvidence("route-endpoints-properties","after","Изменить свойства","independent start and end symbols");
  qa.click("OK");
  qa.waitText("QA_ROUTE_STYLE");
  byte[] saved=xml(store,id);
  String metadata=new String(saved,"UTF-8");
  qa.check(metadata.contains("name=\"rk_line_start\"><value>dot</value>")
    &&metadata.contains("name=\"rk_line_end\"><value>arrow</value>"),"both independent symbols persisted");
  qa.clickDescription("Закрыть панель меток");
  qa.setViewport(.5,.5,6);
  qa.mapEvidence("route-endpoints-map","after","Карта","circle and arrow anchored to the two endpoints");
  assertSnapshotEnds();

  byte[] archive=kmz(store,id);
  Map<String,byte[]> entries=unzip(archive);
  DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();
  factory.setNamespaceAware(true);
  Element root=factory.newDocumentBuilder().parse(new ByteArrayInputStream(entries.get("doc.kml"))).getDocumentElement();
  NodeList points=root.getElementsByTagNameNS("*","Point");
  NodeList icons=root.getElementsByTagNameNS("*","href");
  qa.check(points.getLength()==2&&icons.getLength()==2,"exchange uses two standard Point and Icon elements");
  Node route=root.getElementsByTagNameNS("*","Placemark").item(0);
  Node description=((Element)route).getElementsByTagNameNS("*","description").item(0);
  Node style=((Element)route).getElementsByTagNameNS("*","Style").item(0);
  Node next=description==null?null:description.getNextSibling();
  while(next!=null&&next.getNodeType()!=Node.ELEMENT_NODE)next=next.getNextSibling();
  qa.check(style!=null&&next==style,
    "export places the edited description before the route style and geometry");
  qa.check(root.getElementsByTagNameNS("*","LineString").getLength()==1
    &&root.getElementsByTagNameNS("*","LineString").item(0).getTextContent().equals(coordinates),
    "export leaves one original line with its full coordinates and heights");
  qa.check(points.item(0).getTextContent().equals("-2.0,0.0,10.0")
    &&points.item(1).getTextContent().equals("2.0,0.0,20.0"),"portable points are at the real endpoints");
  for(int index=0;index<icons.getLength();index++){
   byte[] png=entries.get(icons.item(index).getTextContent());
   qa.check(png!=null,"icon href names a file inside the archive");
   Bitmap image=BitmapFactory.decodeByteArray(png,0,png.length);
   qa.check(image!=null&&image.getWidth()==48&&image.getHeight()==48,"icon is a valid PNG");
   image.recycle();
  }
  qa.check(Arrays.equals(saved,xml(store,id)),"KMZ export leaves the source project untouched");
  Object imported=qa.codec.getMethod("read",java.io.InputStream.class,boolean.class)
    .invoke(null,new ByteArrayInputStream(archive),true);
  qa.check(((java.util.List)qa.call(imported,"features",new Class[]{boolean.class},false)).size()==1,
    "reopening the KMZ folds its exchange points back into one editable line");
  String restored=new String((byte[])qa.call(imported,"xml",new Class[]{}),"UTF-8");
  qa.check(restored.contains("rk_line_start")&&restored.contains("rk_line_end")&&qa.assets(imported).size()==1
    &&Arrays.equals(qa.assets(imported).get("local/attachment.bin"),new byte[]{34,56}),
    "reopening keeps endpoint choices and existing attachments and clears generated icons");
  verifyArchiveAtObjectLimit(entries);
  try(FileOutputStream file=new FileOutputStream(new File(qa.getTargetContext().getExternalFilesDir(null),"qa-decorated-route.kmz"))){
   file.write(archive);
  }

  qa.clickDescription("Метки");qa.click("Метки на экране");
  openProperties();
  chooseEnd("Начало линии","Без значка");
  chooseEnd("Конец линии","Без значка");
  qa.click("OK");
  qa.waitText("QA_ROUTE_STYLE");
  qa.check(unzip(kmz(store,id)).keySet().equals(new java.util.HashSet<>(Arrays.asList("doc.kml","local/attachment.bin"))),
    "without endpoint symbols the archive contains only its original entries");
 }

 private void chooseEnd(String title,String symbol)throws Exception{
  qa.clickDescription(title);
  qa.click(symbol);
  qa.waitText("Изменить свойства");
 }

 private byte[] kmz(Object store,long id)throws Exception{
  Object project=qa.call(store,"load",new Class[]{long.class},id);
  ByteArrayOutputStream output=new ByteArrayOutputStream();
  qa.call(project,"kmz",new Class[]{java.io.OutputStream.class},output);
  return output.toByteArray();
 }

 private void verifyArchiveAtObjectLimit(Map<String,byte[]> entries)throws Exception{
  String document=new String(entries.get("doc.kml"),"UTF-8");
  int end=document.lastIndexOf("</Document>");
  StringBuilder combined=new StringBuilder(document.substring(0,end));
  for(int index=1;index<5000;index++)
   combined.append("<Placemark id=\"fixture_").append(index)
     .append("\"><Point><coordinates>10,0</coordinates></Point></Placemark>");
  combined.append(document.substring(end));
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(ZipOutputStream zip=new ZipOutputStream(bytes)){
   for(Map.Entry<String,byte[]> entry:entries.entrySet()){
    zip.putNextEntry(new ZipEntry(entry.getKey()));
    zip.write("doc.kml".equals(entry.getKey())?combined.toString().getBytes("UTF-8"):entry.getValue());
    zip.closeEntry();
   }
  }
  Object imported=qa.codec.getMethod("read",java.io.InputStream.class,boolean.class)
    .invoke(null,new ByteArrayInputStream(bytes.toByteArray()),true);
  qa.check(((java.util.List)qa.call(imported,"features",new Class[]{boolean.class},false)).size()==5000,
    "portable markers do not consume the project's supported feature count");
 }

 private static Map<String,byte[]> unzip(byte[] data)throws Exception{
  Map<String,byte[]> entries=new LinkedHashMap<>();
  try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(data))){
   byte[] buffer=new byte[4096];
   for(ZipEntry entry;(entry=zip.getNextEntry())!=null;){
    ByteArrayOutputStream bytes=new ByteArrayOutputStream();
    for(int count;(count=zip.read(buffer))!=-1;)bytes.write(buffer,0,count);
    entries.put(entry.getName(),bytes.toByteArray());
   }
  }
  return entries;
 }

 private static ListView findList(View view){
  if(view instanceof ListView)return (ListView)view;
  if(view instanceof ViewGroup){
   ViewGroup group=(ViewGroup)view;
   for(int index=0;index<group.getChildCount();index++){
    ListView list=findList(group.getChildAt(index));
    if(list!=null)return list;
   }
  }
  return null;
 }

 private void assertSnapshotPattern()throws Exception{
  Bitmap bitmap=snapshot(-1,-.2,1,.2,7,183,37);
  try{
   int red=0,blue=0;
   for(int x=20;x<160;x++){
    int color=bitmap.getPixel(x,18);
    if(color==Color.RED)red++;
    else if(color==Color.BLUE)blue++;
   }
   qa.check(red>30&&blue>30,"snapshot overlays contain both alternating route colors");
  }finally{bitmap.recycle();}
 }

 private void assertSnapshotEnds()throws Exception{
  Bitmap bitmap=snapshot(-3,-.5,3,.5,6,274,46);
  try{
   int start=0,end=0;
   for(int y=15;y<20;y++){
    for(int x=40;x<51;x++)if(bitmap.getPixel(x,y)==Color.BLUE)start++;
    for(int x=219;x<237;x++)if(bitmap.getPixel(x,y)==Color.BLUE)end++;
   }
   qa.check(start>10&&end>3,"raster snapshot paints both symbols outside the stroke");
  }finally{bitmap.recycle();}
 }

 private Bitmap snapshot(double west,double south,double east,double north,int zoom,int width,int height)throws Exception{
  Object map=qa.map();
  Class<?> areaType=map.getClass().getClassLoader().loadClass("org.rabochaya.projects.SnapshotArea");
  Constructor<?> bounds=areaType.getDeclaredConstructor(double.class,double.class,double.class,double.class,int.class);
  bounds.setAccessible(true);
  Object area=bounds.newInstance(west,south,east,north,zoom);
  Method overlays=map.getClass().getDeclaredMethod("snapshotOverlays",Canvas.class,areaType,boolean.class,boolean.class);
  overlays.setAccessible(true);
  Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
  try {
   qa.runOnMainSync(()->{
    try{overlays.invoke(map,new Canvas(bitmap),area,true,false);}
    catch(ReflectiveOperationException e){throw new AssertionError(e);}
   });
   return bitmap;
  }catch(RuntimeException|Error failure){bitmap.recycle();throw failure;}
 }
}
