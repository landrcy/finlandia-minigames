package io.github.landrcy.finlandia.network;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-to-client HUD sync payload driving the Finlandia right-side HUD panel across the Hub and all minigames.
 */
public record ServerHudSyncPayload(
        String serverName,
        String modVersion,
        int playersOnline,
        String activeGame,
        String phaseText,
        String nextEventText,
        int kills,
        int finalKills,
        int bedsBroken,
        int respawnSeconds,
        List<TeamStatus> teams,
        List<String> extraLines
) implements CustomPacketPayload {

    public static final Identifier ID = FinlandiaMod.id("hud_sync");
    public static final Type<ServerHudSyncPayload> TYPE = new Type<>(ID);

    public record TeamStatus(
            String letter,
            String name,
            int argbColor,
            boolean bedAlive,
            int alivePlayers,
            boolean eliminated,
            boolean isPlayerTeam
    ) {}

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerHudSyncPayload> CODEC = StreamCodec.of(
            ServerHudSyncPayload::write,
            ServerHudSyncPayload::read
    );

    private static final int MAX_TEAMS = 16;
    private static final int MAX_EXTRA_LINES = 16;

    private static void writeSafeUtf(RegistryFriendlyByteBuf buf, String value, int maxLen) {
        String safe = value == null ? "" : value;
        if (safe.length() > maxLen) {
            safe = safe.substring(0, Math.max(0, maxLen - 1)) + "…";
        }
        buf.writeUtf(safe, maxLen);
    }

    private static void write(RegistryFriendlyByteBuf buf, ServerHudSyncPayload payload) {
        writeSafeUtf(buf, payload.serverName(), 64);
        writeSafeUtf(buf, payload.modVersion(), 32);
        buf.writeVarInt(payload.playersOnline());
        writeSafeUtf(buf, payload.activeGame(), 64);
        writeSafeUtf(buf, payload.phaseText(), 64);
        writeSafeUtf(buf, payload.nextEventText(), 64);
        buf.writeVarInt(payload.kills());
        buf.writeVarInt(payload.finalKills());
        buf.writeVarInt(payload.bedsBroken());
        buf.writeVarInt(payload.respawnSeconds());
        List<TeamStatus> teams = payload.teams() == null ? List.of() : payload.teams();
        int teamCount = Math.min(teams.size(), MAX_TEAMS);
        buf.writeVarInt(teamCount);
        for (int i = 0; i < teamCount; i++) {
            TeamStatus team = teams.get(i);
            writeSafeUtf(buf, team.letter(), 4);
            writeSafeUtf(buf, team.name(), 32);
            buf.writeInt(team.argbColor());
            buf.writeBoolean(team.bedAlive());
            buf.writeVarInt(team.alivePlayers());
            buf.writeBoolean(team.eliminated());
            buf.writeBoolean(team.isPlayerTeam());
        }
        List<String> extras = payload.extraLines() == null ? List.of() : payload.extraLines();
        int extraCount = Math.min(extras.size(), MAX_EXTRA_LINES);
        buf.writeVarInt(extraCount);
        for (int i = 0; i < extraCount; i++) {
            writeSafeUtf(buf, extras.get(i), 128);
        }
    }

    private static ServerHudSyncPayload read(RegistryFriendlyByteBuf buf) {
        String serverName = buf.readUtf(64);
        String modVersion = buf.readUtf(32);
        int playersOnline = buf.readVarInt();
        String activeGame = buf.readUtf(64);
        String phaseText = buf.readUtf(64);
        String nextEventText = buf.readUtf(64);
        int kills = buf.readVarInt();
        int finalKills = buf.readVarInt();
        int bedsBroken = buf.readVarInt();
        int respawnSeconds = buf.readVarInt();
        int teamCount = Math.max(0, Math.min(buf.readVarInt(), MAX_TEAMS));
        List<TeamStatus> teams = new ArrayList<>(teamCount);
        for (int i = 0; i < teamCount; i++) {
            teams.add(new TeamStatus(
                    buf.readUtf(4),
                    buf.readUtf(32),
                    buf.readInt(),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readBoolean()
            ));
        }
        int extraCount = Math.max(0, Math.min(buf.readVarInt(), MAX_EXTRA_LINES));
        List<String> extraLines = new ArrayList<>(extraCount);
        for (int i = 0; i < extraCount; i++) {
            extraLines.add(buf.readUtf(128));
        }
        return new ServerHudSyncPayload(
                serverName,
                modVersion,
                playersOnline,
                activeGame,
                phaseText,
                nextEventText,
                kills,
                finalKills,
                bedsBroken,
                respawnSeconds,
                List.copyOf(teams),
                List.copyOf(extraLines)
        );
    }

    public static ServerHudSyncPayload lobby(String serverName, String modVersion, int playersOnline) {
        return new ServerHudSyncPayload(
                serverName,
                modVersion,
                playersOnline,
                "",
                "",
                "",
                0,
                0,
                0,
                0,
                List.of(),
                List.of(
                        "§bSky Hub §7• 11 Games + Survival",
                        "§eWalk Portal or §6★ Star §eto play!"
                )
        );
    }

    public static ServerHudSyncPayload minigame(
            String serverName,
            String modVersion,
            int playersOnline,
            String gameTitle,
            String phaseText,
            List<String> extraLines
    ) {
        return new ServerHudSyncPayload(
                serverName,
                modVersion,
                playersOnline,
                gameTitle,
                phaseText,
                "",
                0,
                0,
                0,
                0,
                List.of(),
                List.copyOf(extraLines)
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
