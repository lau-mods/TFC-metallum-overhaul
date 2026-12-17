package net.claustra01.tfcm.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.claustra01.tfcm.common.ore.TfcOre;
import net.claustra01.tfcm.registry.TFCMBlocks;
import net.claustra01.tfcm.worldgen.WorldgenDefinition.Dimension;
import net.claustra01.tfcm.worldgen.WorldgenDefinition.Vein;
import net.claustra01.tfcm.worldgen.WorldgenDefinition.WeightedBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;

/** One YAML vein with independent host and ore slots for recipe viewers. */
public record VeinDisplay(String dimension, String name, String type, int minY, int maxY, int rarity, float density,
        int size, int height, int radius, List<ItemStack> rocks, List<Ore> ores, Optional<Indicator> indicator) {
    private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STACKS =
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list());
    public static final StreamCodec<RegistryFriendlyByteBuf, VeinDisplay> STREAM_CODEC =
            StreamCodec.of(VeinDisplay::encode, VeinDisplay::decode);

    /** Distinct items for one weighted entry, in order of first appearance across hosts. */
    public record Ore(List<ItemStack> stacks, float chance) {
        static final StreamCodec<RegistryFriendlyByteBuf, Ore> STREAM_CODEC = StreamCodec.composite(
                STACKS, Ore::stacks,
                ByteBufCodecs.FLOAT, Ore::chance,
                Ore::new);
    }

    public record Indicator(List<ItemStack> stacks, int rarity, int depth, int undergroundRarity,
            int undergroundCount) {
        static final StreamCodec<RegistryFriendlyByteBuf, Indicator> STREAM_CODEC = StreamCodec.composite(
                STACKS, Indicator::stacks,
                ByteBufCodecs.VAR_INT, Indicator::rarity,
                ByteBufCodecs.VAR_INT, Indicator::depth,
                ByteBufCodecs.VAR_INT, Indicator::undergroundRarity,
                ByteBufCodecs.VAR_INT, Indicator::undergroundCount,
                Indicator::new);
    }

    /** Veins with a visible host and output, in file order. */
    public static List<VeinDisplay> build(Map<String, Dimension> definitions, MinecraftServer server) {
        List<VeinDisplay> result = new ArrayList<>();
        definitions.forEach((dimension, definition) -> definition.veins()
                .forEach(vein -> of(dimension, vein, server).ifPresent(result::add)));
        return List.copyOf(result);
    }

    static Optional<VeinDisplay> of(String dimension, Vein vein, MinecraftServer server) {
        List<ItemStack> rocks = new ArrayList<>();
        List<List<WeightedBlock>> outputs = new ArrayList<>();
        vein.blocksByRock().forEach((rock, blocks) -> {
            ItemStack host = stack(rock);
            if (!host.isEmpty()) {
                rocks.add(host);
                outputs.add(blocks);
            }
        });
        if (rocks.isEmpty()) return Optional.empty();

        // Template expansion preserves entry order and weights across hosts.
        List<WeightedBlock> first = outputs.getFirst();
        double total = first.stream().mapToDouble(WeightedBlock::weight).sum();
        List<Ore> ores = new ArrayList<>();
        for (int index = 0; index < first.size(); index++) {
            List<ItemStack> stacks = oreStacks(outputs, index);
            if (!stacks.isEmpty()) ores.add(new Ore(stacks, (float) (first.get(index).weight() / total)));
        }
        if (ores.isEmpty()) return Optional.empty();

        Optional<Indicator> indicator = Optional.ofNullable(vein.indicator()).map(value -> new Indicator(
                value.blocks().stream().map(block -> indicator(block.block(), server))
                        .filter(stack -> !stack.isEmpty()).toList(),
                value.rarity(), value.depth(), value.undergroundRarity(), value.undergroundCount()));
        return Optional.of(new VeinDisplay(dimension, vein.name(), vein.type(), vein.minY(), vein.maxY(),
                vein.rarity(), vein.density(), vein.size(), vein.height(), vein.radius(),
                List.copyOf(rocks), List.copyOf(ores), indicator));
    }

    static List<ItemStack> oreStacks(List<List<WeightedBlock>> outputs, int index) {
        return outputs.stream()
                .map(row -> oreItem(row.get(index).block()))
                .filter(item -> item != Items.AIR)
                .distinct()
                .map(Item::getDefaultInstance)
                .toList();
    }

    private static Item oreItem(String block) {
        ResourceLocation id = ResourceLocation.parse(block);
        String path = id.getPath();
        if (id.getNamespace().equals("tfc") && TfcOre.SAMPLE_ONLY.contains(path)) {
            return BuiltInRegistries.ITEM.get(ResourceLocation.parse(TfcOre.sampleDrop(path)));
        }
        // Host-specific ores share one item per grade. TFCM also registers hosts for foreign ores.
        int host = path.lastIndexOf('/');
        if (!path.startsWith("ore/") || host <= "ore/".length()) return BuiltInRegistries.BLOCK.get(id).asItem();
        String namespace = id.getNamespace();
        if (namespace.equals("tfcm")) {
            String variant = path.substring("ore/".length());
            if (TFCMBlocks.TFC_ORES.containsKey(variant)) namespace = "tfc";
            else if (TFCMBlocks.CHROMITE_ORES.containsKey(variant)) namespace = "firmalife";
        }
        ResourceLocation item = ResourceLocation.fromNamespaceAndPath(namespace, path.substring(0, host));
        return BuiltInRegistries.ITEM.getOptional(item).orElseGet(() -> BuiltInRegistries.BLOCK.get(id).asItem());
    }

    private static ItemStack stack(String block) {
        return new ItemStack(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(block)).asItem());
    }

    /** Indicators without an item, such as TFCM's ungraded samples, are shown by the first item they drop. */
    static ItemStack indicator(String block, MinecraftServer server) {
        ItemStack stack = stack(block);
        if (!stack.isEmpty()) return stack;
        LootTable table = server.reloadableRegistries().getLootTable(
                BuiltInRegistries.BLOCK.get(ResourceLocation.parse(block)).getLootTable());
        var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        return LootTable.DIRECT_CODEC.encodeStart(ops, table).result()
                .map(json -> firstItem(json.getAsJsonObject())).orElse(ItemStack.EMPTY);
    }

    private static ItemStack firstItem(JsonObject table) {
        if (!table.has("pools")) return ItemStack.EMPTY;
        for (JsonElement pool : table.getAsJsonArray("pools")) {
            for (JsonElement entry : pool.getAsJsonObject().getAsJsonArray("entries")) {
                JsonObject json = entry.getAsJsonObject();
                if (!json.get("type").getAsString().equals("minecraft:item")) continue;
                ItemStack drop = BuiltInRegistries.ITEM.get(ResourceLocation.parse(json.get("name").getAsString()))
                        .getDefaultInstance();
                if (!drop.isEmpty()) return drop;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void encode(RegistryFriendlyByteBuf buffer, VeinDisplay value) {
        buffer.writeUtf(value.dimension);
        buffer.writeUtf(value.name);
        buffer.writeUtf(value.type);
        buffer.writeVarInt(value.minY);
        buffer.writeVarInt(value.maxY);
        buffer.writeVarInt(value.rarity);
        buffer.writeFloat(value.density);
        buffer.writeVarInt(value.size);
        buffer.writeVarInt(value.height);
        buffer.writeVarInt(value.radius);
        STACKS.encode(buffer, value.rocks);
        Ore.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buffer, value.ores);
        ByteBufCodecs.optional(Indicator.STREAM_CODEC).encode(buffer, value.indicator);
    }

    private static VeinDisplay decode(RegistryFriendlyByteBuf buffer) {
        return new VeinDisplay(buffer.readUtf(), buffer.readUtf(), buffer.readUtf(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readFloat(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), STACKS.decode(buffer),
                Ore.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buffer),
                ByteBufCodecs.optional(Indicator.STREAM_CODEC).decode(buffer));
    }
}
