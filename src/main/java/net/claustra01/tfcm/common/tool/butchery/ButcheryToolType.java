package net.claustra01.tfcm.common.tool.butchery;

import java.util.List;

public enum ButcheryToolType {
    BUTCHER_KNIFE("butcher_knife", "butcher_knife_head", AssemblyFamily.KNIFE, "butchering_tools"),
    SKINNING_KNIFE("skinning_knife", "skinning_knife_head", AssemblyFamily.KNIFE, "skinning_tools"),
    BONESAW("bonesaw", "bonesaw_head", AssemblyFamily.SAW, "beheading_tools"),
    GUT_KNIFE("gut_knife", "gut_knife_head", AssemblyFamily.KNIFE, "gutting_tools");

    public static final List<String> FORGING_RULES = List.of("punch_last", "hit_second_last", "upset_third_last");

    private final String tool;
    private final String head;
    private final AssemblyFamily assemblyFamily;
    private final String processTag;

    ButcheryToolType(String tool, String head, AssemblyFamily assemblyFamily, String processTag) {
        this.tool = tool;
        this.head = head;
        this.assemblyFamily = assemblyFamily;
        this.processTag = processTag;
    }

    public String tool() {
        return tool;
    }

    public String head() {
        return head;
    }

    public AssemblyFamily assemblyFamily() {
        return assemblyFamily;
    }

    public String processTag() {
        return processTag;
    }

    public enum AssemblyFamily {
        KNIFE,
        SAW
    }
}
