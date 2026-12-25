package net.claustra01.tfcm.datagen;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.claustra01.tfcm.common.tool.EquipmentMetal;
import net.claustra01.tfcm.common.tool.prospecting.ProspectorDrillItem;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

public final class ProspectingDataProvider implements DataProvider {
    private static final String TOOL = "prospector_drill";
    private static final String HEAD = "prospector_drill_head";
    private static final List<String> FORGING_RULES = List.of("punch_last", "hit_any", "hit_any");

    private final Path data;
    private final Path assets;

    public ProspectingDataProvider(PackOutput output) {
        data = output.getOutputFolder(PackOutput.Target.DATA_PACK);
        assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> files = new ArrayList<>();
        files.add(save(output, data, "tfcm/recipe/knapping/ceramic/unfired_" + HEAD + "_mold", knapping()));
        files.add(save(output, data, "tfcm/recipe/heating/ceramic/" + HEAD + "_mold", moldHeating()));
        files.add(save(output, data, "tfcm/tfc/item_size/prospector_drill_molds", moldSize()));
        files.add(save(output, assets, "tfcm/models/item/ceramic/unfired_" + HEAD + "_mold", unfiredMoldModel()));
        files.add(save(output, assets, "tfcm/models/item/ceramic/" + HEAD + "_mold", firedMoldModel()));
        files.add(save(output, assets, "tfcm/models/block/mold/ceramic/" + HEAD + "_mold", blockMoldModel()));

        for (EquipmentMetal metal : EquipmentMetal.values()) {
            files.add(save(output, data, "tfcm/recipe/anvil/metal/" + HEAD + "/" + metal.id(), anvil(metal)));
            if (metal.isCastable()) {
                files.add(save(output, data, "tfcm/recipe/casting/" + metal.id() + "_" + HEAD, casting(metal)));
            }
            files.add(save(output, data, "tfcm/recipe/crafting/metal/" + TOOL + "/" + metal.id(), assembly(metal)));
            addItemData(output, files, metal, false);
            addItemData(output, files, metal, true);
        }
        files.add(save(output, data, "c/tags/item/tools/" + TOOL, drillToolTag()));
        return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "TFCM Prospector's Drill";
    }

    private void addItemData(CachedOutput output, List<CompletableFuture<?>> files, EquipmentMetal metal,
            boolean head) {
        String part = head ? HEAD : TOOL;
        String metalId = metal.id();
        files.add(save(output, data, "tfcm/recipe/heating/metal/" + part + "/" + metalId, heating(metal, !head)));
        files.add(save(output, data, "tfcm/tfc/item_heat/" + metalId + "/" + part, itemHeat(metal, part)));
        files.add(save(output, data, "tfcm/tfc/item_size/" + metalId + "/" + part, itemSize(metal, part, head)));
        files.add(save(output, assets, "tfcm/models/item/metal/" + part + "/" + metalId,
                model(part, metalId, !head)));
    }

