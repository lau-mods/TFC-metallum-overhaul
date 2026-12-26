package net.claustra01.tfcm.datagen;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.dries007.tfc.common.blocks.rock.Rock;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

public final class SurfaceResourceDataProvider implements DataProvider {
    private static final List<SandOutput> SANDS = List.of(
            new SandOutput("black", "tfc:powder/magnetite", "tfc:powder/sulfur"),
            new SandOutput("brown", "tfc:powder/cassiterite", "tfcm:ore_processing/powder/galena"),
            new SandOutput("green", "tfc:powder/malachite", "tfc:powder/garnierite"),
            new SandOutput("pink", "tfcm:ore_processing/powder/bauxite", "tfc:powder/bismuthinite"),
            new SandOutput("red", "tfc:powder/hematite", "minecraft:redstone"),
            new SandOutput("white", "tfcm:powder/quartz", "tfc:powder/native_silver"),
            new SandOutput("yellow", "tfc:powder/limonite", "tfc:powder/native_gold"));

    private final Path data;
    private final Path assets;

    public SurfaceResourceDataProvider(PackOutput output) {
        data = output.getOutputFolder(PackOutput.Target.DATA_PACK);
        assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> files = new ArrayList<>();
        for (Rock rock : Rock.values()) {
            String rockId = rock.getSerializedName();
            String lootTable = "tfcm:surface_resource/gravel/" + rockId;
            files.add(save(output, data, "tfcm/tfc/deposit/surface_resource/gravel/" + rockId,
                    deposit("tfc:rock/gravel/" + rockId, lootTable, panStages(output, files, assets,
                            "gravel/" + rockId, "tfc:block/rock/gravel/" + rockId))));
            JsonObject gravel = loot();
            JsonArray gravelPools = gravel.getAsJsonArray("pools");
            gravelPools.add(pool("small_native_copper_25_percent", "tfc:ore/small_native_copper", 0.25f));
            gravelPools.add(pool("loose_rock_50_percent", "tfc:rock/loose/" + rockId, 0.50f));
            gravelPools.add(pool("flint_15_percent", "minecraft:flint", 0.15f));
            gravelPools.add(pool("bone_10_percent", "minecraft:bone", 0.10f));
            files.add(save(output, data, "tfcm/loot_table/surface_resource/gravel/" + rockId, gravel));
        }

        for (SandOutput sand : SANDS) {
            String lootTable = "tfcm:surface_resource/sand/" + sand.id();
            files.add(save(output, data, "tfcm/tfc/deposit/surface_resource/sand/" + sand.id(),
                    deposit("tfc:sand/" + sand.id(), lootTable, panStages(output, files, assets,
                            "sand/" + sand.id(), "tfc:block/sand/" + sand.id()))));
            JsonObject loot = loot();
            JsonArray pools = loot.getAsJsonArray("pools");
            pools.add(pool("output_0", "tfcm:ore_processing/sand_pile/white", 1f));
            pools.add(pool("output_1", "tfcm:ore_processing/sand_pile/" + sand.id(), 0.30f));
            pools.add(pool("output_2", "minecraft:bone", 0.05f));
            pools.add(pool("output_3", sand.primary(), 0.05f));
            pools.add(pool("output_4", sand.secondary(), 0.02f));
            files.add(save(output, data, "tfcm/loot_table/surface_resource/sand/" + sand.id(), loot));
        }

        files.add(save(output, assets, "tfcm/models/item/pan/empty", emptyPan()));
        return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "TFCM Pan and Sluice surface resources";
    }

    private static JsonObject loot() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "minecraft:empty");
        json.add("pools", new JsonArray());
        return json;
    }

    private static JsonObject pool(String poolName, String item, float chance) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", item);
        JsonArray entries = new JsonArray();
        entries.add(entry);
        JsonObject pool = new JsonObject();
        pool.addProperty("name", poolName);
        pool.addProperty("rolls", 1);
        pool.add("entries", entries);
        String ore = referencedOre(item);
        if (ore != null) {
            JsonObject loadCondition = ContentConditions.ore(ore);
            JsonArray loadConditions = new JsonArray();
            loadConditions.add(loadCondition);
            pool.add("neoforge:conditions", loadConditions);
        }
        if (chance < 1f) {
            JsonObject condition = new JsonObject();
            condition.addProperty("condition", "minecraft:random_chance");
            condition.addProperty("chance", chance);
            JsonArray conditions = new JsonArray();
            conditions.add(condition);
            pool.add("conditions", conditions);
        }
        return pool;
    }

    private static String referencedOre(String item) {
        if (item.equals("tfc:ore/small_native_copper")) return "native_copper";
        if (item.startsWith("tfc:powder/") || item.startsWith("tfcm:powder/")
                || item.startsWith("tfcm:ore_processing/powder/")) {
            return item.substring(item.lastIndexOf('/') + 1);
        }
        return null;
    }

    private static JsonObject deposit(String ingredientItem, String lootTable, JsonArray stages) {
        JsonObject json = new JsonObject();
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("item", ingredientItem);
        json.add("ingredient", ingredient);
        json.addProperty("loot_table", lootTable);
        json.add("model_stages", stages);
        return json;
    }

    /** Saves the Pan models of one material and returns the stages a Deposit shows them in. */
    static JsonArray panStages(CachedOutput output, List<CompletableFuture<?>> files, Path assets, String name,
            String material) {
        JsonArray stages = new JsonArray();
        for (String stage : List.of("full", "half")) {
            JsonObject textures = new JsonObject();
            textures.addProperty("material", material);
            JsonObject model = new JsonObject();
            model.addProperty("parent", "tfc:item/pan/" + stage);
            model.add("textures", textures);
            files.add(DataProvider.saveStable(output, model,
                    assets.resolve("tfcm/models/item/pan/" + name + "_" + stage + ".json")));
            stages.add("tfcm:item/pan/" + name + "_" + stage);
        }
        stages.add("tfcm:item/pan/empty");
        return stages;
    }

    private static JsonObject emptyPan() {
        JsonObject json = new JsonObject();
        json.addProperty("parent", "tfc:item/pan/empty");
        return json;
    }

    private CompletableFuture<?> save(CachedOutput output, Path root, String location, JsonObject json) {
        return DataProvider.saveStable(output, json, root.resolve(location + ".json"));
    }

    private record SandOutput(String id, String primary, String secondary) {
    }
}
