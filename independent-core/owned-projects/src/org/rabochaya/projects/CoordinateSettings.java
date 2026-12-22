package org.rabochaya.projects;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.IOException;
import java.util.Locale;

/** Shared coordinate presentation only; project XML always remains WGS84. */
public final class CoordinateSettings {
    private static volatile CoordinateCatalog catalogue;

    private CoordinateSettings() {}

    static String[] locationFormatNames() {
        String[] names=Coordinates.names();
        names[Coordinates.DD]="Широта/Долгота (Град.)";
        names[Coordinates.DM]="Широта/Долгота (Град. Мин.)";
        names[Coordinates.DMS]="Широта/Долгота (Град. Мин. Сек.)";
        return names;
    }

    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("coordinate-display",0);
    }
    public static int primary(Context context) {
        return valid(context,prefs(context).getInt("primary",Coordinates.DD),Coordinates.DD);
    }
    public static int secondary(Context context) {
        return valid(context,prefs(context).getInt("secondary",Coordinates.UTM),Coordinates.UTM);
    }
    private static int valid(Context context,int value,int fallback) {
        return value>=Coordinates.DD&&value<=Coordinates.MGRS||entry(context,value)!=null
            ||catalog(context).family(value)!=null?value:fallback;
    }

    static CoordinateCatalog catalog(Context context) {
        CoordinateCatalog read=catalogue;
        if(read!=null)return read;
        synchronized(CoordinateSettings.class) {
            if(catalogue==null) {
                try{catalogue=CoordinateCatalog.read(context.getAssets().open("coordinates/epsg.tsv"));}
                catch(IOException unavailable){catalogue=CoordinateCatalog.EMPTY;}
            }
            return catalogue;
        }
    }

    static CoordinateCatalog.Entry entry(Context context,int format) {
        return format<=Coordinates.MGRS?null:catalog(context).get(format);
    }

    static String name(Context context,int format) {
        if(format>Coordinates.MGRS){
            CoordinateCatalog.Family family=catalog(context).family(format);
            if(family!=null)return family.name;
        }
        CoordinateCatalog.Entry entry=entry(context,format);
        return entry==null?Coordinates.name(format):entry.title();
    }

    static String locationName(Context context,int format) {
        return format<=Coordinates.MGRS?locationFormatNames()[format]:name(context,format);
    }

    static Coordinates.Position parse(Context context,String text,int format) {
        CoordinateCatalog.Entry entry=entry(context,format);
        return entry==null?Coordinates.parse(text,format):entry.parse(text);
    }

    static Coordinates.Position parse(Context context,String text,int format,double lat,double lon) {
        if(format<=Coordinates.MGRS)return parse(context,text,format);
        CoordinateCatalog.Family family=catalog(context).family(format);
        if(family==null)return parse(context,text,format);
        CoordinateCatalog.Entry current=family.at(lat,lon);
        if(current!=null)try{return current.parse(text);}catch(IllegalArgumentException outside){/* Try an explicit other zone. */}
        Coordinates.Position found=null;
        double closest=Double.POSITIVE_INFINITY;
        for(CoordinateCatalog.Entry entry:family.variants){
            try{
                Coordinates.Position position=entry.parse(text);
                double distance=Math.hypot(position.lat-lat,Math.IEEEremainder(position.lon-lon,360)
                    *Math.cos(Math.toRadians(lat)));
                if(distance<closest){found=position;closest=distance;}
            }catch(IllegalArgumentException outside){/* The data belongs to another member of this family. */}
        }
        if(found==null)throw new IllegalArgumentException("Координаты вне области выбранной системы");
        return found;
    }

    static String display(Context context,double lat,double lon,int format) {
        try{
            if(format<=Coordinates.MGRS)return Coordinates.format(lat,lon,format);
            CoordinateCatalog.Entry entry=catalog(context).resolve(format,lat,lon);
            return entry==null?"вне диапазона выбранной системы":entry.format(lat,lon);
        }
        catch(IllegalArgumentException unavailable){return "вне диапазона выбранной системы";}
    }

    private static String panelName(Context context,int format,double latitude) {
        if(format>Coordinates.MGRS){
            CoordinateCatalog.Family family=catalog(context).family(format);
            return family==null?"EPSG:"+format:family.name;
        }
        if(format==Coordinates.UTM)return PolarGrid.applies(latitude)?"UPS":"UTM";
        if(format==Coordinates.MGRS)return "MGRS";
        return "WGS 84";
    }

    public static String panel(Context context,double lat,double lon,double zoom) {
        int first=primary(context),second=secondary(context);
        String result=panelName(context,first,lat)+": "+display(context,lat,lon,first)+String.format(Locale.US," · z%.1f",zoom);
        if(prefs(context).getBoolean("show_secondary",true))result+="\n"+panelName(context,second,lat)+": "+display(context,lat,lon,second);
        return result;
    }
}
