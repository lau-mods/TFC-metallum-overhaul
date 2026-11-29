package net.claustra01.tfcm.compat.survivorsbutchercraft;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;

import com.lance5057.butchercraft.items.ButcherKnifeItem;
import com.vomiter.survivorsbutchercraft.butchery.tool_alternative.ToolAlternative;
import com.vomiter.survivorsbutchercraft.common.registry.SBItems;
import com.vomiter.survivorsbutchercraft.util.ThreadLocalFlags;

import net.claustra01.tfcm.TFCM;
import net.claustra01.tfcm.common.tool.ToolMetal;
import net.claustra01.tfcm.common.tool.butchery.ButcheryToolType;
import net.claustra01.tfcm.config.TFCMConfig;
import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.items.ToolItem;
import net.dries007.tfc.util.Metal;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SurvivorsButchercraftCompat {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TFCM.MOD_ID);
    public static final Map<ToolMetal, Map<ButcheryToolType, DeferredItem<Item>>> TOOLS =
            new EnumMap<>(ToolMetal.class);

    static {
        for (ToolMetal metal : ToolMetal.values()) {
            if (!TFCMConfig.isMetalEnabled(metal.metal())) continue;
            Map<ButcheryToolType, DeferredItem<Item>> tools = new EnumMap<>(ButcheryToolType.class);
            for (ButcheryToolType type : ButcheryToolType.values()) {
                tools.put(type, ITEMS.register("metal/" + type.tool() + "/" + metal.getSerializedName(),
                        () -> createTool(type, metal)));
                ITEMS.registerSimpleItem("metal/" + type.head() + "/" + metal.getSerializedName(),
                        new Item.Properties().rarity(metal.rarity()));
            }
            TOOLS.put(metal, tools);
        }
    }

    private SurvivorsButchercraftCompat() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(SurvivorsButchercraftCompat::onCommonSetup);
    }

    private static Item createTool(ButcheryToolType type, ToolMetal metal) {
        var tier = metal.toolTier();
        return switch (type) {
            case BUTCHER_KNIFE -> {
                ThreadLocalFlags.tierThreadLocal.set(tier);
                try {
                    yield new ButcherKnifeItem(new Item.Properties().rarity(metal.rarity()).durability(tier.getUses()));
                } finally {
                    ThreadLocalFlags.tierThreadLocal.remove();
                }
            }
            case SKINNING_KNIFE -> new SwordItem(tier,
                    new Item.Properties().rarity(metal.rarity()).durability(tier.getUses())
                            .attributes(SwordItem.createAttributes(tier, 3, -2.4f)));
            case BONESAW -> new AxeItem(tier, new Item.Properties().rarity(metal.rarity())
                    .attributes(ToolItem.productAttributes(tier, 0.5f, -3)));
            case GUT_KNIFE -> new ToolItem(tier, TFCTags.Blocks.MINEABLE_WITH_KNIFE,
                    new Item.Properties().rarity(metal.rarity()).durability(tier.getUses())
                            .attributes(ToolItem.productAttributes(tier, 0.6f, -2)));
        };
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(SurvivorsButchercraftCompat::addIdealTools);
    }

    @SuppressWarnings("unchecked")
    private static void addIdealTools() {
        try {
            Field field = ToolAlternative.class.getDeclaredField("TOOL_MAP");
            field.setAccessible(true);
            Map<Item, Ingredient> idealTools = (Map<Item, Ingredient>) field.get(null);
            for (ButcheryToolType type : ButcheryToolType.values()) {
                Item representative = representative(type);
                Ingredient existing = idealTools.get(representative);
                if (existing == null) continue;
                Stream<ItemStack> added = TOOLS.values().stream()
                        .map(items -> items.get(type).get().getDefaultInstance());
                idealTools.put(representative,
                        Ingredient.of(Stream.concat(Arrays.stream(existing.getItems()), added)));
                Item butchercraftTool = ToolAlternative.SB_TOOL_TO_BC_TOOL.get(representative);
                if (butchercraftTool != null) {
                    for (Map<ButcheryToolType, DeferredItem<Item>> items : TOOLS.values()) {
                        ToolAlternative.SB_TOOL_TO_BC_TOOL.put(items.get(type).get(), butchercraftTool);
                    }
                }
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not extend Survivor's Butchery dedicated tool table", exception);
        }
    }

    private static Item representative(ButcheryToolType type) {
        return switch (type) {
            case BUTCHER_KNIFE -> SBItems.BUTCHER_KNIVES.get(Metal.WROUGHT_IRON).get();
            case SKINNING_KNIFE -> SBItems.SKINNING_KNIVES.get(Metal.WROUGHT_IRON).get();
            case BONESAW -> SBItems.BONESAWS.get(Metal.WROUGHT_IRON).get();
            case GUT_KNIFE -> SBItems.GUT_KNIVES.get(Metal.WROUGHT_IRON).get();
        };
    }
}
