package org.rabochaya.projects;
import java.io.*;import java.util.*;
/** Read-only rendering of cell-centred measurements from an owned SRTM grid. */
public final class HgtHillshade implements Closeable {
 enum Style {
  COVERAGE("Визуализация участков с загруженными данными высот",true),
  HEIGHTS("DEM Высоты",true),
  TERRAIN("DEM Рельеф",true),
  SHADE("DEM Затенение склонов (слой)",true),
  SLOPES("DEM Крутые склоны +30° (слой)",true),
  DETAIL("DEM Высоты (мельчайшие перепады высот)",true);
  final String title;
  final boolean overlay;
  Style(String title,boolean overlay){this.title=title;this.overlay=overlay;}
 }
 static final int TERRAIN_ZOOM=13;
 static final TileSource TERRARIUM=new TileSource(
   "Mapzen Terrain Tiles","https://elevation-tiles-prod.s3.amazonaws.com/terrarium/{z}/{x}/{y}.png",
   "Mapzen Terrain Tiles · https://github.com/tilezen/joerd/blob/master/docs/attribution.md",
   0,TERRAIN_ZOOM,false);
 public static final int BLOCK=64,MAX_BLOCKS=64;private final HgtRaster height;private final GeoRasterTransform transform;private final double eastLight,northLight,upLight,step;private boolean closed;
 private static final double[] ALTITUDE={-500,0,180,550,1400,3000,6000,9000};
 private static final int[] HEIGHT_COLORS={0x75b9ad,0x68b284,0x9aca83,0xf2da83,0xcca47f,0xb29794,0xddd5ce,0xffffff};
 private static final int[] DETAIL_COLORS={0x102bcc,0x008aff,0x60dcff,0xd3dab6,0xffb44a,0xff4225,0xb00022};
 private static final double STEEP=Math.tan(Math.toRadians(30));
 private final Style style;
 private final boolean rawHillshade;
 private final short[] nodes=new short[(BLOCK+1)*(BLOCK+1)];private final byte[] nodeBytes=new byte[(BLOCK+1)*2];private long lastKey=Long.MIN_VALUE;private int[] lastBlock;
 private final LinkedHashMap<Long,int[]> blocks=new LinkedHashMap<>(16,.75f,true);
 public HgtHillshade(File source,long owner)throws IOException{this(source,owner,315,45);}
 public HgtHillshade(File source,long owner,double azimuth,double altitude)throws IOException{
  this(source,owner,null,azimuth,altitude);
 }
 HgtHillshade(File source,long owner,Style style)throws IOException{
  this(source,owner,style,315,45);
 }
 private HgtHillshade(File source,long owner,Style style,double azimuth,double altitude)throws IOException{
  lighting(azimuth,altitude);HgtRaster opened=HgtRaster.owned(source,owner);
  try{height=opened;this.style=style;rawHillshade=style==null;int cells=height.samples-1;step=1.0/cells;transform=new GeoRasterTransform(cells,cells,4326,false,step,0,height.west,0,-step,height.south+1);double az=Math.toRadians(azimuth),el=Math.toRadians(altitude);eastLight=Math.cos(el)*Math.sin(az);northLight=Math.cos(el)*Math.cos(az);upLight=Math.sin(el);}catch(RuntimeException e){opened.close();throw new IOException("Не удалось подготовить рельеф HGT",e);}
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
 // Sliding 1 km square, not one colour scale per tile. The separable monotone
 // queues keep work linear even on a dense grid. Unknown samples do not set extrema.
 static int radius(double spacing){return Math.max(0,(int)Math.floor(500/spacing));}
 static double[] extreme(double[] data,int w,int h,int rx,int ry,boolean max){
  double[] temp=new double[data.length],out=new double[data.length];
  int[] queue=new int[Math.max(w,h)];
  for(int y=0;y<h;y++)scan(data,temp,y*w,1,w,rx,max,queue);
  for(int x=0;x<w;x++)scan(temp,out,x,w,h,ry,max,queue);
  return out;
 }
 private static void scan(double[] data,double[] out,int base,int stride,int n,int radius,boolean max,int[] queue){
  int first=0,end=0,next=0;
  for(int i=0;i<n;i++){
   while(first<end&&queue[first]<i-radius)first++;
   while(next<n&&next<=i+radius){
    double v=data[base+next*stride];
    if(finite(v)){
     while(first<end){
      double tail=data[base+queue[end-1]*stride];
      if(max?tail>v:tail<v)break;
      end--;
     }
     queue[end++]=next;
    }
    next++;
   }
   out[base+i*stride]=first==end?Double.NaN:data[base+queue[first]*stride];
  }
 }
 static boolean local(Style style){return style==Style.HEIGHTS||style==Style.DETAIL||style==Style.TERRAIN;}
 static int overlay(Style style,double value,double low,double high,double p,double q){
  if(!finite(value))return 0;
  if(style==Style.COVERAGE)return 0x98000000|altitudeColor(value);
  double rise=Math.hypot(p,q);
  if(style==Style.SHADE){
   if(!finite(rise)||rise<.002)return 0;
   double contrast=rise/(rise+.12);
   int gray=(int)Math.round(102-86*contrast);
   int alpha=(int)Math.round(168*contrast);
   return alpha<<24|gray<<16|gray<<8|gray;
  }
  if(style==Style.SLOPES)return rise>=STEEP?0xa0000000|blend(0xff9827,0xb00030,MapMath.clamp((Math.atan(rise)-Math.PI/6)/(Math.PI/4),0,1)):0;
  if(!finite(low)||!finite(high)||high<=low)return 0;
  double norm=(value-low)/(high-low);
  double delta=2*norm-1;
  double contrast=style==Style.DETAIL?Math.sqrt(Math.abs(delta)):Math.abs(delta);
  int color=detailColor(.5+.5*Math.copySign(contrast,delta),0,1);
  int alpha=(int)(36+contrast*(style==Style.DETAIL?146:124));
  if(style==Style.TERRAIN){
   double light=MapMath.clamp(((terrainShade(4*p,4*q)&255)-180)/150.,-1,1);
   color=blend(color,light>0?0xffffff:0x101421,Math.abs(light)*.72);
   alpha=(int)Math.min(182,alpha+Math.abs(light)*90);
  }
  return (alpha<<24)|color;
 }
 private int pixel(short nw,short ne,short sw,short se,double dx,double dy,double low,double high){
  if(nw==Short.MIN_VALUE||ne==Short.MIN_VALUE||sw==Short.MIN_VALUE||se==Short.MIN_VALUE)return 0;
  double p=((ne-nw)+(se-sw))/(2*dx),q=((nw-sw)+(ne-se))/(2*dy);
  if(rawHillshade)return gray(p,q,eastLight,northLight,upLight);
  return overlay(style,(nw+ne+sw+se)/4.0,low,high,p,q);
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
   int rx=radius(metres[0]),ry=radius(metres[1]);
   int first=Math.max(0,cellY-ry),last=Math.min(transform.height,cellY+ry+1);
   short[][] window=new short[last-first+1][];
   if(local(style))for(int yy=first;yy<=last;yy++)window[yy-first]=height.readRow(yy);
   for(int x=0;x<width;x++){
    int cellX=(int)((x+.5)*transform.width/width);
    double low=Double.POSITIVE_INFINITY,high=Double.NEGATIVE_INFINITY;
    if(local(style)){
     for(short[] row:window){
      for(int xx=Math.max(0,cellX-rx);xx<=Math.min(transform.width,cellX+rx+1);xx++){
       if(row[xx]!=Short.MIN_VALUE){low=Math.min(low,row[xx]);high=Math.max(high,row[xx]);}
      }
     }
    }
    pixels[y*width+x]=pixel(north[cellX],north[cellX+1],south[cellX],south[cellX+1],metres[0],metres[1],low,high);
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
  int left=bx*BLOCK,top=by*BLOCK,x0=left,y0=top,w=0;
  double[] low=null,high=null;
  if(local(style)){
   cellMetres((top+bottom)/2,metres);
   int rx=radius(metres[0]),ry=radius(metres[1]);
   x0=Math.max(0,left-rx);y0=Math.max(0,top-ry);
   w=Math.min(transform.width,right+rx)-x0;
   int h=Math.min(transform.height,bottom+ry)-y0;
   double[] z=new double[w*h];
   for(int y=0;y<h;y++){
    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
    short[] a=height.readRow(y0+y),b=height.readRow(y0+y+1);
    for(int x=0;x<w;x++){
     int i=x+x0;
     z[y*w+x]=a[i]==Short.MIN_VALUE||a[i+1]==Short.MIN_VALUE||b[i]==Short.MIN_VALUE||b[i+1]==Short.MIN_VALUE?
       Double.NaN:(a[i]+a[i+1]+b[i]+b[i+1])/4.;
    }
   }
   low=extreme(z,w,h,rx,ry,false);high=extreme(z,w,h,rx,ry,true);
  }
  for(int y=by*BLOCK;y<bottom;y++){cellMetres(y,metres);
   for(int x=bx*BLOCK;x<right;x++){int at=(y-by*BLOCK)*(BLOCK+1)+x-bx*BLOCK;short nw=nodes[at],ne=nodes[at+1],sw=nodes[at+BLOCK+1],se=nodes[at+BLOCK+2];int i=(y-y0)*w+x-x0;values[(y%BLOCK)*BLOCK+x%BLOCK]=pixel(nw,ne,sw,se,metres[0],metres[1],low==null?0:low[i],high==null?0:high[i]);}
  }return values;
 }
 public synchronized void close()throws IOException{if(closed)return;closed=true;lastBlock=null;blocks.clear();height.close();}
}
