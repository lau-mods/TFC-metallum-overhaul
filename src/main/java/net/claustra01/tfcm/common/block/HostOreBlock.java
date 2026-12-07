package net.claustra01.tfcm.common.block;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public final class HostOreBlock extends Block {
    private final String gradeKey;
    private final String baseOre;
    private final String host;
    private final ResourceLocation texture;

    public HostOreBlock(String oreVariantName, String host, String texture, Properties properties) {
        super(properties);
        if (oreVariantName.startsWith("poor_")) {
            this.gradeKey = "tfcm.ore.host.poor";
            this.baseOre = oreVariantName.substring("poor_".length());
        } else if (oreVariantName.startsWith("normal_")) {
            this.gradeKey = "tfcm.ore.host.normal";
            this.baseOre = oreVariantName.substring("normal_".length());
        } else if (oreVariantName.startsWith("rich_")) {
            this.gradeKey = "tfcm.ore.host.rich";
            this.baseOre = oreVariantName.substring("rich_".length());
        } else {
            this.gradeKey = "tfcm.ore.host";
            this.baseOre = oreVariantName;
        }
        this.host = host;
        this.texture = ResourceLocation.parse(texture);
    }

    @Override
    public MutableComponent getName() {
        return Component.translatable(gradeKey, hostName(), Component.translatable("tfcm.ore_name." + baseOre));
    }

    private Component hostName() {
        String path = texture.getPath();
        String blockPath = path.startsWith("block/") ? path.substring("block/".length()) : path;
        ResourceLocation byTexture = ResourceLocation.fromNamespaceAndPath(texture.getNamespace(), blockPath);
        if (BuiltInRegistries.BLOCK.containsKey(byTexture)) {
            return BuiltInRegistries.BLOCK.get(byTexture).getName();
        }
        ResourceLocation byHost = ResourceLocation.fromNamespaceAndPath(texture.getNamespace(), host);
        if (BuiltInRegistries.BLOCK.containsKey(byHost)) {
            return BuiltInRegistries.BLOCK.get(byHost).getName();
        }
        return Component.literal(titleCase(host));
    }

    private static String titleCase(String value) {
        String[] parts = value.split("_");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!builder.isEmpty()) builder.append(' ');
            builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return builder.isEmpty() ? value : builder.toString();
    }
}
