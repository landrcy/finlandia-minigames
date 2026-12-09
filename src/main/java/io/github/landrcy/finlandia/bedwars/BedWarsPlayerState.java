package io.github.landrcy.finlandia.bedwars;

import java.util.UUID;

/**
 * Per-player BedWars progression (permanent armor, shears, tiered pickaxe/axe, combat stats, respawn timer).
 */
public final class BedWarsPlayerState {

    public static final int ARMOR_LEATHER = 0;
    public static final int ARMOR_CHAINMAIL = 1;
    public static final int ARMOR_IRON = 2;
    public static final int ARMOR_DIAMOND = 3;
    public static final int ARMOR_NETHERITE = 4;

    private final UUID uuid;
    private BedWarsTeamColor team;
    private int armorTier = ARMOR_LEATHER;
    private boolean permanentShears = false;
    private boolean masterTool = false;
    private int pickaxeTier = 0; // 0=none, 1=wood, 2=iron, 3=gold, 4=diamond, 5=netherite
    private int axeTier = 0;     // 0=none, 1=wood, 2=stone, 3=iron, 4=diamond, 5=netherite

    private boolean permanentlyEliminated = false;
    private int respawnTicks = 0;
    private int spawnProtectTicks = 0;
    private int magicMilkTicks = 0;
    private int voidTotemHeartsLost = 0;

    private UUID lastAttackerUuid;
    private long lastAttackGameTick;

    private int kills = 0;
    private int finalKills = 0;
    private int bedsBroken = 0;

    public BedWarsPlayerState(UUID uuid, BedWarsTeamColor team) {
        this.uuid = uuid;
        this.team = team;
    }

    public UUID getUuid() {
        return uuid;
    }

    public BedWarsTeamColor getTeam() {
        return team;
    }

    public void setTeam(BedWarsTeamColor team) {
        this.team = team;
    }

    public int getArmorTier() {
        return armorTier;
    }

    public void setArmorTier(int armorTier) {
        this.armorTier = Math.max(this.armorTier, Math.min(ARMOR_NETHERITE, armorTier));
    }

    public boolean hasPermanentShears() {
        return permanentShears;
    }

    public void setPermanentShears(boolean permanentShears) {
        this.permanentShears = permanentShears;
    }

    public boolean hasMasterTool() {
        return masterTool;
    }

    public void setMasterTool(boolean masterTool) {
        this.masterTool = masterTool;
    }

    public int getVoidTotemHeartsLost() {
        return voidTotemHeartsLost;
    }

    public void incrementVoidTotemHeartsLost() {
        this.voidTotemHeartsLost++;
    }

    public void resetVoidTotemHeartsLost() {
        this.voidTotemHeartsLost = 0;
    }

    public int getPickaxeTier() {
        return pickaxeTier;
    }

    public void setPickaxeTier(int pickaxeTier) {
        this.pickaxeTier = Math.max(0, Math.min(5, pickaxeTier));
    }

    public int getAxeTier() {
        return axeTier;
    }

    public void setAxeTier(int axeTier) {
        this.axeTier = Math.max(0, Math.min(5, axeTier));
    }

    /** Hypixel behavior: pickaxe and axe downgrade by 1 tier on death (minimum tier 1 if owned); Master Tool never downgrades! */
    public void downgradeToolsOnDeath() {
        if (pickaxeTier > 1) {
            pickaxeTier--;
        }
        if (axeTier > 1) {
            axeTier--;
        }
    }

    public boolean isPermanentlyEliminated() {
        return permanentlyEliminated;
    }

    public void setPermanentlyEliminated(boolean permanentlyEliminated) {
        this.permanentlyEliminated = permanentlyEliminated;
    }

    public boolean isRespawning() {
        return respawnTicks > 0;
    }

    public int getRespawnTicks() {
        return respawnTicks;
    }

    public void setRespawnTicks(int respawnTicks) {
        this.respawnTicks = Math.max(0, respawnTicks);
    }

    public int getRespawnSecondsCeil() {
        return respawnTicks <= 0 ? 0 : (respawnTicks + 19) / 20;
    }

    public int getSpawnProtectTicks() {
        return spawnProtectTicks;
    }

    public void setSpawnProtectTicks(int spawnProtectTicks) {
        this.spawnProtectTicks = Math.max(0, spawnProtectTicks);
    }

    public boolean hasMagicMilk() {
        return magicMilkTicks > 0;
    }

    public int getMagicMilkTicks() {
        return magicMilkTicks;
    }

    public void setMagicMilkTicks(int magicMilkTicks) {
        this.magicMilkTicks = Math.max(0, magicMilkTicks);
    }

    public void recordDamageFrom(UUID attackerUuid, long gameTick) {
        this.lastAttackerUuid = attackerUuid;
        this.lastAttackGameTick = gameTick;
    }

    public UUID getRecentAttacker(long currentGameTick, long windowTicks) {
        if (lastAttackerUuid == null) {
            return null;
        }
        if (currentGameTick - lastAttackGameTick > windowTicks) {
            return null;
        }
        return lastAttackerUuid;
    }

    public void clearRecentAttacker() {
        this.lastAttackerUuid = null;
    }

    public int getKills() {
        return kills;
    }

    public void incrementKills() {
        this.kills++;
    }

    public int getFinalKills() {
        return finalKills;
    }

    public void incrementFinalKills() {
        this.finalKills++;
    }

    public int getBedsBroken() {
        return bedsBroken;
    }

    public void incrementBedsBroken() {
        this.bedsBroken++;
    }
}
