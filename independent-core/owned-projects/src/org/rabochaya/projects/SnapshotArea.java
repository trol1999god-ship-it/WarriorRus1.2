package org.rabochaya.projects;

/** An unrotated Web Mercator export footprint at a requested tile level. */
final class SnapshotArea {
    private static final double MAX_LAT=85.0511287798066;
    final int zoom,width,height;
    final double left,top,right,bottom,world;

    SnapshotArea(double west,double south,double east,double north,int zoom) {
        if(!(west>=-180&&west<=180&&east>=-180&&east<=180&&south>=-MAX_LAT-1e-8
                &&north<=MAX_LAT+1e-8&&south<north&&west!=east&&zoom>=0&&zoom<=23))
            throw new IllegalArgumentException("Проверьте границы области и уровень от 0 до 23");
        double span=east-west;
        if(span<0)span+=360;
        if(!(span>0))throw new IllegalArgumentException("Выберите область с ненулевой шириной");
        this.zoom=zoom;
        world=256.0*(1<<zoom);
        left=(west+180)/360;
        right=left+span/360;
        top=MapMath.clamp(MapMath.y(Math.min(MAX_LAT,north)),0,1);
        bottom=MapMath.clamp(MapMath.y(Math.max(-MAX_LAT,south)),0,1);
        width=(int)Math.ceil((right-left)*world);
        height=(int)Math.ceil((bottom-top)*world);
        if(width<1||height<1||(long)width*height>24_000_000||width>12_000||height>12_000)
            throw new IllegalArgumentException("Снимок слишком большой. Уменьшите область или уровень детализации");
    }
}
