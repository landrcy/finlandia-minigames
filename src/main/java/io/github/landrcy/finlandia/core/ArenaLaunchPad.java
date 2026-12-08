package io.github.landrcy.finlandia.core;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Reusable guided parabolic Slime Launch Pad descriptor used by aerial arena maps such as
 * <b>Shattered Earth</b> (SkyWars) and <b>Orbital Crucible</b> (Bed Wars).
 */
public record ArenaLaunchPad(
        BlockPos padCenter,
        AABB triggerBox,
        Vec3 fromPos,
        Vec3 destPos,
        double apexY,
        String targetLabel,
        ChatFormatting color
) {
    public static ArenaLaunchPad of(
            BlockPos padCenter,
            Vec3 destPos,
            double apexY,
            String targetLabel,
            ChatFormatting color
    ) {
        AABB trigger = new AABB(
                padCenter.getX() - 1.35, padCenter.getY() + 0.55, padCenter.getZ() - 1.35,
                padCenter.getX() + 2.35, padCenter.getY() + 2.35, padCenter.getZ() + 2.35
        );
        Vec3 from = new Vec3(padCenter.getX() + 0.5, padCenter.getY() + 1.15, padCenter.getZ() + 0.5);
        double safeApex = Math.max(apexY, Math.max(from.y, destPos.y) + 6.0);
        return new ArenaLaunchPad(padCenter.immutable(), trigger, from, destPos, safeApex, targetLabel, color);
    }

    /** Returns true if {@code pos} belongs to this 5×5 launch pad structure (protected in Bed Wars). */
    public boolean protects(BlockPos pos) {
        return Math.abs(pos.getX() - padCenter.getX()) <= 2
                && Math.abs(pos.getZ() - padCenter.getZ()) <= 2
                && pos.getY() >= padCenter.getY() - 2
                && pos.getY() <= padCenter.getY() + 2;
    }
}
