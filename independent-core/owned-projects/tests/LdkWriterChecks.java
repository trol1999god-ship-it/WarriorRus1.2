package org.rabochaya.projects;

import java.io.ByteArrayInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Source-level round trip used before the Android export is packaged. */
public final class LdkWriterChecks {
 public static void main(String[] args)throws Exception{
  String xml="<kml xmlns='http://www.opengis.net/kml/2.2' xmlns:gx='http://www.google.com/kml/ext/2.2'><Document>"
    +"<Folder><name>Группа</name><description>Примечание группы</description><Folder><name>Вложенная папка</name>"
    +"<Folder><name>Набор</name><ExtendedData><Data name='rk-waypoint-set'><value>1</value></Data></ExtendedData>"
    +"<Placemark><name>Первая</name><description>Описание</description>"
    +"<Style><IconStyle><color>ff2334ff</color></IconStyle></Style>"
    +"<ExtendedData><Data name='createdAt'><value>2024-01-01T04:30:00+0430</value></Data></ExtendedData>"
    +"<Point><coordinates>12.1234567,34.7654321,123.456</coordinates></Point></Placemark>"
    +"<Placemark><name>Вторая</name><Point><coordinates>4,5</coordinates></Point></Placemark>"
    +"</Folder><Placemark><name>Маршрут</name><LineString><coordinates>5,6 7,8,90</coordinates></LineString></Placemark>"
    +"<Placemark><name>Трек</name><gx:Track><when>2024-01-01T00:00:00Z</when><when>2024-01-01T00:00:05Z</when>"
    +"<gx:coord>10 20 30</gx:coord><gx:coord>11 21 31</gx:coord></gx:Track></Placemark>"
    +"<Placemark><name>Участок</name><Polygon><outerBoundaryIs><LinearRing>"
    +"<coordinates>4,6 6,6 6,8 4,6</coordinates></LinearRing></outerBoundaryIs></Polygon></Placemark>"
    +"</Folder></Folder><Placemark><name>Отдельная</name><Point><coordinates>16,17</coordinates></Point></Placemark>"
    +"<Placemark><name>Не выбрана</name><Point><coordinates>18,19</coordinates></Point></Placemark></Document></kml>";
  DocumentBuilderFactory xmlParser=DocumentBuilderFactory.newInstance();
  xmlParser.setNamespaceAware(true);
  Document original=xmlParser.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
  Element root=ObjectExchange.child(original.getDocumentElement(),"Document");
  Set<Element> selected=Collections.newSetFromMap(new IdentityHashMap<>());
  for(Element feature:ObjectExchange.features(root))
   if(!"Не выбрана".equals(ObjectExchange.text(feature,"name")))selected.add(feature);
  byte[] before=KmlXml.write(original);
  byte[] bytes=LdkWriter.write(root,selected);
  check(java.util.Arrays.equals(before,KmlXml.write(original)),"export mutated the source");
  Document reopened=LdkArchive.read(bytes);
  List<Element> features=ObjectExchange.features(reopened.getDocumentElement());
  check(features.size()==6,"six selected features");
  Element output=ObjectExchange.child(reopened.getDocumentElement(),"Document");
  Element folder=ObjectExchange.child(output,"Folder");
  check("Примечание группы".equals(ObjectExchange.text(folder,"description")),"group properties");
  Element nested=ObjectExchange.child(folder,"Folder");
  check("Вложенная папка".equals(ObjectExchange.text(nested,"name")),"nested folder");
  Element set=ObjectExchange.child(nested,"Folder");
  check("1".equals(ObjectExchange.data(set).get("rk-waypoint-set")),"native point-set record");
  Element point=named(features,"Первая");
  check("2024-01-01T00:00:00.000Z".equals(ObjectExchange.data(point).get("createdAt")),"creation moment");
  check("Описание".equals(ObjectExchange.text(point,"description")),"point description");
  check("ff2334ff".equals(ObjectExchange.text(ObjectExchange.child(ObjectExchange.child(point,"Style"),"IconStyle"),"color")),"point colour");
  check("12.1234567,34.7654321,123.456".equals(coordinates(point,"Point")),"point position");
  check("5.0,6.0 7.0,8.0,90.0".equals(coordinates(named(features,"Маршрут"),"LineString")),"route positions");
  Element track=ObjectExchange.child(ObjectExchange.child(named(features,"Трек"),"MultiGeometry"),"Track");
  check(ObjectExchange.children(track,"coord").size()==2&&ObjectExchange.children(track,"when").size()==2,"timed track");
  Element contour=ObjectExchange.child(ObjectExchange.child(named(features,"Участок"),"Polygon"),"outerBoundaryIs");
  check("4.0,6.0 6.0,6.0 6.0,8.0 4.0,6.0".equals(coordinates(contour,"LinearRing")),"closed area");
  if(args.length!=0)try(FileOutputStream file=new FileOutputStream(args[0])){file.write(bytes);}
  check(LdkMedia.embeddedKmz(bytes)==null,"plain LDK has no private block");
  byte[] media=new byte[5*1024*1024];
  new java.util.Random(23).nextBytes(media);
  byte[] combined=LdkMedia.embed(bytes,media);
  check(java.util.Arrays.equals(media,LdkMedia.embeddedKmz(combined)),"complete binary payload is recovered");
  check(ObjectExchange.features(LdkArchive.read(combined).getDocumentElement()).size()==6,
    "native landmark records are still independently readable");
  combined[combined.length-1]^=1;
  expectMediaFailure(combined);
  combined[combined.length-1]^=1;
  combined[bytes.length-1]^=1;
  expectMediaFailure(combined);
  ObjectExchange.data(named(ObjectExchange.features(root),"Первая"),"rk-media-00000000-0000-0000-0000-000000000000","photo.png");
  try{
   LdkWriter.write(root,selected);
   throw new AssertionError("an unsupported attachment was silently dropped");
  }catch(IOException expected){
   check(expected.getMessage().contains("вложения"),"explicit attachment check");
  }
  System.out.println("PASS LDK writer: five record types, nested groups, selection, metadata, 5 MiB payload and corruption checks");
 }

 private static void expectMediaFailure(byte[] combined)throws Exception{
  try{
   LdkMedia.embeddedKmz(combined);
   throw new AssertionError("corrupted LDK attachment block accepted");
  }catch(IOException expected){
   check(expected.getMessage().contains("Повреждены"),"corruption message");
  }
 }

 private static Element named(List<Element> features,String name){
  for(Element feature:features)if(name.equals(ObjectExchange.text(feature,"name")))return feature;
  throw new AssertionError("Missing "+name);
 }

 private static String coordinates(Element feature,String kind){
  return ObjectExchange.text(ObjectExchange.child(feature,kind),"coordinates");
 }

 private static void check(boolean yes,String message){
  if(!yes)throw new AssertionError(message);
 }
}
