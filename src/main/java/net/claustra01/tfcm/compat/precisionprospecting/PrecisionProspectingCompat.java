package net.claustra01.tfcm.compat.precisionprospecting;

import java.util.Map;

import io.github.notenoughmail.precisionprospecting.items.ProspectorType;

import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.common.ore.Ore;
import net.claustra01.tfcm.common.ore.OreGrade;
import net.claustra01.tfcm.common.ore.TfcOre;
import net.claustra01.tfcm.common.tool.ToolMetal;
import net.claustra01.tfcm.common.tool.prospecting.ProspectingToolType;
import net.claustra01.tfcm.config.TFCMConfig;
import net.claustra01.tfcm.registry.TFCMBlocks;
import net.dries007.tfc.common.items.PropickItem;
import net.dries007.tfc.common.items.ToolItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PrecisionProspectingCompat {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TFCM.MOD_ID);

    static {
        for (ToolMetal metal : ToolMetal.values()) {
            if (!TFCMConfig.isMetalEnabled(metal.metal())) continue;
            for (ProspectingToolType type : ProspectingToolType.values()) {
                ITEMS.register("metal/" + type.tool() + "/" + metal.getSerializedName(),
                        () -> createTool(type, metal));
                ITEMS.registerSimpleItem("metal/" + type.head() + "/" + metal.getSerializedName(),
                        new Item.Properties().rarity(metal.rarity()));
            }
        }
    }

    private PrecisionProspectingCompat() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(PrecisionProspectingCompat::onCommonSetup);
    }

    private static Item createTool(ProspectingToolType type, ToolMetal metal) {
        ProspectorType implementation = switch (type) {
            case PROSPECTOR_HAMMER -> ProspectorType.PROS_HAMMER;
            case PROSPECTOR_DRILL -> ProspectorType.PROS_DRILL;
            case MINERAL_PROSPECTOR -> ProspectorType.MIN_PROS;
        };
        return implementation.create(metal.toolTier(), new Item.Properties().rarity(metal.rarity())
                .attributes(ToolItem.productAttributes(metal.toolTier(), .5f, -2.8f)));
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(PrecisionProspectingCompat::registerRepresentativeOres);
    }

    private static void registerRepresentativeOres() {
        for (Ore ore : Ore.values()) {
            Map<String, ? extends java.util.function.Supplier<? extends Block>> variants = TFCMBlocks.ORES.get(ore);
            if (variants == null || variants.isEmpty()) continue;
            String canonicalName = ore.itemName(ore.graded() ? OreGrade.NORMAL : null) + "/granite";
            Block representative = variants.get(canonicalName).get();
            PropickItem.registerRepresentative(representative,
                    variants.values().stream().map(java.util.function.Supplier::get).toArray(Block[]::new));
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
            Map<String, ? extends java.util.function.Supplier<? extends Block>> variants) {
        Block representative = BuiltInRegistries.BLOCK.get(id(namespace, "ore/" + representativePath));
        Block[] series = variants.entrySet().stream()
                .filter(entry -> entry.getKey().replaceFirst("^(poor|normal|rich)_", "").startsWith(ore + "/"))
                .map(Map.Entry::getValue).map(java.util.function.Supplier::get).toArray(Block[]::new);
        if (series.length > 0) PropickItem.registerRepresentative(representative, series);
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
