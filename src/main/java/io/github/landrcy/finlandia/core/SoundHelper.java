package io.github.landrcy.finlandia.core;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.Collection;

/**
 * Utility methods for sending authentic Hypixel-style sounds, titles, and action bars to players.
 */
public final class SoundHelper {

    private SoundHelper() {}

    public static void play(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        Holder<SoundEvent> holder = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound);
        play(player, holder, volume, pitch);
    }

    public static void play(ServerPlayer player, Holder<SoundEvent> sound, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(
                sound,
                SoundSource.MASTER,
                player.getX(),
                player.getY(),
                player.getZ(),
                volume,
                pitch,
                player.level().getRandom().nextLong()
        ));
    }

    public static void playAll(Collection<ServerPlayer> players, SoundEvent sound, float volume, float pitch) {
        for (ServerPlayer player : players) {
            play(player, sound, volume, pitch);
        }
    }

    public static void playAll(Collection<ServerPlayer> players, Holder<SoundEvent> sound, float volume, float pitch) {
        for (ServerPlayer player : players) {
            play(player, sound, volume, pitch);
        }
    }

    public static void sendTitle(
            ServerPlayer player,
            Component title,
            Component subtitle,
            int fadeInTicks,
            int stayTicks,
            int fadeOutTicks
    ) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeInTicks, stayTicks, fadeOutTicks));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
    }

    public static void sendTitleAll(
            Collection<ServerPlayer> players,
            Component title,
            Component subtitle,
            int fadeInTicks,
            int stayTicks,
            int fadeOutTicks
    ) {
        for (ServerPlayer player : players) {
            sendTitle(player, title, subtitle, fadeInTicks, stayTicks, fadeOutTicks);
        }
    }

    public static void sendActionBar(ServerPlayer player, Component message) {
        player.sendSystemMessage(message, true);
    }
}
