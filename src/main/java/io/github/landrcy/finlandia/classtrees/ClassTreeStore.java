package io.github.landrcy.finlandia.classtrees;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import io.github.landrcy.finlandia.FinlandiaMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Permanent JSON persistence for <b>Class Trees</b>: stores every player's class kills, kit kills,
 * equipped kit, prestige count, and duel wins in {@code config/finlandia_class_trees.json}.
 */
public final class ClassTreeStore {

    public static final class PlayerProgress {
        public Map<String, Integer> classKills = new HashMap<>();
        public Map<String, Integer> kitKills = new HashMap<>();
        public String selectedKitId = ClassKit.SWORD_STARTER.id;
        public int totalKills = 0;
        public int prestige = 0;
        public int duelWins = 0;

        public int getClassKills(ClassBranch branch) {
            return classKills.getOrDefault(branch.id, 0);
        }

        public int getKitKills(ClassKit kit) {
            return kitKills.getOrDefault(kit.id, 0);
        }

        public ClassKit getSelectedKit() {
            ClassKit k = ClassKit.byId(selectedKitId);
            if (!k.isUnlocked(getClassKills(k.branch))) {
                k = ClassKit.starterOf(k.branch);
                selectedKitId = k.id;
            }
            return k;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, PlayerProgress>>() {}.getType();

    private final Path saveFile;
    private final Map<String, PlayerProgress> records = new HashMap<>();
    private boolean loaded = false;

    public ClassTreeStore() {
        this(resolveDefaultPath());
    }

    public ClassTreeStore(Path customPath) {
        this.saveFile = customPath;
    }

    private static Path resolveDefaultPath() {
        try {
            return FabricLoader.getInstance().getConfigDir().resolve("finlandia_class_trees.json");
        } catch (Throwable t) {
            return Path.of("config", "finlandia_class_trees.json");
        }
    }

    public synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        if (saveFile == null || !Files.exists(saveFile)) {
            return;
        }
        try {
            String raw = Files.readString(saveFile, StandardCharsets.UTF_8);
            Map<String, PlayerProgress> parsed = GSON.fromJson(raw, MAP_TYPE);
            if (parsed != null) {
                records.clear();
                records.putAll(parsed);
            }
        } catch (Exception e) {
            FinlandiaMod.LOGGER.warn("Failed to load Class Trees progress from {}: {}", saveFile, e.getMessage());
        }
    }

    public synchronized void save() {
        if (saveFile == null) return;
        try {
            if (saveFile.getParent() != null) {
                Files.createDirectories(saveFile.getParent());
            }
            Files.writeString(saveFile, GSON.toJson(records, MAP_TYPE), StandardCharsets.UTF_8);
        } catch (IOException e) {
            FinlandiaMod.LOGGER.warn("Failed to save Class Trees progress to {}: {}", saveFile, e.getMessage());
        }
    }

    public synchronized PlayerProgress getOrCreate(UUID uuid) {
        ensureLoaded();
        return records.computeIfAbsent(uuid.toString(), k -> new PlayerProgress());
    }

    /**
     * Awards kills to the given kit's class and returns the newly unlocked tier ({@code 2} or {@code 3}),
     * or {@code 0} if no new tier threshold was crossed on this kill.
     */
    public synchronized int recordKill(UUID uuid, ClassKit kit, int amount) {
        PlayerProgress p = getOrCreate(uuid);
        int prev = p.getClassKills(kit.branch);
        int next = prev + Math.max(1, amount);
        p.classKills.put(kit.branch.id, next);
        p.kitKills.put(kit.id, p.getKitKills(kit) + Math.max(1, amount));
        p.totalKills += Math.max(1, amount);
        save();

        if (prev < 10 && next >= 10) return 3;
        if (prev < 3 && next >= 3) return 2;
        return 0;
    }

    public synchronized void setSelectedKit(UUID uuid, ClassKit kit) {
        PlayerProgress p = getOrCreate(uuid);
        p.selectedKitId = kit.id;
        save();
    }

    public synchronized void recordDuelWin(UUID uuid) {
        PlayerProgress p = getOrCreate(uuid);
        p.duelWins++;
        save();
    }

    /**
     * Resets all 5 class kill trees back to 0 and awards +1 Prestige star if at least one class reached 10+ kills
     * (or cleanly resets progress if the player simply wants a fresh start!).
     */
    public synchronized boolean prestigeOrReset(UUID uuid) {
        PlayerProgress p = getOrCreate(uuid);
        boolean earnedPrestige = false;
        for (ClassBranch b : ClassBranch.values()) {
            if (p.getClassKills(b) >= 10) {
                earnedPrestige = true;
                break;
            }
        }
        p.classKills.clear();
        p.kitKills.clear();
        p.selectedKitId = ClassKit.SWORD_STARTER.id;
        if (earnedPrestige) {
            p.prestige++;
        }
        save();
        return earnedPrestige;
    }

    /**
     * Unlocks every Tier 1, Tier 2, and Tier 3 kit across all 5 classes (35/35 kits) in one click!
     */
    public synchronized void unlockAllClasses(UUID uuid) {
        PlayerProgress p = getOrCreate(uuid);
        for (ClassBranch b : ClassBranch.values()) {
            p.classKills.put(b.id, Math.max(10, p.getClassKills(b)));
        }
        save();
    }

    public synchronized Map<ClassBranch, Integer> getBranchKillSnapshot(UUID uuid) {
        PlayerProgress p = getOrCreate(uuid);
        EnumMap<ClassBranch, Integer> out = new EnumMap<>(ClassBranch.class);
        for (ClassBranch b : ClassBranch.values()) {
            out.put(b, p.getClassKills(b));
        }
        return out;
    }
}
