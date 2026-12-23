package org.rabochaya.projects;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** App-owned files and Android document trees explicitly granted by the owner. */
final class LocalMarksStorage {
 static final String UNSORTED="Несортированные метки";
 static final String IMPORTED="Импортированные метки";
 static final String EXPORTED="Экспортированные метки";
 private static final long LIMIT=32L*1024*1024;
 private static final long KMZ_LIMIT=64L*1024*1024;
 private static final String[] COLUMNS={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE};
 private final File root;
 private final File cache;
 private final ContentResolver resolver;

 static final class Entry {
  final File file;
  final Uri document;
  final String name;
  final boolean folder;
  String details="";
  Entry(File file,Uri document,String name,boolean folder){
   this.file=file;this.document=document;this.name=name;this.folder=folder;
  }
  String address(){return file==null?document.toString():file.getPath();}
 }

 static final class OpenedKmz {
  final KmlProject project;
  final byte[] revision;

  OpenedKmz(KmlProject project,byte[] revision){
   this.project=project;this.revision=revision;
  }
 }

 LocalMarksStorage(Context context)throws IOException{
  resolver=context.getContentResolver();
  cache=context.getCacheDir();
  root=new File(context.getFilesDir(),"local-marks").getCanonicalFile();
  if(!root.isDirectory()&&!root.mkdirs())throw new IOException("Не удалось открыть папки приложения");
  for(String name:new String[]{UNSORTED,IMPORTED,EXPORTED}){
   File folder=new File(root,name);
   if(!folder.isDirectory()&&!folder.mkdir())throw new IOException("Не удалось создать папку «"+name+"»");
  }
 }

 Entry root(){return new Entry(root,null,"Мои метки",true);}

 boolean isUnsorted(Entry folder){return folder.file!=null&&folder.file.equals(new File(root,UNSORTED));}

 Entry restore(String address)throws IOException{
  if(address.startsWith("content://"))return document(Uri.parse(address));
  File file=inside(new File(address));
  if(!file.exists())throw new IOException("Файл отсутствует.");
  return new Entry(file,null,file.equals(root)?"Мои метки":file.getName(),file.isDirectory());
 }

