package org.rabochaya.projects;

import android.content.Context;
import android.graphics.*;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.View;

/** Independent translation of cay: saturation/value field and vertical hue strip. */
public final class CanvasColorField extends View {
    private final float[] hsv = new float[3];
    private final RectF field = new RectF(), hue = new RectF(), old = new RectF(), current = new RectF();
    private final Paint fill = new Paint(), outline = new Paint(3);
    private final int original;
    private int color, alpha, drag;
    // Exact 1x256 hue strip pixels from the v26.1 drawable, kept local to this component.
    private final Bitmap hueBitmap;
    private static final String HUE_PNG = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAEACAIAAAD9XIvPAAABZUlEQVQoz32QMZbcOBBDP/6MKDvZK+xJfP/jbCxqWnAgdk/bwQb1VAB+kVTx369/Jdhigm1NIgxhE3bJsN1MdssmGXeeu8qQbCY/JJv9K8c3dmVxt9leXhzWdRfbt3asOz+F+41wv7eJx1XP4lE8ixM8rjqLJ3GWVXWymBeHX9z9LB6tX+Tmlnf+1X8t/fWmH0s3eBUfa58Eab2ICT6KV/Diu38UD/AU2TEDrw070B3Zbr/jzjrQEf8Z+HPgjz2OgWPg9lafr2/8fOo9fmx12+PniPlA+jCchmk6hSmdhsNwSo9XDtP0eGNOk7uHQ57cSy/uxczXOa+cKcUklgoIEWr49kJsu3a6drt8wD75VhJ5fv/nTMCduIMjdz/gj9qJIzezwWLjTtyoI97eczb4AVrkrByXzMpZe9TOy86uuuSs17G841oz9ZrPOezKOSrvswevc5mVyc1w76hg1n8+99anpkJ+AxOc90l60y8aAAAAAElFTkSuQmCC";
    public CanvasColorField(Context context, int initial) {
        super(context);
        original = initial;
        byte[] bytes = Base64.decode(HUE_PNG, Base64.DEFAULT);
        hueBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        setMinimumWidth(dp(100)); setMinimumHeight(dp(200));
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        setContentDescription("Выбор оттенка, насыщенности и яркости");
        setColor(initial);
    }
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    public int getColor() { return color; }
    public void setColor(int value) {
        color = value; alpha = Color.alpha(value); Color.colorToHSV(value, hsv); invalidate();
    }
    public void setOpacity(int value) { alpha = value; color = Color.HSVToColor(alpha, hsv); invalidate(); }
    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        float left=getPaddingLeft(), top=getPaddingTop();
        float right=w-getPaddingRight()-dp(35)-dp(10);
        float bottom=h-getPaddingBottom()-dp(25)-dp(10);
        field.set(left,top,right,bottom);
        hue.set(right+dp(10),top,right+dp(10)+dp(35),bottom);
        old.set(left,bottom+dp(10),field.centerX()-dp(10)/2f,bottom+dp(10)+dp(25));
        current.set(field.centerX()+dp(10)/2f,bottom+dp(10),right,bottom+dp(10)+dp(25));
    }
    @Override protected void onDraw(Canvas canvas) {
        if(field.width()<=0 || field.height()<=0) return;
        Shader value = new LinearGradient(field.left,field.top,field.left,field.bottom,Color.WHITE,Color.BLACK,Shader.TileMode.CLAMP);
        Shader saturation = new LinearGradient(field.left,field.top,field.right,field.top,Color.WHITE,Color.HSVToColor(new float[]{hsv[0],1,1}),Shader.TileMode.CLAMP);
        fill.setShader(new ComposeShader(value,saturation,PorterDuff.Mode.MULTIPLY));
        canvas.drawRect(field,fill); fill.setShader(null);
        canvas.drawBitmap(hueBitmap,null,hue,fill);
        fill.setColor(original); canvas.drawRect(old,fill);
        fill.setColor(color); canvas.drawRect(current,fill);
        outline.setStyle(Paint.Style.STROKE); outline.setStrokeWidth(0); outline.setColor(Color.BLACK);
        canvas.drawRect(field,outline); canvas.drawRect(hue,outline);canvas.drawRect(old,outline);canvas.drawRect(current,outline);
        float x=field.left+hsv[1]*field.width(), y=field.top+(1-hsv[2])*field.height();
        float hy=hue.top+(1-hsv[0]/360)*hue.height();
        outline.setColor(Color.WHITE);outline.setStrokeWidth(dp(2));
        canvas.drawCircle(x,y,dp(5),outline);canvas.drawLine(hue.left,hy,hue.right,hy,outline);
        outline.setColor(Color.BLACK);outline.setStrokeWidth(dp(1));
        canvas.drawCircle(x,y,dp(5),outline);canvas.drawLine(hue.left,hy,hue.right,hy,outline);
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        float x=event.getX(), y=event.getY();
        if(event.getActionMasked()==MotionEvent.ACTION_DOWN) {
            drag=field.contains(x,y)?1:hue.contains(Math.round(x),Math.round(y))?2:0;
            if(drag!=0 && getParent()!=null) getParent().requestDisallowInterceptTouchEvent(true);
        }
        if(event.getActionMasked()==MotionEvent.ACTION_UP || event.getActionMasked()==MotionEvent.ACTION_CANCEL) { boolean active=drag!=0;drag=0;return active; }
        if(drag==0) return false;
        if(drag==1) { hsv[1]=clamp((x-field.left)/field.width(),1);hsv[2]=clamp(1-(y-field.top)/field.height(),1); }
        else hsv[0]=360*clamp(1-(y-hue.top)/hue.height(),0.9999f);
        color=Color.HSVToColor(alpha,hsv);invalidate();return true;
    }
    @Override protected android.os.Parcelable onSaveInstanceState() {
        android.os.Bundle state = new android.os.Bundle();
        state.putParcelable("view", super.onSaveInstanceState());
        state.putInt("color", color);
        return state;
    }
    @Override protected void onRestoreInstanceState(android.os.Parcelable saved) {
        if (!(saved instanceof android.os.Bundle)) {
            super.onRestoreInstanceState(saved);
            return;
        }
        android.os.Bundle state = (android.os.Bundle) saved;
        super.onRestoreInstanceState(state.getParcelable("view"));
        setColor(state.getInt("color", original));
    }
    private static float clamp(float value,float max) { return Math.max(0,Math.min(max,value)); }
}
