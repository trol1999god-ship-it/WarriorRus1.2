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
 private static final String[] COLUMNS={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE};
 private final File root;
 private final ContentResolver resolver;

 static final class Entry {
  final File file;
  final Uri document;
  final String name;
  final boolean folder;
  Entry(File file,Uri document,String name,boolean folder){
   this.file=file;this.document=document;this.name=name;this.folder=folder;
  }
  String address(){return file==null?document.toString():file.getPath();}
 }

 LocalMarksStorage(Context context)throws IOException{
  resolver=context.getContentResolver();
  root=new File(context.getFilesDir(),"local-marks").getCanonicalFile();
  if(!root.isDirectory()&&!root.mkdirs())throw new IOException("Не удалось открыть папки приложения");
  for(String name:new String[]{UNSORTED,IMPORTED,EXPORTED}){
   File folder=new File(root,name);
   if(!folder.isDirectory()&&!folder.mkdir())throw new IOException("Не удалось создать папку «"+name+"»");
  }
 }

 Entry root(){return new Entry(root,null,"Мои метки",true);}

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
    rows.add(new Entry(file,null,file.getName(),file.isDirectory()));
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
  if(!supported(name))throw new IOException("Выберите файл KML, KMZ, GPX, LDK или GeoJSON");
  return transfer(new Entry(null,uri,name,false),parent,false);
 }

 Entry transfer(Entry source,Entry parent,boolean move)throws IOException{
  if(source.folder)throw new IOException("Выберите файл меток");
  Entry target=create(parent,source.name,mime(source.name));
  try{
   byte[] expected;
   try(InputStream input=open(source);OutputStream output=output(target)){
    expected=checksum(input,output);
   }
   try(InputStream input=open(target)){
    if(!MessageDigest.isEqual(expected,checksum(input,null)))throw new IOException("Копия файла не прошла проверку");
   }
   if(move){
    try(InputStream input=open(source)){
     if(!MessageDigest.isEqual(expected,checksum(input,null)))throw new IOException("Исходный файл изменился. Повторите перенос.");
    }
    if(!delete(source))throw new IOException("Не удалось удалить исходный файл");
   }
   return target;
  }catch(IOException|RuntimeException failure){
   try{delete(target);}catch(IOException|RuntimeException cleanup){failure.addSuppressed(cleanup);}
   throw failure;
  }
 }

 InputStream open(Entry entry)throws IOException{
  InputStream input=entry.file==null?resolver.openInputStream(entry.document):new FileInputStream(inside(entry.file));
  if(input==null)throw new IOException("Не удалось открыть файл");
  return input;
 }

 private OutputStream output(Entry entry)throws IOException{
  OutputStream stream=entry.file==null?resolver.openOutputStream(entry.document,"wt"):new FileOutputStream(inside(entry.file));
  if(stream==null)throw new IOException("Не удалось записать файл");
  return stream;
 }

 private Entry create(Entry parent,String name,String mime)throws IOException{
  name=name==null?"":name.trim();
  if(name.isEmpty()||name.length()>200||name.startsWith(".")||name.contains("/")||name.contains("\\")||name.matches(".*\\p{Cntrl}.*"))
   throw new IOException("Недопустимое имя файла или папки");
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

 private boolean delete(Entry entry)throws IOException{
  return entry.file==null?DocumentsContract.deleteDocument(resolver,entry.document):inside(entry.file).delete();
 }

 private File inside(File path)throws IOException{
  File canonical=path.getCanonicalFile();
  if(!canonical.equals(root)&&!canonical.getPath().startsWith(root.getPath()+File.separator))
   throw new IOException("Папка находится за пределами хранилища приложения");
  return canonical;
 }

 private static byte[] checksum(InputStream stream,OutputStream output)throws IOException{
  try{
   MessageDigest digest=MessageDigest.getInstance("SHA-256");
   byte[] buffer=new byte[32768];
   long bytes=0;
   for(int count;(count=stream.read(buffer))!=-1;){
    bytes+=count;
    if(bytes>LIMIT)throw new IOException("Файл больше 32 МиБ");
    digest.update(buffer,0,count);
    if(output!=null)output.write(buffer,0,count);
   }
   return digest.digest();
  }catch(NoSuchAlgorithmException failure){throw new IllegalStateException(failure);}
 }

 static boolean supported(String name){return name!=null&&name.toLowerCase(Locale.ROOT).matches(".+\\.(kml|kmz|gpx|ldk|geojson)");}
 static boolean isKmz(String name){return name.toLowerCase(Locale.ROOT).endsWith(".kmz");}
 private static String mime(String name){
  if(isKmz(name))return "application/vnd.google-earth.kmz";
  String lower=name.toLowerCase(Locale.ROOT);
  if(lower.endsWith(".kml"))return "application/vnd.google-earth.kml+xml";
  if(lower.endsWith(".gpx"))return "application/gpx+xml";
  if(lower.endsWith(".geojson"))return "application/geo+json";
  return "application/octet-stream";
 }
}
