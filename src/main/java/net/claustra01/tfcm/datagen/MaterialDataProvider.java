package net.claustra01.tfcm.datagen;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.claustra01.tfcm.common.material.MaterialPart;
import net.claustra01.tfcm.common.tool.ToolMetal;
import net.claustra01.tfcm.common.tool.butchery.ButcheryToolType;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

public final class MaterialDataProvider implements DataProvider {
    private final Path data;
    private final Path assets;

    public MaterialDataProvider(PackOutput output) {
        data = output.getOutputFolder(PackOutput.Target.DATA_PACK);
        assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> files = new ArrayList<>();
        for (MaterialPart part : MaterialPart.values()) {
            files.add(save(output, data, "tfcm/tfc/item_size/material/" + part.id(), size(part)));
        }
        // the assembled recipes in crafting/material replace these
        for (String recipe : List.of("minecraft/recipe/bow", "minecraft/recipe/crossbow", "minecraft/recipe/arrow",
                "tfc/recipe/crafting/arrow")) {
            files.add(save(output, data, recipe, ProcessingDataProvider.disabledRecipe()));
        }
        files.add(save(output, data, "tfcm/recipe/lychee/material/plant_fiber_use_hand",
                plantFiberRecipe(false)));
        files.add(save(output, data, "tfcm/recipe/lychee/material/plant_fiber_use_knife",
                plantFiberRecipe(true)));
        files.add(save(output, data, "tfcm/recipe/lychee/material/thatch_from_plant_block",
                plantBlockDryingRecipe()));
        files.add(save(output, data, "tfcm/tfc/item_size/material/plant_block", size("tfcm:plant_block", "large", "medium")));
        files.add(save(output, assets, "tfcm/models/item/plant_block", blockItemModel()));
        files.add(save(output, assets, "tfcm/blockstates/plant_block", blockState()));
        files.add(save(output, data, "tfcm/loot_table/blocks/plant_block", plantBlockLoot()));
        files.add(save(output, data, "tfcm/recipe/barrel/hardened_stick", hardenedStickRecipe()));
        files.add(save(output, data, "c/tags/fluid/plantoil", plantOilTag()));

        return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "TFCM material parts";
    }

    private CompletableFuture<?> save(CachedOutput output, Path root, String location, JsonObject json) {
        return DataProvider.saveStable(output, json, root.resolve(location + ".json"));
    }

    private static JsonObject size(MaterialPart part) {
        return size("tfcm:" + part.id(), part.size(), part.weight());
    }

    private static JsonObject size(String id, String size, String weight) {
        JsonObject json = new JsonObject();
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("item", id);
        json.add("ingredient", ingredient);
        json.addProperty("size", size);
        json.addProperty("weight", weight);
        return json;
    }

