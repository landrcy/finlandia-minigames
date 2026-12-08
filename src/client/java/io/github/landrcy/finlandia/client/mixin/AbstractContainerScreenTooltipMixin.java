package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.CustomTooltipRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures the currently hovered container slot's {@link net.minecraft.world.item.ItemStack}
 * so {@link CustomTooltipRenderer} can apply item-specific cube/octagon palettes and real
 * Minecraft particles (Fireball flames, Ender Pearl portal swirls, Sonic Boom sculk souls, etc.).
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenTooltipMixin {

    @Shadow
    protected Slot hoveredSlot;

    @Inject(method = "extractTooltip", at = @At("HEAD"))
    private void finlandia$captureHoveredContainerItem(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (this.hoveredSlot != null && this.hoveredSlot.hasItem()) {
            CustomTooltipRenderer.armPendingStack(this.hoveredSlot.getItem());
        }
    }
}
