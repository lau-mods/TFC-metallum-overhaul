package net.claustra01.tfcm.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import net.claustra01.tfcm.TFCM;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforgespi.locating.IModFile;

/**
 * Exposes TFCM's texture and language overrides for other mods (FirmaLife, TFC) in a TOP built-in client pack
 * so they always take precedence over mod_resources regardless of mod file load order.
 */
public final class AssetOverridePack extends AbstractPackResources {
    private static final Gson GSON = new Gson();
    private static final Map<String, List<String>> OVERRIDE_PREFIXES = Map.of(
            "firmalife", List.of("textures/item/metal/rod/", "lang/en_us.json"),
            "tfc", List.of("textures/item/metal/rod/", "textures/item/powder/"));

    private final IModFile modFile;
    private final byte[] metadata;

    private AssetOverridePack(PackLocationInfo location, IModFile modFile) {
        super(location);
        this.modFile = modFile;
        this.metadata = packMcmeta();
    }

    public static void addPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) return;
        var modFileInfo = ModList.get().getModFileById(TFCM.MOD_ID);
        if (modFileInfo == null) return;
        PackLocationInfo info = new PackLocationInfo(
                TFCM.MOD_ID + "_asset_overrides",
                Component.literal("TFCM Asset Overrides"),
                PackSource.BUILT_IN,
                Optional.empty());
        Pack pack = Pack.readMetaAndCreate(
                info,
                BuiltInPackSource.fixedResources(new AssetOverridePack(info, modFileInfo.getFile())),
                PackType.CLIENT_RESOURCES,
                new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack != null) {
            event.addRepositorySource(consumer -> consumer.accept(pack));
        }
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
        if (elements.length == 1 && PACK_META.equals(elements[0])) {
            return () -> new ByteArrayInputStream(metadata);
        }
        return null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.CLIENT_RESOURCES || !isOverride(location.getNamespace(), location.getPath())) {
            return null;
        }
        Path file = modFile.findResource("assets", location.getNamespace()).resolve(location.getPath());
        return Files.isRegularFile(file) ? () -> Files.newInputStream(file) : null;
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput resourceOutput) {
        if (type != PackType.CLIENT_RESOURCES || !OVERRIDE_PREFIXES.containsKey(namespace)) {
            return;
        }
        Path base = modFile.findResource("assets", namespace);
        Path dir = path.isEmpty() ? base : base.resolve(path);
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.filter(Files::isRegularFile).forEach(file -> {
                String relative = base.relativize(file).toString().replace('\\', '/');
                if (isOverride(namespace, relative)) {
                    ResourceLocation location = ResourceLocation.tryBuild(namespace, relative);
                    if (location != null) {
                        resourceOutput.accept(location, () -> Files.newInputStream(file));
                    }
                }
            });
        } catch (IOException ignored) {
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? OVERRIDE_PREFIXES.keySet() : Set.of();
    }

    @Override
    public void close() {
    }

    private static boolean isOverride(String namespace, String path) {
        List<String> prefixes = OVERRIDE_PREFIXES.get(namespace);
        if (prefixes == null) return false;
        for (String prefix : prefixes) {
            if (path.startsWith(prefix)) return true;
        }
        return false;
    }

    private static byte[] packMcmeta() {
        JsonObject pack = new JsonObject();
        pack.addProperty("pack_format", SharedConstants.getCurrentVersion().getPackVersion(PackType.CLIENT_RESOURCES));
        pack.addProperty("description", "TFCM texture and language overrides for TFC and FirmaLife");
        JsonObject root = new JsonObject();
        root.add("pack", pack);
        return GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
    }
}
