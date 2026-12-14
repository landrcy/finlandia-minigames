package io.github.landrcy.finlandia.kitevolution;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Kit Evolution FFA</b> — Stone Baseplate FFA where everyone starts with
 * <b>Full Leather Armor + Stone Sword + Stone Axe</b>, and every time someone wins a round,
 * the winner enters <b>Creative Kit-Editor mode</b> and can add <b>ANYTHING</b> to the shared kit:
 * any item, weapon, armor, block, potion, enchantment ({@code /enchant}), or custom durability
 * ({@code /durability} / {@code /durablity}) — and everyone gets the newly evolved kit next round!
 */
public final class KitEvolutionGame implements FinlandiaGame {

    public static final String ITEM_START_ROUND = "ke_start_round";
    public static final String ITEM_RESET_KIT = "ke_reset_kit";

    public enum State {
        LOBBY,
        COUNTDOWN,
        FIGHTING,
        ROUND_PAUSE,
        KIT_EDITING
    }

    private static final int COUNTDOWN_TICKS = 3 * 20;
    public static final int ROUND_PAUSE_TICKS = 50; // 2.5s celebration before Creative Kit Editing!

    private static final Set<Item> BLOCKED_ADMIN_ITEMS = Set.of(
            Items.COMMAND_BLOCK,
            Items.CHAIN_COMMAND_BLOCK,
            Items.REPEATING_COMMAND_BLOCK,
            Items.COMMAND_BLOCK_MINECART,
            Items.STRUCTURE_BLOCK,
            Items.STRUCTURE_VOID,
            Items.JIGSAW,
            Items.DEBUG_STICK,
            Items.BARRIER,
            Items.LIGHT,
            Items.BEDROCK
    );

    private final PlayerStateStore sharedStates;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> aliveFighters = new LinkedHashSet<>();
    private final Map<UUID, Integer> roundWins = new LinkedHashMap<>();
    private final Map<UUID, String> knownNames = new HashMap<>();

    /**
     * The shared 41-slot evolving kit:
     * {@code 0..35} main inventory + hotbar, {@code 36} boots, {@code 37} leggings,
     * {@code 38} chestplate, {@code 39} helmet, {@code 40} offhand.
     */
    private final ItemStack[] sharedKit = new ItemStack[41];
    private boolean kitInitialized = false;
    private int evolutionCount = 0;
    private String lastEvolutionSummary = "Base Kit (Leather + Stone Sword & Axe)";

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("⚔ KIT EVOLUTION FFA • Stone Baseplate ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private State state = State.LOBBY;
    private boolean arenaBuilt = false;
    private int currentRound = 1;
    private int phaseTicksRemaining = 0;
    private UUID currentEditorId = null;
    private String currentEditorName = "";
    private long tickCount = 0L;

    public KitEvolutionGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    private void ensureKitInitialized() {
        if (!kitInitialized) {
            resetKitToBase();
        }
    }

    @Override
    public String id() {
        return "kitevolution";
    }

    @Override
    public String displayName() {
        return "Kit Evolution FFA";
    }

    @Override
    public String shortDescription() {
        return "Stone Baseplate FFA — winner adds ANYTHING to everyone's kit!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "Open 49×49 Stone Baseplate FFA (100% Vanilla PvP!)",
                "Starts with Full Leather + Stone Sword + Stone Axe",
                "Winner gets Creative + /enchant + /durability to evolve the kit!",
                "Every round everyone fights with the newly evolved shared kit!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.STONE_SWORD;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public String getStatusBadge() {
        return switch (state) {
            case LOBBY -> "LOBBY (" + participants.size() + "P)";
            case COUNTDOWN -> "STARTING";
            case FIGHTING -> "FIGHTING (" + aliveFighters.size() + " ALIVE)";
            case ROUND_PAUSE -> "ROUND WON";
            case KIT_EDITING -> "KIT EDITING";
        };
    }

    @Override
    public boolean isParticipant(UUID uuid) {
        return participants.contains(uuid);
    }

    @Override
    public boolean isActive() {
        return state != State.LOBBY;
    }

    public State getState() {
        return state;
    }

    public int getEvolutionCount() {
        return evolutionCount;
    }

    public UUID getCurrentEditorId() {
        return currentEditorId;
    }

    public ItemStack[] getSharedKitCopy() {
        ensureKitInitialized();
        ItemStack[] copy = new ItemStack[41];
        for (int i = 0; i < 41; i++) {
            copy[i] = sharedKit[i] == null ? ItemStack.EMPTY : sharedKit[i].copy();
        }
        return copy;
    }

    /**
     * Resets the shared kit back to the exact default:
     * Full Leather Armor + Stone Sword + Stone Axe!
     */
    public void resetKitToBase() {
        Arrays.fill(sharedKit, ItemStack.EMPTY);
        sharedKit[0] = new ItemStack(Items.STONE_SWORD, 1);
        sharedKit[1] = new ItemStack(Items.STONE_AXE, 1);
        sharedKit[36] = new ItemStack(Items.LEATHER_BOOTS, 1);
        sharedKit[37] = new ItemStack(Items.LEATHER_LEGGINGS, 1);
        sharedKit[38] = new ItemStack(Items.LEATHER_CHESTPLATE, 1);
        sharedKit[39] = new ItemStack(Items.LEATHER_HELMET, 1);
        sharedKit[40] = ItemStack.EMPTY;
        kitInitialized = true;
        evolutionCount = 0;
        lastEvolutionSummary = "Base Kit (Leather + Stone Sword & Axe)";
    }

    // --- Join / Leave ---

    private ServerLevel resolveLevel(MinecraftServer server) {
        return FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.KIT_EVOLUTION_DIMENSION);
    }

