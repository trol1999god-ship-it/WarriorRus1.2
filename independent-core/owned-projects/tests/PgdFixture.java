package org.rabochaya.maptests;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;

/** Small PGD v1 raster built from the container and projection records used by the reference reader. */
public final class PgdFixture {
 private PgdFixture(){}

 public static void write(File target,byte[] image,boolean affine)throws IOException{
  write(target,image,affine,"EPSG:3857");
 }

 public static void write(File target,byte[] image,boolean affine,String projection)throws IOException{
  try(RandomAccessFile file=new RandomAccessFile(target,"rw")){
   file.setLength(0);
   file.writeInt(0x5047443a);
   file.writeInt(1);
   for(int i=0;i<5;i++)file.writeLong(0);

   long picture=tile(file,image);
   long channelType=record(file,fields("PGD_CT","RASTER"));
   boolean utm="UTM_EPSG:7030".equals(projection);
   long first=affine?level(file,affine(),picture,0,0):utm?level(file,utm(),picture,0,0):
     level(file,mercator(4,-1,projection),picture,-1,-2);
   long second=affine||utm?0:level(file,mercator(64,0,projection),picture,-12,-13);
   long channel=list(file,channelType,second==0?new long[]{first}:new long[]{first,second},0);
   long root=list(file,0,new long[]{channel},0);
   file.seek(8);
   file.writeLong(root);
  }
 }

 private static long level(RandomAccessFile file,byte[] projection,long picture,int x,int y)throws IOException{
  int quadrant=(x<0?2:0)+(y<0?1:0);
  int column=Math.abs(x),row=Math.abs(y);
  long rows=table(file,new long[10],cells(10,row%10,picture));
  if(row>=10){
   long high=table(file,new long[10],cells(10,row/10,picture));
   rows=table(file,cells(10,row%10,high),new long[10]);
  }
  long columns=table(file,cells(20,10+(column<10?column:column/10),rows),new long[0]);
  if(column>=10)columns=table(file,cells(20,column%10,columns),new long[0]);
  long coordinates=record(file,projection);
  return list(file,0,cells(4,quadrant,columns),coordinates);
 }

 private static long[] cells(int count,int index,long pointer){
  long[] slots=new long[count];slots[index]=pointer;return slots;
 }

 private static long list(RandomAccessFile file,long metadata,long[] children,long coordinates)throws IOException{
  long offset=node(file,metadata);
  file.writeInt(0x25555);
  file.writeInt(children.length+3);
  file.writeInt(children.length);
  file.writeInt(coordinates==0?0:1);
  file.writeLong(0);
  for(int id=0;id<children.length;id++)entry(file,children[id],id);
  for(int hole=0;hole<2;hole++)entry(file,0,0);
  entry(file,coordinates,1);
  return offset;
 }

 private static long table(RandomAccessFile file,long[] children,long[] data)throws IOException{
  long offset=node(file,0);
  file.writeInt(0x45555);
  file.writeInt(children.length);
  file.writeInt(data.length);
  for(long child:children)entry(file,child,0);
  for(int index=data.length-1;index>=0;index--)entry(file,data[index],0);
  return offset;
 }

 private static long node(RandomAccessFile file,long metadata)throws IOException{
  long offset=file.getFilePointer();
  file.writeInt(0x15555);
  file.writeInt(0);
  file.writeLong(metadata);
  file.writeLong(0);
  return offset;
 }

 private static void entry(RandomAccessFile file,long offset,int id)throws IOException{
  file.writeLong(offset);
  file.writeInt(id);
 }

 private static long record(RandomAccessFile file,byte[] payload)throws IOException{
  long offset=file.getFilePointer();
  dataHeader(file,payload.length,payload.length,0);
  file.write(payload);
  return offset;
 }

 private static long tile(RandomAccessFile file,byte[] image)throws IOException{
  long offset=file.getFilePointer();
  // Two prefix bytes announce three auxiliary bytes, then image data continues in a linked block.
  dataHeader(file,5+image.length,5,offset+37);
  file.write(new byte[]{1,1,7,8,9});
  file.writeInt(0x205555);
  file.writeLong(image.length);
  file.writeLong(0);
  file.write(image);
  return offset;
 }

 private static void dataHeader(RandomAccessFile file,int length,int capacity,long continuation)throws IOException{
  file.writeInt(0x105555);
  file.writeInt(0);
  file.writeLong(length);
  file.writeLong(capacity);
  file.writeLong(continuation);
 }

 private static byte[] fields(String key,String value)throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(DataOutputStream data=new DataOutputStream(bytes)){
   data.writeInt(1);
   string(data,key);string(data,value);
  }
  return bytes.toByteArray();
 }

 private static byte[] mercator(int tiles,int shift,String projection)throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(DataOutputStream data=new DataOutputStream(bytes)){
   data.writeBytes("SHFT");data.writeBytes("PPRO");
   string(data,"EPSG:1024".equals(projection)?"EPSG:1024":"MERCATOR_SPHERICAL");
   string(data,projection);string(data,"WGS 84 / Pseudo-Mercator");
   data.writeDouble(6378137);data.writeDouble(6356752.314245);
   string(data,"EPSG:7030");string(data,"WGS 84");
   data.writeInt(1);string(data,"scale_factor");data.writeInt(-3);data.writeDouble(1);
   data.writeDouble(1);data.writeDouble(Math.PI/180);
   double scale=tiles/(2*Math.PI*6378137);
   for(double parameter:new double[]{scale,-scale,shift,shift})data.writeDouble(parameter);
  }
  return bytes.toByteArray();
 }

 private static byte[] affine()throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(DataOutputStream data=new DataOutputStream(bytes)){
   data.writeBytes("AFIN");
   string(data,"EPSG:NONE");string(data,"Synthetic raster in WGS 84");
   for(double coefficient:new double[]{.001,0,12,0,-.001,45, 1000,0,-12000,0,-1000,45000})
    data.writeDouble(coefficient);
   data.writeInt(256);data.writeInt(256);
  }
  return bytes.toByteArray();
 }

 private static byte[] utm()throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  try(DataOutputStream data=new DataOutputStream(bytes)){
   data.writeBytes("SHFT");data.writeBytes("PPRO");
   string(data,"TRANSVERSE_MERCATOR");string(data,"UTM_EPSG:7030");string(data,"UTM");
   data.writeDouble(6378137);data.writeDouble(6356752.314245);
   string(data,"EPSG:7030");string(data,"WGS 84");
   String[] names={"scale_factor","central_meridian","latitude_of_origin","false_easting","false_northing"};
   double[] values={.9996,33,0,500000,0};
   data.writeInt(names.length);
   for(int i=0;i<names.length;i++){string(data,names[i]);data.writeInt(-3);data.writeDouble(values[i]);}
   data.writeDouble(1);data.writeDouble(Math.PI/180);
   for(double parameter:new double[]{.001,-.001,-499.5,5200.5})data.writeDouble(parameter);
  }
  return bytes.toByteArray();
 }

 private static void string(DataOutputStream data,String value)throws IOException{
  byte[] bytes=value.getBytes(StandardCharsets.UTF_8);
  data.writeInt(bytes.length);data.write(bytes);
 }
}
