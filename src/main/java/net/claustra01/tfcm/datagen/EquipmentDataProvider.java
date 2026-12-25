package net.claustra01.tfcm.datagen;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.claustra01.tfcm.common.tool.EquipmentMetal;
import net.claustra01.tfcm.common.tool.ToolMetal;
import net.claustra01.tfcm.common.tool.ToolPart;
import net.claustra01.tfcm.common.tool.area.AreaToolType;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

public final class EquipmentDataProvider implements DataProvider {
    private final Path data;
    private final Path assets;

    public EquipmentDataProvider(PackOutput output) {
        data = output.getOutputFolder(PackOutput.Target.DATA_PACK);
        assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> files = new ArrayList<>();
        for (ToolMetal metal : ToolMetal.values()) {
            for (ToolPart part : ToolPart.values()) {
                String id = part.id();
                files.add(save(output, data, "tfcm/recipe/heating/metal/" + id + "/" + metal.getSerializedName(),
                        heating(metal, part)));
                files.add(save(output, data, "tfcm/tfc/item_heat/" + metal.getSerializedName() + "/" + id,
                        itemHeat(metal, part)));
                files.add(save(output, data, "tfcm/tfc/item_size/" + metal.getSerializedName() + "/" + id,
                        itemSize(metal, part)));
                if (isForged(part)) {
                    files.add(save(output, data, "tfcm/recipe/anvil/metal/" + id + "/" + metal.getSerializedName(),
                            anvilPart(metal, part)));
                }
            }
            files.add(save(output, data, "tfcm/recipe/welding/metal/shears/" + metal.getSerializedName(), shears(metal)));
            for (String part : List.of("crossguard", "pommel")) {
                int amount = part.equals("crossguard") ? 25 : 24;
                files.add(save(output, data, "tfcm/recipe/heating/metal/" + part + "/" + metal.getSerializedName(),
                        heating(metal, part, amount, false)));
                files.add(save(output, data, "tfcm/tfc/item_heat/" + metal.getSerializedName() + "/" + part,
                        itemHeat(metal, part, amount, false)));
                files.add(save(output, data, "tfcm/tfc/item_size/" + metal.getSerializedName() + "/" + part,
                        itemSize(metal, part, "small", "light", false)));
            }
            for (String armor : List.of("helmet", "chestplate", "greaves", "boots")) {
                files.add(save(output, data, "tfcm/recipe/welding/metal/" + armor + "/" + metal.getSerializedName(),
                        armorWelding(metal, armor)));
            }
            files.add(save(output, data, "tfcm/recipe/crafting/metal/horse_armor/" + metal.getSerializedName(), horseArmor(metal)));
            files.add(save(output, data, "tfcm/recipe/crafting/metal/fishing_rod/" + metal.getSerializedName(), fishingRod(metal)));
            files.add(save(output, data, "tfc/tags/item/metal_item/" + metal.getSerializedName(), metalItemTag(metal)));
            files.add(save(output, data, "tfc/tags/item/metal_item/" + metal.getSerializedName() + "_tools",
                    optionalValues("tfcm:metal/tongs/" + metal.getSerializedName())));
            files.add(save(output, data, "tfcm/recipe/crafting/metal/anvil/" + metal.getSerializedName(), anvilCraft(metal)));
            files.add(save(output, data, "tfcm/recipe/heating/metal/anvil/" + metal.getSerializedName(), anvilHeating(metal)));
            files.add(save(output, data, "tfcm/tfc/item_heat/" + metal.getSerializedName() + "/anvil", anvilItemHeat(metal)));
            files.add(save(output, data, "tfcm/tfc/item_size/" + metal.getSerializedName() + "/anvil", anvilSize(metal)));
            files.add(save(output, data, "tfcm/loot_table/blocks/metal/anvil/" + metal.getSerializedName(), anvilLoot(metal)));
            files.add(save(output, assets, "tfcm/blockstates/metal/anvil/" + metal.getSerializedName(), anvilBlockstate(metal)));
        }
        files.add(save(output, data, "tfc/tags/block/anvils", anvilTag()));
        files.add(save(output, data, "tfc/tags/item/anvils", anvilTag()));
        files.add(save(output, data, "tfc/tags/item/blast_furnace_tuyeres", toolTag(ToolPart.TUYERE)));
        files.add(save(output, data, "tfc/tags/item/trip_hammers", toolTag(ToolPart.HAMMER)));
        files.add(save(output, data, "tfc/tags/item/holds_large_fishing_bait", toolTag(ToolPart.FISHING_ROD)));
        files.add(save(output, data, "tfc/tags/item/unfired_molds", moldTag(true)));
        files.add(save(output, data, "tfc/tags/item/fired_molds", moldTag(false)));
        for (ToolMetal metal : ToolMetal.values()) {
            JsonObject tools = toolTagFor(metal, ToolPart.TUYERE, ToolPart.FISHING_ROD, ToolPart.PICKAXE, ToolPart.PROPICK,
                    ToolPart.AXE, ToolPart.SHOVEL, ToolPart.HOE, ToolPart.CHISEL, ToolPart.HAMMER, ToolPart.SAW,
                    ToolPart.JAVELIN, ToolPart.SWORD, ToolPart.MACE, ToolPart.KNIFE, ToolPart.SCYTHE, ToolPart.SHEARS);
            addSharedEquipmentTools(tools, metal.getSerializedName());
            files.add(save(output, data, "tfc/tags/item/tools/" + metal.getSerializedName(), tools));
        }
        for (EquipmentMetal metal : EquipmentMetal.values()) {
            if (metal.isTFCM()) continue;
            JsonObject tools = optionalValues();
            addSharedEquipmentTools(tools, metal.id());
            files.add(save(output, data, "tfc/tags/item/tools/" + metal.id(), tools));
        }
        files.add(save(output, data, "tfc/tags/item/usable_on_tool_rack", toolRack()));
        files.add(save(output, data, "minecraft/tags/item/pickaxes", toolTagWithArea(ToolPart.PICKAXE,
                AreaToolType.MINING_HAMMER, AreaToolType.QUARRY_HAMMER)));
        files.add(save(output, data, "minecraft/tags/item/axes", toolTag(ToolPart.AXE)));
        files.add(save(output, data, "minecraft/tags/item/shovels", toolTagWithArea(ToolPart.SHOVEL,
                AreaToolType.EXCAVATOR)));
        files.add(save(output, data, "minecraft/tags/item/hoes", toolTag(ToolPart.HOE)));
        files.add(save(output, data, "minecraft/tags/item/swords", toolTag(ToolPart.SWORD)));
        files.add(save(output, data, "c/tags/item/tools/propick", toolTag(ToolPart.PROPICK)));
        files.add(save(output, data, "c/tags/item/tools/hammer", toolTag(ToolPart.HAMMER)));
        files.add(save(output, data, "c/tags/item/tools/shield", toolTag(ToolPart.SHIELD)));
        files.add(save(output, data, "c/tags/item/tools/scythe", toolTag(ToolPart.SCYTHE)));
        files.add(save(output, data, "c/tags/item/tools/fishing_rod", toolTag(ToolPart.FISHING_ROD)));
        files.add(save(output, data, "c/tags/item/tools/chisel", toolTag(ToolPart.CHISEL)));
        files.add(save(output, data, "c/tags/item/tools/saw", toolTag(ToolPart.SAW)));
        files.add(save(output, data, "c/tags/item/tools/mace", toolTag(ToolPart.MACE)));
        files.add(save(output, data, "c/tags/item/tools/knife", toolTag(ToolPart.KNIFE)));
        files.add(save(output, data, "c/tags/item/tools/mining_tool", toolTagWithArea(ToolPart.PICKAXE,
                AreaToolType.MINING_HAMMER, AreaToolType.QUARRY_HAMMER)));
        files.add(save(output, data, "c/tags/item/tools/shear", toolTag(ToolPart.SHEARS)));
        files.add(save(output, data, "c/tags/item/tools/spear", toolTag(ToolPart.JAVELIN)));
        files.add(save(output, data, "c/tags/item/tools/melee_weapon",
                toolTag(ToolPart.SWORD, ToolPart.AXE, ToolPart.MACE)));
        files.add(save(output, data, "c/tags/item/tools/ranged_weapon", toolTag(ToolPart.JAVELIN)));
        files.add(save(output, data, "c/tags/item/tools", tagOf("#c:tools/mining_hammer",
                "#c:tools/quarry_hammer", "#c:tools/excavator", "#c:tools/prospector_drill",
                "#c:tools/scraping_knife")));
        files.add(save(output, data, "tfc/tags/item/sharp_tools", tagOf("#c:tools/scraping_knife")));
        files.add(save(output, data, "tfchotornot/tags/item/tongs", hotOrNotTongsTag()));
        for (ToolMetal metal : ToolMetal.values()) {
            files.add(save(output, data, "tfcm/tags/item/hotornot/tong_part/" + metal.getSerializedName(),
                    optionalItemTag(metal, "tong_part")));
            files.add(save(output, data, "tfcm/tags/item/hotornot/tongs/" + metal.getSerializedName(),
                    optionalItemTag(metal, "tongs")));
            files.add(save(output, data, "tfcm/recipe/anvil/metal/tong_part/" + metal.getSerializedName(), tongPart(metal)));
            files.add(save(output, data, "tfcm/recipe/crafting/metal/tongs/" + metal.getSerializedName(), tongs(metal)));
            files.add(save(output, data, "tfcm/recipe/heating/metal/tong_part/" + metal.getSerializedName(),
                    heating(metal, "tong_part", 100, true)));
            files.add(save(output, data, "tfcm/recipe/heating/metal/tongs/" + metal.getSerializedName(),
                    heating(metal, "tongs", 200, true)));
            files.add(save(output, data, "tfcm/tfc/item_heat/" + metal.getSerializedName() + "/tong_part",
                    itemHeat(metal, "tong_part", 100, true)));
            files.add(save(output, data, "tfcm/tfc/item_heat/" + metal.getSerializedName() + "/tongs",
                    itemHeat(metal, "tongs", 200, true)));
            files.add(save(output, data, "tfcm/tfc/item_size/" + metal.getSerializedName() + "/tong_part",
                    itemSize(metal, "tong_part", "large", "medium", true)));
            files.add(save(output, data, "tfcm/tfc/item_size/" + metal.getSerializedName() + "/tongs",
                    itemSize(metal, "tongs", "large", "medium", true)));
        }
        return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "TFCM M05 Equipment";
    }

