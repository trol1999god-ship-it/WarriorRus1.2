package org.rabochaya.maptests;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.os.Bundle;

/** A disposable test activity that handles only the external file-manager route. */
public final class DeviceMapPickerFixture extends Activity {
 static final String LABEL="QA File Manager";

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  if(Intent.ACTION_GET_CONTENT.equals(getIntent().getAction())
     &&getIntent().getBooleanExtra(Intent.EXTRA_LOCAL_ONLY,false)){
   Intent result=new Intent();
   result.setClipData(ClipData.newRawUri("map",LifecycleFixtureProvider.TILE_ARCHIVE));
   setResult(RESULT_OK,result.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }
  finish();
 }
}
