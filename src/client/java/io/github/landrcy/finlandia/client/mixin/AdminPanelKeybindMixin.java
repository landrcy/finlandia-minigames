package io.github.landrcy.finlandia.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.landrcy.finlandia.client.AdminPanelScreen;
import io.github.landrcy.finlandia.client.ClientAdminState;
import io.github.landrcy.finlandia.network.AdminPanelActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts the {@code P} key for ALL players whenever connected to a Finlandia server/world,
 * opening the secret Finlandia Admin Panel focused on the player's current game and suppressing
 * vanilla Social Interactions cleanly. On non-Finlandia servers, {@code P} stays 100% vanilla.
 */
@Mixin(Minecraft.class)
public abstract class AdminPanelKeybindMixin {

    @Unique
    private boolean finlandia$wasAdminPDown = false;

    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void finlandia$handleSecretAdminKey(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        boolean pDown = InputConstants.isKeyDown(InputConstants.KEY_P);
        boolean canUsePanel = ClientAdminState.isAdmin()
                || ClientPlayNetworking.canSend(AdminPanelActionPayload.TYPE);

        if (!canUsePanel || mc.player == null || mc.gui.screen() != null) {
            finlandia$wasAdminPDown = pDown;
            return;
        }

        if (ClientAdminState.consumeClosedByP()) {
            finlandia$wasAdminPDown = pDown;
            while (mc.options.keySocialInteractions.consumeClick()) {
                // Drain key press that just closed the Admin Panel so it doesn't bounce back open
            }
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
