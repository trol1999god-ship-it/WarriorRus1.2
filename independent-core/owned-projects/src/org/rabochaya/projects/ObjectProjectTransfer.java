package org.rabochaya.projects;

import java.io.IOException;
import java.net.URLDecoder;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.w3c.dom.*;

/** Builds a local transfer from the selected objects and their document dependencies. */
final class ObjectProjectTransfer {
 static final String MAP_ARCHIVE = "rk-map-archive";
 private static final Pattern HTML_TAG = Pattern.compile(
   "<!--.*?-->|<[a-zA-Z][a-zA-Z0-9:-]*(?:[^<>\"']++|\"[^\"]*\"|'[^']*')*>", Pattern.DOTALL);
 private static final Pattern HTML_ATTRIBUTE = Pattern.compile(
   "\\s+([^\\s=/>]++)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+)))?");
 private static final String XML = "http://www.w3.org/XML/1998/namespace";

 private final KmlProject source, destination;
 private final boolean preserveIds;
 private final String sourceDirectory, destinationDirectory;
 private final Map<String, Integer> sourceIds = new HashMap<>();
 private final Map<String, Element> originals = new HashMap<>();
 private final Set<String> included = new HashSet<>(), references = new LinkedHashSet<>();
 private final Map<String, byte[]> files = new LinkedHashMap<>();
 private final Map<String, String> relocated = new HashMap<>();

 private ObjectProjectTransfer(KmlProject source, KmlProject destination, boolean preserveIds) throws IOException {
  this.source = source;
  this.destination = destination;
  this.preserveIds = preserveIds;
  sourceDirectory = directory(source.entry);
  destinationDirectory = directory(destination.entry);
 }

 static void append(KmlProject source, KmlProject destination, List<String> keys,
                    String sourceToken, String targetKey) throws IOException {
  new ObjectProjectTransfer(source, destination, false).append(keys, sourceToken, targetKey);
 }

 static KmlProject extract(KmlProject source, String key, String token) throws IOException {
  return extract(source,Collections.singletonList(key),token);
 }

 static KmlProject extractMarks(KmlProject snapshot,List<String> keys,String token)throws IOException{
  Element root=snapshot.root();
  Set<Node> kept=Collections.newSetFromMap(new IdentityHashMap<>());
  for(String key:ObjectTree.selection(root,keys,token))
   for(Node node=ObjectTree.resolve(root,key);node!=root;node=node.getParentNode())kept.add(node);
  for(ObjectTree.Row row:ObjectTree.rows(root)){
   Node parent=row.element.getParentNode();
   if(kept.contains(row.element)||parent!=root&&!kept.contains(parent))continue;
   row.element.getParentNode().removeChild(row.element);
  }
  List<String> retained=new ArrayList<>();
  for(ObjectTree.Row row:ObjectTree.rows(root))if(row.depth==0)retained.add(row.key);
  if(retained.isEmpty())throw new IOException("Нет меток для сохранения");
  return extract(snapshot,retained,ObjectTree.token(root));
 }

 private static KmlProject extract(KmlProject source,List<String> keys,String token)throws IOException{
  KmlProject output=KmlProject.parse(("<kml xmlns=\""+ObjectExchange.KML+"\"><Document/></kml>")
    .getBytes(java.nio.charset.StandardCharsets.UTF_8));
  new ObjectProjectTransfer(source, output, true).append(keys, token, "");
  return output;
 }

 static void appendArchive(KmlProject source, KmlProject destination, String name) throws IOException {
  Element sourceRoot=source.root(), targetRoot=destination.root();
  List<String> keys=new ArrayList<>();
  for(ObjectTree.Row row:ObjectTree.rows(sourceRoot))if(row.depth==0)keys.add(row.key);
  if(keys.isEmpty()||source.features(false).isEmpty())throw new IOException("В файле нет меток для карты");
  createArchiveFolder(targetRoot,name);
  List<ObjectTree.Row> targetRows=ObjectTree.rows(targetRoot);
  append(source,destination,keys,ObjectTree.token(sourceRoot),targetRows.get(targetRows.size()-1).key);
 }

 static void groupArchive(KmlProject project,String name)throws IOException{
  Element root=project.root();
  List<Element> direct=new ArrayList<>();
  for(ObjectTree.Row row:ObjectTree.rows(root))if(row.depth==0)direct.add(row.element);
  if(direct.isEmpty()||project.features(false).isEmpty())throw new IOException("В файле нет меток для карты");
  Element folder=createArchiveFolder(root,name);
  for(Element item:direct)folder.appendChild(item);
 }

 private static Element createArchiveFolder(Element root,String name){
  Element folder=ObjectTree.createChildFolder(root,"",name,System.currentTimeMillis());
  ObjectExchange.data(folder,MAP_ARCHIVE,"1");
  return folder;
 }

