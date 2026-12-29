package net.claustra01.tfcm.datagen;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModFileInfo;

/**
 * Surface sample (indicator) models. Each ore is given a shape matching its crystal habit; the faces are cut from
 * the ore's item texture like TFC's samples, with every UV fitted onto opaque pixels of that texture.
 */
final class IndicatorModels {
    private record Box(int x1, int y1, int z1, int x2, int y2, int z2, char axis, float angle) {
        float cx() {
            return (x1 + x2) / 2f;
        }

        float cz() {
            return (z1 + z2) / 2f;
        }
    }

    // TFC-IE Crossover and Metallum U models are shipped directly in assets/tfcm/models/block/groundcover.
    static final Set<String> BUNDLED_MODELS = Set.of("bauxite", "cobaltite", "galena", "monazite", "native_iridium",
            "native_osmium", "native_platinum", "rutile", "stibnite", "uraninite", "wolframite");

    enum Shape {
        NUGGETS_A(b(6, 0, 6, 8, 2, 8), b(8, 0, 8, 10, 1, 10), b(9, 0, 5, 10, 1, 6), b(5, 0, 9, 6, 1, 10)),
        NUGGETS_B(b(6, 0, 6, 9, 1, 9), b(7, 1, 7, 9, 2, 8), b(10, 0, 6, 11, 1, 8), b(5, 0, 9, 7, 1, 10)),
        CHUNK_A(b(6, 0, 6, 10, 1, 9), b(6, 1, 7, 9, 2, 9), b(10, 0, 7, 11, 1, 8), b(5, 0, 9, 7, 1, 10)),
        CHUNK_B(b(5, 0, 7, 8, 2, 10), b(8, 0, 6, 10, 1, 9), b(10, 0, 9, 11, 1, 10)),
        BLADES_A(b(5, 0, 7, 10, 1, 8), b(6, 0, 8, 11, 1, 9), r(6, 1, 7, 10, 2, 8, 'y', 22.5f), b(7, 0, 5, 8, 1, 7)),
        CUBES_A(b(6, 0, 6, 8, 2, 8), b(8, 0, 8, 10, 2, 10), b(5, 0, 9, 6, 1, 10), b(10, 0, 6, 11, 1, 7)),
        CUBES_B(b(6, 0, 6, 8, 2, 8), r(8, 0, 8, 10, 2, 10, 'y', 45f), b(9, 0, 5, 10, 1, 6)),
        CUBES_C(b(6, 0, 6, 10, 1, 10), b(7, 1, 6, 9, 2, 8), b(5, 0, 8, 6, 1, 9)),
        CRYSTALS_A(b(6, 0, 7, 10, 1, 9), b(6, 1, 7, 7, 3, 8), b(7, 1, 8, 10, 2, 9),
                r(8, 0, 5, 9, 1, 7, 'y', 22.5f), b(5, 0, 9, 6, 1, 10)),
        CRYSTALS_B(b(7, 0, 7, 9, 2, 9), b(7, 2, 7, 8, 3, 8), b(5, 0, 8, 7, 1, 9),
                b(8, 0, 5, 9, 1, 7), b(9, 0, 7, 11, 1, 8), b(8, 0, 9, 9, 1, 10)),
        CRYSTALS_C(b(5, 0, 7, 10, 1, 9), b(8, 1, 7, 10, 2, 8), b(6, 0, 5, 7, 1, 7), b(9, 0, 9, 10, 1, 10)),
        GEM_A(b(6, 0, 6, 9, 1, 9), b(7, 1, 7, 8, 2, 8), r(9, 0, 9, 10, 1, 10, 'y', 45f), b(5, 0, 8, 6, 1, 9)),
        GEM_B(b(6, 0, 7, 10, 2, 9), b(7, 0, 6, 9, 1, 7), b(7, 0, 9, 9, 1, 10), b(5, 0, 5, 6, 1, 6)),
        PEBBLES(b(5, 0, 6, 6, 1, 7), b(7, 0, 5, 9, 1, 6), b(9, 0, 7, 11, 1, 8),
                b(6, 0, 8, 8, 2, 10), b(9, 0, 9, 10, 1, 10)),
        CRUST_A(b(5, 0, 6, 9, 1, 9), b(9, 0, 7, 11, 1, 10), b(6, 1, 7, 8, 2, 8), b(7, 0, 9, 9, 1, 10)),
        CRUST_B(b(6, 0, 6, 10, 1, 10), b(6, 1, 6, 7, 2, 10), b(7, 1, 7, 10, 2, 8), b(5, 0, 7, 6, 1, 9)),
        LUMPS_A(b(6, 0, 6, 9, 2, 9), b(9, 0, 7, 11, 1, 9), b(6, 0, 9, 8, 1, 10), b(5, 0, 6, 6, 1, 7)),
        LUMPS_B(b(7, 0, 6, 10, 2, 8), b(5, 0, 8, 8, 1, 10), b(9, 0, 9, 11, 1, 10), b(8, 0, 8, 9, 1, 9));

