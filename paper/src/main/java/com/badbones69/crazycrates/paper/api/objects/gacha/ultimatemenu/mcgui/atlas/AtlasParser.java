package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.atlas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses an atlas JSON (+ PNG) and returns tile textures by material and custom_model_data.
 *
 * Tile id format example:
 *   minecraft:chest[custom_model_data={floats:[1000001.0f]}]
 *
 * Requires Gson (com.google.code.gson:gson).
 */
public final class AtlasParser {

    // ---------------------------------------------------------------- Gson models

    public static final class Tile {
        public String id;
        public String kind;
        public String source;
        public String model;
        public int col, row, x, y, width, height;

        // parsed from id (ignored by Gson)
        private transient String material;
        private transient List<Float> floats = Collections.emptyList();
        private transient List<String> strings = Collections.emptyList();
        private transient List<Boolean> flags = Collections.emptyList();
        private transient List<Integer> colors = Collections.emptyList();
        private transient BufferedImage cache;

        public String material() { return material; }
        public List<Float> floats() { return floats; }
        public List<String> strings() { return strings; }
        public List<Boolean> flags() { return flags; }
        public List<Integer> colors() { return colors; }

        @Override public String toString() { return id; }
    }

    private static final class Element {
        int tileSize;
        int columns;
        int count;
        List<Tile> tiles;
    }

    // ---------------------------------------------------------------- state

    private static final Gson GSON = new GsonBuilder().create();
    private static final Pattern CMD = Pattern.compile("custom_model_data=\\{([^}]*)}");
    private static final Pattern LIST_TEMPLATE = Pattern.compile("%s:\\[([^\\]]*)]");

    private final BufferedImage atlas;
    private final int tileSize;
    private final List<Tile> tiles;

    /** material|firstFloat -> tile */
    private final Map<String, Tile> byFloat = new HashMap<>();
    /** material|firstString -> tile */
    private final Map<String, Tile> byString = new HashMap<>();
    /** material (no custom model data) -> tile */
    private final Map<String, Tile> plain = new HashMap<>();
    /** material -> all tiles */
    private final Map<String, List<Tile>> byMaterial = new HashMap<>();

    // ---------------------------------------------------------------- loading

