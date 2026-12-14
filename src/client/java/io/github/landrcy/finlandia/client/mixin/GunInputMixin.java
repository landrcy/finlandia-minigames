package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.GunClientControls;
import io.github.landrcy.finlandia.gungame.FinlandiaGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts Left-Click ({@code startAttack} &amp; {@code continueAttack}) when holding any
 * {@link FinlandiaGunItem} so Left-Click fires your gun cleanly (and holds full-auto on M16A2!)
 * without ever punching entities or cracking blocks!
 */
@Mixin(Minecraft.class)
public abstract class GunInputMixin {

    @Shadow
    public LocalPlayer player;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void finlandia$interceptLeftClickShoot(CallbackInfoReturnable<Boolean> cir) {
        if (this.player == null) {
            return;
        }
        var held = this.player.getMainHandItem();
        if (FinlandiaGunItem.isGun(held)) {
            GunClientControls.onLeftClickPress((Minecraft) (Object) this);
            cir.setReturnValue(false);
            return;
        }
        if (io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem.isKatana(held)
                && !io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem.isKatanaDrawn(held)) {
            GunClientControls.onKatanaSheathedLeftClick((Minecraft) (Object) this);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void finlandia$interceptLeftClickHoldFullAuto(boolean leftClick, CallbackInfo ci) {
        if (this.player != null && FinlandiaGunItem.isGun(this.player.getMainHandItem())) {
            if (leftClick) {
                GunClientControls.onLeftClickHold((Minecraft) (Object) this);
            }
            ci.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void finlandia$interceptRightClickAdsForFirearms(CallbackInfo ci) {
        if (this.player == null) {
            return;
        }
        var held = this.player.getMainHandItem();
        if (held.getItem() instanceof FinlandiaGunItem gun && !gun.isDrawCharged()) {
            // Right-click on firearms is dedicated to silky-smooth client Hold-to-ADS without
            // vanilla repeating useItem()/itemUsed() hand-drop pops!
            ci.cancel();
            return;
        }
        if (io.github.landrcy.finlandia.gungame.FinlandiaMeleeWeaponItem.isKatana(held)
                && !this.player.isShiftKeyDown()
                && !this.player.getCooldowns().isOnCooldown(held)) {
            io.github.landrcy.finlandia.client.GunClientState.triggerLocalKatanaParry();
        }
    }
}
