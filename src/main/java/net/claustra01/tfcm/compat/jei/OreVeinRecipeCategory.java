package net.claustra01.tfcm.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.worldgen.VeinDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** One YAML vein: its ore names, the rock it replaces, the weighted ores it places there and its indicator. */
final class OreVeinRecipeCategory implements IRecipeCategory<VeinDisplay> {
    static final RecipeType<VeinDisplay> TYPE = RecipeType.create(TFCM.MOD_ID, "ore_vein", VeinDisplay.class);

    private final IDrawable icon;

    OreVeinRecipeCategory(IGuiHelper guiHelper) {
        icon = guiHelper.createDrawableItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("tfc", "metal/propick/wrought_iron")).getDefaultInstance());
    }

    @Override
    public RecipeType<VeinDisplay> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("tfcm.jei.ore_vein");
    }

    @Override
    public int getWidth() {
        return WorldgenLayout.WIDTH;
    }

    @Override
    public int getHeight() {
        return WorldgenLayout.HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, VeinDisplay vein, IFocusGroup focuses) {
        builder.addInputSlot(WorldgenLayout.LAST_X, WorldgenLayout.SECOND_Y)
                .addItemStacks(vein.rocks()).setStandardSlotBackground();
        for (int index = 0; index < Math.min(vein.ores().size(), WorldgenLayout.COLUMNS); index++) {
            VeinDisplay.Ore ore = vein.ores().get(index);
            builder.addOutputSlot(WorldgenLayout.column(index), WorldgenLayout.FIRST_Y)
                    .addItemStacks(ore.stacks())
                    .setStandardSlotBackground()
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(
                            "tfcm.jei.ore_vein.chance", SluiceRecipeCategory.percent(ore.chance()))));
        }
        vein.indicator().filter(indicator -> !indicator.stacks().isEmpty()).ifPresent(indicator -> builder
                .addOutputSlot(WorldgenLayout.column(0), WorldgenLayout.SECOND_Y)
                .addItemStacks(indicator.stacks())
                .setStandardSlotBackground()
                .addRichTooltipCallback((view, tooltip) -> {
                    tooltip.add(Component.translatable("tfcm.jei.ore_vein.indicator"));
                    tooltip.add(indicator.rarity() > 0
                            ? Component.translatable("tfcm.jei.ore_vein.indicator.surface",
                                    indicator.rarity(), indicator.depth())
                            : Component.translatable("tfcm.jei.ore_vein.indicator.no_surface"));
                    if (indicator.undergroundCount() > 0) tooltip.add(Component.translatable(
                            "tfcm.jei.ore_vein.indicator.underground",
                            indicator.undergroundCount(), indicator.undergroundRarity()));
                }));
    }

    @Override
    public void draw(VeinDisplay vein, IRecipeSlotsView view, GuiGraphics graphics, double mouseX, double mouseY) {
        WorldgenLayout.draw(graphics, Language.getInstance().getOrDefault(vein.name()), vein.dimension(),
                vein.minY(), vein.maxY(), vein.rarity());

        Font font = Minecraft.getInstance().font;
        Component spawnIn = Component.translatable("tfcm.jei.ore_vein.spawn_in");
        int labelRight = WorldgenLayout.LAST_X - 5;
        int labelWidth = Math.min(font.width(spawnIn), labelRight - WorldgenLayout.column(1));
        WorldgenLayout.text(graphics, spawnIn, labelRight - labelWidth,
                WorldgenLayout.SECOND_Y + (16 - font.lineHeight) / 2, labelWidth);

        graphics.pose().pushPose();
        graphics.pose().scale(.5f, .5f, 1);
        for (int index = 0; index < Math.min(vein.ores().size(), WorldgenLayout.COLUMNS); index++) {
            String text = SluiceRecipeCategory.percent(vein.ores().get(index).chance()) + "%";
            graphics.drawString(font, text, (WorldgenLayout.column(index) + 8) * 2 - font.width(text) / 2,
                    (WorldgenLayout.FIRST_Y + 19) * 2, 0xFF555555, false);
        }
        graphics.pose().popPose();
    }
}
