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

    private static void write(RegistryFriendlyByteBuf buf, RoundsScoreHudPayload p) {
        buf.writeBoolean(p.active());
        buf.writeUtf(p.mapName(), 64);
        buf.writeVarInt(p.roundNumber());
        buf.writeVarInt(p.roundsToWin());
        buf.writeVarInt(p.pointsPerRound());
        buf.writeVarInt(p.players().size());
        for (PlayerScoreEntry e : p.players()) {
            buf.writeUtf(e.name(), 48);
            buf.writeVarInt(e.rounds());
            buf.writeVarInt(e.points());
            buf.writeVarInt(e.perks().size());
            for (String s : e.perks()) {
                buf.writeUtf(s, 48);
            }
            buf.writeBoolean(e.isViewer());
            buf.writeBoolean(e.eliminated());
        }
        buf.writeBoolean(p.viewerHasSpider());
        buf.writeBoolean(p.viewerHasIcy());
    }

    private static RoundsScoreHudPayload read(RegistryFriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        String mapName = buf.readUtf(64);
        int roundNumber = buf.readVarInt();
        int roundsToWin = Math.max(1, Math.min(20, buf.readVarInt()));
        int pointsPerRound = Math.max(1, Math.min(5, buf.readVarInt()));
        int playerCount = Math.min(buf.readVarInt(), 24);
        List<PlayerScoreEntry> players = new ArrayList<>(playerCount);
        for (int i = 0; i < playerCount; i++) {
            String name = buf.readUtf(48);
            int rounds = buf.readVarInt();
            int points = buf.readVarInt();
            int perkCount = Math.min(buf.readVarInt(), 32);
            List<String> perks = new ArrayList<>(perkCount);
            for (int j = 0; j < perkCount; j++) {
                perks.add(buf.readUtf(48));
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
