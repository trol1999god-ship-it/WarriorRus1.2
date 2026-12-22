package org.rabochaya.maptests;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Synthetic, fixed files for returning SAF results on disposable emulators. */
public final class LifecycleFixtureProvider extends ContentProvider {
 static final Uri MAP_TREE = uri("tree/QA-device-root");
 static final Uri SVG = uri("lifecycle.svg");
 static final Uri PACK = uri("lifecycle-pack.zip");
 static final Uri PHOTO = uri("lifecycle-photo.png");
 static final Uri AUDIO = uri("lifecycle-audio.wav");
 static final String TEXT_CONTENT="Локальная заметка <b>как текст</b>";
 static final Uri TEXT = uri("lifecycle-note.txt");
 static final Uri KML = uri("lifecycle-explorer.kml");
 static final Uri COPY_KML = uri("local-marks-copy.kml");
 static final Uri KMZ = uri("lifecycle-export.kmz");
 static final Uri KMZ_INTERRUPT = uri("lifecycle-interrupted-save.kmz");
 static final Uri LDK = uri("lifecycle-linked-groups.ldk");
 static final Uri BROKEN_LDK = uri("lifecycle-cyclic-index.ldk");
 static final Uri TILES = uri("device-map.mbtiles");
 static final Uri PGD = uri("device-map.pgd");
 static final Uri TIFF = uri("device-map.tif");
 static final Uri OZI = uri("device-map.map");
 static final Uri OZI_IMAGE = uri("device-map.png");
 static final Uri INVALID_MAP = uri("invalid-map.mbtiles");
 static final Uri TILE_ARCHIVE = uri("QA/maps/nested/tile-archive.zip");
 static final Uri GEOPACKAGE = uri("raster-fixture.gpkg");
 static final Uri RMAPS = uri("rmaps-fixture.sqlitedb");
 private boolean failNextKmzWrite;

 private static Uri uri(String name) {
  return Uri.parse("content://org.rabochaya.maptests.lifecycle/" + name);
 }

 @Override public boolean onCreate() {return true;}

 @Override public String getType(Uri uri) {
  if(SVG.equals(uri))return "image/svg+xml";
  if(PACK.equals(uri))return "application/zip";
  if(PHOTO.equals(uri))return "image/png";
  if(AUDIO.equals(uri))return "audio/wav";
  if(TEXT.equals(uri))return "text/plain";
  if(KML.equals(uri)||COPY_KML.equals(uri))return "application/vnd.google-earth.kml+xml";
  if(KMZ.equals(uri)||KMZ_INTERRUPT.equals(uri))return "application/vnd.google-earth.kmz";
  if(LDK.equals(uri)||BROKEN_LDK.equals(uri)||TILES.equals(uri)||PGD.equals(uri)||INVALID_MAP.equals(uri)||OZI.equals(uri))return "application/octet-stream";
  if(TIFF.equals(uri))return "image/tiff";
  if(OZI_IMAGE.equals(uri))return "image/png";
  if(TILE_ARCHIVE.equals(uri))return "application/zip";
  if(GEOPACKAGE.equals(uri)||RMAPS.equals(uri))return "application/octet-stream";
  throw new IllegalArgumentException("Unknown synthetic fixture");
 }

