package net.claustra01.tfcm.datagen;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.claustra01.tfcm.common.tool.EquipmentMetal;
import net.claustra01.tfcm.common.tool.area.AreaToolType;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

public final class AreaToolDataProvider implements DataProvider {
    private final Path data;

    public AreaToolDataProvider(PackOutput output) {
        data = output.getOutputFolder(PackOutput.Target.DATA_PACK);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> files = new ArrayList<>();
        for (AreaToolType type : AreaToolType.values()) {
            for (EquipmentMetal metal : EquipmentMetal.values()) {
                if (type == AreaToolType.QUARRY_HAMMER) files.add(save(output, data,
                        "tfcm/recipe/welding/metal/" + type.id() + "_head/" + metal.id(), quarryHeadWelding(metal)));
                else files.add(save(output, data, "tfcm/recipe/anvil/metal/" + type.id() + "_head/" + metal.id(),
                        anvil(metal, type)));
                files.add(save(output, data, "tfcm/recipe/crafting/metal/" + type.id() + "/" + metal.id(),
                        assembly(metal, type)));
                files.add(save(output, data, "tfcm/recipe/heating/metal/" + type.id() + "_head/" + metal.id(),
                        heating(metal, type, true)));
                files.add(save(output, data, "tfcm/recipe/heating/metal/" + type.id() + "/" + metal.id(),
                        heating(metal, type, false)));
                files.add(save(output, data, "tfcm/tfc/item_heat/" + metal.id() + "/" + type.id(),
                        itemHeat(metal, type, false)));
                files.add(save(output, data, "tfcm/tfc/item_heat/" + metal.id() + "/" + type.id() + "_head",
                        itemHeat(metal, type, true)));
                files.add(save(output, data, "tfcm/tfc/item_size/" + metal.id() + "/" + type.id(),
                        itemSize(metal, type, false)));
                files.add(save(output, data, "tfcm/tfc/item_size/" + metal.id() + "/" + type.id() + "_head",
                        itemSize(metal, type, true)));
            }
        }
        files.add(save(output, data, "c/tags/item/tools/mining_hammer", toolTag(AreaToolType.MINING_HAMMER)));
        files.add(save(output, data, "c/tags/item/tools/quarry_hammer", toolTag(AreaToolType.QUARRY_HAMMER)));
        files.add(save(output, data, "c/tags/item/tools/excavator", toolTag(AreaToolType.EXCAVATOR)));
        files.add(save(output, data, "tfc/tags/item/deals_crushing_damage", tagOf("#c:tools/mining_hammer",
                "#c:tools/quarry_hammer")));
        return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "TFCM M09 Area Mining Tools";
    }

    private static CompletableFuture<?> save(CachedOutput output, Path root, String location, JsonObject json) {
        return DataProvider.saveStable(output, json, root.resolve(location + ".json"));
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

    private static JsonObject item(String id) {
        JsonObject json = new JsonObject();
        json.addProperty("item", id);
        return json;
    }

    private static JsonObject tag(String id) {
        JsonObject json = new JsonObject();
        json.addProperty("tag", id);
        return json;
    }

    private static JsonObject result(String id) {
        JsonObject json = new JsonObject();
        json.addProperty("count", 1);
        json.addProperty("id", id);
        return json;
    }

    private static String id(EquipmentMetal metal, AreaToolType type, boolean head) {
        return "tfcm:metal/" + type.id() + (head ? "_head/" : "/") + metal.id();
    }

    private static JsonObject anvil(EquipmentMetal metal, AreaToolType type) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:anvil");
        json.add("ingredient", tag("c:" + (type == AreaToolType.EXCAVATOR ? "sheets/" : "double_ingots/") + metal.id()));
        json.add("result", result(id(metal, type, true)));
        JsonArray rules = new JsonArray();
        if (type == AreaToolType.EXCAVATOR) {
            rules.add("bend_last");
            rules.add("upset_second_last");
            rules.add("draw_third_last");
        } else {
            rules.add("punch_last");
            rules.add("upset_second_last");
            rules.add("upset_third_last");
        }
        json.add("rules", rules);
        json.addProperty("tier", metal.tierLevel());
        json.addProperty("apply_bonus", true);
        return json;
    }

