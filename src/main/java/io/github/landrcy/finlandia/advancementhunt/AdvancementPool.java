package io.github.landrcy.finlandia.advancementhunt;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Curated, live-registry-backed advancement pool classifier for <b>Advancement Hunters</b>.
 *
 * <p>Reads directly from the running MC 26.3 server's {@code ServerAdvancementManager} (so every
 * advancement has authentic titles, descriptions, icons, and criteria), while classifying each
 * advancement's required dimension tier (Overworld=1, Nether=2, End=3) and difficulty tier
 * (Easy=1, Normal=2, Hard=3, Challenge=4, MarathonGrind=5) cleanly with zero hardcoded dead IDs.</p>
 */
public final class AdvancementPool {

    /** Dimension tier 1 = Overworld, 2 = Requires Nether, 3 = Requires The End. */
    public static final int DIM_OVERWORLD = 1;
    public static final int DIM_NETHER = 2;
    public static final int DIM_END = 3;

    /** Difficulty tier 1 = Easy, 2 = Normal, 3 = Hard, 4 = Challenge, 5 = Marathon Grind (ALL only). */
    public static final int TIER_EASY = 1;
    public static final int TIER_NORMAL = 2;
    public static final int TIER_HARD = 3;
    public static final int TIER_CHALLENGE = 4;
    public static final int TIER_MARATHON = 5;

    private static final Set<String> EASY_PATHS = Set.of(
            // Story (fast early progression)
            "story/mine_stone",
            "story/upgrade_tools",
            "story/smelt_iron",
            "story/obtain_armor",
            "story/lava_bucket",
            "story/iron_tools",
            "story/deflect_arrow",
            // Adventure (early exploration & combat)
            "adventure/kill_a_mob",
            "adventure/shoot_arrow",
            "adventure/sleep_in_bed",
            "adventure/trade",
            "adventure/ol_betsy",
            "adventure/summon_iron_golem",
            "adventure/walk_on_powder_snow_with_leather_boots",
            "adventure/spyglass_at_parrot",
            "adventure/fall_from_world_height",
            "adventure/play_jukebox_in_meadows",
            "adventure/read_power_of_chiseled_bookshelf",
            "adventure/lighten_up",
            "adventure/craft_decorated_pot_using_only_sherds",
            "adventure/brush_armadillo",
            // Husbandry (quick farming/animals)
            "husbandry/plant_seed",
            "husbandry/breed_an_animal",
            "husbandry/tame_an_animal",
            "husbandry/fishy_business",
            "husbandry/tactical_fishing",
            "husbandry/safely_harvest_honey",
            "husbandry/make_a_sign_glow",
            "husbandry/wax_on",
            "husbandry/wax_off",
            "husbandry/ride_a_boat_with_a_goat",
            "husbandry/tadpole_in_a_bucket",
            "husbandry/remove_wolf_armor",
            "husbandry/repair_wolf_armor"
    );

    private static final Set<String> NORMAL_PATHS = Set.of(
            // Story (mid-game)
            "story/form_obsidian",
            "story/mine_diamond",
            "story/shiny_gear",
            "story/enchant_item",
            "story/enter_the_nether",
            "story/follow_ender_eye",
            // Adventure (mid-game)
            "adventure/whos_the_pillager_now",
            "adventure/throw_trident",
            "adventure/voluntary_exile",
            "adventure/honey_block_slide",
            "adventure/lightning_rod_with_villager_no_fire",
            "adventure/spyglass_at_ghast",
            "adventure/trim_with_any_armor_pattern",
            "adventure/salvage_sherd",
            "adventure/minecraft_trials_edition",
            "adventure/under_lock_and_key",
            "adventure/blowback",
            "adventure/crafters_crafting_crafters",
            "adventure/use_lodestone",
            "adventure/spear_many_mobs",
            "adventure/who_needs_rockets",
            // Husbandry (mid-game)
            "husbandry/axolotl_in_a_bucket",
            "husbandry/kill_axolotl_target",
            "husbandry/silk_touch_nest",
            "husbandry/allay_deliver_item_to_player",
            "husbandry/allay_deliver_cake_to_note_block",
            "husbandry/obtain_sniffer_egg",
            "husbandry/feed_snifflet",
            "husbandry/plant_any_sniffer_seed",
            "husbandry/place_dried_ghast_in_water",
            "husbandry/uh_oh",
            // Nether (entry & mid Nether)
            "nether/distract_piglin",
            "nether/find_fortress",
            "nether/find_bastion",
            "nether/loot_bastion",
            "nether/obtain_crying_obsidian",
            "nether/charge_respawn_anchor",
            "nether/ride_strider",
            "nether/obtain_blaze_rod",
            "nether/brew_potion"
    );

    private static final Set<String> MARATHON_GRIND_PATHS = Set.of(
            "nether/all_effects",
            "nether/all_potions",
            "nether/explore_nether",
            "adventure/adventuring_time",
            "adventure/kill_all_mobs",
            "adventure/trim_with_all_exclusive_armor_patterns",
            "husbandry/balanced_diet",
            "husbandry/bred_all_animals",
            "husbandry/complete_catalogue",
            "husbandry/whole_pack",
            "husbandry/froglights",
            "husbandry/leash_all_frog_variants"
    );

