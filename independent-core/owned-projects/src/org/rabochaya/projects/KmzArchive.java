package org.rabochaya.projects;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class KmzArchive {
 private KmzArchive(){}

 static void write(KmlProject project,byte[] xml,OutputStream destination)throws IOException{
  try(ZipOutputStream archive=new ZipOutputStream(destination)){
   entry(archive,project.entry,xml);
   for(Map.Entry<String,byte[]> file:project.assets.entrySet())entry(archive,file.getKey(),file.getValue());
  }
 }

 private static void entry(ZipOutputStream archive,String path,byte[] content)throws IOException{
  ZipEntry entry=new ZipEntry(KmlProject.safePath(path));
  // Point export must produce the same bytes after Android recreates its destination picker.
  entry.setTime(0);
  archive.putNextEntry(entry);
  archive.write(content);
  archive.closeEntry();
 }
}
