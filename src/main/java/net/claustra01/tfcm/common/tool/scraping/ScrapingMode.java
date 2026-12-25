package net.claustra01.tfcm.common.tool.scraping;

import java.util.Locale;

import net.claustra01.tfcm.TFCM;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public enum ScrapingMode {
    LINE,
    QUARTER,
    HALF,
    FULL;

    private final String id = name().toLowerCase(Locale.ROOT);
    private final TagKey<Item> tag = ItemTags.create(ResourceLocation.fromNamespaceAndPath(TFCM.MOD_ID, "scraping/" + id));

    public String id() {
        return id;
    }

    public TagKey<Item> tag() {
        return tag;
    }

    public static ScrapingMode fromTier(int tierLevel) {
        if (tierLevel <= 2) return LINE;
        if (tierLevel == 3) return QUARTER;
        if (tierLevel <= 5) return HALF;
        return FULL;
    }
}
