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
    public static final String TOOL_BODY_MORPHS = "body_morphs";
    public static final String TOOL_SWARM_CTRL = "swarm_ctrl";
    public static final String TOOL_SWARM_SPLIT = "swarm_split";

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

        // v5.10.20: Full-Body Transformations (Tank, Finger Gun, Boat, Ball, Wings, Helicopter, Spring Coil, Drill)
        public SwingBodyForm bodyForm = SwingBodyForm.NONE;
        public float formProgress = 0.0f;
        public float animPhase = 0.0f;
        public boolean autoBoatOnWater = true;
        public boolean autoBoatActive = false;
        public SwingBodyForm preWaterForm = SwingBodyForm.NONE;
        public int outOfWaterTicks = 0;

        public boolean jumpHeld = false;
        public boolean shiftHeld = false;
        public float springCharge = 0.0f;
        public int formPrimaryCd = 0;
        public int formSecondaryCd = 0;
        public int wingFlapCd = 0;
        public int ballRamCd = 0;
        public int drillDashTicks = 0;
        public boolean wasFullBodyTiny = false;

        // Motion history for rubber-ball Balloon / Ball bouncing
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
            bodyForm = SwingBodyForm.NONE;
            autoBoatActive = false;
            preWaterForm = SwingBodyForm.NONE;
            springCharge = 0.0f;
            drillDashTicks = 0;
        }
    }

    private final Map<UUID, ElasticState> states = new HashMap<>();
    private final SwingSwarmManager swarmManager = new SwingSwarmManager();

    public SwingSwarmManager getSwarmManager() {
        return swarmManager;
    }

    public void enablePlayer(ServerPlayer player) {
        if (player == null) return;
        states.put(player.getUUID(), new ElasticState());
        applyBodyAttributes(player, states.get(player.getUUID()));
        sendSingleSync(player, true);
    }

    public void disablePlayer(ServerPlayer player) {
        if (player == null) return;
        states.remove(player.getUUID());
        swarmManager.removePlayer(player);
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

    public void refreshAttributesForPlayer(ServerPlayer player) {
        if (player == null) return;
        ElasticState st = states.get(player.getUUID());
        if (st != null) {
            applyBodyAttributes(player, st);
        }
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
                Items.NETHER_STAR, TOOL_BODY_MORPHS,
                "Body Transformations", ChatFormatting.GOLD,
                List.of(
                        "Right-Click: Open 9 Body Forms Menu (Tank, Finger Gun, Boat, Ball, Wings, Heli, Spring, Drill!)",
                        "Shift+Right-Click: Quick-Cycle Next Form",
                        "Left-Click: Fire Active Form Power (Tank Cannon / Finger Gun / Drill / Gust!)"
                ), true));
        player.getInventory().setItem(2, createTool(
                Items.ARMOR_STAND, TOOL_SWARM_CTRL,
                "Swarm Controller", ChatFormatting.LIGHT_PURPLE,
                List.of(
                        "Right-Click: Summon Mini-Clones / March Selected Clone(s) to Crosshair",
                        "Left-Click: Command Attack / Volley / Mini-Pillar Build",
                        "Press R: Cycle Individual Clone (#1..#10 / ALL) | Shift+RMB: Swarm Menu"
                ), true));
        player.getInventory().setItem(3, createTool(
                Items.ECHO_SHARD, TOOL_SWARM_SPLIT,
                "Full-Body Swarm Split / Reassemble", ChatFormatting.AQUA,
                List.of(
                        "Click: Dissolve Head→Arms→Torso→Legs into tiny clones (or Reassemble!)",
                        "Shift+Click: Swarm Hive Specials (Dogpile / Living Tower / 360° Scatter!)"
                ), true));
        player.getInventory().setItem(4, createTool(
                Items.PISTON, TOOL_STRETCH_PUNCH,
                "Stretch Punch & Grab", ChatFormatting.YELLOW,
                List.of(
                        "Left-Click: 22-block Rubber Punch (Huge Knockback)",
                        "Right-Click: 24-block Elastic Yoink Grab!"
                ), false));
        // Slots 5–7: Swarm Mimic Gear (Hold these so your Mini-Clones mirror Swords, Bows & Mini-Building Blocks!)
        ItemStack mimicSword = new ItemStack(Items.IRON_SWORD);
        mimicSword.set(DataComponents.CUSTOM_NAME, Component.literal("Swarm Mimic Sword")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.WHITE).withBold(true)));
        mimicSword.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Hold to give all your Mini-Clones tiny Iron Swords!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Swing (LMB) to send selected clones slashing!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
        )));
        player.getInventory().setItem(5, mimicSword);

        ItemStack mimicBow = new ItemStack(Items.BOW);
        mimicBow.set(DataComponents.CUSTOM_NAME, Component.literal("Swarm Mimic Bow")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));
        mimicBow.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Hold to give all your Mini-Clones tiny Bows!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Draw & Release RMB to fire a synced mini-arrow volley!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
        )));
        player.getInventory().setItem(6, mimicBow);

        ItemStack mimicBlocks = new ItemStack(Items.OAK_PLANKS, 64);
        mimicBlocks.set(DataComponents.CUSTOM_NAME, Component.literal("Swarm Mimic Blocks")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)));
        mimicBlocks.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Hold so your Mini-Clones hold tiny Blocks!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("LMB / RMB to make clones build scaled-down mini pillars!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
        )));
        player.getInventory().setItem(7, mimicBlocks);

        // Give arrows in backpack so Mimic Bow fires cleanly too
        player.getInventory().setItem(17, new ItemStack(Items.ARROW, 64));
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

    // --- Public Form & Morph Helpers (used by SwingMorphMenu & handleAction) ---

    public void setBodyForm(ServerPlayer player, SwingBodyForm form, boolean silentAuto) {
        if (player == null || form == null) return;
        ElasticState st = states.get(player.getUUID());
        if (st == null) return;
        if (st.bodyForm == form) return;
        st.bodyForm = form;
        st.formProgress = 0.05f;
        st.springCharge = 0.0f;
        st.drillDashTicks = 0;
        if (!silentAuto) {
            st.autoBoatActive = false;
            SoundHelper.play(player, SoundEvents.SLIME_JUMP, 0.85f, form == SwingBodyForm.NONE ? 1.3f : 0.8f);
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.9, player.getZ(), 16, 0.45, 0.55, 0.45, 0.06);
            }
            SoundHelper.sendActionBar(player, Component.literal("✦ MORPHED: " + form.getDisplayName() + " — " + form.getTagline())
                    .withStyle(form.getColor(), ChatFormatting.BOLD));
        }
        applyBodyAttributes(player, st);
    }

    public void toggleGiantFists(ServerPlayer player) {
        ElasticState st = states.get(player.getUUID());
        if (st == null) return;
        st.giantFistsOn = !st.giantFistsOn;
        SoundHelper.play(player, SoundEvents.SLIME_JUMP, 0.8f, st.giantFistsOn ? 0.65f : 1.3f);
        player.sendSystemMessage(Component.literal(st.giantFistsOn ? "GIANT FISTS: ON" : "GIANT FISTS: OFF")
                .withStyle(st.giantFistsOn ? ChatFormatting.RED : ChatFormatting.GRAY, ChatFormatting.BOLD), true);
    }

    public void toggleBalloon(ServerPlayer player) {
        ElasticState st = states.get(player.getUUID());
        if (st == null) return;
        st.balloonOn = !st.balloonOn;
        SoundHelper.play(player, SoundEvents.BREEZE_IDLE_AIR, 0.9f, st.balloonOn ? 0.85f : 1.45f);
        player.sendSystemMessage(Component.literal(st.balloonOn ? "BALLOON TORSO: INFLATED!" : "BALLOON TORSO: DEFLATED")
                .withStyle(st.balloonOn ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY, ChatFormatting.BOLD), true);
        applyBodyAttributes(player, st);
    }

    public void toggleTiny(ServerPlayer player) {
        ElasticState st = states.get(player.getUUID());
        if (st == null) return;
        st.tinyOn = !st.tinyOn;
        if (st.tinyOn && st.legTarget > 1.2f) {
            st.legTarget = 1.0f;
        }
        SoundHelper.play(player, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.7f, st.tinyOn ? 1.65f : 0.85f);
        player.sendSystemMessage(Component.literal(st.tinyOn ? "TINY MODE: 0.35x MINI-STEVE!" : "TINY MODE: NORMAL SIZE")
                .withStyle(st.tinyOn ? ChatFormatting.GREEN : ChatFormatting.GRAY, ChatFormatting.BOLD), true);
        applyBodyAttributes(player, st);
    }

    public void resetPlayerBody(ServerPlayer player) {
        ElasticState st = states.get(player.getUUID());
        if (st == null) return;
        st.resetAll();
        if (player.level() instanceof ServerLevel sl) {
            swarmManager.dismissAll(sl, player, false);
        }
        SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.25f);
        player.sendSystemMessage(Component.literal("BODY RESET -> Normal Steve")
                .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD), true);
        applyBodyAttributes(player, st);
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
            case SwingActionPayload.TOGGLE_GIANT_FISTS -> toggleGiantFists(player);
            case SwingActionPayload.GIANT_FIST_SMASH -> performGiantFistSmash(level, player, st);
            case SwingActionPayload.GIANT_FIST_SLAM -> performGiantFistSlamOrClimb(level, player, st);
            case SwingActionPayload.TOGGLE_BALLOON -> toggleBalloon(player);
            case SwingActionPayload.NECK_HOLD_SET -> st.neckHolding = payload.value() > 0.5f;
            case SwingActionPayload.GIANT_HEADBUTT -> performGiantHeadbutt(level, player, st);
            case SwingActionPayload.TOGGLE_TINY -> toggleTiny(player);
            case SwingActionPayload.RESET_BODY -> resetPlayerBody(player);
            case SwingActionPayload.OPEN_MORPH_MENU -> SwingMorphMenu.open(player, this);
            case SwingActionPayload.SET_BODY_FORM -> setBodyForm(player, SwingBodyForm.fromOrdinal((int) payload.value()), false);
            case SwingActionPayload.CYCLE_BODY_FORM -> setBodyForm(player, st.bodyForm.next(), false);
            case SwingActionPayload.FORM_PRIMARY_FIRE -> performFormPrimaryPower(level, player, st);
            case SwingActionPayload.FORM_SECONDARY_FIRE -> performFormSecondaryPower(level, player, st);
            case SwingActionPayload.FORM_JUMP_HOLD -> st.jumpHeld = payload.value() > 0.5f;
            case SwingActionPayload.FORM_SHIFT_HOLD -> {
                boolean wasShift = st.shiftHeld;
                st.shiftHeld = payload.value() > 0.5f;
                // Release charged Spring Coil -> rocket launch!
                if (wasShift && !st.shiftHeld && st.bodyForm == SwingBodyForm.SPRING_COIL && st.springCharge > 0.15f) {
                    launchSpringCoil(level, player, st);
                }
            }
            case SwingActionPayload.SWARM_COMMAND_ACTION -> swarmManager.commandMimicAction(level, player);
            case SwingActionPayload.SWARM_COMMAND_MOVE -> swarmManager.commandMoveOrSummon(level, player);
            case SwingActionPayload.SWARM_CYCLE_SELECT -> swarmManager.cycleSelection(player);
            case SwingActionPayload.SWARM_OPEN_MENU -> SwingSwarmMenu.open(player, this);
            case SwingActionPayload.SWARM_FULL_BODY_TOGGLE -> swarmManager.toggleFullBodySwarm(level, player);
            case SwingActionPayload.SWARM_SPECIAL_CYCLE -> swarmManager.triggerSwarmSpecial(level, player, -1);
            case SwingActionPayload.SWARM_MIMIC_ACTION -> {
                if (swarmManager.getCloneCount(player.getUUID()) > 0) {
                    swarmManager.commandMimicAction(level, player);
                }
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

    // --- Active Body Transformation Powers (Tank Cannon, Finger Gun, Boat Surge, Ball Dash, Wings, Heli, Spring, Drill) ---

    private void performFormPrimaryPower(ServerLevel level, ServerPlayer player, ElasticState st) {
        if (st.formPrimaryCd > 0) return;
        Vec3 eye = getMorphEyePosition(player, st);
        Vec3 look = player.getLookAngle().normalize();

        switch (st.bodyForm) {
            case TANK -> {
                // EXPLOSIVE TANK CANNON SHELL!
                st.formPrimaryCd = 18;
                HitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(48.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                LivingEntity direct = findTargetLiving(level, player, eye, look, 48.0, 0.85);
                Vec3 impact = direct != null ? direct.getBoundingBox().getCenter()
                        : (hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : eye.add(look.scale(38.0)));
                // Blazing cannon shell trail
                for (int i = 1; i <= 20; i++) {
                    Vec3 pt = eye.lerp(impact, i / 20.0);
                    level.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 2, 0.08, 0.08, 0.08, 0.01);
                    level.sendParticles(ParticleTypes.SMOKE, pt.x, pt.y, pt.z, 1, 0.1, 0.1, 0.1, 0.01);
                }
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, impact.x, impact.y, impact.z, 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.LAVA, impact.x, impact.y + 0.3, impact.z, 16, 0.5, 0.5, 0.5, 0.12);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 0.65f);
                level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1.15f, 0.85f);
                // Tank recoil kickback!
                Vec3 recoil = look.scale(-0.42);
                setVelocitySynced(player, player.getDeltaMovement().add(recoil.x, 0.08, recoil.z));
                // Blast damage & launch
                AABB blast = new AABB(impact.x - 4.5, impact.y - 3.0, impact.z - 4.5, impact.x + 4.5, impact.y + 4.0, impact.z + 4.5);
                for (Entity e : level.getEntities(player, blast, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
                    Vec3 away = e.position().subtract(impact);
                    Vec3 push = away.lengthSqr() > 0.01 ? away.normalize().scale(1.25) : new Vec3(0, 0.9, 0);
                    e.setDeltaMovement(push.x, Math.max(0.75, push.y + 0.45), push.z);
                    e.syncVelocity = true;
                    ((LivingEntity) e).hurtServer(level, level.damageSources().explosion(player, player), 10.0f);
                }
                SoundHelper.sendActionBar(player, Component.literal("💥 TANK CANNON FIRED!").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
            }
            case FINGER_GUN -> {
                // RAPID-FIRE ELASTIC FINGER BULLET!
                st.formPrimaryCd = 4;
                HitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(42.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                LivingEntity target = findTargetLiving(level, player, eye, look, 42.0, 0.55);
                Vec3 end = target != null ? target.getBoundingBox().getCenter()
                        : (hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : eye.add(look.scale(34.0)));
                for (int i = 1; i <= 14; i++) {
                    Vec3 pt = eye.lerp(end, i / 14.0);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 1, 0.02, 0.02, 0.02, 0.01);
                }
                level.sendParticles(ParticleTypes.CRIT, end.x, end.y, end.z, 10, 0.2, 0.2, 0.2, 0.14);
                SoundHelper.play(player, SoundEvents.BREEZE_SHOOT, 0.85f, 1.75f);
                if (target != null) {
                    target.hurtServer(level, level.damageSources().playerAttack(player), 4.5f);
                    target.setDeltaMovement(look.x * 0.55, 0.28, look.z * 0.55);
                    target.syncVelocity = true;
                }
            }
            case BOAT -> {
                // HYDRO-BOOST SURGE!
                st.formPrimaryCd = 14;
                Vec3 horiz = new Vec3(look.x, 0, look.z);
                if (horiz.lengthSqr() > 1e-4) horiz = horiz.normalize();
                setVelocitySynced(player, horiz.scale(1.45).add(0, player.isInWater() ? 0.18 : 0.28, 0));
                level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 0.25, player.getZ(), 28, 0.6, 0.2, 0.6, 0.25);
                SoundHelper.play(player, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.9f, 1.25f);
                SoundHelper.sendActionBar(player, Component.literal("🚤 HYDRO-BOOST SURGE!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            }
            case BALL -> {
                // TURBO SPIN-DASH!
                st.formPrimaryCd = 14;
                Vec3 horiz = new Vec3(look.x, 0, look.z);
                if (horiz.lengthSqr() > 1e-4) horiz = horiz.normalize();
                setVelocitySynced(player, horiz.scale(1.65).add(0, 0.24, 0));
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.4, player.getZ(), 20, 0.45, 0.25, 0.45, 0.12);
                SoundHelper.play(player, SoundEvents.SLIME_JUMP, 1.0f, 1.35f);
                SoundHelper.sendActionBar(player, Component.literal("⚽ TURBO SPIN-DASH!").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            }
            case WINGS -> {
                // WING GUST PUSH + BOOST!
                st.formPrimaryCd = 16;
                setVelocitySynced(player, look.scale(1.15).add(0, 0.35, 0));
                level.sendParticles(ParticleTypes.GUST, player.getX() + look.x * 2.0, player.getY() + 1.0, player.getZ() + look.z * 2.0, 2, 0.4, 0.4, 0.4, 0.05);
                SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST.value(), 0.9f, 1.15f);
                AABB cone = player.getBoundingBox().expandTowards(look.scale(8.0)).inflate(2.5);
                for (Entity e : level.getEntities(player, cone, ent -> ent instanceof LivingEntity && ent.isAlive())) {
                    e.setDeltaMovement(look.x * 1.2, 0.65, look.z * 1.2);
                    e.syncVelocity = true;
                }
            }
            case HELICOPTER -> {
                // DOWNWASH WIND PUSH!
                st.formPrimaryCd = 16;
                level.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, player.getX(), player.getY(), player.getZ(), 1, 0, 0, 0, 0);
                SoundHelper.play(player, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 0.95f, 1.25f);
                AABB area = player.getBoundingBox().inflate(5.5, 4.0, 5.5);
                for (Entity e : level.getEntities(player, area, ent -> ent instanceof LivingEntity && ent.isAlive())) {
                    Vec3 away = e.position().subtract(player.position());
                    Vec3 dir = away.lengthSqr() > 0.01 ? away.normalize() : new Vec3(1, 0, 0);
                    e.setDeltaMovement(dir.x * 1.35, 0.72, dir.z * 1.35);
                    e.syncVelocity = true;
                }
            }
            case SPRING_COIL -> {
                // SHOCKWAVE POGO SLAM!
                st.formPrimaryCd = 16;
                if (!player.onGround()) {
                    setVelocitySynced(player, new Vec3(player.getDeltaMovement().x * 0.4, -1.65, player.getDeltaMovement().z * 0.4));
                }
                level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 0.2, player.getZ(), 5, 1.8, 0.2, 1.8, 0.05);
                SoundHelper.play(player, SoundEvents.MACE_SMASH_GROUND, 0.9f, 1.1f);
                AABB area = player.getBoundingBox().inflate(4.5, 2.5, 4.5);
                for (Entity e : level.getEntities(player, area, ent -> ent instanceof LivingEntity && ent.isAlive())) {
                    e.setDeltaMovement(0, 1.15, 0);
                    e.syncVelocity = true;
                    ((LivingEntity) e).hurtServer(level, level.damageSources().playerAttack(player), 6.0f);
                }
            }
            case DRILL -> {
                // ROCKET DRILL DASH!
                st.formPrimaryCd = 18;
                st.drillDashTicks = 14;
                setVelocitySynced(player, look.scale(1.85));
                level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 0.8, player.getZ(), 24, 0.4, 0.4, 0.4, 0.2);
                SoundHelper.play(player, SoundEvents.TRIDENT_RIPTIDE_3.value(), 0.95f, 1.15f);
                SoundHelper.sendActionBar(player, Component.literal("🔩 DRILL TORPEDO DASH!").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD));
            }
            default -> {
                // NONE -> Open Morph Menu if they click Body Morphs in normal form!
                SwingMorphMenu.open(player, this);
            }
        }
    }

    private void performFormSecondaryPower(ServerLevel level, ServerPlayer player, ElasticState st) {
        if (st.formSecondaryCd > 0) return;
        Vec3 eye = getMorphEyePosition(player, st);
        Vec3 look = player.getLookAngle().normalize();

        if (st.bodyForm == SwingBodyForm.FINGER_GUN) {
            // CHARGED BIG-BANG FINGER BLAST!
            st.formSecondaryCd = 24;
            Vec3 end = eye.add(look.scale(38.0));
            for (int i = 1; i <= 26; i++) {
                Vec3 pt = eye.lerp(end, i / 26.0);
                level.sendParticles(ParticleTypes.SONIC_BOOM, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
                if (i % 3 == 0) {
                    AABB hitBox = new AABB(pt.x - 1.6, pt.y - 1.6, pt.z - 1.6, pt.x + 1.6, pt.y + 1.6, pt.z + 1.6);
                    for (Entity e : level.getEntities(player, hitBox, ent -> ent instanceof LivingEntity && ent.isAlive())) {
                        ((LivingEntity) e).hurtServer(level, level.damageSources().sonicBoom(player), 9.0f);
                        e.setDeltaMovement(look.x * 1.45, 0.72, look.z * 1.45);
                        e.syncVelocity = true;
                    }
                }
            }
            SoundHelper.play(player, SoundEvents.WARDEN_SONIC_BOOM, 0.85f, 1.35f);
            SoundHelper.sendActionBar(player, Component.literal("👉💥 BIG-BANG FINGER BLAST!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else if (st.bodyForm == SwingBodyForm.TANK) {
            // TANK SMOKE SHELL!
            st.formSecondaryCd = 22;
            Vec3 burst = eye.add(look.scale(10.0));
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, burst.x, burst.y, burst.z, 45, 2.2, 1.3, 2.2, 0.04);
            SoundHelper.play(player, SoundEvents.FIRE_EXTINGUISH, 0.9f, 0.65f);
            SoundHelper.sendActionBar(player, Component.literal("💨 TANK SMOKE SHELL!").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD));
        } else {
            SwingMorphMenu.open(player, this);
        }
    }

    private void launchSpringCoil(ServerLevel level, ServerPlayer player, ElasticState st) {
        float charge = Mth.clamp(st.springCharge, 0.15f, 1.0f);
        st.springCharge = 0.0f;
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        if (horiz.lengthSqr() > 1e-4) horiz = horiz.normalize().scale(0.35 + charge * 0.45);
        double launchY = 0.85 + charge * 1.35; // up to 2.20 vertical velocity = 22+ blocks skyward!
        setVelocitySynced(player, new Vec3(horiz.x, launchY, horiz.z));
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 24, 0.5, 0.15, 0.5, 0.12);
        SoundHelper.play(player, SoundEvents.SLIME_JUMP, 1.1f, 0.65f + charge * 0.8f);
        SoundHelper.sendActionBar(player, Component.literal("🌀 BOING! Spring Launch (" + Math.round(charge * 100) + "% power!)")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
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

        // Tick Swarm mini-clones, item mimicry & piece-by-piece Dissolve / Reassemble per dimension!
        for (Map.Entry<ServerLevel, List<ServerPlayer>> entry : byLevel.entrySet()) {
            swarmManager.tickAll(entry.getKey(), entry.getValue());
        }

        // Broadcast SwingStateSyncPayload to every active player in each dimension
        for (Map.Entry<ServerLevel, List<ServerPlayer>> entry : byLevel.entrySet()) {
            List<ServerPlayer> group = entry.getValue();
            List<SwingStateSyncPayload.PlayerMorph> morphs = new ArrayList<>(group.size());
            for (ServerPlayer sp : group) {
                ElasticState st = states.get(sp.getUUID());
                if (st == null) continue;
                float dissolve = swarmManager.getDissolveProgress(sp.getUUID());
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
                        st.tinyMode,
                        st.bodyForm.ordinal(),
                        st.formProgress,
                        st.animPhase,
                        dissolve,
                        st.springCharge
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
        if (st.formPrimaryCd > 0) st.formPrimaryCd--;
        if (st.formSecondaryCd > 0) st.formSecondaryCd--;
        if (st.wingFlapCd > 0) st.wingFlapCd--;
        if (st.ballRamCd > 0) st.ballRamCd--;

        // Smooth springy morph interpolation (gives that fluid rubbery feel!)
        float prevLeg = st.legScale;
        st.legScale = Mth.lerp(0.28f, st.legScale, st.legTarget);
        if (Math.abs(st.legScale - st.legTarget) < 0.005f) st.legScale = st.legTarget;

        st.giantFists = Mth.lerp(0.25f, st.giantFists, st.giantFistsOn ? 1.0f : 0.0f);
        st.balloonTorso = Mth.lerp(0.22f, st.balloonTorso, st.balloonOn ? 1.0f : 0.0f);
        st.neckStretch = Mth.lerp(0.24f, st.neckStretch, st.neckHolding ? 1.0f : 0.0f);
        st.bigHead = Mth.lerp(0.28f, st.bigHead, st.headbuttTicks > 0 ? 1.0f : 0.0f);
        st.tinyMode = Mth.lerp(0.25f, st.tinyMode, st.tinyOn ? 1.0f : 0.0f);

        float targetFormProg = st.bodyForm == SwingBodyForm.NONE ? 0.0f : 1.0f;
        st.formProgress = Mth.lerp(0.26f, st.formProgress, targetFormProg);
        if (Math.abs(st.formProgress - targetFormProg) < 0.005f) st.formProgress = targetFormProg;

        // Check Full-Body Swarm tiny scale sync
        boolean fullTinyNow = swarmManager.isFullBodyTiny(player.getUUID());
        if (fullTinyNow != st.wasFullBodyTiny || Math.abs(st.legScale - prevLeg) > 0.01f) {
            st.wasFullBodyTiny = fullTinyNow;
            applyBodyAttributes(player, st);
        }

        // Always zero fall damage in Swing / Testing Grounds elastic mode
        player.fallDistance = 0.0;

        // Auto-Boat on Water! Splash into water -> automatically morph into Living Speedboat!
        if (st.autoBoatOnWater && player.isInWater()) {
            st.outOfWaterTicks = 0;
            if (st.bodyForm != SwingBodyForm.BOAT) {
                st.preWaterForm = st.bodyForm;
                st.autoBoatActive = true;
                setBodyForm(player, SwingBodyForm.BOAT, true);
                SoundHelper.play(player, SoundEvents.PLAYER_SPLASH, 0.8f, 1.25f);
                SoundHelper.sendActionBar(player, Component.literal("🚤 AUTO-BOAT FORM! Glide across the water!")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            }
        } else if (st.autoBoatActive && st.bodyForm == SwingBodyForm.BOAT && !player.isInWater()) {
            st.outOfWaterTicks++;
            if (st.outOfWaterTicks >= 12) {
                SwingBodyForm restore = st.preWaterForm != null ? st.preWaterForm : SwingBodyForm.NONE;
                st.autoBoatActive = false;
                st.preWaterForm = SwingBodyForm.NONE;
                setBodyForm(player, restore, true);
            }
        }

        // 1. Dual-Arm Spider-Man Pendulum Physics!
        if (st.isSwinging()) {
            applyPendulumPhysics(player, st);
        }

        // 2. Balloon Torso OR Rolling Ball Rubber Bounce Physics!
        if ((st.balloonOn || st.bodyForm == SwingBodyForm.BALL) && st.bounceCooldownTicks == 0) {
            applyBalloonBounce(player, st);
        }

        // 3. Active Body Transformation Tick Physics & Animations!
        if (player.level() instanceof ServerLevel sl) {
            tickBodyFormPhysics(sl, player, st);
        }

        st.prevVel = player.getDeltaMovement();
        st.prevOnGround = player.onGround();
    }

    private void tickBodyFormPhysics(ServerLevel level, ServerPlayer player, ElasticState st) {
        Vec3 vel = player.getDeltaMovement();
        double horizSpeed = Math.hypot(vel.x, vel.z);

        switch (st.bodyForm) {
            case TANK -> {
                st.animPhase += (float) (horizSpeed * 1.4);
                if (horizSpeed > 0.08 && player.onGround() && level.getGameTime() % 4L == 0L) {
                    level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 0.15, player.getZ(), 2, 0.35, 0.05, 0.35, 0.01);
                }
            }
            case FINGER_GUN -> st.animPhase += 0.12f;
            case BOAT -> {
                st.animPhase += player.isInWater() ? (float) (0.35 + horizSpeed * 1.6) : 0.12f;
                if (player.isInWater()) {
                    Vec3 look = player.getLookAngle();
                    Vec3 horiz = new Vec3(look.x, 0, look.z);
                    if (horiz.lengthSqr() > 1e-4) horiz = horiz.normalize();
                    double boostY = st.jumpHeld ? 0.58 : 0.09; // buoyant surface glide + Space wave-hop!
                    Vec3 next = new Vec3(
                            vel.x * 0.82 + horiz.x * 0.22,
                            Math.max(vel.y * 0.5, boostY),
                            vel.z * 0.82 + horiz.z * 0.22
                    );
                    setVelocitySynced(player, clampSpeed(next, 1.35));
                    if (level.getGameTime() % 2L == 0L) {
                        level.sendParticles(ParticleTypes.SPLASH, player.getX() - horiz.x * 0.6, player.getY() + 0.12, player.getZ() - horiz.z * 0.6, 5, 0.35, 0.08, 0.35, 0.08);
                    }
                }
            }
            case BALL -> {
                // Spin proportionally to speed + bowling-ball ram!
                st.animPhase += (float) (0.18 + horizSpeed * 2.4);
                if (st.jumpHeld && player.onGround() && st.bounceCooldownTicks == 0) {
                    st.bounceCooldownTicks = 8;
                    setVelocitySynced(player, new Vec3(vel.x * 1.15, 0.92, vel.z * 1.15));
                    SoundHelper.play(player, SoundEvents.SLIME_JUMP, 0.9f, 1.15f);
                }
                if (horizSpeed > 0.24 && st.ballRamCd == 0) {
                    AABB ramBox = player.getBoundingBox().inflate(0.65);
                    for (Entity e : level.getEntities(player, ramBox, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.entityTags().contains("finlandia_swing_clone"))) {
                        st.ballRamCd = 10;
                        Vec3 dir = new Vec3(vel.x, 0, vel.z).normalize();
                        e.setDeltaMovement(dir.x * 1.35, 0.65, dir.z * 1.35);
                        e.syncVelocity = true;
                        ((LivingEntity) e).hurtServer(level, level.damageSources().playerAttack(player), 6.0f);
                        level.sendParticles(ParticleTypes.EXPLOSION, e.getX(), e.getY(0.5), e.getZ(), 1, 0, 0, 0, 0);
                        SoundHelper.play(player, SoundEvents.GOAT_RAM_IMPACT, 0.9f, 1.1f);
                        break;
                    }
                }
            }
            case WINGS -> {
                // Smooth Wing-Arm Flight! Hold/tap Space to flap & soar!
                st.animPhase += st.jumpHeld ? 0.58f : (player.onGround() ? 0.08f : 0.22f);
                if (st.jumpHeld && st.wingFlapCd == 0) {
                    st.wingFlapCd = 7;
                    Vec3 look = player.getLookAngle().normalize();
                    Vec3 next = new Vec3(vel.x * 0.75 + look.x * 0.38, Math.min(0.75, Math.max(0.48, vel.y + 0.42)), vel.z * 0.75 + look.z * 0.38);
                    setVelocitySynced(player, clampSpeed(next, 1.55));
                    level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.4, player.getZ(), 10, 0.9, 0.15, 0.9, 0.04);
                    SoundHelper.play(player, SoundEvents.ENDER_DRAGON_FLAP, 0.45f, 1.45f);
                } else if (!player.onGround() && vel.y < -0.18) {
                    // Gentle feathered glide descent!
                    Vec3 look = player.getLookAngle();
                    Vec3 horiz = new Vec3(look.x, 0, look.z);
                    if (horiz.lengthSqr() > 1e-4) horiz = horiz.normalize().scale(0.06);
                    setVelocitySynced(player, new Vec3(vel.x + horiz.x, -0.16, vel.z + horiz.z));
                }
            }
            case HELICOPTER -> {
                // High-speed overhead rotor spin + hover/ascend/descend flight!
                st.animPhase += 1.45f;
                double targetVy = st.jumpHeld ? 0.42 : (st.shiftHeld ? -0.32 : 0.02);
                if (!player.onGround() || st.jumpHeld) {
                    Vec3 look = player.getLookAngle();
                    Vec3 horiz = new Vec3(look.x, 0, look.z);
                    if (horiz.lengthSqr() > 1e-4) horiz = horiz.normalize();
                    Vec3 next = new Vec3(vel.x * 0.94 + horiz.x * 0.03, Mth.lerp(0.35, vel.y, targetVy), vel.z * 0.94 + horiz.z * 0.03);
                    setVelocitySynced(player, clampSpeed(next, 1.15));
                    if (level.getGameTime() % 3L == 0L) {
                        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 2.05, player.getZ(), 4, 0.85, 0.05, 0.85, 0.03);
                    }
                    if (level.getGameTime() % 8L == 0L) {
                        SoundHelper.play(player, SoundEvents.BREEZE_IDLE_AIR, 0.35f, 1.65f);
                    }
                }
            }
            case SPRING_COIL -> {
                st.animPhase += 0.15f;
                if (st.shiftHeld && player.onGround()) {
                    float prev = st.springCharge;
                    st.springCharge = Math.min(1.0f, st.springCharge + 0.055f);
                    if ((int) (st.springCharge * 10) > (int) (prev * 10)) {
                        SoundHelper.play(player, SoundEvents.NOTE_BLOCK_HAT.value(), 0.55f, 0.8f + st.springCharge * 1.1f);
                        SoundHelper.sendActionBar(player, Component.literal("🌀 SPRING CHARGE: " + Math.round(st.springCharge * 100) + "% (Release Shift to LAUNCH!)")
                                .withStyle(st.springCharge >= 0.95f ? ChatFormatting.GOLD : ChatFormatting.RED, ChatFormatting.BOLD));
                    }
                } else if (st.jumpHeld && player.onGround() && st.springCharge > 0.15f) {
                    launchSpringCoil(level, player, st);
                } else if (!st.shiftHeld && st.springCharge > 0.0f) {
                    st.springCharge = Math.max(0.0f, st.springCharge - 0.12f);
                }
            }
            case DRILL -> {
                st.animPhase += st.drillDashTicks > 0 ? 1.85f : 0.55f;
                if (st.drillDashTicks > 0) {
                    st.drillDashTicks--;
                    Vec3 look = player.getLookAngle().normalize();
                    setVelocitySynced(player, look.scale(1.55));
                    level.sendParticles(ParticleTypes.CRIT, player.getX() + look.x * 1.0, player.getY() + 0.9, player.getZ() + look.z * 1.0, 6, 0.25, 0.25, 0.25, 0.1);
                    AABB drillBox = player.getBoundingBox().inflate(0.85);
                    for (Entity e : level.getEntities(player, drillBox, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.entityTags().contains("finlandia_swing_clone"))) {
                        e.setDeltaMovement(look.x * 1.4, 0.6, look.z * 1.4);
                        e.syncVelocity = true;
                        ((LivingEntity) e).hurtServer(level, level.damageSources().playerAttack(player), 7.5f);
                        level.sendParticles(ParticleTypes.EXPLOSION, e.getX(), e.getY(0.5), e.getZ(), 1, 0, 0, 0, 0);
                        SoundHelper.play(player, SoundEvents.ANVIL_LAND, 0.7f, 1.55f);
                    }
                }
            }
            default -> {}
        }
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
        boolean fullTiny = swarmManager.isFullBodyTiny(player.getUUID());
        float effectiveScale = fullTiny ? 0.32f : (st.tinyOn ? 0.35f : 1.0f);
        var scaleAttr = player.getAttribute(Attributes.SCALE);
        if (scaleAttr != null && Math.abs(scaleAttr.getBaseValue() - effectiveScale) > 0.001) {
            scaleAttr.setBaseValue(effectiveScale);
            player.refreshDimensions();
        }

        // Tall Stilt Legs -> huge step height (up to 2.65 blocks!) + springy jumps + longer stride speed!
        float legExtra = Math.max(0.0f, st.legScale - 1.0f);
        var stepAttr = player.getAttribute(Attributes.STEP_HEIGHT);
        if (stepAttr != null) {
            double targetStep = (st.tinyOn || fullTiny) ? 0.55
                    : (st.bodyForm == SwingBodyForm.TANK || st.bodyForm == SwingBodyForm.BALL ? 1.15
                            : (0.6 + Math.min(2.05, legExtra * 0.42)));
            stepAttr.setBaseValue(targetStep);
        }

        var jumpAttr = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jumpAttr != null) {
            double targetJump = 0.42 + Math.min(0.28, legExtra * 0.052)
                    + (st.balloonOn ? 0.14 : 0.0)
                    + (st.bodyForm == SwingBodyForm.SPRING_COIL ? 0.25 : 0.0);
            jumpAttr.setBaseValue(targetJump);
        }

        var speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            double mult = (st.tinyOn || fullTiny) ? 1.25 : (1.0 + Math.min(0.55, legExtra * 0.10));
            if (st.bodyForm == SwingBodyForm.BALL) mult *= 1.55;
            else if (st.bodyForm == SwingBodyForm.TANK) mult *= 0.85;
            else if (st.bodyForm == SwingBodyForm.BOAT) mult *= 1.35;
            speedAttr.setBaseValue(0.10000000149011612 * mult);
        }

        var gravityAttr = player.getAttribute(Attributes.GRAVITY);
        if (gravityAttr != null) {
            double g = 0.08;
            if (st.balloonOn || st.bodyForm == SwingBodyForm.WINGS) g = 0.032;
            else if (st.bodyForm == SwingBodyForm.HELICOPTER) g = 0.02;
            gravityAttr.setBaseValue(g);
        }

        var kbResAttr = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kbResAttr != null) {
            kbResAttr.setBaseValue(st.bodyForm == SwingBodyForm.TANK ? 0.90 : 0.0);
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
        for (Entity e : level.getEntities(shooter, search, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator() && !SwingSwarmManager.isOwnClone(shooter, ent))) {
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
