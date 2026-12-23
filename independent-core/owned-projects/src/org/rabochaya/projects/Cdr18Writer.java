package org.rabochaya.projects;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Writes the CorelDRAW X8 CDRJ package. Coordinates are page pixels at 300 dpi.
 * The native record layouts are adapted from TraceDraw's MIT-licensed CDR writer
 * (1bc45d36781b86e9b87f5a1ab8c86e40d2e7d452). See assets/cdr18/NOTICE.txt.
 */
final class Cdr18Writer {
    static final String FONT = "New Arial";
    private static final String MIME = "application/x-vnd.corel.zcf.draw.document+zip";
    private static final double PIXEL = 254000.0 / 300;
    private static final byte[] SCREEN = {0x40, (byte) 0xa5, (byte) 0xae, 2, 60, 0, 0, 0};
    private static final byte[] TRANSFORM = new Bytes().d(1, 0, 0, 0, 1, 0).array();

    interface Rows {
        void read(int row, int[] argb) throws IOException;
    }

    interface Item {
        void write(Cdr18Writer writer, Records layer) throws IOException;
    }

    static final class Layer {
        final String name;
        final List<Item> items = new ArrayList<>();

        Layer(String name) {
            this.name = name;
        }
    }

    static Item image(double x, double y, int width, int height, boolean alpha, Rows rows) {
        return (writer, layer) -> writer.imageObject(layer, x, y, width, height, alpha, rows);
    }

    static Item curve(List<double[]> paths, boolean closed, Integer fill, Integer stroke, double width) {
        return (writer, layer) -> writer.curveObject(layer, paths, closed, fill, stroke, width, false);
    }

    static Item grid(List<double[]> paths, int colour, double width, boolean dashed) {
        return (writer, layer) -> writer.curveObject(layer, paths, false, null, colour, width, dashed);
    }

    static Item text(String value, double x, double baseline, double size) {
        return text(value, x, baseline, size, 0xff000000);
    }

    static Item text(String value, double x, double baseline, double size, int colour) {
        return (writer, layer) -> writer.textObject(layer, value, x, baseline, size, colour);
    }

