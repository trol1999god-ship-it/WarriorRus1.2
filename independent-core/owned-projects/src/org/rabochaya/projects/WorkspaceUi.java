package org.rabochaya.projects;
import android.app.Activity;import android.app.AlertDialog;import android.graphics.*;import android.graphics.drawable.*;import android.view.*;import android.widget.*;import java.io.*;import java.util.*;
/** Own widgets using local artwork and the selected font. No external UI SDK. */
public final class WorkspaceUi {
 public static List<org.w3c.dom.Element> orderedChildren(List<org.w3c.dom.Element> children,int sort){
  if(sort<=0||sort>=ObjectListing.SORTS.length)return children;
  List<org.w3c.dom.Element> sorted=new ArrayList<>(children);
  java.text.Collator collator=ObjectListing.listingCollator();
  Map<org.w3c.dom.Element,Integer> kinds=new IdentityHashMap<>();
  Map<org.w3c.dom.Element,String> names=new IdentityHashMap<>();
  for(org.w3c.dom.Element element:children){
   if(sort==3)kinds.put(element,ObjectListing.classify(element));
   names.put(element,KmlProject.name(element));
  }
  Collections.sort(sorted,(a,b)->ObjectListing.compareEntries(collator,sort,
    sort==3?kinds.get(a):0,sort==3?kinds.get(b):0,names.get(a),names.get(b)));
  return sorted;
 }

 static final String MANAGER_DISPLAY = "Режим отображения";
 static final String EDIT_MANAGER_POINTS = "Изменить точки";
 static final String MANAGER_PREVIEW_PREF = "folder_preview";

 public static void chooseManagerDisplay(Activity activity, boolean preview,
                                         android.content.DialogInterface.OnClickListener change) {
  android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(activity)
    .setTitle(MANAGER_DISPLAY)
    .setSingleChoiceItems(new String[]{"Список", "Предварительный просмотр"}, preview ? 1 : 0,
      (dialog, which) -> {
       dialog.dismiss();
       change.onClick(dialog, which);
      })
    .setNegativeButton("Отмена", null);
  showDialog(activity, builder);
 }

 static String managerPreviewText(org.w3c.dom.Element element) {
  String description = KmlProject.text(element, "description");
  String excerpt = ObjectListing.descriptionText(description).trim();
  if (!excerpt.isEmpty()) return excerpt;
  return ObjectListing.KINDS[ObjectListing.classify(element)];
 }

 public static void addManagerPreview(Activity activity, LinearLayout row,
                                      org.w3c.dom.Element element) {
  TextView preview = new TextView(activity);
  preview.setText(managerPreviewText(element));
  preview.setTypeface(font(activity));
  preview.setTextSize(13);
  preview.setMaxLines(3);
  preview.setEllipsize(android.text.TextUtils.TruncateAt.END);
  int margin = dp(activity, 12);
  preview.setPadding(dp(activity, 48), 0, margin, dp(activity, 8));
  row.addView(preview, new LinearLayout.LayoutParams(-1, -2));
 }

 public static void addClassicManagerRow(Activity activity, LinearLayout list, LinearLayout row,
                                         org.w3c.dom.Element element, boolean preview) {
  if (!preview) {
   list.addView(row);
   return;
  }
  LinearLayout card = new LinearLayout(activity);
  card.setOrientation(LinearLayout.VERTICAL);
  card.addView(row, new LinearLayout.LayoutParams(-1, -2));
  addManagerPreview(activity, card, element);
  list.addView(card);
 }

 public static boolean canEditManagerPoints(org.w3c.dom.Element element) {
  if (element.getAttribute("id").isEmpty()) return false;
  int kind = ObjectListing.classify(element);
  return kind == 2 || kind == 3 || kind == 4 || kind == 6;
 }

 public static void editManagerPoints(Activity activity, long project, org.w3c.dom.Element element) {
  GeometryEditorActivity.open(activity, project, element.getAttribute("id"));
 }

