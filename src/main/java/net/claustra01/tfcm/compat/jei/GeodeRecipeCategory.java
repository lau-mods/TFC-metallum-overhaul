package net.claustra01.tfcm.compat.jei;

import java.util.stream.Collectors;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.worldgen.GeodeDisplay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One YAML geode: the clusters grown inside it and where it generates. */
final class GeodeRecipeCategory implements IRecipeCategory<GeodeDisplay> {
    static final RecipeType<GeodeDisplay> TYPE = RecipeType.create(TFCM.MOD_ID, "geode", GeodeDisplay.class);

    private final IDrawable icon;

    GeodeRecipeCategory(IGuiHelper guiHelper) {
        icon = guiHelper.createDrawableItemStack(Items.AMETHYST_CLUSTER.getDefaultInstance());
    }

    @Override
    public RecipeType<GeodeDisplay> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("tfcm.jei.geode");
    }

    @Override
    public int getWidth() {
        return WorldgenLayout.WIDTH;
    }

    @Override
    public int getHeight() {
        return WorldgenLayout.ROW_HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GeodeDisplay geode, IFocusGroup focuses) {
        for (int index = 0; index < Math.min(geode.clusters().size(), WorldgenLayout.COLUMNS); index++) {
            builder.addOutputSlot(WorldgenLayout.column(index), WorldgenLayout.FIRST_Y)
                    .addItemStack(geode.clusters().get(index))
                    .setStandardSlotBackground();
        }
    }

    @Override
    public void draw(GeodeDisplay geode, IRecipeSlotsView view, GuiGraphics graphics, double mouseX, double mouseY) {
        String name = geode.clusters().stream().map(GeodeRecipeCategory::mineral).distinct()
                .collect(Collectors.joining(", "));
        WorldgenLayout.draw(graphics, name, geode.dimension(), geode.minY(), geode.maxY(), geode.rarity());
    }

    /** The mineral a cluster is made of, such as Amethyst; the cluster's own name if no mineral name is given. */
    private static String mineral(ItemStack cluster) {
        String key = cluster.getDescriptionId() + ".mineral";
        return I18n.exists(key) ? I18n.get(key) : cluster.getHoverName().getString();
    }
}
