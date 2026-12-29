package net.claustra01.tfcm.datagen;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.claustra01.tfcm.common.processing.ProcessingForm;
import net.claustra01.tfcm.common.processing.ProcessingSeries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Optional machine routes share TFC's existing processing intermediates. */
public final class MachineProcessingDataProvider implements DataProvider {
    // TFC's nine gem powders plus the four TFCM powders use the same gem/raw ore inputs as the Quern.
    private static final List<GemPowder> GEM_POWDERS = List.of(
            new GemPowder("tfc:powder/amethyst", null, tfcGem("amethyst")),
            new GemPowder("tfc:powder/diamond", null, tfcGem("diamond")),
            new GemPowder("tfc:powder/emerald", null, tfcGem("emerald")),
            new GemPowder("tfc:powder/lapis_lazuli", null, tfcGem("lapis_lazuli")),
            new GemPowder("tfc:powder/opal", null, tfcGem("opal")),
            new GemPowder("tfc:powder/pyrite", null, tfcGem("pyrite")),
            new GemPowder("tfc:powder/ruby", null, tfcGem("ruby")),
            new GemPowder("tfc:powder/sapphire", null, tfcGem("sapphire")),
            new GemPowder("tfc:powder/topaz", null, tfcGem("topaz")),
            new GemPowder("tfcm:powder/quartz", "quartz", List.of(
                    new GemSource("tfcm:gem/cut_quartz", "gem"),
                    new GemSource("tfcm:ore/quartz", "ore"))),
            new GemPowder("tfcm:powder/rose_quartz", "rose_quartz", List.of(
                    new GemSource("tfcm:gem/rose_quartz", "gem"),
                    new GemSource("tfcm:ore/rose_quartz", "ore"))),
            new GemPowder("tfcm:powder/fluorite", "fluorite",
                    List.of(new GemSource("tfcm:ore/fluorite", "ore"))),
            new GemPowder("tfcm:powder/apatite", "apatite",
                    List.of(new GemSource("tfcm:ore/apatite", "ore"))),
            new GemPowder("tfcm:powder/certus_quartz", null,
                    List.of(new GemSource("tfcm:gem/certus_quartz", "gem"))));

    private final Path recipes;

    public MachineProcessingDataProvider(PackOutput output) {
        recipes = output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve("tfcm/recipe/compat");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> files = new ArrayList<>();
        for (ProcessingSeries series : ProcessingSeries.values()) {
            if (series.graded()) {
                addOre(output, files, series, "small", 2, .4f, 2);
                addOre(output, files, series, "poor", 3, .6f, 4);
                addOre(output, files, series, "normal", 6, 0, 7);
                addOre(output, files, series, "rich", 8, .4f, 10);
            } else {
                addOre(output, files, series, null, 8, .4f, 10);
            }

            JsonArray washed = new JsonArray();
            washed.add(stack(item("chunks", series), 1, 1));
            washed.add(stack("tfc:rock/loose/" + series.primaryRock(), 1, .4f));
            washed.add(stack("tfc:rock/loose/" + series.secondaryRock(), 1, .2f));
            if (series.gem() != null) washed.add(stack(ProcessingDataProvider.gem(series.gem()), 1, .001f));
            files.add(save(output, series, "create", "splashing/rocky_chunks/" + series.id(),
                    create("splashing", item("rocky_chunks", series), washed)));

            JsonArray dust = new JsonArray();
            dust.add(stack(item("dirty_dust", series), 1, 1));
            dust.add(stack(item("dirty_dust", series), 1, .25f));
            addByproductVariants(output, files, series, "create", "milling/chunks/" + series.id(),
                    create("milling", item("chunks", series), dust), byproductA(series), .005f);
            JsonObject crusher = crusher(item("chunks", series), item("dirty_dust", series), 1);
            crusher.getAsJsonArray("secondaries").add(secondary(item("dirty_dust", series), .5f));
            addByproductVariants(output, files, series, "immersiveengineering", "crusher/chunks/" + series.id(),
                    crusher, byproductA(series), .02f);

            JsonArray powder = new JsonArray();
            powder.add(stack(series.powderItem(), 1, 1));
            powder.add(stack("tfcm:ore_processing/sand_pile/" + series.sand().id(), 1, .25f));
            powder.add(stack(item("dirty_dust", series), 1, .25f));
            // The machine-route table specifies Native Silver for Mithril Matrix.
            String byproductB = series == ProcessingSeries.MITHRIL_MATRIX ? "native_silver" : series.byproduct();
            addByproductVariants(output, files, series, "create", "splashing/dirty_dust/" + series.id(),
                    create("splashing", item("dirty_dust", series), powder), byproductB, .005f);

            if (series.hasForm(ProcessingForm.PELLET)) {
                JsonArray pellet = new JsonArray();
                pellet.add(stack(item("pellet", series), 1, 1));
                files.add(save(output, series, "create", "compacting/pellet/" + series.id(),
                        create("compacting", series.powderItem(), 20, pellet)));
            }
        }
        JsonArray berylPellet = new JsonArray();
        berylPellet.add(stack("tfcm:ore_processing/pellet/beryl", 1, 1));
        JsonObject berylCompacting = create("compacting", "tfc:powder/emerald", 20, berylPellet);
        JsonArray berylConditions = new JsonArray();
        berylConditions.add(ContentConditions.modLoaded("create"));
        berylConditions.add(ContentConditions.ore("emerald"));
        berylConditions.add(ContentConditions.metal("beryllium"));
        berylCompacting.add("neoforge:conditions", berylConditions);
        files.add(DataProvider.saveStable(output, berylCompacting,
                recipes.resolve("create/compacting/pellet/beryl.json")));
        for (GemPowder gem : GEM_POWDERS) addGemPowder(output, files, gem);
        return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
    }

