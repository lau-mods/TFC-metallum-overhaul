package net.claustra01.tfcm.common.tool.prospecting;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

import net.claustra01.tfcm.config.TFCMConfig;
import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.items.PropickItem;
import net.dries007.tfc.common.items.ProspectResult;
import net.dries007.tfc.common.items.ToolItem;
import net.dries007.tfc.network.ProspectedPacket;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.util.events.ProspectedEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

public class ProspectorDrillItem extends ToolItem {
    public static final int METAL_AMOUNT = 400;
    public static final int COOLDOWN_TICKS = 30;
    private static final long PROSPECT_SEED_SALT = 1564454769121215456L;

    private final float falseNegativeChance;

    public ProspectorDrillItem(Tier tier, int tierLevel, Properties properties) {
        super(tier, TFCTags.Blocks.MINEABLE_WITH_PROPICK, properties);
        this.falseNegativeChance = 0.3f - Mth.clamp(tierLevel, 0, 5) * 0.06f;
    }

    public static Object2IntMap<Block> scanAreaFor(Level level, TagKey<Block> prospectTag,
            int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        Object2IntMap<Block> counts = new Object2IntOpenHashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            Block representative = PropickItem.getRepresentative(level.getBlockState(pos).getBlock());
            if (Helpers.isBlock(representative, prospectTag)) {
                counts.mergeInt(representative, 1, Integer::sum);
            }
        }
        return counts;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player instanceof ServerPlayer serverPlayer) {
            Level level = context.getLevel();
            BlockPos clickedPos = context.getClickedPos();
            BlockState clickedState = level.getBlockState(clickedPos);
            Direction direction = context.getClickedFace().getOpposite();

            int primary = TFCMConfig.PROSPECTOR_DRILL_PRIMARY_RADIUS.get();
            int secondary = TFCMConfig.PROSPECTOR_DRILL_SECONDARY_RADIUS.get();
            int displacement = TFCMConfig.PROSPECTOR_DRILL_DISPLACEMENT.get();

            int minX = clickedPos.getX() - primary;
            int maxX = clickedPos.getX() + primary;
            int minY = clickedPos.getY() - primary;
            int maxY = clickedPos.getY() + primary;
            int minZ = clickedPos.getZ() - primary;
            int maxZ = clickedPos.getZ() + primary;

            switch (direction) {
                case UP -> {
                    minY = clickedPos.getY() + displacement - secondary;
                    maxY = clickedPos.getY() + displacement + secondary;
                }
                case DOWN -> {
                    minY = clickedPos.getY() - displacement - secondary;
                    maxY = clickedPos.getY() - displacement + secondary;
                }
                case SOUTH -> {
                    minZ = clickedPos.getZ() + displacement - secondary;
                    maxZ = clickedPos.getZ() + displacement + secondary;
                }
                case NORTH -> {
                    minZ = clickedPos.getZ() - displacement - secondary;
                    maxZ = clickedPos.getZ() - displacement + secondary;
                }
                case EAST -> {
                    minX = clickedPos.getX() + displacement - secondary;
                    maxX = clickedPos.getX() + displacement + secondary;
                }
                case WEST -> {
                    minX = clickedPos.getX() - displacement - secondary;
                    maxX = clickedPos.getX() - displacement + secondary;
                }
            }

            SoundType soundType = clickedState.getSoundType(level, clickedPos, player);
            level.playSound(player, clickedPos, soundType.getHitSound(), SoundSource.PLAYERS,
                    soundType.getVolume(), soundType.getPitch());
            Helpers.damageItem(context.getItemInHand(), player, context.getHand());
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);

            Random random = new Random();
            random.setSeed(Helpers.hash(PROSPECT_SEED_SALT, clickedPos));

            Block target = clickedState.getBlock();
            ProspectResult result;
            if (Helpers.isBlock(target, TFCTags.Blocks.PROSPECTABLE)) {
                result = ProspectResult.FOUND;
            } else if (random.nextFloat() < falseNegativeChance) {
                result = ProspectResult.NOTHING;
            } else {
                Object2IntMap<Block> counts = scanAreaFor(level, TFCTags.Blocks.PROSPECTABLE,
                        minX, minY, minZ, maxX, maxY, maxZ);
                if (counts.isEmpty()) {
                    result = ProspectResult.NOTHING;
                } else {
                    List<Block> candidates = new ArrayList<>(counts.keySet());
                    target = candidates.get(random.nextInt(candidates.size()));
                    int found = counts.getOrDefault(target, 1);
                    if (found < 10) result = ProspectResult.TRACES;
                    else if (found < 20) result = ProspectResult.SMALL;
                    else if (found < 40) result = ProspectResult.MEDIUM;
                    else if (found < 80) result = ProspectResult.LARGE;
                    else result = ProspectResult.VERY_LARGE;
                }
            }

            NeoForge.EVENT_BUS.post(new ProspectedEvent(player, result, target));
            PacketDistributor.sendToPlayer(serverPlayer, new ProspectedPacket(target, result));
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (flag.isAdvanced()) {
            tooltip.add(Component.translatable("tfc.tooltip.propick.accuracy",
                    (int) (100f * (1f - falseNegativeChance))).withStyle(ChatFormatting.GRAY));
        }
    }
}
