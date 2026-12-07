package io.github.landrcy.finlandia.mixin;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Disables all vanilla advancement grants, toasts, and chat announcements on the Finlandia server.
 */
@Mixin(PlayerAdvancements.class)
public final class AdvancementSuppressMixin {

    @Inject(method = "award", at = @At("HEAD"), cancellable = true)
    private void finlandia$suppressAdvancements(
            AdvancementHolder holder,
            String criterion,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if ("minecraft".equals(holder.id().getNamespace())) {
            String path = holder.id().getPath();
            if (path.startsWith("story/")
                    || path.startsWith("nether/")
                    || path.startsWith("end/")
                    || path.startsWith("adventure/")
                    || path.startsWith("husbandry/")
                    || path.startsWith("recipes/")) {
                cir.setReturnValue(false);
            }
        }
    }
}
