package org.rabochaya.maptests;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Arrays;

final class RouteStrokeChecks {
 private final MapAndroidChecks qa;
 RouteStrokeChecks(MapAndroidChecks qa){this.qa=qa;}

 void run()throws Exception{
  Context context=qa.getTargetContext();
  Object store=qa.storeClass.getConstructor(Context.class).newInstance(context);
  long id=-1;
  final String coordinates="-2,0,10 2,0,20";
  String fixture="<kml><Document><Placemark id='qa_stroke'><name>QA_ROUTE_STYLE</name>"
   +"<Style><LineStyle><color>ffff0000</color><width>5</width></LineStyle></Style>"
   +"<LineString><coordinates>"+coordinates+"</coordinates></LineString></Placemark></Document></kml>";
  try{
   Object project=qa.codec.getMethod("parse",byte[].class).invoke(null,(Object)fixture.getBytes("UTF-8"));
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
  Object map=qa.map();
  Class<?> areaType=map.getClass().getClassLoader().loadClass("org.rabochaya.projects.SnapshotArea");
  Constructor<?> bounds=areaType.getDeclaredConstructor(double.class,double.class,double.class,double.class,int.class);
  bounds.setAccessible(true);
  Object area=bounds.newInstance(-1.0,-.2,1.0,.2,7);
  Method overlays=map.getClass().getDeclaredMethod("snapshotOverlays",Canvas.class,areaType,boolean.class,boolean.class);
  overlays.setAccessible(true);
  Bitmap bitmap=Bitmap.createBitmap(183,37,Bitmap.Config.ARGB_8888);
  try{
   qa.runOnMainSync(()->{
    try{overlays.invoke(map,new Canvas(bitmap),area,true,false);}
    catch(ReflectiveOperationException e){throw new AssertionError(e);}
   });
   int red=0,blue=0;
   for(int x=20;x<160;x++){
    int color=bitmap.getPixel(x,18);
    if(color==Color.RED)red++;
    else if(color==Color.BLUE)blue++;
   }
   qa.check(red>30&&blue>30,"snapshot overlays contain both alternating route colors");
  }finally{bitmap.recycle();}
 }
}
