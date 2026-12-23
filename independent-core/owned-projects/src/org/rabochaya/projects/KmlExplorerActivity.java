package org.rabochaya.projects;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Hosts the supplied explorer in an isolated WebView and mediates explicit file operations. */
public final class KmlExplorerActivity extends Activity {
 private static final String PAGE="https://kml-explorer.invalid/";
 private static final String KML="application/vnd.google-earth.kml+xml";
 private static final String KMZ="application/vnd.google-earth.kmz";
 private static final int OPEN=4801,SAVE=4802;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final DocumentBridge bridge=new DocumentBridge();
 private WebView explorer;
 private ValueCallback<Uri[]> filePicker;

 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);
  WorkspaceUi.systemBars(this);
  try{
   String html=page();
   explorer=new WebView(this);
   explorer.getSettings().setJavaScriptEnabled(true);
   explorer.getSettings().setAllowFileAccess(false);
   explorer.getSettings().setAllowContentAccess(false);
   explorer.getSettings().setAllowFileAccessFromFileURLs(false);
   explorer.getSettings().setAllowUniversalAccessFromFileURLs(false);
   explorer.getSettings().setBlockNetworkLoads(true);
   explorer.getSettings().setSupportMultipleWindows(false);
   explorer.addJavascriptInterface(bridge,"AndroidKmlFiles");
   explorer.setWebViewClient(new WebViewClient(){
    @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return true;}
    @Override public WebResourceResponse shouldInterceptRequest(WebView view,WebResourceRequest request){
     return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
    }
   });
   explorer.setWebChromeClient(new WebChromeClient(){
    @Override public boolean onShowFileChooser(WebView view,ValueCallback<Uri[]> callback,
      FileChooserParams params){
     if(filePicker!=null)filePicker.onReceiveValue(null);
     filePicker=callback;
     Intent intent=params.createIntent().setAction(Intent.ACTION_OPEN_DOCUMENT)
       .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY,true);
     for(String type:params.getAcceptTypes()){
      if(type!=null&&type.contains(".ldk")){
       intent.setType("*/*").removeExtra(Intent.EXTRA_MIME_TYPES);
       break;
      }
     }
     try{startActivityForResult(intent,OPEN);}
     catch(ActivityNotFoundException failure){deliverFiles(null);}
     return true;
    }
   });
   setContentView(explorer);
   explorer.loadDataWithBaseURL(PAGE,html,"text/html","UTF-8",null);
  }catch(IOException|RuntimeException failure){
   new android.app.AlertDialog.Builder(this).setMessage("Не удалось открыть проводник.")
     .setPositiveButton("Закрыть",(dialog,which)->finish()).show();
  }
 }

 private String page() throws IOException{
  try(InputStream input=getAssets().open("kml-explorer/KML-Explorer.html")){
   ByteArrayOutputStream data=new ByteArrayOutputStream();
   byte[] buffer=new byte[8192];
   for(int count;(count=input.read(buffer))!=-1;)data.write(buffer,0,count);
   String html=data.toString("UTF-8");
   // Inline only the packaged toolbar art. Keep the offline WebView policy intact.
   for(String key:new String[]{"copy","cut","paste","delete","edit","foldernew","pattern","open","create","save","kmz"}){
    int id=getResources().getIdentifier("mc_"+key,"drawable",getPackageName());
    try(InputStream asset=getResources().openRawResource(id)){
     data.reset();
     for(int count;(count=asset.read(buffer))!=-1;)data.write(buffer,0,count);
     html=html.replace("@MC_"+key+"@",Base64.encodeToString(data.toByteArray(),Base64.NO_WRAP));
    }
   }
   return html;
  }
 }

 private void deliverFiles(Uri[] files){
  ValueCallback<Uri[]> callback=filePicker;
  filePicker=null;
  if(callback!=null)callback.onReceiveValue(files);
 }

 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==OPEN){
   Uri[] files=android.webkit.WebChromeClient.FileChooserParams.parseResult(result,data);
   if(files!=null){
    for(Uri uri:files)if(!"content".equals(uri.getScheme())){files=null;break;}
   }
   deliverFiles(files);
  }else if(request==SAVE){
   bridge.onDestination(result==RESULT_OK&&data!=null?data.getData():null);
  }
 }

 @Override public void onBackPressed(){
  if(explorer==null){finish();return;}
  explorer.evaluateJavascript("typeof androidKmlCanClose !== 'function' || androidKmlCanClose()",
    answer->{if("true".equals(answer)&&!isFinishing())finish();});
 }

 @Override protected void onDestroy(){
  deliverFiles(null);
  bridge.cancel();
  if(explorer!=null){
   explorer.removeJavascriptInterface("AndroidKmlFiles");
   if(explorer.getParent() instanceof android.view.ViewGroup)
    ((android.view.ViewGroup)explorer.getParent()).removeView(explorer);
   explorer.destroy();
   explorer=null;
  }
  worker.shutdown();
  super.onDestroy();
 }

 private void saveResult(String name,String error){
  if(explorer!=null&&!isFinishing())explorer.evaluateJavascript("androidKmlSaveResult("
    +JSONObject.quote(name)+","+JSONObject.quote(error)+")",null);
 }

 private String destinationName(Uri uri,String fallback){
  try(Cursor result=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
   if(result!=null&&result.moveToFirst()&&!result.isNull(0))return result.getString(0);
  }catch(RuntimeException ignored){}
  return fallback;
 }

 public final class DocumentBridge {
  private ByteArrayOutputStream ldk;
  private byte[] ldkKmz;
  private File staged;
  private OutputStream output;
  private String title,mime;
  private boolean choosing,disposed;

  @JavascriptInterface public synchronized boolean beginLdk(int size){
   if(disposed||size<=0||size>LdkMedia.MAX_BYTES)return false;
   ldkKmz=null;
   ldk=new ByteArrayOutputStream(size);
   return true;
  }

  @JavascriptInterface public synchronized boolean appendLdk(String encoded){
   if(ldk==null||encoded==null||encoded.length()>65536)return false;
   try{
    byte[] chunk=Base64.decode(encoded,Base64.DEFAULT);
    if(chunk.length>LdkMedia.MAX_BYTES-ldk.size())return false;
    ldk.write(chunk,0,chunk.length);
    return true;
   }catch(IllegalArgumentException failure){return false;}
  }

  @JavascriptInterface public synchronized String finishLdk(){
   if(ldk==null)return "";
   byte[] bytes=ldk.toByteArray();
   ldk=null;
   if(!LdkArchive.matches(bytes))return "";
   try{
    ldkKmz=LdkMedia.embeddedKmz(bytes);
    if(ldkKmz!=null){
     LdkArchive.read(bytes);
     KmlProject.read(new ByteArrayInputStream(ldkKmz),true);
     return "#"+ldkKmz.length;
    }
    KmlProject project=ObjectExchange.read(new ByteArrayInputStream(bytes),false);
    return new String(project.xml(),java.nio.charset.StandardCharsets.UTF_8);
   }catch(Exception failure){
    ldkKmz=null;
    return "!"+(failure.getMessage()==null?"Не удалось прочитать файл LDK.":failure.getMessage());
   }
  }

  @JavascriptInterface public synchronized String ldkChunk(int offset){
   if(ldkKmz==null||offset<0||offset>=ldkKmz.length)return "";
   return Base64.encodeToString(ldkKmz,offset,Math.min(32768,ldkKmz.length-offset),Base64.NO_WRAP);
  }

  @JavascriptInterface public synchronized void abortLdk(){ldk=null;ldkKmz=null;}

  @JavascriptInterface public synchronized boolean begin(String name,String type){
   if(disposed||staged!=null||name==null||name.length()>240||name.indexOf('/')>=0||name.indexOf('\\')>=0
     ||!((KML.equals(type)&&name.endsWith(".kml"))||(KMZ.equals(type)&&name.endsWith(".kmz"))))return false;
   try{
    staged=File.createTempFile("explorer-save-",".tmp",getCacheDir());
    output=new FileOutputStream(staged);
    title=name;mime=type;
    return true;
   }catch(IOException failure){clear();return false;}
  }

  @JavascriptInterface public synchronized boolean append(String encoded){
   if(output==null||encoded==null||encoded.length()>65536)return false;
   try{
    byte[] chunk=Base64.decode(encoded,Base64.DEFAULT);
    output.write(chunk);
    return true;
   }catch(IllegalArgumentException|IOException failure){clear();return false;}
  }

  @JavascriptInterface public synchronized boolean choose(){
   if(output==null||disposed)return false;
   try{output.close();output=null;}catch(IOException failure){clear();return false;}
   choosing=true;
   String requestedName=title,requestedType=mime;
   runOnUiThread(()->{
    if(isFinishing()||isDestroyed()){clear();return;}
    Intent picker=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
      .setType(requestedType).putExtra(Intent.EXTRA_TITLE,requestedName).putExtra(Intent.EXTRA_LOCAL_ONLY,true);
    try{startActivityForResult(picker,SAVE);}
    catch(ActivityNotFoundException failure){clear();saveResult("","Не удалось выбрать место сохранения.");}
   });
   return true;
  }

  @JavascriptInterface public synchronized void abort(){if(!choosing)clear();}

  synchronized void onDestination(Uri uri){
   if(!choosing||staged==null)return;
   File source=staged;
   String fallback=title;
   staged=null;choosing=false;
   if(uri==null||!"content".equals(uri.getScheme())){
    source.delete();
    if(explorer!=null&&!isFinishing())explorer.evaluateJavascript("androidKmlSaveResult(null,null)",null);
    return;
   }
   worker.execute(()->{
    String error="";
    try(InputStream input=new FileInputStream(source);OutputStream file=getContentResolver().openOutputStream(uri,"wt")){
     if(file==null)throw new IOException();
     byte[] chunk=new byte[65536];
     for(int count;(count=input.read(chunk))!=-1;)file.write(chunk,0,count);
    }catch(IOException|RuntimeException failure){error="Не удалось записать файл.";}
    finally{source.delete();}
    String name=error.isEmpty()?destinationName(uri,fallback):"",message=error;
    runOnUiThread(()->saveResult(name,message));
   });
  }

  synchronized void cancel(){disposed=true;abortLdk();clear();}

  private synchronized void clear(){
   if(output!=null){try{output.close();}catch(IOException ignored){}output=null;}
   if(staged!=null){staged.delete();staged=null;}
   choosing=false;
  }
 }
}
