package org.rabochaya.projects;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

/** Map-only chrome and owned, density-independent pictograms. */
final class MapHud {
 static final int TOUCH_DP = 48;
 static final int INK = MultiCam.INK;
 static final int BAR = MultiCam.PAPER;
 static final int SURFACE = MultiCam.PANEL;
 private static final int EDGE = MultiCam.EDGE;
 private static final int ACCENT = MultiCam.GOLD;

 private MapHud() {}

 static GradientDrawable panel(Activity activity) {
  return WorkspaceUi.panel(activity, SURFACE, EDGE, 11);
 }

 static ImageButton button(Activity activity, String name, String label, Runnable action) {
  ImageButton button = new ImageButton(activity);
  button.setScaleType(ImageView.ScaleType.FIT_CENTER);
  button.setImageDrawable(controlIcon(activity,name));
  button.setContentDescription(label);
  button.setBackground(MultiCam.button(activity));
  int padding = WorkspaceUi.dp(activity, 10);
  button.setPadding(padding, padding, padding, padding);
  button.setOnClickListener(view -> action.run());
  button.setOnLongClickListener(view -> {
   Toast.makeText(activity, label, Toast.LENGTH_SHORT).show();
   return true;
  });
  return button;
 }

 static Drawable controlIcon(Activity activity,String name){
  Drawable art=MultiCam.icon(activity,name);
  if(art!=null)return art;
  int id=activity.getResources().getIdentifier("rk_hud_"+name,"drawable",activity.getPackageName());
  if(id!=0)return activity.getDrawable(id);
  return new Glyph(name);
 }

 static void insetButton(Activity activity, ImageButton button, int surfaceInset, int glyphInset) {
  button.setBackground(new InsetDrawable(button.getBackground(), WorkspaceUi.dp(activity, surfaceInset)));
  int padding = WorkspaceUi.dp(activity, glyphInset);
  button.setPadding(padding, padding, padding, padding);
 }

 private static final class Glyph extends Drawable {
  private final String name;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path path = new Path();

  Glyph(String name) {
   this.name = name;
   paint.setStrokeWidth(1.8f);
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeCap(Paint.Cap.ROUND);
   paint.setStrokeJoin(Paint.Join.ROUND);
  }

