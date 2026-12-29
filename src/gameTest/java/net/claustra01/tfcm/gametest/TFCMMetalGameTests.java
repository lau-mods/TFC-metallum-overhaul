package net.claustra01.tfcm.gametest;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonParser;

import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.common.metal.Metal;
import net.claustra01.tfcm.common.metal.MetalForm;
import net.claustra01.tfcm.common.metal.TfcMetal;
import net.claustra01.tfcm.registry.TFCMBlocks;
import net.claustra01.tfcm.registry.TFCMFluids;
import net.claustra01.tfcm.registry.TFCMItems;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.dries007.tfc.common.component.heat.HeatDefinition;
import net.dries007.tfc.common.component.fluid.FluidContainerInfo;
import net.dries007.tfc.common.component.mold.IMold;
import net.dries007.tfc.common.component.size.ItemSizeManager;
import net.dries007.tfc.common.recipes.AlloyRecipe;
import net.dries007.tfc.common.recipes.AnvilRecipe;
import net.dries007.tfc.common.recipes.CastingRecipe;
import net.dries007.tfc.common.recipes.HeatingRecipe;
import net.dries007.tfc.common.recipes.QuernRecipe;
import net.dries007.tfc.common.recipes.WeldingRecipe;
import net.dries007.tfc.util.FluidAlloy;
import net.dries007.tfc.util.data.FluidHeat;
import net.dries007.tfc.common.fluids.MoltenFluid;
import net.dries007.tfc.common.blocks.MoltenFluidBlock;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TFCM.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TFCMMetalGameTests {
    private static final String BATCH = "tfcm_foundation";
    private static final List<MetalForm> EXTENDED = List.of(MetalForm.FOIL, MetalForm.GEAR,
            MetalForm.NAIL, MetalForm.RING, MetalForm.RIVET,
            MetalForm.SCREW, MetalForm.STAMEN, MetalForm.WIRE);

    private TFCMMetalGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allExtendedFormsAreRegistered(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (Metal metal : Metal.values()) {
                for (MetalForm metalForm : EXTENDED) {
                    String form = metalForm.id;
                    require(item("metal/" + form + "/" + metal.id()), "Missing " + form + " for " + metal.id());
                }
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void extendedFormsHaveWorkingAndHeating(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (Metal metal : Metal.values()) {
                for (MetalForm metalForm : EXTENDED) {
                    String form = metalForm.id;
                    AnvilRecipe anvil = (AnvilRecipe) recipe(helper, "anvil/metal/" + form + "/" + metal.id());
                    require(anvil.getMinTier() == metal.forgingTier(), "Wrong anvil tier for " + form + " " + metal.id());
                    String input = metalForm.anvilInput().id;
                    require(anvil.matches(anvilInput(itemValue("metal/" + input + "/" + metal.id()).getDefaultInstance(),
                            metal.forgingTier()), helper.getLevel()), "Wrong anvil input for " + form + " " + metal.id());
                    List<String> rules = metalForm.anvilRules();
                    require(anvil.getRules().stream().map(rule -> rule.getSerializedName()).toList().equals(rules),
                            "Wrong forge rules for " + form + " " + metal.id());
                    int count = metalForm.anvilCount();
                    ItemStack output = anvil.getResultItem(helper.getLevel().registryAccess());
                    require(output.is(itemValue("metal/" + form + "/" + metal.id())) && output.getCount() == count,
                            "Wrong anvil output for " + form + " " + metal.id());
                }
                for (MetalForm metalForm : EXTENDED) {
                    String form = metalForm.id;
                    ItemStack stack = itemValue("metal/" + form + "/" + metal.id()).getDefaultInstance();
                    HeatingRecipe heat = (HeatingRecipe) recipe(helper, "heating/metal/" + form + "/" + metal.id());
                    int amount = metalForm.amount;
                    require(heat.matches(stack) && heat.getTemperature() == metal.meltingPoint()
                            && heat.assembleFluid(stack).getFluid() == expectedMelt(metal)
                            && heat.assembleFluid(stack).getAmount() == amount,
                            "Missing melting route for " + form + " " + metal.id());
                    require(HeatCapability.getDefinition(stack) != null, "Missing heat for " + form + " " + metal.id());
                    require(ItemSizeManager.getDefinition(stack) != null, "Missing size for " + form + " " + metal.id());
                    String tag = metalForm.tag();
                    require(stack.is(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", tag + "/" + metal.id()))),
                            "Missing common tag for " + form + " " + metal.id());
                    checkModelTexture(form, metal);
                }
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void platesUseAnvilAndMeltToOneIngot(GameTestHelper helper) {
        helper.succeedIf(() -> {
            AnvilRecipe tfcSheet = (AnvilRecipe) helper.getLevel().getServer().getRecipeManager()
                    .byKey(ResourceLocation.parse("tfc:anvil/metal/sheet/copper")).orElseThrow().value();
            for (Metal metal : Metal.values()) {
                AnvilRecipe anvil = (AnvilRecipe) recipe(helper, "anvil/metal/plate/" + metal.id());
                ItemStack ingot = itemValue("metal/ingot/" + metal.id()).getDefaultInstance();
                require(anvil.matches(anvilInput(ingot, metal.forgingTier()), helper.getLevel()), "Plate anvil input fails " + metal.id());
                require(anvil.getRules().equals(tfcSheet.getRules()), "Plate does not use TFC metal forming rules " + metal.id());
                require(anvil.isCorrectTier(metal.forgingTier()), "Plate rejects correct tier " + metal.id());
                require(!anvil.isCorrectTier(metal.forgingTier() - 1), "Plate accepts lower tier " + metal.id());
                ItemStack plate = anvil.getResultItem(helper.getLevel().registryAccess());
                require(plate.is(itemValue("metal/plate/" + metal.id())) && plate.getCount() == 1,
                        "Wrong plate result " + metal.id());
                require(!plate.is(itemValue("metal/sheet/" + metal.id())), "Plate aliases sheet " + metal.id());
                HeatingRecipe heating = (HeatingRecipe) recipe(helper, "heating/metal/plate/" + metal.id());
                require(heating.matches(plate) && heating.getTemperature() == metal.meltingPoint()
                        && heating.assembleFluid(plate).getFluid() == expectedMelt(metal)
                        && heating.assembleFluid(plate).getAmount() == 100, "Plate melt route is wrong " + metal.id());
                require(HeatCapability.getDefinition(plate) != null, "Plate heat is missing " + metal.id());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void nuggetsForgeFromRodsAndMeltAtTen(GameTestHelper helper) {
        helper.succeedIf(() -> {
            var recipes = helper.getLevel().getRecipeManager();
            for (Metal metal : Metal.values()) {
                ItemStack rod = itemValue("metal/rod/" + metal.id()).getDefaultInstance();
                AnvilRecipe anvil = (AnvilRecipe) recipe(helper, "anvil/metal/nugget/" + metal.id());
                require(anvil.getMinTier() == metal.forgingTier()
                        && anvil.matches(anvilInput(rod, metal.forgingTier()), helper.getLevel()),
                        "Wrong nugget input or tier " + metal.id());
                require(anvil.getRules().stream().map(rule -> rule.getSerializedName()).toList()
                        .equals(List.of("hit_last", "hit_second_last", "hit_third_last")),
                        "Wrong nugget forging rules " + metal.id());
                ItemStack nugget = anvil.getResultItem(helper.getLevel().registryAccess());
                require(nugget.is(itemValue("metal/nugget/" + metal.id())) && nugget.getCount() == 5,
                        "A rod must yield five nuggets " + metal.id());
                for (String path : List.of("nugget/", "ingot_from_nuggets/")) {
                    require(recipes.byKey(ResourceLocation.fromNamespaceAndPath(TFCM.MOD_ID,
                            "crafting/metal/" + path + metal.id())).isEmpty(), "Old nugget recipe " + path + metal.id());
                }
                HeatingRecipe heating = (HeatingRecipe) recipe(helper, "heating/metal/nugget/" + metal.id());
                require(heating.matches(nugget)
                        && heating.assembleFluid(nugget).getFluid() == expectedMelt(metal)
                        && heating.assembleFluid(nugget).getAmount() == 10, "Nugget melt route is wrong " + metal.id());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void ingotsQuernToSeparateMetalDust(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (Metal metal : Metal.values()) {
                QuernRecipe quern = (QuernRecipe) recipe(helper, "quern/metal/dust/" + metal.id());
                ItemStack ingot = itemValue("metal/ingot/" + metal.id()).getDefaultInstance();
                require(quern.matches(ingot), "Quern rejects ingot " + metal.id());
                ItemStack dust = quern.assemble(ingot);
                require(dust.is(itemValue("metal/dust/" + metal.id())) && dust.getCount() == 1,
                        "Quern does not produce one metal dust " + metal.id());
                HeatingRecipe heating = (HeatingRecipe) recipe(helper, "heating/metal/dust/" + metal.id());
                require(heating.matches(dust)
                        && heating.assembleFluid(dust).getFluid() == expectedMelt(metal)
                        && heating.assembleFluid(dust).getAmount() == 100, "Dust melt route is wrong " + metal.id());
                require(!dust.is(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "powders"))),
                        "Metal dust entered ore powder tag " + metal.id());
                for (String powderTag : List.of("gem_powders", "bowl_powders", "glass_powders")) {
                    require(!dust.is(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("tfc", powderTag))),
                            "Metal dust entered TFC powder tag " + metal.id());
                }
                require(dust.is(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "dusts/" + metal.id()))),
                        "Dust is missing its separate common tag " + metal.id());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void metalDustsSmeltToIngotsInArcFurnace(GameTestHelper helper) {
        helper.succeedIf(() -> {
            Set<String> ieDustMetals = Set.of("aluminum", "brass", "bronze", "cobalt", "constantan", "copper",
                    "electrum", "gold", "invar", "lead", "nickel", "osmium", "platinum", "rose_gold", "silver",
                    "steel", "tin", "tungsten", "uranium", "zinc");
            for (Metal metal : Metal.values()) {
                checkArcFurnaceDust(metal.id(), MetalForm.INGOT.item(metal), ieDustMetals.contains(metal.id()),
                        true);
            }
            for (TfcMetal metal : TfcMetal.values()) {
                checkArcFurnaceDust(metal.id(), metal.ingot(), ieDustMetals.contains(metal.id()),
                        false);
            }
        });
    }

    private static void checkArcFurnaceDust(String metal, String ingot, boolean ieOverride,
            boolean tfcmMetal) {
        String path = ieOverride
                ? "/data/immersiveengineering/recipe/arcfurnace/dust_" + metal + ".json"
                : "/data/tfcm/recipe/compat/immersiveengineering/arcfurnace/metal/dust/" + metal + ".json";
        var json = readJson(path);
        require(json.get("type").getAsString().equals("immersiveengineering:arc_furnace")
                && json.get("energy").getAsInt() == 51200 && json.get("time").getAsInt() == 100
                && json.getAsJsonArray("additives").isEmpty()
                && json.getAsJsonObject("input").get("tag").getAsString().equals("c:dusts/" + metal),
                "Arc furnace recipe header or input is wrong " + path);
        var results = json.getAsJsonArray("results");
        require(results.size() == 1
                && results.get(0).getAsJsonObject().get("id").getAsString().equals(ingot)
                && results.get(0).getAsJsonObject().get("count").getAsInt() == 1,
                "Arc furnace recipe output is wrong " + path);
        var conditions = json.getAsJsonArray("neoforge:conditions");
        require(hasCondition(conditions, "neoforge:mod_loaded", "modid", "immersiveengineering"),
                "Arc furnace recipe lacks IE mod_loaded condition " + path);
        if (tfcmMetal) {
            require(hasCondition(conditions, "tfcm:metal_enabled", "metal", metal),
                    "Arc furnace recipe lacks metal_enabled condition " + path);
        }
        if (ieOverride && tfcmMetal) {
            String fallbackPath = "/data/tfcm/recipe/compat/immersiveengineering/arcfurnace/metal/dust/"
                    + metal + "_fallback.json";
            var fallback = readJson(fallbackPath);
            require(fallback.get("type").getAsString().equals("immersiveengineering:arc_furnace")
                    && fallback.getAsJsonObject("input").get("tag").getAsString().equals("c:dusts/" + metal)
                    && fallback.getAsJsonArray("results").get(0).getAsJsonObject().get("tag").getAsString()
                            .equals("c:ingots/" + metal),
                    "Arc furnace fallback recipe is wrong " + fallbackPath);
        }
    }

    private static com.google.gson.JsonObject readJson(String path) {
        try (var stream = TFCM.class.getResourceAsStream(path)) {
            require(stream != null, "Missing resource " + path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException error) {
            throw new GameTestAssertException("Cannot read resource " + path);
        }
    }

    private static boolean hasCondition(com.google.gson.JsonArray conditions, String type, String field, String value) {
        for (var element : conditions) {
            var object = element.getAsJsonObject();
            if (type.equals(object.get("type").getAsString()) && value.equals(object.get(field).getAsString())) {
                return true;
            }
        }
        return false;
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allMetalsHavePlateNuggetDustDataAndAssets(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (Metal metal : Metal.values()) {
                ItemStack ingot = itemValue("metal/ingot/" + metal.id()).getDefaultInstance();
                AnvilRecipe plateRecipe = (AnvilRecipe) recipe(helper, "anvil/metal/plate/" + metal.id());
                require(plateRecipe.matches(anvilInput(ingot, metal.forgingTier()), helper.getLevel())
                        && plateRecipe.getResultItem(helper.getLevel().registryAccess()).is(itemValue("metal/plate/" + metal.id())),
                        "Missing plate recipe " + metal.id());
                require(recipe(helper, "anvil/metal/nugget/" + metal.id()) instanceof AnvilRecipe,
                        "Missing nugget anvil recipe " + metal.id());
                QuernRecipe quern = (QuernRecipe) recipe(helper, "quern/metal/dust/" + metal.id());
                require(quern.matches(ingot) && quern.assemble(ingot).is(itemValue("metal/dust/" + metal.id())),
                        "Missing dust recipe " + metal.id());
                for (MetalForm metalForm : List.of(MetalForm.PLATE, MetalForm.NUGGET, MetalForm.DUST)) {
                    String form = metalForm.id;
                    ItemStack stack = itemValue("metal/" + form + "/" + metal.id()).getDefaultInstance();
                    HeatingRecipe heating = (HeatingRecipe) recipe(helper, "heating/metal/" + form + "/" + metal.id());
                    require(heating.matches(stack) && heating.assembleFluid(stack).getFluid() == expectedMelt(metal),
                            "Missing form heating " + form + " " + metal.id());
                    require(HeatCapability.getDefinition(stack) != null, "Missing heat for " + form + " " + metal.id());
                    require(ItemSizeManager.getDefinition(stack) != null, "Missing size for " + form + " " + metal.id());
                    require(stack.is(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", metalForm.tag() + "/" + metal.id()))),
                            "Missing tag for " + form + " " + metal.id());
                    checkTagEntries(metalForm.tag(), metal);
                    checkModelTexture(form, metal);
                }
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allMetalsAndBasicFormsAreRegistered(GameTestHelper helper) {
        helper.succeedIf(() -> {
            require(Metal.values().length == 54, "Expected exactly 54 TFCM metals");
            Set<String> ids = new java.util.HashSet<>();
            for (Metal metal : Metal.values()) {
                require(ids.add(metal.id()), "Duplicate metal id " + metal.id());
                for (String form : new String[] {"ingot", "double_ingot", "sheet", "double_sheet", "rod"}) {
                    require(item("metal/" + form + "/" + metal.id()), "Missing " + form + " for " + metal.id());
                }
                require(block("metal/block/" + metal.id()), "Missing block for " + metal.id());
                require(block("metal/block/" + metal.id() + "_slab"), "Missing slab for " + metal.id());
                require(block("metal/block/" + metal.id() + "_stairs"), "Missing stairs for " + metal.id());
                Block slab = TFCMBlocks.METAL_SLABS.get(metal).get();
                for (SlabType type : new SlabType[] {SlabType.BOTTOM, SlabType.DOUBLE}) {
                    List<ItemStack> drops = Block.getDrops(slab.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, type),
                            helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), null, null,
                            itemValue("metal/pickaxe/tungsten_steel").getDefaultInstance());
                    int count = drops.stream().filter(stack -> stack.is(slab.asItem())).mapToInt(ItemStack::getCount).sum();
                    require(count == (type == SlabType.DOUBLE ? 2 : 1), "Wrong slab loot for " + metal.id() + "/" + type);
                }
                require(fluid("metal/" + metal.id()), "Missing molten fluid for " + metal.id());
                FlowingFluid source = TFCMFluids.METALS.get(metal).source().get();
                assertMoltenFluid(helper, source);
                require(source.getBucket() == TFCMItems.METAL_BUCKETS.get(metal).get(), "Wrong bucket for " + metal.id());
                require(source.defaultFluidState().createLegacyBlock().getBlock() == TFCMBlocks.METAL_FLUID_BLOCKS.get(metal).get(),
                        "Wrong fluid block for " + metal.id());
                require(((BucketItem) TFCMItems.METAL_BUCKETS.get(metal).get()).content == source,
                        "Bucket does not contain " + metal.id());
                require(((BlockItem) itemValue("metal/block/" + metal.id())).getBlock() == TFCMBlocks.METAL_BLOCKS.get(metal).get(),
                        "Block item does not reference " + metal.id());
                require(source.is(TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("tfc", "molten_metals"))),
                        "Molten metal tag is missing " + metal.id());
            }
            require(fluid("molten_andesite"), "Missing molten andesite");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void metalSpecificationValuesMatch(GameTestHelper helper) {
        helper.succeedIf(() -> {
            int[] tiers = {3, 0, 7, 4, 4, 4, 2, 2, 2, 2, 0, 5, 3, 0, 3, 0, 3, 0, 0, 0, 3, 0, 7, 6, 0, 2, 7, 7, 0, 0, 0, 0, 0,
                    0, 3, 3, 3, 4, 5, 4, 4, 5, 5, 6, 6, 7,
                    5, 5, 5, 5, 5, 7, 5, 5};
            int[] melts = {1535,1730,2000,1535,1535,1500,940,940,940,940,630,1700,1700,181,660,1250,1250,1000,330,1130,1535,400,1535,1535,1000,520,2000,2000,2076,1750,650,1287,1855,
                    1246, 1535, 1024, 1700, 1370, 1450, 1500, 1500, 1700,
                    1100, 1250, 1450, 1535,
                    1500, 1600, 1855, 1450, 1800, 3000, 2000, 1600};
            // Molten fluid tints from the same source ingot palettes as the block textures.
            int[] colors = {0xFF5C5958, 0xFFB2B6B8, 0xFF23281D, 0xFFADC4CE, 0xFF5B6B83, 0xFF718383, 0xFF8DB4BC, 0xFF888CCC, 0xFFDCC37F, 0xFF6D5887, 0xFFB4AFBD, 0xFF949396, 0xFF808A9D, 0xFF9FA396, 0xFF929799, 0xFFA45B49, 0xFF869A97, 0xFFA67F3A, 0xFF393D4A, 0xFF4E5946, 0xFF728692, 0xFF888888, 0xFF2F353E, 0xFF3F393B, 0xFFB18143, 0xFF757E76, 0xFF6C3F99, 0xFFE06100, 0xFF676767, 0xFF9F75C2, 0xFF89797F, 0xFFD3DCC3, 0xFF728557,
                    0xFF766862, 0xFF8DAEB1, 0xFF726440, 0xFF87201E, 0xFF73969B, 0xFF848E9F, 0xFFCE3912, 0xFFE2B773, 0xFF16576C,
                    0xFFAF6245, 0xFF714D58, 0xFF982C40, 0xFF6AB3AB,
                    0xFF3D3D3D, 0xFF130F1B, 0xFFBABAB0, 0xFF726C9B, 0xFF62595C, 0xFF120E1A, 0xFF531D38, 0xFF0E3051};
            float[] capacities = {0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.012f, 0.01f, 0.01f, 0.01f, 0.0042857146f, 0.008571429f, 0.00857f, 0.0054545454f, 0.023076924f, 0.025f, 0.015f, 0.008571429f, 0.015f, 0.015f, 0.0054545454f, 0.012f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f,
                    0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.00857f, 0.00857f, 0.00857f,
                    0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f,
                    0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f, 0.008571429f};
            Set<Metal> tools = Set.of(Metal.TITANIUM, Metal.INVAR, Metal.TUNGSTEN_STEEL, Metal.NETHERITE);
            Metal[] metals = Metal.values();
            for (int index = 0; index < metals.length; index++) {
                require(metals[index].forgingTier() == tiers[index], "Wrong tier for " + metals[index].id());
                require(metals[index].meltingPoint() == melts[index], "Wrong melting point for " + metals[index].id());
                require(metals[index].providesTools() == tools.contains(metals[index]), "Wrong tool flag for " + metals[index].id());
                require(metals[index].color() == colors[index], "Source color differs for " + metals[index].id());
                FluidHeat fluidHeat = FluidHeat.get(TFCMFluids.METALS.get(metals[index]).getSource());
                require(fluidHeat != null && fluidHeat.specificHeatCapacity() == capacities[index],
                        "Source fluid heat capacity differs for " + metals[index].id());
                ItemStack ingot = itemValue("metal/ingot/" + metals[index].id()).getDefaultInstance();
                HeatDefinition heat = HeatCapability.getDefinition(ingot);
                AnvilRecipe sheet = (AnvilRecipe) recipe(helper, "anvil/metal/sheet/" + metals[index].id());
                HeatingRecipe melting = (HeatingRecipe) recipe(helper, "heating/metal/ingot/" + metals[index].id());
                require(sheet.getMinTier() == tiers[index], "Loaded tier is wrong for " + metals[index].id());
                require(melting.getTemperature() == melts[index], "Loaded melting point is wrong for " + metals[index].id());
                require(heat != null && heat.forgingTemperature() == metals[index].forgingTemperature(),
                        "Loaded forging temperature is wrong for " + metals[index].id());
                require(heat.weldingTemperature() == metals[index].weldingTemperature(),
                        "Loaded welding temperature is wrong for " + metals[index].id());
                if (!metals[index].providesTools()) {
                    require(!item("metal/pickaxe/" + metals[index].id()), "Unexpected tool set for " + metals[index].id());
                }
            }
            for (Metal metal : List.of(Metal.SIGNALUM, Metal.LUMIUM, Metal.ENDERIUM)) {
                HeatDefinition heat = HeatCapability.getDefinition(itemValue("metal/ingot/" + metal.id()).getDefaultInstance());
                require(heat != null && heat.heatCapacity() == 2.857f && metal.rarity() == Rarity.RARE,
                        "Metallum U ingot properties differ for " + metal.id());
            }
            require(Metal.DRACONIUM.forgingTemperature() == 1200 && Metal.DRACONIUM.weldingTemperature() == 1600,
                    "Draconium temperatures are not fixed");
            require(Metal.AWAKENED_DRACONIUM.forgingTemperature() == 1200
                    && Metal.AWAKENED_DRACONIUM.weldingTemperature() == 1600,
                    "Awakened Draconium temperatures are not fixed");
            require(Metal.ALUMINUM.forgingTemperature() == 396 && Metal.ALUMINUM.weldingTemperature() == 528,
                    "Aluminum working temperatures do not follow its 660 C melting point");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void ironFormsMeltIntoCorrectFluids(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (var entry : Map.of("wrought_iron", "cast_iron", "compressed_iron", "wrought_iron").entrySet()) {
                String suffix = "/" + entry.getKey();
                ResourceLocation expected = ResourceLocation.parse("tfc:metal/" + entry.getValue());
                int checked = 0;
                for (var holder : helper.getLevel().getRecipeManager().getRecipes()) {
                    ResourceLocation id = holder.id();
                    if (!id.getNamespace().equals("tfcm") || !id.getPath().startsWith("heating/metal/")
                            || !id.getPath().endsWith(suffix)) continue;
                    require(holder.value() instanceof HeatingRecipe heating && heating.getTemperature() == 1535
                            && BuiltInRegistries.FLUID.getKey(heating.getDisplayOutputFluid().getFluid()).equals(expected),
                            id + " should melt into " + expected + " at 1535 C");
                    checked++;
                }
                require(checked >= 19, "Missing iron forms for " + entry.getKey());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void compressedIronFromExplosion(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1)).getCenter();
        var input = BuiltInRegistries.ITEM.get(ResourceLocation.parse("tfc:metal/double_ingot/wrought_iron"));
        var entity = new ItemEntity(level, pos.x, pos.y, pos.z, input.getDefaultInstance());
        level.addFreshEntity(entity);
        level.explode(null, pos.x, pos.y, pos.z, 1f, Level.ExplosionInteraction.NONE);
        helper.succeedWhen(() -> {
            var drops = level.getEntitiesOfClass(ItemEntity.class, entity.getBoundingBox().inflate(2));
            require(drops.size() == 1 && drops.getFirst().getItem().is(itemValue("metal/ingot/compressed_iron"))
                    && drops.getFirst().getItem().getCount() == 1, "Expected one compressed iron ingot after explosion");
            HeatingRecipe heating = (HeatingRecipe) recipe(helper, "heating/metal/ingot/compressed_iron");
            var melt = heating.assembleFluid(drops.getFirst().getItem());
            require(melt.getFluid() == expectedMelt(Metal.COMPRESSED_IRON) && melt.getAmount() == 100,
                    "Compressed iron should melt into 100 mB of wrought iron");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void weakTungstenSteelAlloysCastsAndRemelts(GameTestHelper helper) {
        helper.succeedIf(() -> {
            FlowingFluid weak = TFCMFluids.WEAK_TUNGSTEN_STEEL.source().get();
            assertMoltenFluid(helper, weak);
            require(weak.getBucket() == itemValue("bucket/metal/weak_tungsten_steel")
                    && weak.defaultFluidState().createLegacyBlock().getBlock() == TFCMBlocks.WEAK_TUNGSTEN_STEEL.get(),
                    "Weak tungsten steel fluid is not linked to its bucket and block");
            require(FluidHeat.get(weak).specificHeatCapacity() == .015f, "Incorrect weak tungsten steel fluid heat");
            AlloyRecipe alloy = (AlloyRecipe) recipe(helper, "alloy/weak_tungsten_steel");
            require(alloy.result() == weak, "The alloy must not produce finished tungsten steel");
            for (int tungsten : new int[] {44, 45, 50, 55, 56}) {
                var mixture = alloy(tungsten, "tfcm:metal/tungsten", 100 - tungsten, "tfc:metal/black_steel");
                require(alloy.matches(mixture) == (tungsten >= 45 && tungsten <= 55),
                        "Wrong weak tungsten steel alloy range at " + tungsten + "% tungsten");
            }
            for (String mold : List.of("ingot", "fire_ingot")) {
                CastingRecipe cast = (CastingRecipe) recipe(helper, "casting/weak_tungsten_steel_" + mold);
                require(cast.getBreakChance() == (mold.equals("ingot") ? .1f : .01f), "Wrong mold break chance");
                assertCasts(cast, "tfc:ceramic/" + mold + "_mold", weak, "weak_tungsten_steel");
            }
            for (String id : List.of("weak_tungsten_steel", "high_carbon_tungsten_steel")) {
                ItemStack ingot = itemValue("metal/ingot/" + id).getDefaultInstance();
                HeatDefinition heat = HeatCapability.getDefinition(ingot);
                require(heat != null && heat.forgingTemperature() == 921 && heat.weldingTemperature() == 1228,
                        "Incorrect working temperatures for " + id);
                HeatingRecipe heating = (HeatingRecipe) recipe(helper, "heating/metal/ingot/" + id);
                FluidStack melt = heating.assembleFluid(ingot);
                require(heating.getTemperature() == 1535 && melt.getFluid() == weak && melt.getAmount() == 100,
                        id + " must remelt into 100 mB of weak tungsten steel");
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void tungstenSteelReachesDoubleIngotOnTierSix(GameTestHelper helper) {
        helper.succeedIf(() -> {
            ItemStack weak = itemValue("metal/ingot/weak_tungsten_steel").getDefaultInstance();
            ItemStack black = BuiltInRegistries.ITEM.get(ResourceLocation.parse("tfc:metal/ingot/black_steel")).getDefaultInstance();
            WeldingRecipe weld = (WeldingRecipe) recipe(helper, "welding/metal/ingot/high_carbon_tungsten_steel");
            var input = weldingInput(weak, black, 6);
            require(weld.matches(input) && weld.isCorrectTier(6) && !weld.isCorrectTier(5), "Weak steel weld tier");
            require(!weld.matches(weldingInput(itemValue("metal/ingot/tungsten").getDefaultInstance(), black, 6)),
                    "Raw tungsten bypasses alloying");
            ItemStack high = weld.assemble(input);
            require(high.is(itemValue("metal/ingot/high_carbon_tungsten_steel")) && high.getCount() == 1,
                    "Incorrect high carbon tungsten steel output");
            AnvilRecipe forge = (AnvilRecipe) recipe(helper, "anvil/metal/ingot/tungsten_steel");
            require(forge.matches(anvilInput(high, 6), helper.getLevel()) && !forge.matches(anvilInput(high, 5), helper.getLevel()),
                    "Tungsten steel must be forged on a tier 6 anvil");
            require(forge.getRules().stream().map(rule -> rule.getSerializedName()).toList()
                    .equals(List.of("hit_last", "hit_second_last", "hit_third_last")), "Missing three final hits");
            ItemStack finished = forge.getResultItem(helper.getLevel().registryAccess());
            require(finished.is(itemValue("metal/ingot/tungsten_steel")) && finished.getCount() == 1, "Wrong forged ingot");
            WeldingRecipe pair = (WeldingRecipe) recipe(helper, "welding/metal/double_ingot/tungsten_steel");
            var pairInput = weldingInput(finished, finished.copy(), 6);
            require(pair.matches(pairInput) && pair.isCorrectTier(6) && !pair.isCorrectTier(5)
                    && pair.assemble(pairInput).is(itemValue("metal/double_ingot/tungsten_steel")),
                    "Tungsten steel double ingots must be weldable on a tier 6 anvil");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void bothIngotMoldsCastWithSpecifiedBreakChance(GameTestHelper helper) {
        helper.succeedIf(() -> {
            CastingRecipe normal = (CastingRecipe) recipe(helper, "casting/platinum_ingot");
            CastingRecipe fire = (CastingRecipe) recipe(helper, "casting/platinum_fire_ingot");
            require(normal.getBreakChance() == 0.1f,
                    "Ingot mold break chance is not 10%");
            require(fire.getBreakChance() == 0.01f,
                    "Fire ingot mold break chance is not 1%");
            assertCasts(normal, "tfc:ceramic/ingot_mold", TFCMFluids.METALS.get(Metal.PLATINUM).getSource(), "platinum");
            assertCasts(fire, "tfc:ceramic/fire_ingot_mold", TFCMFluids.METALS.get(Metal.PLATINUM).getSource(), "platinum");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anvilWeldingAndHeatingPreserveMetalAmounts(GameTestHelper helper) {
        helper.succeedIf(() -> {
            AnvilRecipe sheet = (AnvilRecipe) recipe(helper, "anvil/metal/sheet/titanium");
            AnvilRecipe rodRecipe = (AnvilRecipe) recipe(helper, "anvil/metal/rod/titanium");
            WeldingRecipe doubleIngot = (WeldingRecipe) recipe(helper, "welding/metal/double_ingot/titanium");
            WeldingRecipe doubleSheet = (WeldingRecipe) recipe(helper, "welding/metal/double_sheet/titanium");
            ItemStack ingot = itemValue("metal/ingot/titanium").getDefaultInstance();
            ItemStack sheetStack = itemValue("metal/sheet/titanium").getDefaultInstance();
            require(sheet.matches(anvilInput(itemValue("metal/double_ingot/titanium").getDefaultInstance(), 5), helper.getLevel()),
                    "Titanium sheet does not match at tier 5");
            require(!sheet.matches(anvilInput(itemValue("metal/double_ingot/titanium").getDefaultInstance(), 4), helper.getLevel()),
                    "Titanium sheet accepts tier 4");
            require(rodRecipe.matches(anvilInput(ingot, 5), helper.getLevel()), "Titanium rod input does not match");
            require(doubleIngot.matches(weldingInput(ingot, ingot, 4)), "Titanium double ingot does not match at tier 4");
            require(!doubleIngot.isCorrectTier(3), "Titanium welding accepts tier 3");
            require(doubleSheet.matches(weldingInput(sheetStack, sheetStack, 4)), "Titanium double sheet does not match at tier 4");
            HeatingRecipe rod = (HeatingRecipe) recipe(helper, "heating/metal/rod/titanium");
            HeatingRecipe block = (HeatingRecipe) recipe(helper, "heating/metal/block/titanium");
            require(rod.getDisplayOutputFluid().getAmount() == 50, "Rod does not melt to 50 mB");
            require(block.getDisplayOutputFluid().getAmount() == 100, "Block does not melt to 100 mB");
            require(rod.getTemperature() == 1700, "Titanium uses the wrong melting temperature");
            HeatDefinition heat = HeatCapability.getDefinition(ingot);
            require(heat.forgingTemperature() == 1020 && heat.weldingTemperature() == 1360,
                    "Titanium loaded heat thresholds are wrong");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void onlySpecifiedAlloyRecipesLoad(GameTestHelper helper) {
        helper.succeedIf(() -> {
            String[] alloys = {"weak_tungsten_steel", "constantan", "electrum", "invar", "osmiridium", "solder", "high_speed_steel", "andesite_alloy_zinc", "andesite_alloy_tin",
                    "ferroboron", "tough_alloy", "zircaloy", "hsla_steel", "super_alloy"};
            for (String alloy : alloys) {
                require(recipe(helper, "alloy/" + alloy) instanceof AlloyRecipe, "Missing alloy recipe " + alloy);
            }
            AlloyRecipe constantan = (AlloyRecipe) recipe(helper, "alloy/constantan");
            require(constantan.matches(alloy(50, "tfc:metal/copper", 50, "tfc:metal/nickel")),
                    "Constantan rejects a valid 50/50 alloy");
            require(!constantan.matches(alloy(70, "tfc:metal/copper", 30, "tfc:metal/nickel")),
                    "Constantan accepts an invalid 70/30 alloy");
            long count = helper.getLevel().getServer().getRecipeManager().getRecipes().stream()
                    .filter(holder -> holder.id().getNamespace().equals(TFCM.MOD_ID))
                    .filter(holder -> holder.value() instanceof AlloyRecipe).count();
            checkAlloy(helper, Metal.HIGH_SPEED_STEEL, true, Map.of("tfc:metal/steel", 120, "tfcm:metal/tungsten", 10,
                    "tfcm:metal/vanadium", 10, "tfcm:metal/molybdenum", 10, "tfcm:metal/manganese", 10));
            checkAlloy(helper, Metal.HIGH_SPEED_STEEL, true, Map.of("tfc:metal/steel", 80, "tfcm:metal/tungsten", 5,
                    "tfcm:metal/vanadium", 5, "tfcm:metal/molybdenum", 5, "tfcm:metal/manganese", 5));
            checkAlloy(helper, Metal.HIGH_SPEED_STEEL, false, Map.of("tfc:metal/steel", 79, "tfcm:metal/tungsten", 4,
                    "tfcm:metal/vanadium", 6, "tfcm:metal/molybdenum", 6, "tfcm:metal/manganese", 5));
            checkAlloy(helper, Metal.FERROBORON, true, Map.of("tfcm:metal/boron", 45, "tfc:metal/steel", 55));
            checkAlloy(helper, Metal.FERROBORON, false, Map.of("tfcm:metal/boron", 44, "tfc:metal/steel", 56));
            checkAlloy(helper, Metal.TOUGH_ALLOY, true, Map.of("tfcm:metal/ferroboron", 55, "tfcm:metal/lithium", 45));
            checkAlloy(helper, Metal.TOUGH_ALLOY, false, Map.of("tfcm:metal/ferroboron", 56, "tfcm:metal/lithium", 44));
            checkAlloy(helper, Metal.ZIRCALOY, true, Map.of("tfcm:metal/zirconium", 85, "tfc:metal/tin", 15));
            checkAlloy(helper, Metal.ZIRCALOY, true, Map.of("tfcm:metal/zirconium", 90, "tfc:metal/tin", 10));
            checkAlloy(helper, Metal.ZIRCALOY, false, Map.of("tfcm:metal/zirconium", 91, "tfc:metal/tin", 9));
            checkAlloy(helper, Metal.HSLA_STEEL, true, Map.of("tfc:metal/wrought_iron", 92, "tfcm:metal/manganese", 8));
            checkAlloy(helper, Metal.HSLA_STEEL, true, Map.of("tfc:metal/wrought_iron", 95, "tfcm:metal/manganese", 5));
            checkAlloy(helper, Metal.HSLA_STEEL, false, Map.of("tfc:metal/wrought_iron", 96, "tfcm:metal/manganese", 4));
            checkAlloy(helper, Metal.HSLA_STEEL, false, Map.of("tfc:metal/wrought_iron", 94, "tfc:metal/steel", 6));
            checkAlloy(helper, Metal.SUPER_ALLOY, true, Map.of("tfcm:metal/tough_alloy", 90, "tfcm:metal/titanium", 110));
            checkAlloy(helper, Metal.SUPER_ALLOY, false, Map.of("tfcm:metal/tough_alloy", 89, "tfcm:metal/titanium", 111));
            checkAlloy(helper, Metal.HASTELLOY, true, Map.of("tfc:metal/nickel", 80, "firmalife:metal/chromium", 40,
                    "tfcm:metal/molybdenum", 20, "tfc:metal/wrought_iron", 10, "tfcm:metal/tungsten", 10));
            checkAlloy(helper, Metal.HASTELLOY, true, Map.of("tfc:metal/nickel", 45, "firmalife:metal/chromium", 30,
                    "tfcm:metal/molybdenum", 10, "tfc:metal/wrought_iron", 7, "tfcm:metal/tungsten", 8));
            checkAlloy(helper, Metal.HASTELLOY, false, Map.of("tfc:metal/nickel", 45, "firmalife:metal/chromium", 31,
                    "tfcm:metal/molybdenum", 10, "tfc:metal/wrought_iron", 7, "tfcm:metal/tungsten", 7));
            require(helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse("tfcm:alloy/hastelloy")).isPresent(),
                    "Hastelloy alloy recipe is missing");
            require(count == alloys.length + 1, "An undefined special-metal alloy recipe was loaded");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void andesiteMeltsAndAlloysAtSpecifiedAmounts(GameTestHelper helper) {
        helper.succeedIf(() -> {
            assertMoltenFluid(helper, TFCMFluids.MOLTEN_ANDESITE.getSource());
            require(FluidHeat.get(TFCMFluids.MOLTEN_ANDESITE.getSource()).specificHeatCapacity() == 0.012f,
                    "Molten andesite heat capacity differs from source");
            HeatingRecipe heating = (HeatingRecipe) recipe(helper, "heating/loose_andesite");
            require(heating.getTemperature() == 1300, "Andesite melting temperature is not 1300 C");
            require(heating.getDisplayOutputFluid().getAmount() == 90, "Loose andesite does not melt to 90 mB");
            AlloyRecipe zinc = (AlloyRecipe) recipe(helper, "alloy/andesite_alloy_zinc");
            AlloyRecipe tin = (AlloyRecipe) recipe(helper, "alloy/andesite_alloy_tin");
            require(zinc.contents().size() == 2 && tin.contents().size() == 2, "Andesite alloy alternatives are incomplete");
            require(zinc.contents().getFirst().min() == 0.89 && zinc.contents().getFirst().max() == 0.91,
                    "Molten andesite range is not 89-91%");
            require(zinc.matches(alloy(90, "tfcm:molten_andesite", 10, "tfc:metal/zinc")),
                    "90 mB andesite and 10 mB zinc do not alloy");
            require(tin.matches(alloy(90, "tfcm:molten_andesite", 10, "tfc:metal/tin")),
                    "90 mB andesite and 10 mB tin do not alloy");
            require(zinc.result() == TFCMFluids.METALS.get(Metal.ANDESITE_ALLOY).source().get(),
                    "Andesite alloy has the wrong result fluid");
            require(HeatCapability.getDefinition(BuiltInRegistries.ITEM.get(ResourceLocation.parse("tfc:rock/loose/andesite"))
                    .getDefaultInstance()) != null, "Loose andesite has no loaded heat data");
        });
    }

    private static Fluid expectedMelt(Metal metal) {
        return metal == Metal.COMPRESSED_IRON
                ? BuiltInRegistries.FLUID.get(ResourceLocation.parse("tfc:metal/wrought_iron"))
                : TFCMFluids.METALS.get(metal).source().get();
    }

    private static void assertMoltenFluid(GameTestHelper helper, FlowingFluid fluid) {
        require(fluid instanceof MoltenFluid && fluid.getFlowing() instanceof MoltenFluid,
                "Source and flowing states must use TFC molten behavior");
        FluidType type = fluid.getFluidType();
        require(type.getLightLevel() == 15 && type.getTemperature() == 1300
                        && type.getDensity() == 3000 && type.getViscosity() == 6000,
                "Molten fluid properties differ from source");
        require(type.getSound(SoundActions.BUCKET_FILL) == SoundEvents.BUCKET_FILL
                        && type.getSound(SoundActions.BUCKET_EMPTY) == SoundEvents.BUCKET_EMPTY_LAVA,
                "Molten bucket sounds differ from source");
        for (var level : helper.getLevel().getServer().getAllLevels()) {
            require(fluid.getTickDelay(level) == Fluids.LAVA.getTickDelay(level),
                    "Molten flow must follow lava timing in " + level.dimension().location());
        }
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        Pig pig = new Pig(EntityType.PIG, helper.getLevel());
        pig.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        require(!type.canDrownIn(pig) && !type.canSwim(pig) && !type.canPushEntity(pig)
                        && !type.canExtinguish(pig) && !type.canHydrate(pig)
                        && !type.canConvertToSource(new FluidStack(fluid, 1000)),
                "Molten fluid has water-like behavior");
        var state = fluid.defaultFluidState().createLegacyBlock();
        require(state.getBlock() instanceof MoltenFluidBlock && state.getLightEmission() == 15,
                "Placed fluid must use the luminous TFC molten block");
        float health = pig.getHealth();
        ((MoltenFluidBlock) state.getBlock()).entityInside(state, helper.getLevel(), pos, pig);
        require(pig.getHealth() < health && pig.isOnFire(), "Molten contact did not damage and ignite an entity");
    }

    private static void assertCasts(CastingRecipe recipe, String moldId, Fluid source, String metal) {
        ItemStack stack = BuiltInRegistries.ITEM.get(ResourceLocation.parse(moldId)).getDefaultInstance();
        IMold mold = IMold.get(stack);
        require(mold != null, "Missing mold capability for " + moldId);
        require(mold.fill(new FluidStack(source, 100), FluidAction.EXECUTE) == 100,
                "Could not fill " + moldId);
        HeatCapability.setTemperature(stack, 0);
        require(recipe.matches(mold), "Casting recipe does not match " + moldId);
        require(recipe.assemble(mold).is(itemValue("metal/ingot/" + metal)), "Casting did not produce a " + metal + " ingot");
    }

    private static void checkAlloy(GameTestHelper helper, Metal metal, boolean expectedMatch, Map<String, Integer> amounts) {
        FluidAlloy mixture = FluidAlloy.empty();
        amounts.forEach((id, amount) -> mixture.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(id)),
                amount), FluidAction.EXECUTE, alloyContainer()));
        AlloyRecipe recipe = (AlloyRecipe) recipe(helper, "alloy/" + metal.id());
        require(recipe.matches(mixture) == expectedMatch && recipe.result() == TFCMFluids.METALS.get(metal).getSource(),
                "Incorrect alloy composition or output for " + metal.id() + " with " + amounts);
    }

    private static FluidAlloy alloy(int firstAmount, String first, int secondAmount, String second) {
        FluidAlloy alloy = FluidAlloy.empty();
        alloy.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(first)), firstAmount), FluidAction.EXECUTE,
                alloyContainer());
        alloy.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(second)), secondAmount), FluidAction.EXECUTE,
                alloyContainer());
        return alloy;
    }

    private static FluidContainerInfo alloyContainer() {
        return new FluidContainerInfo() {
            @Override
            public boolean canContainFluid(Fluid fluid) {
                return true;
            }

            @Override
            public int fluidCapacity() {
                return 1000;
            }
        };
    }

    private static AnvilRecipe.Inventory anvilInput(ItemStack stack, int tier) {
        return new AnvilRecipe.Inventory() {
            @Override
            public ItemStack getItem() {
                return stack;
            }

            @Override
            public int getTier() {
                return tier;
            }

            @Override
            public long getSeed() {
                return 0;
            }

            @Override
            public ItemStack getItem(int slot) {
                return stack;
            }

            @Override
            public int size() {
                return 1;
            }
        };
    }

    private static WeldingRecipe.Inventory weldingInput(ItemStack first, ItemStack second, int tier) {
        return new WeldingRecipe.Inventory() {
            @Override
            public ItemStack getMain() {
                return first;
            }

            @Override
            public ItemStack getSecondary() {
                return second;
            }

            @Override
            public int getTier() {
                return tier;
            }

            @Override
            public ItemStack getItem(int slot) {
                return slot == 0 ? first : second;
            }

            @Override
            public int size() {
                return 2;
            }
        };
    }

    private static void checkTagEntries(String form, Metal metal) {
        String path = "/data/c/tags/item/" + form + "/" + metal.id() + ".json";
        try (var stream = TFCM.class.getResourceAsStream(path)) {
            require(stream != null, "Missing tag file " + path);
            var values = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("values");
            require(values.size() > 0, "Empty tag " + path);
            values.forEach(value -> {
                String id = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
                require(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id)), "Unregistered tag item " + id);
            });
        } catch (IOException error) {
            throw new GameTestAssertException("Cannot read tag " + path);
        }
    }

    private static void checkModelTexture(String form, Metal metal) {
        String path = "/assets/tfcm/models/item/metal/" + form + "/" + metal.id() + ".json";
        try (var stream = TFCM.class.getResourceAsStream(path)) {
            require(stream != null, "Missing model for " + form + " " + metal.id());
            String texture = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("textures").get("layer0").getAsString();
            ResourceLocation id = ResourceLocation.parse(texture);
            require(TFCM.class.getResource("/assets/" + id.getNamespace() + "/textures/" + id.getPath() + ".png") != null,
                    "Missing model texture " + texture);
        } catch (IOException error) {
            throw new GameTestAssertException("Cannot read model " + path);
        }
    }

    private static Recipe<?> recipe(GameTestHelper helper, String path) {
        return helper.getLevel().getServer().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath(TFCM.MOD_ID, path)).orElseThrow().value();
    }

    private static boolean item(String path) {
        return BuiltInRegistries.ITEM.containsKey(ResourceLocation.fromNamespaceAndPath(TFCM.MOD_ID, path));
    }

    private static net.minecraft.world.item.Item itemValue(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(TFCM.MOD_ID, path));
    }

    private static boolean block(String path) {
        return BuiltInRegistries.BLOCK.containsKey(ResourceLocation.fromNamespaceAndPath(TFCM.MOD_ID, path));
    }

    private static boolean fluid(String path) {
        return BuiltInRegistries.FLUID.containsKey(ResourceLocation.fromNamespaceAndPath(TFCM.MOD_ID, path));
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
}
