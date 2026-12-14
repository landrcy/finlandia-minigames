package io.github.landrcy.finlandia.swing;

import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.network.SwingActionPayload;
import io.github.landrcy.finlandia.network.SwingStateSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Core server-side elastic-body &amp; dual-arm Spider-Man swinging physics engine for <b>Swing</b>.
 * Shared seamlessly between both {@link SwingGame} and {@link io.github.landrcy.finlandia.testing.TestingGroundsGame}
 * so players can swing, stilt-walk, rubber-punch, balloon-bounce, giraffe-peek, and shrink-crawl in both worlds!
 */
public final class SwingEngine {

    public static final String TOOL_TAG_KEY = "finlandia_swing_tool";
    public static final String TOOL_ELASTIC_HANDS = "elastic_hands";
    public static final String TOOL_STRETCH_PUNCH = "stretch_punch";
    public static final String TOOL_GIANT_FISTS = "giant_fists";
    public static final String TOOL_BALLOON_TORSO = "balloon_torso";
    public static final String TOOL_GIRAFFE_NECK = "giraffe_neck";
    public static final String TOOL_TINY_MODE = "tiny_mode";
    public static final String TOOL_RESET_BODY = "reset_body";

    public static final double MAX_ARM_RANGE = 56.0;
    public static final double PUNCH_RANGE = 22.0;
    public static final double GRAB_RANGE = 24.0;
    public static final float MIN_LEG_SCALE = 0.35f;
    public static final float MAX_LEG_SCALE = 6.5f;

    public static final class ElasticState {
        public boolean leftAnchored = false;
        public Vec3 leftAnchor = Vec3.ZERO;
        public double leftRopeLen = 8.0;

        public boolean rightAnchored = false;
        public Vec3 rightAnchor = Vec3.ZERO;
        public double rightRopeLen = 8.0;

        public boolean reeling = false;
        public int launchCooldownTicks = 0;

        // Temporary visual elastic arm punch / grab beam
        public int punchTicks = 0;
        public boolean punchRightArm = true;
        public Vec3 punchTarget = Vec3.ZERO;
        public int punchCooldownTicks = 0;
        public int slamCooldownTicks = 0;

        // Smooth stackable body-part morph targets & live values
        public float legTarget = 1.0f;
        public float legScale = 1.0f;

        public boolean giantFistsOn = false;
        public float giantFists = 0.0f;

        public boolean balloonOn = false;
        public float balloonTorso = 0.0f;

        public boolean neckHolding = false;
        public float neckStretch = 0.0f;
        public int headbuttTicks = 0;
        public float bigHead = 0.0f;

        public boolean tinyOn = false;
        public float tinyMode = 0.0f;

        // Motion history for rubber-ball Balloon bouncing
        public Vec3 prevVel = Vec3.ZERO;
        public boolean prevOnGround = false;
        public int bounceCooldownTicks = 0;

        public boolean isSwinging() {
            return leftAnchored || rightAnchored;
        }

        public void resetAll() {
            leftAnchored = false;
            rightAnchored = false;
            reeling = false;
            punchTicks = 0;
            legTarget = 1.0f;
            giantFistsOn = false;
            balloonOn = false;
            neckHolding = false;
            headbuttTicks = 0;
            tinyOn = false;
        }
    }

    private final Map<UUID, ElasticState> states = new HashMap<>();

    public void enablePlayer(ServerPlayer player) {
        if (player == null) return;
        states.put(player.getUUID(), new ElasticState());
        applyBodyAttributes(player, states.get(player.getUUID()));
        sendSingleSync(player, true);
    }

    public void disablePlayer(ServerPlayer player) {
        if (player == null) return;
        states.remove(player.getUUID());
        PlayerStateStore.resetPlayerAttributes(player);
        player.setNoGravity(false);
        player.fallDistance = 0.0;
        sendSingleSync(player, false);
    }

    public boolean isEnabled(UUID uuid) {
        return states.containsKey(uuid);
    }

    public ElasticState getState(UUID uuid) {
        return states.get(uuid);
    }

    public void clearAll(MinecraftServer server) {
        for (UUID uuid : new ArrayList<>(states.keySet())) {
            ServerPlayer sp = server != null ? server.getPlayerList().getPlayer(uuid) : null;
            if (sp != null) {
                disablePlayer(sp);
            }
        }
        states.clear();
    }

    // --- Swing Sandbox Hotbar Kit ---

