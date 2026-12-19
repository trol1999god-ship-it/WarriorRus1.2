package org.rabochaya.projects;
import android.content.Context;import android.system.Os;import android.system.StructStat;import android.system.ErrnoException;import java.io.*;
/** Shared lock for local map replacement/removal. A stale importer cannot replace a newer map. */
public final class LocalRasterStore {
 private LocalRasterStore(){}
 static File mapFile(Context context,long project,String layerKey){
  if(project<=0)throw new IllegalArgumentException("Нужен существующий проект");
  if(layerKey.isEmpty())return new File(context.getFilesDir(),"local_basemap_"+project+".mbtiles");
  if(!layerKey.matches("[a-f0-9-]{36}"))throw new IllegalArgumentException("Некорректный идентификатор карты");
  return new File(context.getFilesDir(),importedPrefix(project)+layerKey+".mbtiles");
 }
 private static String importedPrefix(long project){return "local_overlay_"+project+"_";}
 static synchronized void removeImported(Context context,long project){
  File[] maps=context.getFilesDir().listFiles((dir,name)->name.startsWith(importedPrefix(project))&&name.endsWith(".mbtiles"));
  if(maps!=null)for(File map:maps)remove(map);
 }
 public static synchronized String stamp(File file)throws IOException{try{StructStat s=Os.stat(file.getAbsolutePath());return s.st_dev+":"+s.st_ino+":"+s.st_size+":"+s.st_mtime+":"+s.st_ctime;}catch(ErrnoException e){if(e.errno==android.system.OsConstants.ENOENT)return "absent";throw new IOException("Не удалось проверить локальную карту",e);}}
 public static synchronized void replace(File prepared,File target,String expected)throws IOException{if(!stamp(target).equals(expected))throw new IOException("Локальная карта изменена в другом окне; импорт не применён");if(!prepared.renameTo(target))throw new IOException("Не удалось сохранить карту");}
 public static synchronized boolean remove(File file){return !file.exists()||file.delete();}
 public static synchronized void remove(File file,String expected)throws IOException{if(!stamp(file).equals(expected))throw new IOException("Локальная карта изменена; прежнее подтверждение удаления отменено");if(!remove(file))throw new IOException("Не удалось удалить копию карты");}
}
