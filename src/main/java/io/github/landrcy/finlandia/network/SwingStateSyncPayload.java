package io.github.landrcy.finlandia.network;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-to-client synchronization payload carrying every active Swing player's fluid elastic body state
 * (left/right arm anchors, stretch punch arm, continuous stilt leg height, giant fists, balloon torso,
 * giraffe neck stretch, big head, and tiny mode) so 1st-person, F5 3rd-person, and multiplayer render seamlessly!
 */
public record SwingStateSyncPayload(boolean swingEnabled, List<PlayerMorph> players) implements CustomPacketPayload {

    public record PlayerMorph(
            int entityId,
            boolean leftAnchored,
            double lx, double ly, double lz,
            boolean rightAnchored,
            double rx, double ry, double rz,
            boolean punchActive,
            boolean punchRightArm,
            double px, double py, double pz,
            float legScale,
            float giantFists,
            float balloonTorso,
            float neckStretch,
            float bigHead,
            float tinyMode,
            int bodyForm,
            float formProgress,
            float animPhase,
            float swarmDissolve,
            float springCharge
    ) {}

    public static final Type<SwingStateSyncPayload> TYPE =
            new Type<>(FinlandiaMod.id("swing_state_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwingStateSyncPayload> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeBoolean(p.swingEnabled());
                        buf.writeVarInt(p.players().size());
                        for (PlayerMorph m : p.players()) {
                            buf.writeVarInt(m.entityId());
                            buf.writeBoolean(m.leftAnchored());
                            if (m.leftAnchored()) {
                                buf.writeDouble(m.lx());
                                buf.writeDouble(m.ly());
                                buf.writeDouble(m.lz());
                            }
                            buf.writeBoolean(m.rightAnchored());
                            if (m.rightAnchored()) {
                                buf.writeDouble(m.rx());
                                buf.writeDouble(m.ry());
                                buf.writeDouble(m.rz());
                            }
                            buf.writeBoolean(m.punchActive());
                            if (m.punchActive()) {
                                buf.writeBoolean(m.punchRightArm());
                                buf.writeDouble(m.px());
                                buf.writeDouble(m.py());
                                buf.writeDouble(m.pz());
                            }
                            buf.writeFloat(m.legScale());
                            buf.writeFloat(m.giantFists());
                            buf.writeFloat(m.balloonTorso());
                            buf.writeFloat(m.neckStretch());
                            buf.writeFloat(m.bigHead());
                            buf.writeFloat(m.tinyMode());
                            buf.writeVarInt(m.bodyForm());
                            buf.writeFloat(m.formProgress());
                            buf.writeFloat(m.animPhase());
                            buf.writeFloat(m.swarmDissolve());
                            buf.writeFloat(m.springCharge());
                        }
                    },
                    buf -> {
                        boolean enabled = buf.readBoolean();
                        int count = buf.readVarInt();
                        List<PlayerMorph> list = new ArrayList<>(count);
                        for (int i = 0; i < count; i++) {
                            int eid = buf.readVarInt();
                            boolean la = buf.readBoolean();
                            double lx = 0, ly = 0, lz = 0;
                            if (la) {
                                lx = buf.readDouble();
                                ly = buf.readDouble();
                                lz = buf.readDouble();
                            }
                            boolean ra = buf.readBoolean();
                            double rx = 0, ry = 0, rz = 0;
                            if (ra) {
                                rx = buf.readDouble();
                                ry = buf.readDouble();
                                rz = buf.readDouble();
                            }
                            boolean pa = buf.readBoolean();
                            boolean pRight = true;
                            double px = 0, py = 0, pz = 0;
                            if (pa) {
                                pRight = buf.readBoolean();
                                px = buf.readDouble();
                                py = buf.readDouble();
                                pz = buf.readDouble();
                            }
                            float leg = buf.readFloat();
                            float fists = buf.readFloat();
                            float balloon = buf.readFloat();
                            float neck = buf.readFloat();
                            float head = buf.readFloat();
                            float tiny = buf.readFloat();
                            int form = buf.readVarInt();
                            float formProg = buf.readFloat();
                            float animPhase = buf.readFloat();
                            float swarmDissolve = buf.readFloat();
                            float springCharge = buf.readFloat();
                            list.add(new PlayerMorph(eid, la, lx, ly, lz, ra, rx, ry, rz,
                                    pa, pRight, px, py, pz, leg, fists, balloon, neck, head, tiny,
                                    form, formProg, animPhase, swarmDissolve, springCharge));
                        }
                        return new SwingStateSyncPayload(enabled, list);
                    }
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
