package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The one-pane native library of local marks. */
public final class LocalMarksActivity extends Activity {
 static final String SHOW_ON_MAP="show_marks_on_map";
 private static final int PICK_DEVICE=5101,PICK_DOWNLOADS=5102,IMPORT=5103,PICK_MAP=5104,
   PICK_MEDIA=5105,SAVE_COPY=5106,OPEN_MARK=5107;
 private static final int PAPER=MultiCam.PAPER,INK=MultiCam.INK;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final List<LocalMarksStorage.Entry> path=new ArrayList<>(),items=new ArrayList<>();
 private LocalMarksStorage storage;
 private LocalMarksStorage.Entry clipboard;
 private boolean cut,busy,disposed,maps;
 private long project;
 private String requestedExport,pendingCopy;
 private TextView location,status,activation,insert,projectMarks;
 private Files rows;

 static Intent library(Activity owner,long project){
  return new Intent(owner,LocalMarksActivity.class).putExtra("project",project);
 }

 static Intent mapPicker(Activity owner){
  return new Intent(owner,LocalMarksActivity.class).putExtra("maps",true);
 }

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  project=getIntent().getLongExtra("project",-1);
  maps=getIntent().getBooleanExtra("maps",false);
  if(state==null&&!maps)requestedExport=getIntent().getStringExtra("open_export");
  build();
  try{
   storage=new LocalMarksStorage(this);
   path.add(storage.root());
   if(!maps&&state==null&&getIntent().getBooleanExtra("exports",false))
    for(LocalMarksStorage.Entry row:storage.children(storage.root()))
     if(row.folder&&LocalMarksStorage.EXPORTED.equals(row.name)){path.add(row);break;}
   if(state!=null){
    pendingCopy=state.getString("pendingCopy");
    ArrayList<String> saved=state.getStringArrayList("folders");
    if(saved!=null&&!saved.isEmpty())try{
     restorePath(saved);
    }catch(IOException|RuntimeException unavailable){showError(unavailable);}
    String source=state.getString("clipboard");
    if(source!=null)try{clipboard=storage.restore(source);cut=state.getBoolean("cut");}
    catch(IOException|RuntimeException unavailable){showError(unavailable);}
   }
   String requestedRoot=getIntent().getStringExtra("root");
   if(maps&&state==null&&requestedRoot!=null){
    selectRoot("media".equals(requestedRoot)?PICK_MEDIA:PICK_DOWNLOADS);
    return;
   }
   String markedFolder=getPreferences(0).getString("mapFolderStack",null);
   if(maps&&state==null&&markedFolder!=null)try{
    restorePath(Arrays.asList(markedFolder.split("\n")));
    refresh();
    return;
   }catch(IOException|RuntimeException unavailable){
    getPreferences(0).edit().remove("mapFolderStack").apply();
   }
   String granted=getPreferences(0).getString(treeKey(PICK_DEVICE),null);
   if(state==null&&granted!=null&&(maps||!getIntent().getBooleanExtra("exports",false)&&requestedExport==null))
    try{openTree(Uri.parse(granted));return;}
   catch(IOException|RuntimeException unavailable){showError(unavailable);}
   refresh();
  }catch(IOException failure){showError(failure);}
 }

 private void restorePath(List<String> addresses)throws IOException{
  List<LocalMarksStorage.Entry> restored=new ArrayList<>();
  for(String address:addresses)restored.add(storage.restore(address));
  path.clear();path.addAll(restored);
 }

 private void build(){
  LinearLayout root=column();root.setBackgroundColor(PAPER);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
  header.setBackground(MultiCam.pattern(this,205,0));
  header.setPadding(dp(13),0,dp(13),0);
  header.addView(MapHud.button(this,"menu","Меню локальных меток",this::roots),new LinearLayout.LayoutParams(dp(54),dp(54)));
  LinearLayout headings=column();
  headings.setPadding(dp(12),0,dp(8),0);
  TextView heading=text(maps?"Карты на устройстве":"Локальные метки",23);
  heading.setTypeface(WorkspaceUi.font(this),android.graphics.Typeface.BOLD);
  headings.addView(heading);
  location=text("Мои метки",15);location.setSingleLine(true);
  MultiCam.leading(this,location,"my",18);
  headings.addView(location);
  header.addView(headings,new LinearLayout.LayoutParams(0,-2,1));
  header.addView(MapHud.button(this,"close","Закрыть локальные метки",this::finish),new LinearLayout.LayoutParams(dp(44),dp(54)));
  header.addView(MapHud.button(this,"layer_handle","Действия папки",this::folderMenu),new LinearLayout.LayoutParams(dp(44),dp(54)));
  root.addView(header,new LinearLayout.LayoutParams(-1,dp(78)));

  activation=text("АКТИВИРОВАТЬ",14);
  activation.setGravity(Gravity.CENTER);
  activation.setMinHeight(dp(44));
  activation.setBackground(WorkspaceUi.panel(this,0xff3a482c,0xff56634a,4));
  activation.setOnClickListener(v->pickTree(PICK_DEVICE));
  status=text("",14);status.setPadding(dp(12),dp(8),dp(12),dp(4));
  root.addView(status,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout.LayoutParams activateSize=new LinearLayout.LayoutParams(dp(172),-2);
  activateSize.gravity=Gravity.CENTER_HORIZONTAL;
  root.addView(activation,activateSize);
  TextView chooser=text("Выбрать проводник",15);
  MultiCam.leading(this,chooser,"folder",22);
  chooser.setGravity(Gravity.CENTER_VERTICAL);
  chooser.setPadding(dp(18),0,dp(18),0);
  chooser.setMinHeight(dp(48));
  chooser.setBackground(WorkspaceUi.panel(this,MultiCam.TILE,MultiCam.LINE,8));
  chooser.setOnClickListener(v->chooseBrowser());
  root.addView(chooser,new LinearLayout.LayoutParams(-1,-2));
  insert=text("Вставить здесь",15);insert.setPadding(dp(16),dp(10),dp(16),dp(10));
  MultiCam.leading(this,insert,"paste",23);
  insert.setTextColor(MultiCam.GOLD);
  insert.setOnClickListener(v->paste());
  root.addView(insert,new LinearLayout.LayoutParams(-1,-2));
  projectMarks=WorkspaceUi.button(this,"Метки текущего проекта",this::openProjectMarks);
  root.addView(projectMarks,new LinearLayout.LayoutParams(-1,-2));
  projectMarks.setVisibility(View.GONE);
  ListView list=new ListView(this);list.setDivider(null);
  list.setPadding(dp(14),0,dp(14),dp(12));
  rows=new Files();list.setAdapter(rows);
  list.setOnItemClickListener((parent,view,index,id)->{
   if(busy||index>=items.size())return;
   LocalMarksStorage.Entry entry=items.get(index);
   if(entry.folder){path.add(entry);refresh();}
   else if(maps)chooseMap(entry.document);
   else if(LocalMarksStorage.supported(entry.name))openChoices(entry);
  });
  list.setOnItemLongClickListener((parent,view,index,id)->{
   if(busy||index>=items.size())return false;
   LocalMarksStorage.Entry entry=items.get(index);
   if(!maps&&(entry.folder?storage.canTransferFolder(entry):LocalMarksStorage.supported(entry.name)))fileMenu(entry);
   return true;
  });
  root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  setContentView(root);
 }

 private void chooseBrowser(){
  if(busy)return;
  CenterActionDialog menu=new CenterActionDialog(this,"Открыть файл через").titleIcon("folder");
  menu.command("Память устройства","Запомнить выбранную папку","device",()->pickTree(PICK_DEVICE));
  menu.command("Файлы Android",null,"open",()->pickDocument(maps?PICK_MAP:OPEN_MARK));
  menu.command("Другой файловый менеджер",null,"openwith",()->{
   Intent file=new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE)
     .setType("*/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true);
   launch(Intent.createChooser(file,"Выберите файловый менеджер"),maps?PICK_MAP:OPEN_MARK);
  });
  menu.show();
 }

 private void roots(){
  if(busy||storage==null)return;
  CenterActionDialog menu=new CenterActionDialog(this,maps?"Карты на устройстве":"Локальные метки");
  menu.command("Память устройства",null,"files",()->selectRoot(PICK_DEVICE));
  menu.command("Мои загрузки",null,"files",()->selectRoot(PICK_DOWNLOADS));
  menu.command("Медиафайлы",null,"files",()->selectRoot(PICK_MEDIA));
  if(!maps)menu.command("Мои метки",null,"marks_list",()->{path.clear();path.add(storage.root());refresh();});
  menu.show();
 }

 private void selectRoot(int request){
  String tree=getPreferences(0).getString(treeKey(request),null);
  if(tree==null){pickTree(request);return;}
  try{openTree(Uri.parse(tree));}
  catch(IOException|RuntimeException unavailable){pickTree(request);}
 }

 private void pickTree(int request){
  Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION
      |Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
    .putExtra(Intent.EXTRA_LOCAL_ONLY,true);
  if(Build.VERSION.SDK_INT>=26&&(request==PICK_MEDIA||request==PICK_DOWNLOADS)){
   String folder=request==PICK_MEDIA?"primary:Android/media":"primary:Download";
   intent.putExtra("android.provider.extra.INITIAL_URI",
     DocumentsContract.buildDocumentUri("com.android.externalstorage.documents",folder));
  }
  launch(intent,request);
 }

 private void launch(Intent intent,int request){
  try{startActivityForResult(intent,request);}
  catch(android.content.ActivityNotFoundException unavailable){showError(new IOException("Android не нашёл средство выбора файлов"));}
 }

 private void chooseMap(Uri uri){
  if(uri==null)return;
  if(current().document!=null&&current().document.getAuthority().equals(uri.getAuthority())
      &&uri.getPathSegments().size()>=4&&"tree".equals(uri.getPathSegments().get(0))){
   getPreferences(0).edit().putString("mapFolderStack",android.text.TextUtils.join("\n",addresses())).apply();
  }
  setResult(RESULT_OK,new Intent().setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  finish();
 }

 private static String treeKey(int request){
  if(request==PICK_MEDIA)return "mediaTree";
  return request==PICK_DOWNLOADS?"downloadTree":"deviceTree";
 }
 private void openTree(Uri uri)throws IOException{
  LocalMarksStorage.Entry tree=storage.tree(uri);
  path.clear();path.add(tree);refresh();
 }

 @Override protected void onActivityResult(int request,int result,Intent intent){
  super.onActivityResult(request,result,intent);
  if(request==SAVE_COPY){
   String source=pendingCopy;
   pendingCopy=null;
   if(source!=null&&result==RESULT_OK&&intent!=null&&intent.getData()!=null&&storage!=null)
    run(()->storage.saveCopy(storage.restore(source),intent.getData()),name->status.setText("Копия сохранена · "+name));
   return;
  }
  if(result!=RESULT_OK||storage==null)return;
  if(intent==null){status.setText("Проводник не вернул файл");return;}
  android.content.ClipData clip=intent.getClipData();
  if(clip!=null&&clip.getItemCount()>1){status.setText("Выберите один файл");return;}
  Uri uri=intent.getData()!=null?intent.getData():clip!=null&&clip.getItemCount()==1?clip.getItemAt(0).getUri():null;
  if(uri==null||!"content".equals(uri.getScheme())){status.setText("Нет доступа к файлу. Выберите его через Файлы Android.");return;}
  if(request==OPEN_MARK){
   try{
    String name=DeviceMapImport.name(this,uri);
    if(!LocalMarksStorage.supported(name))throw new IOException("Формат меток не поддерживается: "+name);
    openChoices(new LocalMarksStorage.Entry(null,uri,name,false));
   }catch(IOException|RuntimeException failure){showError(failure);}
   return;
  }
  if(request==PICK_DEVICE||request==PICK_DOWNLOADS||request==PICK_MEDIA){
   try{
    if((intent.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)
     throw new IOException("Система не предоставила доступ к выбранной папке");
    openTree(uri);
    if((intent.getFlags()&Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)!=0){
     if((intent.getFlags()&Intent.FLAG_GRANT_WRITE_URI_PERMISSION)!=0)
      getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
     else getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
     android.content.SharedPreferences.Editor prefs=getPreferences(0).edit().putString(treeKey(request),uri.toString());
     if(request==PICK_DEVICE)prefs.remove("mapFolderStack");
     prefs.apply();
    }
   }catch(IOException|RuntimeException failure){showError(failure);}
  }else if(request==PICK_MAP)chooseMap(uri);
  else if(request==IMPORT){
   LocalMarksStorage.Entry parent=current();
   run(()->storage.importDocument(parent.address().equals(storage.root().address())
     ?storage.restore(new java.io.File(storage.root().file,LocalMarksStorage.IMPORTED).getPath()):parent,uri),file->refresh());
  }
 }

 private void folderMenu(){
  if(busy||storage==null)return;
  CenterActionDialog menu=new CenterActionDialog(this,current().name).titleIcon("my");
  if(maps){
   menu.command("Память устройства",null,"files",()->pickTree(PICK_DEVICE));
   menu.command("Файлы Android",null,"center_open_with",()->pickDocument(PICK_MAP));
   menu.show();
   return;
  }
  menu.command("Создать папку",null,"files",this::createFolder);
  menu.command("Импортировать",null,"center_open_with",()->pickDocument(IMPORT));
  menu.command("Расположение папки",null,"layer_details",this::folderLocation);
  if(clipboard!=null)menu.command("Вставить здесь",null,"clipboard",this::paste);
  if(project>0)menu.command("Объекты проекта",null,"marks_list",this::openProjectMarks);
  menu.show();
 }

 private void openProjectMarks(){
  if(busy||project<=0)return;
  setResult(RESULT_OK);
  ObjectManagerActivity.openFolder(this,project,"");
 }

 private void folderLocation(){
  LocalMarksStorage.Entry folder=current();
  String address=folder.address();
  if(folder.document!=null&&"com.android.externalstorage.documents".equals(folder.document.getAuthority())){
   String id=DocumentsContract.getDocumentId(folder.document);
   if(id.startsWith("primary:"))address="Память устройства / "+id.substring("primary:".length());
  }
  TextView path=text(address,16);
  path.setPadding(dp(20),dp(12),dp(20),dp(12));
  path.setTextIsSelectable(true);
  WorkspaceUi.showDialog(this,WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
   .setTitle(folder.name).setView(path).setPositiveButton("Закрыть",null)));
 }

 private void pickDocument(int request){
  launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
    .putExtra(Intent.EXTRA_LOCAL_ONLY,true),request);
 }

 private void createFolder(){
  EditText input=new EditText(this);input.setSingleLine(true);
  input.setHint("Имя");
  LocalMarksStorage.Entry parent=current();
  WorkspaceUi.showDialog(this,WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
    .setTitle("Создать папку").setView(input).setNegativeButton("Отмена",null)
    .setPositiveButton("OK",(dialog,button)->{
     String name=input.getText().toString();
     run(()->storage.folder(parent,name),folder->refresh());
    })));
 }

 private static String fileGlyph(LocalMarksStorage.Entry file){
  if(file.folder)return "folder";
  String name=file.name.toLowerCase(java.util.Locale.ROOT);
  if(name.endsWith(".ldk"))return "ldk";
  if(name.endsWith(".kmz")||name.endsWith(".kml"))return "kmz";
  return "details";
 }

 private void fileMenu(LocalMarksStorage.Entry file){
  CenterActionDialog menu=new CenterActionDialog(this,file.name).titleIcon(fileGlyph(file));
  menu.command("Открыть",null,"center_open_with",()->{
   if(file.folder){path.add(file);refresh();}else openFile(file);
  });
  if(!file.folder&&project>0)
   menu.command("Показать на карте",null,"maps",()->showOnMap(file));
  if(!file.folder&&LocalMarksStorage.isKmz(file.name))
   menu.command("Редактировать исходный KMZ",null,"edit",()->editSource(file));
  if(!file.folder)menu.command("Сохранить копию…",null,"center_copy",()->pickCopy(file));
  menu.command("Переименовать",null,"layer_details",()->rename(file));
  menu.command("Копировать",null,"center_copy",()->select(file,false));
  menu.command("Вырезать",null,"center_copy",()->select(file,true));
  menu.show();
 }

 private void pickCopy(LocalMarksStorage.Entry file){
  pendingCopy=file.address();
  launch(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
    .setType(LocalMarksStorage.mime(file.name)).putExtra(Intent.EXTRA_TITLE,file.name)
    .putExtra(Intent.EXTRA_LOCAL_ONLY,true),SAVE_COPY);
 }

 private void rename(LocalMarksStorage.Entry file){
  EditText input=new EditText(this);
  input.setSingleLine(true);
  input.setText(file.name);
  input.setHint("Имя");
  LocalMarksStorage.Entry parent=current();
  WorkspaceUi.showDialog(this,WorkspaceUi.recordedSettingsDialog(this,WorkspaceUi.recordedSettingsBuilder(this)
   .setTitle("Переименовать").setView(input).setNegativeButton("Отмена",null)
   .setPositiveButton("OK",(dialog,which)->{
    String name=input.getText().toString();
    run(()->storage.rename(parent,file,name),renamed->{
     if(clipboard!=null&&clipboard.address().equals(file.address()))clipboard=renamed;
     refresh();
    });
   })));
 }

 private void select(LocalMarksStorage.Entry file,boolean move){
  clipboard=file;cut=move;
  insert.setVisibility(View.VISIBLE);
 }

 private void paste(){
  if(busy||clipboard==null)return;
  LocalMarksStorage.Entry source=clipboard,parent=current();
  boolean move=cut;
  run(()->storage.transfer(source,parent,move),file->{clipboard=null;refresh();});
 }

 private void openChoices(LocalMarksStorage.Entry file){
  CenterActionDialog menu=new CenterActionDialog(this,file.name).titleIcon(fileGlyph(file));
  if(project>0)menu.command("Показать на карте","Добавить в текущий проект","filemap",()->showOnMap(file));
  menu.command("Открыть отдельно","В отдельном проекте","open",()->openFile(file));
  menu.show();
 }

 private void openFile(LocalMarksStorage.Entry file){
  run(()->{
   try(InputStream input=storage.open(file)){
    KmlProject doc=ObjectExchange.read(input,LocalMarksStorage.isKmz(file.name));
    if(file.name.toLowerCase(java.util.Locale.ROOT).endsWith(".ldk"))ObjectProjectTransfer.groupArchive(doc,file.name);
    ProjectStore store=new ProjectStore(this);
    try{return store.insert(doc,file.name);}finally{store.close();}
   }
  },id->{LocalMapActivity.open(this,id);finish();});
 }

 private void editSource(LocalMarksStorage.Entry file){
  run(()->{
   ProjectStore store=new ProjectStore(this);
   try{
    Intent editor=new Intent(this,ObjectManagerActivity.class);
    LocalMarksStorage.OpenedKmz source=storage.openKmz(file);
    editor.putExtra("project",store.insert(source.project,file.name));
    return editor.putExtra("kmzSource",file.address()).putExtra("kmzName",file.name)
      .putExtra("kmzRevision",source.revision);
   }finally{
    store.close();
   }
  },this::startActivity);
 }

 private void showOnMap(LocalMarksStorage.Entry file){
  run(()->{
   KmlProject source;
   try(InputStream input=storage.open(file)){
    source=ObjectExchange.read(input,LocalMarksStorage.isKmz(file.name));
   }
   ProjectStore store=new ProjectStore(this);
   try{
    android.database.sqlite.SQLiteDatabase db=store.getWritableDatabase();
    db.beginTransaction();
    try{
     KmlProject destination=store.load(project);
     ObjectProjectTransfer.appendArchive(source,destination,file.name);
     ProjectWrites.savePreservingAssets(store,project,destination);
     db.setTransactionSuccessful();
    }finally{db.endTransaction();}
   }finally{store.close();}
   return new Intent().putExtra(SHOW_ON_MAP,true);
  },result->{setResult(RESULT_OK,result);finish();});
 }

 private LocalMarksStorage.Entry current(){return path.get(path.size()-1);}

 private void refresh(){
  LocalMarksStorage.Entry folder=current();
  boolean ownRoot=folder.address().equals(storage.root().address());
  location.setText(maps&&ownRoot?"Память устройства":folder.name);
  insert.setVisibility(clipboard==null?View.GONE:View.VISIBLE);
  projectMarks.setVisibility(!maps&&project>0&&storage.isUnsorted(folder)?View.VISIBLE:View.GONE);
  activation.setVisibility(ownRoot&&(maps||getPreferences(0).getString("deviceTree",null)==null)?View.VISIBLE:View.GONE);
  items.clear();rows.notifyDataSetChanged();
  run(()->maps&&ownRoot?java.util.Collections.<LocalMarksStorage.Entry>emptyList():storage.children(folder),result->{
   for(LocalMarksStorage.Entry entry:result){
    if(entry.folder||entry.name!=null&&(maps?DeviceMapImport.supports(entry.name):LocalMarksStorage.supported(entry.name)))
     items.add(entry);
   }
   rows.notifyDataSetChanged();
   status.setText(activation.getVisibility()==View.VISIBLE?"Вы не предоставили приложению право доступа к файлам.":
     items.isEmpty()?"Папка пуста.":"");
   String pending=requestedExport;
   requestedExport=null;
   if(pending!=null)for(LocalMarksStorage.Entry entry:result){
    if(!entry.folder&&entry.name.equals(pending)){openFile(entry);break;}
   }
  });
 }

 private interface Task<T>{T run()throws IOException;}
 private interface Result<T>{void accept(T result);}
 private <T> void run(Task<T> task,Result<T> done){
  if(busy)return;
  busy=true;
  worker.execute(()->{
   try{
    T value=task.run();
    runOnUiThread(()->{if(!disposed){busy=false;done.accept(value);}});
   }catch(IOException|RuntimeException failure){runOnUiThread(()->{if(!disposed){busy=false;showError(failure);}});}
  });
 }

 private void showError(Exception failure){
  status.setText(failure.getMessage()==null?"Не удалось выполнить действие":failure.getMessage());
 }

 @Override public void onBackPressed(){
  if(busy)return;
  if(path.size()>1){path.remove(path.size()-1);refresh();}
  else finish();
 }

 @Override protected void onSaveInstanceState(Bundle state){
  super.onSaveInstanceState(state);
  state.putStringArrayList("folders",addresses());
  state.putString("pendingCopy",pendingCopy);
  if(clipboard!=null){state.putString("clipboard",clipboard.address());state.putBoolean("cut",cut);}
 }

 private ArrayList<String> addresses(){
  ArrayList<String> addresses=new ArrayList<>();
  for(LocalMarksStorage.Entry folder:path)addresses.add(folder.address());
  return addresses;
 }

 @Override protected void onDestroy(){disposed=true;worker.shutdown();super.onDestroy();}

 private LinearLayout column(){LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);return layout;}
 private int dp(int value){return WorkspaceUi.dp(this,value);}
 private TextView text(String value,int sp){
  TextView item=new TextView(this);item.setText(value);item.setTextSize(sp);item.setTextColor(INK);
  item.setTypeface(WorkspaceUi.font(this));return item;
 }

 private final class Files extends BaseAdapter {
  @Override public int getCount(){return items.size();}
  @Override public Object getItem(int position){return items.get(position);}
  @Override public long getItemId(int position){return position;}
  @Override public View getView(int position,View converted,ViewGroup parent){
   LocalMarksStorage.Entry entry=items.get(position);
   LinearLayout row=new LinearLayout(LocalMarksActivity.this);
   row.setGravity(Gravity.CENTER_VERTICAL);row.setMinimumHeight(dp(64));
   row.setBackground(new android.graphics.drawable.InsetDrawable(
     WorkspaceUi.panel(LocalMarksActivity.this,0xff273222,MultiCam.LINE,6),0,dp(1),0,dp(1)));
   row.setPadding(dp(18),0,dp(15),0);
   String glyph="folder";
   if(!entry.folder){
    glyph=fileGlyph(entry);
   }else if(LocalMarksStorage.IMPORTED.equals(entry.name))glyph="down";
   else if(LocalMarksStorage.EXPORTED.equals(entry.name))glyph="out";
   else if(LocalMarksStorage.UNSORTED.equals(entry.name))glyph="unsorted";
   android.graphics.drawable.Drawable icon=MapHud.controlIcon(LocalMarksActivity.this,glyph);
   android.widget.ImageView picture=new android.widget.ImageView(LocalMarksActivity.this);
   picture.setImageDrawable(icon);
   picture.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   LinearLayout.LayoutParams pictureSize=new LinearLayout.LayoutParams(dp(38),dp(38));
   pictureSize.rightMargin=dp(16);
   row.addView(picture,pictureSize);
   LinearLayout labels=column();
   TextView name=text(entry.name,16);
   name.setTypeface(WorkspaceUi.font(LocalMarksActivity.this),android.graphics.Typeface.BOLD);
   labels.addView(name);
   if(!entry.details.isEmpty())labels.addView(text(entry.details,12));
   row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
   if(entry.folder){
    android.widget.ImageView arrow=new android.widget.ImageView(LocalMarksActivity.this);
    arrow.setImageDrawable(MultiCam.icon(LocalMarksActivity.this,"next"));
    arrow.setAlpha(.65f);
    row.addView(arrow,new LinearLayout.LayoutParams(dp(18),dp(18)));
   }
   return row;
  }
 }
}
