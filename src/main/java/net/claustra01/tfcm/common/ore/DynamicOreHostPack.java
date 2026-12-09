package net.claustra01.tfcm.common.ore;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.config.TFCMConfig;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

public final class DynamicOreHostPack extends AbstractPackResources {
    private static final Gson GSON = new Gson();
    private static final List<String> LOCALES = List.of("en_us", "ja_jp", "ru_ru");
    private static Map<String, byte[]> cachedResources;

    private final PackType packType;
    private final byte[] metadata;

    private DynamicOreHostPack(PackLocationInfo location, PackType packType) {
        super(location);
        this.packType = packType;
        this.metadata = packMcmeta(packType);
    }

    public static void addPackFinders(AddPackFindersEvent event) {
        PackType packType = event.getPackType();
        if (packType != PackType.CLIENT_RESOURCES && packType != PackType.SERVER_DATA) return;
        String id = TFCM.MOD_ID + "_ore_hosts_" + (packType == PackType.CLIENT_RESOURCES ? "assets" : "data");
        PackLocationInfo info = new PackLocationInfo(
                id,
                Component.literal("TFCM Ore Hosts"),
                PackSource.BUILT_IN,
                Optional.empty());
        Pack pack = Pack.readMetaAndCreate(
                info,
                BuiltInPackSource.fixedResources(new DynamicOreHostPack(info, packType)),
                packType,
                new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack != null) {
            event.addRepositorySource(consumer -> consumer.accept(pack));
        }
    }

