package org.rabochaya.projects;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import org.rabochaya.maptests.PgdFixture;

public final class PgdArchiveTests {
 private static int checks;

 public static void main(String[] args)throws Exception{
  File input=Files.createTempFile("pgd-raster-", ".pgd").toFile();
  byte[] image={19,27,42,99,16};
  try{
   PgdFixture.write(input,image,false);
   try(PgdArchive archive=new PgdArchive(input)){
    List<PgdArchive.Level> levels=archive.levels(()->{});
    check(levels.size()==2,"native pyramid levels");
    PgdArchive.Level coarse=levels.get(0),detailed=levels.get(1);
    check(coarse.width==256&&coarse.height==256,"default tile size");
    check(coarse.tiles.containsKey(PgdArchive.key(-1,-2))&&coarse.tiles.size()==1,"negative sector tile coordinates");
    check(detailed.tiles.containsKey(PgdArchive.key(-12,-13))&&detailed.tiles.size()==1,"multi-digit column and row");
    check(Arrays.equals(image,archive.image(coarse.tiles.values().iterator().next())),"tile continuation and auxiliary bytes");
    double[] xy=new double[2];
    coarse.projection.geographic(-.5,-1.5,xy);
    near(xy[0],45);near(xy[1],40.97989806962013);
    coarse.projection.tile(xy[0],xy[1],xy);
    near(xy[0],-.5);near(xy[1],-1.5);
    detailed.projection.geographic(-11.5,-12.5,xy);
    near(xy[0],-64.6875);near(xy[1],57.326521225217079);
   }
   PgdFixture.write(input,image,false,"EPSG:1024");
   try(PgdArchive archive=new PgdArchive(input)){
    PgdProjection projection=archive.levels(()->{}).get(0).projection;
    check(projection.axisAlignedWebMercator(),"PGD accepts the pseudo-Mercator method identifier in its CRS field");
    double[] xy=new double[2];
    projection.geographic(-.5,-1.5,xy);
    near(xy[0],45);near(xy[1],40.97989806962013);
   }
   PgdFixture.write(input,image,false,"UTM_EPSG:7030");
   try(PgdArchive archive=new PgdArchive(input)){
    PgdProjection projection=archive.levels(()->{}).get(0).projection;
    double[] xy=new double[2];
    projection.geographic(.5,.5,xy);
    Coordinates.Position control=Coordinates.fromUtm(new Coordinates.Grid(36,true,500000,5200000));
    near(xy[0],33);near(xy[1],control.lat);
    projection.tile(33,control.lat,xy);
    near(xy[0],.5);near(xy[1],.5);
    check(!projection.axisAlignedWebMercator(),"UTM tiles must be reprojected");
   }
   PgdFixture.write(input,image,true);
   try(PgdArchive archive=new PgdArchive(input)){
    List<PgdArchive.Level> levels=archive.levels(()->{});
    check(levels.size()==1&&levels.get(0).tiles.containsKey(PgdArchive.key(0,0)),"affine map origin");
    PgdProjection projection=levels.get(0).projection;
    double[] xy=new double[2];
    projection.geographic(.5,.75,xy);
    near(xy[0],12.128);near(xy[1],44.808);
    projection.tile(xy[0],xy[1],xy);
    near(xy[0],.5);near(xy[1],.75);
   }
   try(RandomAccessFile invalid=new RandomAccessFile(input,"rw")){
    invalid.seek(8);
    invalid.writeLong(invalid.length()+1);
   }
   try(PgdArchive archive=new PgdArchive(input)){
    archive.levels(()->{});
    throw new AssertionError("accepted an out-of-file index");
   }catch(IOException expected){check(expected.getMessage().contains("границы"),"invalid index refused");}
  }finally{Files.deleteIfExists(input.toPath());}
  System.out.println("PASS PGD archive: "+checks+" checks");
 }

 private static void near(double actual,double expected){check(Math.abs(actual-expected)<1e-8,actual+" != "+expected);}

 private static void check(boolean passed,String assertion){
  if(!passed)throw new AssertionError(assertion);
  checks++;
 }
}
