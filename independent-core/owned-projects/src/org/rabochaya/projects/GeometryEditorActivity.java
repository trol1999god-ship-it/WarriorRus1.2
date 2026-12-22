package org.rabochaya.projects;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.w3c.dom.Element;

/** Own editor of individual routes, polygon boundaries and MultiGeometry parts. */
public final class GeometryEditorActivity extends Activity {
    private static final String VERTEX_SESSION=UUID.randomUUID().toString();
    private GeometryMapUndoDraft pendingMapUndo;
    private GeometryCloseDraft pendingClose,closeDraft;private AlertDialog closeDialog;private String closeError="",pendingCloseError="";private boolean closeDecisionComplete,closeDraftConflict;
    private GeometryPartChoiceDraft pendingPartChoice,partChoice;private AlertDialog partChoiceDialog;private boolean partChoiceChecking;private String partChoiceError="",pendingPartChoiceError="";
    private GeometryConfirmationDraft pendingGeometryConfirmation,geometryConfirmation,stagedHoleDeletion;
    private AlertDialog geometryConfirmationDialog;private boolean geometryChecking,restoreHoleDeletion;private String geometryConfirmationError="",pendingGeometryError="";
    private Runnable vertexLayoutCleanup;
    private VertexEditDraft pendingVertex,vertexDraft;private EditText vertexInput;private TextView vertexError;private AlertDialog vertexDialog;
    private long project;
    private String featureId;
    private List<GeometryEdits.Part> parts;
    private LinearLayout root;
    private TextView status,heading,coordinateHint;private LinearLayout compactMapControls;
    private Spinner selector;
    private EditText input;
    private FrameLayout body;
    private Button mode;
    private GeometryMapState mapState;
    private GeometryMapCanvas mapCanvas;
    private boolean mapMode,restoreMap;
    private GeometryDraft ownedDraft;
    private int restoreSelection=-1;
    private double[] mapViewport;
    private String preferredKey;
    private Button save,more,close;private AlertDialog profileDialog;
    private Toast notice;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private boolean busy,disposed,selecting,addingHole,orphan,profileRunning,canSplitLine,canUngroupPoints,canSplitTrackSegments,canMergeTrack;
    private int current=-1;
    private String expected,base="";

