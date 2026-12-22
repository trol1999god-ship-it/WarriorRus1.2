package org.rabochaya.projects;

import android.app.*;import android.net.Uri;import android.content.*;import android.os.Bundle;import android.view.*;import android.widget.*;
import org.w3c.dom.Element;import java.io.*;import java.util.*;import java.util.concurrent.*;

/** Local per-project folders and batch operations; file import/export remains in ProjectsActivity. */
public final class ObjectManagerActivity extends Activity {
 private static final String SELECTION_SESSION=UUID.randomUUID().toString();private Bundle pendingSelection;

 private static final int PICK_SVG = 4801;
 private Bundle pendingSvg, pendingIconLibrary;
 private static final int PICK_LIBRARY_ICON = 4802;
 private ObjectFormDraft pendingForm;private FormUi activeForm;
 private ObjectMoveDraft pendingMove,moveDraft;private AlertDialog moveDialog;
 private ObjectMoveDraft pendingChooser,chooserDraft;private AlertDialog chooserDialog;private int chooserFirst,chooserTop;private android.os.Parcelable chooserListState;
 private ObjectConfirmationDraft pendingConfirmation,confirmationDraft;private AlertDialog confirmationDialog;
 private ObjectEditorDraft pendingEditor,editorDraft;private EditText editorInput;private AlertDialog editorDialog;
 private long project;private String folder="",expected;private Element snapshot;private List<ObjectTree.Row> rows=Collections.emptyList();
 private ObjectListing listing;private ObjectListing.Options viewOptions=ObjectListing.Options.defaults();private Button searchButton,dateButton;private TextView selectionInfo,viewInfo;private final Set<String> shownKeys=new HashSet<>();
 private final Set<String> selected=new LinkedHashSet<>();private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private boolean dual,rightActive;
 private Pane leftPane,rightPane;
 private LinearLayout transferBar;
 private Button moveAcross,copyAcross,singleMode,dualMode;
 private Bundle pendingOther;
 private String breadcrumbRevision;
 private AlertDialog breadcrumbDialog;
 private static final String FAST_SCROLL="manager_fast_scroll";
 private boolean busy,disposed,refreshOnResume;private String initialFolderId;private TextView status,path;private Button actions,up;private ListView list;private Rows adapter;
 private String kmzSource,kmzName;
 private byte[] kmzRevision;
 private Button saveKmz;
 public static void open(Activity parent,long project){parent.startActivity(new Intent(parent,ObjectManagerActivity.class).putExtra("project",project));}
 static void openFileManager(Activity parent,long project){
  parent.startActivity(new Intent(parent,ObjectManagerActivity.class).putExtra("project",project)
    .putExtra("fileManager",true));
 }
 public static void openFolder(Activity parent,long project,String folderId) {
  parent.startActivity(new Intent(parent,ObjectManagerActivity.class).putExtra("project",project)
    .putExtra("initialFolderId",folderId));
 }
 static void moveMark(Activity parent,long project,Element mark){
  parent.startActivity(new Intent(parent,ObjectManagerActivity.class).putExtra("project",project)
    .putExtra("moveMarkId",mark.getAttribute("id")).putExtra("moveMarkRevision",ObjectTree.nodeToken(mark)));
 }
 protected void onCreate(Bundle state){setTheme((getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);super.onCreate(state);project=getIntent().getLongExtra("project",-1);
  kmzSource=getIntent().getStringExtra("kmzSource");
  kmzName=getIntent().getStringExtra("kmzName");
  kmzRevision=state==null?getIntent().getByteArrayExtra("kmzRevision"):state.getByteArray("kmzRevision");
  initialFolderId=state==null?getIntent().getStringExtra("initialFolderId"):state.getString("initialFolderId");
  dual=viewPrefs().getBoolean("dual",false);
  rightActive=dual&&state!=null&&state.getBoolean("rightActive");
  pendingOther=state==null?null:state.getBundle("otherPane");
  breadcrumbRevision=state==null?null:state.getString("breadcrumbRevision");
  restoreView();if(state!=null){if(state.getLong("viewProject",-1)==project){folder=state.getString("folder","");expected=state.getString("token");pendingSvg=state.getBundle("svg");pendingIconLibrary=state.getBundle("iconLibrary");}pendingEditor=readEditor(state.getBundle("editor"));pendingSelection=state.getBundle("selection");pendingForm=readForm(state.getBundle("form"));pendingMove=readMove(state.getBundle("move"));pendingChooser=readMove(state.getBundle("chooser"));if(state.getBundle("chooser")!=null){chooserFirst=Math.max(0,Math.min(9999,state.getBundle("chooser").getInt("first")));chooserTop=Math.max(-10000,Math.min(10000,state.getBundle("chooser").getInt("top")));chooserListState=state.getBundle("chooser").getParcelable("listState");}pendingConfirmation=readConfirmation(state.getBundle("confirmation"));}
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(12,12,12,12);setContentView(root);watchFont(root);
  LinearLayout header=new LinearLayout(this);header.setOrientation(LinearLayout.VERTICAL);ScrollView headerScroll=new ScrollView(this){protected void onMeasure(int width,int height){int available=View.MeasureSpec.getSize(height);int limit=Math.max(WorkspaceUi.dp(ObjectManagerActivity.this,48),available-WorkspaceUi.dp(ObjectManagerActivity.this,192));super.onMeasure(width,View.MeasureSpec.makeMeasureSpec(limit,View.MeasureSpec.AT_MOST));}};headerScroll.addView(header);root.addView(headerScroll,new LinearLayout.LayoutParams(-1,-2));
  boolean fileManager=getIntent().getBooleanExtra("fileManager",false);
  TextView title=new TextView(this);title.setText(fileManager?"Проводник":"Объекты проекта");title.setTextSize(21);header.addView(title);
  path=breadcrumbView(()->openBreadcrumbs(activePane()));header.addView(path);viewInfo=new TextView(this);viewInfo.setMaxLines(2);viewInfo.setEllipsize(android.text.TextUtils.TruncateAt.END);header.addView(viewInfo);selectionInfo=new TextView(this);header.addView(selectionInfo);status=new TextView(this);header.addView(status);
  LinearLayout bar=new LinearLayout(this);root.addView(bar);up=button(bar,"Вверх",()->parent());actions=button(bar,"Действия",()->menu());button(bar,"Закрыть",()->finish());
  searchButton=button(header,"Поиск и фильтры",()->searchOptions());dateButton=button(header,"Даты KML",()->dateOptions());
  LinearLayout modeBar=new LinearLayout(this);
  header.addView(modeBar,0);
  singleMode=button(modeBar,"1 список",()->setDual(false));
  dualMode=button(modeBar,"2 панели",()->setDual(true));
  if(fileManager)button(modeBar,"KML/KMZ",()->startActivity(new Intent(this,KmlExplorerActivity.class)));
  LinearLayout panes=new LinearLayout(this);
  root.addView(panes,new LinearLayout.LayoutParams(-1,0,1));
  leftPane=new Pane(panes,false);
  rightPane=new Pane(panes,true);
  bindActivePane();
  transferBar=new LinearLayout(this);
  root.addView(transferBar);
  moveAcross=button(transferBar,"Перенести →",()->transfer(true));
  copyAcross=button(transferBar,"Копировать →",()->transfer(false));
  updatePaneControls();
  if(kmzSource!=null)saveKmz=button(root,"Сохранить в KMZ",this::confirmKmzSave);
  button(root,"Проекты, импорт и экспорт",()->{refreshOnResume=true;getSharedPreferences("org.rabochaya.projects.ProjectsActivity",0).edit().putLong("project",project).putString("folder","").commit();startActivity(new Intent().setClassName(this,"org.rabochaya.projects.ProjectsActivity"));});
  load();
 }

 private void confirmKmzSave(){
  dialog().setTitle("Сохранить в исходный KMZ?").setMessage(kmzName)
    .setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->saveSourceKmz()).show();
 }

