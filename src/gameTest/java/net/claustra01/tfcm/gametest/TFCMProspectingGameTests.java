package net.claustra01.tfcm.gametest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;
import net.claustra01.tfcm.common.block.geode.GeodeMineral;
import net.claustra01.tfcm.common.ore.Ore;
import net.claustra01.tfcm.common.ore.TfcOre;
import net.claustra01.tfcm.common.tool.ToolMetal;
import net.claustra01.tfcm.common.tool.prospecting.ProspectingMetal;
import net.claustra01.tfcm.common.tool.prospecting.ProspectingToolType;
import net.claustra01.tfcm.registry.TFCMBlocks;
import net.dries007.tfc.common.component.forge.ForgeRule;
import net.dries007.tfc.common.component.forge.ForgingBonus;
import net.dries007.tfc.common.component.forge.ForgingBonusComponent;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.dries007.tfc.common.component.size.ItemSizeManager;
import net.dries007.tfc.common.component.size.Size;
import net.dries007.tfc.common.component.size.Weight;
import net.dries007.tfc.common.items.PropickItem;
import net.dries007.tfc.common.items.ProspectResult;
import net.dries007.tfc.common.recipes.AdvancedShapedRecipe;
import net.dries007.tfc.common.recipes.AnvilRecipe;
import net.dries007.tfc.common.recipes.HeatingRecipe;
import net.dries007.tfc.util.events.ProspectedEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.JUnitLikeTestReporter;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tfcm_m16")
@PrefixGameTestTemplate(false)
public final class TFCMProspectingGameTests {
    private static final String BATCH = "tfcm_prospecting";
    private static final String PRECISION = "precisionprospecting";
    private static final int[] CONFIGURED_DISPLACEMENTS = {10, 25, 25};
    private static int playerSequence;
    private static boolean reportConfigured;

    static {
        StructureUtils.testStructuresDir = System.getProperty("tfcm.gametest.structures");
    }

