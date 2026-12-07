package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.PlayerFinderOverlayRenderer;
import io.github.landrcy.finlandia.client.ShopCostBadgeRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Injects right after vanilla {@link GuiGraphicsExtractor#itemCount} inside
 * {@code itemDecorations} to:
 * <ul>
 *   <li>Patch the tracked enemy player's live skin face &amp; compass needle onto the {@code Player Finder} compass</li>
 *   <li>Draw currency-colored, black-outlined cost badges in the corner of every Bed Wars shop display icon</li>
 * </ul>
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorCostBadgeMixin {

    @Inject(
            method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;itemCount(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void finlandia$renderShopCostBadge(Font font, ItemStack stack, int x, int y, String countOverride, CallbackInfo ci) {
        GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
        PlayerFinderOverlayRenderer.renderTargetFaceIfPresent(self, stack, x, y);
        ShopCostBadgeRenderer.renderCostBadgeIfPresent(self, stack, x, y);
    }
}
