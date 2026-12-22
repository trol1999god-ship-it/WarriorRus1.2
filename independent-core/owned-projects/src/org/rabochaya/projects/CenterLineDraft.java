package org.rabochaya.projects;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Map editor for points fixed explicitly at the reticle. */
final class CenterLineDraft extends LinearLayout {
 interface Elevation { double at(double lon,double lat); }
 private static final int LIMIT=2000;
 private final ArrayList<double[]> points=new ArrayList<>();
 private final ArrayList<CenterMark.Waypoint> waypoints=new ArrayList<>();
 private final boolean pointSet;
 private final Drawable waypointIcon;
 private final Activity activity;
 private final LocalMapView map;
 final CenterMark mark;
 private final Elevation elevation;
 private final TextView summary;
 private final Button add,remove;
 private final ImageButton save;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final float density;
 private final int distanceMode,bearingMode,slopeMode;
 private boolean saving;
 private double distance;
 private double sampleLon=Double.NaN,sampleLat=Double.NaN,sampleHeight;

 CenterLineDraft(Activity activity,LocalMapView map,CenterMark mark,double[] positions,
                 ArrayList<Bundle> savedWaypoints,Elevation elevation,Runnable addWaypoint,Runnable confirm){
  super(activity);
  this.activity=activity;
  this.map=map;
  this.mark=mark;
  this.elevation=elevation;
  pointSet=mark.kind==CenterMark.Kind.SET;
  waypointIcon=pointSet?MapHud.controlIcon(activity,"center_pin"):null;
  density=getResources().getDisplayMetrics().density;
  distanceMode=DisplayUnits.distanceMode(activity);
  bearingMode=DisplayUnits.bearingMode(activity);
  slopeMode=DisplayUnits.slopeMode(activity);
  setOrientation(VERTICAL);
  setBackgroundColor(MultiCam.PANEL);
  LinearLayout header=new LinearLayout(activity);
  header.setGravity(Gravity.CENTER_VERTICAL);
  header.setBackground(MultiCam.header(activity));
  addView(header,new LayoutParams(-1,dp(34)));
  boolean route=mark.kind==CenterMark.Kind.ROUTE;
  TextView title=label(route||pointSet?"Управление метками · "+mark.name:mark.name,12);
  title.setTypeface(WorkspaceUi.font(activity),Typeface.ITALIC);
  title.setTextColor(MultiCam.INK);
  title.setGravity(Gravity.CENTER_VERTICAL);
  title.setPadding(dp(8),0,dp(8),0);
  android.graphics.drawable.Drawable icon=MapHud.controlIcon(activity,mark.kind.icon);
  icon.setBounds(0,0,dp(16),dp(16));
  title.setCompoundDrawables(icon,null,null,null);
  title.setCompoundDrawablePadding(dp(6));
  header.addView(title,new LayoutParams(0,-1,1));
  save=new ImageButton(activity);
  save.setImageDrawable(MapHud.controlIcon(activity,"apply"));
  save.setBackgroundResource(android.R.drawable.list_selector_background);
  save.setPadding(dp(10),dp(8),dp(10),dp(8));
  save.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
  save.setContentDescription("Сохранить и закрыть");
  save.setOnClickListener(v->confirm.run());
  if(mark.kind==CenterMark.Kind.SLOPE){
   TextView profile=label("Профиль высот",13);
   profile.setTextColor(MultiCam.GOLD);
   profile.setGravity(Gravity.CENTER);
   profile.setPadding(dp(6),0,dp(6),0);
   profile.setOnClickListener(v->{
    ArrayList<double[]> line=geometry();
    double[] view=map.viewport();
    double[] end={MapMath.lon(view[0]),MapMath.lat(view[1])};
    if(line.isEmpty()||length(line.get(line.size()-1),end)>.01)line.add(end);
    ((LocalMapActivity)activity).slopeProfile(line);
   });
   header.addView(profile,new LayoutParams(-2,-1));
  }
  header.addView(save,new LayoutParams(dp(48),-1));
  summary=label("",11);
  summary.setGravity(Gravity.CENTER);
  addView(summary,new LayoutParams(-1,dp(26)));
  LinearLayout commands=new LinearLayout(activity);
  commands.setPadding(dp(3),0,dp(3),dp(3));
  addView(commands,new LayoutParams(-1,-2));
  add=button(commands,route||pointSet?"ПУТЕВАЯ ТОЧКА":"ПОЗИЦИЯ",pointSet?addWaypoint:this::appendMapPosition);
  remove=button(commands,"УДАЛИТЬ",()->{
   if(pointSet)waypoints.remove(waypoints.size()-1);
   else{
    points.remove(points.size()-1);
    distance=0;
    for(int i=1;i<points.size();i++)distance+=length(points.get(i-1),points.get(i));
   }
   refresh();
  });
  for(int i=0;i<positions.length;i+=3)append(positions[i],positions[i+1],positions[i+2]);
  if(savedWaypoints!=null)for(Bundle waypoint:savedWaypoints)waypoints.add(CenterMark.Waypoint.restore(waypoint));
  refresh();
 }

