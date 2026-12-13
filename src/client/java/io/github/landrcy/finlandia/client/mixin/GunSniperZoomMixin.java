package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.gungame.FinlandiaGunItem;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Provides clean tactical crouch-to-ADS scope zoom in first person when holding
 * a {@link FinlandiaGunItem.HoldStyle#SNIPER_RIFLE} (Barrett M82A1 .50 BMG ~2.4x)
 * or {@link FinlandiaGunItem.HoldStyle#RAILGUN} (Electromagnetic Railgun ~1.8x).
 */
@Mixin(AbstractClientPlayer.class)
public final class GunSniperZoomMixin {

    @Inject(method = "getFieldOfViewModifier(ZF)F", at = @At("RETURN"), cancellable = true)
    private void finlandia$applySniperCrouchScopeZoom(boolean firstPerson, float fovEffectScale, CallbackInfoReturnable<Float> cir) {
        if (!firstPerson) {
            return;
        }
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        if (!self.isShiftKeyDown()) {
            return;
        }
        ItemStack held = self.getMainHandItem();
        if (held.getItem() instanceof FinlandiaGunItem gun) {
            if (gun.getHoldStyle() == FinlandiaGunItem.HoldStyle.SNIPER_RIFLE) {
                cir.setReturnValue(cir.getReturnValue() * 0.42f);
            } else if (gun.getHoldStyle() == FinlandiaGunItem.HoldStyle.RAILGUN) {
                cir.setReturnValue(cir.getReturnValue() * 0.56f);
            }
        }
    }
}
