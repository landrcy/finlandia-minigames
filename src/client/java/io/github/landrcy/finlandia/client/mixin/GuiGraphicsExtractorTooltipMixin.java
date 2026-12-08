package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.CustomTooltipRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Latches the active tooltip's {@link ItemStack} when deferred tooltips are scheduled and draws
 * themed animated Minecraft particles around the tooltip perimeter once text extraction finishes.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorTooltipMixin {

    @Shadow
    private Runnable deferredTooltip;

    @Inject(
            method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
            at = @At("HEAD")
    )
    private void finlandia$captureDirectItemTooltip(Font font, ItemStack stack, int x, int y, CallbackInfo ci) {
        CustomTooltipRenderer.armPendingStack(stack);
    }

    @Inject(
            method = "setTooltipForNextFrameInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;ZZ)V",
            at = @At("HEAD")
    )
    private void finlandia$latchDeferredTooltipStack(
            Font font,
            List<ClientTooltipComponent> components,
            int x,
            int y,
            ClientTooltipPositioner positioner,
            Identifier style,
            boolean focused,
            boolean extraFirstLineSpace,
            CallbackInfo ci
    ) {
        if (!components.isEmpty() && (this.deferredTooltip == null || focused)) {
            CustomTooltipRenderer.latchDeferredStack();
        }
    }

    @Inject(
            method = "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;Z)V",
            at = @At("TAIL")
    )
    private void finlandia$renderTooltipParticles(
            Font font,
            List<ClientTooltipComponent> components,
            int x,
            int y,
            ClientTooltipPositioner positioner,
            Identifier style,
            boolean extraFirstLineSpace,
            CallbackInfo ci
    ) {
        CustomTooltipRenderer.renderParticlesAndFinish((GuiGraphicsExtractor) (Object) this);
    }
}