 @Override public synchronized ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException {
  File file=new File(getContext().getCacheDir(),name(uri));
  try {
   if(KMZ_INTERRUPT.equals(uri)){
    if("wt".equals(mode))failNextKmzWrite=true;
    if("rwt".equals(mode)&&failNextKmzWrite){
     failNextKmzWrite=false;
     try(FileOutputStream partial=new FileOutputStream(file)){partial.write(1);}
     throw new FileNotFoundException("Synthetic interruption after truncation");
    }
    return ParcelFileDescriptor.open(file,ParcelFileDescriptor.parseMode(mode));
   }
   if(KMZ.equals(uri)||KML.equals(uri)||COPY_KML.equals(uri)||TILES.equals(uri)||PGD.equals(uri)||TIFF.equals(uri)||OZI.equals(uri)
       ||OZI_IMAGE.equals(uri)||INVALID_MAP.equals(uri)||TILE_ARCHIVE.equals(uri)||GEOPACKAGE.equals(uri)||RMAPS.equals(uri)){
    return ParcelFileDescriptor.open(file,ParcelFileDescriptor.parseMode(mode));
   }
   if(!"r".equals(mode))throw new FileNotFoundException("Fixture is read-only");
   if(!file.exists())try(FileOutputStream out=new FileOutputStream(file)){
    if(PACK.equals(uri)){
     try(java.util.zip.ZipOutputStream zip=new java.util.zip.ZipOutputStream(out)){
      zip.putNextEntry(new java.util.zip.ZipEntry("Точки/pack-symbol.svg"));
      zip.write("<svg xmlns='http://www.w3.org/2000/svg' width='20' height='20'><circle cx='10' cy='10' r='8'/></svg>".getBytes(StandardCharsets.UTF_8));
      zip.closeEntry();
     }
    }else if(SVG.equals(uri)){
     out.write(("<svg xmlns='http://www.w3.org/2000/svg' width='24' height='24'>"
       +"<circle cx='12' cy='12' r='10' fill='#2166a9'/></svg>").getBytes(StandardCharsets.UTF_8));
    }else if(LDK.equals(uri)||BROKEN_LDK.equals(uri)){
     out.write(ldk(BROKEN_LDK.equals(uri)));
    }else if(TEXT.equals(uri)){
     out.write(TEXT_CONTENT.getBytes(StandardCharsets.UTF_8));
    }else if(AUDIO.equals(uri)){
     out.write(audioBytes());
    }else{
     Bitmap bitmap=Bitmap.createBitmap(24,24,Bitmap.Config.ARGB_8888);
     try{
      bitmap.eraseColor(Color.BLUE);
      if(!bitmap.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("Fixture encoding failed");
     }finally{bitmap.recycle();}
    }
   }
   return ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY);
  }catch(IOException e){throw new FileNotFoundException(e.getMessage());}
 }

 static byte[] audioBytes(){
  int samples=160;
  java.nio.ByteBuffer wav=java.nio.ByteBuffer.allocate(44+samples).order(java.nio.ByteOrder.LITTLE_ENDIAN);
  wav.put(new byte[]{'R','I','F','F'}).putInt(36+samples).put(new byte[]{'W','A','V','E'});
  wav.put(new byte[]{'f','m','t',' '}).putInt(16).putShort((short)1).putShort((short)1);
  wav.putInt(8000).putInt(8000).putShort((short)1).putShort((short)8);
  wav.put(new byte[]{'d','a','t','a'}).putInt(samples);
  for(int index=0;index<samples;index++)wav.put((byte)128);
  return wav.array();
 }

 private static byte[] ldk(boolean cyclic){
  java.nio.ByteBuffer archive=java.nio.ByteBuffer.allocate(1024);
  archive.putInt(0x4c444b3a).putInt(1).putLong(48);
  archive.position(48);
  ldkNode(archive);
  archive.putInt(0x25555).putInt(2).putInt(1).putInt(0);
  int nextIndex=archive.position();
  archive.putLong(0);
  int group=archive.position();
  archive.putLong(0).putInt(1).putLong(0).putInt(0);

  int continuation=archive.position();
  archive.putLong(nextIndex,continuation);
  archive.putInt(0x25555).putInt(2).putInt(0).putInt(2).putLong(cyclic?continuation:0);
  int lastPoint=archive.position();
  archive.putLong(0).putInt(3);
  int firstPoint=archive.position();
  archive.putLong(0).putInt(2);

  archive.putLong(group,archive.position());
  int groupMetadata=archive.position()+8;
  ldkNode(archive);
  archive.putInt(0x45555).putInt(0).putInt(1);
  int groupPoint=archive.position();
  archive.putLong(0).putInt(4);
  archive.putLong(groupMetadata,archive.position());
  ldkRecord(archive,ldkName("QA_LDK_GROUP"));
  archive.putLong(groupPoint,archive.position());
  ldkRecord(archive,ldkPoint("QA_LDK_INSIDE",1,2,"yellow"));
  archive.putLong(firstPoint,archive.position());
  byte[] split=ldkPoint("QA_LDK_OUTSIDE",3,4,"#80204060");
  int head=16;
  archive.putInt(0x105555).putInt(0).putLong(split.length).putLong(head);
  int nextBlock=archive.position();
  archive.putLong(0).put(split,0,head);
  archive.putLong(lastPoint,archive.position());
  ldkRecord(archive,ldkPoint("QA_LDK_LAST",5,6,"#123456"));
  archive.putLong(nextBlock,archive.position());
  archive.putInt(0x205555).putLong(split.length-head).putLong(0).put(split,head,split.length-head);
  return java.util.Arrays.copyOf(archive.array(),archive.position());
 }

