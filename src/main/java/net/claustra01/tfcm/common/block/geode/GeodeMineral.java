package net.claustra01.tfcm.common.block.geode;

import net.neoforged.fml.ModList;

public enum GeodeMineral {
    QUARTZ("quartz", "tfcm:gem/cut_quartz"),
    AMETHYST("amethyst", "tfc:gem/amethyst"),
    CERTUS_QUARTZ("certus_quartz", "tfcm:gem/certus_quartz");

    public static final int CLUSTER_DROP_COUNT = 2;

    private final String id;
    private final String clusterDrop;

    GeodeMineral(String id, String clusterDrop) {
        this.id = id;
        this.clusterDrop = clusterDrop;
    }

    public boolean enabled() {
        return this != CERTUS_QUARTZ || ModList.get().isLoaded("ae2");
    }

    public String id() {
        return id;
    }

    public String clusterDrop() {
        return clusterDrop;
    }
}
