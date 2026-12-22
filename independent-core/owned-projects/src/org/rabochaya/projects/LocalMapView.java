package org.rabochaya.projects;
import android.content.*;import android.graphics.*;import android.os.Handler;import android.os.Looper;import android.util.LruCache;import android.view.*;import java.io.*;import java.util.*;import java.util.concurrent.*;
/** Independent raster map + KML geometry, sharing one Web Mercator viewport. */
public final class LocalMapView extends View {
 public interface Listener {void center(double lat,double lon,double zoom);void picked(KmlProject.Feature feature);default void pickedOnMap(KmlProject.Feature feature){picked(feature);}void error(String message);default void tileError(String message){error(message);}default void tileCoverage(int ready,int stored,int loading,int missing){}default void terrainTileAvailable(int z,int x,int y){}void settled(double x,double y,double zoom);void draftChanged(int count);void longPressed(double lat,double lon);default void centerTapped(){} }
 static final float CENTER_MARKER_RADIUS_DP=4f;
 static final float CENTER_TOUCH_RADIUS_DP=24f;
 private boolean autoTerrain;
 private double[] localTarget;
 private boolean localTargetLine;
 private int localTargetColor;
 private final IdentityHashMap<KmlProject.Geometry,List<List<double[]>>> filteredTrackRings=new IdentityHashMap<>();
 private final IdentityHashMap<org.w3c.dom.Element,KmlComponentStyle> componentStyles=new IdentityHashMap<>();
 private final IdentityHashMap<org.w3c.dom.Element,WaypointStyle> waypointStyles=new IdentityHashMap<>();
 private final IdentityHashMap<org.w3c.dom.Element,RouteStroke> routeStrokes=new IdentityHashMap<>();
 private final IdentityHashMap<org.w3c.dom.Element,LineEnds.Symbol[]> lineEnds=new IdentityHashMap<>();
 private final Paint lineEndPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Set<KmlProject.Feature> measurements=Collections.newSetFromMap(new IdentityHashMap<>());
 private final Handler mainHandler = new Handler(Looper.getMainLooper());
 private final IdentityHashMap<org.w3c.dom.Element,SymbolImage> symbolImages=new IdentityHashMap<>();
 private final Map<String,Bitmap> symbolBitmaps = new HashMap<>();
 private static final class SymbolImage {final Bitmap bitmap;final float scale,heading,anchorX,anchorY;final Integer color;SymbolImage(Bitmap bitmap,Map<String,String> values,Integer color){this.bitmap=bitmap;this.color=color;scale=symbolNumber(values.get("scale"),1,0,16);heading=symbolNumber(values.get("heading"),0,-360,360);anchorX=anchor(values,"x",bitmap.getWidth());anchorY=bitmap.getHeight()-anchor(values,"y",bitmap.getHeight());if(bitmap.getWidth()*scale>256||bitmap.getHeight()*scale>256)throw new IllegalArgumentException("SVG: масштаб больше256px");}private static float anchor(Map<String,String> values,String axis,int extent){String value=values.get("hotSpot."+axis);float n=symbolNumber(value,.5f,-4096,4096);String unit=values.get("hotSpot."+axis+"units");if(unit==null||unit.equals("fraction"))return n*extent;if(unit.equals("pixels"))return n;if(unit.equals("insetPixels"))return extent-n;throw new IllegalArgumentException("SVG: неподдержанная единица hotSpot");}}
 private static float symbolNumber(String text,float fallback,float min,float max){if(text==null)return fallback;if(text.length()>64||!text.matches("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?"))throw new IllegalArgumentException("SVG: некорректный scale/heading/hotSpot");try{float n=Float.parseFloat(text);if(Float.isNaN(n)||Float.isInfinite(n)||n<min||n>max)throw new NumberFormatException();return n;}catch(NumberFormatException e){throw new IllegalArgumentException("SVG: небезопасный scale/heading/hotSpot");}}
 private boolean inputLocked, geographicGridVisible, secondaryGridVisible, radiusRulerVisible, nightRaster;
 private int primaryGridFormat=Coordinates.DD, secondaryGridFormat=Coordinates.UTM;
 private final MapGrid grid=new MapGrid();
 private boolean capturingSnapshot,snapshotFeatures,snapshotGrid;
 private boolean labelsVisible = true, markerBorders=true, markerShadows;