 private void append(List<String> keys, String token, String targetKey) throws IOException {
  Element sourceRoot = source.root(), destinationRoot = destination.root();
  Element target = ObjectTree.resolve(destinationRoot, targetKey);
  if (!ObjectTree.container(target)) throw new IllegalArgumentException("Выберите папку назначения");
  verifyBase(target);
  Element originalRoot = sourceRoot.getOwnerDocument().getDocumentElement();
  ObjectTree.countIds(originalRoot, sourceIds, 0);
  NodeList nodes = originalRoot.getElementsByTagName("*");
  index(originalRoot);
  for (int i = 0; i < nodes.getLength(); i++) index((Element) nodes.item(i));

  List<Element> items = new ArrayList<>(), styles = new ArrayList<>();
  for (String key : ObjectTree.selection(sourceRoot, keys, token)) {
   Element item = ObjectTree.resolve(sourceRoot, key);
   verifyBase(item);
   items.add(item);
   scan(item, 0, false);
  }
  Set<String> checked = new HashSet<>();
  while (checked.size() < references.size()) {
   for (String id : new ArrayList<>(references)) {
    if (!checked.add(id) || included.contains(id)) continue;
    Element dependency = originals.get(id);
    if (!Integer.valueOf(1).equals(sourceIds.get(id)) || dependency == null ||
        !(ObjectTree.is(dependency, "Style") || ObjectTree.is(dependency, "StyleMap") ||
          ObjectTree.is(dependency, "Schema"))) {
     throw new IOException("В выбранных объектах есть неподдерживаемая ссылка #" + id);
    }
    verifyBase(dependency);
    styles.add(dependency);
    scan(dependency, 0, false);
   }
  }

  Map<String, Integer> destinationIds = new HashMap<>();
  ObjectTree.countIds(destinationRoot.getOwnerDocument().getDocumentElement(), destinationIds, 0);
  Set<String> used = new HashSet<>(destinationIds.keySet());
  used.addAll(sourceIds.keySet());
  Map<String, String> rewritten = new HashMap<>();
  List<Element> copies = cloneInto(target, items, used, rewritten);
  List<Element> definitions = cloneInto(target, styles, used, rewritten);
  Element document = target;
  while (!ObjectTree.is(document, "Document") && document != destinationRoot) {
   document = (Element) document.getParentNode();
  }
  Node before = firstFeature(document);
  for (Element definition : definitions) {
   ObjectTree.rewrite(definition, rewritten, 0);
   if (!relocated.isEmpty()) scan(definition, 0, true);
   // Definitions belong to the enclosing Document, not a Folder.
   document.insertBefore(definition, before);
  }
  for (Element copy : copies) {
   ObjectTree.rewrite(copy, rewritten, 0);
   if (!relocated.isEmpty()) scan(copy, 0, true);
   target.appendChild(copy);
  }
  ObjectTree.rows(destinationRoot);
  destination.assets.putAll(files);
 }

 private List<Element> cloneInto(Element target, List<Element> originals, Set<String> used,
                                 Map<String, String> rewritten) {
  List<Element> copies = new ArrayList<>();
  for (Element node : originals) {
   Element copy = (Element) target.getOwnerDocument().importNode(node, true);
   if (!preserveIds) ObjectTree.newIds(copy, sourceIds, used, rewritten, 0);
   copies.add(copy);
  }
  return copies;
 }

 private static Node firstFeature(Element document) {
  List<ObjectTree.Row> rows = ObjectTree.rows(document);
  return rows.isEmpty() ? null : rows.get(0).element;
 }

 private void index(Element element) {
  String id = element.getAttribute("id");
  if (!id.isEmpty()) originals.put(id, element);
 }

 private static void verifyBase(Element element) throws IOException {
  for (Node node = element; node instanceof Element; node = node.getParentNode()) {
   if (((Element) node).hasAttributeNS(XML, "base")) {
    throw new IOException("Перенос KML с изменённой базой ссылок не поддерживается");
   }
  }
 }

 private void scan(Element element, int depth, boolean rewrite) throws IOException {
  if (depth > 128 || element.hasAttributeNS(XML, "base")) {
   throw new IOException("Недопустимая вложенность или база ссылок в KML");
  }
  String id = element.getAttribute("id");
  if (!rewrite && !id.isEmpty()) included.add(id);
  if (ObjectTree.is(element, "styleUrl") || ObjectTree.is(element, "href")) {
   textReference(element, rewrite);
  }
  attributeReference(element, "schemaUrl", rewrite);
  if (!rewrite && element.hasAttribute("targetId")) references.add(element.getAttribute("targetId"));
  attributeReference(element, "href", rewrite);
  if (ObjectTree.is(element, "value") && element.getParentNode() instanceof Element &&
      MediaLinks.isItemId(((Element) element.getParentNode()).getAttribute("name"))) {
   if (!rewrite) {
    String href = element.getTextContent();
    byte[] payload = source.assets.get(MediaLinks.path(source, href));
    if (payload == null || payload.length == 0) {
     throw new IOException("В исходном проекте отсутствует или пуст файл вложения «" + href + "»");
    }
   }
   textReference(element, rewrite);
  }
  if (ObjectTree.is(element, "description")) scanDescription(element, rewrite);
  for (Node node = element.getFirstChild(); node != null; node = node.getNextSibling()) {
   if (node instanceof Element) scan((Element) node, depth + 1, rewrite);
  }
 }