        private final List<Box> boxes;

        Shape(Box... boxes) {
            this.boxes = List.of(boxes);
        }
    }

    /** Ore sample name to shape; excludes the bundled models. */
    static final Map<String, Shape> SHAPES = Map.ofEntries(
            Map.entry("native_naquadah", Shape.NUGGETS_B),
            Map.entry("mithril_matrix", Shape.CHUNK_A), Map.entry("magnesite", Shape.CHUNK_A),
            Map.entry("beryl", Shape.CRYSTALS_A),
            Map.entry("molybdenite", Shape.CHUNK_A),
            Map.entry("cinnabar", Shape.CHUNK_A),
            Map.entry("lapis_lazuli", Shape.CHUNK_B),
            Map.entry("cryolite", Shape.CHUNK_B),
            Map.entry("pyrolusite", Shape.BLADES_A),
            Map.entry("desh", Shape.NUGGETS_A), Map.entry("ostrum", Shape.CUBES_A),
            Map.entry("calorite", Shape.BLADES_A),
            Map.entry("pyrite", Shape.CUBES_A), Map.entry("sylvite", Shape.CUBES_A),
            Map.entry("fluorite", Shape.CUBES_B),
            Map.entry("thorianite", Shape.CUBES_B),
            Map.entry("halite", Shape.CUBES_C),
            Map.entry("quartz", Shape.CRYSTALS_A), Map.entry("rose_quartz", Shape.CRYSTALS_A),
            Map.entry("apatite", Shape.CRYSTALS_A),
            Map.entry("certus_quartz", Shape.CRYSTALS_A),
            Map.entry("amethyst", Shape.CRYSTALS_B), Map.entry("nether_quartz", Shape.CRYSTALS_B),
            Map.entry("spodumene", Shape.CRYSTALS_C), Map.entry("zircon", Shape.CRYSTALS_C),
            Map.entry("vanadinite", Shape.CRYSTALS_C),
            Map.entry("emerald", Shape.CRYSTALS_C), Map.entry("topaz", Shape.CRYSTALS_C),
            Map.entry("diamond", Shape.GEM_A),
            Map.entry("ruby", Shape.GEM_B), Map.entry("sapphire", Shape.GEM_B),
            Map.entry("opal", Shape.PEBBLES),
            Map.entry("saltpeter", Shape.CRUST_A), Map.entry("sulfur", Shape.CRUST_A), Map.entry("borax", Shape.CRUST_A),
            Map.entry("gypsum", Shape.CRUST_B),
            Map.entry("bituminous_coal", Shape.LUMPS_A), Map.entry("graphite", Shape.LUMPS_A),
            Map.entry("lignite", Shape.LUMPS_B));

    private static final String[] FACES = {"north", "east", "south", "west", "up", "down"};
    private final Map<String, Mask> masks = new HashMap<>();
    private final ExistingFileHelper existing;

    IndicatorModels(ExistingFileHelper existing) {
        this.existing = existing;
    }

    JsonObject model(String ore, String texture) {
        Shape shape = SHAPES.get(ore);
        if (shape == null) throw new IllegalStateException("No indicator shape for " + ore);
        Mask mask = masks.computeIfAbsent(texture, this::load);
        JsonObject json = new JsonObject();
        JsonObject textures = new JsonObject();
        textures.addProperty("0", texture);
        textures.addProperty("particle", texture);
        json.add("textures", textures);
        JsonArray elements = new JsonArray();
        for (int i = 0; i < shape.boxes.size(); i++) elements.add(element(shape.boxes.get(i), mask, texture + "#" + i));
        json.add("elements", elements);
        return json;
    }

    private static JsonObject element(Box box, Mask mask, String key) {
        JsonObject json = new JsonObject();
        json.add("from", vector(box.x1, box.y1, box.z1));
        json.add("to", vector(box.x2, box.y2, box.z2));
        if (box.axis != 0) {
            JsonObject rotation = new JsonObject();
            rotation.addProperty("angle", box.angle);
            rotation.addProperty("axis", String.valueOf(box.axis));
            rotation.add("origin", vector(box.cx(), box.y1, box.cz()));
            json.add("rotation", rotation);
        }
        int dx = box.x2 - box.x1;
        int dy = box.y2 - box.y1;
        int dz = box.z2 - box.z1;
        JsonObject faces = new JsonObject();
        for (String face : FACES) {
            // Bottoms of raised pieces sit inside the pieces below them.
            if (face.equals("down") && box.y1 > 0) continue;
            int width = switch (face) {
                case "east", "west" -> dz;
                default -> dx;
            };
            int height = switch (face) {
                case "up", "down" -> dz;
                default -> dy;
            };
            JsonObject value = new JsonObject();
            value.add("uv", mask.fit(width, height, key + face));
            value.addProperty("texture", "#0");
            if (face.equals("down")) value.addProperty("cullface", "down");
            faces.add(face, value);
        }
        json.add("faces", faces);
        return json;
    }

