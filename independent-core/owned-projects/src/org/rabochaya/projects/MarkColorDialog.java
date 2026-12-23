package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** HSV picker shared by the mark actions. The project is changed only on OK. */
final class MarkColorDialog {
 interface Confirm { void accept(Integer color); }
 private static final int[] SWATCHES={0xffff0000,0xffff00ff,0xff800080,0xff0000ff,
   0xffbde6ff,0xff00ffff,0xff008000,0xff90ee90,0xffffff00,0xffffa500,0xff808080,0xff000000};
 private static final String[] NAMES={"Красный","Пурпурный","Фиолетовый","Синий","Голубой",
   "Бирюзовый","Зелёный","Светло-зелёный","Жёлтый","Оранжевый","Серый","Чёрный"};
 private static final int[] HUES={Color.RED,Color.MAGENTA,Color.BLUE,Color.CYAN,Color.GREEN,Color.YELLOW,Color.RED};

 private final Activity owner;
 private final float[] hsv=new float[3];
 private final int original,fallback;
 private boolean reset;
 private int opacity;
 private View selected;
 private ColorSurface saturation,hue;
 private TextView opacityLabel;

 MarkColorDialog(Activity owner,int color,int fallback){
  this.owner=owner;
  original=color;
  this.fallback=fallback;
  opacity=Color.alpha(color);
  Color.colorToHSV(color,hsv);
 }

 void show(Confirm confirm){
  show(confirm,false);
 }

