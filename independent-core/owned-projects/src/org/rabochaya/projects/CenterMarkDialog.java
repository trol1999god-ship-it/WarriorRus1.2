package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Entry form shared by the mark creation commands. */
final class CenterMarkDialog {
 interface Confirm { void accept(AlertDialog dialog,CenterMark mark); }
 interface CircleConfirm { void accept(AlertDialog dialog,CenterMark mark,double radius); }
 private static final String CIRCLE_DISTANCE="circle_distance",CIRCLE_MAJOR="circle_major";

 private static final int INK=MultiCam.INK;
 private final Activity owner;

 CenterMarkDialog(Activity owner){this.owner=owner;}

 void showWaypointName(Confirm confirm){show(CenterMark.Kind.POINT,null,confirm);}

 void show(CenterMark.Kind kind,List<ObjectTree.Row> rows,Confirm confirm){
  show(kind,rows,confirm,null);
 }

 void showCircle(List<ObjectTree.Row> rows,CircleConfirm confirm){
  show(CenterMark.Kind.CIRCLE,rows,null,confirm);
 }

 private void show(CenterMark.Kind kind,List<ObjectTree.Row> rows,Confirm confirm,CircleConfirm circleConfirm){
  boolean circle=kind==CenterMark.Kind.CIRCLE;
  List<ObjectTree.Row> folders=new ArrayList<>();
  List<String> names=new ArrayList<>();
  names.add(CenterMark.UNSORTED);
  if(rows!=null)for(ObjectTree.Row row:rows)if(row.folder){
   folders.add(row);
   StringBuilder title=new StringBuilder();
   for(int depth=0;depth<row.depth;depth++)title.append("  ");
   names.add(title.append(row.name).toString());
  }
  LinearLayout fields=new LinearLayout(owner);
  fields.setOrientation(LinearLayout.VERTICAL);
  fields.setPadding(dp(20),dp(10),dp(20),dp(8));
  TextView caption=text(circle?"Расстояние":"Имя",12);
  fields.addView(caption);
  EditText name=new EditText(owner);
  name.setSingleLine(true);
  name.setTextColor(INK);
  name.setHintTextColor(0xffc7d0bc);
  if(!circle&&kind!=CenterMark.Kind.TEXT)name.setHint("Необязательно");
  name.setContentDescription(circle?"Расстояние":"Имя");
  name.setTypeface(WorkspaceUi.font(owner));
  name.setBackgroundTintList(ColorStateList.valueOf(MultiCam.GOLD));
  Spinner unit=circle?choice("Единица расстояния"):null;
  int distanceMode=DisplayUnits.distanceMode(owner);
  String[] units=DisplayUnits.distanceEntryUnits(distanceMode);
  if(circle){
   android.content.SharedPreferences prefs=owner.getPreferences(0);
   name.setText(prefs.getString(CIRCLE_DISTANCE,"100"));
   name.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
   configureChoices(unit,java.util.Arrays.asList(units));
   unit.setSelection(prefs.getBoolean(CIRCLE_MAJOR,false)?1:0);
   LinearLayout distance=new LinearLayout(owner);
   distance.setGravity(Gravity.CENTER_VERTICAL);
   distance.addView(name,new LinearLayout.LayoutParams(0,-2,1));
   distance.addView(unit,new LinearLayout.LayoutParams(dp(108),dp(48)));
   fields.addView(distance);
  }else fields.addView(name,new LinearLayout.LayoutParams(-1,-2));
  if(kind==CenterMark.Kind.POINT||kind==CenterMark.Kind.TEXT){
   TextView position=text("Координаты центра экрана",15);
   position.setGravity(Gravity.CENTER_VERTICAL);
   fields.addView(position,new LinearLayout.LayoutParams(-1,dp(48)));
  }
  Spinner destination=choice("Папка меток");
  configureChoices(destination,names);
  if(rows!=null)fields.addView(destination,new LinearLayout.LayoutParams(-1,dp(48)));
  ScrollView scroll=new ScrollView(owner);
  scroll.addView(fields);
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(owner,WorkspaceUi.recordedSettingsBuilder(owner)
    .setTitle(kind.label).setIcon(MapHud.controlIcon(owner,kind.icon)).setView(scroll)
    .setNegativeButton("Отмена",null).setPositiveButton("OK",null));
  dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    |WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
  name.requestFocus();
  WorkspaceUi.showDialog(owner,dialog);
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   String entered=name.getText().toString().trim();
   if(entered.length()>1000){name.setError("Название: до 1000 символов");return;}
   if(kind==CenterMark.Kind.TEXT&&entered.isEmpty()){name.setError("Укажите имя");return;}
   int selection=rows==null?0:destination.getSelectedItemPosition();
   ObjectTree.Row folder=selection>0?folders.get(selection-1):null;
   String folderKey=folder==null?"":folder.key,folderToken=folder==null?null:ObjectTree.nodeToken(folder.element);
   if(circle){
    boolean major=unit.getSelectedItemPosition()==1;
    double radius;
    try{radius=DisplayUnits.distanceEntryMetres(Double.parseDouble(entered.replace(',','.')),distanceMode,major);}
    catch(NumberFormatException invalid){radius=Double.NaN;}
    if(!(radius>0)||Double.isInfinite(radius)){name.setError("Введите положительное расстояние");return;}
    owner.getPreferences(0).edit().putString(CIRCLE_DISTANCE,entered).putBoolean(CIRCLE_MAJOR,major).apply();
    circleConfirm.accept(dialog,new CenterMark(kind,entered+" "+units[major?1:0],folderKey,folderToken),radius);
   }else confirm.accept(dialog,new CenterMark(kind,entered.isEmpty()?kind.label:entered,folderKey,folderToken));
  });
 }

 private Spinner choice(String description){
  Spinner spinner=new Spinner(owner,Spinner.MODE_DROPDOWN);
  spinner.setContentDescription(description);
  spinner.setBackgroundTintList(ColorStateList.valueOf(INK));
  spinner.setPopupBackgroundDrawable(WorkspaceUi.panel(owner,0xff35402b,MultiCam.LINE,4));
  return spinner;
 }

 private void configureChoices(Spinner spinner,List<String> names){
  spinner.setAdapter(new ArrayAdapter<String>(owner,android.R.layout.simple_spinner_item,names){
   @Override public View getView(int position,View convert,ViewGroup parent){return text(getItem(position),15);}
   @Override public View getDropDownView(int position,View convert,ViewGroup parent){
    TextView item=text(getItem(position),15);
    item.setGravity(Gravity.CENTER_VERTICAL);
    item.setPadding(dp(10),0,dp(10),0);
    item.setMinHeight(dp(44));
    return item;
   }
  });
 }

 private TextView text(String value,int size){
  TextView view=new TextView(owner);
  view.setText(value);
  view.setTextColor(INK);
  view.setTextSize(size);
  view.setTypeface(WorkspaceUi.font(owner));
  return view;
 }
 private int dp(int value){return WorkspaceUi.dp(owner,value);}
}
