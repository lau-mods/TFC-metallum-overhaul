package net.claustra01.tfcm.common.tool;

import java.util.Locale;
import java.util.function.Supplier;

import net.claustra01.tfcm.common.metal.Metal;
import net.claustra01.tfcm.config.TFCMConfig;
import net.dries007.tfc.util.registry.RegistryMetal;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

public enum EquipmentMetal {
    COPPER(() -> net.dries007.tfc.util.Metal.COPPER, 1, 1080, 648, 864, 2.857143f, null),
    BISMUTH_BRONZE(() -> net.dries007.tfc.util.Metal.BISMUTH_BRONZE, 2, 985, 591, 788, 2.857143f, null),
    BLACK_BRONZE(() -> net.dries007.tfc.util.Metal.BLACK_BRONZE, 2, 1070, 642, 856, 2.857143f, null),
    BRONZE(() -> net.dries007.tfc.util.Metal.BRONZE, 2, 950, 570, 760, 2.857143f, null),
    WROUGHT_IRON(() -> net.dries007.tfc.util.Metal.WROUGHT_IRON, 3, 1535, 921.00006f, 1228, 2.857143f, null),
    STEEL(() -> net.dries007.tfc.util.Metal.STEEL, 4, 1540, 924.00006f, 1232, 2.857143f, null),
    BLACK_STEEL(() -> net.dries007.tfc.util.Metal.BLACK_STEEL, 5, 1485, 891.00006f, 1188, 2.857143f, null),
    BLUE_STEEL(() -> net.dries007.tfc.util.Metal.BLUE_STEEL, 6, 1540, 924.00006f, 1232, 2.857143f, null),
    RED_STEEL(() -> net.dries007.tfc.util.Metal.RED_STEEL, 6, 1540, 924.00006f, 1232, 2.857143f, null),
    INVAR(() -> ToolMetal.INVAR, 3, 1250, 750, 1000, 3.3333335f, ToolMetal.INVAR),
    TITANIUM(() -> ToolMetal.TITANIUM, 5, 1700, 1020, 1360, 3.3333335f, ToolMetal.TITANIUM),
    NETHERITE(() -> ToolMetal.NETHERITE, 6, 1535, 921, 1228, 5, ToolMetal.NETHERITE),
    TUNGSTEN_STEEL(() -> ToolMetal.TUNGSTEN_STEEL, 7, 1535, 921, 1228, 5, ToolMetal.TUNGSTEN_STEEL);

    private final Supplier<RegistryMetal> metal;
    private final int tierLevel;
    private final float meltingPoint;
    private final float forgingTemperature;
    private final float weldingTemperature;
    private final float heatCapacity;
    private final ToolMetal toolMetal;

    EquipmentMetal(Supplier<RegistryMetal> metal, int tierLevel, float meltingPoint, float forgingTemperature,
            float weldingTemperature, float heatCapacity, ToolMetal toolMetal) {
        this.metal = metal;
        this.tierLevel = tierLevel;
        this.meltingPoint = meltingPoint;
        this.forgingTemperature = forgingTemperature;
        this.weldingTemperature = weldingTemperature;
        this.heatCapacity = heatCapacity;
        this.toolMetal = toolMetal;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public RegistryMetal metal() {
        return metal.get();
    }

    public Tier tier() {
        return metal().toolTier();
    }

    public Ingredient repairIngredient() {
        return Ingredient.of(TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("c", "ingots/" + id())));
    }

    public boolean isTFCM() {
        return toolMetal != null;
    }

    public Metal tfcmMetal() {
        return toolMetal != null ? toolMetal.metal() : null;
    }

    public boolean isEnabled() {
        return !isTFCM() || TFCMConfig.isMetalEnabled(toolMetal.metal());
    }

    public String namespace() {
        return isTFCM() ? "tfcm" : "tfc";
    }

    public String meltMetal() {
        return this == WROUGHT_IRON ? "cast_iron" : id();
    }

    public int tierLevel() {
        return tierLevel;
    }

    public float meltingPoint() {
        return meltingPoint;
    }

    public float forgingTemperature() {
        return forgingTemperature;
    }

    public float weldingTemperature() {
        return weldingTemperature;
    }

    public float heatCapacity() {
        return heatCapacity;
    }

    public float itemHeatCapacity(int metalAmount) {
        return isTFCM()
                ? toolMetal.metal().itemHeatCapacity(metalAmount)
                : heatCapacity * metalAmount / 100f;
    }

    public Rarity rarity() {
        return metal.get().rarity();
    }

    public boolean isCastable() {
        return this == COPPER || this == BISMUTH_BRONZE || this == BLACK_BRONZE || this == BRONZE;
    }
}
