package io.github.landrcy.finlandia.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;

import java.util.List;

/**
 * Sleek Essential-style <b>Host World Online</b> screen for singleplayer worlds.
 * <p>
 * Lets the host start/stop global internet hosting with 1 click, copy their shareable
 * {@code *.e4mc.link} join address (with optional streamer Hide/Show toggle), invite friends
 * to a Whitelist, toggle Cheats, and OP or Kick connected guests.
 */
public final class FinlandiaHostWorldScreen extends Screen {

    private static final GameType[] MODES = {
            GameType.SURVIVAL, GameType.CREATIVE, GameType.ADVENTURE, GameType.SPECTATOR
    };

    private final Screen parent;

    private GameType selectedMode = GameType.SURVIVAL;
    private boolean allowCheats = true;
    private boolean forceGameMode = false;
    private boolean whitelistOnly = false;

    private EditBox inviteInput;
    private FinlandiaOnlineHost.Status renderedStatus = null;
    private String renderedDomain = "";
    private int renderedPlayerCount = -1;
    private int tickCounter = 0;

    public FinlandiaHostWorldScreen(Screen parent) {
        super(Component.literal("Host World Online"));
        this.parent = parent;
        Minecraft mc = Minecraft.getInstance();
        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null) {
            GameType def = server.getDefaultGameType();
            if (def != null) this.selectedMode = def;
            this.allowCheats = server.getGuestCommandAccess() || server.isPublished();
            this.forceGameMode = server.forceGameMode();
            this.whitelistOnly = FinlandiaOnlineHost.isWhitelistEnabled(mc);
        }
    }

    @Override
    protected void init() {
        super.init();
        rebuildControls();
    }

    private void rebuildControls() {
        this.clearWidgets();
        Minecraft mc = Minecraft.getInstance();
        FinlandiaOnlineHost.Status status = FinlandiaOnlineHost.getStatus(mc);
        this.renderedStatus = status;
        this.renderedDomain = FinlandiaOnlineHost.getPublicDomain();
        List<FinlandiaOnlineHost.GuestInfo> guests = FinlandiaOnlineHost.getConnectedPlayers(mc);
        this.renderedPlayerCount = guests.size();

        int centerX = this.width / 2;
        int panelW = Math.min(340, this.width - 28);
        int leftX = centerX - panelW / 2;

        if (status == FinlandiaOnlineHost.Status.OFFLINE) {
            int rowY = 74;
            int halfW = (panelW - 28) / 2;

            // Row 1: Game Mode + Allow Cheats
            this.addRenderableWidget(Button.builder(
                    Component.literal("Mode: ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(formatMode(selectedMode)).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)),
                    b -> {
                        int idx = 0;
                        for (int i = 0; i < MODES.length; i++) {
                            if (MODES[i] == selectedMode) {
                                idx = (i + 1) % MODES.length;
                                break;
                            }
                        }
                        selectedMode = MODES[idx];
                        rebuildControls();
                    })
                    .bounds(leftX + 10, rowY, halfW, 20)
                    .build());

            this.addRenderableWidget(Button.builder(
                    Component.literal("Cheats: ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(allowCheats ? "ON" : "OFF")
                                    .withStyle(allowCheats ? ChatFormatting.GREEN : ChatFormatting.RED, ChatFormatting.BOLD)),
                    b -> {
                        allowCheats = !allowCheats;
                        rebuildControls();
                    })
                    .bounds(leftX + 18 + halfW, rowY, halfW, 20)
                    .build());

            // Row 2: Force Game Mode + Access (Public Link vs Friends Whitelist)
            int row2Y = rowY + 26;
            this.addRenderableWidget(Button.builder(
                    Component.literal("Force Mode: ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(forceGameMode ? "ON" : "OFF")
                                    .withStyle(forceGameMode ? ChatFormatting.AQUA : ChatFormatting.GRAY, ChatFormatting.BOLD)),
                    b -> {
                        forceGameMode = !forceGameMode;
                        rebuildControls();
                    })
                    .bounds(leftX + 10, row2Y, halfW, 20)
                    .build());

            this.addRenderableWidget(Button.builder(
                    Component.literal("Access: ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(whitelistOnly ? "Friends Only" : "Anyone w/ Link")
                                    .withStyle(whitelistOnly ? ChatFormatting.GOLD : ChatFormatting.GREEN, ChatFormatting.BOLD)),
                    b -> {
                        whitelistOnly = !whitelistOnly;
                        rebuildControls();
                    })
                    .bounds(leftX + 18 + halfW, row2Y, halfW, 20)
                    .build());

            // Primary Start Hosting button
            this.addRenderableWidget(Button.builder(
                    Component.literal("▶ Start Online World").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    b -> {
                        FinlandiaOnlineHost.startOnlineWorld(mc, selectedMode, allowCheats, forceGameMode, whitelistOnly);
                        rebuildControls();
                    })
                    .bounds(leftX + 10, row2Y + 34, panelW - 20, 24)
                    .build());
        } else {
            // LIVE / CONNECTING / ERROR view
            int domainBtnY = 92;
            boolean hasDomain = !FinlandiaOnlineHost.getPublicDomain().isBlank();
            int copyW = panelW - 156;

            Button copyBtn = Button.builder(
                    hasDomain
                            ? (FinlandiaOnlineHost.recentlyCopied()
                                ? Component.literal("✓ Copied!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                                : Component.literal("Copy Join Address").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                            : Component.literal("Waiting for address...").withStyle(ChatFormatting.GRAY),
                    b -> {
                        if (FinlandiaOnlineHost.copyJoinAddress(mc)) {
                            b.setMessage(Component.literal("✓ Copied!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                        }
                    })
                    .bounds(leftX + 10, domainBtnY, copyW, 20)
                    .build();
            copyBtn.active = hasDomain;
            this.addRenderableWidget(copyBtn);

            this.addRenderableWidget(Button.builder(
                    Component.literal(FinlandiaOnlineHost.isHideAddress() ? "Show" : "Hide").withStyle(ChatFormatting.AQUA),
                    b -> {
                        FinlandiaOnlineHost.toggleHideAddress();
                        rebuildControls();
                    })
                    .bounds(leftX + 14 + copyW, domainBtnY, 46, 20)
                    .build());

            this.addRenderableWidget(Button.builder(
                    Component.literal("TCP Relay").withStyle(ChatFormatting.YELLOW),
                    b -> {
                        FinlandiaOnlineHost.switchToTcpRelay(mc);
                        rebuildControls();
                    })
                    .bounds(leftX + 64 + copyW, domainBtnY, 82, 20)
                    .build());

            // Row 2: Live World Settings + Stop Hosting
            int ctrlY = domainBtnY + 26;
            int thirdW = (panelW - 32) / 3;
            boolean wl = FinlandiaOnlineHost.isWhitelistEnabled(mc);
            IntegratedServer srv = mc.getSingleplayerServer();
            boolean cheatsNow = srv != null && srv.getGuestCommandAccess();

            this.addRenderableWidget(Button.builder(
                    Component.literal("Cheats: " + (cheatsNow ? "ON" : "OFF"))
                            .withStyle(cheatsNow ? ChatFormatting.GREEN : ChatFormatting.GRAY),
                    b -> {
                        FinlandiaOnlineHost.setGuestCheats(mc, !cheatsNow);
                        allowCheats = !cheatsNow;
                        rebuildControls();
                    })
                    .bounds(leftX + 10, ctrlY, thirdW, 20)
                    .build());

            this.addRenderableWidget(Button.builder(
                    Component.literal(wl ? "Friends Only" : "Anyone w/ Link")
                            .withStyle(wl ? ChatFormatting.GOLD : ChatFormatting.GREEN),
                    b -> {
                        FinlandiaOnlineHost.setWhitelistEnabled(mc, !wl);
                        whitelistOnly = !wl;
                        rebuildControls();
                    })
                    .bounds(leftX + 16 + thirdW, ctrlY, thirdW, 20)
                    .build());

            this.addRenderableWidget(Button.builder(
                    Component.literal("■ Stop Hosting").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    b -> {
                        FinlandiaOnlineHost.stopOnlineWorld(mc);
                        rebuildControls();
                    })
                    .bounds(leftX + 22 + thirdW * 2, ctrlY, panelW - 32 - thirdW * 2, 20)
                    .build());

            // Row 3: Invite Friend to Whitelist
            int inviteY = ctrlY + 28;
            int inputW = panelW - 96;
            this.inviteInput = new EditBox(this.font, leftX + 10, inviteY, inputW, 20, Component.literal("Friend username"));
            this.inviteInput.setMaxLength(16);
            this.inviteInput.setSuggestion("Friend's Minecraft username...");
            this.inviteInput.setResponder(text ->
                    this.inviteInput.setSuggestion(text.isEmpty() ? "Friend's Minecraft username..." : ""));
            this.addRenderableWidget(this.inviteInput);

            this.addRenderableWidget(Button.builder(
                    Component.literal("+ Whitelist").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                    b -> {
                        if (this.inviteInput != null && !this.inviteInput.getValue().isBlank()) {
                            FinlandiaOnlineHost.inviteFriend(mc, this.inviteInput.getValue());
                            this.inviteInput.setValue("");
                            this.inviteInput.setSuggestion("Friend's Minecraft username...");
                        }
                    })
                    .bounds(leftX + 14 + inputW, inviteY, 72, 20)
                    .build());

            // Connected Players quick action buttons (up to 4 guests visible cleanly)
            int listStartY = inviteY + 34;
            int shown = Math.min(4, guests.size());
            for (int i = 0; i < shown; i++) {
                FinlandiaOnlineHost.GuestInfo g = guests.get(i);
                if (g.isHost()) continue;
                int rowY = listStartY + i * 20;
                this.addRenderableWidget(Button.builder(
                        Component.literal(g.isOp() ? "DeOP" : "OP")
                                .withStyle(g.isOp() ? ChatFormatting.YELLOW : ChatFormatting.GREEN),
                        b -> {
                            FinlandiaOnlineHost.toggleOpGuest(mc, g.name(), g.isOp());
                            rebuildControls();
                        })
                        .bounds(leftX + panelW - 94, rowY - 2, 40, 16)
                        .build());

                this.addRenderableWidget(Button.builder(
                        Component.literal("Kick").withStyle(ChatFormatting.RED),
                        b -> {
                            FinlandiaOnlineHost.kickGuest(mc, g.name());
                            rebuildControls();
                        })
                        .bounds(leftX + panelW - 50, rowY - 2, 40, 16)
                        .build());
            }
        }

        // Bottom Back / Done button
        this.addRenderableWidget(Button.builder(
                Component.literal("Done"),
                b -> onClose())
                .bounds(centerX - 75, this.height - 30, 150, 20)
                .build());
    }

    @Override
    public void tick() {
        super.tick();
        tickCounter++;
        Minecraft mc = Minecraft.getInstance();
        FinlandiaOnlineHost.Status now = FinlandiaOnlineHost.getStatus(mc);
        String domainNow = FinlandiaOnlineHost.getPublicDomain();
        int playerCountNow = FinlandiaOnlineHost.getConnectedPlayers(mc).size();
        if (now != renderedStatus || !domainNow.equals(renderedDomain) || playerCountNow != renderedPlayerCount) {
            rebuildControls();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Font font = this.font;
        FinlandiaOnlineHost.Status status = FinlandiaOnlineHost.getStatus(mc);

        // Sleek dark translucent backdrop
        graphics.fillGradient(0, 0, this.width, this.height, 0xCC060A16, 0xE60B1224);

        int centerX = this.width / 2;
        int panelW = Math.min(340, this.width - 28);
        int leftX = centerX - panelW / 2;
        int topY = 20;
        int panelH = Math.max(190, this.height - 62);

        // Glass card container + top accent line
        graphics.fill(leftX, topY, leftX + panelW, topY + panelH, 0xD90E162B);
        int accent = switch (status) {
            case LIVE -> 0xFF34D399;
            case CONNECTING -> 0xFFFBBF24;
            case ERROR -> 0xFFEF4444;
            case OFFLINE -> 0xFF38BDF8;
        };
        graphics.fill(leftX, topY, leftX + panelW, topY + 2, accent);

        // Title + Status Pill
        String titleStr = "✦ FINLANDIA ONLINE WORLD HOST";
        graphics.text(font, Component.literal(titleStr), leftX + 12, topY + 12, 0xFFF8FAFC);

        String pill = switch (status) {
            case LIVE -> "● LIVE ONLINE";
            case CONNECTING -> "◌ CONNECTING" + ".".repeat((tickCounter / 8) % 4);
            case ERROR -> "✕ ERROR";
            case OFFLINE -> "○ PRIVATE";
        };
        int pillW = font.width(pill) + 10;
        int pillX = leftX + panelW - pillW - 10;
        graphics.fill(pillX, topY + 9, pillX + pillW, topY + 22, 0xFF1E293B);
        graphics.text(font, Component.literal(pill), pillX + 5, topY + 12, accent);

        // Subtitle
        String subtitle = status == FinlandiaOnlineHost.Status.OFFLINE
                ? "Host your singleplayer world online — no port forwarding or server needed!"
                : "Share this address — friends join via Multiplayer → Direct Connection";
        graphics.text(font, Component.literal(font.plainSubstrByWidth(subtitle, panelW - 24)),
                leftX + 12, topY + 28, 0xFF94A3B8);

        if (status == FinlandiaOnlineHost.Status.OFFLINE) {
            // Helpful instructions card at bottom of panel
            int infoY = topY + 148;
            graphics.fill(leftX + 10, infoY, leftX + panelW - 10, infoY + 46, 0x99162038);
            graphics.text(font, Component.literal("How Friends Join:").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                    leftX + 16, infoY + 7, 0xFF38BDF8);
            graphics.text(font, Component.literal("1. Click Start Online World to get a live *.e4mc.link address."),
                    leftX + 16, infoY + 20, 0xFFCBD5E1);
            graphics.text(font, Component.literal("2. Friends paste it into Multiplayer → Direct Connection (no setup!)."),
                    leftX + 16, infoY + 32, 0xFFCBD5E1);
        } else {
            // Live Join Address Display Box
            int boxY = 62;
            graphics.fill(leftX + 10, boxY, leftX + panelW - 10, boxY + 24, 0xFF162038);
            graphics.fill(leftX + 10, boxY, leftX + 13, boxY + 24, accent);

            String displayDomain = FinlandiaOnlineHost.getDisplayDomain();
            if (!displayDomain.isBlank()) {
                graphics.text(font, Component.literal(displayDomain).withStyle(ChatFormatting.BOLD),
                        leftX + 20, boxY + 8, 0xFF34D399);
            } else if (status == FinlandiaOnlineHost.Status.ERROR) {
                String err = FinlandiaOnlineHost.getLastError();
                if (err.isBlank()) err = "Relay error — check internet connection.";
                graphics.text(font, Component.literal(font.plainSubstrByWidth(err, panelW - 34)),
                        leftX + 20, boxY + 8, 0xFFF87171);
            } else {
                String dots = ".".repeat((tickCounter / 6) % 4);
                graphics.text(font, Component.literal("Connecting to global relay" + dots),
                        leftX + 20, boxY + 8, 0xFFFBBF24);
            }

            // Connected Players Section
            int listHeaderY = 166;
            List<FinlandiaOnlineHost.GuestInfo> guests = FinlandiaOnlineHost.getConnectedPlayers(mc);
            graphics.text(font,
                    Component.literal("ONLINE PLAYERS (" + guests.size() + ")").withStyle(ChatFormatting.BOLD),
                    leftX + 12, listHeaderY, 0xFF94A3B8);

            int port = FinlandiaOnlineHost.getLocalPort(mc);
            if (port > 0) {
                String lanTxt = "Local LAN :" + port;
                graphics.text(font, Component.literal(lanTxt),
                        leftX + panelW - font.width(lanTxt) - 12, listHeaderY, 0xFF64748B);
            }

            int listStartY = listHeaderY + 14;
            int shown = Math.min(4, guests.size());
            for (int i = 0; i < shown; i++) {
                FinlandiaOnlineHost.GuestInfo g = guests.get(i);
                int rowY = listStartY + i * 20;
                graphics.fill(leftX + 10, rowY - 3, leftX + panelW - 10, rowY + 15, 0x80162038);
                String badge = g.isHost() ? " [HOST]" : (g.isOp() ? " [OP]" : "");
                int nameColor = g.isHost() ? 0xFFFBBF24 : 0xFFE2E8F0;
                graphics.text(font, Component.literal("● " + g.name() + badge), leftX + 16, rowY + 1, nameColor);
            }
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private static String formatMode(GameType mode) {
        return switch (mode) {
            case SURVIVAL -> "Survival";
            case CREATIVE -> "Creative";
            case ADVENTURE -> "Adventure";
            case SPECTATOR -> "Spectator";
        };
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
