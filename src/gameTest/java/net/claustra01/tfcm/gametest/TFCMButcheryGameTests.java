package net.claustra01.tfcm.gametest;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.claustra01.tfcm.common.tool.ToolMetal;
import net.claustra01.tfcm.common.tool.butchery.ButcheryMetal;
import net.claustra01.tfcm.common.tool.butchery.ButcheryToolType;
import net.dries007.tfc.common.component.forge.ForgeRule;
import net.dries007.tfc.common.component.forge.ForgingBonus;
import net.dries007.tfc.common.component.forge.ForgingBonusComponent;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.dries007.tfc.common.component.size.ItemSizeManager;
import net.dries007.tfc.common.component.size.Size;
import net.dries007.tfc.common.component.size.Weight;
import net.dries007.tfc.common.recipes.AnvilRecipe;
import net.dries007.tfc.common.recipes.HeatingRecipe;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.JUnitLikeTestReporter;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tfcm_m15")
@PrefixGameTestTemplate(false)
public final class TFCMButcheryGameTests {
    private static final String BATCH = "tfcm_butchery";
    private static final String SURVIVORS = "survivorsbutchercraft";
    private static boolean reportConfigured;

    static {
        StructureUtils.testStructuresDir = System.getProperty("tfcm.gametest.structures");
    }

