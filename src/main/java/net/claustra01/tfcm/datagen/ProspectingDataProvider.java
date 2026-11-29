package net.claustra01.tfcm.datagen;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.claustra01.tfcm.common.ore.Ore;
import net.claustra01.tfcm.common.ore.TfcOre;
import net.claustra01.tfcm.common.tool.ToolMetal;
import net.claustra01.tfcm.common.tool.prospecting.ProspectingMetal;
import net.claustra01.tfcm.common.tool.prospecting.ProspectingToolType;
import net.dries007.tfc.common.blocks.rock.Rock;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

public final class ProspectingDataProvider implements DataProvider {
    private static final String MOD_ID = "precisionprospecting";

    private final Path data;
    private final Path assets;

    public ProspectingDataProvider(PackOutput output) {
        data = output.getOutputFolder(PackOutput.Target.DATA_PACK);
        assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> files = new ArrayList<>();
        for (ProspectingMetal metal : ProspectingMetal.values()) {
            for (ProspectingToolType type : ProspectingToolType.values()) {
                if (metal.isTFCM()) {
                    files.add(save(output, data, "tfcm/recipe/anvil/metal/" + type.head() + "/" + metal.id(),
                            anvil(metal, type)));
                    files.add(save(output, data, "tfcm/recipe/crafting/metal/" + type.tool() + "/" + metal.id(),
                            assembly(metal, type)));
                    addItemData(output, files, metal.toolMetal(), type, false);
                    addItemData(output, files, metal.toolMetal(), type, true);
                } else {
                    files.add(save(output, data, MOD_ID + "/recipe/crafting/metal/" + type.tool() + "/" + metal.id(),
                            assembly(metal, type)));
                }
            }
            if (metal.isTFCM()) addMetalTags(output, files, metal.toolMetal());
        }
        for (ProspectingToolType type : ProspectingToolType.values()) {
            files.add(save(output, data, MOD_ID + "/tags/item/tools/" + type.tool(), toolCategory(type)));
        }
        files.add(save(output, data, MOD_ID + "/tags/block/prospectable_mineral", mineralTag()));
        files.add(save(output, data, "tfcm/tags/item/prospecting/tool_rack", toolRackTag()));
        return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "TFCM Precision Prospecting integration";
    }

    private void addItemData(CachedOutput output, List<CompletableFuture<?>> files, ToolMetal metal,
            ProspectingToolType type, boolean head) {
        String part = head ? type.head() : type.tool();
        String metalId = metal.getSerializedName();
        files.add(save(output, data, "tfcm/recipe/heating/metal/" + part + "/" + metalId,
                heating(metal, type, !head)));
        files.add(save(output, data, "tfcm/tfc/item_heat/" + metalId + "/" + part,
                itemHeat(metal, type, part)));
        files.add(save(output, data, "tfcm/tfc/item_size/" + metalId + "/" + part,
                itemSize(metal, part, head)));
        files.add(save(output, data, "tfcm/tags/item/prospecting/" + part + "/" + metalId,
                conditionalTag(metal, itemId(metalId, part))));
        files.add(save(output, assets, "tfcm/models/item/metal/" + part + "/" + metalId,
                model(part, metalId, !head)));
    }

    private void addMetalTags(CachedOutput output, List<CompletableFuture<?>> files, ToolMetal metal) {
        String metalId = metal.getSerializedName();
        JsonObject tools = conditioned(metal);
        JsonArray toolValues = values(tools);
        JsonObject metalItems = conditioned(metal);
        JsonArray metalValues = values(metalItems);
        for (ProspectingToolType type : ProspectingToolType.values()) {
            toolValues.add(ContentConditions.optional(itemId(metalId, type.tool())));
            metalValues.add(ContentConditions.optional(itemId(metalId, type.tool())));
            metalValues.add(ContentConditions.optional(itemId(metalId, type.head())));
        }
        files.add(save(output, data, "tfcm/tags/item/prospecting/tools/" + metalId, tools));
        files.add(save(output, data, "tfcm/tags/item/prospecting/metal_items/" + metalId, metalItems));
    }

    private static JsonObject anvil(ProspectingMetal metal, ProspectingToolType type) {
        JsonObject json = conditioned(metal.toolMetal());
        json.addProperty("type", "tfc:anvil");
        json.add("ingredient", type.anvilInput().equals("tuyeres")
                ? item("tfcm:metal/tuyere/" + metal.id())
                : tag("c:double_ingots/" + metal.id()));
        json.add("result", result(itemId(metal.id(), type.head())));
        json.addProperty("tier", metal.tier());
        JsonArray rules = new JsonArray();
        type.forgingRules().forEach(rules::add);
        json.add("rules", rules);
        json.addProperty("apply_bonus", true);
        return json;
    }

    private static JsonObject assembly(ProspectingMetal metal, ProspectingToolType type) {
        JsonObject json = metal.isTFCM() ? conditioned(metal.toolMetal()) : modConditioned();
        json.addProperty("type", "tfc:advanced_shaped_crafting");
        String namespace = metal.isTFCM() ? "tfcm" : MOD_ID;
        Map<String, JsonObject> keys = new LinkedHashMap<>();
        keys.put("X", item(namespace + ":metal/" + type.head() + "/" + metal.id()));
        keys.put("H", tag("c:handle/medium"));
        String[] pattern;
        if (metal == ProspectingMetal.COPPER) {
            keys.put("N", tag("c:string/plant"));
            pattern = new String[] {"NX", "HN"};
        } else if (metal.tier() == 2) {
            keys.put("N", tag("c:rivets/" + metal.id()));
            keys.put("G", tag("c:glue"));
            pattern = new String[] {"NX", "HG"};
        } else {
            keys.put("N", tag("c:rivets/" + metal.id()));
            keys.put("G", tag("c:glue"));
            keys.put("R", tag("c:rings/" + metal.id()));
            keys.put("L", tag("c:leather/string"));
            pattern = new String[] {" NX", "GHR", "RL "};
        }
        JsonArray rows = new JsonArray();
        for (String row : pattern) rows.add(row);
        json.add("pattern", rows);
        JsonObject key = new JsonObject();
        keys.forEach(key::add);
        json.add("key", key);
        json.addProperty("input_row", 0);
        json.addProperty("input_column", pattern[0].indexOf('X'));
        json.add("result", TfcToolAssemblyDataProvider.bonusResult(
                namespace + ":metal/" + type.tool() + "/" + metal.id()));
        return json;
    }