 void show(Confirm confirm,boolean immediateChoice){
  LinearLayout fields=new LinearLayout(owner);
  fields.setOrientation(LinearLayout.VERTICAL);
  fields.setPadding(dp(20),dp(8),dp(20),0);
  android.widget.ScrollView scroll=new android.widget.ScrollView(owner);
  scroll.addView(fields);
  AlertDialog dialog=WorkspaceUi.recordedSettingsDialog(owner,WorkspaceUi.recordedSettingsBuilder(owner)
    .setTitle("Цвет").setView(scroll).setNeutralButton("Сбросить",null)
    .setNegativeButton("Отмена",null).setPositiveButton("OK",(d,w)->{
     int chosen=Color.HSVToColor(opacity,hsv);
     if(reset||immediateChoice||chosen!=original)confirm.accept(reset?null:chosen);
    }));
  LinearLayout spectrum=new LinearLayout(owner);
  saturation=new ColorSurface(false,"Насыщенность и яркость");
  hue=new ColorSurface(true,"Тон");
  spectrum.addView(saturation,new LinearLayout.LayoutParams(0,-1,1));
  LinearLayout.LayoutParams strip=new LinearLayout.LayoutParams(dp(24),-1);
  strip.leftMargin=dp(6);
  spectrum.addView(hue,strip);
  View window=owner.getWindow().getDecorView();
  int spectrumHeight=dp(100);
  if(window.getWidth()>window.getHeight())
   spectrumHeight=Math.max(spectrumHeight,Math.min(window.getHeight()/4,(window.getWidth()*2/3-dp(70))/3));
  fields.addView(spectrum,new LinearLayout.LayoutParams(-1,spectrumHeight));

  LinearLayout samples=new LinearLayout(owner);
  View before=new View(owner);
  before.setBackgroundColor(original);
  selected=new View(owner);
  samples.addView(before,new LinearLayout.LayoutParams(0,-1,1));
  LinearLayout.LayoutParams after=new LinearLayout.LayoutParams(0,-1,1);
  after.leftMargin=dp(5);
  samples.addView(selected,after);
  LinearLayout.LayoutParams sampleSize=new LinearLayout.LayoutParams(-1,dp(16));
  sampleSize.topMargin=dp(6);
  sampleSize.bottomMargin=dp(8);
  fields.addView(samples,sampleSize);

  LinearLayout row=null;
  int columns=owner.getResources().getConfiguration().screenWidthDp>=600?11:6;
  for(int index=0;index<SWATCHES.length;index++){
   if(index%columns==0){
    row=new LinearLayout(owner);
    row.setWeightSum(columns);
    fields.addView(row,new LinearLayout.LayoutParams(-1,dp(30)));
   }
   int color=SWATCHES[index];
   TextView chip=new TextView(owner);
   chip.setContentDescription(NAMES[index]);
   chip.setGravity(Gravity.CENTER);
   chip.setBackground(WorkspaceUi.panel(owner,0xff39472f,MultiCam.LINE,2));
   GradientDrawable dot=new GradientDrawable();
   dot.setShape(GradientDrawable.OVAL);
   dot.setColor(color);
   dot.setBounds(0,0,dp(11),dp(11));
   chip.setCompoundDrawables(null,null,null,dot);
   chip.setPadding(0,0,0,dp(7));
   LinearLayout.LayoutParams space=new LinearLayout.LayoutParams(0,-1,1);
   space.setMargins(dp(2),dp(2),dp(2),dp(2));
   row.addView(chip,space);
   chip.setOnClickListener(v->{
    if(immediateChoice){
     dialog.dismiss();
     confirm.accept(color);
    }else{
     reset=false;
     Color.colorToHSV(color,hsv);
     refresh();
    }
   });
  }

  opacityLabel=new TextView(owner);
  opacityLabel.setTextColor(0xffeff2e9);
  opacityLabel.setTextSize(12);
  fields.addView(opacityLabel);
  SeekBar alpha=new SeekBar(owner);
  alpha.setContentDescription("Непрозрачность цвета");
  alpha.setMax(255);
  alpha.setProgress(opacity);
  ColorStateList gold=ColorStateList.valueOf(MultiCam.GOLD);
  alpha.setProgressTintList(gold);
  alpha.setThumbTintList(gold);
  fields.addView(alpha,new LinearLayout.LayoutParams(-1,dp(36)));
  alpha.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   @Override public void onProgressChanged(SeekBar bar,int value,boolean user){if(user)reset=false;opacity=value;refresh();}
   @Override public void onStartTrackingTouch(SeekBar bar){}
   @Override public void onStopTrackingTouch(SeekBar bar){}
  });
  refresh();

  WorkspaceUi.showDialog(owner,dialog);
  WorkspaceUi.fitRecordedDialogOnWideMap(owner,dialog);
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(MultiCam.INK);
  dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
   if(immediateChoice){
    dialog.dismiss();
    confirm.accept(null);
    return;
   }
   reset=true;
   Color.colorToHSV(fallback,hsv);
   opacity=Color.alpha(fallback);
   alpha.setProgress(opacity);
   refresh();
  });
 }

 private void refresh(){
  selected.setBackgroundColor(Color.HSVToColor(opacity,hsv));
  opacityLabel.setText(Math.round(opacity*100f/255)+" % непрозрачности");
  saturation.invalidate();
  hue.invalidate();
 }

 private int dp(int value){return WorkspaceUi.dp(owner,value);}

 private final class ColorSurface extends View {
  private final boolean hueStrip;
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final float[] fullHue={0,1,1};
  ColorSurface(boolean hueStrip,String description){
   super(owner);
   this.hueStrip=hueStrip;
   setContentDescription(description);
  }

  @Override protected void onDraw(Canvas canvas){
   int width=getWidth(),height=getHeight();
   if(width==0||height==0)return;
   if(hueStrip){
    paint.setShader(new LinearGradient(0,0,0,height,HUES,null,Shader.TileMode.CLAMP));
    canvas.drawRect(0,0,width,height,paint);
   }else{
    fullHue[0]=hsv[0];
    paint.setShader(new LinearGradient(0,0,width,0,Color.WHITE,Color.HSVToColor(fullHue),Shader.TileMode.CLAMP));
    canvas.drawRect(0,0,width,height,paint);
    paint.setShader(new LinearGradient(0,0,0,height,Color.TRANSPARENT,Color.BLACK,Shader.TileMode.CLAMP));
    canvas.drawRect(0,0,width,height,paint);
   }
   paint.setShader(null);
   paint.setColor(Color.WHITE);
   paint.setStyle(Paint.Style.STROKE);
   if(hueStrip){
    float position=hsv[0]==0?0:height*(1-hsv[0]/360);
    canvas.drawRect(1,position-dp(2),width-1,position+dp(2),paint);
   }else canvas.drawCircle(width*hsv[1],height*(1-hsv[2]),dp(4),paint);
   paint.setStyle(Paint.Style.FILL);
  }

  @Override public boolean onTouchEvent(MotionEvent event){
   int action=event.getActionMasked();
   if(action==MotionEvent.ACTION_CANCEL)return true;
   if(action==MotionEvent.ACTION_DOWN)getParent().requestDisallowInterceptTouchEvent(true);
   if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP){
    reset=false;
    float y=(float)MapMath.clamp(event.getY()/getHeight(),0,1);
    if(hueStrip)hsv[0]=Math.min(359.99f,360*(1-y));
    else{
     hsv[1]=(float)MapMath.clamp(event.getX()/getWidth(),0,1);
     hsv[2]=1-y;
    }
    refresh();
   }
   return true;
  }
 }
}
