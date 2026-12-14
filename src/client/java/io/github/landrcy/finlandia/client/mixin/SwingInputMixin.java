package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.SwingClientControls;
import io.github.landrcy.finlandia.client.SwingClientState;
import io.github.landrcy.finlandia.swing.SwingEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts Left-Click ({@code startAttack}/{@code continueAttack}) and Right-Click ({@code startUseItem})
 * when holding any <b>Swing</b> elastic tool so players can dual-arm swing and trigger morph powers smoothly
 * without ever breaking blocks or spamming vanilla punches!
 */
@Mixin(Minecraft.class)
public abstract class SwingInputMixin {

    @Shadow
    public LocalPlayer player;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void finlandia$interceptSwingLeftClick(CallbackInfoReturnable<Boolean> cir) {
        if (this.player != null && SwingClientState.isSwingEnabled()) {
            String toolId = SwingEngine.getSwingToolId(this.player.getMainHandItem());
            if (!toolId.isEmpty()) {
                SwingClientControls.onLeftClick((Minecraft) (Object) this, toolId);
                cir.setReturnValue(false);
            } else {
                // Mirror player Sword / Bow / Block swings onto selected Swarm clones!
                SwingClientControls.onNonToolLeftClick((Minecraft) (Object) this);
            }
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void finlandia$interceptSwingLeftHold(boolean leftClick, CallbackInfo ci) {
        if (this.player != null && SwingClientState.isSwingEnabled()) {
            if (SwingEngine.isSwingTool(this.player.getMainHandItem())) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void finlandia$interceptSwingRightClick(CallbackInfo ci) {
        if (this.player != null && SwingClientState.isSwingEnabled()) {
            String toolId = SwingEngine.getSwingToolId(this.player.getMainHandItem());
            if (!toolId.isEmpty()) {
                SwingClientControls.onRightClick((Minecraft) (Object) this, toolId);
                ci.cancel();
            }
        }
    }
}
