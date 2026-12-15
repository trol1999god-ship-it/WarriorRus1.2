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

 private static final int INK=0xffedf1e8;
 private final Activity owner;

 CenterMarkDialog(Activity owner){this.owner=owner;}

 void showWaypointName(Confirm confirm){show(CenterMark.Kind.POINT,null,confirm);}

 void show(CenterMark.Kind kind,List<ObjectTree.Row> rows,Confirm confirm){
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
  TextView caption=text("Имя",12);
  fields.addView(caption);
  EditText name=new EditText(owner);
  name.setSingleLine(true);
  name.setTextColor(INK);
  name.setHintTextColor(0xffc7d0bc);
  name.setHint("Необязательно");
  name.setContentDescription("Имя");
  name.setTypeface(WorkspaceUi.font(owner));
  name.setBackgroundTintList(ColorStateList.valueOf(0xffc7bc64));
  fields.addView(name,new LinearLayout.LayoutParams(-1,-2));
  if(kind==CenterMark.Kind.POINT){
   TextView position=text("Координаты центра экрана",15);
   position.setGravity(Gravity.CENTER_VERTICAL);
   fields.addView(position,new LinearLayout.LayoutParams(-1,dp(48)));
  }
  Spinner destination=new Spinner(owner,Spinner.MODE_DROPDOWN);
  destination.setContentDescription("Папка меток");
  destination.setBackgroundTintList(ColorStateList.valueOf(INK));
  destination.setPopupBackgroundDrawable(WorkspaceUi.panel(owner,0xff35402b,0xff48563d,4));
  destination.setAdapter(new ArrayAdapter<String>(owner,android.R.layout.simple_spinner_item,names){
   @Override public View getView(int position,View convert,ViewGroup parent){
    return text(getItem(position),15);
   }
   @Override public View getDropDownView(int position,View convert,ViewGroup parent){
    TextView choice=text(getItem(position),15);
    choice.setGravity(Gravity.CENTER_VERTICAL);
    choice.setPadding(dp(10),0,dp(10),0);
    choice.setMinHeight(dp(44));
    return choice;
   }
  });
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
   int selection=rows==null?0:destination.getSelectedItemPosition();
   ObjectTree.Row folder=selection>0?folders.get(selection-1):null;
   confirm.accept(dialog,new CenterMark(kind,entered.isEmpty()?kind.label:entered,
     folder==null?"":folder.key,folder==null?null:ObjectTree.nodeToken(folder.element)));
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
