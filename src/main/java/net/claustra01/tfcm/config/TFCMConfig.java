package net.claustra01.tfcm.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;

import net.claustra01.tfcm.common.metal.Metal;
import net.claustra01.tfcm.common.ore.Ore;
import net.claustra01.tfcm.common.ore.TfcOre;
import net.claustra01.tfcm.common.processing.ProcessingSeries;
import net.dries007.tfc.common.blocks.rock.Rock;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.data.loading.DatagenModLoader;

public final class TFCMConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLE_CUSTOM_VEIN_GENERATION;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_METALS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_ORES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ORE_HOSTS;
    public static final ModConfigSpec.IntValue PROSPECTOR_DRILL_PRIMARY_RADIUS;
    public static final ModConfigSpec.IntValue PROSPECTOR_DRILL_SECONDARY_RADIUS;
    public static final ModConfigSpec.IntValue PROSPECTOR_DRILL_DISPLACEMENT;
    private static final List<String> DEFAULT_DISABLED_METALS = List.of(
            "desh", "ostrum", "calorite", "etrium",
            "refined_obsidian", "refined_glowstone", "draconium", "awakened_draconium");
    private static final List<String> DEFAULT_DISABLED_ORES = List.of(
            "desh", "ostrum", "calorite");
    private static final List<String> DEFAULT_ORE_HOSTS = List.of(
            "netherrack=minecraft:block/netherrack",
            "end_stone=minecraft:block/end_stone");
    private static final Set<String> TFC_ROCKS = Arrays.stream(Rock.values())
            .map(Rock::getSerializedName).collect(java.util.stream.Collectors.toUnmodifiableSet());
    private static Set<String> disabledMetals = Set.copyOf(DEFAULT_DISABLED_METALS);
    private static Set<String> disabledOres = Set.copyOf(DEFAULT_DISABLED_ORES);
    private static Map<String, String> oreHosts = parseOreHosts(DEFAULT_ORE_HOSTS);

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        ENABLE_CUSTOM_VEIN_GENERATION = builder
                .comment("Replace TFC overworld veins and TFCM geodes with config/tfcm/*.yaml world generation")
                .define("enableCustomVeinGeneration", true);
        DISABLED_METALS = builder.comment("Content is disabled after the game is restarted.",
                listComment("Accepted metal IDs:", metalIds()))
                .defineListAllowEmpty("disabledMetals", () -> DEFAULT_DISABLED_METALS, value -> value instanceof String);
        DISABLED_ORES = builder.comment("Unknown IDs are ignored. Content is disabled after the game is restarted.",
                listComment("Accepted ore IDs:", oreIds()))
                .defineListAllowEmpty("disabledOres", () -> DEFAULT_DISABLED_ORES, value -> value instanceof String);
        ORE_HOSTS = builder.comment(
                "Extra host rocks for ores in <suffix>=<texture_id> format. Changes take effect after restart.",
                "Example: blackstone=minecraft:block/blackstone")
                .defineListAllowEmpty("oreHosts", () -> DEFAULT_ORE_HOSTS, value -> value instanceof String);
        PROSPECTOR_DRILL_PRIMARY_RADIUS = builder
                .comment("The primary (perpendicular) scan radius of Prospector's Drills")
                .defineInRange("prospectorDrillPrimaryRadius", 3, 0, 25);
        PROSPECTOR_DRILL_SECONDARY_RADIUS = builder
                .comment("The secondary (depth) scan radius of Prospector's Drills")
                .defineInRange("prospectorDrillSecondaryRadius", 12, 0, 25);
        PROSPECTOR_DRILL_DISPLACEMENT = builder
                .comment("The centre displacement of Prospector's Drills away from the clicked face")
                .defineInRange("prospectorDrillDisplacement", 10, 0, 25);
        SPEC = builder.build();
    }

    public static void loadDisabledContent() {
        if (DatagenModLoader.isRunningDataGen()) {
            disabledMetals = Set.of();
            disabledOres = Set.of();
            return;
        }
        Path path = FMLPaths.CONFIGDIR.get().resolve("tfcm-common.toml");
        if (!Files.isRegularFile(path)) return;
        try (CommentedFileConfig config = CommentedFileConfig.of(path)) {
            config.load();
            if (config.get("disabledMetals") instanceof List<?> configuredMetals) {
                disabledMetals = acceptedValues(configuredMetals, metalIds());
            }
            if (config.get("disabledOres") instanceof List<?> configuredOres) {
                disabledOres = acceptedValues(configuredOres, oreIds());
            }
            if (config.get("oreHosts") instanceof List<?> configuredHosts) {
                oreHosts = parseOreHosts(configuredHosts);
            }
        }
    }

    public static boolean isMetalEnabled(Metal metal) {
        return !disabledMetals.contains(metal.id());
    }

    public static boolean isOreEnabled(String ore) {
        return !disabledOres.contains(ore);
    }

    public static Map<String, String> oreHosts() {
        return oreHosts;
    }

    public static List<String> metalIds() {
        return Arrays.stream(Metal.values()).map(Metal::id).toList();
    }

    public static List<String> oreIds() {
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        Arrays.stream(Ore.values()).map(Ore::id).forEach(ids::add);
        Arrays.stream(ProcessingSeries.values()).map(ProcessingSeries::id).forEach(ids::add);
        ids.addAll(TfcOre.GRADED);
        ids.addAll(TfcOre.samples());
        return List.copyOf(ids);
    }

    public static String listComment(String header, List<String> ids) {
        var lines = new ArrayList<String>();
        for (int i = 0; i < ids.size(); i += 5) {
            lines.add("  " + String.join(", ", ids.subList(i, Math.min(i + 5, ids.size()))));
        }
        return header + "\n" + String.join(",\n", lines);
    }

    public static void onLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() != SPEC) return;
        Path path = FMLPaths.CONFIGDIR.get().resolve(event.getConfig().getFileName());
        if (!Files.isRegularFile(path)) return;
        try {
            String content = Files.readString(path);
            String formatted = content.replaceAll("(?m)^([^#\\r\\n].*)(\\R)(?=#)", "$1$2$2");
            if (!formatted.equals(content)) {
                Files.writeString(path, formatted);
            }
        } catch (IOException ignored) {
        }
    }

    private static Map<String, String> parseOreHosts(List<?> configured) {
        Map<String, String> hosts = new LinkedHashMap<>();
        for (Object value : configured) {
            if (!(value instanceof String entry)) continue;
            int eq = entry.indexOf('=');
            if (eq <= 0 || eq != entry.lastIndexOf('=')) continue;
            String suffix = entry.substring(0, eq).trim();
            String texture = entry.substring(eq + 1).trim();
            if (suffix.isEmpty() || suffix.contains("/") || !ResourceLocation.isValidPath(suffix)
                    || TFC_ROCKS.contains(suffix) || texture.isEmpty() || ResourceLocation.tryParse(texture) == null) {
                continue;
            }
            hosts.put(suffix, texture);
        }
        return Collections.unmodifiableMap(hosts);
    }

    private static Set<String> acceptedValues(List<?> configured, List<String> accepted) {
        if (configured == null) return Set.of();
        Set<String> values = new LinkedHashSet<>();
        for (Object value : configured) if (value instanceof String name && accepted.contains(name)) values.add(name);
        return Set.copyOf(values);
    }

    private TFCMConfig() {
    }
}
