package org.rabochaya.projects;
import android.database.sqlite.SQLiteDatabase;import java.io.*;import java.security.MessageDigest;import java.security.NoSuchAlgorithmException;import java.util.*;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
/** Load, compare, mutate and replace under one SQLite write transaction. */
public final class ObjectTreeWrites {
 private ObjectTreeWrites(){}
 static final class EditResult {
  final KmlProject project;
  final String folder;
  EditResult(KmlProject project, String folder) {
   this.project = project;
   this.folder = folder;
  }
 }
 public static KmlProject apply(ProjectStore store,long id,String operation,List<String> keys,String value,String expected)throws IOException{
  return apply(store,id,operation,keys,value,expected,"").project;
 }
 static EditResult apply(ProjectStore store,long id,String operation,List<String> keys,String value,String expected,String folder)throws IOException{
  SQLiteDatabase db=store.getWritableDatabase();db.beginTransaction();
  try{KmlProject p=store.load(id);
   if (!folder.isEmpty() && !ObjectTree.token(p.root()).equals(expected)) {
    throw new IllegalStateException("Проект изменился. Перечитайте список и повторите выбор");
   }
   List<Node> trail = ObjectTree.folderTrail(p.root(), folder);
   if("create".equals(operation))ObjectTree.createFolder(p.root(),keys.get(0),expected,value);
   else if("rename".equals(operation))ObjectTree.rename(p.root(),keys.get(0),expected,value);
   else if("description".equals(operation)){if(keys==null||keys.size()!=1)throw new IllegalArgumentException("Выберите один объект");if(!ObjectDescription.apply(p.root(),keys.get(0),expected,value)){db.setTransactionSuccessful();return new EditResult(p,folder);}}
   else if(KmlComponentStyleEdit.operation(operation)){if(keys==null||keys.size()!=1)throw new IllegalArgumentException("Выберите один объект");KmlComponentStyleEdit.apply(p.root(),keys.get(0),expected,operation,value);}
   else if("move".equals(operation))ObjectTree.move(p.root(),keys,value,expected);
   else if("delete".equals(operation))ObjectTree.delete(p.root(),keys,expected);
   else if("show".equals(operation)||"hide".equals(operation)){ObjectVisibility.Preview change=ObjectVisibility.apply(p.root(),keys,"show".equals(operation),expected);if(change.changed==0){db.setTransactionSuccessful();return new EditResult(p,folder);}}
   else throw new IllegalArgumentException("Неизвестное действие");
   ObjectTree.normalizeRoot(p.root());
   String nextFolder = ObjectTree.survivingFolder(p.root(), trail);
   ProjectWrites.savePreservingAssets(store,id,p);
   KmlProject saved = store.load(id);
   db.setTransactionSuccessful();
   return new EditResult(saved, nextFolder);
  }finally{db.endTransaction();}
 }

 /** Commit against the latest project without overwriting another editor's changes. */
 public static KmlProject saveMapFeature(ProjectStore store, long id, Element original,
                                         String type, String title, String description,
                                         List<double[]> points) throws IOException {
  return saveMapFeature(store,id,original,type,title,description,points,Collections.emptyMap(),null);
 }
 static KmlProject saveMapFeature(ProjectStore store,long id,Element original,String type,String title,
                                  String description,List<double[]> points,Map<String,String> properties,WaypointIcons.Selection icon)throws IOException {
  SQLiteDatabase db = store.getWritableDatabase();
  db.beginTransaction();
  try {
   KmlProject project = store.load(id);
   if (original == null) {
    Element created = FeatureEdits.create(project.root(), type, title, description, points);
    // The map's two route creation actions both store LineString geometry.
    if ("LineString".equals(type)) ObjectExchange.data(created, ObjectExchange.KIND, "rte");
   } else {
    Element current = project.byId(original.getAttribute("id"));
    if (current == null || !current.isEqualNode(original)) {
     throw new IllegalStateException("Объект изменился. Откройте его заново");
    }
    FeatureEdits.metadata(current, title, description);
    if (points != null) FeatureEdits.movePoint(current, points);
    for(Map.Entry<String,String> property:properties.entrySet()){
     if(WaypointStyle.PROPERTY.equals(property.getKey())&&WaypointStyle.read(property.getValue()).alignment==null
         &&new KmlComponentStyle.Resolver(current.getOwnerDocument()).resolve(current).iconHidden)
      KmlComponentStyleEdit.restoreLocationMarker(current);
     FeatureEdits.editProperty(current,property.getKey(),property.getValue());
    }
    if(icon!=null){
     if(icon.svg==null)KmlComponentStyleEdit.assignIcon(current,"");
     else attachSvg(project,current,icon.svg);
     FeatureEdits.editProperty(current,"icon",icon.name);
    }
   }
   ProjectWrites.savePreservingAssets(store, id, project);
   KmlProject saved = store.load(id);
   db.setTransactionSuccessful();
   return saved;
  } finally {
   db.endTransaction();
  }
 }