 private void scanDescription(Element element, boolean rewrite) throws IOException {
  String body = element.getTextContent();
  Matcher tags = HTML_TAG.matcher(body), attributes = HTML_ATTRIBUTE.matcher(body);
  StringBuilder changed = new StringBuilder();
  int copied = 0;
  while (tags.find()) {
   if (body.startsWith("<!--", tags.start())) continue;
   attributes.region(tags.start(), tags.end());
   while (attributes.find()) {
    String name = attributes.group(1);
    if (!name.equalsIgnoreCase("href") && !name.equalsIgnoreCase("src")) continue;
    int group = attributes.start(2) >= 0 ? 2 : attributes.start(3) >= 0 ? 3 : 4;
    if (attributes.start(group) < 0) continue;
    String path = attributes.group(group).replace("&amp;", "&");
    if (path.startsWith("#")) continue;
    String replacement = reference(path, rewrite);
    if (!replacement.equals(path)) {
     changed.append(body, copied, attributes.start(group)).append(replacement.replace("&", "&amp;"));
     copied = attributes.end(group);
    }
   }
  }
  if (copied != 0) element.setTextContent(changed.append(body, copied, body.length()).toString());
 }

 private void textReference(Element element, boolean rewrite) throws IOException {
  String raw = element.getTextContent(), next = reference(raw, rewrite);
  if (!raw.equals(next)) element.setTextContent(next);
 }

 private void attributeReference(Element element, String attribute, boolean rewrite) throws IOException {
  String raw = element.getAttribute(attribute), next = reference(raw, rewrite);
  if (!raw.equals(next)) element.setAttribute(attribute, next);
 }

 private String reference(String raw, boolean rewrite) throws IOException {
  String value = raw.trim();
  if (value.isEmpty()) return raw;
  if (value.startsWith("#")) {
   if (!rewrite) references.add(value.substring(1));
   return raw;
  }
  if (value.startsWith("//") || value.matches("(?is)[a-z][a-z0-9+.-]*:.*")) {
   // Absolute addresses are preserved as text. Transfers never access them.
   return raw;
  }
  String pathPart = value.split("[?#]", 2)[0];
  String path;
  try {
   path = KmlProject.safePath(URLDecoder.decode(pathPart.replace("+", "%2B"), "UTF-8"));
  } catch (IllegalArgumentException invalid) {
   throw new IOException("Недопустимая ссылка на файл в проекте", invalid);
  }
  if (rewrite) {
   String alias = relocated.get(path);
   return alias == null ? raw : alias + value.substring(pathPart.length());
  }
  if (relocated.containsKey(path)) return raw;
  byte[] data = source.assets.get(sourceDirectory + path);
  if (data == null) throw new IOException("В исходном проекте отсутствует файл «" + path + "»");
  String lower = path.toLowerCase(Locale.ROOT);
  if (lower.endsWith(".kml") || lower.endsWith(".kmz") || lower.endsWith(".dae")) {
   throw new IOException("Файл «" + path + "» содержит собственные ссылки. Перенесите его через KMZ");
  }
  String key = KmlProject.safePath(destinationDirectory + path);
  if (occupied(key, data)) {
   int slash = path.lastIndexOf('/'), dot = path.lastIndexOf('.');
   String parent = path.startsWith("attachments/") ? "attachments/" : "rk-transfer/";
   String extension = dot > slash ? path.substring(dot) : "";
   if (!extension.matches("\\.[a-zA-Z0-9]{1,16}")) extension = "";
   // Preserve managed-media paths and reuse the same copy on a repeated paste.
   String alias = parent + "rk-" + UUID.nameUUIDFromBytes(data) + extension;
   key = KmlProject.safePath(destinationDirectory + alias);
   while (occupied(key, data)) {
    alias = parent + "rk-" + UUID.randomUUID() + extension;
    key = KmlProject.safePath(destinationDirectory + alias);
   }
   relocated.put(path, alias);
  }
  if (!destination.assets.containsKey(key)) files.put(key, data);
  return raw;
 }

 private boolean occupied(String key, byte[] data) {
  byte[] previous = files.containsKey(key) ? files.get(key) : destination.assets.get(key);
  return key.equals(destination.entry) || (previous != null && !Arrays.equals(previous, data));
 }

 private static String directory(String entry) throws IOException {
  String path = KmlProject.safePath(entry);
  return path.substring(0, path.lastIndexOf('/') + 1);
 }
}