 private static void ldkNode(java.nio.ByteBuffer archive){
  archive.putInt(0x15555).putInt(0).putLong(0).putLong(0);
 }

 private static void ldkRecord(java.nio.ByteBuffer archive,byte[] record){
  archive.putInt(0x105555).putInt(0).putLong(record.length).putLong(record.length).putLong(0).put(record);
 }

 private static byte[] ldkName(String name){
  byte[] value=name.getBytes(StandardCharsets.UTF_8);
  return java.nio.ByteBuffer.allocate(16+value.length).putInt(1).putInt(4).putInt(0x6e616d65)
    .putInt(value.length).put(value).array();
 }

 private static byte[] ldkPoint(String name,int lon,int lat,String color){
  byte[] label=name.getBytes(StandardCharsets.UTF_8), rgb=color.getBytes(StandardCharsets.UTF_8);
  return java.nio.ByteBuffer.allocate(72+label.length+rgb.length).put((byte)'e').putInt(0x50500a01).putInt(0)
    .putInt(2).putInt(4).putInt(0x6e616d65).putInt(label.length).put(label)
    .putInt(5).put("color".getBytes(StandardCharsets.UTF_8)).putInt(rgb.length).put(rgb)
    .putInt(2).putInt(-1).putInt(22).putInt(lon*10000000).putInt(lat*10000000)
    .put((byte)'e').putInt(123450).put((byte)'t').putLong(1704067200000L).array();
 }

 private String name(Uri uri) {
  getType(uri);
  return uri.getLastPathSegment();
 }

 @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String order) {
  if(uri.getPathSegments().size()>=4&&"tree".equals(uri.getPathSegments().get(0)))
   return treeQuery(uri,projection);
  String name=name(uri);
  String[] fields=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
  Object[] values=new Object[fields.length];
  for(int i=0;i<fields.length;i++){
   if(OpenableColumns.DISPLAY_NAME.equals(fields[i]))values[i]=name;
   else if(OpenableColumns.SIZE.equals(fields[i]))values[i]=new File(getContext().getCacheDir(),name).length();
   else if(android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE.equals(fields[i]))values[i]=getType(uri);
   else if(android.provider.DocumentsContract.Document.COLUMN_FLAGS.equals(fields[i])&&KMZ_INTERRUPT.equals(uri))
    values[i]=android.provider.DocumentsContract.Document.FLAG_SUPPORTS_WRITE;
  }
  MatrixCursor cursor=new MatrixCursor(fields);
  cursor.addRow(values);
  return cursor;
 }

 private Cursor treeQuery(Uri uri,String[] projection){
  String document=uri.getPathSegments().get(3);
  String directory=android.provider.DocumentsContract.Document.MIME_TYPE_DIR;
  String[] fields=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
  MatrixCursor result=new MatrixCursor(fields);
  if("children".equals(uri.getLastPathSegment())){
   if(document.equals("QA-device-root")){
    add(result,fields,"QA-folder",directory);
    add(result,fields,"device-map.mbtiles","application/octet-stream");
    add(result,fields,"readme.txt","text/plain");
   }else if(document.equals("QA-folder")){
    add(result,fields,"second-map.mbtiles","application/octet-stream");
    add(result,fields,"neighbor-map.mbtiles","application/octet-stream");
   }
  }else add(result,fields,document,document.startsWith("QA-")?directory:"application/octet-stream");
  return result;
 }
 private static void add(MatrixCursor cursor,String[] fields,String document,String type){
  Object[] row=new Object[fields.length];
  for(int index=0;index<fields.length;index++){
   switch(fields[index]){
    case android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID: row[index]=document;break;
    case OpenableColumns.DISPLAY_NAME: row[index]=document;break;
    case android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE: row[index]=type;break;
    case OpenableColumns.SIZE: row[index]=0L;break;
   }
  }
  cursor.addRow(row);
 }
 @Override public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
 @Override public int update(Uri uri,ContentValues values,String where,String[] args){throw new UnsupportedOperationException();}
 @Override public int delete(Uri uri,String where,String[] args){throw new UnsupportedOperationException();}
}
