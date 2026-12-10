package io.github.landrcy.finlandia.rounds;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Shared Server + Client state bridge for the ROUNDS <b>Spider</b> upgrade
 * (climb solid walls like a spider &amp; move through cobwebs with zero slowdown).
 */
public final class RoundsSpiderState {

    private static volatile UUID clientLocalSpiderUuid;

    private RoundsSpiderState() {}

    public static void setClientLocalSpider(UUID playerUuid, boolean active) {
        clientLocalSpiderUuid = active ? playerUuid : null;
    }

    public static void clearClient() {
        clientLocalSpiderUuid = null;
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
