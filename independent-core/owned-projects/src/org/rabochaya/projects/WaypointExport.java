package org.rabochaya.projects;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.w3c.dom.Element;

/** Read-only snapshot of a selected waypoint and its local KML dependencies. */
final class WaypointExport {
 private WaypointExport(){}

 static byte[] write(KmlProject source,String key,String revision,String format)throws IOException{
  KmlProject point=ObjectProjectTransfer.extract(source,key,revision);
  Element root=point.root();
  List<KmlProject.Feature> features=point.features(false);
  if(features.size()!=1||!ObjectTree.is(ObjectTree.resolve(root,"0"),"Placemark"))
   throw new IOException("Выбранная точка больше не доступна");
  KmlProject.Feature feature=features.get(0);
  if(feature.shapes.size()!=1||!"Point".equals(feature.shapes.get(0).type))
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
