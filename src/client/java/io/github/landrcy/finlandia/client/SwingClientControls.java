package io.github.landrcy.finlandia.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.landrcy.finlandia.network.SwingActionPayload;
import io.github.landrcy.finlandia.swing.SwingEngine;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * Fluid client input controller for <b>Swing</b> &amp; <b>Testing Grounds</b>:
 * <ul>
 *   <li><b>Hold {@code V} / {@code C} (anytime!)</b> — Smoothly grow / shrink Stilt Legs ({@code 0.35x -> 6.5x})</li>
 *   <li><b>Slot 1 (Elastic Swing Hands)</b> — Hold LMB = Left Arm Swing, Hold RMB = Right Arm Swing,
 *       Space = Launch Release, Shift = Reel / Dual-Arm Slingshot</li>
 *   <li><b>Slots 2–7</b> — Stretch Punch/Grab, Giant Fists, Balloon Torso, Giraffe Neck/Headbutt, Tiny Mode, Reset Body</li>
 * </ul>
 */
public final class SwingClientControls {

    private static KeyMapping growLegsKey;
    private static KeyMapping shrinkLegsKey;

    private static boolean leftSwingHeld = false;
    private static boolean rightSwingHeld = false;
    private static boolean reelHeld = false;
    private static boolean jumpWasDown = false;
    private static boolean formJumpHeld = false;
    private static boolean formShiftHeld = false;
    private static boolean rKeyWasDown = false;
    private static boolean neckHeld = false;

    private SwingClientControls() {}

