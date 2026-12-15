package net.claustra01.tfcm.worldgen;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.dries007.tfc.common.fluids.FluidHelpers;
import net.dries007.tfc.util.EnvironmentHelpers;
import net.dries007.tfc.world.feature.vein.Indicator;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.GeodeConfiguration;

/** Places a vanilla geode and optionally scatters TFC-style surface and underground indicators around it. */
public final class GeodeWithIndicatorFeature extends Feature<GeodeWithIndicatorFeature.Config> {
    private static final int SURFACE_RADIUS = 4;

    public GeodeWithIndicatorFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        Config config = context.config();
        boolean placed = Feature.GEODE.place(new FeaturePlaceContext<>(context.topFeature(), context.level(),
                context.chunkGenerator(), context.random(), context.origin(), config.geode()));
        if (!placed) return false;
        config.indicator().ifPresent(indicator -> placeIndicators(
                context.level(), context.random(), context.origin(), indicator));
        return true;
    }

    static void placeIndicators(WorldGenLevel level, RandomSource random, BlockPos origin, Indicator indicator) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();
        if (indicator.rarity() > 0) {
            for (int dx = -SURFACE_RADIUS; dx <= SURFACE_RADIUS; dx++) {
                for (int dz = -SURFACE_RADIUS; dz <= SURFACE_RADIUS; dz++) {
                    if (random.nextInt(indicator.rarity()) != 0) continue;
                    int x = ox + dx + random.nextInt(15) - random.nextInt(15);
                    int z = oz + dz + random.nextInt(15) - random.nextInt(15);
                    int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                    if (Math.abs(y - oy) < indicator.depth()) {
                        tryPlace(level, random, pos.set(x, y, z), indicator);
                    }
                }
            }
        }
        for (int i = 0; i < indicator.undergroundCount(); i++) {
            if (indicator.undergroundRarity() != 1 && random.nextInt(indicator.undergroundRarity()) != 0) continue;
            int x = ox + random.nextInt(15) - random.nextInt(15);
            int y = oy + random.nextInt(32) - random.nextInt(8);
            int z = oz + random.nextInt(15) - random.nextInt(15);
            int surfaceY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            if (y <= surfaceY - 5) {
                tryPlace(level, random, pos.set(x, y, z), indicator);
            }
        }
    }

    private static void tryPlace(WorldGenLevel level, RandomSource random, BlockPos pos, Indicator indicator) {
        BlockState existing = level.getBlockState(pos);
        BlockState state = FluidHelpers.fillWithFluid(
                indicator.getStateToGenerate(random), existing.getFluidState().getType());
        if (state != null && EnvironmentHelpers.isWorldgenReplaceable(existing) && state.canSurvive(level, pos)) {
            level.setBlock(pos, state, 3);
        }
    }

    public record Config(GeodeConfiguration geode, Optional<Indicator> indicator) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GeodeConfiguration.CODEC.fieldOf("geode").forGetter(Config::geode),
                Indicator.CODEC.optionalFieldOf("indicator").forGetter(Config::indicator))
                .apply(instance, Config::new));
    }
}