 public static final int TEXT=MultiCam.INK,PANEL=MultiCam.PANEL,MUTED=MultiCam.SUB;
 private static Typeface font;private static final Map<String,Bitmap> icons=new HashMap<>();
 public static int dp(Activity a,float n){return (int)(a.getResources().getDisplayMetrics().density*n+.5f);}
 public static Typeface font(Activity a){return font((android.content.Context)a);}
 public static Typeface font(android.content.Context a){if(font==null)font=Typeface.createFromAsset(a.getAssets(),"fonts/Arimo-Regular.ttf");return font;}
 public static Typeface styledFont(Activity activity,Typeface current){
  Typeface family=font(activity);
  int style=current==null?Typeface.NORMAL:current.getStyle();
  switch(style){
   case Typeface.BOLD:return Typeface.create(family,Typeface.BOLD);
   case Typeface.ITALIC:return Typeface.create(family,Typeface.ITALIC);
   case Typeface.BOLD_ITALIC:return Typeface.create(family,Typeface.BOLD_ITALIC);
   default:return Typeface.create(family,Typeface.NORMAL);
  }
 }
 static void applyFont(Activity activity, View view) {
  if (view instanceof TextView) {
   TextView text = (TextView)view;
   text.setTypeface(styledFont(activity,text.getTypeface()));
  }
  if (view instanceof ViewGroup) {
   ViewGroup group = (ViewGroup)view;
   for (int i=0; i<group.getChildCount(); i++) applyFont(activity,group.getChildAt(i));
  }
 }
 public static void showDialog(Activity activity,android.app.AlertDialog.Builder builder) {
  showDialog(activity,builder.create());
 }
 static void showDialog(Activity activity,android.app.AlertDialog dialog) {
  dialog.show();
  applyFont(activity,dialog.getWindow().getDecorView());
  MultiCam.dialog(activity,dialog);
 }
 static AlertDialog.Builder recordedSettingsBuilder(Activity activity){
  return new AlertDialog.Builder(activity);
 }

 static AlertDialog recordedSettingsDialog(Activity activity,AlertDialog.Builder builder){
  AlertDialog dialog=builder.create();
  dialog.setOnShowListener(ignored->MultiCam.dialog(activity,dialog));
  return dialog;
 }

 static void fitRecordedDialogOnWideMap(Activity activity,AlertDialog dialog){
  View decor=activity.getWindow().getDecorView();
  if(decor.getWidth()>decor.getHeight()){
   int width=decor.getWidth()*2/3+dp(activity,32);
   dialog.getWindow().setLayout(width,ViewGroup.LayoutParams.WRAP_CONTENT);
  }
 }

