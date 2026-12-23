package org.rabochaya.maptests;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.TypedValue;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;

/** Digests of the four packaged density alternatives in the verified v26.1 reference. */
final class HudReferenceChecks {
 private static final int[] DENSITIES={160,240,320,480};
 private static final String[][] DIGESTS={
  {"menu",
   "c605522c949e9fa193bd6f267536233b57b7ef2428d51112005bf6a4f86d73b7",
   "47aa2db3a647efb0c94905aad1ec8f8cc83124de5e288677a22f4b4535b0d764",
   "c95b1cc60bf67878ec13e67ef2f7f74029592ff3f2edc7eae167369500e43e36",
   "9fcc4e29557a78f3cc44ed4bda09aa41ea70b71d83c0804679980c40ad506ddd"},
  {"menu_locked",
   "3f26389a6822390616246b02f704eedb778cfa7ab63dbe9c8753ce5ceac323f4",
   "26d9fbfd07a24fdd4a83876a1d62224939f59fcb7059148a251fb6bd25698875",
   "bbed860bcb6f9c45c06d94af3560ab46ea6e63ebbccf228c701a1160ed9626ba",
   "3add0b29b4f6d22b60eb9878ef8a87352f3fe1caaf3cd4978e00622b15fd487a"},
  {"compass",
   "4bef2601d3eeb0790253b67a456e8dbba4655740649cd820cdeb885fb9936a0a",
   "3f99d9d36f1f8f7348d17296aa55001d4b681f3927bbb8a9bd09d1d11eb1d0d6",
   "785b16fb8a68222788073ee1edb33a2216b3155971c4f7f0b10501307cdbaf3a",
   "07d27fe55a78b62e837670883f702c1e25563d8293ccc331cb75f1b2f87cae3f"},
  {"maps",
   "fecf2788d882e407025fae914135a3f89fc8ce1d64e5218b429d7ead2f2a479b",
   "9193290de5c35e58da2d9b6f6cf7fe6c612f4a2436c464d325396b51316f26aa",
   "410ed2a09f0ed39e734088c1e278907777ff528241ad87e7d5e58a9708461d67",
   "762cb4650af369dddf8cd37d571f834fda5d701eaec55b6159c641907af97f41"},
  {"marks",
   "c666650d02cadbe09cb86efff09306a379700ed3ccbd0e74e1184302a366bfea",
   "51b320f3d5887ac773cf55e756a2a267daf5efd2b340381c572f9d62ee8d4472",
   "e7a182f4f462f829aa11adc51b8c8a9c958bc5cb39be8e20d9a9c8e770499a73",
   "9247fbd71e2a9a0a975f8542e8f289a5898d36258d768fb80df12108cead7a82"},
  {"collapse",
   "f8315b44d5ef48bfe98259c9df20a559a290b9d65cd967ffe8c87a99377de65a",
   "b798e74c4393d436828b408f088449c2b352ecd0dd8a9d3acf7bcb8d50122b11",
   "0a6d39e34f694f771738c425fbde01296131805267d4a2d91a0767e5b10c5eb5",
   "8f1faf9d251907f99a8599306bc74b466da0c2310b40170bf1bd2b28c2a8b5dc"},
  {"plus",
   "28b63e0b49f6ef2e3fd09f2007bd6692dfad315ff20ca81fcde3c5b7c045f189",
   "1ee3cb5ad92d2dffde972d7c6c3f95ac3cec713330a09c951e467341dab068bc",
   "5f11bc477c956eecf97c3066e4f76058c2d4d9e4448d87f0e705c3ec1ac89c13",
   "a460ae1f238affb736822526efd443495811bacd1fbe13e1c360060509784448"},
  {"minus",
   "1697c138b5b8df7ca48c914b1e2e23d1318de48de21652630d1291cec7374cbb",
   "eff0acf5727035c79d08913d117595d8522a1bbe98dabdd573519b21e48ddb8f",
   "9b2d53fee88c275d755511851b79c189a0cbd18cf1dfbe315795a59040ef9d3e",
   "ebd9c1ee7b4ac80d9a83fa7cd7b4c868c73bdb9639858bea8ebcd3174970e22e"}
 };
 static void check(Context context,String name,Bitmap displayed)throws Exception{
  int id=context.getResources().getIdentifier("rk_hud_"+name,"drawable",context.getPackageName());
  TypedValue selected=new TypedValue();
  MessageDigest digest=MessageDigest.getInstance("SHA-256");
  try(InputStream source=context.getResources().openRawResource(id,selected)){
   byte[] bytes=new byte[4096];
   int read;
   while((read=source.read(bytes))!=-1)digest.update(bytes,0,read);
  }
  StringBuilder sha=new StringBuilder();
  for(byte b:digest.digest())sha.append(String.format(Locale.ROOT,"%02x",b&255));
  boolean verified=false;
  for(String[] row:DIGESTS){
   if(!row[0].equals(name))continue;
   for(int i=0;i<DENSITIES.length;i++){
    if(selected.density==DENSITIES[i])verified=sha.toString().equals(row[i+1]);
   }
  }
  if(!verified)throw new AssertionError("Unexpected reference PNG for "+name+" at density "+selected.density);
  Bitmap expected=BitmapFactory.decodeResource(context.getResources(),id);
  try{
   if(expected==null||!expected.sameAs(displayed))throw new AssertionError("Incorrect displayed pixels for "+name);
  }finally{if(expected!=null)expected.recycle();}
 }
 private HudReferenceChecks(){}
}