 private void appendMapPosition(){
  double[] view=map.viewport();
  double lon=MapMath.lon(view[0]),lat=MapMath.lat(view[1]);
  append(lon,lat,height(lon,lat));
  refresh();
 }

 void addWaypoint(CenterMark.Waypoint waypoint){
  if(waypoints.size()>=LIMIT)return;
  waypoints.add(waypoint);
  refresh();
 }

 List<CenterMark.Waypoint> waypoints(){return new ArrayList<>(waypoints);}
 boolean emptySet(){return pointSet&&waypoints.isEmpty();}

 private double height(double lon,double lat){
  if(mark.kind!=CenterMark.Kind.SLOPE)return 0;
  if(sampleLon!=lon||sampleLat!=lat||Double.isNaN(sampleHeight)){
   sampleHeight=elevation.at(lon,lat);
   sampleLon=lon;sampleLat=lat;
  }
  return sampleHeight;
 }

 private void append(double lon,double lat,double height){
  double[] point={lon,lat,height};
  if(!points.isEmpty())distance+=length(points.get(points.size()-1),point);
  points.add(point);
 }

 private void refresh(){
  int count=pointSet?waypoints.size():points.size();
  summary.setText(count+" точ."+(pointSet?"":"    "+formatDistance(distance)));
  add.setEnabled(!saving&&count<LIMIT);
  remove.setEnabled(!saving&&count!=0);
  save.setEnabled(!saving&&(pointSet||count>=2));
  map.invalidate();
 }

 void setSaving(boolean value){
  saving=value;
  refresh();
 }

 double[] positions(){
  double[] result=new double[points.size()*3];
  for(int i=0;i<points.size();i++){
   System.arraycopy(points.get(i),0,result,i*3,3);
  }
  return result;
 }

 Bundle state(){
  Bundle data=mark.state();
  data.putDoubleArray("positions",positions());
  if(pointSet){
   ArrayList<Bundle> named=new ArrayList<>();
   for(CenterMark.Waypoint waypoint:waypoints)named.add(waypoint.state());
   data.putParcelableArrayList("waypoints",named);
  }
  return data;
 }

 ArrayList<double[]> geometry(){
  ArrayList<double[]> result=new ArrayList<>(points.size());
  for(double[] point:points)result.add(new double[]{point[0],point[1],Double.isNaN(point[2])?0:point[2]});
  return result;
 }

