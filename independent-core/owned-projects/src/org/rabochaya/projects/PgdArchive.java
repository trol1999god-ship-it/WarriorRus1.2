package org.rabochaya.projects;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Read-only index of raster tiles in a Portable Georeferenced Data v1 archive. */
final class PgdArchive implements AutoCloseable {
 static final int MAGIC=0x5047443a;
 private static final int NODE=0x15555, LIST=0x25555, TABLE=0x45555;
 private static final int DATA=0x105555, CONTINUATION=0x205555;
 private static final int MAX_DEPTH=6;
 private static final int MAX_DESCRIPTOR=128*1024, MAX_IMAGE=1_048_576;

 interface Check {void run()throws IOException;}

 static final class Level {
  final int width,height;
  final PgdProjection projection;
  final Map<Long,Long> tiles=new LinkedHashMap<>();

  Level(int width,int height,PgdProjection projection){
   this.width=width;this.height=height;this.projection=projection;
  }
 }

 private static final class Node {
  final Map<Integer,Long> children=new LinkedHashMap<>(),data=new LinkedHashMap<>();
  final long metadata;
  Node(long metadata){this.metadata=metadata;}
 }

 private final RandomAccessFile file;
 private final long length;
 private final long root;
 private final Set<Long> indexes=new HashSet<>();

 PgdArchive(File input)throws IOException{
  file=new RandomAccessFile(input,"r");
  try{
   length=file.length();
   seek(0,48);
   require(file.readInt()==MAGIC,"Неверная сигнатура");
   require(file.readInt()==1,"Неподдерживаемая версия архива");
   root=file.readLong();
  }catch(IOException|RuntimeException failure){
   try{file.close();}catch(IOException close){failure.addSuppressed(close);}
   throw failure;
  }
 }

 List<Level> levels(Check check)throws IOException{
  Node channel=null;
  for(long offset:node(root,check).children.values()){
   Node candidate=node(offset,check);
   Object kind=metadata(candidate).get("PGD_CT");
   if(!(kind instanceof String)||!"RASTER".equalsIgnoreCase(((String)kind).trim()))continue;
   require(channel==null,"Выбор нескольких растровых карт из одного PGD пока не поддерживается");
   channel=candidate;
  }
  require(channel!=null,"В архиве нет растровой карты");
  require(channel.children.size()<=32,"Слишком много уровней масштаба");
  List<Level> result=new ArrayList<>();
  for(long offset:channel.children.values()){
   Node index=node(offset,check);
   Map<String,Object> fields=metadata(index);
   Long coordinates=index.data.get(1);
   require(coordinates!=null,"Уровень карты без геопривязки");
   Level level=new Level(dimension(fields,"PPTX"),dimension(fields,"PPTY"),
     PgdProjection.read(record(coordinates,MAX_DESCRIPTOR)));
   for(Map.Entry<Integer,Long> quadrant:index.children.entrySet()){
    int number=quadrant.getKey();
    require(number>=0&&number<4,"Неизвестный сектор индекса тайлов");
    readColumns(quadrant.getValue(),level,number,0,1,0,check);
   }
   if(!level.tiles.isEmpty())result.add(level);
  }
  require(!result.isEmpty(),"В архиве нет тайлов карты");
  return result;
 }

 private static int dimension(Map<String,Object> metadata,String name)throws IOException{
  Object value=metadata.get(name);
  if(value==null)return 256;
  require(value instanceof Number,"Неверный размер тайла");
  double size=((Number)value).doubleValue();
  require(size>=1&&size<=1024&&size==(int)size,"Неподдерживаемый размер тайла");
  return (int)size;
 }

 private void readColumns(long offset,Level level,int quadrant,int low,int factor,int depth,Check check)throws IOException{
  require(depth<=MAX_DEPTH,"Слишком глубокий индекс столбцов");
  for(Map.Entry<Integer,Long> entry:node(offset,check).children.entrySet()){
   int digit=entry.getKey();
   require(digit>=0&&digit<20,"Неверный индекс столбца");
   if(digit>=10)readRows(entry.getValue(),level,quadrant,low+(digit-10)*factor,0,1,0,check);
   else readColumns(entry.getValue(),level,quadrant,low+digit*factor,factor*10,depth+1,check);
  }
 }

 private void readRows(long offset,Level level,int quadrant,int column,int low,int factor,int depth,Check check)throws IOException{
  require(depth<=MAX_DEPTH,"Слишком глубокий индекс строк");
  Node node=node(offset,check);
  int x=(quadrant&2)==0?column:-column;
  for(Map.Entry<Integer,Long> entry:node.data.entrySet()){
   int digit=entry.getKey();
   require(digit>=0&&digit<10,"Неверный индекс строки");
   int row=low+digit*factor,y=(quadrant&1)==0?row:-row;
   require((column!=0||(quadrant&2)==0)&&(row!=0||(quadrant&1)==0),"Неверный сектор тайла на границе");
   if(recordSize(entry.getValue())<=2)continue;
   require(level.tiles.put(key(x,y),entry.getValue())==null,"Повторяющийся тайл");
  }
  for(Map.Entry<Integer,Long> entry:node.children.entrySet()){
   int digit=entry.getKey();
   require(digit>=0&&digit<10,"Неверный индекс строки");
   readRows(entry.getValue(),level,quadrant,column,low+digit*factor,factor*10,depth+1,check);
  }
 }

 static long key(int x,int y){return ((long)x<<32)|(y&0xffffffffL);}
 static int x(long key){return (int)(key>>32);}
 static int y(long key){return (int)key;}