    private static JsonObject knapping() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "tfc:knapping");
        json.addProperty("knapping_type", "tfc:clay");
        JsonArray pattern = new JsonArray();
        List.of("#### ", "### #", "## ##", "# ###", " ####").forEach(pattern::add);
        json.add("pattern", pattern);
        json.add("result", result("tfcm:ceramic/unfired_" + HEAD + "_mold"));
        return json;
    }

    private static JsonObject moldHeating() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "tfc:heating");
        json.add("ingredient", item("tfcm:ceramic/unfired_" + HEAD + "_mold"));
        json.add("result_item", result("tfcm:ceramic/" + HEAD + "_mold"));
        json.addProperty("temperature", 1399);
        return json;
    }

    private static JsonObject moldSize() {
        JsonObject json = new JsonObject();
        JsonArray ingredients = new JsonArray();
        ingredients.add(item("tfcm:ceramic/unfired_" + HEAD + "_mold"));
        ingredients.add(item("tfcm:ceramic/" + HEAD + "_mold"));
        json.add("ingredient", ingredients);
        json.addProperty("size", "small");
        json.addProperty("weight", "light");
        return json;
    }

    private static JsonObject unfiredMoldModel() {
        JsonObject json = new JsonObject();
        json.addProperty("parent", "minecraft:item/generated");
        JsonObject textures = new JsonObject();
        textures.addProperty("layer0", "tfcm:item/ceramic/unfired_" + HEAD + "_mold");
        json.add("textures", textures);
        return json;
    }

    private static JsonObject firedMoldModel() {
        JsonObject json = new JsonObject();
        json.addProperty("loader", "tfc:fluid_container");
        json.addProperty("parent", "neoforge:item/default");
        JsonObject textures = new JsonObject();
        textures.addProperty("base", "tfcm:item/ceramic/" + HEAD + "_empty");
        textures.addProperty("fluid", "tfcm:item/ceramic/" + HEAD + "_overlay");
        json.add("textures", textures);
        return json;
    }

    private static JsonObject blockMoldModel() {
        JsonObject json = new JsonObject();
        json.addProperty("loader", "tfc:mold");
        JsonArray pattern = new JsonArray();
        List.of(
                "XXXXXXXXXXXXXX",
                "XXXXXXXXXXXXXX",
                "XXXXXXXXXXXXXX",
                "XX   XXXXXXXXX",
                "X      XXXXXXX",
                "XX       XXXXX",
                "XXXX       XXX",
                "XXXXXX       X",
                "XXXXXXXX     X",
                "XXXXXXXXX    X",
                "XXXXXXXXXXXXXX",
                "XXXXXXXXXXXXXX",
                "XXXXXXXXXXXXXX",
                "XXXXXXXXXXXXXX"
        ).forEach(pattern::add);
        json.add("pattern", pattern);
        JsonObject textures = new JsonObject();
        textures.addProperty("0", "tfc:block/mold");
        textures.addProperty("particle", "tfc:block/mold");
        json.add("textures", textures);
        return json;
    }

    private static JsonObject anvil(EquipmentMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:anvil");
        json.add("ingredient", item(metal.namespace() + ":metal/tuyere/" + metal.id()));
        json.add("result", result(itemId(metal.id(), HEAD)));
        json.addProperty("tier", metal.tierLevel());
        JsonArray rules = new JsonArray();
        FORGING_RULES.forEach(rules::add);
        json.add("rules", rules);
        json.addProperty("apply_bonus", true);
        return json;
    }

    private static JsonObject casting(EquipmentMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:casting");
        JsonObject fluid = new JsonObject();
        fluid.addProperty("amount", ProspectorDrillItem.METAL_AMOUNT);
        fluid.addProperty("fluid", metal.namespace() + ":metal/" + metal.id());
        json.add("fluid", fluid);
        json.add("mold", item("tfcm:ceramic/" + HEAD + "_mold"));
        json.add("result", result(itemId(metal.id(), HEAD)));
        return json;
    }

    private static JsonObject assembly(EquipmentMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:advanced_shaped_crafting");
        Map<String, JsonObject> keys = new LinkedHashMap<>();
        keys.put("X", item(itemId(metal.id(), HEAD)));
        keys.put("H", tag("c:handle/medium"));
        String[] pattern;
        if (metal == EquipmentMetal.COPPER) {
            keys.put("N", tag("c:string/plant"));
            pattern = new String[] {"NX", "HN"};
        } else if (metal.tierLevel() == 2) {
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
        json.add("result", TfcToolAssemblyDataProvider.bonusResult(itemId(metal.id(), TOOL)));
        return json;
    }

    private static JsonObject heating(EquipmentMetal metal, boolean finished) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:heating");
        String part = finished ? TOOL : HEAD;
        json.add("ingredient", item(itemId(metal.id(), part)));
        JsonObject fluid = new JsonObject();
        fluid.addProperty("id", metal.namespace() + ":metal/" + metal.meltMetal());
        fluid.addProperty("amount", ProspectorDrillItem.METAL_AMOUNT);
        json.add("result_fluid", fluid);
        json.addProperty("temperature", metal.meltingPoint());
        if (finished) json.addProperty("use_durability", true);
        return json;
    }

    private static JsonObject itemHeat(EquipmentMetal metal, String part) {
        JsonObject json = conditioned(metal);
        json.add("ingredient", item(itemId(metal.id(), part)));
        json.addProperty("heat_capacity", metal.itemHeatCapacity(ProspectorDrillItem.METAL_AMOUNT));
        json.addProperty("forging_temperature", metal.forgingTemperature());
        json.addProperty("welding_temperature", metal.weldingTemperature());
        return json;
    }

    private static JsonObject itemSize(EquipmentMetal metal, String part, boolean head) {
        JsonObject json = conditioned(metal);
        json.add("ingredient", item(itemId(metal.id(), part)));
        json.addProperty("size", "large");
        json.addProperty("weight", head ? "medium" : "heavy");
        return json;
    }

    private static JsonObject drillToolTag() {
        JsonObject json = new JsonObject();
        JsonArray values = values(json);
        for (EquipmentMetal metal : EquipmentMetal.values()) {
            values.add(ContentConditions.optional(itemId(metal.id(), TOOL)));
        }
        return json;
    }

    private static JsonObject conditioned(EquipmentMetal metal) {
        JsonObject json = new JsonObject();
        if (metal.isTFCM()) {
            JsonArray conditions = new JsonArray();
            conditions.add(ContentConditions.metal(metal.id()));
            json.add("neoforge:conditions", conditions);
        }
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