 void draw(Canvas canvas,double cx,double cy,double world,int width,int height){
  if(pointSet){
   int iconSize=dp(18);
   for(CenterMark.Waypoint waypoint:waypoints){
    double[] point=waypoint.position;
    int x=(int)Math.round(width/2.0+MapMath.delta(MapMath.x(point[0]),cx)*world);
    int y=(int)Math.round(height/2.0+(MapMath.y(point[1])-cy)*world);
    waypointIcon.setBounds(x-iconSize/2,y-iconSize,x-iconSize/2+iconSize,y);
    waypointIcon.draw(canvas);
    drawLabel(canvas,LocalMapView.shortName(waypoint.name),x,y-iconSize-dp(2));
   }
   return;
  }
  if(points.isEmpty())return;
  float x=0,y=0;
  double dx=0;
  for(int i=0;i<points.size();i++){
   paint.setColor(mark.kind.color);
   paint.setStrokeWidth(2.4f*density);
   double[] point=points.get(i);
   double wx=MapMath.x(point[0]);
   dx+=MapMath.delta(wx,cx+dx);
   float nextX=(float)(width/2.0+dx*world);
   float nextY=(float)(height/2.0+(MapMath.y(point[1])-cy)*world);
   if(i>0)canvas.drawLine(x,y,nextX,nextY,paint);
   canvas.drawCircle(nextX,nextY,3*density,paint);
   x=nextX;y=nextY;
  }
  float reticleX=(float)(width/2.0+Math.rint(dx)*world),reticleY=height/2f;
  if(Math.hypot(reticleX-x,reticleY-y)<2*density)return;
  paint.setColor(0xff171b15);
  paint.setStrokeWidth(1.7f*density);
  canvas.drawLine(x,y,reticleX,reticleY,paint);
  double[] last=points.get(points.size()-1);
  double lat=MapMath.lat(cy),lon=MapMath.lon(cx);
  double metres=DemProfile.metres(last[0],last[1],lon,lat);
  if(mark.kind==CenterMark.Kind.SLOPE){
   double rise=height(lon,lat)-last[2];
   drawLabel(canvas,formatDistance(metres),reticleX+16*density,reticleY-34*density);
   drawLabel(canvas,Double.isNaN(rise)?"—":(rise>=0?"+":"")+DisplayUnits.elevation(rise,distanceMode),
     reticleX+16*density,reticleY-21*density);
   drawLabel(canvas,Double.isNaN(rise)?"—":DisplayUnits.slope(metres,rise,slopeMode),
     reticleX+16*density,reticleY-8*density);
   return;
  }
  String azimuth=CenterMark.bearing(last,lon,lat,bearingMode);
  drawLabel(canvas,formatDistance(metres),(x+reticleX)/2,(y+reticleY)/2-5*density);
  drawLabel(canvas,azimuth,reticleX+14*density,reticleY-8*density);
  if(mark.kind==CenterMark.Kind.MEASURE&&Math.abs(reticleX-x)>25*density&&Math.abs(reticleY-y)>25*density){
   paint.setStrokeWidth(density);
   canvas.drawLine(x,y,reticleX,y,paint);
   canvas.drawLine(reticleX,y,reticleX,reticleY,paint);
   drawLabel(canvas,formatDistance(DemProfile.metres(last[0],last[1],lon,last[1])),
     (x+reticleX)/2,y+14*density);
   drawLabel(canvas,formatDistance(DemProfile.metres(lon,last[1],lon,lat)),
     reticleX+26*density,(y+reticleY)/2);
  }
 }

 private void drawLabel(Canvas canvas,String text,float x,float y){
  paint.setTypeface(WorkspaceUi.font(activity));
  paint.setTextSize(12*density);
  paint.setTextAlign(Paint.Align.CENTER);
  paint.setColor(MultiCam.INK);
  paint.setStyle(Paint.Style.STROKE);
  paint.setStrokeWidth(2*density);
  canvas.drawText(text,x,y,paint);
  paint.setStyle(Paint.Style.FILL);
  paint.setColor(0xff171b15);
  canvas.drawText(text,x,y,paint);
 }

 private static double length(double[] first,double[] second){
  return DemProfile.metres(first[0],first[1],second[0],second[1]);
 }

 private String formatDistance(double metres){
  if(distanceMode!=0)return DisplayUnits.distance(metres,distanceMode);
  if(metres>=1000)return String.format(Locale.forLanguageTag("ru"),"%.2f км",metres/1000);
  return String.format(Locale.forLanguageTag("ru"),metres<100?"%.1f м":"%.0f м",metres);
 }

 private TextView label(String caption,int size){
  TextView view=new TextView(activity);
  view.setText(caption);
  view.setTextSize(size);
  view.setTypeface(WorkspaceUi.font(activity));
  view.setTextColor(MultiCam.INK);
  return view;
 }

 private Button button(LinearLayout row,String caption,Runnable action){
  Button button=WorkspaceUi.button(activity,caption,action);
  button.setTextColor(MultiCam.INK);
  button.setTextSize(11);
  button.setBackground(WorkspaceUi.panel(activity,MultiCam.TILE,MultiCam.LINE,9));
  LayoutParams layout=new LayoutParams(0,dp(40),1);
  layout.setMargins(dp(2),0,dp(2),0);
  row.addView(button,layout);
  return button;
 }

 private int dp(int value){return WorkspaceUi.dp(activity,value);}
}