    private void ensureArenaBuilt(ServerLevel level) {
        if (!arenaBuilt) {
            KitEvolutionArenaBuilder.buildFullArena(level);
            arenaBuilt = true;
        }
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        if (player == null || server == null) return false;
        ServerLevel level = resolveLevel(server);
        ensureArenaBuilt(level);

        boolean firstJoin = participants.add(player.getUUID());
        knownNames.put(player.getUUID(), player.getGameProfile().name());
        roundWins.putIfAbsent(player.getUUID(), 0);
        if (firstJoin) {
            sharedStates.captureIfAbsent(player);
        }
        bossBar.addPlayer(player);

        if (state == State.FIGHTING) {
            enterArenaSpectator(player, level);
        } else {
            sendToLobbyDeck(player, level);
        }

        player.sendSystemMessage(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.literal("⚔ KIT EVOLUTION FFA ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("• Baseplate FFA starting with Full Leather + Stone Sword & Axe.").withStyle(ChatFormatting.YELLOW));
        player.sendSystemMessage(Component.literal("• Win a round -> Creative Mode + /enchant + /durability to add ANYTHING to the kit!").withStyle(ChatFormatting.AQUA));
        player.sendSystemMessage(Component.literal("• Current Kit: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(lastEvolutionSummary).withStyle(ChatFormatting.WHITE)));
        player.sendSystemMessage(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD));

        SoundHelper.play(player, SoundEvents.PLAYER_LEVELUP, 0.7f, 1.25f);
        updateBossBar();
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
        return true;
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        if (player != null) {
            showKitSummaryCommand(player);
        }
    }

    @Override
    public void leave(ServerPlayer player, MinecraftServer server, boolean silent) {
        if (player == null) return;
        UUID id = player.getUUID();
        if (!participants.remove(id)) return;

        bossBar.removePlayer(player);
        boolean wasAlive = aliveFighters.remove(id);
        boolean wasEditor = id.equals(currentEditorId);

        PlayerStateStore.resetPlayerAttributes(player);
        if (!silent) {
            sharedStates.restore(player, server);
            player.sendSystemMessage(Component.literal("Left Kit Evolution FFA.").withStyle(ChatFormatting.YELLOW));
        }

        if (participants.isEmpty()) {
            resetMatchToLobby(server);
            return;
        }

        if (state == State.FIGHTING && wasAlive) {
            checkForRoundWinner(server);
        } else if (state == State.KIT_EDITING && wasEditor) {
            currentEditorId = null;
            currentEditorName = "";
            broadcast(server, Component.literal("⚠ Kit editor left — starting next round with current kit!").withStyle(ChatFormatting.YELLOW));
            startNextRoundCountdown(server);
        } else {
            updateBossBar();
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    private void sendToLobbyDeck(ServerPlayer player, ServerLevel level) {
        sharedStates.prepareClean(player, GameType.ADVENTURE);
        player.getInventory().setItem(0, HubItems.tagged(
                Items.NETHER_STAR,
                ITEM_START_ROUND,
                Component.literal("★ Start FFA Round").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GREEN).withBold(true)),
                List.of(
                        Component.literal("Right-click to start fighting on the Stone Baseplate!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                        Component.literal("Works with 2+ players (or 1 player for Solo Practice).").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.DARK_GRAY))
                )
        ));
        player.getInventory().setItem(4, HubItems.tagged(
                Items.STONE_SWORD,
                ITEM_RESET_KIT,
                Component.literal("↺ Reset Kit to Default").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)),
                List.of(Component.literal("Resets shared kit back to Leather + Stone Sword & Axe.").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))
        ));
        player.getInventory().setItem(8, HubItems.createGameMenuStar());
        player.containerMenu.broadcastChanges();
        teleport(player, level, KitEvolutionArenaBuilder.getLobbySpawn(), 0.0f, 35.0f);
    }

    private void enterArenaSpectator(ServerPlayer player, ServerLevel level) {
        sharedStates.prepareClean(player, GameType.SPECTATOR);
        teleport(player, level, new Vec3(0.5, KitEvolutionArenaBuilder.BASE_Y + 14.0, 0.5), 0.0f, 30.0f);
        SoundHelper.sendActionBar(player,
                Component.literal("👁 SPECTATING — Free-fly spectator mode (no collision)").withStyle(ChatFormatting.AQUA));
    }

    // --- Lobby Controls & Round Lifecycle ---

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        if (!participants.contains(player.getUUID())) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        String tag = HubItems.getItemId(stack);
        if (tag == null) {
            return InteractionResult.PASS;
        }
        MinecraftServer server = player.level().getServer();
        if (ITEM_START_ROUND.equals(tag)) {
            if (state == State.LOBBY) {
                startNextRoundCountdown(server);
            } else {
                player.sendSystemMessage(Component.literal("A round is already in progress!").withStyle(ChatFormatting.YELLOW));
            }
            return InteractionResult.SUCCESS;
        }
        if (ITEM_RESET_KIT.equals(tag)) {
            resetKitCommand(player, server);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    public boolean startFromLobby(ServerPlayer requester, MinecraftServer server) {
        if (server == null || participants.isEmpty()) return false;
        if (state != State.LOBBY) {
            if (requester != null) {
                requester.sendSystemMessage(Component.literal("A round is already running!").withStyle(ChatFormatting.YELLOW));
            }
            return false;
        }
        startNextRoundCountdown(server);
        return true;
    }

    public void resetKitCommand(ServerPlayer requester, MinecraftServer server) {
        resetKitToBase();
        broadcast(server, Component.literal("↺ ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal((requester != null ? requester.getGameProfile().name() : "Host") + " reset the Shared Kit back to ")
                        .withStyle(ChatFormatting.GRAY))
                .append(Component.literal("Full Leather + Stone Sword & Axe!").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
        if (state == State.KIT_EDITING && currentEditorId != null) {
            ServerPlayer editor = server.getPlayerList().getPlayer(currentEditorId);
            if (editor != null) {
                applySharedKitToPlayer(editor);
            }
        }
        updateBossBar();
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    public void startNextRoundCountdown(MinecraftServer server) {
        List<ServerPlayer> online = getOnlineParticipants(server);
        if (online.isEmpty()) {
            resetMatchToLobby(server);
            return;
        }
        ServerLevel level = resolveLevel(server);
        ensureArenaBuilt(level);
        KitEvolutionArenaBuilder.clearArenaEntities(level);
        KitEvolutionArenaBuilder.rebuildBaseplate(level);

        state = State.COUNTDOWN;
        phaseTicksRemaining = COUNTDOWN_TICKS;
        currentEditorId = null;
        currentEditorName = "";
        aliveFighters.clear();

        for (int i = 0; i < online.size(); i++) {
            ServerPlayer sp = online.get(i);
            aliveFighters.add(sp.getUUID());
            knownNames.put(sp.getUUID(), sp.getGameProfile().name());
            sharedStates.prepareClean(sp, GameType.SURVIVAL);
            applySharedKitToPlayer(sp);
            Vec3 spawn = KitEvolutionArenaBuilder.getRingSpawn(i, online.size());
            float yaw = KitEvolutionArenaBuilder.getYawFacingCenter(spawn);
            teleport(sp, level, spawn, yaw, 0.0f);
        }

        broadcastTitle(server, "ROUND " + currentRound, "Evolution #" + evolutionCount + " • Get Ready!");
        playToAll(server, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, 1.0f);
        updateBossBar();
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    public void applySharedKitToPlayer(ServerPlayer player) {
        ensureKitInitialized();
        player.getInventory().clearContent();
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, sharedKit[i] == null ? ItemStack.EMPTY : sharedKit[i].copy());
        }
        player.setItemSlot(EquipmentSlot.FEET, sharedKit[36] == null ? ItemStack.EMPTY : sharedKit[36].copy());
        player.setItemSlot(EquipmentSlot.LEGS, sharedKit[37] == null ? ItemStack.EMPTY : sharedKit[37].copy());
        player.setItemSlot(EquipmentSlot.CHEST, sharedKit[38] == null ? ItemStack.EMPTY : sharedKit[38].copy());
        player.setItemSlot(EquipmentSlot.HEAD, sharedKit[39] == null ? ItemStack.EMPTY : sharedKit[39].copy());
        player.setItemSlot(EquipmentSlot.OFFHAND, sharedKit[40] == null ? ItemStack.EMPTY : sharedKit[40].copy());
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(5.0f);
        player.containerMenu.broadcastChanges();
    }

    // --- Combat & Elimination (100% Pure Vanilla PvP!) ---

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state != State.FIGHTING) {
            return false;
        }
        return aliveFighters.contains(victim.getUUID());
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        if (state != State.FIGHTING || !aliveFighters.contains(victim.getUUID())) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }
        MinecraftServer server = victim.level().getServer();
        String killerName = (source != null && source.getEntity() instanceof ServerPlayer killer && !killer.getUUID().equals(victim.getUUID()))
                ? killer.getGameProfile().name()
                : null;
        eliminateFighter(victim, killerName, server);
        return false; // Never show vanilla death screen!
    }

    private void eliminateFighter(ServerPlayer victim, String killerName, MinecraftServer server) {
        ServerLevel level = resolveLevel(server);
        aliveFighters.remove(victim.getUUID());
        victim.setHealth(victim.getMaxHealth());
        victim.clearFire();
        enterArenaSpectator(victim, level);
        SoundHelper.play(victim, SoundEvents.PLAYER_HURT, 0.8f, 0.8f);

        String vName = victim.getGameProfile().name();
        if (killerName != null) {
            broadcast(server, Component.literal("☠ ").withStyle(ChatFormatting.RED)
                    .append(Component.literal(vName).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" was eliminated by ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(killerName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal("! (" + aliveFighters.size() + " left)").withStyle(ChatFormatting.DARK_GRAY)));
        } else {
            broadcast(server, Component.literal("☠ ").withStyle(ChatFormatting.RED)
                    .append(Component.literal(vName).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" fell off the baseplate! (" + aliveFighters.size() + " left)").withStyle(ChatFormatting.GRAY)));
        }
        checkForRoundWinner(server);
    }

    private void checkForRoundWinner(MinecraftServer server) {
        if (state != State.FIGHTING) return;
        if (aliveFighters.size() == 1) {
            UUID winnerId = aliveFighters.iterator().next();
            declareRoundWinner(winnerId, server);
        } else if (aliveFighters.isEmpty()) {
            // Everyone died simultaneously -> tie! Restart next round cleanly
            broadcast(server, Component.literal("⚔ Draw! Everyone was eliminated — restarting round!").withStyle(ChatFormatting.YELLOW));
            startNextRoundCountdown(server);
        } else {
            updateBossBar();
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    /**
     * Awards the round win to {@code winnerId} and enters the 2.5s celebration before Creative Kit Editing!
     * Also callable directly in Solo Practice ({@code /evolve edit}) and live server audits.
     */
    public boolean declareRoundWinner(UUID winnerId, MinecraftServer server) {
        if (winnerId == null || server == null || !participants.contains(winnerId)) return false;
        ServerPlayer winner = server.getPlayerList().getPlayer(winnerId);
        if (winner == null) return false;

        ServerLevel level = resolveLevel(server);
        roundWins.merge(winnerId, 1, Integer::sum);
        currentEditorId = winnerId;
        currentEditorName = winner.getGameProfile().name();
        state = State.ROUND_PAUSE;
        phaseTicksRemaining = ROUND_PAUSE_TICKS;

        level.sendParticles(ParticleTypes.FIREWORK, winner.getX(), winner.getY() + 1.2, winner.getZ(), 28, 0.7, 0.5, 0.7, 0.14);
        playToAll(server, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.15f);
        broadcastTitle(server, "★ " + currentEditorName + " WINS! ★", "Winner gets to ADD ANYTHING to the kit!");
        broadcast(server, Component.literal("★ ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(currentEditorName).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" won Round " + currentRound + " (" + roundWins.getOrDefault(winnerId, 1) + " wins)! ")
                        .withStyle(ChatFormatting.GREEN))
                .append(Component.literal("Entering Creative Kit Editor in 2.5s...").withStyle(ChatFormatting.YELLOW)));

        updateBossBar();
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
        return true;
    }

    private void beginWinnerKitEditing(MinecraftServer server) {
        ServerPlayer editor = currentEditorId != null ? server.getPlayerList().getPlayer(currentEditorId) : null;
        if (editor == null || editor.hasDisconnected() || !participants.contains(currentEditorId)) {
            startNextRoundCountdown(server);
            return;
        }

        ServerLevel level = resolveLevel(server);
        KitEvolutionArenaBuilder.clearArenaEntities(level);
        KitEvolutionArenaBuilder.rebuildBaseplate(level);

        state = State.KIT_EDITING;
        phaseTicksRemaining = 0;

        // Move spectators to glass deck; give Winner CREATIVE MODE + exact current Shared Kit!
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            if (sp.getUUID().equals(currentEditorId)) {
                sharedStates.prepareClean(sp, GameType.CREATIVE);
                applySharedKitToPlayer(sp);
                teleport(sp, level, KitEvolutionArenaBuilder.getEditorSpawn(), 0.0f, 0.0f);
            } else {
                sendToLobbyDeck(sp, level);
                sp.sendSystemMessage(Component.literal("✦ " + currentEditorName + " is editing the Shared Kit in Creative Mode! Watch from above!")
                        .withStyle(ChatFormatting.AQUA));
            }
        }

        SoundHelper.play(editor, SoundEvents.ENCHANTMENT_TABLE_USE, 0.9f, 1.15f);
        SoundHelper.sendTitle(
                editor,
                Component.literal("✦ EDIT THE KIT! ✦").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("Add ANYTHING • /enchant • /durability • /done").withStyle(ChatFormatting.AQUA),
                5, 65, 10
        );

        editor.sendSystemMessage(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD));
        editor.sendSystemMessage(Component.literal("✦ YOU WON! ADD ANYTHING TO EVERYONE'S KIT! ✦").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        editor.sendSystemMessage(Component.literal("  1. Press ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("E").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                .append(Component.literal(" (Creative Menu) to add/swap ANY item, weapon, armor, block, or potion!").withStyle(ChatFormatting.GRAY)));
        editor.sendSystemMessage(Component.literal("  2. Use ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("/enchant <enchant> [level]").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                .append(Component.literal(" to enchant your held item (levels 1–10)!").withStyle(ChatFormatting.GRAY)));
        editor.sendSystemMessage(Component.literal("  3. Use ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("/durability <uses>").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" (or ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("/durablity <uses>").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(", ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("unbreakable").withStyle(ChatFormatting.GREEN))
                .append(Component.literal(", ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("reset").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(") to change held item durability!").withStyle(ChatFormatting.GRAY)));

        Component doneBtn = Component.literal("  [✔ SAVE KIT & START NEXT ROUND]")
                .withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true)
                        .withClickEvent(new ClickEvent.RunCommand("/done"))
                        .withHoverEvent(new HoverEvent.ShowText(
                                Component.literal("Click (or type /done) to save your inventory as everyone's new kit!")
                                        .withStyle(ChatFormatting.YELLOW))));
        editor.sendSystemMessage(doneBtn);
        editor.sendSystemMessage(Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD));

        updateBossBar();
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    /**
     * Saves the round winner's current 41-slot inventory as the new Shared Kit for everyone,
     * announces what changed, and starts the next FFA round!
     */
    public boolean finishKitEditing(ServerPlayer player, MinecraftServer server) {
        if (player == null || server == null) return false;
        if (state != State.KIT_EDITING || !player.getUUID().equals(currentEditorId)) {
            player.sendSystemMessage(Component.literal("Only the round winner during Kit Editing can run /done!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        ItemStack[] oldKit = getSharedKitCopy();
        ItemStack[] newKit = new ItemStack[41];
        int stripped = 0;

        for (int i = 0; i < 36; i++) {
            ItemStack raw = player.getInventory().getItem(i);
            if (!raw.isEmpty() && BLOCKED_ADMIN_ITEMS.contains(raw.getItem())) {
                newKit[i] = ItemStack.EMPTY;
                stripped++;
            } else {
                newKit[i] = raw.isEmpty() ? ItemStack.EMPTY : raw.copy();
            }
        }
        EquipmentSlot[] eq = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.OFFHAND};
        for (int k = 0; k < eq.length; k++) {
            ItemStack raw = player.getItemBySlot(eq[k]);
            if (!raw.isEmpty() && BLOCKED_ADMIN_ITEMS.contains(raw.getItem())) {
                newKit[36 + k] = ItemStack.EMPTY;
                stripped++;
            } else {
                newKit[36 + k] = raw.isEmpty() ? ItemStack.EMPTY : raw.copy();
            }
        }

        System.arraycopy(newKit, 0, sharedKit, 0, 41);
        evolutionCount++;

        String diff = summarizeKitChanges(oldKit, newKit);
        lastEvolutionSummary = diff;

        if (stripped > 0) {
            player.sendSystemMessage(Component.literal("Removed " + stripped + " server-admin block(s) from the kit.")
                    .withStyle(ChatFormatting.RED));
        }

        broadcast(server, Component.literal("✦ ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(player.getGameProfile().name()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" evolved the Shared Kit (Evolution #" + evolutionCount + ")! ").withStyle(ChatFormatting.GREEN))
                .append(Component.literal(diff).withStyle(ChatFormatting.WHITE)));

        currentRound++;
        startNextRoundCountdown(server);
        return true;
    }

    // --- /enchant & /durability (/durablity) Helpers ---

    /**
     * Predicate used by {@link io.github.landrcy.finlandia.mixin.EnchantCommandMixin} so the round winner
     * can run {@code /enchant <enchantment> [level]} without needing OP!
     */
    public static boolean canUseKitEvolutionEnchant(CommandSourceStack src) {
        if (src == null || !(src.getEntity() instanceof ServerPlayer sp)) return false;
        var arcade = FinlandiaMod.getArcadeManager();
        if (arcade == null) return false;
        KitEvolutionGame ke = arcade.getKitEvolutionGame();
        return ke != null && ke.isActiveEditor(sp.getUUID());
    }

    public boolean isActiveEditor(UUID playerId) {
        return state == State.KIT_EDITING && playerId != null && playerId.equals(currentEditorId);
    }

    public boolean enchantHeldItem(ServerPlayer player, Holder<Enchantment> enchantment, int level) {
        if (!isActiveEditor(player.getUUID())) {
            player.sendSystemMessage(Component.literal("You can only use /enchant during Kit Evolution editing!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold an item in your main hand to enchant it!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        int clamped = Math.max(0, Math.min(10, level));
        ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(held.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        mut.set(enchantment, clamped);
        held.set(DataComponents.ENCHANTMENTS, mut.toImmutable());
        player.containerMenu.broadcastChanges();

        String enchName = enchantment.unwrapKey().map(k -> k.identifier().getPath()).orElse("enchantment");
        if (clamped == 0) {
            player.sendSystemMessage(Component.literal("Removed " + enchName + " from " + held.getHoverName().getString() + ".")
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            player.sendSystemMessage(Component.literal("✦ Enchanted ").withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(held.getHoverName().copy().withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                    .append(Component.literal(" with " + enchName + " " + clamped + "!").withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
        SoundHelper.play(player, SoundEvents.ENCHANTMENT_TABLE_USE, 0.8f, 1.3f);
        return true;
    }

    /**
     * Changes the durability of the player's held item via {@code /durability} or {@code /durablity}.
     * Allowed for the active Kit Evolution editor, FFA Kit Lobby players, and OP players!
     */
    public static boolean setHeldDurability(ServerPlayer player, int remaining, int maxDurability) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold an item in your main hand to change its durability!")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        int clampedMax = Math.max(1, Math.min(100_000, maxDurability));
        int clampedRem = Math.max(1, Math.min(clampedMax, remaining));
        int damage = clampedMax - clampedRem;

        held.remove(DataComponents.UNBREAKABLE);
        held.set(DataComponents.MAX_STACK_SIZE, 1);
        held.set(DataComponents.MAX_DAMAGE, clampedMax);
        held.set(DataComponents.DAMAGE, damage);
        if (held.getCount() > 1) {
            held.setCount(1);
        }
        player.containerMenu.broadcastChanges();

        player.sendSystemMessage(Component.literal("✦ Set ").withStyle(ChatFormatting.AQUA)
                .append(held.getHoverName().copy().withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                .append(Component.literal(" durability to " + clampedRem + " / " + clampedMax + " uses!")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)));
        SoundHelper.play(player, SoundEvents.ANVIL_USE, 0.7f, 1.3f);
        return true;
    }

    public static boolean setHeldUnbreakable(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold an item in your main hand first!").withStyle(ChatFormatting.RED));
            return false;
        }
        held.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        held.set(DataComponents.DAMAGE, 0);
        player.containerMenu.broadcastChanges();
        player.sendSystemMessage(Component.literal("✦ Made ").withStyle(ChatFormatting.GREEN)
                .append(held.getHoverName().copy().withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                .append(Component.literal(" Unbreakable!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)));
        SoundHelper.play(player, SoundEvents.ANVIL_USE, 0.7f, 1.45f);
        return true;
    }

    public static boolean resetHeldDurability(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            player.sendSystemMessage(Component.literal("Hold an item in your main hand first!").withStyle(ChatFormatting.RED));
            return false;
        }
        held.remove(DataComponents.UNBREAKABLE);
        held.remove(DataComponents.MAX_DAMAGE);
        held.remove(DataComponents.MAX_STACK_SIZE);
        held.set(DataComponents.DAMAGE, 0);
        player.containerMenu.broadcastChanges();
        player.sendSystemMessage(Component.literal("↺ Reset durability of ").withStyle(ChatFormatting.YELLOW)
                .append(held.getHoverName().copy().withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                .append(Component.literal(" to vanilla default!").withStyle(ChatFormatting.YELLOW)));
        SoundHelper.play(player, SoundEvents.ANVIL_USE, 0.7f, 1.0f);
        return true;
    }

    public void showKitSummaryCommand(ServerPlayer viewer) {
        ensureKitInitialized();
        viewer.sendSystemMessage(Component.literal("━━━━ ⚔ KIT EVOLUTION SHARED KIT (#" + evolutionCount + ") ⚔ ━━━━")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        int shown = 0;
        for (int i = 0; i < 41; i++) {
            ItemStack st = sharedKit[i];
            if (st == null || st.isEmpty()) continue;
            shown++;
            viewer.sendSystemMessage(Component.literal("  • " + formatStackShort(st)).withStyle(ChatFormatting.WHITE));
        }
        if (shown == 0) {
            viewer.sendSystemMessage(Component.literal("  (Empty kit!)").withStyle(ChatFormatting.GRAY));
        }
    }

    // --- Tick Loop ---

    @Override
    public void tick(MinecraftServer server) {
        if (participants.isEmpty()) return;
        tickCount++;
        ServerLevel level = resolveLevel(server);
        if (!arenaBuilt) return;

        switch (state) {
            case LOBBY -> {
                for (ServerPlayer sp : getOnlineParticipants(server)) {
                    if (sp.getFoodData().getFoodLevel() < 20) sp.getFoodData().setFoodLevel(20);
                    if (sp.getY() < KitEvolutionArenaBuilder.LOBBY_Y - 4) {
                        teleport(sp, level, KitEvolutionArenaBuilder.getLobbySpawn(), 0.0f, 35.0f);
                    }
                }
            }
            case COUNTDOWN -> {
                List<ServerPlayer> online = getOnlineParticipants(server);
                for (int i = 0; i < online.size(); i++) {
                    ServerPlayer sp = online.get(i);
                    Vec3 anchor = KitEvolutionArenaBuilder.getRingSpawn(i, online.size());
                    if (sp.position().distanceToSqr(anchor) > 1.5) {
                        teleport(sp, level, anchor, KitEvolutionArenaBuilder.getYawFacingCenter(anchor), 0.0f);
                    }
                }
                phaseTicksRemaining--;
                if (phaseTicksRemaining == 40) {
                    broadcastTitle(server, "2", "Round " + currentRound + " • Evolution #" + evolutionCount);
                    playToAll(server, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, 1.0f);
                } else if (phaseTicksRemaining == 20) {
                    broadcastTitle(server, "1", "Round " + currentRound + " • Evolution #" + evolutionCount);
                    playToAll(server, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, 1.25f);
                } else if (phaseTicksRemaining <= 0) {
                    state = State.FIGHTING;
                    broadcastTitle(server, "⚔ FIGHT! ⚔", "Last player standing evolves the kit!");
                    playToAll(server, SoundEvents.ENDER_DRAGON_GROWL, 0.45f, 1.45f);
                    updateBossBar();
                    FinlandiaMod.getArcadeManager().syncHudToAll(server);
                }
            }
            case FIGHTING -> {
                for (ServerPlayer sp : getOnlineParticipants(server)) {
                    if (aliveFighters.contains(sp.getUUID())) {
                        if (sp.getY() < KitEvolutionArenaBuilder.VOID_DEATH_Y) {
                            eliminateFighter(sp, null, server);
                            if (state != State.FIGHTING) return;
                        }
                    } else {
                        if (sp.gameMode() != GameType.SPECTATOR) {
                            sp.setGameMode(GameType.SPECTATOR);
                        }
                        if (Math.abs(sp.getX()) > 52.0 || Math.abs(sp.getZ()) > 52.0
                                || sp.getY() < KitEvolutionArenaBuilder.VOID_DEATH_Y + 6.0
                                || sp.getY() > KitEvolutionArenaBuilder.LOBBY_Y + io.github.landrcy.finlandia.hub.SkyParkourLobbyBuilder.HEIGHT + 6.0) {
                            teleport(sp, level, new Vec3(0.5, KitEvolutionArenaBuilder.BASE_Y + 14.0, 0.5), sp.getYRot(), 30.0f);
                        }
                    }
                }
            }
            case ROUND_PAUSE -> {
                phaseTicksRemaining--;
                if (phaseTicksRemaining <= 0) {
                    beginWinnerKitEditing(server);
                }
            }
            case KIT_EDITING -> {
                for (ServerPlayer sp : getOnlineParticipants(server)) {
                    if (sp.getUUID().equals(currentEditorId)) {
                        if (sp.getY() < KitEvolutionArenaBuilder.VOID_DEATH_Y) {
                            teleport(sp, level, KitEvolutionArenaBuilder.getEditorSpawn(), 0.0f, 0.0f);
                        }
                    } else if (sp.getY() < KitEvolutionArenaBuilder.LOBBY_Y - 4) {
                        teleport(sp, level, KitEvolutionArenaBuilder.getLobbySpawn(), 0.0f, 35.0f);
                    }
                }
            }
        }

        if (tickCount % 20 == 0) {
            updateBossBar();
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    private void resetMatchToLobby(MinecraftServer server) {
        state = State.LOBBY;
        aliveFighters.clear();
        currentEditorId = null;
        currentEditorName = "";
        phaseTicksRemaining = 0;
        currentRound = 1;
        ServerLevel level = resolveLevel(server);
        if (arenaBuilt) {
            KitEvolutionArenaBuilder.clearArenaEntities(level);
            KitEvolutionArenaBuilder.rebuildBaseplate(level);
        }
        updateBossBar();
    }

    @Override
    public void forceStop(MinecraftServer server) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            bossBar.removePlayer(sp);
            PlayerStateStore.resetPlayerAttributes(sp);
            sharedStates.restore(sp, server);
        }
        participants.clear();
        aliveFighters.clear();
        roundWins.clear();
        resetKitToBase();
        state = State.LOBBY;
        currentEditorId = null;
        currentEditorName = "";
        currentRound = 1;
        phaseTicksRemaining = 0;
    }

    // --- HUD & BossBar ---

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        List<String> lines = new ArrayList<>();
        lines.add("§6Round: §f#" + currentRound + " §7• §dEvo: §f#" + evolutionCount);
        if (state == State.FIGHTING) {
            lines.add("§aAlive: §f" + aliveFighters.size() + " / " + participants.size());
        } else if (state == State.KIT_EDITING) {
            lines.add("§eEditor: §b" + currentEditorName);
            lines.add("§7/enchant • /durability • /done");
        } else {
            lines.add("§7Players: §e" + participants.size() + " §7• §6★ Star to Start");
        }

        // Top 2 win leaders
        List<Map.Entry<UUID, Integer>> leaders = roundWins.entrySet().stream()
                .filter(e -> participants.contains(e.getKey()) && e.getValue() > 0)
                .sorted(Map.Entry.<UUID, Integer>comparingByValue(Comparator.reverseOrder()))
                .limit(2)
                .toList();
        for (var e : leaders) {
            String nm = knownNames.getOrDefault(e.getKey(), "Player");
            lines.add("§6★ " + nm + ": §f" + e.getValue() + " wins");
        }
        lines.add("§7/evolve kit to inspect kit");

        return ServerHudSyncPayload.minigame(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "KIT EVOLUTION FFA",
                getStatusBadge(),
                lines
        );
    }

    private void updateBossBar() {
        switch (state) {
            case LOBBY -> {
                bossBar.setName(Component.literal("⚔ KIT EVOLUTION FFA • Stone Baseplate • Evolution #" + evolutionCount + " ⚔")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.YELLOW);
                bossBar.setProgress(1.0f);
            }
            case COUNTDOWN -> {
                int sec = Math.max(1, (int) Math.ceil(phaseTicksRemaining / 20.0));
                bossBar.setName(Component.literal("⚔ ROUND " + currentRound + " STARTING IN " + sec + "s • Evo #" + evolutionCount + " ⚔")
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.GREEN);
                bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, phaseTicksRemaining / (float) COUNTDOWN_TICKS)));
            }
            case FIGHTING -> {
                bossBar.setName(Component.literal("⚔ KIT EVOLUTION FFA • Round " + currentRound + " • " + aliveFighters.size() + " Alive ⚔")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.RED);
                bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, aliveFighters.size() / (float) Math.max(1, participants.size()))));
            }
            case ROUND_PAUSE -> {
                bossBar.setName(Component.literal("★ " + currentEditorName + " WON ROUND " + currentRound + "! Opening Kit Editor... ★")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.YELLOW);
                bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, phaseTicksRemaining / (float) ROUND_PAUSE_TICKS)));
            }
            case KIT_EDITING -> {
                bossBar.setName(Component.literal("✦ " + currentEditorName + " IS EVOLVING THE KIT! (/enchant • /durability • /done) ✦")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                bossBar.setColor(BossEvent.BossBarColor.PURPLE);
                bossBar.setProgress(1.0f);
            }
        }
    }

    // --- Utilities ---

    private static String summarizeKitChanges(ItemStack[] before, ItemStack[] after) {
        List<String> changes = new ArrayList<>();
        for (int i = 0; i < 41; i++) {
            ItemStack a = before[i] == null ? ItemStack.EMPTY : before[i];
            ItemStack b = after[i] == null ? ItemStack.EMPTY : after[i];
            if (ItemStack.matches(a, b)) continue;
            if (a.isEmpty() && !b.isEmpty()) {
                changes.add("+" + formatStackShort(b));
            } else if (!a.isEmpty() && b.isEmpty()) {
                changes.add("-" + a.getHoverName().getString());
            } else {
                changes.add("✦" + formatStackShort(b));
            }
            if (changes.size() >= 4) break;
        }
        if (changes.isEmpty()) {
            return "Kept same kit";
        }
        return String.join(", ", changes);
    }

    private static String formatStackShort(ItemStack st) {
        StringBuilder sb = new StringBuilder();
        if (st.getCount() > 1) {
            sb.append(st.getCount()).append("× ");
        }
        sb.append(st.getHoverName().getString());
        int enchCount = st.getEnchantments().size();
        if (enchCount > 0) {
            sb.append(" (").append(enchCount).append(" ench)");
        }
        if (st.has(DataComponents.UNBREAKABLE)) {
            sb.append(" [Unbreakable]");
        } else if (st.has(DataComponents.MAX_DAMAGE)) {
            int max = st.getMaxDamage();
            int rem = Math.max(1, max - st.getDamageValue());
            sb.append(" [").append(rem).append("/").append(max).append(" dur]");
        }
        return sb.toString();
    }

    private List<ServerPlayer> getOnlineParticipants(MinecraftServer server) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp != null && !sp.hasDisconnected()) {
                out.add(sp);
            }
        }
        return out;
    }

    private static void teleport(ServerPlayer player, ServerLevel level, Vec3 pos, float yaw, float pitch) {
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0;
        player.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), yaw, pitch, true);
    }

    private void broadcast(MinecraftServer server, Component msg) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sp.sendSystemMessage(msg);
        }
    }

    private void broadcastTitle(MinecraftServer server, String title, String subtitle) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            SoundHelper.sendTitle(
                    sp,
                    Component.literal(title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal(subtitle).withStyle(ChatFormatting.AQUA),
                    3, 35, 8
            );
        }
    }

    private void playToAll(MinecraftServer server, net.minecraft.sounds.SoundEvent sound, float vol, float pitch) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            SoundHelper.play(sp, sound, vol, pitch);
        }
    }
}