    // The Quern produces four powders. Create uses its 200-tick milling baseline and IE the
    // 3200 FE of its own four-output gem block crushing.
    private void addGemPowder(CachedOutput output, List<CompletableFuture<?>> files, GemPowder gem) {
        String name = gem.powder().substring(gem.powder().lastIndexOf('/') + 1);
        for (GemSource source : gem.sources()) {
            String path = "gem_powder/" + name + "_from_" + source.kind();
            JsonArray results = new JsonArray();
            results.add(stack(gem.powder(), 4, 1));
            files.add(saveGem(output, "create", "milling/" + path,
                    create("milling", source.item(), results), gem.condition()));
            files.add(saveGem(output, "immersiveengineering", "crusher/" + path,
                    crusher(source.item(), gem.powder(), 4, 3200), gem.condition()));
        }
    }

    private void addOre(CachedOutput output, List<CompletableFuture<?>> files, ProcessingSeries series,
            String grade, int createCount, float createChance, int ieCount) {
        String input = ProcessingDataProvider.oreItem(series, grade);
        String suffix = grade == null ? series.id() : grade + "_" + series.id();
        String result = item("rocky_chunks", series);
        JsonArray outputs = new JsonArray();
        outputs.add(stack(result, createCount, 1));
        if (createChance > 0) outputs.add(stack(result, 1, createChance));
        files.add(save(output, series, "create", "crushing/ore/" + suffix, create("crushing", input, outputs)));
        JsonObject crusher = crusher(input, result, ieCount);
        crusher.getAsJsonArray("secondaries").add(secondary(result, .5f));
        files.add(save(output, series, "immersiveengineering", "crusher/ore/" + suffix, crusher));
    }

    // Mutually exclusive variants keep the main process available even when a
    // byproduct is disabled or requires an absent optional mod (Chromite).
    private void addByproductVariants(CachedOutput output, List<CompletableFuture<?>> files,
            ProcessingSeries series, String mod, String path, JsonObject base, String byproduct, float chance) {
        if (byproduct == null) {
            files.add(save(output, series, mod, path, base));
            return;
        }
        JsonObject available = ContentConditions.ore(byproduct);
        JsonObject with = base.deepCopy();
        if (mod.equals("create")) {
            with.getAsJsonArray("results").add(stack("tfcm:ore_processing/dirty_dust/" + byproduct, 1, chance));
        } else {
            with.getAsJsonArray("secondaries").add(secondary("tfcm:ore_processing/dirty_dust/" + byproduct, chance));
        }
        JsonArray yes = new JsonArray();
        yes.add(available);
        with.add("neoforge:conditions", yes);
        files.add(save(output, series, mod, path, with));
        JsonObject not = new JsonObject();
        not.addProperty("type", "neoforge:not");
        not.add("value", available.deepCopy());
        JsonArray no = new JsonArray();
        no.add(not);
        base.add("neoforge:conditions", no);
        files.add(save(output, series, mod, path + "_without_byproduct", base));
    }

    private CompletableFuture<?> saveGem(CachedOutput output, String mod, String path, JsonObject recipe,
            String oreCondition) {
        JsonArray conditions = new JsonArray();
        conditions.add(ContentConditions.modLoaded(mod));
        if (oreCondition != null) conditions.add(ContentConditions.ore(oreCondition));
        recipe.add("neoforge:conditions", conditions);
        return DataProvider.saveStable(output, recipe, recipes.resolve(mod + "/" + path + ".json"));
    }

