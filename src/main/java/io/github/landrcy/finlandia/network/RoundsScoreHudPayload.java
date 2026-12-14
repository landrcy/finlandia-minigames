package io.github.landrcy.finlandia.network;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-to-client payload driving the left-side <b>ROUNDS Circle Scoreboard HUD</b>
 * for any number of fighters (1P Solo, 2P Duel, or 3+ Player FFA!).
 */
public record RoundsScoreHudPayload(
        boolean active,
        String mapName,
        int roundNumber,
        int roundsToWin,
        int pointsPerRound,
        List<PlayerScoreEntry> players,
        boolean viewerHasSpider,
        boolean viewerHasIcy
) implements CustomPacketPayload {

    public record PlayerScoreEntry(
            String name,
            int rounds,
            int points,
            List<String> perks,
            boolean isViewer,
            boolean eliminated
    ) {}

    public static final Identifier ID = FinlandiaMod.id("rounds_hud");
    public static final Type<RoundsScoreHudPayload> TYPE = new Type<>(ID);

    public static RoundsScoreHudPayload hidePacket() {
        return new RoundsScoreHudPayload(false, "", 0, 5, 2, List.of(), false, false);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RoundsScoreHudPayload> CODEC = StreamCodec.of(
            RoundsScoreHudPayload::write,
            RoundsScoreHudPayload::read
    );

    private static final int MAX_PLAYERS = 24;
    private static final int MAX_PERKS = 64;

    private static void writeSafeUtf(RegistryFriendlyByteBuf buf, String value, int maxLen) {
        String safe = value == null ? "" : value;
        if (safe.length() > maxLen) {
            safe = safe.substring(0, Math.max(0, maxLen - 1)) + "…";
        }
        buf.writeUtf(safe, maxLen);
    }

    private static void write(RegistryFriendlyByteBuf buf, RoundsScoreHudPayload p) {
        buf.writeBoolean(p.active());
        writeSafeUtf(buf, p.mapName(), 96);
        buf.writeVarInt(p.roundNumber());
        buf.writeVarInt(p.roundsToWin());
        buf.writeVarInt(p.pointsPerRound());
        List<PlayerScoreEntry> players = p.players() == null ? List.of() : p.players();
        int playerCount = Math.min(players.size(), MAX_PLAYERS);
        buf.writeVarInt(playerCount);
        for (int i = 0; i < playerCount; i++) {
            PlayerScoreEntry e = players.get(i);
            writeSafeUtf(buf, e.name(), 64);
            buf.writeVarInt(e.rounds());
            buf.writeVarInt(e.points());
            List<String> perks = e.perks() == null ? List.of() : e.perks();
            int perkCount = Math.min(perks.size(), MAX_PERKS);
            buf.writeVarInt(perkCount);
            for (int j = 0; j < perkCount; j++) {
                writeSafeUtf(buf, perks.get(j), 96);
            }
            buf.writeBoolean(e.isViewer());
            buf.writeBoolean(e.eliminated());
        }
        buf.writeBoolean(p.viewerHasSpider());
        buf.writeBoolean(p.viewerHasIcy());
    }

    private static RoundsScoreHudPayload read(RegistryFriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        String mapName = buf.readUtf(96);
        int roundNumber = buf.readVarInt();
        int roundsToWin = Math.max(1, Math.min(20, buf.readVarInt()));
        int pointsPerRound = Math.max(1, Math.min(5, buf.readVarInt()));
        int playerCount = Math.max(0, Math.min(buf.readVarInt(), MAX_PLAYERS));
        List<PlayerScoreEntry> players = new ArrayList<>(playerCount);
        for (int i = 0; i < playerCount; i++) {
            String name = buf.readUtf(64);
            int rounds = buf.readVarInt();
            int points = buf.readVarInt();
            int perkCount = Math.max(0, Math.min(buf.readVarInt(), MAX_PERKS));
            List<String> perks = new ArrayList<>(perkCount);
            for (int j = 0; j < perkCount; j++) {
                perks.add(buf.readUtf(96));
            }
            boolean isViewer = buf.readBoolean();
            boolean eliminated = buf.readBoolean();
            players.add(new PlayerScoreEntry(name, rounds, points, List.copyOf(perks), isViewer, eliminated));
        }
        boolean viewerHasSpider = buf.readBoolean();
        boolean viewerHasIcy = buf.readBoolean();
        return new RoundsScoreHudPayload(
                active, mapName, roundNumber, roundsToWin, pointsPerRound,
                List.copyOf(players), viewerHasSpider, viewerHasIcy
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
