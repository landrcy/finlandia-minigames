package io.github.landrcy.finlandia.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips rendering worn armor layers on invisible players (including third-person F5 view),
 * while leaving non-player mobs (such as Arbalist invisible-mob armor silhouettes) untouched.
 */
@Mixin(HumanoidArmorLayer.class)
public final class InvisiblePlayerArmorLayerMixin {

    @Inject(
            method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void finlandia$hideArmorOnInvisiblePlayer(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int lightCoords,
            HumanoidRenderState state,
            float yRot,
            float xRot,
            CallbackInfo ci
    ) {
        if (state instanceof AvatarRenderState && state.isInvisible) {
            boolean keepVisible = io.github.landrcy.finlandia.core.InvisibleArmorHelper.hasKeepArmorVisible(state.headEquipment)
                    || io.github.landrcy.finlandia.core.InvisibleArmorHelper.hasKeepArmorVisible(state.chestEquipment)
                    || io.github.landrcy.finlandia.core.InvisibleArmorHelper.hasKeepArmorVisible(state.legsEquipment)
                    || io.github.landrcy.finlandia.core.InvisibleArmorHelper.hasKeepArmorVisible(state.feetEquipment);
            if (!keepVisible) {
                ci.cancel();
            }
        }
    }
}