    private static CompletableFuture<?> save(CachedOutput output, Path root, String location, JsonObject json) {
        return DataProvider.saveStable(output, json, root.resolve(location + ".json"));
    }

    private static JsonObject conditioned(ToolMetal metal) {
        JsonObject json = new JsonObject();
        JsonArray conditions = new JsonArray();
        conditions.add(ContentConditions.metal(metal.getSerializedName()));
        json.add("neoforge:conditions", conditions);
        return json;
    }

    private static JsonObject conditionedHotOrNot(ToolMetal metal) {
        JsonObject json = conditioned(metal);
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "neoforge:mod_loaded");
        condition.addProperty("modid", "tfchotornot");
        json.getAsJsonArray("neoforge:conditions").add(condition);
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

    private static String id(ToolMetal metal, ToolPart part) {
        return "tfcm:metal/" + part.id() + "/" + metal.getSerializedName();
    }

    private static boolean isForged(ToolPart part) {
        return part.name().endsWith("_HEAD") || part == ToolPart.SAW_BLADE || part == ToolPart.SWORD_BLADE
                || part == ToolPart.KNIFE_BLADE || part == ToolPart.SCYTHE_BLADE || part == ToolPart.TUYERE
                || part == ToolPart.FISH_HOOK || part == ToolPart.SHIELD || part.name().startsWith("UNFINISHED_");
    }

