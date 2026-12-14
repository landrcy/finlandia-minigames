package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.level.GameType;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Essential-style singleplayer online hosting controller powered by the bundled {@code e4mc}
 * QUIC relay (MIT licensed, by vgskye) + MC 26.3's native {@link IntegratedServer} LAN publishing.
 * <p>
 * Allows any singleplayer host to click <b>✦ Host Online</b> in the Pause Menu (or run {@code /host})
 * to open their world to friends across the internet with a 1-click copyable {@code *.e4mc.link}
 * address, live player list with OP/Kick controls, Friends Whitelist invites, and instant Stop Hosting.
 */
public final class FinlandiaOnlineHost {

    public enum Status {
        OFFLINE,
        CONNECTING,
        LIVE,
        ERROR
    }

    public record GuestInfo(String name, boolean isHost, boolean isOp) {}

    private static final Pattern E4MC_DOMAIN_PATTERN = Pattern.compile("([a-zA-Z0-9-]+(?:\\.[a-zA-Z0-9-]+)*\\.e4mc\\.link)");

    private static volatile String publicDomain = "";
    private static volatile String lastError = "";
    private static volatile boolean hideAddress = false;
    private static volatile int localPort = -1;
    private static volatile long copiedAtMs = 0L;

    private FinlandiaOnlineHost() {}

