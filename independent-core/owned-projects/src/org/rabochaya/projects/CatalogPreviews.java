package org.rabochaya.projects;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Local presentation assets shared by the catalogue and the on-screen layer cards. */
final class CatalogPreviews {
 private final AssetManager assets;
 private final Map<String,Bitmap> images=new HashMap<>();

 CatalogPreviews(AssetManager assets){this.assets=assets;}

 Bitmap get(String key){
  String name=CatalogIndex.preview(key);
  if(images.containsKey(name))return images.get(name);
  Bitmap image=null;
  try(InputStream input=assets.open("catalog-previews/"+name+".jpg")){
   image=BitmapFactory.decodeStream(input);
  }catch(IOException unavailable){
   // Card colours remain readable without a preview.
  }
  images.put(name,image);
  return image;
 }
}
