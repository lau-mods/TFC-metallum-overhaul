package net.claustra01.tfcm.common.processing;

import java.util.Locale;

public enum ProcessingSeries {
    NATIVE_COPPER(SandPile.RED, "basalt", "andesite", "opal", "hematite", "tfc:metal/copper", 1080, true),
    NATIVE_GOLD(SandPile.YELLOW, "quartzite", "granite", "quartz", "native_silver", "tfc:metal/gold", 1060, true),
    HEMATITE(SandPile.RED, "quartzite", "shale", null, "sulfur", "tfc:metal/cast_iron", 1535, true),
    NATIVE_SILVER(SandPile.WHITE, "gneiss", "granite", "amethyst", "galena", "tfc:metal/silver", 961, true),
    CASSITERITE(SandPile.WHITE, "granite", "gneiss", "topaz", "monazite", "tfc:metal/tin", 230, true),
    BISMUTHINITE(SandPile.BLACK, "granite", "schist", "pyrite", "galena", "tfc:metal/bismuth", 270, true),
    GARNIERITE(SandPile.GREEN, "gabbro", "basalt", "opal", "limonite", "tfc:metal/nickel", 1453, true),
    MALACHITE(SandPile.GREEN, "limestone", "dolomite", "opal", "limonite", "tfc:metal/copper", 1080, true),
    MAGNETITE(SandPile.BLACK, "gabbro", "basalt", null, "hematite", "tfc:metal/cast_iron", 1535, true),
    LIMONITE(SandPile.BROWN, "claystone", "shale", "opal", "pyrolusite", "tfc:metal/cast_iron", 1535, true),
    SPHALERITE(SandPile.BROWN, "dolomite", "limestone", "amethyst", "galena", "tfc:metal/zinc", 420, true),
    TETRAHEDRITE(SandPile.BLACK, "schist", "dolomite", "pyrite", "sphalerite", "tfc:metal/copper", 1080, true),
    GALENA(SandPile.BLACK, "limestone", "dolomite", "amethyst", "sphalerite", "tfcm:metal/lead", 330, true),
    MAGNESITE(SandPile.WHITE, "dolomite", "gabbro", "opal", "limonite", "tfcm:metal/magnesium", 650, true),
    BAUXITE(SandPile.RED, "claystone", "shale", "sapphire", "hematite", "tfcm:metal/aluminum", 660, true),
    URANINITE(SandPile.BLACK, "granite", "gneiss", null, "galena", "tfcm:metal/uranium", 1130, true),
    CHROMITE(SandPile.BLACK, "gabbro", "basalt", "ruby", "cobaltite", "firmalife:metal/chromium", 1250, true),
    RUTILE(SandPile.RED, "gneiss", "schist", "sapphire", "hematite", "tfcm:metal/titanium", 1700, true),
    ZIRCON(SandPile.BROWN, "granite", "gneiss", "topaz", "monazite", "tfcm:metal/zirconium", 1855, true),
    COBALTITE(SandPile.BLACK, "gabbro", "schist", "pyrite", "sulfur", "tfcm:metal/cobalt", 1700, true),
    STIBNITE(SandPile.BLACK, "shale", "slate", "amethyst", "galena", "tfcm:metal/antimony", 630, true),
    NATIVE_PLATINUM(SandPile.BLACK, "gabbro", "basalt", null, "chromite", "tfcm:metal/platinum", 1730, true),
    WOLFRAMITE(SandPile.BLACK, "granite", "gneiss", "quartz", "cassiterite", "tfcm:metal/tungsten", 1535, true),
    PYROLUSITE(SandPile.BROWN, "limestone", "shale", null, "limonite", "tfcm:metal/manganese", 1246, true),
    MONAZITE(SandPile.WHITE, "granite", "gneiss", "quartz", "zircon", "tfcm:metal/neodymium", 1024, true),
    MOLYBDENITE(SandPile.BLACK, "granite", "gneiss", "quartz", "wolframite", "tfcm:metal/molybdenum", 1535, true),
    VANADINITE(SandPile.RED, "limestone", "dolomite", "topaz", "galena", "tfcm:metal/vanadium", 1700, true),
    BERYL(SandPile.WHITE, "granite", "gneiss", "emerald", "spodumene", "tfcm:metal/beryllium", 1287, true),
    THORIANITE(SandPile.BLACK, "granite", "gneiss", null, "galena", "tfcm:metal/thorium", 1750, true),
    NATIVE_IRIDIUM(SandPile.BLACK, "gabbro", "basalt", null, "native_platinum", "tfcm:metal/iridium", 1535, true),
    NATIVE_OSMIUM(SandPile.BLACK, "gabbro", "basalt", null, "native_platinum", "tfcm:metal/osmium", 1535, true),
    SPODUMENE(SandPile.WHITE, "granite", "gneiss", "topaz", "cassiterite", "tfcm:metal/lithium", 181, true),
    NATIVE_NAQUADAH(SandPile.BLACK, "gabbro", "basalt", null, "native_osmium", "tfcm:metal/naquadah", 2000, true),
    MITHRIL_MATRIX(SandPile.WHITE, "gneiss", "granite", "amethyst", "native_platinum", "tfcm:metal/mithril", 940, true),
    CINNABAR(SandPile.RED, "quartzite", "schist", "ruby", "sulfur", null, null, false, true),
    CRYOLITE(SandPile.WHITE, "granite", "gneiss", "topaz", "spodumene", null, null, false, true),
    GRAPHITE(SandPile.BLACK, "schist", "phyllite", "diamond", "hematite", null, null, false, true),
    SULFUR(SandPile.YELLOW, "tuff", "basalt", "pyrite", "hematite", null, null, false, true),
    BORAX(SandPile.WHITE, "granite", "gneiss", "topaz", "graphite", "tfcm:metal/boron", 2076,
            false, true),
    DESH(SandPile.BROWN, "basalt", "gabbro", "opal", "rutile", "tfcm:metal/desh", 1100, true),
    OSTRUM(SandPile.RED, "tuff", "basalt", "amethyst", "hematite", "tfcm:metal/ostrum", 1250, true),
    CALORITE(SandPile.RED, "basalt", "andesite", "ruby", "sulfur", "tfcm:metal/calorite", 1450, true);

