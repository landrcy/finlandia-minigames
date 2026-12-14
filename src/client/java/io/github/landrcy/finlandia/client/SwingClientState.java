package io.github.landrcy.finlandia.client;

import io.github.landrcy.finlandia.network.SwingStateSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Client-side live elastic state cache with smooth per-frame interpolation for all players
 * in <b>Swing</b> and <b>Testing Grounds</b> (1st-person, F5 3rd-person, and multiplayer!).
 */
public final class SwingClientState {

    public static final class ClientMorph {
        public final int entityId;

        public boolean leftAnchored;
        public Vec3 leftAnchor = Vec3.ZERO;
        public float prevLeftExtend = 0.0f;
        public float leftExtend = 0.0f;

        public boolean rightAnchored;
        public Vec3 rightAnchor = Vec3.ZERO;
        public float prevRightExtend = 0.0f;
        public float rightExtend = 0.0f;

        public boolean punchActive;
        public boolean punchRightArm;
        public Vec3 punchTarget = Vec3.ZERO;
        public float prevPunchExtend = 0.0f;
        public float punchExtend = 0.0f;

        public float prevLegScale = 1.0f;
        public float legScale = 1.0f;
        public float targetLegScale = 1.0f;

        public float prevGiantFists = 0.0f;
        public float giantFists = 0.0f;
        public float targetGiantFists = 0.0f;

        public float prevBalloonTorso = 0.0f;
        public float balloonTorso = 0.0f;
        public float targetBalloonTorso = 0.0f;

        public float prevNeckStretch = 0.0f;
        public float neckStretch = 0.0f;
        public float targetNeckStretch = 0.0f;

        public float prevBigHead = 0.0f;
        public float bigHead = 0.0f;
        public float targetBigHead = 0.0f;

        public float prevTinyMode = 0.0f;
        public float tinyMode = 0.0f;
        public float targetTinyMode = 0.0f;

        public int bodyForm = 0;
        public float prevFormProgress = 0.0f;
        public float formProgress = 0.0f;
        public float targetFormProgress = 0.0f;

        public float prevAnimPhase = 0.0f;
        public float animPhase = 0.0f;
        public float targetAnimPhase = 0.0f;

        public float prevSwarmDissolve = 0.0f;
        public float swarmDissolve = 0.0f;
        public float targetSwarmDissolve = 0.0f;

        public float prevSpringCharge = 0.0f;
        public float springCharge = 0.0f;
        public float targetSpringCharge = 0.0f;

        public float prevWingSpread = 0.0f;
        public float wingSpread = 0.0f;

        public float prevRotorPhase = 0.0f;
        public float rotorPhase = 0.0f;

        public ClientMorph(int entityId) {
            this.entityId = entityId;
        }

        public float getLegScale(float pt) { return Mth.lerp(pt, prevLegScale, legScale); }
        public float getGiantFists(float pt) { return Mth.lerp(pt, prevGiantFists, giantFists); }
        public float getBalloonTorso(float pt) { return Mth.lerp(pt, prevBalloonTorso, balloonTorso); }
        public float getNeckStretch(float pt) { return Mth.lerp(pt, prevNeckStretch, neckStretch); }
        public float getBigHead(float pt) { return Mth.lerp(pt, prevBigHead, bigHead); }
        public float getTinyMode(float pt) { return Mth.lerp(pt, prevTinyMode, tinyMode); }
        public float getLeftExtend(float pt) { return Mth.lerp(pt, prevLeftExtend, leftExtend); }
        public float getRightExtend(float pt) { return Mth.lerp(pt, prevRightExtend, rightExtend); }
        public float getPunchExtend(float pt) { return Mth.lerp(pt, prevPunchExtend, punchExtend); }
        public float getFormProgress(float pt) { return Mth.lerp(pt, prevFormProgress, formProgress); }
        public float getAnimPhase(float pt) { return Mth.lerp(pt, prevAnimPhase, animPhase); }
        public float getSwarmDissolve(float pt) { return Mth.lerp(pt, prevSwarmDissolve, swarmDissolve); }
        public float getSpringCharge(float pt) { return Mth.lerp(pt, prevSpringCharge, springCharge); }
        public float getWingSpread(float pt) { return Mth.lerp(pt, prevWingSpread, wingSpread); }
        public float getRotorPhase(float pt) { return Mth.lerp(pt, prevRotorPhase, rotorPhase); }

        public boolean hasAnyVisualMorph() {
            return leftAnchored || rightAnchored || punchActive
                    || leftExtend > 0.01f || rightExtend > 0.01f || punchExtend > 0.01f
                    || Math.abs(legScale - 1.0f) > 0.01f
                    || giantFists > 0.01f || balloonTorso > 0.01f
                    || neckStretch > 0.01f || bigHead > 0.01f || tinyMode > 0.01f
                    || bodyForm != 0 || formProgress > 0.01f || swarmDissolve > 0.01f || springCharge > 0.01f;
        }
    }

    private static volatile boolean swingEnabled = false;
    private static final Map<Integer, ClientMorph> morphs = new HashMap<>();

    private SwingClientState() {}

    public static boolean isSwingEnabled() {
        return swingEnabled;
    }

    public static ClientMorph getMorph(int entityId) {
        return morphs.get(entityId);
    }

    public static Collection<ClientMorph> getAllMorphs() {
        return morphs.values();
    }