    public static AtlasParser load(Path json, Path png) {
        try (Reader r = Files.newBufferedReader(json, StandardCharsets.UTF_8)) {
            BufferedImage img = ImageIO.read(png.toFile());
            if (img == null) throw new IOException("Could not read atlas image: " + png);
            return new AtlasParser(r, img);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private AtlasParser(Reader jsonReader, BufferedImage atlasImage) {
        this.atlas = atlasImage;

        JsonObject root = GSON.fromJson(jsonReader, JsonObject.class);
        JsonElement el = root.has("element") ? root.get("element") : root;
        Element element = GSON.fromJson(el, Element.class);

        this.tileSize = element.tileSize;
        this.tiles = element.tiles == null ? List.of() : element.tiles;

        for (Tile t : tiles) {
            parseId(t);
            index(t);
        }
    }

    // ---------------------------------------------------------------- id parsing

    private static String normalizeMaterial(String material) {
        String m = material.trim().toLowerCase(Locale.ROOT);
        return m.indexOf(':') < 0 ? "minecraft:" + m : m;
    }

    private static void parseId(Tile t) {
        String id = t.id;
        int bracket = id.indexOf('[');
        t.material = normalizeMaterial(bracket < 0 ? id : id.substring(0, bracket));

        Matcher m = CMD.matcher(id);
        if (!m.find()) return;
        String body = m.group(1);

        t.floats = new ArrayList<>();
        for (String s : listOf(body, "floats")) {
            try {
                t.floats.add(Float.parseFloat(s.replaceAll("[fFdD]$", "")));
            } catch (NumberFormatException ignored) { }
        }
        t.strings = new ArrayList<>();
        for (String s : listOf(body, "strings")) {
            t.strings.add(s.replaceAll("^\"|\"$", ""));
        }
        t.flags = new ArrayList<>();
        for (String s : listOf(body, "flags")) {
            t.flags.add(Boolean.parseBoolean(s));
        }
        t.colors = new ArrayList<>();
        for (String s : listOf(body, "colors")) {
            try {
                t.colors.add(Integer.parseInt(s));
            } catch (NumberFormatException ignored) { }
        }
    }

    private static List<String> listOf(String body, String name) {
        Matcher m = Pattern.compile(String.format(LIST_TEMPLATE.pattern(), name)).matcher(body);
        if (!m.find()) return List.of();
        List<String> out = new ArrayList<>();
        for (String part : m.group(1).split(",")) {
            String p = part.trim();
            if (!p.isEmpty()) out.add(p);
        }
        return out;
    }

    private void index(Tile t) {
        byMaterial.computeIfAbsent(t.material, k -> new ArrayList<>()).add(t);

        boolean hasCmd = !t.floats.isEmpty() || !t.strings.isEmpty()
                || !t.flags.isEmpty() || !t.colors.isEmpty();
        if (!hasCmd) {
            plain.putIfAbsent(t.material, t);
            return;
        }
        if (!t.floats.isEmpty()) {
            byFloat.putIfAbsent(floatKey(t.material, t.floats.getFirst()), t);
        }
        if (!t.strings.isEmpty()) {
            byString.putIfAbsent(stringKey(t.material, t.strings.getFirst()), t);
        }
    }

    private static String floatKey(String material, float value) {
        return material + "|" + Float.floatToIntBits(value);
    }

    private static String stringKey(String material, String value) {
        return material + "|" + value;
    }

    // ---------------------------------------------------------------- lookups (tiles)

    /** Tile for material + custom_model_data float (first entry of the floats list). */
    public Optional<Tile> findTile(String material, float customModelData) {
        return Optional.ofNullable(byFloat.get(floatKey(normalizeMaterial(material), customModelData)));
    }

    /** Tile for material + custom_model_data string (first entry of the strings list). */
    public Optional<Tile> findTile(String material, String customModelDataString) {
        return Optional.ofNullable(byString.get(stringKey(normalizeMaterial(material), customModelDataString)));
    }

    /** Tile for a material with no custom model data. */
    public Optional<Tile> findTile(String material) {
        return Optional.ofNullable(plain.get(normalizeMaterial(material)));
    }

    /** Tile whose floats list exactly equals the given list. */
    public Optional<Tile> findTileExact(String material, List<Float> floats) {
        String mat = normalizeMaterial(material);
        return byMaterial.getOrDefault(mat, List.of()).stream()
                .filter(t -> t.floats.equals(floats))
                .findFirst();
    }

    /** All tiles for a material. */
    public List<Tile> tilesOf(String material) {
        return Collections.unmodifiableList(byMaterial.getOrDefault(normalizeMaterial(material), List.of()));
    }

    public List<Tile> allTiles() {
        return Collections.unmodifiableList(tiles);
    }

    public int tileSize() { return tileSize; }

    // ---------------------------------------------------------------- lookups (images)

    /** Texture for material + custom_model_data float, or null if not found. */
    public BufferedImage getTexture(String material, float customModelData) {
        return findTile(material, customModelData).map(this::imageOf).orElse(null);
    }

    /** Texture for material + custom_model_data string, or null if not found. */
    public BufferedImage getTexture(String material, String customModelDataString) {
        return findTile(material, customModelDataString).map(this::imageOf).orElse(null);
    }

    /** Texture for a material without custom model data, or null if not found. */
    public BufferedImage getTexture(String material) {
        return findTile(material).map(this::imageOf).orElse(null);
    }

    /** Returns a copy of the tile's image, so callers can modify it freely. */
    public BufferedImage imageOf(Tile t) {
        if (t.cache == null) {
            int w = t.width > 0 ? t.width : tileSize;
            int h = t.height > 0 ? t.height : tileSize;
            int x = t.width > 0 || t.x != 0 ? t.x : t.col * tileSize;
            int y = t.height > 0 || t.y != 0 ? t.y : t.row * tileSize;

            if (x < 0 || y < 0 || x + w > atlas.getWidth() || y + h > atlas.getHeight()) {
                throw new IllegalStateException("Tile out of atlas bounds: " + t.id
                        + " (" + x + "," + y + " " + w + "x" + h + ")");
            }
            t.cache = copy(atlas.getSubimage(x, y, w, h));
        }
        return copy(t.cache);
    }

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }

    // ---------------------------------------------------------------- example

//    public static void main(String[] args) throws IOException {
//        AtlasParser atlas = AtlasParser.load(Path.of("atlas.json"), Path.of("atlas.png"));
//        System.out.println("Loaded " + atlas.allTiles().size() + " tiles");
//
//        // minecraft:chest[custom_model_data={floats:[1000001.0f]}]
//        BufferedImage img = atlas.getTexture("minecraft:paper", 50143f);
//        if (img != null) {
//            ImageIO.write(img, "png", Path.of("chest_1000001.png").toFile());
//            System.out.println("Saved chest_1000001.png");
//        } else {
//            System.out.println("Not found");
//        }
//    }
}