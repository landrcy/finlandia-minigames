package io.github.landrcy.finlandia.rounds;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Shared Server + Client state bridge for ROUNDS physics cards:
 * <b>Spider</b> (wall-climb &amp; zero cobweb slowdown) and <b>Icy</b> (ice friction on every block).
 */
public final class RoundsSpiderState {

    private static volatile UUID clientLocalSpiderUuid;
    private static volatile UUID clientLocalIcyUuid;

    private RoundsSpiderState() {}

    public static void setClientLocalSpider(UUID playerUuid, boolean active) {
        clientLocalSpiderUuid = active ? playerUuid : null;
    }

    public static void setClientLocalIcy(UUID playerUuid, boolean active) {
        clientLocalIcyUuid = active ? playerUuid : null;
    }

    public static void clearClient() {
        clientLocalSpiderUuid = null;
        clientLocalIcyUuid = null;
    }

    public static boolean hasIcyAbility(Entity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        if (player instanceof ServerPlayer sp) {
            var arcade = FinlandiaMod.getArcadeManager();
            return arcade != null && arcade.getRoundsGame().hasActiveIcy(sp.getUUID());
        }
        UUID clientId = clientLocalIcyUuid;
        return clientId != null && clientId.equals(player.getUUID());
    }

    public static boolean hasSpiderAbility(Entity entity) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        if (player instanceof ServerPlayer sp) {
            var arcade = FinlandiaMod.getArcadeManager();
            return arcade != null && arcade.getRoundsGame().hasActiveSpider(sp.getUUID());
        }
        UUID clientId = clientLocalSpiderUuid;
        return clientId != null && clientId.equals(player.getUUID());
    }
}
