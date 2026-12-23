package org.rabochaya.projects;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/** Project extension: a selected KMZ snapshot in a binary LDK root property. */
final class LdkMedia {
 static final int MAX_BYTES=38*1024*1024;
 private static final byte[] KEY="rk:embedded-kmz:1".getBytes(StandardCharsets.US_ASCII);
 private static final int NODE=0x15555, DATA=0x105555, HASH=32;

 private LdkMedia(){}

 static byte[] embed(byte[] nativeLdk,byte[] kmz)throws IOException{
  int pointer=metadataPointer(nativeLdk);
  if(pointer<0||ByteBuffer.wrap(nativeLdk).getLong(pointer)!=0||kmz.length==0)
   throw invalid();
  int record=32+16+KEY.length+HASH;
  if(kmz.length>MAX_BYTES-nativeLdk.length-record)throw new IOException("LDK с вложениями превышает 38 МиБ");
  byte[] result=Arrays.copyOf(nativeLdk,nativeLdk.length+record+kmz.length);
  byte[] seal=digest(result,pointer,nativeLdk.length,kmz,0,kmz.length);
  ByteBuffer out=ByteBuffer.wrap(result);
  out.putLong(pointer,nativeLdk.length).position(nativeLdk.length);
  int payload=record-32+kmz.length;
  out.putInt(DATA).putInt(0).putLong(payload).putLong(payload).putLong(0)
    .putInt(1).putInt(KEY.length).put(KEY).putInt(-4).putInt(HASH+kmz.length).put(seal).put(kmz);
  return result;
 }

 static byte[] embeddedKmz(byte[] file)throws IOException{
  int pointer=metadataPointer(file);
  if(pointer<0)return null;
  ByteBuffer in=ByteBuffer.wrap(file);
  long address=in.getLong(pointer);
  if(address<=pointer||address>file.length-(48L+KEY.length))return null;
  int offset=(int)address;
  in.position(offset+32);
  if(in.getInt()!=1||in.getInt()!=KEY.length)return null;
  for(byte value:KEY)if(in.get()!=value)return null;
  long payload=file.length-offset-32L;
  if(in.getInt()!=-4||in.getInt()!=in.remaining()||in.remaining()<=HASH||
     in.getInt(offset)!=DATA||in.getLong(offset+8)!=payload||
     in.getLong(offset+16)!=payload||in.getLong(offset+24)!=0)throw invalid();
  byte[] expected=new byte[HASH];
  in.get(expected);
  byte[] actual=digest(file,pointer,offset,file,in.position(),in.remaining());
  if(!MessageDigest.isEqual(expected,actual))throw invalid();
  return Arrays.copyOfRange(file,in.position(),file.length);
 }

 private static int metadataPointer(byte[] nativeLdk){
  if(nativeLdk.length<72)return -1;
  ByteBuffer header=ByteBuffer.wrap(nativeLdk);
  long node=header.getLong(8);
  if(header.getInt(0)!=0x4c444b3a||header.getInt(4)!=1||
     node<48||node>nativeLdk.length-24L||header.getInt((int)node)!=NODE)return -1;
  return (int)node+8;
 }

 private static byte[] digest(byte[] ldk,int pointer,int end,byte[] kmz,int start,int length)throws IOException{
  try{
   MessageDigest sha=MessageDigest.getInstance("SHA-256");
   sha.update(ldk,0,pointer);
   sha.update(new byte[8]);
   sha.update(ldk,pointer+8,end-pointer-8);
   sha.update(kmz,start,length);
   return sha.digest();
  }catch(NoSuchAlgorithmException unavailable){throw new IOException(unavailable);}
 }

 private static IOException invalid(){return new IOException("Повреждены вложения или связи с метками LDK");}
}