 void setInputLocked(boolean locked) {
  if (inputLocked == locked) return;
  inputLocked = locked;
  if (!locked) return;
  cancelPendingTap();
  touchInProgress=false;
  twisting=false;
  threeFingerGesture=false;
  applyBearing();
  long now = android.os.SystemClock.uptimeMillis();
  MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0, 0, 0);
  try {
   contextGesture.onTouchEvent(cancel);
   scale.onTouchEvent(cancel);
  } finally {
   cancel.recycle();
  }
 }

 void setGeographicGridVisible(boolean visible) {
  geographicGridVisible = visible;
  invalidate();
 }

 private float markerScale=1f;
 private int markerColor=KmlComponentStyle.DEFAULT_COLOR;

 void setMarkerDefaults(float scale,int color){
  markerScale=scale;
  markerColor=color;
  invalidate();
 }

 void setMarkerAppearance(boolean borders,boolean shadows){
  markerBorders=borders;
  markerShadows=shadows;
  invalidate();
 }
 void setLabelsVisible(boolean visible) {
  if (labelsVisible == visible) return;
  labelsVisible = visible;
  invalidate();
 }

 public void setSymbols(final KmlSymbolAssets assets) {
  if (disposed) return;
  worker.execute(() -> {
   IdentityHashMap<org.w3c.dom.Element,SymbolImage> decoded = new IdentityHashMap<>();
   Map<String,Bitmap> bitmaps = new HashMap<>();
   String error = null;
   for (KmlProject.Feature feature : features) {
    if (disposed) break;
    KmlComponentStyle style = componentStyles.get(feature.element);
    String href = style == null ? null : style.symbol.get("href");
    if (href == null || href.isEmpty()) continue;
    try {
     String key = assets.key(feature.element, href);
     Bitmap bitmap = bitmaps.get(key);
     if (bitmap == null) {
      if (bitmaps.size() >= 32) throw new IllegalArgumentException("SVG: предел 32 разных значков на карте");
      bitmap = SvgRaster.render(assets.read(feature.element, href));
      bitmaps.put(key, bitmap);
     }
     decoded.put(feature.element, new SymbolImage(bitmap, style.symbol, style.icon));
    } catch (IllegalArgumentException invalid) {
     error = invalid.getMessage();
    }
   }
   String warning = error;
   // Publish and release bitmaps on the UI thread even when the view has no window yet.
   mainHandler.post(() -> {
    if (disposed) {
     for (Bitmap bitmap : bitmaps.values()) bitmap.recycle();
     return;
    }
    for (Bitmap bitmap : symbolBitmaps.values()) bitmap.recycle();
    symbolBitmaps.clear();
    symbolBitmaps.putAll(bitmaps);
    symbolImages.clear();
    symbolImages.putAll(decoded);
    invalidate();
    if (warning != null) listener.error("Не показаны некоторые значки: " + warning);
   });
  });
 }
 private boolean symbol(Canvas canvas,org.w3c.dom.Element feature,float x,float y){SymbolImage icon=symbolImages.get(feature);if(icon==null)return false;int saved=canvas.save();try{canvas.translate(x,y);canvas.rotate(icon.heading);canvas.scale(icon.scale*markerScale,icon.scale*markerScale);paint.setStyle(Paint.Style.FILL);paint.setColor(-1);paint.setAlpha(icon.color==null?255:icon.color>>>24);paint.setColorFilter(icon.color==null?null:new LightingColorFilter(icon.color&0xffffff,0));canvas.drawBitmap(icon.bitmap,-icon.anchorX,-icon.anchorY,paint);return true;}finally{paint.setColorFilter(null);paint.setAlpha(255);canvas.restoreToCount(saved);}}
 private List<KmlProject.Feature> features;private final Listener listener;private final Paint paint=new Paint(3);private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private static final class RenderTile {
  final Bitmap bitmap;
  final boolean stored;
  RenderTile(Bitmap bitmap,boolean stored){this.bitmap=bitmap;this.stored=stored;}
 }
 private final LruCache<String,RenderTile> cache=new LruCache<String,RenderTile>(16*1024*1024){
  protected int sizeOf(String key,RenderTile tile){return tile.bitmap.getByteCount();}
 };
 private final long frameTileBudget=Math.min(64L*1024*1024,Runtime.getRuntime().maxMemory()/3);
 private volatile Map<String,RenderTile> lastFrameTiles=Collections.emptyMap();
 private Map<String,RenderTile> frameTiles;
 private long frameTileBytes;
 private final Paint rasterPaint=new Paint(Paint.FILTER_BITMAP_FLAG);
 private final Set<String> missing=new LinkedHashSet<>();
 private final LruCache<String,TileRetry> tileRetries=new LruCache<>(1024);
 private final Runnable retryVisibleTiles=this::invalidate;
 private final LruCache<String,Boolean> checkedDisk=new LruCache<>(1024);
 private final LinkedHashMap<String,TileRequest> visibleRequests=new LinkedHashMap<>();
 private final LinkedHashMap<String,TileRequest> queuedDownloads=new LinkedHashMap<>();
 private TileRequest activeTile;
 private static final class TileRetry {
  final int attempt;
  final long at;
  TileRetry(int attempt,long at){this.attempt=attempt;this.at=at;}
 }
 private final float[] tileCorners=new float[8];private OfflineTiles tiles;private BundledTiles bundled;private volatile OnlineTiles[] online;private final TileSource onlineSource;private final boolean useNetwork;private volatile boolean paused;private volatile boolean disposed;
 private volatile RasterLayer[] compositionLayers;
 private String opacityPreviewLayer;
 private int opacityPreviewValue;
 private static final class RasterLayer {final MapComposition.Layer model;OnlineTiles[] online;OfflineTiles offline;BundledTiles bundled;RasterLayer(MapComposition.Layer model){this.model=model;}void interrupt(){if(online!=null)for(OnlineTiles t:online)t.interrupt();}void cancel(){if(online!=null)for(OnlineTiles t:online)t.cancel();}void close(){if(offline!=null)offline.close();if(online!=null)for(OnlineTiles t:online)if(t!=null)t.close();}Bitmap tile(int z,int x,int y,int child,boolean network)throws IOException{return online!=null?online[child].tile(z,x,y,network):offline!=null?offline.tile(z,x,y):bundled.tile(z,x,y);}}
 private volatile boolean mapReady;private int minZoom,maxZoom;private double cx=.5,cy=.5,zoom=2;private boolean fitted,restored,moved;private float downX,downY,lastX,lastY;private final ScaleGestureDetector scale;private final GestureDetector contextGesture;private boolean longConsumed;
 public LocalMapView(Context context,List<KmlProject.Feature> features,File map,Listener listener){this(context,features,map,listener,null,false);}
 public LocalMapView(Context context,List<KmlProject.Feature> features,File map,Listener listener,TileSource source,boolean network){this(context,features,map,listener,source,network,null);}
 public LocalMapView(Context context,List<KmlProject.Feature> features,File map,Listener listener,TileSource source,boolean network,MapComposition composition){
  super(context);paint.setTypeface(WorkspaceUi.font(context));onlineSource=source;useNetwork=network;this.features=features;this.listener=listener;
  IdentityHashMap<org.w3c.dom.Document,KmlComponentStyle.Resolver> resolvers=new IdentityHashMap<>();
  for(KmlProject.Feature feature:features)if(feature.element!=null){
   org.w3c.dom.Document document=feature.element.getOwnerDocument();
   KmlComponentStyle.Resolver resolver=resolvers.get(document);
   if(resolver==null){resolver=new KmlComponentStyle.Resolver(document);resolvers.put(document,resolver);}
   componentStyles.put(feature.element,resolver.resolve(feature.element));
   Map<String,String> properties=ObjectExchange.data(feature.element);
   if("1".equals(properties.get(CenterMark.MEASUREMENT)))measurements.add(feature);
   if(RouteStroke.appliesTo(feature.shapes)){
    RouteStroke stroke=RouteStroke.read(properties);
    if(stroke!=RouteStroke.SOLID)routeStrokes.put(feature.element,stroke);
    LineEnds.Symbol start=LineEnds.read(properties,true),end=LineEnds.read(properties,false);
    if(start!=LineEnds.Symbol.NONE||end!=LineEnds.Symbol.NONE)
     lineEnds.put(feature.element,new LineEnds.Symbol[]{start,end});
   }
   if(feature.shapes.size()==1&&"Point".equals(feature.shapes.get(0).type)){
    WaypointStyle style=WaypointStyle.read(properties.get(WaypointStyle.PROPERTY));
    if(style!=WaypointStyle.DEFAULT)waypointStyles.put(feature.element,style);
   }
  }
  setContentDescription("Карта и объекты KML. Перемещение одним пальцем, масштаб двумя.");
  contextGesture=new GestureDetector(context,new GestureDetector.SimpleOnGestureListener(){public boolean onDown(MotionEvent e){return true;}public void onLongPress(MotionEvent e){if(!disposed&&!paused&&!moved&&draft==null&&e.getPointerCount()==1){longConsumed=true;cancelPendingTap();listener.longPressed(MapMath.lat(cy+(e.getY()-getHeight()/2.0)/world()),MapMath.lon(cx+(e.getX()-getWidth()/2.0)/world()));}}});
  scale=new ScaleGestureDetector(context,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
   private boolean scaled;
   public boolean onScaleBegin(ScaleGestureDetector detector){scaled=false;return pinchZoomEnabled;}
   public boolean onScale(ScaleGestureDetector detector){
    zoomAtCenter(Math.log(detector.getScaleFactor())/Math.log(2));
    scaled=moved=true;
    return true;
   }
   public void onScaleEnd(ScaleGestureDetector detector){
    if(scaled)snapZoomAtCenter();
    settle();
   }
  });
  if(composition!=null)openComposition(context,map,composition);
  else if(source!=null)worker.execute(()->{try{TileSource[] leaves=source.leafs();OnlineTiles[] readers=new OnlineTiles[leaves.length];try{for(int i=0;i<leaves.length;i++)readers[i]=new OnlineTiles(context,leaves[i]);}catch(Exception e){for(OnlineTiles reader:readers)if(reader!=null)reader.close();throw e;}online=readers;minZoom=source.minZoom;maxZoom=source.maxZoom;mapReady=true;post(()->{if(!disposed)invalidate();});}catch(final Exception e){post(()->{if(!disposed)listener.error(e.getMessage());});}});
  else if(map!=null&&map.isFile())worker.execute(new Runnable(){public void run(){try{tiles=new OfflineTiles(map);minZoom=tiles.minZoom;maxZoom=tiles.maxZoom;mapReady=true;post(new Runnable(){public void run(){if(!disposed)invalidate();}});}catch(final Exception e){post(new Runnable(){public void run(){if(!disposed)listener.error(e.getMessage());}});}}});
  else {bundled=new BundledTiles(context.getAssets());minZoom=1;maxZoom=3;mapReady=true;}
 }
 private void openComposition(final Context context,final File map,final MapComposition composition){worker.execute(()->{ArrayList<RasterLayer> ready=new ArrayList<>();ArrayList<String> errors=new ArrayList<>();for(MapComposition.Layer item:composition.layers){if(disposed)break;if(!item.visible)continue;RasterLayer layer=new RasterLayer(item);try{if("local".equals(item.kind)){File local=item.key.isEmpty()?map:LocalRasterStore.mapFile(context,composition.project,item.key);if(local==null||!local.isFile())throw new IOException("MBTiles проекта не найден");layer.offline=new OfflineTiles(local);}else if("bundled".equals(item.kind))layer.bundled=new BundledTiles(context.getAssets());else{TileSource source=item.source();if(source==null)throw new IOException("Источник отсутствует в каталоге");TileSource[] children=source.leafs();layer.online=new OnlineTiles[children.length];for(int i=0;i<children.length;i++)layer.online[i]=new OnlineTiles(context,children[i]);}ready.add(layer);}catch(Exception e){layer.close();if(item.opacity>0)errors.add(item.name+": "+e.getMessage());}}
  if(disposed){for(RasterLayer layer:ready)layer.close();return;}compositionLayers=ready.toArray(new RasterLayer[ready.size()]);mapReady=true;post(()->{if(disposed)return;if(!errors.isEmpty())listener.error(errors.get(0));invalidate();});});}
 private ArrayList<double[]> draft;private String draftType;
 private CenterLineDraft centerLine;

 void setCenterLine(CenterLineDraft draft){
  cancelPendingTap();
  centerLine=draft;
  invalidate();
 }
 private double world(){return 256*Math.pow(2,zoom)*displayResolutionScale;}
 double displayZoom(){return zoom+Math.log(displayResolutionScale)/Math.log(2);}
 int terrainZoom(){return HgtHillshade.TERRARIUM.zoomFor(requestedTileZoom(zoom,tileDetail));}
 void autoTerrain(boolean enabled){autoTerrain=enabled;}
 public void restore(double x,double y,double z){if(Double.isNaN(x)||Double.isInfinite(x)||Double.isNaN(y)||Double.isInfinite(y)||Double.isNaN(z)||Double.isInfinite(z))return;cx=MapMath.wrap(x);cy=MapMath.clamp(y,0,1);zoom=MapMath.clamp(z,0,23);restored=true;fitted=true;changed();settle();}
 public double[] viewport(){return new double[]{cx,cy,zoom};}
 void snapshotSelection(boolean selecting){
  snapshotSelection=selecting;
  invalidate();
 }
 double[] snapshotBounds(RectF fraction){
  double dx=getWidth()/world(),dy=getHeight()/world();
  double west=cx+(fraction.left-.5)*dx,east=cx+(fraction.right-.5)*dx;
  double north=MapMath.clamp(cy+(fraction.top-.5)*dy,0,1);
  double south=MapMath.clamp(cy+(fraction.bottom-.5)*dy,0,1);
  return new double[]{east-west>=1?-180:MapMath.lon(west),MapMath.lat(south),
   east-west>=1?180:MapMath.lon(east),MapMath.lat(north)};
 }
 void showFeatures(List<KmlProject.Feature> visible){features=visible;invalidate();}
 public void fit(){if(getWidth()<1||getHeight()<1){fitted=false;restored=false;return;}ArrayList<double[]> points=new ArrayList<double[]>();for(KmlProject.Feature f:features)for(KmlProject.Geometry g:f.shapes)for(List<double[]> ring:displayedRings(g))points.addAll(ring);double[] v=MapMath.fit(points.toArray(new double[points.size()][]),getWidth(),getHeight());cx=v[0];cy=v[1];zoom=MapMath.clamp((points.isEmpty()&&bundled!=null?MapMath.overviewZoom(getHeight()):v[2])-Math.log(displayResolutionScale)/Math.log(2),0,23);fitted=true;changed();settle();}
 public void focus(KmlProject.Feature feature){ArrayList<double[]> points=new ArrayList<>();for(KmlProject.Geometry geometry:feature.shapes)for(List<double[]> ring:displayedRings(geometry))points.addAll(ring);double[] v=MapMath.fit(points.toArray(new double[points.size()][]),Math.max(1,getWidth()),Math.max(1,getHeight()));restore(v[0],v[1],v[2]-Math.log(displayResolutionScale)/Math.log(2));}
 protected void onSizeChanged(int w,int h,int oldw,int oldh){super.onSizeChanged(w,h,oldw,oldh);if(!fitted&&!restored)fit();else changed();}
 public void step(double amount){cancelPendingTap();zoomAtCenter(amount);settle();}
 private void zoomAtCenter(double amount){zoom=MapMath.clamp(zoom+amount,0,23);changed();}

 private void settle(){listener.settled(cx,cy,zoom);}
 private void changed(){listener.center(MapMath.lat(cy),MapMath.lon(cx),zoom);invalidate();}
 private float[] point(double[] c){return new float[]{(float)(getWidth()/2.0+MapMath.delta(MapMath.x(c[0]),cx)*world()),(float)(getHeight()/2.0+(MapMath.y(c[1])-cy)*world())};}
 float[] featureAnchor(double[] coordinates){
  syncProjection();
  float[] projected=point(coordinates);
  projection.mapPoints(projected);
  return projected;
 }
 public String drawingType(){return draftType;}
 public List<double[]> drawingPoints(){ArrayList<double[]> result=new ArrayList<>();if(draft!=null)for(double[] p:draft)result.add(p.clone());return result;}
 public void beginDrawing(String type){if(!"LineString".equals(type)&&!"Polygon".equals(type))throw new IllegalArgumentException("drawing type");draftType=type;draft=new ArrayList<>();listener.draftChanged(0);invalidate();}
 public void addDrawingPoint(double lon,double lat){if(draft==null)return;if(draft.size()>=2000){listener.error("Предел рисунка — 2000 вершин");return;}if(Double.isNaN(lon)||Double.isNaN(lat)||Double.isInfinite(lon)||Double.isInfinite(lat)||Math.abs(lat)>90)return;draft.add(new double[]{MapMath.lon(MapMath.x(lon)),lat,0});listener.draftChanged(draft.size());invalidate();}
 public void addDrawingCenter(){addDrawingPoint(MapMath.lon(cx),MapMath.lat(cy));}
 public void undoDrawing(){if(draft!=null&&!draft.isEmpty()){draft.remove(draft.size()-1);listener.draftChanged(draft.size());invalidate();}}
 public void cancelDrawing(){draft=null;draftType=null;listener.draftChanged(-1);invalidate();}
 private void drawDraft(Canvas canvas){if(draft==null)return;Path path=new Path();boolean first=true;double previous=0;for(double[] c:draft){double wx=MapMath.x(c[0]),dx=first?MapMath.delta(wx,cx):previous+MapMath.delta(wx,MapMath.wrap(cx+previous));previous=dx;float x=(float)(getWidth()/2.0+dx*world()),y=(float)(getHeight()/2.0+(MapMath.y(c[1])-cy)*world());if(first){path.moveTo(x,y);first=false;}else path.lineTo(x,y);}
  paint.setColor(0xff67def7);paint.setStrokeWidth(3*getResources().getDisplayMetrics().density);paint.setStyle(Paint.Style.STROKE);if("Polygon".equals(draftType)&&draft.size()>=3){path.close();paint.setStyle(Paint.Style.FILL);paint.setColor(0x3367def7);canvas.drawPath(path,paint);paint.setStyle(Paint.Style.STROKE);paint.setColor(0xff67def7);}canvas.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);for(double[] c:draft){float[] p=point(c);canvas.drawCircle(p[0],p[1],4*getResources().getDisplayMetrics().density,paint);}
 }
 private static final class TileRequest implements OnlineTiles.Request {
  final String key,prefix;
  final int z,x,y;
  final RasterLayer group;
  final OnlineTiles storage;
  final boolean network,probe;
  final double priority;
  volatile boolean cancelled;

  TileRequest(String prefix,int z,int x,int y,RasterLayer group,OnlineTiles storage,boolean network,double priority,boolean probe){
   this.prefix=prefix;
   this.key=prefix+z+"/"+x+"/"+y;
   this.z=z;
   this.x=x;
   this.y=y;
   this.group=group;
   this.storage=storage;
   this.network=network;
   this.probe=probe;
   this.priority=priority;
  }

  String failureKey(){return network?key:"cache/"+key;}
  TileRequest diskProbe(){return new TileRequest(prefix,z,x,y,group,storage,false,priority,true);}
  boolean terrain(){return group!=null&&group.model.terrainStyle()!=null;}
  @Override public boolean cancelled(){return cancelled;}

  void cancel(){
   cancelled=true;
   if(storage!=null)storage.interrupt();
  }
 }

 private void syncTileRequests(){
  if(disposed||paused)return;
  long now=android.os.SystemClock.uptimeMillis();
  for(TileRequest visible:visibleRequests.values()){
   if(visible.network&&canRequest(visible,now)&&(activeTile==null||!activeTile.key.equals(visible.key)))
    queuedDownloads.put(visible.key,visible);
  }
  if(activeTile!=null)return;
  mainHandler.removeCallbacks(retryVisibleTiles);
  TileRequest next=nextTile(now);
  if(next!=null){
   activeTile=next;
   worker.execute(()->loadTile(next));
  }
 }

 private boolean canRequest(TileRequest request,long now){
  String key=request.failureKey();
  TileRetry retry=tileRetries.get(key);
  return !missing.contains(key)&&(retry==null||retry.at<=now);
 }

 private TileRequest nextTile(long now){
  TileRequest disk=null;
  for(TileRequest visible:visibleRequests.values()){
   if(visible.network&&!visible.terrain()&&canRequest(visible,now)&&checkedDisk.get(visible.key)==null&&
      (disk==null||visible.priority<disk.priority))disk=visible;
  }
  if(disk!=null)return disk.diskProbe();
  TileRequest closest=null;
  long nextRetry=Long.MAX_VALUE;
  for(TileRequest visible:visibleRequests.values()){
   if(canRequest(visible,now)&&(closest==null||visible.priority<closest.priority))
    closest=visible;
   TileRetry retry=tileRetries.get(visible.failureKey());
   if(retry!=null&&retry.at>now)nextRetry=Math.min(nextRetry,retry.at);
  }
  if(nextRetry!=Long.MAX_VALUE)mainHandler.postAtTime(retryVisibleTiles,nextRetry);
  if(closest!=null){
   queuedDownloads.remove(closest.key);
   return closest;
  }
  Iterator<TileRequest> queued=queuedDownloads.values().iterator();
  while(queued.hasNext()){
   TileRequest next=queued.next();
   queued.remove();
   if(canRequest(next,now))return next;
  }
  return null;
 }

 private void loadTile(TileRequest job){
  Bitmap bitmap=null;
  boolean stored=false;
  boolean fresh=false;
  String error=null;
  try{
   if(!disposed&&!paused&&!job.cancelled){
    if(job.storage!=null){
     bitmap=job.storage.tile(job.z,job.x,job.y,job.network,job);
     if(bitmap!=null)try{
      stored=job.storage.contains(job.z,job.x,job.y);
      if(job.probe&&stored)fresh=job.storage.fresh(job.z,job.x,job.y);
     }
     catch(RuntimeException unavailable){/* A decoded tile is still usable. */}
     if(bitmap!=null&&job.group!=null&&job.group.model.terrainStyle()!=null){
      Bitmap raw=bitmap;
      bitmap=null;
      if(stored)bitmap=TerrainTileColors.render(raw,job.group.model.terrainStyle(),job.z,job.x,job.y,job.storage);
      else raw.recycle();
     }
    }else{
     if(job.group!=null)bitmap=job.group.tile(job.z,job.x,job.y,0,false);
     else if(tiles!=null)bitmap=tiles.tile(job.z,job.x,job.y);
     else if(bundled!=null)bitmap=bundled.tile(job.z,job.x,job.y);
     stored=bitmap!=null;
    }
    if(bitmap==null&&!job.network&&!job.terrain()
      &&(job.storage==null||!job.storage.source.labelOverlay()))loadParent(job);
   }
  }catch(java.net.UnknownHostException failure){
   error="Не удалось найти сервер карты. Проверьте сеть или попробуйте позже.";
  }catch(java.io.InterruptedIOException failure){
   error="Сервер карты не ответил вовремя.";
  }catch(Exception failure){error="Ошибка чтения тайла: "+failure.getMessage();}
  final RenderTile result=bitmap==null?null:new RenderTile(bitmap,stored);
  final boolean skipDownload=job.probe&&fresh;
  final String message=error;
  mainHandler.post(()->{
   activeTile=null;
   if(disposed||job.cancelled){
    if(result!=null)result.bitmap.recycle();
    if(!disposed&&job.network)
     queuedDownloads.put(job.key,new TileRequest(job.prefix,job.z,job.x,job.y,job.group,job.storage,true,job.priority,false));
   }else if(!paused){
    boolean visible=visibleRequests.containsKey(job.key);
    if(job.probe)checkedDisk.put(job.key,Boolean.TRUE);
    if(skipDownload)queuedDownloads.remove(job.key);
    if(result!=null){
     tileRetries.remove(job.failureKey());
     cache.put(job.key,result);
     if(result.stored&&job.group!=null&&job.group.model.terrainStyle()!=null)
      listener.terrainTileAvailable(job.z,job.x,job.y);
    }else if(!job.probe){
     rememberFailure(job,message!=null);
    }
    if(visible&&message!=null&&!job.probe)listener.tileError(message);
   }
   if(!disposed&&!paused)invalidate();
  });
 }

 private void rememberFailure(TileRequest job,boolean failed){
  String key=job.failureKey();
  TileRetry previous=tileRetries.get(key);
  if(job.network&&failed&&(previous==null||previous.attempt<2)){
   int attempt=previous==null?1:previous.attempt+1;
   long delay=attempt==1?600:2400;
   tileRetries.put(key,new TileRetry(attempt,android.os.SystemClock.uptimeMillis()+delay));
   return;
  }
  tileRetries.remove(key);
  if(missing.size()>=1024)missing.remove(missing.iterator().next());
  missing.add(key);
 }

 private RenderTile renderedTile(String key){
  RenderTile tile=cache.get(key);
  if(tile==null)tile=lastFrameTiles.get(key);
  if(tile!=null&&frameTiles!=null&&!frameTiles.containsKey(key)){
   long nextBytes=frameTileBytes+tile.bitmap.getByteCount();
   if(nextBytes<=frameTileBudget){
    frameTiles.put(key,tile);
    frameTileBytes=nextBytes;
   }
  }
  return tile;
 }

 private void loadParent(TileRequest job)throws IOException{
  OfflineTiles local=job.group==null?tiles:job.group.offline;
  for(int z=job.z-1;z>=0;z--){
   int shift=job.z-z,x=job.x>>shift,y=job.y>>shift;
   String key=job.prefix+z+"/"+x+"/"+y;
   if(cache.get(key)!=null||lastFrameTiles.containsKey(key))break;
   Bitmap parent;
   if(job.storage!=null){
    if(z<job.storage.source.minZoom)break;
    if(job.storage.source.zoomFor(z)!=z)continue;
    parent=job.storage.tile(z,x,y,false,job);
   }else{
    if(local==null||z<local.minZoom)break;
    if(local.zoomFor(z)!=z)continue;
    parent=local.tile(z,x,y);
   }
   if(parent!=null){
    mainHandler.post(()->{
     if(disposed||job.cancelled)parent.recycle();
     else{cache.put(key,new RenderTile(parent,true));invalidate();}
    });
    break;
   }
  }
 }
 private boolean tileIndicators;
 private int visibleReady,visibleStored,visibleLoading,visibleMissing;

 void setTileIndicators(boolean enabled){tileIndicators=enabled;invalidate();}

 protected void onDraw(Canvas canvas){
  super.onDraw(canvas);canvas.drawColor(0xff253020);
  visibleReady=visibleStored=visibleLoading=visibleMissing=0;
  int transformed=canvas.save();
  syncProjection();
  canvas.concat(projection);
  int visibleWidth=visibleWidth(),visibleHeight=visibleHeight();
  if(!capturingSnapshot){
   visibleRequests.clear();
   frameTiles=new LinkedHashMap<>();
   frameTileBytes=0;
  }
  if(mapReady)drawRasters(canvas,new RasterViewport(cx,cy,world(),getWidth(),getHeight(),visibleWidth,visibleHeight,false));
  if(!capturingSnapshot){
   lastFrameTiles=frameTiles;
   frameTiles=null;
   syncTileRequests();
  }
  if(nightRaster)canvas.drawColor(0x99091826);
  if(capturingSnapshot?snapshotGrid:(geographicGridVisible||secondaryGridVisible||radiusRulerVisible)) {
   int gridCanvas=canvas.save();
    canvas.translate((getWidth()-visibleWidth)/2f,(getHeight()-visibleHeight)/2f);
   drawGrid(canvas,cx,cy,world(),visibleWidth,visibleHeight,capturingSnapshot);
   canvas.restoreToCount(gridCanvas);
  }
  if(!capturingSnapshot||snapshotFeatures)drawFeatures(canvas,cx,cy,world(),getWidth(),getHeight(),true);
  if(capturingSnapshot){canvas.restoreToCount(transformed);return;}
  drawLocalTarget(canvas);
  drawDraft(canvas);
  if(centerLine!=null)centerLine.draw(canvas,cx,cy,world(),getWidth(),getHeight());
  canvas.restoreToCount(transformed);
  drawTrackAnnotations(canvas);
  drawCenterMeasurementLabels(canvas);
  if(tileIndicators)listener.tileCoverage(visibleReady,visibleStored,visibleLoading,visibleMissing);
  float x=getWidth()/2f,y=getHeight()/2f,density=getResources().getDisplayMetrics().density;
  paint.setStyle(Paint.Style.FILL);
  paint.setColor(0xff172332);
  canvas.drawCircle(x,y,(CENTER_MARKER_RADIUS_DP+1)*density,paint);
  paint.setColor(Color.WHITE);
  canvas.drawCircle(x,y,CENTER_MARKER_RADIUS_DP*density,paint);
 }
 void snapshotScreen(Canvas canvas,View scene,boolean marks,boolean withGrid){
  capturingSnapshot=true;
  snapshotFeatures=marks;
  snapshotGrid=withGrid;
  try{scene.draw(canvas);}finally{capturingSnapshot=false;}
 }

 void drawWaypointPreview(Canvas canvas,double[] point,int width,int height){
  double centerX=MapMath.x(point[0]),centerY=MapMath.y(point[1]),size=world();
  canvas.drawColor(0xff253020);
  if(mapReady)drawRasters(canvas,new RasterViewport(centerX,centerY,size,width,height,width,height,true));
  if(nightRaster)canvas.drawColor(0x99091826);
  drawFeatures(canvas,centerX,centerY,size,width,height,false);
 }

 boolean hasCoordinateGrid(){return geographicGridVisible||secondaryGridVisible;}

 void snapshotOverlays(Canvas canvas,SnapshotArea area,boolean marks,boolean withGrid){
  snapshotOverlays(canvas,area,marks,withGrid,false);
 }

 void snapshotOverlays(Canvas canvas,SnapshotArea area,boolean marks,boolean withGrid,boolean withCodes){
  double centerX=MapMath.wrap(area.left+area.width/(2*area.world));
  double centerY=area.top+area.height/(2*area.world);
  if(nightRaster)canvas.drawColor(0x99091826);
  if(withGrid)drawGrid(canvas,centerX,centerY,area.world,area.width,area.height,true);
  if(withCodes)drawGridCodes(canvas,null,area,centerX,centerY);
  if(marks)drawFeatures(canvas,centerX,centerY,area.world,area.width,area.height,false);
 }

 boolean printNightRaster(){return nightRaster;}

 List<Cdr18Writer.Layer> printableLayers(SnapshotArea area,boolean withGrid,boolean marks,boolean withCodes){
  List<Cdr18Writer.Layer> result=new ArrayList<>();
  double centerX=MapMath.wrap(area.left+area.width/(2*area.world));
  double centerY=area.top+area.height/(2*area.world);
  if(withGrid){
   int first=geographicGridVisible||!secondaryGridVisible?primaryGridFormat:-1;
   int second=secondaryGridVisible?secondaryGridFormat:-1;
   Cdr18Writer.Layer layer=new Cdr18Writer.Layer("Координатная сетка");
   grid.printable(layer,centerX,centerY,area.world,area.width,area.height,
       getResources().getDisplayMetrics().density,WorkspaceUi.font(getContext()),first,second,gridCatalog(first,second,centerY));
   if(!layer.items.isEmpty())result.add(layer);
  }
  if(withCodes){
   Cdr18Writer.Layer layer=new Cdr18Writer.Layer("кодировка");
   drawGridCodes(null,layer,area,centerX,centerY);
   if(!layer.items.isEmpty())result.add(layer);
  }
  if(!marks)return result;
  Map<org.w3c.dom.Element,Cdr18Writer.Layer> folders=new IdentityHashMap<>();
  Map<SymbolImage,PrintIcon> customIcons=new IdentityHashMap<>();
  Map<Integer,PrintIcon> defaultIcons=new HashMap<>();
  for(KmlProject.Feature feature:features){
   KmlComponentStyle style=componentStyles.get(feature.element);
   if(style==null)style=KmlComponentStyle.EMPTY;
   WaypointStyle waypoint=waypointStyle(feature);
   boolean showName=showsMarkName(feature,style,waypoint);
   boolean nameOnly=showName&&waypoint.alignment!=null;
   List<Cdr18Writer.Item> items=new ArrayList<>();
   double[] label=null;
   for(KmlProject.Geometry shape:feature.shapes){
    if("Point".equals(shape.type)){
     double[] coordinate=shape.rings.get(0).get(0);
     double x=area.width/2.0+MapMath.delta(MapMath.x(coordinate[0]),centerX)*area.world;
     double y=area.height/2.0+(MapMath.y(coordinate[1])-centerY)*area.world;
     if(style.iconHidden||nameOnly){
      if(x>=0&&x<area.width&&y>=0&&y<area.height)label=new double[]{x,y};
      continue;
     }
     SymbolImage symbol=symbolImages.get(feature.element);
     int color=style.icon==null?markerColor:style.icon;
     PrintIcon icon=symbol==null?defaultIcons.get(color):customIcons.get(symbol);
     if(icon==null){
      icon=printIcon(feature.element,style,symbol);
      if(symbol==null)defaultIcons.put(color,icon);else customIcons.put(symbol,icon);
     }
     if(x+icon.left+icon.width<=0||x+icon.left>=area.width||y+icon.top+icon.height<=0||y+icon.top>=area.height)continue;
     items.add(icon.at(x,y));
     label=new double[]{x,y};
    }else{
     List<double[]> paths=new ArrayList<>();
     double minX=Double.MAX_VALUE,minY=Double.MAX_VALUE,maxX=-Double.MAX_VALUE,maxY=-Double.MAX_VALUE;
     for(List<double[]> ring:displayedRings(shape)){
      if(ring.size()<2)continue;
      double[] path=new double[ring.size()*2];
      double previous=0;
      for(int i=0;i<ring.size();i++){
       double[] coordinate=ring.get(i);
       double worldX=MapMath.x(coordinate[0]);
       previous=i==0?MapMath.delta(worldX,centerX):previous+MapMath.delta(worldX,MapMath.wrap(centerX+previous));
       double x=area.width/2.0+previous*area.world,y=area.height/2.0+(MapMath.y(coordinate[1])-centerY)*area.world;
       path[2*i]=x;path[2*i+1]=y;
       minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x);maxY=Math.max(maxY,y);
      }
      paths.add(path);
     }
     if(paths.isEmpty()||maxX<0||maxY<0||minX>area.width||minY>area.height)continue;
     boolean areaShape="Polygon".equals(shape.type),hasOutline=!areaShape||!Boolean.FALSE.equals(style.outline);
     Integer fill=null;
     if(areaShape&&!Boolean.FALSE.equals(style.fill))fill=style.polygon==null?
         (KmlComponentStyle.DEFAULT_COLOR&0xffffff)|0x45000000:style.polygon;
     Integer stroke=hasOutline?(style.line==null?markerColor:style.line):null;
     double width=(style.width==null?3*getResources().getDisplayMetrics().density:style.width)*markerScale;
     if(fill!=null||stroke!=null&&width>0)items.add(Cdr18Writer.curve(paths,areaShape,fill,stroke,width));
     if(label==null)label=paths.get(0);
    }
   }
   if(showName&&label!=null&&(!items.isEmpty()||style.iconHidden||nameOnly)){
    float size=markNameSize(style),offset=style.iconHidden?0:14;
    double x=label[0]+offset,y=label[1]-offset;
    if(feature.shapes.size()==1&&"Point".equals(feature.shapes.get(0).type)){
     Paint measure=new Paint(paint);
     measure.setTextSize(size);
     float gap=(style.iconHidden?0:8)*getResources().getDisplayMetrics().density*markerScale;
     Paint.FontMetrics metrics=measure.getFontMetrics();
     x=label[0]+waypoint.pointLabelX(size,gap);
     y=label[1]+waypoint.pointLabelBaseline(metrics,gap)+metrics.ascent;
     if(waypoint.pointLabelAlignment()==Paint.Align.CENTER)x-=measure.measureText(feature.name)/2;
     if(waypoint.pointLabelAlignment()==Paint.Align.RIGHT)x-=measure.measureText(feature.name);
    }
    items.add(Cdr18Writer.text(feature.name,x,y,size));
   }
   if(items.isEmpty())continue;
   org.w3c.dom.Element folder=printFolder(feature.element);
   Cdr18Writer.Layer layer=folders.get(folder);
   if(layer==null){
    String name=folder==null?feature.name:printFolderName(folder);
    layer=new Cdr18Writer.Layer(name.trim().isEmpty()?"Без названия":name);
    if(folder!=null)folders.put(folder,layer);
    result.add(layer);
   }
   layer.items.addAll(items);
  }
  return result;
 }

 private void drawGridCodes(Canvas canvas,Cdr18Writer.Layer layer,SnapshotArea area,double centerX,double centerY){
  int format=geographicGridVisible||!secondaryGridVisible?primaryGridFormat:secondaryGridFormat;
  if(format<Coordinates.UTM&&secondaryGridVisible)format=secondaryGridFormat;
  grid.printableCodes(canvas,layer,centerX,centerY,area.world,area.width,area.height,
    getResources().getDisplayMetrics().density,WorkspaceUi.font(getContext()),format,gridCatalog(format,-1,centerY));
 }

 private static org.w3c.dom.Element printFolder(org.w3c.dom.Element feature){
  for(org.w3c.dom.Node parent=feature.getParentNode();parent instanceof org.w3c.dom.Element;parent=parent.getParentNode()){
   if("Folder".equals(parent.getLocalName())||"Folder".equals(parent.getNodeName()))return (org.w3c.dom.Element)parent;
  }
  return null;
 }

 private static String printFolderName(org.w3c.dom.Element folder){
  for(org.w3c.dom.Node node=folder.getFirstChild();node!=null;node=node.getNextSibling()){
   if(node instanceof org.w3c.dom.Element&&("name".equals(node.getLocalName())||"name".equals(node.getNodeName())))
    return node.getTextContent();
  }
  return "";
 }

 private static final class PrintIcon {
  final int left,top,width,height;
  final int[] pixels;
  PrintIcon(int left,int top,Bitmap bitmap){
   this.left=left;this.top=top;width=bitmap.getWidth();height=bitmap.getHeight();
   pixels=new int[width*height];
   bitmap.getPixels(pixels,0,width,0,0,width,height);
  }
  Cdr18Writer.Item at(double x,double y){
   return Cdr18Writer.image(x+left,y+top,width,height,true,
       (row,target)->System.arraycopy(pixels,row*width,target,0,width));
  }
 }

 private PrintIcon printIcon(org.w3c.dom.Element feature,KmlComponentStyle style,SymbolImage icon){
  float density=getResources().getDisplayMetrics().density*markerScale,margin=12*density;
  RectF bounds=new RectF(-margin,-margin,margin,margin);
  if(icon!=null){
   Matrix transform=new Matrix();
   transform.setScale(icon.scale*markerScale,icon.scale*markerScale);
   transform.postRotate(icon.heading);
   RectF artwork=new RectF(-icon.anchorX,-icon.anchorY,icon.bitmap.getWidth()-icon.anchorX,icon.bitmap.getHeight()-icon.anchorY);
   transform.mapRect(artwork);
   bounds.union(artwork);
  }
  int left=(int)Math.floor(bounds.left)-1,top=(int)Math.floor(bounds.top)-1;
  Bitmap bitmap=Bitmap.createBitmap((int)Math.ceil(bounds.right)-left+1,
      (int)Math.ceil(bounds.bottom)-top+1,Bitmap.Config.ARGB_8888);
  try{
   drawMarker(new Canvas(bitmap),feature,style,-left,-top);
   return new PrintIcon(left,top,bitmap);
  }finally{bitmap.recycle();}
 }

 private void drawMarker(Canvas canvas,org.w3c.dom.Element feature,KmlComponentStyle style,float x,float y){
  float density=getResources().getDisplayMetrics().density*markerScale;
  if(markerShadows){
   paint.setStyle(Paint.Style.FILL);
   paint.setColor(0x66000000);
    canvas.drawCircle(x+1.5f*density,y+2*density,5.5f*density,paint);
  }
  if(!symbol(canvas,feature,x,y)){
   paint.setColor(style.icon==null?markerColor:style.icon);
   paint.setStyle(Paint.Style.FILL);
   canvas.drawCircle(x,y,5.5f*density,paint);
   if(markerBorders){
    paint.setStrokeWidth(density);
    paint.setStyle(Paint.Style.STROKE);
    paint.setColor(style.icon==null?0xff000000:style.icon&0xff000000);
    canvas.drawCircle(x,y,5.5f*density,paint);
   }
  }
 }

 private void drawGrid(Canvas canvas,double centerX,double centerY,double world,int width,int height,boolean snapshot){
  boolean defaultGrid=snapshot&&!geographicGridVisible&&!secondaryGridVisible;
  int first=geographicGridVisible||defaultGrid?primaryGridFormat:-1,second=secondaryGridVisible?secondaryGridFormat:-1;
  grid.draw(canvas,centerX,centerY,world,width,height,getResources().getDisplayMetrics().density,WorkspaceUi.font(getContext()),
   first,second,gridCatalog(first,second,centerY),!snapshot&&radiusRulerVisible,DisplayUnits.distanceMode(getContext()),snapshot);
 }

 private CoordinateCatalog gridCatalog(int first,int second,double centerY){
  return Math.max(first,second)>Coordinates.MGRS?
      CoordinateSettings.catalog(getContext()):CoordinateCatalog.EMPTY;
 }

 private void drawFeatures(Canvas canvas,double centerX,double centerY,double pixelsPerWorld,int width,int height,boolean screen){
  int labels=0;
  for(KmlProject.Feature f:features){
   KmlComponentStyle style=componentStyles.get(f.element);if(style==null)style=KmlComponentStyle.EMPTY;
   WaypointStyle waypoint=waypointStyle(f);
   boolean showName=labels<200&&showsMarkName(f,style,waypoint);
   boolean nameOnly=showName&&waypoint.alignment!=null;
   int line=style.line==null?markerColor:style.line;float[] label=null;for(KmlProject.Geometry g:f.shapes){paint.setColor(line);paint.setStrokeWidth((style.width==null?3*getResources().getDisplayMetrics().density:style.width)*markerScale);paint.setStyle(Paint.Style.STROKE);
   if("Point".equals(g.type)){
    double[] p=g.rings.get(0).get(0);
    float[] point={(float)(width/2.0+MapMath.delta(MapMath.x(p[0]),centerX)*pixelsPerWorld),
      (float)(height/2.0+(MapMath.y(p[1])-centerY)*pixelsPerWorld)};
    if(!style.iconHidden&&!nameOnly)drawMarker(canvas,f.element,style,point[0],point[1]);
    label=point;
   }
   else {Path path=new Path();path.setFillType(Path.FillType.EVEN_ODD);for(List<double[]> ring:displayedRings(g)){boolean first=true;double previous=0;for(double[] c:ring){double worldX=MapMath.x(c[0]);double px;if(first)px=MapMath.delta(worldX,centerX);else px=previous+MapMath.delta(worldX,MapMath.wrap(centerX+previous));previous=px;float x=(float)(width/2.0+px*pixelsPerWorld),y=(float)(height/2.0+(MapMath.y(c[1])-centerY)*pixelsPerWorld);if(label==null)label=new float[]{x,y};if(first){path.moveTo(x,y);first=false;}else path.lineTo(x,y);}if("Polygon".equals(g.type))path.close();}
    if("Polygon".equals(g.type)){if(!Boolean.FALSE.equals(style.fill)){paint.setStyle(Paint.Style.FILL);paint.setColor(style.polygon==null?(KmlComponentStyle.DEFAULT_COLOR&0xffffff)|0x45000000:style.polygon);canvas.drawPath(path,paint);}paint.setStyle(Paint.Style.STROKE);paint.setColor(line);if(!Boolean.FALSE.equals(style.outline)&&(style.width==null||style.width>0))canvas.drawPath(path,paint);}
    else if(style.width==null||style.width>0){
     RouteStroke stroke=routeStrokes.get(f.element);
     if(stroke==null)canvas.drawPath(path,paint);
     else stroke.draw(canvas,path,paint);
    }
   }}
   LineEnds.Symbol[] symbols=lineEnds.get(f.element);
   if(symbols!=null&&(style.width==null||style.width>0))
    drawLineEnds(canvas,f,symbols,centerX,centerY,pixelsPerWorld,width,height,line);
   if(showName&&label!=null){
    labels++;
    int upright=canvas.save();
    float offset=style.iconHidden?0:14;
    float size=markNameSize(style);
    String shownName=screen?shortName(f.name):f.name;
    boolean isPoint=f.shapes.size()==1&&"Point".equals(f.shapes.get(0).type);
    paint.setTextSize(size);
    Paint.FontMetrics metrics=paint.getFontMetrics();
    float gap=(style.iconHidden?0:8)*getResources().getDisplayMetrics().density*markerScale;
    float offsetX=isPoint?waypoint.pointLabelX(size,gap):offset;
    float offsetY=isPoint?waypoint.pointLabelBaseline(metrics,gap):-offset;
    float textX=label[0]+offsetX,textY=label[1]+offsetY;
    if(screen){
     transformPoint(label[0],label[1],projection);
     canvas.concat(inverseProjection);
     textX=transformedPoint[0]+offsetX;textY=transformedPoint[1]+offsetY;
    }
    paint.setTextSize(size);
    paint.setTextAlign(isPoint?waypoint.pointLabelAlignment():Paint.Align.LEFT);
    if(style.label==null){
     paint.setColor(0xffffffff);
     paint.setStyle(Paint.Style.STROKE);
     paint.setStrokeWidth(2*getResources().getDisplayMetrics().density);
     canvas.drawText(shownName,textX,textY,paint);
     paint.setColor(0xff000000);
     paint.setStyle(Paint.Style.FILL);
     canvas.drawText(shownName,textX,textY,paint);
    }else{
     paint.setColor(style.label);
     paint.setStyle(Paint.Style.FILL);
     paint.setShadowLayer(3,1,1,0xff000000);
     canvas.drawText(shownName,textX,textY,paint);
     paint.clearShadowLayer();
    }
    paint.setTextAlign(Paint.Align.LEFT);
    canvas.restoreToCount(upright);
   }
  }
 }

 private void drawLineEnds(Canvas canvas,KmlProject.Feature feature,LineEnds.Symbol[] symbols,
                            double centerX,double centerY,double world,int width,int height,int color){
  List<List<double[]>> parts=new ArrayList<>();
  for(KmlProject.Geometry shape:feature.shapes)parts.addAll(displayedRings(shape));
  float size=LineEnds.DIAMETER*getResources().getDisplayMetrics().density*markerScale;
  for(int index=0;index<symbols.length;index++){
   if(symbols[index]==LineEnds.Symbol.NONE)continue;
   LineEnds.Tip tip=LineEnds.at(parts,index==0);
   if(tip==null)continue;
   float x=(float)(width/2.0+(MapMath.delta(tip.origin,centerX)+tip.span)*world);
   float y=(float)(height/2.0+(MapMath.y(tip.coordinates[1])-centerY)*world);
   if(x<-size||x>width+size||y<-size||y>height+size)continue;
   symbols[index].draw(canvas,lineEndPaint,x,y,tip.angle,size,color);
  }
 }

 private WaypointStyle waypointStyle(KmlProject.Feature feature){
  WaypointStyle style=waypointStyles.get(feature.element);
  return style==null?WaypointStyle.DEFAULT:style;
 }

 private boolean showsMarkName(KmlProject.Feature feature,KmlComponentStyle style,WaypointStyle waypoint){
  return waypoint.showsName(labelsVisible)&&!feature.name.isEmpty()&&(style.label==null||(style.label>>>24)!=0)
    &&(style.labelScale==null||style.labelScale>0);
 }

 private float markNameSize(KmlComponentStyle style){
  return 12*getResources().getDisplayMetrics().scaledDensity*(style.labelScale==null?1:style.labelScale);
 }

 void previewOpacity(String layer,int opacity){
  opacityPreviewLayer=layer;
  opacityPreviewValue=opacity;
  invalidate();
 }

 private static final class RasterViewport {
  final double x,y,world;
  final int width,height,visibleWidth,visibleHeight;
  final boolean preview;
  RasterViewport(double x,double y,double world,int width,int height,int visibleWidth,int visibleHeight,boolean preview){
   this.x=x;this.y=y;this.world=world;this.width=width;this.height=height;
   this.visibleWidth=visibleWidth;this.visibleHeight=visibleHeight;this.preview=preview;
  }
 }

 private void drawRasters(Canvas canvas,RasterViewport view){
  RasterLayer[] stack=compositionLayers;
  if(stack==null){
   drawRaster(canvas,null,opacityPreviewLayer==null?100:opacityPreviewValue,view);
   return;
  }
  for(RasterLayer layer:stack){
   int opacity=layer.model.id.equals(opacityPreviewLayer)?opacityPreviewValue:layer.model.opacity;
   drawRaster(canvas,layer,opacity,view);
  }
 }

 private void drawRaster(Canvas canvas,RasterLayer group,int opacity,RasterViewport view){
  if(opacity==0)return;
  float left=(view.width-view.visibleWidth)/2f,top=(view.height-view.visibleHeight)/2f;
  int saved=opacity<100?canvas.saveLayerAlpha(left,top,left+view.visibleWidth,top+view.visibleHeight,
    Math.round(opacity*255f/100f),Canvas.ALL_SAVE_FLAG):-1;
  OnlineTiles[] sources=group==null?online:group.online;
  if(sources==null)drawTiles(canvas,0,null,group,view);
  else for(int i=0;i<sources.length;i++)drawTiles(canvas,i,sources[i].source,group,view);
  if(saved!=-1)canvas.restoreToCount(saved);
 }

 void setLocalTarget(double[] point,boolean showLine,int color){
  localTarget=point;
  localTargetLine=showLine;
  localTargetColor=color;
  invalidate();
 }

 private void drawLocalTarget(Canvas canvas){
  if(localTarget==null)return;
  float[] target=point(localTarget);
  float density=getResources().getDisplayMetrics().density;
  paint.setColor(localTargetColor);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeWidth(2*density);
  if(localTargetLine)canvas.drawLine(getWidth()/2f,getHeight()/2f,target[0],target[1],paint);
  canvas.drawCircle(target[0],target[1],6*density,paint);
  canvas.drawLine(target[0]-3*density,target[1],target[0]+3*density,target[1],paint);
  canvas.drawLine(target[0],target[1]-3*density,target[0],target[1]+3*density,paint);
  paint.setStyle(Paint.Style.FILL);
 }

 private boolean trackTimeBoundsVisible,trackEventsVisible,trackBoundsLoading;
 private List<TrackStatistics.Sample> trackBounds;
 private List<TrackStatistics.Event> trackEvents;

 void setTrackAnnotations(boolean bounds,boolean events){
  trackTimeBoundsVisible=bounds;
  trackEventsVisible=events;
  invalidate();
  if((!bounds&&!events)||trackBounds!=null||trackBoundsLoading||disposed)return;
  trackBoundsLoading=true;
  worker.execute(()->{
   List<TrackStatistics.Sample> boundsList=new ArrayList<>();
   List<TrackStatistics.Event> eventsList=new ArrayList<>();
   for(KmlProject.Feature feature:features){
    if(disposed)break;
    if(feature.element==null)continue;
    TrackStatistics result=GpxExchange.statistics(feature.element,true);
    if(result==null)result=KmlTrackStatistics.read(feature.element);
    if(result==null)continue;
    int available=10000-eventsList.size();
    if(available>0)eventsList.addAll(result.events.subList(0,Math.min(available,result.events.size())));
    if(result.firstTimed==null)continue;
    boundsList.add(result.firstTimed);
    if(result.lastTimed!=result.firstTimed)boundsList.add(result.lastTimed);
   }
   post(()->{
    if(disposed)return;
    trackBounds=boundsList;
    trackEvents=eventsList;
    trackBoundsLoading=false;
    invalidate();
   });
  });
 }

 private void drawTrackAnnotations(Canvas canvas){
  if(trackBounds==null||(!trackTimeBoundsVisible&&!trackEventsVisible))return;
  float density=getResources().getDisplayMetrics().density;
  paint.setTextSize(11*getResources().getDisplayMetrics().scaledDensity);
  int drawn=0;
  if(trackTimeBoundsVisible)for(TrackStatistics.Sample sample:trackBounds){
   if(drawTrackAnnotation(canvas,sample.point,sample.time.replace('T',' '),density)&&++drawn>=200)return;
  }
  if(trackEventsVisible)for(TrackStatistics.Event event:trackEvents){
   if(drawTrackAnnotation(canvas,event.point,event.label,density)&&++drawn>=200)return;
  }
 }

 private void drawCenterMeasurementLabels(Canvas canvas){
  if(measurements.isEmpty()||!labelsVisible)return;
  float density=getResources().getDisplayMetrics().density;
  int distanceMode=DisplayUnits.distanceMode(getContext()),bearingMode=DisplayUnits.bearingMode(getContext());
  int count=0;
  for(KmlProject.Feature feature:features){
   if(!measurements.contains(feature))continue;
   for(KmlProject.Geometry geometry:feature.shapes){
    if(!"LineString".equals(geometry.type))continue;
    for(List<double[]> ring:displayedRings(geometry))for(int i=1;i<ring.size();i++){
     double[] start=ring.get(i-1),end=ring.get(i);
     double x=MapMath.delta(MapMath.x(start[0]),cx);
     double dx=MapMath.delta(MapMath.x(end[0]),cx+x);
     double startY=MapMath.y(start[1]),endY=MapMath.y(end[1]);
     double size=world();
     if(Math.hypot(dx,endY-startY)*size<40*density)continue;
     transformPoint((float)(getWidth()/2.0+(x+dx/2)*size),
       (float)(getHeight()/2.0+((startY+endY)/2-cy)*size),projection);
     float tx=transformedPoint[0]+5*density,ty=transformedPoint[1]-3*density;
     if(tx<0||tx>getWidth()||ty<0||ty>getHeight())continue;
     double metres=DemProfile.metres(start[0],start[1],end[0],end[1]);
     paint.setTextSize(11*density);
     paint.setColor(0xff171b15);
     paint.setStyle(Paint.Style.FILL);
     canvas.drawText(DisplayUnits.marksDistance(metres,distanceMode),tx,ty,paint);
     canvas.drawText(CenterMark.bearing(start,end[0],end[1],bearingMode),tx,ty+12*density,paint);
     if(++count>=200)return;
    }
   }
  }
 }

 private boolean drawTrackAnnotation(Canvas canvas,double[] point,String label,float density){
  float[] location=point(point);
  transformPoint(location[0],location[1],projection);
  float x=transformedPoint[0],y=transformedPoint[1];
  if(x<0||x>getWidth()||y<0||y>getHeight())return false;
  paint.setStyle(Paint.Style.FILL);
  paint.setColor(0xffd0efff);
  canvas.drawCircle(x,y,4*density,paint);
  float width=paint.measureText(label);
  float left=Math.max(0,Math.min(x+6*density,getWidth()-width-6*density));
  float baseline=Math.max(18*density,y-4*density);
  paint.setColor(0xe5163148);
  canvas.drawRect(left,baseline-13*density,left+width+6*density,baseline+3*density,paint);
  paint.setColor(0xffeffaff);
  canvas.drawText(label,left+3*density,baseline,paint);
  return true;
 }

 void setTrackPreprocessing(boolean enabled){
  filteredTrackRings.clear();
  if(enabled)for(KmlProject.Feature feature:features){
   boolean gpx=feature.element!=null&&"trk".equals(ObjectExchange.data(feature.element).get(ObjectExchange.KIND));
   for(KmlProject.Geometry geometry:feature.shapes){
    if(!(gpx||geometry.temporalTrack)||!"LineString".equals(geometry.type))continue;
    List<List<double[]>> rings=new ArrayList<>(geometry.rings.size());
    for(List<double[]> ring:geometry.rings)rings.add(TrackDisplayFilter.withoutSpikes(ring));
    filteredTrackRings.put(geometry,rings);
   }
  }
  invalidate();
 }
 private List<List<double[]>> displayedRings(KmlProject.Geometry geometry){
  List<List<double[]>> rings=filteredTrackRings.get(geometry);
  return rings==null?geometry.rings:rings;
 }
 void setTileDetail(int detail){
  displayResolutionScale=1;
  paint.setFilterBitmap(true);
  tileDetail=Math.max(-1,Math.min(1,detail));
  invalidate();
 }
 void setDisplayResolution(int mode){
  displayResolutionScale=MapDisplayResolution.ratio(mode);
  paint.setFilterBitmap(displayResolutionScale!=Math.floor(displayResolutionScale));
  tileDetail=0;
  invalidate();
 }
 static int requestedTileZoom(double zoom,int detail){
  return (int)MapMath.clamp(Math.floor(zoom)+detail,0,23);
 }
 private int sourceTileZoom(TileSource source,OfflineTiles local,BundledTiles fallback,int requested){
  int selected=source==null?(local!=null?local.zoomFor(requested):fallback.zoomFor(requested)):source.zoomFor(requested);
  if(fallback!=null)selected=MapMath.overviewTileZoom(selected,world(),visibleWidth(),visibleHeight(),32);
  return selected;
 }
 private static final class TileWindow {
  final int left,right,top,bottom;
  TileWindow(int left,int right,int top,int bottom){this.left=left;this.right=right;this.top=top;this.bottom=bottom;}
  long size(){return (long)(right-left+1)*Math.max(0,bottom-top+1);}
 }
 private TileWindow tileWindow(int z,boolean elliptical,RasterViewport view){
  int count=1<<z;
  double halfX=view.visibleWidth/2.0/view.world,halfY=view.visibleHeight/2.0/view.world;
  double north=MapMath.lat(view.y-halfY),south=MapMath.lat(view.y+halfY);
  return new TileWindow((int)Math.floor((view.x-halfX)*count),(int)Math.floor((view.x+halfX)*count),
    Math.max(0,(int)Math.floor(TileProjection.y(north,elliptical)*count)),
    Math.min(count-1,(int)Math.floor(TileProjection.y(south,elliptical)*count)));
 }
 private void drawTiles(Canvas canvas,int layer,TileSource source,RasterLayer group,RasterViewport view){
  OfflineTiles local=group==null?tiles:group.offline;BundledTiles fallback=group==null?bundled:group.bundled;
  boolean elliptical=source!=null&&source.ellipsoid;
  int requested=requestedTileZoom(zoom,tileDetail);
  int z=sourceTileZoom(source,local,fallback,requested);
  boolean labels=source!=null&&source.labelOverlay();
  if(labels&&z!=requested)return;
  TileWindow window=tileWindow(z,elliptical,view);
  if(source==null&&tileDetail>0&&window.size()>32){
   z=sourceTileZoom(source,local,fallback,requestedTileZoom(zoom,0));
   window=tileWindow(z,elliptical,view);
  }
  // Do not reject an entire local map on high-resolution tablets. Restrict
  // only extreme overviews below the first level in an archive.
  if(window.size()>Math.max(128L,4L*(view.visibleWidth/256+2)*(view.visibleHeight/256+2))&&z>requested){paint.setColor(-1);paint.setTextSize(14*getResources().getDisplayMetrics().scaledDensity);canvas.drawText("Увеличьте масштаб для этой карты",16,28,paint);return;}
  OnlineTiles storage=source==null?null:(group==null?online:group.online)[layer];
  boolean network=storage!=null&&useNetwork&&z<=requested&&!source.cacheOnly()
    &&(group==null||group.model.terrainStyle()==null
      ||autoTerrain&&group.model.terrainStyle()!=HgtHillshade.Style.COVERAGE);
  int n=1<<z,left=window.left,right=window.right,top=window.top,bottom=window.bottom;
  double tileSize=view.world/n;
  String tilePrefix=(group==null?"":group.model.id+"/")+layer+"/";
  for(int y=Math.max(0,top);y<=Math.min(n-1,bottom);y++)for(int x=left;x<=right;x++){
   float px=(float)(view.width/2.0+(x-view.x*n)*tileSize);
   float rightX=(float)(view.width/2.0+(x+1-view.x*n)*tileSize);
   double y0=elliptical?MapMath.y(TileProjection.latitude(y/(double)n,true)):y/(double)n;
   double y1=elliptical?MapMath.y(TileProjection.latitude((y+1d)/n,true)):(y+1d)/n;
   float py=(float)(view.height/2.0+(y0-view.y)*view.world),bottomY=(float)(view.height/2.0+(y1-view.y)*view.world);
   if(!view.preview&&!tileIntersectsScreen(px,py,rightX,bottomY))continue;
   int tx=((x%n)+n)%n;
   String key=tilePrefix+z+"/"+tx+"/"+y;
   RenderTile tile=renderedTile(key);
   Bitmap b=tile==null?null:tile.bitmap;
   if(b==null){
    boolean drawn=!labels&&(group==null||group.model.terrainStyle()==null)
      &&drawAvailableParent(canvas,tilePrefix,z,tx,y,elliptical,px,py,rightX,bottomY,view);
    if(!view.preview&&!capturingSnapshot){
     double dx=Math.max(px-view.width/2.0,view.width/2.0-rightX);
     double dy=Math.max(py-view.height/2.0,view.height/2.0-bottomY);
     double priority=dx<=0&&dy<=0?-1:Math.hypot(Math.max(0,dx),Math.max(0,dy));
     TileRequest request=new TileRequest(tilePrefix,z,tx,y,group,storage,network,priority,false);
     if(!visibleRequests.containsKey(key))visibleRequests.put(key,request);
     if(tileIndicators&&!drawn)drawUnavailableTile(canvas,request.failureKey(),py,bottomY,px,tileSize);
    }
    continue;
   }
   if(!view.preview&&tileIndicators){visibleReady++;if(tile.stored)visibleStored++;}
   drawTileBitmap(canvas,b,elliptical,y,n,px,py,rightX,bottomY,view);
  }
 }

 private boolean drawAvailableParent(Canvas canvas,String prefix,int zoom,int x,int y,boolean elliptical,
                                     float left,float top,float right,float bottom,RasterViewport view){
  for(int z=zoom-1;z>=0;z--){
   int shift=zoom-z,n=1<<z,parentX=x>>shift,parentY=y>>shift;
   RenderTile tile=renderedTile(prefix+z+"/"+parentX+"/"+parentY);
   if(tile==null||tile.bitmap==null)continue;
   double size=view.world/n;
   int slot=x-(parentX<<shift);
   float parentXPixel=(float)(left-slot*(view.world/(1<<zoom)));
   double y0=elliptical?MapMath.y(TileProjection.latitude(parentY/(double)n,true)):parentY/(double)n;
   double y1=elliptical?MapMath.y(TileProjection.latitude((parentY+1d)/n,true)):(parentY+1d)/n;
   float parentTop=(float)(view.height/2.0+(y0-view.y)*view.world);
   float parentBottom=(float)(view.height/2.0+(y1-view.y)*view.world);
   int saved=canvas.save();
   canvas.clipRect(left,top,right,bottom);
   drawTileBitmap(canvas,tile.bitmap,elliptical,parentY,n,parentXPixel,parentTop,
     (float)(parentXPixel+size),parentBottom,view);
   canvas.restoreToCount(saved);
   return true;
  }
  return false;
 }

 private void drawTileBitmap(Canvas canvas,Bitmap b,boolean elliptical,int y,int n,float px,float py,
                             float right,float bottom,RasterViewport view){
   if(!elliptical)canvas.drawBitmap(b,null,new RectF(px,py,right,bottom),rasterPaint);
   else { // Warp horizontal strips from EPSG:3395 to the shared WGS84/Web Mercator scene.
    int strip=Math.max(1,b.getHeight()/16);
    for(int row=0;row<b.getHeight();row+=strip){
     int end=Math.min(b.getHeight(),row+strip);
     double stripY0=MapMath.y(TileProjection.latitude((y+row/(double)b.getHeight())/n,true));
     double stripY1=MapMath.y(TileProjection.latitude((y+end/(double)b.getHeight())/n,true));
     float stripTop=(float)(view.height/2.0+(stripY0-view.y)*view.world);
     float stripBottom=(float)(view.height/2.0+(stripY1-view.y)*view.world);
     canvas.drawBitmap(b,new Rect(0,row,b.getWidth(),end),new RectF(px,stripTop,right,stripBottom),rasterPaint);
    }
   }
 }
 private boolean tileIntersectsScreen(float left,float top,float right,float bottom){
  tileCorners[0]=tileCorners[6]=left;
  tileCorners[1]=tileCorners[3]=top;
  tileCorners[2]=tileCorners[4]=right;
  tileCorners[5]=tileCorners[7]=bottom;
  projection.mapPoints(tileCorners);
  return TileProjection.intersectsViewport(tileCorners,getWidth(),getHeight());
 }

 private void drawUnavailableTile(Canvas canvas,String key,float top,float bottom,float left,double size){
  boolean unavailable=missing.contains(key);
  if(unavailable)visibleMissing++;else visibleLoading++;
  paint.setColor(unavailable?0xbbe38572:0xbb75d9f5);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeWidth(2*getResources().getDisplayMetrics().density);
  canvas.drawRect(left,top,(float)(left+size),bottom,paint);
  paint.setStyle(Paint.Style.FILL);
 }

 static String shortName(String name){
  int limit=18;
  if(name.length()<=limit||name.codePointCount(0,name.length())<=limit)return name;
  return name.substring(0,name.offsetByCodePoints(0,limit)).trim()+"…";
 }

 void setGridAppearance(int density,int pattern,boolean minorLabels,int stepMetres) {
  grid.setAppearance(density,pattern,minorLabels,stepMetres);
  invalidate();
 }
 void setGridFormats(int primary,int secondary) {
  primaryGridFormat=primary;
  secondaryGridFormat=secondary;
  invalidate();
 }
 void setSecondaryGridVisible(boolean visible) {
  secondaryGridVisible=visible;
  invalidate();
 }
 void setNightRaster(boolean enabled) {
  nightRaster=enabled;
  invalidate();
 }
 void setRadiusRulerVisible(boolean visible) {
  radiusRulerVisible=visible;
  invalidate();
 }

 private int tileDetail;
 private double displayResolutionScale=1;
 private float bearing, pendingBearing;
 private boolean touchInProgress, manualRotationEnabled, compassRotationEnabled;
 private float manualBearing;
 private boolean twisting,twistStarted;
 private int twistFirst=-1,twistSecond=-1;
 private boolean pinchZoomEnabled=true,snapZoom,zoomShortcuts;
 private float lastTwistX,lastTwistY;
 private boolean twistScaled;

 void setZoomGestures(boolean enabled,boolean adjust,boolean shortcuts){
  pinchZoomEnabled=enabled;
  snapZoom=adjust;
  zoomShortcuts=shortcuts;
  scale.setQuickScaleEnabled(!shortcuts);
  if(!shortcuts)cancelPendingTap();
 }

 private void snapZoomAtCenter(){
  if(snapZoom)zoomAtCenter(Math.round(zoom)-zoom);
 }

 void zoomFromSlider(double level,boolean finished){
  if(inputLocked)return;
  cancelPendingTap();
  zoomAtCenter(level-zoom);
  if(finished){
   snapZoomAtCenter();
   settle();
  }
 }

 private double twistAngle,twistSpan,twistZoom,twistBearing,targetTwistBearing,anchorX,anchorY,twistCenterX,twistCenterY;
 private final Matrix projection=new Matrix(), inverseProjection=new Matrix();
 private float pitch,manualPitch,projectionBearing=Float.NaN,projectionPitch=Float.NaN;
 private boolean snapshotSelection;
 private boolean pitchEnabled;
 private int projectionWidth=-1,projectionHeight=-1,projectedWidth,projectedHeight;
 private boolean threeFingerGesture,pitchSwipeTracking,pitchSwipeStarted;
 private float gesturePitch,gestureMidX,gestureMidY;
 private final float[] pitchStartX=new float[3],pitchStartY=new float[3];
 private final float[] transformedPoint=new float[2];

 void setPitchEnabled(boolean enabled){pitchEnabled=enabled;pitch=enabled?manualPitch:0;invalidate();}
 void restorePitch(float degrees){manualPitch=Float.isNaN(degrees)?0:Math.max(0,Math.min(50,degrees));}
 float manualPitch(){return manualPitch;}
 private void syncProjection(){
  int width=getWidth(),height=getHeight();
  float bearing=snapshotSelection?0:this.bearing,pitch=snapshotSelection?0:this.pitch;
  if(width==projectionWidth&&height==projectionHeight&&bearing==projectionBearing&&pitch==projectionPitch)return;
  projectionWidth=width;projectionHeight=height;projectionBearing=bearing;projectionPitch=pitch;
  if(pitch==0)projection.setRotate(-bearing,width/2f,height/2f);
  else{
   double angle=Math.toRadians(pitch);
   projection.setValues(new float[]{1,0,0,0,(float)Math.cos(angle),0,0,
     (float)(-.6*Math.sin(angle)/Math.max(1,height)),1});
   projection.preRotate(-bearing);
   projection.preTranslate(-width/2f,-height/2f);
   projection.postTranslate(width/2f,height/2f);
  }
  projection.invert(inverseProjection);
  float[] corners={0,0,width,0,width,height,0,height};
  inverseProjection.mapPoints(corners);
  float w=0,h=0;
  for(int i=0;i<corners.length;i+=2){
   w=Math.max(w,Math.abs(corners[i]-width/2f));
   h=Math.max(h,Math.abs(corners[i+1]-height/2f));
  }
  projectedWidth=(int)Math.ceil(w*2);
  projectedHeight=(int)Math.ceil(h*2);
 }
 private void transformPoint(float x,float y,Matrix transform){
  transformedPoint[0]=x;transformedPoint[1]=y;transform.mapPoints(transformedPoint);
 }

 void restoreManualBearing(float bearing){
  manualBearing=Float.isNaN(bearing)||Float.isInfinite(bearing)?0:bearing%360;
  if(!compassRotationEnabled)setBearing(manualRotationEnabled?manualBearing:0);
 }
 float manualBearing(){return manualBearing;}
 boolean isRotated(){return Math.abs(Math.IEEEremainder(bearing,360))>0.01;}
 void setManualRotation(boolean enabled){
  manualRotationEnabled=enabled;
  if(!compassRotationEnabled)setBearing(enabled?manualBearing:0);
 }
 void setCompassRotation(boolean enabled,double heading){
  compassRotationEnabled=enabled;
  setBearing(enabled?heading:manualRotationEnabled?manualBearing:0);
 }
 void setBearing(double degrees){
  pendingBearing=Double.isNaN(degrees)?0:(float)degrees;
  if(!touchInProgress)applyBearing();
 }
 private void applyBearing(){
  if(bearing==pendingBearing)return;
  bearing=pendingBearing;
  invalidate();
 }
 private int visibleWidth(){syncProjection();return projectedWidth;}
 private int visibleHeight(){syncProjection();return projectedHeight;}

 public boolean onTouchEvent(MotionEvent event){
  if(inputLocked)return true;
  int action=event.getActionMasked();

  if(action==MotionEvent.ACTION_DOWN){
   touchInProgress=true;
   twisting=false;
   threeFingerGesture=false;
  }
  if(threeFingerGesture)return handlePitchSwipe(event,action);
  if(action==MotionEvent.ACTION_POINTER_DOWN&&event.getPointerCount()==3){
   finishTwistAngle();
   twisting=false;
   cancelMapGesture(event);
   threeFingerGesture=true;
   pitchSwipeTracking=pitchEnabled;
   pitchSwipeStarted=false;
   gesturePitch=pitch;
   for(int i=0;i<3;i++){
    pitchStartX[i]=event.getX(i);
    pitchStartY[i]=event.getY(i);
   }
   return true;
  }
  if(twisting)return handleTwist(event,action);
  if(action==MotionEvent.ACTION_POINTER_DOWN&&event.getPointerCount()==2&&(pitchEnabled||manualRotationEnabled&&!compassRotationEnabled)){
   if(beginTwist(event))return true;
  }
  MotionEvent projected=event;
  if(bearing!=0||pitch!=0){
   syncProjection();
   projected=MotionEvent.obtain(event);
   projected.transform(inverseProjection);
  }
  try{return handleMapTouch(projected);}
  finally{
   if(projected!=event)projected.recycle();
   if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
    touchInProgress=false;
    applyBearing();
   }
  }
 }
 private boolean beginTwist(MotionEvent event){
  double dx=event.getX(1)-event.getX(0),dy=event.getY(1)-event.getY(0);
  twistSpan=Math.hypot(dx,dy);
  if(twistSpan<1)return false;
  twistFirst=event.getPointerId(0);
  twistSecond=event.getPointerId(1);
  twistAngle=Math.atan2(dy,dx);
  targetTwistBearing=twistBearing=bearing;
  twistZoom=zoom;
  twistStarted=false;
  twistScaled=false;
  lastTwistX=gestureMidX=(event.getX(0)+event.getX(1))/2;
  lastTwistY=gestureMidY=(event.getY(0)+event.getY(1))/2;
  twistCenterX=cx;
  twistCenterY=cy;
  syncProjection();
  transformPoint(gestureMidX,gestureMidY,inverseProjection);
  anchorX=cx+(transformedPoint[0]-getWidth()/2.0)/world();
  anchorY=cy+(transformedPoint[1]-getHeight()/2.0)/world();
  cancelMapGesture(event);
  twisting=true;
  return true;
 }

 private void cancelMapGesture(MotionEvent event){
  cancelPendingTap();
  MotionEvent cancel=MotionEvent.obtain(event);
  cancel.setAction(MotionEvent.ACTION_CANCEL);
  try{contextGesture.onTouchEvent(cancel);scale.onTouchEvent(cancel);}
  finally{cancel.recycle();}
 }

 private boolean handleTwist(MotionEvent event,int action){
  int first=event.findPointerIndex(twistFirst),second=event.findPointerIndex(twistSecond);
  if(action==MotionEvent.ACTION_MOVE&&first>=0&&second>=0){
   double dx=event.getX(second)-event.getX(first),dy=event.getY(second)-event.getY(first);
   double span=Math.hypot(dx,dy);
   if(span>=1){
    double angle=Math.atan2(dy,dx);
    double turn=Math.atan2(Math.sin(angle-twistAngle),Math.cos(angle-twistAngle));
    float x=(event.getX(first)+event.getX(second))/2,y=(event.getY(first)+event.getY(second))/2;
    float deltaX=x-gestureMidX,deltaY=y-gestureMidY;
    double scaleDelta=Math.log(span/twistSpan);
    if(!twistStarted){
     float slop=android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop();
     double rotation=manualRotationEnabled&&!compassRotationEnabled?Math.abs(turn):0;
     if(Math.hypot(deltaX,deltaY)<slop&&rotation<.025&&Math.abs(scaleDelta)<.08)return true;
     twistStarted=true;
    }
    if(manualRotationEnabled&&!compassRotationEnabled){
     targetTwistBearing=twistBearing-Math.toDegrees(turn);
     double delta=targetTwistBearing-bearing;
     delta-=360*Math.floor((delta+180)/360);
     // Smooth small changes while keeping the map within 1.25° of the fingers.
     applyTwistAngle(bearing+delta-MapMath.clamp(delta*.35,-1.25,1.25));
    }
    if(pinchZoomEnabled){
     twistScaled|=Math.abs(scaleDelta)>.001;
     zoom=MapMath.clamp(twistZoom+scaleDelta/Math.log(2),0,23);
    }
    lastTwistX=x;lastTwistY=y;
    placeTwistAnchor();
   }
  }else if(action==MotionEvent.ACTION_POINTER_UP){
   int lifted=event.getPointerId(event.getActionIndex());
   if(lifted==twistFirst||lifted==twistSecond){twistFirst=-1;twistSecond=-1;}
  }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
   finishTwistAngle();
   twisting=false;
   if(action==MotionEvent.ACTION_UP&&twistScaled&&snapZoom){
    snapZoomAtCenter();
   }
   touchInProgress=false;
   applyBearing();
   settle();
  }
  return true;
 }

 private void applyTwistAngle(double degrees){
  manualBearing=(float)(degrees-360*Math.floor(degrees/360));
  pendingBearing=bearing=manualBearing;
 }

 private void placeTwistAnchor(){
  if(twistScaled){
   cx=twistCenterX;
   cy=twistCenterY;
   changed();
   return;
  }
  syncProjection();
  transformPoint(lastTwistX,lastTwistY,inverseProjection);
  cx=MapMath.wrap(anchorX-(transformedPoint[0]-getWidth()/2.0)/world());
  cy=MapMath.clamp(anchorY-(transformedPoint[1]-getHeight()/2.0)/world(),0,1);
  changed();
 }

 private void finishTwistAngle(){
  if(twisting&&twistStarted&&manualRotationEnabled&&!compassRotationEnabled){
   applyTwistAngle(targetTwistBearing);
   placeTwistAnchor();
  }
 }

 private boolean handlePitchSwipe(MotionEvent event,int action){
  if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
   threeFingerGesture=false;
   touchInProgress=false;
   applyBearing();
   settle();
  }else if(action==MotionEvent.ACTION_POINTER_UP||action==MotionEvent.ACTION_POINTER_DOWN){
   pitchSwipeTracking=false;
  }else if(action==MotionEvent.ACTION_MOVE&&event.getPointerCount()==3&&pitchSwipeTracking&&pitchEnabled){
   float vertical=0, min=Float.POSITIVE_INFINITY,max=Float.NEGATIVE_INFINITY,horizontal=0;
   for(int i=0;i<3;i++){
    float dy=event.getY(i)-pitchStartY[i];
    vertical+=dy/3;
    min=Math.min(min,dy);
    max=Math.max(max,dy);
    horizontal=Math.max(horizontal,Math.abs(event.getX(i)-pitchStartX[i]));
   }
   if(!pitchSwipeStarted){
    float slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
    boolean together=vertical>0?min>0:max<0;
    if(!together||Math.abs(vertical)<slop||horizontal>Math.abs(vertical)*.67f)return true;
    pitchSwipeStarted=true;
   }
   pitch=manualPitch=(float)MapMath.clamp(gesturePitch+vertical*80/Math.max(1,getHeight()),0,50);
   invalidate();
  }
  return true;
 }

 private long tapTime=-1;
 private float tapX,tapY;
 private final Runnable confirmMapTap=()->{
  if(tapTime<0)return;
  tapTime=-1;
  if(!disposed&&!paused&&!inputLocked)pickMapPoint(tapX,tapY);
 };

 private void cancelPendingTap(){
  tapTime=-1;
  removeCallbacks(confirmMapTap);
 }

 private void mapTap(float x,float y,long time){
  performClick();
  if(draft!=null){
   addDrawingPoint(MapMath.lon(cx+(x-getWidth()/2.0)/world()),MapMath.lat(cy+(y-getHeight()/2.0)/world()));
   return;
  }
  if(!zoomShortcuts){pickMapPoint(x,y);return;}
  int timeout=ViewConfiguration.getDoubleTapTimeout();
  if(tapTime>=0&&time>=tapTime&&time-tapTime<=timeout){
   int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
   boolean same=Math.hypot(x-tapX,y-tapY)<=slop;
   cancelPendingTap();
   zoomAtCenter(same?1:-1);
   return;
  }
  if(tapTime>=0)confirmMapTap.run();
  tapX=x;tapY=y;tapTime=time;
  removeCallbacks(confirmMapTap);
  postDelayed(confirmMapTap,timeout);
 }

 double distanceFromCenter(KmlProject.Feature feature){
  double distance=Double.POSITIVE_INFINITY;
  for(KmlProject.Geometry geometry:feature.shapes)
   distance=Math.min(distance,MapHitTest.distance(geometry.type,displayedRings(geometry),cx,cy,1,0,0,0,0));
  return Double.isInfinite(distance)?Double.NaN:distance;
 }

 private void pickMapPoint(float x,float y){
  if(centerLine!=null)return;
  float density=getResources().getDisplayMetrics().density;
  if(Math.hypot(x-getWidth()/2f,y-getHeight()/2f)<=CENTER_TOUCH_RADIUS_DP*density){
   listener.centerTapped();
   return;
  }
  syncProjection();
  float[] unprojected={x,y};
  inverseProjection.mapPoints(unprojected);
  double radius=32*density,best=radius;
  int bestPriority=-1;
  KmlProject.Feature picked=null;
  for(KmlProject.Feature feature:features)for(KmlProject.Geometry geometry:feature.shapes){
   double distance=MapHitTest.distance(geometry.type,displayedRings(geometry),cx,cy,world(),getWidth(),getHeight(),unprojected[0],unprojected[1]);
   int priority="Point".equals(geometry.type)?2:("LineString".equals(geometry.type)?1:0);
   if(distance<=radius&&(priority>bestPriority||(priority==bestPriority&&distance<=best))){
    best=distance;bestPriority=priority;picked=feature;
   }
  }
  if(picked!=null)listener.pickedOnMap(picked);
 }

 private boolean handleMapTouch(MotionEvent event){
  if(inputLocked)return true;
  int action=event.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN)longConsumed=false;
  contextGesture.onTouchEvent(event);
  scale.onTouchEvent(event);
  float x=event.getX(),y=event.getY();
  switch(action){
   case MotionEvent.ACTION_DOWN:downX=lastX=x;downY=lastY=y;moved=false;return true;
   case MotionEvent.ACTION_POINTER_DOWN:cancelPendingTap();moved=true;return true;
   case MotionEvent.ACTION_POINTER_UP:
    int remain=event.getActionIndex()==0?1:0;lastX=event.getX(remain);lastY=event.getY(remain);return true;
   case MotionEvent.ACTION_MOVE:
    if(longConsumed)return true;
    if(event.getPointerCount()==1&&!scale.isInProgress()){
     cx=MapMath.wrap(cx-(x-lastX)/world());cy=MapMath.clamp(cy-(y-lastY)/world(),0,1);
     if(Math.abs(x-downX)+Math.abs(y-downY)>8){cancelPendingTap();moved=true;}
     changed();
    }
    lastX=x;lastY=y;return true;
   case MotionEvent.ACTION_UP:
    if(longConsumed){settle();return true;}
    if(moved){
     cx=MapMath.wrap(cx-(x-lastX)/world());cy=MapMath.clamp(cy-(y-lastY)/world(),0,1);changed();
    }else mapTap(x,y,event.getEventTime());
    settle();return true;
   case MotionEvent.ACTION_CANCEL:cancelPendingTap();settle();return true;
  }
  return true;
 }
 public boolean performClick(){super.performClick();return true;}
 public double[] bounds(){double halfX=visibleWidth()/2.0/world(),halfY=visibleHeight()/2.0/world();return new double[]{halfX>=.5?-180:MapMath.lon(cx-halfX),MapMath.lat(Math.min(1,cy+halfY)),halfX>=.5?180:MapMath.lon(cx+halfX),MapMath.lat(Math.max(0,cy-halfY))};}
 void retryTiles(){
  OnlineTiles[] base=online;
  if(base!=null)for(OnlineTiles reader:base)reader.retryDns();
  RasterLayer[] layers=compositionLayers;
  if(layers!=null)for(RasterLayer layer:layers)if(layer.online!=null)
   for(OnlineTiles reader:layer.online)reader.retryDns();
  missing.clear();
  tileRetries.evictAll();
  invalidate();
 }
 public void suspend(boolean value){
  paused=value;
  if(value){
   cancelPendingTap();
   mainHandler.removeCallbacks(retryVisibleTiles);
   if(activeTile!=null)activeTile.cancel();
  }else{
   missing.clear();
   tileRetries.evictAll();
   invalidate();
  }
 }
 public void close(){if(disposed)return;disposed=true;cancelPendingTap();queuedDownloads.clear();mainHandler.removeCallbacks(retryVisibleTiles);lastFrameTiles=Collections.emptyMap();if(activeTile!=null)activeTile.cancel();RasterLayer[] stack=compositionLayers;if(stack!=null)for(RasterLayer layer:stack)layer.cancel();OnlineTiles[] sources=online;if(sources!=null)for(OnlineTiles source:sources)source.cancel();worker.execute(new Runnable(){public void run(){if(compositionLayers!=null)for(RasterLayer layer:compositionLayers)layer.close();if(tiles!=null)tiles.close();if(online!=null)for(OnlineTiles source:online)source.close();}});worker.shutdown();cache.evictAll();for(Bitmap bitmap:symbolBitmaps.values())bitmap.recycle();symbolBitmaps.clear();symbolImages.clear();}
}
