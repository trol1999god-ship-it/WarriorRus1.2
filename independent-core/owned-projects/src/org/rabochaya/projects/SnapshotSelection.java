package org.rabochaya.projects;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Resizable crop drawn over the map during snapshot setup. */
final class SnapshotSelection extends View {
 private final RectF area=new RectF(.13f,.19f,.87f,.77f);
 private final RectF original=new RectF();
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final float handle;
 private float startX,startY;
 private int horizontal,vertical;
 private boolean moving,dragging;

 SnapshotSelection(Context context,RectF previous){
  super(context);
  if(previous!=null)area.set(previous);
  handle=20*getResources().getDisplayMetrics().density;
  setContentDescription("Рамка области снимка");
 }

 RectF fraction(){return new RectF(area);}

 @Override protected void onDraw(Canvas canvas){
  float l=area.left*getWidth(),r=area.right*getWidth();
  float t=area.top*getHeight(),b=area.bottom*getHeight();
  paint.setColor(0x9860666a);
  paint.setStyle(Paint.Style.FILL);
  canvas.drawRect(0,0,getWidth(),t,paint);
  canvas.drawRect(0,b,getWidth(),getHeight(),paint);
  canvas.drawRect(0,t,l,b,paint);
  canvas.drawRect(r,t,getWidth(),b,paint);
  paint.setColor(0xfffafafa);
  paint.setStrokeWidth(handle/10);
  paint.setStyle(Paint.Style.STROKE);
  canvas.drawRect(l,t,r,b,paint);
  paint.setStyle(Paint.Style.FILL);
  float dot=handle/5;
  for(float x:new float[]{l,r})for(float y:new float[]{t,b})
   canvas.drawCircle(x,y,dot,paint);
 }

 @Override public boolean onTouchEvent(MotionEvent event){
  float x=event.getX()/getWidth(),y=event.getY()/getHeight();
  switch(event.getActionMasked()){
   case MotionEvent.ACTION_DOWN:
    startX=x;startY=y;
    original.set(area);
    boolean beside=y>=area.top-handle/getHeight()&&y<=area.bottom+handle/getHeight();
    boolean across=x>=area.left-handle/getWidth()&&x<=area.right+handle/getWidth();
    horizontal=beside?edge(x,area.left,area.right,handle/getWidth()):0;
    vertical=across?edge(y,area.top,area.bottom,handle/getHeight()):0;
    moving=horizontal==0&&vertical==0&&area.contains(x,y);
    dragging=moving||horizontal!=0||vertical!=0;
    return true;
   case MotionEvent.ACTION_MOVE:
    if(!dragging)return true;
    float dx=x-startX,dy=y-startY;
    if(moving){
     dx=clamp(dx,-original.left,1-original.right);
     dy=clamp(dy,-original.top,1-original.bottom);
     area.set(original);
     area.offset(dx,dy);
    }else{
     float minWidth=Math.min(.25f,handle/getWidth()),minHeight=Math.min(.25f,handle/getHeight());
     if(horizontal<0)area.left=clamp(original.left+dx,0,original.right-minWidth);
     if(horizontal>0)area.right=clamp(original.right+dx,original.left+minWidth,1);
     if(vertical<0)area.top=clamp(original.top+dy,0,original.bottom-minHeight);
     if(vertical>0)area.bottom=clamp(original.bottom+dy,original.top+minHeight,1);
    }
    invalidate();
    return true;
   case MotionEvent.ACTION_CANCEL:
    area.set(original);
    invalidate();
    return true;
   default:return true;
  }
 }

 private static int edge(float value,float begin,float end,float radius){
  float near=Math.abs(value-begin),far=Math.abs(value-end);
  return Math.min(near,far)>radius?0:near<=far?-1:1;
 }
 private static float clamp(float value,float lo,float hi){return Math.max(lo,Math.min(value,hi));}
}
