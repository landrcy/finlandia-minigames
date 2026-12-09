package io.github.landrcy.finlandia.bedwars;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Runtime state for one BedWars team during an active match (bed status, upgrades, traps, members).
 */
public final class BedWarsTeamState {

    public enum TrapType {
        ITS_A_TRAP("It's a Trap!", "Blinds and slows intruders entering your base."),
        COUNTER_OFFENSIVE("Counter-Offensive Trap", "Empowers nearby defenders with speed and leaps."),
        ALARM("Alarm Trap", "Reveals hidden intruders and alerts your team."),
        MINER_FATIGUE("Miner Fatigue Trap", "Slows intruders' mining speed near your bed.");

        private final String displayName;
        private final String description;

        TrapType(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getDescription() {
            return description;
        }
    }

    public static final int MAX_TRAPS = 3;

    private final BedWarsTeamColor color;
    private final Set<UUID> members = new LinkedHashSet<>();
    private boolean bedAlive = true;
    private boolean eliminated = false;

    // Diamond Player Upgrades
    private int sharpnessLevel = 0;   // 0..1
    private int protectionLevel = 0;  // 0..4
    private int hasteLevel = 0;       // 0..2
    private boolean teamChestplates = false;

    // Diamond Base Upgrades
    private int forgeLevel = 0;       // 0..4
    private boolean healPool = false;
    private boolean baseSpeed = false;
    private boolean baseHaste = false;
    private final Deque<TrapType> traps = new ArrayDeque<>();
    private int trapCooldownTicks = 0;

    public BedWarsTeamState(BedWarsTeamColor color) {
        this.color = color;
    }

    public BedWarsTeamColor getColor() {
        return color;
    }

    public Set<UUID> getMembers() {
        return Collections.unmodifiableSet(members);
    }

    public void addMember(UUID uuid) {
        members.add(uuid);
    }

    public void removeMember(UUID uuid) {
        members.remove(uuid);
    }

    public boolean isBedAlive() {
        return bedAlive;
    }

    public void setBedAlive(boolean bedAlive) {
        this.bedAlive = bedAlive;
    }

    public boolean isEliminated() {
        return eliminated;
    }

    public void setEliminated(boolean eliminated) {
        this.eliminated = eliminated;
    }

    public int getSharpnessLevel() {
        return sharpnessLevel;
    }

    public void setSharpnessLevel(int sharpnessLevel) {
        this.sharpnessLevel = Math.max(0, Math.min(1, sharpnessLevel));
    }

    public int getProtectionLevel() {
        return protectionLevel;
    }

    public void setProtectionLevel(int protectionLevel) {
        this.protectionLevel = Math.max(0, Math.min(4, protectionLevel));
    }

    public int getHasteLevel() {
        return hasteLevel;
    }

    public void setHasteLevel(int hasteLevel) {
        this.hasteLevel = Math.max(0, Math.min(2, hasteLevel));
    }

    public boolean hasTeamChestplates() {
        return teamChestplates;
    }

    public void setTeamChestplates(boolean teamChestplates) {
        this.teamChestplates = teamChestplates;
    }

    public int getForgeLevel() {
        return forgeLevel;
    }

    public void setForgeLevel(int forgeLevel) {
        this.forgeLevel = Math.max(0, Math.min(4, forgeLevel));
    }

    public boolean hasHealPool() {
        return healPool;
    }

    public void setHealPool(boolean healPool) {
        this.healPool = healPool;
    }

    public boolean hasBaseSpeed() {
        return baseSpeed;
    }

    public void setBaseSpeed(boolean baseSpeed) {
        this.baseSpeed = baseSpeed;
    }

    public boolean hasBaseHaste() {
        return baseHaste;
    }

    public void setBaseHaste(boolean baseHaste) {
        this.baseHaste = baseHaste;
    }

    public Deque<TrapType> getTraps() {
        return traps;
    }

    public int getNextTrapCost() {
        return switch (traps.size()) {
            case 0 -> 1;
            case 1 -> 2;
            case 2 -> 4;
            default -> -1;
        };
    }

    public boolean queueTrap(TrapType trap) {
        if (traps.size() >= MAX_TRAPS) {
            return false;
        }
        traps.addLast(trap);
        return true;
    }

    public TrapType pollTrap() {
        return traps.pollFirst();
    }

    public int getTrapCooldownTicks() {
        return trapCooldownTicks;
    }

    public void setTrapCooldownTicks(int ticks) {
        this.trapCooldownTicks = Math.max(0, ticks);
    }

    public void tickTrapCooldown() {
        if (trapCooldownTicks > 0) {
            trapCooldownTicks--;
        }
    }
}
