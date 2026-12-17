package org.rabochaya.projects;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Read-only snapshot of a selected waypoint and its local KML dependencies. */
final class WaypointExport {
 private WaypointExport(){}

 static byte[] write(KmlProject source,String key,String revision,String format)throws IOException{
  KmlProject point=ObjectProjectTransfer.extract(source,key,revision);
  List<ObjectTree.Row> rows=ObjectTree.rows(point.root());
  if(rows.size()!=1||!ObjectTree.is(rows.get(0).element,"Placemark"))
   throw new IOException("Выбранная точка больше не доступна");
  // The destination was parsed as an empty document. Its original feature cache
  // is fixed, so inspect the copied element through the shared geometry parser.
  List<KmlProject.Geometry> geometry=new ArrayList<>(1);
  point.geometry(rows.get(0).element,geometry);
  if(geometry.size()!=1||!"Point".equals(geometry.get(0).type))
   throw new IOException("Выбранный объект должен быть отдельной точкой");
  byte[] xml=point.xml();
  if("kml".equals(format)){
   if(!point.assets.isEmpty())throw new IOException("Выберите KMZ, чтобы сохранить значок и вложения точки.");
   return xml;
  }
  if(!"kmz".equals(format))throw new IOException("Неизвестный формат экспорта");
  ByteArrayOutputStream buffer=new ByteArrayOutputStream();
  try(ZipOutputStream archive=new ZipOutputStream(buffer)){
   entry(archive,point.entry,xml);
   for(Map.Entry<String,byte[]> file:point.assets.entrySet())entry(archive,file.getKey(),file.getValue());
  }
  return buffer.toByteArray();
 }

 private static void entry(ZipOutputStream archive,String path,byte[] content)throws IOException{
  ZipEntry entry=new ZipEntry(KmlProject.safePath(path));
  // The same snapshot must pass the digest check after Android recreates the picker.
  entry.setTime(0);
  archive.putNextEntry(entry);
  archive.write(content);
  archive.closeEntry();
 }
}
