package io.github.landrcy.finlandia.client.mixin;

import io.github.landrcy.finlandia.client.FinlandiaOnlineHost;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures local client system chat messages (such as {@code e4mc}'s {@code Mirror.addMessage}
 * domain assignment banner, which calls {@link ChatComponent#addClientSystemMessage} directly and
 * bypasses Fabric's {@code ClientReceiveMessageEvents.GAME}) so {@link FinlandiaOnlineHost} always
 * receives the live public {@code *.e4mc.link} address instantaneously!
 */
@Mixin(ChatComponent.class)
public abstract class OnlineHostChatCaptureMixin {

    @Inject(method = "addClientSystemMessage", at = @At("HEAD"))
    private void finlandia$captureE4mcChatMessage(Component message, CallbackInfo ci) {
        FinlandiaOnlineHost.onChatComponentMessage(message);
    }
}