    public static InputStream openResource(String path) {
        byte[] bytes = resources().get(path);
        return bytes != null ? new ByteArrayInputStream(bytes) : null;
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
        if (elements.length == 1 && PACK_META.equals(elements[0])) {
            return () -> new ByteArrayInputStream(metadata);
        }
        return null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != packType) return null;
        byte[] bytes = resources().get(prefix(type) + "/" + location.getNamespace() + "/" + location.getPath());
        return bytes != null ? () -> new ByteArrayInputStream(bytes) : null;
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput resourceOutput) {
        if (type != packType) return;
        String base = prefix(type) + "/" + namespace + "/";
        String normalized = path.isEmpty() ? "" : (path.endsWith("/") ? path : path + "/");
        String dirPrefix = base + normalized;
        for (Map.Entry<String, byte[]> entry : resources().entrySet()) {
            String key = entry.getKey();
            if (key.startsWith(dirPrefix)) {
                byte[] bytes = entry.getValue();
                resourceOutput.accept(
                        ResourceLocation.fromNamespaceAndPath(namespace, key.substring(base.length())),
                        () -> new ByteArrayInputStream(bytes));
            }
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        if (type != packType) return Set.of();
        String prefix = prefix(type) + "/";
        Set<String> namespaces = new LinkedHashSet<>();
        for (String key : resources().keySet()) {
            if (!key.startsWith(prefix)) continue;
            int slash = key.indexOf('/', prefix.length());
            if (slash > prefix.length()) namespaces.add(key.substring(prefix.length(), slash));
        }
        return Set.copyOf(namespaces);
    }

    @Override
    public void close() {
    }

    private static String prefix(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? "assets" : "data";
    }

    private static synchronized Map<String, byte[]> resources() {
        if (cachedResources != null) return cachedResources;
        Map<String, byte[]> files = new LinkedHashMap<>();
        List<Variant> variants = enabledVariants();
        Map<String, String> hosts = TFCMConfig.oreHosts();
        List<String> allBlockIds = new ArrayList<>();
        List<String> mineralBlockIds = new ArrayList<>();

        for (Variant variant : variants) {
            for (Map.Entry<String, String> hostEntry : hosts.entrySet()) {
                String host = hostEntry.getKey();
                String texture = hostEntry.getValue();
                String path = variant.name() + "/" + host;
                String modelId = "tfcm:block/ore/" + path;
                putJson(files, "assets/tfcm/models/block/ore/" + path + ".json",
                        oreModel(texture, variant.overlay()));
                putJson(files, "assets/tfcm/models/item/ore/" + path + ".json", parentModel(modelId));
                putJson(files, "assets/tfcm/blockstates/ore/" + path + ".json", blockState(modelId));
                putJson(files, "data/tfcm/loot_table/blocks/ore/" + path + ".json", blockLoot(variant.drop()));
                String blockId = "tfcm:ore/" + path;
                allBlockIds.add(blockId);
                if (variant.mineral()) mineralBlockIds.add(blockId);
            }
        }

        for (String locale : LOCALES) {
            JsonObject baseLang = readClasspathLang(locale);
            JsonObject prospected = new JsonObject();
            for (Variant variant : variants) {
                String langKey = variant.baseOre().equals("pyrite")
                        ? "tfcm.ore_name.pyrite.prospected"
                        : "tfcm.ore_name." + variant.baseOre();
                String oreName = baseLang.has(langKey) ? baseLang.get(langKey).getAsString() : variant.baseOre();
                for (String host : hosts.keySet()) {
                    prospected.addProperty("block.tfcm.ore." + variant.name() + "." + host + ".prospected", oreName);
                }
            }
            putJson(files, "assets/tfcm/lang/" + locale + ".json", prospected);
        }

        putJson(files, "data/c/tags/block/ores.json", tag(allBlockIds));
        putJson(files, "data/tfcm/tags/block/ores.json", tag(allBlockIds));
        if (ModList.get().isLoaded("precisionprospecting")) {
            putJson(files, "data/precisionprospecting/tags/block/prospectable_mineral.json", tag(mineralBlockIds));
        }
        cachedResources = Map.copyOf(files);
        return cachedResources;
    }

    private static List<Variant> enabledVariants() {
        List<Variant> variants = new ArrayList<>();
        for (Ore ore : Ore.values()) {
            if (!TFCMConfig.isOreEnabled(ore.id())) continue;
            if (ore.graded()) {
                for (OreGrade grade : OreGrade.values()) {
                    String name = ore.itemName(grade);
                    variants.add(new Variant(name, ore.id(), "tfcm:block/ore/" + name, "tfcm:ore/" + name, false));
                }
            } else {
                String name = ore.id();
                boolean mineral = ore == Ore.QUARTZ || ore == Ore.ROSE_QUARTZ || ore == Ore.FLUORITE;
                variants.add(new Variant(name, name, "tfcm:block/ore/" + name, "tfcm:ore/" + name, mineral));
            }
        }
        for (String ore : TfcOre.GRADED) {
            if (!TFCMConfig.isOreEnabled(ore)) continue;
            for (OreGrade grade : OreGrade.values()) {
                String name = grade.id() + "_" + ore;
                variants.add(new Variant(name, ore, "tfc:block/ore/" + name, "tfc:ore/" + name, false));
            }
        }
        for (String ore : TfcOre.UNGRADED) {
            if (!TFCMConfig.isOreEnabled(ore)) continue;
            variants.add(new Variant(ore, ore, "tfc:block/ore/" + ore, "tfc:ore/" + ore, true));
        }
        if (ModList.get().isLoaded("firmalife") && TFCMConfig.isOreEnabled("chromite")) {
            for (OreGrade grade : OreGrade.values()) {
                String name = grade.id() + "_chromite";
                variants.add(new Variant(name, "chromite",
                        "firmalife:block/ore/" + name, "firmalife:ore/" + name, false));
            }
        }
        return variants;
    }

    private static JsonObject readClasspathLang(String locale) {
        try (InputStream stream = DynamicOreHostPack.class.getResourceAsStream(
                "/assets/tfcm/lang/" + locale + ".json")) {
            if (stream == null) return new JsonObject();
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException exception) {
            return new JsonObject();
        }
    }

    private static void putJson(Map<String, byte[]> files, String path, JsonObject json) {
        files.put(path, GSON.toJson(json).getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] packMcmeta(PackType type) {
        JsonObject pack = new JsonObject();
        pack.addProperty("pack_format", SharedConstants.getCurrentVersion().getPackVersion(type));
        pack.addProperty("description", "TFCM dynamic ore hosts");
        JsonObject root = new JsonObject();
        root.add("pack", pack);
        return GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
    }

    private static JsonObject oreModel(String base, String overlay) {
        JsonObject json = new JsonObject();
        json.addProperty("parent", "tfc:block/ore");
        JsonObject textures = new JsonObject();
        textures.addProperty("all", base);
        textures.addProperty("particle", base);
        textures.addProperty("overlay", overlay);
        json.add("textures", textures);
        return json;
    }

    private static JsonObject parentModel(String parent) {
        JsonObject json = new JsonObject();
        json.addProperty("parent", parent);
        return json;
    }

    private static JsonObject blockState(String model) {
        JsonObject json = new JsonObject();
        JsonObject variants = new JsonObject();
        JsonObject value = new JsonObject();
        value.addProperty("model", model);
        variants.add("", value);
        json.add("variants", variants);
        return json;
    }

    private static JsonObject blockLoot(String drop) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "minecraft:block");
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", drop);
        JsonArray entries = new JsonArray();
        entries.add(entry);
        JsonObject pool = new JsonObject();
        pool.addProperty("rolls", 1);
        pool.add("entries", entries);
        JsonObject survivesExplosion = new JsonObject();
        survivesExplosion.addProperty("condition", "minecraft:survives_explosion");
        JsonArray poolConditions = new JsonArray();
        poolConditions.add(survivesExplosion);
        pool.add("conditions", poolConditions);
        JsonArray pools = new JsonArray();
        pools.add(pool);
        json.add("pools", pools);
        return json;
    }

    private static JsonObject tag(List<String> values) {
        JsonObject json = new JsonObject();
        json.addProperty("replace", false);
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        json.add("values", array);
        return json;
    }

    private record Variant(String name, String baseOre, String overlay, String drop, boolean mineral) {
    }
}