    private static JsonObject quarryHeadWelding(EquipmentMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:welding");
        json.add("first_input", item(id(metal, AreaToolType.MINING_HAMMER, true)));
        json.add("second_input", tag("c:double_sheets/" + metal.id()));
        json.add("result", result(id(metal, AreaToolType.QUARRY_HAMMER, true)));
        json.addProperty("tier", metal.tierLevel());
        json.addProperty("bonus", "copy_best");
        return json;
    }

    // TFC Metal Tools style assembly from TFC Mining Hammer: tier 1-2 metals use rivet, hardened stick and glue,
    // higher tiers add rings and leather (string for hammers, strip for the Excavator)
    private static JsonObject assembly(EquipmentMetal metal, AreaToolType type) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:advanced_shaped_crafting");
        boolean simple = metal.tierLevel() <= 2;
        JsonArray pattern = new JsonArray();
        pattern.add(" NX");
        if (simple) {
            pattern.add(" HG");
        } else {
            pattern.add("GHR");
            pattern.add("RL ");
        }
        json.add("pattern", pattern);
        json.addProperty("input_column", 2);
        JsonObject key = new JsonObject();
        key.add("N", tag("c:rivets/" + metal.id()));
        key.add("X", item(id(metal, type, true)));
        key.add("G", tag("c:glue"));
        key.add("H", item("tfcm:hardened_stick"));
        if (!simple) {
            key.add("R", tag("c:rings/" + metal.id()));
            key.add("L", tag(type == AreaToolType.EXCAVATOR ? "c:leather/strip" : "c:leather/string"));
        }
        json.add("key", key);
        json.add("result", assemblyResult(metal, type));
        return json;
    }

    private static JsonObject assemblyResult(EquipmentMetal metal, AreaToolType type) {
        return TfcToolAssemblyDataProvider.bonusResult(id(metal, type, false));
    }

    private static JsonObject heating(EquipmentMetal metal, AreaToolType type, boolean head) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:heating");
        json.add("ingredient", item(id(metal, type, head)));
        JsonObject fluid = new JsonObject();
        fluid.addProperty("amount", head ? type.headAmount() : type.toolAmount());
        fluid.addProperty("id", metal.namespace() + ":metal/" + metal.meltMetal());
        json.add("result_fluid", fluid);
        json.addProperty("temperature", metal.meltingPoint());
        if (!head) json.addProperty("use_durability", true);
        return json;
    }

    private static JsonObject itemHeat(EquipmentMetal metal, AreaToolType type, boolean head) {
        JsonObject json = conditioned(metal);
        json.add("ingredient", item(id(metal, type, head)));
        json.addProperty("heat_capacity", metal.itemHeatCapacity(head ? type.headAmount() : type.toolAmount()));
        json.addProperty("forging_temperature", metal.forgingTemperature());
        json.addProperty("welding_temperature", metal.weldingTemperature());
        return json;
    }

    private static JsonObject itemSize(EquipmentMetal metal, AreaToolType type, boolean head) {
        JsonObject json = conditioned(metal);
        json.add("ingredient", item(id(metal, type, head)));
        json.addProperty("size", head ? "large" : "very_large");
        json.addProperty("weight", head ? "medium" : "very_heavy");
        return json;
    }

    private static JsonObject tagOf(String... entries) {
        JsonObject json = new JsonObject();
        JsonArray values = new JsonArray();
        for (String entry : entries) values.add(entry);
        json.add("values", values);
        json.addProperty("replace", false);
        return json;
    }

    private static JsonObject toolTag(AreaToolType... types) {
        JsonObject json = new JsonObject();
        JsonArray values = new JsonArray();
        for (EquipmentMetal metal : EquipmentMetal.values()) {
            for (AreaToolType type : types) {
                values.add(ContentConditions.optional(id(metal, type, false)));
            }
        }
        json.add("values", values);
        json.addProperty("replace", false);
        return json;
    }

}
