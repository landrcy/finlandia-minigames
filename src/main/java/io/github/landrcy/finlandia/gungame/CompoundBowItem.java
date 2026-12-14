package io.github.landrcy.finlandia.gungame;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * <b>Tactical Compound Bow</b> — Silent draw-charge carbon cam bow with 4-stage pullback animation
 * firing physical sticky broadhead arrows! Hold Right-Click to draw &amp; release (or Left-Click) to shoot.
 */
public final class CompoundBowItem extends FinlandiaGunItem {

    public static final int MAX_AMMO = 12;
    public static final double RANGE = 78.0;
    public static final int FIRE_COOLDOWN_TICKS = 9;
    public static final int RELOAD_COOLDOWN_TICKS = 28;
    public static final float BODY_DAMAGE = 10.0f;
    public static final float HEADSHOT_DAMAGE = 17.0f;
    public static final float RECOIL_PITCH_DEG = 1.0f;
    public static final float RECOIL_VISUAL_STRENGTH = 0.75f;
    public static final int FULL_DRAW_TICKS = 12;

    public CompoundBowItem(Properties properties) {
        super(
                properties,
                "Compound Bow",
                HoldStyle.COMPOUND_BOW,
                MAX_AMMO,
                RANGE,
                FIRE_COOLDOWN_TICKS,
                RELOAD_COOLDOWN_TICKS,
                BODY_DAMAGE,
                HEADSHOT_DAMAGE,
                RECOIL_PITCH_DEG,
                RECOIL_VISUAL_STRENGTH,
                () -> FinlandiaSounds.COMPOUND_BOW_FIRE,
                () -> FinlandiaSounds.COMPOUND_BOW_RELOAD,
                0.72f
        );
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        if (getAmmo(stack) <= 0) {
            if (level instanceof ServerLevel sl) {
                performReload(sl, player, stack);
            }
            return InteractionResult.CONSUME;
        }
        player.startUsingItem(hand);
        if (level instanceof ServerLevel sl) {
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.CROSSBOW_LOADING_START.value(), SoundSource.PLAYERS, 0.35f, 1.45f);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        int usedTicks = getUseDuration(stack, entity) - timeLeft;
        if (usedTicks < 2) {
            return false;
        }
        float charge = Mth.clamp(usedTicks / (float) FULL_DRAW_TICKS, 0.35f, 1.0f);
        if (level instanceof ServerLevel sl) {
            performServerShot(sl, player, stack, player.getUsedItemHand(), true, charge);
        } else {
            notifyLocalShot(player.getId(), getRecoilVisualStrength() * 0.65f);
        }
        return true;
    }

    @Override
    public ItemStack createLoadedGunStack() {
        return createLoadedStack();
    }

    public static ItemStack createLoadedStack() {
        ItemStack stack = new ItemStack(FinlandiaItems.COMPOUND_BOW);
        FinlandiaItems.COMPOUND_BOW.refillAmmo(stack);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Tactical Compound Bow")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Silent Draw-Charge Carbon Bow • Sticky Broadhead Arrows")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Hold Right-Click: Draw & Release to Fire • Left-Click: Quick-Shot • R: Restock")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        return stack;
    }
}
