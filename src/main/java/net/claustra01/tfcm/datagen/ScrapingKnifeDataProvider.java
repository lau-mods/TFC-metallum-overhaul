package net.claustra01.tfcm.datagen;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.claustra01.tfcm.common.tool.EquipmentMetal;
import net.claustra01.tfcm.common.tool.scraping.ScrapingKnifeItem;
import net.claustra01.tfcm.common.tool.scraping.ScrapingMode;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

public final class ScrapingKnifeDataProvider implements DataProvider {
    private static final String TOOL = "scraping_knife";
    private static final String BLADE = "scraping_knife_blade";
    private static final List<String> FORGING_RULES = List.of("hit_last", "draw_second_last", "draw_third_last");

    private final Path data;
    private final Path assets;

    public ScrapingKnifeDataProvider(PackOutput output) {
        data = output.getOutputFolder(PackOutput.Target.DATA_PACK);
        assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> files = new ArrayList<>();
        Map<ScrapingMode, JsonArray> modeTags = new EnumMap<>(ScrapingMode.class);
        for (ScrapingMode mode : ScrapingMode.values()) modeTags.put(mode, new JsonArray());
        JsonArray toolTagValues = new JsonArray();

        for (EquipmentMetal metal : EquipmentMetal.values()) {
            files.add(save(output, data, "tfcm/recipe/anvil/metal/" + BLADE + "/" + metal.id(), anvil(metal)));
            files.add(save(output, data, "tfcm/recipe/crafting/metal/" + TOOL + "/" + metal.id(), assembly(metal)));
            addItemData(output, files, metal, false);
            addItemData(output, files, metal, true);

            String toolId = itemId(metal.id(), TOOL);
            toolTagValues.add(ContentConditions.optional(toolId));
            modeTags.get(ScrapingMode.fromTier(metal.tierLevel())).add(ContentConditions.optional(toolId));
        }

        files.add(save(output, data, "c/tags/item/tools/" + TOOL, wrapTag(toolTagValues)));
        for (ScrapingMode mode : ScrapingMode.values()) {
            files.add(save(output, data, "tfcm/tags/item/scraping/" + mode.id(), wrapTag(modeTags.get(mode))));
        }
        return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "TFCM Scraping Knives";
    }

    private void addItemData(CachedOutput output, List<CompletableFuture<?>> files, EquipmentMetal metal,
            boolean blade) {
        String part = blade ? BLADE : TOOL;
        String metalId = metal.id();
        files.add(save(output, data, "tfcm/recipe/heating/metal/" + part + "/" + metalId, heating(metal, !blade)));
        files.add(save(output, data, "tfcm/tfc/item_heat/" + metalId + "/" + part, itemHeat(metal, part)));
        files.add(save(output, data, "tfcm/tfc/item_size/" + metalId + "/" + part, itemSize(metal, part)));
        files.add(save(output, assets, "tfcm/models/item/metal/" + part + "/" + metalId,
                model(part, metalId, !blade)));
    }

    private static JsonObject anvil(EquipmentMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:anvil");
        json.add("ingredient", tag("c:sheets/" + metal.id()));
        json.add("result", result(itemId(metal.id(), BLADE)));
        json.addProperty("tier", metal.tierLevel());
        JsonArray rules = new JsonArray();
        FORGING_RULES.forEach(rules::add);
        json.add("rules", rules);
        json.addProperty("apply_bonus", true);
        return json;
    }

    private static JsonObject assembly(EquipmentMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:advanced_shaped_crafting");
        Map<String, JsonObject> keys = new LinkedHashMap<>();
        keys.put("H", tag("c:handle/short"));
        keys.put("X", item(itemId(metal.id(), BLADE)));
        keys.put("G", tag("c:glue"));
        String[] pattern;
        int inputRow;
        if (metal.tierLevel() <= 2) {
            keys.put("N", tag("c:leather/string"));
            pattern = new String[] {"HXH", "NGN"};
            inputRow = 0;
        } else {
            keys.put("N", tag("c:rivets/" + metal.id()));
            keys.put("R", tag("c:rings/" + metal.id()));
            pattern = new String[] {"NRN", "HXH", " G "};
            inputRow = 1;
        }
        JsonArray rows = new JsonArray();
        for (String row : pattern) rows.add(row);
        json.add("pattern", rows);
        JsonObject key = new JsonObject();
        keys.forEach(key::add);
        json.add("key", key);
        json.addProperty("input_row", inputRow);
        json.addProperty("input_column", 1);
        json.add("result", TfcToolAssemblyDataProvider.bonusResult(itemId(metal.id(), TOOL)));
        return json;
    }

    private static JsonObject heating(EquipmentMetal metal, boolean finished) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:heating");
        String part = finished ? TOOL : BLADE;
        json.add("ingredient", item(itemId(metal.id(), part)));
        JsonObject fluid = new JsonObject();
        fluid.addProperty("id", metal.namespace() + ":metal/" + metal.meltMetal());
        fluid.addProperty("amount", ScrapingKnifeItem.METAL_AMOUNT);
        json.add("result_fluid", fluid);
        json.addProperty("temperature", metal.meltingPoint());
        if (finished) json.addProperty("use_durability", true);
        return json;
    }

    private static JsonObject itemHeat(EquipmentMetal metal, String part) {
        JsonObject json = conditioned(metal);
        json.add("ingredient", item(itemId(metal.id(), part)));
        json.addProperty("heat_capacity", metal.itemHeatCapacity(ScrapingKnifeItem.METAL_AMOUNT));
        json.addProperty("forging_temperature", metal.forgingTemperature());
        json.addProperty("welding_temperature", metal.weldingTemperature());
        return json;
    }

    private static JsonObject itemSize(EquipmentMetal metal, String part) {
        JsonObject json = conditioned(metal);
        json.add("ingredient", item(itemId(metal.id(), part)));
        json.addProperty("size", "large");
        json.addProperty("weight", "medium");
        return json;
    }

    private static JsonObject wrapTag(JsonArray values) {
        JsonObject json = new JsonObject();
        json.add("values", values);
        json.addProperty("replace", false);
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