    public static void register() {
        growLegsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.finlandia.swing_grow_legs",
                InputConstants.KEY_V,
                KeyMapping.Category.GAMEPLAY
        ));
        shrinkLegsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.finlandia.swing_shrink_legs",
                InputConstants.KEY_C,
                KeyMapping.Category.GAMEPLAY
        ));
    }

    private static boolean hasOpenScreen(Minecraft mc) {
        return mc.gui != null && mc.gui.screen() != null;
    }

    public static void tick(Minecraft mc) {
        if (!SwingClientState.isSwingEnabled() || mc == null || mc.player == null || mc.level == null || hasOpenScreen(mc)) {
            releaseAllHolds();
            return;
        }

        // 1. Smooth Continuous Stilt Legs (Hold V to grow, Hold C to shrink — works ANYTIME!)
        boolean growDown = growLegsKey != null && growLegsKey.isDown();
        boolean shrinkDown = shrinkLegsKey != null && shrinkLegsKey.isDown();
        if (growDown && !shrinkDown) {
            ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.LEG_DELTA, 0.22f));
        } else if (shrinkDown && !growDown) {
            ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.LEG_DELTA, -0.22f));
        }

        // 1b. Press R anytime in Swing to cycle individual Swarm clone control (ALL -> #1 -> #2 -> ... -> ALL)!
        boolean rDown = InputConstants.isKeyDown(InputConstants.KEY_R);
        if (rDown && !rKeyWasDown) {
            ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.SWARM_CYCLE_SELECT, 1.0f));
        }
        rKeyWasDown = rDown;

        ItemStack held = mc.player.getMainHandItem();
        String toolId = SwingEngine.getSwingToolId(held);

        // 2. Dual-Arm Spider-Man Swinging when holding Slot 1 (Elastic Swing Hands)
        if (SwingEngine.TOOL_ELASTIC_HANDS.equals(toolId)) {
            boolean lmb = mc.options.keyAttack.isDown();
            boolean rmb = mc.options.keyUse.isDown();
            if (lmb && !leftSwingHeld) {
                leftSwingHeld = true;
                ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.LEFT_ARM_SHOOT, 1.0f));
            } else if (!lmb && leftSwingHeld) {
                leftSwingHeld = false;
                ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.LEFT_ARM_RELEASE, 0.0f));
            }

            if (rmb && !rightSwingHeld) {
                rightSwingHeld = true;
                ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.RIGHT_ARM_SHOOT, 1.0f));
            } else if (!rmb && rightSwingHeld) {
                rightSwingHeld = false;
                ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.RIGHT_ARM_RELEASE, 0.0f));
            }
        } else {
            if (leftSwingHeld) {
                leftSwingHeld = false;
                ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.LEFT_ARM_RELEASE, 0.0f));
            }
            if (rightSwingHeld) {
                rightSwingHeld = false;
                ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.RIGHT_ARM_RELEASE, 0.0f));
            }
        }

        // 3. Space = Swing Release Launch, Shift = Reel-In / Dual-Arm Slingshot
        boolean jumpNow = mc.options.keyJump.isDown();
        if (jumpNow && !jumpWasDown && SwingClientState.isLocalSwinging()) {
            leftSwingHeld = false;
            rightSwingHeld = false;
            ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.SWING_LAUNCH, 1.0f));
        }
        jumpWasDown = jumpNow;

        boolean shiftNow = mc.options.keyShift.isDown() && SwingClientState.isLocalSwinging();
        if (shiftNow != reelHeld) {
            reelHeld = shiftNow;
            ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.REEL_SET, shiftNow ? 1.0f : 0.0f));
        }

        // 3b. Active Body Transformation Space/Shift Holds (Wing Flap, Helicopter Hover, Spring Coil Charge, Boat Hop!)
        boolean hasForm = SwingClientState.getLocalBodyForm() != 0;
        boolean fJump = hasForm && jumpNow;
        if (fJump != formJumpHeld) {
            formJumpHeld = fJump;
            ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.FORM_JUMP_HOLD, fJump ? 1.0f : 0.0f));
        }
        boolean fShift = hasForm && mc.options.keyShift.isDown();
        if (fShift != formShiftHeld) {
            formShiftHeld = fShift;
            ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.FORM_SHIFT_HOLD, fShift ? 1.0f : 0.0f));
        }

        // 4. Giraffe Neck Hold RMB
        boolean neckNow = SwingEngine.TOOL_GIRAFFE_NECK.equals(toolId) && mc.options.keyUse.isDown();
        if (neckNow != neckHeld) {
            neckHeld = neckNow;
            ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.NECK_HOLD_SET, neckNow ? 1.0f : 0.0f));
        }
    }

    /** Called by {@link io.github.landrcy.finlandia.client.mixin.SwingInputMixin} on LMB press with a Swing tool. */
    public static void onLeftClick(Minecraft mc, String toolId) {
        if (!SwingClientState.isSwingEnabled() || mc.player == null || hasOpenScreen(mc)) return;
        switch (toolId) {
            case SwingEngine.TOOL_ELASTIC_HANDS -> {
                if (!leftSwingHeld) {
                    leftSwingHeld = true;
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.LEFT_ARM_SHOOT, 1.0f));
                }
            }
            case SwingEngine.TOOL_BODY_MORPHS -> {
                if (mc.player.isShiftKeyDown()) {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.FORM_SECONDARY_FIRE, 1.0f));
                } else {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.FORM_PRIMARY_FIRE, 1.0f));
                }
            }
            case SwingEngine.TOOL_SWARM_CTRL ->
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.SWARM_COMMAND_ACTION, 1.0f));
            case SwingEngine.TOOL_SWARM_SPLIT -> {
                if (mc.player.isShiftKeyDown()) {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.SWARM_SPECIAL_CYCLE, 1.0f));
                } else {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.SWARM_FULL_BODY_TOGGLE, 1.0f));
                }
            }
            case SwingEngine.TOOL_STRETCH_PUNCH ->
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.STRETCH_PUNCH, 1.0f));
            case SwingEngine.TOOL_GIANT_FISTS -> {
                if (mc.player.isShiftKeyDown()) {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.TOGGLE_GIANT_FISTS, 1.0f));
                } else {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.GIANT_FIST_SMASH, 1.0f));
                }
            }
            case SwingEngine.TOOL_BALLOON_TORSO ->
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.TOGGLE_BALLOON, 1.0f));
            case SwingEngine.TOOL_GIRAFFE_NECK ->
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.GIANT_HEADBUTT, 1.0f));
            case SwingEngine.TOOL_TINY_MODE ->
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.TOGGLE_TINY, 1.0f));
            case SwingEngine.TOOL_RESET_BODY ->
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.RESET_BODY, 1.0f));
            default -> {}
        }
    }

    /** Called by {@link io.github.landrcy.finlandia.client.mixin.SwingInputMixin} on RMB press with a Swing tool. */
    public static void onRightClick(Minecraft mc, String toolId) {
        if (!SwingClientState.isSwingEnabled() || mc.player == null || hasOpenScreen(mc)) return;
        switch (toolId) {
            case SwingEngine.TOOL_ELASTIC_HANDS -> {
                if (!rightSwingHeld) {
                    rightSwingHeld = true;
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.RIGHT_ARM_SHOOT, 1.0f));
                }
            }
            case SwingEngine.TOOL_BODY_MORPHS -> {
                if (mc.player.isShiftKeyDown()) {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.CYCLE_BODY_FORM, 1.0f));
                } else {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.OPEN_MORPH_MENU, 1.0f));
                }
            }
            case SwingEngine.TOOL_SWARM_CTRL -> {
                if (mc.player.isShiftKeyDown()) {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.SWARM_OPEN_MENU, 1.0f));
                } else {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.SWARM_COMMAND_MOVE, 1.0f));
                }
            }
            case SwingEngine.TOOL_SWARM_SPLIT -> {
                if (mc.player.isShiftKeyDown()) {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.SWARM_SPECIAL_CYCLE, 1.0f));
                } else {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.SWARM_FULL_BODY_TOGGLE, 1.0f));
                }
            }
            case SwingEngine.TOOL_STRETCH_PUNCH ->
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.STRETCH_GRAB, 1.0f));
            case SwingEngine.TOOL_GIANT_FISTS -> {
                if (mc.player.isShiftKeyDown()) {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.TOGGLE_GIANT_FISTS, 1.0f));
                } else {
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.GIANT_FIST_SLAM, 1.0f));
                }
            }
            case SwingEngine.TOOL_BALLOON_TORSO ->
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.TOGGLE_BALLOON, 1.0f));
            case SwingEngine.TOOL_GIRAFFE_NECK -> {
                if (!neckHeld) {
                    neckHeld = true;
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.NECK_HOLD_SET, 1.0f));
                }
            }
            case SwingEngine.TOOL_TINY_MODE ->
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.TOGGLE_TINY, 1.0f));
            case SwingEngine.TOOL_RESET_BODY ->
                    ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.RESET_BODY, 1.0f));
            default -> {}
        }
    }

    /** Notifies server Swarm clones when the player swings a Mimic sword or block in Swing mode (Bows sync automatically on RMB Draw & Release!). */
    public static void onNonToolLeftClick(Minecraft mc) {
        if (!SwingClientState.isSwingEnabled() || mc.player == null || hasOpenScreen(mc)) return;
        if (mc.player.getMainHandItem().getItem() instanceof net.minecraft.world.item.BowItem) {
            return; // Swarm Bow fires in exact sync when you draw & release your own Bow!
        }
        ClientPlayNetworking.send(new SwingActionPayload(SwingActionPayload.SWARM_MIMIC_ACTION, 1.0f));
    }

    public static void releaseAllHolds() {
        leftSwingHeld = false;
        rightSwingHeld = false;
        reelHeld = false;
        jumpWasDown = false;
        formJumpHeld = false;
        formShiftHeld = false;
        rKeyWasDown = false;
        neckHeld = false;
    }
}