 private void saveSourceKmz(){
  if(busy||snapshot==null)return;
  byte[] revision=kmzRevision;
  enabled(false);
  status.setText("Сохранение KMZ…");
  worker.execute(()->{
   ProjectStore store=new ProjectStore(this);
   try{
    LocalMarksStorage files=new LocalMarksStorage(this);
    byte[] saved=files.saveKmz(files.restore(kmzSource),revision,store.load(project));
    runOnUiThread(()->{
     if(disposed)return;
     kmzRevision=saved;
     enabled(true);
     status.setText("KMZ сохранён");
    });
   }catch(IOException|RuntimeException failure){
    runOnUiThread(()->{
     if(disposed)return;
     enabled(true);
     status.setText("KMZ не сохранён. Правки остались в проекте.");
     notice(failure.getMessage());
    });
   }finally{store.close();}
  });
 }
 private final class Pane {
  final LinearLayout body;
  final Button heading;
  final TextView breadcrumb,emptyFolder;
  final ListView files;
  final Rows cells;
  final boolean right;
  String location="",revision,folderId="";
  ObjectListing.Options options=ObjectListing.Options.defaults();
  final Set<String> selection=new LinkedHashSet<>();
  final List<ObjectTree.Row> contents=new ArrayList<>();
  Pane(LinearLayout parent,boolean right){
   this.right=right;
   body=new LinearLayout(ObjectManagerActivity.this);
   body.setOrientation(LinearLayout.VERTICAL);
   parent.addView(body,new LinearLayout.LayoutParams(0,-1,1));
   heading=button(body,right?"Куда":"Откуда",()->activate(this));
   breadcrumb=breadcrumbView(()->openBreadcrumbs(this));
   body.addView(breadcrumb);
   files=new ListView(ObjectManagerActivity.this);
   files.setFastScrollEnabled(viewPrefs().getBoolean(FAST_SCROLL,false));
   cells=new Rows(this);
   files.setAdapter(cells);
   FrameLayout content=new FrameLayout(ObjectManagerActivity.this);
   body.addView(content,new LinearLayout.LayoutParams(-1,0,1));
   content.addView(files,new FrameLayout.LayoutParams(-1,-1));
   emptyFolder=new TextView(ObjectManagerActivity.this);
   emptyFolder.setText("Папка пуста.");
   emptyFolder.setVisibility(View.GONE);
   content.addView(emptyFolder,new FrameLayout.LayoutParams(-1,-2));
  }
  void showEmptyFolder(boolean empty, ObjectListing.Options viewOptions){
   emptyFolder.setVisibility(empty&&!viewOptions.filtered()?View.VISIBLE:View.GONE);
  }
 }
 private Pane activePane(){return rightActive?rightPane:leftPane;}
 private Pane otherPane(){return rightActive?leftPane:rightPane;}
 private void bindActivePane(){
  list=activePane().files;
  adapter=activePane().cells;
 }
 private void activate(Pane pane){
  if(busy||listing==null||pane==activePane())return;
  Pane old=activePane();
  rememberView();
  old.location=folder;
  old.revision=expected;
  old.folderId=folder.isEmpty()?"":listing.get(folder).row.element.getAttribute("id");
  old.options=viewOptions;
  old.selection.clear();
  old.selection.addAll(selected);
  rightActive=pane.right;
  folder=pane.location;
  viewOptions=pane.options;
  selected.clear();
  selected.addAll(pane.selection);
  bindActivePane();
  rememberView();
  render();
 }
 private void setDual(boolean value){
  if(dual==value||busy||listing==null)return;
  if(!value)activate(leftPane);
  dual=value;
  viewPrefs().edit().putBoolean("dual",value).apply();
  render();
 }
 private void updatePaneControls(){
  rightPane.body.setVisibility(dual?View.VISIBLE:View.GONE);
  leftPane.heading.setVisibility(dual?View.VISIBLE:View.GONE);
  leftPane.breadcrumb.setVisibility(dual?View.VISIBLE:View.GONE);
  path.setVisibility(dual?View.GONE:View.VISIBLE);
  transferBar.setVisibility(dual?View.VISIBLE:View.GONE);
  singleMode.setEnabled(!busy&&dual);
  dualMode.setEnabled(!busy&&!dual);
  moveAcross.setText(rightActive?"← Перенести":"Перенести →");
  copyAcross.setText(rightActive?"← Копировать":"Копировать →");
  boolean canTransfer=dual&&!busy&&!selected.isEmpty();
  moveAcross.setEnabled(canTransfer);
  copyAcross.setEnabled(canTransfer);
 }
 private void renderPanes(){
  updatePaneControls();
  activePane().showEmptyFolder(visible.isEmpty(),viewOptions);
  if(!dual)return;
  Pane other=otherPane();
  if(!expected.equals(other.revision)){
   String next=other.revision==null?folder:"";
   if(other.revision!=null&&!other.folderId.isEmpty()){
    String found=null;
    for(ObjectTree.Row row:rows){
     if(row.folder&&other.folderId.equals(row.element.getAttribute("id"))){
      if(found!=null){found=null;break;}
      found=row.key;
     }
    }
    if(found!=null)next=found;
   }
   other.location=next;
   other.folderId=next.isEmpty()?"":listing.get(next).row.element.getAttribute("id");
   other.selection.clear();
   other.revision=expected;
  }
  other.contents.clear();
  for(ObjectListing.Item item:listing.select(other.location,other.options))other.contents.add(item.row);
  for(Pane pane:new Pane[]{leftPane,rightPane}){
   String here=pane==activePane()?folder:pane.location;
   String label=here.isEmpty()?"Корень проекта":listing.get(here).row.name;
   pane.breadcrumb.setText(breadcrumbText(here));
   pane.heading.setText((pane.right?"Куда":"Откуда")+" · "+label);
   pane.heading.setTypeface(WorkspaceUi.font(this),pane==activePane()?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL);
   pane.heading.setSelected(pane==activePane());
  }
  other.showEmptyFolder(other.contents.isEmpty(),other.options);
  other.cells.notifyDataSetChanged();
 }
 private TextView breadcrumbView(Runnable action){
  TextView view=new TextView(this);
  view.setGravity(Gravity.CENTER_VERTICAL);
  view.setHeight(WorkspaceUi.dp(this,44));
  view.setSingleLine(true);
  view.setHorizontallyScrolling(true);
  view.setFocusable(true);
  view.setBackgroundResource(android.R.drawable.list_selector_background);
  view.setOnClickListener(v->action.run());
  return view;
 }
 private List<String> folderKeys(String location){
  List<String> keys=new ArrayList<>();
  while(!location.isEmpty()){
   keys.add(location);
   location=listing.get(location).row.parent;
  }
  keys.add("");
  Collections.reverse(keys);
  return keys;
 }
 private String folderName(String key){
  return key.isEmpty()?"Корень проекта":listing.get(key).row.name;
 }
 private String breadcrumbText(String location){
  List<String> labels=new ArrayList<>();
  for(String key:folderKeys(location))labels.add(folderName(key));
  return android.text.TextUtils.join("  ›  ",labels);
 }
 private void openBreadcrumbs(Pane pane){
  if(busy||listing==null||breadcrumbDialog!=null)return;
  activate(pane);
  final List<String> keys=folderKeys(folder);
  String[] labels=new String[keys.size()];
  for(int i=0;i<labels.length;i++)labels[i]=folderName(keys.get(i));
  final String token=expected;
  breadcrumbRevision=token;
  AlertDialog chooser=dialog().setTitle("Перейти к папке").setItems(labels,(d,index)->{
   if(!busy&&token.equals(expected)&&pane==activePane())navigate(keys.get(index));
  }).create();
  breadcrumbDialog=chooser;
  chooser.setOnDismissListener(d->{
   if(breadcrumbDialog==chooser){breadcrumbDialog=null;breadcrumbRevision=null;}
  });
  chooser.show();
  styleDialog(chooser);
 }
 private void restoreBreadcrumbs(){
  String revision=breadcrumbRevision;
  breadcrumbRevision=null;
  if(revision!=null&&revision.equals(expected))openBreadcrumbs(activePane());
 }
 private void transfer(boolean cut){
  if(!dual||busy||snapshot==null)return;
  List<String> keys=selection();
  if(keys==null)return;
  String token=expected;
  Pane target=otherPane();
  enabled(false);
  worker.execute(()->{
   ProjectStore store=new ProjectStore(this);
   try{
    String stamp=ObjectClipboardWrites.captureForPaste(store,project,cut,keys,token);
    runOnUiThread(()->{
     if(disposed)return;
     enabled(true);
     activate(target);
     paste(stamp);
    });
   }catch(Exception failure){clipboardError(failure);}finally{store.close();}
  });
 }
 private EditText input(){EditText field=new EditText(this);field.setImeOptions(field.getImeOptions()|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN);return field;}
 private ScrollView scroll(View child){ScrollView scroll=new ScrollView(this);scroll.addView(child);return scroll;}
 private void font(View view){if(view instanceof TextView){TextView text=(TextView)view;android.graphics.Typeface expected=WorkspaceUi.styledFont(this,text.getTypeface());if(!expected.equals(text.getTypeface()))text.setTypeface(expected);}if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)font(group.getChildAt(i));}}
 private void watchFont(View root){root.getViewTreeObserver().addOnGlobalLayoutListener(()->font(root));font(root);}
 private void dialogPadding(View view,Map<View,int[]> saved){saved.put(view,new int[]{view.getPaddingLeft(),view.getPaddingTop(),view.getPaddingRight(),view.getPaddingBottom(),view instanceof EditText?((EditText)view).getMinLines():-1});if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)dialogPadding(group.getChildAt(i),saved);}}
 private void styleDialog(AlertDialog dialog){
  View decor=dialog.getWindow().getDecorView();watchFont(decor);
  View custom=decor.findViewById(android.R.id.custom);if(custom==null)return;
  Map<View,int[]> saved=new LinkedHashMap<>();dialogPadding(custom,saved);boolean editable=false;for(View view:saved.keySet())if(view instanceof EditText)editable=true;if(!editable)return;
  View title=decor.findViewById(getResources().getIdentifier("topPanel","id","android")),buttons=decor.findViewById(getResources().getIdentifier("buttonPanel","id","android"));
  if(buttons!=null)saved.put(buttons,new int[]{buttons.getPaddingLeft(),buttons.getPaddingTop(),buttons.getPaddingRight(),buttons.getPaddingBottom(),-1});
  int oldTitle=title==null?View.GONE:title.getVisibility(),oldWidth=dialog.getWindow().getAttributes().width,oldHeight=dialog.getWindow().getAttributes().height;
  android.graphics.drawable.Drawable oldBackground=decor.getBackground();android.content.res.TypedArray colors=obtainStyledAttributes(new int[]{android.R.attr.colorBackground});int background=colors.getColor(0,0xff303030);colors.recycle();boolean[] compact={false};
  decor.getViewTreeObserver().addOnGlobalLayoutListener(()->{
   android.graphics.Rect frame=new android.graphics.Rect();decor.getWindowVisibleDisplayFrame(frame);boolean small=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE&&frame.height()<WorkspaceUi.dp(this,200);
   if(small==compact[0])return;compact[0]=small;
   // At a short IME viewport, keep real 48dp action targets and one editable line.
   // The normal title/background/spacing return when the keyboard is dismissed.
   if(title!=null)title.setVisibility(small?View.GONE:oldTitle);
   for(Map.Entry<View,int[]> entry:saved.entrySet()){View view=entry.getKey();int[] p=entry.getValue();view.setPadding(p[0],small?(view instanceof EditText?2:0):p[1],p[2],small?(view instanceof EditText?2:0):p[3]);if(view instanceof EditText&&p[4]>=0)((EditText)view).setMinLines(small?1:p[4]);}
   dialog.getWindow().setBackgroundDrawable(small?new android.graphics.drawable.ColorDrawable(background):oldBackground);dialog.getWindow().setLayout(small?-1:oldWidth,small?-2:oldHeight);
  });
 }
 private AlertDialog.Builder dialog(){return new AlertDialog.Builder(this){public AlertDialog create(){AlertDialog dialog=super.create();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);return dialog;}public AlertDialog show(){AlertDialog dialog=super.show();styleDialog(dialog);return dialog;}};}
 private Button button(LinearLayout parent,String title,Runnable action){Button b=new Button(this);b.setText(title);b.setAllCaps(false);parent.addView(b);b.setOnClickListener(v->{if(!busy)action.run();});return b;}
 private void enabled(boolean yes){busy=!yes;actions.setEnabled(yes&&snapshot!=null);if(saveKmz!=null)saveKmz.setEnabled(yes&&snapshot!=null);up.setEnabled(yes&&!folder.isEmpty());list.setEnabled(yes);searchButton.setEnabled(yes&&listing!=null);dateButton.setEnabled(yes&&listing!=null);if(adapter!=null){adapter.notifyDataSetChanged();otherPane().cells.notifyDataSetChanged();otherPane().files.setEnabled(yes);updatePaneControls();}}
 private void load(){if(busy)return;final boolean needsClipboard=pendingConfirmation!=null&&pendingConfirmation.paste();enabled(false);status.setText("Чтение локального проекта…");worker.execute(()->{ProjectStore store=new ProjectStore(this);try{KmlProject p=store.load(project);final Element root=p.root();final List<ObjectTree.Row> data=ObjectTree.rows(root);final String token=ObjectTree.token(root);final ObjectListing index=ObjectListing.build(root,data);final String clipboard=needsClipboard?clipboardStamp(store):"";runOnUiThread(()->{if(disposed)return;if(expected==null||!expected.equals(token))folder="";snapshot=root;rows=data;listing=index;expected=token;applyInitialFolder(data);if(!folder.isEmpty()&&(listing.get(folder)==null||!listing.get(folder).row.folder))folder="";selected.clear();restoreSelection();restoreOtherPane();rememberView();render();enabled(true);status.setText("Флажки — выбор, долгое нажатие — действия, «Открыть» — вход в папку");restoreEditor();restoreForm();restoreMove();restoreConfirmation(clipboard);restoreChooser();applySelectedSvg();restoreBreadcrumbs();openInitialMarkMove();});}catch(Exception error){runOnUiThread(()->{if(disposed)return;enabled(true);status.setText(error.getMessage());dialog().setMessage("Не удалось открыть менеджер: "+error.getMessage()).setPositiveButton("Повторить",(d,w)->load()).setNegativeButton("Закрыть",(d,w)->finish()).show();});}finally{store.close();}});}
 private void applyInitialFolder(List<ObjectTree.Row> data) {
  if (initialFolderId == null) return;
  folder = "";
  if (!initialFolderId.isEmpty()) {
   for (ObjectTree.Row row : data) {
    if (row.folder && initialFolderId.equals(row.element.getAttribute("id"))) {
     folder = row.key;
     break;
    }
   }
  }
  initialFolderId = null;
  viewOptions = new ObjectListing.Options("",0,0,viewOptions.sort,false,viewOptions.foldersFirst);
 }

 private void openInitialMarkMove(){
  Intent intent=getIntent();
  String id=intent.getStringExtra("moveMarkId");
  if(id==null)return;
  String revision=intent.getStringExtra("moveMarkRevision");
  intent.removeExtra("moveMarkId");
  intent.removeExtra("moveMarkRevision");
  for(ObjectTree.Row row:rows){
   if(row.folder||!id.equals(row.element.getAttribute("id")))continue;
   if(!ObjectTree.nodeToken(row.element).equals(revision))break;
   selected.clear();
   selected.add(row.key);
   render();
   destination();
   return;
  }
  notice("Объект изменился. Откройте его заново");
 }

 private boolean previewRows() {
  return viewPrefs().getBoolean(WorkspaceUi.MANAGER_PREVIEW_PREF, false);
 }

 private void displayMenu() {
  WorkspaceUi.chooseManagerDisplay(this, previewRows(), (dialog, which) -> {
   if (busy) return;
   viewPrefs().edit().putBoolean(WorkspaceUi.MANAGER_PREVIEW_PREF, which == 1).apply();
   render();
  });
 }

 private List<ObjectTree.Row> visible=new ArrayList<>();
 private int outsideSelection(){int n=0;for(String key:selected)if(!shownKeys.contains(key))n++;return n;}
 private void selectionSummary(){selectionInfo.setText("Выбрано: "+selected.size()+" · вне списка: "+outsideSelection());}
 private void render(){visible=new ArrayList<>();shownKeys.clear();if(listing==null)return;for(ObjectListing.Item item:listing.select(folder,viewOptions)){visible.add(item.row);shownKeys.add(item.row.key);}
  dateButton.setText(viewOptions.dates.mode==0?"Даты KML":"Даты KML · "+KmlTimeFilter.MODES[viewOptions.dates.mode]+(viewOptions.dates.mode==2?" UTC: "+(viewOptions.dates.from.isEmpty()?"…":viewOptions.dates.from)+" — "+(viewOptions.dates.to.isEmpty()?"…":viewOptions.dates.to):""));path.setText(breadcrumbText(folder)+" · показано: "+visible.size());String summary=(viewOptions.query.isEmpty()?"":ObjectListing.SEARCH_FIELDS[viewOptions.searchField]+": «"+viewOptions.query+"». ")+ObjectListing.KINDS[viewOptions.kind]+" · "+ObjectListing.VISIBILITY[viewOptions.visibility]+" · "+(viewOptions.recursive?"С вложенными папками":"Эта папка")+" · "+ObjectListing.SORTS[viewOptions.sort]+(viewOptions.foldersFirst?" · Папки вначале":"");if(viewOptions.dates.mode!=0)summary+=" · "+KmlTimeFilter.MODES[viewOptions.dates.mode]+(viewOptions.dates.mode==2?" UTC: "+(viewOptions.dates.from.isEmpty()?"…":viewOptions.dates.from)+" — "+(viewOptions.dates.to.isEmpty()?"…":viewOptions.dates.to):"");viewInfo.setText(summary);viewInfo.setVisibility(viewOptions.filtered()||viewOptions.sort!=0||viewOptions.foldersFirst?View.VISIBLE:View.GONE);selectionSummary();status.setText("Выбрано: "+selected.size());renderPanes();up.setEnabled(!busy&&!folder.isEmpty());adapter.notifyDataSetChanged();}
 private void navigate(String key){folder=key;viewOptions=new ObjectListing.Options("",0,0,viewOptions.sort,false,viewOptions.foldersFirst);rememberView();render();}
 private void parent(){if(folder.isEmpty())return;int slash=folder.lastIndexOf('/');navigate(slash<0?"":folder.substring(0,slash));}
 private final class Rows extends BaseAdapter {
  final Pane pane;
  Rows(Pane pane){this.pane=pane;}
  List<ObjectTree.Row> items(){return pane==activePane()?visible:pane.contents;}

  private final java.text.SimpleDateFormat rowDate=new java.text.SimpleDateFormat("dd.MM.yyyy\nHH:mm",Locale.ROOT);
  private int dp(int value){return WorkspaceUi.dp(ObjectManagerActivity.this,value);}
  private void paintSelection(View row,boolean checked){
   row.setBackground(WorkspaceUi.panel(ObjectManagerActivity.this,checked?0xff4a4928:0xff232d1d,0x334c6d42,9));
  }
  private void bindWidth(CheckBox check,TextView date,String name,String detail,String stamp,int width){
   boolean compact=width<dp(330);
   date.setVisibility(compact?View.GONE:View.VISIBLE);
   String body=compact?detail+"\n"+stamp.replace('\n',' '):detail;
   android.text.SpannableString text=new android.text.SpannableString(name+"\n"+body);
   text.setSpan(new android.text.style.RelativeSizeSpan(11f/16f),name.length()+1,text.length(),0);
   text.setSpan(new android.text.style.ForegroundColorSpan(0xffc3cbbd),name.length()+1,text.length(),0);
   check.setMaxLines(compact?5:4);
   check.setText(text);
  }
  public int getCount(){return items().size();}public Object getItem(int i){return items().get(i);}public long getItemId(int i){return i;}
  public View getView(int i,View old,android.view.ViewGroup parent){ObjectTree.Row row=items().get(i);LinearLayout line=new LinearLayout(ObjectManagerActivity.this);line.setGravity(Gravity.CENTER_VERTICAL);
   ObjectListing.Item item=listing.get(row.key);
   line.setMinimumHeight(WorkspaceUi.dp(ObjectManagerActivity.this,70));
   line.setPadding(dp(4),dp(7),dp(5),dp(7));
   CheckBox check=new CheckBox(ObjectManagerActivity.this);
   check.setButtonTintList(android.content.res.ColorStateList.valueOf(0xffc8b65c));
   check.setTextColor(0xffffffff);
   check.setTextSize(16);
   check.setEllipsize(android.text.TextUtils.TruncateAt.END);
   check.setChecked((pane==activePane()?selected:pane.selection).contains(row.key));
   check.setEnabled(!busy);
   line.addView(check,new LinearLayout.LayoutParams(0,-2,1));

   Date instant=item.time.instant();
   String stamp=instant==null?"—":rowDate.format(instant);
   TextView date=new TextView(ObjectManagerActivity.this);
   date.setText(stamp);
   date.setTextSize(11);
   date.setTextColor(0xffffffff);
   date.setGravity(Gravity.CENTER);
   line.addView(date,new LinearLayout.LayoutParams(dp(83),-2));
   String details=row.folder?"Папка":WorkspaceUi.managerPreviewText(row.element);
   String detail=details+(item.visible?"":" · Скрыто по KML")+((pane==activePane()?viewOptions:pane.options).recursive?"\n"+item.path:"");
   bindWidth(check,date,row.name,detail,stamp,parent.getWidth());
   line.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
    if(r-l!=or-ol)bindWidth(check,date,row.name,detail,stamp,r-l);
   });
   paintSelection(line,check.isChecked());
   check.setOnCheckedChangeListener((b,on)->{
    if(busy)return;
    activate(pane);
    if(on)selected.add(row.key);else selected.remove(row.key);
    paintSelection(line,on);
    updatePaneControls();
    selectionSummary();
    status.setText("Выбрано: "+selected.size());
   });
   View.OnLongClickListener context=v->{if(busy||snapshot==null)return true;activate(pane);if(!selected.contains(row.key)){selected.clear();selected.add(row.key);render();}rowMenu(row);return true;};
   line.setOnLongClickListener(context);check.setOnLongClickListener(context);
   if(row.folder){
    Button open=button(line,"Открыть",()->{activate(pane);navigate(row.key);});
    open.setOnLongClickListener(context);
    if(dual){
     open.setText("›");
     open.setContentDescription("Открыть · "+row.name);
     open.setMinWidth(0);
     open.setMinimumWidth(0);
     open.setPadding(0,0,0,0);
     open.setLayoutParams(new LinearLayout.LayoutParams(dp(36),dp(48)));
    }
   }
   TextView more=new TextView(ObjectManagerActivity.this);
   more.setText("⋮");
   more.setTextSize(23);
   more.setTextColor(0xffffffff);
   more.setGravity(Gravity.CENTER);
   more.setFocusable(true);
   more.setContentDescription("Действия · "+row.name);
   more.setOnClickListener(v->context.onLongClick(v));
   line.addView(more,new LinearLayout.LayoutParams(dp(30),dp(48)));
   if (!previewRows()) return line;
   LinearLayout preview = new LinearLayout(ObjectManagerActivity.this);
   preview.setOrientation(LinearLayout.VERTICAL);
   preview.addView(line, new LinearLayout.LayoutParams(-1, -2));
   WorkspaceUi.addManagerPreview(ObjectManagerActivity.this, preview, row.element);
   preview.setOnLongClickListener(context);
   return preview;
  }
 }
 private void rowMenu(ObjectTree.Row row){
  List<String> titles=new ArrayList<>();List<Runnable> commands=new ArrayList<>();
  if(row.folder){titles.add("Открыть эту папку");commands.add(()->navigate(row.key));}
  if (WorkspaceUi.canEditManagerPoints(row.element)) {
   titles.add(WorkspaceUi.EDIT_MANAGER_POINTS);
   commands.add(() -> {
    pendingSelection = saveSelection();
    refreshOnResume = true;
    WorkspaceUi.editManagerPoints(this, project, row.element);
   });
  }
  titles.add("Переименовать выбранное");commands.add(()->name(true));titles.add("Изменить описание");commands.add(()->description());
  titles.add("Копировать");commands.add(()->capture(false));titles.add("Вырезать");commands.add(()->capture(true));titles.add("Перенести выбранное");commands.add(()->destination());
  titles.add("Показать выбранные");commands.add(()->visibility(true));titles.add("Скрыть выбранные");commands.add(()->visibility(false));titles.add("Удалить выбранное");commands.add(()->confirmDelete());titles.add("Цвет и заливка KML");commands.add(()->componentStyle());
  dialog().setTitle("Действия с выбором · "+selected.size()+" · вне списка "+outsideSelection()).setItems(titles.toArray(new String[0]),(d,w)->{if(!busy)commands.get(w).run();}).setNegativeButton("Отмена",null).show();
 }
 private void menu(){
  String[] choices={"Новая папка / группа","Выбрать показанные","Снять весь выбор","Перенести выбранное","Удалить выбранное","Переименовать выбранное","Перечитать список","Копировать","Вырезать","Вставить в эту папку","Очистить буфер","Показать выбранные","Скрыть выбранные","Изменить описание","Цвет и заливка KML","Менеджер значков","Сортировать по",WorkspaceUi.MANAGER_DISPLAY,
    viewPrefs().getBoolean(FAST_SCROLL,false)?"Выключить быструю прокрутку":"Включить быструю прокрутку"};
  dialog().setTitle("Действия · выбрано "+selected.size()+" · вне списка "+outsideSelection()).setItems(choices,(d,w)->{if(busy)return;switch(w){case 0:name(false);break;case 1:for(ObjectTree.Row r:visible)selected.add(r.key);render();break;case 2:selected.clear();render();break;case 3:destination();break;case 4:confirmDelete();break;case 5:name(true);break;case 6:load();break;case 7:capture(false);break;case 8:capture(true);break;case 9:paste();break;case 10:clearClipboard();break;case 11:visibility(true);break;case 12:visibility(false);break;case 13:description();break;case 14:componentStyle();break;case 15:openIconLibrary(null,null,"");break;case 16:sortMenu();break;case 17:displayMenu();break;case 18:toggleFastScroll();break;}}).setNegativeButton("Отмена",null).show();
 }
 private void toggleFastScroll(){
  boolean enabled=!viewPrefs().getBoolean(FAST_SCROLL,false);
  viewPrefs().edit().putBoolean(FAST_SCROLL,enabled).apply();
  leftPane.files.setFastScrollEnabled(enabled);
  rightPane.files.setFastScrollEnabled(enabled);
 }

 private void sortMenu(){
  dialog().setTitle("Сортировать по")
    .setSingleChoiceItems(ObjectListing.SORTS,viewOptions.sort,(menu,sort)->{
     menu.dismiss();
     if(busy)return;
     ObjectListing.Options current=viewOptions;
     viewOptions=new ObjectListing.Options(current.query,current.kind,current.visibility,sort,
       current.recursive,current.foldersFirst,current.searchField,current.dates.mode,current.dates.from,current.dates.to);
     rememberView();
     render();
    }).setNegativeButton("Отмена",null).show();
 }
 private void visibility(boolean show){final List<String> keys=selection();if(keys==null)return;try{ObjectVisibility.Preview change=ObjectVisibility.preview(snapshot,keys,show,expected);String inherited=show&&change.selectedStillHidden>0?" Из-за скрытых родителей останется скрыто выбранных элементов: "+change.selectedStillHidden+". Родительские папки автоматически не раскрываются.":"";if(change.changed==0){notice("Собственная видимость выбранных элементов уже "+(show?"включена.":"выключена.")+inherited);return;}String text="Выбрано строк: "+change.selected+", вне списка: "+outsideSelection()+". Будет изменена собственная видимость: "+change.changed+". По KML станет видимыми строк и папок: "+change.shown+", скрытыми: "+change.hidden+". Содержимое выбранных папок учитывается через наследование; собственные настройки остальных элементов сохранятся."+inherited;openConfirmation(ObjectConfirmationDraft.capture(project,show?"show":"hide",expected,SELECTION_SESSION,rows,keys,"","","",show?"Показать выбранные?":"Скрыть выбранные?",text,outsideSelection()),"");}catch(Exception e){notice(e.getMessage());}}
 private void capture(boolean cut){final List<String> keys=selection();if(keys==null)return;final String token=expected;enabled(false);status.setText("Запоминание выбора…");worker.execute(()->{ProjectStore store=new ProjectStore(this);try{ObjectClipboardWrites.capture(store,project,cut,keys,token);runOnUiThread(()->{if(disposed)return;enabled(true);status.setText((cut?"Вырезание подготовлено":"Выбор скопирован в буфер")+". Откройте папку назначения в нужном проекте и выберите «Вставить в эту папку». При изменении проекта повторите выбор.");});}catch(Exception e){clipboardError(e);}finally{store.close();}});}
 private void clearClipboard(){enabled(false);worker.execute(()->{ProjectStore store=new ProjectStore(this);try{ObjectClipboardWrites.clear(store);runOnUiThread(()->{if(disposed)return;enabled(true);status.setText("Буфер объектов очищен");});}catch(Exception e){clipboardError(e);}finally{store.close();}});}
 private void clipboardError(Exception e){runOnUiThread(()->{if(disposed)return;enabled(true);status.setText(e.getMessage());notice(e.getMessage());});}
 private String destinationLabel(String key){String label="Корень проекта",at="";if(!key.isEmpty())for(String part:key.split("/")){at=at.isEmpty()?part:at+"/"+part;ObjectListing.Item item=listing.get(at);if(item==null||!item.row.folder)throw new IllegalArgumentException("Папка назначения недоступна");label+=" / "+item.row.name;if(label.length()>40000)throw new IllegalArgumentException("Слишком длинный путь назначения");}return label;}
 private String clipboardStamp(ProjectStore store){try{ObjectClipboard clip=ObjectClipboardWrites.get(store);return clip==null?"":clip.fingerprint();}catch(Exception error){return "";}}
 private void paste(){paste(null);}
 private void paste(String requiredStamp){final String token=expected,destination=folder,label;try{label=destinationLabel(destination);}catch(IllegalArgumentException error){notice(error.getMessage());return;}final Element view=snapshot;final List<ObjectTree.Row> originalRows=rows;enabled(false);worker.execute(()->{ProjectStore store=new ProjectStore(this);try{ObjectClipboard clip=ObjectClipboardWrites.get(store);if(clip==null)throw new IllegalStateException("Буфер объектов пуст");if(requiredStamp!=null&&!requiredStamp.equals(clip.fingerprint()))throw new IllegalStateException("Буфер изменился. Повторите перенос между панелями");if(clip.project!=project){prepareCrossProjectPaste(store,clip,destination,label,token);return;}if(!clip.token.equals(token))throw new IllegalStateException("Проект изменился после заполнения буфера. Повторите выбор и копирование или вырезание");final String fingerprint=clip.fingerprint();final int total=ObjectTree.selectedCount(view,clip.keys);final ObjectConfirmationDraft draft=ObjectConfirmationDraft.capture(project,clip.cut?"pastecut":"pastecopy",token,SELECTION_SESSION,originalRows,clip.keys,destination,label,fingerprint,clip.cut?"Перенести из буфера?":"Создать копии из буфера?","Объектов и папок с содержимым: "+total+". Вставить в открытую папку? Видимость будет зависеть от неё."+(clip.cut?" Исходные объекты будут перенесены после подтверждения.":" Имена и ссылки на файлы вложений сохранятся; идентификаторы копий будут новыми.")+" Назначение: «"+label+"».",0);runOnUiThread(()->{if(disposed)return;enabled(true);openConfirmation(draft,fingerprint);});}catch(Exception e){clipboardError(e);}finally{store.close();}});}
 private void prepareCrossProjectPaste(ProjectStore store, ObjectClipboard clip, String destination,
                                       String label, String token) throws IOException {
  KmlProject source = store.load(clip.project);
  List<String> keys = ObjectTree.selection(source.root(), clip.keys, clip.token);
  int total = ObjectTree.selectedCount(source.root(), keys);
  String sourceName = Long.toString(clip.project), targetName = Long.toString(project);
  for (ProjectStore.Summary item : store.list()) {
   if (item.id == clip.project) sourceName = item.name;
   if (item.id == project) targetName = item.name;
  }
  String summary = "Из проекта «" + sourceName + "» в проект «" + targetName + "».\n"
    + "Назначение: «" + label + "». Объектов и папок: " + total + "."
    + (clip.cut ? " Исходный выбор будет удалён после успешной записи." : "");
  String fingerprint = clip.fingerprint();
  runOnUiThread(() -> {
   if (disposed) return;
   enabled(true);
   AlertDialog confirmation = dialog()
     .setTitle(clip.cut ? "Перенести в другой проект?" : "Копировать в другой проект?")
     .setMessage(summary).setPositiveButton("Вставить", null)
     .setNegativeButton("Отмена", null).create();
   confirmation.setOnShowListener(d -> {
    styleDialog(confirmation);
    confirmation.getButton(-1).setOnClickListener(v -> write(confirmation, activeStore ->
      new ObjectTreeWrites.EditResult(
        ObjectClipboardWrites.pasteAcrossProjects(activeStore, project, destination, token, fingerprint),
        destination)));
   });
   confirmation.show();
  });
 }
 private Bundle saveOtherPane(){
  if(snapshot==null)return pendingOther;
  Pane other=otherPane();
  Bundle out=new Bundle();
  out.putString("folder",other.location);
  out.putString("token",other.revision);
  out.putLong("project",project);
  out.putString("session",SELECTION_SESSION);
  out.putIntArray("indices",ObjectSelectionState.capture(project,expected,SELECTION_SESSION,rows,other.selection).indices());
  return out;
 }
 private void restoreOtherPane(){
  if(pendingOther==null||listing==null)return;
  Bundle saved=pendingOther;
  pendingOther=null;
  if(saved.getLong("project")!=project||!expected.equals(saved.getString("token")))return;
  Pane other=otherPane();
  String location=saved.getString("folder","");
  if(!location.isEmpty()&&(listing.get(location)==null||!listing.get(location).row.folder))return;
  other.revision=expected;
  other.location=location;
  other.folderId=location.isEmpty()?"":listing.get(location).row.element.getAttribute("id");
  other.options=readOptions(viewPrefs(),project+(other.right?"_right_":"_"));
  ObjectSelectionState selection=new ObjectSelectionState(project,expected,saved.getString("session"),saved.getIntArray("indices"));
  other.selection.addAll(selection.restore(project,snapshot,SELECTION_SESSION));
 }
 private Bundle saveSelection(){if(snapshot==null)return pendingSelection;ObjectSelectionState selection=ObjectSelectionState.capture(project,expected,SELECTION_SESSION,rows,selected);Bundle state=new Bundle();state.putLong("project",selection.project);state.putString("token",selection.token);state.putString("session",selection.session);state.putIntArray("indices",selection.indices());return state;}
 private void restoreSelection(){Bundle state=pendingSelection;pendingSelection=null;if(state==null)return;try{ObjectSelectionState selection=new ObjectSelectionState(state.getLong("project"),state.getString("token"),state.getString("session"),state.getIntArray("indices"));selected.addAll(selection.restore(project,snapshot,SELECTION_SESSION));}catch(IllegalArgumentException error){selected.clear();}}
 private ObjectEditorDraft readEditor(Bundle state){if(state==null)return null;try{return new ObjectEditorDraft(state.getLong("project"),state.getString("operation"),state.getString("key"),state.getString("token"),state.getString("text"),state.getInt("start"),state.getInt("end"));}catch(IllegalArgumentException e){return null;}}
 private Bundle saveEditor(){ObjectEditorDraft draft=editorDraft;if(draft!=null&&editorInput!=null)draft=new ObjectEditorDraft(draft.project,draft.operation,draft.key,draft.token,editorInput.getText().toString(),editorInput.getSelectionStart(),editorInput.getSelectionEnd());else draft=pendingEditor;if(draft==null)return null;Bundle state=new Bundle();state.putLong("project",draft.project);state.putString("operation",draft.operation);state.putString("key",draft.key);state.putString("token",draft.token);state.putString("text",draft.text);state.putInt("start",draft.start);state.putInt("end",draft.end);return state;}
 private void restoreEditor(){ObjectEditorDraft draft=pendingEditor;pendingEditor=null;if(draft==null)return;if(draft.project!=project){status.setText("Черновик другого проекта не восстановлен");return;}if(draft.matches(project,snapshot)&&!draft.operation.equals("create")){selected.add(draft.key);render();}openEditor(draft);}
 private void name(boolean rename){
  if(rename&&selected.size()!=1){notice("Выберите один объект");return;}String key=rename?selected.iterator().next():folder,text="";if(rename)for(ObjectTree.Row row:rows)if(row.key.equals(key))text=row.name;
  try{openEditor(new ObjectEditorDraft(project,rename?"rename":"create",key,expected,text,text.length(),text.length()));}catch(IllegalArgumentException error){notice(error.getMessage());}
 }
 private void description(){if(selected.size()!=1){notice("Выберите один объект или папку");return;}String key=selected.iterator().next();try{String text=ObjectDescription.read(snapshot,key,expected);openEditor(new ObjectEditorDraft(project,"description",key,expected,text,text.length(),text.length()));}catch(Exception e){notice(e.getMessage());}}
 private void componentStyle(){
  if(selected.size()!=1){notice("Выберите один объект, а не папку");return;}final String key=selected.iterator().next(),token=expected;
  final String[] operations={"component-icon","component-line","component-polygon","component-label","component-fill","component-outline","component-width","component-label-scale"};String[] names=Arrays.copyOf(operations,operations.length+2);for(int i=0;i<operations.length;i++)names[i]=KmlComponentStyleEdit.title(operations[i]);names[operations.length]="Выбрать значок SVG";names[operations.length+1]="Менеджер значков";
  try{KmlComponentStyleEdit.read(snapshot,key,token,operations[0]);}catch(Exception e){notice(e.getMessage());return;}
  dialog().setTitle("Цвет и заливка KML").setItems(names,(d,index)->{if(index==operations.length){pickSvg(key,token);return;}if(index==operations.length+1){openIconLibrary(key,token,"");return;}try{String text=KmlComponentStyleEdit.read(snapshot,key,token,operations[index]);openEditor(new ObjectEditorDraft(project,operations[index],key,token,text,text.length(),text.length()));}catch(Exception e){notice(e.getMessage());}}).setNegativeButton("Отмена",null).show();
 }
 AlertDialog.Builder iconDialog() { return dialog(); }
 void iconNotice(String message) { notice(message); }

 private void openIconLibrary(String key, String token, String category) {
  try {
   if (key != null) {
    if (snapshot == null || busy) return;
    KmlComponentStyleEdit.marker(snapshot, key, token);
   }
   new UserIconDialogs(this, key, token).show(category);
  } catch (Exception error) { notice(error.getMessage()); }
 }

 void assignLibraryIcon(String key, String token, byte[] bytes, String color) {
  if (busy || snapshot == null) return;
  String currentFolder = folder;
  write(null, store -> new ObjectTreeWrites.EditResult(ObjectTreeWrites.assignSvg(
   store, project, key, token, new java.io.ByteArrayInputStream(bytes), color), currentFolder));
 }

 void pickLibraryFile(String key, String token, String category, boolean pack) {
  if (busy || pendingIconLibrary != null) return;
  Bundle request = new Bundle();
  request.putString("key", key);
  request.putString("token", token);
  request.putString("category", category);
  request.putBoolean("pack", pack);
  pendingIconLibrary = request;
  try {
   startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType(pack ? "application/zip" : "image/svg+xml")
    .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY, true), PICK_LIBRARY_ICON);
  } catch (ActivityNotFoundException missing) {
   pendingIconLibrary = null;
   notice("На устройстве нет системного выбора файлов");
  }
 }

 private void libraryFileResult(int result, Intent data) {
  Bundle request = pendingIconLibrary;
  pendingIconLibrary = null;
  if (request == null) return;
  String key = request.getString("key"), token = request.getString("token"), category = request.getString("category");
  Uri uri = data == null ? null : data.getData();
  if (result != RESULT_OK || uri == null) { openIconLibrary(key, token, category); return; }
  if (!"content".equals(uri.getScheme())) { notice("Выберите локальный файл"); return; }
  worker.execute(() -> {
   try {
    String name = uri.getLastPathSegment();
    try (android.database.Cursor row = getContentResolver().query(uri,
      new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
     if (row != null && row.moveToFirst()) name = row.getString(0);
    }
    UserIconLibrary library = new UserIconLibrary(getFilesDir());
    try (java.io.InputStream input = getContentResolver().openInputStream(uri)) {
     if (request.getBoolean("pack")) {
      if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".zip")) throw new java.io.IOException("Выберите ZIP со значками");
      library.installPack(name.substring(0, name.length() - 4), input);
     } else library.add(category, name, input);
    }
    runOnUiThread(() -> { if (!disposed) openIconLibrary(key, token, category); });
   } catch (Exception error) {
    runOnUiThread(() -> { if (!disposed) notice(error.getMessage()); });
   }
  });
 }

 private void pickSvg(String key, String token) {
  if (busy || pendingSvg != null) return;
  try {
   KmlComponentStyleEdit.marker(snapshot, key, token);
   Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT)
     .setType("image/svg+xml")
     .addCategory(Intent.CATEGORY_OPENABLE)
     .putExtra(Intent.EXTRA_LOCAL_ONLY, true);
   pendingSvg = new Bundle();
   pendingSvg.putString("key", key);
   pendingSvg.putString("token", token);
   startActivityForResult(picker, PICK_SVG);
  } catch (ActivityNotFoundException missing) {
   pendingSvg = null;
   notice("На устройстве нет системного выбора файлов");
  } catch (IllegalArgumentException | IllegalStateException invalid) {
   notice(invalid.getMessage());
  }
 }

 @Override protected void onActivityResult(int request, int result, Intent data) {
  super.onActivityResult(request, result, data);
  if (request == PICK_LIBRARY_ICON) { libraryFileResult(result, data); return; }
  if (request != PICK_SVG || pendingSvg == null) return;
  Uri uri = data == null ? null : data.getData();
  if (result != RESULT_OK || uri == null) {
   pendingSvg = null;
   return;
  }
  if (!"content".equals(uri.getScheme())) {
   pendingSvg = null;
   notice("Выберите локальный SVG через системный выбор файлов");
   return;
  }
  pendingSvg.putParcelable("uri", uri);
  applySelectedSvg();
 }

 private void applySelectedSvg() {
  if (busy || snapshot == null || pendingSvg == null) return;
  Uri uri = pendingSvg.getParcelable("uri");
  if (uri == null) return;
  String key = pendingSvg.getString("key");
  String token = pendingSvg.getString("token");
  pendingSvg = null;
  final String currentFolder = folder;
  write(null, store -> new ObjectTreeWrites.EditResult(ObjectTreeWrites.assignSvg(
    store, project, key, token, getContentResolver().openInputStream(uri)), currentFolder));
 }

 private void openEditor(final ObjectEditorDraft draft){
  final boolean valid=draft.matches(project,snapshot),description=draft.operation.equals("description"),component=KmlComponentStyleEdit.operation(draft.operation);LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(16,8,16,8);
  if(component){TextView help=new TextView(this);help.setText("Меняется только выбранное свойство этого объекта. Общий Style/StyleMap и другие объекты сохраняются. Цвет: 8 знаков aabbggrr (ff0000ff — красный, 00 — прозрачность). Заливка/контур: 1 — да, 0 — нет. Ширина линии: 0–256 px; масштаб подписи: 0–16 (1 — обычный, 0 — скрыть). Пусто — убрать собственное переопределение и наследовать общий стиль. Только явное «Сохранить» записывает KML.");form.addView(help);}
  if(description){TextView help=new TextView(this);help.setText("Исходный текст описания KML. HTML и ссылки показаны как текст. Служебные ссылки вложений сохраняются отдельно. Пустой текст очищает описание.");form.addView(help);}
  if(!valid){TextView warning=new TextView(this);warning.setText("Проект изменился. Черновик восстановлен. Сохранение заблокировано. Отмените редактор и повторите выбор объекта.");form.addView(warning);}
  final EditText input=input();input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(100000)});input.setHint(component?KmlComponentStyleEdit.title(draft.operation):description?"Описание объекта":draft.operation.equals("rename")?"Новое название":"Название папки / группы");
  if(description){input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);input.setMinLines(4);input.setMaxLines(9);input.setGravity(Gravity.TOP);}else input.setSingleLine(true);input.setText(draft.text);form.addView(input);
  final TextView componentError=component?new TextView(this):null;
  if(component){componentError.setTextColor((getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES?0xffff8a80:0xffb00020);componentError.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);componentError.setVisibility(View.GONE);form.addView(componentError);componentError.addOnLayoutChangeListener((view,left,top,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{if(view.isShown()&&bottom>top)view.post(()->view.requestRectangleOnScreen(new android.graphics.Rect(0,0,view.getWidth(),view.getHeight()),false));});}

  final AlertDialog dialog=dialog().setTitle(component?KmlComponentStyleEdit.title(draft.operation):description?"Описание объекта":draft.operation.equals("rename")?"Переименовать":"Новая папка / группа").setView(scroll(form)).setPositiveButton("Сохранить",null).setNegativeButton("Отмена",null).create();editorDraft=draft;editorInput=input;editorDialog=dialog;
  dialog.setOnDismissListener(d->{if(editorDialog==dialog){editorDraft=null;editorInput=null;editorDialog=null;}});
  dialog.setOnShowListener(d->{styleDialog(dialog);dialog.getButton(-1).setEnabled(valid);dialog.getButton(-1).setOnClickListener(v->{if(!valid||busy)return;String value=input.getText().toString();try{if(component)KmlComponentStyleEdit.value(draft.operation,value);else if(description)ObjectDescription.validate(value);else if(value.trim().isEmpty()||value.trim().length()>1000)throw new IllegalArgumentException("Название: от 1 до 1000 символов");}catch(IllegalArgumentException error){if(component){componentError.setText(error.getMessage());componentError.setVisibility(View.VISIBLE);}else input.setError(error.getMessage());return;}write(draft.operation,Collections.singletonList(draft.key),value,draft.token,dialog);});});dialog.show();input.requestFocus();input.setSelection(draft.start,draft.end);
 }
 private List<String> selection(){if(selected.isEmpty()){notice("Выберите объекты");return null;}return new ArrayList<>(selected);}
 private void destination(){final List<String> keys=selection();if(keys==null)return;try{openChooser(ObjectMoveDraft.capture(project,expected,SELECTION_SESSION,rows,keys,"","Корень проекта",outsideSelection()),0,0);}catch(IllegalArgumentException error){notice(error.getMessage());}}
 private void restoreChooser(){ObjectMoveDraft draft=pendingChooser;pendingChooser=null;if(draft==null||editorDialog!=null||activeForm!=null||moveDialog!=null||confirmationDialog!=null||chooserDialog!=null)return;if(!draft.inSession(project,SELECTION_SESSION)||!draft.destination.isEmpty()){status.setText("Выбор папки другого проекта или процесса не восстановлен");return;}chooserDiagnostic("restore-bundle",chooserFirst,chooserTop,null);openChooser(draft,chooserFirst,chooserTop);}
 private void chooserDiagnostic(String stage,int first,int top,ListView options){int actual=options==null?-1:options.getFirstVisiblePosition(),offset=options==null||options.getChildCount()==0?0:options.getChildAt(0).getTop();android.util.Log.d("RK_CHOOSER","stage="+stage+" activity="+System.identityHashCode(this)+" orientation="+getResources().getConfiguration().orientation+" requestedFirst="+first+" requestedTop="+top+" actualFirst="+actual+" actualTop="+offset+" count="+(options==null||options.getAdapter()==null?-1:options.getAdapter().getCount())+" children="+(options==null?-1:options.getChildCount())+" height="+(options==null?-1:options.getHeight())+" width="+(options==null?-1:options.getWidth())+" selected="+(options==null?-1:options.getSelectedItemPosition())+" touch="+(options!=null&&options.isInTouchMode())+" layoutRequested="+(options!=null&&options.isLayoutRequested()));}
 private void openChooser(final ObjectMoveDraft draft,int first,int top){
  final List<String> keys=draft.restore(project,snapshot,SELECTION_SESSION);final boolean valid=!keys.isEmpty();final android.os.Parcelable savedListState=valid?chooserListState:null;chooserListState=null;final List<String> paths=new ArrayList<>(),names=new ArrayList<>();
  if(valid){paths.add("");names.add("Корень проекта");Map<String,String> labels=new HashMap<>();labels.put("","Корень проекта");for(ObjectTree.Row row:rows){String label=labels.get(row.parent)+" / "+row.name;labels.put(row.key,label);if(!row.folder)continue;boolean inside=false;for(String key:keys)if(row.key.equals(key)||row.key.startsWith(key+"/"))inside=true;if(!inside){paths.add(row.key);names.add(label);}}}
  AlertDialog.Builder builder=dialog().setTitle("Перенести в папку").setNegativeButton("Отмена",null);
  if(valid)builder.setItems(names.toArray(new String[0]),(d,w)->{if(busy)return;try{ObjectMoveDraft move=new ObjectMoveDraft(draft.project,draft.token,draft.session,draft.indices(),paths.get(w),names.get(w),draft.outside);chooserDraft=null;chooserDialog=null;d.dismiss();openMove(move);}catch(IllegalArgumentException error){notice(error.getMessage());}});
  else builder.setMessage("Проект изменился. Выбор папки заблокирован. Отмените диалог и повторите выбор объектов. Выбрано: "+draft.indices().length+", вне списка: "+draft.outside+".");
  final AlertDialog dialog=builder.create();chooserDraft=draft;chooserDialog=dialog;dialog.setOnDismissListener(d->{if(chooserDialog==dialog){chooserDraft=null;chooserDialog=null;}});dialog.setOnShowListener(d->{styleDialog(dialog);if(valid){ListView options=dialog.getListView();chooserDiagnostic("show-before",first,top,options);if(savedListState!=null||first>0||top!=0){restoreChooserAnchor(options,Math.min(first,names.size()-1),top,savedListState);}chooserDiagnostic("show-after",first,top,options);options.post(()->chooserDiagnostic("show-post",first,top,options));}});dialog.show();
 }
 private void restoreChooserAnchor(ListView options,int first,int top,android.os.Parcelable nativeState){options.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){public boolean onPreDraw(){if(options.getChildCount()==0||options.isLayoutRequested())return true;options.getViewTreeObserver().removeOnPreDrawListener(this);chooserDiagnostic("restore-after-layout-before",first,top,options);if(nativeState!=null)options.onRestoreInstanceState(nativeState);else options.setSelectionFromTop(first,top-options.getListPaddingTop());chooserDiagnostic("restore-after-layout-request",first,top,options);options.post(()->chooserDiagnostic("restore-after-layout-post",first,top,options));return false;}});}
 private Bundle saveChooser(){ObjectMoveDraft draft=chooserDraft==null?pendingChooser:chooserDraft;Bundle state=moveState(draft);if(state==null)return null;int first=chooserFirst,top=chooserTop;if(chooserDialog!=null&&chooserDialog.getListView()!=null){ListView options=chooserDialog.getListView();first=options.getFirstVisiblePosition();top=options.getChildCount()==0?0:options.getChildAt(0).getTop();android.os.Parcelable nativeState=options.onSaveInstanceState();android.os.Parcel parcel=android.os.Parcel.obtain();try{parcel.writeParcelable(nativeState,0);if(parcel.dataSize()<=4096)state.putParcelable("listState",nativeState);android.util.Log.d("RK_CHOOSER","stage=save-native bytes="+parcel.dataSize());}finally{parcel.recycle();}}chooserDiagnostic("save-bundle",first,top,chooserDialog==null?null:chooserDialog.getListView());state.putInt("first",Math.max(0,Math.min(9999,first)));state.putInt("top",Math.max(-10000,Math.min(10000,top)));return state;}
 private ObjectMoveDraft readMove(Bundle state){if(state==null)return null;try{return new ObjectMoveDraft(state.getLong("project"),state.getString("token"),state.getString("session"),state.getIntArray("indices"),state.getString("destination"),state.getString("label"),state.getInt("outside"));}catch(IllegalArgumentException e){return null;}}
 private Bundle saveMove(){return moveState(moveDraft==null?pendingMove:moveDraft);}
 private Bundle moveState(ObjectMoveDraft draft){if(draft==null)return null;Bundle state=new Bundle();state.putLong("project",draft.project);state.putString("token",draft.token);state.putString("session",draft.session);state.putIntArray("indices",draft.indices());state.putString("destination",draft.destination);state.putString("label",draft.label);state.putInt("outside",draft.outside);return state;}
 private void restoreMove(){ObjectMoveDraft draft=pendingMove;pendingMove=null;if(draft==null||editorDialog!=null||activeForm!=null||moveDialog!=null)return;if(!draft.inSession(project,SELECTION_SESSION)){status.setText("Подтверждение переноса другого проекта или процесса не восстановлено");return;}openMove(draft);}
 private void openMove(final ObjectMoveDraft draft){
  final List<String> keys=draft.restore(project,snapshot,SELECTION_SESSION);final boolean valid=!keys.isEmpty();String warning=valid?"":"Проект изменился. Перенос заблокирован. Отмените подтверждение и повторите выбор.\n\n";
  final AlertDialog dialog=dialog().setMessage(warning+"Перенести выбранные объекты ("+draft.indices().length+", вне списка: "+draft.outside+") в «"+draft.label+"»? Видимость будет зависеть от новой папки.").setPositiveButton("Перенести",null).setNegativeButton("Отмена",null).create();moveDraft=draft;moveDialog=dialog;
  dialog.setOnDismissListener(d->{if(moveDialog==dialog){moveDraft=null;moveDialog=null;}});dialog.setOnShowListener(d->{styleDialog(dialog);dialog.getButton(-1).setEnabled(valid);dialog.getButton(-1).setOnClickListener(v->{if(valid&&!busy)write("move",keys,draft.destination,draft.token,dialog);});});dialog.show();
 }
 private void confirmDelete(){final List<String> keys=selection();if(keys==null)return;try{int total=ObjectTree.selectedCount(snapshot,keys);openConfirmation(ObjectConfirmationDraft.capture(project,"delete",expected,SELECTION_SESSION,rows,keys,"","","","Удалить выбранное?","Будет удалено объектов и папок: "+total+", включая содержимое выбранных папок. Выбранных строк вне списка: "+outsideSelection()+". Отмены после сохранения нет. Файлы вложений останутся в проекте.",outsideSelection()),"");}catch(Exception e){notice(e.getMessage());}}
 private ObjectConfirmationDraft readConfirmation(Bundle state){if(state==null)return null;try{return new ObjectConfirmationDraft(state.getLong("project"),state.getString("action"),state.getString("token"),state.getString("session"),state.getIntArray("indices"),state.getString("destination"),state.getString("destinationLabel"),state.getString("fingerprint"),state.getString("title"),state.getString("message"),state.getInt("outside"));}catch(IllegalArgumentException error){return null;}}
 private Bundle saveConfirmation(){ObjectConfirmationDraft draft=confirmationDraft==null?pendingConfirmation:confirmationDraft;if(draft==null)return null;Bundle out=new Bundle();out.putLong("project",draft.project);out.putString("action",draft.action);out.putString("token",draft.token);out.putString("session",draft.session);out.putIntArray("indices",draft.indices());out.putString("destination",draft.destination);out.putString("destinationLabel",draft.destinationLabel);out.putString("fingerprint",draft.fingerprint);out.putString("title",draft.title);out.putString("message",draft.message);out.putInt("outside",draft.outside);return out;}
 private void restoreConfirmation(String fingerprint){ObjectConfirmationDraft draft=pendingConfirmation;pendingConfirmation=null;if(draft==null||editorDialog!=null||activeForm!=null||moveDialog!=null||confirmationDialog!=null)return;if(!draft.inSession(project,SELECTION_SESSION)){status.setText("Подтверждение другого проекта или процесса не восстановлено");return;}openConfirmation(draft,fingerprint);}
 private String confirmationButton(String action){return action.equals("delete")?"Удалить":action.equals("show")?"Показать":action.equals("hide")?"Скрыть":"Вставить";}
 private void openConfirmation(final ObjectConfirmationDraft draft,String fingerprint){final List<String> keys=draft.restore(project,snapshot,SELECTION_SESSION,fingerprint);final boolean valid=!keys.isEmpty();String warning=valid?"":(draft.paste()?"Проект или буфер изменился либо недоступен.":"Проект изменился.")+" Действие заблокировано. Отмените подтверждение и повторите выбор.\n\n";
  final AlertDialog dialog=dialog().setTitle(draft.title).setMessage(warning+draft.message).setPositiveButton(confirmationButton(draft.action),null).setNegativeButton("Отмена",null).create();confirmationDraft=draft;confirmationDialog=dialog;dialog.setOnDismissListener(d->{if(confirmationDialog==dialog){confirmationDraft=null;confirmationDialog=null;}});dialog.setOnShowListener(d->{styleDialog(dialog);dialog.getButton(-1).setEnabled(valid);dialog.getButton(-1).setOnClickListener(v->{if(!valid||busy)return;if(draft.paste())write("paste",Collections.singletonList(draft.fingerprint),draft.destination,draft.token,dialog);else write(draft.action,keys,"",draft.token,dialog);});});dialog.show();
 }
 private void write(String operation,List<String> keys,String value){write(operation,keys,value,expected,null);}
 private void write(String operation,List<String> keys,String value,final String token,final AlertDialog editing){
  final String currentFolder = folder;
  write(editing, store -> operation.equals("paste")
    ? ObjectClipboardWrites.pasteInFolder(store,project,value,token,keys.get(0))
    : ObjectTreeWrites.apply(store,project,operation,keys,value,token,currentFolder));
 }
 private interface ProjectEdit {
  ObjectTreeWrites.EditResult apply(ProjectStore store) throws IOException;
 }
 private void write(AlertDialog editing, ProjectEdit edit) {
  if(busy||snapshot==null)return;enabled(false);adapter.notifyDataSetChanged();status.setText("Сохранение…");if(editing!=null){editing.getButton(-1).setEnabled(false);editing.getButton(-2).setEnabled(false);editing.setCancelable(false);}
  worker.execute(()->{ProjectStore store=new ProjectStore(this);try{ObjectTreeWrites.EditResult result=edit.apply(store);Element root=result.project.root();
    final List<ObjectTree.Row> data=ObjectTree.rows(root);final String newToken=ObjectTree.token(root);final ObjectListing index=ObjectListing.build(root,data);
    runOnUiThread(()->{if(disposed)return;if(editing!=null)editing.dismiss();snapshot=root;rows=data;listing=index;expected=newToken;folder=result.folder;selected.clear();rememberView();enabled(true);render();status.setText("Изменения сохранены");});
   }catch(Exception e){runOnUiThread(()->{if(disposed)return;enabled(true);adapter.notifyDataSetChanged();status.setText("Изменения не сохранены: "+e.getMessage());if(editing!=null){editing.getButton(-1).setEnabled(true);editing.getButton(-2).setEnabled(true);editing.setCancelable(true);}notice(e.getMessage());});}finally{store.close();}});
 }
 private SharedPreferences viewPrefs(){return getSharedPreferences("object-manager-view",0);}
 private void restoreView(){SharedPreferences prefs=viewPrefs();String prefix=project+(rightActive?"_right_":"_");try{folder=prefs.getString(prefix+"folder","");if(folder==null)folder="";expected=prefs.getString(prefix+"token",null);viewOptions=readOptions(prefs,prefix);}catch(RuntimeException bad){folder="";expected=null;viewOptions=ObjectListing.Options.defaults();}}
 private ObjectListing.Options readOptions(SharedPreferences prefs,String prefix){
  return new ObjectListing.Options(prefs.getString(prefix+"query",""),prefs.getInt(prefix+"kind",0),prefs.getInt(prefix+"visibility",0),prefs.getInt(prefix+"sort",0),prefs.getBoolean(prefix+"recursive",false),prefs.getBoolean(prefix+"foldersFirst",false),prefs.getInt(prefix+"searchField",0),prefs.getInt(prefix+"dateMode",0),prefs.getString(prefix+"dateFrom",""),prefs.getString(prefix+"dateTo",""));
 }


 private void rememberView(){String prefix=project+(rightActive?"_right_":"_");viewPrefs().edit().putString(prefix+"folder",folder).putString(prefix+"token",expected).putString(prefix+"query",viewOptions.query).putInt(prefix+"searchField",viewOptions.searchField).putInt(prefix+"dateMode",viewOptions.dates.mode).putString(prefix+"dateFrom",viewOptions.dates.from).putString(prefix+"dateTo",viewOptions.dates.to).putInt(prefix+"kind",viewOptions.kind).putInt(prefix+"visibility",viewOptions.visibility).putInt(prefix+"sort",viewOptions.sort).putBoolean(prefix+"recursive",viewOptions.recursive).putBoolean(prefix+"foldersFirst",viewOptions.foldersFirst).commit();}
 private Spinner option(LinearLayout form,String title,String[] names,int current){TextView label=new TextView(this);label.setText(title);form.addView(label);Spinner spinner=new Spinner(this);spinner.setContentDescription(title);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,names);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);spinner.setSelection(current);form.addView(spinner);return spinner;}
 private CheckBox option(LinearLayout form,String title,boolean current){CheckBox box=new CheckBox(this);box.setText(title);box.setChecked(current);form.addView(box);return box;}
 private ObjectFormDraft readForm(Bundle state){if(state==null)return null;try{return new ObjectFormDraft(state.getLong("project"),state.getString("kind"),state.getStringArray("texts"),state.getIntArray("starts"),state.getIntArray("ends"),state.getInt("focus",-1),state.getIntArray("choices"),state.getBooleanArray("checks"),state.getString("error"));}catch(IllegalArgumentException e){return null;}}
 private Bundle saveForm(){ObjectFormDraft draft=activeForm==null?pendingForm:activeForm.capture();if(draft==null)return null;Bundle state=new Bundle();state.putLong("project",draft.project);state.putString("kind",draft.kind);state.putStringArray("texts",draft.texts());state.putIntArray("starts",draft.starts());state.putIntArray("ends",draft.ends());state.putInt("focus",draft.focus);state.putIntArray("choices",draft.choices());state.putBooleanArray("checks",draft.checks());state.putString("error",draft.error);return state;}
 private void restoreForm(){ObjectFormDraft draft=pendingForm;pendingForm=null;if(draft==null||editorDialog!=null||activeForm!=null)return;if(!draft.appliesTo(project)){status.setText("Черновик формы другого проекта не восстановлен");return;}if(draft.kind.equals("search"))searchOptions(draft);else dateOptions(draft);}
 private final class FormUi {
  final long scope=project;final String kind;final EditText[] inputs;final Spinner[] spinners;final CheckBox[] boxes;final TextView error;final LinearLayout pane=new LinearLayout(ObjectManagerActivity.this);AlertDialog dialog;
  FormUi(String kind,LinearLayout content,EditText[] inputs,Spinner[] spinners,CheckBox[] boxes,TextView error){this.kind=kind;this.inputs=inputs;this.spinners=spinners;this.boxes=boxes;this.error=error;pane.setOrientation(LinearLayout.VERTICAL);pane.addView(scroll(content),new LinearLayout.LayoutParams(-1,0,1));}
  ObjectFormDraft capture(){String[] text=new String[inputs.length];int[] start=new int[inputs.length],end=new int[inputs.length],choices=new int[spinners.length];boolean[] checks=new boolean[boxes.length];int focus=-1;for(int i=0;i<inputs.length;i++){text[i]=inputs[i].getText().toString();start[i]=inputs[i].getSelectionStart();end[i]=inputs[i].getSelectionEnd();if(inputs[i].hasFocus())focus=i;}for(int i=0;i<spinners.length;i++)choices[i]=spinners[i].getSelectedItemPosition();for(int i=0;i<boxes.length;i++)checks[i]=boxes[i].isChecked();return new ObjectFormDraft(scope,kind,text,start,end,focus,choices,checks,error==null?"":error.getText().toString());}
  void bind(AlertDialog dialog){this.dialog=dialog;activeForm=this;dialog.setOnDismissListener(d->{if(activeForm==this)activeForm=null;});}
  void shown(ObjectFormDraft draft){
   // Keep native styled buttons and their handlers, but reserve their full row.
   // A stacked native ButtonBar was clipped by the floating portrait IME window.
   View oldPanel=dialog.getWindow().getDecorView().findViewById(getResources().getIdentifier("buttonPanel","id","android"));LinearLayout actions=new LinearLayout(ObjectManagerActivity.this);actions.setBaselineAligned(false);
   for(int which:new int[]{-3,-2,-1}){Button button=dialog.getButton(which);if(button==null)continue;android.text.method.TransformationMethod transform=button.getTransformationMethod();if(button.getParent() instanceof ViewGroup)((ViewGroup)button.getParent()).removeView(button);button.setSingleLine(false);button.setTransformationMethod(transform);button.setMaxLines(2);button.setEllipsize(null);int horizontal=WorkspaceUi.dp(ObjectManagerActivity.this,4);button.setPadding(horizontal,button.getPaddingTop(),horizontal,button.getPaddingBottom());button.setMinHeight(WorkspaceUi.dp(ObjectManagerActivity.this,48));button.setMinimumHeight(WorkspaceUi.dp(ObjectManagerActivity.this,48));actions.addView(button,new LinearLayout.LayoutParams(0,-2,which==-1?1.25f:which==-2?.75f:1f));}
   if(oldPanel!=null)oldPanel.setVisibility(View.GONE);pane.addView(actions,new LinearLayout.LayoutParams(-1,-2));styleDialog(dialog);
   if(draft!=null){int[] starts=draft.starts(),ends=draft.ends();if(draft.focus>=0&&inputs[draft.focus].isEnabled())inputs[draft.focus].requestFocus();else if(draft.focus<0){pane.setFocusableInTouchMode(true);pane.requestFocus();}for(int i=0;i<inputs.length;i++)inputs[i].setSelection(starts[i],ends[i]);}
  }
 }
 private void searchOptions(){searchOptions(null);}
 private void searchOptions(ObjectFormDraft draft){
  int[] choices=draft==null?new int[]{viewOptions.searchField,viewOptions.kind,viewOptions.visibility,viewOptions.sort}:draft.choices();boolean[] checks=draft==null?new boolean[]{viewOptions.recursive,viewOptions.foldersFirst}:draft.checks();
  LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(16,8,16,8);EditText query=input();query.setSingleLine(true);query.setHint("Слова, * и ?");query.setContentDescription("Текст для поиска");query.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(256)});query.setText(draft==null?viewOptions.query:draft.texts()[0]);form.addView(query);
  Spinner searchField=option(form,"Искать в",ObjectListing.SEARCH_FIELDS,choices[0]);Spinner kind=option(form,"Тип объектов",ObjectListing.KINDS,choices[1]),visibility=option(form,"Видимость объектов",ObjectListing.VISIBILITY,choices[2]),sort=option(form,"Сортировать по",ObjectListing.SORTS,choices[3]);CheckBox recursive=option(form,"С вложенными папками",checks[0]),first=option(form,"Папки вначале",checks[1]);FormUi ui=new FormUi("search",form,new EditText[]{query},new Spinner[]{searchField,kind,visibility,sort},new CheckBox[]{recursive,first},null);
  AlertDialog dialog=dialog().setTitle("Поиск и фильтры").setView(ui.pane).setPositiveButton("Применить",(d,w)->{viewOptions=new ObjectListing.Options(query.getText().toString(),kind.getSelectedItemPosition(),visibility.getSelectedItemPosition(),sort.getSelectedItemPosition(),recursive.isChecked(),first.isChecked(),searchField.getSelectedItemPosition(),viewOptions.dates.mode,viewOptions.dates.from,viewOptions.dates.to);rememberView();render();}).setNeutralButton("Сбросить",(d,w)->{viewOptions=ObjectListing.Options.defaults();rememberView();render();}).setNegativeButton("Отмена",null).create();ui.bind(dialog);dialog.setOnShowListener(d->ui.shown(draft));dialog.show();
 }

 private EditText dateInput(LinearLayout form,String title,String value){TextView label=new TextView(this);label.setText(title);form.addView(label);EditText input=input();input.setSingleLine(true);input.setHint("ГГГГ-ММ-ДД");input.setContentDescription(title);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(10)});input.setText(value);form.addView(input);return input;}
 private ObjectListing.Options withDates(int mode,String from,String to){return new ObjectListing.Options(viewOptions.query,viewOptions.kind,viewOptions.visibility,viewOptions.sort,viewOptions.recursive,viewOptions.foldersFirst,viewOptions.searchField,mode,from,to);}
 private void dateOptions(){dateOptions(null);}
 private void dateOptions(ObjectFormDraft draft){
  int selectedMode=draft==null?viewOptions.dates.mode:draft.choices()[0];String[] values=draft==null?new String[]{viewOptions.dates.from,viewOptions.dates.to}:draft.texts();LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(16,8,16,8);TextView info=new TextView(this);info.setText("Собственные TimeStamp / TimeSpan объекта. Это не дата создания файла. Период задаётся целыми днями UTC, обе даты включены. Пустая граница не ограничивает период.");form.addView(info);
  Spinner mode=option(form,"Отбор по дате",KmlTimeFilter.MODES,selectedMode);EditText from=dateInput(form,"С даты (UTC)",values[0]),to=dateInput(form,"По дату (UTC)",values[1]);from.setEnabled(selectedMode==2);to.setEnabled(selectedMode==2);TextView error=new TextView(this);error.setTextColor(0xffb00020);error.setText(draft==null?"":draft.error);form.addView(error);final int[] lastMode={selectedMode};
  mode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int position,long id){int current=mode.getSelectedItemPosition();from.setEnabled(current==2);to.setEnabled(current==2);if(current!=lastMode[0]){error.setText("");lastMode[0]=current;}}public void onNothingSelected(AdapterView<?> p){}});
  FormUi ui=new FormUi("dates",form,new EditText[]{from,to},new Spinner[]{mode},new CheckBox[0],error);AlertDialog dialog=dialog().setTitle("Даты KML").setView(ui.pane).setPositiveButton("Применить",null).setNeutralButton("Сбросить даты",(d,w)->{viewOptions=withDates(0,"","");rememberView();render();}).setNegativeButton("Отмена",null).create();ui.bind(dialog);
  dialog.setOnShowListener(d->{ui.shown(draft);dialog.getButton(-1).setOnClickListener(v->{try{ObjectListing.Options next=withDates(mode.getSelectedItemPosition(),from.getText().toString(),to.getText().toString());viewOptions=next;rememberView();render();dialog.dismiss();}catch(IllegalArgumentException bad){error.setText(bad.getMessage());}});});dialog.show();
 }

 private void notice(String text){dialog().setMessage(text).setPositiveButton("Понятно",null).show();}
 protected void onSaveInstanceState(Bundle out){out.putByteArray("kmzRevision",kmzRevision);out.putString("breadcrumbRevision",breadcrumbRevision);out.putBoolean("rightActive",rightActive);out.putBundle("otherPane",saveOtherPane());out.putString("initialFolderId",initialFolderId);super.onSaveInstanceState(out);out.putLong("viewProject",project);out.putString("folder",folder);out.putString("token",expected);out.putBundle("svg",pendingSvg);out.putBundle("iconLibrary",pendingIconLibrary);out.putBundle("editor",saveEditor());out.putBundle("selection",saveSelection());out.putBundle("form",saveForm());out.putBundle("move",saveMove());out.putBundle("chooser",saveChooser());out.putBundle("confirmation",saveConfirmation());rememberView();}
 protected void onResume(){super.onResume();if(refreshOnResume&&!busy){refreshOnResume=false;load();}}
 public void onBackPressed(){if(busy)return;if(viewOptions.filtered()){viewOptions=new ObjectListing.Options("",0,0,viewOptions.sort,false,viewOptions.foldersFirst);rememberView();render();return;}if(!folder.isEmpty())parent();else super.onBackPressed();}
 protected void onDestroy(){disposed=true;if(breadcrumbDialog!=null)breadcrumbDialog.dismiss();if(editorDialog!=null)editorDialog.dismiss();if(activeForm!=null)activeForm.dialog.dismiss();if(moveDialog!=null)moveDialog.dismiss();if(chooserDialog!=null)chooserDialog.dismiss();if(confirmationDialog!=null)confirmationDialog.dismiss();worker.shutdown();super.onDestroy();}
}