    private static JsonObject anvilPart(ToolMetal metal, ToolPart part) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:anvil");
        String input = switch (part) {
            case TUYERE, SHIELD, UNFINISHED_HELMET, UNFINISHED_CHESTPLATE, UNFINISHED_GREAVES ->
                    "c:double_sheets/";
            case FISH_HOOK, UNFINISHED_BOOTS -> "c:sheets/";
            case SWORD_BLADE, MACE_HEAD -> "c:double_ingots/";
            default -> "c:ingots/";
        };
        json.add("ingredient", tag(input + metal.getSerializedName()));
        json.add("result", result(id(metal, part)));
        JsonArray rules = new JsonArray();
        for (String rule : anvilRules(part)) rules.add(rule);
        json.add("rules", rules);
        json.addProperty("tier", metal.toolTier().level());
        if (part != ToolPart.TUYERE) json.addProperty("apply_bonus", true);
        return json;
    }

    private static List<String> anvilRules(ToolPart part) {
        return switch (part) {
            case AXE_HEAD -> List.of("punch_last", "hit_second_last", "upset_third_last");
            case PROPICK_HEAD -> List.of("punch_last", "bend_not_last", "draw_not_last");
            case CHISEL_HEAD -> List.of("hit_last", "draw_not_last", "hit_not_last");
            case KNIFE_BLADE -> List.of("hit_last", "draw_second_last", "draw_third_last");
            case JAVELIN_HEAD -> List.of("hit_last", "hit_second_last", "draw_third_last");
            case HOE_HEAD -> List.of("punch_last", "hit_not_last", "bend_not_last");
            case SHOVEL_HEAD -> List.of("punch_last", "hit_not_last");
            case SAW_BLADE -> List.of("hit_last", "hit_second_last");
            case PICKAXE_HEAD -> List.of("punch_last", "draw_not_last", "bend_not_last");
            case MACE_HEAD -> List.of("hit_last", "bend_not_last", "shrink_not_last");
            case HAMMER_HEAD -> List.of("punch_last", "shrink_not_last");
            case SWORD_BLADE, UNFINISHED_HELMET -> List.of("hit_last", "bend_second_last", "bend_third_last");
            case SCYTHE_BLADE -> List.of("hit_last", "draw_second_last", "bend_third_last");
            case FISH_HOOK -> List.of("hit_any", "bend_any", "draw_not_last");
            case TUYERE -> List.of("bend_last", "bend_second_last");
            case SHIELD -> List.of("upset_last", "bend_second_last", "bend_third_last");
            case UNFINISHED_CHESTPLATE -> List.of("hit_last", "hit_second_last", "upset_third_last");
            case UNFINISHED_GREAVES -> List.of("hit_any", "draw_any", "bend_any");
            case UNFINISHED_BOOTS -> List.of("bend_last", "bend_second_last", "shrink_third_last");
            default -> throw new IllegalArgumentException("No anvil rules for " + part);
        };
    }

    private static JsonObject tongPart(ToolMetal metal) {
        JsonObject json = conditionedHotOrNot(metal);
        json.addProperty("type", "tfc:anvil");
        json.add("ingredient", tag("c:ingots/" + metal.getSerializedName()));
        json.add("result", result("tfcm:metal/tong_part/" + metal.getSerializedName()));
        JsonArray rules = new JsonArray();
        rules.add("bend_last");
        rules.add("draw_second_last");
        rules.add("draw_third_last");
        json.add("rules", rules);
        json.addProperty("tier", metal.toolTier().level());
        return json;
    }

    private static JsonObject tongs(ToolMetal metal) {
        JsonObject json = conditionedHotOrNot(metal);
        json.addProperty("type", "minecraft:crafting_shaped");
        JsonArray pattern = new JsonArray();
        pattern.add("PP");
        pattern.add(" R");
        json.add("pattern", pattern);
        JsonObject key = new JsonObject();
        key.add("P", item("tfcm:metal/tong_part/" + metal.getSerializedName()));
        key.add("R", tag("c:rivets/" + metal.getSerializedName()));
        json.add("key", key);
        json.add("result", result("tfcm:metal/tongs/" + metal.getSerializedName()));
        return json;
    }

    private static JsonObject shears(ToolMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:welding");
        json.add("first_input", item(id(metal, ToolPart.KNIFE_BLADE)));
        json.add("second_input", item(id(metal, ToolPart.KNIFE_BLADE)));
        json.add("result", result(id(metal, ToolPart.SHEARS)));
        json.addProperty("tier", metal.toolTier().level() - 1);
        json.addProperty("bonus", "copy_worst");
        return json;
    }

    private static JsonObject armorWelding(ToolMetal metal, String armor) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:welding");
        json.add("first_input", item("tfcm:metal/unfinished_" + armor + "/" + metal.getSerializedName()));
        json.add("second_input", tag("c:" + (armor.equals("chestplate") ? "double_sheets/" : "sheets/")
                + metal.getSerializedName()));
        json.add("result", result("tfcm:metal/" + armor + "/" + metal.getSerializedName()));
        json.addProperty("tier", metal.toolTier().level() - 1);
        json.addProperty("bonus", "copy_best");
        return json;
    }

    private static JsonObject horseArmor(ToolMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "minecraft:crafting_shaped");
        JsonArray pattern = new JsonArray();
        pattern.add("RHR");
        pattern.add("SSS");
        json.add("pattern", pattern);
        JsonObject key = new JsonObject();
        key.add("R", tag("c:rivets/" + metal.getSerializedName()));
        key.add("H", item("minecraft:leather_horse_armor"));
        key.add("S", tag("c:double_sheets/" + metal.getSerializedName()));
        json.add("key", key);
        json.add("result", result(id(metal, ToolPart.HORSE_ARMOR)));
        return json;
    }

    private static JsonObject fishingRod(ToolMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:advanced_shaped_crafting");
        json.addProperty("input_column", 1);
        json.addProperty("input_row", 2);
        JsonArray pattern = new JsonArray();
        pattern.add("  S");
        pattern.add(" SL");
        pattern.add("SXL");
        json.add("pattern", pattern);
        JsonObject key = new JsonObject();
        key.add("L", tag("c:strings"));
        key.add("S", tag("c:rods/wooden"));
        key.add("X", item(id(metal, ToolPart.FISH_HOOK)));
        json.add("key", key);
        json.add("result", TfcToolAssemblyDataProvider.bonusResult(id(metal, ToolPart.FISHING_ROD)));
        return json;
    }

    private static JsonObject metalItemTag(ToolMetal metal) {
        String id = metal.getSerializedName();
        JsonObject json = optionalValues("tfcm:metal/tongs/" + id,
                "tfcm:metal/tong_part/" + id,
                "tfcm:metal/crossguard/" + id,
                "tfcm:metal/pommel/" + id,
                "tfcm:metal/prospector_drill/" + id,
                "tfcm:metal/prospector_drill_head/" + id,
                "tfcm:metal/scraping_knife/" + id,
                "tfcm:metal/scraping_knife_blade/" + id);
        json.getAsJsonArray("values").add(ContentConditions.optional("#tfcm:butchery/metal_items/" + id));
        return json;
    }

    private static JsonObject optionalValues(String... ids) {
        JsonObject json = new JsonObject();
        JsonArray values = new JsonArray();
        for (String id : ids) values.add(ContentConditions.optional(id));
        json.add("values", values);
        json.addProperty("replace", false);
        return json;
    }

    private static JsonObject anvilCraft(ToolMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "minecraft:crafting_shaped");
        JsonArray pattern = new JsonArray();
        pattern.add("###");
        pattern.add(" # ");
        pattern.add("###");
        json.add("pattern", pattern);
        JsonObject key = new JsonObject();
        key.add("#", tag("c:double_ingots/" + metal.getSerializedName()));
        json.add("key", key);
        json.add("result", result("tfcm:metal/anvil/" + metal.getSerializedName()));
        return json;
    }

    private static JsonObject heating(ToolMetal metal, ToolPart part) {
        JsonObject json = heating(metal, part.id(), metalAmount(part), false);
        if (part.isFinishedTool() || part == ToolPart.TUYERE || part == ToolPart.HELMET
                || part == ToolPart.CHESTPLATE || part == ToolPart.GREAVES || part == ToolPart.BOOTS
                || part == ToolPart.HORSE_ARMOR) json.addProperty("use_durability", true);
        return json;
    }

    private static JsonObject heating(ToolMetal metal, String part, int amount, boolean hotOrNot) {
        JsonObject json = hotOrNot ? conditionedHotOrNot(metal) : conditioned(metal);
        json.addProperty("type", "tfc:heating");
        json.add("ingredient", item("tfcm:metal/" + part + "/" + metal.getSerializedName()));
        JsonObject fluid = new JsonObject();
        fluid.addProperty("id", "tfcm:metal/" + metal.getSerializedName());
        fluid.addProperty("amount", amount);
        json.add("result_fluid", fluid);
        json.addProperty("temperature", metal.metal().meltingPoint());
        if (part.equals("tongs")) json.addProperty("use_durability", true);
        return json;
    }

    private static JsonObject anvilHeating(ToolMetal metal) {
        JsonObject json = conditioned(metal);
        json.addProperty("type", "tfc:heating");
        json.add("ingredient", item("tfcm:metal/anvil/" + metal.getSerializedName()));
        JsonObject fluid = new JsonObject();
        fluid.addProperty("id", "tfcm:metal/" + metal.getSerializedName());
        fluid.addProperty("amount", 1400);
        json.add("result_fluid", fluid);
        json.addProperty("temperature", metal.metal().meltingPoint());
        return json;
    }

    private static JsonObject itemHeat(ToolMetal metal, ToolPart part) {
        return itemHeat(metal, part.id(), metalAmount(part), false);
    }

    private static JsonObject itemHeat(ToolMetal metal, String part, int amount, boolean hotOrNot) {
        JsonObject json = hotOrNot ? conditionedHotOrNot(metal) : conditioned(metal);
        json.add("ingredient", hotOrNot
                ? tag("tfcm:hotornot/" + part + "/" + metal.getSerializedName())
                : item("tfcm:metal/" + part + "/" + metal.getSerializedName()));
        json.addProperty("heat_capacity", metal.metal().specificHeat() * 333.33334f * amount / 100f);
        json.addProperty("forging_temperature", metal.metal().forgingTemperature());
        json.addProperty("welding_temperature", metal.metal().weldingTemperature());
        return json;
    }

    private static JsonObject anvilItemHeat(ToolMetal metal) {
        JsonObject json = itemHeat(metal, ToolPart.TUYERE);
        json.add("ingredient", item("tfcm:metal/anvil/" + metal.getSerializedName()));
        json.addProperty("heat_capacity", metal.metal().specificHeat() * 4666.6665f);
        return json;
    }

    private static JsonObject itemSize(ToolMetal metal, ToolPart part) {
        String size;
        String weight;
        if (part == ToolPart.CHISEL || part == ToolPart.KNIFE || part == ToolPart.SHEARS) {
            size = "large";
            weight = "medium";
        } else if (part.isFinishedTool()) {
            size = "very_large";
            weight = "very_heavy";
        } else if (part == ToolPart.HELMET || part == ToolPart.CHESTPLATE || part == ToolPart.GREAVES
                || part == ToolPart.BOOTS || part == ToolPart.HORSE_ARMOR) {
            size = "large";
            weight = "very_heavy";
        } else if (part == ToolPart.TUYERE) {
            size = "large";
            weight = "heavy";
        } else {
            size = "large";
            weight = "medium";
        }
        return itemSize(metal, part.id(), size, weight, false);
    }

    private static JsonObject itemSize(ToolMetal metal, String part, String size, String weight, boolean hotOrNot) {
        JsonObject json = hotOrNot ? conditionedHotOrNot(metal) : conditioned(metal);
        json.add("ingredient", hotOrNot
                ? tag("tfcm:hotornot/" + part + "/" + metal.getSerializedName())
                : item("tfcm:metal/" + part + "/" + metal.getSerializedName()));
        json.addProperty("size", size);
        json.addProperty("weight", weight);
        return json;
    }

    private static JsonObject anvilSize(ToolMetal metal) {
        JsonObject json = conditioned(metal);
        json.add("ingredient", item("tfcm:metal/anvil/" + metal.getSerializedName()));
        json.addProperty("size", "huge");
        json.addProperty("weight", "very_heavy");
        return json;
    }

    private static int metalAmount(ToolPart part) {
        return switch (part) {
            case TUYERE, SHIELD, BOOTS, UNFINISHED_HELMET, UNFINISHED_CHESTPLATE, UNFINISHED_GREAVES -> 400;
            case FISH_HOOK, FISHING_ROD, SWORD, SWORD_BLADE, MACE, MACE_HEAD, UNFINISHED_BOOTS, SHEARS -> 200;
            case HELMET, GREAVES -> 600;
            case CHESTPLATE -> 800;
            case HORSE_ARMOR -> 1200;
            default -> 100;
        };
    }

    private static JsonObject hotOrNotTongsTag() {
        JsonObject json = new JsonObject();
        JsonArray values = new JsonArray();
        for (ToolMetal metal : ToolMetal.values()) {
            values.add(ContentConditions.optional("tfcm:metal/tongs/" + metal.getSerializedName()));
        }
        json.add("values", values);
        json.addProperty("replace", false);
        return json;
    }

    private static JsonObject optionalItemTag(ToolMetal metal, String part) {
        JsonObject json = conditioned(metal);
        JsonArray values = new JsonArray();
        values.add(ContentConditions.optional("tfcm:metal/" + part + "/" + metal.getSerializedName()));
        json.add("values", values);
        json.addProperty("replace", false);
        return json;
    }

    private static JsonObject anvilTag() {
        JsonObject json = new JsonObject();
        JsonArray values = new JsonArray();
        for (ToolMetal metal : ToolMetal.values()) values.add(ContentConditions.optional("tfcm:metal/anvil/" + metal.getSerializedName()));
        json.add("values", values);
        json.addProperty("replace", false);
        return json;
    }

    private static JsonObject toolRack() {
        JsonObject json = new JsonObject();
        JsonArray values = new JsonArray();
        for (ToolMetal metal : ToolMetal.values()) for (ToolPart part : ToolPart.values())
            if (part.isFinishedTool()) values.add(ContentConditions.optional(id(metal, part)));
        for (EquipmentMetal metal : EquipmentMetal.values()) {
            for (AreaToolType type : AreaToolType.values())
                values.add(ContentConditions.optional("tfcm:metal/" + type.id() + "/" + metal.id()));
            values.add(ContentConditions.optional("tfcm:metal/prospector_drill/" + metal.id()));
            values.add(ContentConditions.optional("tfcm:metal/scraping_knife/" + metal.id()));
        }
        values.add(ContentConditions.optional("#tfcm:butchery/tool_rack"));
        json.add("values", values);
        json.addProperty("replace", false);
        return json;
    }

    private static JsonObject toolTag(ToolPart... parts) {
        JsonObject json = new JsonObject();
        JsonArray values = new JsonArray();
        for (ToolMetal metal : ToolMetal.values()) for (ToolPart part : parts) values.add(ContentConditions.optional(id(metal, part)));
        json.add("values", values);
        json.addProperty("replace", false);
        return json;
    }

    private static JsonObject toolTagFor(ToolMetal metal, ToolPart... parts) {
        String[] ids = new String[parts.length];
        for (int index = 0; index < parts.length; index++) ids[index] = id(metal, parts[index]);
        JsonObject json = optionalValues(ids);
        json.getAsJsonArray("values").add(ContentConditions.optional(
                "#tfcm:butchery/tools/" + metal.getSerializedName()));
        return json;
    }

    private static void addSharedEquipmentTools(JsonObject tag, String metal) {
        JsonArray values = tag.getAsJsonArray("values");
        for (AreaToolType type : AreaToolType.values())
            values.add(ContentConditions.optional("tfcm:metal/" + type.id() + "/" + metal));
        values.add(ContentConditions.optional("tfcm:metal/prospector_drill/" + metal));
        values.add(ContentConditions.optional("tfcm:metal/scraping_knife/" + metal));
    }

    private static JsonObject moldTag(boolean unfired) {
        JsonObject json = new JsonObject();
        JsonArray values = new JsonArray();
        String prefix = unfired ? "tfcm:ceramic/unfired_" : "tfcm:ceramic/";
        for (AreaToolType type : AreaToolType.values()) {
            values.add(prefix + type.id() + "_head_mold");
        }
        values.add(prefix + "prospector_drill_head_mold");
        json.add("values", values);
        json.addProperty("replace", false);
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

    private static JsonObject toolTagWithArea(ToolPart part, AreaToolType... types) {
        JsonObject json = toolTag(part);
        JsonArray values = json.getAsJsonArray("values");
        for (EquipmentMetal metal : EquipmentMetal.values()) for (AreaToolType type : types)
            values.add(ContentConditions.optional("tfcm:metal/" + type.id() + "/" + metal.id()));
        return json;
    }



    private static JsonObject anvilLoot(ToolMetal metal) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "minecraft:block");
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", "tfcm:metal/anvil/" + metal.getSerializedName());
        JsonArray entries = new JsonArray();
        entries.add(entry);
        JsonObject pool = new JsonObject();
        pool.addProperty("rolls", 1);
        JsonObject survivesExplosion = new JsonObject();
        survivesExplosion.addProperty("condition", "minecraft:survives_explosion");
        JsonArray conditions = new JsonArray();
        conditions.add(survivesExplosion);
        pool.add("conditions", conditions);
        pool.add("entries", entries);
        JsonArray pools = new JsonArray();
        pools.add(pool);
        json.add("pools", pools);
        return json;
    }

    private static JsonObject anvilBlockstate(ToolMetal metal) {
        JsonObject json = new JsonObject();
        JsonObject variants = new JsonObject();
        // TFC's own rotations: the model faces west
        Map<String, Integer> rotations = Map.of("facing=north", 90, "facing=east", 180, "facing=south", 270, "facing=west", 0);
        rotations.forEach((facing, rotation) -> {
            JsonObject variant = new JsonObject();
            variant.addProperty("model", "tfcm:block/metal/anvil/" + metal.getSerializedName());
            if (rotation != 0) variant.addProperty("y", rotation);
            variants.add(facing, variant);
        });
        json.add("variants", variants);
        return json;
    }

}