 static KmlProject saveCenterMark(ProjectStore store,long id,CenterMark mark,List<double[]> points,CenterMarkMedia media,
     List<CenterMark.Waypoint> waypoints)throws IOException {
  SQLiteDatabase db=store.getWritableDatabase();
  db.beginTransaction();
  try{
   KmlProject project=store.load(id);
   Element folder=ObjectTree.resolve(project.root(),mark.folder);
   if(!ObjectTree.container(folder)||(!mark.folder.isEmpty()
       &&!ObjectTree.nodeToken(folder).equals(mark.folderToken))){
    throw new IllegalStateException("Папка изменилась. Выберите её заново");
   }
   if(mark.kind==CenterMark.Kind.SET){
    if(waypoints.isEmpty())throw new IllegalArgumentException("Набор точек пуст");
    Element set=ObjectTree.createChildFolder(project.root(),mark.folder,mark.name,mark.createdAt);
    ObjectExchange.data(set,CenterMark.POINT_SET,"1");
    for(CenterMark.Waypoint waypoint:waypoints)
     FeatureEdits.create(set,"Point",waypoint.name,"",Collections.singletonList(waypoint.position),waypoint.createdAt);
    ObjectTree.rows(project.root());
   }else{
    Element created=FeatureEdits.create(folder,mark.kind.geometry,mark.name,"",points);
    if(mark.kind==CenterMark.Kind.ROUTE)ObjectExchange.data(created,ObjectExchange.KIND,"rte");
    if(mark.kind==CenterMark.Kind.PATH)ObjectExchange.data(created,ObjectExchange.KIND,"trk");
    if(mark.kind==CenterMark.Kind.MEASURE)ObjectExchange.data(created,CenterMark.MEASUREMENT,"1");
    if(mark.kind==CenterMark.Kind.SLOPE)ObjectExchange.data(created,CenterMark.SLOPE,"1");
    if(mark.kind.color!=0)KmlComponentStyleEdit.initializeLineColor(created,mark.kind.color);
    if(mark.kind==CenterMark.Kind.TEXT){
     KmlComponentStyleEdit.initializeTextMarker(created);
     ObjectExchange.data(created,WaypointStyle.PROPERTY,WaypointStyle.NAME_AT_CENTER.code);
    }
    if(media!=null)MediaLinks.add(project,created,media.name,media.mime,media.bytes);
   }
   ProjectWrites.savePreservingAssets(store,id,project);
   KmlProject saved=store.load(id);
   db.setTransactionSuccessful();
   return saved;
  }finally{db.endTransaction();}
 }

 static void splitLine(ProjectStore store,long projectId,String featureId,
                       String key,String expected,int vertex)throws IOException {
  changeGeometryFeature(store,projectId,featureId,feature->GpxExchange.splitTrackLine(feature,key,expected,vertex));
 }

