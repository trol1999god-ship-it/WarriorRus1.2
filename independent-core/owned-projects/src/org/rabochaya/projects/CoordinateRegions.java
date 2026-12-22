package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseExpandableListAdapter;
import android.widget.EditText;
import android.widget.ExpandableListView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Groups the offline CRS catalogue by official EPSG areas of use. */
final class CoordinateRegions {
 private static final String INTERNATIONAL="*";
 private static final String REGIONAL="~";
 private static volatile Map<Integer,String[]> regions;

 private final Activity owner;
 private final CoordinateCatalog catalog;
 private final Map<Integer,String[]> countries;
 private final Rows rows=new Rows();

 CoordinateRegions(Activity owner){
  this.owner=owner;
  catalog=CoordinateSettings.catalog(owner);
  countries=regions(owner);
 }

 AlertDialog dialog(String title,boolean allowNone,CoordinatePicker.Change selected){
  LinearLayout form=new LinearLayout(owner);
  form.setOrientation(LinearLayout.VERTICAL);
  EditText search=new EditText(owner);
  search.setSingleLine(true);
  search.setHint("Страна или система координат");
  search.setTypeface(WorkspaceUi.font(owner));
  form.addView(search,new LinearLayout.LayoutParams(-1,-2));
  ExpandableListView list=new ExpandableListView(owner);
  list.setAdapter(rows);
  int height=Math.max(150,Math.min(500,owner.getResources().getConfiguration().screenHeightDp-180));
  form.addView(list,new LinearLayout.LayoutParams(-1,WorkspaceUi.dp(owner,height)));
  rebuild("");
  AlertDialog.Builder builder=WorkspaceUi.recordedSettingsBuilder(owner).setTitle(title).setView(form)
    .setNegativeButton("Отмена",null);
  if(allowNone)builder.setNeutralButton("Нет",(d,w)->selected.choose(-1));
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(owner,builder);
  list.setOnChildClickListener((parent,view,group,child,id)->{
   Choice choice=rows.getChild(group,child);
   dialog.dismiss();
   selected.choose(choice.code);
   return true;
  });
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence value,int start,int count,int after){}
   public void onTextChanged(CharSequence value,int start,int before,int count){
    for(int i=0;i<rows.getGroupCount();i++)list.collapseGroup(i);
    rebuild(value.toString().trim());
    if(value.length()>0&&rows.getGroupCount()<=4)
     for(int i=0;i<rows.getGroupCount();i++)list.expandGroup(i);
   }
   public void afterTextChanged(Editable value){}
  });
  return dialog;
 }

 private void rebuild(String query){
  Map<String,Section> groups=new HashMap<>();
  String[] international=CoordinateSettings.locationFormatNames();
  for(int i=0;i<international.length;i++)if(matches(international[i],query))
   add(groups,INTERNATIONAL,new Choice(i,international[i]));
  Set<Integer> matching=new HashSet<>();
  Map<String,String> names=new HashMap<>();
  for(CoordinateCatalog.Entry entry:catalog.search(query))matching.add(entry.code);
  for(CoordinateCatalog.Entry entry:catalog.search("")){
   CoordinateCatalog.Family family=catalog.familyForEntry(entry.code);
   int code=family==null?entry.code:family.code;
   String title=family==null?entry.name:family.name;
   String[] scopes=countries.get(entry.code);
   if(scopes==null)scopes=new String[]{REGIONAL};
   for(String scope:scopes){
    String groupName=names.get(scope);
    if(groupName==null){
     groupName=sectionName(scope);
     names.put(scope,groupName);
    }
    if(query.isEmpty()||matching.contains(entry.code)||matches(groupName,query)||matches(title,query))
     add(groups,scope,new Choice(code,title));
   }
  }
  Collator order=ObjectListing.listingCollator();
  rows.groups.clear();
  rows.groups.addAll(groups.values());
  Collections.sort(rows.groups,(a,b)->{
   if(a.position!=b.position)return Integer.compare(a.position,b.position);
   return order.compare(a.title,b.title);
  });
  for(Section group:rows.groups){
   group.entries.addAll(group.unique.values());
   if(group.position!=0)Collections.sort(group.entries,(a,b)->order.compare(a.title,b.title));
  }
  rows.notifyDataSetChanged();
 }

 private static boolean matches(String text,String query){
  String haystack=text.toLowerCase(Locale.ROOT).replace('ё','е');
  return haystack.contains(query.toLowerCase(Locale.ROOT).replace('ё','е'));
 }

 private void add(Map<String,Section> groups,String key,Choice choice){
  Section group=groups.get(key);
  if(group==null){group=new Section(sectionName(key),INTERNATIONAL.equals(key)?0:REGIONAL.equals(key)?2:1);groups.put(key,group);}
  group.unique.put(choice.code,choice);
 }

 private static String sectionName(String key){
  if(INTERNATIONAL.equals(key))return "Международные";
  if(REGIONAL.equals(key))return "Региональные системы";
  if("RU".equals(key))return "Россия";
  return new Locale("",key).getDisplayCountry(new Locale("ru","RU"));
 }

 private static Map<Integer,String[]> regions(Activity owner) {
  Map<Integer,String[]> cached=regions;
  if(cached!=null)return cached;
  Map<Integer,String[]> result=new HashMap<>();
  try(BufferedReader reader=new BufferedReader(new InputStreamReader(
      owner.getAssets().open("coordinates/epsg-regions.tsv"),StandardCharsets.UTF_8))){
   for(String row;(row=reader.readLine())!=null;){
    if(row.startsWith("#"))continue;
    String[] fields=row.split("\t",2);
    if(fields.length==2)result.put(Integer.parseInt(fields[0]),fields[1].split(","));
   }
  }catch(IOException|NumberFormatException unavailable){result.clear();}
  regions=Collections.unmodifiableMap(result);
  return regions;
 }

 private static final class Choice{
  final int code;
  final String title;
  Choice(int code,String title){this.code=code;this.title=title;}
 }

 private static final class Section{
  final int position;
  final String title;
  final Map<Integer,Choice> unique=new LinkedHashMap<>();
  final List<Choice> entries=new ArrayList<>();
  Section(String title,int position){this.title=title;this.position=position;}
 }

 private final class Rows extends BaseExpandableListAdapter {
  final List<Section> groups=new ArrayList<>();
  @Override public int getGroupCount(){return groups.size();}
  @Override public int getChildrenCount(int group){return getGroup(group).entries.size();}
  @Override public Section getGroup(int group){return groups.get(group);}
  @Override public Choice getChild(int group,int child){return getGroup(group).entries.get(child);}
  @Override public long getGroupId(int group){return group;}
  @Override public long getChildId(int group,int child){return getChild(group,child).code;}
  @Override public boolean hasStableIds(){return false;}
  @Override public boolean isChildSelectable(int group,int child){return true;}
  @Override public View getGroupView(int group,boolean expanded,View old,ViewGroup parent){
   return row(old,getGroup(group).title,44);
  }
  @Override public View getChildView(int group,int child,boolean last,View old,ViewGroup parent){
   return row(old,getChild(group,child).title,56);
  }
  private TextView row(View old,String title,int inset){
   TextView row=old instanceof TextView?(TextView)old:new TextView(owner);
   row.setText(title);
   row.setTextSize(16);
   row.setTextColor(MultiCam.INK);
   row.setTypeface(WorkspaceUi.font(owner));
   row.setGravity(android.view.Gravity.CENTER_VERTICAL);
   row.setMinHeight(WorkspaceUi.dp(owner,44));
   row.setPadding(WorkspaceUi.dp(owner,inset),0,WorkspaceUi.dp(owner,12),0);
   return row;
  }
 }
}
