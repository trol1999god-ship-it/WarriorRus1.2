package org.rabochaya.projects;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

final class CenterMarkMedia {
 final String name,mime;
 final byte[] bytes;

 private CenterMarkMedia(String name,String mime,byte[] bytes){
  this.name=name;
  this.mime=mime;
  this.bytes=bytes;
 }

 static CenterMarkMedia photo(File file)throws IOException{
  return new CenterMarkMedia("Фототочка.jpg","image/jpeg",CenterPhotoProvider.readPicture(file));
 }

 static CenterMarkMedia audio(Context context,Uri uri)throws IOException{
  ContentResolver resolver=context.getContentResolver();
  String name=uri.getLastPathSegment();
  try(Cursor row=resolver.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
   if(row!=null&&row.moveToFirst()&&!row.isNull(0))name=row.getString(0);
  }catch(IllegalArgumentException unavailable){/* Some recorders only provide the stream. */}
  String providerType=resolver.getType(uri);
  String type=providerType==null?"":providerType.split(";",2)[0].trim().toLowerCase(Locale.ROOT);
  if("audio/x-wav".equals(type))type="audio/wav";
  if("audio/x-m4a".equals(type))type="audio/mp4";
  String extension=MediaLinks.extension(type,name);
  String mime=MediaLinks.mime("recording."+extension);
  if(!mime.startsWith("audio/"))throw new IOException("Формат аудиозаписи не поддерживается");
  if(name==null||!name.toLowerCase(Locale.ROOT).endsWith("."+extension))name="Аудиоточка."+extension;
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(InputStream input=resolver.openInputStream(uri)){
   if(input==null)throw new IOException("Запись недоступна");
   byte[] buffer=new byte[16384];
   for(int count;(count=input.read(buffer))!=-1;){
    if(count>ProjectWrites.MAX_FILE-bytes.size())throw new IOException("Запись превышает 8 МиБ");
    bytes.write(buffer,0,count);
   }
  }
  if(bytes.size()==0)throw new IOException("Запись пуста");
  return new CenterMarkMedia(name,mime,bytes.toByteArray());
 }
}
