package net.claustra01.tfcm.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.claustra01.tfcm.common.block.geode.GeodeMineral;
import net.claustra01.tfcm.registry.TFCMBlocks;
import net.claustra01.tfcm.worldgen.WorldgenDefinition.Dimension;
import net.claustra01.tfcm.worldgen.WorldgenDefinition.Geode;
import net.claustra01.tfcm.worldgen.WorldgenDefinition.WeightedBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

/** What recipe viewers show of one YAML geode: the clusters grown inside it and where it generates. */
public record GeodeDisplay(String dimension, int minY, int maxY, int rarity, List<ItemStack> clusters,
        Optional<VeinDisplay.Indicator> indicator) {
    public static final StreamCodec<RegistryFriendlyByteBuf, GeodeDisplay> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, GeodeDisplay::dimension,
            ByteBufCodecs.VAR_INT, GeodeDisplay::minY,
            ByteBufCodecs.VAR_INT, GeodeDisplay::maxY,
            ByteBufCodecs.VAR_INT, GeodeDisplay::rarity,
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()), GeodeDisplay::clusters,
            ByteBufCodecs.optional(VeinDisplay.Indicator.STREAM_CODEC), GeodeDisplay::indicator,
            GeodeDisplay::new);

    /** Every geode of every dimension in file order; geodes without a cluster are left out. */
    public static List<GeodeDisplay> build(Map<String, Dimension> definitions) {
        return build(definitions, null);
    }

    public static List<GeodeDisplay> build(Map<String, Dimension> definitions, MinecraftServer server) {
        List<GeodeDisplay> result = new ArrayList<>();
        definitions.forEach((dimension, definition) -> definition.geodes().forEach(geode -> {
            List<ItemStack> clusters = clusters(geode);
            if (!clusters.isEmpty()) {
                Optional<VeinDisplay.Indicator> indicator = Optional.ofNullable(geode.indicator())
                        .map(value -> new VeinDisplay.Indicator(
                                value.blocks().stream()
                                        .map(block -> server != null
                                                ? VeinDisplay.indicator(block.block(), server)
                                                : new ItemStack(BuiltInRegistries.BLOCK
                                                        .get(ResourceLocation.parse(block.block())).asItem()))
                                        .filter(stack -> !stack.isEmpty()).toList(),
                                value.rarity(), value.depth(), value.undergroundRarity(), value.undergroundCount()));
                result.add(new GeodeDisplay(dimension, geode.minY(), geode.maxY(), geode.rarity(),
                        clusters, indicator));
            }
        }));
        return List.copyOf(result);
    }

    /** Use the same drop as the generated loot table. Other mods' clusters may not drop a cut gem. */
    public static ItemStack cutGem(ItemStack cluster) {
        for (GeodeMineral mineral : TFCMBlocks.CLUSTERS.keySet()) {
            if (cluster.is(TFCMBlocks.CLUSTERS.get(mineral).get().asItem())) {
                return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(mineral.clusterDrop())),
                        GeodeMineral.CLUSTER_DROP_COUNT);
            }
        }
        return ItemStack.EMPTY;
    }

    /** The inner placements named as clusters, such as tfcm:mineral/amethyst_cluster; buds are not shown. */
    private static List<ItemStack> clusters(Geode geode) {
        return geode.innerPlacements().stream().map(WeightedBlock::block).distinct()
                .filter(block -> ResourceLocation.parse(block).getPath().endsWith("cluster"))
                .map(block -> new ItemStack(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(block)).asItem()))
                .filter(stack -> !stack.isEmpty()).toList();
    }
}
