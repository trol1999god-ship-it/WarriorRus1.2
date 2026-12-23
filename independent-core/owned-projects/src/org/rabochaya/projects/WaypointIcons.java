package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class WaypointIcons {
 interface Choice { void accept(Selection selection); }

 static final class Selection {
  final String name;
  final byte[] svg;
  Selection(String name,byte[] svg){this.name=name;this.svg=svg;}
 }

 private final Activity owner;
 private final UserIconLibrary library;
 private final Choice choice;

 WaypointIcons(Activity owner,Choice choice)throws IOException{
  this.owner=owner;
  this.library=new UserIconLibrary(owner.getFilesDir());
  this.choice=choice;
 }

 void show(String category){
  final List<File> entries;
  try{entries=new ArrayList<>(Arrays.asList(library.entries(category)));}
  catch(IOException unavailable){showError(unavailable);return;}
  entries.add(0,null);
  ArrayAdapter<File> rows=new ArrayAdapter<File>(owner,android.R.layout.simple_list_item_1,entries){
   @Override public View getView(int position,View convert,ViewGroup parent){
    TextView row=convert instanceof TextView?(TextView)convert:new TextView(owner);
    File entry=getItem(position);
    row.setText(entry==null?(category.isEmpty()?"Нет":"Вверх"):entry.getName());
    row.setTextSize(15);
    row.setTextColor(MultiCam.INK);
    row.setTypeface(WorkspaceUi.font(owner));
    row.setGravity(Gravity.CENTER_VERTICAL);
    int size=WorkspaceUi.dp(owner,22),pad=WorkspaceUi.dp(owner,12);
    row.setPadding(pad,0,pad,0);
    row.setMinHeight(WorkspaceUi.dp(owner,42));
    Drawable icon=entry==null?MapHud.controlIcon(owner,category.isEmpty()?"close":"layer_move_up"):
      entry.isDirectory()?MapHud.controlIcon(owner,"files"):preview(category,entry.getName(),size);
    if(icon!=null)icon.setBounds(0,0,size,size);
    row.setCompoundDrawablePadding(pad);
    row.setCompoundDrawables(icon,null,null,null);
    return row;
   }
  };
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(owner,WorkspaceUi.recordedSettingsBuilder(owner)
    .setTitle("Иконка").setAdapter(rows,(d,i)->select(category,entries.get(i))).setNegativeButton("Отмена",null));
  WorkspaceUi.showDialog(owner,dialog);
  WorkspaceUi.fitRecordedDialogOnWideMap(owner,dialog);
 }

 private Drawable preview(String category,String name,int size){
  try{
   Bitmap bitmap=SvgRaster.preview(SvgIcon.parse(library.read(category,name)),size);
   return new BitmapDrawable(owner.getResources(),bitmap);
  }catch(IOException|IllegalArgumentException unavailable){return MapHud.controlIcon(owner,"center_new_mark");}
 }

 private void select(String category,File entry){
  if(entry==null){
   if(category.isEmpty())choice.accept(new Selection("",null));
   else show(category.substring(0,Math.max(0,category.lastIndexOf('/'))));
  }else if(entry.isDirectory())show(category.isEmpty()?entry.getName():category+"/"+entry.getName());
  else try{choice.accept(new Selection(entry.getName(),library.read(category,entry.getName())));}
   catch(IOException unavailable){showError(unavailable);}
 }

 private void showError(IOException unavailable){
  WorkspaceUi.showDialog(owner,WorkspaceUi.recordedSettingsBuilder(owner).setTitle("Иконка")
    .setMessage(unavailable.getMessage()).setPositiveButton("OK",null));
 }
}
