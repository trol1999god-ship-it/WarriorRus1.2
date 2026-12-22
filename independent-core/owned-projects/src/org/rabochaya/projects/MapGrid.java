package org.rabochaya.projects;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Draws local coordinate overlays without touching tile data or project objects. */
final class MapGrid {
    private static final double RADIUS = 6378137;
    private static final int SAMPLES = 32;
    private static final double MIN_FIXED_CELL_PIXELS = 8;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private DashPathEffect dashed;
    private int divisions=6, pattern, stepMetres;
    private boolean minorLabels,opaque;
    private double cx, cy, world;
    private float width, height, inset, stroke;
    private Cdr18Writer.Layer printLayer;
    private GridEdgeCodes edgeCodes;
    private final List<double[]> printPath = new ArrayList<>();
    private final List<Double> printSegment = new ArrayList<>();

    void setAppearance(int density,int pattern,boolean minorLabels,int stepMetres) {
        divisions = density == 0 ? 3 : density == 2 ? 9 : 6;
        this.pattern = pattern;
        this.minorLabels = minorLabels;
        this.stepMetres = stepMetres == 1000 || stepMetres == 2000 || stepMetres == 5000 ? stepMetres : 0;
    }

    boolean needsPolarCatalog(double latitude) {
        return stepMetres > 0 && (latitude < -80 || latitude >= 84);
    }

    private int gridFormat(int format, CoordinateCatalog catalog, double latitude) {
        if (format < 0 || stepMetres == 0) return format;
        CoordinateCatalog.Entry entry = catalog.resolve(format,latitude,MapMath.lon(cx));
        if(catalog.family(format)!=null)return format;
        if (entry != null && !entry.geographic) return format;
        if (needsPolarCatalog(latitude)) return latitude < 0 ? 32761 : 32661;
        return format <= Coordinates.MGRS && format >= Coordinates.UTM ? format : Coordinates.UTM;
    }

    void draw(Canvas canvas, double cx, double cy, double world, int width, int height,
              float density, Typeface font, int primary, int secondary, CoordinateCatalog catalog,
              boolean radiusRuler,int distanceMode,boolean opaque) {
        if (width <= 0 || height <= 0) return;
        this.opaque=opaque;
        this.cx = cx;
        this.cy = cy;
        this.world = world;
        this.width = width;
        this.height = height;
        inset = 4 * density;
        stroke = opaque ? 1.4f : Math.max(1,density);
        paint.setStrokeWidth(stroke);
        paint.setTextSize(11 * density);
        paint.setTypeface(font);
        if (dashed == null) dashed = new DashPathEffect(new float[]{6*density,4*density},0);
        double latitude = MapMath.lat(cy);
        primary = gridFormat(primary, catalog, latitude);
        secondary = gridFormat(secondary, catalog, latitude);
        if (primary >= 0) drawGrid(canvas, primary, catalog, false, false);
        if (secondary >= 0 && secondary != primary) {
            boolean sameProjection = primary >= 0 && primary<=Coordinates.MGRS && secondary<=Coordinates.MGRS
                && (primary < Coordinates.UTM)==(secondary < Coordinates.UTM);
            drawGrid(canvas, secondary, catalog, true, sameProjection);
        }
        if (radiusRuler) drawRuler(canvas,distanceMode);
    }

    void printable(Cdr18Writer.Layer layer, double cx, double cy, double world, int width, int height,
                   float density, Typeface font, int primary, int secondary, CoordinateCatalog catalog) {
        printLayer = layer;
        try {
            draw(new Canvas(), cx, cy, world, width, height, density, font, primary, secondary, catalog,
                    false, 0, true);
        } finally {
            printLayer = null;
            printPath.clear();
            printSegment.clear();
        }
    }

    void printableCodes(Canvas canvas,Cdr18Writer.Layer layer,double cx,double cy,double world,int width,int height,
                        float density,Typeface font,int format,CoordinateCatalog catalog) {
        GridEdgeCodes codes=new GridEdgeCodes(width,height);
        edgeCodes=codes;
        try {
            draw(new Canvas(),cx,cy,world,width,height,density,font,format,-1,catalog,false,0,true);
        } finally {
            edgeCodes=null;
        }
        codes.draw(canvas,layer,font);
    }

