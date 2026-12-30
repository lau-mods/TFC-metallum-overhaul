package net.claustra01.tfcm.gametest;

import java.nio.file.Files;
import java.nio.file.Path;

import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.common.metal.Metal;
import net.claustra01.tfcm.config.TFCMConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GlobalTestReporter;
import net.minecraft.gametest.framework.JUnitLikeTestReporter;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tfcm_m12_fresh")
@PrefixGameTestTemplate(false)
public final class TFCMFreshConfigGameTests {
    private static final String BATCH = "tfcm_fresh_config";

    static {
        StructureUtils.testStructuresDir = System.getProperty("tfcm.gametest.structures");
    }

    private TFCMFreshConfigGameTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void configureReport(net.minecraft.server.level.ServerLevel level) throws Exception {
        String reportPath = System.getProperty("tfcm.gametest.freshConfigReport");
        if (reportPath == null) return;
        Path report = Path.of(reportPath);
        Files.createDirectories(report.getParent());
        GlobalTestReporter.replaceWith(new JUnitLikeTestReporter(report.toFile()));
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void generatedConfigListsAcceptedIdsAndAppliesDefaults(GameTestHelper helper) {
        helper.succeedIf(() -> {
            try {
                String config = Files.readString(FMLPaths.CONFIGDIR.get().resolve("tfcm-common.toml"))
                        .replace("\r\n", "\n");
                require(config.contains("#" + TFCMConfig.listComment("Accepted metal IDs:", TFCMConfig.metalIds())
                        .replace("\n", "\n#")),
                        "The complete grouped metal ID comment is missing");
                require(config.contains("#" + TFCMConfig.listComment("Accepted ore IDs:", TFCMConfig.oreIds())
                        .replace("\n", "\n#")),
                        "The complete grouped ore ID comment is missing");
                require(config.contains("enableCustomVeinGeneration = true\n\n#Content is disabled")
                        && config.contains("disabledMetals = [\"desh\", \"ostrum\", \"calorite\", \"etrium\", "
                                + "\"refined_obsidian\", \"refined_glowstone\", \"draconium\", \"awakened_draconium\"]\n\n#Unknown IDs are ignored.")
                        && config.contains("disabledOres = [\"desh\", \"ostrum\", \"calorite\"]\n\n#Extra host rocks")
                        && config.contains("prospectorDrillPrimaryRadius = 3\n\n#The secondary")
                        && config.contains("prospectorDrillSecondaryRadius = 12\n\n#The centre")
                        && config.contains("prospectorDrillDisplacement = 10"),
                        "Config entries are not separated by blank lines or missing drill defaults");
                for (Metal metal : java.util.List.of(Metal.REFINED_OBSIDIAN, Metal.REFINED_GLOWSTONE,
                        Metal.DRACONIUM, Metal.AWAKENED_DRACONIUM)) {
                    require(!TFCMConfig.isMetalEnabled(metal)
                            && !BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("tfcm:metal/ingot/" + metal.id()))
                            && !BuiltInRegistries.FLUID.containsKey(ResourceLocation.parse("tfcm:metal/" + metal.id())),
                            "Disabled metal registered: " + metal.id());
                }
                for (String ore : java.util.List.of("desh", "ostrum", "calorite")) {
                    require(!TFCMConfig.isOreEnabled(ore), "Unexpected default ore: " + ore);
                    for (String grade : java.util.List.of("small", "poor", "normal", "rich")) {
                        require(!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("tfcm:ore/" + grade + "_" + ore)),
                                "Disabled ore registered: " + grade + "_" + ore);
                    }
                }
                require(config.contains("netherrack=minecraft:block/netherrack")
                        && config.contains("end_stone=minecraft:block/end_stone")
                        && TFCMConfig.oreHosts().equals(java.util.Map.of(
                                "netherrack", "minecraft:block/netherrack",
                                "end_stone", "minecraft:block/end_stone")),
                        "Default oreHosts config is missing");
                for (String name : java.util.List.of(
                        "overworld.yaml", "minecraft/the_nether.yaml", "minecraft/the_end.yaml")) {
                    require(Files.isRegularFile(FMLPaths.CONFIGDIR.get().resolve("tfcm/" + name)),
                            "The default worldgen file was not created: " + name);
                }
                require(TFCMConfig.isMetalEnabled(Metal.LEAD) && TFCMConfig.isOreEnabled("galena"),
                        "A generated comment disabled content");
                require(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("tfcm:metal/ingot/lead"))
                        && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("tfcm:ore/normal_galena")),
                        "Fresh config did not preserve content");
            } catch (Exception exception) {
                throw new GameTestAssertException("Could not inspect Common Config: " + exception.getMessage());
            }
        });
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
