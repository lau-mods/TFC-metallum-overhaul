package net.claustra01.tfcm.registry;

import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.worldgen.GeodeWithIndicatorFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TFCMFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, TFCM.MOD_ID);
    public static final DeferredHolder<Feature<?>, GeodeWithIndicatorFeature> GEODE_WITH_INDICATOR =
            FEATURES.register("geode_with_indicator",
                    () -> new GeodeWithIndicatorFeature(GeodeWithIndicatorFeature.Config.CODEC));

    private TFCMFeatures() {
    }
}