    private TFCMProspectingGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void configureReport(net.minecraft.server.level.ServerLevel level) throws Exception {
        if (System.getProperty("tfcm.gametest.report") != null) {
            TFCMFoundationGameTests.configureReport(level);
            return;
        }
        if (reportConfigured) return;
        reportConfigured = true;
        Path report = Path.of(System.getProperty("tfcm.gametest.prospectingReport"));
        Files.createDirectories(report.getParent());
        GlobalTestReporter.replaceWith(new JUnitLikeTestReporter(report.toFile()));
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void conditionalRegistrationHasExactlyTwentyFourItems(GameTestHelper helper) {
        helper.succeedIf(() -> {
            boolean expectedMod = Boolean.getBoolean("tfcm.gametest.precisionprospecting");
            require(loaded() == expectedMod, "Precision Prospecting presence differs from the GameTest run");
            int count = 0;
            for (ToolMetal metal : ToolMetal.values()) {
                boolean enabled = expectedMod && !(metal == ToolMetal.TITANIUM && disabledTitanium());
                for (ProspectingToolType type : ProspectingToolType.values()) {
                    for (String part : List.of(type.tool(), type.head())) {
                        ResourceLocation itemId = itemId("tfcm", part, metal.getSerializedName());
                        boolean present = BuiltInRegistries.ITEM.containsKey(itemId);
                        require(present == enabled, "Wrong conditional registration for " + part + " " + metal);
                        require(hasRecipe(helper, "tfcm", "heating/metal/" + part + "/"
                                + metal.getSerializedName()) == enabled, "Wrong conditional heating recipe state");
                        require(tagContains(itemTag("tfcm", "prospecting/" + part + "/"
                                + metal.getSerializedName()), itemId) == enabled,
                                "Wrong conditional heat/size ingredient tag state");
                        if (present) {
                            ItemStack stack = BuiltInRegistries.ITEM.get(itemId).getDefaultInstance();
                            require(HeatCapability.getDefinition(stack) != null,
                                    "Conditional item heat definition is missing");
                            require(ItemSizeManager.getDefinition(stack).size() == Size.LARGE,
                                    "Conditional item size definition is missing");
                            count++;
                        }
                    }
                    require(hasRecipe(helper, "tfcm", "crafting/metal/" + type.tool() + "/"
                            + metal.getSerializedName()) == enabled, "Wrong conditional assembly recipe state");
                    require(hasRecipe(helper, "tfcm", "anvil/metal/" + type.head() + "/"
                            + metal.getSerializedName()) == enabled, "Wrong conditional anvil recipe state");
                    ResourceLocation toolId = itemId("tfcm", type.tool(), metal.getSerializedName());
                    require(tagContains(itemTag(PRECISION, "tools/" + type.tool()), toolId) == enabled,
                            "Wrong conditional Precision Prospecting tool tag state");
                    require(tagContains(itemTag("tfcm", "prospecting/tool_rack"), toolId) == enabled,
                            "Wrong conditional rack tag state");
                }
            }
            require(count == (disabledTitanium() ? 18 : expectedMod ? 24 : 0),
                    "Wrong number of TFCM prospecting items: " + count);
            Block quartz = TFCMBlocks.ORES.get(Ore.QUARTZ).values().iterator().next().get();
            require(quartz.defaultBlockState().is(blockTag("tfc", "prospectable")),
                    "Normal TFCM prospecting integration was disabled with Precision Prospecting");
            if (expectedMod) {
                require(quartz.defaultBlockState().is(blockTag(PRECISION, "prospectable_mineral")),
                        "Precision Prospecting mineral integration is missing");
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void twelveHeadsUseSpecifiedInputsRulesAmountsAndBonus(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded() || disabledTitanium()) return;
            for (ToolMetal metal : ToolMetal.values()) for (ProspectingToolType type : ProspectingToolType.values()) {
                AnvilRecipe anvil = (AnvilRecipe) recipe(helper, "tfcm", "anvil/metal/" + type.head() + "/"
                        + metal.getSerializedName());
                List<ForgeRule> rules = type.forgingRules().stream().map(TFCMProspectingGameTests::forgeRule).toList();
                require(anvil.getRules().equals(rules), "Wrong rules for " + type.head());
                require(anvil.getMinTier() == metal.toolTier().level() && anvil.shouldApplyForgingBonus(),
                        "Wrong tier or forging bonus for " + type.head());
                String inputPart = type == ProspectingToolType.PROSPECTOR_DRILL ? "tuyere" : "double_ingot";
                require(anvil.getInput().test(stack("tfcm", "metal/" + inputPart + "/"
                        + metal.getSerializedName())), "Wrong same-metal head input");
                HeatingRecipe heat = (HeatingRecipe) recipe(helper, "tfcm", "heating/metal/" + type.head() + "/"
                        + metal.getSerializedName());
                require(heat.assembleFluid(stack("tfcm", "metal/" + type.head() + "/"
                        + metal.getSerializedName())).getAmount() == type.metalAmount(), "Wrong head metal amount");
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allThirtyNineAssembliesReplaceHeadAndStickAndCopyBonus(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded() || disabledTitanium()) return;
            int count = 0;
            for (ProspectingMetal metal : ProspectingMetal.values()) for (ProspectingToolType type : ProspectingToolType.values()) {
                String namespace = metal.isTFCM() ? "tfcm" : PRECISION;
                Recipe<?> oldRecipeId = recipe(helper, namespace,
                        "crafting/metal/" + type.tool() + "/" + metal.id());
                require(oldRecipeId instanceof AdvancedShapedRecipe,
                        "The original Precision Prospecting recipe ID was not replaced");
                AdvancedShapedRecipe assembly = (AdvancedShapedRecipe) oldRecipeId;
                CraftingInput input = expectedAssembly(namespace, metal, type);
                require(assembly.getWidth() == input.width() && assembly.getHeight() == input.height(),
                        "Tiered assembly has the wrong dimensions for " + metal.id());
                assertIngredients(assembly, input, metal.id());
                ItemStack head = input.getItem(metal.tier() <= 2 ? 1 : 2);
                ForgingBonusComponent.set(head, ForgingBonus.PERFECT);
                require(assembly.matches(input, helper.getLevel()), "Tiered assembly does not match " + metal.id());
                ItemStack result = assembly.assemble(input, helper.getLevel().registryAccess());
                require(result.is(item(namespace, "metal/" + type.tool() + "/" + metal.id())),
                        "Assembly returned the wrong tool");
                require(ForgingBonusComponent.get(result) == ForgingBonus.PERFECT,
                        "input_row/input_column or copy_forging_bonus did not select the head");
                require(assembly.getWidth() != 1 || assembly.getHeight() != 2,
                        "The old head-and-stick recipe remains at its original ID");
                count++;
            }
            require(count == 39, "Wrong prospecting assembly count: " + count);
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void toolsDelegateRangeOffsetFalseNegativeCooldownAndMaterialTier(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded() || disabledTitanium()) return;
            ServerPlayer player = survivalPlayer(helper);
            BlockPos clicked = helper.absolutePos(new BlockPos(4, 40, 4));
            helper.getLevel().setBlock(clicked, Blocks.STONE.defaultBlockState(), 3);
            int typeIndex = 0;
            for (ProspectingToolType type : ProspectingToolType.values()) {
                Item tfcmTool = item("tfcm", "metal/" + type.tool() + "/titanium");
                Item originalTool = item(PRECISION, "metal/" + type.tool() + "/black_steel");
                require(advancedAccuracy(tfcmTool, helper) == 100 && advancedAccuracy(originalTool, helper) == 100,
                        "A tier 5 prospecting tool has a false-negative chance");
                for (Direction face : List.of(Direction.NORTH, Direction.UP, Direction.DOWN)) {
                    Block ore = type == ProspectingToolType.MINERAL_PROSPECTOR
                            ? TFCMBlocks.ORES.get(Ore.QUARTZ).values().iterator().next().get()
                            : TFCMBlocks.ORES.get(Ore.NATIVE_PLATINUM).values().iterator().next().get();
                    BlockPos orePos = clicked.relative(face.getOpposite(), CONFIGURED_DISPLACEMENTS[typeIndex]);
                    helper.getLevel().setBlock(orePos, ore.defaultBlockState(), 3);
                    ProspectObservation tfcm = useProspector(player, tfcmTool, clicked, face);
                    ProspectObservation original = useProspector(player, originalTool, clicked, face);
                    require(tfcm.result() != ProspectResult.NOTHING && tfcm.result() == original.result(),
                            "Changed range/displacement or tier 5 accuracy differs for " + type.tool() + " "
                                    + face + ": TFCM=" + tfcm.result() + ", PP=" + original.result());
                    require(tfcm.block() == original.block() && tfcm.block() == PropickItem.getRepresentative(ore),
                            "Wall, floor, or ceiling prospecting selected the wrong ore series");
                    require(tfcm.cooldownTicks() == original.cooldownTicks(),
                            "Cooldown differs from the corresponding Precision Prospecting tool");
                    require(tfcm.damage() == 1 && original.damage() == 1,
                            "Prospecting did not consume durability through the original behavior");
                    helper.getLevel().setBlock(orePos, Blocks.AIR.defaultBlockState(), 3);
                }
                for (ToolMetal metal : ToolMetal.values()) {
                    Item tool = item("tfcm", "metal/" + type.tool() + "/" + metal.getSerializedName());
                    require(tool.getMaxDamage(tool.getDefaultInstance()) == metal.toolTier().getUses(),
                            "Tool durability does not use ToolMetal");
                    if (metal.toolTier().level() >= 5)
                        require(advancedAccuracy(tool, helper) == 100,
                                "Tier 5+ prospecting tool has a false-negative chance");
                }
                typeIndex++;
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allCustomOreVariantsAreProspectableAndAggregateBySeries(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded() || disabledGalena()) return;
            TagKey<Block> prospectable = blockTag("tfc", "prospectable");
            for (Ore ore : Ore.values()) {
                Block representative = null;
                for (var block : TFCMBlocks.ORES.get(ore).values()) {
                    require(block.get().defaultBlockState().is(prospectable), "Custom ore is not prospectable: " + ore);
                    Block mapped = PropickItem.getRepresentative(block.get());
                    if (representative == null) representative = mapped;
                    require(mapped == representative, "A grade or host split the " + ore.id() + " count");
                }
            }
            require(PropickItem.getRepresentative(TFCMBlocks.ORES.get(Ore.NATIVE_PLATINUM).values().iterator()
                    .next().get()) != PropickItem.getRepresentative(TFCMBlocks.ORES.get(Ore.NATIVE_IRIDIUM).values()
                    .iterator().next().get()), "Different ore series were merged by output metal");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void mineralProspectorIncludesOnlySpecifiedAdditionalMinerals(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded() || disabledGalena()) return;
            TagKey<Block> minerals = blockTag(PRECISION, "prospectable_mineral");
            for (Ore ore : List.of(Ore.QUARTZ, Ore.ROSE_QUARTZ, Ore.FLUORITE))
                for (var block : TFCMBlocks.ORES.get(ore).values())
                    require(block.get().defaultBlockState().is(minerals), ore.id() + " is absent from mineral detection");
            for (var block : TFCMBlocks.ORES.get(Ore.CAROBBIITE).values())
                require(!block.get().defaultBlockState().is(minerals), "Carobbiite was added as a mineral");
            for (Ore ore : Ore.values()) if (ore.graded()) for (var block : TFCMBlocks.ORES.get(ore).values())
                require(!block.get().defaultBlockState().is(minerals), "A graded metal ore was added as a mineral");
            for (GeodeMineral mineral : GeodeMineral.values()) {
                require(!TFCMBlocks.MINERAL_BLOCKS.get(mineral).get().defaultBlockState().is(minerals)
                        && !TFCMBlocks.CLUSTERS.get(mineral).get().defaultBlockState().is(minerals),
                        "A geode block or cluster was added to mineral prospecting");
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void netherEndAndOptionalChromiteRemainDetectable(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded() || disabledGalena()) return;
            TagKey<Block> prospectable = blockTag("tfc", "prospectable");
            TagKey<Block> minerals = blockTag(PRECISION, "prospectable_mineral");
            for (var entry : TFCMBlocks.TFC_ORES.entrySet()) {
                Block block = entry.getValue().get();
                require(block.defaultBlockState().is(prospectable), "Dimension ore is not prospectable");
                String series = entry.getKey().replaceFirst("^(poor|normal|rich)_", "").replaceFirst("/.*$", "");
                require(block.defaultBlockState().is(minerals) == TfcOre.UNGRADED.contains(series),
                        "Dimension mineral classification is wrong for " + entry.getKey());
                String representativePath = TfcOre.UNGRADED.contains(series)
                        ? "ore/" + series + "/granite" : "ore/normal_" + series + "/granite";
                require(PropickItem.getRepresentative(block) == BuiltInRegistries.BLOCK.get(id("tfc", representativePath)),
                        "Dimension variant maps to the wrong canonical TFC ore for " + entry.getKey());
            }
            boolean firmaLife = Boolean.getBoolean("tfcm.gametest.firmalife");
            require(TFCMBlocks.CHROMITE_ORES.isEmpty() != firmaLife, "Chromite registration differs from FirmaLife");
            Block chromiteRepresentative = BuiltInRegistries.BLOCK.get(id("firmalife", "ore/normal_chromite/gabbro"));
            for (var block : TFCMBlocks.CHROMITE_ORES.values()) {
                require(block.get().defaultBlockState().is(prospectable), "Chromite is not prospectable");
                require(PropickItem.getRepresentative(block.get()) == chromiteRepresentative,
                        "Chromite dimension variant maps to the wrong canonical ore");
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void disabledTitaniumAndGalenaLeaveNoBrokenProspectingReferences(GameTestHelper helper) {
        helper.succeedIf(() -> {
            if (!loaded() || !disabledTitanium() || !disabledGalena()) return;
            require(!TFCMBlocks.ORES.containsKey(Ore.GALENA)
                    && TFCMBlocks.TFC_ORES.keySet().stream().noneMatch(key -> key.contains("galena/")),
                    "Disabled Galena blocks remain registered");
            require(BuiltInRegistries.ITEM.keySet().stream().noneMatch(TFCMProspectingGameTests::isTFCMGalena)
                    && BuiltInRegistries.BLOCK.keySet().stream().noneMatch(TFCMProspectingGameTests::isTFCMGalena),
                    "Disabled Galena items or blocks remain registered");
            require(helper.getLevel().getRecipeManager().getRecipes().stream()
                    .noneMatch(holder -> holder.id().getNamespace().equals("tfcm")
                            && holder.id().getPath().contains("galena")),
                    "Disabled Galena recipes remain loaded");
            require(blockTagEntries("tfc", "prospectable").stream().noneMatch(TFCMProspectingGameTests::isTFCMGalena),
                    "Disabled Galena remains in the prospectable tag");
            for (ToolMetal metal : ToolMetal.values()) for (ProspectingToolType type : ProspectingToolType.values()) {
                boolean enabled = metal != ToolMetal.TITANIUM;
                for (String part : List.of(type.tool(), type.head())) {
                    ResourceLocation itemId = itemId("tfcm", part, metal.getSerializedName());
                    require(BuiltInRegistries.ITEM.containsKey(itemId) == enabled,
                            "Disabled Titanium affected the wrong tool or head");
                    require(hasRecipe(helper, "tfcm", "heating/metal/" + part + "/"
                            + metal.getSerializedName()) == enabled, "Wrong disabled-metal heat recipe state");
                    require(tagContains(itemTag("tfcm", "prospecting/" + part + "/"
                            + metal.getSerializedName()), itemId) == enabled,
                            "Wrong disabled-metal heat/size tag state");
                }
                require(hasRecipe(helper, "tfcm", "anvil/metal/" + type.head() + "/"
                        + metal.getSerializedName()) == enabled, "Wrong disabled-metal anvil recipe state");
                require(hasRecipe(helper, "tfcm", "crafting/metal/" + type.tool() + "/"
                        + metal.getSerializedName()) == enabled, "Wrong disabled-metal assembly recipe state");
                ResourceLocation toolId = itemId("tfcm", type.tool(), metal.getSerializedName());
                require(tagContains(itemTag(PRECISION, "tools/" + type.tool()), toolId) == enabled
                        && tagContains(itemTag("tfcm", "prospecting/tool_rack"), toolId) == enabled,
                        "Wrong disabled-metal tool category or rack tag state");
                if (enabled) {
                    ItemStack tool = BuiltInRegistries.ITEM.get(toolId).getDefaultInstance();
                    ItemStack head = stack("tfcm", "metal/" + type.head() + "/" + metal.getSerializedName());
                    require(HeatCapability.getDefinition(tool) != null && HeatCapability.getDefinition(head) != null,
                            "Enabled prospecting item lost heat data");
                    require(ItemSizeManager.getDefinition(tool).size() == Size.LARGE
                            && ItemSizeManager.getDefinition(tool).weight() == Weight.HEAVY
                            && ItemSizeManager.getDefinition(head).size() == Size.LARGE
                            && ItemSizeManager.getDefinition(head).weight() == Weight.MEDIUM,
                            "Prospecting size or weight data is wrong");
                    require(tool.is(itemTag("tfc", "tools/" + metal.getSerializedName()))
                            && tool.is(itemTag("tfc", "usable_on_tool_rack")), "Tool/rack integration is missing");
                    HeatingRecipe heating = (HeatingRecipe) recipe(helper, "tfcm", "heating/metal/"
                            + type.tool() + "/" + metal.getSerializedName());
                    tool.setDamageValue(tool.getMaxDamage() / 2);
                    int expected = (int) (type.metalAmount() * (tool.getMaxDamage() - tool.getDamageValue())
                            / (float) tool.getMaxDamage());
                    require(heating.assembleFluid(tool).getAmount() == expected,
                            "Durability-based remelting correction is wrong");
                }
            }
        });
    }

    private static CraftingInput expectedAssembly(String namespace, ProspectingMetal metal,
            ProspectingToolType type) {
        ItemStack head = stack(namespace, "metal/" + type.head() + "/" + metal.id());
        ItemStack handle = tagStack("c", "handle/medium");
        if (metal == ProspectingMetal.COPPER) {
            ItemStack string = tagStack("c", "string/plant");
            return CraftingInput.of(2, 2, List.of(string.copy(), head, handle, string.copy()));
        }
        ItemStack rivet = tagStack("c", "rivets/" + metal.id());
        ItemStack glue = tagStack("c", "glue");
        if (metal.tier() == 2) return CraftingInput.of(2, 2, List.of(rivet, head, handle, glue));
        ItemStack ring = tagStack("c", "rings/" + metal.id());
        ItemStack leather = tagStack("c", "leather/string");
        return CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, rivet, head, glue, handle, ring.copy(),
                ring, leather, ItemStack.EMPTY));
    }

    private static void assertIngredients(CraftingRecipe recipe, CraftingInput expected, String metal) {
        List<Ingredient> ingredients = recipe.getIngredients();
        require(ingredients.size() == expected.size(), "Assembly pattern size is wrong for " + metal);
        for (int slot = 0; slot < expected.size(); slot++) {
            ItemStack stack = expected.getItem(slot);
            require(stack.isEmpty() ? ingredients.get(slot).isEmpty() : ingredients.get(slot).test(stack),
                    "Assembly pattern/key is wrong at slot " + slot + " for " + metal);
        }
    }

    private static ProspectObservation useProspector(ServerPlayer player, Item tool, BlockPos clicked,
            Direction face) {
        ItemStack stack = tool.getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.getCooldowns().removeCooldown(tool);
        AtomicReference<ProspectedEvent> observed = new AtomicReference<>();
        Consumer<ProspectedEvent> listener = event -> {
            if (event.getPlayer() == player) observed.set(event);
        };
        NeoForge.EVENT_BUS.addListener(ProspectedEvent.class, listener);
        try {
            stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(clicked), face, clicked, false)));
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
        ProspectedEvent event = observed.get();
        require(event != null, "Using the prospecting tool did not fire TFC's prospecting event");
        int cooldown = 0;
        while (player.getCooldowns().isOnCooldown(tool) && cooldown < 200) {
            player.getCooldowns().tick();
            cooldown++;
        }
        return new ProspectObservation(event.getType(), event.getBlock(), cooldown, stack.getDamageValue());
    }

    private static ServerPlayer survivalPlayer(GameTestHelper helper) {
        String name = "tfcm-prospecting-" + playerSequence++;
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name);
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), profile);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        return player;
    }

    private static int advancedAccuracy(Item item, GameTestHelper helper) {
        List<Component> tooltip = new ArrayList<>();
        item.appendHoverText(item.getDefaultInstance(), Item.TooltipContext.of(helper.getLevel()), tooltip,
                TooltipFlag.ADVANCED);
        for (Component line : tooltip) {
            if (line.getContents() instanceof TranslatableContents contents
                    && contents.getKey().equals("tfc.tooltip.propick.accuracy")
                    && contents.getArgs().length == 1 && contents.getArgs()[0] instanceof Number accuracy)
                return accuracy.intValue();
        }
        throw new GameTestAssertException("Prospecting accuracy is absent from the advanced tooltip");
    }

    private static ItemStack tagStack(String namespace, String path) {
        return BuiltInRegistries.ITEM.getTag(itemTag(namespace, path)).orElseThrow().stream().findFirst()
                .orElseThrow().value().getDefaultInstance();
    }

    private static boolean tagContains(TagKey<Item> tag, ResourceLocation itemId) {
        return BuiltInRegistries.ITEM.getTag(tag).stream().flatMap(named -> named.stream())
                .anyMatch(holder -> holder.unwrapKey().orElseThrow().location().equals(itemId));
    }

    private static List<ResourceLocation> blockTagEntries(String namespace, String path) {
        return BuiltInRegistries.BLOCK.getTag(blockTag(namespace, path)).stream().flatMap(named -> named.stream())
                .map(holder -> holder.unwrapKey().orElseThrow().location()).toList();
    }

    private static boolean isTFCMGalena(ResourceLocation location) {
        return location.getNamespace().equals("tfcm") && location.getPath().contains("galena");
    }

    private static ForgeRule forgeRule(String name) {
        return switch (name) {
            case "punch_last" -> ForgeRule.PUNCH_LAST;
            case "shrink_not_last" -> ForgeRule.SHRINK_NOT_LAST;
            case "hit_any" -> ForgeRule.HIT_ANY;
            case "hit_last" -> ForgeRule.HIT_LAST;
            case "draw_not_last" -> ForgeRule.DRAW_NOT_LAST;
            default -> throw new GameTestAssertException("Unknown forge rule " + name);
        };
    }

    private static boolean loaded() {
        return ModList.get().isLoaded(PRECISION);
    }

    private static boolean disabledTitanium() {
        return Boolean.getBoolean("tfcm.gametest.disabledTitanium");
    }

    private static boolean disabledGalena() {
        return Boolean.getBoolean("tfcm.gametest.disabledGalena");
    }

    private static boolean hasRecipe(GameTestHelper helper, String namespace, String path) {
        return helper.getLevel().getRecipeManager().byKey(id(namespace, path)).isPresent();
    }

    private static Recipe<?> recipe(GameTestHelper helper, String namespace, String path) {
        return helper.getLevel().getRecipeManager().byKey(id(namespace, path)).orElseThrow().value();
    }

    private static Item item(String namespace, String path) {
        return BuiltInRegistries.ITEM.get(id(namespace, path));
    }

    private static ItemStack stack(String namespace, String path) {
        return item(namespace, path).getDefaultInstance();
    }

    private static ResourceLocation itemId(String namespace, String part, String metal) {
        return id(namespace, "metal/" + part + "/" + metal);
    }

    private static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, id(namespace, path));
    }

    private static TagKey<Block> blockTag(String namespace, String path) {
        return TagKey.create(Registries.BLOCK, id(namespace, path));
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    private static void require(boolean value, String message) {
        if (!value) throw new GameTestAssertException(message);
    }

    private record ProspectObservation(ProspectResult result, Block block, int cooldownTicks, int damage) {
    }
}
