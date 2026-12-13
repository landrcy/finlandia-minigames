package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.GunClientState;
import io.github.landrcy.finlandia.gungame.FinlandiaGunItem;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Smooth Right-Click Hold Aim Down Sights (ADS) FOV zoom for every {@link FinlandiaGunItem}:
 * <ul>
 *   <li>SA-35 / Desert Eagle: crisp ~1.16× sidearm ADS focus</li>
 *   <li>M16A2 Rifle / Compound Bow: ~1.35× iron-sight / archer focus</li>
 *   <li>Electromagnetic Railgun: ~2.1× holographic optic zoom</li>
 *   <li>Barrett M82A1 .50 BMG: ~3.2× sniper scope zoom</li>
 * </ul>
 */
@Mixin(AbstractClientPlayer.class)
public final class GunSniperZoomMixin {

    @Inject(method = "getFieldOfViewModifier(ZF)F", at = @At("RETURN"), cancellable = true)
    private void finlandia$applyAdsZoom(boolean firstPerson, float fovEffectScale, CallbackInfoReturnable<Float> cir) {
        if (!firstPerson) {
            return;
        }
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        ItemStack held = self.getMainHandItem();
        if (!(held.getItem() instanceof FinlandiaGunItem gun)) {
            return;
        }
        float ads = GunClientState.getAdsBlend(self.getId(), 1.0f);
        if (ads > 0.002f) {
            float zoomMult = Mth.lerp(ads, 1.0f, gun.getAdsFovMultiplier());
            cir.setReturnValue(cir.getReturnValue() * zoomMult);
        }
    }
}