    private static JsonObject hardenedStickRecipe() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "tfc:barrel_sealed");
        json.addProperty("duration", 1200);
        JsonObject fluid = new JsonObject();
        fluid.addProperty("amount", 100);
        fluid.addProperty("tag", "c:plantoil");
        json.add("input_fluid", fluid);
        JsonObject input = new JsonObject();
        input.addProperty("count", 1);
        input.addProperty("item", "minecraft:stick");
        json.add("input_item", input);
        JsonObject output = new JsonObject();
        output.addProperty("count", 1);
        output.addProperty("id", "tfcm:hardened_stick");
        json.add("output_item", output);
        return json;
    }

    private static JsonObject plantOilTag() {
        JsonObject json = new JsonObject();
        json.addProperty("replace", false);
        JsonArray values = new JsonArray();
        values.add("#firmalife:oils");
        json.add("values", values);
        return json;
    }

    private static JsonObject blockItemModel() {
        JsonObject json = new JsonObject();
        json.addProperty("parent", "tfcm:block/plant_block");
        JsonObject thirdPerson = new JsonObject();
        thirdPerson.add("rotation", floats(10, -45, 170));
        thirdPerson.add("translation", floats(0, 1.5f, -2.75f));
        thirdPerson.add("scale", floats(.375f, .375f, .375f));
        JsonObject display = new JsonObject();
        display.add("thirdperson_righthand", thirdPerson);
        json.add("display", display);
        JsonArray overrides = new JsonArray();
        int customModelData = 1;
        for (ToolMetal metal : ToolMetal.values()) {
            for (ButcheryToolType type : ButcheryToolType.values()) {
                customModelData = addButcheryDisplayModel(overrides, customModelData, type.tool(), metal);
                customModelData = addButcheryDisplayModel(overrides, customModelData, type.head(), metal);
            }
        }
        json.add("overrides", overrides);
        return json;
    }

    private static int addButcheryDisplayModel(JsonArray overrides, int customModelData, String part,
            ToolMetal metal) {
        JsonObject override = new JsonObject();
        JsonObject predicate = new JsonObject();
        predicate.addProperty("custom_model_data", customModelData);
        override.add("predicate", predicate);
        override.addProperty("model", "tfcm:item/metal/" + part + "/" + metal.getSerializedName());
        overrides.add(override);
        return customModelData + 1;
    }

    private static JsonArray floats(float x, float y, float z) {
        JsonArray array = new JsonArray();
        array.add(x);
        array.add(y);
        array.add(z);
        return array;
    }

    private static JsonObject blockState() {
        JsonObject json = new JsonObject();
        JsonObject variants = new JsonObject();
        JsonObject model = new JsonObject();
        model.addProperty("model", "tfcm:block/plant_block");
        variants.add("", model);
        json.add("variants", variants);
        return json;
    }

    private static JsonObject plantFiberRecipe(boolean knife) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "lychee:block_interacting");
        JsonObject itemIn = new JsonObject();
        if (knife) itemIn.addProperty("tag", "c:tools/knife");
        json.add("item_in", itemIn);
        JsonObject blockIn = new JsonObject();
        blockIn.addProperty("blocks", "#c:plant/grass");
        json.add("block_in", blockIn);
        JsonArray post = new JsonArray();
        JsonObject cooldown = new JsonObject();
        cooldown.addProperty("type", "add_item_cooldown");
        cooldown.addProperty("s", 1);
        post.add(cooldown);
        post.add(execute("particle minecraft:ash ~ ~0.2 ~ 0.1 0.1 0.1 0 30"));
        post.add(execute("playsound minecraft:item.crop.plant"));
        post.add(dropPlantFiber(knife ? 3 : 1, knife ? .9f : .8f));
        post.add(dropPlantFiber(knife ? 2 : 1, knife ? .5f : .3f));
        JsonObject place = place("minecraft:air");
        place.addProperty("hide", true);
        place.add("if", chance(.4f));
        post.add(place);
        JsonObject damage = new JsonObject();
        damage.addProperty("type", "damage_item");
        post.add(damage);
        json.add("post", post);
        return json;
    }

    private static JsonObject plantBlockDryingRecipe() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "lychee:random_block_ticking");
        JsonObject blockIn = new JsonObject();
        blockIn.addProperty("blocks", "tfcm:plant_block");
        json.add("block_in", blockIn);
        JsonArray conditions = new JsonArray();
        conditions.add(chance(.1f));
        json.add("if", conditions);
        JsonArray post = new JsonArray();
        post.add(place("tfc:thatch"));
        json.add("post", post);
        return json;
    }

    private static JsonObject execute(String command) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "execute");
        json.addProperty("command", command);
        json.addProperty("hide", true);
        return json;
    }

    private static JsonObject dropPlantFiber(int count, float chance) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "drop_item");
        if (count != 1) json.addProperty("count", count);
        json.addProperty("id", "tfcm:plant_fiber");
        json.add("if", chance(chance));
        return json;
    }

    private static JsonObject place(String block) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "place");
        json.addProperty("block", block);
        return json;
    }

    private static JsonObject chance(float value) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "chance");
        json.addProperty("chance", value);
        return json;
    }

    private static JsonObject plantBlockLoot() {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", "tfcm:plant_block");
        JsonArray entries = new JsonArray();
        entries.add(entry);
        JsonObject pool = new JsonObject();
        pool.add("entries", entries);
        pool.addProperty("rolls", 1);
        JsonArray pools = new JsonArray();
        pools.add(pool);
        JsonObject json = new JsonObject();
        json.addProperty("type", "minecraft:block");
        json.add("pools", pools);
        json.addProperty("random_sequence", "tfcm:blocks/plant_block");
        return json;
    }
}
