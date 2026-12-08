package io.github.landrcy.finlandia.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.landrcy.finlandia.client.AdminPanelScreen;
import io.github.landrcy.finlandia.client.ClientAdminState;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts the {@code P} key ONLY when the server has authorized this client via
 * {@link ClientAdminState#isAdmin()}, opening the secret Finlandia Admin Panel focused
 * on the player's current game and suppressing vanilla Social Interactions cleanly.
 *
 * <p>For non-OP players, {@link ClientAdminState#isAdmin()} is {@code false} and this
 * mixin does nothing at all, keeping the panel completely invisible and vanilla-safe.</p>
 */
@Mixin(Minecraft.class)
public abstract class AdminPanelKeybindMixin {

    @Unique
    private boolean finlandia$wasAdminPDown = false;

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void finlandia$handleSecretAdminKey(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        boolean pDown = InputConstants.isKeyDown(InputConstants.KEY_P);

        if (!ClientAdminState.isAdmin() || mc.player == null || mc.gui.screen() != null) {
            finlandia$wasAdminPDown = pDown;
            return;
        }

        boolean triggered = false;
        // If Social Interactions is still bound to default P, consume its buffered click too
        // so quick sub-tick taps never slip past or trigger the vanilla Social Interactions screen!
        if (mc.options.keySocialInteractions.isDefault()) {
            while (mc.options.keySocialInteractions.consumeClick()) {
                triggered = true;
            }
        }
        if (pDown && !finlandia$wasAdminPDown) {
            triggered = true;
            while (mc.options.keySocialInteractions.consumeClick()) {
                // Drain so vanilla never flashes Social Interactions behind the Admin Panel
            }
        }

        finlandia$wasAdminPDown = pDown;

        if (triggered) {
            mc.gui.setScreen(new AdminPanelScreen(ClientAdminState.getCurrentScope()));
        }
    }
}