    public static boolean isLocalSwinging() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        ClientMorph m = morphs.get(mc.player.getId());
        return m != null && (m.leftAnchored || m.rightAnchored);
    }

    public static int getLocalBodyForm() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        ClientMorph m = morphs.get(mc.player.getId());
        return m != null ? m.bodyForm : 0;
    }

    public static void applySync(SwingStateSyncPayload payload) {
        swingEnabled = payload.swingEnabled();
        if (!swingEnabled) {
            morphs.clear();
            return;
        }
        Set<Integer> seen = new HashSet<>();
        for (SwingStateSyncPayload.PlayerMorph pm : payload.players()) {
            seen.add(pm.entityId());
            ClientMorph m = morphs.computeIfAbsent(pm.entityId(), ClientMorph::new);
            boolean newlyLeft = pm.leftAnchored() && !m.leftAnchored;
            boolean newlyRight = pm.rightAnchored() && !m.rightAnchored;
            boolean newlyPunch = pm.punchActive() && !m.punchActive;

            m.leftAnchored = pm.leftAnchored();
            if (pm.leftAnchored()) {
                m.leftAnchor = new Vec3(pm.lx(), pm.ly(), pm.lz());
                if (newlyLeft) m.leftExtend = 0.15f;
            }
            m.rightAnchored = pm.rightAnchored();
            if (pm.rightAnchored()) {
                m.rightAnchor = new Vec3(pm.rx(), pm.ry(), pm.rz());
                if (newlyRight) m.rightExtend = 0.15f;
            }
            m.punchActive = pm.punchActive();
            m.punchRightArm = pm.punchRightArm();
            if (pm.punchActive()) {
                m.punchTarget = new Vec3(pm.px(), pm.py(), pm.pz());
                if (newlyPunch) m.punchExtend = 0.2f;
            }

            m.targetLegScale = pm.legScale();
            m.targetGiantFists = pm.giantFists();
            m.targetBalloonTorso = pm.balloonTorso();
            m.targetNeckStretch = pm.neckStretch();
            m.targetBigHead = pm.bigHead();
            m.targetTinyMode = pm.tinyMode();
            m.bodyForm = pm.bodyForm();
            m.targetFormProgress = pm.formProgress();
            m.targetAnimPhase = pm.animPhase();
            m.targetSwarmDissolve = pm.swarmDissolve();
            m.targetSpringCharge = pm.springCharge();
        }
        morphs.keySet().removeIf(id -> !seen.contains(id));
    }

    public static void tick(Minecraft mc) {
        if (!swingEnabled || mc.level == null) return;
        for (ClientMorph m : morphs.values()) {
            m.prevLegScale = m.legScale;
            m.prevGiantFists = m.giantFists;
            m.prevBalloonTorso = m.balloonTorso;
            m.prevNeckStretch = m.neckStretch;
            m.prevBigHead = m.bigHead;
            m.prevTinyMode = m.tinyMode;
            m.prevLeftExtend = m.leftExtend;
            m.prevRightExtend = m.rightExtend;
            m.prevPunchExtend = m.punchExtend;
            m.prevFormProgress = m.formProgress;
            m.prevAnimPhase = m.animPhase;
            m.prevSwarmDissolve = m.swarmDissolve;
            m.prevSpringCharge = m.springCharge;
            m.prevWingSpread = m.wingSpread;
            m.prevRotorPhase = m.rotorPhase;

            m.legScale = Mth.lerp(0.45f, m.legScale, m.targetLegScale);
            m.giantFists = Mth.lerp(0.42f, m.giantFists, m.targetGiantFists);
            m.balloonTorso = Mth.lerp(0.40f, m.balloonTorso, m.targetBalloonTorso);
            m.neckStretch = Mth.lerp(0.45f, m.neckStretch, m.targetNeckStretch);
            m.bigHead = Mth.lerp(0.45f, m.bigHead, m.targetBigHead);
            m.tinyMode = Mth.lerp(0.42f, m.tinyMode, m.targetTinyMode);
            m.formProgress = Mth.lerp(0.42f, m.formProgress, m.targetFormProgress);
            m.animPhase = Mth.lerp(0.65f, m.animPhase, m.targetAnimPhase);
            m.swarmDissolve = Mth.lerp(0.55f, m.swarmDissolve, m.targetSwarmDissolve);
            m.springCharge = Mth.lerp(0.45f, m.springCharge, m.targetSpringCharge);

            // Smooth ground-folded -> airborne-spread wing transition & high-RPM rotor spin!
            var ent = mc.level.getEntity(m.entityId);
            boolean airborne = ent != null && !ent.onGround();
            float targetSpread = (m.bodyForm == 5) ? (airborne ? 1.0f : 0.18f) : 0.0f;
            m.wingSpread = Mth.lerp(0.24f, m.wingSpread, targetSpread);

            float spinRate = switch (m.bodyForm) {
                case 6 -> airborne ? 1.15f : 0.42f; // Helicopter: fast RPM in flight, idle spin on ground!
                case 8 -> 0.95f;                     // Drill Torpedo high-speed auger spin!
                case 4 -> 0.55f;                     // Rolling Ball continuous spin!
                case 5 -> airborne ? 0.42f : 0.10f;  // Wing flap beat cadence!
                case 3 -> 0.28f;                     // Boat rowing stroke cadence!
                default -> 0.15f;
            };
            m.rotorPhase += spinRate;

            // Fast elastic shoot-out & snap-back for arms!
            m.leftExtend = Mth.lerp(m.leftAnchored ? 0.62f : 0.45f, m.leftExtend, m.leftAnchored ? 1.0f : 0.0f);
            m.rightExtend = Mth.lerp(m.rightAnchored ? 0.62f : 0.45f, m.rightExtend, m.rightAnchored ? 1.0f : 0.0f);
            m.punchExtend = Mth.lerp(m.punchActive ? 0.72f : 0.45f, m.punchExtend, m.punchActive ? 1.0f : 0.0f);
        }
    }

    public static void reset() {
        swingEnabled = false;
        morphs.clear();
    }
}