    private TFCMButcheryGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void configureReport(net.minecraft.server.level.ServerLevel level) throws Exception {
        if (System.getProperty("tfcm.gametest.report") != null) {
            TFCMFoundationGameTests.configureReport(level);
            return;
        }
        if (reportConfigured) return;
        reportConfigured = true;
        Path report = Path.of(System.getProperty("tfcm.gametest.butcheryReport"));
        Files.createDirectories(report.getParent());
        GlobalTestReporter.replaceWith(new JUnitLikeTestReporter(report.toFile()));
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void conditionalRegistrationMatchesOptionalMod(GameTestHelper helper) {
        helper.succeedIf(() -> {
            boolean expected = Boolean.getBoolean("tfcm.gametest.survivorsbutchercraft");
            boolean loaded = ModList.get().isLoaded(SURVIVORS);
            require(loaded == expected, "Survivor's Butchery presence differs from the GameTest run");
            for (ToolMetal metal : ToolMetal.values()) {
                boolean enabled = expected && !(metal == ToolMetal.TITANIUM && disabledTitanium());
                for (ButcheryToolType type : ButcheryToolType.values()) {
                    require(BuiltInRegistries.ITEM.containsKey(id("tfcm", itemPath(type.tool(), metal))) == enabled,
                            "Wrong conditional tool registration for " + type.tool() + " " + metal.getSerializedName());
                    require(BuiltInRegistries.ITEM.containsKey(id("tfcm", itemPath(type.head(), metal))) == enabled,
                            "Wrong conditional head registration for " + type.head() + " " + metal.getSerializedName());
                    require(hasRecipe(helper, "tfcm", "crafting/metal/" + type.tool() + "/" + metal.getSerializedName()) == enabled,
                            "Wrong conditional assembly recipe state");
                    require(hasRecipe(helper, "tfcm", "anvil/metal/" + type.head() + "/" + metal.getSerializedName()) == enabled,
                            "Wrong conditional anvil recipe state");
                }
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void headsUseSurvivorForgeRulesAndBonus(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded()) return;
            List<ForgeRule> expected = List.of(ForgeRule.PUNCH_LAST, ForgeRule.HIT_SECOND_LAST,
                    ForgeRule.UPSET_THIRD_LAST);
            for (ToolMetal metal : enabledMetals()) {
                for (ButcheryToolType type : ButcheryToolType.values()) {
                    AnvilRecipe recipe = (AnvilRecipe) recipe(helper, "tfcm",
                            "anvil/metal/" + type.head() + "/" + metal.getSerializedName());
                    require(recipe.getRules().equals(expected), "Wrong forging rules for " + type.head());
                    require(recipe.getMinTier() == metal.toolTier().level(), "Wrong anvil tier for " + type.head());
                    require(recipe.shouldApplyForgingBonus(), "Forging bonus is disabled for " + type.head());
                    require(recipe.getInput().test(stack("tfcm", "metal/ingot/" + metal.getSerializedName())),
                            "Head does not use its same-metal ingot");
                }
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allToolsUseTieredPartAssemblyAndCopyBonus(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded()) return;
            int count = 0;
            for (ButcheryMetal metal : ButcheryMetal.values()) {
                if (metal.toolMetal() == ToolMetal.TITANIUM && disabledTitanium()) continue;
                String namespace = metal.isTFCM() ? "tfcm" : SURVIVORS;
                for (ButcheryToolType type : ButcheryToolType.values()) {
                    CraftingRecipe assembly = (CraftingRecipe) recipe(helper, namespace,
                            "crafting/metal/" + type.tool() + "/" + metal.id());
                    CraftingInput input = assemblyInput(metal, type);
                    require(assembly.matches(input, helper.getLevel()), "Part assembly does not match " + type.tool()
                            + " " + metal.id());
                    ItemStack head = input.items().stream().filter(stack -> stack.is(
                            BuiltInRegistries.ITEM.get(id(namespace, "metal/" + type.head() + "/" + metal.id()))))
                            .findFirst().orElseThrow();
                    ForgingBonusComponent.set(head, ForgingBonus.PERFECT);
                    ItemStack result = assembly.assemble(input, helper.getLevel().registryAccess());
                    require(result.is(BuiltInRegistries.ITEM.get(id(namespace,
                            "metal/" + type.tool() + "/" + metal.id()))), "Assembly returned the wrong item");
                    require(ForgingBonusComponent.get(result) == ForgingBonus.PERFECT,
                            "Assembly did not copy the head forging bonus");
                    CraftingInput old = CraftingInput.of(1, 2, List.of(head.copy(), Items.STICK.getDefaultInstance()));
                    require(!assembly.matches(old, helper.getLevel()), "Old head-and-stick recipe still matches");
                    count++;
                }
            }
            require(count == (disabledTitanium() ? 48 : 52), "Wrong finished-tool recipe count: " + count);
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void dedicatedToolsResolveRecognitionTierFortuneCarcassJeiAndHud(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded()) return;
            try {
                Class<?> alternatives = Class.forName(
                        "com.vomiter.survivorsbutchercraft.butchery.tool_alternative.ToolAlternative");
                Method idealTool = alternatives.getMethod("getIdealTool", Item.class);
                Field hudTools = alternatives.getField("SB_TOOL_TO_BC_TOOL");
                @SuppressWarnings("unchecked")
                Map<Item, Item> hudMap = (Map<Item, Item>) hudTools.get(null);
                Method tierGetter = Class.forName("com.vomiter.survivorsbutchercraft.util.ToolTierGetter")
                        .getMethod("get", Item.class);
                Method enchantmentGetter = Class.forName("com.vomiter.survivorsbutchercraft.util.EnchantmentUtil")
                        .getMethod("get", net.minecraft.resources.ResourceKey.class);
                @SuppressWarnings("unchecked")
                Holder<Enchantment> fortune = (Holder<Enchantment>) enchantmentGetter.invoke(null,
                        Enchantments.FORTUNE);
                for (ToolMetal metal : enabledMetals()) {
                    for (ButcheryToolType type : ButcheryToolType.values()) {
                        Item tool = item("tfcm", itemPath(type.tool(), metal));
                        Item representative = item(SURVIVORS, "metal/" + type.tool() + "/wrought_iron");
                        Ingredient ideal = (Ingredient) idealTool.invoke(null, representative);
                        require(ideal.test(tool.getDefaultInstance()), "Tool is treated as an alternative, not dedicated");
                        require(hudMap.containsKey(tool) && hudMap.get(tool) == hudMap.get(representative),
                                "JEI/HUD tool classification is missing");
                        require(tool.getDefaultInstance().is(tag(SURVIVORS, type.processTag())),
                                "Process tool tag is missing");
                        require(tierGetter.invoke(null, tool) == metal.toolTier(),
                                "Tier-based yield path cannot resolve the ToolMetal tier");
                        require(tool.getMaxDamage(tool.getDefaultInstance()) == metal.toolTier().getUses(),
                                "Dedicated tool durability differs from its material");
                        if (type == ButcheryToolType.SKINNING_KNIFE) {
                            require(!tool.getDefaultInstance().get(DataComponents.ATTRIBUTE_MODIFIERS)
                                    .modifiers().isEmpty(),
                                    "Skinning knife attack attributes are missing");
                        }
                        ItemStack enchanted = tool.getDefaultInstance();
                        enchanted.enchant(fortune, 2);
                        require(enchanted.getEnchantmentLevel(fortune) == 2,
                                "Fortune cannot reach the tool stack used by the yield path");
                    }
                    require(item("tfcm", itemPath(ButcheryToolType.BUTCHER_KNIFE.tool(), metal)).getClass()
                            .getName().equals("com.lance5057.butchercraft.items.ButcherKnifeItem"),
                            "Butcher knife does not use the carcass-producing public class");
                }
            } catch (ReflectiveOperationException exception) {
                throw new GameTestAssertException("Could not inspect Survivor's Butchery integration: "
                        + exception.getMessage());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void materialPerformanceHeatSizeRepairRackAndTagsAgree(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded()) return;
            TagKey<Item> rack = tag("tfc", "usable_on_tool_rack");
            for (ToolMetal metal : enabledMetals()) {
                ItemStack ingot = stack("tfcm", "metal/ingot/" + metal.getSerializedName());
                for (ButcheryToolType type : ButcheryToolType.values()) {
                    ItemStack tool = stack("tfcm", itemPath(type.tool(), metal));
                    ItemStack head = stack("tfcm", itemPath(type.head(), metal));
                    require(metal.toolTier().getRepairIngredient().test(ingot), "Repair ingredient is not the metal ingot");
                    require(HeatCapability.getDefinition(tool) != null && HeatCapability.getDefinition(head) != null,
                            "Tool or head heat definition is missing");
                    require(ItemSizeManager.getDefinition(tool) != null && ItemSizeManager.getDefinition(head) != null,
                            "Tool or head size definition is missing");
                    require(head.is(tag("tfc", "metal_item/" + metal.getSerializedName()))
                            && tool.is(tag("tfc", "metal_item/" + metal.getSerializedName()))
                            && tool.is(tag("tfc", "tools/" + metal.getSerializedName()))
                            && tool.is(rack), "TFC metal, tool, or rack tag is missing");
                    require(head.is(tag(SURVIVORS, "metal_item/" + metal.getSerializedName()))
                            && tool.is(tag(SURVIVORS, "metal_item/" + metal.getSerializedName())),
                            "Survivor's Butchery metal tag is missing");
                    require(ItemSizeManager.getDefinition(head).size() == Size.LARGE
                            && ItemSizeManager.getDefinition(head).weight() == Weight.MEDIUM,
                            "Head storage attributes differ from F-027");
                    HeatingRecipe heating = (HeatingRecipe) recipe(helper, "tfcm",
                            "heating/metal/" + type.tool() + "/" + metal.getSerializedName());
                    tool.setDamageValue(100);
                    int expected = (int) (100f * (tool.getMaxDamage() - 100) / tool.getMaxDamage());
                    require(heating.matches(tool) && heating.assembleFluid(tool).getAmount() == expected,
                            "Durability-based remelting correction is wrong");
                    require(BuiltInRegistries.FLUID.getKey(heating.assembleFluid(tool).getFluid()).equals(
                            id("tfcm", "metal/" + metal.getSerializedName())), "Tool melts to the wrong metal");
                }
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void disabledTitaniumRemovesOnlyItsButcheryContent(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded() || !disabledTitanium()) return;
            require(tagIsAbsentOrEmpty("tfcm", "butchery/tools/titanium")
                    && tagIsAbsentOrEmpty("tfcm", "butchery/metal_items/titanium"),
                    "Disabled Titanium collection tags still contain entries");
            for (ToolMetal metal : ToolMetal.values()) {
                boolean enabled = metal != ToolMetal.TITANIUM;
                for (ButcheryToolType type : ButcheryToolType.values()) {
                    ResourceLocation tool = id("tfcm", itemPath(type.tool(), metal));
                    ResourceLocation head = id("tfcm", itemPath(type.head(), metal));
                    require(BuiltInRegistries.ITEM.containsKey(tool) == enabled
                            && BuiltInRegistries.ITEM.containsKey(head) == enabled,
                            "Disabled metal affected the wrong butchery content");
                    require(hasRecipe(helper, "tfcm", "heating/metal/" + type.tool() + "/"
                            + metal.getSerializedName()) == enabled, "Wrong disabled-metal heating state");
                    if (enabled) require(HeatCapability.getDefinition(BuiltInRegistries.ITEM.get(tool)
                            .getDefaultInstance()) != null, "Enabled metal lost its heat definition");
                    if (!enabled) {
                        require(tagIsAbsentOrEmpty("tfcm", "butchery/" + type.tool() + "/titanium")
                                && tagIsAbsentOrEmpty("tfcm", "butchery/" + type.head() + "/titanium"),
                                "Disabled Titanium heat/size ingredient tag still contains entries");
                    }
                }
            }
        });
    }

    private static CraftingInput assemblyInput(ButcheryMetal metal, ButcheryToolType type) {
        String namespace = metal.isTFCM() ? "tfcm" : SURVIVORS;
        ItemStack head = stack(namespace, "metal/" + type.head() + "/" + metal.id());
        ItemStack rivet = stack("tfcm", "metal/rivet/" + metal.id());
        ItemStack leather = stack("tfcm", "leather_string");
        ItemStack shortHandle = stack("tfcm", "short_wood_handle");
        ItemStack sawHandle = stack("tfcm", "saw_wood_handle");
        ItemStack glue = stack("tfc", "glue");
        if (metal.tier() <= 2) {
            return CraftingInput.of(2, 2, type.assemblyFamily() == ButcheryToolType.AssemblyFamily.KNIFE
                    ? List.of(leather, head, shortHandle, glue)
                    : List.of(rivet, head, sawHandle, leather.copy()));
        }
        ItemStack empty = ItemStack.EMPTY;
        if (type.assemblyFamily() == ButcheryToolType.AssemblyFamily.KNIFE) {
            return CraftingInput.of(3, 3, List.of(empty, rivet, head, rivet.copy(), shortHandle,
                    stack("tfcm", "metal/ring/" + metal.id()), glue, empty, empty));
        }
        return CraftingInput.of(3, 3, List.of(empty, rivet, head, glue, sawHandle, rivet.copy(),
                stack("tfcm", "metal/wire/" + metal.id()), leather, empty));
    }

    private static List<ToolMetal> enabledMetals() {
        List<ToolMetal> metals = new ArrayList<>(List.of(ToolMetal.values()));
        if (disabledTitanium()) metals.remove(ToolMetal.TITANIUM);
        return metals;
    }

    private static boolean loaded() {
        return ModList.get().isLoaded(SURVIVORS);
    }

    private static boolean disabledTitanium() {
        return Boolean.getBoolean("tfcm.gametest.disabledTitanium");
    }

    private static boolean hasRecipe(GameTestHelper helper, String namespace, String path) {
        return helper.getLevel().getRecipeManager().byKey(id(namespace, path)).isPresent();
    }

    private static Recipe<?> recipe(GameTestHelper helper, String namespace, String path) {
        return helper.getLevel().getRecipeManager().byKey(id(namespace, path)).orElseThrow().value();
    }

    private static String itemPath(String part, ToolMetal metal) {
        return "metal/" + part + "/" + metal.getSerializedName();
    }

    private static Item item(String namespace, String path) {
        return BuiltInRegistries.ITEM.get(id(namespace, path));
    }

    private static ItemStack stack(String namespace, String path) {
        return item(namespace, path).getDefaultInstance();
    }

    private static TagKey<Item> tag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, id(namespace, path));
    }

    private static boolean tagIsAbsentOrEmpty(String namespace, String path) {
        return BuiltInRegistries.ITEM.getTag(tag(namespace, path)).map(entries -> entries.size() == 0).orElse(true);
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    private static void require(boolean value, String message) {
        if (!value) throw new GameTestAssertException(message);
    }
}
