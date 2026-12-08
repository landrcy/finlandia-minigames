package io.github.landrcy.finlandia.admin;

import io.github.landrcy.finlandia.hub.FinlandiaArcadeManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdminPanelTest {

    @Test
    void coversGlobalAndEveryRegisteredMinigame() {
        FinlandiaArcadeManager arcade = new FinlandiaArcadeManager();

        assertEquals(11, AdminPanelService.ALL_SCOPES.size());
        assertTrue(AdminPanelService.ALL_SCOPES.contains("global"));
        assertTrue(AdminPanelService.ALL_SCOPES.contains("tntfall"));
        for (String gameId : arcade.getGameIds()) {
            assertTrue(AdminPanelService.ALL_SCOPES.contains(gameId),
                    "Secret Admin Panel must include dedicated tab for game: " + gameId);
        }
    }

    @Test
    void nullPlayerIsNeverAuthorizedAndCannotExecuteActions() {
        FinlandiaArcadeManager arcade = new FinlandiaArcadeManager();

        assertFalse(AdminPanelService.isAdmin(null, null));
        assertFalse(AdminPanelService.executeAction(null, null, arcade, "global", "heal_full", ""));
        assertEquals("global", AdminPanelService.resolveCurrentScope(null, arcade));
    }
}
