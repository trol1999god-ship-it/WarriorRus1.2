package org.rabochaya.projects;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Entry point for the workspace and for a file chosen in another Android app. */
public final class OwnedHomeActivity extends Activity {
 private static final int OPEN_RASTER=4710;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private volatile boolean disposed;
 private boolean busy,rasterOpened;
 private TextView status;
 private LinearLayout root;

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  root=new LinearLayout(this);
  root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(20,20,20,20);
  root.setBackgroundColor(MultiCam.PAPER);
  setContentView(root);
  status=new TextView(this);
  status.setTextColor(-1);
  root.addView(status);
  rasterOpened=state!=null&&state.getBoolean("raster_opened");
  if(!rasterOpened)open();
 }

 private void open(){
  if(busy)return;
  boolean fromFile=Intent.ACTION_VIEW.equals(getIntent().getAction());
  busy=true;
  status.setText(fromFile?"Открытие файла…":"Открытие рабочей карты…");
  worker.execute(()->{
   try{
    if(fromFile)openFile(getIntent());
    else showProject(ProjectSession.current(this));
   }catch(Exception failure){
    runOnUiThread(()->{
     if(disposed||isFinishing())return;
     busy=false;
     status.setText((fromFile?"Не удалось открыть файл: ":"Не удалось открыть карту: ")+failure.getMessage());
     if(root.getChildCount()==1){
      button(fromFile?"Закрыть":"Повторить",fromFile?this::finish:this::open);
      if(!fromFile)button("Проекты и файлы KML/KMZ",()->startActivity(new Intent()
        .setClassName(this,"org.rabochaya.projects.ProjectsActivity")));
     }
    });
   }
  });
 }

 private void openFile(Intent intent)throws IOException{
  Uri uri=intent.getData();
  if(uri==null||!"content".equals(uri.getScheme())||uri.getAuthority()==null||
    uri.getAuthority().startsWith(getPackageName()+".")||
    (intent.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)
   throw new IOException("Откройте документ из файлового менеджера с доступом на чтение");
  String name=DeviceMapImport.name(this,uri);
  String lower=name.toLowerCase(Locale.ROOT);
  if(LocalMarksStorage.supported(name)||lower.endsWith(".wpt")||lower.endsWith(".plt")){
   KmlProject project;
   try(InputStream input=getContentResolver().openInputStream(uri)){
    if(input==null)throw new IOException("Документ недоступен");
    project=ObjectExchange.read(input,LocalMarksStorage.isKmz(name));
   }
   if(lower.endsWith(".ldk"))ObjectProjectTransfer.groupArchive(project,name);
   if(disposed||isFinishing())return;
   ProjectStore store=new ProjectStore(this);
   try{showProject(store.insert(project,name));}
   finally{store.close();}
  }else if(DeviceMapImport.supports(name)||lower.endsWith(".hgt")){
   long project=ProjectSession.current(this);
   runOnUiThread(()->{
    if(disposed||isFinishing())return;
    rasterOpened=true;
    // Keep the receiver of the temporary read grant alive while the import screen is open.
    startActivityForResult(new Intent(this,LocalMapActivity.class).setData(uri)
      .putExtra("project",project).putExtra(LocalMapActivity.EXTERNAL_MAP_NAME,name),OPEN_RASTER);
   });
  }else throw new IOException("Неподдерживаемый формат: "+name);
 }

 private void showProject(long project){
  runOnUiThread(()->{if(!disposed&&!isFinishing()){LocalMapActivity.open(this,project);finish();}});
 }

 private void button(String title,Runnable action){
  Button button=new Button(this);
  button.setText(title);
  button.setAllCaps(false);
  root.addView(button);
  button.setOnClickListener(v->{if(!busy)action.run();});
 }

 @Override protected void onSaveInstanceState(Bundle state){
  state.putBoolean("raster_opened",rasterOpened);
  super.onSaveInstanceState(state);
 }

 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==OPEN_RASTER)finish();
 }

 @Override protected void onDestroy(){
  disposed=true;
  worker.shutdown();
  super.onDestroy();
 }
}