    private CompletableFuture<?> save(CachedOutput output, ProcessingSeries series, String mod,
            String path, JsonObject recipe) {
        JsonArray conditions = recipe.has("neoforge:conditions")
                ? recipe.getAsJsonArray("neoforge:conditions") : new JsonArray();
        JsonObject loaded = new JsonObject();
        loaded.addProperty("type", "neoforge:mod_loaded");
        loaded.addProperty("modid", mod);
        conditions.add(loaded);
        conditions.add(ContentConditions.ore(series.id()));
        recipe.add("neoforge:conditions", conditions);
        return DataProvider.saveStable(output, recipe, recipes.resolve(mod + "/" + path + ".json"));
    }

    private static JsonObject create(String type, String input, JsonArray results) {
        return create(type, input, 1, results);
    }

    private static JsonObject create(String type, String input, int count, JsonArray results) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "create:" + type);
        JsonArray ingredients = new JsonArray();
        // Create consumes one item per ingredient entry, including repeated inputs in a basin.
        for (int i = 0; i < count; i++) ingredients.add(ingredient(input));
        recipe.add("ingredients", ingredients);
        recipe.add("results", results);
        // Create 6.0.10: raw-ore crushing and granite milling baseline values.
        // Splashing must omit duration and uses Create's fan configuration.
        if (type.equals("crushing")) recipe.addProperty("processing_time", 400);
        if (type.equals("milling")) recipe.addProperty("processing_time", 200);
        return recipe;
    }

    private static JsonObject crusher(String input, String result, int count) {
        // IE 12.4.2 uses 6000 FE for both ore and raw-ore crushing.
        return crusher(input, result, count, 6000);
    }

    private static JsonObject crusher(String input, String result, int count, int energy) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "immersiveengineering:crusher");
        recipe.add("input", ingredient(input));
        recipe.add("result", stack(result, count, 1));
        recipe.addProperty("energy", energy);
        recipe.add("secondaries", new JsonArray());
        return recipe;
    }

    private static JsonObject secondary(String item, float chance) {
        JsonObject result = new JsonObject();
        result.add("output", stack(item, 1, 1));
        result.addProperty("chance", chance);
        return result;
    }

    private static JsonObject stack(String item, int count, float chance) {
        JsonObject result = new JsonObject();
        result.addProperty("id", item);
        result.addProperty("count", count);
        if (chance < 1) result.addProperty("chance", chance);
        return result;
    }

    private static JsonObject ingredient(String item) {
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("item", item);
        return ingredient;
    }

    private static String item(String form, ProcessingSeries series) {
        return "tfcm:ore_processing/" + form + "/" + series.id();
    }

    private static String byproductA(ProcessingSeries series) {
        return switch (series) {
            case NATIVE_COPPER -> "malachite";
            case NATIVE_GOLD, MITHRIL_MATRIX -> "native_platinum";
            case HEMATITE, GRAPHITE -> "magnetite";
            case NATIVE_SILVER -> "native_gold";
            case CASSITERITE -> "cryolite";
            case BISMUTHINITE, TETRAHEDRITE, CINNABAR -> "stibnite";
            case GARNIERITE, MAGNETITE -> "chromite";
            case MALACHITE -> "native_copper";
            case LIMONITE, MAGNESITE, CHROMITE -> "garnierite";
            case SPHALERITE -> "tetrahedrite";
            case GALENA -> "native_silver";
            case PYROLUSITE, VANADINITE -> "hematite";
            case MONAZITE, BAUXITE, ZIRCON -> "rutile";
            case MOLYBDENITE -> "native_copper";
            case URANINITE, COBALTITE, WOLFRAMITE -> "bismuthinite";
            case RUTILE, SPODUMENE -> "zircon";
            case STIBNITE, SULFUR -> "cinnabar";
            case NATIVE_PLATINUM, NATIVE_OSMIUM, NATIVE_NAQUADAH -> "native_iridium";
            case THORIANITE -> "uraninite";
            case NATIVE_IRIDIUM -> "native_osmium";
            case CRYOLITE -> "cassiterite";
            case BORAX -> null;
            case DESH -> "magnetite";
            case OSTRUM -> "pyrolusite";
            case CALORITE -> "cinnabar";
        };
    }

    private static List<GemSource> tfcGem(String name) {
        return List.of(new GemSource("tfc:gem/" + name, "gem"), new GemSource("tfc:ore/" + name, "ore"));
    }

    private record GemPowder(String powder, String condition, List<GemSource> sources) {
    }

    private record GemSource(String item, String kind) {
    }

    @Override
    public String getName() {
        return "TFCM optional Create and IE ore processing";
    }
}