 static void mergeTracks(ProjectStore store,long projectId,String firstId,String secondId,
                         String firstToken,String secondToken)throws IOException {
  SQLiteDatabase db=store.getWritableDatabase();
  db.beginTransaction();
  try{
   KmlProject project=store.load(projectId);
   GpxExchange.mergeTracks(project.byId(firstId),project.byId(secondId),firstToken,secondToken);
   ProjectWrites.savePreservingAssets(store,projectId,project);
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
 }

 static void splitTrackSegments(ProjectStore store,long projectId,String featureId,
                                String key,String expected)throws IOException {
  changeGeometryFeature(store,projectId,featureId,feature->GpxExchange.splitSegments(feature,key,expected));
 }

 static void ungroupPoints(ProjectStore store,long projectId,String featureId,String expected)throws IOException {
  changeGeometryFeature(store,projectId,featureId,feature->GeometryEdits.ungroupPoints(feature,expected));
 }

 static void colorMapFeature(ProjectStore store,long projectId,Element original,String operation,Integer color)throws IOException {
  changeGeometryFeature(store,projectId,original.getAttribute("id"),feature->{
   if(!feature.isEqualNode(original))throw new IllegalStateException("Объект изменился. Откройте его заново");
   KmlComponentStyleEdit.apply(feature,operation,color==null?"":KmlComponentStyleEdit.encodeColor(color));
  });
 }

 static void deleteMapFeature(ProjectStore store,long projectId,Element original)throws IOException {
  changeGeometryFeature(store,projectId,original.getAttribute("id"),feature->{
   if(!feature.isEqualNode(original))throw new IllegalStateException("Объект изменился. Откройте его заново");
   feature.getParentNode().removeChild(feature);
  });
 }

 private interface GeometryChange {
  void apply(Element feature);
 }

 private static void changeGeometryFeature(ProjectStore store,long projectId,String featureId,
                                           GeometryChange operation)throws IOException {
  SQLiteDatabase db=store.getWritableDatabase();
  db.beginTransaction();
  try {
   KmlProject project=store.load(projectId);
   Element feature=project.byId(featureId);
   if(feature==null)throw new IOException("Объект больше не существует");
   operation.apply(feature);
   ProjectWrites.savePreservingAssets(store,projectId,project);
   db.setTransactionSuccessful();
  } finally {
   db.endTransaction();
  }
 }

 public static KmlProject assignSvg(ProjectStore store, long id, String key, String expected,
                                    InputStream input) throws IOException {
  return assignSvg(store, id, key, expected, input, null);
 }

 static KmlProject assignSvg(ProjectStore store, long id, String key, String expected,
                             InputStream input, String color) throws IOException {
  byte[] bytes;
  try (InputStream selected = input) {
   bytes = readSvg(selected);
  }
  SQLiteDatabase db = store.getWritableDatabase();
  db.beginTransaction();
  try {
   KmlProject project = store.load(id);
   Element feature = KmlComponentStyleEdit.marker(project.root(), key, expected);
   if (color != null) KmlComponentStyleEdit.apply(project.root(), key, expected, "component-icon", color);
   attachSvg(project,feature,bytes);
   ProjectWrites.savePreservingAssets(store, id, project);
   KmlProject saved = store.load(id);
   db.setTransactionSuccessful();
   return saved;
  } finally {
   db.endTransaction();
  }
 }

 private static void attachSvg(KmlProject project,Element feature,byte[] bytes)throws IOException{
  String href="icons/rk-"+digest(bytes)+".svg";
  String entry=KmlProject.safePath(project.entry);
  String path=entry.substring(0,entry.lastIndexOf('/')+1)+href;
  byte[] present=project.assets.get(path);
  if(path.equals(entry)||present!=null&&!Arrays.equals(present,bytes))throw new IOException("SVG: путь значка уже занят");
  if(present==null)project.assets.put(path,bytes);
  KmlComponentStyleEdit.assignIcon(feature,href);
 }

 static byte[] readSvg(InputStream input) throws IOException {
  if (input == null) throw new IOException("Не удалось открыть SVG");
  ByteArrayOutputStream out = new ByteArrayOutputStream();
  byte[] buffer = new byte[4096];
  for (int count; (count = input.read(buffer)) != -1;) {
   if (out.size() + count > 65536) throw new IOException("SVG: файл больше 64 КиБ");
   out.write(buffer, 0, count);
  }
  byte[] bytes = out.toByteArray();
  SvgIcon icon = SvgIcon.parse(bytes);
  if (icon.pixelWidth > 256 || icon.pixelHeight > 256) {
   throw new IOException("SVG: размер значка больше 256 × 256 px");
  }
  return bytes;
 }

 private static String digest(byte[] bytes) {
  try {
   StringBuilder hex = new StringBuilder();
   for (byte value : MessageDigest.getInstance("SHA-256").digest(bytes)) {
    hex.append(String.format(Locale.ROOT, "%02x", value & 255));
   }
   return hex.toString();
  } catch (NoSuchAlgorithmException unavailable) {
   throw new IllegalStateException(unavailable);
  }
 }
}
