package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.GunScopeHudRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses the bulky vanilla Minecraft '+' crosshair while looking through a clean full-screen
 * sniper/railgun scope or aiming down 3D iron sights (where a crisp fiber-optic pip replaces it).
 */
@Mixin(Hud.class)
public abstract class GunCrosshairMixin {

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void finlandia$hideCrosshairWhileAds(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        float pt = deltaTracker != null ? deltaTracker.getGameTimeDeltaPartialTick(true) : 1.0f;
        if (GunScopeHudRenderer.shouldHideVanillaCrosshair(mc, pt)) {
            ci.cancel();
        }
    }
}
