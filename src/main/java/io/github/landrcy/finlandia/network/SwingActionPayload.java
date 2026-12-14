package io.github.landrcy.finlandia.network;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server elastic body &amp; Spider-Man dual-arm swinging control packet for <b>Swing</b>
 * (works in both Swing City and the game-wide Testing Grounds!).
 */
public record SwingActionPayload(int action, float value) implements CustomPacketPayload {

    public static final int LEFT_ARM_SHOOT = 0;
    public static final int LEFT_ARM_RELEASE = 1;
    public static final int RIGHT_ARM_SHOOT = 2;
    public static final int RIGHT_ARM_RELEASE = 3;
    public static final int SWING_LAUNCH = 4;      // Space while swinging -> release with upward/forward launch!
    public static final int REEL_SET = 5;          // value > 0.5 -> reeling in with Shift!
    public static final int LEG_DELTA = 6;         // value = +delta (grow stilts) or -delta (shrink stilts)
    public static final int STRETCH_PUNCH = 7;     // LMB on Stretch Punch/Grab
    public static final int STRETCH_GRAB = 8;      // RMB on Stretch Punch/Grab
    public static final int TOGGLE_GIANT_FISTS = 9;
    public static final int GIANT_FIST_SMASH = 10; // LMB on Giant Fists
    public static final int GIANT_FIST_SLAM = 11;  // RMB on Giant Fists (ground-pound or wall-climb!)
    public static final int TOGGLE_BALLOON = 12;
    public static final int NECK_HOLD_SET = 13;    // value > 0.5 -> holding RMB to stretch giraffe neck up!
    public static final int GIANT_HEADBUTT = 14;   // LMB on Giraffe Neck / Big Head
    public static final int TOGGLE_TINY = 15;
    public static final int RESET_BODY = 16;
    // v5.10.20: Body Transformations (Tank, Finger Gun, Boat, Ball, Wings, Helicopter, Spring Coil, Drill) & Full Swarm
    public static final int OPEN_MORPH_MENU = 17;
    public static final int SET_BODY_FORM = 18;         // value = SwingBodyForm ordinal (0..8)
    public static final int CYCLE_BODY_FORM = 19;
    public static final int FORM_PRIMARY_FIRE = 20;     // LMB active form power (Tank Cannon, Finger Gun, Drill, etc.)
    public static final int FORM_SECONDARY_FIRE = 21;   // RMB active form secondary power (Big-Bang Finger Blast, etc.)
    public static final int FORM_JUMP_HOLD = 22;        // value > 0.5 -> holding Space (Wing Flap / Heli Ascend / Ball Hop)
    public static final int FORM_SHIFT_HOLD = 23;       // value > 0.5 -> holding Shift (Spring Coil charge / Heli Descend)
    public static final int SWARM_COMMAND_ACTION = 24;  // LMB Swarm: selected clone(s) Attack / Shoot / Build at crosshair
    public static final int SWARM_COMMAND_MOVE = 25;    // RMB Swarm: march selected clone(s) to crosshair (or summon pack)
    public static final int SWARM_CYCLE_SELECT = 26;    // R key: cycle individual clone selection (ALL -> #1 -> #2 -> ...)
    public static final int SWARM_OPEN_MENU = 27;       // Shift+RMB Swarm: open Swarm Command Menu
    public static final int SWARM_FULL_BODY_TOGGLE = 28;// Dissolve Head->Arms->Torso->Legs into Full Swarm / Reassemble!
    public static final int SWARM_SPECIAL_CYCLE = 29;   // Trigger Swarm Special (Dogpile / Living Tower / 360 Scatter)
    public static final int SWARM_MIMIC_ACTION = 30;    // Mirror player Sword/Bow/Block action across selected Swarm clones

    public static final Type<SwingActionPayload> TYPE =
            new Type<>(FinlandiaMod.id("swing_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwingActionPayload> CODEC =
            StreamCodec.of(
                    (buf, p) -> {
                        buf.writeVarInt(p.action());
                        buf.writeFloat(p.value());
                    },
                    buf -> new SwingActionPayload(buf.readVarInt(), buf.readFloat())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
