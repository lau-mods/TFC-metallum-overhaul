package net.claustra01.tfcm.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.imageio.ImageIO;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.common.block.HostOreBlock;
import net.claustra01.tfcm.common.metal.Metal;
import net.claustra01.tfcm.common.metal.MetalForm;
import net.claustra01.tfcm.common.metal.TfcMetal;
import net.claustra01.tfcm.common.material.MaterialPart;
import net.claustra01.tfcm.common.ore.DynamicOreHostPack;
import net.claustra01.tfcm.common.ore.Ore;
import net.claustra01.tfcm.common.processing.ProcessingForm;
import net.claustra01.tfcm.common.processing.ProcessingSeries;
import net.claustra01.tfcm.common.processing.SluiceRecipe;
import net.claustra01.tfcm.common.processing.SluiceRecipeSync;
import net.claustra01.tfcm.common.tool.ToolMetal;
import net.claustra01.tfcm.common.tool.ToolPart;
import net.claustra01.tfcm.common.tool.EquipmentMetal;
import net.claustra01.tfcm.common.tool.area.AreaToolType;
import net.claustra01.tfcm.registry.TFCMItems;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.dries007.tfc.common.recipes.AnvilRecipe;
import net.dries007.tfc.common.recipes.WeldingRecipe;
import net.dries007.tfc.common.component.size.ItemSizeManager;
import net.dries007.tfc.common.component.size.Size;
import net.dries007.tfc.common.component.size.Weight;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TFCM.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TFCMAssetIntegrityGameTests {
    private static final String BATCH = "tfcm_foundation";

    private TFCMAssetIntegrityGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void registeredContentHasModelsTranslationsAndBlockLoot(GameTestHelper helper) {
        JsonObject language = readJson("assets/tfcm/lang/en_us.json");
        var tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(ResourceLocation.parse("tfcm:items"));
        require(tab != null && tab.getIconItem().is(stack("tfcm:metal/gear/copper").getItem()),
                "Creative tab must use Copper Gear with or without AE2");
        checkItems(language);
        checkBlocks(language);
        checkFluids(language);
        checkShield("invar", "texture", "layer0");
        checkShield("titanium", "1", "2");
        checkShield("netherite", "1", "2");
        checkShield("tungsten_steel", "1", "2");
        helper.getLevel().getServer().getResourceManager().listResources("tags", id -> id.getPath().endsWith(".json"))
                .forEach(TFCMAssetIntegrityGameTests::checkTag);
        helper.succeed();
    }

    private static void checkItems(JsonObject language) {
        Set<ResourceLocation> items = new HashSet<>();
        BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(TFCM.MOD_ID)).forEach(id -> {
            require(items.add(id), "Duplicate item " + id);
            checkModel(ResourceLocation.fromNamespaceAndPath(TFCM.MOD_ID, "item/" + id.getPath()));
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item instanceof BlockItem blockItem && blockItem.getBlock() instanceof HostOreBlock) {
                require(!item.getName(item.getDefaultInstance()).getString().equals(item.getDescriptionId()),
                        "Item translation " + id);
            } else {
                require(language.has(item.getDescriptionId()), "Item translation " + id);
            }
        });
    }

    private static void checkBlocks(JsonObject language) {
        BuiltInRegistries.BLOCK.keySet().stream().filter(id -> id.getNamespace().equals(TFCM.MOD_ID)).forEach(id -> {
            String statePath = "assets/tfcm/blockstates/" + id.getPath() + ".json";
            checkBlockstateModels(readJson(statePath));
            Block block = BuiltInRegistries.BLOCK.get(id);
            if (block instanceof HostOreBlock) {
                require(!block.getName().getString().equals(block.getDescriptionId()), "Block translation " + id);
            } else {
                require(language.has(block.getDescriptionId()), "Block translation " + id);
            }
            if (!(block instanceof LiquidBlock)) {
                ResourceLocation loot = block.getLootTable().location();
                if (!loot.equals(ResourceLocation.parse("minecraft:empty")))
                    checkLoot(readJson("data/" + loot.getNamespace() + "/loot_table/" + loot.getPath() + ".json"));
            }
        });
    }

    private static void checkFluids(JsonObject language) {
        BuiltInRegistries.FLUID.keySet().stream().filter(id -> id.getNamespace().equals(TFCM.MOD_ID)).forEach(id -> {
            Fluid fluid = BuiltInRegistries.FLUID.get(id);
            Block block = fluid.defaultFluidState().createLegacyBlock().getBlock();
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(block);
            require(blockId.getNamespace().equals(TFCM.MOD_ID), "Fluid block " + id);
            checkBlockstateModels(readJson("assets/tfcm/blockstates/" + blockId.getPath() + ".json"));
            require(language.has(block.getDescriptionId()), "Fluid block translation " + id);
            String key = fluid.getFluidType().getDescriptionId();
            String source = id.getPath().replace("flowing_", "").replace('/', '.');
            require(key.equals("fluid.tfcm." + source) && language.has(key), "Fluid translation " + id + " -> " + key);
            require(!language.get(key).getAsString().startsWith("Molten "), "Unexpected fluid prefix " + key);
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void metalsOresAndToolsHaveTfcAttributes(GameTestHelper helper) {
        checkMetalShapes();
        checkMoltenFluids();
        checkMaterialsAndProcessing();
        checkEquipment();
        checkAreaTools();
        checkProspectorDrills();
        checkScrapingKnives();
        checkOreTags();
        helper.succeed();
    }

    private static void checkMetalShapes() {
        Set<String> metalShapes = new HashSet<>();
        for (Metal metal : Metal.values()) for (MetalForm form : MetalForm.values()) {
            require(metalShapes.add(form.item(metal)), "Duplicate metal shape " + form.item(metal));
            ItemStack stack = BuiltInRegistries.ITEM.get(ResourceLocation.parse(form.item(metal))).getDefaultInstance();
            require(!stack.isEmpty(), "Metal form " + form.item(metal));
            require(HeatCapability.getDefinition(stack) != null, "Metal heat " + form.item(metal));
            require(ItemSizeManager.getDefinition(stack) != null, "Metal size " + form.item(metal));
            if (form.isItem()) {
                TagKey<Item> tag = TagKey.create(Registries.ITEM,
                        ResourceLocation.parse("c:" + form.tag() + "/" + metal.id()));
                require(stack.is(tag), "Metal form tag " + form.item(metal));
            }
        }
        for (TfcMetal metal : TfcMetal.values()) for (MetalForm form : MetalForm.values()) {
            if (!form.isAddedForm()) continue;
            require(metalShapes.add(metal.item(form)), "Duplicate metal shape " + metal.item(form));
            ItemStack stack = BuiltInRegistries.ITEM.get(ResourceLocation.parse(metal.item(form))).getDefaultInstance();
            require(!stack.isEmpty(), "TFC metal form " + metal.item(form));
            require(HeatCapability.getDefinition(stack) != null, "TFC metal heat " + metal.item(form));
            require(ItemSizeManager.getDefinition(stack) != null, "TFC metal size " + metal.item(form));
            require(stack.is(TagKey.create(Registries.ITEM, ResourceLocation.parse("c:" + form.tag() + "/" + metal.id())))
                    && stack.is(TagKey.create(Registries.ITEM, ResourceLocation.parse("c:" + form.tag()))),
                    "TFC metal form tag " + metal.item(form));
        }
    }

    private static void checkMoltenFluids() {
        for (Metal metal : Metal.values()) {
            ResourceLocation still = ResourceLocation.parse("tfcm:metal/" + metal.id());
            ResourceLocation flowing = ResourceLocation.parse("tfcm:metal/flowing_" + metal.id());
            TagKey<Fluid> molten = TagKey.create(Registries.FLUID,
                    ResourceLocation.parse("c:molten_" + metal.id()));
            require(BuiltInRegistries.FLUID.get(still).is(molten)
                    && BuiltInRegistries.FLUID.get(flowing).is(molten), "Molten fluid tag " + metal.id());
            require(resourceExists("data/tfcm/tfc/fluid_heat/" + metal.id() + ".json"),
                    "Molten fluid heat " + metal.id());
        }
    }

    private static void checkMaterialsAndProcessing() {
        for (MaterialPart part : MaterialPart.values()) {
            ResourceLocation id = ResourceLocation.parse("tfcm:" + part.id());
            require(ItemSizeManager.getDefinition(BuiltInRegistries.ITEM.get(id).getDefaultInstance()) != null,
                    "Material size " + id);
        }
        for (Ore ore : Ore.values()) {
            ResourceLocation id = ResourceLocation.parse("tfcm:ore/small_" + ore.id());
            if (BuiltInRegistries.ITEM.containsKey(id))
                require(HeatCapability.getDefinition(BuiltInRegistries.ITEM.get(id).getDefaultInstance()) != null,
                        "Small ore heat " + id);
        }
        for (ProcessingSeries series : ProcessingSeries.values()) for (ProcessingForm form : ProcessingForm.values()) {
            if (form != ProcessingForm.POWDER && form != ProcessingForm.PELLET) continue;
            ResourceLocation id = ResourceLocation.parse("tfcm:ore_processing/" + form.id() + "/" + series.id());
            if (BuiltInRegistries.ITEM.containsKey(id) && series.recoveryFluid() != null)
                require(HeatCapability.getDefinition(BuiltInRegistries.ITEM.get(id).getDefaultInstance()) != null,
                        "Processing heat " + id);
        }
    }

    private static void checkEquipment() {
        TagKey<Item> rack = TagKey.create(Registries.ITEM, ResourceLocation.parse("tfc:usable_on_tool_rack"));
        for (ToolMetal metal : ToolMetal.values()) for (ToolPart part : ToolPart.values()) {
            ItemStack stack = TFCMItems.METAL_ITEMS.get(metal).get(part).toStack();
            require(HeatCapability.getDefinition(stack) != null, "Tool heat " + part.id());
            require(ItemSizeManager.getDefinition(stack) != null, "Tool size " + part.id());
            if (part.isFinishedTool()) require(stack.is(rack), "Tool rack " + part.id());
        }
    }

    private static void checkAreaTools() {
        TagKey<Item> rack = TagKey.create(Registries.ITEM, ResourceLocation.parse("tfc:usable_on_tool_rack"));
        TagKey<Item> tools = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:tools/mining_hammer"));
        TagKey<Item> mining = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:tools/mining_tool"));
        for (EquipmentMetal metal : EquipmentMetal.values()) for (AreaToolType type : AreaToolType.values()) {
            ItemStack stack = TFCMItems.AREA_TOOLS.get(metal).get(type).toStack();
            ItemStack head = TFCMItems.AREA_TOOL_HEADS.get(metal).get(type).toStack();
            ItemStack ingot = BuiltInRegistries.ITEM.get(ResourceLocation.parse(metal.namespace()
                    + ":metal/ingot/" + metal.id())).getDefaultInstance();
            require(stack.is(rack), "Area tool rack " + type.id());
            if (type == AreaToolType.MINING_HAMMER) require(stack.is(tools), "Mining tool category");
            if (type == AreaToolType.EXCAVATOR) require(stack.is(ItemTags.SHOVELS), "Excavator category");
            else require(stack.is(ItemTags.PICKAXES) && stack.is(mining), "Hammer category " + type.id());
            require(HeatCapability.getDefinition(stack) != null && HeatCapability.getDefinition(head) != null,
                    "Area tool heat " + type.id());
            require(ItemSizeManager.getDefinition(stack) != null && ItemSizeManager.getDefinition(head) != null,
                    "Area tool size " + type.id());
            require(ItemSizeManager.getDefinition(stack).size() == Size.VERY_LARGE
                    && ItemSizeManager.getDefinition(stack).weight() == Weight.VERY_HEAVY
                    && ItemSizeManager.getDefinition(head).size() == Size.LARGE
                    && ItemSizeManager.getDefinition(head).weight() == Weight.MEDIUM,
                    "Area tool storage " + type.id());
            require(metal.repairIngredient().test(ingot), "Area tool repair " + type.id());
            HeatCapability.setTemperature(stack, metal.forgingTemperature());
            require(Math.abs(HeatCapability.getTemperature(stack) - metal.forgingTemperature()) < 0.01f,
                    "Area tool heating " + type.id());
        }
    }

    private static void checkProspectorDrills() {
        TagKey<Item> rack = TagKey.create(Registries.ITEM, ResourceLocation.parse("tfc:usable_on_tool_rack"));
        TagKey<Item> drillTag = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:tools/prospector_drill"));
        TagKey<Item> toolsTag = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:tools"));
        TagKey<Item> unfiredMolds = TagKey.create(Registries.ITEM, ResourceLocation.parse("tfc:unfired_molds"));
        TagKey<Item> firedMolds = TagKey.create(Registries.ITEM, ResourceLocation.parse("tfc:fired_molds"));
        ItemStack unfiredMold = TFCMItems.UNFIRED_PROSPECTOR_DRILL_HEAD_MOLD.toStack();
        ItemStack firedMold = TFCMItems.PROSPECTOR_DRILL_HEAD_MOLD.toStack();
        require(unfiredMold.is(unfiredMolds) && firedMold.is(firedMolds), "Drill mold tags missing");
        require(ItemSizeManager.getDefinition(unfiredMold).size() == Size.SMALL
                && ItemSizeManager.getDefinition(unfiredMold).weight() == Weight.LIGHT
                && ItemSizeManager.getDefinition(firedMold).size() == Size.SMALL
                && ItemSizeManager.getDefinition(firedMold).weight() == Weight.LIGHT,
                "Drill mold storage size/weight");
        for (EquipmentMetal metal : EquipmentMetal.values()) {
            ItemStack stack = TFCMItems.PROSPECTOR_DRILLS.get(metal).toStack();
            ItemStack head = TFCMItems.PROSPECTOR_DRILL_HEADS.get(metal).toStack();
            TagKey<Item> metalTools = TagKey.create(Registries.ITEM, ResourceLocation.parse("tfc:tools/" + metal.id()));
            require(stack.is(rack) && stack.is(drillTag) && stack.is(toolsTag) && stack.is(metalTools),
                    "Prospector drill tags " + metal.id());
            require(HeatCapability.getDefinition(stack) != null && HeatCapability.getDefinition(head) != null,
                    "Prospector drill heat " + metal.id());
            require(ItemSizeManager.getDefinition(stack).size() == Size.LARGE
                    && ItemSizeManager.getDefinition(stack).weight() == Weight.HEAVY
                    && ItemSizeManager.getDefinition(head).size() == Size.LARGE
                    && ItemSizeManager.getDefinition(head).weight() == Weight.MEDIUM,
                    "Prospector drill storage " + metal.id());
            HeatCapability.setTemperature(stack, metal.forgingTemperature());
            require(Math.abs(HeatCapability.getTemperature(stack) - metal.forgingTemperature()) < 0.01f,
                    "Prospector drill heating " + metal.id());
        }
    }

    private static void checkScrapingKnives() {
        TagKey<Item> rack = TagKey.create(Registries.ITEM, ResourceLocation.parse("tfc:usable_on_tool_rack"));
        TagKey<Item> scrapingTag = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:tools/scraping_knife"));
        TagKey<Item> toolsTag = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:tools"));
        TagKey<Item> sharpTools = TagKey.create(Registries.ITEM, ResourceLocation.parse("tfc:sharp_tools"));
        for (EquipmentMetal metal : EquipmentMetal.values()) {
            ItemStack stack = TFCMItems.SCRAPING_KNIVES.get(metal).toStack();
            ItemStack blade = TFCMItems.SCRAPING_KNIFE_BLADES.get(metal).toStack();
            TagKey<Item> metalTools = TagKey.create(Registries.ITEM, ResourceLocation.parse("tfc:tools/" + metal.id()));
            require(stack.is(rack) && stack.is(scrapingTag) && stack.is(toolsTag)
                    && stack.is(sharpTools) && stack.is(metalTools),
                    "Scraping knife tags " + metal.id());
            require(HeatCapability.getDefinition(stack) != null && HeatCapability.getDefinition(blade) != null,
                    "Scraping knife heat " + metal.id());
            require(ItemSizeManager.getDefinition(stack).size() == Size.LARGE
                    && ItemSizeManager.getDefinition(stack).weight() == Weight.MEDIUM
                    && ItemSizeManager.getDefinition(blade).size() == Size.LARGE
                    && ItemSizeManager.getDefinition(blade).weight() == Weight.MEDIUM,
                    "Scraping knife storage " + metal.id());
            HeatCapability.setTemperature(stack, metal.forgingTemperature());
            require(Math.abs(HeatCapability.getTemperature(stack) - metal.forgingTemperature()) < 0.01f,
                    "Scraping knife heating " + metal.id());
        }
    }

    private static void checkOreTags() {
        TagKey<Block> ores = TagKey.create(Registries.BLOCK,
                ResourceLocation.parse("c:ores"));
        BuiltInRegistries.BLOCK.keySet().stream()
                .filter(id -> id.getNamespace().equals(TFCM.MOD_ID) && id.getPath().startsWith("ore/")
                        && !id.getPath().startsWith("ore/small_"))
                .forEach(id -> {
                    var block = BuiltInRegistries.BLOCK.get(id);
                    require(block.defaultBlockState().is(ores), "Ore tag " + id);
                    require(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "Ore pickaxe " + id);
                });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void metalSpritesHaveExpectedShapes(GameTestHelper helper) {
        checkHash("assets/tfcm/textures/item/metal/mining_hammer/copper.png", "7b40b4374cdeab65a9881964604c5cc333437abfe89a5e3f71b188743f7de313");
        for (Metal metal : Metal.values()) {
            try (var nuggetStream = TFCMAssetIntegrityGameTests.class.getResourceAsStream(
                    "/assets/tfcm/textures/item/metal/nugget/" + metal.id() + ".png");
                 var dustStream = TFCMAssetIntegrityGameTests.class.getResourceAsStream(
                    "/assets/tfcm/textures/item/metal/dust/" + metal.id() + ".png")) {
                var nugget = ImageIO.read(nuggetStream);
                var dust = ImageIO.read(dustStream);
                int height = metal == Metal.NEUTRONIUM ? 64 : 16;
                require(nugget != null && dust != null && nugget.getWidth() == 16 && nugget.getHeight() == height
                        && dust.getWidth() == 16 && dust.getHeight() == height,
                        "Metal sprite dimensions " + metal.id());
                boolean different = false;
                boolean transparent = false;
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    different |= nugget.getRGB(x, y) != dust.getRGB(x, y);
                    transparent |= (nugget.getRGB(x, y) >>> 24) == 0 && (dust.getRGB(x, y) >>> 24) == 0;
                }
                require(different && transparent, "Distinct transparent metal shapes " + metal.id());
                if (metal == Metal.NEUTRONIUM) {
                    for (String form : List.of("nugget", "dust")) {
                        JsonObject animation = readJson("assets/tfcm/textures/item/metal/" + form
                                + "/neutronium.png.mcmeta").getAsJsonObject("animation");
                        require(animation.get("frametime").getAsInt() == 2, "Neutronium animation timing " + form);
                    }
                }
            } catch (IOException exception) {
                throw new GameTestAssertException("Cannot read metal shapes " + metal.id());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void restoredRecipesAndForgingBonusLoad(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (Metal metal : Metal.values()) {
                for (String suffix : new String[] {"", "_slab", "_stairs"}) {
                    requireRecipe(helper, "tfcm", "crafting/metal/block/" + metal.id() + suffix);
                }
            }
            for (ToolMetal metal : ToolMetal.values()) {
                String id = metal.getSerializedName();
                requireRecipe(helper, "tfcm", "crafting/metal/fishing_rod/" + id);
                require(((AnvilRecipe) requireRecipe(helper, "tfcm", "anvil/metal/sword_blade/" + id))
                        .shouldApplyForgingBonus(), "Forging bonus is not applied to the " + id + " Sword Blade");
            }
            require(((AnvilRecipe) requireRecipe(helper, "tfcm", "anvil/metal/mining_hammer_head/copper"))
                    .shouldApplyForgingBonus(), "Forging bonus is not applied to the Mining Hammer Head");
            for (String id : new String[] {"high_carbon_tungsten_steel", "netherite"}) {
                require(requireRecipe(helper, "tfcm", "welding/metal/ingot/" + id) instanceof WeldingRecipe,
                        "Ingot welding recipe " + id);
            }
            require(HeatCapability.getDefinition(stack("minecraft:netherite_scrap")) != null,
                    "Netherite Scrap cannot reach welding temperature");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void tfcToolsAssembleFromParts(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (TfcMetal metal : TfcMetal.values()) {
                if (!metal.hasTools()) continue;
                requireRecipe(helper, "tfc", "crafting/metal/sword/" + metal.id());
                requireRecipe(helper, "tfcm", "crafting/metal/shears/" + metal.id());
                for (String part : new String[] {"crossguard", "pommel"}) {
                    ItemStack stack = stack("tfcm:metal/" + part + "/" + metal.id());
                    require(!stack.isEmpty() && HeatCapability.getDefinition(stack) != null
                            && ItemSizeManager.getDefinition(stack) != null
                            && stack.is(tag("tfc:metal_item/" + metal.id())), "TFC sword part " + part + " " + metal.id());
                }
                requireRecipe(helper, "tfcm", "anvil/metal/crossguard/" + metal.id());
                requireRecipe(helper, "tfcm", "welding/metal/pommel/" + metal.id());
                requireRecipe(helper, "tfcm", "heating/metal/crossguard/" + metal.id());
                requireRecipe(helper, "tfcm", "heating/metal/pommel/" + metal.id());
            }
            for (String id : new String[] {"minecraft:bow", "minecraft:crossbow", "minecraft:arrow", "tfc:crafting/arrow"}) {
                require(helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).isEmpty(),
                        "The part-less recipe is still active: " + id);
            }
            requireRecipe(helper, "tfcm", "crafting/material/arrow_obsidian");
            for (String item : new String[] {"tfcm:plant_string", "tfcm:bamboo_string", "tfcm:leather_string"}) {
                requireTags(item, "c:strings");
            }
            require(!stack("tfcm:leather_strap").is(tag("c:strings")), "Leather Strap must not count as string");
            for (String sand : new String[] {"black", "brown", "green", "pink", "red", "white", "yellow"}) {
                requireRecipe(helper, "tfcm", "crafting/ore_processing/sand/" + sand);
                requireRecipe(helper, "tfcm", "crafting/ore_processing/uncompress_sand/" + sand);
            }
            for (String quern : new String[] {"powder/hematite_rich", "powder/native_copper_small", "powder/sulfur",
                    "powder/graphite", "redstone"}) {
                require(helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("tfc", "quern/" + quern))
                        .isEmpty(), "Quern still bypasses washing: " + quern);
            }
            requireRecipe(helper, "tfc", "quern/powder/amethyst");
            require(!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("tfcm:ore_processing/powder/hematite")),
                    "TFC already has this Powder");
            for (String rare : new String[] {"mining_hammer/titanium", "quarry_hammer_head/tungsten_steel", "excavator/netherite"}) {
                require(stack("tfcm:metal/" + rare).getRarity() != Rarity.COMMON, "Metal rarity is missing: " + rare);
            }
            CraftingRecipe pickaxe = (CraftingRecipe) requireRecipe(helper, "tfc", "crafting/metal/pickaxe/copper");
            ItemStack head = stack("tfc:metal/pickaxe_head/copper");
            ItemStack handle = stack("minecraft:stick");
            ItemStack string = stack("tfcm:plant_string");
            require(pickaxe.matches(CraftingInput.of(2, 2, List.of(string, head, handle, string)), helper.getLevel()),
                    "Copper Pickaxe does not take the string assembly");
            require(!pickaxe.matches(CraftingInput.of(1, 2, List.of(head, handle)), helper.getLevel()),
                    "TFC's Head and Stick recipe is still active");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void firmaLifeFormsFollowTheMod(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (TfcMetal metal : new TfcMetal[] {TfcMetal.CHROMIUM, TfcMetal.STAINLESS_STEEL}) {
                for (MetalForm form : MetalForm.values()) {
                    if (!form.isAddedForm()) continue;
                    String item = metal.item(form);
                    require(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(item)),
                            "FirmaLife form registration " + item);
                    String path = switch (form) {
                        case DUST -> "quern/metal/dust/" + metal.id();
                        default -> "anvil/metal/" + form.id + "/" + metal.id();
                    };
                    require(helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("tfcm", path))
                            .isPresent(), "FirmaLife form recipe " + path);
                }
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void restoredTagsContainTheirItems(GameTestHelper helper) {
        helper.succeedIf(() -> {
            requireTags("tfcm:metal/tuyere/invar", "tfc:blast_furnace_tuyeres", "tfc:tools/invar");
            requireTags("tfcm:metal/hammer/invar", "tfc:trip_hammers");
            requireTags("tfcm:metal/fishing_rod/invar", "tfc:holds_large_fishing_bait");
            requireTags("tfcm:metal/anvil/invar", "tfc:anvils");
            requireTags("tfcm:metal/crossguard/invar", "tfc:metal_item/invar");
            requireTags("tfcm:metal/sheet/invar", "tfc:sheets");
            requireTags("tfcm:metal/double_sheet/invar", "tfc:double_sheets");
            requireTags("tfcm:metal/double_ingot/invar", "tfc:double_ingots");
            requireTags("tfcm:ore/normal_galena", "tfc:metal_ores", "tfc:ore_pieces", "c:ores", "c:ores/galena",
                    "c:ores/lead/normal");
            for (String ore : List.of("desh", "ostrum", "calorite")) {
                requireTags("tfcm:ore/small_" + ore, "tfc:small_ore_pieces");
                for (String grade : List.of("poor", "normal", "rich")) {
                    requireTags("tfcm:ore/" + grade + "_" + ore, "tfc:metal_ores", "tfc:ore_pieces",
                            "c:ores", "c:ores/" + ore, "c:ores/" + ore + "/" + grade);
                }
            }
            requireTags("tfcm:ore/quartz", "tfc:ore_pieces", "c:ores/quartz");
            requireTags("tfcm:ore/small_galena", "tfc:small_ore_pieces");
            for (ProcessingForm form : ProcessingForm.values()) {
                requireTags("tfcm:ore_processing/" + form.id() + "/galena", "c:metal/" + form.id(),
                        "c:metal/" + form.id() + "/galena");
            }
            requireTags("tfcm:ore_processing/powder/galena", "c:ores/clean_dusts");
            requireTags("tfcm:ore_processing/powder/cryolite", "c:metal/powder/cryolite", "c:ores/clean_dusts");
            requireTags("tfcm:metal/mining_hammer/steel", "tfc:deals_crushing_damage", "c:tools", "tfc:tools/steel");
            requireTags("tfcm:metal/quarry_hammer/invar", "tfc:deals_crushing_damage", "c:tools", "tfc:tools/invar");
            requireTags("tfcm:metal/excavator/steel", "tfc:deals_crushing_damage", "c:tools");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void distinctItemsHaveDistinctSprites(GameTestHelper helper) {
        helper.succeedIf(() -> {
            String items = "assets/tfcm/textures/item/";
            for (Metal metal : Metal.values()) {
                require(metal.color() >>> 24 == 0xFF, "Molten " + metal.id() + " tint is not opaque");
                requireDifferent(items + "metal/plate/" + metal.id() + ".png", items + "metal/sheet/" + metal.id() + ".png");
            }
            require(readJson("assets/tfcm/models/item/ore_processing/pellet/borax.json")
                    .getAsJsonObject("textures").get("layer0").getAsString()
                    .equals("tfcm:item/ore_processing/pellet/borax"), "Model of Borax pellet");
            for (String series : new String[] {"cinnabar", "cryolite", "graphite", "sulfur"}) {
                require(!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(
                        "tfcm:ore_processing/pellet/" + series)), "No melting recipe, no pellet: " + series);
            }
            require(readJson("assets/tfcm/models/item/leather_string.json").getAsJsonObject("textures")
                    .get("layer0").getAsString().equals("tfcm:item/leather_string"), "Leather String sprite");
            requireDifferent(items + "leather_string.png", items + "leather_strap.png");
            for (Ore ore : Ore.values()) {
                if (ore.graded()) require(readJson("assets/tfcm/models/item/ore/small_" + ore.id() + ".json")
                        .getAsJsonObject("textures").get("layer0").getAsString()
                        .equals("tfcm:item/ore/small_" + ore.id()), "Small ore item model " + ore.id());
            }
            Set<Integer> metalPowder = opaquePixels("assets/tfc/textures/item/powder/native_copper.png");
            Set<Integer> mineralPowder = opaquePixels("assets/tfc/textures/item/powder/graphite.png");
            for (ProcessingSeries series : ProcessingSeries.values()) {
                if (!series.powderItem().startsWith("tfcm:")) continue;
                String path = items + "ore_processing/powder/" + series.id() + ".png";
                require(opaquePixels(path).equals(series.nonMetal() ? mineralPowder : metalPowder),
                        "Wrong TFC powder outline: " + series.id());
            }
            require(!opaquePixels(items + "metal/dust/invar.png").equals(metalPowder),
                    "Metal Dust shares an outline with Ore Powder");
            for (String gem : new String[] {"quartz", "rose_quartz", "fluorite", "apatite", "certus_quartz"}) {
                require(opaquePixels(items + "powder/" + gem + ".png").equals(mineralPowder),
                        "Gem powder does not use TFC powder outline: tfcm:" + gem);
            }
            for (String gem : new String[] {"amethyst", "diamond", "emerald", "lapis_lazuli", "opal", "pyrite",
                    "ruby", "sapphire", "topaz"}) {
                require(tfcmOpaquePixels("assets/tfc/textures/item/powder/" + gem + ".png").equals(mineralPowder),
                        "Gem powder override does not use TFC powder outline: tfc:" + gem);
            }
            for (String model : new String[] {"pan/empty", "pan/gravel/andesite_full", "pan/gravel/andesite_half",
                    "pan/sand/black_full", "pan/rocky_chunks/galena_full", "pan/dirty_dust/galena_half"}) {
                checkModel(ResourceLocation.fromNamespaceAndPath("tfcm", "item/" + model));
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void sluiceRecipesReachClientsWithLootChances(GameTestHelper helper) {
        helper.succeedIf(() -> {
            List<SluiceRecipe> recipes = SluiceRecipe.build(helper.getLevel().getServer());
            SluiceRecipe rocky = recipes.stream().filter(recipe -> recipe.input().test(
                    stack("tfcm:ore_processing/rocky_chunks/galena"))).findFirst().orElseThrow(
                    () -> new GameTestAssertException("Rocky Chunk Sluice recipe is missing"));
            require(rocky.outputs().size() == 4
                    && rocky.outputs().getFirst().stack().is(stack("tfcm:ore_processing/chunks/galena").getItem())
                    && rocky.outputs().getFirst().chance() == 1
                    && rocky.outputs().get(1).chance() == .3f && rocky.outputs().get(2).chance() == .15f
                    && rocky.outputs().get(3).chance() == .0002f, "Rocky Chunk chances: " + rocky.outputs());
            require(recipes.stream().anyMatch(recipe -> recipe.input().test(stack("tfc:deposit/cassiterite/andesite"))),
                    "TFC's Deposits must be listed too");
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
                    helper.getLevel().registryAccess());
            SluiceRecipeSync.Payload.STREAM_CODEC.encode(buffer, new SluiceRecipeSync.Payload(recipes));
            List<SluiceRecipe> decoded = SluiceRecipeSync.Payload.STREAM_CODEC.decode(buffer).recipes();
            require(decoded.size() == recipes.size() && decoded.stream().anyMatch(recipe -> recipe.input().test(
                    stack("tfcm:ore_processing/rocky_chunks/galena")) && recipe.outputs().get(3).chance() == .0002f),
                    "Sluice recipes did not survive the network codec");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void oreNamesFollowTfcAndJapaneseIsTranslated(GameTestHelper helper) {
        helper.succeedIf(() -> {
            JsonObject english = readJson("assets/tfcm/lang/en_us.json");
            JsonObject japanese = readJson("assets/tfcm/lang/ja_jp.json");
            for (String key : english.keySet()) {
                String name = english.get(key).getAsString();
                if (key.startsWith("block.tfcm.metal.block.")) require(name.contains(" Plated "), "Metal block name " + name);
                require(japanese.has(key), "Japanese key " + key);
                String translated = japanese.get(key).getAsString();
                require(key.equals("itemGroup.tfcm") || !translated.replace("HSLA", "").replace("%s", "").matches(".*[A-Za-z].*"),
                        "Untranslated Japanese name " + key + ": " + translated);
                if (!key.startsWith("block.tfcm.ore.")) continue;
                require(!name.contains(" in "), "Mechanical ore name " + key + ": " + name);
                if (!key.endsWith(".prospected")) continue;
                require(!name.matches("(Poor|Normal|Rich) .*"), "Prospected name has a grade " + key);
                String host = key.substring(0, key.length() - ".prospected".length());
                // TFC deliberately reports Pyrite to the Prospector's Pick as Native Gold
                if (host.startsWith("block.tfcm.ore.pyrite.")) {
                    require(name.equals("Native Gold?"), "Pyrite is not prospected as TFC does " + key);
                    continue;
                }
                String full = english.get(host).getAsString();
                require(full.endsWith(name) && !full.equals(name), "Prospected name is not the ore name " + key);
            }
            try (var enStream = DynamicOreHostPack.openResource("assets/tfcm/lang/en_us.json");
                 var jaStream = DynamicOreHostPack.openResource("assets/tfcm/lang/ja_jp.json")) {
                require(enStream != null && jaStream != null, "Dynamic host ore lang files missing");
                JsonObject dynEn = JsonParser.parseReader(new InputStreamReader(enStream, StandardCharsets.UTF_8))
                        .getAsJsonObject();
                JsonObject dynJa = JsonParser.parseReader(new InputStreamReader(jaStream, StandardCharsets.UTF_8))
                        .getAsJsonObject();
                BuiltInRegistries.BLOCK.stream().filter(HostOreBlock.class::isInstance).forEach(block -> {
                    require(!block.getName().getString().equals(block.getDescriptionId()),
                            "Host ore missing name " + BuiltInRegistries.BLOCK.getKey(block));
                    String prospectedKey = block.getDescriptionId() + ".prospected";
                    require(dynEn.has(prospectedKey) && dynJa.has(prospectedKey),
                            "Host ore missing prospected translation " + prospectedKey);
                    require(!dynJa.get(prospectedKey).getAsString().matches(".*[A-Za-z].*"),
                            "Untranslated Japanese host prospected name " + prospectedKey);
                });
            } catch (IOException exception) {
                throw new GameTestAssertException("Cannot read dynamic host ore lang");
            }
        });
    }

    private static Recipe<?> requireRecipe(GameTestHelper helper, String namespace, String path) {
        return helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(namespace, path))
                .orElseThrow(() -> new GameTestAssertException("Missing recipe " + namespace + ":" + path)).value();
    }

    private static ItemStack stack(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)).getDefaultInstance();
    }

    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
    }

    private static void requireTags(String item, String... tags) {
        for (String tag : tags) require(stack(item).is(tag(tag)), item + " is missing from " + tag);
    }

    private static Set<Integer> opaquePixels(String path) {
        try (var stream = TFCMAssetIntegrityGameTests.class.getClassLoader().getResourceAsStream(path)) {
            require(stream != null, "Sprite " + path);
            return opaquePixels(stream);
        } catch (IOException exception) {
            throw new GameTestAssertException("Cannot read " + path);
        }
    }

    private static Set<Integer> tfcmOpaquePixels(String path) {
        Path packed = ModList.get().getModFileById(TFCM.MOD_ID).getFile().findResource(path.split("/"));
        require(Files.isRegularFile(packed), "TFCM resource " + path);
        try (var stream = Files.newInputStream(packed)) {
            return opaquePixels(stream);
        } catch (IOException exception) {
            throw new GameTestAssertException("Cannot read " + path);
        }
    }

    private static Set<Integer> opaquePixels(InputStream stream) throws IOException {
        var image = ImageIO.read(stream);
        Set<Integer> pixels = new HashSet<>();
        for (int y = 0; y < image.getWidth(); y++) for (int x = 0; x < image.getWidth(); x++)
            if (image.getRGB(x, y) >>> 24 != 0) pixels.add(y * image.getWidth() + x);
        return pixels;
    }

    private static void requireDifferent(String first, String second) {
        var loader = TFCMAssetIntegrityGameTests.class.getClassLoader();
        try (var a = loader.getResourceAsStream(first); var b = loader.getResourceAsStream(second)) {
            require(a != null && b != null, "Sprite " + first + " or " + second);
            require(!java.util.Arrays.equals(a.readAllBytes(), b.readAllBytes()), first + " repeats " + second);
        } catch (IOException exception) {
            throw new GameTestAssertException("Cannot compare " + first);
        }
    }

    private static void checkHash(String path, String expected) {
        try (var stream = TFCMAssetIntegrityGameTests.class.getClassLoader().getResourceAsStream(path)) {
            require(stream != null && HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(stream.readAllBytes())).equals(expected), "Changed source sprite " + path);
        } catch (java.security.NoSuchAlgorithmException | IOException exception) {
            throw new GameTestAssertException("Cannot verify sprite " + path);
        }
    }

    private static JsonObject readJson(String path) {
        try (var stream = openResource(path)) {
            require(stream != null, "Resource " + path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException exception) {
            throw new GameTestAssertException("Cannot read " + path);
        }
    }

    private static void checkBlockstateModels(JsonElement element) {
        if (element.isJsonObject()) {
            for (var entry : element.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals("model")) {
                    ResourceLocation model = ResourceLocation.parse(entry.getValue().getAsString());
                    if (model.getNamespace().equals(TFCM.MOD_ID)) checkModel(model);
                }
                else checkBlockstateModels(entry.getValue());
            }
        } else if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(TFCMAssetIntegrityGameTests::checkBlockstateModels);
        }
    }

    private static void checkLoot(JsonElement element) {
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            if (object.has("type") && object.get("type").getAsString().equals("minecraft:item") && object.has("name")) {
                ResourceLocation item = ResourceLocation.parse(object.get("name").getAsString());
                require(BuiltInRegistries.ITEM.containsKey(item), "Loot item " + item);
            }
            object.entrySet().forEach(entry -> checkLoot(entry.getValue()));
        } else if (element.isJsonArray()) element.getAsJsonArray().forEach(TFCMAssetIntegrityGameTests::checkLoot);
    }

    private static void checkShield(String metal, String first, String second) {
        JsonObject model = readJson("assets/tfcm/models/item/metal/shield/" + metal + ".json");
        JsonObject textures = model.getAsJsonObject("textures");
        require(textures.has(first) && textures.has(second), "Shield texture keys " + metal);
        for (var entry : textures.entrySet()) {
            ResourceLocation texture = ResourceLocation.parse(entry.getValue().getAsString());
            require(resourceExists("assets/" + texture.getNamespace() + "/textures/" + texture.getPath() + ".png"),
                    "Shield texture " + texture);
        }
    }

    private static void checkTag(ResourceLocation file, Resource resource) {
        String path = file.getPath();
        if (!path.startsWith("tags/item/") && !path.startsWith("tags/block/") && !path.startsWith("tags/fluid/")) return;
        try (var reader = resource.openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            if (!json.has("values")) return;
            for (JsonElement value : json.getAsJsonArray("values")) {
                String name = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
                if (name.startsWith("#")) continue;
                ResourceLocation id = ResourceLocation.parse(name);
                if (!id.getNamespace().equals(TFCM.MOD_ID)) continue;
                boolean exists = path.startsWith("tags/item/") ? BuiltInRegistries.ITEM.containsKey(id)
                        : path.startsWith("tags/block/") ? BuiltInRegistries.BLOCK.containsKey(id)
                        : BuiltInRegistries.FLUID.containsKey(id);
                boolean required = !value.isJsonObject() || !value.getAsJsonObject().has("required")
                        || value.getAsJsonObject().get("required").getAsBoolean();
                require(exists || !required, "Tag " + file + " references " + id);
            }
        } catch (IOException exception) {
            throw new GameTestAssertException("Cannot read tag " + file);
        }
    }

    private static void checkModel(ResourceLocation id) {
        checkModelReferences(readJson("assets/" + id.getNamespace() + "/models/" + id.getPath() + ".json"), new HashSet<>());
    }

    private static void checkModelReferences(JsonElement element, Set<ResourceLocation> visited) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(value -> checkModelReferences(value, visited));
        } else if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            for (var entry : object.entrySet()) {
                if ((entry.getKey().equals("parent") || entry.getKey().equals("model")) && entry.getValue().isJsonPrimitive()) {
                    ResourceLocation model = ResourceLocation.parse(entry.getValue().getAsString());
                    if (model.getPath().startsWith("builtin/") || !visited.add(model)) continue;
                    String path = "assets/" + model.getNamespace() + "/models/" + model.getPath() + ".json";
                    require(resourceExists(path), "Model dependency " + model);
                    if (model.getNamespace().equals(TFCM.MOD_ID)) checkModelReferences(readJson(path), visited);
                } else if (entry.getKey().equals("textures")) {
                    for (var texture : entry.getValue().getAsJsonObject().entrySet()) {
                        String name = texture.getValue().getAsString();
                        if (name.startsWith("#")) continue;
                        ResourceLocation id = ResourceLocation.parse(name);
                        require(!id.getPath().startsWith("port/"), "Noncanonical texture " + id);
                        require(resourceExists("assets/" + id.getNamespace() + "/textures/" + id.getPath() + ".png"),
                                "Texture " + id);
                    }
                } else checkModelReferences(entry.getValue(), visited);
            }
        }
    }

    private static boolean resourceExists(String path) {
        try (var stream = openResource(path)) {
            return stream != null;
        } catch (IOException exception) {
            return false;
        }
    }

    private static java.io.InputStream openResource(String path) {
        var stream = TFCMAssetIntegrityGameTests.class.getClassLoader().getResourceAsStream(path);
        return stream != null ? stream : DynamicOreHostPack.openResource(path);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
