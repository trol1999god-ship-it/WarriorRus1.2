package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Draft line style in the map's object properties dialog. */
final class RouteStrokeField {
 private final Activity owner;
 private final LinearLayout fields;
 private final Sample preview;
 private final Sample gaps;
 private final int lineColor;
 private final String original;
 private RouteStroke selected;

 RouteStrokeField(Activity owner,LinearLayout form,KmlProject.Feature feature,int lineColor,Bundle state){
  this.owner=owner;
  this.lineColor=lineColor;
  RouteStroke saved=RouteStroke.read(ObjectExchange.data(feature.element));
  original=saved.serialized();
  selected=state==null?saved:RouteStroke.parse(state.getString("route_stroke",original));
  fields=new LinearLayout(owner);
  fields.setOrientation(LinearLayout.VERTICAL);
  TextView label=new TextView(owner);
  label.setText("Стиль");
  label.setTextSize(12);
  label.setTextColor(0xffebeee3);
  fields.addView(label);
  LinearLayout row=new LinearLayout(owner);
  fields.addView(row,new LinearLayout.LayoutParams(-1,dp(32)));
  preview=new Sample(false);
  preview.setContentDescription("Стиль линии");
  preview.setBackground(WorkspaceUi.panel(owner,0xff3a482d,0xff48563d,2));
  preview.setOnClickListener(v->chooseStyle());
  row.addView(preview,new LinearLayout.LayoutParams(0,-1,1));
  gaps=new Sample(true);
  gaps.setContentDescription("Цвет промежутков штриха");
  gaps.setBackground(WorkspaceUi.panel(owner,0xff3a482d,0xff48563d,2));
  gaps.setOnClickListener(v->chooseGapColor());
  LinearLayout.LayoutParams swatch=new LinearLayout.LayoutParams(dp(42),-1);
  swatch.leftMargin=dp(4);
  row.addView(gaps,swatch);
  fields.setVisibility((state==null?saved!=RouteStroke.SOLID:state.getBoolean("route_stroke_open"))?View.VISIBLE:View.GONE);
  form.addView(fields);
  refresh();
 }

 void chooseStyle(){
  fields.setVisibility(View.VISIBLE);
  ArrayAdapter<RouteStroke> samples=new ArrayAdapter<RouteStroke>(owner,android.R.layout.simple_list_item_1,RouteStroke.presets()){
   @Override public View getView(int position,View convertView,ViewGroup parent){
    Sample sample=convertView instanceof Sample?(Sample)convertView:new Sample(false);
    sample.setLayoutParams(new android.widget.AbsListView.LayoutParams(-1,dp(48)));
    sample.setContentDescription("Образец линии "+(position+1));
    sample.style=getItem(position);
    sample.invalidate();
    return sample;
   }
  };
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(owner,WorkspaceUi.recordedSettingsBuilder(owner)
    .setTitle("Стиль").setAdapter(samples,(d,index)->{selected=samples.getItem(index);refresh();})
    .setNegativeButton("Отмена",null));
  WorkspaceUi.showDialog(owner,dialog);
  dialog.getListView().setDivider(null);
  dialog.getListView().setPadding(dp(24),0,dp(24),0);
  Button cancel=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
  Drawable close=MapHud.controlIcon(owner,"close");
  close.setBounds(0,0,dp(16),dp(16));
  cancel.setCompoundDrawables(close,null,null,null);
  cancel.setCompoundDrawablePadding(dp(4));
  WorkspaceUi.fitRecordedDialogOnWideMap(owner,dialog);
 }

 private void chooseGapColor(){
  int color=selected.gapColor();
  new MarkColorDialog(owner,color==0?0x00ffffff:color,0x00ffffff).show(chosen->{
   selected=selected.withGapColor(chosen);
   refresh();
  },true);
 }

 private void refresh(){
  preview.style=selected;
  gaps.style=selected;
  preview.invalidate();
  gaps.invalidate();
  gaps.setVisibility(selected.hasGaps()?View.VISIBLE:View.GONE);
 }

 String change(){
  String value=selected.serialized();
  return value.equals(original)?null:value;
 }

 void saveDraft(Bundle state){
  state.putString("route_stroke",selected.serialized());
  state.putBoolean("route_stroke_open",fields.isShown());
 }

 private int dp(int value){return WorkspaceUi.dp(owner,value);}

 private final class Sample extends View {
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path path=new Path();
  private final boolean swatch;
  private RouteStroke style=RouteStroke.SOLID;

  Sample(boolean swatch){super(owner);this.swatch=swatch;}

  @Override protected void onDraw(Canvas canvas){
   float y=getHeight()/2f;
   if(swatch){
    int color=style.gapColor();
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(color==0?0xff77816a:color);
    canvas.drawCircle(getWidth()/2f,y,dp(7),paint);
    return;
   }
   float inset=isClickable()?dp(8):0;
   path.rewind();
   path.moveTo(inset,y);
   path.lineTo(getWidth()-inset,y);
   paint.setColor(lineColor|Color.BLACK);
   paint.setStrokeWidth(dp(5));
   paint.setStyle(Paint.Style.STROKE);
   style.draw(canvas,path,paint,dp(4));
  }
 }
}
