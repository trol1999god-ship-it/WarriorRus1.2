package org.rabochaya.projects;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Read-only snapshot of horizontal CRS and explicit, offline transformation operations. */
final class CoordinateCatalog {
    static final CoordinateCatalog EMPTY=new CoordinateCatalog(Collections.emptyMap());
    private static final int AUTO=10_000_000;
    private static final Pattern ZONAL_SUFFIX=Pattern.compile(
        "^(.*?)(?:,?\\s+(?:zone|зона|меридиан|central meridian|CM|fuseau)\\s+)(?:[0-9]+(?:[.,][0-9]+)?[NSEW]?|[IVX]+)(.*)$",
        Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
    private final Map<Integer,Entry> entries;
    private final Map<Integer,Family> families=new LinkedHashMap<>();
    private final Map<Integer,Family> autoByMember=new LinkedHashMap<>();

    private CoordinateCatalog(Map<Integer,Entry> entries) {
        this.entries=Collections.unmodifiableMap(entries);
        Map<String,List<Entry>> groups=new LinkedHashMap<>();
        for(Entry entry:entries.values()) {
            Matcher variant=ZONAL_SUFFIX.matcher(entry.name);
            if(entry.geographic||!variant.matches())continue;
            String name=variant.group(1).trim();
            String variantName=entry.name.substring(variant.end(1),variant.start(2));
            boolean meridian=variantName.matches("(?iu).*(меридиан|meridian|\\bCM\\b).*");
            if(name.equals("СК-42 / Гаусс — Крюгер")&&meridian)continue;
            String family=(name+(meridian?" · без номера зоны":"")+" "+variant.group(2).trim()).trim();
            List<Entry> group=groups.get(family);
            if(group==null){group=new ArrayList<>();groups.put(family,group);}
            group.add(entry);
        }
        for(Map.Entry<String,List<Entry>> group:groups.entrySet()){
            if(group.getValue().size()<2)continue;
            Family family=new Family(group.getKey(),group.getValue());
            families.put(family.code,family);
            for(Entry entry:family.variants)autoByMember.put(entry.code,family);
        }
        Family sk42=autoByMember.get(28407);
        if(sk42!=null)for(Entry entry:entries.values())
            if(entry.name.startsWith("СК-42 / Гаусс — Крюгер, меридиан "))autoByMember.put(entry.code,sk42);
    }

    static final class Family {
        final int code;
        final String name;
        final List<Entry> variants;

        Family(String name,List<Entry> variants) {
            this.name=name;
            this.variants=Collections.unmodifiableList(new ArrayList<>(variants));
            int first=Integer.MAX_VALUE;
            for(Entry entry:variants)first=Math.min(first,entry.code);
            code=AUTO+first;
        }

        Entry at(double lat,double lon) {
            Entry best=null;
            double distance=Double.POSITIVE_INFINITY;
            for(Entry entry:variants){
                if(!entry.contains(lat,lon))continue;
                double score=entry.meridianDistance(lon);
                if(score<distance||score==distance&&best!=null&&entry.accuracy>=0
                    &&(best.accuracy<0||entry.accuracy<best.accuracy)){
                    best=entry;
                    distance=score;
                }
            }
            return best;
        }
    }

    static CoordinateCatalog read(InputStream input)throws IOException {
        Map<Integer,Entry> entries=new LinkedHashMap<>();
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(input,StandardCharsets.UTF_8))) {
            for(String line;(line=reader.readLine())!=null;) {
                if(line.startsWith("#"))continue;
                Entry entry=new Entry(line.split("\t",-1));
                if(entries.put(entry.code,entry)!=null)throw new IOException("Повтор EPSG:"+entry.code);
            }
        }catch(IllegalArgumentException malformed) {
            throw new IOException("Повреждён каталог EPSG",malformed);
        }
        return new CoordinateCatalog(entries);
    }

    Entry get(int code) {return entries.get(code);}
    Family family(int code){return families.get(code);}
    Family familyForEntry(int code){return autoByMember.get(code);}
    Entry resolve(int code,double lat,double lon){
        Family family=family(code);
        return family==null?get(code):family.at(lat,lon);
    }

    List<Entry> search(String query) {
        String needle=searchForm(query).trim();
        String compact=needle.replace(" ","");
        String code=compact.startsWith("epsg")?compact.substring(4):compact;
        if(code.matches("\\d{4,8}")) {
            Entry exact=entries.get(Integer.parseInt(code));
            if(exact!=null)return Collections.singletonList(exact);
        }
        String[] parts=needle.split("\\s+");
        boolean joined=parts.length==1&&!code.matches("\\d+");
        List<Entry> results=new ArrayList<>();
        for(Entry entry:entries.values()) {
            if(needle.isEmpty()||entry.matches(parts)||joined&&entry.searchJoined.contains(compact))results.add(entry);
        }
        return results;
    }

    private static String searchForm(String text) {
        return text.toLowerCase(Locale.ROOT).replace('ё','е').replaceAll("[-–—:/_,\\s]+"," ");
    }

    static final class Entry {
        final int code;
        final String name, first, second, unit, operation;
        final double accuracy, unitScale;
        final boolean geographic, swap;
        private final String searchText,searchJoined;
        private final double[] bounds;
        private final double meridian;
        private final CrsTransform transform;

        Entry(String[] row) {
            if(row.length!=13)throw new IllegalArgumentException("Поля записи EPSG");
            code=Integer.parseInt(row[0]); name=row[1]; swap="1".equals(row[2]);
            first=row[3]; second=row[4]; unit=row[5]; unitScale=Double.parseDouble(row[6]);
            accuracy=Double.parseDouble(row[7]); operation=row[8]; bounds=numbers(row[9]);
            geographic="geog".equals(row[10]);
            double[] projection=numbers(row[11]);
            transform=new CrsTransform(row[10],projection,numbers(row[12]));
            meridian="tmerc".equals(row[10])&&projection.length>3?projection[3]:Double.NaN;
            searchText=searchForm(title()+" "+operation)
                .replace("ск 42","ск 42 пулково pulkovo 1942")
                .replace("гаусс крюгер","гаусс крюгер gauss kruger");
            searchJoined=searchText.replace(" ","");
        }

        private static double[] numbers(String raw) {
            if(raw.isEmpty())return new double[0];
            String[] fields=raw.split(" ");
            double[] values=new double[fields.length];
            for(int i=0;i<fields.length;i++)values[i]=Double.parseDouble(fields[i]);
            return values;
        }

        String title() {return "EPSG:"+code+" · "+name;}
        String axes() {return first+" "+second+" ("+unit+")";}

        boolean matches(String[] words) {
            for(String word:words)if(!searchText.contains(word))return false;
            return true;
        }

        private boolean contains(double lat,double lon) {
            final double tolerance=1e-6;
            if(lat<bounds[1]-tolerance||lat>bounds[3]+tolerance)return false;
            double west=bounds[0]-tolerance,east=bounds[2]+tolerance;
            return west<=east?lon>=west&&lon<=east:lon>=west||lon<=east;
        }

        double meridianDistance(double lon){
            double span=(bounds[2]-bounds[0]+360)%360;
            double center=Double.isNaN(meridian)?bounds[0]+span/2:meridian;
            return Math.abs(Math.IEEEremainder(lon-center,360));
        }

        double[] xy(double lat,double lon) {
            new Coordinates.Position(lat,lon);
            if(!contains(lat,lon))throw outside();
            double[] point=transform.forward(lat,lon);
            for(int i=0;i<2;i++) {
                point[i]/=unitScale;
                if(Double.isNaN(point[i])||Double.isInfinite(point[i]))throw outside();
            }
            return point;
        }

        Coordinates.Position inverse(double x,double y) {
            if(geographic&&(Math.abs(x)>180||Math.abs(y)>90))throw outside();
            Coordinates.Position point=transform.inverse(x*unitScale,y*unitScale);
            if(!contains(point.lat,point.lon))throw outside();
            return point;
        }

        Coordinates.Position fromXY(double x,double y) {
            Coordinates.Position point=inverse(x,y);
            // Inverse projection formulae can also return a point for coordinates outside their principal branch.
            double[] check=xy(point.lat,point.lon);
            double errorX=geographic?Math.IEEEremainder(check[0]-x,360):check[0]-x;
            double tolerance=geographic?0.00002:2/unitScale;
            if(Math.abs(errorX)>tolerance||Math.abs(check[1]-y)>tolerance)throw outside();
            return point;
        }

        String format(double lat,double lon) {
            double[] point=xy(lat,lon);
            return first+"="+number(point[swap?1:0])+" "+second+"="+number(point[swap?0:1]);
        }

        Coordinates.Position parse(String input) {
            if(input==null||input.length()>512)throw new IllegalArgumentException("Введите две координаты");
            String[] fields=input.trim().replace('−','-').split("[;\\s]+");
            if(fields.length!=2)throw new IllegalArgumentException("Введите "+axes()+" через пробел");
            double v1=axis(fields[0],first),v2=axis(fields[1],second);
            return fromXY(swap?v2:v1,swap?v1:v2);
        }

        private double axis(String value,String axis) {
            if(value.startsWith(axis+"="))value=value.substring(axis.length()+1);
            return Coordinates.number(value);
        }

        String number(double value) {
            return String.format(Locale.US,geographic?"%.6f":"%.2f",value==0?0:value);
        }

        String gridLabel(double value,boolean east) {
            return (east==swap?second:first)+"="+number(value);
        }

        private IllegalArgumentException outside() {
            return new IllegalArgumentException("Вне области преобразования EPSG:"+code);
        }
    }
}
