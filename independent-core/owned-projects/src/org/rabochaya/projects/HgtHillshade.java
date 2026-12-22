package org.rabochaya.projects;
import java.io.*;import java.util.*;
/** Read-only rendering of cell-centred measurements from an owned SRTM grid. */
public final class HgtHillshade implements Closeable {
 enum Style {
  COVERAGE("Визуализация участков с загруженными данными высот",true),
  HEIGHTS("DEM Высоты",false),
  TERRAIN("DEM Рельеф",false),
  SHADE("DEM Затенение склонов (слой)",true),
  SLOPES("DEM Крутые склоны +30° (слой)",true),
  DETAIL("DEM Высоты (мельчайшие перепады высот)",true);
  final String title;
  final boolean overlay;
  Style(String title,boolean overlay){this.title=title;this.overlay=overlay;}
 }
 static final int TERRAIN_ZOOM=12;
 static final TileSource TERRARIUM=new TileSource(
   "Mapzen Terrain Tiles","https://elevation-tiles-prod.s3.amazonaws.com/terrarium/{z}/{x}/{y}.png",
   "Mapzen Terrain Tiles · https://github.com/tilezen/joerd/blob/master/docs/attribution.md",
   0,TERRAIN_ZOOM,false);
 public static final int BLOCK=64,MAX_BLOCKS=64;private final HgtRaster height;private final GeoRasterTransform transform;private final double eastLight,northLight,upLight,step;private boolean closed;
 private static final double[] ALTITUDE={-500,0,180,550,1400,3000,6000,9000};
 private static final int[] HEIGHT_COLORS={0x75b9ad,0x68b284,0x9aca83,0xf2da83,0xcca47f,0xb29794,0xddd5ce,0xffffff};
 private static final int[] DETAIL_COLORS={0x2d50ab,0x468fdd,0x52baae,0x72bc6f,0xbdd765,0xffd77b,0xdf7047};
 private static final double[] DETAIL_ALTITUDE={-500,0,20,80,200,600,3000};
 private static final double STEEP=Math.tan(Math.toRadians(30));
 private final Style style;
 private final double[] detailedRange;
 private final short[] nodes=new short[(BLOCK+1)*(BLOCK+1)];private final byte[] nodeBytes=new byte[(BLOCK+1)*2];private long lastKey=Long.MIN_VALUE;private int[] lastBlock;
 private final LinkedHashMap<Long,int[]> blocks=new LinkedHashMap<>(16,.75f,true);
 public HgtHillshade(File source,long owner)throws IOException{this(source,owner,315,45);}
 public HgtHillshade(File source,long owner,double azimuth,double altitude)throws IOException{
  this(source,owner,Style.SHADE,azimuth,altitude);
 }
 HgtHillshade(File source,long owner,Style style)throws IOException{
  this(source,owner,style,315,45);
 }
 private HgtHillshade(File source,long owner,Style style,double azimuth,double altitude)throws IOException{
  lighting(azimuth,altitude);HgtRaster opened=HgtRaster.owned(source,owner);
  try{height=opened;this.style=style;detailedRange=style==Style.DETAIL?height.elevationRange():null;int cells=height.samples-1;step=1.0/cells;transform=new GeoRasterTransform(cells,cells,4326,false,step,0,height.west,0,-step,height.south+1);double az=Math.toRadians(azimuth),el=Math.toRadians(altitude);eastLight=Math.cos(el)*Math.sin(az);northLight=Math.cos(el)*Math.cos(az);upLight=Math.sin(el);}catch(IOException|RuntimeException e){opened.close();throw new IOException("Не удалось подготовить рельеф HGT",e);}
 }
 private static boolean finite(double n){return !Double.isNaN(n)&&!Double.isInfinite(n);}
 private static void lighting(double azimuth,double altitude){if(!finite(azimuth)||!finite(altitude)||azimuth<0||azimuth>=360||altitude<=0||altitude>90)throw new IllegalArgumentException("Нужны азимут [0,360) и высота света (0,90] градусов");}
 /** Four corners: northwest, northeast, southwest, southeast; gradients at cell centre. */
 public static int shade(double nw,double ne,double sw,double se,double eastMetres,double northMetres,double azimuth,double altitude){lighting(azimuth,altitude);if(!finite(eastMetres)||!finite(northMetres)||eastMetres<=0||northMetres<=0)throw new IllegalArgumentException("Нужны положительные размеры ячейки в метрах");double az=Math.toRadians(azimuth),el=Math.toRadians(altitude);return shade(nw,ne,sw,se,eastMetres,northMetres,Math.cos(el)*Math.sin(az),Math.cos(el)*Math.cos(az),Math.sin(el));}
 private static int shade(double nw,double ne,double sw,double se,double dx,double dy,double east,double north,double up){
  if(!finite(nw)||!finite(ne)||!finite(sw)||!finite(se))return 0;
  return gray(((ne-nw)+(se-sw))/(2*dx),((nw-sw)+(ne-se))/(2*dy),east,north,up);
 }
 private static int gray(double p,double q,double east,double north,double up){
  double brightness=(-p*east-q*north+up)/Math.sqrt(1+p*p+q*q);
  int gray=(int)Math.round(255*Math.max(0,Math.min(1,brightness)));
  return 0xff000000|gray<<16|gray<<8|gray;
 }
 static int terrainShade(double eastGradient,double northGradient){
  return gray(eastGradient,northGradient,-.5,.5,Math.sqrt(.5));
 }
 private static int blend(int first,int second,double fraction){
  int red=channel(first,second,16,fraction),green=channel(first,second,8,fraction);
  return red<<16|green<<8|channel(first,second,0,fraction);
 }
 private static int channel(int a,int b,int shift,double fraction){
  int first=(a>>shift)&255,second=(b>>shift)&255;
  return (int)Math.round(first+(second-first)*fraction);
 }
 static int altitudeColor(double metres){
  if(metres<=ALTITUDE[0])return HEIGHT_COLORS[0];
  for(int i=1;i<ALTITUDE.length;i++)if(metres<=ALTITUDE[i]){
   return blend(HEIGHT_COLORS[i-1],HEIGHT_COLORS[i],(metres-ALTITUDE[i-1])/(ALTITUDE[i]-ALTITUDE[i-1]));
  }
  return HEIGHT_COLORS[HEIGHT_COLORS.length-1];
 }
 static int detailColor(double metres,double low,double high){
  double range=high-low;
  double position=(range>0?MapMath.clamp((metres-low)/range,0,1):.5)*(DETAIL_COLORS.length-1);
  int left=Math.min(DETAIL_COLORS.length-2,(int)position);
  return blend(DETAIL_COLORS[left],DETAIL_COLORS[left+1],position-left);
 }
 static int onlineDetailColor(double metres){
  if(metres<=DETAIL_ALTITUDE[0])return DETAIL_COLORS[0];
  for(int i=1;i<DETAIL_ALTITUDE.length;i++)if(metres<=DETAIL_ALTITUDE[i]){
   double ratio=(metres-DETAIL_ALTITUDE[i-1])/(DETAIL_ALTITUDE[i]-DETAIL_ALTITUDE[i-1]);
   return blend(DETAIL_COLORS[i-1],DETAIL_COLORS[i],ratio);
  }
  return DETAIL_COLORS[DETAIL_COLORS.length-1];
 }
 private int pixel(short nw,short ne,short sw,short se,double dx,double dy){
  if(nw==Short.MIN_VALUE||ne==Short.MIN_VALUE||sw==Short.MIN_VALUE||se==Short.MIN_VALUE)return 0;
  double average=(nw+ne+sw+se)/4.0;
  if(style==Style.DETAIL){
   return 0xff000000|detailColor(average,detailedRange[0],detailedRange[1]);
  }
  if(style==Style.HEIGHTS)return 0xff000000|altitudeColor(average);
  if(style==Style.COVERAGE)return 0x98000000|altitudeColor(average);
  double p=((ne-nw)+(se-sw))/(2*dx),q=((nw-sw)+(ne-se))/(2*dy);
  if(style==Style.SLOPES){
   double gradient=p*p+q*q;
   if(gradient<STEEP*STEEP)return 0;
   return 0xe0000000|blend(0xffcd6b,0xb83470,MapMath.clamp((Math.atan(Math.sqrt(gradient))-Math.PI/6)/(Math.PI/4),0,1));
  }
  int gray=gray(p,q,eastLight,northLight,upLight);
  if(style==Style.SHADE)return gray;
  double adjustment=((gray&255)-128)/255.0;
  return 0xff000000|blend(altitudeColor(average),adjustment<0?0:0xffffff,Math.abs(adjustment));
 }
 public GeoRasterTransform transform(){return transform;}
 public synchronized int color(double lon,double lat)throws IOException{if(closed)throw new IOException("Отмывка HGT закрыта");long cell=transform.cell(lon,lat);if(cell<0)return 0;int x=(int)cell,y=(int)(cell>>>32),bx=x/BLOCK,by=y/BLOCK;long key=(long)by<<32|(bx&0xffffffffL);int[] block=key==lastKey?lastBlock:blocks.get(key);if(block==null){block=readBlock(bx,by);while(blocks.size()>=MAX_BLOCKS){Iterator<Long> it=blocks.keySet().iterator();it.next();it.remove();}blocks.put(key,block);}lastKey=key;lastBlock=block;return block[(y%BLOCK)*BLOCK+x%BLOCK];}
 synchronized int[] preview(int width,int rows)throws IOException{
  if(closed)throw new IOException("Отмывка HGT закрыта");
  int[] pixels=new int[width*rows];
  double[] metres=new double[2];
  for(int y=0;y<rows;y++){
   int cellY=(int)((y+.5)*transform.height/rows);
   cellMetres(cellY,metres);
   short[] north=height.readRow(cellY),south=height.readRow(cellY+1);
   for(int x=0;x<width;x++){
    int cellX=(int)((x+.5)*transform.width/width);
    pixels[y*width+x]=pixel(north[cellX],north[cellX+1],south[cellX],south[cellX+1],metres[0],metres[1]);
   }
  }
  return pixels;
 }
 private void cellMetres(int y,double[] metres)throws IOException{
  if(Thread.currentThread().isInterrupted())throw new IOException("Отмывка HGT прервана");
  double eccentricity=(1/298.257223563)*(2-1/298.257223563),radians=Math.toRadians(step);
  double north=height.south+1-y*step,south=height.south+1-(y+1)*step;
  double latitude=Math.toRadians((north+south)/2),sin=Math.sin(latitude),den=1-eccentricity*sin*sin;
  metres[0]=radians*GeoRasterTransform.RADIUS/Math.sqrt(den)*Math.cos(latitude);
  metres[1]=radians*GeoRasterTransform.RADIUS*(1-eccentricity)/Math.pow(den,1.5);
 }
 private int[] readBlock(int bx,int by)throws IOException{int[] values=new int[BLOCK*BLOCK];int right=Math.min(transform.width,(bx+1)*BLOCK),bottom=Math.min(transform.height,(by+1)*BLOCK);height.readNodes(bx*BLOCK,by*BLOCK,right-bx*BLOCK+1,bottom-by*BLOCK+1,nodes,BLOCK+1,nodeBytes);double[] metres=new double[2];
  for(int y=by*BLOCK;y<bottom;y++){cellMetres(y,metres);
   for(int x=bx*BLOCK;x<right;x++){int at=(y-by*BLOCK)*(BLOCK+1)+x-bx*BLOCK;short nw=nodes[at],ne=nodes[at+1],sw=nodes[at+BLOCK+1],se=nodes[at+BLOCK+2];values[(y%BLOCK)*BLOCK+x%BLOCK]=pixel(nw,ne,sw,se,metres[0],metres[1]);}
  }return values;
 }
 public synchronized void close()throws IOException{if(closed)return;closed=true;lastBlock=null;blocks.clear();height.close();}
}
