package io.github.landrcy.finlandia.admin;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsArcadeAdapter;
import io.github.landrcy.finlandia.bedwars.BedWarsGameMode;
import io.github.landrcy.finlandia.bedwars.BedWarsManager;
import io.github.landrcy.finlandia.bedwars.BedWarsMapSize;
import io.github.landrcy.finlandia.bedwars.BedWarsSession;
import io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.ffa.FfaGame;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.FinlandiaArcadeManager;
import io.github.landrcy.finlandia.hub.HubBuilder;
import io.github.landrcy.finlandia.network.AdminPanelSyncPayload;
import io.github.landrcy.finlandia.pillars.PillarsArenaBuilder;
import io.github.landrcy.finlandia.pillars.PillarsLootPool;
import io.github.landrcy.finlandia.pillars.PillarsOfFortuneGame;
import io.github.landrcy.finlandia.pit.PitGame;
import io.github.landrcy.finlandia.realmaps.RealMapSpec;
import io.github.landrcy.finlandia.skywars.SkyWarsGame;
import io.github.landrcy.finlandia.skywars.SkyWarsMapSize;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Server-authoritative controller for the secret Finlandia Admin Panel (opened strictly by
 * pressing {@code P} in-game). Available to ALL live players (OP and non-OP) and covers
 * Global/Hub controls plus dedicated live admin actions for EVERY ONE of the 9 Finlandia minigames.
 */
public final class AdminPanelService {

    public static final List<String> ALL_SCOPES = List.of(
            "global",
            "bedwars",
            "skywars",
            "pillars",
            "ffa",
            "pit",
            "arbalist",
            "makerswars",
            "advancementhunters",
            "manhunt",
            "tntfall"
    );

    private AdminPanelService() {}

    /**
     * Authorizes every live connected player (OP and non-OP alike) to use the P-key Admin Panel,
     * while rejecting {@code null} or removed players safely.
     */
    public static boolean isAdmin(ServerPlayer player, MinecraftServer server) {
        return player != null && !player.isRemoved();
    }

    /**
     * Resolves which Admin Panel tab should auto-focus for {@code player} based on their current game.
     */
    public static String resolveCurrentScope(ServerPlayer player, FinlandiaArcadeManager arcade) {
        if (player == null || arcade == null) {
            return "global";
        }
        FinlandiaGame game = arcade.resolveGameFor(player.getUUID());
        if (game != null && ALL_SCOPES.contains(game.id())) {
            return game.id();
        }
        var dim = player.level().dimension();
        if (dim.equals(FinlandiaWorlds.ARBALIST_DIMENSION)) return "arbalist";
        if (dim.equals(FinlandiaWorlds.MAKERS_WARS_DIMENSION)) return "makerswars";
        if (dim.equals(FinlandiaWorlds.FFA_DIMENSION)) return "ffa";
        if (dim.equals(FinlandiaWorlds.THE_PIT_DIMENSION)) return "pit";
        if (dim.equals(FinlandiaWorlds.SKYWARS_DIMENSION)) return "skywars";
        if (dim.equals(FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION)) return "pillars";
        if (dim.equals(FinlandiaWorlds.TNT_FALL_DIMENSION)) return "tntfall";
        if (FinlandiaWorlds.isAdvancementHuntersDimension(dim)) return "advancementhunters";
        if (FinlandiaWorlds.isManhuntDimension(dim)) return "manhunt";
        return "global";
    }

    /**
     * Pushes live admin authorization & current game scope to a modded client.
     */
    public static void syncToPlayer(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            boolean openNow
    ) {
        if (player == null || player.isRemoved() || !ServerPlayNetworking.canSend(player, AdminPanelSyncPayload.TYPE)) {
            return;
        }
        boolean admin = isAdmin(player, server);
        String scope = admin ? resolveCurrentScope(player, arcade) : "global";
        ServerPlayNetworking.send(player, new AdminPanelSyncPayload(admin, scope, admin && openNow));
    }

    /**
     * Executes an admin panel action strictly on the server thread after re-verifying {@link #isAdmin}.
     *
     * @return {@code true} if authorized and executed; {@code false} if denied or unknown action.
     */
    public static boolean executeAction(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String rawScope,
            String rawAction,
            String rawArg
    ) {
        if (!isAdmin(player, server) || arcade == null || server == null) {
            return false;
        }
        String scope = rawScope == null ? "global" : rawScope.trim().toLowerCase(Locale.ROOT);
        String action = rawAction == null ? "" : rawAction.trim().toLowerCase(Locale.ROOT);
        String arg = rawArg == null ? "" : rawArg.trim();

        boolean handled = switch (scope) {
            case "global" -> handleGlobal(player, server, arcade, action, arg);
            case "bedwars" -> handleBedWars(player, server, arcade, action, arg);
            case "skywars" -> handleSkyWars(player, server, arcade, action, arg);
            case "pillars" -> handlePillars(player, server, arcade, action, arg);
            case "ffa" -> handleFfa(player, server, arcade, action, arg);
            case "pit" -> handlePit(player, server, arcade, action, arg);
            case "arbalist" -> handleArbalist(player, server, arcade, action, arg);
            case "makerswars" -> handleMakersWars(player, server, arcade, action, arg);
            case "advancementhunters" -> handleAdvancementHunters(player, server, arcade, action, arg);
            case "manhunt" -> handleManhunt(player, server, arcade, action, arg);
            case "tntfall" -> handleTntFall(player, server, arcade, action, arg);
            default -> false;
        };

        if (handled) {
            SoundHelper.play(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.45f);
            arcade.syncHudToAll(server);
        }
        return handled;
    }