    private static JsonObject heating(ToolMetal metal, ProspectingToolType type, boolean finished) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:heating");
        String part = finished ? type.tool() : type.head();
        json.add("ingredient", item(itemId(metal.getSerializedName(), part)));
        JsonObject fluid = new JsonObject();
        fluid.addProperty("id", "tfcm:metal/" + metal.getSerializedName());
        fluid.addProperty("amount", type.metalAmount());
        json.add("result_fluid", fluid);
        json.addProperty("temperature", metal.metal().meltingPoint());
        if (finished) json.addProperty("use_durability", true);
        return json;
    }

    private static JsonObject itemHeat(ToolMetal metal, ProspectingToolType type, String part) {
        JsonObject json = conditioned(metal);
        json.add("ingredient", tag("tfcm:prospecting/" + part + "/" + metal.getSerializedName()));
        json.addProperty("heat_capacity", metal.metal().itemHeatCapacity(type.metalAmount()));
        json.addProperty("forging_temperature", metal.metal().forgingTemperature());
        json.addProperty("welding_temperature", metal.metal().weldingTemperature());
        return json;
    }

    private static JsonObject itemSize(ToolMetal metal, String part, boolean head) {
        JsonObject json = conditioned(metal);
        json.add("ingredient", tag("tfcm:prospecting/" + part + "/" + metal.getSerializedName()));
        json.addProperty("size", "large");
        json.addProperty("weight", head ? "medium" : "heavy");
        return json;
    }

    private static JsonObject toolCategory(ProspectingToolType type) {
        JsonObject json = modConditioned();
        JsonArray values = values(json);
        for (ToolMetal metal : ToolMetal.values()) {
            values.add(ContentConditions.optional(itemId(metal.getSerializedName(), type.tool())));
        }
        return json;
    }

    private static JsonObject toolRackTag() {
        JsonObject json = modConditioned();
        JsonArray values = values(json);
        for (ToolMetal metal : ToolMetal.values()) {
            for (ProspectingToolType type : ProspectingToolType.values()) {
                values.add(ContentConditions.optional(itemId(metal.getSerializedName(), type.tool())));
            }
        }
        return json;
    }

    private static JsonObject mineralTag() {
        JsonObject json = modConditioned();
        JsonArray values = values(json);
        for (Ore ore : List.of(Ore.QUARTZ, Ore.FLUORITE)) {
            for (Rock rock : Rock.values()) values.add(ContentConditions.optional(
                    "tfcm:ore/" + ore.id() + "/" + rock.getSerializedName()));
            values.add(ContentConditions.optional("tfcm:ore/" + ore.id() + "/netherrack"));
            values.add(ContentConditions.optional("tfcm:ore/" + ore.id() + "/end_stone"));
        }
        for (String ore : TfcOre.UNGRADED) {
            values.add(ContentConditions.optional("tfcm:ore/" + ore + "/netherrack"));
            values.add(ContentConditions.optional("tfcm:ore/" + ore + "/end_stone"));
        }
        return json;
    }

    private static JsonObject conditionalTag(ToolMetal metal, String id) {
        JsonObject json = conditioned(metal);
        values(json).add(ContentConditions.optional(id));
        return json;
    }

    private static JsonObject conditioned(ToolMetal metal) {
        JsonObject json = modConditioned();
        json.getAsJsonArray("neoforge:conditions").add(ContentConditions.metal(metal.getSerializedName()));
        return json;
    }

    private static JsonObject modConditioned() {
        JsonObject json = new JsonObject();
        JsonArray conditions = new JsonArray();
        conditions.add(ContentConditions.modLoaded(MOD_ID));
        json.add("neoforge:conditions", conditions);
        return json;
    }

    private static JsonArray values(JsonObject json) {
        JsonArray values = new JsonArray();
        json.add("values", values);
        json.addProperty("replace", false);
        return values;
    }

    private static JsonObject model(String part, String metal, boolean handheld) {
        JsonObject json = new JsonObject();
        json.addProperty("parent", handheld ? "minecraft:item/handheld" : "minecraft:item/generated");
        JsonObject textures = new JsonObject();
        textures.addProperty("layer0", "tfcm:item/metal/" + part + "/" + metal);
        json.add("textures", textures);
        return json;
    }

    private static CompletableFuture<?> save(CachedOutput output, Path root, String location, JsonObject json) {
        return DataProvider.saveStable(output, json, root.resolve(location + ".json"));
    }

    private static JsonObject item(String id) {
        return MetalDataProvider.itemIngredient(id);
    }

    private static JsonObject tag(String id) {
        return MetalDataProvider.tagIngredient(id);
    }

    private static JsonObject result(String id) {
        return MetalDataProvider.item(id, 1);
    }

    private static String itemId(String metal, String part) {
        return "tfcm:metal/" + part + "/" + metal;
    }
}
