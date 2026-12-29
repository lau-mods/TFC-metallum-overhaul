package net.claustra01.tfcm.common.ore;

import java.util.Locale;

public enum Ore {
    NATIVE_PLATINUM(true),
    NATIVE_NAQUADAH(true),
    NATIVE_IRIDIUM(true),
    NATIVE_OSMIUM(true),
    RUTILE(true),
    COBALTITE(true),
    SPODUMENE(true),
    BAUXITE(true),
    GALENA(true),
    URANINITE(true),
    MITHRIL_MATRIX(true),
    STIBNITE(true),
    WOLFRAMITE(true),
    THORIANITE(true),
    MAGNESITE(true),
    ZIRCON(true),
    PYROLUSITE(true),
    MONAZITE(true),
    MOLYBDENITE(true),
    VANADINITE(true),
    BERYL(true),
    DESH(true),
    OSTRUM(true),
    CALORITE(true),
    FLUORITE(false),
    APATITE(false),
    QUARTZ(false),
    ROSE_QUARTZ(false);

    private final boolean graded;

    Ore(boolean graded) {
        this.graded = graded;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean graded() {
        return graded;
    }

    public String itemName(OreGrade grade) {
        return grade == null ? id() : grade.id() + "_" + id();
    }
}
