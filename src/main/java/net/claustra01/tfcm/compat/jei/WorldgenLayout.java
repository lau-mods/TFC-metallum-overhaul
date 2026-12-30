package net.claustra01.tfcm.compat.jei;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Two lines of location information, then two labelled rows of items. */
final class WorldgenLayout {
    static final int WIDTH = 170;
    static final int FIRST_Y = 30;
    static final int SECOND_Y = 58;
    static final int HEIGHT = SECOND_Y + 18;
    static final int ROW_HEIGHT = FIRST_Y + 18;
    static final int COLUMNS = 9;
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_GAP = 1;
    static final int RIGHT = 92;
    static final int LAST_X = column(COLUMNS - 1);
    private static final int COLOR = 0xFF404040;

    private WorldgenLayout() {}

    static int column(int index) {
        // JEI draws the standard background one pixel outside the item.
        return 1 + index * (SLOT_SIZE + SLOT_GAP);
    }

    static void draw(GuiGraphics graphics, String name, String dimension, int minY, int maxY, int rarity) {
        Component world = Component.translatableWithFallback(
                "tfcm.jei.ore_vein.dimension." + dimension.replace(':', '.'), dimension);
        Component frequency = Component.translatable("tfcm.jei.ore_vein.rarity", rarity);
        text(graphics, Component.literal(name), 0, 0, RIGHT - 4);
        text(graphics, world, RIGHT, 0, WIDTH - RIGHT);
        text(graphics, Component.translatable("tfcm.jei.ore_vein.y", minY, maxY), 0, 12, RIGHT - 4);
        text(graphics, frequency, RIGHT, 12, WIDTH - RIGHT);
        graphics.hLine(0, WIDTH - 1, 24, 0xFF999999);
    }

    static void text(GuiGraphics graphics, Component label, int x, int y, int width) {
        Font font = Minecraft.getInstance().font;
        int length = font.width(label);
        if (length <= width) {
            graphics.drawString(font, label, x, y, COLOR, false);
            return;
        }
        float scale = Math.max(.75f, (float) width / length);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, font.plainSubstrByWidth(label.getString(), Math.round(width / scale)), 0, 0, COLOR, false);
        graphics.pose().popPose();
    }
}
