package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.network.AdminPanelSyncPayload;

/**
 * Client-side cache of whether the local player is authorized to open the secret
 * Finlandia Admin Panel ({@code P}) and which game tab should auto-select on open.
 */
public final class ClientAdminState {

    private static volatile boolean admin = false;
    private static volatile String currentScope = "global";

    private ClientAdminState() {}

    public static void update(AdminPanelSyncPayload payload) {
        if (payload == null) {
            return;
        }
        admin = payload.isAdmin();
        String scope = payload.currentScope();
        currentScope = (scope == null || scope.isBlank()) ? "global" : scope;
    }

    public static void reset() {
        admin = false;
        currentScope = "global";
    }

    public static boolean isAdmin() {
        return admin;
    }

    public static String getCurrentScope() {
        return currentScope;
    }
}