    private void beginPath() {
        path.rewind();
        if (printLayer != null) {
            printPath.clear();
            printSegment.clear();
        }
    }

    private void pathPoint(float x, float y, boolean connected) {
        if(edgeCodes!=null)edgeCodes.point(x,y,connected);
        if (connected) path.lineTo(x, y);
        else path.moveTo(x, y);
        if (printLayer != null) {
            if (!connected) finishSegment();
            printSegment.add((double) x);
            printSegment.add((double) y);
        }
    }

    private void finishSegment() {
        if (printSegment.size() >= 4) {
            double[] points = new double[printSegment.size()];
            for (int i = 0; i < points.length; i++) points[i] = printSegment.get(i);
            printPath.add(points);
        }
        printSegment.clear();
    }

    private void drawPath(Canvas canvas) {
        if(edgeCodes!=null)return;
        if (printLayer == null) {
            canvas.drawPath(path, paint);
        } else {
            finishSegment();
            if (!printPath.isEmpty()) printLine(new ArrayList<>(printPath));
        }
    }

    private void printLine(List<double[]> paths) {
        printLayer.items.add(Cdr18Writer.grid(paths, paint.getColor(), paint.getStrokeWidth(),
                paint.getPathEffect() != null));
    }

    private void drawGrid(Canvas canvas,int format,CoordinateCatalog catalog,boolean secondary,boolean labelsOnly) {
        paint.setColor(secondary ? 0xfff0d99a : 0xffcbe9fa);
        paint.setPathEffect(pattern == 2 || (pattern == 0 && secondary) ? dashed : null);
        if (format < Coordinates.UTM) drawGeographic(canvas,format,secondary,labelsOnly);
        else if(format<=Coordinates.MGRS)drawProjected(canvas,format,secondary,labelsOnly);
        else {
            CoordinateCatalog.Entry entry=catalog.resolve(format,MapMath.lat(cy),MapMath.lon(cx));
            if(entry!=null)drawRegisteredGrid(canvas,entry,secondary);
        }
    }

