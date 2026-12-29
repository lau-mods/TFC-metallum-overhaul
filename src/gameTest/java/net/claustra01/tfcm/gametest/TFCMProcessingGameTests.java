package net.claustra01.tfcm.gametest;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.List;
import java.util.Objects;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.common.processing.ProcessingForm;
import net.claustra01.tfcm.common.processing.ProcessingSeries;
import net.claustra01.tfcm.registry.TFCMItems;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.dries007.tfc.common.recipes.HeatingRecipe;
import net.dries007.tfc.common.recipes.QuernRecipe;
import net.dries007.tfc.util.data.Deposit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TFCM.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TFCMProcessingGameTests {
    private static final String BATCH = "tfcm_foundation";
    private static final Map<String, Integer> GRADED_OUTPUTS = Map.of("small", 2, "poor", 3,
            "normal", 5, "rich", 7);
    private static final List<ExpectedSeries> EXPECTED = List.of(
            series("native_copper", "red", "basalt", "andesite", "opal", "hematite", "tfc:metal/copper", true, false, "tfc"),
            series("native_gold", "yellow", "quartzite", "granite", "quartz", "native_silver", "tfc:metal/gold", true, false, "tfc"),
            series("hematite", "red", "quartzite", "shale", null, "sulfur", "tfc:metal/cast_iron", true, false, "tfc"),
            series("native_silver", "white", "gneiss", "granite", "amethyst", "galena", "tfc:metal/silver", true, false, "tfc"),
            series("cassiterite", "white", "granite", "gneiss", "topaz", "monazite", "tfc:metal/tin", true, false, "tfc"),
            series("bismuthinite", "black", "granite", "schist", "pyrite", "galena", "tfc:metal/bismuth", true, false, "tfc"),
            series("garnierite", "green", "gabbro", "basalt", "opal", "limonite", "tfc:metal/nickel", true, false, "tfc"),
            series("malachite", "green", "limestone", "dolomite", "opal", "limonite", "tfc:metal/copper", true, false, "tfc"),
            series("magnetite", "black", "gabbro", "basalt", null, "hematite", "tfc:metal/cast_iron", true, false, "tfc"),
            series("limonite", "brown", "claystone", "shale", "opal", "pyrolusite", "tfc:metal/cast_iron", true, false, "tfc"),
            series("sphalerite", "brown", "dolomite", "limestone", "amethyst", "galena", "tfc:metal/zinc", true, false, "tfc"),
            series("tetrahedrite", "black", "schist", "dolomite", "pyrite", "sphalerite", "tfc:metal/copper", true, false, "tfc"),
            series("galena", "black", "limestone", "dolomite", "amethyst", "sphalerite", "tfcm:metal/lead", true, false, "tfcm"),
            series("magnesite", "white", "dolomite", "gabbro", "opal", "limonite", "tfcm:metal/magnesium", true, false, "tfcm"),
            series("bauxite", "red", "claystone", "shale", "sapphire", "hematite", "tfcm:metal/aluminum", true, false, "tfcm"),
            series("uraninite", "black", "granite", "gneiss", null, "galena", "tfcm:metal/uranium", true, false, "tfcm"),
            series("chromite", "black", "gabbro", "basalt", "ruby", "cobaltite", "firmalife:metal/chromium", true, false, "firmalife"),
            series("rutile", "red", "gneiss", "schist", "sapphire", "hematite", "tfcm:metal/titanium", true, false, "tfcm"),
            series("zircon", "brown", "granite", "gneiss", "topaz", "monazite", "tfcm:metal/zirconium", true, false, "tfcm"),
            series("cobaltite", "black", "gabbro", "schist", "pyrite", "sulfur", "tfcm:metal/cobalt", true, false, "tfcm"),
            series("stibnite", "black", "shale", "slate", "amethyst", "galena", "tfcm:metal/antimony", true, false, "tfcm"),
            series("native_platinum", "black", "gabbro", "basalt", null, "chromite", "tfcm:metal/platinum", true, false, "tfcm"),
            series("wolframite", "black", "granite", "gneiss", "quartz", "cassiterite", "tfcm:metal/tungsten", true, false, "tfcm"),
            series("pyrolusite", "brown", "limestone", "shale", null, "limonite", "tfcm:metal/manganese", true, false, "tfcm"),
            series("monazite", "white", "granite", "gneiss", "quartz", "zircon", "tfcm:metal/neodymium", true, false, "tfcm"),
            series("molybdenite", "black", "granite", "gneiss", "quartz", "wolframite", "tfcm:metal/molybdenum", true, false, "tfcm"),
            series("vanadinite", "red", "limestone", "dolomite", "topaz", "galena", "tfcm:metal/vanadium", true, false, "tfcm"),
            series("thorianite", "black", "granite", "gneiss", null, "galena", "tfcm:metal/thorium", true, false, "tfcm"),
            series("native_iridium", "black", "gabbro", "basalt", null, "native_platinum", "tfcm:metal/iridium", true, false, "tfcm"),
            series("native_osmium", "black", "gabbro", "basalt", null, "native_platinum", "tfcm:metal/osmium", true, false, "tfcm"),
            series("spodumene", "white", "granite", "gneiss", "topaz", "cassiterite", "tfcm:metal/lithium", true, false, "tfcm"),
            series("native_naquadah", "black", "gabbro", "basalt", null, "native_osmium", "tfcm:metal/naquadah", true, false, "tfcm"),
            series("mithril_matrix", "white", "gneiss", "granite", "amethyst", "native_platinum", "tfcm:metal/mithril", true, false, "tfcm"),
            series("cinnabar", "red", "quartzite", "schist", "ruby", "sulfur", null, false, true, "tfc"),
            series("cryolite", "white", "granite", "gneiss", "topaz", "spodumene", null, false, true, "tfc"),
            series("graphite", "black", "schist", "phyllite", "diamond", "hematite", null, false, true, "tfc"),
            series("sulfur", "yellow", "tuff", "basalt", "pyrite", "hematite", null, false, true, "tfc"),
            series("borax", "white", "granite", "gneiss", "topaz", "graphite", "tfcm:metal/boron", false, true, "tfc"),
            series("desh", "brown", "basalt", "gabbro", "opal", "rutile", "tfcm:metal/desh", true, false, "tfcm"),
            series("ostrum", "red", "tuff", "basalt", "amethyst", "hematite", "tfcm:metal/ostrum", true, false, "tfcm"),
            series("calorite", "red", "basalt", "andesite", "ruby", "sulfur", "tfcm:metal/calorite", true, false, "tfcm"));

    private TFCMProcessingGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void processingTableHasThirtyFourMetalAndFiveNonMetalSeries(GameTestHelper helper) {
        helper.succeedIf(() -> {
            require(ProcessingSeries.values().length == 41 && EXPECTED.size() == 41,
                    "Processing table must contain exactly 41 series");
            require(EXPECTED.stream().filter(ExpectedSeries::nonMetal).count() == 5,
                    "Processing table must contain exactly five non-metal series");
            require(EXPECTED.stream().filter(expected -> !expected.nonMetal()).count() == 36,
                    "Processing table must contain exactly 36 metal series");
            require(recipePresent(helper, "lychee/ore_processing/crushing/normal_chromite"),
                    "Chromite processing recipe is missing");
            require(Deposit.get(stack(ProcessingSeries.CHROMITE, ProcessingForm.ROCKY_CHUNKS)) != null,
                    "Chromite Sluice input is missing");
            for (ExpectedSeries expected : EXPECTED) {
                ProcessingSeries actual = ProcessingSeries.valueOf(expected.id().toUpperCase());
                require(TFCMItems.ORE_PROCESSING.containsKey(actual),
                        "Missing processing series " + expected.id());
                require(TFCMItems.ORE_PROCESSING.get(actual).size() == (expected.recoveryFluid() == null ? 3
                        : actual.powderItem().startsWith("tfcm:") ? 5 : 4),
                        "Missing processing form for " + expected.id());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void naquadahAndMithrilUseProjectProcessingDefinitions(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (String id : List.of("native_naquadah", "mithril_matrix")) {
                ExpectedSeries expected = expected(id);
                checkExpected(expected);
                checkPrimaryJson(expected);
                checkSecondaryJson(expected);
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void processingLootUsesOnlyDefinedOutputs(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (ExpectedSeries expected : EXPECTED) {
                checkExpected(expected);
                checkPrimaryJson(expected);
                checkSecondaryJson(expected);
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void gradedCrushingYieldsTwoThreeFiveSeven(GameTestHelper helper) {
        helper.succeedIf(() -> {
            GRADED_OUTPUTS.forEach((grade, count) -> checkCrushing(helper, "native_naquadah", grade, count, "tfcm"));
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void ungradedMineralCrushingYieldsSeven(GameTestHelper helper) {
        helper.succeedIf(() -> {
            checkCrushing(helper, "cinnabar", null, 7, "tfc");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void primarySluiceAlwaysHasChunkOutput(GameTestHelper helper) {
        helper.succeedIf(() -> {
            Deposit deposit = Deposit.get(stack(ProcessingSeries.NATIVE_NAQUADAH, ProcessingForm.ROCKY_CHUNKS));
            require(deposit != null && deposit.lootTable().location().equals(
                    id("ore_processing/rocky_chunks/native_naquadah")), "Rocky Chunk is not a TFC Sluice input");
            checkPool(primary(expected("native_naquadah")), 0, "chunk",
                    processingItem("chunks", "native_naquadah"), null);
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void primarySluiceUsesIndependentThirtyFifteenAndGemPools(GameTestHelper helper) {
        helper.succeedIf(() -> {
            checkPrimaryJson(expected("mithril_matrix"));
            checkPrimaryJson(expected("native_naquadah"));
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void chunkQuernsToOnlyMatchingDirtyDust(GameTestHelper helper) {
        helper.succeedIf(() -> {
            ProcessingSeries series = ProcessingSeries.NATIVE_OSMIUM;
            QuernRecipe recipe = (QuernRecipe) recipe(helper, "quern/ore_processing/" + series.id());
            ItemStack result = recipe.assemble(stack(series, ProcessingForm.CHUNKS));
            require(result.is(TFCMItems.ORE_PROCESSING.get(series).get(ProcessingForm.DIRTY_DUST))
                    && result.getCount() == 1, "Quern did not return one matching Dirty Dust");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void secondarySluiceUsesFourSpecifiedIndependentPools(GameTestHelper helper) {
        helper.succeedIf(() -> checkSecondaryJson(expected("native_copper")));
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void dirtyPileIsAbsentWhileSevenSandPilesRemain(GameTestHelper helper) {
        helper.succeedIf(() -> checkDirtyPile(helper));
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void naquadahAndMithrilSecondaryOutputsStayDistinct(GameTestHelper helper) {
        helper.succeedIf(() -> {
            checkSecondaryJson(expected("native_naquadah"));
            checkSecondaryJson(expected("mithril_matrix"));
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void metalPowderHeatingReturnsFiveMillibuckets(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (ExpectedSeries expected : EXPECTED) {
                if (expected.nonMetal()) continue;
                ResourceLocation fluid = ResourceLocation.parse(expected.recoveryFluid());
                require(BuiltInRegistries.FLUID.containsKey(fluid), "Recovery fluid is not registered: " + fluid);
                checkHeating(helper, ProcessingSeries.valueOf(expected.id().toUpperCase()),
                        ProcessingForm.POWDER, 5, expected.recoveryFluid());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void pelletCompactingPreservesAmounts(GameTestHelper helper) {
        helper.succeedIf(() -> {
            boolean create = ModList.get().isLoaded("create");
            for (ExpectedSeries expected : EXPECTED) {
                String name = expected.id();
                for (String old : List.of("pellet", "unpack_pellet", "briquet", "unpack_briquet")) {
                    require(!recipePresent(helper, "crafting/ore_processing/" + old + "/" + name),
                            "Obsolete crafting recipe for " + old + "/" + name);
                }
                require(!BuiltInRegistries.ITEM.containsKey(id("ore_processing/briquet/" + name))
                        && !recipePresent(helper, "heating/ore_processing/briquet/" + name),
                        "Obsolete briquet for " + name);
                String path = "compat/create/compacting/pellet/" + name;
                boolean enabled = expected.recoveryFluid() != null;
                require(recipePresent(helper, path) == (create && enabled), "Wrong compacting availability for " + name);
                if (!enabled) continue;
                JsonObject compacting = resource("data/tfcm/recipe/" + path + ".json");
                JsonArray inputs = compacting.getAsJsonArray("ingredients");
                require(compacting.get("type").getAsString().equals("create:compacting") && inputs.size() == 20,
                        "Expected 20 inputs for compacting " + name);
                for (var input : inputs) {
                    require(input.getAsJsonObject().get("item").getAsString().equals(processingItem("powder", name)),
                            "Wrong powder for " + name);
                }
                JsonArray results = compacting.getAsJsonArray("results");
                require(results.size() == 1 && results.get(0).getAsJsonObject().get("count").getAsInt() == 1
                        && results.get(0).getAsJsonObject().get("id").getAsString().equals(processingItem("pellet", name)),
                        "Expected one pellet for " + name);
                checkHeating(helper, ProcessingSeries.valueOf(name.toUpperCase()), ProcessingForm.PELLET, 100,
                        expected.recoveryFluid());
            }
            require(ProcessingSeries.BAUXITE.recoveryTemperature() == 660,
                    "Bauxite recovery temperature differs from aluminum's melting point");
            for (ProcessingForm form : List.of(ProcessingForm.POWDER, ProcessingForm.PELLET)) {
                HeatingRecipe aluminum = (HeatingRecipe) recipe(helper,
                        "heating/ore_processing/" + form.id() + "/bauxite");
                require(aluminum.getTemperature() == 660, "Wrong bauxite heating temperature for " + form.id());
            }
            require(BuiltInRegistries.ITEM.containsKey(id("ore_processing/pellet/beryl")),
                    "Beryl pellet is not registered");
            String berylPath = "compat/create/compacting/pellet/beryl";
            require(recipePresent(helper, berylPath) == create, "Wrong compacting availability for beryl");
            JsonObject berylCompacting = resource("data/tfcm/recipe/" + berylPath + ".json");
            JsonArray berylInputs = berylCompacting.getAsJsonArray("ingredients");
            require(berylCompacting.get("type").getAsString().equals("create:compacting") && berylInputs.size() == 20,
                    "Expected 20 inputs for compacting beryl");
            for (var input : berylInputs) {
                require(input.getAsJsonObject().get("item").getAsString().equals("tfc:powder/emerald"),
                        "Wrong powder for beryl");
            }
            JsonArray berylResults = berylCompacting.getAsJsonArray("results");
            require(berylResults.size() == 1 && berylResults.get(0).getAsJsonObject().get("count").getAsInt() == 1
                    && berylResults.get(0).getAsJsonObject().get("id").getAsString()
                            .equals("tfcm:ore_processing/pellet/beryl"),
                    "Expected one beryl pellet");
            HeatingRecipe berylHeating = (HeatingRecipe) recipe(helper, "heating/ore_processing/pellet/beryl");
            ItemStack berylStack = new ItemStack(TFCMItems.BERYL_PELLET.get());
            require(berylHeating.matches(berylStack) && berylHeating.getTemperature() == 1287
                    && berylHeating.getDisplayOutputFluid().getAmount() == 100
                    && BuiltInRegistries.FLUID.getKey(berylHeating.getDisplayOutputFluid().getFluid())
                            .equals(ResourceLocation.parse("tfcm:metal/beryllium")),
                    "Wrong heating recipe for beryl pellet");
            require(HeatCapability.getDefinition(berylStack) != null, "Item heat missing for beryl pellet");
            require(berylStack.is(TagKey.create(Registries.ITEM, ResourceLocation.parse("c:metal/pellet/beryl")))
                    && berylStack.is(TagKey.create(Registries.ITEM, ResourceLocation.parse("c:metal/pellet"))),
                    "Pellet tags missing for beryl pellet");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void nonMetalPowdersHaveNoInventedHeatingFluid(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (ExpectedSeries expected : EXPECTED.stream().filter(ExpectedSeries::nonMetal).toList()) {
                ProcessingSeries series = ProcessingSeries.valueOf(expected.id().toUpperCase());
                require(recipePresent(helper, "lychee/ore_processing/crushing/" + expected.id()),
                        "Non-metal crushing recipe is missing: " + expected.id());
                QuernRecipe quern = (QuernRecipe) recipe(helper, "quern/ore_processing/" + expected.id());
                require(quern.assemble(stack(series, ProcessingForm.CHUNKS)).is(
                        TFCMItems.ORE_PROCESSING.get(series).get(ProcessingForm.DIRTY_DUST)),
                        "Non-metal Quern output is wrong: " + expected.id());
                checkPool(secondary(expected), 0, "powder", processingItem("powder", expected.id()), null);
                require(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(processingItem("powder", expected.id()))),
                        "Non-metal Powder item is missing: " + expected.id());
                require(recipePresent(helper, "heating/ore_processing/pellet/" + expected.id())
                        == expected.id().equals("borax"),
                        "Non-metal compressed form heating is wrong: " + expected.id());
                require(recipePresent(helper, "heating/ore_processing/powder/" + expected.id())
                        == expected.id().equals("borax"), "Non-metal Powder heating is wrong: " + expected.id());
            }
            require(BuiltInRegistries.FLUID.containsKey(ResourceLocation.parse("tfcm:metal/boron")),
                    "Borax recovery fluid tfcm:metal/boron is not registered");
            checkHeating(helper, ProcessingSeries.BORAX, ProcessingForm.POWDER, 5, "tfcm:metal/boron");
            checkHeating(helper, ProcessingSeries.BORAX, ProcessingForm.PELLET, 100, "tfcm:metal/boron");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void onlySmallRawOreMeltsDirectly(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (ExpectedSeries expected : EXPECTED) {
                if (!expected.graded()) continue;
                ResourceLocation small = ResourceLocation.fromNamespaceAndPath(expected.oreNamespace(),
                        "heating/ore/small_" + expected.id());
                require(helper.getLevel().getServer().getRecipeManager().byKey(small).isPresent(),
                        "Small Ore direct heating is missing: " + small);
                for (String grade : List.of("poor", "normal", "rich")) {
                    ResourceLocation raw = ResourceLocation.fromNamespaceAndPath(expected.oreNamespace(),
                            "heating/ore/" + grade + "_" + expected.id());
                    require(helper.getLevel().getServer().getRecipeManager().byKey(raw).isEmpty(),
                            "Graded raw ore still melts directly: " + raw);
                }
                require(recipePresent(helper, "heating/ore_processing/powder/" + expected.id()),
                        "Washed Powder cannot be heated: " + expected.id());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void everySeriesCompletesFiveProcessingSteps(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (ExpectedSeries expected : EXPECTED) {
                ProcessingSeries series = ProcessingSeries.valueOf(expected.id().toUpperCase());
                if (expected.graded()) {
                    GRADED_OUTPUTS.forEach((grade, count) -> checkCrushing(helper, expected.id(), grade,
                            count, expected.oreNamespace()));
                } else {
                    checkCrushing(helper, expected.id(), null, 7,
                            expected.oreNamespace());
                }
                require(Deposit.get(stack(series, ProcessingForm.ROCKY_CHUNKS)) != null,
                        "Primary Sluice input is missing: " + expected.id());
                checkPrimaryJson(expected);
                QuernRecipe quern = (QuernRecipe) recipe(helper, "quern/ore_processing/" + expected.id());
                ItemStack dirtyDust = quern.assemble(stack(series, ProcessingForm.CHUNKS));
                require(dirtyDust.is(stack(series, ProcessingForm.DIRTY_DUST).getItem())
                        && dirtyDust.getCount() == 1, "Quern output is wrong: " + expected.id());
                require(Deposit.get(dirtyDust) != null, "Secondary Sluice input is missing: " + expected.id());
                checkSecondaryJson(expected);
                checkExpected(expected);
                if (expected.id().equals("native_naquadah")) {
                    require(expected.byproduct().equals("native_osmium")
                            && expected.recoveryFluid().equals("tfcm:metal/naquadah"),
                            "Native Naquadah recovery differs from the project table");
                }
                if (expected.id().equals("mithril_matrix")) {
                    require(expected.byproduct().equals("native_platinum")
                            && expected.recoveryFluid().equals("tfcm:metal/mithril"),
                            "Mithril Matrix recovery differs from the project table");
                }
                if (expected.recoveryFluid() != null) {
                    checkHeating(helper, series, ProcessingForm.POWDER, 5, expected.recoveryFluid());
                    checkHeating(helper, series, ProcessingForm.PELLET, 100, expected.recoveryFluid());
                } else {
                    require(!recipePresent(helper, "heating/ore_processing/pellet/" + expected.id()),
                            "Series without a melt has pellet heating: " + expected.id());
                }
            }
            checkDirtyPile(helper);
        });
    }

    private static void checkDirtyPile(GameTestHelper helper) {
        require(TFCMItems.SAND_PILES.size() == 7, "Seven Sand Piles must remain registered");
        require(BuiltInRegistries.ITEM.keySet().stream().noneMatch(key ->
                key.getNamespace().equals(TFCM.MOD_ID) && key.getPath().contains("dirty_pile")),
                "Dirty Pile item is registered");
        require(helper.getLevel().getServer().getRecipeManager().getRecipeIds().noneMatch(key ->
                key.getPath().contains("dirty_pile")), "Dirty Pile recipe was loaded");
        var resources = helper.getLevel().getServer().getResourceManager().listResources("", id ->
                id.getNamespace().equals(TFCM.MOD_ID) && id.getPath().endsWith(".json"));
        for (var entry : resources.entrySet()) {
            require(!entry.getKey().getPath().contains("dirty_pile"), "Dirty Pile resource exists: " + entry.getKey());
            try (var stream = entry.getValue().open()) {
                require(!new String(stream.readAllBytes(), StandardCharsets.UTF_8).contains("dirty_pile"),
                        "Dirty Pile resource reference exists: " + entry.getKey());
            } catch (java.io.IOException exception) {
                throw new GameTestAssertException("Could not inspect " + entry.getKey() + ": " + exception.getMessage());
            }
        }
    }

    private static void checkExpected(ExpectedSeries expected) {
        ProcessingSeries actual = ProcessingSeries.valueOf(expected.id().toUpperCase());
        require(actual.sand().id().equals(expected.sand()) && actual.primaryRock().equals(expected.primaryRock())
                && actual.secondaryRock().equals(expected.secondaryRock())
                && Objects.equals(actual.gem(), expected.gem()) && actual.byproduct().equals(expected.byproduct())
                && Objects.equals(actual.recoveryFluid(), expected.recoveryFluid())
                && actual.graded() == expected.graded() && actual.nonMetal() == expected.nonMetal(),
                "Wrong processing definition for " + expected.id());
    }

    private static void checkPrimaryJson(ExpectedSeries expected) {
        JsonArray pools = primary(expected);
        require(pools.size() == (expected.gem() == null ? 3 : 4),
                "Unexpected primary wash pool count: " + expected.id());
        checkPool(pools, 0, "chunk", processingItem("chunks", expected.id()), null);
        checkPool(pools, 1, "primary_rock_30_percent", "tfc:rock/loose/" + expected.primaryRock(), 0.30f);
        checkPool(pools, 2, "secondary_rock_15_percent", "tfc:rock/loose/" + expected.secondaryRock(), 0.15f);
        if (expected.gem() != null) checkPool(pools, 3, "gem_0_02_percent",
                expected.gem().equals("quartz") ? "tfcm:ore/quartz" : "tfc:gem/" + expected.gem(), 0.0002f);
    }

    private static void checkSecondaryJson(ExpectedSeries expected) {
        JsonArray pools = secondary(expected);
        require(pools.size() == 4, "Unexpected secondary wash pool count: " + expected.id());
        checkPool(pools, 0, "powder", processingItem("powder", expected.id()), null);
        checkPool(pools, 1, "sand_pile_15_percent", processingItem("sand_pile", expected.sand()), 0.15f);
        checkPool(pools, 2, "same_dirty_dust_5_percent", processingItem("dirty_dust", expected.id()), 0.05f);
        checkPool(pools, 3, "byproduct_dirty_dust_1_percent",
                processingItem("dirty_dust", expected.byproduct()), 0.01f);
    }

    private static void checkPool(JsonArray pools, int index, String name, String item, Float chance) {
        JsonObject pool = pools.get(index).getAsJsonObject();
        require(pool.get("name").getAsString().equals(name), "Wrong loot pool name: " + name);
        require(pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString().equals(item),
                "Wrong loot item in " + name);
        if (chance == null) {
            require(!pool.has("conditions"), "Guaranteed pool has a condition: " + name);
        } else {
            JsonArray conditions = pool.getAsJsonArray("conditions");
            JsonObject condition = conditions.get(0).getAsJsonObject();
            require(conditions.size() == 1
                    && condition.get("condition").getAsString().equals("minecraft:random_chance")
                    && Math.abs(condition.get("chance").getAsFloat() - chance) < 0.000001f,
                    "Wrong random chance in " + name);
        }
    }

    private static JsonArray primary(ExpectedSeries expected) {
        return resource("data/tfcm/loot_table/ore_processing/rocky_chunks/" + expected.id() + ".json")
                .getAsJsonArray("pools");
    }

    private static JsonArray secondary(ExpectedSeries expected) {
        return resource("data/tfcm/loot_table/ore_processing/dirty_dust/" + expected.id() + ".json")
                .getAsJsonArray("pools");
    }

    private static JsonObject resource(String path) {
        try (var stream = TFCMProcessingGameTests.class.getClassLoader().getResourceAsStream(path)) {
            require(stream != null, "Generated resource is missing: " + path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception exception) {
            throw new GameTestAssertException("Could not inspect " + path + ": " + exception.getMessage());
        }
    }

    private static void checkCrushing(GameTestHelper helper, String series, String grade, int count, String namespace) {
        String suffix = grade == null ? series : grade + "_" + series;
        require(recipePresent(helper, "lychee/ore_processing/crushing/" + suffix),
                "Missing Lychee crushing recipe for " + suffix);
        require(!recipePresent(helper, "crafting/ore_processing/hammer/" + suffix),
                "Old Hammer recipe still exists for " + suffix);
        ItemStack input = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(
                namespace, "ore/" + suffix)), 2);
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, input);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        require(!CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit).isCanceled()
                && player.getMainHandItem().getCount() == 2, "Ordinary stone accepted " + suffix);

        var hardened = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("tfc:rock/hardened/basalt"));
        level.setBlockAndUpdate(pos, hardened.defaultBlockState());
        require(CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit).isCanceled(),
                "Hardened stone did not accept " + suffix);
        require(player.getMainHandItem().getCount() == 1, "Crushing did not consume one ore for " + suffix);
        require(level.getBlockState(pos).is(hardened), "Crushing changed the hardened stone");

        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1));
        require(drops.size() == 1, "Crushing did not drop one stack for " + suffix);
        ItemStack result = drops.getFirst().getItem();
        require(result.getCount() == count && result.is(BuiltInRegistries.ITEM.get(
                id("ore_processing/rocky_chunks/" + series))), "Wrong Rocky Chunk output for " + suffix);
        drops.getFirst().discard();
    }

    private static void checkHeating(GameTestHelper helper, ProcessingSeries series, ProcessingForm form,
            int amount, String expectedFluid) {
        HeatingRecipe recipe = (HeatingRecipe) recipe(helper,
                "heating/ore_processing/" + form.id() + "/" + series.id());
        ItemStack input = stack(series, form);
        require(recipe.matches(input) && recipe.assembleFluid(input).getAmount() == amount
                && BuiltInRegistries.FLUID.getKey(recipe.assembleFluid(input).getFluid()).toString().equals(expectedFluid),
                "Wrong heating output for " + form.id() + "/" + series.id());
    }

    private static net.minecraft.world.item.crafting.Recipe<?> recipe(GameTestHelper helper, String path) {
        return helper.getLevel().getServer().getRecipeManager().byKey(id(path)).orElseThrow().value();
    }

    private static boolean recipePresent(GameTestHelper helper, String path) {
        return helper.getLevel().getServer().getRecipeManager().byKey(id(path)).isPresent();
    }

    private static ItemStack stack(ProcessingSeries series, ProcessingForm form) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(processingItem(form.id(), series.id()))).getDefaultInstance();
    }

    private static ExpectedSeries expected(String id) {
        return EXPECTED.stream().filter(expected -> expected.id().equals(id)).findFirst().orElseThrow();
    }

    private static String processingItem(String form, String name) {
        if (form.equals("powder")) {
            if (name.equals("cinnabar") || name.equals("cryolite")) return "minecraft:redstone";
            if (List.of("graphite", "sulfur", "bismuthinite", "cassiterite", "garnierite", "hematite", "limonite",
                    "magnetite", "malachite", "native_copper", "native_gold", "native_silver", "sphalerite",
                    "tetrahedrite").contains(name)) return "tfc:powder/" + name;
        }
        return "tfcm:ore_processing/" + form + "/" + name;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TFCM.MOD_ID, path);
    }

    private static ExpectedSeries series(String id, String sand, String primaryRock, String secondaryRock,
            String gem, String byproduct, String recoveryFluid, boolean graded, boolean nonMetal,
            String oreNamespace) {
        return new ExpectedSeries(id, sand, primaryRock, secondaryRock, gem, byproduct, recoveryFluid,
                graded, nonMetal, oreNamespace);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record ExpectedSeries(String id, String sand, String primaryRock, String secondaryRock, String gem,
            String byproduct, String recoveryFluid, boolean graded, boolean nonMetal, String oreNamespace) {
    }
}
