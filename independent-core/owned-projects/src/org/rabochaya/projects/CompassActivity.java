package org.rabochaya.projects;
import android.app.Activity;import android.os.Bundle;import android.content.Context;import android.hardware.*;import android.view.*;import android.graphics.*;import android.widget.*;import java.util.Locale;
/** Magnetic compass independent of map position and all location providers. */
public final class CompassActivity extends Activity {
 private final NorthReference reference=new NorthReference();
 private MagneticHeading compass;private TextView status;private Dial dial;private double heading=Double.NaN;
 protected void onCreate(Bundle state){super.onCreate(state);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(12,12,12,12);root.setBackgroundColor(MultiCam.PAPER);setContentView(root);status=new TextView(this);status.setTextColor(0xffffffff);status.setTextSize(20);status.setText("Компас · магнитный север");root.addView(status);dial=new Dial(this);root.addView(dial,new LinearLayout.LayoutParams(-1,0,1));TextView help=new TextView(this);help.setTextColor(0xffffffff);help.setText("Держите телефон близко к горизонтали. Металл и магниты искажают показания. Направление на север выбирается в настройках. Поправка рассчитывается по центру карты.");root.addView(help);Button back=new Button(this);back.setText("Назад");back.setTextColor(MultiCam.INK);back.setBackgroundColor(MultiCam.TILE);back.setOnClickListener(v->finish());root.addView(back);compass=new MagneticHeading(this,this::updateHeading);}
 protected void onResume(){super.onResume();compass.start();}
 protected void onPause(){compass.stop();super.onPause();}
 private void updateHeading(double degrees,int accuracy,String reason){
  NorthReference.Reading selected=Double.isNaN(degrees)?null:reference.at(degrees,DisplayUnits.northMode(this),
    getIntent().getDoubleExtra("map_lat",Double.NaN),getIntent().getDoubleExtra("map_lon",Double.NaN));
  heading=selected==null?Double.NaN:selected.degrees;
  String text=selected==null?"Компас · "+reason:
    selected.label+": "+DisplayUnits.bearing(selected.degrees,DisplayUnits.bearingMode(this))
      +(accuracy==SensorManager.SENSOR_STATUS_UNRELIABLE?" · нужна калибровка":"");
  status.setText(text);dial.setContentDescription(text);dial.invalidate();
 }
 private final class Dial extends View {
  private final Paint paint=new Paint(3);Dial(Context context){super(context);setContentDescription("Магнитный компас");}
  protected void onDraw(Canvas canvas){super.onDraw(canvas);float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(getWidth(),getHeight())*.39f;paint.setColor(0xffe5eadd);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3);canvas.drawCircle(cx,cy,r,paint);double angle=Double.isNaN(heading)?0:heading;
   for(int degree=0;degree<360;degree+=10){double a=Math.toRadians(degree-angle);float sin=(float)Math.sin(a),cos=(float)Math.cos(a);paint.setColor(degree==0?0xffed6868:0xffe5eadd);canvas.drawLine(cx+sin*r*.87f,cy-cos*r*.87f,cx+sin*r,cy-cos*r,paint);if(degree%90==0){paint.setStyle(Paint.Style.FILL);paint.setTextSize(r*.16f);paint.setTextAlign(Paint.Align.CENTER);canvas.drawText(new String[]{"С","В","Ю","З"}[degree/90],cx+sin*r*.7f,cy-cos*r*.7f+r*.05f,paint);paint.setStyle(Paint.Style.STROKE);}}
   paint.setColor(0xfff0cf52);paint.setStyle(Paint.Style.FILL);canvas.drawCircle(cx,cy,5,paint);paint.setColor(0xfff0cf52);Path pointer=new Path();pointer.moveTo(cx,cy-r*.52f);pointer.lineTo(cx-r*.07f,cy-r*.37f);pointer.lineTo(cx+r*.07f,cy-r*.37f);pointer.close();canvas.drawPath(pointer,paint);
  }
 }
}
