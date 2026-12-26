package net.claustra01.tfcm.common.tool.scraping;

import java.util.List;

import net.dries007.tfc.common.blockentities.ScrapingBlockEntity;
import net.dries007.tfc.common.blocks.devices.ScrapingBlock;
import net.dries007.tfc.util.Helpers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class ScrapingKnifeItem extends TieredItem {
    public static final int METAL_AMOUNT = 200;
    public static final int DURABILITY_COST = 4;
    private static final Vec3 PLANE_NORMAL = new Vec3(0.0, 1.0, 0.0);

    private final ScrapingMode mode;

    public ScrapingKnifeItem(Tier tier, ScrapingMode mode, Properties properties) {
        super(tier, properties);
        this.mode = mode;
    }

    public ScrapingMode mode() {
        return mode;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!(level.getBlockEntity(pos) instanceof ScrapingBlockEntity scraping)
                || state.getValue(ScrapingBlock.WAXED)
                || scraping.isComplete()) {
            return InteractionResult.PASS;
        }

        ItemStack stack = context.getItemInHand();
        ScrapingMode activeMode = resolveMode(stack);

        Vec3 rayPoint = context.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        Vec3 look = player.getLookAngle();
        double denom = look.dot(PLANE_NORMAL);
        Vec3 point = Math.abs(denom) > 1e-6
                ? rayPoint.subtract(look.scale(rayPoint.dot(PLANE_NORMAL) / denom))
                : rayPoint;
        float px = (float) Mth.clamp(point.x, 0.0, 0.9999);
        float pz = (float) Mth.clamp(point.z, 0.0, 0.9999);

        boolean scraped = applyScrape(scraping, activeMode, player.getDirection(), px, pz);
        if (!scraped) {
            return InteractionResult.FAIL;
        }

        stack.hurtAndBreak(DURABILITY_COST, player, LivingEntity.getSlotForHand(context.getHand()));
        if (level instanceof ServerLevel server) {
            ItemStack hide = scraping.getInventory().getStackInSlot(0);
            server.sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, hide),
                    pos.getX() + px,
                    pos.getY() + 0.0625,
                    pos.getZ() + pz,
                    2,
                    Helpers.triangle(level.random) / 2.0,
                    level.random.nextDouble() / 4.0,
                    Helpers.triangle(level.random) / 2.0,
                    0.15);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private ScrapingMode resolveMode(ItemStack stack) {
        if (stack.is(ScrapingMode.FULL.tag())) return ScrapingMode.FULL;
        if (stack.is(ScrapingMode.HALF.tag())) return ScrapingMode.HALF;
        if (stack.is(ScrapingMode.QUARTER.tag())) return ScrapingMode.QUARTER;
        if (stack.is(ScrapingMode.LINE.tag())) return ScrapingMode.LINE;
        return mode;
    }

    private static boolean applyScrape(ScrapingBlockEntity scraping, ScrapingMode mode, Direction facing,
            float px, float pz) {
        boolean scraped = false;
        switch (mode) {
            case LINE -> {
                boolean alongX = facing == Direction.NORTH || facing == Direction.SOUTH;
                for (float i = 0f; i < 1f; i += 0.25f) {
                    scraped |= alongX ? scraping.onClicked(i, pz) : scraping.onClicked(px, i);
                }
            }
            case QUARTER -> {
                float qx = px < 0.5f ? 0f : 0.5f;
                float qz = pz < 0.5f ? 0f : 0.5f;
                scraped |= scraping.onClicked(qx, qz);
                scraped |= scraping.onClicked(qx + 0.25f, qz);
                scraped |= scraping.onClicked(qx, qz + 0.25f);
                scraped |= scraping.onClicked(qx + 0.25f, qz + 0.25f);
            }
            case HALF -> {
                boolean alongX = facing == Direction.NORTH || facing == Direction.SOUTH;
                if (alongX) {
                    float hx = px < 0.5f ? 0f : 0.5f;
                    for (float i = 0f; i < 1f; i += 0.25f) {
                        scraped |= scraping.onClicked(hx, i);
                        scraped |= scraping.onClicked(hx + 0.25f, i);
                    }
                } else {
                    float hz = pz < 0.5f ? 0f : 0.5f;
                    for (float i = 0f; i < 1f; i += 0.25f) {
                        scraped |= scraping.onClicked(i, hz);
                        scraped |= scraping.onClicked(i, hz + 0.25f);
                    }
                }
            }
            case FULL -> {
                for (float x = 0f; x < 1f; x += 0.25f) {
                    for (float z = 0f; z < 1f; z += 0.25f) {
                        scraped |= scraping.onClicked(x, z);
                    }
                }
            }
        }
        return scraped;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tfcm.tooltip.scraping_knife." + mode.id()).withStyle(ChatFormatting.GRAY));
    }
}
