package org.rabochaya.projects;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Independent PROJ controls for every packaged CRS, using its chosen operation and axis order. */
public final class CoordinateCatalogTests {
    private static void near(double actual,double expected,double tolerance,String message) {
        if(!Double.isFinite(actual)||Math.abs(actual-expected)>tolerance)
            throw new AssertionError(message+" expected="+expected+" actual="+actual);
    }

    public static void main(String[] args)throws Exception {
        CoordinateCatalog catalog=CoordinateCatalog.read(Files.newInputStream(Path.of(args[0])));
        Map<Integer,Integer> checked=new HashMap<>();
        int count=0;
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(new GZIPInputStream(
                Files.newInputStream(Path.of(args[1]))),StandardCharsets.UTF_8))) {
            for(String line;(line=reader.readLine())!=null;) {
                if(line.startsWith("#"))continue;
                String[] fields=line.split(" ");
                int code=Integer.parseInt(fields[0]);
                CoordinateCatalog.Entry entry=catalog.get(code);
                double lat=Double.parseDouble(fields[1]),lon=Double.parseDouble(fields[2]);
                double x=Double.parseDouble(fields[entry.swap?4:3]),y=Double.parseDouble(fields[entry.swap?3:4]);
                double[] actual=entry.xy(lat,lon);
                double xError=entry.geographic?Math.IEEEremainder(actual[0]-x,360):actual[0]-x;
                double tolerance=entry.geographic?0.0000005:0.06/entry.unitScale;
                near(xError,0,tolerance,"x EPSG:"+code);
                near(actual[1],y,tolerance,"y EPSG:"+code);
                Coordinates.Position inverse=entry.fromXY(x,y);
                near(inverse.lat,Double.parseDouble(fields[5]),0.0000005,"inverse latitude EPSG:"+code);
                near(Math.IEEEremainder(inverse.lon-Double.parseDouble(fields[6]),360),0,0.0000005,"inverse longitude EPSG:"+code);
                checked.merge(code,1,Integer::sum);
                count++;
            }
        }
        for(CoordinateCatalog.Entry entry:catalog.search(""))
            if(checked.getOrDefault(entry.code,0)!=3)throw new AssertionError("Missing controls for "+entry.title());
        CoordinateCatalog.Entry sk42=catalog.get(28407);
        String moscow=sk42.format(55.75,37.6);
        if(!moscow.equals("X=6181717.19 Y=7412206.44")||catalog.search("EPSG:28407").get(0)!=sk42)
            throw new AssertionError(moscow);
        near(sk42.parse(moscow).lon,37.6,0.000001,"parse labelled SK-42");
        near(sk42.parse("6181717,19 7412206,44").lat,55.75,0.000001,"parse decimal comma with EPSG axis order");
        CoordinateCatalog.Family auto=catalog.familyForEntry(28407);
        if(auto==null||auto!=catalog.familyForEntry(28406)||auto!=catalog.familyForEntry(2496)
            ||auto.at(55.75,37.6)!=sk42||auto.at(55.75,33.1)!=catalog.get(28406)
            ||auto.at(0,0)!=null)
            throw new AssertionError("Automatic SK-42 must resolve each covered six-degree zone");
        CoordinateCatalog.Family nad83=catalog.familyForEntry(26918);
        if(nad83==null||nad83.at(45,-75)!=catalog.get(26918)||nad83.at(45,-81)!=catalog.get(26917))
            throw new AssertionError("The same resolver must work for NAD83 / UTM");
        try{sk42.xy(0,0);throw new AssertionError("coordinate outside official extent accepted");}
        catch(IllegalArgumentException expected){}
        System.out.println("EPSG: "+checked.size()+" systems, "+count+" direct and inverse PROJ controls");
    }
}
