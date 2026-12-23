package org.rabochaya.projects;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.widget.*;

/** v26.1 cas/cav chooser; draft edits are committed only by Save, Reset or a palette tap. */
public final class CanvasColorChooser {
    public interface Listener { void onColorChosen(int argb); }
    private static final int[] PALETTE = {
        0xffee1010,0xffff00ff,0xff800080,0xff0064ff,0xffadd8e6,0xff00ffff,
        0xff008000,0xff90ee90,0xffffff00,0xffffa500,0xff888888,0xff000000
    };
    private static final String[] NAMES = {
        "Красный","Пурпурный","Фиолетовый","Синий","Голубой","Бирюзовый",
        "Зелёный","Светло-зелёный","Жёлтый","Оранжевый","Серый","Чёрный"
    };
    private CanvasColorChooser() {}
    public static AlertDialog createDialog(Context context,int initial,int defaultColor,Listener listener) {
        LinearLayout form=new LinearLayout(context); form.setOrientation(LinearLayout.VERTICAL);
        float density=context.getResources().getDisplayMetrics().density;
        CanvasColorField field=new CanvasColorField(context,initial);
        field.setId(context.getResources().getIdentifier("canvas_color_field","id",context.getPackageName()));
        field.setPadding(Math.round(8*density),Math.round(8*density),Math.round(8*density),Math.round(14*density));
        form.addView(field,new LinearLayout.LayoutParams(-1,Math.round(200*density)));
        GridView palette=new GridView(context) {
            @Override protected void onMeasure(int widthSpec,int heightSpec) {
                int columns=Math.max(1,android.view.View.MeasureSpec.getSize(widthSpec)/Math.round(45*density));
                int height=((PALETTE.length+columns-1)/columns)*Math.round(45*density);
                super.onMeasure(widthSpec,android.view.View.MeasureSpec.makeMeasureSpec(height,android.view.View.MeasureSpec.EXACTLY));
            }
        };
        palette.setNumColumns(GridView.AUTO_FIT);palette.setColumnWidth(Math.round(45*density));
        palette.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);palette.setGravity(android.view.Gravity.CENTER);
        palette.setAdapter(new BaseAdapter() {
            public int getCount(){return PALETTE.length;}
            public Object getItem(int position){return PALETTE[position];}
            public long getItemId(int position){return position;}
            public android.view.View getView(int position,android.view.View convert,android.view.ViewGroup parent){
                ImageView swatch=new ImageView(context);
                android.graphics.drawable.Drawable circle=new android.graphics.drawable.Drawable(){
                    private final android.graphics.Paint paint=new android.graphics.Paint(3);
                    public void draw(android.graphics.Canvas canvas){
                        android.graphics.Rect b=getBounds();paint.setColor(PALETTE[position]);
                        paint.setShadowLayer(1.5f*density,density,density,0xff888888);
                        canvas.drawCircle(b.exactCenterX(),b.exactCenterY(),b.height()/3.5f,paint);
                    }
                    public void setAlpha(int value){paint.setAlpha(value);}
                    public void setColorFilter(android.graphics.ColorFilter filter){paint.setColorFilter(filter);}
                    public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
                };
                swatch.setImageDrawable(circle);swatch.setContentDescription(NAMES[position]);
                swatch.setLayerType(android.view.View.LAYER_TYPE_SOFTWARE,null);
                swatch.setLayoutParams(new AbsListView.LayoutParams(-1,Math.round(45*density)));return swatch;
            }
        });
        form.addView(palette,new LinearLayout.LayoutParams(-1,-2));
        TextView opacity=new TextView(context);
        SeekBar alpha=new SeekBar(context);
        alpha.setId(context.getResources().getIdentifier("canvas_color_alpha","id",context.getPackageName()));
        alpha.setContentDescription("Непрозрачность");alpha.setMax(255);alpha.setProgress(Color.alpha(initial));
        opacity.setText(Math.round(100f*alpha.getProgress()/255)+"\u202f% непрозрачн.");
        form.addView(opacity);form.addView(alpha);
        alpha.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
            public void onProgressChanged(SeekBar bar,int progress,boolean user){
                if(user){field.setOpacity(progress);opacity.setText(Math.round(100f*progress/255)+"\u202f% непрозрачн.");}
            }
        });
        ScrollView viewport=new ScrollView(context);
        viewport.setId(context.getResources().getIdentifier("canvas_color_scroll","id",context.getPackageName()));
        viewport.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(context).setTitle("Цвет").setView(viewport)
            .setPositiveButton("Сохранить",(d,w)->listener.onColorChosen((alpha.getProgress()<<24)|(field.getColor()&0xffffff)))
            .setNegativeButton("Отмена",null)
            .setNeutralButton("Сбросить",(d,w)->listener.onColorChosen(defaultColor)).create();
        palette.setOnItemClickListener((parent,view,position,id)->{listener.onColorChosen(PALETTE[position]);dialog.dismiss();});
        // Reference long press changes the field only; Save still takes alpha from its separate slider.
        palette.setOnItemLongClickListener((parent,view,position,id)->{field.setColor(PALETTE[position]);return true;});
        return dialog;
    }
}
