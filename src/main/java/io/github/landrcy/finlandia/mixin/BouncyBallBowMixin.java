package io.github.landrcy.finlandia.mixin;

import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.core.BouncyBallHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/**
 * Allows any {@link BowItem} to load and fire Finlandia <b>Bouncy Balls</b> at higher velocity
 * for <b>1 full heart (2.0 HP)</b> with 3 wall bounces!
 */
@Mixin(BowItem.class)
public final class BouncyBallBowMixin {

    @Inject(method = "getAllSupportedProjectiles", at = @At("RETURN"), cancellable = true)
    private void finlandia$allowBouncyBallAmmo(CallbackInfoReturnable<Predicate<ItemStack>> cir) {
        Predicate<ItemStack> original = cir.getReturnValue();
        cir.setReturnValue(stack -> original.test(stack) || BedWarsShopCatalog.isBouncyBall(stack));
    }

    @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
    private void finlandia$shootBouncyBallFromBow(
            ItemStack bowStack,
            Level level,
            LivingEntity entity,
            int timeLeft,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!(entity instanceof Player player)) {
            return;
        }
        ItemStack ammo = player.getProjectile(bowStack);
        if (!BedWarsShopCatalog.isBouncyBall(ammo)) {
            return;
        }
        BowItem self = (BowItem) (Object) this;
        int used = self.getUseDuration(bowStack, entity) - timeLeft;
        float power = BowItem.getPowerForTime(used);
        if (power < 0.1f) {
            cir.setReturnValue(false);
            return;
        }
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer sp) {
            if (!sp.isCreative()) {
                ammo.shrink(1);
                if (ammo.isEmpty()) {
                    sp.getInventory().removeItem(ammo);
                }
                sp.containerMenu.broadcastChanges();
            }
            BouncyBallHelper.launchBowShot(serverLevel, sp, power, null, "finlandia_bw_entity");
            sp.awardStat(Stats.ITEM_USED.get(self));
        }
        cir.setReturnValue(true);
    }
}
