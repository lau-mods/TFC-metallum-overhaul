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
import net.claustra01.tfcm.common.ore.Ore;
import net.claustra01.tfcm.common.ore.TfcOre;
import net.claustra01.tfcm.common.tool.EquipmentMetal;
import net.claustra01.tfcm.common.tool.prospecting.ProspectorDrillItem;
import net.claustra01.tfcm.config.TFCMConfig;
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
import net.dries007.tfc.common.recipes.CastingRecipe;
import net.dries007.tfc.common.recipes.HeatingRecipe;
import net.dries007.tfc.common.recipes.KnappingRecipe;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tfcm_m16")
@PrefixGameTestTemplate(false)
public final class TFCMProspectingGameTests {
    private static final String BATCH = "tfcm_prospecting";
    private static final List<ForgeRule> DRILL_RULES = List.of(
            ForgeRule.PUNCH_LAST, ForgeRule.HIT_ANY, ForgeRule.HIT_ANY);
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
    public static void allThirteenDrillsHeadsAndMoldsAreRegisteredWithData(GameTestHelper helper) {
        helper.succeedIf(() -> {
            require(BuiltInRegistries.ITEM.containsKey(id("tfcm", "ceramic/unfired_prospector_drill_head_mold")),
                    "Unfired drill head mold is missing");
            require(BuiltInRegistries.ITEM.containsKey(id("tfcm", "ceramic/prospector_drill_head_mold")),
                    "Fired drill head mold is missing");
            require(recipe(helper, "tfcm", "knapping/ceramic/unfired_prospector_drill_head_mold") instanceof KnappingRecipe,
                    "Drill head mold knapping recipe is missing");
            require(recipe(helper, "tfcm", "heating/ceramic/prospector_drill_head_mold") instanceof HeatingRecipe,
                    "Drill head mold heating recipe is missing");
            require(item("tfcm", "ceramic/unfired_prospector_drill_head_mold").getDefaultInstance()
                    .is(itemTag("tfc", "unfired_molds")), "Unfired mold tag missing");
            require(item("tfcm", "ceramic/prospector_drill_head_mold").getDefaultInstance()
                    .is(itemTag("tfc", "fired_molds")), "Fired mold tag missing");

            int count = 0;
            for (EquipmentMetal metal : EquipmentMetal.values()) {
                Item tool = item("tfcm", "metal/prospector_drill/" + metal.id());
                Item head = item("tfcm", "metal/prospector_drill_head/" + metal.id());
                require(tool instanceof ProspectorDrillItem, "Expected ProspectorDrillItem for " + metal.id());
                ItemStack toolStack = tool.getDefaultInstance();
                ItemStack headStack = head.getDefaultInstance();
                require(HeatCapability.getDefinition(toolStack) != null
                        && HeatCapability.getDefinition(headStack) != null,
                        "Missing heat definition for " + metal.id());
                require(ItemSizeManager.getDefinition(toolStack).size() == Size.LARGE
                        && ItemSizeManager.getDefinition(toolStack).weight() == Weight.HEAVY
                        && ItemSizeManager.getDefinition(headStack).size() == Size.LARGE
                        && ItemSizeManager.getDefinition(headStack).weight() == Weight.MEDIUM,
                        "Wrong size/weight for " + metal.id());
                require(toolStack.is(itemTag("c", "tools/prospector_drill"))
                        && toolStack.is(itemTag("c", "tools"))
                        && toolStack.is(itemTag("tfc", "tools/" + metal.id()))
                        && toolStack.is(itemTag("tfc", "usable_on_tool_rack")),
                        "Missing tool or rack tags for " + metal.id());
                count += 2;
            }
            require(count == 26, "Expected 26 drill tools and heads, found " + count);
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allThirteenHeadsUseTuyereRulesCastingAndRemelting(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (EquipmentMetal metal : EquipmentMetal.values()) {
                AnvilRecipe anvil = (AnvilRecipe) recipe(helper, "tfcm",
                        "anvil/metal/prospector_drill_head/" + metal.id());
                require(anvil.getRules().equals(DRILL_RULES), "Wrong rules for " + metal.id());
                require(anvil.getMinTier() == metal.tierLevel() && anvil.shouldApplyForgingBonus(),
                        "Wrong tier or bonus for " + metal.id());
                require(anvil.getInput().test(stack(metal.namespace(), "metal/tuyere/" + metal.id())),
                        "Wrong tuyere input for " + metal.id());

                boolean castable = metal.isCastable();
                require(hasRecipe(helper, "tfcm", "casting/" + metal.id() + "_prospector_drill_head") == castable,
                        "Wrong casting recipe presence for " + metal.id());
                if (castable) {
                    require(recipe(helper, "tfcm", "casting/" + metal.id() + "_prospector_drill_head")
                            instanceof CastingRecipe, "Expected CastingRecipe for " + metal.id());
                }

                HeatingRecipe headHeat = (HeatingRecipe) recipe(helper, "tfcm",
                        "heating/metal/prospector_drill_head/" + metal.id());
                require(headHeat.assembleFluid(stack("tfcm", "metal/prospector_drill_head/" + metal.id()))
                        .getAmount() == ProspectorDrillItem.METAL_AMOUNT, "Wrong head melt amount for " + metal.id());

                HeatingRecipe toolHeat = (HeatingRecipe) recipe(helper, "tfcm",
                        "heating/metal/prospector_drill/" + metal.id());
                ItemStack damaged = stack("tfcm", "metal/prospector_drill/" + metal.id());
                damaged.setDamageValue(damaged.getMaxDamage() / 2);
                int expected = (int) (ProspectorDrillItem.METAL_AMOUNT
                        * (damaged.getMaxDamage() - damaged.getDamageValue()) / (float) damaged.getMaxDamage());
                require(toolHeat.assembleFluid(damaged).getAmount() == expected,
                        "Durability-based remelting is wrong for " + metal.id());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allThirteenAssembliesCopyForgingBonus(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (EquipmentMetal metal : EquipmentMetal.values()) {
                Recipe<?> raw = recipe(helper, "tfcm", "crafting/metal/prospector_drill/" + metal.id());
                require(raw instanceof AdvancedShapedRecipe, "Expected AdvancedShapedRecipe for " + metal.id());
                AdvancedShapedRecipe assembly = (AdvancedShapedRecipe) raw;
                CraftingInput input = expectedAssembly(metal);
                require(assembly.getWidth() == input.width() && assembly.getHeight() == input.height(),
                        "Wrong assembly dimensions for " + metal.id());
                assertIngredients(assembly, input, metal.id());
                ItemStack head = input.getItem(metal.tierLevel() <= 2 ? 1 : 2);
                ForgingBonusComponent.set(head, ForgingBonus.PERFECT);
                require(assembly.matches(input, helper.getLevel()), "Assembly does not match for " + metal.id());
                ItemStack result = assembly.assemble(input, helper.getLevel().registryAccess());
                require(result.is(item("tfcm", "metal/prospector_drill/" + metal.id())),
                        "Assembly produced wrong item for " + metal.id());
                require(ForgingBonusComponent.get(result) == ForgingBonus.PERFECT,
                        "Forging bonus was not copied for " + metal.id());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void drillScansDirectionallyWithOffsetAccuracyCooldownAndDurability(GameTestHelper helper) {
        helper.succeedIf(() -> {
            ServerPlayer player = survivalPlayer(helper);
            BlockPos clicked = helper.absolutePos(new BlockPos(12, 30, 12));
            helper.getLevel().setBlock(clicked, Blocks.STONE.defaultBlockState(), 3);

            int primary = TFCMConfig.PROSPECTOR_DRILL_PRIMARY_RADIUS.get();
            int secondary = TFCMConfig.PROSPECTOR_DRILL_SECONDARY_RADIUS.get();
            int displacement = TFCMConfig.PROSPECTOR_DRILL_DISPLACEMENT.get();
            require(primary == 3 && secondary == 12 && displacement == 10,
                    "Default drill scan parameters do not match Prospector's Drill");

            Item titaniumDrill = item("tfcm", "metal/prospector_drill/titanium");
            Item blackSteelDrill = item("tfcm", "metal/prospector_drill/black_steel");
            Item copperDrill = item("tfcm", "metal/prospector_drill/copper");
            require(advancedAccuracy(titaniumDrill, helper) == 100
                    && advancedAccuracy(blackSteelDrill, helper) == 100,
                    "Tier 5+ drill has a false-negative chance");
            require(advancedAccuracy(copperDrill, helper) == 76,
                    "Tier 1 drill accuracy does not match expected 76%");

            Block ore = TFCMBlocks.ORES.get(Ore.NATIVE_PLATINUM).values().iterator().next().get();
            Block representative = PropickItem.getRepresentative(ore);

            // Direct hit returns FOUND
            helper.getLevel().setBlock(clicked, ore.defaultBlockState(), 3);
            ProspectObservation direct = useDrill(player, titaniumDrill, clicked, Direction.NORTH);
            require(direct.result() == ProspectResult.FOUND && direct.block() == ore,
                    "Direct click on ore did not return FOUND");
            require(direct.cooldownTicks() == ProspectorDrillItem.COOLDOWN_TICKS && direct.damage() == 1,
                    "Direct click did not apply 30-tick cooldown and 1 damage");
            helper.getLevel().setBlock(clicked, Blocks.STONE.defaultBlockState(), 3);

            // Wall (NORTH -> scans SOUTH), floor (UP -> scans DOWN), ceiling (DOWN -> scans UP)
            for (Direction face : List.of(Direction.NORTH, Direction.UP, Direction.DOWN)) {
                BlockPos inRange = clicked.relative(face.getOpposite(), displacement + secondary);
                BlockPos outOfRange = clicked.relative(face.getOpposite(), displacement + secondary + 1);

                helper.getLevel().setBlock(outOfRange, ore.defaultBlockState(), 3);
                ProspectObservation miss = useDrill(player, titaniumDrill, clicked, face);
                require(miss.result() == ProspectResult.NOTHING,
                        "Drill detected ore beyond max depth on face " + face);
                helper.getLevel().setBlock(outOfRange, Blocks.AIR.defaultBlockState(), 3);

                helper.getLevel().setBlock(inRange, ore.defaultBlockState(), 3);
                ProspectObservation hit = useDrill(player, titaniumDrill, clicked, face);
                require(hit.result() == ProspectResult.TRACES && hit.block() == representative,
                        "Drill failed to detect ore at max depth on face " + face);
                require(hit.cooldownTicks() == ProspectorDrillItem.COOLDOWN_TICKS && hit.damage() == 1,
                        "Drill did not apply cooldown or durability loss on face " + face);
                helper.getLevel().setBlock(inRange, Blocks.AIR.defaultBlockState(), 3);
            }

            // Lateral boundary check (primaryRadius = 3)
            BlockPos lateralIn = clicked.relative(Direction.SOUTH, displacement).relative(Direction.EAST, primary);
            BlockPos lateralOut = clicked.relative(Direction.SOUTH, displacement).relative(Direction.EAST, primary + 1);
            helper.getLevel().setBlock(lateralOut, ore.defaultBlockState(), 3);
            require(useDrill(player, titaniumDrill, clicked, Direction.NORTH).result() == ProspectResult.NOTHING,
                    "Drill detected ore beyond primary radius");
            helper.getLevel().setBlock(lateralOut, Blocks.AIR.defaultBlockState(), 3);

            helper.getLevel().setBlock(lateralIn, ore.defaultBlockState(), 3);
            require(useDrill(player, titaniumDrill, clicked, Direction.NORTH).result() == ProspectResult.TRACES,
                    "Drill missed ore at primary radius boundary");
            helper.getLevel().setBlock(lateralIn, Blocks.AIR.defaultBlockState(), 3);

            // Config responsiveness check (restore defaults in finally)
            TFCMConfig.PROSPECTOR_DRILL_PRIMARY_RADIUS.set(1);
            TFCMConfig.PROSPECTOR_DRILL_SECONDARY_RADIUS.set(2);
            TFCMConfig.PROSPECTOR_DRILL_DISPLACEMENT.set(8);
            try {
                BlockPos cfgDepthIn = clicked.relative(Direction.SOUTH, 10);
                BlockPos cfgDepthOut = clicked.relative(Direction.SOUTH, 11);
                BlockPos cfgLatIn = clicked.relative(Direction.SOUTH, 8).relative(Direction.EAST, 1);
                BlockPos cfgLatOut = clicked.relative(Direction.SOUTH, 8).relative(Direction.EAST, 2);

                helper.getLevel().setBlock(cfgDepthOut, ore.defaultBlockState(), 3);
                require(useDrill(player, titaniumDrill, clicked, Direction.NORTH).result() == ProspectResult.NOTHING,
                        "Drill ignored configured secondary radius/displacement upper bound");
                helper.getLevel().setBlock(cfgDepthOut, Blocks.AIR.defaultBlockState(), 3);

                helper.getLevel().setBlock(cfgDepthIn, ore.defaultBlockState(), 3);
                require(useDrill(player, titaniumDrill, clicked, Direction.NORTH).result() == ProspectResult.TRACES,
                        "Drill ignored configured secondary radius/displacement boundary");
                helper.getLevel().setBlock(cfgDepthIn, Blocks.AIR.defaultBlockState(), 3);

                helper.getLevel().setBlock(cfgLatOut, ore.defaultBlockState(), 3);
                require(useDrill(player, titaniumDrill, clicked, Direction.NORTH).result() == ProspectResult.NOTHING,
                        "Drill ignored configured primary radius outer bound");
                helper.getLevel().setBlock(cfgLatOut, Blocks.AIR.defaultBlockState(), 3);

                helper.getLevel().setBlock(cfgLatIn, ore.defaultBlockState(), 3);
                require(useDrill(player, titaniumDrill, clicked, Direction.NORTH).result() == ProspectResult.TRACES,
                        "Drill ignored configured primary radius boundary");
                helper.getLevel().setBlock(cfgLatIn, Blocks.AIR.defaultBlockState(), 3);
            } finally {
                TFCMConfig.PROSPECTOR_DRILL_PRIMARY_RADIUS.set(primary);
                TFCMConfig.PROSPECTOR_DRILL_SECONDARY_RADIUS.set(secondary);
                TFCMConfig.PROSPECTOR_DRILL_DISPLACEMENT.set(displacement);
            }

            for (EquipmentMetal metal : EquipmentMetal.values()) {
                Item drill = item("tfcm", "metal/prospector_drill/" + metal.id());
                require(drill.getMaxDamage(drill.getDefaultInstance()) == metal.tier().getUses(),
                        "Drill durability does not match tier for " + metal.id());
                if (metal.tierLevel() >= 5) {
                    require(advancedAccuracy(drill, helper) == 100,
                            "Tier 5+ drill has false negatives: " + metal.id());
                }
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allCustomDimensionAndOptionalOresAggregateBySeries(GameTestHelper helper) {
        helper.succeedIf(() -> {
            TagKey<Block> prospectable = blockTag("tfc", "prospectable");
            for (Ore ore : Ore.values()) {
                Block representative = null;
                for (var block : TFCMBlocks.ORES.get(ore).values()) {
                    require(block.get().defaultBlockState().is(prospectable), "Custom ore is not prospectable: " + ore);
                    Block mapped = PropickItem.getRepresentative(block.get());
                    if (representative == null) representative = mapped;
                    require(mapped == representative, "A grade or host split the " + ore.id() + " series");
                }
            }
            require(PropickItem.getRepresentative(TFCMBlocks.ORES.get(Ore.NATIVE_PLATINUM).values().iterator()
                    .next().get()) != PropickItem.getRepresentative(TFCMBlocks.ORES.get(Ore.NATIVE_IRIDIUM).values()
                    .iterator().next().get()), "Different ore series were merged");

            for (var entry : TFCMBlocks.TFC_ORES.entrySet()) {
                Block block = entry.getValue().get();
                require(block.defaultBlockState().is(prospectable), "Dimension ore is not prospectable");
                String series = entry.getKey().replaceFirst("^(poor|normal|rich)_", "").replaceFirst("/.*$", "");
                String representativePath = TfcOre.UNGRADED.contains(series)
                        ? "ore/" + series + "/granite" : "ore/normal_" + series + "/granite";
                require(PropickItem.getRepresentative(block) == BuiltInRegistries.BLOCK.get(id("tfc", representativePath)),
                        "Dimension variant maps to wrong canonical TFC ore for " + entry.getKey());
            }

            boolean firmaLife = Boolean.getBoolean("tfcm.gametest.firmalife");
            require(TFCMBlocks.CHROMITE_ORES.isEmpty() != firmaLife, "Chromite registration differs from FirmaLife");
            Block chromiteRep = BuiltInRegistries.BLOCK.get(id("firmalife", "ore/normal_chromite/gabbro"));
            for (var block : TFCMBlocks.CHROMITE_ORES.values()) {
                require(block.get().defaultBlockState().is(prospectable), "Chromite is not prospectable");
                require(PropickItem.getRepresentative(block.get()) == chromiteRep,
                        "Chromite dimension variant maps to wrong canonical ore");
            }
        });
    }

    private static CraftingInput expectedAssembly(EquipmentMetal metal) {
        ItemStack head = stack("tfcm", "metal/prospector_drill_head/" + metal.id());
        ItemStack handle = tagStack("c", "handle/medium");
        if (metal == EquipmentMetal.COPPER) {
            ItemStack string = tagStack("c", "string/plant");
            return CraftingInput.of(2, 2, List.of(string.copy(), head, handle, string.copy()));
        }
        ItemStack rivet = tagStack("c", "rivets/" + metal.id());
        ItemStack glue = tagStack("c", "glue");
        if (metal.tierLevel() == 2) return CraftingInput.of(2, 2, List.of(rivet, head, handle, glue));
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

    private static ProspectObservation useDrill(ServerPlayer player, Item tool, BlockPos clicked, Direction face) {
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
        require(event != null, "Using the drill did not fire TFC's ProspectedEvent");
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