    private static void feedback(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal("[Admin] ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(message).withStyle(ChatFormatting.AQUA)));
    }

    // --- 1. Global / Hub / Player ---

    private static boolean handleGlobal(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        return switch (action) {
            case "heal_full" -> {
                player.setHealth(player.getMaxHealth());
                player.getFoodData().setFoodLevel(20);
                player.getFoodData().setSaturation(10.0f);
                player.clearFire();
                player.fallDistance = 0.0;
                feedback(player, "Restored full health, hunger & extinguished fire.");
                yield true;
            }
            case "toggle_flight" -> {
                boolean enable = !player.getAbilities().mayfly;
                player.getAbilities().mayfly = enable;
                if (!enable) {
                    player.getAbilities().flying = false;
                }
                player.onUpdateAbilities();
                feedback(player, "Flight " + (enable ? "ENABLED" : "DISABLED") + ".");
                yield true;
            }
            case "cycle_gamemode" -> {
                GameType cur = player.gameMode.getGameModeForPlayer();
                GameType next = switch (cur) {
                    case SURVIVAL -> GameType.CREATIVE;
                    case CREATIVE -> GameType.ADVENTURE;
                    case ADVENTURE -> GameType.SPECTATOR;
                    default -> GameType.SURVIVAL;
                };
                player.setGameMode(next);
                feedback(player, "Gamemode switched to " + next.getName().toUpperCase(Locale.ROOT) + ".");
                yield true;
            }
            case "clear_effects" -> {
                player.removeAllEffects();
                feedback(player, "Cleared all potion effects.");
                yield true;
            }
            case "tp_hub" -> {
                arcade.sendToHub(player, server);
                feedback(player, "Warped to Finlandia Grand Sky Hub.");
                yield true;
            }
            case "tp_survival" -> {
                arcade.sendToSurvival(player, server);
                feedback(player, "Warped to Survival Overworld.");
                yield true;
            }
            case "rebuild_hub" -> {
                ServerLevel voidLevel = FinlandiaWorlds.getVoidLevel(server);
                HubBuilder.forceRebuild(voidLevel);
                feedback(player, "Rebuilt Grand Sky Hub cleanly (10-island decagonal layout)!");
                yield true;
            }
            case "stop_all" -> {
                arcade.shutdownAll(server);
                feedback(player, "Stopped & reset ALL active minigames.");
                yield true;
            }
            case "set_day" -> {
                server.setWeatherParameters(1_000_000, 0, false, false);
                server.getCommands().performPrefixedCommand(
                        server.getFunctions().getGameLoopSender().withSuppressedOutput(),
                        "time set day"
                );
                feedback(player, "Set time to Day & cleared weather.");
                yield true;
            }
            case "give_star" -> {
                arcade.ensurePlayerHasMenuStar(player);
                feedback(player, "Given ★ Game Selector Nether Star.");
                yield true;
            }
            default -> false;
        };
    }

    // --- 2. Bed Wars ---

    private static boolean handleBedWars(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        BedWarsManager bw = arcade.getBedWarsManager();
        Optional<BedWarsSession> sessOpt = bw.getPlayerSession(player.getUUID())
                .or(() -> bw.getSession(BedWarsArcadeAdapter.DEFAULT_ARENA));

        return switch (action) {
            case "join" -> {
                arcade.joinGame(player, "bedwars", server);
                feedback(player, "Warped to Bed Wars!");
                yield true;
            }
            case "force_start" -> {
                if (sessOpt.isPresent() && sessOpt.get().forceStart()) {
                    feedback(player, "Force-started Bed Wars match!");
                } else {
                    feedback(player, "Bed Wars needs at least 1 player in the waiting lobby to force start.");
                }
                yield true;
            }
            case "force_stop" -> {
                if (sessOpt.isPresent()) {
                    sessOpt.get().forceStop();
                    feedback(player, "Stopped & reset Bed Wars arena.");
                } else {
                    feedback(player, "No active Bed Wars session to stop.");
                }
                yield true;
            }
            case "give_resources" -> {
                player.getInventory().add(new ItemStack(Items.IRON_INGOT, 64));
                player.getInventory().add(new ItemStack(Items.GOLD_INGOT, 64));
                player.getInventory().add(new ItemStack(Items.DIAMOND, 16));
                player.getInventory().add(new ItemStack(Items.EMERALD, 16));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 64 Iron, 64 Gold, 16 Diamonds & 16 Emeralds.");
                yield true;
            }
            case "max_upgrades" -> {
                if (sessOpt.isPresent() && sessOpt.get().adminMaxAllUpgrades()) {
                    feedback(player, "Maximized ALL Bed Wars team upgrades!");
                } else {
                    feedback(player, "Start a Bed Wars match first to max team upgrades.");
                }
                yield true;
            }
            case "destroy_beds" -> {
                if (sessOpt.isPresent() && sessOpt.get().adminDestroyAllBeds()) {
                    feedback(player, "Destroyed ALL Bed Wars beds!");
                } else {
                    feedback(player, "Start a Bed Wars match first to destroy all beds.");
                }
                yield true;
            }
            case "advance_tier" -> {
                if (sessOpt.isPresent() && sessOpt.get().adminMaxGenTiers()) {
                    feedback(player, "Upgraded Diamond & Emerald generators to Tier III!");
                } else {
                    feedback(player, "Start a Bed Wars match first to upgrade generator tiers.");
                }
                yield true;
            }
            case "map_cycle" -> {
                BedWarsMapSize[] sizes = BedWarsMapSize.values();
                BedWarsMapSize current = sessOpt.map(s -> s.getArena().getMapSize()).orElse(BedWarsMapSize.DEFAULT);
                BedWarsMapSize next = sizes[(current.ordinal() + 1) % sizes.length];
                bw.changeMapSize(player, next);
                feedback(player, "Bed Wars map switched to " + next.getMapName() + ".");
                yield true;
            }
            case "mode_cycle" -> {
                BedWarsGameMode[] modes = BedWarsGameMode.values();
                BedWarsGameMode current = sessOpt.map(BedWarsSession::getGameMode).orElse(BedWarsGameMode.DEFAULT);
                BedWarsGameMode next = modes[(current.ordinal() + 1) % modes.length];
                bw.changeGameMode(player, next);
                feedback(player, "Bed Wars mode switched to " + next.getDisplayName() + ".");
                yield true;
            }
            case "give_sonic" -> {
                player.getInventory().add(BedWarsShopCatalog.createSonicBoom());
                player.getInventory().add(BedWarsShopCatalog.createKnockbackStick(player, 2));
                player.getInventory().add(new ItemStack(Items.FIRE_CHARGE, 8));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted Sonic Boom, KB II Stick & 8 Fireballs!");
                yield true;
            }
            default -> false;
        };
    }

    // --- 3. SkyWars ---

    private static boolean handleSkyWars(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        SkyWarsGame sw = arcade.getSkyWarsGame();
        return switch (action) {
            case "join" -> {
                arcade.joinGame(player, "skywars", server);
                feedback(player, "Warped to SkyWars!");
                yield true;
            }
            case "force_start" -> {
                if (!sw.isParticipant(player.getUUID())) {
                    arcade.joinGame(player, "skywars", server);
                }
                if (sw.adminForceStart(server)) {
                    feedback(player, "Force-started SkyWars cage drop!");
                } else {
                    feedback(player, "SkyWars match is already active.");
                }
                yield true;
            }
            case "force_stop" -> {
                sw.adminResetMatch(server);
                feedback(player, "Reset SkyWars match back to lobby.");
                yield true;
            }
            case "refill_chests" -> {
                if (sw.adminRefillAllChests(server)) {
                    feedback(player, "Refilled ALL SkyWars chests!");
                } else {
                    feedback(player, "Start a SkyWars match first to refill chests.");
                }
                yield true;
            }
            case "map_cycle" -> {
                if (sw.cycleMapSize(player, server)) {
                    SkyWarsMapSize cur = sw.getMapSize();
                    feedback(player, "SkyWars map switched to " + cur.getMapName() + " (" + cur.getDisplayName() + ").");
                } else {
                    feedback(player, "Switch SkyWars maps while in the waiting lobby.");
                }
                yield true;
            }
            case "map_clockwork" -> {
                sw.changeMapSize(player, SkyWarsMapSize.MINI_CLOCKWORK, server);
                feedback(player, "SkyWars map set to Clockwork Observatory (Mini 4P).");
                yield true;
            }
            case "map_small" -> {
                sw.changeMapSize(player, SkyWarsMapSize.SMALL, server);
                feedback(player, "SkyWars map set to Cherry Shrine (Small 8P).");
                yield true;
            }
            case "map_aqueduct" -> {
                sw.changeMapSize(player, SkyWarsMapSize.SMALL_AQUEDUCT, server);
                feedback(player, "SkyWars map set to Sunken Aqueduct (Small 8P).");
                yield true;
            }
            case "map_medium" -> {
                sw.changeMapSize(player, SkyWarsMapSize.MEDIUM, server);
                feedback(player, "SkyWars map set to Frostspire (Medium 8P).");
                yield true;
            }
            case "map_citadel" -> {
                sw.changeMapSize(player, SkyWarsMapSize.MEDIUM_CITADEL, server);
                feedback(player, "SkyWars map set to Shattered Citadel (Medium 8P).");
                yield true;
            }
            case "map_large" -> {
                sw.changeMapSize(player, SkyWarsMapSize.LARGE, server);
                feedback(player, "SkyWars map set to Magma Forge (Large 8P).");
                yield true;
            }
            case "map_jade" -> {
                sw.changeMapSize(player, SkyWarsMapSize.LARGE_JADE, server);
                feedback(player, "SkyWars map set to Jade Pagoda Gorge (Large 12P).");
                yield true;
            }
            case "map_mega" -> {
                sw.changeMapSize(player, SkyWarsMapSize.MEGA_AETHERIUM, server);
                feedback(player, "SkyWars map set to Aetherium Colossus (Mega 16P).");
                yield true;
            }
            case "give_mid_gear" -> {
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
                player.getInventory().add(new ItemStack(Items.DIAMOND_SWORD));
                player.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 8));
                player.containerMenu.broadcastChanges();
                feedback(player, "Equipped Mid Diamond SkyWars Kit + 8 Gapples!");
                yield true;
            }
            case "give_pearls" -> {
                player.getInventory().add(new ItemStack(Items.ENDER_PEARL, 16));
                player.getInventory().add(new ItemStack(Items.STONE, 64));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 16 Ender Pearls & 64 Stone blocks.");
                yield true;
            }
            case "give_wind" -> {
                player.getInventory().add(new ItemStack(Items.WIND_CHARGE, 32));
                player.getInventory().add(new ItemStack(Items.BOW));
                player.getInventory().add(new ItemStack(Items.ARROW, 32));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 32 Wind Charges + Bow & 32 Arrows.");
                yield true;
            }
            default -> false;
        };
    }

    // --- 4. Pillars of Fortune ---

    private static boolean handlePillars(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        PillarsOfFortuneGame pillars = arcade.getPillarsGame();
        return switch (action) {
            case "join" -> {
                arcade.joinGame(player, "pillars", server);
                feedback(player, "Warped to Pillars of Fortune!");
                yield true;
            }
            case "force_start" -> {
                if (!pillars.isParticipant(player.getUUID())) {
                    arcade.joinGame(player, "pillars", server);
                }
                if (pillars.adminForceStart(server)) {
                    feedback(player, "Force-started Pillars of Fortune!");
                } else {
                    feedback(player, "Pillars match is already active.");
                }
                yield true;
            }
            case "force_stop" -> {
                pillars.adminResetMatch(server);
                feedback(player, "Reset Pillars of Fortune back to waiting lobby.");
                yield true;
            }
            case "drop_item" -> {
                if (pillars.adminDropRandomItemNow(server, 1)) {
                    feedback(player, "Triggered instant random item drop wave!");
                } else {
                    feedback(player, "Start a Pillars match first to trigger item drops.");
                }
                yield true;
            }
            case "drop_5_items" -> {
                if (pillars.adminDropRandomItemNow(server, 5)) {
                    feedback(player, "Triggered 5x rapid random item drop waves!");
                } else {
                    feedback(player, "Start a Pillars match first to trigger item drops.");
                }
                yield true;
            }
            case "give_chaos" -> {
                player.getInventory().add(PillarsLootPool.createFireballItem());
                player.getInventory().add(PillarsLootPool.createBridgeEggItem());
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted Pillars Fireballs & Bridge Eggs!");
                yield true;
            }
            case "give_kb" -> {
                player.getInventory().add(BedWarsShopCatalog.createKnockbackStick(player, 2));
                player.getInventory().add(new ItemStack(Items.ENDER_PEARL, 8));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted Knockback II Stick & 8 Ender Pearls!");
                yield true;
            }
            case "give_totem" -> {
                player.getInventory().add(new ItemStack(Items.TOTEM_OF_UNDYING, 2));
                player.getInventory().add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 4));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 2 Totems & 4 Enchanted Golden Apples!");
                yield true;
            }
            case "toggle_ready" -> {
                pillars.toggleReady(player, server);
                feedback(player, "Toggled Pillars Ready status.");
                yield true;
            }
            case "tp_top" -> {
                ServerLevel pLevel = server.getLevel(FinlandiaWorlds.PILLARS_OF_FORTUNE_DIMENSION);
                if (pLevel == null) {
                    pLevel = FinlandiaWorlds.getVoidLevel(server);
                }
                player.getAbilities().mayfly = true;
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(pLevel, 0.5, PillarsArenaBuilder.PILLAR_TOP_Y + 14.0, 0.5, Set.of(), 0.0f, 35.0f, true);
                feedback(player, "Teleported above Pillars Arena (Flight enabled).");
                yield true;
            }
            default -> false;
        };
    }

    // --- 5. FFA (16x16 Pure-Void Chunk PvP) ---

    private static boolean handleFfa(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        FfaGame ffa = arcade.getFfaGame();
        return switch (action) {
            case "join" -> {
                arcade.joinGame(player, "ffa", server);
                feedback(player, "Warped to FFA!");
                yield true;
            }
            case "rotate_now" -> {
                ServerLevel ffaLevel = server.getLevel(FinlandiaWorlds.FFA_DIMENSION);
                if (ffaLevel == null) ffaLevel = FinlandiaWorlds.getVoidLevel(server);
                ffa.rotateArenaSlice(ffaLevel, server, true);
                feedback(player, "Rotated 16×16 FFA chunk slice immediately!");
                yield true;
            }
            case "drop_now" -> {
                if (!ffa.isParticipant(player.getUUID())) {
                    arcade.joinGame(player, "ffa", server);
                }
                ffa.dropIntoArena(player, server);
                feedback(player, "Sky-dropped into 16×16 FFA arena!");
                yield true;
            }
            case "to_lobby" -> {
                if (!ffa.isParticipant(player.getUUID())) {
                    arcade.joinGame(player, "ffa", server);
                } else {
                    ffa.returnToLobby(player, server);
                }
                feedback(player, "Returned to FFA Creative Kit Lobby.");
                yield true;
            }
            case "give_op_kit" -> {
                ffa.adminGiveOpKit(player);
                feedback(player, "Equipped Unbreakable Netherite OP FFA Kit!");
                yield true;
            }
            case "give_totems" -> {
                player.getInventory().add(new ItemStack(Items.TOTEM_OF_UNDYING, 3));
                player.getInventory().add(new ItemStack(Items.WIND_CHARGE, 64));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 3 Totems & 64 Wind Charges.");
                yield true;
            }
            case "grant_kill" -> {
                ffa.grantKillRewardForTest(player);
                feedback(player, "Simulated FFA kill (Totems refreshed & healed!).");
                yield true;
            }
            case "reset_timer" -> {
                ffa.adminResetRotationTimer();
                feedback(player, "Reset 10:00 FFA chunk rotation timer.");
                yield true;
            }
            case "clear_void_blocks" -> {
                int cleared = ffa.adminClearVoidBlocks(server);
                feedback(player, "Cleared " + cleared + " player-placed void-zone blocks.");
                yield true;
            }
            case "heal_full" -> {
                player.setHealth(player.getMaxHealth());
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 1, false, true));
                feedback(player, "Full heal + 10s Resistance II applied.");
                yield true;
            }
            default -> false;
        };
    }

    // --- 6. The Pit (Gladiator Ring) ---

    private static boolean handlePit(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        PitGame pit = arcade.getPitGame();
        return switch (action) {
            case "join" -> {
                arcade.joinGame(player, "pit", server);
                feedback(player, "Warped to The Pit (Gladiator Ring)!");
                yield true;
            }
            case "add_gold_500" -> {
                pit.adminAddGold(player, 500);
                feedback(player, "+500g added! Balance: " + pit.getGold(player.getUUID()) + "g.");
                yield true;
            }
            case "add_gold_5000" -> {
                pit.adminAddGold(player, 5000);
                feedback(player, "+5,000g added! Balance: " + pit.getGold(player.getUUID()) + "g.");
                yield true;
            }
            case "add_xp_250" -> {
                pit.adminAddXp(player, 250);
                feedback(player, "+250 XP added! Now Pit Level [" + pit.getLevel(player.getUUID()) + "].");
                yield true;
            }
            case "boost_streak" -> {
                pit.adminBoostStreak(player, 5);
                feedback(player, "+5 Kill Streak! Streak: " + pit.getKillStreak(player.getUUID())
                        + " (Bounty: " + pit.getBounty(player.getUUID()) + "g).");
                yield true;
            }
            case "unlock_perks" -> {
                pit.adminUnlockAllPerks(player);
                feedback(player, "Unlocked ALL 6 Pit Perks!");
                yield true;
            }
            case "give_diamond_kit" -> {
                pit.adminGiveDiamondKit(player);
                feedback(player, "Equipped Unbreakable Diamond Pit Kit + 2 Golden Heads!");
                yield true;
            }
            case "give_gheads" -> {
                for (int i = 0; i < 4; i++) {
                    player.getInventory().add(PitGame.createGoldenHead());
                }
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 4 Golden Heads!");
                yield true;
            }
            case "tp_skydome" -> {
                if (!pit.isParticipant(player.getUUID())) {
                    arcade.joinGame(player, "pit", server);
                } else {
                    pit.adminTeleportSkyDome(player, server);
                }
                feedback(player, "Warped to The Pit Sky-Dome Safe Zone.");
                yield true;
            }
            case "open_shop" -> {
                if (!pit.isParticipant(player.getUUID())) {
                    arcade.joinGame(player, "pit", server);
                }
                FinlandiaMod.scheduleNextTick(server, () -> pit.openShop(player));
                feedback(player, "Opening Pit Upgrade Shop...");
                yield true;
            }
            default -> false;
        };
    }

    // --- 7. Dungeon of the Arbalist ---

    private static boolean handleArbalist(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        ServerLevel arbLevel = server.getLevel(FinlandiaWorlds.ARBALIST_DIMENSION);
        return switch (action) {
            case "join" -> {
                arcade.joinGame(player, "arbalist", server);
                feedback(player, "Warped to Dungeon of the Arbalist!");
                yield true;
            }
            case "end_run" -> {
                if (arbLevel != null) {
                    server.getFunctions().get(Identifier.fromNamespaceAndPath("game", "end")).ifPresent(fn -> {
                        CommandSourceStack src = server.getFunctions().getGameLoopSender()
                                .withLevel(arbLevel)
                                .withEntity(player)
                                .withPosition(RealMapSpec.ARBALIST.spawnPos());
                        server.getFunctions().execute(fn, src);
                    });
                    feedback(player, "Executed Arbalist game:end (reset current run).");
                } else {
                    feedback(player, "Dimension finlandia:arbalist is unavailable.");
                }
                yield true;
            }
            case "add_treasure" -> {
                CommandSourceStack src = server.getFunctions().getGameLoopSender()
                        .withSuppressedOutput()
                        .withEntity(player);
                server.getCommands().performPrefixedCommand(src, "scoreboard players add @s treasure 500");
                feedback(player, "+500 Dungeon Treasure added!");
                yield true;
            }
            case "clear_mobs" -> {
                if (arbLevel != null) {
                    int removed = clearEnemiesAround(arbLevel, player.position(), 120.0);
                    feedback(player, "Cleared " + removed + " dungeon enemies nearby.");
                } else {
                    feedback(player, "Dimension finlandia:arbalist is unavailable.");
                }
                yield true;
            }
            case "heal_full" -> {
                player.setHealth(player.getMaxHealth());
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 2, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1, false, true));
                feedback(player, "Restored full health + Regen III + Absorption II.");
                yield true;
            }
            case "give_arrows" -> {
                if (arbLevel != null) {
                    CommandSourceStack src = server.getFunctions().getGameLoopSender()
                            .withSuppressedOutput()
                            .withLevel(arbLevel)
                            .withEntity(player);
                    server.getCommands().performPrefixedCommand(src, "loot give @s loot game:crossbow/default");
                }
                player.getInventory().add(new ItemStack(Items.SPECTRAL_ARROW, 64));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted Arbalist Crossbow + 64 Spectral Arrows!");
                yield true;
            }
            case "give_totem" -> {
                player.getInventory().add(new ItemStack(Items.TOTEM_OF_UNDYING, 2));
                player.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 8));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 2 Totems & 8 Golden Apples.");
                yield true;
            }
            case "tp_lobby" -> {
                if (arbLevel != null) {
                    Vec3 sp = RealMapSpec.ARBALIST.spawnPos();
                    player.teleportTo(arbLevel, sp.x, sp.y, sp.z, Set.of(), RealMapSpec.ARBALIST.spawnYaw(), RealMapSpec.ARBALIST.spawnPitch(), true);
                    feedback(player, "Warped to Arbalist Castle Lobby.");
                }
                yield true;
            }
            case "difficulty_normal" -> {
                server.setDifficulty(Difficulty.NORMAL, true);
                feedback(player, "Set world difficulty to NORMAL (mobs active).");
                yield true;
            }
            case "give_speed" -> {
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 1, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, true));
                feedback(player, "Granted 30s Speed II + 60s Night Vision.");
                yield true;
            }
            default -> false;
        };
    }

    // --- 8. Makers Wars II ---

    private static boolean handleMakersWars(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        ServerLevel mwLevel = server.getLevel(FinlandiaWorlds.MAKERS_WARS_DIMENSION);
        return switch (action) {
            case "join" -> {
                arcade.joinGame(player, "makerswars", server);
                feedback(player, "Warped to Makers Wars II!");
                yield true;
            }
            case "reload_map" -> {
                if (mwLevel != null) {
                    server.getFunctions().get(Identifier.fromNamespaceAndPath("mw", "load")).ifPresent(fn -> {
                        CommandSourceStack src = server.getFunctions().getGameLoopSender()
                                .withLevel(mwLevel)
                                .withPosition(RealMapSpec.MAKERS_WARS.spawnPos());
                        server.getFunctions().execute(fn, src);
                    });
                    feedback(player, "Reloaded Makers Wars II (mw:load).");
                } else {
                    feedback(player, "Dimension finlandia:makers_wars is unavailable.");
                }
                yield true;
            }
            case "tp_lobby" -> {
                if (mwLevel != null) {
                    Vec3 sp = RealMapSpec.MAKERS_WARS.spawnPos();
                    player.teleportTo(mwLevel, sp.x, sp.y, sp.z, Set.of(), RealMapSpec.MAKERS_WARS.spawnYaw(), RealMapSpec.MAKERS_WARS.spawnPitch(), true);
                    feedback(player, "Warped to Makers Wars II Lobby.");
                }
                yield true;
            }
            case "clear_mobs" -> {
                if (mwLevel != null) {
                    int removed = clearEnemiesAround(mwLevel, player.position(), 120.0);
                    feedback(player, "Cleared " + removed + " nearby hostile mobs in Makers Wars.");
                }
                yield true;
            }
            case "heal_full" -> {
                player.setHealth(player.getMaxHealth());
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 2, false, true));
                feedback(player, "Full heal + Absorption III.");
                yield true;
            }
            case "give_op_gear" -> {
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
                player.getInventory().add(new ItemStack(Items.DIAMOND_SWORD));
                player.containerMenu.broadcastChanges();
                feedback(player, "Equipped Diamond PvP Kit.");
                yield true;
            }
            case "give_blocks" -> {
                player.getInventory().add(new ItemStack(Items.WOOL.white(), 64));
                player.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 12));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 64 Wool & 12 Golden Apples.");
                yield true;
            }
            case "give_pearls" -> {
                player.getInventory().add(new ItemStack(Items.ENDER_PEARL, 16));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 16 Ender Pearls.");
                yield true;
            }
            case "toggle_flight" -> {
                boolean enable = !player.getAbilities().mayfly;
                player.getAbilities().mayfly = enable;
                if (!enable) player.getAbilities().flying = false;
                player.onUpdateAbilities();
                feedback(player, "Flight " + (enable ? "ENABLED" : "DISABLED") + ".");
                yield true;
            }
            case "tp_hub" -> {
                arcade.sendToHub(player, server);
                feedback(player, "Returned to Finlandia Sky Hub.");
                yield true;
            }
            default -> false;
        };
    }

    // --- 9. Advancement Hunters ---

    private static boolean handleAdvancementHunters(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        var adv = arcade.getAdvancementHuntersGame();
        return switch (action) {
            case "join" -> {
                arcade.joinGame(player, "advancementhunters", server);
                feedback(player, "Warped to Advancement Hunters!");
                yield true;
            }
            case "force_start" -> {
                if (!adv.isParticipant(player.getUUID())) {
                    arcade.joinGame(player, "advancementhunters", server);
                }
                if (adv.adminForceStart(server)) {
                    feedback(player, "Force-started Advancement Hunters (fresh random seed)!");
                } else {
                    feedback(player, "Advancement Hunters match is already running.");
                }
                yield true;
            }
            case "force_stop" -> {
                adv.adminResetMatch(server);
                feedback(player, "Reset Advancement Hunters back to lobby.");
                yield true;
            }
            case "reroll_target" -> {
                if (adv.adminRerollTarget(server)) {
                    feedback(player, "Rerolled target advancement immediately!");
                } else {
                    feedback(player, "Start an Advancement Hunters match first.");
                }
                yield true;
            }
            case "complete_target" -> {
                if (adv.adminCompleteCurrentTarget(player, server)) {
                    feedback(player, "Awarded current target advancement point!");
                } else {
                    feedback(player, "Join an active Advancement Hunters match first.");
                }
                yield true;
            }
            case "toggle_pvp" -> {
                adv.togglePvp(player, server);
                yield true;
            }
            case "cycle_dim" -> {
                adv.cycleDimensionFilter(player, server);
                yield true;
            }
            case "cycle_diff" -> {
                adv.cycleDifficultyFilter(player, server);
                yield true;
            }
            case "give_tools" -> {
                player.getInventory().add(new ItemStack(Items.IRON_PICKAXE));
                player.getInventory().add(new ItemStack(Items.IRON_AXE));
                player.getInventory().add(new ItemStack(Items.IRON_SWORD));
                player.getInventory().add(new ItemStack(Items.COOKED_BEEF, 32));
                player.getInventory().add(new ItemStack(Items.TORCH, 32));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted Iron Tools + 32 Steak + 32 Torches.");
                yield true;
            }
            case "tp_spawn" -> {
                if (adv.adminTeleportToSpawn(player, server)) {
                    feedback(player, "Warped to Advancement Hunters Overworld spawn.");
                } else {
                    feedback(player, "Start a match first to warp to world spawn.");
                }
                yield true;
            }
            default -> false;
        };
    }

    // --- 10. Manhunt ---

    private static boolean handleManhunt(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        var mh = arcade.getManhuntGame();
        return switch (action) {
            case "join" -> {
                arcade.joinGame(player, "manhunt", server);
                feedback(player, "Warped to Manhunt!");
                yield true;
            }
            case "force_start" -> {
                if (!mh.isParticipant(player.getUUID())) {
                    arcade.joinGame(player, "manhunt", server);
                }
                if (mh.adminForceStart(server)) {
                    feedback(player, "Force-started Manhunt on a fresh random seed!");
                } else {
                    feedback(player, "Manhunt match is already running.");
                }
                yield true;
            }
            case "force_stop" -> {
                mh.adminResetMatch(server);
                feedback(player, "Reset Manhunt back to waiting lobby.");
                yield true;
            }
            case "skip_headstart" -> {
                if (mh.adminSkipHeadStart(server)) {
                    feedback(player, "Released Hunters immediately!");
                } else {
                    feedback(player, "No active Head Start timer right now.");
                }
                yield true;
            }
            case "cycle_role" -> {
                mh.cyclePreferredRole(player, server);
                yield true;
            }
            case "give_compass" -> {
                io.github.landrcy.finlandia.manhunt.ManhuntCompass.ensureHunterHasCompass(player);
                mh.updateHunterCompass(player, server, true);
                feedback(player, "Granted Hunter's Tracking Compass!");
                yield true;
            }
            case "give_speedrun" -> {
                player.getInventory().add(new ItemStack(Items.IRON_PICKAXE));
                player.getInventory().add(new ItemStack(Items.IRON_AXE));
                player.getInventory().add(new ItemStack(Items.SHIELD));
                player.getInventory().add(new ItemStack(Items.WATER_BUCKET));
                player.getInventory().add(new ItemStack(Items.COOKED_BEEF, 32));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted Speedrun Starter Kit!");
                yield true;
            }
            case "give_end_eyes" -> {
                player.getInventory().add(new ItemStack(Items.ENDER_EYE, 12));
                player.getInventory().add(new ItemStack(Items.BLAZE_ROD, 6));
                player.getInventory().add(new ItemStack(Items.OBSIDIAN, 10));
                player.getInventory().add(new ItemStack(Items.FLINT_AND_STEEL));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 12 Eyes of Ender, 6 Blaze Rods, 10 Obsidian & Flint and Steel!");
                yield true;
            }
            case "tp_end" -> {
                if (mh.adminWarpToEnd(player, server)) {
                    feedback(player, "Warped to Manhunt End dimension!");
                } else {
                    feedback(player, "Start a Manhunt match first.");
                }
                yield true;
            }
            case "cycle_headstart" -> {
                mh.cycleHeadStartSeconds(player, server);
                yield true;
            }
            default -> false;
        };
    }

    // --- 11. TNT Fall ---

    private static boolean handleTntFall(
            ServerPlayer player,
            MinecraftServer server,
            FinlandiaArcadeManager arcade,
            String action,
            String arg
    ) {
        var tf = arcade.getTntFallGame();
        return switch (action) {
            case "join" -> {
                arcade.joinGame(player, "tntfall", server);
                feedback(player, "Warped to TNT Fall!");
                yield true;
            }
            case "force_start" -> {
                if (!tf.isParticipant(player.getUUID())) {
                    arcade.joinGame(player, "tntfall", server);
                }
                if (tf.forceStartMatch(server)) {
                    feedback(player, "Force-started TNT Fall on " + tf.getMapSize().getMapName() + "!");
                } else {
                    feedback(player, "TNT Fall match is already running.");
                }
                yield true;
            }
            case "force_stop" -> {
                tf.adminResetMatch(server);
                feedback(player, "Reset TNT Fall back to waiting lobby.");
                yield true;
            }
            case "cycle_map" -> {
                if (tf.isActive()) {
                    feedback(player, "Reset the live match first to switch gravity maps.");
                } else {
                    tf.selectMapSize(tf.getMapSize().next(), player, server);
                }
                yield true;
            }
            case "refill_chests" -> {
                ServerLevel lvl = tf.resolveLevel(server);
                int count = tf.refillAllSurvivingChests(server, lvl);
                feedback(player, "Refilled " + count + " surviving TNT Fall chests!");
                yield true;
            }
            case "trigger_collapse" -> {
                ServerLevel lvl = tf.resolveLevel(server);
                int broken = tf.triggerCollapseWave(server, lvl, 24, true);
                feedback(player, "Triggered Island Collapse wave (" + broken + " supports shattered)!");
                yield true;
            }
            case "give_all_tnts" -> {
                io.github.landrcy.finlandia.tntfall.TntFallItems.giveAllCustomTnts(player);
                feedback(player, "Granted TNT Sword, Explosive Mace, ALL 8 Custom TNTs, Auto-Lit TNT & Leaves!");
                yield true;
            }
            case "give_leaves" -> {
                player.getInventory().add(io.github.landrcy.finlandia.tntfall.TntFallItems.createLeafBridge(Items.OAK_LEAVES, 64));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted 64× Decaying Bridge Leaves (8–10s decay)!");
                yield true;
            }
            case "toggle_tnt_rain" -> {
                boolean enabled = tf.toggleAdminTntRainChaos();
                feedback(player, "TNT Rain Chaos " + (enabled ? "ENABLED!" : "DISABLED."));
                yield true;
            }
            case "give_tnt_bow" -> {
                player.getInventory().add(io.github.landrcy.finlandia.tntfall.TntFallItems.createTntSword());
                player.getInventory().add(io.github.landrcy.finlandia.tntfall.TntFallItems.createExplosiveMace());
                player.getInventory().add(io.github.landrcy.finlandia.tntfall.TntFallItems.createTntBow());
                player.getInventory().add(new ItemStack(Items.ARROW, 32));
                player.containerMenu.broadcastChanges();
                feedback(player, "Granted TNT Sword, Explosive Mace & TNT Bow (+32 Arrows)!");
                yield true;
            }
            default -> false;
        };
    }

    private static int clearEnemiesAround(ServerLevel level, Vec3 center, double radius) {
        AABB box = new AABB(
                center.x - radius, Math.max(level.getMinY(), center.y - 64.0), center.z - radius,
                center.x + radius, Math.min(level.getMaxY(), center.y + 64.0), center.z + radius
        );
        int count = 0;
        for (Entity e : level.getEntities((Entity) null, box, ent ->
                !(ent instanceof Player) && (ent instanceof Enemy || ent.entityTags().contains("enemy")))) {
            e.discard();
            count++;
        }
        return count;
    }
}