    public static void open(Activity parent,long project,String feature) {
        parent.startActivity(new Intent(parent,GeometryEditorActivity.class).putExtra("project",project).putExtra("feature",feature));
    }
    private File drafts(){return new File(getFilesDir(),"geometry-drafts");}
    protected void onCreate(Bundle state) {
        super.onCreate(state);project=getIntent().getLongExtra("project",-1);featureId=getIntent().getStringExtra("feature");if(state!=null)pendingVertex=readVertex(state.getBundle("vertex"));
        if(state!=null){Bundle closing=state.getBundle("close_intent");pendingClose=readClose(closing);pendingCloseError=closing==null?"":boundedConfirmationError(closing.getString("error"));Bundle navigation=state.getBundle("part_choice");pendingPartChoice=readPartChoice(navigation);pendingPartChoiceError=navigation==null?"":boundedConfirmationError(navigation.getString("error"));Bundle confirmation=state.getBundle("geometry_confirmation");pendingGeometryConfirmation=readGeometryConfirmation(confirmation);restoreHoleDeletion=confirmation!=null&&confirmation.getBoolean("staged",false);pendingGeometryError=confirmation==null?"":boundedConfirmationError(confirmation.getString("error"));if(state.getLong("geometry_owner",-1)==project&&featureId!=null&&featureId.equals(state.getString("geometry_feature"))){restoreMap=state.getBoolean("geometry_map",false);Object retained=getLastNonConfigurationInstance();if(restoreMap&&retained instanceof GeometryMapUndoDraft)pendingMapUndo=(GeometryMapUndoDraft)retained;restoreSelection=state.getInt("geometry_selected",-1);mapViewport=state.getDoubleArray("geometry_viewport");preferredKey=state.getString("geometry_part");}}
        getWindow().setStatusBarColor(0xff1c2518);getWindow().setNavigationBarColor(0xff1c2518);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);int pad=WorkspaceUi.dp(this,12);root.setPadding(pad,pad,pad,pad);root.setBackgroundColor(MultiCam.PAPER);setContentView(root);
        status=label("Открытие геометрии…",16);root.addView(status);load();
    }
    private TextView label(String text,int size){TextView v=new TextView(this);v.setText(text);v.setTextColor(-1);v.setTextSize(size);v.setTypeface(WorkspaceUi.font(this));return v;}
    private Button button(LinearLayout parent,String text,Runnable action){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTypeface(WorkspaceUi.font(this));parent.addView(b,new LinearLayout.LayoutParams(-1,-2));b.setOnClickListener(v->{if(!busy)action.run();});return b;}
    private void enabled(boolean on){busy=!on;for(View v:new View[]{more,close})if(v!=null)v.setEnabled(on);if(selector!=null)selector.setEnabled(on&&stagedHoleDeletion==null);if(input!=null)input.setEnabled(on&&!orphan&&stagedHoleDeletion==null);if(save!=null)save.setEnabled(on&&!orphan&&(stagedHoleDeletion==null||geometryConfirmationMatches(stagedHoleDeletion)));if(mode!=null)mode.setEnabled(on&&!orphan&&stagedHoleDeletion==null);if(mapCanvas!=null)mapCanvas.setEditingEnabled(on&&!orphan&&stagedHoleDeletion==null);}
    private void actions(){
        final List<String> choices=new ArrayList<>();GeometryEdits.Part part=parts.get(current);final String sourceText=input.getText().toString(),sourceToken=expected;
        if(stagedHoleDeletion!=null)choices.add("Отменить удаление контура");
        else{if(!orphan&&!addingHole&&part.polygon&&!part.hole)choices.add("Добавить внутренний контур");
        if(!orphan&&!addingHole&&part.hole)choices.add("Удалить внутренний контур");
        if(!orphan)choices.add("Редактировать вершины");if(!orphan&&canUngroupPoints&&!dirty())choices.add("Разгруппировать точки");if(!orphan&&!"Point".equals(part.type))choices.add("Профиль DEM");}
        if(!orphan&&!addingHole&&stagedHoleDeletion==null&&canSplitTrackSegments&&!dirty()
                &&part.key.matches("0\\.[1-9][0-9]*"))choices.add("Разделить перед сегментом");
        if(!orphan&&!addingHole&&stagedHoleDeletion==null&&canMergeTrack&&!dirty())choices.add("Объединить с треком GPX");
        choices.add("Копировать ввод");choices.add("Перечитать объект");
        new AlertDialog.Builder(this).setTitle("Действия с контуром").setItems(choices.toArray(new String[choices.size()]),(d,w)->{String selected=choices.get(w);if(selected.equals("Отменить удаление контура")){cancelStagedHoleDeletion();}else if(selected.equals("Редактировать вершины")){textMode();vertices();}else if(selected.equals("Добавить внутренний контур"))newHole();else if(selected.equals("Удалить внутренний контур")){if(dirty()){status.setText("Сначала сохраните или отмените текущий ввод");return;}try{openGeometryConfirmation(new GeometryConfirmationDraft(project,featureId,VERTEX_SESSION,part.key,sourceToken,VertexEditDraft.stamp(sourceText),part.type,"hole",false,-1),"");}catch(IllegalArgumentException error){status.setText(error.getMessage());}}else if(selected.equals("Объединить с треком GPX"))chooseTrackToMerge(part);else if(selected.equals("Разделить перед сегментом"))confirmTrackSplit(part);else if(selected.equals("Разгруппировать точки"))confirmUngroup(part);else if(selected.equals("Профиль DEM"))profile();else if(selected.equals("Перечитать объект"))discardReload();else{android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(clipboard!=null)clipboard.setPrimaryClip(ClipData.newPlainText("Координаты WGS 84",input.getText().toString()));}}).setNegativeButton("Закрыть",null).show();
    }
    private void profile(){
        if(profileRunning||busy||disposed||orphan||current<0||stagedHoleDeletion!=null)return;
        if(getIntent().getLongExtra("project",-1)!=project||!featureId.equals(getIntent().getStringExtra("feature"))){status.setText("Контекст профиля изменился; откройте объект заново");return;}
        final GeometryEdits.Part part=parts.get(current);final String raw=input.getText().toString();final GeometryCloseDraft context;final List<double[]> points;
        try{if(!expected.equals(part.token))throw new IllegalStateException("Объект изменён; перечитайте его перед построением профиля");points=GeometryCoordinates.parse(raw,addingHole?"Polygon":part.type);context=new GeometryCloseDraft(project,featureId,VERTEX_SESSION,part.key,expected,part.type,addingHole,mapMode,VertexEditDraft.stamp(raw));}catch(RuntimeException invalid){status.setText(invalid.getMessage());return;}
        if(mapCanvas!=null)mapCanvas.cancelGesture();profileRunning=true;status.setText("Расчёт локального профиля DEM…");
        worker.execute(()->{ProjectStore store=null;DemProfile result=null;String error=null;try{store=new ProjectStore(this);
            Element feature=store.load(project).byId(featureId);if(!profileFeature(feature,context))throw new IOException("Объект изменился; профиль не открыт");
            File source=DemActivity.file(this,project);String stamp;HgtRaster reader;synchronized(LocalRasterStore.class){stamp=LocalRasterStore.stamp(source);reader=HgtRaster.owned(source,project);}try(HgtRaster owned=reader){result=DemProfile.sample(owned,points,512);}
            synchronized(LocalRasterStore.class){if(!stamp.equals(LocalRasterStore.stamp(source)))throw new IOException("DEM заменён; повторите расчёт");}
            feature=store.load(project).byId(featureId);if(!profileFeature(feature,context))throw new IOException("Объект изменился; профиль не открыт");
        }catch(Exception failed){error=failed.getMessage();}finally{if(store!=null)store.close();}
        final DemProfile ready=result;final String failure=error;runOnUiThread(()->{if(disposed||isFinishing()||isDestroyed())return;profileRunning=false;if(busy||closeDialog!=null||partChoiceDialog!=null||geometryConfirmationDialog!=null||vertexDialog!=null)return;if(getIntent().getLongExtra("project",-1)!=project||!featureId.equals(getIntent().getStringExtra("feature"))||!closeMatches(context)){status.setText("Ввод или выбор изменились; повторите расчёт профиля");return;}if(failure!=null){status.setText("Профиль не открыт: "+failure);return;}showProfile(ready);});});
    }
    private boolean profileFeature(Element feature,GeometryCloseDraft context){if(feature==null)return false;for(GeometryEdits.Part part:GeometryEdits.parts(feature))if(part.key.equals(context.key)&&context.token.equals(part.token)&&part.type.equals(context.type)&&part.hole==context.hole)return true;return false;}
    private void showProfile(DemProfile profile){
        int mode=DisplayUnits.distanceMode(this);
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setFocusableInTouchMode(true);content.setPadding(12,8,12,8);content.setBackgroundColor(MultiCam.PAPER);
        TextView explanation=label(String.format(java.util.Locale.US,"Снимок текущего ввода. %.3f км — сумма дуг по сфере между вершинами; %d/%d отсчётов DEM. Высоты исходного SRTM в метрах; без преобразования датума. Отсчёты линейно по широте/долготе. Координаты и высоты объекта не меняются.",profile.length/1000,profile.valid,profile.height.length),15);content.addView(label("Выбранный контур: "+parts.get(current).name,15));content.addView(explanation);
        if(mode!=0)explanation.setText("Длина: "+DisplayUnits.distance(profile.length,mode)+". "+profile.valid+"/"+profile.height.length
            +" отсчётов DEM. Высоты исходного SRTM без преобразования датума. Координаты и высоты объекта сохраняются.");
        content.addView(new DemProfileView(this,profile),new LinearLayout.LayoutParams(-1,WorkspaceUi.dp(this,180)));
        if(profile.valid>0)content.addView(label(String.format(java.util.Locale.US,"Отсчёты: min %.1f м; max %.1f м. Набор %.1f м; спуск %.1f м между соседними известными отсчётами. Пропуски не заполнены.",profile.min,profile.max,profile.gain,profile.loss),15));
        if(mode!=0&&profile.valid>0)((TextView)content.getChildAt(content.getChildCount()-1)).setText("Отсчёты: min "
            +DisplayUnits.elevation(profile.min,mode)+"; max "+DisplayUnits.elevation(profile.max,mode)
            +". Набор "+DisplayUnits.elevation(profile.gain,mode)+"; спуск "+DisplayUnits.elevation(profile.loss,mode)+".");
        int riseIndex=-1,fallIndex=-1;
        double ascent=0,descent=0;
        for(int i=1;i<profile.height.length;i++){
            double run=profile.distance[i]-profile.distance[i-1];
            double rise=profile.height[i]-profile.height[i-1];
            if(!(run>0)||Double.isNaN(rise))continue;
            if(rise/run>ascent){ascent=rise/run;riseIndex=i;}
            if(rise/run<descent){descent=rise/run;fallIndex=i;}
        }
        if(riseIndex>=0||fallIndex>=0){
            int slopeMode=DisplayUnits.slopeMode(this);
            StringBuilder grades=new StringBuilder("Уклон DEM");
            if(riseIndex>=0)grades.append(" · подъём ").append(DisplayUnits.slope(profile.distance[riseIndex]-profile.distance[riseIndex-1],
                profile.height[riseIndex]-profile.height[riseIndex-1],slopeMode));
            if(fallIndex>=0)grades.append(" · спуск ").append(DisplayUnits.slope(profile.distance[fallIndex]-profile.distance[fallIndex-1],
                profile.height[fallIndex]-profile.height[fallIndex-1],slopeMode));
            content.addView(label(grades.toString(),15));
        }
        StringBuilder rows=new StringBuilder("Расстояние, км · высота DEM, м\n");for(int i=0;i<profile.height.length;i++)rows.append(String.format(java.util.Locale.US,"%.3f · %s\n",profile.distance[i]/1000,Double.isNaN(profile.height[i])?"нет данных":String.format(java.util.Locale.US,"%.1f",profile.height[i])));if(mode!=0){
            rows.setLength(0);rows.append("Расстояние · высота DEM\n");
            for(int i=0;i<profile.height.length;i++)rows.append(DisplayUnits.distance(profile.distance[i],mode))
                .append(" · ").append(Double.isNaN(profile.height[i])?"нет данных":DisplayUnits.elevation(profile.height[i],mode)).append('\n');
        }TextView table=label(rows.toString(),14);table.setTextIsSelectable(true);content.addView(table);ScrollView scroll=new ScrollView(this);scroll.addView(content);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Профиль DEM").setView(scroll).setPositiveButton("Закрыть",null).create();android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(keyboard!=null)keyboard.hideSoftInputFromWindow(root.getWindowToken(),0);profileDialog=dialog;dialog.setOnDismissListener(d->{if(profileDialog==dialog)profileDialog=null;});dialog.setOnShowListener(d->{vertexFont(dialog.getWindow().getDecorView());});dialog.show();status.setText("Профиль — только чтение. Для записи геометрии требуется отдельное «Сохранить»");
    }
    private void vertices(){
        final GeometryEdits.Part sourcePart=parts.get(current);final String sourceToken=expected;final boolean sourceAdding=addingHole;
        final String text=input.getText().toString(),type=addingHole?"Polygon":parts.get(current).type;
        final List<String> rows;
        try{rows=GeometryVertices.rows(text,type);}catch(IllegalArgumentException e){input.setError(e.getMessage());return;}
        String[] names=new String[rows.size()];for(int i=0;i<names.length;i++)names[i]=(i+1)+". "+rows.get(i);
        new AlertDialog.Builder(this).setTitle("Вершины: широта долгота высота").setItems(names,(d,index)->{
            List<String> titles=new ArrayList<>(),operations=new ArrayList<>();
            titles.add("Изменить координаты");operations.add("replace");
            if(!"Point".equals(type)){
                titles.add("Вставить перед");operations.add("before");titles.add("Вставить после");operations.add("after");
                if(index>0){titles.add("Переместить вверх");operations.add("up");}
                if(index+1<rows.size()){titles.add("Переместить вниз");operations.add("down");}
                titles.add("Удалить вершину");operations.add("delete");
                if(canSplitLine && !dirty() && index>0 && index+1<rows.size()){
                    titles.add("Разделить здесь");operations.add("split");
                }
            }
            new AlertDialog.Builder(this).setTitle("Вершина "+(index+1)).setItems(titles.toArray(new String[titles.size()]),(dialog,which)->{
                final String operation=operations.get(which);
                if(operation.equals("replace")||operation.equals("before")||operation.equals("after")){
                    try{openVertexEditor(new VertexEditDraft(project,featureId,VERTEX_SESSION,parts.get(current).key,expected,VertexEditDraft.stamp(text),type,addingHole,index,operation,rows.get(index),0,rows.get(index).length(),""));}catch(IllegalArgumentException error){status.setText(error.getMessage());}
                }else if(operation.equals("delete")){try{openGeometryConfirmation(new GeometryConfirmationDraft(project,featureId,VERTEX_SESSION,sourcePart.key,sourceToken,VertexEditDraft.stamp(text),type,"vertex",sourceAdding,index),"");}catch(IllegalArgumentException error){status.setText(error.getMessage());}}
                else if(operation.equals("split"))confirmSplit(sourcePart,index);
                else applyVertex(text,type,index,operation,null,null);
            }).setNegativeButton("Отмена",null).show();
        }).setNegativeButton("Закрыть",null).show();
    }
    private interface SavedGeometryChange {
        void apply(ProjectStore store)throws IOException;
    }

    private void confirmSplit(GeometryEdits.Part source,int vertex){
        confirmSavedGeometryChange(source,"Разделить линию на два объекта в этой вершине?","Разделить",
            "Линия разделена",store->ObjectTreeWrites.splitLine(store,project,featureId,source.key,source.token,vertex));
    }

    private void chooseTrackToMerge(GeometryEdits.Part source){
        enabled(false);
        worker.execute(()->{
            List<String> titles=new ArrayList<>(),ids=new ArrayList<>(),tokens=new ArrayList<>();
            String failure=null;
            ProjectStore store=new ProjectStore(this);
            try{
                Element first=store.load(project).byId(featureId);
                if(first==null)throw new IOException("Трек больше не существует");
                for(org.w3c.dom.Node node=first.getParentNode().getFirstChild();node!=null;node=node.getNextSibling()){
                    if(!(node instanceof Element)||node==first||!GpxExchange.canMergeTrack((Element)node))continue;
                    Element other=(Element)node;
                    String id=other.getAttribute("id");
                    if(id.isEmpty())continue;
                    List<GeometryEdits.Part> segments=GeometryEdits.parts(other);
                    if(segments.isEmpty())continue;
                    String title=ObjectExchange.text(other,"name").trim();
                    titles.add((title.isEmpty()?"Трек GPX":title)+" · "+segments.size()+" сегм.");
                    ids.add(id);
                    tokens.add(segments.get(0).token);
                }
            }catch(Exception error){failure=error.getMessage();}
            finally{store.close();}
            final String error=failure;
            runOnUiThread(()->{
                if(disposed)return;
                enabled(true);
                if(error!=null){status.setText(error);return;}
                if(titles.isEmpty()){status.setText("В этой папке нет другого трека GPX");return;}
                WorkspaceUi.showDialog(this,new AlertDialog.Builder(this).setTitle("Добавить сегменты из трека")
                    .setItems(titles.toArray(new String[0]),(dialog,index)->confirmSavedGeometryChange(source,
                        "Создать отдельный трек из двух наборов сегментов?","Создать","Объединённый трек сохранён",
                        writer->ObjectTreeWrites.mergeTracks(writer,project,featureId,ids.get(index),source.token,tokens.get(index))))
                    .setNegativeButton("Отмена",null));
            });
        });
    }

    private void confirmTrackSplit(GeometryEdits.Part source){
        confirmSavedGeometryChange(source,"Сохранить этот и последующие сегменты отдельным треком?","Разделить",
            "Трек разделён",store->ObjectTreeWrites.splitTrackSegments(store,project,featureId,source.key,source.token));
    }

    private void confirmUngroup(GeometryEdits.Part source){
        confirmSavedGeometryChange(source,"Сохранить каждую точку как отдельный объект?","Разгруппировать",
            "Точки разгруппированы",store->ObjectTreeWrites.ungroupPoints(store,project,featureId,source.token));
    }

    private void confirmSavedGeometryChange(GeometryEdits.Part source,String message,String button,
                                            String success,SavedGeometryChange operation){
        WorkspaceUi.showDialog(this,new AlertDialog.Builder(this).setMessage(message)
            .setNegativeButton("Отмена",null).setPositiveButton(button,(dialog,which)->{
                if(busy||disposed||dirty()||current<0||parts.get(current)!=source||!source.token.equals(expected)){
                    status.setText("Геометрия изменилась. Откройте действие заново");
                    return;
                }
                enabled(false);
                status.setText("Сохранение геометрии…");
                worker.execute(()->{
                    ProjectStore store=new ProjectStore(this);
                    try{
                        operation.apply(store);
                        runOnUiThread(()->{
                            if(disposed)return;
                            Toast.makeText(this,success,Toast.LENGTH_SHORT).show();
                            preferredKey=source.key.equals("0")?"0":"0.0";
                            load();
                        });
                    }catch(Exception error){
                        runOnUiThread(()->{if(!disposed){enabled(true);status.setText(error.getMessage());}});
                    }finally{store.close();}
                });
            }));
    }

    private boolean applyVertex(String original,String type,int index,String operation,String point,EditText field){return applyVertex(original,type,index,operation,point,field,null);}
    private boolean applyVertex(String original,String type,int index,String operation,String point,EditText field,TextView validation){
        if(busy||disposed||!input.getText().toString().equals(original)){status.setText("Ввод изменился; выберите вершину заново");return false;}
        try{String updated=GeometryVertices.edit(original,type,index,operation,point);clearNotice();input.setText(updated);input.setError(null);status.setText("Вершины изменены во вводе. Для записи объекта нажмите «Сохранить»");return true;}
        catch(IllegalArgumentException e){if(validation!=null){validation.setText(e.getMessage());validation.setVisibility(View.VISIBLE);}else if(field!=null)field.setError(e.getMessage());else status.setText(e.getMessage());return false;}
    }
    private GeometryPartChoiceDraft readPartChoice(Bundle b){if(b==null)return null;try{return new GeometryPartChoiceDraft(b.getLong("project"),b.getString("feature"),b.getString("session"),b.getString("sourceKey"),b.getString("sourceToken"),b.getString("sourceType"),b.getBoolean("adding"),b.getBoolean("map"),b.getString("stamp"),b.getString("targetKey"),b.getString("targetToken"),b.getString("targetType"));}catch(RuntimeException invalid){return null;}}
    private Bundle savePartChoice(){GeometryPartChoiceDraft d=partChoice!=null?partChoice:pendingPartChoice;if(d==null)return null;Bundle b=new Bundle();b.putLong("project",d.project);b.putString("feature",d.feature);b.putString("session",d.session);b.putString("sourceKey",d.sourceKey);b.putString("sourceToken",d.sourceToken);b.putString("sourceType",d.sourceType);b.putBoolean("adding",d.addingHole);b.putBoolean("map",d.onMap);b.putString("stamp",d.mainStamp);b.putString("targetKey",d.targetKey);b.putString("targetToken",d.targetToken);b.putString("targetType",d.targetType);b.putString("error",boundedConfirmationError(d==pendingPartChoice?pendingPartChoiceError:partChoiceError));return b;}
    private int choiceTarget(GeometryPartChoiceDraft d){if(parts!=null)for(int i=0;i<parts.size();i++)if(parts.get(i).key.equals(d.targetKey))return i;return -1;}
    private boolean partChoiceMatches(GeometryPartChoiceDraft d){if(d==null||orphan||input==null||parts==null||current<0||current>=parts.size())return false;int target=choiceTarget(d);if(target<0)return false;GeometryEdits.Part source=parts.get(current),to=parts.get(target);return d.matches(project,featureId,VERTEX_SESSION,source.key,expected,source.token,source.type,source.hole,addingHole,mapMode,input.getText().toString(),to.key,to.token,to.type,to.hole);}
    private void requestPartChoice(int target){if(busy||disposed||target<0||target>=parts.size()||target==current)return;GeometryEdits.Part source=parts.get(current),to=parts.get(target);try{openPartChoice(new GeometryPartChoiceDraft(project,featureId,VERTEX_SESSION,source.key,expected,source.type,addingHole,mapMode,VertexEditDraft.stamp(input.getText().toString()),to.key,to.token,to.type),"");}catch(IllegalArgumentException invalid){status.setText(invalid.getMessage());}}
    private void restorePartChoice(){GeometryPartChoiceDraft d=pendingPartChoice;pendingPartChoice=null;String error=pendingPartChoiceError;pendingPartChoiceError="";if(d==null)return;if(!d.inSession(project,featureId,VERTEX_SESSION)){status.setText("Смена контура другого объекта или процесса не восстановлена");return;}if(vertexDialog!=null||geometryConfirmationDialog!=null){status.setText("Одновременные диалоги не восстановлены");return;}openPartChoice(d,error);}
    private void clearPartChoice(AlertDialog dialog){if(partChoiceDialog!=dialog)return;partChoiceDialog=null;partChoice=null;partChoiceError="";boolean checking=partChoiceChecking;partChoiceChecking=false;if(checking&&!disposed)enabled(true);}
    private void partChoiceFailure(GeometryPartChoiceDraft d,AlertDialog dialog,String error,boolean terminal){if(partChoice!=d||partChoiceDialog!=dialog)return;partChoiceError=boundedConfirmationError(error);dialog.setMessage("Сменить контур и отменить несохранённый ввод?\n\n"+partChoiceError);vertexFont(dialog.getWindow().getDecorView());dialog.getButton(-1).setEnabled(!terminal&&partChoiceMatches(d)&&!busy);}
    private void openPartChoice(final GeometryPartChoiceDraft d,String error){if(disposed||partChoiceDialog!=null)return;partChoice=d;partChoiceError=boundedConfirmationError(error);if(!partChoiceMatches(d)&&partChoiceError.isEmpty())partChoiceError="Геометрия или исходный ввод изменились. Смена контура заблокирована.";final AlertDialog dialog=new AlertDialog.Builder(this).setMessage("Сменить контур и отменить несохранённый ввод?"+(partChoiceError.isEmpty()?"":"\n\n"+partChoiceError)).setPositiveButton("Сменить контур",null).setNegativeButton("Продолжить редактирование",(closed,which)->clearPartChoice((AlertDialog)closed)).create();partChoiceDialog=dialog;dialog.setOnDismissListener(closed->clearPartChoice(dialog));dialog.setOnShowListener(shown->{vertexFont(dialog.getWindow().getDecorView());if(getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE)dialog.getWindow().setLayout(-1,-2);dialog.getButton(-1).setEnabled(partChoiceMatches(d)&&!busy);dialog.getButton(-1).setOnClickListener(v->confirmPartChoice(d,dialog));});dialog.show();}
    private void confirmPartChoice(final GeometryPartChoiceDraft d,final AlertDialog dialog){
        if(disposed||busy||partChoiceChecking||partChoice!=d||partChoiceDialog!=dialog)return;
        if(!partChoiceMatches(d)){partChoiceFailure(d,dialog,"Геометрия или исходный ввод изменились. Смена контура заблокирована.",true);return;}
        if(!persist()){partChoiceFailure(d,dialog,status.getText().toString(),false);return;}final GeometryDraft discarded=ownedDraft;partChoiceChecking=true;enabled(false);dialog.getButton(-1).setEnabled(false);
        worker.execute(()->{ProjectStore store=null;String failure=null;try{store=new ProjectStore(this);Element feature=store.load(d.project).byId(d.feature);boolean source=false,target=false;if(feature!=null)for(GeometryEdits.Part part:GeometryEdits.parts(feature)){if(d.sourceKey.equals(part.key)&&d.sourceToken.equals(part.token)&&d.sourceType.equals(part.type)&&d.sourceHole==part.hole)source=true;if(d.targetKey.equals(part.key)&&d.targetToken.equals(part.token)&&d.targetType.equals(part.type)&&d.targetHole==part.hole)target=true;}if(!source||!target)failure="Исходный или выбранный контур изменился. Смена контура заблокирована.";}catch(Exception invalid){failure="Не удалось проверить контуры: "+invalid.getMessage();}finally{if(store!=null)store.close();}final String error=failure;
            runOnUiThread(()->{if(disposed||partChoice!=d||partChoiceDialog!=dialog)return;partChoiceChecking=false;enabled(true);if(error!=null||!partChoiceMatches(d)){partChoiceFailure(d,dialog,error!=null?error:"Исходный ввод изменился. Смена контура заблокирована.",true);return;}try{if(discarded!=null&&!GeometryDraft.discardIfMatches(drafts(),project,featureId,discarded)){partChoiceFailure(d,dialog,"Более новый черновик оставлен. Перечитайте объект.",true);return;}int target=choiceTarget(d);clearPartChoice(dialog);dialog.dismiss();ownedDraft=null;choosePart(target);selecting=true;selector.setSelection(target);selecting=false;enabled(true);}catch(IOException invalid){partChoiceFailure(d,dialog,invalid.getMessage(),false);}});
        });
    }

    private String boundedConfirmationError(String value){return value==null?"":value.substring(0,Math.min(2048,value.length()));}
    private GeometryConfirmationDraft readGeometryConfirmation(Bundle b){if(b==null)return null;try{return new GeometryConfirmationDraft(b.getLong("project"),b.getString("feature"),b.getString("session"),b.getString("key"),b.getString("token"),b.getString("mainStamp"),b.getString("type"),b.getString("kind"),b.getBoolean("adding"),b.getInt("index"),b.getBoolean("map",false));}catch(RuntimeException e){return null;}}
    private Bundle saveGeometryConfirmation(){GeometryConfirmationDraft d=geometryConfirmation!=null?geometryConfirmation:stagedHoleDeletion!=null?stagedHoleDeletion:pendingGeometryConfirmation;if(d==null)return null;Bundle b=new Bundle();b.putLong("project",d.project);b.putString("feature",d.feature);b.putString("session",d.session);b.putString("key",d.key);b.putString("token",d.token);b.putString("mainStamp",d.mainStamp);b.putString("type",d.type);b.putString("kind",d.kind);b.putBoolean("adding",d.addingHole);b.putBoolean("map",d.onMap);b.putInt("index",d.index);b.putBoolean("staged",d==stagedHoleDeletion||d==pendingGeometryConfirmation&&restoreHoleDeletion);b.putString("error",boundedConfirmationError(d==pendingGeometryConfirmation?pendingGeometryError:geometryConfirmationError));return b;}
    private boolean geometryConfirmationMatches(GeometryConfirmationDraft d){if(d==null||input==null||parts==null||current<0||current>=parts.size()||orphan)return false;GeometryEdits.Part part=parts.get(current);return (!d.onMap||mapMode&&mapCanvas!=null&&mapState!=null&&mapState.selected()==d.index&&mapState.text().equals(input.getText().toString()))&&expected.equals(d.token)&&d.matches(project,featureId,VERTEX_SESSION,part.key,part.token,part.type,part.hole,addingHole,input.getText().toString());}
    private String geometryConfirmationMessage(GeometryConfirmationDraft d){return d.onMap?"Удалить выбранную вершину из текущего ввода?\n\nВершина "+(d.index+1):d.kind.equals("hole")?"Удалить только выбранный внутренний контур? Остальная область сохраняется.\n\nУдаление будет записано только кнопкой «Сохранить».":"Удалить вершину "+(d.index+1)+" из текущего ввода?";}
    private void cancelStagedHoleDeletion(){stagedHoleDeletion=null;enabled(true);status.setText("Удаление контура отменено; проект не изменён");}
    private void restoreGeometryConfirmation(){GeometryConfirmationDraft d=pendingGeometryConfirmation;pendingGeometryConfirmation=null;boolean staged=restoreHoleDeletion;restoreHoleDeletion=false;String error=pendingGeometryError;pendingGeometryError="";if(d==null)return;if(!d.inSession(project,featureId,VERTEX_SESSION)){status.setText("Подтверждение другого объекта или процесса не восстановлено");return;}if(vertexDialog!=null){status.setText("Одновременные диалоги не восстановлены");return;}if(staged){if(!d.kind.equals("hole")){status.setText("Недопустимое намерение удаления отклонено");return;}stagedHoleDeletion=d;enabled(true);status.setText(geometryConfirmationMatches(d)?"Удаление контура подготовлено. Для записи нажмите «Сохранить»":"Удаление заблокировано: геометрия или ввод изменились. Отмените намерение через «Действия»");}else openGeometryConfirmation(d,error);}
    private void clearGeometryConfirmation(AlertDialog dialog){if(geometryConfirmationDialog!=dialog)return;boolean checking=geometryChecking;geometryChecking=false;geometryConfirmation=null;geometryConfirmationDialog=null;geometryConfirmationError="";if(checking&&!disposed)enabled(true);}
    private void geometryConfirmationError(GeometryConfirmationDraft d,AlertDialog dialog,String error,boolean blocked){if(geometryConfirmation!=d||geometryConfirmationDialog!=dialog)return;geometryConfirmationError=boundedConfirmationError(error);dialog.setMessage(geometryConfirmationMessage(d)+(geometryConfirmationError.isEmpty()?"":"\n\n"+geometryConfirmationError));dialog.getButton(-1).setEnabled(!blocked&&geometryConfirmationMatches(d)&&!busy);vertexFont(dialog.getWindow().getDecorView());}
    private void openGeometryConfirmation(final GeometryConfirmationDraft d,String error){
        if(disposed||geometryConfirmationDialog!=null||vertexDialog!=null||stagedHoleDeletion!=null)return;if(!d.inSession(project,featureId,VERTEX_SESSION)){status.setText("Чужое намерение удаления отклонено");return;}
        geometryConfirmation=d;geometryConfirmationError=boundedConfirmationError(error);if(!geometryConfirmationMatches(d))geometryConfirmationError="Геометрия или исходный ввод изменились. Подтверждение заблокировано; отмените его и выберите действие заново.";
        final AlertDialog dialog=new AlertDialog.Builder(this).setMessage(geometryConfirmationMessage(d)+(geometryConfirmationError.isEmpty()?"":"\n\n"+geometryConfirmationError)).setPositiveButton(d.kind.equals("hole")?"Удалить контур":"Удалить",null).setNegativeButton("Отмена",(closed,which)->clearGeometryConfirmation((AlertDialog)closed)).create();geometryConfirmationDialog=dialog;
        dialog.setOnDismissListener(closed->clearGeometryConfirmation(dialog));dialog.setOnShowListener(shown->{vertexFont(dialog.getWindow().getDecorView());dialog.getButton(-1).setEnabled(geometryConfirmationMatches(d)&&!busy);dialog.getButton(-1).setOnClickListener(v->confirmGeometryDeletion(d,dialog));});dialog.show();
    }
    private void confirmGeometryDeletion(final GeometryConfirmationDraft d,final AlertDialog dialog){
        if(disposed||busy||geometryConfirmation!=d||geometryConfirmationDialog!=dialog)return;
        if(!geometryConfirmationMatches(d)){geometryConfirmationError(d,dialog,"Геометрия или исходный ввод изменились. Подтверждение заблокировано.",true);return;}
        if(!persist()){geometryConfirmationError(d,dialog,status.getText().toString(),false);return;}
        geometryChecking=true;enabled(false);dialog.getButton(-1).setEnabled(false);
        worker.execute(()->{ProjectStore store=null;String failure=null;try{store=new ProjectStore(this);Element feature=store.load(d.project).byId(d.feature);boolean valid=false;if(feature!=null)for(GeometryEdits.Part part:GeometryEdits.parts(feature))if(d.key.equals(part.key)&&d.token.equals(part.token)&&d.type.equals(part.type)&&d.hole==part.hole){valid=true;break;}if(!valid)failure="Геометрия изменилась или объект удалён. Подтверждение заблокировано.";}catch(Exception error){failure="Не удалось проверить исходный объект: "+error.getMessage();}finally{if(store!=null)store.close();}final String error=failure;
            runOnUiThread(()->{if(disposed||geometryConfirmation!=d||geometryConfirmationDialog!=dialog)return;geometryChecking=false;enabled(true);if(error!=null||!geometryConfirmationMatches(d)){geometryConfirmationError(d,dialog,error!=null?error:"Исходный ввод изменился. Подтверждение заблокировано.",true);return;}
                if(d.kind.equals("vertex")){if(d.onMap){if(mapCanvas==null||!mapCanvas.deleteConfirmed(d.index)){geometryConfirmationError(d,dialog,"Выбранная вершина изменилась. Подтверждение заблокировано.",true);return;}clearGeometryConfirmation(dialog);dialog.dismiss();return;}if(!applyVertex(input.getText().toString(),d.type,d.index,"delete",null,null)){geometryConfirmationError(d,dialog,status.getText().toString(),false);return;}clearGeometryConfirmation(dialog);dialog.dismiss();}
                else{clearGeometryConfirmation(dialog);dialog.dismiss();stagedHoleDeletion=d;enabled(true);status.setText("Удаление контура подготовлено. Для записи нажмите «Сохранить». Для отмены — «Действия» или «Назад»");}
            });
        });
    }

    private VertexEditDraft readVertex(Bundle b){if(b==null)return null;try{return new VertexEditDraft(b.getLong("project"),b.getString("feature"),b.getString("session"),b.getString("key"),b.getString("token"),b.getString("mainStamp"),b.getString("type"),b.getBoolean("hole"),b.getInt("index"),b.getString("operation"),b.getString("raw"),b.getInt("start"),b.getInt("end"),b.getString("error"));}catch(IllegalArgumentException e){return null;}}
    private Bundle saveVertex(){VertexEditDraft d=vertexDraft==null?pendingVertex:vertexDraft;if(d==null)return null;if(vertexInput!=null){String raw=vertexInput.getText().toString();int start=Math.max(0,Math.min(raw.length(),vertexInput.getSelectionStart())),end=Math.max(0,Math.min(raw.length(),vertexInput.getSelectionEnd()));d=d.withUi(raw,start,end,vertexError.getText().toString());}Bundle b=new Bundle();b.putLong("project",d.project);b.putString("feature",d.feature);b.putString("session",d.session);b.putString("key",d.key);b.putString("token",d.token);b.putString("mainStamp",d.mainStamp);b.putString("type",d.type);b.putBoolean("hole",d.addingHole);b.putInt("index",d.index);b.putString("operation",d.operation);b.putString("raw",d.raw);b.putInt("start",d.start);b.putInt("end",d.end);b.putString("error",d.error);return b;}
    private boolean vertexMatches(VertexEditDraft d){if(current<0||current>=parts.size()||orphan)return false;GeometryEdits.Part part=parts.get(current);return expected.equals(d.token)&&d.matches(project,featureId,VERTEX_SESSION,part.key,part.token,addingHole?"Polygon":part.type,addingHole,input.getText().toString());}
    private void restoreVertexEditor(){VertexEditDraft d=pendingVertex;pendingVertex=null;if(d==null||vertexDialog!=null)return;if(!d.inSession(project,featureId,VERTEX_SESSION)){status.setText("Ввод вершины другого объекта или процесса не восстановлен");return;}textMode();openVertexEditor(d);}
    private void vertexFont(View v){if(v instanceof TextView){TextView t=(TextView)v;android.graphics.Typeface font=WorkspaceUi.styledFont(this,t.getTypeface());if(!font.equals(t.getTypeface()))t.setTypeface(font);}if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)vertexFont(g.getChildAt(i));}}
    private void vertexPaddings(View v,Map<View,int[]> values){values.put(v,new int[]{v.getPaddingLeft(),v.getPaddingTop(),v.getPaddingRight(),v.getPaddingBottom()});if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)vertexPaddings(g.getChildAt(i),values);}}
    private void fitVertexDialog(AlertDialog dialog,TextView hint){View decor=dialog.getWindow().getDecorView(),custom=decor.findViewById(android.R.id.custom);Map<View,int[]> padding=new LinkedHashMap<>();if(custom!=null)vertexPaddings(custom,padding);View title=decor.findViewById(getResources().getIdentifier("topPanel","id","android")),buttons=decor.findViewById(getResources().getIdentifier("buttonPanel","id","android"));if(buttons!=null)padding.put(buttons,new int[]{buttons.getPaddingLeft(),buttons.getPaddingTop(),buttons.getPaddingRight(),buttons.getPaddingBottom()});int titleVisibility=title==null?View.GONE:title.getVisibility(),oldWidth=dialog.getWindow().getAttributes().width,oldHeight=dialog.getWindow().getAttributes().height;android.graphics.drawable.Drawable background=decor.getBackground();android.content.res.TypedArray colors=obtainStyledAttributes(new int[]{android.R.attr.colorBackground});int color=colors.getColor(0,0xfffafafa);colors.recycle();boolean[] compact={false};View activityDecor=getWindow().getDecorView();ViewTreeObserver.OnGlobalLayoutListener layout=()->{vertexFont(decor);android.graphics.Rect frame=new android.graphics.Rect();getWindow().getDecorView().getWindowVisibleDisplayFrame(frame);boolean small=getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE&&frame.height()<WorkspaceUi.dp(this,200);if(small==compact[0])return;compact[0]=small;if(title!=null)title.setVisibility(small?View.GONE:titleVisibility);hint.setVisibility(small?View.GONE:View.VISIBLE);for(Map.Entry<View,int[]> entry:padding.entrySet()){int[] p=entry.getValue();entry.getKey().setPadding(p[0],small?0:p[1],p[2],small?0:p[3]);}dialog.getWindow().setBackgroundDrawable(small?new android.graphics.drawable.ColorDrawable(color):background);dialog.getWindow().setLayout(small?-1:oldWidth,small?-2:oldHeight);};decor.getViewTreeObserver().addOnGlobalLayoutListener(layout);activityDecor.getViewTreeObserver().addOnGlobalLayoutListener(layout);vertexLayoutCleanup=()->{if(decor.getViewTreeObserver().isAlive())decor.getViewTreeObserver().removeOnGlobalLayoutListener(layout);if(activityDecor.getViewTreeObserver().isAlive())activityDecor.getViewTreeObserver().removeOnGlobalLayoutListener(layout);};layout.onGlobalLayout();}
    private void clearVertexEditor(AlertDialog dialog){if(vertexDialog==dialog){if(vertexLayoutCleanup!=null){vertexLayoutCleanup.run();vertexLayoutCleanup=null;}vertexDraft=null;vertexInput=null;vertexError=null;vertexDialog=null;}}
    private void openVertexEditor(final VertexEditDraft d){
        EditText value=new EditText(this);value.setSingleLine(true);value.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8192)});value.setImeOptions(value.getImeOptions()|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI|android.view.inputmethod.EditorInfo.IME_FLAG_NO_FULLSCREEN);value.setContentDescription("Координаты вершины WGS 84");value.setText(d.raw);value.setSelectAllOnFocus(false);
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);TextView warning=new TextView(this),hint=new TextView(this),error=new TextView(this);warning.setTextColor(value.getCurrentTextColor());hint.setTextColor(value.getCurrentTextColor());hint.setText("Широта долгота [высота], разделитель — пробел");error.setTextColor(MultiCam.DANGER);error.setContentDescription("Ошибка координат вершины");error.setText(d.error);error.setVisibility(d.error.isEmpty()?View.GONE:View.VISIBLE);warning.setText("Геометрия или исходный ввод изменились. Применение заблокировано; отмените форму и выберите вершину заново.");warning.setVisibility(vertexMatches(d)?View.GONE:View.VISIBLE);form.addView(warning);form.addView(hint);form.addView(value);form.addView(error);ScrollView pane=new ScrollView(this);pane.addView(form);
        String title=d.operation.equals("replace")?"Изменить координаты":d.operation.equals("before")?"Вставить перед":"Вставить после";final AlertDialog dialog=new AlertDialog.Builder(this).setTitle(title).setView(pane).setPositiveButton("Применить",null).setNegativeButton("Отмена",(closed,which)->clearVertexEditor((AlertDialog)closed)).create();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);vertexDraft=d;vertexInput=value;vertexError=error;vertexDialog=dialog;
        dialog.setOnDismissListener(closed->clearVertexEditor(dialog));dialog.setOnShowListener(shown->{fitVertexDialog(dialog,hint);value.requestFocus();value.setSelection(d.start,d.end);dialog.getButton(-1).setEnabled(vertexMatches(d));dialog.getButton(-1).setOnClickListener(v->{if(busy||disposed)return;if(!vertexMatches(d)){warning.setVisibility(View.VISIBLE);dialog.getButton(-1).setEnabled(false);return;}if(applyVertex(input.getText().toString(),d.type,d.index,d.operation,value.getText().toString(),null,error)){clearVertexEditor(dialog);dialog.dismiss();}});});dialog.show();
    }
    private void load(){
        if(mapMode)restoreMap=true;releaseMap();mapMode=false;mapState=null;
        enabled(false);status.setText("Открытие геометрии…");
        worker.execute(()->{ProjectStore store=new ProjectStore(this);try{
            Element feature=store.load(project).byId(featureId);if(feature==null)throw new IOException("Объект больше не существует");
            final boolean splittable=GeometryEdits.canSplitLine(feature)
                ||("trk".equals(ObjectExchange.data(feature).get(ObjectExchange.KIND))
                   &&GeometryEdits.trackSegmentCount(feature)==1&&GeometryEdits.singleTrackLine(feature)!=null);
            final boolean pointGroup=GeometryEdits.canUngroupPoints(feature);
            final boolean segmented=GpxExchange.canSplitSegments(feature), mergeable=GpxExchange.canMergeTrack(feature);
            final List<GeometryEdits.Part> found=GeometryEdits.parts(feature);if(found.isEmpty())throw new IOException("Нет поддерживаемых контуров для редактирования");
            GeometryDraft draft=null;String warning="";try{draft=GeometryDraft.load(drafts(),project,featureId);}catch(IOException e){warning=e.getMessage();}
            final GeometryDraft restored=draft;final String message=warning;
            runOnUiThread(()->{if(!disposed){parts=found;canSplitLine=splittable;canUngroupPoints=pointGroup;canSplitTrackSegments=segmented;canMergeTrack=mergeable;build(restored,message);}});
        }catch(final Exception e){runOnUiThread(()->{if(!disposed){busy=false;status.setText("Не удалось открыть геометрию: "+e.getMessage());if(root.getChildCount()==1)button(root,"Закрыть",()->finish());}});}finally{store.close();}});
    }
    private void build(GeometryDraft draft,String warning){
        closeDraftConflict=false;closeDecisionComplete=false;
        root.removeAllViews();heading=label("Координаты и контуры",21);root.addView(heading);compactMapControls=new LinearLayout(this);compactMapControls.setOrientation(LinearLayout.HORIZONTAL);compactMapControls.setVisibility(View.GONE);root.addView(compactMapControls,new LinearLayout.LayoutParams(-1,WorkspaceUi.dp(this,48)));selector=new Spinner(this);selector.setBackgroundColor(MultiCam.TILE);selector.setContentDescription("Выбор геометрии и контура");String[] names=new String[parts.size()];for(int i=0;i<names.length;i++)names[i]=parts.get(i).name;ArrayAdapter<String> adapter=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,names){public View getView(int p,View convert,ViewGroup parent){View v=super.getView(p,convert,parent);vertexFont(v);return v;}public View getDropDownView(int p,View convert,ViewGroup parent){View v=super.getDropDownView(p,convert,parent);vertexFont(v);return v;}};adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);selector.setAdapter(adapter);root.addView(selector);
        coordinateHint=label("WGS 84: широта долгота [высота], одна вершина в строке",12);root.addView(coordinateHint);
        mode=button(root,"Редактировать на карте",()->{if(mapMode)textMode();else openMap();});
        input=new EditText(this);input.setTextColor(MultiCam.INK);input.setBackgroundColor(MultiCam.TILE);input.setTypeface(WorkspaceUi.font(this));input.setGravity(Gravity.TOP|Gravity.LEFT);input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);input.setSaveEnabled(false);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(500000)});body=new FrameLayout(this);body.addView(input,new FrameLayout.LayoutParams(-1,-1));root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        status=label("",12);root.addView(status);LinearLayout actions=new LinearLayout(this);root.addView(actions,new LinearLayout.LayoutParams(-1,WorkspaceUi.dp(this,54)));
        save=button(actions,"Сохранить",()->write(false));more=button(actions,"Действия",()->actions());close=button(actions,"Закрыть",()->onBackPressed());for(int n=0;n<actions.getChildCount();n++)actions.getChildAt(n).setLayoutParams(new LinearLayout.LayoutParams(0,-1,1));
        current=0;String wanted=draft!=null?draft.key:preferredKey;if(wanted!=null)for(int i=0;i<parts.size();i++)if(parts.get(i).key.equals(wanted)){current=i;break;}
        double[] previousViewport=mapViewport;selecting=true;selector.setSelection(current);selecting=false;showPart(current);if(restoreMap)mapViewport=previousViewport;
        if(draft!=null){GeometryEdits.Part part=parts.get(current);if(part.key.equals(draft.key)){input.setText(draft.text);expected=draft.token;addingHole=draft.addingHole;status.setText(draft.token.equals(part.token)?"Восстановлен локальный черновик":"Геометрия изменилась; черновик сохранён. Перед записью перечитайте объект");}else{orphan=true;input.setText(draft.text);expected=draft.token;status.setText("Контур черновика больше не найден. Ввод сохранён; можно скопировать его или перечитать объект");}}
        ownedDraft=draft;if(!warning.isEmpty())status.setText(warning);
        selector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> p){}public void onItemSelected(AdapterView<?> p,View v,int position,long id){if(selecting||position==current)return;if(dirty()){final int old=current;selecting=true;selector.setSelection(old);selecting=false;requestPartChoice(position);}else{choosePart(position);enabled(true);}}});enabled(true);if(restoreMap&&!orphan){restoreMap=false;openMap();}fitMapControls();pendingMapUndo=null;restoreVertexEditor();restoreGeometryConfirmation();restorePartChoice();restoreClose();
    }
    private void showPart(int index){releaseMap();mapMode=false;mapState=null;mapViewport=null;orphan=false;stagedHoleDeletion=null;current=index;GeometryEdits.Part part=parts.get(index);preferredKey=part.key;expected=part.token;base=part.text;addingHole=false;input.setText(base);body.removeAllViews();body.addView(input,new FrameLayout.LayoutParams(-1,-1));mode.setText("Редактировать на карте");status.setText(part.name);}
    private void choosePart(int index){if(!dirty()&&!persist())return;ownedDraft=null;boolean onMap=mapMode;showPart(index);if(onMap)openMap();}
    private void releaseMap(){if(mapCanvas!=null){mapViewport=mapCanvas.viewport();mapCanvas.close();mapCanvas=null;}}
    private void textMode(){if(!mapMode)return;releaseMap();mapMode=false;body.removeAllViews();body.addView(input,new FrameLayout.LayoutParams(-1,-1));mode.setText("Редактировать на карте");fitMapControls();status.setText("Координаты текущего ввода. Для записи объекта нажмите «Сохранить»");}
    private void fitMapControls(){
        if(compactMapControls==null||heading==null||coordinateHint==null||selector==null||mode==null)return;
        boolean compact=mapMode&&getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        if(compact&&selector.getParent()!=compactMapControls){((ViewGroup)selector.getParent()).removeView(selector);((ViewGroup)mode.getParent()).removeView(mode);compactMapControls.addView(selector,new LinearLayout.LayoutParams(0,-1,1));compactMapControls.addView(mode,new LinearLayout.LayoutParams(0,-1,1));}
        else if(!compact&&selector.getParent()==compactMapControls){compactMapControls.removeView(selector);compactMapControls.removeView(mode);root.addView(selector,root.indexOfChild(coordinateHint),new LinearLayout.LayoutParams(-1,-2));root.addView(mode,root.indexOfChild(body),new LinearLayout.LayoutParams(-1,-2));}
        compactMapControls.setVisibility(compact?View.VISIBLE:View.GONE);heading.setVisibility(compact?View.GONE:View.VISIBLE);coordinateHint.setVisibility(compact?View.GONE:View.VISIBLE);int pad=WorkspaceUi.dp(this,12),vertical=WorkspaceUi.dp(this,compact?2:12);root.setPadding(pad,vertical,pad,vertical);
    }
    private void requestMapDeletion(int index){
        if(disposed||busy||orphan||!mapMode||mapCanvas==null||mapState==null||mapState.selected()!=index||current<0)return;
        GeometryEdits.Part part=parts.get(current);try{openGeometryConfirmation(new GeometryConfirmationDraft(project,featureId,VERTEX_SESSION,part.key,expected,VertexEditDraft.stamp(input.getText().toString()),mapState.type,"vertex",addingHole,index,true),"");}catch(IllegalArgumentException error){status.setText(error.getMessage());}
    }
    private void openMap(){
        if(busy||orphan||current<0)return;
        try{
            String type=addingHole?"Polygon":parts.get(current).type,text=input.getText().toString();
            GeometryMapUndoDraft retained=pendingMapUndo;pendingMapUndo=null;if(retained!=null){GeometryEdits.Part part=parts.get(current);GeometryMapState restored=retained.restore(project,featureId,VERTEX_SESSION,part.key,expected,part.token,type,part.hole,addingHole,text);if(restored!=null)mapState=restored;}
            if(mapState==null||!mapState.text().equals(text)||!mapState.type.equals(type)||mapState.incompleteAllowed!=addingHole)mapState=new GeometryMapState(text,type,addingHole);
            for(int i=0;i<mapState.size();i++)if(Math.abs(mapState.point(i)[1])>85.05112878)throw new IllegalArgumentException("Эта карта отображает широты до ±85.05112878°. Для полярных вершин используйте список координат");
            if(restoreSelection>=0&&restoreSelection<mapState.size())mapState.select(restoreSelection);restoreSelection=-1;
            input.clearFocus();android.view.inputmethod.InputMethodManager keyboard=(android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);if(keyboard!=null)keyboard.hideSoftInputFromWindow(root.getWindowToken(),0);
            mapCanvas=new GeometryMapCanvas(this,project,mapState,parts,parts.get(current).key,addingHole,mapViewport,new GeometryMapCanvas.Listener(){
                public void changed(){if(disposed||busy||mapCanvas==null)return;clearNotice();input.setText(mapState.text());input.setError(null);if(persist())mapMessage((mapState.selected()>=0?"Вершина "+(mapState.selected()+1)+", высота "+mapState.point(mapState.selected())[2]+" м. ":"")+(mapState.complete()?"Ввод изменён; нажмите «Сохранить»":"Новый контур: нужны минимум три разные вершины"));}
                public void message(String message){if(!disposed)mapMessage(message);}
                public void deleteRequested(int index){requestMapDeletion(index);}
            });
            body.removeAllViews();body.addView(mapCanvas,new FrameLayout.LayoutParams(-1,-1));mapMode=true;mode.setText("Координаты списком");fitMapControls();mapMessage("Коснитесь вершины и перетащите. Свободное место — перемещение карты, два пальца — масштаб");
        }catch(IllegalArgumentException e){input.setError(e.getMessage());status.setText(e.getMessage());}
    }
    private void mapMessage(String message){boolean stale=current>=0&&!expected.equals(parts.get(current).token);status.setText((stale?"Геометрия изменилась; запись будет отклонена. ":"")+message);}

    private boolean textDirty(){return input!=null&&current>=0&&(orphan||addingHole||!expected.equals(parts.get(current).token)||!input.getText().toString().equals(base));}
    private boolean dirty(){return stagedHoleDeletion!=null||textDirty();}
    private boolean persist(){if(closeDecisionComplete)return true;if(closeDraftConflict){status.setText("Более новый черновик оставлен. Перечитайте объект.");return false;}if(busy||orphan)return true;try{if(!textDirty()){if(ownedDraft!=null){if(!GeometryDraft.discardIfMatches(drafts(),project,featureId,ownedDraft))throw new IOException("Более новый черновик оставлен. Перечитайте объект");ownedDraft=null;}return true;}GeometryDraft next=new GeometryDraft(parts.get(current).key,expected,input.getText().toString(),addingHole);next.save(drafts(),project,featureId);ownedDraft=next;return true;}catch(Exception e){status.setText("Черновик не сохранён: "+e.getMessage());return false;}}
    private void clearNotice(){if(notice!=null){notice.cancel();notice=null;}}
    private void newHole(){if(dirty()){status.setText("Сначала сохраните или отмените текущий ввод");return;}clearNotice();boolean onMap=mapMode;textMode();mapState=null;addingHole=true;input.setText("");status.setText("Новый внутренний контур: минимум три разные вершины");enabled(true);if(onMap)openMap();}
    private void discardReload(){new AlertDialog.Builder(this).setMessage("Перечитать объект и удалить локальный черновик этого объекта?").setPositiveButton("Перечитать",(d,w)->{try{GeometryDraft.delete(drafts(),project,featureId);base=input.getText().toString();addingHole=false;orphan=false;load();}catch(IOException e){status.setText(e.getMessage());}}).setNegativeButton("Отмена",null).show();}
    private void write(boolean deleteRequested){
        if(current<0||busy)return;final boolean deleting=deleteRequested||stagedHoleDeletion!=null;if(stagedHoleDeletion!=null&&!geometryConfirmationMatches(stagedHoleDeletion)){status.setText("Удаление заблокировано: геометрия или ввод изменились");enabled(true);return;}if(mapCanvas!=null)mapCanvas.cancelGesture();if(notice!=null){notice.cancel();notice=null;}final GeometryEdits.Part part=parts.get(current);final String text=input.getText().toString(),token=expected;final boolean hole=addingHole;
        if(!deleting)try{GeometryCoordinates.parse(text,hole?"Polygon":part.type);}catch(IllegalArgumentException e){input.setError(e.getMessage());status.setText(e.getMessage());return;}
        if(!persist())return;final GeometryDraft writtenDraft=ownedDraft;enabled(false);status.setText("Сохранение геометрии…");
        worker.execute(()->{ProjectStore store=new ProjectStore(this);try{
            KmlProject doc=store.load(project);Element feature=doc.byId(featureId);if(feature==null)throw new IOException("Объект удалён; черновик сохранён");
            if(deleting)GeometryEdits.removeHole(feature,part.key,token);else if(hole)GeometryEdits.addHole(feature,part.key,token,text);else GeometryEdits.replace(feature,part.key,token,text);
            String focus=part.key;
            if(hole){String prefix=part.key.substring(0,part.key.length()-"/outer".length())+"/inner/";for(GeometryEdits.Part candidate:GeometryEdits.parts(feature))if(candidate.key.startsWith(prefix))focus=candidate.key;}
            else if(deleting)focus=part.key.substring(0,part.key.indexOf("/inner/"))+"/outer";
            final String focusKey=focus;
            store.saveDocument(project,doc);String warning="";try{if(writtenDraft!=null&&!GeometryDraft.discardIfMatches(drafts(),project,featureId,writtenDraft))warning=" · Более новый черновик оставлен";}catch(IOException e){warning=" · "+e.getMessage();}final String message="Геометрия сохранена"+warning;
            runOnUiThread(()->{if(!disposed){stagedHoleDeletion=null;base=text;addingHole=false;input.setText(text);preferredKey=focusKey;notice=Toast.makeText(this,message,Toast.LENGTH_LONG);notice.show();load();}});
        }catch(final Exception e){runOnUiThread(()->{if(!disposed){enabled(true);status.setText("Не удалось сохранить: "+e.getMessage());}});}finally{store.close();}});
    }
    private GeometryCloseDraft readClose(Bundle b){if(b==null)return null;try{return new GeometryCloseDraft(b.getLong("project"),b.getString("feature"),b.getString("session"),b.getString("key"),b.getString("token"),b.getString("type"),b.getBoolean("adding"),b.getBoolean("map"),b.getString("stamp"));}catch(RuntimeException invalid){return null;}}
    private Bundle saveClose(){GeometryCloseDraft d=closeDraft!=null?closeDraft:pendingClose;if(d==null)return null;Bundle b=new Bundle();b.putLong("project",d.project);b.putString("feature",d.feature);b.putString("session",d.session);b.putString("key",d.key);b.putString("token",d.token);b.putString("type",d.type);b.putBoolean("adding",d.addingHole);b.putBoolean("map",d.onMap);b.putString("stamp",d.mainStamp);b.putString("error",boundedConfirmationError(d==pendingClose?pendingCloseError:closeError));return b;}
    private boolean closeMatches(GeometryCloseDraft d){if(d==null||orphan||input==null||parts==null||current<0||current>=parts.size())return false;GeometryEdits.Part part=parts.get(current);return d.matches(project,featureId,VERTEX_SESSION,part.key,expected,part.type,part.hole,addingHole,mapMode,input.getText().toString());}
    private void clearClose(AlertDialog dialog){if(closeDialog!=dialog)return;closeDialog=null;closeDraft=null;closeError="";}
    private void restoreClose(){GeometryCloseDraft d=pendingClose;pendingClose=null;String error=pendingCloseError;pendingCloseError="";if(d==null)return;if(!d.inSession(project,featureId,VERTEX_SESSION)){status.setText("Закрытие другого объекта или процесса не восстановлено");return;}if(vertexDialog!=null||geometryConfirmationDialog!=null||partChoiceDialog!=null){status.setText("Одновременные диалоги не восстановлены");return;}openClose(d,error);}
    private void closeFailure(GeometryCloseDraft d,AlertDialog dialog,String error){if(closeDraft!=d||closeDialog!=dialog)return;closeError=boundedConfirmationError(error);dialog.setMessage("Сохранить ввод как локальный черновик и закрыть редактор?\n\n"+closeError);vertexFont(dialog.getWindow().getDecorView());dialog.getButton(-1).setEnabled(false);dialog.getButton(-3).setEnabled(false);}
    private void openClose(final GeometryCloseDraft d,String error){if(disposed||closeDialog!=null)return;closeDraft=d;closeError=boundedConfirmationError(error);if(!closeMatches(d)&&closeError.isEmpty())closeError="Исходный ввод изменился. Закрытие заблокировано; отмените подтверждение.";final AlertDialog dialog=new AlertDialog.Builder(this).setMessage("Сохранить ввод как локальный черновик и закрыть редактор?"+(closeError.isEmpty()?"":"\n\n"+closeError)).setPositiveButton("Сохранить черновик",null).setNegativeButton("Продолжить редактирование",(closed,which)->clearClose((AlertDialog)closed)).setNeutralButton("Отменить ввод",null).create();closeDialog=dialog;dialog.setOnDismissListener(closed->clearClose(dialog));dialog.setOnShowListener(shown->{vertexFont(dialog.getWindow().getDecorView());if(getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE){dialog.getWindow().setLayout(-1,-2);int inset=WorkspaceUi.dp(this,8);for(int which:new int[]{-1,-2,-3}){Button action=dialog.getButton(which);action.setPadding(inset,action.getPaddingTop(),inset,action.getPaddingBottom());}}boolean allowed=closeMatches(d)&&!busy&&!closeDraftConflict;dialog.getButton(-1).setEnabled(allowed);dialog.getButton(-3).setEnabled(allowed);dialog.getButton(-1).setOnClickListener(v->confirmClose(d,dialog,false));dialog.getButton(-3).setOnClickListener(v->confirmClose(d,dialog,true));});dialog.show();}
    private boolean samePrivateDraft(GeometryDraft a,GeometryDraft b){return a==null?b==null:b!=null&&a.key.equals(b.key)&&a.token.equals(b.token)&&a.text.equals(b.text)&&a.addingHole==b.addingHole;}
    private void confirmClose(GeometryCloseDraft d,AlertDialog dialog,boolean discard){if(disposed||busy||closeDraft!=d||closeDialog!=dialog)return;if(!closeMatches(d)){closeFailure(d,dialog,"Исходный ввод изменился. Закрытие заблокировано.");return;}try{synchronized(GeometryDraft.class){GeometryDraft now=GeometryDraft.load(drafts(),project,featureId);if(!samePrivateDraft(now,ownedDraft)){closeDraftConflict=true;closeFailure(d,dialog,"Более новый черновик оставлен. Перечитайте объект.");return;}if(discard){if(ownedDraft!=null&&!GeometryDraft.discardIfMatches(drafts(),project,featureId,ownedDraft)){closeDraftConflict=true;closeFailure(d,dialog,"Более новый черновик оставлен. Перечитайте объект.");return;}ownedDraft=null;}else if(!persist()){closeFailure(d,dialog,status.getText().toString());return;}closeDecisionComplete=true;clearClose(dialog);dialog.dismiss();finish();}}catch(IOException invalid){closeFailure(d,dialog,invalid.getMessage());}}
    // Keep the pre-existing missing-part close path until its separate baseline is measured.
    private void showOrphanClose(){new AlertDialog.Builder(this).setMessage("Сохранить ввод как локальный черновик и закрыть редактор?").setPositiveButton("Сохранить черновик",(d,w)->{if(persist())finish();}).setNegativeButton("Продолжить редактирование",null).setNeutralButton("Отменить ввод",(d,w)->{try{GeometryDraft.delete(drafts(),project,featureId);base=input.getText().toString();addingHole=false;finish();}catch(IOException e){status.setText(e.getMessage());}}).show();}
    public void onBackPressed(){if(busy){status.setText("Дождитесь окончания операции");return;}if(stagedHoleDeletion!=null){cancelStagedHoleDeletion();return;}if(closeDialog!=null)return;if(!dirty()){finish();return;}if(orphan){showOrphanClose();return;}if(current<0)return;if(mapCanvas!=null)mapCanvas.cancelGesture();try{GeometryEdits.Part part=parts.get(current);openClose(new GeometryCloseDraft(project,featureId,VERTEX_SESSION,part.key,expected,part.type,addingHole,mapMode,VertexEditDraft.stamp(input.getText().toString())),"");}catch(IllegalArgumentException invalid){status.setText(invalid.getMessage());}}
    public Object onRetainNonConfigurationInstance(){
        if(disposed||busy||!mapMode||mapState==null||current<0||input==null)return null;
        if(mapCanvas!=null)mapCanvas.cancelGesture();
        if(!mapState.canUndo()||!mapState.text().contentEquals(input.getText()))return null;
        try{return new GeometryMapUndoDraft(project,featureId,VERTEX_SESSION,parts.get(current).key,expected,mapState);}catch(IllegalArgumentException invalid){return null;}
    }
    protected void onSaveInstanceState(Bundle state){if(mapCanvas!=null)mapCanvas.cancelGesture();persist();state.putLong("geometry_owner",project);state.putString("geometry_feature",featureId);state.putBundle("geometry_confirmation",saveGeometryConfirmation());state.putBundle("part_choice",savePartChoice());state.putBundle("close_intent",saveClose());state.putBundle("vertex",saveVertex());state.putBoolean("geometry_map",mapMode);state.putString("geometry_part",current>=0?parts.get(current).key:preferredKey);state.putInt("geometry_selected",mapState==null?-1:mapState.selected());state.putDoubleArray("geometry_viewport",mapCanvas==null?mapViewport:mapCanvas.viewport());super.onSaveInstanceState(state);}
    protected void onPause(){if(mapCanvas!=null)mapCanvas.suspend(true);persist();super.onPause();}
    protected void onResume(){super.onResume();if(mapCanvas!=null)mapCanvas.suspend(false);}
    protected void onDestroy(){disposed=true;if(profileDialog!=null)profileDialog.dismiss();if(closeDialog!=null)closeDialog.dismiss();if(partChoiceDialog!=null)partChoiceDialog.dismiss();if(geometryConfirmationDialog!=null)geometryConfirmationDialog.dismiss();if(vertexDialog!=null)vertexDialog.dismiss();releaseMap();if(notice!=null)notice.cancel();worker.shutdown();super.onDestroy();}
}