    private static JsonArray vector(float... values) {
        JsonArray array = new JsonArray();
        for (float value : values) {
            if (value == Math.rint(value)) array.add((int) value);
            else array.add(value);
        }
        return array;
    }

    private static Box b(int x1, int y1, int z1, int x2, int y2, int z2) {
        return new Box(x1, y1, z1, x2, y2, z2, (char) 0, 0);
    }

    private static Box r(int x1, int y1, int z1, int x2, int y2, int z2, char axis, float angle) {
        return new Box(x1, y1, z1, x2, y2, z2, axis, angle);
    }

    private Mask load(String texture) {
        ResourceLocation id = ResourceLocation.parse(texture);
        String path = "assets/" + id.getNamespace() + "/textures/" + id.getPath() + ".png";
        try (InputStream stream = open(id, path)) {
            BufferedImage image = ImageIO.read(stream);
            if (image == null) throw new IllegalStateException("Unreadable indicator texture " + texture);
            return new Mask(image);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read indicator texture " + texture, e);
        }
    }

    private InputStream open(ResourceLocation id, String path) throws IOException {
        IModFileInfo mod = ModList.get().getModFileById(id.getNamespace());
        if (mod != null) {
            Path packed = mod.getFile().findResource(path.split("/"));
            if (Files.isRegularFile(packed)) return Files.newInputStream(packed);
        }
        // Vanilla client assets and the --existing resource directories.
        return existing.getResource(id, PackType.CLIENT_RESOURCES, ".png", "textures").open();
    }

    /** Opaque pixels of a texture, scaled to model UV units. */
    private static final class Mask {
        private final int size;
        private final boolean[][] opaque;
        private final boolean[][] interior;

        Mask(BufferedImage image) {
            size = image.getWidth();
            if (image.getHeight() != size) throw new IllegalStateException("Indicator texture must be square");
            opaque = new boolean[size][size];
            for (int v = 0; v < size; v++) {
                for (int u = 0; u < size; u++) opaque[v][u] = (image.getRGB(u, v) >>> 24) != 0;
            }
            // Pixels whose four neighbours are opaque: avoids the dark item outline where possible.
            interior = new boolean[size][size];
            for (int v = 1; v < size - 1; v++) {
                for (int u = 1; u < size - 1; u++) {
                    interior[v][u] = opaque[v][u] && opaque[v - 1][u] && opaque[v + 1][u] && opaque[v][u - 1]
                            && opaque[v][u + 1];
                }
            }
        }

        JsonArray fit(int width, int height, String key) {
            int scale = size / 16;
            int w = width * scale;
            int h = height * scale;
            while (true) {
                for (boolean[][] pixels : new boolean[][][] {interior, opaque}) {
                    List<int[]> candidates = candidates(pixels, w, h);
                    if (!candidates.isEmpty()) {
                        int[] at = candidates.get(Math.floorMod(key.hashCode(), candidates.size()));
                        JsonArray uv = new JsonArray();
                        uv.add(at[0] / (float) scale);
                        uv.add(at[1] / (float) scale);
                        uv.add((at[0] + w) / (float) scale);
                        uv.add((at[1] + h) / (float) scale);
                        return integral(uv);
                    }
                }
                // Stretch a smaller opaque patch over faces wider than the texture's opaque area.
                if (w >= h && w > 1) w--;
                else if (h > 1) h--;
                else throw new IllegalStateException("Indicator texture has no opaque pixel");
            }
        }

        private List<int[]> candidates(boolean[][] pixels, int w, int h) {
            List<int[]> list = new ArrayList<>();
            for (int v = 0; v + h <= size; v++) {
                for (int u = 0; u + w <= size; u++) {
                    if (filled(pixels, u, v, w, h)) list.add(new int[] {u, v});
                }
            }
            return list;
        }

        private static boolean filled(boolean[][] pixels, int u, int v, int w, int h) {
            for (int y = v; y < v + h; y++) {
                for (int x = u; x < u + w; x++) {
                    if (!pixels[y][x]) return false;
                }
            }
            return true;
        }

        private static JsonArray integral(JsonArray uv) {
            JsonArray out = new JsonArray();
            for (var value : uv) {
                float f = value.getAsFloat();
                if (f == Math.rint(f)) out.add((int) f);
                else out.add(f);
            }
            return out;
        }
    }
}
