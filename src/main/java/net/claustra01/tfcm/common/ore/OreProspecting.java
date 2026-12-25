package net.claustra01.tfcm.common.ore;

import java.util.Map;
import java.util.function.Supplier;

import net.claustra01.tfcm.config.TFCMConfig;
import net.claustra01.tfcm.registry.TFCMBlocks;
import net.dries007.tfc.common.items.PropickItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;

public final class OreProspecting {
    private OreProspecting() {
    }

    public static void registerRepresentatives() {
        for (Ore ore : Ore.values()) {
            Map<String, ? extends Supplier<? extends Block>> variants = TFCMBlocks.ORES.get(ore);
            if (variants == null || variants.isEmpty()) continue;
            String canonicalName = ore.itemName(ore.graded() ? OreGrade.NORMAL : null) + "/granite";
            Block representative = variants.get(canonicalName).get();
            PropickItem.registerRepresentative(representative,
                    variants.values().stream().map(Supplier::get).toArray(Block[]::new));
        }
        for (String ore : TfcOre.GRADED) {
            registerDimensionSeries(ore, "normal_" + ore + "/granite");
        }
        for (String ore : TfcOre.UNGRADED) {
            registerDimensionSeries(ore, ore + "/granite");
        }
        if (ModList.get().isLoaded("firmalife") && TFCMConfig.isOreEnabled("chromite")) {
            registerForeignSeries("chromite", "firmalife", "normal_chromite/gabbro", TFCMBlocks.CHROMITE_ORES);
        }
    }

    private static void registerDimensionSeries(String ore, String representativePath) {
        if (!TFCMConfig.isOreEnabled(ore)) return;
        registerForeignSeries(ore, "tfc", representativePath, TFCMBlocks.TFC_ORES);
    }

    private static void registerForeignSeries(String ore, String namespace, String representativePath,
            Map<String, ? extends Supplier<? extends Block>> variants) {
        Block representative = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(
                namespace, "ore/" + representativePath));
        Block[] series = variants.entrySet().stream()
                .filter(entry -> entry.getKey().replaceFirst("^(poor|normal|rich)_", "").startsWith(ore + "/"))
                .map(Map.Entry::getValue).map(Supplier::get).toArray(Block[]::new);
        if (series.length > 0) PropickItem.registerRepresentative(representative, series);
    }
}
