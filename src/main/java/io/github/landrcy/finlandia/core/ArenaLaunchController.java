package io.github.landrcy.finlandia.core;

import io.github.landrcy.finlandia.hub.HubBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Shared parabolic Slime Launch Pad flight controller for arena maps (Shattered Earth SW &amp; Orbital Crucible BW).
 * Guides players smoothly along {@link HubBuilder#evalLaunchArc} with zero fall damage and trail particles.
 */
public final class ArenaLaunchController {

    private static final long COOLDOWN_TICKS = 30L;
    private static final long LANDING_GRACE_TICKS = 45L;

    private static final class ActiveFlight {
        final ArenaLaunchPad pad;
        final Vec3 from;
        final Vec3 to;
        final double apexY;
        final int durationTicks;
        int tick = 0;

        ActiveFlight(ArenaLaunchPad pad, Vec3 from) {
            this.pad = pad;
            this.from = from;
            this.to = pad.destPos();
            this.apexY = pad.apexY();
            double dist = from.distanceTo(pad.destPos());
            this.durationTicks = Math.max(18, Math.min(34, (int) Math.round(dist * 0.55)));
        }
    }

    private final Map<UUID, ActiveFlight> activeFlights = new HashMap<>();
    private final Map<UUID, Long> cooldownUntil = new HashMap<>();
    private final Map<UUID, Long> fallGraceUntil = new HashMap<>();

    public boolean isLaunching(UUID uuid) {
        return activeFlights.containsKey(uuid);
    }

    public boolean hasFallDamageImmunity(UUID uuid, long currentTick) {
        return activeFlights.containsKey(uuid) || currentTick <= fallGraceUntil.getOrDefault(uuid, -1L);
    }

    public void cancel(ServerPlayer player) {
        if (player == null) return;
        if (activeFlights.remove(player.getUUID()) != null) {
            player.setNoGravity(false);
            player.fallDistance = 0.0;
        }
    }

    public void clearAll(MinecraftServer server) {
        if (server != null) {
            for (UUID id : List.copyOf(activeFlights.keySet())) {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp != null) {
                    sp.setNoGravity(false);
                    sp.fallDistance = 0.0;
                }
            }
        }
        activeFlights.clear();
        cooldownUntil.clear();
        fallGraceUntil.clear();
    }

    public void tick(ServerLevel level, Collection<ServerPlayer> activePlayers, List<ArenaLaunchPad> pads, long currentTick) {
        if (level == null || pads == null || pads.isEmpty()) {
            return;
        }
        for (ServerPlayer player : activePlayers) {
            if (player == null || player.isRemoved() || player.isSpectator() || player.level() != level) {
                continue;
            }
            UUID id = player.getUUID();
            ActiveFlight flight = activeFlights.get(id);
            if (flight != null) {
                stepFlight(player, level, flight, currentTick);
                continue;
            }
            if (currentTick < cooldownUntil.getOrDefault(id, 0L)) {
                continue;
            }
            Vec3 feet = player.position().add(0.0, 0.25, 0.0);
            for (ArenaLaunchPad pad : pads) {
                if (pad.triggerBox().contains(feet)) {
                    startFlight(player, level, pad);
                    break;
                }
            }
        }
        if ((currentTick % 8L) == 0L && !activePlayers.isEmpty()) {
            for (ArenaLaunchPad pad : pads) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        pad.padCenter().getX() + 0.5, pad.padCenter().getY() + 1.25, pad.padCenter().getZ() + 0.5,
                        2, 0.7, 0.2, 0.7, 0.02);
            }
        }
    }

    private void startFlight(ServerPlayer player, ServerLevel level, ArenaLaunchPad pad) {
        int dcx = BlockPos.containing(pad.destPos()).getX() >> 4;
        int dcz = BlockPos.containing(pad.destPos()).getZ() >> 4;
        level.getChunk(dcx, dcz, ChunkStatus.FULL, true);

        Vec3 start = new Vec3(pad.padCenter().getX() + 0.5, pad.padCenter().getY() + 1.15, pad.padCenter().getZ() + 0.5);
        ActiveFlight flight = new ActiveFlight(pad, start);
        activeFlights.put(player.getUUID(), flight);
        player.setNoGravity(true);
        player.fallDistance = 0.0;

        Vec3 firstStep = HubBuilder.evalLaunchArc(flight.from, flight.to, flight.apexY, 1.0 / flight.durationTicks);
        player.setDeltaMovement(firstStep.subtract(player.position()));
        if (player.connection != null) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }

        SoundHelper.play(player, SoundEvents.SLIME_BLOCK_PLACE, 1.0f, 1.15f);
        SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST.value(), 0.8f, 1.25f);
        SoundHelper.sendActionBar(player, Component.literal("✈ Launching to " + pad.targetLabel() + "!")
                .withStyle(pad.color(), ChatFormatting.BOLD));
        level.sendParticles(ParticleTypes.CLOUD, start.x, start.y, start.z, 8, 0.5, 0.2, 0.5, 0.04);
    }

    private void stepFlight(ServerPlayer player, ServerLevel level, ActiveFlight flight, long currentTick) {
        flight.tick++;
        player.setNoGravity(true);
        player.fallDistance = 0.0;

        if (flight.tick >= flight.durationTicks) {
            activeFlights.remove(player.getUUID());
            player.setNoGravity(false);
            player.fallDistance = 0.0;
            cooldownUntil.put(player.getUUID(), currentTick + COOLDOWN_TICKS);
            fallGraceUntil.put(player.getUUID(), currentTick + LANDING_GRACE_TICKS);

            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(level, flight.to.x, flight.to.y, flight.to.z, Set.of(), player.getYRot(), player.getXRot(), true);
            if (player.connection != null) {
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
            }
            SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.25f);
            level.sendParticles(ParticleTypes.END_ROD, flight.to.x, flight.to.y + 0.3, flight.to.z, 6, 0.4, 0.25, 0.4, 0.03);
            return;
        }

        double rawT = flight.tick / (double) flight.durationTicks;
        double smooth = rawT * rawT * (3.0 - 2.0 * rawT);
        double t = 0.35 * smooth + 0.65 * rawT;
        Vec3 targetPos = HubBuilder.evalLaunchArc(flight.from, flight.to, flight.apexY, t);
        double nextRaw = Math.min(1.0, (flight.tick + 1) / (double) flight.durationTicks);
        double nextSmooth = nextRaw * nextRaw * (3.0 - 2.0 * nextRaw);
        Vec3 nextTarget = HubBuilder.evalLaunchArc(flight.from, flight.to, flight.apexY, 0.35 * nextSmooth + 0.65 * nextRaw);

        player.setPos(targetPos.x, targetPos.y, targetPos.z);
        player.setDeltaMovement(nextTarget.subtract(targetPos));
        player.teleportTo(level, targetPos.x, targetPos.y, targetPos.z, Set.of(), player.getYRot(), player.getXRot(), false);
        if (player.connection != null) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        if ((flight.tick % 2) == 0) {
            level.sendParticles(ParticleTypes.CLOUD, targetPos.x, targetPos.y + 0.1, targetPos.z, 2, 0.15, 0.1, 0.15, 0.01);
        }
    }
}