 byte[] image(long offset)throws IOException{
  byte[] data=record(offset,MAX_IMAGE+767);
  require(data.length>2,"Пустой тайл");
  int imageStart=2+2*(data[0]&255)+(data[1]&255);
  require(imageStart<data.length&&data.length-imageStart<=MAX_IMAGE,"Неверный заголовок тайла");
  return Arrays.copyOfRange(data,imageStart,data.length);
 }

 private Node node(long offset,Check check)throws IOException{
  check.run();
  index(offset,28);
  require(file.readInt()==NODE,"Некорректный узел индекса");
  file.readInt();
  Node node=new Node(file.readLong());
  file.readLong();
  int type=file.readInt();
  if(type==TABLE){
   int children=file.readInt(),data=file.readInt();
   require(children>=0&&data>=0&&(long)children+data<=remainingSlots(),"Индекс выходит за границы файла");
   entries(node,children+data,children,data,true);
   return node;
  }
  require(type==LIST,"Неизвестный тип индекса");
  while(true){
   int capacity=file.readInt();
   require(capacity>=0,"Некорректная ёмкость индекса");
   int children=count(file.readInt(),capacity),data=count(file.readInt(),capacity-children);
   long next=file.readLong();
   require(capacity<=remainingSlots(),"Индекс выходит за границы файла");
   entries(node,capacity,children,data,false);
   if(next==0)return node;
   check.run();
   index(next,24);
   require(file.readInt()==LIST,"Некорректное продолжение индекса");
  }
 }

 private long remainingSlots()throws IOException{return (length-file.getFilePointer())/12;}

 private void entries(Node node,int capacity,int children,int data,boolean table)throws IOException{
  long start=file.getFilePointer();
  seek(start,12L*capacity);
  for(int index=0;index<children;index++)entry(node.children,table,index);
  for(int index=0;index<data;index++){
   seek(start+12L*(capacity-1-index),12);
   entry(node.data,table,index);
  }
 }

 private void entry(Map<Integer,Long> map,boolean table,int index)throws IOException{
  long pointer=file.readLong();
  int id=file.readInt();
  if(pointer<=0)return;
  require(pointer>=48&&pointer<length&&map.put(table?index:id,pointer)==null,"Некорректная ссылка в индексе");
 }

 private Map<String,Object> metadata(Node node)throws IOException{
  if(node.metadata==0)return new LinkedHashMap<>();
  return fields(new DataInputStream(new ByteArrayInputStream(record(node.metadata,MAX_DESCRIPTOR))));
 }

 static Map<String,Object> fields(DataInputStream data)throws IOException{
  int size=count(data.readInt(),500);
  Map<String,Object> fields=new LinkedHashMap<>();
  for(int field=0;field<size;field++){
   String name=string(data);
   int type=data.readInt();
   Object value;
   switch(type){
    case -1:value=data.readBoolean();break;
    case -2:value=data.readLong();break;
    case -3:value=data.readDouble();break;
    case -4:int length=count(data.readInt(),MAX_DESCRIPTOR);value=bytes(data,length);break;
    case -99:continue;
    default:value=new String(bytes(data,count(type,MAX_DESCRIPTOR)),StandardCharsets.UTF_8);
   }
   require(fields.put(name,value)==null,"Повторяющееся поле метаданных");
  }
  return fields;
 }

 static String string(DataInputStream in)throws IOException{
  return new String(bytes(in,count(in.readInt(),MAX_DESCRIPTOR)),StandardCharsets.UTF_8);
 }

 private static byte[] bytes(DataInputStream in,int length)throws IOException{
  require(length<=in.available(),"Обрыв метаданных");
  byte[] bytes=new byte[length];
  in.readFully(bytes);
  return bytes;
 }

 private long recordSize(long offset)throws IOException{
  seek(offset,32);
  require(file.readInt()==DATA,"Некорректная запись данных");
  file.readInt();
  long size=file.readLong();
  require(size>=0&&size<=length,"Неверная длина записи");
  return size;
 }

 private byte[] record(long offset,int maximum)throws IOException{
  long size=recordSize(offset);
  require(size<=maximum,"Слишком большая запись в архиве");
  byte[] data=new byte[(int)size];
  long block=file.readLong(),next=file.readLong();
  seek(offset+32,block);
  int read=(int)Math.min(block,size);
  file.readFully(data,0,read);
  Set<Long> visited=new HashSet<>();
  while(read<data.length){
   require(next>=48&&visited.size()<1024&&visited.add(next),"Цикл или обрыв записи данных");
   seek(next,20);
   require(file.readInt()==CONTINUATION,"Некорректное продолжение записи данных");
   block=file.readLong();
   long position=next+20;
   next=file.readLong();
   require(block>0,"Пустое продолжение записи данных");
   seek(position,block);
   int chunk=(int)Math.min(block,data.length-read);
   file.readFully(data,read,chunk);
   read+=chunk;
  }
  return data;
 }

 private static int count(int count,int max)throws IOException{
  require(count>=0&&count<=max,"Недопустимый размер структуры");
  return count;
 }

 private void index(long position,long bytes)throws IOException{
  require(position>=48&&indexes.add(position),"Цикл в индексе PGD");
  seek(position,bytes);
 }

 private void seek(long position,long bytes)throws IOException{
  if(position<0||bytes<0||position>length||bytes>length-position)throw new EOFException("PGD: выход за границы архива");
  file.seek(position);
 }

 static void require(boolean valid,String message)throws IOException{
  if(!valid)throw new IOException("PGD: "+message);
 }

 @Override public void close()throws IOException{file.close();}
}
