package org.rabochaya.projects;

import android.app.Activity;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;

/** Lays out the existing map actions independently of project and map state. */
final class MapDock extends LinearLayout {
 private static final String[] GLYPHS = {"menu", "maps", "marks", "files", "compass"};
 private final FrameLayout scene;
 private final View mapNotes, zoom;
 private final HorizontalScrollView scroll;
 private final LinearLayout tools;
 private final ImageButton toggle;
 private ImageButton menuButton;
 private final SharedPreferences preferences;
 private final int touch, edge, bottom, toolsWidth;
 private View layerPanel;
 private boolean expanded,layerToolsExpanded,measurementOpen;

 MapDock(Activity activity, FrameLayout scene, View mapNotes, View zoom, Runnable compassMenu,
     WorkspaceUi.Item... actions) {
  super(activity);
  this.scene = scene;
  this.mapNotes = mapNotes;
  this.zoom = zoom;
  touch = WorkspaceUi.dp(activity, MapHud.TOUCH_DP);
  edge = WorkspaceUi.dp(activity, 4);
  bottom = WorkspaceUi.dp(activity, 2);
  preferences = activity.getPreferences(0);
  expanded = preferences.getBoolean("show_tools", true);
  toolsWidth = actions.length * touch;

  scroll = new HorizontalScrollView(activity);
  scroll.setHorizontalScrollBarEnabled(false);
  tools = new LinearLayout(activity);
  scroll.addView(tools, new FrameLayout.LayoutParams(-2, -1));
  for (int i = 0; i < actions.length; i++) {
   WorkspaceUi.Item item = actions[i];
   ImageButton button = MapHud.button(activity, GLYPHS[i], item.title, item.action);
   if("menu".equals(GLYPHS[i]))menuButton=button;
   if("compass".equals(GLYPHS[i]))button.setOnLongClickListener(view->{
    compassMenu.run();
    return true;
   });
   MapHud.insetButton(activity, button, 3, 13);
   tools.addView(button, new LayoutParams(touch, -1));
  }
  addView(scroll, new LayoutParams(-1, -1));

  toggle = MapHud.button(activity, "expand", "Свернуть / развернуть инструменты", this::toggleTools);
  MapHud.insetButton(activity, toggle, 3, 13);

  FrameLayout.LayoutParams dock = new FrameLayout.LayoutParams(touch, touch, Gravity.LEFT | Gravity.BOTTOM);
  dock.setMargins(edge, 0, 0, bottom);
  scene.addView(this, dock);
  scene.addView(toggle, new FrameLayout.LayoutParams(touch, touch, Gravity.LEFT | Gravity.BOTTOM));
  scroll.setVisibility(expanded ? VISIBLE : GONE);
  scene.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
   if (right - left != oldRight - oldLeft) layoutControls();
  });
  zoom.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
   if (right - left != oldRight - oldLeft) layoutControls();
  });
 }

 void setMenuLocked(boolean locked){
  menuButton.setImageDrawable(MapHud.controlIcon((Activity)getContext(),locked?"menu_locked":"menu"));
 }

 void hideButtons(){
  if(measurementOpen)return;
  if(layerPanel==null)setExpanded(false);
  else{
   layerToolsExpanded=false;
   layoutControls();
  }
 }

 private boolean showTools(){return layerPanel==null?expanded:layerToolsExpanded;}

 private void toggleTools(){
  if(layerPanel==null)setExpanded(!expanded);
  else{
   layerToolsExpanded=!layerToolsExpanded;
   layoutControls();
  }
 }

 private void setExpanded(boolean value){
  if(expanded==value)return;
  expanded=value;
  preferences.edit().putBoolean("show_tools",value).apply();
  layoutControls();
 }

 private int availableWidth(int width) {
  int zoomClearance = zoom.getVisibility() == VISIBLE ? touch + edge : 0;
  return Math.max(touch, width - 2 * edge - zoomClearance);
 }

 private boolean hasSeparateToggle(int available) {
  return showTools() && available < toolsWidth + touch;
 }

 void setLayerPanel(View panel){
  if(panel==layerPanel)return;
  layerPanel=panel;
  if(panel==null)layerToolsExpanded=false;
  layoutControls();
 }

 void setMeasurementOpen(boolean value){
  measurementOpen=value;
  for(int i=1;i<tools.getChildCount();i++)tools.getChildAt(i).setVisibility(value?GONE:VISIBLE);
  layoutControls();
 }

 int menuClearance(int width) {
  int rows = !measurementOpen&&hasSeparateToggle(availableWidth(width)) ? 2 : 1;
  return rows * touch + bottom + edge;
 }

 void layoutControls() {
  int available = availableWidth(scene.getWidth());
  // The disclosure button can move up a row before it displaces any primary action.
  boolean reveal = !measurementOpen&&showTools();
  boolean separate = reveal && hasSeparateToggle(available);
  int strip = reveal ? Math.min(toolsWidth, available - (separate ? 0 : touch)) : touch;
  scroll.setVisibility(reveal||measurementOpen ? VISIBLE : GONE);
  toggle.setVisibility(measurementOpen?GONE:VISIBLE);
  FrameLayout.LayoutParams dock=(FrameLayout.LayoutParams)getLayoutParams();
  int dockBottom=bottom;
  FrameLayout.LayoutParams zoomParams=(FrameLayout.LayoutParams)zoom.getLayoutParams();
  if(zoomParams.bottomMargin!=dockBottom){
   zoomParams.bottomMargin=dockBottom;
   zoom.setLayoutParams(zoomParams);
  }
  if(dock.width!=strip||dock.bottomMargin!=dockBottom){
   dock.width=strip;
   dock.bottomMargin=dockBottom;
   setLayoutParams(dock);
  }
  FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) toggle.getLayoutParams();
  int left = reveal && !separate ? edge + strip : edge;
  int offset = separate ? dockBottom + touch : dockBottom;
  if (params.leftMargin != left || params.bottomMargin != offset) {
   params.leftMargin = left;
   params.bottomMargin = offset;
   toggle.setLayoutParams(params);
  }
  FrameLayout.LayoutParams notes = (FrameLayout.LayoutParams)mapNotes.getLayoutParams();
  int notesLeft=separate?edge*2+touch:edge;
  if(notes.leftMargin!=notesLeft){
   notes.leftMargin=notesLeft;
   mapNotes.setLayoutParams(notes);
  }
 }
}
