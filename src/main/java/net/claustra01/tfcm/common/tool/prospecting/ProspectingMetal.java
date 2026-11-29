package net.claustra01.tfcm.common.tool.prospecting;

import net.claustra01.tfcm.common.tool.ToolMetal;

public enum ProspectingMetal {
    COPPER("copper", 1),
    BISMUTH_BRONZE("bismuth_bronze", 2),
    BLACK_BRONZE("black_bronze", 2),
    BRONZE("bronze", 2),
    WROUGHT_IRON("wrought_iron", 3),
    STEEL("steel", 4),
    BLACK_STEEL("black_steel", 5),
    BLUE_STEEL("blue_steel", 6),
    RED_STEEL("red_steel", 6),
    INVAR(ToolMetal.INVAR),
    TITANIUM(ToolMetal.TITANIUM),
    NETHERITE(ToolMetal.NETHERITE),
    TUNGSTEN_STEEL(ToolMetal.TUNGSTEN_STEEL);

    private final String id;
    private final int tier;
    private final ToolMetal toolMetal;

    ProspectingMetal(String id, int tier) {
        this.id = id;
        this.tier = tier;
        toolMetal = null;
    }

    ProspectingMetal(ToolMetal toolMetal) {
        id = toolMetal.getSerializedName();
        tier = toolMetal.toolTier().level();
        this.toolMetal = toolMetal;
    }

    public String id() {
        return id;
    }

    public int tier() {
        return tier;
    }

    public boolean isTFCM() {
        return toolMetal != null;
    }

    public ToolMetal toolMetal() {
        return toolMetal;
    }
}
