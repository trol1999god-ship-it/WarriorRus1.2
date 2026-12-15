package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.hardware.GeomagneticField;
import android.net.Uri;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

/** Coordinate actions use the displayed reticle position, independently of device location. */
final class CenterLocationActions {
 private static final String OPEN_WITH="Открыть с помощью";
 private static final int TEXT=0xffedf1e8;
 private final Activity owner;
 private final double lat,lon;
 private final long zoom;
 private final String location,geo;

 CenterLocationActions(Activity owner,double lat,double lon,double zoom){
  this.owner=owner;this.lat=lat;this.lon=lon;
  this.zoom=Math.round(zoom);
  location=number(lat)+","+number(lon);
  geo="geo:"+location+"?z="+this.zoom;
 }

 void information(double elevation){
  LinearLayout fields=new LinearLayout(owner);
  fields.setOrientation(LinearLayout.VERTICAL);
  int pad=WorkspaceUi.dp(owner,16);
  fields.setPadding(pad,WorkspaceUi.dp(owner,4),pad,WorkspaceUi.dp(owner,8));
  int primary=CoordinateSettings.primary(owner);
  detail(fields,"Координаты",formatted(primary));
  if(CoordinateSettings.prefs(owner).getBoolean("show_secondary",true)){
   detail(fields,"",formatted(CoordinateSettings.secondary(owner)));
  }
  GeomagneticField magneticField=new GeomagneticField((float)lat,(float)lon,
    Double.isNaN(elevation)?0:(float)elevation,System.currentTimeMillis());
  detail(fields,"Склонен.",angle(magneticField.getDeclination()));
  double convergence=primary==Coordinates.UTM||primary==Coordinates.MGRS
    ?NorthReference.gridConvergence(lat,lon):Double.NaN;
  if(!Double.isNaN(convergence)){
   detail(fields,"Конвергенция",angle(convergence)+" · Вариация "
     +angle(magneticField.getDeclination()-convergence));
  }
  detail(fields,"Высота",DisplayUnits.elevation(elevation,DisplayUnits.distanceMode(owner)));
  ScrollView scroll=new ScrollView(owner);
  scroll.addView(fields);
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(owner,WorkspaceUi.recordedSettingsBuilder(owner)
    .setTitle("Информация").setIcon(MapHud.controlIcon(owner,"center_info")).setView(scroll)
    .setNeutralButton("Копировать",null).setPositiveButton("Закрыть",null));
  WorkspaceUi.showDialog(owner,dialog);
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->copyChoices());
 }

 void copyChoices(){
  CenterActionDialog menu=new CenterActionDialog(owner,"Координаты");
  copyRow(menu,"Формат местоположения",formatted(CoordinateSettings.primary(owner)));
  if(CoordinateSettings.prefs(owner).getBoolean("show_secondary",true)){
   copyRow(menu,"Доп. формат местоположения",formatted(CoordinateSettings.secondary(owner)));
  }
  copyRow(menu,"Широта · Долгота",location);
  copyRow(menu,"Geo URI",geo);
  menu.show();
 }

 void share(){
  Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain");
  send.putExtra(Intent.EXTRA_TEXT,formatted(CoordinateSettings.primary(owner)));
  owner.startActivity(Intent.createChooser(send,"Поделиться"));
 }

 void openWith(){
  CenterActionDialog menu=new CenterActionDialog(owner,OPEN_WITH);
  externalRow(menu,"Проложить маршрут","https://maps.google.com/maps?daddr="+location,false);
  externalRow(menu,"Просмотр улиц (Google)","https://www.google.com/maps/@?api=1&map_action=pano&viewpoint="+location,false);
  externalRow(menu,"Другое приложение (по умолчанию)",geo,false);
  externalRow(menu,"Другое приложение",geo,true);
  menu.section("Сайт","open_center_site_expanded");
  String latitude=number(lat),longitude=number(lon);
  externalRow(menu,"OpenStreetMaps","https://www.openstreetmap.org/?mlat="+latitude+"&mlon="+longitude
    +"#map="+zoom+"/"+latitude+"/"+longitude,false);
  externalRow(menu,"Google Maps","https://www.google.com/maps/place/"+location+"/@"+location+","+zoom+"z",false);
  externalRow(menu,"Bing Maps","https://www.bing.com/maps?cp="+latitude+"~"+longitude
    +"&sp=point."+latitude+"_"+longitude+"&lvl="+zoom,false);
  externalRow(menu,"Here Maps","https://wego.here.com/?map="+location+","+zoom,false);
  externalRow(menu,"Apple Plans","https://maps.apple.com/?q="+location,false);
  externalRow(menu,"Yandex Maps (Яндекс.Карты)","https://yandex.ru/maps/?ll="+longitude+"%2C"+latitude
    +"&z="+zoom+"&mode=whatshere&whatshere%5Bpoint%5D="+longitude+"%2C"+latitude+"&whatshere%5Bzoom%5D="+zoom,false);
  menu.section("Навигация","open_center_navigation_expanded");
  String navigation="google.navigation:ll="+location;
  externalRow(menu,"Автомобиль",navigation,false);
  externalRow(menu,"Пешеход",navigation+"&mode=w",false);
  externalRow(menu,"Велосипед",navigation+"&mode=b",false);
  externalRow(menu,"Общественный транспорт",navigation+"&mode=transit",false);
  menu.show();
 }

 private void copyRow(CenterActionDialog menu,String title,String value){
  menu.command(title,value,"center_copy",()->{
   ClipboardManager clipboard=(ClipboardManager)owner.getSystemService(Activity.CLIPBOARD_SERVICE);
   if(clipboard==null)return;
   clipboard.setPrimaryClip(ClipData.newPlainText(title,value));
   Toast.makeText(owner,"Координаты скопированы",Toast.LENGTH_SHORT).show();
  });
 }

 private void externalRow(CenterActionDialog menu,String title,String uri,boolean chooser){
  menu.command(title,null,"center_open_with",()->{
   Intent view=new Intent(Intent.ACTION_VIEW,Uri.parse(uri));
   try{owner.startActivity(chooser?Intent.createChooser(view,OPEN_WITH):view);}
   catch(ActivityNotFoundException unavailable){
    WorkspaceUi.showDialog(owner,WorkspaceUi.recordedSettingsDialog(owner,
      WorkspaceUi.recordedSettingsBuilder(owner).setTitle(OPEN_WITH)
        .setMessage("Приложение не найдено").setPositiveButton("Закрыть",null)));
   }
  });
 }

 private String formatted(int format){return CoordinateSettings.display(owner,lat,lon,format);}
 private static String number(double value){return String.format(Locale.US,"%.6f",value);}
 private static String angle(double value){return String.format(Locale.US,"%+.1f°",value);}

 private void detail(LinearLayout container,String caption,String value){
  LinearLayout row=new LinearLayout(owner);
  row.setPadding(0,WorkspaceUi.dp(owner,6),0,WorkspaceUi.dp(owner,6));
  TextView label=new TextView(owner);
  label.setText(caption);
  label.setTextColor(TEXT);
  label.setTypeface(WorkspaceUi.font(owner),Typeface.ITALIC);
  label.setTextSize(13);
  row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
  TextView text=new TextView(owner);
  text.setText(value);
  text.setTextColor(TEXT);
  text.setTypeface(WorkspaceUi.font(owner),Typeface.BOLD);
  text.setTextSize(14);
  row.addView(text,new LinearLayout.LayoutParams(0,-2,2));
  container.addView(row,new LinearLayout.LayoutParams(-1,-2));
 }
}