    private final SandPile sand;
    private final String primaryRock;
    private final String secondaryRock;
    private final String gem;
    private final String byproduct;
    private final String recoveryFluid;
    private final Integer recoveryTemperature;
    private final boolean graded;
    private final boolean nonMetal;

    ProcessingSeries(SandPile sand, String primaryRock, String secondaryRock, String gem,
            String byproduct, String recoveryFluid, int recoveryTemperature, boolean graded) {
        this(sand, primaryRock, secondaryRock, gem, byproduct, recoveryFluid, recoveryTemperature,
                graded, false);
    }

    ProcessingSeries(SandPile sand, String primaryRock, String secondaryRock, String gem,
            String byproduct, String recoveryFluid, Integer recoveryTemperature, boolean graded,
            boolean nonMetal) {
        this.sand = sand;
        this.primaryRock = primaryRock;
        this.secondaryRock = secondaryRock;
        this.gem = gem;
        this.byproduct = byproduct;
        this.recoveryFluid = recoveryFluid;
        this.recoveryTemperature = recoveryTemperature;
        this.graded = graded;
        this.nonMetal = nonMetal;
    }

    public String powderItem() {
        return switch (this) {
            case CINNABAR, CRYOLITE -> "minecraft:redstone";
            case GRAPHITE, SULFUR, BISMUTHINITE, CASSITERITE, GARNIERITE, HEMATITE, LIMONITE, MAGNETITE, MALACHITE,
                    NATIVE_COPPER, NATIVE_GOLD, NATIVE_SILVER, SPHALERITE, TETRAHEDRITE -> "tfc:powder/" + id();
            default -> "tfcm:ore_processing/powder/" + id();
        };
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public SandPile sand() {
        return sand;
    }

    public String primaryRock() {
        return primaryRock;
    }

    public String secondaryRock() {
        return secondaryRock;
    }

    public String gem() {
        return gem;
    }

    public String byproduct() {
        return byproduct;
    }

    public boolean graded() {
        return graded;
    }

    public boolean nonMetal() {
        return nonMetal;
    }

    /** Only series with a recovery fluid have metal powder and pellet forms. */
    public boolean hasForm(ProcessingForm form) {
        return recoveryFluid != null || form == ProcessingForm.ROCKY_CHUNKS || form == ProcessingForm.CHUNKS
                || form == ProcessingForm.DIRTY_DUST;
    }

    public String recoveryFluid() {
        return recoveryFluid;
    }

    public int recoveryTemperature() {
        return recoveryTemperature;
    }
}
