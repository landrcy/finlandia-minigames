package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.CustomTooltipRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces vanilla's static tooltip background sprite with {@link CustomTooltipRenderer}'s
 * animated moving 3D cubes, geometric octagons, and item-themed glowing border frame.
 */
@Mixin(TooltipRenderUtil.class)
public abstract class TooltipRenderUtilMixin {

    @Inject(method = "extractTooltipBackground", at = @At("HEAD"), cancellable = true)
    private static void finlandia$renderCustomAnimatedBackground(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            Identifier style,
            CallbackInfo ci
    ) {
        CustomTooltipRenderer.renderBackground(graphics, x, y, width, height, style);
        ci.cancel();
    }
}
