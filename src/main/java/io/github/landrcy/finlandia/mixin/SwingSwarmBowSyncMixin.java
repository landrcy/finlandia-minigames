package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.swing.SwingEngine;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Synchronizes Swing Swarm clones' mini-bows with the player's own Bow release so drawing and releasing
 * a Bow fires your arrow AND your entire selected Swarm's arrows at the exact same tick &amp; power!
 */
@Mixin(BowItem.class)
public abstract class SwingSwarmBowSyncMixin {

    @Inject(method = "releaseUsing", at = @At("TAIL"))
    private void finlandia$syncSwarmBowRelease(
            ItemStack stack,
            Level level,
            LivingEntity entity,
            int timeLeft,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(entity instanceof ServerPlayer sp)) {
            return;
        }
        SwingEngine engine = FinlandiaMod.getArcadeManager().getSwingEngine();
        if (engine == null || !engine.isEnabled(sp.getUUID())) {
            return;
        }
        int usedTicks = ((BowItem) (Object) this).getUseDuration(stack, entity) - timeLeft;
        float power = BowItem.getPowerForTime(usedTicks);
        if (power >= 0.1f) {
            engine.getSwarmManager().onOwnerBowRelease(sl, sp, power);
            // Keep arrows replenished in Swing / Testing Grounds sandbox so Bow never runs dry
            if (sp.getInventory().countItem(Items.ARROW) < 16) {
                sp.getInventory().add(new ItemStack(Items.ARROW, 32));
            }
        }
    }
}