    static void write(OutputStream destination, int width, int height, List<Layer> layers,
                      byte[] defaultStyles) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(destination)) {
            new Cdr18Writer(zip, width, height).write(layers, defaultStyles);
        }
    }

    private final ZipOutputStream zip;
    private final int width, height;
    private final Records bitmaps = new Records(0), doc = new Records(1);
    private final Records master = new Records(2), page = new Records(3);
    private final Map<Integer, Integer> fills = new LinkedHashMap<>();
    private final Map<Stroke, Integer> outlines = new LinkedHashMap<>();
    private int imageId, imageOffset, objectId, textId;

    private Cdr18Writer(ZipOutputStream zip, int width, int height) {
        this.zip = zip;
        this.width = units(width);
        this.height = units(height);
    }

    private void write(List<Layer> layers, byte[] defaultStyles) throws IOException {
        byte[] mime = utf8(MIME);
        CRC32 crc = new CRC32();
        crc.update(mime);
        ZipEntry mimetype = new ZipEntry("mimetype");
        mimetype.setMethod(ZipEntry.STORED);
        mimetype.setSize(mime.length);
        mimetype.setCrc(crc.getValue());
        zip.putNextEntry(mimetype);
        zip.write(mime);
        zip.closeEntry();

        zip.putNextEntry(new ZipEntry("content/data/Bitmaps.dat"));
        byte[] guides = guid(), desktop = guid(), grid = guid();
        byte[] masterLayers = list("gobj",
                layer(master, 12, 0xff0000ff, 10, true, "Guides", guides, new byte[0]),
                layer(master, 17, 0xff000000, 8, true, "Desktop", desktop, new byte[0]),
                layer(master, 11, 0xffc2c2c1, 26, true, "Document Grid", grid, new byte[0]));
        Bytes pageLayers = new Bytes();
        pageLayers.raw(layer(page, 12, 0xff0000ff, 10, true, null, guides, new byte[0]));
        pageLayers.raw(layer(page, 17, 0xff000000, 8, true, null, desktop, new byte[0]));
        pageLayers.raw(layer(page, 12, 0xff0000ff, 10, false, "Guides", guid(), new byte[0]));
        for (int i = layers.size() - 1; i >= 0; i--) {
            Layer source = layers.get(i);
            Records objects = new Records(page);
            for (int j = source.items.size() - 1; j >= 0; j--) {
                source.items.get(j).write(this, objects);
            }
            pageLayers.raw(layer(page, 0, 0xff000000, 0, false, source.name, guid(), objects.root.array()));
        }
        pageLayers.raw(layer(page, 11, 0xffc2c2c1, 26, true, null, grid, new byte[0]));
        zip.closeEntry();

        Box paper = new Box(-width / 2, -height / 2, width - width / 2, height - height / 2);
        Box empty = new Box(-2, -2, 2, 2);
        byte[] masterNode = list("page", master.leaf("flgs", new byte[]{0x40, 0, 1, (byte) 0x90}),
                master.leaf("bbox", empty.encode()), master.leaf("obbx", empty.outlined(0)),
                masterLayers, list("lgob", master.leaf("loda", loda(0, new TreeMap<>()))));
        byte[] pageNode = list("page", page.leaf("flgs", new byte[]{0x40, 0, 0, (byte) 0x90}),
                page.leaf("bbox", paper.encode()), page.leaf("obbx", paper.outlined(0)),
                list("gobj", pageLayers.array()));

        byte[] document = document(paper);
        Bytes content = new Bytes();
        content.raw(ascii("CDRJ")).raw(doc.leaf("fver", new Bytes().w(1800, 1, 0, 18).array()))
                .raw(doc.leaf("vrsn", new Bytes().w(1800).array()));
        if (imageId > 0) content.raw(list("bmpt", bitmaps.root.array()));
        content.raw(document, masterNode, pageNode);
        entry("content/data/data1.dat", doc.data.array());
        entry("content/data/masterPage.dat", master.data.array());
        entry("content/data/page1.dat", page.data.array());
        entry("content/dataFileList.dat", ascii("Bitmaps.dat\ndata1.dat\nmasterPage.dat\npage1.dat"));
        entry("content/root.dat", chunk("RIFF", content.array()));
        entry("styles/document.cdss", defaultStyles);
        entry("META-INF/container.xml", utf8("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<container version=\"1.0\" xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\" "
                + "xmlns:crl=\"urn:corel:namespaces:zcf:xmlns:container\"><rootfiles>"
                + "<rootfile crl:file-kind=\"main\" full-path=\"content/root.dat\" "
                + "media-type=\"application/x-vnd.corel.cdr.rootdata\"/></rootfiles></container>"));
        entry("META-INF/links.xml", ascii("<?xml version=\"1.0\"?><linkInfo/>"));
        entry("META-INF/metadata.xml", ascii("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"><rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">"
                + "<rdf:Description rdf:about=\"\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\" "
                + "xmlns:cdr=\"http://namespace.corel.com/cdr/metadata/1.0/\"><dc:format>" + MIME + "</dc:format>"
                + "<cdr:CoreVersion>1800</cdr:CoreVersion></rdf:Description></rdf:RDF></x:xmpmeta>"));
        entry("color/color.xml", ascii("<Color><ColorContext><ColorProfile id=\"Rgb\">sRGB IEC61966-2.1</ColorProfile>"
                + "<ColorProfile id=\"Grayscale\">Dot Gain 15%</ColorProfile><ColorModel>Rgb</ColorModel>"
                + "<RenderingIntent>RelativeColorimetric</RenderingIntent></ColorContext><HasRgbObjects>true</HasRgbObjects>"
                + "<HasCmykObjects>false</HasCmykObjects><HasGrayscaleObjects>false</HasGrayscaleObjects></Color>"));
        entry("color/docPalette.xml", ascii("<palette guid=\"3f8e2a71-6c4d-4b19-a0e5-9d2c7b61f483\" name=\"Document Palette\"/>"));
    }

    private void entry(String name, byte[] data) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
    }

    private byte[] document(Box paper) {
        int black = fill(0xff000000), clear = fill(null), noOutline = outline(null);
        Bytes fillRecords = new Bytes(), strokeRecords = new Bytes();
        for (Map.Entry<Integer, Integer> value : fills.entrySet()) {
            fillRecords.raw(list("filc", doc.leaf("fild", fillRecord(value.getValue(), value.getKey()))));
        }
        for (Map.Entry<Stroke, Integer> value : outlines.entrySet()) {
            strokeRecords.raw(doc.leaf("outl", outlineRecord(value.getValue(), value.getKey())));
        }
        byte[] font = new Bytes().w(1, 0).i(0x40).zero(10).raw(utf16z(FONT)).pad(160).i(2).pad(296).array();
        return list("doc ", doc.leaf("mcfg", configuration(width, height)),
                doc.leaf("pref", new Bytes().raw(utf16z("Options - General/EmbedFontsOnSave"), utf16z("0"),
                        utf16z("Options - View/SimulateOverprints"), utf16z("0"),
                        utf16z("Options - View/ViewQuality"), utf16z("4")).array()),
                doc.leaf("ptrt", paper.encode()), list("fntt", doc.leaf("font", font)),
                list("filt", fillRecords.array()), list("otlt", strokeRecords.array()),
                doc.leaf("stlt", styles(black, clear, noOutline)));
    }

    private static byte[] layer(Records records, int kind, int colour, int flags, boolean master,
                                String name, byte[] guid, byte[] children) {
        TreeMap<Integer, byte[]> args = new TreeMap<>();
        args.put(2000, colourProperties(colour));
        args.put(40050, guid);
        if (name != null) args.put(1000, utf16z(name));
        if (kind == 12) args.put(16001, ints(2));
        return list("layr", records.leaf("flgs", new byte[]{(byte) flags, 0, (byte) (master ? 1 : 0), (byte) 0x98}),
                records.leaf("spid", guid), list("lgob", records.leaf("loda", loda(kind, args))), children);
    }

    private void imageObject(Records layer, double left, double top, int w, int h, boolean alpha, Rows rows)
            throws IOException {
        int id = ++imageId;
        if (w < 1 || h < 1 || (long) w * h > 24_000_000) throw new IOException("Недопустимый размер растра CDR");
        int stride = (3 * w + 3) & ~3, maskStride = (w + 3) & ~3;
        int pixels = stride * h;
        int bmpLength = 118 + pixels;
        int maskLength = alpha ? 78 + maskStride * h : 0;
        int length = bmpLength + maskLength;
        if (imageOffset > Integer.MAX_VALUE - length) throw new IOException("Слишком большой поток растров CDR");
        int resolution = (int) Math.round(300 / 25.4 * 1_000_000);
        Bytes bmp = new Bytes().i(id, 1, 0x4955, length - 8, 0, 32, alpha ? bmpLength - 8 : 0,
                0, 2, 255).w(0x4952).i(bmpLength - 40, 0, bmpLength - pixels - 40)
                .i(1, 1, w, h, 1, 24, stride, pixels, 0, resolution, resolution, 0, 64).zero(12);
        zip.write(bmp.array());
        int[] row = new int[w];
        byte[] output = new byte[stride];
        for (int y = h - 1; y >= 0; y--) {
            rows.read(y, row);
            for (int x = 0, at = 0; x < w; x++) {
                int color = row[x];
                output[at++] = (byte) color;
                output[at++] = (byte) (color >>> 8);
                output[at++] = (byte) (color >>> 16);
            }
            zip.write(output);
        }
        if (alpha) {
            zip.write(new Bytes().w(0x4952).i(maskLength, 0, 78, 99, 1, w, h, 1, 8, maskStride,
                    maskLength - 78).zero(16).i(64).zero(12).array());
            output = new byte[maskStride];
            for (int y = h - 1; y >= 0; y--) {
                rows.read(y, row);
                for (int x = 0; x < w; x++) output[x] = (byte) (row[x] >>> 24);
                zip.write(output);
            }
        }
        bitmaps.root.raw(chunk("bmp ", ints(bitmaps.id, length, imageOffset, 0)));
        imageOffset += length;
        int ww = units(w), hh = units(h), x = x(left), y = y(top) - hh;
        Bytes coords = new Bytes().i(0, hh, ww, 0, 0, hh, ww, 0).w(2, 24).i(w, h, id, id, 0, 0, -1, 0, 0);
        coords.i(5, 0, hh, ww, hh, ww, 0, 0, 0, 0, hh).b(0x0c, 0x44, 0x44, 0x44, 0x48).i(0);
        object(layer, 5, coords.array(), new Box(x, y, x + ww, y + hh), x, y, null, null, 255, null);
    }

    private void curveObject(Records layer, List<double[]> paths, boolean closed, Integer fill, Integer stroke,
                             double width, boolean dashed) {
        int fillAlpha = alpha(fill), lineAlpha = alpha(stroke);
        Stroke line = lineAlpha == 0 || width <= 0 ? null : new Stroke(stroke & 0xffffff,
                Math.max(1, units(width)), dashed);
        if (fillAlpha == 0 && line == null) return;
        Bytes points = new Bytes(), types = new Bytes();
        int loX = Integer.MAX_VALUE, loY = Integer.MAX_VALUE, hiX = Integer.MIN_VALUE, hiY = Integer.MIN_VALUE;
        for (double[] path : paths) {
            if (path.length < (closed ? 6 : 4)) continue;
            int sx = x(path[0]), sy = y(path[1]), priorX = sx, priorY = sy;
            int start = types.size();
            points.i(sx, sy);
            types.b(closed ? 0x0c : 0x04);
            for (int i = 0; i < path.length; i += 2) {
                int xx = x(path[i]), yy = y(path[i + 1]);
                loX = Math.min(loX, xx);
                loY = Math.min(loY, yy);
                hiX = Math.max(hiX, xx);
                hiY = Math.max(hiY, yy);
                if (xx == priorX && yy == priorY) continue;
                if (closed && i == path.length - 2 && xx == sx && yy == sy) break;
                points.i(xx, yy);
                types.b(0x44);
                priorX = xx;
                priorY = yy;
            }
            if (types.size() == start + 1) {
                points.i(sx + 1, sy);
                types.b(0x44);
            }
            if (closed) {
                points.i(sx, sy);
                types.b(0x48);
            }
        }
        if (types.size() == 0) return;
        if (types.size() > 65535) throw new IllegalArgumentException("Для CDR в контуре слишком много узлов");
        byte[] data = new Bytes().i(types.size()).raw(points.array(), types.array()).array();
        Box bounds = new Box(loX, loY, hiX, hiY);
        if (fillAlpha > 0 && line != null && fillAlpha != lineAlpha) {
            // A uniform alpha applies to the whole CDR object. Write the outline
            // in front of the fill when the source has two different alphas.
            object(layer, 3, data, bounds, 0, 0, null, line, lineAlpha, null);
            line = null;
        }
        object(layer, 3, data, bounds, 0, 0, fillAlpha == 0 ? null : fill, line,
                fillAlpha == 0 ? lineAlpha : fillAlpha, null);
    }

    private void textObject(Records layer, String value, double left, double baseline, double size, int colour) {
        if (value.isEmpty()) return;
        int x = x(left), y = y(baseline), height = Math.max(1, units(size));
        int right = x + (int) Math.round(value.length() * 0.6 * height);
        object(layer, 4, ints(0, 0), new Box(x, y - height / 4, right, y + height),
                x, y, colour, null, 255, new Text(value, height, colour));
    }

    private void object(Records layer, int type, byte[] geometry, Box box, int x, int y,
                        Integer colour, Stroke stroke, int alpha, Text text) {
        int number = ++objectId, ink = fill(colour), contour = outline(stroke);
        TreeMap<Integer, byte[]> args = new TreeMap<>();
        args.put(10, ints(contour));
        args.put(20, ints(ink));
        args.put(30, geometry);
        args.put(100, ints(number));
        args.put(12000, ints(0));
        String style = "{\"fill\":" + fillJson(colour) + ",\"outline\":" + outlineJson(stroke)
                + ",\"transparency\":" + (alpha == 255 ? "{}" : "{\"mode\":\"0\",\"fill\":{\"type\":\"1\"},"
                + "\"uniformTransparency\":\"" + (1 - alpha / 255.0) + "\"}");
        if (text != null) {
            style += ",\"character\":" + characterJson(text.height, text.colour);
            args.put(16015, ints(1));
        }
        args.put(201, new Bytes().i(1).raw(styleString(style + "}")).array());
        if (alpha != 255) {
            args.put(8000, transparency(number, alpha, fill(0xff000000)));
        }
        Bytes header = new Bytes();
        int textNumber = text == null ? 0 : ++textId;
        if (text != null) header.raw(layer.leaf("spnd", ints(textNumber)));
        header.raw(layer.leaf("flgs", new byte[]{0, 2, 0, 8}), layer.leaf("spid", guid()),
                layer.leaf("bbox", box.encode()), layer.leaf("obbx", box.outlined(stroke == null ? 0 : stroke.width / 2)),
                layer.leaf("usdn", ints(number)));
        byte[] loda = layer.leaf("loda", loda(type, args)), ftil = layer.leaf("ftil", TRANSFORM);
        byte[] ttil = alpha == 255 ? new byte[0] : layer.leaf("ttil", TRANSFORM);
        header.raw(list("lgob", loda, ftil, ttil, list("trfl", layer.leaf("trfd", transform(x, y)))));
        if (text != null) {
            header.raw(layer.leaf("txsm", text.record(textNumber, x, y)), layer.leaf("txtj", lineBreaking()));
        }
        layer.root.raw(list("obj ", header.array()));
    }

    private int x(double pixel) { return units(pixel) - width / 2; }
    private int y(double pixel) { return height - height / 2 - units(pixel); }

    private int fill(Integer color) {
        Integer rgb = color == null ? null : color & 0xffffff;
        Integer id = fills.get(rgb);
        if (id == null) {
            id = fills.size() + 1;
            fills.put(rgb, id);
        }
        return id;
    }

    private int outline(Stroke stroke) {
        Integer id = outlines.get(stroke);
        if (id == null) {
            id = outlines.size() + 1;
            outlines.put(stroke, id);
        }
        return id;
    }

    private static final class Records {
        final int id;
        final Bytes root = new Bytes();
        final Bytes data;

        Records(int id) {
            this.id = id;
            this.data = new Bytes();
        }

        Records(Records parent) {
            this.id = parent.id;
            this.data = parent.data;
        }

        byte[] leaf(String tag, byte[] record) {
            if (record.length <= 8) {
                return chunk(tag, new Bytes().i(-1, record.length).raw(record).pad(16).array());
            }
            byte[] ref = chunk(tag, ints(id, record.length, data.size(), 0));
            data.raw(record);
            return ref;
        }
    }

    private static final class Box {
        final int left, bottom, right, top;

        Box(int left, int bottom, int right, int top) {
            this.left = left;
            this.bottom = bottom;
            this.right = right;
            this.top = top;
        }

        byte[] encode() { return ints(left, top, right, bottom); }

        byte[] outlined(int half) {
            return new Bytes().raw(encode()).i(left - half, top + half, right + half, bottom - half).array();
        }
    }

    private static final class Stroke {
        final int colour, width;
        final boolean dashed;

        Stroke(int colour, int width, boolean dashed) {
            this.colour = colour;
            this.width = width;
            this.dashed = dashed;
        }

        @Override public boolean equals(Object other) {
            if (!(other instanceof Stroke)) return false;
            Stroke stroke = (Stroke) other;
            return colour == stroke.colour && width == stroke.width && dashed == stroke.dashed;
        }

        @Override public int hashCode() { return 31 * (31 * colour + width) + (dashed ? 1 : 0); }
    }

    private static byte[] transform(int x, int y) {
        return new Bytes().i(96, 1, 16, 0xffff, 24, 96, 1740, 56).w(8).zero(6)
                .d(1, 0, x, 0, 1, y).zero(8).array();
    }

    private static byte[] configuration(int width, int height) {
        ByteBuffer fields = ByteBuffer.allocate(7944).order(ByteOrder.LITTLE_ENDIAN);
        fields.putInt(12, width).putInt(16, height).putShort(22, (short) (width > height ? 1 : 0));
        fields.putInt(24, 1).putInt(34, 1).putInt(38, 1).putInt(42, 31750);
        fields.putInt(670, -width / 2).putInt(674, -height / 2);
        fields.putDouble(678, 4).putDouble(686, 4).putShort(694, (short) 2).putDouble(696, 1);
        fields.putShort(704, (short) 2).putShort(706, (short) 2).putShort(708, (short) 1);
        fields.position(716);
        fields.put(ints(11811024, 11811024, 1, 1, 1, 11811024, 11811024, 1));
        for (int[] pair : new int[][]{{760, 1}, {761, 12}, {767, 5}, {777, 7}, {778, 16}, {819, 1},
                {869, 1}, {873, 1}, {877, 1}, {898, 255}, {902, 7}, {903, 16}, {942, 100},
                {945, 7}, {946, 16}, {971, 1}, {1007, 1}, {1083, 4}, {1084, 1}, {1100, 1}}) {
            fields.put(pair[0], (byte) pair[1]);
        }
        fields.putInt(811, 1).putInt(815, 1);
        fields.position(827);
        fields.put(ints(1, 50000, 50000, 1000, 2, 2, 1));
        fields.putShort(859, (short) 2).putShort(861, (short) 12700);
        byte[] colourHeader = {1, 12, 0, 0, 0, 5, 0, 5};
        fields.position(885);
        fields.put(colourHeader);
        fields.position(928);
        fields.put(colourHeader);
        for (int i = 0; i < 4; i++) fields.putDouble(1019 + i * 8, 1);
        fields.putInt(1051, 2).putDouble(1055, 0.2).putInt(1063, 1).putDouble(1067, 4).putDouble(1075, 4);
        fields.position(7360);
        fields.put(new Bytes().d(12).i(1, 1, 1).d(0.8165, 0.8165, 0.8165)
                .i(330000000, 90000000, 210000000).raw(utf16z("Isometric")).array());
        byte[] settings = new byte[371];
        for (int[] pair : new int[][]{{3, 1}, {19, 1}, {20, 12}, {24, 5}, {26, 5}, {32, 196}, {36, 7},
                {37, 16}, {62, 1}, {63, 12}, {67, 5}, {69, 5}, {75, 32}, {77, 196}, {79, 7},
                {80, 16}, {105, 1}, {106, 12}, {110, 5}, {112, 5}, {118, 196}, {120, 196},
                {122, 7}, {123, 16}, {302, 3}, {306, 1}, {310, 1}, {314, 1}, {322, 1}, {346, 2},
                {354, 4}, {358, 100}, {370, 1}}) {
            settings[pair[0]] = (byte) pair[1];
        }
        fields.putInt(0, 1300).putInt(4, 8315);
        byte[] result = new byte[8323], source = fields.array();
        System.arraycopy(source, 0, result, 0, 869);
        System.arraycopy(ints(1000, 1000), 0, result, 869, 8);
        System.arraycopy(source, 869, result, 877, 13);
        System.arraycopy(settings, 0, result, 890, settings.length);
        System.arraycopy(source, 882, result, 1261, source.length - 882);
        return result;
    }

    private static byte[] styles(int black, int clear, int noOutline) {
        Bytes result = new Bytes().i(5, 2, 1, 0, black).raw(TRANSFORM).i(2, 0, clear).raw(TRANSFORM)
                .i(1, 3, 0, noOutline, 1, 4, 0, 0xff, 0xff, 0xff, -1, 1, 1, 1,
                        42333, 42333, 42333, 64, 64, 64, 4);
        for (int i = 1; i <= 4; i++) result.i(4 + i, 0, i);
        result.i(1, 9, 0, 0x3ff, 0, 0, 1000000, 1000000, 1000000, 0, 2000000, 600000, 3000000, 0);
        result.i(1, 10, 0);
        for (int[] line : new int[][]{{-90909, 45455}, {-90909, 90909}, {-90909, 45455}, {-181819, 45455},
                {845455, 45455}, {868182, 90909}, {800000, 45455}, {890910, 45455}, {333333, 45455},
                {356060, 90909}, {378788, 45455}, {287878, 45455}}) {
            result.i(0, line[0], line[1]);
        }
        result.zero(20).i(1, 11, 0, 0);
        for (int i = 1; i <= 4; i++) result.i(2, i, 0, 0, 0, 0, 1, 3, 4, 4 + i, 9, 10, 11);
        return result.i(1, 5, 0, 0, 0, 0, 2, 3).array();
    }

    private static byte[] colourRecord(int rgb) {
        return new Bytes().w(5, 5).i(0, rgb & 0xffffff).array();
    }

    private static byte[] colourProperties(int rgb) {
        return new Bytes().b(1).i(12).raw(colourRecord(rgb)).b(7).i(16)
                .b(0x5b, 0x96, 0x73, 0x82, 0xfd, 0xa0, 0x34, 0x4e, 0xa5, 0xc2, 0xa2, 0x97, 0x20, 0x14, 0x6c, 0xc3)
                .zero(5).array();
    }

    private static byte[] fillRecord(int id, Integer rgb) {
        Bytes body = new Bytes().w(rgb == null ? 0 : 1);
        if (rgb != null) {
            byte[] ink = new Bytes().raw(colourProperties(rgb)).zero(8).raw(SCREEN).array();
            body.i(1300, ink.length).raw(ink).zero(8);
        }
        return new Bytes().i(id, 1300, body.size()).raw(body.array()).zero(8).array();
    }

    private static byte[] outlineRecord(int id, Stroke stroke) {
        int color = stroke == null ? 0 : stroke.colour;
        byte[] ink = colourProperties(color);
        boolean dashed = stroke != null && stroke.dashed;
        byte[] body = new Bytes().w(stroke == null ? 1 : dashed ? 4 : 2, 0, 0).i(stroke == null ? 0 : stroke.width)
                .w(100).i(0).raw(TRANSFORM, colourRecord(color)).zero(8).raw(SCREEN)
                .w(dashed ? 2 : 0, dashed ? 4 : 0, dashed ? 3 : 0).zero(26).pad(130).array();
        return new Bytes().i(id, 3, 4, 5000000, 2, ink.length).raw(ink).i(1, body.length).raw(body).zero(8).array();
    }

    private static byte[] transparency(int number, int alpha, int black) {
        return new Bytes().i(1300, 117).b(5).i(number, 0, 0).zero(16).i(1, -1).zero(20)
                .i(0).d(100 * (1 - alpha / 255.0), 0).i(0, 2).zero(20).i(black).zero(8).array();
    }

    private static String colourSpec(int color) {
        return "RGB255,USER," + ((color >>> 16) & 255) + "," + ((color >>> 8) & 255) + "," + (color & 255)
                + ",100,00000000-0000-0000-0000-000000000000";
    }

    private static String fillJson(Integer color) {
        return color == null ? "{\"type\":\"0\"}" : "{\"type\":\"1\",\"overprint\":\"0\",\"primaryColor\":\""
                + colourSpec(color) + "\",\"screenSpec\":\"0,0,45000000,60,0\"}";
    }

    private static String outlineJson(Stroke stroke) {
        return "{\"angle\":\"0\",\"aspect\":\"100\",\"behindFill\":\"0\",\"color\":\""
                + colourSpec(stroke == null ? 0 : stroke.colour)
                + "\",\"dashAdjust\":\"0\",\"dashDotSpec\":\"" + (stroke != null && stroke.dashed ? "2,4,3" : "0")
                + "\",\"dotLength\":\"0\",\"endCaps\":\"0\","
                + "\"joinType\":\"0\",\"justification\":\"0\",\"leftArrow\":\"|0\","
                + "\"leftArrowAttributes\":\"0|0|0|0|0|0|0\",\"matrix\":\"1,0,0,0,1,0\",\"miterLimit\":\"5\","
                + "\"overlapArrow\":\"0\",\"overprint\":\"0\",\"projectMatrix\":\"1,0,0,0,1,0\",\"rightArrow\":\"|0\","
                + "\"rightArrowAttributes\":\"0|0|0|0|0|0|0\",\"scaleWithObject\":\"0\","
                + "\"screenSpec\":\"0,0,45000000,60,0\",\"shareArrow\":\"0\","
                + (stroke == null ? "" : "\"type\":\"0\",") + "\"width\":\"" + (stroke == null ? 0 : stroke.width) + "\"}";
    }

    private static String fontJson(int height, int charset) {
        return "{\"overline\":\"0\",\"effect\":\"0\",\"version\":\"\",\"italic\":\"0\",\"weight\":\"64\","
                + "\"underline\":\"0\",\"charset\":\"" + charset + "\",\"technology\":\"4\",\"size\":\""
                + height + "\",\"font\":\"" + FONT + "\",\"script\":\"0\",\"strikeout\":\"0\"}";
    }

    private static String characterJson(int height, int colour) {
        return "{\"fill\":" + fillJson(colour) + ",\"angle\":\"0\",\"outline\":" + outlineJson(null)
                + ",\"RTL\":" + fontJson(height, 178) + ",\"latin\":" + fontJson(height, 0)
                + ",\"h_shift\":\"0\",\"v_shift\":\"0\",\"farEast\":" + fontJson(height, 128) + "}";
    }

    private static byte[] styleString(String value) {
        byte[] utf = utf8(value);
        return new Bytes().i(utf.length).raw(utf).array();
    }

    private static final class Text {
        final String text;
        final int height, colour;

        Text(String text, int height, int colour) {
            this.text = text;
            this.height = height;
            this.colour = colour;
        }

        byte[] record(int number, int x, int y) {
            int leading = (int) Math.round(height * 1.2);
            byte[] styles = styleString("{\"character\":" + characterJson(height, colour) + ",\"frame\":{},\"paragraph\":{"
                    + "\"interCharSpacing\":\"0\",\"interLineSpacing\":\"" + leading + "\",\"beforeParaSpacing\":\"" + leading
                    + "\",\"afterParaSpacing\":\"0\",\"spacingMethod\":\"1\",\"interLangSpacing\":\"0\","
                    + "\"interWordSpacing\":\"1000000\",\"maxInterWordSpacing\":\"3000000\","
                    + "\"maxInterCharSpacing\":\"2000000\",\"minInterWordSpacing\":\"600000\",\"justify\":\"1\","
                    + "\"thickOverlineAbsolute\":\"0\",\"thickAbsolute\":\"0\",\"dblStrikeout2Thickness\":\"45455\","
                    + "\"dblStrikeout2Distance\":\"287878\",\"dblOverline1Absolute\":\"0\",\"dblUnderline1Distance\":\"-90909\","
                    + "\"dblOverline2Absolute\":\"0\",\"dblStrikeout1Distance\":\"378788\",\"dblStrikeout1Absolute\":\"0\","
                    + "\"thickThickness\":\"90909\",\"dblUnderline2Distance\":\"-181819\",\"dblUnderline2Thickness\":\"45455\","
                    + "\"dblOverline1Thickness\":\"45455\",\"thickOverlineThickness\":\"90909\",\"dblStrikeout2Absolute\":\"0\","
                    + "\"thickStrikeoutAbsolute\":\"0\",\"thinThickness\":\"45455\",\"thinAbsolute\":\"0\","
                    + "\"dblUnderline1Absolute\":\"0\",\"dblUnderline2Absolute\":\"0\",\"dblUnderline1Thickness\":\"45455\","
                    + "\"thinOverlineAbsolute\":\"0\",\"thinOverlineThickness\":\"45455\",\"thinDistance\":\"-90909\","
                    + "\"dblOverline2Distance\":\"890910\",\"thinOverlineDistance\":\"845455\",\"dblOverline2Thickness\":\"45455\","
                    + "\"thinStrikeoutAbsolute\":\"0\",\"dblOverline1Distance\":\"800000\",\"thinStrikeoutDistance\":\"333333\","
                    + "\"thinStrikeoutThickness\":\"45455\",\"thickDistance\":\"-90909\",\"thickOverlineDistance\":\"868182\","
                    + "\"thickStrikeoutDistance\":\"356060\",\"thickStrikeoutThickness\":\"90909\",\"dblStrikeout1Thickness\":\"45455\"}}");
            String[] lines = text.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
            Bytes data = new Bytes().i(-1, -1, 0, -1, 8, 13, 0, 3, 0).w(1700).zero(3)
                    .i(1, number).d(1, 0, x, 0, 1, y).zero(12).i(lines.length);
            for (String line : lines) {
                if (line.length() >= 65535) throw new IllegalArgumentException("Для CDR слишком длинная строка подписи");
                data.i(1).zero(2).raw(styles).i(1).w(line.length() + 1, 0, 4)
                        .i(3).w('E', 'N', 'U').raw(styleString("{\"character\":{}}")).i(line.length());
                Bytes content = new Bytes();
                for (int i = 0; i < line.length(); i++) {
                    char c = line.charAt(i);
                    boolean wide = c > 127;
                    data.w(wide ? 1 : 0).zero(6);
                    if (wide) content.w(c);
                    else content.b(c);
                }
                data.i(content.size()).raw(content.array()).b(0);
            }
            return data.array();
        }
    }

    private static byte[] lineBreaking() {
        Bytes tables = new Bytes().i(14);
        lineBreakTable(tables, 81, "!%),.?]}??????????????????,.·:;?!????????’”) ?]}»???°'\"??%‰");
        tables.pad(312);
        lineBreakTable(tables, 20, "$([\\{?‘“(?[{<«????$");
        tables.pad(420);
        lineBreakTable(tables, 8, ",.????,.");
        return tables.pad(528).array();
    }

    private static void lineBreakTable(Bytes bytes, int count, String known) {
        bytes.i(count);
        for (int i = 0; i < count; i++) bytes.w(i < known.length() ? known.charAt(i) : '?');
    }

    private static byte[] loda(int kind, TreeMap<Integer, byte[]> args) {
        int types = 20 + (args.size() + 1) * 4, start = types + args.size() * 4;
        Bytes offsets = new Bytes(), data = new Bytes();
        for (byte[] bytes : args.descendingMap().values()) {
            offsets.i(start + data.size());
            data.raw(bytes);
        }
        Bytes header = new Bytes().i(start + data.size(), args.size(), 20, types, kind)
                .raw(offsets.array()).i(start + data.size());
        for (int tag : args.keySet()) header.i(tag);
        return header.raw(data.array()).array();
    }

    private static byte[] list(String kind, byte[]... children) {
        return chunk("LIST", new Bytes().raw(ascii(kind)).raw(children).array());
    }

    private static byte[] chunk(String tag, byte[] contents) {
        return new Bytes().raw(ascii(tag)).i(contents.length).raw(contents).zero(contents.length & 1).array();
    }

    private static int alpha(Integer color) { return color == null ? 0 : color >>> 24; }
    private static int units(double pixels) { return (int) Math.round(pixels * PIXEL); }
    private static byte[] ints(int... values) { return new Bytes().i(values).array(); }
    private static byte[] ascii(String value) { return value.getBytes(StandardCharsets.US_ASCII); }
    private static byte[] utf8(String value) { return value.getBytes(StandardCharsets.UTF_8); }
    private static byte[] utf16z(String value) { return (value.replace('\u0000', ' ') + "\u0000").getBytes(StandardCharsets.UTF_16LE); }
    private static byte[] guid() {
        UUID id = UUID.randomUUID();
        return ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();
    }

    private static final class Bytes {
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        Bytes i(int... values) {
            for (int value : values) b(value, value >>> 8, value >>> 16, value >>> 24);
            return this;
        }

        Bytes w(int... values) {
            for (int value : values) b(value, value >>> 8);
            return this;
        }

        Bytes d(double... values) {
            for (double value : values) {
                long bits = Double.doubleToRawLongBits(value);
                i((int) bits, (int) (bits >>> 32));
            }
            return this;
        }

        Bytes b(int... values) {
            for (int value : values) buffer.write(value);
            return this;
        }

        Bytes raw(byte[]... parts) {
            for (byte[] part : parts) buffer.write(part, 0, part.length);
            return this;
        }

        Bytes pad(int length) { return zero(length - size()); }
        Bytes zero(int count) { for (int i = 0; i < count; i++) buffer.write(0); return this; }
        int size() { return buffer.size(); }
        byte[] array() { return buffer.toByteArray(); }
    }
}
