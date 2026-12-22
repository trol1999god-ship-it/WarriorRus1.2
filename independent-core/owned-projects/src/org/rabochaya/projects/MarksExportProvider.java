package org.rabochaya.projects;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Locale;

/** Provides read-only, individually granted access to saved mark exports. */
public final class MarksExportProvider extends ContentProvider {
 static Uri uri(Context context,String name){
  return new Uri.Builder().scheme("content").authority(context.getPackageName()+".mark-exports")
    .appendPath(name).build();
 }

 private File file(Uri uri){
  if(uri.getPathSegments().size()!=1)throw new IllegalArgumentException("Недопустимый адрес экспорта");
  String name=uri.getLastPathSegment();
  if(name==null||name.startsWith(".")||name.contains("/")||name.contains("\\")||
      !name.toLowerCase(Locale.ROOT).matches(".+\\.(ldk|kmz)"))throw new IllegalArgumentException("Недопустимое имя экспорта");
  File directory=new File(new File(getContext().getFilesDir(),"local-marks"),LocalMarksStorage.EXPORTED);
  try{
   File file=new File(directory.getCanonicalFile(),name);
   if(!file.getCanonicalFile().equals(file))throw new IllegalArgumentException("Недопустимый путь экспорта");
   return file;
  }catch(IOException error){
   throw new IllegalArgumentException("Файл экспорта недоступен",error);
  }
 }

 @Override public boolean onCreate(){return true;}
 @Override public String getType(Uri uri){return LocalMarksStorage.mime(file(uri).getName());}

 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  if(!"r".equals(mode))throw new FileNotFoundException("Допускается только чтение экспорта");
  return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.MODE_READ_ONLY);
 }

 @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
  File file=file(uri);
  String[] columns=projection!=null?projection:new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
  MatrixCursor cursor=new MatrixCursor(columns,1);
  if(file.isFile()){
   MatrixCursor.RowBuilder row=cursor.newRow();
   for(String column:columns){
    if(OpenableColumns.SIZE.equals(column))row.add(file.length());
    else if(OpenableColumns.DISPLAY_NAME.equals(column))row.add(file.getName());
    else row.add(null);
   }
  }
  return cursor;
 }

 @Override public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
 @Override public int update(Uri uri,ContentValues values,String selection,String[] args){throw new UnsupportedOperationException();}
 @Override public int delete(Uri uri,String selection,String[] args){throw new UnsupportedOperationException();}
}