    private void drawRegisteredGrid(Canvas canvas,CoordinateCatalog.Entry entry,boolean secondary) {
        double[] centre;
        try{centre=entry.xy(MapMath.lat(cy),MapMath.lon(cx));}
        catch(IllegalArgumentException outside){return;}
        double[] reach=new double[2];
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++) {
            double worldX=cx+x*width/(2*world),worldY=cy+y*height/(2*world);
            try {
                double[] edge=entry.xy(MapMath.lat(Math.max(0,Math.min(1,worldY))),MapMath.lon(worldX-Math.floor(worldX)));
                double dx=edge[0]-centre[0];
                if(entry.geographic)dx=Math.IEEEremainder(dx,360);
                reach[0]=Math.max(reach[0],Math.abs(dx));
                reach[1]=Math.max(reach[1],Math.abs(edge[1]-centre[1]));
            }catch(IllegalArgumentException outside){continue;}
        }
        if(reach[0]==0||reach[1]==0)return;
        double fixedInterval = stepMetres > 0 ? stepMetres / entry.unitScale : 0;
        if (fixedInterval > 0 && (width * fixedInterval < 2 * reach[0] * MIN_FIXED_CELL_PIXELS
                || height * fixedInterval < 2 * reach[1] * MIN_FIXED_CELL_PIXELS)) return;
        for(int axis=0;axis<2;axis++) {
            double span=reach[axis]*1.3, interval=fixedInterval>0?fixedInterval:step(2*span/divisions);
            long first=(long)Math.ceil((centre[axis]-span)/interval),last=(long)Math.floor((centre[axis]+span)/interval);
            for(long n=first;n<=last&&(fixedInterval>0||n-first<24);n++)
                registeredLine(canvas,entry,n*interval,centre[1-axis],reach[1-axis]*1.5,axis==0,secondary);
        }
    }

    private void registeredLine(Canvas canvas,CoordinateCatalog.Entry entry,double fixed,double other,
                                double reach,boolean east,boolean secondary) {
        if(edgeCodes!=null)edgeCodes.line(east,fixed,!entry.geographic);
        beginPath();
        boolean segment=false,labelled=false;
        float labelX=0,labelY=0,lastX=0;
        for(int i=0;i<=SAMPLES;i++) {
            double varying=other+reach*(2.0*i/SAMPLES-1),x=east?fixed:varying,y=east?varying:fixed;
            if(entry.geographic)x=Math.IEEEremainder(x,360);
            try {
                Coordinates.Position point=entry.inverse(x,y);
                float px=pixelX(MapMath.delta(MapMath.x(point.lon),cx)),py=pixelY(MapMath.y(point.lat));
                pathPoint(px,py,segment&&Math.abs(px-lastX)<width);
                lastX=px;segment=true;
                if((!labelled||secondary)&&px>=inset&&px<width-inset&&py>paint.getTextSize()&&py<height-inset) {
                    labelX=px;labelY=py;labelled=true;
                }
            }catch(IllegalArgumentException outside){segment=false;}
        }
        paint.setStyle(Paint.Style.STROKE);
        drawPath(canvas);
        if(labelled) {
            if(east&&entry.geographic)fixed=Math.IEEEremainder(fixed,360);
            String text=entry.gridLabel(fixed,east);
            label(canvas,text,Math.max(inset,Math.min(labelX+inset,width-paint.measureText(text)-inset)),labelY-inset);
        }
    }

    private static double step(double minimum) {
        double order = Math.pow(10,Math.floor(Math.log10(minimum)));
        double ratio = minimum / order;
        return order * (ratio <= 1 ? 1 : ratio <= 2 ? 2 : ratio <= 5 ? 5 : 10);
    }

    private void drawGeographic(Canvas canvas,int format,boolean secondary,boolean labelsOnly) {
        double west = (cx-width/(2*world))*360-180, east = (cx+width/(2*world))*360-180;
        double top = Math.max(0,cy-height/(2*world)), bottom = Math.min(1,cy+height/(2*world));
        if (bottom <= top) return;
        double north = MapMath.lat(top), south = MapMath.lat(bottom);
        double lonStep = step((east-west)/divisions), latStep = step((north-south)/divisions);
        float topPixel = pixelY(top), bottomPixel = pixelY(bottom);

        double minorLon = lonStep/2, minorLat = latStep/2;
        int color=paint.getColor();
        paint.setAlpha(opaque?255:95);
        for(long n=(long)Math.ceil(west/minorLon);n*minorLon<=east;n++){
            if(n%2==0)continue;
            double lon=n*minorLon;
            float x=pixelX((lon+180)/360-cx);
            if(!labelsOnly)line(canvas,x,topPixel,x,bottomPixel);
            if(minorLabels)label(canvas,Coordinates.gridAngle(MapMath.lon(MapMath.x(lon)),false,format,precision(minorLon)),
                x+inset,secondary?bottomPixel-inset:topPixel+paint.getTextSize()+inset);
        }
        for(long n=(long)Math.ceil(south/minorLat);n*minorLat<=north;n++){
            if(n%2==0)continue;
            double lat=n*minorLat;
            float y=pixelY(MapMath.y(lat));
            if(!labelsOnly)line(canvas,0,y,width,y);
            if(minorLabels){
                String text=Coordinates.gridAngle(lat,true,format,precision(minorLat));
                label(canvas,text,secondary?width-paint.measureText(text)-inset:inset,y-inset);
            }
        }
        paint.setColor(color);
        for (double lon = Math.ceil(west/lonStep)*lonStep; lon <= east; lon += lonStep) {
            float x = pixelX((lon+180)/360-cx);
            if (!labelsOnly) line(canvas,x,topPixel,x,bottomPixel);
            label(canvas,Coordinates.gridAngle(MapMath.lon(MapMath.x(lon)),false,format,precision(lonStep)),
                  x+inset,secondary?bottomPixel-inset:topPixel+paint.getTextSize()+inset);
        }
        for (double lat = Math.ceil(south/latStep)*latStep; lat <= north; lat += latStep) {
            float y = pixelY(MapMath.y(lat));
            if (!labelsOnly) line(canvas,0,y,width,y);
            String text=Coordinates.gridAngle(lat,true,format,precision(latStep));
            label(canvas,text,secondary?width-paint.measureText(text)-inset:inset,y-inset);
        }
    }

    private static int precision(double step) {
        int digits=Math.max(0,Math.min(8,(int)Math.ceil(-Math.log10(step))));
        double scaled=step*Math.pow(10,digits);
        return Math.min(8,Math.abs(scaled-Math.rint(scaled))>1e-8?digits+1:digits);
    }

    private void drawProjected(Canvas canvas,int format,boolean secondary,boolean labelsOnly) {
        double lat = MapMath.lat(cy);
        if (lat < -80 || lat >= 84) return;
        Coordinates.Grid centre = Coordinates.toUtm(lat,MapMath.lon(cx));
        double metresPerPixel = Math.cos(Math.toRadians(lat))*2*Math.PI*RADIUS/world;
        boolean fixed = stepMetres > 0;
        if (fixed && stepMetres < metresPerPixel * MIN_FIXED_CELL_PIXELS) return;
        double interval = fixed ? stepMetres : step(Math.max(width,height)*metresPerPixel/divisions);
        double reach = Math.min(2000000,Math.hypot(width,height)*metresPerPixel);
        for (boolean easting : new boolean[]{true,false}) {
            double origin=easting?centre.easting:centre.northing;
            double other=easting?centre.northing:centre.easting;
            double spacing=fixed?interval:interval/2;
            int color=paint.getColor();
            for(long n=(long)Math.ceil((origin-reach)/spacing);n*spacing<=origin+reach;n++) {
                boolean auxiliary=!fixed&&n%2!=0;
                paint.setColor(color);
                if(auxiliary)paint.setAlpha(opaque?255:95);
                projectedLine(canvas,centre,format,easting,n*spacing,other,reach,secondary,labelsOnly,!auxiliary||minorLabels);
            }
            paint.setColor(color);
        }
    }

    private void projectedLine(Canvas canvas,Coordinates.Grid centre,int format,boolean easting,
                               double fixed,double origin,double reach,boolean secondary,boolean labelsOnly,
                               boolean showLabel) {
        if(edgeCodes!=null)edgeCodes.line(easting,fixed,showLabel);
        beginPath();
        boolean segment=false;
        float labelX=0,labelY=0;
        Coordinates.Position labelled=null;
        for(int i=0;i<=SAMPLES;i++){
            double varying=origin+reach*(2.0*i/SAMPLES-1);
            try{
                Coordinates.Position point=Coordinates.fromUtm(new Coordinates.Grid(centre.zone,centre.north,
                        easting?fixed:varying,easting?varying:fixed));
                if(Coordinates.zone(point.lat,point.lon)!=centre.zone){segment=false;continue;}
                float x=pixelX(MapMath.delta(MapMath.x(point.lon),cx)), y=pixelY(MapMath.y(point.lat));
                pathPoint(x,y,segment);
                segment=true;
                if(showLabel&&x>=inset&&x<width-inset&&y>=paint.getTextSize()&&y<height-inset
                    &&(labelled==null||secondary)){
                    labelX=x;
                    labelY=y;
                    labelled=point;
                }
            }catch(IllegalArgumentException outside){segment=false;}
        }
        if(!labelsOnly){
            paint.setStyle(Paint.Style.STROKE);
            drawPath(canvas);
        }
        if(labelled!=null){
            String text=format==Coordinates.MGRS
                ? Coordinates.mgrs(labelled.lat,labelled.lon,3)
                : Math.round(fixed)+(easting?" E":" N");
            label(canvas,text,Math.max(inset,Math.min(labelX+inset,width-paint.measureText(text)-inset)),labelY-inset);
        }
    }

    private void drawRuler(Canvas canvas,int distanceMode) {
        double metresPerPixel=Math.cos(Math.toRadians(MapMath.lat(cy)))*2*Math.PI*RADIUS/world;
        double interval=step(Math.min(width,height)*metresPerPixel/8);
        paint.setPathEffect(null);
        for(int i=1;i<=3;i++){
            double metres=i*interval;
            float radius=(float)(metres/metresPerPixel);
            if(radius>=Math.min(width,height)/2)break;
            paint.setColor(0xffcbe9fa);
            paint.setStyle(Paint.Style.STROKE);
            path.rewind();
            double lat=Math.toRadians(MapMath.lat(cy)), angle=metres/RADIUS;
            for(int j=0;j<=64;j++){
                double bearing=j*Math.PI/32;
                double target=Math.asin(Math.sin(lat)*Math.cos(angle)+Math.cos(lat)*Math.sin(angle)*Math.cos(bearing));
                double lonDelta=Math.atan2(Math.sin(bearing)*Math.sin(angle)*Math.cos(lat),
                    Math.cos(angle)-Math.sin(lat)*Math.sin(target));
                float x=pixelX(lonDelta/(2*Math.PI)), y=pixelY(MapMath.y(Math.toDegrees(target)));
                if(j==0)path.moveTo(x,y);else path.lineTo(x,y);
            }
            path.close();
            canvas.drawPath(path,paint);
            if(i==3||(i+1)*interval/metresPerPixel>=Math.min(width,height)/2)
                rulerDirections(canvas,lat,angle);
            String text=DisplayUnits.scaleLabel(metres,DisplayUnits.scaleUnit(metres,distanceMode));
            label(canvas,text,width/2+inset,height/2-radius-inset);
        }
    }

    private void rulerDirections(Canvas canvas,double latitude,double angle) {
        String[] directions={"С","В","Ю","З"};
        float cx=(float)(width/2),cy=(float)(height/2);
        for(int tick=0;tick<8;tick++) {
            double bearing=tick*Math.PI/4;
            double target=Math.asin(Math.sin(latitude)*Math.cos(angle)
                +Math.cos(latitude)*Math.sin(angle)*Math.cos(bearing));
            double lonDelta=Math.atan2(Math.sin(bearing)*Math.sin(angle)*Math.cos(latitude),
                Math.cos(angle)-Math.sin(latitude)*Math.sin(target));
            float x=pixelX(lonDelta/(2*Math.PI)),y=pixelY(MapMath.y(Math.toDegrees(target)));
            double length=Math.hypot(x-cx,y-cy);
            if(length<1)continue;
            float ux=(float)((x-cx)/length),uy=(float)((y-cy)/length);
            boolean cardinal=tick%2==0;
            float reach=(cardinal?2:1)*inset;
            line(canvas,x-ux*reach,y-uy*reach,x+ux*inset,y+uy*inset);
            if(cardinal) {
                String name=directions[tick/2];
                float textX=x+ux*4*inset-paint.measureText(name)/2;
                float textY=y+uy*4*inset+paint.getTextSize()/3;
                if(textX>=0&&textX+paint.measureText(name)<=width&&textY>=paint.getTextSize()&&textY<=height)
                    label(canvas,name,textX,textY);
            }
        }
    }

    private void line(Canvas canvas,float x,float y,float otherX,float otherY) {
        paint.setStyle(Paint.Style.STROKE);
        if (printLayer == null) canvas.drawLine(x,y,otherX,otherY,paint);
        else printLine(Collections.singletonList(new double[]{x,y,otherX,otherY}));
    }

    private void label(Canvas canvas,String text,float x,float y) {
        int color=paint.getColor();
        if (printLayer != null) {
            printLayer.items.add(Cdr18Writer.text(text,x,y,paint.getTextSize(),color));
            return;
        }
        android.graphics.PathEffect effect=paint.getPathEffect();
        paint.setPathEffect(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3*stroke);
        paint.setColor((color&0xff000000)|0x16344b);
        canvas.drawText(text,x,y,paint);
        paint.setStrokeWidth(stroke);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        canvas.drawText(text,x,y,paint);
        paint.setPathEffect(effect);
    }

    private float pixelX(double delta){return (float)(width/2+delta*world);}
    private float pixelY(double y){return (float)(height/2+(y-cy)*world);}
}
