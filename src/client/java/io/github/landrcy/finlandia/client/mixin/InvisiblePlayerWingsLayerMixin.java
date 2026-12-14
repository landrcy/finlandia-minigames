package io.github.landrcy.finlandia.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Also hides Elytra wings on invisible players (consistent with hiding the CHEST equipment slot).
 */
@Mixin(WingsLayer.class)
public final class InvisiblePlayerWingsLayerMixin {

    @Inject(
            method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void finlandia$hideWingsOnInvisiblePlayer(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int lightCoords,
            HumanoidRenderState state,
            float yRot,
            float xRot,
            CallbackInfo ci
    ) {
        if (state instanceof AvatarRenderState && state.isInvisible) {
            if (!io.github.landrcy.finlandia.core.InvisibleArmorHelper.hasKeepArmorVisible(state.chestEquipment)) {
                ci.cancel();
            }
        }
    }
}
