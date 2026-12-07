package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;

/**
 * Client-side cache of the latest {@link ServerHudSyncPayload} received from the server.
 */
public final class ClientHudState {

    private static volatile ServerHudSyncPayload current = null;

    private ClientHudState() {}

    public static void update(ServerHudSyncPayload payload) {
        current = payload;
    }

    public static void reset() {
        current = null;
    }

    public static ServerHudSyncPayload getOrFallback(int fallbackPlayersOnline) {
        ServerHudSyncPayload snap = current;
        if (snap != null) {
            return snap;
        }
        return ServerHudSyncPayload.lobby(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                Math.max(1, fallbackPlayersOnline)
        );
    }
}
