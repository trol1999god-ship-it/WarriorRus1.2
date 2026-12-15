package org.rabochaya.projects;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.UUID;

/** Grants a camera app access to one temporary output, outside the project store. */
public final class CenterPhotoProvider extends ContentProvider {
 private static final String PREFIX="center-photo-";

 static String prepare(Context context)throws IOException{
  String name=PREFIX+UUID.randomUUID()+".jpg";
  if(!file(context,name).createNewFile())throw new IOException("Не удалось подготовить файл снимка");
  return name;
 }

 static Uri uri(Context context,String name){
  return new Uri.Builder().scheme("content").authority(context.getPackageName()+".camera")
    .appendPath(name).build();
 }

 static File file(Context context,String name){
  if(name==null||!name.matches(PREFIX+"[a-f0-9-]{36}[.]jpg")){
   throw new IllegalArgumentException("Недопустимый файл снимка");
  }
  return new File(context.getCacheDir(),name);
 }

 static byte[] readPicture(File file)throws IOException{
  if(file.length()<=0||file.length()>ProjectWrites.MAX_FILE){
   throw new IOException("Размер снимка: от 1 байта до 8 МиБ");
  }
  BitmapFactory.Options options=new BitmapFactory.Options();
  options.inJustDecodeBounds=true;
  BitmapFactory.decodeFile(file.getPath(),options);
  if(options.outWidth<=0||options.outHeight<=0||!"image/jpeg".equals(options.outMimeType)){
   throw new IOException("Камера не сохранила снимок JPEG");
  }
  try(FileInputStream in=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] buffer=new byte[32768];
   for(int count;(count=in.read(buffer))!=-1;){
    if(out.size()+count>ProjectWrites.MAX_FILE)throw new IOException("Снимок превышает 8 МиБ");
    out.write(buffer,0,count);
   }
   return out.toByteArray();
  }
 }

 private File output(Uri uri){
  if(uri.getPathSegments().size()!=1)throw new IllegalArgumentException("Недопустимый адрес снимка");
  return file(getContext(),uri.getLastPathSegment());
 }

 @Override public boolean onCreate(){return true;}
 @Override public String getType(Uri uri){output(uri);return "image/jpeg";}

 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  File output=output(uri);
  if(!output.isFile())throw new FileNotFoundException("Снимок больше недоступен");
  switch(mode){
   case "r":return ParcelFileDescriptor.open(output,ParcelFileDescriptor.MODE_READ_ONLY);
   case "w":case "wt":return ParcelFileDescriptor.open(output,
     ParcelFileDescriptor.MODE_WRITE_ONLY|ParcelFileDescriptor.MODE_TRUNCATE);
   case "rw":return ParcelFileDescriptor.open(output,ParcelFileDescriptor.MODE_READ_WRITE);
   case "rwt":return ParcelFileDescriptor.open(output,
     ParcelFileDescriptor.MODE_READ_WRITE|ParcelFileDescriptor.MODE_TRUNCATE);
   default:throw new FileNotFoundException("Недопустимый режим файла снимка");
  }
 }

 @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
  File output=output(uri);
  String[] columns=projection!=null?projection:new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
  MatrixCursor cursor=new MatrixCursor(columns,1);
  if(output.isFile()){
   MatrixCursor.RowBuilder row=cursor.newRow();
   for(String column:columns){
    if(OpenableColumns.SIZE.equals(column))row.add(output.length());
    else if(OpenableColumns.DISPLAY_NAME.equals(column))row.add(output.getName());
    else row.add(null);
   }
  }
  return cursor;
 }

 @Override public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
 @Override public int update(Uri uri,ContentValues values,String selection,String[] args){throw new UnsupportedOperationException();}
 @Override public int delete(Uri uri,String selection,String[] args){throw new UnsupportedOperationException();}
}
