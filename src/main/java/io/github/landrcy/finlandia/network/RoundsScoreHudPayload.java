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
 * (showing both players' names, filled/hollow Round Circles, current Point dots, active map, and perks).
 */
public record RoundsScoreHudPayload(
        boolean active,
        String mapName,
        int roundNumber,
        int roundsToWin,
        int pointsPerRound,
        String nameA,
        int roundsA,
        int pointsA,
        List<String> perksA,
        String nameB,
        int roundsB,
        int pointsB,
        List<String> perksB,
        boolean viewerIsA,
        boolean viewerHasSpider
) implements CustomPacketPayload {

    public static final Identifier ID = FinlandiaMod.id("rounds_hud");
    public static final Type<RoundsScoreHudPayload> TYPE = new Type<>(ID);

    public static RoundsScoreHudPayload hidePacket() {
        return new RoundsScoreHudPayload(false, "", 0, 5, 2, "", 0, 0, List.of(), "", 0, 0, List.of(), true, false);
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
        buf.writeUtf(p.nameA(), 48);
        buf.writeVarInt(p.roundsA());
        buf.writeVarInt(p.pointsA());
        buf.writeVarInt(p.perksA().size());
        for (String s : p.perksA()) buf.writeUtf(s, 48);
        buf.writeUtf(p.nameB(), 48);
        buf.writeVarInt(p.roundsB());
        buf.writeVarInt(p.pointsB());
        buf.writeVarInt(p.perksB().size());
        for (String s : p.perksB()) buf.writeUtf(s, 48);
        buf.writeBoolean(p.viewerIsA());
        buf.writeBoolean(p.viewerHasSpider());
    }

    private static RoundsScoreHudPayload read(RegistryFriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        String mapName = buf.readUtf(64);
        int roundNumber = buf.readVarInt();
        int roundsToWin = Math.max(1, Math.min(20, buf.readVarInt()));
        int pointsPerRound = Math.max(1, Math.min(5, buf.readVarInt()));
        String nameA = buf.readUtf(48);
        int roundsA = buf.readVarInt();
        int pointsA = buf.readVarInt();
        int countA = Math.min(buf.readVarInt(), 32);
        List<String> perksA = new ArrayList<>(countA);
        for (int i = 0; i < countA; i++) perksA.add(buf.readUtf(48));
        String nameB = buf.readUtf(48);
        int roundsB = buf.readVarInt();
        int pointsB = buf.readVarInt();
        int countB = Math.min(buf.readVarInt(), 32);
        List<String> perksB = new ArrayList<>(countB);
        for (int i = 0; i < countB; i++) perksB.add(buf.readUtf(48));
        boolean viewerIsA = buf.readBoolean();
        boolean viewerHasSpider = buf.readBoolean();
        return new RoundsScoreHudPayload(
                active, mapName, roundNumber, roundsToWin, pointsPerRound,
                nameA, roundsA, pointsA, List.copyOf(perksA),
                nameB, roundsB, pointsB, List.copyOf(perksB),
                viewerIsA, viewerHasSpider
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
