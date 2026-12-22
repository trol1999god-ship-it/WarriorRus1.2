import org.rabochaya.projects.*;import java.io.*;import java.nio.file.*;import java.util.*;
public final class HgtHillshadeTests {
 static int checks;static void ck(boolean ok){checks++;if(!ok)throw new AssertionError("HgtHillshade "+checks);}interface Work{void run()throws Exception;}static void refused(Work w)throws Exception{boolean no=false;try{w.run();}catch(IOException|IllegalArgumentException e){no=true;}ck(no);}
 static void window(HgtRaster r,int x,int y,int w,int h,short[] out,int stride,byte[] scratch)throws Exception{java.lang.reflect.Method method=HgtRaster.class.getDeclaredMethod("readNodes",int.class,int.class,int.class,int.class,short[].class,int.class,byte[].class);method.setAccessible(true);try{method.invoke(r,x,y,w,h,out,stride,scratch);}catch(java.lang.reflect.InvocationTargetException e){if(e.getCause() instanceof IOException)throw (IOException)e.getCause();throw e;}}
 public static void main(String[] args)throws Exception{
  ck(HgtHillshade.shade(0,0,0,0,1,1,315,45)==0xffb4b4b4);ck(HgtHillshade.shade(0,1,0,1,1,1,270,45)==0xffffffff);ck(HgtHillshade.shade(0,1,0,1,1,1,90,45)==0xff000000);ck(HgtHillshade.shade(1,1,0,0,1,1,180,45)==0xffffffff);ck(HgtHillshade.shade(1,1,0,0,1,1,0,45)==0xff000000);ck(HgtHillshade.shade(3,3,3,3,10,10,0,90)==0xffffffff);
  for(int i=0;i<4;i++){double[] h={1,1,1,1};h[i]=Double.NaN;ck(HgtHillshade.shade(h[0],h[1],h[2],h[3],10,10,315,45)==0);}
  for(double[] v:new double[][]{{0,1,315,45},{1,-1,315,45},{1,1,-1,45},{1,1,360,45},{1,1,315,0},{1,1,315,91},{1,1,Double.NaN,45},{Double.POSITIVE_INFINITY,1,315,45}})refused(()->HgtHillshade.shade(0,0,0,0,v[0],v[1],v[2],v[3]));
  Path dir=Files.createTempDirectory("hgt-hillshade-");try{File raw=dir.resolve("N10E005.hgt").toFile(),owned=dir.resolve("own.rkdem").toFile();try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(raw)))){for(int y=0;y<=1200;y++)for(int x=0;x<=1200;x++)out.writeShort(x==500&&y==500?Short.MIN_VALUE:2*x+y-1800);}HgtRaster.prepare(raw,raw.getName(),owned,7);byte[] source=Files.readAllBytes(raw.toPath()),container=Files.readAllBytes(owned.toPath());try(HgtRaster r=HgtRaster.owned(owned,7)){short[] out=new short[65*65];Arrays.fill(out,(short)12345);byte[] scratch=new byte[130];window(r,480,480,37,31,out,65,scratch);ck(out[0]==-360);ck(out[20*65+20]==Short.MIN_VALUE);ck(out[30*65+36]==-258);ck(out[37]==12345&&out[31*65]==12345);window(r,1200,1200,1,1,out,65,scratch);ck(out[0]==1800);refused(()->window(r,1200,1200,2,1,out,65,scratch));refused(()->window(r,0,0,66,1,out,65,scratch));refused(()->window(r,0,0,1,1,new short[0],65,scratch));refused(()->window(r,0,0,1,1,out,65,new byte[0]));}
  HgtHillshade shade=new HgtHillshade(owned,7);try{GeoRasterTransform t=shade.transform();ck(t.width==1200&&t.height==1200&&!t.point&&t.west==5&&t.south==10&&t.east==6&&t.north==11);ck(t.cell(5+600.5/1200,11-600.5/1200)==((long)600<<32|600));ck(shade.color(5.5001,10.4999)==0xffb8b8b8);ck(shade.color(5+499.5/1200,11-499.5/1200)==0);ck(shade.color(5+500.5/1200,11-500.5/1200)==0);ck(shade.color(4.999,10.5)==0&&shade.color(5.5,11.001)==0);ck(shade.color(Double.NaN,10.5)==0);
   for(int y=0;y<9;y++)for(int x=0;x<8;x++)ck((shade.color(5+(x*64+10.5)/1200,11-(y*64+10.5)/1200)>>>24)==255);java.lang.reflect.Field f=HgtHillshade.class.getDeclaredField("blocks");f.setAccessible(true);ck(((Map<?,?>)f.get(shade)).size()==64);Thread.currentThread().interrupt();try{refused(()->shade.color(5+1100.5/1200,11-1100.5/1200));ck(Thread.currentThread().isInterrupted());}finally{Thread.interrupted();}
  }finally{shade.close();}refused(()->shade.color(5.5,10.5));shade.close();refused(()->{try(HgtHillshade other=new HgtHillshade(owned,8)){}});ck(Arrays.equals(source,Files.readAllBytes(raw.toPath()))&&Arrays.equals(container,Files.readAllBytes(owned.toPath())));
  File high=dir.resolve("N00E179.hgt").toFile(),highOwned=dir.resolve("high.rkdem").toFile();try(RandomAccessFile file=new RandomAccessFile(high,"rw")){file.setLength(HgtRaster.MAX_RAW);}HgtRaster.prepare(high,high.getName(),highOwned,7);try(HgtHillshade s=new HgtHillshade(highOwned,7)){ck(s.transform().width==3600&&s.transform().east==180);ck(s.color(179.9999,.0001)==0xffb4b4b4);}
  Class<?> mode=Class.forName("org.rabochaya.projects.HgtHillshade$Style");
  java.lang.reflect.Method overlay=HgtHillshade.class.getDeclaredMethod("overlay",mode,double.class,double.class,double.class,double.class,double.class);
  overlay.setAccessible(true);
  Object slope=mode.getEnumConstants()[3];
  ck((Integer)overlay.invoke(null,slope,0.,0.,0.,0.,0.)==0);
  int shadeLow=(Integer)overlay.invoke(null,slope,0.,0.,0.,.05,0.);
  int shadeHigh=(Integer)overlay.invoke(null,slope,0.,0.,0.,5.,0.);
  ck((shadeLow>>>24)>0&&(shadeLow>>>24)<(shadeHigh>>>24)&&(shadeHigh>>>24)<=168);
  ck((shadeLow&255)>(shadeHigh&255)&&(shadeHigh&255)>0);
  java.lang.reflect.Method range=HgtHillshade.class.getDeclaredMethod("extreme",double[].class,int.class,int.class,int.class,int.class,boolean.class);
  range.setAccessible(true);
  double[] values={1.,2.,3.,Double.NaN,40.,-8.,0.,1.,0.};
  double[] peaks=(double[])range.invoke(null,values,3,3,1,1,true);
  ck(peaks[0]==40&&peaks[8]==40);
  System.out.println("PASS HGT hillshade: "+checks+" assertions");
 }finally{try(java.util.stream.Stream<Path> paths=Files.walk(dir)){paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.deleteIfExists(p);}catch(IOException e){throw new RuntimeException(e);}});}}
 }
}
