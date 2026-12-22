package org.rabochaya.projects;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/** Read-only snapshot of a selected mark and its local KML dependencies. */
final class MarkExport {
 private MarkExport(){}

 static KmlProject selected(KmlProject source,String key,String revision)throws IOException{
  KmlProject mark=ObjectProjectTransfer.extract(source,key,revision);
  List<ObjectTree.Row> rows=ObjectTree.rows(mark.root());
  if(rows.size()!=1||!ObjectTree.is(rows.get(0).element,"Placemark"))
   throw new IOException("Выбранный объект больше не доступен");
  return mark;
 }

 static byte[] write(KmlProject source,String key,String revision,String format)throws IOException{
  KmlProject mark=selected(source,key,revision);
  byte[] xml=mark.xml();
  if("kml".equals(format)){
   if(!mark.assets.isEmpty())throw new IOException("Выберите KMZ, чтобы сохранить значок и вложения метки.");
   return xml;
  }
  if(!"kmz".equals(format))throw new IOException("Неизвестный формат экспорта");
  ByteArrayOutputStream buffer=new ByteArrayOutputStream();
  KmzArchive.write(mark,xml,buffer);
  return buffer.toByteArray();
 }
}