    public static void register() {
        // 1. Capture live *.e4mc.link domain & relay status messages cleanly via Fabric Message API
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || message == null) return;
            inspectIncomingMessage(message);
        });

        // 2. Add Essential-style "✦ Host Online" / "● Live Online" + "📋 Copy IP" buttons to Pause Screen
        ScreenEvents.AFTER_INIT.register((mc, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof PauseScreen) || !mc.hasSingleplayerServer()) {
                return;
            }
            Status st = getStatus(mc);
            Component hostLabel = switch (st) {
                case LIVE -> Component.literal("● Live Online").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
                case CONNECTING -> Component.literal("◌ Connecting...").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD);
                case ERROR -> Component.literal("✕ Host Error").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                case OFFLINE -> Component.literal("✦ Host Online").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            };

            int btnW = 114;
            int btnX = Math.max(6, scaledWidth - btnW - 8);
            int btnY = 8;

            Button hostBtn = Button.builder(hostLabel, b ->
                    mc.gui.setScreen(new FinlandiaHostWorldScreen(screen)))
                    .bounds(btnX, btnY, btnW, 20)
                    .build();
            Screens.getWidgets(screen).add(hostBtn);

            if (st == Status.LIVE && !publicDomain.isBlank()) {
                Button copyBtn = Button.builder(
                        Component.literal("Copy Join IP").withStyle(ChatFormatting.GOLD),
                        b -> {
                            copyJoinAddress(mc);
                            b.setMessage(Component.literal("✓ Copied IP!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                        })
                        .bounds(btnX, btnY + 24, btnW, 20)
                        .build();
                Screens.getWidgets(screen).add(copyBtn);
            }
        });

        // 3. Register /host client command so players can open Host Online from chat anytime
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                dispatcher.register(ClientCommands.literal("host").executes(ctx -> {
                    Minecraft mc = ctx.getSource().getClient();
                    if (!mc.hasSingleplayerServer()) {
                        ctx.getSource().sendError(Component.literal(
                                "Online World Hosting is for Singleplayer worlds — open a Singleplayer world and run /host or click '✦ Host Online' in the Pause Menu!"));
                        return 0;
                    }
                    mc.execute(() -> mc.gui.setScreen(new FinlandiaHostWorldScreen(null)));
                    return 1;
                })));
    }

    public static void reset() {
        publicDomain = "";
        lastError = "";
        localPort = -1;
        copiedAtMs = 0L;
    }

    public static void tick(Minecraft mc) {
        if (mc == null || !mc.hasSingleplayerServer()) {
            if (!publicDomain.isBlank() || localPort != -1) {
                reset();
            }
            return;
        }
        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null && !server.isPublished()) {
            if (!publicDomain.isBlank()) {
                publicDomain = "";
            }
            localPort = -1;
        }
    }

    private static void inspectIncomingMessage(Component root) {
        // Check translation keys emitted by e4mc
        if (root.getContents() instanceof TranslatableContents tc) {
            String key = tc.getKey();
            if ("text.e4mc_minecraft.domainAssigned".equals(key)) {
                String extracted = extractCopyClipboardOrDomain(root);
                if (!extracted.isBlank()) {
                    publicDomain = extracted;
                    lastError = "";
                    FinlandiaMod.LOGGER.info("[Finlandia Online Host] Captured live e4mc domain: {}", extracted);
                }
                return;
            }
            if ("text.e4mc_minecraft.closeServer".equals(key)) {
                publicDomain = "";
                lastError = "";
                return;
            }
            if ("text.e4mc_minecraft.error".equals(key)) {
                lastError = "Relay connection failed — check your internet or firewall.";
                return;
            }
        }

        // Fallback: scan component tree for any CopyToClipboard or *.e4mc.link string
        String extracted = extractCopyClipboardOrDomain(root);
        if (!extracted.isBlank() && extracted.endsWith(".e4mc.link")) {
            publicDomain = extracted;
            lastError = "";
        }
    }

    private static String extractCopyClipboardOrDomain(Component comp) {
        if (comp == null) return "";
        ClickEvent click = comp.getStyle().getClickEvent();
        if (click instanceof ClickEvent.CopyToClipboard copy) {
            String val = copy.value();
            if (val != null && val.contains(".")) {
                return val.trim();
            }
        }
        if (comp.getContents() instanceof TranslatableContents tc) {
            for (Object arg : tc.getArgs()) {
                if (arg instanceof Component child) {
                    String found = extractCopyClipboardOrDomain(child);
                    if (!found.isBlank()) return found;
                } else if (arg instanceof String s && s.contains(".e4mc.link")) {
                    return s.trim();
                }
            }
        }
        for (Component sibling : comp.getSiblings()) {
            String found = extractCopyClipboardOrDomain(sibling);
            if (!found.isBlank()) return found;
        }
        String raw = comp.getString();
        if (raw != null) {
            Matcher m = E4MC_DOMAIN_PATTERN.matcher(raw);
            if (m.find()) {
                return m.group(1);
            }
        }
        return "";
    }

    public static Status getStatus(Minecraft mc) {
        if (mc == null || !mc.hasSingleplayerServer()) {
            return Status.OFFLINE;
        }
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || !server.isPublished()) {
            return Status.OFFLINE;
        }
        String e4mcState = readE4mcSessionState();
        if ("UNHEALTHY".equals(e4mcState)) {
            return Status.ERROR;
        }
        if ("STARTED".equals(e4mcState) || !publicDomain.isBlank()) {
            return Status.LIVE;
        }
        if ("STARTING".equals(e4mcState)) {
            return Status.CONNECTING;
        }
        if ("STOPPED".equals(e4mcState) || "STOPPING".equals(e4mcState)) {
            return Status.OFFLINE;
        }
        if (!lastError.isBlank()) {
            return Status.ERROR;
        }
        return Status.CONNECTING;
    }

    public static String getPublicDomain() {
        return publicDomain;
    }

    public static String getDisplayDomain() {
        if (publicDomain.isBlank()) return "";
        if (hideAddress) {
            int dot = publicDomain.indexOf('.');
            return dot > 0 ? "••••••••" + publicDomain.substring(dot) : "••••••••";
        }
        return publicDomain;
    }

    public static boolean isHideAddress() {
        return hideAddress;
    }

    public static void toggleHideAddress() {
        hideAddress = !hideAddress;
    }

    public static int getLocalPort(Minecraft mc) {
        IntegratedServer server = mc != null ? mc.getSingleplayerServer() : null;
        if (server != null && server.isPublished()) {
            return server.getPort();
        }
        return localPort;
    }

    public static String getLastError() {
        String e4mcFail = readE4mcFailureCause();
        if (!e4mcFail.isBlank()) {
            return e4mcFail;
        }
        return lastError;
    }

    public static boolean recentlyCopied() {
        return copiedAtMs > 0L && (System.currentTimeMillis() - copiedAtMs) < 2500L;
    }

    public static boolean copyJoinAddress(Minecraft mc) {
        if (mc == null || publicDomain.isBlank()) return false;
        mc.keyboardHandler.setClipboard(publicDomain);
        copiedAtMs = System.currentTimeMillis();
        return true;
    }

    /**
     * Publishes the singleplayer IntegratedServer to LAN, which automatically triggers the bundled
     * {@code e4mc} QUIC relay tunnel and assigns a public {@code *.e4mc.link} domain.
     */
    public static boolean startOnlineWorld(
            Minecraft mc,
            GameType gameMode,
            boolean allowCheats,
            boolean forceGameMode,
            boolean whitelistOnly
    ) {
        if (mc == null || !mc.hasSingleplayerServer()) return false;
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) return false;

        lastError = "";
        publicDomain = "";

        int port = HttpUtil.getAvailablePort();
        localPort = port;

        server.setDefaultGameType(gameMode);
        server.setWorldGameType(gameMode);
        server.setWorldAllowCommands(allowCheats);
        server.setGuestCommandAccess(allowCheats);
        server.setForceGameMode(forceGameMode);

        boolean ok = server.publishServer(MinecraftServer.MultiplayerScope.LAN, allowCheats, port);
        if (!ok) {
            lastError = "Could not open local server port " + port + ".";
            return false;
        }

        // Apply whitelist preference on the integrated server thread
        final String hostName = mc.player != null ? mc.player.getGameProfile().name() : "";
        server.execute(() -> {
            if (whitelistOnly && !hostName.isBlank()) {
                runServerCommand(server, "whitelist add " + hostName);
            }
            runServerCommand(server, whitelistOnly ? "whitelist on" : "whitelist off");
        });

        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal("✦ [Finlandia Online] ")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                    .append(Component.literal("Starting online world tunnel... Your shareable link will appear in ~2 seconds!")
                            .withStyle(ChatFormatting.GRAY)));
        }
        return true;
    }

    /**
     * Cleanly closes the online tunnel and unpublishes the LAN world without leaving Singleplayer.
     */
    public static void stopOnlineWorld(Minecraft mc) {
        if (mc == null || !mc.hasSingleplayerServer()) return;
        IntegratedServer server = mc.getSingleplayerServer();
        stopE4mcSessionReflectively();
        if (server != null && server.isPublished()) {
            server.unpublishServer();
        }
        publicDomain = "";
        lastError = "";
        localPort = -1;
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal("✦ [Finlandia Online] ")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                    .append(Component.literal("Online hosting stopped. Your world is private again.")
                            .withStyle(ChatFormatting.YELLOW)));
        }
    }

    public static boolean isWhitelistEnabled(Minecraft mc) {
        IntegratedServer server = mc != null ? mc.getSingleplayerServer() : null;
        return server != null && server.getPlayerList().isUsingWhitelist();
    }

    public static void setWhitelistEnabled(Minecraft mc, boolean enabled) {
        IntegratedServer server = mc != null ? mc.getSingleplayerServer() : null;
        if (server == null) return;
        final String hostName = mc.player != null ? mc.player.getGameProfile().name() : "";
        server.execute(() -> {
            if (enabled && !hostName.isBlank()) {
                runServerCommand(server, "whitelist add " + hostName);
            }
            runServerCommand(server, enabled ? "whitelist on" : "whitelist off");
        });
    }

    public static void setGuestCheats(Minecraft mc, boolean allow) {
        IntegratedServer server = mc != null ? mc.getSingleplayerServer() : null;
        if (server == null) return;
        server.execute(() -> {
            server.setWorldAllowCommands(allow);
            server.setGuestCommandAccess(allow);
        });
    }

    public static void inviteFriend(Minecraft mc, String rawName) {
        String name = sanitizeUsername(rawName);
        IntegratedServer server = mc != null ? mc.getSingleplayerServer() : null;
        if (server == null || name.isBlank()) return;
        server.execute(() -> runServerCommand(server, "whitelist add " + name));
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal("✦ [Finlandia Online] ")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                    .append(Component.literal("Added " + name + " to your world whitelist!")
                            .withStyle(ChatFormatting.GREEN)));
        }
    }

    public static void kickGuest(Minecraft mc, String rawName) {
        String name = sanitizeUsername(rawName);
        IntegratedServer server = mc != null ? mc.getSingleplayerServer() : null;
        if (server == null || name.isBlank()) return;
        server.execute(() -> runServerCommand(server, "kick " + name + " Removed by host"));
    }

    public static void toggleOpGuest(Minecraft mc, String rawName, boolean currentlyOp) {
        String name = sanitizeUsername(rawName);
        IntegratedServer server = mc != null ? mc.getSingleplayerServer() : null;
        if (server == null || name.isBlank()) return;
        server.execute(() -> runServerCommand(server, (currentlyOp ? "deop " : "op ") + name));
    }

    public static List<GuestInfo> getConnectedPlayers(Minecraft mc) {
        List<GuestInfo> out = new ArrayList<>();
        IntegratedServer server = mc != null ? mc.getSingleplayerServer() : null;
        if (server == null) return out;
        try {
            List<ServerPlayer> copy = new ArrayList<>(server.getPlayerList().getPlayers());
            for (ServerPlayer sp : copy) {
                String name = sp.getGameProfile().name();
                boolean host = server.isSingleplayerOwner(sp.nameAndId());
                boolean op = host || server.getPlayerList().isOp(sp.nameAndId());
                out.add(new GuestInfo(name, host, op));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static void runServerCommand(IntegratedServer server, String command) {
        try {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
        } catch (Exception e) {
            FinlandiaMod.LOGGER.warn("[Finlandia Online Host] Command '{}' failed: {}", command, e.getMessage());
        }
    }

    private static String sanitizeUsername(String raw) {
        if (raw == null) return "";
        return raw.trim().replaceAll("[^a-zA-Z0-9_]", "");
    }

    private static String readE4mcSessionState() {
        try {
            Class<?> clientCls = Class.forName("link.e4mc.E4mcClient");
            Field sessionField = clientCls.getField("session");
            Object session = sessionField.get(null);
            if (session == null) return "NONE";
            Field stateField = session.getClass().getField("state");
            Object stateObj = stateField.get(session);
            return stateObj != null ? stateObj.toString() : "NONE";
        } catch (Throwable ignored) {
            return "NONE";
        }
    }

    private static String readE4mcFailureCause() {
        try {
            Class<?> clientCls = Class.forName("link.e4mc.E4mcClient");
            Field sessionField = clientCls.getField("session");
            Object session = sessionField.get(null);
            if (session == null) return "";
            Field causeField = session.getClass().getField("failureCause");
            Object cause = causeField.get(session);
            if (cause instanceof Throwable t) {
                String msg = t.getMessage();
                return (msg != null && !msg.isBlank()) ? msg : t.getClass().getSimpleName();
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    private static void stopE4mcSessionReflectively() {
        try {
            Class<?> clientCls = Class.forName("link.e4mc.E4mcClient");
            Field sessionField = clientCls.getField("session");
            Object session = sessionField.get(null);
            if (session != null) {
                Method stopMethod = session.getClass().getMethod("stop");
                stopMethod.invoke(session);
                sessionField.set(null, null);
            }
        } catch (Throwable ignored) {
        }
    }
}
