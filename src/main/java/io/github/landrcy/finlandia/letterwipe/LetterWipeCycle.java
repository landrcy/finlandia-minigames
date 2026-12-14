package io.github.landrcy.finlandia.letterwipe;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/**
 * Per-player 3×3-chunk vertical <b>Permanent Letter Wipe</b> sweep cycle:
 * <ol>
 *   <li>Every interval (default 60s), announces a random letter {@code A-Z} with Title + Chat + Pling sound</li>
 *   <li>Waits 2 seconds ({@code 40 ticks}) so the player can scramble onto a safe block starting with that letter</li>
 *   <li>Sweeps DOWN 5 Y-layers/tick across the 3×3 chunks around the player, permanently deleting every non-matching
 *       block forever (clearing containers before removal so wiped chests don't lag the world with dropped items)!</li>
 * </ol>
 */
public final class LetterWipeCycle {

    public static final int DEFAULT_INTERVAL_TICKS = 1200; // 60 seconds
    public static final int START_DELAY_TICKS = 40;        // 2 seconds warning
    public static final int LAYERS_PER_TICK = 5;
    private static final int SILENT_SET_BLOCK_FLAGS = 50;  // UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE | UPDATE_SUPPRESS_DROPS

    public enum Phase {
        IDLE,
        START_DELAY,
        SWEEP_DOWN
    }

    private Phase phase = Phase.IDLE;
    private int intervalTicks;
    private int letterTimer;
    private int phaseTimer;
    private char letter = 'A';
    private ServerLevel level;
    private int centerChunkX;
    private int centerChunkZ;
    private int bottomY;
    private int topY;
    private int currentY;
    private int wipesCompleted = 0;

    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    public LetterWipeCycle(int intervalTicks) {
        this.intervalTicks = Math.max(100, intervalTicks);
        this.letterTimer = this.intervalTicks;
    }

    public boolean isBusy() {
        return phase != Phase.IDLE;
    }

    public Phase getPhase() {
        return phase;
    }

    public char getLetter() {
        return letter;
    }

    public int getLetterTimer() {
        return letterTimer;
    }

    public int getCurrentY() {
        return currentY;
    }

    public int getWipesCompleted() {
        return wipesCompleted;
    }

    public void setIntervalTicks(int intervalTicks) {
        this.intervalTicks = Math.max(100, intervalTicks);
        if (this.letterTimer > this.intervalTicks) {
            this.letterTimer = this.intervalTicks;
        }
    }

    /**
     * Cancels any in-progress vertical sweep and returns to IDLE.
     * Wiped blocks stay gone permanently.
     */
    public void cancel(boolean unusedRestoreFlag) {
        phase = Phase.IDLE;
        level = null;
    }

    public void cancel() {
        cancel(false);
    }

    public void start(ServerPlayer player, char chosenLetter) {
        this.letter = Character.toUpperCase(chosenLetter);
        this.phase = Phase.START_DELAY;
        this.phaseTimer = START_DELAY_TICKS;
        this.level = (ServerLevel) player.level();
        this.letterTimer = this.intervalTicks;

        player.sendSystemMessage(Component.literal("Letter: ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(String.valueOf(this.letter)).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" - only blocks starting with " + this.letter + " survive! All other blocks disappear FOREVER in 2 seconds!")
                        .withStyle(ChatFormatting.GOLD)));

        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 10));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal("Only " + this.letter + "-blocks survive (permanent wipe!)").withStyle(ChatFormatting.RED)));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.literal("Letter: " + this.letter).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));

        this.level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.MASTER, 1.0f, 1.0f);
    }

    /**
     * Advances this player's permanent wipe cycle by 1 tick.
     */
    public void tick(ServerPlayer player, boolean autoTrigger, char forcedNextLetter) {
        if (phase != Phase.IDLE && player.level() != this.level) {
            cancel();
        }

        if (letterTimer > 0) {
            letterTimer--;
        }

        if (phase == Phase.IDLE) {
            if (autoTrigger && letterTimer <= 0) {
                char chosen = forcedNextLetter != '\0'
                        ? forcedNextLetter
                        : (char) ('A' + player.getRandom().nextInt(26));
                start(player, chosen);
            }
            return;
        }

        switch (phase) {
            case START_DELAY -> {
                if (--phaseTimer <= 0) {
                    ChunkPos cp = player.chunkPosition();
                    this.centerChunkX = cp.x();
                    this.centerChunkZ = cp.z();
                    this.bottomY = this.level.getMinY();
                    this.topY = this.level.getMaxY();
                    this.phase = Phase.SWEEP_DOWN;
                    this.currentY = this.topY;
                }
            }
            case SWEEP_DOWN -> {
                for (int i = 0; i < LAYERS_PER_TICK && currentY >= bottomY; i++) {
                    wipeLayer(player, currentY);
                    currentY--;
                }
                if (currentY < bottomY) {
                    this.wipesCompleted++;
                    player.sendSystemMessage(Component.literal("Letter " + letter + " wipe complete!").withStyle(ChatFormatting.GOLD), true);
                    cancel();
                }
            }
            default -> {
            }
        }
    }

    private ChunkAccess loadedChunk(int cx, int cz) {
        return level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
    }

    private void wipeLayer(ServerPlayer player, int y) {
        for (int cx = centerChunkX - 1; cx <= centerChunkX + 1; cx++) {
            for (int cz = centerChunkZ - 1; cz <= centerChunkZ + 1; cz++) {
                ChunkAccess chunk = loadedChunk(cx, cz);
                if (chunk == null) continue;
                int baseX = cx << 4;
                int baseZ = cz << 4;
                for (int lx = 0; lx < 16; lx++) {
                    for (int lz = 0; lz < 16; lz++) {
                        pos.set(baseX + lx, y, baseZ + lz);
                        BlockState state = chunk.getBlockState(pos);
                        if (state.isAir()) continue;
                        if (LetterWipeBlockNames.startsWith(state.getBlock(), letter)) continue;

                        if (state.hasBlockEntity()) {
                            BlockEntity be = level.getBlockEntity(pos);
                            if (be instanceof Container cont) {
                                cont.clearContent();
                            }
                            level.removeBlockEntity(pos);
                        }
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT_SET_BLOCK_FLAGS);
                    }
                }
            }
        }
        if ((y & 1) == 0) {
            player.sendSystemMessage(Component.literal("Letter " + letter + "  v  Y=" + y)
                    .withStyle(ChatFormatting.YELLOW), true);
        }
    }
}
