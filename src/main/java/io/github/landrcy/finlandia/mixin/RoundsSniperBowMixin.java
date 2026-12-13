package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.rounds.RoundsGame;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enforces full-charge-only firing for the ROUNDS <b>Sniper Rifle</b> bow.
 */
@Mixin(BowItem.class)
public abstract class RoundsSniperBowMixin {

    @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
    private void finlandia$sniperFullChargeOnly(
            ItemStack stack,
            Level level,
            LivingEntity entity,
            int timeLeft,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (RoundsGame.isSniperBow(stack)) {
            int used = stack.getUseDuration(entity) - timeLeft;
            if (BowItem.getPowerForTime(used) < 1.0f) {
                if (entity instanceof ServerPlayer sp) {
                    SoundHelper.sendActionBar(
                            sp,
                            Component.literal("Sniper Rifle: draw fully before releasing!")
                                    .withStyle(ChatFormatting.RED)
                    );
                }
                cir.setReturnValue(false);
            }
        }
    }
}
