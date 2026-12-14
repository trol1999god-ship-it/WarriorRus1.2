package org.rabochaya.projects;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;

/** Points fixed explicitly at the reticle, with a live preview to the next position. */
final class CenterMeasurement extends LinearLayout {
 private static final int LIMIT=2000;
 private final ArrayList<double[]> points=new ArrayList<>();
 private final Activity activity;
 private final LocalMapView map;
 private final TextView summary;
 private final Button add,remove;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final float density;
 private final int distanceMode,bearingMode;
 private double distance;

 CenterMeasurement(Activity activity,LocalMapView map,double[] positions){
  super(activity);
  this.activity=activity;
  this.map=map;
  density=getResources().getDisplayMetrics().density;
  distanceMode=DisplayUnits.distanceMode(activity);
  bearingMode=DisplayUnits.bearingMode(activity);
  setOrientation(VERTICAL);
  setBackgroundColor(0xff232e1e);
  TextView title=label("Измерение 1",12);
  title.setTypeface(WorkspaceUi.font(activity),Typeface.ITALIC);
  title.setTextColor(0xff263020);
  title.setBackgroundColor(0xffcacaca);
  title.setGravity(Gravity.CENTER_VERTICAL);
  title.setPadding(dp(8),0,dp(8),0);
  addView(title,new LayoutParams(-1,dp(26)));
  summary=label("",11);
  summary.setGravity(Gravity.CENTER);
  addView(summary,new LayoutParams(-1,dp(26)));
  LinearLayout commands=new LinearLayout(activity);
  commands.setPadding(dp(3),0,dp(3),dp(3));
  addView(commands,new LayoutParams(-1,-2));
  add=button(commands,"ПОЗИЦИЯ",()->{
   double[] view=map.viewport();
   append(MapMath.lon(view[0]),MapMath.lat(view[1]));
   refresh();
  });
  remove=button(commands,"УДАЛИТЬ",()->{
   points.remove(points.size()-1);
   distance=0;
   for(int i=1;i<points.size();i++)distance+=length(points.get(i-1),points.get(i));
   refresh();
  });
  for(int i=0;i<positions.length;i+=2)append(positions[i],positions[i+1]);
  refresh();
 }

 private void append(double lon,double lat){
  double[] point={lon,lat};
  if(!points.isEmpty())distance+=length(points.get(points.size()-1),point);
  points.add(point);
 }

 private void refresh(){
  summary.setText(points.size()+" точ.    "+formatDistance(distance));
  add.setEnabled(points.size()<LIMIT);
  remove.setEnabled(!points.isEmpty());
  map.invalidate();
 }

 double[] positions(){
  double[] result=new double[points.size()*2];
  for(int i=0;i<points.size();i++){
   result[i*2]=points.get(i)[0];
   result[i*2+1]=points.get(i)[1];
  }
  return result;
 }

 void draw(Canvas canvas,double cx,double cy,double world,int width,int height){
  if(points.isEmpty())return;
  paint.setColor(0xff171b15);
  paint.setStrokeWidth(1.7f*density);
  float x=0,y=0;
  double dx=0;
  for(int i=0;i<points.size();i++){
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
  canvas.drawLine(x,y,reticleX,reticleY,paint);
  double[] last=points.get(points.size()-1);
  double lat=MapMath.lat(cy),lon=MapMath.lon(cx);
  double from=Math.toRadians(last[1]),to=Math.toRadians(lat),delta=Math.toRadians(lon-last[0]);
  double bearing=Math.toDegrees(Math.atan2(Math.sin(delta)*Math.cos(to),
    Math.cos(from)*Math.sin(to)-Math.sin(from)*Math.cos(to)*Math.cos(delta)));
  String azimuth=bearingMode==0?String.format(Locale.US,"%.1f°",(bearing+360)%360)
    :DisplayUnits.bearing(bearing,bearingMode);
  drawLabel(canvas,formatDistance(length(last,new double[]{lon,lat})),(x+reticleX)/2,(y+reticleY)/2-5*density);
  drawLabel(canvas,azimuth,reticleX+14*density,reticleY-8*density);
 }

 private void drawLabel(Canvas canvas,String text,float x,float y){
  paint.setTypeface(WorkspaceUi.font(activity));
  paint.setTextSize(12*density);
  paint.setTextAlign(Paint.Align.CENTER);
  paint.setColor(0xffedf1e8);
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
  view.setTextColor(0xffedf1e8);
  return view;
 }

 private Button button(LinearLayout row,String caption,Runnable action){
  Button button=WorkspaceUi.button(activity,caption,action);
  button.setTextColor(0xffedf1e8);
  button.setTextSize(11);
  button.setBackground(WorkspaceUi.panel(activity,0xff3a482d,0xff48563d,2));
  LayoutParams layout=new LayoutParams(0,dp(40),1);
  layout.setMargins(dp(2),0,dp(2),0);
  row.addView(button,layout);
  return button;
 }

 private int dp(int value){return WorkspaceUi.dp(activity,value);}
}