    public static String getSwingToolId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return "";
        return cd.copyTag().getStringOr(TOOL_TAG_KEY, "");
    }

    public static boolean isSwingTool(ItemStack stack) {
        return !getSwingToolId(stack).isEmpty();
    }

    public static void giveSwingHotbar(ServerPlayer player) {
        player.getInventory().setItem(0, createTool(
                Items.SLIME_BALL, TOOL_ELASTIC_HANDS,
                "Elastic Swing Hands", ChatFormatting.AQUA,
                List.of(
                        "Hold Left-Click: Shoot & Swing Left Arm",
                        "Hold Right-Click: Shoot & Swing Right Arm",
                        "Space: Release & Launch | Shift: Reel / Slingshot",
                        "Hold V / C anytime: Grow / Shrink Stilt Legs!"
                ), true));
        player.getInventory().setItem(1, createTool(
                Items.PISTON, TOOL_STRETCH_PUNCH,
                "Stretch Punch & Grab", ChatFormatting.GOLD,
                List.of(
                        "Left-Click: 22-block Rubber Punch (Huge Knockback)",
                        "Right-Click: 24-block Elastic Yoink Grab!"
                ), false));
        player.getInventory().setItem(2, createTool(
                Items.HONEY_BLOCK, TOOL_GIANT_FISTS,
                "Giant Fists", ChatFormatting.RED,
                List.of(
                        "Toggle giant swollen fists (stays active while swinging!)",
                        "Left-Click: Heavy Smash | Right-Click: Ground-Pound / Wall-Climb"
                ), false));
        player.getInventory().setItem(3, createTool(
                Items.WIND_CHARGE, TOOL_BALLOON_TORSO,
                "Balloon Torso", ChatFormatting.LIGHT_PURPLE,
                List.of(
                        "Inflate giant rubber torso (stays active while swinging!)",
                        "Low-gravity float + auto-bounce off floors & walls!"
                ), false));
        player.getInventory().setItem(4, createTool(
                Items.SPYGLASS, TOOL_GIRAFFE_NECK,
                "Giraffe Neck & Big Head", ChatFormatting.YELLOW,
                List.of(
                        "Hold Right-Click: Stretch neck +3.5b up to peek over roofs!",
                        "Left-Click: Giant Headbutt lunge!"
                ), false));
        player.getInventory().setItem(5, createTool(
                Items.CHORUS_FRUIT, TOOL_TINY_MODE,
                "Tiny Shrink Mode", ChatFormatting.GREEN,
                List.of(
                        "Toggle 0.35x Mini-Steve to squeeze through 1-block vents!"
                ), false));
        player.getInventory().setItem(6, createTool(
                Items.MILK_BUCKET, TOOL_RESET_BODY,
                "Reset Body", ChatFormatting.WHITE,
                List.of(
                        "Smoothly snap all morphs & stilts back to normal Steve."
                ), false));
        player.containerMenu.broadcastChanges();
    }

    private static ItemStack createTool(Item item, String id, String name, ChatFormatting color, List<String> loreLines, boolean glint) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name)
                .withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
        List<Component> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        stack.set(DataComponents.LORE, new ItemLore(lore));
        if (glint) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        }
        CompoundTag tag = new CompoundTag();
        tag.putString(TOOL_TAG_KEY, id);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    // --- C2S Action Handling ---

    public void handleAction(ServerPlayer player, SwingActionPayload payload) {
        if (player == null || player.isRemoved() || !player.isAlive() || player.isSpectator()) {
            return;
        }
        ElasticState st = states.get(player.getUUID());
        if (st == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        switch (payload.action()) {
            case SwingActionPayload.LEFT_ARM_SHOOT -> shootArm(level, player, st, false);
            case SwingActionPayload.LEFT_ARM_RELEASE -> {
                if (st.leftAnchored) {
                    st.leftAnchored = false;
                    SoundHelper.play(player, SoundEvents.SLIME_SQUISH_SMALL, 0.45f, 1.35f);
                }
            }
            case SwingActionPayload.RIGHT_ARM_SHOOT -> shootArm(level, player, st, true);
            case SwingActionPayload.RIGHT_ARM_RELEASE -> {
                if (st.rightAnchored) {
                    st.rightAnchored = false;
                    SoundHelper.play(player, SoundEvents.SLIME_SQUISH_SMALL, 0.45f, 1.35f);
                }
            }
            case SwingActionPayload.SWING_LAUNCH -> performSwingLaunch(level, player, st);
            case SwingActionPayload.REEL_SET -> st.reeling = payload.value() > 0.5f;
            case SwingActionPayload.LEG_DELTA -> {
                float delta = Mth.clamp(payload.value(), -0.55f, 0.55f);
                st.legTarget = Mth.clamp(st.legTarget + delta, MIN_LEG_SCALE, MAX_LEG_SCALE);
            }
            case SwingActionPayload.STRETCH_PUNCH -> performStretchPunch(level, player, st);
            case SwingActionPayload.STRETCH_GRAB -> performStretchGrab(level, player, st);
            case SwingActionPayload.TOGGLE_GIANT_FISTS -> {
                st.giantFistsOn = !st.giantFistsOn;
                SoundHelper.play(player, SoundEvents.SLIME_JUMP, 0.8f, st.giantFistsOn ? 0.65f : 1.3f);
                player.sendSystemMessage(Component.literal(st.giantFistsOn ? "GIANT FISTS: ON" : "GIANT FISTS: OFF")
                        .withStyle(st.giantFistsOn ? ChatFormatting.RED : ChatFormatting.GRAY, ChatFormatting.BOLD), true);
            }
            case SwingActionPayload.GIANT_FIST_SMASH -> performGiantFistSmash(level, player, st);
            case SwingActionPayload.GIANT_FIST_SLAM -> performGiantFistSlamOrClimb(level, player, st);
            case SwingActionPayload.TOGGLE_BALLOON -> {
                st.balloonOn = !st.balloonOn;
                SoundHelper.play(player, SoundEvents.BREEZE_IDLE_AIR, 0.9f, st.balloonOn ? 0.85f : 1.45f);
                player.sendSystemMessage(Component.literal(st.balloonOn ? "BALLOON TORSO: INFLATED!" : "BALLOON TORSO: DEFLATED")
                        .withStyle(st.balloonOn ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY, ChatFormatting.BOLD), true);
                applyBodyAttributes(player, st);
            }
            case SwingActionPayload.NECK_HOLD_SET -> st.neckHolding = payload.value() > 0.5f;
            case SwingActionPayload.GIANT_HEADBUTT -> performGiantHeadbutt(level, player, st);
            case SwingActionPayload.TOGGLE_TINY -> {
                st.tinyOn = !st.tinyOn;
                if (st.tinyOn && st.legTarget > 1.2f) {
                    st.legTarget = 1.0f;
                }
                SoundHelper.play(player, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.7f, st.tinyOn ? 1.65f : 0.85f);
                player.sendSystemMessage(Component.literal(st.tinyOn ? "TINY MODE: 0.35x MINI-STEVE!" : "TINY MODE: NORMAL SIZE")
                        .withStyle(st.tinyOn ? ChatFormatting.GREEN : ChatFormatting.GRAY, ChatFormatting.BOLD), true);
                applyBodyAttributes(player, st);
            }
            case SwingActionPayload.RESET_BODY -> {
                st.resetAll();
                SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.25f);
                player.sendSystemMessage(Component.literal("BODY RESET -> Normal Steve")
                        .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD), true);
                applyBodyAttributes(player, st);
            }
            default -> {}
        }
    }

    private void shootArm(ServerLevel level, ServerPlayer player, ElasticState st, boolean rightArm) {
        Vec3 eye = getMorphEyePosition(player, st);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(MAX_ARM_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            // Subtle sky/ledge magnetism: test 2 slight upward pitch offsets so high rooftop rims feel great to catch!
            Vec3 upLook = look.add(0, 0.08, 0).normalize();
            hit = level.clip(new ClipContext(eye, eye.add(upLook.scale(MAX_ARM_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        }
        if (hit.getType() != HitResult.Type.BLOCK) {
            SoundHelper.play(player, SoundEvents.UI_BUTTON_CLICK, 0.35f, 0.7f);
            return;
        }

        Vec3 anchor = hit.getLocation();
        double dist = Math.max(2.2, eye.distanceTo(anchor) * 0.94);
        if (rightArm) {
            st.rightAnchored = true;
            st.rightAnchor = anchor;
            st.rightRopeLen = dist;
        } else {
            st.leftAnchored = true;
            st.leftAnchor = anchor;
            st.leftRopeLen = dist;
        }

        // Instant slight elastic tug toward the grab point so latching feels snappy & alive
        Vec3 dir = anchor.subtract(eye).normalize();
        Vec3 vel = player.getDeltaMovement().add(dir.scale(0.16)).add(0.0, 0.06, 0.0);
        setVelocitySynced(player, vel);

        level.sendParticles(ParticleTypes.CLOUD, anchor.x, anchor.y, anchor.z, 5, 0.12, 0.12, 0.12, 0.03);
        SoundHelper.play(player, SoundEvents.SLIME_ATTACK, 0.85f, rightArm ? 1.25f : 1.05f);
        SoundHelper.play(player, SoundEvents.FISHING_BOBBER_THROW, 0.75f, 1.35f);
    }

    private void performSwingLaunch(ServerLevel level, ServerPlayer player, ElasticState st) {
        if (!st.isSwinging() || st.launchCooldownTicks > 0) {
            return;
        }
        boolean both = st.leftAnchored && st.rightAnchored;
        st.leftAnchored = false;
        st.rightAnchored = false;
        st.launchCooldownTicks = 6;

        Vec3 look = player.getLookAngle().normalize();
        Vec3 cur = player.getDeltaMovement();
        double boostForward = both ? 0.88 : 0.62;
        double boostUp = both ? 0.72 : 0.56;
        Vec3 launched = new Vec3(
                cur.x * 1.12 + look.x * boostForward,
                Math.max(cur.y * 0.85, 0.15) + boostUp,
                cur.z * 1.12 + look.z * boostForward
        );
        launched = clampSpeed(launched, 2.55);
        setVelocitySynced(player, launched);
        player.fallDistance = 0.0;

        level.sendParticles(ParticleTypes.GUST, player.getX(), player.getY() + 0.5, player.getZ(), 1, 0, 0, 0, 0);
        SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST, 0.85f, both ? 1.35f : 1.15f);
    }

    private void performStretchPunch(ServerLevel level, ServerPlayer player, ElasticState st) {
        if (st.punchCooldownTicks > 0) return;
        st.punchCooldownTicks = 8;

        Vec3 eye = getMorphEyePosition(player, st);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(PUNCH_RANGE));

        BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDist = blockHit.getType() == HitResult.Type.BLOCK ? eye.distanceTo(blockHit.getLocation()) : PUNCH_RANGE;
        Vec3 hitPos = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;

        LivingEntity hitEntity = findTargetLiving(level, player, eye, look, maxDist, 1.35);
        if (hitEntity != null) {
            hitPos = hitEntity.position().add(0, hitEntity.getBbHeight() * 0.55, 0);
            float mult = st.giantFistsOn ? 1.65f : 1.0f;
            hitEntity.hurtServer(level, level.damageSources().playerAttack(player), 4.0f * mult);
            Vec3 kb = look.scale(1.65 * mult).add(0, 0.52 * mult, 0);
            hitEntity.setDeltaMovement(hitEntity.getDeltaMovement().add(kb));
            hitEntity.syncVelocity = true;
            if (hitEntity instanceof ServerPlayer targetSp) {
                targetSp.connection.send(new ClientboundSetEntityMotionPacket(targetSp));
            }
            level.sendParticles(ParticleTypes.EXPLOSION, hitPos.x, hitPos.y, hitPos.z, 1, 0, 0, 0, 0);
            SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0f, 0.85f);
        } else if (blockHit.getType() == HitResult.Type.BLOCK) {
            // Punching a wall pushes YOU away like an elastic springboard!
            Vec3 push = look.scale(-0.85).add(0, 0.35, 0);
            setVelocitySynced(player, player.getDeltaMovement().add(push));
            level.sendParticles(ParticleTypes.CLOUD, hitPos.x, hitPos.y, hitPos.z, 8, 0.2, 0.2, 0.2, 0.05);
            SoundHelper.play(player, SoundEvents.SLIME_JUMP, 0.9f, 0.9f);
        } else {
            SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.85f, 1.25f);
        }

        st.punchTicks = 7;
        st.punchRightArm = true;
        st.punchTarget = hitPos;
    }

    private void performStretchGrab(ServerLevel level, ServerPlayer player, ElasticState st) {
        if (st.punchCooldownTicks > 0) return;
        st.punchCooldownTicks = 10;

        Vec3 eye = getMorphEyePosition(player, st);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(GRAB_RANGE));

        BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double maxDist = blockHit.getType() == HitResult.Type.BLOCK ? eye.distanceTo(blockHit.getLocation()) : GRAB_RANGE;
        Vec3 hitPos = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;

        LivingEntity target = findTargetLiving(level, player, eye, look, maxDist, 1.55);
        if (target != null) {
            hitPos = target.position().add(0, target.getBbHeight() * 0.55, 0);
            Vec3 pull = eye.subtract(hitPos);
            double dist = Math.max(1.0, pull.length());
            Vec3 vel = pull.normalize().scale(Math.min(2.1, 0.65 + dist * 0.08)).add(0, 0.42, 0);
            target.setDeltaMovement(vel);
            target.syncVelocity = true;
            if (target instanceof ServerPlayer targetSp) {
                targetSp.connection.send(new ClientboundSetEntityMotionPacket(targetSp));
            }
            SoundHelper.play(player, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.0f, 0.85f);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, hitPos.x, hitPos.y, hitPos.z, 1, 0, 0, 0, 0);
        } else if (blockHit.getType() == HitResult.Type.BLOCK) {
            // Grabbing a wall zips you straight to it!
            Vec3 pull = hitPos.subtract(eye).normalize().scale(1.35).add(0, 0.35, 0);
            setVelocitySynced(player, pull);
            SoundHelper.play(player, SoundEvents.SLIME_ATTACK, 0.9f, 1.3f);
        } else {
            SoundHelper.play(player, SoundEvents.FISHING_BOBBER_THROW, 0.7f, 0.9f);
        }

        st.punchTicks = 8;
        st.punchRightArm = false;
        st.punchTarget = hitPos;
    }

    private void performGiantFistSmash(ServerLevel level, ServerPlayer player, ElasticState st) {
        if (!st.giantFistsOn) {
            st.giantFistsOn = true;
        }
        if (st.punchCooldownTicks > 0) return;
        st.punchCooldownTicks = 10;

        Vec3 eye = getMorphEyePosition(player, st);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 center = eye.add(look.scale(2.8));
        AABB box = new AABB(center.x - 2.6, center.y - 2.0, center.z - 2.6, center.x + 2.6, center.y + 2.0, center.z + 2.6);
        int hits = 0;
        for (Entity e : level.getEntities(player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
            LivingEntity le = (LivingEntity) e;
            le.hurtServer(level, level.damageSources().playerAttack(player), 6.0f);
            Vec3 kb = look.scale(1.95).add(0, 0.68, 0);
            le.setDeltaMovement(le.getDeltaMovement().add(kb));
            le.syncVelocity = true;
            if (le instanceof ServerPlayer sp) {
                sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            }
            hits++;
        }
        level.sendParticles(ParticleTypes.GUST, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        SoundHelper.play(player, hits > 0 ? SoundEvents.MACE_SMASH_GROUND : SoundEvents.PLAYER_ATTACK_STRONG, 1.0f, 0.75f);
    }

    private void performGiantFistSlamOrClimb(ServerLevel level, ServerPlayer player, ElasticState st) {
        if (!st.giantFistsOn) {
            st.giantFistsOn = true;
        }
        if (st.slamCooldownTicks > 0) return;
        st.slamCooldownTicks = 8;

        // Check if facing a wall within 2.5 blocks -> Giant Fist Wall-Climb!
        Vec3 eye = getMorphEyePosition(player, st);
        Vec3 horizLook = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
        if (horizLook.lengthSqr() > 0.01) {
            horizLook = horizLook.normalize();
            BlockHitResult wall = level.clip(new ClipContext(eye, eye.add(horizLook.scale(2.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (wall.getType() == HitResult.Type.BLOCK && !player.onGround()) {
                Vec3 climb = new Vec3(horizLook.x * 0.15, 0.92, horizLook.z * 0.15);
                setVelocitySynced(player, climb);
                player.fallDistance = 0.0;
                level.sendParticles(ParticleTypes.CLOUD, wall.getLocation().x, wall.getLocation().y, wall.getLocation().z, 6, 0.15, 0.15, 0.15, 0.04);
                SoundHelper.play(player, SoundEvents.SLIME_JUMP, 0.9f, 0.7f);
                return;
            }
        }

        // Otherwise Ground-Pound Bounce shockwave!
        Vec3 p = player.position();
        AABB shock = new AABB(p.x - 4.5, p.y - 2.0, p.z - 4.5, p.x + 4.5, p.y + 3.0, p.z + 4.5);
        for (Entity e : level.getEntities(player, shock, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
            LivingEntity le = (LivingEntity) e;
            Vec3 away = le.position().subtract(p);
            away = away.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : away.normalize();
            le.setDeltaMovement(away.x * 1.4, 0.95, away.z * 1.4);
            le.syncVelocity = true;
            if (le instanceof ServerPlayer sp) {
                sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            }
        }
        setVelocitySynced(player, new Vec3(player.getDeltaMovement().x * 1.2, 1.12, player.getDeltaMovement().z * 1.2));
        player.fallDistance = 0.0;
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, p.x, p.y + 0.2, p.z, 2, 0.6, 0.1, 0.6, 0.0);
        SoundHelper.play(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 0.95f, 0.9f);
    }

    private void performGiantHeadbutt(ServerLevel level, ServerPlayer player, ElasticState st) {
        if (st.punchCooldownTicks > 0) return;
        st.punchCooldownTicks = 12;
        st.headbuttTicks = 14;

        Vec3 look = player.getLookAngle().normalize();
        setVelocitySynced(player, new Vec3(look.x * 1.25, Math.max(0.28, look.y * 0.75 + 0.28), look.z * 1.25));

        Vec3 eye = getMorphEyePosition(player, st);
        LivingEntity target = findTargetLiving(level, player, eye, look, 5.5, 1.6);
        if (target != null) {
            target.hurtServer(level, level.damageSources().playerAttack(player), 5.0f);
            target.setDeltaMovement(look.scale(1.85).add(0, 0.62, 0));
            target.syncVelocity = true;
            if (target instanceof ServerPlayer sp) {
                sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            }
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 14, 0.3, 0.3, 0.3, 0.15);
            SoundHelper.play(player, SoundEvents.ANVIL_LAND, 0.65f, 1.45f);
        } else {
            SoundHelper.play(player, SoundEvents.GOAT_RAM_IMPACT, 0.9f, 1.15f);
        }
    }

    // --- Per-Tick Fluid Physics & Sync ---

    public void tickPlayers(MinecraftServer server, Collection<ServerPlayer> activePlayers) {
        if (activePlayers.isEmpty()) return;

        // Group active players by dimension for clean multiplayer morph sync
        Map<ServerLevel, List<ServerPlayer>> byLevel = new HashMap<>();
        for (ServerPlayer player : activePlayers) {
            if (player == null || player.isRemoved() || player.hasDisconnected()) continue;
            ElasticState st = states.computeIfAbsent(player.getUUID(), ignored -> new ElasticState());
            tickSinglePlayer(player, st);
            if (player.level() instanceof ServerLevel sl) {
                byLevel.computeIfAbsent(sl, k -> new ArrayList<>()).add(player);
            }
        }

        // Broadcast SwingStateSyncPayload to every active player in each dimension
        for (Map.Entry<ServerLevel, List<ServerPlayer>> entry : byLevel.entrySet()) {
            List<ServerPlayer> group = entry.getValue();
            List<SwingStateSyncPayload.PlayerMorph> morphs = new ArrayList<>(group.size());
            for (ServerPlayer sp : group) {
                ElasticState st = states.get(sp.getUUID());
                if (st == null) continue;
                morphs.add(new SwingStateSyncPayload.PlayerMorph(
                        sp.getId(),
                        st.leftAnchored, st.leftAnchor.x, st.leftAnchor.y, st.leftAnchor.z,
                        st.rightAnchored, st.rightAnchor.x, st.rightAnchor.y, st.rightAnchor.z,
                        st.punchTicks > 0, st.punchRightArm, st.punchTarget.x, st.punchTarget.y, st.punchTarget.z,
                        st.legScale,
                        st.giantFists,
                        st.balloonTorso,
                        st.neckStretch,
                        st.bigHead,
                        st.tinyMode
                ));
            }
            SwingStateSyncPayload payload = new SwingStateSyncPayload(true, morphs);
            for (ServerPlayer viewer : group) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }

    private void tickSinglePlayer(ServerPlayer player, ElasticState st) {
        if (st.launchCooldownTicks > 0) st.launchCooldownTicks--;
        if (st.punchTicks > 0) st.punchTicks--;
        if (st.punchCooldownTicks > 0) st.punchCooldownTicks--;
        if (st.slamCooldownTicks > 0) st.slamCooldownTicks--;
        if (st.headbuttTicks > 0) st.headbuttTicks--;
        if (st.bounceCooldownTicks > 0) st.bounceCooldownTicks--;

        // Smooth springy morph interpolation (gives that fluid rubbery feel!)
        float prevLeg = st.legScale;
        st.legScale = Mth.lerp(0.28f, st.legScale, st.legTarget);
        if (Math.abs(st.legScale - st.legTarget) < 0.005f) st.legScale = st.legTarget;

        st.giantFists = Mth.lerp(0.25f, st.giantFists, st.giantFistsOn ? 1.0f : 0.0f);
        st.balloonTorso = Mth.lerp(0.22f, st.balloonTorso, st.balloonOn ? 1.0f : 0.0f);
        st.neckStretch = Mth.lerp(0.24f, st.neckStretch, st.neckHolding ? 1.0f : 0.0f);
        st.bigHead = Mth.lerp(0.28f, st.bigHead, st.headbuttTicks > 0 ? 1.0f : 0.0f);
        st.tinyMode = Mth.lerp(0.25f, st.tinyMode, st.tinyOn ? 1.0f : 0.0f);

        if (Math.abs(st.legScale - prevLeg) > 0.01f) {
            applyBodyAttributes(player, st);
        }

        // Always zero fall damage in Swing / Testing Grounds elastic mode
        player.fallDistance = 0.0;

        // 1. Dual-Arm Spider-Man Pendulum Physics!
        if (st.isSwinging()) {
            applyPendulumPhysics(player, st);
        }

        // 2. Balloon Torso Rubber-Ball Bounce Physics!
        if (st.balloonOn && st.bounceCooldownTicks == 0) {
            applyBalloonBounce(player, st);
        }

        st.prevVel = player.getDeltaMovement();
        st.prevOnGround = player.onGround();
    }

    /**
     * Pure deterministic pendulum constraint solver (also unit-tested in {@code SwingAndTestingTest}!).
     */
    public static Vec3 solvePendulumStep(
            Vec3 playerPos,
            Vec3 currentVel,
            Vec3 anchor,
            double ropeLen,
            Vec3 lookDir,
            boolean reeling
    ) {
        Vec3 toPlayer = playerPos.subtract(anchor);
        double dist = toPlayer.length();
        if (dist < 0.05) {
            return currentVel;
        }
        Vec3 radialOut = toPlayer.scale(1.0 / dist);
        Vec3 vel = currentVel;

        // Gentle swing gravity + forward look pumping so carving arcs feels effortless
        vel = vel.add(0.0, -0.042, 0.0);
        Vec3 horizLook = new Vec3(lookDir.x, 0.0, lookDir.z);
        if (horizLook.lengthSqr() > 0.001) {
            vel = vel.add(horizLook.normalize().scale(0.036));
        }

        if (reeling) {
            // Slingshot zip straight toward the anchor!
            vel = vel.add(radialOut.scale(-0.22)).add(0.0, 0.055, 0.0);
        }

        // Apply taut-rope constraint whenever player reaches or exceeds ropeLen
        if (dist >= ropeLen) {
            double outwardSpeed = vel.dot(radialOut);
            if (outwardSpeed > 0.0) {
                // Redirect outward velocity cleanly into tangential swing momentum!
                vel = vel.subtract(radialOut.scale(outwardSpeed * 1.04));
            }
            // Elastic tension pull proportional to overstretch (springy, never rigid jitter)
            double stretch = Math.min(8.0, dist - ropeLen);
            vel = vel.subtract(radialOut.scale(0.085 + stretch * 0.14));
        }

        // Light aerodynamic drag so you keep thrilling speed without infinite runaway
        return clampSpeed(vel.scale(0.992), 2.45);
    }

    private void applyPendulumPhysics(ServerPlayer player, ElasticState st) {
        Vec3 pos = getMorphEyePosition(player, st);
        Vec3 vel = player.getDeltaMovement();
        Vec3 look = player.getLookAngle().normalize();

        if (st.reeling) {
            if (st.leftAnchored) st.leftRopeLen = Math.max(2.0, st.leftRopeLen - 0.85);
            if (st.rightAnchored) st.rightRopeLen = Math.max(2.0, st.rightRopeLen - 0.85);
        }

        if (st.leftAnchored && st.rightAnchored) {
            // Dual-arm Spider-Man slingshot! Pulls smoothly toward the midpoint of both buildings!
            Vec3 midAnchor = st.leftAnchor.add(st.rightAnchor).scale(0.5);
            double midRope = Math.min(st.leftRopeLen, st.rightRopeLen) * 0.92;
            vel = solvePendulumStep(pos, vel, midAnchor, midRope, look, st.reeling);
            if (st.reeling) {
                vel = vel.add(midAnchor.subtract(pos).normalize().scale(0.14));
            }
        } else if (st.leftAnchored) {
            vel = solvePendulumStep(pos, vel, st.leftAnchor, st.leftRopeLen, look, st.reeling);
        } else if (st.rightAnchored) {
            vel = solvePendulumStep(pos, vel, st.rightAnchor, st.rightRopeLen, look, st.reeling);
        }

        // Auto-release if you somehow teleported way beyond max range
        if (st.leftAnchored && pos.distanceTo(st.leftAnchor) > MAX_ARM_RANGE + 18.0) st.leftAnchored = false;
        if (st.rightAnchored && pos.distanceTo(st.rightAnchor) > MAX_ARM_RANGE + 18.0) st.rightAnchored = false;

        setVelocitySynced(player, vel);
    }

    private void applyBalloonBounce(ServerPlayer player, ElasticState st) {
        Vec3 cur = player.getDeltaMovement();
        boolean bounced = false;
        Vec3 out = cur;

        // Floor rubber-ball bounce!
        if (player.onGround() && !st.prevOnGround && st.prevVel.y < -0.22 && !player.isShiftKeyDown()) {
            double bounceY = Mth.clamp(-st.prevVel.y * 0.92 + 0.24, 0.52, 1.35);
            out = new Vec3(cur.x * 1.12, bounceY, cur.z * 1.12);
            bounced = true;
        }

        // Wall rubber-ball bounce!
        if (player.horizontalCollision && (Math.abs(st.prevVel.x) > 0.14 || Math.abs(st.prevVel.z) > 0.14)) {
            double rx = Math.abs(cur.x) < 0.04 ? -st.prevVel.x * 0.95 : cur.x;
            double rz = Math.abs(cur.z) < 0.04 ? -st.prevVel.z * 0.95 : cur.z;
            out = new Vec3(rx, Math.max(out.y, 0.42), rz);
            bounced = true;
        }

        if (bounced) {
            st.bounceCooldownTicks = 5;
            setVelocitySynced(player, clampSpeed(out, 2.2));
            SoundHelper.play(player, SoundEvents.SLIME_JUMP, 0.95f, 0.72f);
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.3, player.getZ(), 8, 0.35, 0.15, 0.35, 0.05);
            }
        }
    }

    private void applyBodyAttributes(ServerPlayer player, ElasticState st) {
        float effectiveScale = st.tinyOn ? 0.35f : 1.0f;
        var scaleAttr = player.getAttribute(Attributes.SCALE);
        if (scaleAttr != null && Math.abs(scaleAttr.getBaseValue() - effectiveScale) > 0.001) {
            scaleAttr.setBaseValue(effectiveScale);
            player.refreshDimensions();
        }

        // Tall Stilt Legs -> huge step height (up to 2.65 blocks!) + springy jumps + longer stride speed!
        float legExtra = Math.max(0.0f, st.legScale - 1.0f);
        var stepAttr = player.getAttribute(Attributes.STEP_HEIGHT);
        if (stepAttr != null) {
            double targetStep = st.tinyOn ? 0.55 : (0.6 + Math.min(2.05, legExtra * 0.42));
            stepAttr.setBaseValue(targetStep);
        }

        var jumpAttr = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jumpAttr != null) {
            double targetJump = 0.42 + Math.min(0.28, legExtra * 0.052) + (st.balloonOn ? 0.14 : 0.0);
            jumpAttr.setBaseValue(targetJump);
        }

        var speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            double mult = st.tinyOn ? 1.15 : (1.0 + Math.min(0.55, legExtra * 0.10));
            speedAttr.setBaseValue(0.10000000149011612 * mult);
        }

        var gravityAttr = player.getAttribute(Attributes.GRAVITY);
        if (gravityAttr != null) {
            gravityAttr.setBaseValue(st.balloonOn ? 0.032 : 0.08);
        }

        var safeFallAttr = player.getAttribute(Attributes.SAFE_FALL_DISTANCE);
        if (safeFallAttr != null) {
            safeFallAttr.setBaseValue(256.0);
        }
    }

    public static Vec3 getMorphEyePosition(ServerPlayer player, ElasticState st) {
        double extraY = st != null ? computeExtraEyeHeight(st.legScale, st.neckStretch, st.tinyMode) : 0.0;
        return player.getEyePosition().add(0.0, extraY, 0.0);
    }

    /**
     * Exact extra camera &amp; eye elevation (in blocks) produced by stilt legs + giraffe neck,
     * shared by server raycasts AND client {@code SwingCameraMixin}!
     */
    public static double computeExtraEyeHeight(float legScale, float neckStretch, float tinyMode) {
        double scaleFactor = Mth.lerp(tinyMode, 1.0, 0.35);
        double legLift = (legScale - 1.0) * 0.75 * scaleFactor; // Vanilla leg = 12px = 0.75 blocks!
        double neckLift = neckStretch * 3.5 * scaleFactor;
        return legLift + neckLift;
    }

    private static LivingEntity findTargetLiving(ServerLevel level, ServerPlayer shooter, Vec3 eye, Vec3 dir, double maxDist, double radius) {
        AABB search = new AABB(eye, eye.add(dir.scale(maxDist))).inflate(radius + 1.0);
        LivingEntity best = null;
        double bestDist = maxDist;
        for (Entity e : level.getEntities(shooter, search, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
            AABB bb = e.getBoundingBox().inflate(radius);
            var hit = bb.clip(eye, eye.add(dir.scale(maxDist)));
            if (hit.isPresent()) {
                double d = eye.distanceTo(hit.get());
                if (d < bestDist) {
                    bestDist = d;
                    best = (LivingEntity) e;
                }
            }
        }
        return best;
    }

    private static Vec3 clampSpeed(Vec3 v, double maxSpeed) {
        double lenSq = v.lengthSqr();
        if (lenSq > maxSpeed * maxSpeed) {
            return v.scale(maxSpeed / Math.sqrt(lenSq));
        }
        return v;
    }

    private static void setVelocitySynced(ServerPlayer player, Vec3 vel) {
        player.setDeltaMovement(vel);
        player.syncVelocity = true;
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private static void sendSingleSync(ServerPlayer player, boolean enabled) {
        ServerPlayNetworking.send(player, new SwingStateSyncPayload(enabled, List.of()));
    }
}
