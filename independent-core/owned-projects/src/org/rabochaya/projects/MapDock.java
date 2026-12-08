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
 private final View attribution, zoom;
 private final HorizontalScrollView scroll;
 private final ImageButton toggle;
 private ImageButton menuButton;
 private final SharedPreferences preferences;
 private final int touch, edge, bottom, toolsWidth, attributionBottom;
 private boolean navigationHidden;
 private int stableBottom;
 private View layerPanel;
 private boolean expanded,layerToolsExpanded;

 MapDock(Activity activity, FrameLayout scene, View attribution, View zoom, WorkspaceUi.Item... actions) {
  super(activity);
  this.scene = scene;
  this.attribution = attribution;
  attributionBottom=((FrameLayout.LayoutParams)attribution.getLayoutParams()).bottomMargin;
  this.zoom = zoom;
  touch = WorkspaceUi.dp(activity, MapHud.TOUCH_DP);
  edge = WorkspaceUi.dp(activity, 4);
  bottom = WorkspaceUi.dp(activity, 2);
  preferences = activity.getPreferences(0);
  expanded = preferences.getBoolean("show_tools", true);
  toolsWidth = actions.length * touch;

  scroll = new HorizontalScrollView(activity);
  scroll.setHorizontalScrollBarEnabled(false);
  LinearLayout tools = new LinearLayout(activity);
  scroll.addView(tools, new FrameLayout.LayoutParams(-2, -1));
  for (int i = 0; i < actions.length; i++) {
   WorkspaceUi.Item item = actions[i];
   ImageButton button = MapHud.button(activity, GLYPHS[i], item.title, item.action);
   if("menu".equals(GLYPHS[i]))menuButton=button;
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
  scene.setOnApplyWindowInsetsListener((view,insets)->{
   updateStableBottom(insets.getStableInsetBottom());
   return view.onApplyWindowInsets(insets);
  });
  android.view.WindowInsets insets=scene.getRootWindowInsets();
  if(insets!=null)updateStableBottom(insets.getStableInsetBottom());
  scene.requestApplyInsets();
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

 void setNavigationHidden(boolean hidden){
  if(navigationHidden==hidden)return;
  navigationHidden=hidden;
  layoutControls();
 }

 private void updateStableBottom(int inset){
  if(stableBottom==inset)return;
  stableBottom=inset;
  if(navigationHidden)layoutControls();
 }

 void setLayerPanel(View panel){
  if(panel==layerPanel)return;
  layerPanel=panel;
  if(panel==null)layerToolsExpanded=false;
  layoutControls();
 }

 private int effectiveBottom(){
  int inset=navigationHidden?stableBottom:0;
  if(layerPanel==null)return bottom+inset;
  if(layerPanel.getPaddingBottom()!=inset)layerPanel.setPadding(0,0,0,inset);
  return bottom;
 }

 int menuClearance(int width) {
  int rows = hasSeparateToggle(availableWidth(width)) ? 2 : 1;
  return rows * touch + effectiveBottom() + edge;
 }

 void layoutControls() {
  int available = availableWidth(scene.getWidth());
  // The disclosure button can move up a row before it displaces any primary action.
  boolean reveal = showTools();
  boolean separate = reveal && hasSeparateToggle(available);
  int strip = reveal ? Math.min(toolsWidth, available - (separate ? 0 : touch)) : touch;
  scroll.setVisibility(reveal ? VISIBLE : GONE);
  FrameLayout.LayoutParams dock=(FrameLayout.LayoutParams)getLayoutParams();
  int dockBottom=effectiveBottom();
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
  FrameLayout.LayoutParams status = (FrameLayout.LayoutParams) attribution.getLayoutParams();
  int statusLeft = separate ? edge * 2 + touch : edge;
  int statusBottom=attributionBottom+dockBottom-bottom;
  if (status.leftMargin != statusLeft||status.bottomMargin!=statusBottom) {
   status.leftMargin = statusLeft;
   status.bottomMargin=statusBottom;
   attribution.setLayoutParams(status);
  }
 }
}