 Entry tree(Uri tree)throws IOException{
  return document(DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree)));
 }

 private Entry document(Uri uri)throws IOException{
  try(Cursor data=resolver.query(uri,COLUMNS,null,null,null)){
   if(data==null||!data.moveToFirst())throw new IOException("Файл отсутствует.");
   return new Entry(null,uri,data.getString(1),Document.MIME_TYPE_DIR.equals(data.getString(2)));
  }
 }

 List<Entry> children(Entry parent)throws IOException{
  List<Entry> rows=new ArrayList<>();
  if(parent.file!=null){
   File[] items=inside(parent.file).listFiles();
   if(items==null)throw new IOException("Не удалось открыть папку");
   for(File file:items){
    if(file.getName().startsWith(".")||!file.equals(file.getCanonicalFile()))continue;
    Entry entry=new Entry(file,null,file.getName(),file.isDirectory());
    if(entry.folder){
     File[] descendants=file.listFiles();
     if(descendants!=null){
      int folders=0,files=0;
      for(File child:descendants)if(!child.getName().startsWith(".")){
       if(child.isDirectory())folders++;else if(supported(child.getName()))files++;
      }
      entry.details=folders+" папк. · "+files+" файл.";
     }
    }
    rows.add(entry);
   }
  }else{
   Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(parent.document,DocumentsContract.getDocumentId(parent.document));
   try(Cursor data=resolver.query(children,COLUMNS,null,null,null)){
    if(data==null)throw new IOException("Не удалось открыть папку");
    while(data.moveToNext())rows.add(new Entry(null,
      DocumentsContract.buildDocumentUriUsingTree(parent.document,data.getString(0)),
      data.getString(1),Document.MIME_TYPE_DIR.equals(data.getString(2))));
   }
  }
  Collections.sort(rows,(a,b)->a.folder!=b.folder?(a.folder?-1:1):a.name.compareToIgnoreCase(b.name));
  return rows;
 }

 Entry folder(Entry parent,String name)throws IOException{return create(parent,name,Document.MIME_TYPE_DIR);}

 Entry importDocument(Entry parent,Uri uri)throws IOException{
  String name;
  try(Cursor metadata=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
   if(metadata==null||!metadata.moveToFirst())throw new IOException("Не удалось прочитать имя файла");
   name=metadata.getString(0);
  }
  if(!supported(name))throw new IOException("Выберите KML, KMZ, GPX, LDK, GeoJSON или XML с метками");
  return transfer(new Entry(null,uri,name,false),parent,false);
 }

 Entry exportedKmz(String name,KmlProject project)throws IOException{
  String filename=checkedName(name.toLowerCase(Locale.ROOT).endsWith(".kmz")?name:name+".kmz");
  Entry parent=restore(new File(root,EXPORTED).getPath());
  File staged=File.createTempFile(".export-", ".kmz",parent.file);
  try{
   KmzArchive.write(project,project.xml(),new FileOutputStream(staged));
   try(InputStream input=new FileInputStream(staged)){
    KmlProject reopened=KmlProject.read(input,true);
    if(!project.entry.equals(reopened.entry)||!project.assets.keySet().equals(reopened.assets.keySet()))
     throw new IOException("Состав вложений KMZ изменился при проверке");
    for(java.util.Map.Entry<String,byte[]> file:project.assets.entrySet())
     if(!java.util.Arrays.equals(file.getValue(),reopened.assets.get(file.getKey())))
      throw new IOException("Содержимое вложения KMZ изменилось при проверке");
   }
   return publishExport(staged,parent,filename);
  }finally{staged.delete();}
 }

 Entry exportedLdk(String name,byte[] archive)throws IOException{
  String filename=checkedName(name.toLowerCase(Locale.ROOT).endsWith(".ldk")?name:name+".ldk");
  Entry parent=restore(new File(root,EXPORTED).getPath());
  File staged=File.createTempFile(".export-", ".ldk",parent.file);
  try{
   try(FileOutputStream output=new FileOutputStream(staged)){output.write(archive);}
   try(InputStream input=new FileInputStream(staged)){ObjectExchange.read(input,false);}
   return publishExport(staged,parent,filename);
  }finally{staged.delete();}
 }

 private Entry publishExport(File staged,Entry parent,String filename)throws IOException{
  try(RandomAccessFile synced=new RandomAccessFile(staged,"rw")){synced.getFD().sync();}
  synchronized(LocalMarksStorage.class){
   Entry target=create(parent,filename,mime(filename));
   if(staged.renameTo(target.file))return target;
   delete(target);
   throw new IOException("Не удалось записать «"+filename+"»");
  }
 }

 Entry rename(Entry parent,Entry from,String requested)throws IOException{
  if(from.folder&&!canTransferFolder(from))throw new IOException("Служебная папка приложения");
  String name=checkedName(requested);
  if(!from.folder&&supported(from.name)&&
      !name.toLowerCase(Locale.ROOT).endsWith(from.name.substring(from.name.lastIndexOf('.')).toLowerCase(Locale.ROOT)))
   throw new IOException("Сохраните расширение файла меток");
  synchronized(LocalMarksStorage.class){
   if(from.name.equals(name))return from;
   boolean present=false;
   for(Entry item:children(parent)){
    if(item.address().equals(from.address()))present=true;
    else if(item.name.equalsIgnoreCase(name))throw new IOException("Это имя уже используется");
   }
   if(!present)throw new IOException("Файл или папка больше недоступны");
   if(from.file!=null){
    File destination=inside(new File(parent.file,name));
    if(destination.exists()||!inside(from.file).renameTo(destination))throw new IOException("Не удалось переименовать");
    return new Entry(destination,null,name,from.folder);
   }
   Uri renamed=DocumentsContract.renameDocument(resolver,from.document,name);
   if(renamed==null)throw new IOException("Хранилище не разрешило переименование");
   return document(renamed);
  }
 }

 Entry transfer(Entry source,Entry parent,boolean move)throws IOException{
  if(source.folder)return transferFolder(source,parent,move);
  long limit=source.name.toLowerCase(Locale.ROOT).endsWith(".ldk")?LdkMedia.MAX_BYTES:LIMIT;
  Entry target=create(parent,source.name,mime(source.name));
  try{
   byte[] expected;
   try(InputStream input=open(source);OutputStream output=output(target)){
    expected=checksum(input,output,limit);
   }
   try(InputStream input=open(target)){
    if(!MessageDigest.isEqual(expected,checksum(input,null,limit)))throw new IOException("Копия файла не прошла проверку");
   }
   if(move){
    try(InputStream input=open(source)){
     if(!MessageDigest.isEqual(expected,checksum(input,null,limit)))throw new IOException("Исходный файл изменился. Повторите перенос.");
    }
    if(!delete(source))throw new IOException("Не удалось удалить исходный файл");
   }
   return target;
  }catch(IOException|RuntimeException failure){
   try{delete(target);}catch(IOException|RuntimeException cleanup){failure.addSuppressed(cleanup);}
   throw failure;
  }
 }

 String saveCopy(Entry source,Uri target)throws IOException{
  if(source.folder||!supported(source.name)||!"content".equals(target.getScheme()))
   throw new IOException("Выберите отдельный файл меток и папку для его копии");
  if(source.document!=null&&source.document.equals(target))
   throw new IOException("Выберите другое имя или папку для копии");
  if(source.document!=null&&source.document.getAuthority().equals(target.getAuthority())){
   List<String> parts=target.getPathSegments();
   if(parts.size()>=2&&"document".equals(parts.get(parts.size()-2))&&
       DocumentsContract.getDocumentId(source.document).equals(DocumentsContract.getDocumentId(target)))
    throw new IOException("Выберите другое имя или папку для копии");
  }
  File staged=File.createTempFile("local-marks-copy-", ".tmp",cache);
  try{
   long limit=isKmz(source.name)?KMZ_LIMIT:source.name.toLowerCase(Locale.ROOT).endsWith(".ldk")?LdkMedia.MAX_BYTES:LIMIT;
   byte[] expected;
   try(InputStream input=open(source);FileOutputStream output=new FileOutputStream(staged)){
    expected=checksum(input,output,limit);
   }
   try(InputStream input=new FileInputStream(staged);OutputStream output=resolver.openOutputStream(target,"wt")){
    if(output==null)throw new IOException("Не удалось открыть выбранный файл для записи");
    checksum(input,output,limit);
   }
   try(InputStream input=resolver.openInputStream(target)){
    if(input==null||!MessageDigest.isEqual(expected,checksum(input,null,limit)))
     throw new IOException("Копия не прошла проверку");
   }
   try(Cursor row=resolver.query(target,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
    if(row!=null&&row.moveToFirst()&&row.getString(0)!=null)return row.getString(0);
   }catch(RuntimeException unavailable){/* The copy is verified even when its displayed name is unavailable. */}
   return source.name;
  }finally{staged.delete();}
 }

 boolean canTransferFolder(Entry entry){
  return entry.folder&&entry.file!=null&&entry.file.getParentFile()!=null
    &&!(root.equals(entry.file.getParentFile())
      &&(UNSORTED.equals(entry.name)||IMPORTED.equals(entry.name)||EXPORTED.equals(entry.name)));
 }

 private synchronized Entry transferFolder(Entry source,Entry parent,boolean move)throws IOException{
  if(!canTransferFolder(source)||parent.file==null)
   throw new IOException("Выберите пользовательскую папку внутри «Моих меток»");
  File from=inside(source.file),directory=inside(parent.file);
  if(!from.isDirectory()||!directory.isDirectory())throw new IOException("Папка отсутствует");
  if(directory.equals(from)||directory.getPath().startsWith(from.getPath()+File.separator))
   throw new IOException("Нельзя вставить папку внутрь неё самой");
  File target=inside(new File(directory,source.name));
  for(Entry item:children(parent))
   if(item.name.equalsIgnoreCase(source.name))throw new IOException("Это имя уже используется");
  if(move){
   if(!from.renameTo(target))throw new IOException("Не удалось перенести папку");
  }else{
   File staged=File.createTempFile(".local-marks-folder-", ".tmp", directory);
   if(!staged.delete()||!staged.mkdir())throw new IOException("Не удалось подготовить копию папки");
   try{
    copyFolder(from,staged,0);
    if(target.exists()||!staged.renameTo(target))throw new IOException("Папка назначения изменилась");
   }finally{removeStaged(staged);}
  }
  return new Entry(target,null,target.getName(),true);
 }

 private void copyFolder(File from,File target,int depth)throws IOException{
  if(depth>32)throw new IOException("Слишком глубокое дерево папок");
  File[] files=from.listFiles();
  if(files==null)throw new IOException("Не удалось прочитать папку");
  for(File file:files){
   if(file.getName().startsWith("."))continue;
   if(!file.equals(file.getCanonicalFile()))throw new IOException("В папке обнаружена ссылка");
   File copy=inside(new File(target,file.getName()));
   if(file.isDirectory()){
    if(!copy.mkdir())throw new IOException("Не удалось создать подпапку");
    copyFolder(file,copy,depth+1);
   }else{
    byte[] expected;
    try(InputStream input=new FileInputStream(file);FileOutputStream output=new FileOutputStream(copy)){
     expected=checksum(input,output,Long.MAX_VALUE);
     output.getFD().sync();
    }
    try(InputStream input=new FileInputStream(copy)){
     if(!MessageDigest.isEqual(expected,checksum(input,null,Long.MAX_VALUE)))
      throw new IOException("Копия файла не прошла проверку");
    }
   }
  }
 }

 private static void removeStaged(File file){
  File[] children=file.listFiles();
  if(children!=null)for(File item:children)removeStaged(item);
  file.delete();
 }

 InputStream open(Entry entry)throws IOException{
  InputStream input=entry.file==null?resolver.openInputStream(entry.document):new FileInputStream(inside(entry.file));
  if(input==null)throw new IOException("Не удалось открыть файл");
  return input;
 }

 OpenedKmz openKmz(Entry entry)throws IOException{
  File snapshot=File.createTempFile("local-marks-", ".kmz", cache);
  try{
   byte[] revision=copyKmz(entry,snapshot);
   try(InputStream input=new FileInputStream(snapshot)){
    return new OpenedKmz(KmlProject.read(input,true),revision);
   }
  }finally{snapshot.delete();}
 }

 byte[] saveKmz(Entry entry,byte[] revision,KmlProject project)throws IOException{
  if(entry.folder||!isKmz(entry.name)||revision==null)throw new IOException("Исходный KMZ недоступен.");
  File directory=entry.file==null?cache:inside(entry.file).getParentFile();
  File staged=File.createTempFile(".local-marks-", ".kmz", directory);
  try{
   KmzArchive.write(project,project.xml(),new FileOutputStream(staged));
   byte[] saved;
   try(InputStream input=new FileInputStream(staged)){saved=checksum(input,null,KMZ_LIMIT);}
   try(InputStream input=new FileInputStream(staged)){
    KmlProject reopened=KmlProject.read(input,true);
    if(!project.entry.equals(reopened.entry)||!project.assets.keySet().equals(reopened.assets.keySet()))
     throw new IOException("Состав KMZ изменился при проверке. Исходный файл сохранён.");
   }
   try(RandomAccessFile synced=new RandomAccessFile(staged,"rw")){synced.getFD().sync();}
   synchronized(LocalMarksStorage.class){
    byte[] current=kmzRevision(entry);
    if(MessageDigest.isEqual(saved,current))return saved;
    requireRevision(revision,current);
    if(entry.file!=null){
     if(!staged.renameTo(inside(entry.file)))throw new IOException("Не удалось заменить исходный KMZ.");
    }else{
     saveDocumentKmz(entry,revision,staged,saved);
    }
   }
   return saved;
  }finally{staged.delete();}
 }

 private void saveDocumentKmz(Entry entry,byte[] revision,File staged,byte[] saved)throws IOException{
  try(Cursor data=resolver.query(entry.document,new String[]{Document.COLUMN_FLAGS},null,null,null)){
   if(data==null||!data.moveToFirst()||(data.getInt(0)&Document.FLAG_SUPPORTS_WRITE)==0)
    throw new IOException("Папка предоставлена только для чтения. Откройте KMZ из папки с разрешённой записью.");
  }
  File backup=File.createTempFile("Резервная копия KMZ-", ".kmz",new File(root,EXPORTED));
  boolean keepBackup=false;
  try{
   requireRevision(revision,copyKmz(entry,backup));
   requireRevision(revision,kmzRevision(entry));
   try{
    replaceDocument(entry,staged,saved);
   }catch(IOException|RuntimeException failure){
    try{
     boolean intact;
     try{intact=MessageDigest.isEqual(revision,kmzRevision(entry));}
     catch(IOException|RuntimeException unavailable){intact=false;}
     if(!intact)replaceDocument(entry,backup,revision);
    }catch(IOException|RuntimeException restoreFailure){
     keepBackup=true;
     failure.addSuppressed(restoreFailure);
     throw new IOException("Не удалось восстановить исходный файл. Его копия в папке «"+EXPORTED+"»: "+backup.getName(),failure);
    }
    throw new IOException("Не удалось записать KMZ. Исходный файл сохранён.",failure);
   }
  }finally{if(!keepBackup)backup.delete();}
 }

 private void replaceDocument(Entry entry,File file,byte[] revision)throws IOException{
  try(InputStream input=new FileInputStream(file);OutputStream output=resolver.openOutputStream(entry.document,"rwt")){
   if(output==null)throw new IOException("Не удалось записать KMZ.");
   checksum(input,output,KMZ_LIMIT);
  }
  if(!MessageDigest.isEqual(revision,kmzRevision(entry)))throw new IOException("Запись KMZ не прошла проверку.");
 }

 private byte[] copyKmz(Entry entry,File target)throws IOException{
  try(InputStream input=open(entry);FileOutputStream output=new FileOutputStream(target)){
   byte[] revision=checksum(input,output,KMZ_LIMIT);
   output.getFD().sync();
   return revision;
  }
 }

 private byte[] kmzRevision(Entry entry)throws IOException{
  try(InputStream input=open(entry)){return checksum(input,null,KMZ_LIMIT);}
 }

 private static void requireRevision(byte[] expected,byte[] actual)throws IOException{
  if(!MessageDigest.isEqual(expected,actual))throw new IOException("Исходный KMZ изменился. Откройте его заново.");
 }

 private OutputStream output(Entry entry)throws IOException{
  OutputStream stream=entry.file==null?resolver.openOutputStream(entry.document,"wt"):new FileOutputStream(inside(entry.file));
  if(stream==null)throw new IOException("Не удалось записать файл");
  return stream;
 }

 private Entry create(Entry parent,String name,String mime)throws IOException{
  name=checkedName(name);
  for(Entry item:children(parent))if(item.name.equalsIgnoreCase(name))throw new IOException("Это имя уже используется");
  boolean folder=Document.MIME_TYPE_DIR.equals(mime);
  if(parent.file!=null){
   File destination=inside(new File(parent.file,name));
   if(!(folder?destination.mkdir():destination.createNewFile()))throw new IOException("Не удалось создать «"+name+"»");
   return new Entry(destination,null,name,folder);
  }
  Uri uri=DocumentsContract.createDocument(resolver,parent.document,mime,name);
  if(uri==null)throw new IOException("Хранилище не разрешило создание файла или папки");
  return new Entry(null,uri,name,folder);
 }

 private static String checkedName(String name)throws IOException{
  name=name==null?"":name.trim();
  if(name.isEmpty()||name.length()>200||name.startsWith(".")||name.contains("/")||name.contains("\\")||name.matches(".*\\p{Cntrl}.*"))
   throw new IOException("Недопустимое имя файла или папки");
  return name;
 }

 private boolean delete(Entry entry)throws IOException{
  return entry.file==null?DocumentsContract.deleteDocument(resolver,entry.document):inside(entry.file).delete();
 }

 private File inside(File path)throws IOException{
  File canonical=path.getCanonicalFile();
  if(!canonical.equals(root)&&!canonical.getPath().startsWith(root.getPath()+File.separator))
   throw new IOException("Папка находится за пределами хранилища приложения");
  return canonical;
 }

 private static byte[] checksum(InputStream stream,OutputStream output,long limit)throws IOException{
  try{
   MessageDigest digest=MessageDigest.getInstance("SHA-256");
   byte[] buffer=new byte[32768];
   long bytes=0;
   for(int count;(count=stream.read(buffer))!=-1;){
    bytes+=count;
    if(bytes>limit)throw new IOException("Файл больше "+(limit/(1024*1024))+" МиБ");
    digest.update(buffer,0,count);
    if(output!=null)output.write(buffer,0,count);
   }
   return digest.digest();
  }catch(NoSuchAlgorithmException failure){throw new IllegalStateException(failure);}
 }

 static boolean supported(String name){return name!=null&&name.toLowerCase(Locale.ROOT).matches(".+\\.(kml|kmz|gpx|ldk|geojson|xml|wpt|plt)");}
 static boolean isKmz(String name){return name.toLowerCase(Locale.ROOT).endsWith(".kmz");}
 static String mime(String name){
  if(isKmz(name))return "application/vnd.google-earth.kmz";
  String lower=name.toLowerCase(Locale.ROOT);
  if(lower.endsWith(".kml"))return "application/vnd.google-earth.kml+xml";
  if(lower.endsWith(".gpx"))return "application/gpx+xml";
  if(lower.endsWith(".geojson"))return "application/geo+json";
  if(lower.endsWith(".xml"))return "application/xml";
  return "application/octet-stream";
 }
}
