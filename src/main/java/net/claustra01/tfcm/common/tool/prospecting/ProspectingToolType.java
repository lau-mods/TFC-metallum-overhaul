package net.claustra01.tfcm.common.tool.prospecting;

import java.util.List;

public enum ProspectingToolType {
    PROSPECTOR_HAMMER("prospector_hammer", 200, "double_ingots",
            List.of("punch_last", "shrink_not_last")),
    PROSPECTOR_DRILL("prospector_drill", 400, "tuyeres",
            List.of("punch_last", "hit_any", "hit_any")),
    MINERAL_PROSPECTOR("mineral_prospector", 200, "double_ingots",
            List.of("hit_last", "draw_not_last"));

    private final String tool;
    private final int metalAmount;
    private final String anvilInput;
    private final List<String> forgingRules;

    ProspectingToolType(String tool, int metalAmount, String anvilInput, List<String> forgingRules) {
        this.tool = tool;
        this.metalAmount = metalAmount;
        this.anvilInput = anvilInput;
        this.forgingRules = forgingRules;
    }

    public String tool() {
        return tool;
    }

    public String head() {
        return tool + "_head";
    }

    public int metalAmount() {
        return metalAmount;
    }

    public String anvilInput() {
        return anvilInput;
    }

    public List<String> forgingRules() {
        return forgingRules;
    }
}
