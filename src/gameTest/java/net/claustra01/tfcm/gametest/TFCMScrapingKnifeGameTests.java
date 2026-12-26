package net.claustra01.tfcm.gametest;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.common.tool.EquipmentMetal;
import net.claustra01.tfcm.common.tool.scraping.ScrapingKnifeItem;
import net.claustra01.tfcm.common.tool.scraping.ScrapingMode;
import net.dries007.tfc.common.blockentities.ScrapingBlockEntity;
import net.dries007.tfc.common.blocks.TFCBlocks;
import net.dries007.tfc.common.blocks.devices.ScrapingBlock;
import net.dries007.tfc.common.blocks.wood.Wood;
import net.dries007.tfc.common.component.forge.ForgeRule;
import net.dries007.tfc.common.component.forge.ForgingBonus;
import net.dries007.tfc.common.component.forge.ForgingBonusComponent;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.dries007.tfc.common.component.size.ItemSizeManager;
import net.dries007.tfc.common.component.size.Size;
import net.dries007.tfc.common.component.size.Weight;
import net.dries007.tfc.common.recipes.AdvancedShapedRecipe;
import net.dries007.tfc.common.recipes.AnvilRecipe;
import net.dries007.tfc.common.recipes.HeatingRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TFCM.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TFCMScrapingKnifeGameTests {
    private static final String BATCH = "tfcm_scraping";
    private static final List<ForgeRule> BLADE_RULES = List.of(
            ForgeRule.HIT_LAST, ForgeRule.DRAW_SECOND_LAST, ForgeRule.DRAW_THIRD_LAST);
    private static int playerSequence;

    private TFCMScrapingKnifeGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allThirteenScrapingKnivesAndBladesRegisterWithoutCeramicMolds(GameTestHelper helper) {
        helper.succeedIf(() -> {
            require(!BuiltInRegistries.ITEM.containsKey(id("tfcm", "ceramic/unfired_scraping_knife_blade_mold")),
                    "Unfired scraping knife ceramic mold must not be registered");
            require(!BuiltInRegistries.ITEM.containsKey(id("tfcm", "ceramic/scraping_knife_blade_mold")),
                    "Fired scraping knife ceramic mold must not be registered");
            require(helper.getLevel().getRecipeManager().getRecipes().stream()
                    .noneMatch(holder -> holder.id().getNamespace().equals(TFCM.MOD_ID)
                            && holder.id().getPath().contains("scraping_knife_blade_mold")),
                    "No scraping knife mold/knapping/casting recipes should exist");

            int count = 0;
            for (EquipmentMetal metal : EquipmentMetal.values()) {
                Item knife = item("tfcm", "metal/scraping_knife/" + metal.id());
                Item blade = item("tfcm", "metal/scraping_knife_blade/" + metal.id());
                require(knife instanceof ScrapingKnifeItem, "Expected ScrapingKnifeItem for " + metal.id());
                ScrapingMode expectedMode = ScrapingMode.fromTier(metal.tierLevel());
                require(((ScrapingKnifeItem) knife).mode() == expectedMode, "Wrong mode for " + metal.id());

                ItemStack knifeStack = knife.getDefaultInstance();
                ItemStack bladeStack = blade.getDefaultInstance();
                require(HeatCapability.getDefinition(knifeStack) != null
                        && HeatCapability.getDefinition(bladeStack) != null,
                        "Missing heat definition for " + metal.id());
                require(ItemSizeManager.getDefinition(knifeStack).size() == Size.LARGE
                        && ItemSizeManager.getDefinition(knifeStack).weight() == Weight.MEDIUM
                        && ItemSizeManager.getDefinition(bladeStack).size() == Size.LARGE
                        && ItemSizeManager.getDefinition(bladeStack).weight() == Weight.MEDIUM,
                        "Wrong size/weight for " + metal.id());
                require(knifeStack.is(itemTag("c", "tools/scraping_knife"))
                        && knifeStack.is(itemTag("c", "tools"))
                        && knifeStack.is(itemTag("tfc", "sharp_tools"))
                        && knifeStack.is(itemTag("tfc", "usable_on_tool_rack"))
                        && knifeStack.is(itemTag("tfc", "tools/" + metal.id()))
                        && knifeStack.is(expectedMode.tag()),
                        "Missing required tag for " + metal.id());
                require(!knifeStack.is(itemTag("c", "tools/knife")),
                        "Scraping knife must not be in c:tools/knife: " + metal.id());
                require(hasTooltipKey(knife, helper, "tfcm.tooltip.scraping_knife." + expectedMode.id()),
                        "Missing mode tooltip for " + metal.id());
                count += 2;
            }
            require(count == 26, "Expected 26 scraping knife items, found " + count);
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void allThirteenBladesForgeAssembleAndRemelt(GameTestHelper helper) {
        helper.succeedIf(() -> {
            for (EquipmentMetal metal : EquipmentMetal.values()) {
                AnvilRecipe anvil = (AnvilRecipe) recipe(helper, "tfcm",
                        "anvil/metal/scraping_knife_blade/" + metal.id());
                require(anvil.getRules().equals(BLADE_RULES), "Wrong anvil rules for " + metal.id());
                require(anvil.getMinTier() == metal.tierLevel() && anvil.shouldApplyForgingBonus(),
                        "Wrong anvil tier or bonus for " + metal.id());
                require(anvil.getInput().test(tagStack("c", "sheets/" + metal.id())),
                        "Wrong sheet input for " + metal.id());
                require(!hasRecipe(helper, "tfcm", "casting/" + metal.id() + "_scraping_knife_blade"),
                        "Casting recipe must not exist for " + metal.id());

                AdvancedShapedRecipe assembly = (AdvancedShapedRecipe) recipe(helper, "tfcm",
                        "crafting/metal/scraping_knife/" + metal.id());
                CraftingInput input = expectedAssembly(metal);
                require(assembly.getWidth() == input.width() && assembly.getHeight() == input.height(),
                        "Wrong assembly dimensions for " + metal.id());
                assertIngredients(assembly, input, metal.id());
                ItemStack blade = input.getItem(metal.tierLevel() <= 2 ? 1 : 4);
                ForgingBonusComponent.set(blade, ForgingBonus.PERFECT);
                require(assembly.matches(input, helper.getLevel()), "Assembly does not match for " + metal.id());
                ItemStack result = assembly.assemble(input, helper.getLevel().registryAccess());
                require(result.is(item("tfcm", "metal/scraping_knife/" + metal.id())),
                        "Assembly produced wrong item for " + metal.id());
                require(ForgingBonusComponent.get(result) == ForgingBonus.PERFECT,
                        "Forging bonus not copied for " + metal.id());

                ResourceLocation expectedFluid = id(metal.namespace(), "metal/" + metal.meltMetal());
                HeatingRecipe bladeHeat = (HeatingRecipe) recipe(helper, "tfcm",
                        "heating/metal/scraping_knife_blade/" + metal.id());
                var bladeFluid = bladeHeat.assembleFluid(stack("tfcm", "metal/scraping_knife_blade/" + metal.id()));
                require(bladeFluid.getAmount() == ScrapingKnifeItem.METAL_AMOUNT
                        && BuiltInRegistries.FLUID.getKey(bladeFluid.getFluid()).equals(expectedFluid),
                        "Wrong blade remelt for " + metal.id());

                HeatingRecipe knifeHeat = (HeatingRecipe) recipe(helper, "tfcm",
                        "heating/metal/scraping_knife/" + metal.id());
                ItemStack damaged = stack("tfcm", "metal/scraping_knife/" + metal.id());
                damaged.setDamageValue(damaged.getMaxDamage() / 2);
                var knifeFluid = knifeHeat.assembleFluid(damaged);
                int expectedAmount = (int) (ScrapingKnifeItem.METAL_AMOUNT
                        * (damaged.getMaxDamage() - damaged.getDamageValue()) / (float) damaged.getMaxDamage());
                require(knifeFluid.getAmount() == expectedAmount
                        && BuiltInRegistries.FLUID.getKey(knifeFluid.getFluid()).equals(expectedFluid),
                        "Wrong durability-adjusted knife remelt for " + metal.id());
            }
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void scrapingModesClearExpectedCellsConsumeDurabilityAndCompleteHide(GameTestHelper helper) {
        helper.succeedIf(() -> {
            ServerPlayer player = survivalPlayer(helper);
            BlockPos logPos = helper.absolutePos(new BlockPos(3, 2, 3));
            BlockPos hidePos = logPos.above();
            Block log = TFCBlocks.WOODS.get(Wood.OAK).get(Wood.BlockType.LOG).get();
            helper.getLevel().setBlock(logPos, log.defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), Block.UPDATE_ALL);

            Item soakedHide = item("tfc", "large_soaked_hide");
            Item scrapedHide = item("tfc", "large_scraped_hide");

            // LINE mode (copper): facing NORTH scrapes 4 cells along X
            ScrapingBlockEntity scraping = resetHide(helper, hidePos, soakedHide, false);
            player.setYRot(180f); // NORTH
            ItemStack copper = stack("tfcm", "metal/scraping_knife/copper");
            InteractionResult res1 = useKnife(player, copper, hidePos, 0.3f, 0.3f);
            require(res1.consumesAction(), "Copper line scrape failed");
            require(countScraped(scraping) == 4 && copper.getDamageValue() == 4,
                    "Copper line scrape should clear 4 cells and cost 4 durability, got "
                            + countScraped(scraping) + " / " + copper.getDamageValue());
            InteractionResult repeat = useKnife(player, copper, hidePos, 0.3f, 0.3f);
            require(repeat == InteractionResult.FAIL && copper.getDamageValue() == 4,
                    "Re-scraping already cleared line must FAIL without consuming durability");

            // QUARTER mode (wrought_iron, invar): scrapes 2x2 quadrant (4 cells)
            for (String m : List.of("wrought_iron", "invar")) {
                scraping = resetHide(helper, hidePos, soakedHide, false);
                ItemStack knife = stack("tfcm", "metal/scraping_knife/" + m);
                require(useKnife(player, knife, hidePos, 0.2f, 0.2f).consumesAction(),
                        "Quarter scrape failed for " + m);
                require(countScraped(scraping) == 4 && knife.getDamageValue() == 4,
                        "Quarter scrape mismatch for " + m + ": " + countScraped(scraping));
            }

            // HALF mode (steel, titanium): 2 clicks on opposite halves complete hide
            for (String m : List.of("steel", "titanium")) {
                scraping = resetHide(helper, hidePos, soakedHide, false);
                player.setYRot(180f); // NORTH
                ItemStack knife = stack("tfcm", "metal/scraping_knife/" + m);
                require(useKnife(player, knife, hidePos, 0.2f, 0.2f).consumesAction(),
                        "First half scrape failed for " + m);
                require(countScraped(scraping) == 8 && knife.getDamageValue() == 4 && !scraping.isComplete(),
                        "First half scrape mismatch for " + m + ": " + countScraped(scraping));
                require(useKnife(player, knife, hidePos, 0.7f, 0.2f).consumesAction(),
                        "Second half scrape failed for " + m);
                require(scraping.isComplete() && knife.getDamageValue() == 8
                        && scraping.getInventory().getStackInSlot(0).is(scrapedHide),
                        "Half scrapes did not complete hide for " + m);
            }

            // FULL mode (blue_steel, netherite, tungsten_steel): 1 click completes all 16 cells
            for (String m : List.of("blue_steel", "netherite", "tungsten_steel")) {
                scraping = resetHide(helper, hidePos, soakedHide, false);
                ItemStack knife = stack("tfcm", "metal/scraping_knife/" + m);
                require(useKnife(player, knife, hidePos, 0.5f, 0.5f).consumesAction(),
                        "Full scrape failed for " + m);
                require(scraping.isComplete() && countScraped(scraping) == 16 && knife.getDamageValue() == 4
                        && scraping.getInventory().getStackInSlot(0).is(scrapedHide),
                        "Full scrape mismatch for " + m);
            }

            // WAXED: PASS without scraping or damaging
            scraping = resetHide(helper, hidePos, soakedHide, true);
            ItemStack waxedKnife = stack("tfcm", "metal/scraping_knife/netherite");
            InteractionResult waxedRes = useKnife(player, waxedKnife, hidePos, 0.5f, 0.5f);
            require(waxedRes == InteractionResult.PASS && countScraped(scraping) == 0
                    && waxedKnife.getDamageValue() == 0,
                    "Waxed scraping block must be ignored by scraping knife");
        });
    }

    private static ScrapingBlockEntity resetHide(GameTestHelper helper, BlockPos pos, Item hide, boolean waxed) {
        helper.getLevel().removeBlockEntity(pos);
        helper.getLevel().setBlock(pos, TFCBlocks.SCRAPING.get().defaultBlockState()
                .setValue(ScrapingBlock.WAXED, waxed), Block.UPDATE_ALL);
        ScrapingBlockEntity entity = (ScrapingBlockEntity) helper.getLevel().getBlockEntity(pos);
        require(entity != null, "ScrapingBlockEntity was not created");
        entity.getInventory().setStackInSlot(0, hide.getDefaultInstance());
        entity.setAndUpdateSlots(0);
        return entity;
    }

    private static InteractionResult useKnife(ServerPlayer player, ItemStack stack, BlockPos pos, double lx, double lz) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setXRot(90f); // Look straight down so projected point matches hit point exactly
        Vec3 hit = new Vec3(pos.getX() + lx, pos.getY() + 0.0625, pos.getZ() + lz);
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(hit, Direction.UP, pos, false));
        return stack.useOn(context);
    }

    private static int countScraped(ScrapingBlockEntity entity) {
        return Integer.bitCount(entity.getScrapedPositions() & 0xFFFF);
    }

    private static CraftingInput expectedAssembly(EquipmentMetal metal) {
        ItemStack handle = tagStack("c", "handle/short");
        ItemStack blade = stack("tfcm", "metal/scraping_knife_blade/" + metal.id());
        ItemStack glue = tagStack("c", "glue");
        if (metal.tierLevel() <= 2) {
            ItemStack leather = tagStack("c", "leather/string");
            return CraftingInput.of(3, 2, List.of(handle.copy(), blade, handle, leather.copy(), glue, leather));
        }
        ItemStack rivet = tagStack("c", "rivets/" + metal.id());
        ItemStack ring = tagStack("c", "rings/" + metal.id());
        return CraftingInput.of(3, 3, List.of(rivet.copy(), ring, rivet, handle.copy(), blade, handle,
                ItemStack.EMPTY, glue, ItemStack.EMPTY));
    }

    private static void assertIngredients(CraftingRecipe recipe, CraftingInput expected, String metal) {
        List<Ingredient> ingredients = recipe.getIngredients();
        require(ingredients.size() == expected.size(), "Assembly size mismatch for " + metal);
        for (int slot = 0; slot < expected.size(); slot++) {
            ItemStack s = expected.getItem(slot);
            require(s.isEmpty() ? ingredients.get(slot).isEmpty() : ingredients.get(slot).test(s),
                    "Assembly ingredient mismatch at slot " + slot + " for " + metal);
        }
    }

    private static boolean hasTooltipKey(Item item, GameTestHelper helper, String key) {
        List<Component> tooltip = new ArrayList<>();
        item.appendHoverText(item.getDefaultInstance(), Item.TooltipContext.of(helper.getLevel()), tooltip,
                TooltipFlag.NORMAL);
        return tooltip.stream().anyMatch(c -> c.getContents() instanceof TranslatableContents tc
                && tc.getKey().equals(key));
    }

    private static ServerPlayer survivalPlayer(GameTestHelper helper) {
        String name = "tfcm-scraping-" + playerSequence++;
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name);
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), profile);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        return player;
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

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    private static void require(boolean value, String message) {
        if (!value) throw new GameTestAssertException(message);
    }
}