  @Override public void draw(Canvas canvas) {
   Rect bounds = getBounds();
   int save = canvas.save();
   canvas.translate(bounds.left, bounds.top);
   canvas.scale(bounds.width() / 24f, bounds.height() / 24f);
   paint.setColor(INK);
   switch (name) {
    case "menu":
     canvas.drawLine(4, 6, 20, 6, paint);
     canvas.drawLine(4, 12, 20, 12, paint);
     canvas.drawLine(4, 18, 20, 18, paint);
     break;
    case "maps":
     outline(canvas, 2, 6, 8, 3, 16, 6, 22, 3, 22, 18, 16, 21, 8, 18, 2, 21, 2, 6);
     paint.setColor(ACCENT);
     canvas.drawLine(8, 3, 8, 18, paint);
     canvas.drawLine(16, 6, 16, 21, paint);
     break;
    case "layers":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xff378fc8);
     outline(canvas,2,14,12,8,22,14,12,21,2,14);
     paint.setColor(0xff72c38b);
     outline(canvas,2,9,12,3,22,9,12,15,2,9);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "bookmark":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffceac59);
     outline(canvas,7,3,17,3,17,21,12,17,7,21,7,3);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "mark_color":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffe6edf2);
     canvas.drawOval(3,3,21,21,paint);
     paint.setColor(0xffd96f6c);
     canvas.drawCircle(9,8,2,paint);
     paint.setColor(0xffe2b54d);
     canvas.drawCircle(15,8,2,paint);
     paint.setColor(0xff69b68c);
     canvas.drawCircle(7,14,2,paint);
     paint.setColor(0xff539dc5);
     canvas.drawCircle(12,17,2,paint);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "mark_delete":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffcc6962);
     outline(canvas,6,7,18,7,16,21,8,21,6,7);
     canvas.drawRect(5,4,19,7,paint);
     canvas.drawRect(10,2,14,4,paint);
     paint.setStyle(Paint.Style.STROKE);
     paint.setColor(0xfff1a8a2);
     canvas.drawLine(10,10,10,18,paint);
     canvas.drawLine(14,10,14,18,paint);
     break;
    case "eye":
    case "eye_off":
     path.reset();
     path.moveTo(2,12);
     path.cubicTo(8,5,16,5,22,12);
     path.cubicTo(16,19,8,19,2,12);
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffe6f4ff);
     canvas.drawPath(path,paint);
     paint.setColor(0xff469bcd);
     canvas.drawCircle(12,12,4.2f,paint);
     paint.setColor(0xff154e76);
     canvas.drawCircle(12,12,2.1f,paint);
     paint.setStyle(Paint.Style.STROKE);
     if("eye_off".equals(name)){
      paint.setColor(0xffd66a54);
      canvas.drawLine(4,20,20,4,paint);
     }
     break;
    case "opacity":
     path.reset();
     path.moveTo(12,2);
     path.cubicTo(15,7,20,12,20,16);
     path.cubicTo(20,25,4,25,4,16);
     path.cubicTo(4,12,9,7,12,2);
     path.close();
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xff1788d0);
     canvas.drawPath(path,paint);
     paint.setStyle(Paint.Style.STROKE);
     paint.setColor(0xff91d5f8);
     canvas.drawArc(7,11,15,20,90,100,false,paint);
     break;
    case "layer_handle":
     for(int y=6;y<=18;y+=6){
      paint.setColor(0xff838e90);
      canvas.drawLine(5,y+0.8f,19,y+0.8f,paint);
      paint.setColor(0xffe2eaf0);
      canvas.drawLine(5,y,19,y,paint);
     }
     break;
    case "apply":
     paint.setColor(0xff5d9b40);
     outline(canvas,4,12,10,18,21,6);
     break;
    case "sort_name":
    case "sort_name_down":
     paint.setColor(0xffe6edf2);
     outline(canvas,2,17,7,6,12,17);
     canvas.drawLine(4,13,10,13,paint);
     paint.setColor(0xff73b788);
     canvas.drawLine(18,6,18,18,paint);
     if("sort_name_down".equals(name))outline(canvas,15,15,18,18,21,15);
     else outline(canvas,15,9,18,6,21,9);
     break;
    case "close":
     paint.setColor(0xffb4584a);
     canvas.drawLine(6,6,18,18,paint);
     canvas.drawLine(6,18,18,6,paint);
     break;
    case "marks_list":
    case "clear_marks":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffedf4f6);
     canvas.drawRoundRect(3,3,21,21,2,2,paint);
     paint.setColor(0xff679ab9);
     for(int y=7;y<=17;y+=5){
      canvas.drawCircle(7,y,1.1f,paint);
      canvas.drawRect(10,y-.6f,18,y+.6f,paint);
     }
     paint.setStyle(Paint.Style.STROKE);
     if("clear_marks".equals(name)){
      paint.setColor(0xffc86755);
      canvas.drawLine(14,14,21,21,paint);
      canvas.drawLine(14,21,21,14,paint);
     }
     break;
    case "waypoint_style_location":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xff141713);
     canvas.drawCircle(12,12,8,paint);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "waypoint_style_C":
    case "waypoint_style_L":
    case "waypoint_style_R":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffedf4f6);
     canvas.drawRoundRect(3,3,21,21,2,2,paint);
     paint.setColor(0xff679ab9);
     canvas.drawRect(5,6,19,8,paint);
     canvas.drawRect(5,11,19,13,paint);
     int start="waypoint_style_L".equals(name)?5:"waypoint_style_R".equals(name)?12:8;
     canvas.drawRect(start,16,start+7,18,paint);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "marks_confirm":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffeef2f5);
     for(int tooth=0;tooth<8;tooth++){
      canvas.drawRect(10,2,14,9,paint);
      canvas.rotate(45,12,12);
     }
     canvas.drawCircle(12,12,8,paint);
     paint.setColor(0xff588aaa);
     canvas.drawCircle(12,12,4.7f,paint);
     paint.setStyle(Paint.Style.STROKE);
     paint.setColor(0xffdca45e);
     canvas.drawLine(8,17,17,7,paint);
     break;
    case "mark_edit":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffe6a655);
     outline(canvas,4,16,15,4,20,9,9,21,4,16);
     paint.setColor(0xfff7dfb0);
     outline(canvas,4,16,9,21,2.5f,22,4,16);
     paint.setColor(0xff955650);
     outline(canvas,15,4,18,1,23,6,20,9,15,4);
     break;
    case "mark_center":
    case "layer_details":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffe9eef0);
     outline(canvas,6,3,14,3,19,8,19,21,6,21,6,3);
     paint.setStyle(Paint.Style.STROKE);
     paint.setColor(0xff82aec8);
     outline(canvas,14,3,14,8,19,8);
     canvas.drawLine(9,12,16,12,paint);
     canvas.drawLine(9,16,16,16,paint);
     if("mark_center".equals(name)){
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(0xff84bb8d);
      canvas.drawCircle(18,18,3.8f,paint);
      paint.setStyle(Paint.Style.STROKE);
     }
     break;
    case "layer_move_first":
    case "layer_move_up":
    case "layer_move_down":
    case "layer_move_last":
     if("layer_move_down".equals(name)||"layer_move_last".equals(name))canvas.rotate(180,12,12);
     paint.setColor(0xff73b788);
     paint.setStyle(Paint.Style.FILL);
     outline(canvas,12,4,20,12,15,12,15,20,9,20,9,12,4,12,12,4);
     paint.setStyle(Paint.Style.STROKE);
     if("layer_move_first".equals(name)||"layer_move_last".equals(name))canvas.drawLine(5,2,19,2,paint);
     break;
    case "layer_info":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xff4a9bcc);
     canvas.drawCircle(12,12,8,paint);
     paint.setColor(0xffedf1e8);
     canvas.drawCircle(12,8,1,paint);
     paint.setStyle(Paint.Style.STROKE);
     canvas.drawLine(12,11,12,16,paint);
     break;
    case "mark_line":
     paint.setColor(0xffdabd61);
     outline(canvas,3,18,8,7,15,14,21,5);
     break;
    case "mark_area":
     paint.setColor(0xffdabd61);
     outline(canvas,3,18,8,7,15,14,21,5,3,18);
     break;
    case "mark_path":
     paint.setColor(0xff92bd64);
     outline(canvas,3,14,8,14,11,4,14,20,17,11,21,11);
     break;
    case "mark_create_area":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xff60b18d);
     outline(canvas,4,16,8,4,17,5,22,17,13,22,4,16);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "mark_circle":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xff3f98ca);
     canvas.drawCircle(12,12,9,paint);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "mark_text":
     paint.setColor(0xffedf1e8);
     outline(canvas,4,21,12,3,20,21);
     canvas.drawLine(7,15,17,15,paint);
     break;
    case "mark_set":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffe6ad58);
     canvas.drawRoundRect(2,7,20,20,2,2,paint);
     canvas.drawRoundRect(2,5,11,11,1,1,paint);
     paint.setColor(0xfff6d884);
     canvas.drawRoundRect(2,10,20,20,2,2,paint);
     paint.setColor(0xffd5646d);
     canvas.drawCircle(17,14,5,paint);
     paint.setColor(0xfff9ddd2);
     canvas.drawCircle(17,14,1.8f,paint);
     break;
    case "center_target":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffe9eef2);
     canvas.drawCircle(12,12,10,paint);
     paint.setColor(0xff7c9aab);
     canvas.drawCircle(12,12,7,paint);
     paint.setColor(0xffd65453);
     canvas.drawCircle(12,12,5,paint);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "center_new_mark":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffdf666e);
     outline(canvas,4,9,16,9,10,22,4,9);
     canvas.drawCircle(10,9,7,paint);
     paint.setColor(0xff55474a);
     canvas.drawCircle(10,9,3,paint);
     paint.setColor(0xffe7eddf);
     canvas.drawCircle(17,17,5,paint);
     paint.setStyle(Paint.Style.STROKE);
     paint.setColor(0xff5d9b40);
     canvas.drawLine(14.5f,17,19.5f,17,paint);
     canvas.drawLine(17,14.5f,17,19.5f,paint);
     break;
    case "center_pin":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffdf666e);
     outline(canvas,4,9,20,9,12,23,4,9);
     canvas.drawCircle(12,9,8,paint);
     paint.setColor(0xff55474a);
     canvas.drawCircle(12,9,3.3f,paint);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "center_camera":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffe6edf2);
     canvas.drawRoundRect(2,7,22,20,2,2,paint);
     canvas.drawRoundRect(7,4,16,10,2,2,paint);
     paint.setColor(0xff4b769a);
     canvas.drawCircle(12,13,5,paint);
     paint.setColor(0xff173554);
     canvas.drawCircle(12,13,3,paint);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "center_audio":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xff549cc7);
     outline(canvas,3,9,7,9,13,4,13,20,7,15,3,15,3,9);
     paint.setStyle(Paint.Style.STROKE);
     paint.setColor(0xffe6c46c);
     canvas.drawArc(9,6,20,18,-65,130,false,paint);
     break;
    case "center_info":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xff3a86ba);
     canvas.drawCircle(12,12,9,paint);
     paint.setColor(MultiCam.INK);
     canvas.drawCircle(12,7,1.3f,paint);
     canvas.drawRoundRect(10.8f,10,13.2f,17.8f,1,1,paint);
     paint.setStyle(Paint.Style.STROKE);
     break;
    case "clipboard":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffa8bac2);
     canvas.drawRoundRect(4,4,20,23,1.5f,1.5f,paint);
     paint.setColor(0xffe6edf2);
     canvas.drawRect(5.5f,6,18.5f,21.5f,paint);
     paint.setColor(0xffd5aa51);
     canvas.drawRoundRect(8,2,16,6.5f,1,1,paint);
     paint.setStyle(Paint.Style.STROKE);
     paint.setColor(0xff5e8093);
     for(int y=10;y<=18;y+=4)canvas.drawLine(8,y,16,y,paint);
     break;
    case "center_open_with":
    case "center_copy":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffe6edf2);
     outline(canvas,5,2,14,2,19,7,19,22,5,22,5,2);
     paint.setStyle(Paint.Style.STROKE);
     paint.setColor(0xff5e8093);
     for(int y=9;y<=17;y+=4)canvas.drawLine(8,y,15,y,paint);
     if("center_open_with".equals(name)){
      paint.setColor(0xff79ad69);
      outline(canvas,14,16,22,16,18,12);
      canvas.drawLine(22,16,18,20,paint);
     }
     break;
    case "center_tools":
     paint.setColor(0xffe1e7db);
     canvas.drawCircle(10,13,6,paint);
     for(int i=0;i<8;i++){
      canvas.drawLine(10,4,10,7,paint);
      canvas.rotate(45,10,13);
     }
     paint.setColor(0xffdcb867);
     paint.setStrokeWidth(3.5f);
     canvas.drawLine(11,14,20,5,paint);
     paint.setStrokeWidth(1.8f);
     break;
    case "center_search":
     paint.setColor(0xffaac6d2);
     canvas.drawCircle(10,10,5.5f,paint);
     canvas.drawLine(14,14,21,21,paint);
     break;
    case "center_measure":
     canvas.rotate(-32,12,12);
     paint.setColor(0xffddb45b);
     paint.setStyle(Paint.Style.FILL);
     canvas.drawRect(2,8,22,16,paint);
     paint.setStyle(Paint.Style.STROKE);
     paint.setColor(0xff70542c);
     for(int i=6;i<22;i+=4)canvas.drawLine(i,8,i,11,paint);
     break;
    case "center_slope":
     paint.setStyle(Paint.Style.FILL);
     paint.setColor(0xffe6edf2);
     canvas.drawRoundRect(3,3,21,21,2,2,paint);
     paint.setStyle(Paint.Style.STROKE);
     paint.setColor(0xff4b8279);
     outline(canvas,6,16,10,11,14,14,18,8);
     break;
    case "marks":
     path.reset();
     path.moveTo(12, 22);
     path.cubicTo(9, 18, 5, 14, 5, 9);
     path.cubicTo(5, 0, 19, 0, 19, 9);
     path.cubicTo(19, 14, 15, 18, 12, 22);
     path.close();
     canvas.drawPath(path, paint);
     paint.setColor(ACCENT);
     canvas.drawCircle(12, 9, 2.4f, paint);
     break;
    case "files":
     outline(canvas, 2, 20, 2, 5, 9, 5, 11, 8, 22, 8, 22, 20, 2, 20);
     paint.setColor(ACCENT);
     canvas.drawLine(4, 11, 20, 11, paint);
     break;
    case "compass":
     canvas.drawCircle(12, 12, 9.5f, paint);
     paint.setColor(ACCENT);
     outline(canvas, 16, 7, 13, 14, 8, 17, 11, 10, 16, 7);
     break;
    case "collapse":
     outline(canvas, 6, 15, 12, 9, 18, 15);
     break;
    case "expand":
     outline(canvas, 9, 6, 15, 12, 9, 18);
     break;
    case "plus":
     canvas.drawLine(12, 5, 12, 19, paint);
     canvas.drawLine(5, 12, 19, 12, paint);
     break;
    case "minus":
     canvas.drawLine(5, 12, 19, 12, paint);
     break;
    default:
     throw new IllegalArgumentException("Unknown map control: " + name);
   }
   canvas.restoreToCount(save);
  }

  private void outline(Canvas canvas, float... points) {
   path.reset();
   path.moveTo(points[0], points[1]);
   for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
   canvas.drawPath(path, paint);
  }

  @Override public int getIntrinsicWidth() { return 24; }
  @Override public int getIntrinsicHeight() { return 24; }
  @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
  @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); }
  @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
 }
}