 static void systemBars(Activity activity) {
  activity.getWindow().setStatusBarColor(MapHud.BAR);
  activity.getWindow().setNavigationBarColor(MapHud.BAR);
 }
 static GradientDrawable panel(Activity activity, int color, int edge, int radius) {
  GradientDrawable background = new GradientDrawable();
  background.setColor(color);
  background.setCornerRadius(dp(activity, radius));
  background.setStroke(dp(activity, 1), edge);
  return background;
 }
 static GradientDrawable panel(Activity activity) {
  return panel(activity, MultiCam.TILE, MultiCam.LINE, 10);
 }
 static Button button(Activity activity, String title, Runnable action) {
  Button button = new Button(activity);
  button.setText(title);
  MultiCam.leading(activity,button,MultiCam.action(title,null),21);
  button.setAllCaps(false);
  button.setTypeface(font(activity));
  button.setTextColor(TEXT);
  button.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x40f9d684), panel(activity), null));
  button.setMinHeight(dp(activity, MapHud.TOUCH_DP));
  button.setOnClickListener(view -> action.run());
  return button;
 }
 public static ImageButton icon(Activity a,String name,String title,Runnable action){
  ImageButton b=new ImageButton(a);Bitmap image=icons.get(name);if(image==null)try(InputStream in=a.getAssets().open("workspace-icons/"+name+".png")){image=BitmapFactory.decodeStream(in);if(image==null)throw new IOException(name);icons.put(name,image);}catch(IOException e){throw new IllegalStateException("Missing local icon: "+name,e);}
  b.setImageBitmap(image);b.setColorFilter(TEXT,PorterDuff.Mode.SRC_IN);b.setScaleType(ImageView.ScaleType.FIT_CENTER);int p=dp(a,10);b.setPadding(p,p,p,p);b.setContentDescription(title);b.setBackground(panel(a));b.setOnClickListener(v->action.run());b.setOnLongClickListener(v->{Toast.makeText(a,title,Toast.LENGTH_SHORT).show();return true;});return b;
 }
 public static final class Item {
  private enum Kind { ACTION, HEADING, NOTE, OPTIONS }
  final String title;
  final Runnable action;
  final Boolean checked;
  private final Kind kind;
  final String icon;
  final boolean dismissOnAction;
  private Item[] shortcuts;
  public Item(String title,Runnable action){this(title,action,null,Kind.ACTION,null);}
  private Item(String title,Runnable action,Boolean checked,Kind kind,String icon){
   this(title,action,checked,kind,icon,true);
  }
  private Item(String title,Runnable action,Boolean checked,Kind kind,String icon,boolean dismissOnAction){
   this.title=title;
   this.action=action;
   this.checked=checked;
   this.kind=kind;
   this.icon=icon;
   this.dismissOnAction=dismissOnAction;
  }
  static Item withIcon(String title,String icon,Runnable action){
   return new Item(title,action,null,Kind.ACTION,icon);
  }
  Item withShortcuts(Item... actions){
   shortcuts=actions;
   return this;
  }
  static Item heading(String title,String icon,Runnable action){
   return new Item(title,action,null,Kind.HEADING,icon);
  }
  static Item note(String title){return new Item(title,null,null,Kind.NOTE,null);}
  static Item options(){return new Item("Опции",null,null,Kind.OPTIONS,"options");}
  static Item toggle(String title,boolean checked,Runnable action){
   return new Item(title,action,checked,Kind.ACTION,null);
  }
  static Item inlineToggle(String title,boolean checked,Runnable action){
   return new Item(title,action,checked,Kind.ACTION,null,false);
  }
 }

 static PopupWindow menu(Activity a,View anchor,MapDock dock,String title,Item... items){
  return menu(a,anchor,dock,title,null,items);
 }

 static PopupWindow centerMenu(Activity a,LocalMapView anchor,Item... items){
  return buildMenu(a,anchor,null,null,null,true,items);
 }

 static PopupWindow menu(Activity a,View anchor,MapDock dock,String title,Runnable onDismiss,
                         Item... items){
  return buildMenu(a,anchor,dock,title,onDismiss,false,items);
 }

 static PopupWindow recordedDockMenu(Activity a,View anchor,MapDock dock,String title,Item... items){
  return recordedDockMenu(a,anchor,dock,title,null,items);
 }

 static PopupWindow recordedDockMenu(Activity a,View anchor,MapDock dock,String title,Runnable onDismiss,
                                     Item... items){
  return buildMenu(a,anchor,dock,title,onDismiss,true,items);
 }

 private static Drawable menuIcon(Activity a,String name){
  Drawable art=MultiCam.icon(a,name);
  if(art!=null)return art;
  if("options".equals(name)){
   int id=a.getResources().getIdentifier("rk_menu_expand","drawable",a.getPackageName());
   return id==0?null:a.getDrawable(id);
  }
  return MapHud.controlIcon(a,name);
 }

 private static PopupWindow buildMenu(Activity a,View anchor,MapDock dock,String title,Runnable onDismiss,
                                    boolean recorded,Item... items){
  boolean centered=dock==null;
  final int centerSurface=MultiCam.PANEL;
  LinearLayout list = new LinearLayout(a);
  list.setOrientation(LinearLayout.VERTICAL);
  int margin = dp(a, 8);
  list.setBackground(panel(a,centerSurface,MultiCam.EDGE,14));
  list.setPadding(margin,margin,margin,margin);
  int ink=MultiCam.INK;

  if(title!=null){
   TextView heading = new TextView(a);
   heading.setTypeface(font(a), Typeface.BOLD);
   heading.setText(title);
   heading.setBackground(MultiCam.header(a));
   MultiCam.leading(a,heading,MultiCam.action(title,null),25);
   heading.setTextSize(19);
   heading.setTextColor(ink);
   heading.setPadding(dp(a,13),dp(a,12),dp(a,12),dp(a,12));
   list.addView(heading);
  }

  ScrollView scroll = new ScrollView(a);
  scroll.addView(list);
  View content=scroll;
  int tailHeight=centered?dp(a,14):0;
  if(centered){
   LinearLayout stack=new LinearLayout(a);
   stack.setOrientation(LinearLayout.VERTICAL);
   stack.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
   View tail=new View(a){
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path point=new Path();
    @Override protected void onDraw(Canvas canvas){
     float middle=getWidth()/2f,halfWidth=dp(a,9);
     paint.setColor(centerSurface);
     point.reset();
     point.moveTo(middle-halfWidth,0);
     point.lineTo(middle+halfWidth,0);
     point.lineTo(middle,getHeight());
     point.close();
     canvas.drawPath(point,paint);
    }
   };
   stack.addView(tail,new LinearLayout.LayoutParams(-1,tailHeight));
   content=stack;
  }
  PopupWindow popup = new PopupWindow(content, 1, 1, true);
  popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
  popup.setOutsideTouchable(true);
  popup.setElevation(margin);
  LinearLayout expanded=new LinearLayout(a);
  expanded.setOrientation(LinearLayout.VERTICAL);
  LinearLayout group=list;
  Button disclose=null;
  for (Item item : items) {
   if(item.kind==Item.Kind.OPTIONS){
    disclose=new Button(a);
    styleMenuRow(a,disclose,item,ink,recorded);
    list.addView(disclose,new LinearLayout.LayoutParams(-1,-2));
    expanded.setVisibility(View.GONE);
    list.addView(expanded,new LinearLayout.LayoutParams(-1,-2));
    group=expanded;
    continue;
   }
   TextView row;
   if(item.checked!=null){
    CheckBox checkable=new CheckBox(a);
    checkable.setChecked(item.checked);
    checkable.setEnabled(item.action!=null);
    checkable.setButtonTintList(android.content.res.ColorStateList.valueOf(MultiCam.GOLD));
    checkable.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    checkable.setTextDirection(View.TEXT_DIRECTION_LTR);
    row=checkable;
   }else if(item.kind==Item.Kind.HEADING&&item.action!=null)row=new Button(a);
   else row=new TextView(a);
   styleMenuRow(a,row,item,ink,recorded);
   if(centered){
    row.setTypeface(font(a),Typeface.BOLD);
    row.setMinHeight(dp(a,MultiCam.tablet(a)?62:54));
    if(list.getChildCount()==0)row.setBackground(MultiCam.header(a));
   }
   if(centered&&item.shortcuts!=null){
    LinearLayout split=new LinearLayout(a);
    split.setGravity(Gravity.CENTER_VERTICAL);
    split.addView(row,new LinearLayout.LayoutParams(0,-2,1));
    for(Item shortcut:item.shortcuts){
     View divider=new View(a);
     divider.setBackgroundColor(MultiCam.LINE);
     split.addView(divider,new LinearLayout.LayoutParams(dp(a,1),dp(a,28)));
     ImageButton control=new ImageButton(a);
     control.setImageDrawable(menuIcon(a,MultiCam.action(shortcut.title,shortcut.icon)));
     control.setContentDescription(shortcut.title);
     control.setScaleType(ImageView.ScaleType.FIT_CENTER);
     control.setBackground(panel(a,0x1affffff,MultiCam.LINE,9));
     int padding=dp(a,10);
     control.setPadding(padding,padding,padding,padding);
     control.setOnClickListener(v->{popup.dismiss();shortcut.action.run();});
     LinearLayout.LayoutParams key=new LinearLayout.LayoutParams(dp(a,44),dp(a,44));
     key.setMargins(dp(a,3),0,dp(a,3),0);
     split.addView(control,key);
    }
    group.addView(split,new LinearLayout.LayoutParams(-1,-2));
   }else group.addView(row,new LinearLayout.LayoutParams(-1,-2));
   if(item.action!=null)row.setOnClickListener(view->{
    if(item.dismissOnAction)popup.dismiss();
    item.action.run();
   });
  }

  Runnable resize = () -> {
   int widthLimit = Math.max(1, Math.min(dp(a, 412), anchor.getWidth() - 2 * margin));
   int width=widthLimit,xOffset=MultiCam.tablet(a)?MultiCam.edge(a):(recorded?dp(a,4):margin);
   int clearance;
   if(centered){
    width=Math.min(Math.max(1,anchor.getWidth()-2*margin),dp(a,402));
    xOffset=(anchor.getWidth()-width)/2;
    clearance=(anchor.getHeight()+1)/2+dp(a,LocalMapView.CENTER_MARKER_RADIUS_DP);
   }else clearance=dock.menuClearance(anchor.getWidth());
   list.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
     View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
   int height = Math.max(1, Math.min(list.getMeasuredHeight()+tailHeight, anchor.getHeight() - clearance - margin));
   int yOffset = -height - clearance;
   if (popup.isShowing()) {
    popup.update(anchor, xOffset, yOffset, width, height);
   } else {
    popup.setWidth(width);
    popup.setHeight(height);
    popup.showAsDropDown(anchor, xOffset, yOffset, Gravity.LEFT);
   }
  };
  if(disclose!=null)disclose.setOnClickListener(button->{
   list.removeView(button);
   expanded.setVisibility(View.VISIBLE);
   resize.run();
  });
  View.OnLayoutChangeListener reflow = (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
   if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) resize.run();
  };
  resize.run();
  anchor.addOnLayoutChangeListener(reflow);
  popup.setOnDismissListener(() -> {
   anchor.removeOnLayoutChangeListener(reflow);
   if (onDismiss != null) onDismiss.run();
  });
  return popup;
 }
 private static void styleMenuRow(Activity a,TextView row,Item item,int ink,boolean recorded){
  boolean compact=item.kind!=Item.Kind.ACTION;
  boolean interactive=item.action!=null||item.kind==Item.Kind.OPTIONS;
  row.setText(item.title);
  row.setTypeface(font(a),item.kind==Item.Kind.NOTE?Typeface.ITALIC:Typeface.NORMAL);
  row.setTextColor(ink);
  row.setTextSize(compact?13:17);
  if(item.kind==Item.Kind.HEADING){
   row.setTextColor(MultiCam.GOLD);
   row.setTypeface(font(a),Typeface.BOLD);
   row.setLetterSpacing(.065f);
  }
  row.setGravity(recorded||row instanceof CheckBox?Gravity.LEFT|Gravity.CENTER_VERTICAL:Gravity.CENTER_VERTICAL);
  if(row instanceof Button&&!(row instanceof CheckBox)){
   row.setAllCaps(item.kind==Item.Kind.HEADING||item.kind==Item.Kind.OPTIONS);
   row.setMinWidth(0);
   row.setMinimumWidth(0);
  }
  if(interactive){
   row.setFocusable(true);
   row.setBackgroundResource(android.R.drawable.list_selector_background);
  }
  int vertical=dp(a,recorded?(compact?3:6):10);
  row.setPadding(dp(a,recorded?8:12),vertical,dp(a,recorded?8:12),vertical);
  int height=dp(a,compact?(interactive?30:22):(recorded?46:MapHud.TOUCH_DP));
  if(MultiCam.tablet(a))height+=dp(a,compact?6:5);
  row.setMinHeight(height);
  if(recorded&&row instanceof Button)row.setMinimumHeight(height);
  String visual=MultiCam.action(item.title,item.icon);
  if(visual!=null){
   Drawable drawable=menuIcon(a,visual);
   if(drawable!=null){
    int size=dp(a,23);
    drawable.setBounds(0,0,size,size);
    row.setCompoundDrawablePadding(dp(a,8));
    if(item.kind==Item.Kind.HEADING)row.setCompoundDrawables(null,null,drawable,null);
    else row.setCompoundDrawables(drawable,null,null,null);
   }
  }
 }

}