    private static final Set<String> EXTRA_NETHER_REQUIRED_PATHS = Set.of(
            "story/enter_the_nether",
            "story/follow_ender_eye",
            "adventure/spyglass_at_ghast",
            "adventure/use_lodestone",
            "husbandry/obtain_netherite_hoe",
            "husbandry/place_dried_ghast_in_water",
            "husbandry/froglights"
    );

    private static final Set<String> EXTRA_END_REQUIRED_PATHS = Set.of(
            "story/enter_the_end",
            "adventure/spyglass_at_dragon",
            "nether/all_effects"
    );

    private AdvancementPool() {}

    /**
     * Classifies the minimum dimension tier required for a vanilla advancement path.
     */
    public static int requiredDimensionTier(String path) {
        if (path == null) return DIM_OVERWORLD;
        if (path.startsWith("end/") || EXTRA_END_REQUIRED_PATHS.contains(path)) {
            return DIM_END;
        }
        if (path.startsWith("nether/") || EXTRA_NETHER_REQUIRED_PATHS.contains(path)) {
            return DIM_NETHER;
        }
        return DIM_OVERWORLD;
    }

    /**
     * Classifies the gameplay difficulty tier of a vanilla advancement path + frame type.
     */
    public static int difficultyTier(String path, AdvancementType frameType) {
        if (path == null) return TIER_NORMAL;
        if (MARATHON_GRIND_PATHS.contains(path)) {
            return TIER_MARATHON;
        }
        if (EASY_PATHS.contains(path)) {
            return TIER_EASY;
        }
        if (NORMAL_PATHS.contains(path)) {
            return TIER_NORMAL;
        }
        if (frameType == AdvancementType.CHALLENGE) {
            return TIER_CHALLENGE;
        }
        return TIER_HARD;
    }

    public static boolean matchesDifficulty(int tier, AdvancementDifficultyFilter filter) {
        return switch (filter) {
            case EASY -> tier == TIER_EASY;
            case NORMAL -> tier == TIER_EASY || tier == TIER_NORMAL;
            case HARD -> tier == TIER_NORMAL || tier == TIER_HARD;
            case CHALLENGE -> tier == TIER_HARD || tier == TIER_CHALLENGE;
            case ALL -> true;
        };
    }

    /**
     * Returns whether an advancement path is a valid vanilla non-root, non-recipe gameplay advancement.
     */
    public static boolean isEligibleVanillaAdvancement(AdvancementHolder holder) {
        if (holder == null) return false;
        Identifier id = holder.id();
        if (!"minecraft".equals(id.getNamespace())) {
            return false;
        }
        String path = id.getPath();
        if (path.endsWith("/root") || path.startsWith("recipes/")) {
            return false;
        }
        if (!(path.startsWith("story/") || path.startsWith("adventure/")
                || path.startsWith("husbandry/") || path.startsWith("nether/") || path.startsWith("end/"))) {
            return false;
        }
        return holder.value().display().isPresent() && !holder.value().criteria().isEmpty();
    }

    /**
     * Builds the live list of eligible MC 26.3 advancements matching the configured filters
     * (excluding any IDs in {@code alreadyCompletedIds}).
     */
    public static List<AdvancementHolder> buildFilteredPool(
            MinecraftServer server,
            AdvancementDimensionFilter dimFilter,
            AdvancementDifficultyFilter diffFilter,
            AdvancementCategoryFilter catFilter,
            Set<Identifier> alreadyCompletedIds
    ) {
        if (server == null) {
            return List.of();
        }
        List<AdvancementHolder> result = new ArrayList<>();
        for (AdvancementHolder holder : server.getAdvancements().getAllAdvancements()) {
            if (!isEligibleVanillaAdvancement(holder)) {
                continue;
            }
            if (alreadyCompletedIds != null && alreadyCompletedIds.contains(holder.id())) {
                continue;
            }
            String path = holder.id().getPath();
            if (!catFilter.matchesPath(path)) {
                continue;
            }
            int reqDim = requiredDimensionTier(path);
            // If user explicitly chose Nether or End category tab, automatically allow that dimension!
            int effectiveMaxDim = dimFilter.getMaxDimTier();
            if (catFilter == AdvancementCategoryFilter.NETHER) {
                effectiveMaxDim = Math.max(effectiveMaxDim, DIM_NETHER);
            } else if (catFilter == AdvancementCategoryFilter.END) {
                effectiveMaxDim = Math.max(effectiveMaxDim, DIM_END);
            }
            if (reqDim > effectiveMaxDim) {
                continue;
            }
            AdvancementType frame = holder.value().display().map(DisplayInfo::type).orElse(AdvancementType.TASK);
            int tier = difficultyTier(path, frame);
            if (!matchesDifficulty(tier, diffFilter)) {
                continue;
            }
            result.add(holder);
        }
        result.sort(Comparator.comparing(h -> h.id().toString()));
        return result;
    }

    public static String getTitleString(AdvancementHolder holder) {
        return holder.value().display()
                .map(d -> d.title().getString())
                .orElse(holder.id().getPath());
    }

    public static String getDescriptionString(AdvancementHolder holder) {
        return holder.value().display()
                .map(d -> d.description().getString())
                .orElse("");
    }
}
