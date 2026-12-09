package io.github.landrcy.finlandia.rounds;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.network.RoundsCardOfferPayload;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * <b>ROUNDS</b> — Roguelike 1v1 Duel Minigame in {@code finlandia:rounds}.
 * <ul>
 *   <li>Default First to <b>5 Rounds</b>, each round requiring <b>2 Points</b> to win</li>
 *   <li>Opening Perk Card draft before Round 1 + Perk Card draft after every round</li>
 *   <li>Mouse-unlocked custom client-side <b>Card Picker Screen</b> ({@link RoundsCardOfferPayload})
 *       plus {@code /rounds pick <1..N>} server fallback</li>
 *   <li><b>Public Perk Visibility</b>: your perks &amp; your opponent's perks are announced in chat,
 *       shown on the Card Picker screen, shown live on the right-side HUD, and viewable via {@code /rounds perks}</li>
 *   <li>Multiplicative stat stacking (e.g., {@code TANK ×2 = +125% HP + Slowness II forever})</li>
 *   <li>Fully customizable pre-game settings via {@link RoundsConfigMenu} ({@code /rounds settings})</li>
 * </ul>
 */
public final class RoundsGame implements FinlandiaGame {

    public enum State {
        LOBBY,
        DRAFTING,
        POINT_COUNTDOWN,
        FIGHTING,
        POINT_PAUSE,
        MATCH_END
    }

    public static final class DuelistState {
        public final UUID uuid;
        public String name;
        public final int side; // 0 = Side A (Red), 1 = Side B (Blue)
        public int roundWins = 0;
        public int pointWins = 0;
        public final Map<RoundsPerk, Integer> pickedPerks = new LinkedHashMap<>();
        /** Per-slot Armor Forge upgrade level: [0]=Helmet, [1]=Chestplate, [2]=Leggings, [3]=Boots. */
        public final int[] armorTiers = new int[4];
        public List<RoundsPerk> currentOffer = List.of();
        public int picksRemaining = 0;

        DuelistState(UUID uuid, String name, int side) {
            this.uuid = uuid;
            this.name = name;
            this.side = side;
        }

        public void recordPerk(RoundsPerk perk) {
            pickedPerks.merge(perk, 1, Integer::sum);
            if (perk == RoundsPerk.ARMOR_FORGE) {
                // Deterministically upgrade the 2 lowest-tier armor pieces (rarity + Protection)
                for (int k = 0; k < 2; k++) {
                    int minIdx = 0;
                    for (int i = 1; i < 4; i++) {
                        if (armorTiers[i] < armorTiers[minIdx]) {
                            minIdx = i;
                        }
                    }
                    armorTiers[minIdx]++;
                }
            }
        }

        public List<String> formatPerkBadges() {
            List<String> out = new ArrayList<>();
            for (var e : pickedPerks.entrySet()) {
                if (e.getValue() <= 0) continue;
                String badge = e.getKey().getDisplayName();
                if (e.getValue() > 1) {
                    badge += " x" + e.getValue();
                }
                out.add(badge);
            }
            return out;
        }

        public String formatCompactSummary() {
            List<String> badges = formatPerkBadges();
            return badges.isEmpty() ? "None" : String.join(", ", badges);
        }
    }

    private static final int POINT_COUNTDOWN_TICKS = 3 * 20;
    private static final int POINT_PAUSE_TICKS = 50; // 2.5s
    private static final int MATCH_END_TICKS = 6 * 20;

    private final PlayerStateStore sharedStates;
    private final RoundsSettings settings = new RoundsSettings();
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Random rng = new Random();

    private final ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            Component.literal("⚔ ROUNDS • Waiting in Lobby ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private State state = State.LOBBY;
    private RoundsArenaBuilder.BuiltArena builtArena = null;
    private DuelistState duelistA = null;
    private DuelistState duelistB = null;
    private boolean soloPractice = false;
    private boolean openingDraftPending = false;
    private int currentRoundNumber = 1;
    private int phaseTicksRemaining = 0;
    private int draftMaxTicks = 20 * 20;
    private long tickCount = 0L;
    private boolean applyingExtraDamage = false;

    public RoundsGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    @Override
    public String id() {
        return "rounds";
    }

    @Override
    public String displayName() {
        return "ROUNDS";
    }

    @Override
    public String shortDescription() {
        return "Roguelike 1v1 duels with stacked Perk Cards!";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "First to " + settings.getRoundsToWin() + " rounds (" + settings.getPointsPerRound() + " pts/round)",
                "Draft Perk Cards between rounds (mouse-unlocked UI!)",
                "Multiplicative stacking (TANK x2 = +125% HP & Slow II)",
                "Customizable length, perk count & perk strength!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.ENCHANTED_BOOK;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public String getStatusBadge() {
        return switch (state) {
            case LOBBY -> "WAITING (" + participants.size() + "/2)";
            case DRAFTING -> "CARD DRAFT";
            case POINT_COUNTDOWN, FIGHTING, POINT_PAUSE -> "ROUND " + currentRoundNumber;
            case MATCH_END -> "FINISHING";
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

    public RoundsSettings getSettings() {
        return settings;
    }

    public RoundsArenaBuilder.BuiltArena getBuiltArena() {
        return builtArena;
    }

    public DuelistState getDuelistA() {
        return duelistA;
    }

    public DuelistState getDuelistB() {
        return duelistB;
    }

    public DuelistState getDuelist(UUID uuid) {
        if (uuid == null) return null;
        if (duelistA != null && uuid.equals(duelistA.uuid)) return duelistA;
        if (duelistB != null && uuid.equals(duelistB.uuid)) return duelistB;
        return null;
    }

    public DuelistState getOpponent(UUID uuid) {
        if (uuid == null) return null;
        if (duelistA != null && uuid.equals(duelistA.uuid)) return duelistB;
        if (duelistB != null && uuid.equals(duelistB.uuid)) return duelistA;
        return null;
    }

    private ServerLevel resolveLevel(MinecraftServer server) {
        return FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.ROUNDS_DIMENSION);
    }

    private void ensureArenaBuilt(ServerLevel level) {
        if (builtArena == null) {
            builtArena = RoundsArenaBuilder.buildStoneCourtyard(level);
        }
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        ServerLevel level = resolveLevel(server);
        ensureArenaBuilt(level);

        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());
        bossBar.addPlayer(player);

        if (state == State.LOBBY) {
            sendToLobbyPlatform(player, level);
            broadcast(server, Component.literal("✦ ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(player.getName().getString()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(" joined ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("ROUNDS").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(" (" + participants.size() + "/2)").withStyle(ChatFormatting.YELLOW)));
        } else {
            // Mid-match joiner watches from the elevated glass observation deck
            sharedStates.prepareClean(player, GameType.ADVENTURE);
            teleport(player, level, builtArena.lobbySpawn(), 0.0f, 35.0f);
            player.getInventory().setItem(4, HubItems.createGameMenuStar());
            player.getInventory().setItem(8, HubItems.createReturnHubBed());
            player.containerMenu.broadcastChanges();
            player.sendSystemMessage(Component.literal("⚔ Match in progress! Spectating from the glass deck — use /rounds perks to inspect builds.")
                    .withStyle(ChatFormatting.YELLOW));
        }

        updateBossBar(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
        return true;
    }

    private void sendToLobbyPlatform(ServerPlayer player, ServerLevel level) {
        sharedStates.prepareClean(player, GameType.ADVENTURE);
        teleport(player, level, builtArena.lobbySpawn(), 0.0f, 30.0f);
        ItemStack settingsItem = HubItems.createConfigItem(
                Items.COMPARATOR,
                "⚙ ROUNDS Settings",
                "Customize rounds, points, perks & perk strength!"
        );
        HubItems.giveWaitingLobbyHotbar(player, "ROUNDS", settingsItem);
        SoundHelper.sendTitle(
                player,
                Component.literal("⚔ ROUNDS ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("1v1 Roguelike Card Duels • Right-click ★ Star to Start!").withStyle(ChatFormatting.AQUA),
                5, 45, 10
        );
    }

    @Override
    public void leave(ServerPlayer player, MinecraftServer server, boolean silent) {
        UUID id = player.getUUID();
        boolean wasParticipant = participants.remove(id);
        bossBar.removePlayer(player);
        sendCloseCardScreen(player);
        if (!wasParticipant) {
            return;
        }

        PlayerStateStore.resetPlayerAttributes(player);
        if (!silent) {
            sharedStates.restore(player, server);
        }

        // If an active duelist left mid-match, declare the remaining duelist winner or stop cleanly
        if (state != State.LOBBY && getDuelist(id) != null) {
            DuelistState remaining = getOpponent(id);
            if (remaining != null) {
                broadcast(server, Component.literal("⚔ " + player.getName().getString() + " left the duel — ")
                        .withStyle(ChatFormatting.RED)
                        .append(Component.literal(remaining.name + " wins the match!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
            }
            resetToLobby(server);
        }
        updateBossBar(server);
    }

    @Override
    public void leaveForWarp(ServerPlayer player, MinecraftServer server) {
        leave(player, server, true);
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        if (!participants.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("Join ROUNDS first (/play rounds)!").withStyle(ChatFormatting.RED));
            return;
        }
        if (state != State.LOBBY) {
            player.sendSystemMessage(Component.literal("Match is already in progress!").withStyle(ChatFormatting.YELLOW));
            return;
        }
        RoundsConfigMenu.open(player, this);
    }

    public void broadcastSettingsChanged(ServerPlayer editor, MinecraftServer server) {
        broadcast(server, Component.literal("⚙ ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(editor.getName().getString()).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" updated ROUNDS: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("FT" + settings.getRoundsToWin()
                        + " • " + settings.getPointsPerRound() + " pts/rd"
                        + " • " + settings.getPerksPerDraft() + " perk(s)/draft"
                        + " • " + settings.getCardsOffered() + " cards"
                        + " • " + settings.getPerkStrengthPercent() + "% str"
                        + " • " + settings.getDraftMode().getDisplayName()
                        + (settings.isOpeningPerk() ? " • Opening Perk" : ""))
                        .withStyle(ChatFormatting.YELLOW)));
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        if (state != State.LOBBY || participants.isEmpty()) {
            return false;
        }
        ServerLevel level = resolveLevel(server);
        builtArena = RoundsArenaBuilder.buildStoneCourtyard(level);

        List<ServerPlayer> online = getOnlineParticipants(server);
        if (online.isEmpty()) {
            return false;
        }

        // Put starter as Duelist A if possible, next player as Duelist B
        List<ServerPlayer> ordered = new ArrayList<>();
        if (starter != null && online.contains(starter)) {
            ordered.add(starter);
        }
        for (ServerPlayer sp : online) {
            if (!ordered.contains(sp)) {
                ordered.add(sp);
            }
        }

        ServerPlayer pA = ordered.get(0);
        duelistA = new DuelistState(pA.getUUID(), pA.getName().getString(), 0);
        if (ordered.size() >= 2) {
            ServerPlayer pB = ordered.get(1);
            duelistB = new DuelistState(pB.getUUID(), pB.getName().getString(), 1);
            soloPractice = false;
        } else {
            duelistB = null;
            soloPractice = true;
        }

        currentRoundNumber = 1;
        openingDraftPending = settings.isOpeningPerk();

        // Any 3rd+ players stay as spectators on the glass observation deck
        for (int i = 2; i < ordered.size(); i++) {
            ServerPlayer spec = ordered.get(i);
            sharedStates.prepareClean(spec, GameType.ADVENTURE);
            teleport(spec, level, builtArena.lobbySpawn(), 0.0f, 35.0f);
            spec.getInventory().setItem(8, HubItems.createReturnHubBed());
            spec.containerMenu.broadcastChanges();
        }

        String matchup = soloPractice
                ? duelistA.name + " (Solo Practice)"
                : duelistA.name + " vs " + duelistB.name;
        broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.DARK_GRAY));
        broadcast(server, Component.literal("⚔ ROUNDS MATCH STARTED! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(matchup).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)));
        broadcast(server, Component.literal("First to " + settings.getRoundsToWin() + " rounds • "
                + settings.getPointsPerRound() + " pts/round • Perk Strength " + settings.getPerkStrengthPercent() + "%")
                .withStyle(ChatFormatting.GRAY));
        broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.DARK_GRAY));

        if (openingDraftPending) {
            openingDraftPending = false;
            beginDraftPhase(server, true, null);
        } else {
            beginPointCountdown(server);
        }
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
        return true;
    }

    /**
     * Enters the mouse-unlocked Perk Card Draft phase.
     *
     * @param isOpening    true for the pre-Round-1 Opening Perk draft (both players always draft)
     * @param roundLoserId UUID of the round loser (used when {@code draftMode == LOSER_ONLY})
     */
    private void beginDraftPhase(MinecraftServer server, boolean isOpening, UUID roundLoserId) {
        state = State.DRAFTING;
        draftMaxTicks = settings.getDraftSeconds() * 20;
        phaseTicksRemaining = draftMaxTicks;

        ServerLevel level = resolveLevel(server);
        boolean bothDraft = isOpening || settings.getDraftMode() == RoundsSettings.DraftMode.BOTH_PLAYERS || soloPractice;

        for (DuelistState d : activeDuelists()) {
            boolean drafts = bothDraft || (roundLoserId != null && roundLoserId.equals(d.uuid));
            d.picksRemaining = drafts ? settings.getPerksPerDraft() : 0;
            d.currentOffer = drafts ? RoundsPerk.rollDistinctCards(settings.getCardsOffered(), rng) : List.of();

            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null) {
                sharedStates.prepareClean(sp, GameType.ADVENTURE);
                teleportDuelistToSpawn(sp, d, level);
                if (drafts) {
                    sendCardOfferTo(sp, d, isOpening);
                    sendChatCardFallback(sp, d);
                } else {
                    sendCloseCardScreen(sp);
                    sp.sendSystemMessage(Component.literal("⏳ Waiting for your opponent to pick their Perk Card...")
                            .withStyle(ChatFormatting.GRAY));
                }
            }
        }

        if (allPicksDone()) {
            beginPointCountdown(server);
            return;
        }

        updateBossBar(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    private void sendCardOfferTo(ServerPlayer player, DuelistState d, boolean isOpening) {
        if (player == null || d.currentOffer.isEmpty()) return;
        if (!ServerPlayNetworking.canSend(player, RoundsCardOfferPayload.TYPE)) {
            return;
        }
        int remSec = Math.max(1, (int) Math.ceil(phaseTicksRemaining / 20.0));
        int maxSec = Math.max(1, draftMaxTicks / 20);
        DuelistState opp = getOpponent(d.uuid);
        String header = isOpening
                ? "OPENING PERK DRAFT • ROUND 1"
                : "CHOOSE A PERK CARD • ROUND " + currentRoundNumber;
        String subtitle = d.picksRemaining > 1
                ? "Pick " + d.picksRemaining + " cards (" + settings.getPerkStrengthPercent() + "% Strength) • Click a card or press 1-" + d.currentOffer.size()
                : "Click a card (or press 1-" + d.currentOffer.size() + ") • Perk Strength " + settings.getPerkStrengthPercent() + "%";
        List<RoundsCardOfferPayload.CardEntry> entries = d.currentOffer.stream()
                .map(p -> p.toCardEntry(settings.getPerkStrengthPercent()))
                .toList();

        ServerPlayNetworking.send(player, new RoundsCardOfferPayload(
                true,
                header,
                subtitle,
                remSec,
                maxSec,
                entries,
                d.formatPerkBadges(),
                opp != null ? opp.name : "Solo Practice",
                opp != null ? opp.formatPerkBadges() : List.of()
        ));
    }

    private void sendCloseCardScreen(ServerPlayer player) {
        if (player == null) return;
        if (ServerPlayNetworking.canSend(player, RoundsCardOfferPayload.TYPE)) {
            ServerPlayNetworking.send(player, RoundsCardOfferPayload.closePacket());
        }
    }

    private void sendChatCardFallback(ServerPlayer player, DuelistState d) {
        player.sendSystemMessage(Component.literal("✦ Choose a Perk Card (or /rounds pick <1-" + d.currentOffer.size() + ">):")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (int i = 0; i < d.currentOffer.size(); i++) {
            RoundsPerk p = d.currentOffer.get(i);
            player.sendSystemMessage(Component.literal("  [" + (i + 1) + "] ").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                    .append(Component.literal("[" + p.getRarity().getLabel() + "] ").withStyle(p.getRarity().getChatColor(), ChatFormatting.BOLD))
                    .append(Component.literal(p.getDisplayName()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                    .append(Component.literal(" — " + p.getTagline()).withStyle(ChatFormatting.GRAY)));
        }
    }

    /**
     * Handles a card pick from either the mouse-unlocked client {@code RoundsCardScreen}
     * ({@code RoundsCardPickPayload}) or the {@code /rounds pick <1..N>} command.
     */
    public boolean handleCardPick(ServerPlayer player, int cardIndex) {
        if (player == null || state != State.DRAFTING) {
            return false;
        }
        MinecraftServer server = player.level().getServer();
        DuelistState d = getDuelist(player.getUUID());
        if (d == null || d.picksRemaining <= 0 || d.currentOffer.isEmpty()) {
            return false;
        }
        if (cardIndex < 0 || cardIndex >= d.currentOffer.size()) {
            return false;
        }

        RoundsPerk chosen = d.currentOffer.get(cardIndex);
        applyPerkSelection(player, d, chosen, server, false);
        return true;
    }

    /**
     * Test/audit helper that replaces a duelist's current offer with deterministic cards
     * so live server audits can test specific cards (like double TANK or Armor Forge).
     */
    public void setCurrentOfferForTest(UUID playerId, List<RoundsPerk> offer) {
        DuelistState d = getDuelist(playerId);
        if (d != null && offer != null && !offer.isEmpty()) {
            d.currentOffer = List.copyOf(offer);
            if (d.picksRemaining <= 0) {
                d.picksRemaining = 1;
            }
        }
    }

    private void applyPerkSelection(ServerPlayer player, DuelistState d, RoundsPerk chosen, MinecraftServer server, boolean autoPicked) {
        d.recordPerk(chosen);
        d.picksRemaining = Math.max(0, d.picksRemaining - 1);
        int stackCount = d.pickedPerks.getOrDefault(chosen, 1);

        // Public announcement visible to EVERY player & spectator!
        Component pickMsg = Component.literal("✦ ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(d.name).withStyle(d.side == 0 ? ChatFormatting.RED : ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(autoPicked ? " auto-picked " : " picked ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("[" + chosen.getRarity().getLabel() + "] ")
                        .withStyle(chosen.getRarity().getChatColor(), ChatFormatting.BOLD))
                .append(Component.literal(chosen.getDisplayName() + (stackCount > 1 ? " (x" + stackCount + ")" : ""))
                        .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                .append(Component.literal("!").withStyle(ChatFormatting.GOLD));
        broadcast(server, pickMsg);

        if (player != null) {
            SoundHelper.play(player, SoundEvents.PLAYER_LEVELUP, 0.8f, 1.35f);
        }

        if (d.picksRemaining > 0) {
            d.currentOffer = RoundsPerk.rollDistinctCards(settings.getCardsOffered(), rng);
            if (player != null) {
                sendCardOfferTo(player, d, false);
                sendChatCardFallback(player, d);
            }
        } else {
            d.currentOffer = List.of();
            if (player != null) {
                sendCloseCardScreen(player);
            }
        }

        // Refresh the opponent's screen immediately so they see the newly picked card live!
        for (DuelistState other : activeDuelists()) {
            if (other != d && other.picksRemaining > 0 && !other.currentOffer.isEmpty()) {
                ServerPlayer otherSp = server.getPlayerList().getPlayer(other.uuid);
                if (otherSp != null) {
                    sendCardOfferTo(otherSp, other, false);
                }
            }
        }

        if (allPicksDone()) {
            beginPointCountdown(server);
        } else {
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    private boolean allPicksDone() {
        for (DuelistState d : activeDuelists()) {
            if (d.picksRemaining > 0) return false;
        }
        return true;
    }

    private void beginPointCountdown(MinecraftServer server) {
        state = State.POINT_COUNTDOWN;
        phaseTicksRemaining = POINT_COUNTDOWN_TICKS;

        ServerLevel level = resolveLevel(server);
        RoundsArenaBuilder.clearArenaEntities(level, builtArena);

        for (DuelistState d : activeDuelists()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null) {
                sendCloseCardScreen(sp);
                equipDuelistForPoint(sp, d, level);
                teleportDuelistToSpawn(sp, d, level);
            }
        }

        broadcastScoreTitle(server, "ROUND " + currentRoundNumber, "Get Ready — 3...");
        updateBossBar(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    /**
     * Equips the duelist with the ROUNDS base kit (Full Iron Armor, Sharpness I Iron Sword,
     * Bow + 3 Arrows) plus all stacked Perk Card gear upgrades, attributes, and permanent effects!
     */
    public void equipDuelistForPoint(ServerPlayer player, DuelistState d, ServerLevel level) {
        sharedStates.prepareClean(player, GameType.ADVENTURE);
        RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());

        // 1. Armor (Full Iron base -> Armor Forge upgrades 2 lowest pieces Iron -> Diamond -> Netherite + Protection)
        player.setItemSlot(EquipmentSlot.HEAD, buildArmorPiece(level, 0, d.armorTiers[0]));
        player.setItemSlot(EquipmentSlot.CHEST, buildArmorPiece(level, 1, d.armorTiers[1]));
        player.setItemSlot(EquipmentSlot.LEGS, buildArmorPiece(level, 2, d.armorTiers[2]));
        player.setItemSlot(EquipmentSlot.FEET, buildArmorPiece(level, 3, d.armorTiers[3]));

        // 2. Sword (Iron Sword + Sharpness I base; Blade Smith upgrades rarity + Sharpness!)
        Item swordItem = switch (Math.min(2, stats.swordUpgradeStacks())) {
            case 0 -> Items.IRON_SWORD;
            case 1 -> Items.DIAMOND_SWORD;
            default -> Items.NETHERITE_SWORD;
        };
        ItemStack sword = makeUnbreakable(swordItem, 1);
        enchant(level, sword, Enchantments.SHARPNESS, 1 + stats.swordUpgradeStacks());
        if (stats.swordKnockbackStacks() > 0) {
            enchant(level, sword, Enchantments.KNOCKBACK, Math.min(4, stats.swordKnockbackStacks()));
        }
        if (stats.swordFireAspect()) {
            enchant(level, sword, Enchantments.FIRE_ASPECT, 2);
        }
        player.getInventory().setItem(0, sword);

        // 3. Bow (unbreakable) + 3 base Arrows (+ bonusArrows)
        ItemStack bow = makeUnbreakable(Items.BOW, 1);
        if (stats.bowPowerStacks() > 0) {
            enchant(level, bow, Enchantments.POWER, Math.min(5, stats.bowPowerStacks()));
        }
        if (stats.bowFlame()) {
            enchant(level, bow, Enchantments.FLAME, 1);
        }
        player.getInventory().setItem(1, bow);

        int slot = 2;
        // 4. Optional Executioner's Axe
        if (stats.axeStacks() > 0) {
            Item axeItem = switch (Math.min(3, stats.axeStacks())) {
                case 1 -> Items.IRON_AXE;
                case 2 -> Items.DIAMOND_AXE;
                default -> Items.NETHERITE_AXE;
            };
            ItemStack axe = makeUnbreakable(axeItem, 1);
            if (stats.axeStacks() >= 4) {
                enchant(level, axe, Enchantments.SHARPNESS, stats.axeStacks() - 3);
            }
            player.getInventory().setItem(slot++, axe);
        }

        // 5. Optional Aegis Shield in offhand
        if (stats.shieldStacks() > 0) {
            player.setItemSlot(EquipmentSlot.OFFHAND, makeUnbreakable(Items.SHIELD, 1));
        }

        // 6. Consumables (Golden Apples, Wind Charges, Ender Pearls)
        if (stats.goldenApples() > 0) {
            player.getInventory().setItem(slot++, new ItemStack(Items.GOLDEN_APPLE, Math.min(16, stats.goldenApples())));
        }
        if (stats.windCharges() > 0) {
            player.getInventory().setItem(slot++, new ItemStack(Items.WIND_CHARGE, Math.min(32, stats.windCharges())));
        }
        if (stats.enderPearls() > 0) {
            player.getInventory().setItem(slot++, new ItemStack(Items.ENDER_PEARL, Math.min(8, stats.enderPearls())));
        }

        // Arrows in hotbar slot 8 so they're always visible & easy to count
        int totalArrows = 3 + stats.bonusArrows();
        player.getInventory().setItem(8, new ItemStack(Items.ARROW, Math.min(64, totalArrows)));

        // 7. Apply multiplicative attributes
        setAttr(player, Attributes.MAX_HEALTH, stats.effectiveMaxHealth());
        setAttr(player, Attributes.ATTACK_SPEED, Math.max(1.2, Math.min(16.0, 4.0 * stats.attackSpeedMultiplier())));
        setAttr(player, Attributes.MOVEMENT_SPEED, Math.max(0.04, Math.min(0.32, 0.10000000149011612 * stats.moveSpeedMultiplier())));
        setAttr(player, Attributes.ENTITY_INTERACTION_RANGE, stats.effectiveReach());
        setAttr(player, Attributes.SCALE, stats.effectiveScale());
        setAttr(player, Attributes.GRAVITY, stats.effectiveGravity());
        setAttr(player, Attributes.JUMP_STRENGTH, Math.max(0.25, Math.min(0.95, 0.41999998688697815 * stats.jumpMultiplier())));
        setAttr(player, Attributes.SAFE_FALL_DISTANCE, Math.max(3.0, 3.0 * stats.safeFallMultiplier()));
        setAttr(player, Attributes.KNOCKBACK_RESISTANCE, stats.knockbackResistance());
        setAttr(player, Attributes.ARMOR_TOUGHNESS, stats.armorToughnessBonus());

        player.setHealth((float) stats.effectiveMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(10.0f);

        // 8. Apply permanent perk potion effects (Slowness from TANK, Jump Boost from Acrobat, Fire Res from Pyromancer)
        applyPermanentEffects(player, stats);

        player.containerMenu.broadcastChanges();
    }

    private void applyPermanentEffects(ServerPlayer player, RoundsPerk.ComputedStats stats) {
        if (stats.slownessLevels() > 0) {
            int amp = Math.min(5, stats.slownessLevels() - 1); // 1 stack = Slowness I (amp 0), 2 stacks = Slowness II (amp 1)
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 600, amp, true, false, true));
        }
        if (stats.jumpBoostLevels() > 0) {
            int amp = Math.min(5, stats.jumpBoostLevels() - 1);
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 20 * 600, amp, true, false, true));
        }
        if (stats.fireResistance()) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 600, 0, true, false, true));
        }
    }

    private static ItemStack buildArmorPiece(ServerLevel level, int slotIdx, int upgradeTier) {
        Item item = switch (slotIdx) {
            case 0 -> upgradeTier == 0 ? Items.IRON_HELMET : (upgradeTier == 1 ? Items.DIAMOND_HELMET : Items.NETHERITE_HELMET);
            case 1 -> upgradeTier == 0 ? Items.IRON_CHESTPLATE : (upgradeTier == 1 ? Items.DIAMOND_CHESTPLATE : Items.NETHERITE_CHESTPLATE);
            case 2 -> upgradeTier == 0 ? Items.IRON_LEGGINGS : (upgradeTier == 1 ? Items.DIAMOND_LEGGINGS : Items.NETHERITE_LEGGINGS);
            default -> upgradeTier == 0 ? Items.IRON_BOOTS : (upgradeTier == 1 ? Items.DIAMOND_BOOTS : Items.NETHERITE_BOOTS);
        };
        ItemStack stack = makeUnbreakable(item, 1);
        if (upgradeTier > 0) {
            enchant(level, stack, Enchantments.PROTECTION, Math.min(4, upgradeTier));
        }
        return stack;
    }

    private static ItemStack makeUnbreakable(Item item, int count) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return stack;
    }

    private static void enchant(ServerLevel level, ItemStack stack, ResourceKey<Enchantment> key, int lvl) {
        if (level == null || lvl <= 0) return;
        level.registryAccess()
                .lookup(Registries.ENCHANTMENT)
                .flatMap(reg -> reg.get(key))
                .ifPresent(holder -> stack.enchant(holder, lvl));
    }

    private static void setAttr(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double value) {
        var inst = player.getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(value);
        }
    }

    private void teleportDuelistToSpawn(ServerPlayer player, DuelistState d, ServerLevel level) {
        Vec3 pos = (d.side == 0) ? builtArena.spawnA() : builtArena.spawnB();
        float yaw = (d.side == 0) ? builtArena.yawA() : builtArena.yawB();
        teleport(player, level, pos, yaw, 0.0f);
    }

    private static void teleport(ServerPlayer player, ServerLevel level, Vec3 pos, float yaw, float pitch) {
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0;
        player.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), yaw, pitch, true);
    }

    // --- Combat & Point Resolution ---

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (state != State.FIGHTING) {
            return false;
        }
        DuelistState victimState = getDuelist(victim.getUUID());
        if (victimState == null) {
            return false; // Spectators cannot take damage
        }
        if (applyingExtraDamage || amount <= 0.0f) {
            return true;
        }

        Entity attackerEntity = source.getEntity();
        if (attackerEntity instanceof ServerPlayer attacker && !attacker.getUUID().equals(victim.getUUID())) {
            DuelistState atkState = getDuelist(attacker.getUUID());
            if (atkState != null) {
                RoundsPerk.ComputedStats atkStats = RoundsPerk.computeStats(atkState.pickedPerks, settings.getPerkStrengthPercent());
                RoundsPerk.ComputedStats vicStats = RoundsPerk.computeStats(victimState.pickedPerks, settings.getPerkStrengthPercent());
                boolean isProjectile = source.getDirectEntity() instanceof AbstractArrow;

                double dmgMult = isProjectile ? atkStats.bowDamageMultiplier() : atkStats.meleeDamageMultiplier();

                // Critical Strike roll!
                boolean procCrit = false;
                if (atkStats.critChance() > 0.0 && rng.nextDouble() < atkStats.critChance()) {
                    dmgMult *= atkStats.critMultiplier();
                    procCrit = true;
                }

                // Apply scaled damage delta cleanly without recursion
                if (Math.abs(dmgMult - 1.0) > 0.01) {
                    float adjusted = (float) Math.max(0.5, amount * dmgMult);
                    applyingExtraDamage = true;
                    try {
                        victim.hurtServer(victim.level(), source, adjusted);
                    } finally {
                        applyingExtraDamage = false;
                    }
                    applyPostHitPerkEffects(attacker, victim, atkStats, vicStats, isProjectile, adjusted, procCrit);
                    return false;
                }

                applyPostHitPerkEffects(attacker, victim, atkStats, vicStats, isProjectile, amount, procCrit);
            }
        }
        return true;
    }

    private void applyPostHitPerkEffects(
            ServerPlayer attacker,
            ServerPlayer victim,
            RoundsPerk.ComputedStats atkStats,
            RoundsPerk.ComputedStats vicStats,
            boolean isProjectile,
            float dealtDamage,
            boolean procCrit
    ) {
        ServerLevel level = victim.level();

        if (procCrit) {
            level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + 1.1, victim.getZ(), 14, 0.35, 0.4, 0.35, 0.15);
            SoundHelper.play(attacker, SoundEvents.PLAYER_ATTACK_CRIT, 0.9f, 1.35f);
            SoundHelper.sendActionBar(attacker, Component.literal("✦ CRITICAL STRIKE!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        // Vampire lifesteal (melee)
        if (!isProjectile && atkStats.lifestealFraction() > 0.0) {
            float heal = (float) (dealtDamage * atkStats.lifestealFraction());
            if (heal > 0.05f) {
                attacker.heal(heal);
                level.sendParticles(ParticleTypes.HEART, attacker.getX(), attacker.getY() + 1.5, attacker.getZ(), 2, 0.25, 0.2, 0.25, 0.0);
            }
        }

        // Frostbite chill
        if (atkStats.frostbiteStacks() > 0) {
            int durTicks = 50 + (atkStats.frostbiteStacks() - 1) * 20;
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, durTicks, 1, false, true, true));
            level.sendParticles(ParticleTypes.SNOWFLAKE, victim.getX(), victim.getY() + 1.0, victim.getZ(), 8, 0.3, 0.4, 0.3, 0.03);
        }

        // Thorns Barrier reflection (on melee hits taken)
        if (!isProjectile && vicStats.thornsFraction() > 0.0) {
            float reflect = (float) (dealtDamage * vicStats.thornsFraction());
            if (reflect >= 0.4f && attacker.isAlive()) {
                applyingExtraDamage = true;
                try {
                    attacker.hurtServer(level, level.damageSources().thorns(victim), reflect);
                } finally {
                    applyingExtraDamage = false;
                }
            }
        }
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        if (state != State.FIGHTING) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }
        DuelistState loser = getDuelist(victim.getUUID());
        if (loser == null) {
            victim.setHealth(victim.getMaxHealth());
            return false;
        }
        MinecraftServer server = victim.level().getServer();
        DuelistState winner = getOpponent(victim.getUUID());
        victim.setHealth(victim.getMaxHealth());
        victim.clearFire();
        awardPoint(winner != null ? winner : loser, loser, server);
        return false; // Never show vanilla death screen in ROUNDS!
    }

    /**
     * Awards 1 point to {@code winner}, advancing the round (or ending the match) when thresholds are met.
     * Also callable directly by live server audits!
     */
    public void awardPoint(DuelistState winner, DuelistState loser, MinecraftServer server) {
        if (winner == null || server == null) return;
        ServerLevel level = resolveLevel(server);

        winner.pointWins++;
        ServerPlayer winPlayer = server.getPlayerList().getPlayer(winner.uuid);
        if (winPlayer != null) {
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, winPlayer.getX(), winPlayer.getY() + 1.0, winPlayer.getZ(), 18, 0.4, 0.5, 0.4, 0.15);
            SoundHelper.play(winPlayer, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.3f);
        }

        // Check if winner claimed this Round!
        if (winner.pointWins >= settings.getPointsPerRound()) {
            winner.roundWins++;
            for (DuelistState d : activeDuelists()) {
                d.pointWins = 0;
            }

            broadcast(server, Component.literal("★ ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(winner.name).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(" won Round " + currentRoundNumber + "! ").withStyle(ChatFormatting.GREEN))
                    .append(Component.literal("(" + formatRoundScore() + ")").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)));

            if (winner.roundWins >= settings.getRoundsToWin()) {
                finishMatch(winner, server);
                return;
            }

            currentRoundNumber++;
            UUID loserId = (loser != null && loser != winner) ? loser.uuid : null;
            beginDraftPhase(server, false, loserId);
            return;
        }

        // Otherwise pause briefly before the next point in the same round
        state = State.POINT_PAUSE;
        phaseTicksRemaining = POINT_PAUSE_TICKS;
        broadcastScoreTitle(
                server,
                winner.name + " SCORES!",
                "Round " + currentRoundNumber + " Points: " + formatPointScore()
        );
        broadcast(server, Component.literal("⚔ " + winner.name + " scored a point! ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal("(Points: " + formatPointScore() + " • Rounds: " + formatRoundScore() + ")").withStyle(ChatFormatting.GRAY)));
        updateBossBar(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    private void finishMatch(DuelistState champion, MinecraftServer server) {
        state = State.MATCH_END;
        phaseTicksRemaining = MATCH_END_TICKS;
        ServerLevel level = resolveLevel(server);

        broadcastScoreTitle(server, "✦ " + champion.name + " WINS! ✦", "Final Score: " + formatRoundScore());
        broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.literal("🏆 ROUNDS CHAMPION: ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(champion.name).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal(" (" + formatRoundScore() + ")").withStyle(ChatFormatting.YELLOW)));
        for (DuelistState d : activeDuelists()) {
            broadcast(server, Component.literal("  • " + d.name + "'s Perks: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(d.formatCompactSummary()).withStyle(ChatFormatting.WHITE)));
        }
        broadcast(server, Component.literal("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━").withStyle(ChatFormatting.GOLD));

        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sendCloseCardScreen(sp);
            SoundHelper.play(sp, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
            level.sendParticles(ParticleTypes.FIREWORK, sp.getX(), sp.getY() + 1.5, sp.getZ(), 20, 0.8, 0.6, 0.8, 0.12);
        }
        updateBossBar(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    private void resetToLobby(MinecraftServer server) {
        state = State.LOBBY;
        duelistA = null;
        duelistB = null;
        soloPractice = false;
        currentRoundNumber = 1;
        phaseTicksRemaining = 0;

        ServerLevel level = resolveLevel(server);
        ensureArenaBuilt(level);
        RoundsArenaBuilder.clearArenaEntities(level, builtArena);

        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sendCloseCardScreen(sp);
            sendToLobbyPlatform(sp, level);
        }
        updateBossBar(server);
        FinlandiaMod.getArcadeManager().syncHudToAll(server);
    }

    @Override
    public void forceStop(MinecraftServer server) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sendCloseCardScreen(sp);
            bossBar.removePlayer(sp);
            PlayerStateStore.resetPlayerAttributes(sp);
            sharedStates.restore(sp, server);
        }
        participants.clear();
        state = State.LOBBY;
        duelistA = null;
        duelistB = null;
        soloPractice = false;
        currentRoundNumber = 1;
        phaseTicksRemaining = 0;
    }

    // --- Tick Loop ---

    @Override
    public void tick(MinecraftServer server) {
        if (participants.isEmpty()) {
            return;
        }
        tickCount++;
        ServerLevel level = resolveLevel(server);
        if (builtArena == null) {
            return;
        }

        // Prevent hunger drain in all ROUNDS phases
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            if (sp.getFoodData().getFoodLevel() < 20) {
                sp.getFoodData().setFoodLevel(20);
            }
        }

        switch (state) {
            case LOBBY -> {
                // Keep lobby players safely on the glass deck if they glitch below
                for (ServerPlayer sp : getOnlineParticipants(server)) {
                    if (sp.getY() < builtArena.origin().getY() - 5) {
                        teleport(sp, level, builtArena.lobbySpawn(), 0.0f, 30.0f);
                    }
                }
            }
            case DRAFTING -> tickDrafting(server, level);
            case POINT_COUNTDOWN -> tickPointCountdown(server, level);
            case FIGHTING -> tickFighting(server, level);
            case POINT_PAUSE -> {
                phaseTicksRemaining--;
                if (phaseTicksRemaining <= 0) {
                    beginPointCountdown(server);
                }
            }
            case MATCH_END -> {
                phaseTicksRemaining--;
                if (phaseTicksRemaining <= 0) {
                    resetToLobby(server);
                }
            }
        }

        if (tickCount % 20 == 0) {
            updateBossBar(server);
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    private void tickDrafting(MinecraftServer server, ServerLevel level) {
        // Hold duelists gently at spawn during card picking
        for (DuelistState d : activeDuelists()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null) {
                Vec3 anchor = (d.side == 0) ? builtArena.spawnA() : builtArena.spawnB();
                if (sp.position().distanceToSqr(anchor) > 4.0) {
                    teleportDuelistToSpawn(sp, d, level);
                }
            }
        }

        phaseTicksRemaining--;
        if (phaseTicksRemaining > 0 && phaseTicksRemaining % 20 == 0) {
            // Update countdown timer live on every open client card screen
            for (DuelistState d : activeDuelists()) {
                if (d.picksRemaining > 0 && !d.currentOffer.isEmpty()) {
                    ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
                    if (sp != null) {
                        sendCardOfferTo(sp, d, currentRoundNumber == 1 && d.pickedPerks.isEmpty());
                    }
                }
            }
        }
        if (phaseTicksRemaining <= 0) {
            // Auto-pick first card for anyone who hasn't finished picking
            for (DuelistState d : activeDuelists()) {
                ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
                while (d.picksRemaining > 0 && !d.currentOffer.isEmpty()) {
                    applyPerkSelection(sp, d, d.currentOffer.get(0), server, true);
                    if (state != State.DRAFTING) return;
                }
            }
            if (state == State.DRAFTING) {
                beginPointCountdown(server);
            }
        }
    }

    private void tickPointCountdown(MinecraftServer server, ServerLevel level) {
        // Pin duelists to their spawn pads during the 3..2..1 countdown
        for (DuelistState d : activeDuelists()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
            if (sp != null) {
                Vec3 anchor = (d.side == 0) ? builtArena.spawnA() : builtArena.spawnB();
                if (sp.position().distanceToSqr(anchor) > 1.5) {
                    teleportDuelistToSpawn(sp, d, level);
                }
            }
        }

        phaseTicksRemaining--;
        if (phaseTicksRemaining == 40) {
            broadcastScoreTitle(server, "2", "Round " + currentRoundNumber + " • " + formatPointScore());
            playToAll(server, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, 1.0f);
        } else if (phaseTicksRemaining == 20) {
            broadcastScoreTitle(server, "1", "Round " + currentRoundNumber + " • " + formatPointScore());
            playToAll(server, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, 1.25f);
        } else if (phaseTicksRemaining <= 0) {
            state = State.FIGHTING;
            broadcastScoreTitle(server, "⚔ FIGHT! ⚔", "Round " + currentRoundNumber + " • First to " + settings.getPointsPerRound() + " pts");
            playToAll(server, SoundEvents.ENDER_DRAGON_GROWL, 0.45f, 1.45f);
            updateBossBar(server);
            FinlandiaMod.getArcadeManager().syncHudToAll(server);
        }
    }

    private void tickFighting(MinecraftServer server, ServerLevel level) {
        // Boost freshly fired arrows for Quick Quiver / Sniper speed perks!
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, builtArena.arenaBounds());
        for (AbstractArrow arrow : arrows) {
            if (!arrow.entityTags().contains("rounds_boosted")) {
                arrow.addTag("rounds_boosted");
                if (arrow.getOwner() instanceof ServerPlayer shooter) {
                    DuelistState d = getDuelist(shooter.getUUID());
                    if (d != null) {
                        RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
                        if (Math.abs(stats.arrowSpeedMultiplier() - 1.0) > 0.02) {
                            arrow.setDeltaMovement(arrow.getDeltaMovement().scale(Math.min(2.4, stats.arrowSpeedMultiplier())));
                        }
                    }
                }
            }
        }

        // Refresh permanent perk effects every second & rescue out-of-bounds falls
        if (tickCount % 20 == 0) {
            for (DuelistState d : activeDuelists()) {
                ServerPlayer sp = server.getPlayerList().getPlayer(d.uuid);
                if (sp != null) {
                    RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
                    applyPermanentEffects(sp, stats);
                    if (sp.getY() < builtArena.origin().getY() - 6) {
                        DuelistState opp = getOpponent(d.uuid);
                        awardPoint(opp != null ? opp : d, d, server);
                        return;
                    }
                }
            }
        }
    }

    // --- Public Perk Inspection Command (/rounds perks) ---

    public void showPerksCommand(ServerPlayer viewer) {
        if (state == State.LOBBY || duelistA == null) {
            viewer.sendSystemMessage(Component.literal("No active ROUNDS match — join & start a match to draft Perk Cards!")
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }
        viewer.sendSystemMessage(Component.literal("━━━━━━ ⚔ ROUNDS PUBLIC PERK BUILDS ⚔ ━━━━━━").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (DuelistState d : activeDuelists()) {
            RoundsPerk.ComputedStats stats = RoundsPerk.computeStats(d.pickedPerks, settings.getPerkStrengthPercent());
            viewer.sendSystemMessage(Component.literal("▸ " + d.name + " ")
                    .withStyle(d.side == 0 ? ChatFormatting.RED : ChatFormatting.AQUA, ChatFormatting.BOLD)
                    .append(Component.literal("(Rounds: " + d.roundWins + "/" + settings.getRoundsToWin()
                            + ", HP: " + String.format("%.1f", stats.effectiveMaxHealth())
                            + ", Reach: " + String.format("%.2f", stats.effectiveReach())
                            + ", Dmg: " + Math.round(stats.meleeDamageMultiplier() * 100) + "%)")
                            .withStyle(ChatFormatting.GRAY)));
            viewer.sendSystemMessage(Component.literal("   Perks: ").withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal(d.formatCompactSummary()).withStyle(ChatFormatting.WHITE)));
        }
    }

    // --- HUD & BossBar ---

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        List<String> lines = new ArrayList<>();
        if (state == State.LOBBY) {
            lines.add("§6First to §e" + settings.getRoundsToWin() + " §6(" + settings.getPointsPerRound() + " pts/rd)");
            lines.add("§bStrength: §f" + settings.getPerkStrengthPercent() + "% §7• §bCards: §f" + settings.getCardsOffered());
            lines.add("§aMode: §f" + settings.getDraftMode().getDisplayName());
            lines.add("§7Players: §e" + participants.size() + "/2 §7• §6★ Star to Start");
        } else {
            lines.add("§6Score: §f" + formatRoundScore() + " §7(FT" + settings.getRoundsToWin() + ")");
            lines.add("§ePoints: §f" + formatPointScore() + " §7(of " + settings.getPointsPerRound() + ")");
            DuelistState mine = getDuelist(viewer.getUUID());
            DuelistState opp = getOpponent(viewer.getUUID());
            if (mine != null) {
                lines.add("§aYour Perks: §f" + truncate(mine.formatCompactSummary(), 34));
                if (opp != null) {
                    lines.add("§b" + opp.name + ": §f" + truncate(opp.formatCompactSummary(), 32));
                }
            } else {
                if (duelistA != null) {
                    lines.add("§c" + duelistA.name + ": §f" + truncate(duelistA.formatCompactSummary(), 32));
                }
                if (duelistB != null) {
                    lines.add("§b" + duelistB.name + ": §f" + truncate(duelistB.formatCompactSummary(), 32));
                }
            }
            lines.add("§7/rounds perks for full list");
        }
        return ServerHudSyncPayload.minigame(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "ROUNDS",
                getStatusBadge(),
                lines
        );
    }

    private void updateBossBar(MinecraftServer server) {
        if (state == State.LOBBY) {
            bossBar.setName(Component.literal("⚔ ROUNDS • Lobby (" + participants.size() + "/2) • FT"
                    + settings.getRoundsToWin() + " • " + settings.getPerkStrengthPercent() + "% Strength ⚔")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            bossBar.setColor(BossEvent.BossBarColor.YELLOW);
            bossBar.setProgress(1.0f);
        } else if (state == State.DRAFTING) {
            int sec = Math.max(1, (int) Math.ceil(phaseTicksRemaining / 20.0));
            bossBar.setName(Component.literal("✦ PERK CARD DRAFT • Round " + currentRoundNumber + " • " + sec + "s ✦")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            bossBar.setColor(BossEvent.BossBarColor.PURPLE);
            bossBar.setProgress(Math.max(0.0f, Math.min(1.0f, phaseTicksRemaining / (float) Math.max(1, draftMaxTicks))));
        } else {
            bossBar.setName(Component.literal("⚔ ROUNDS • Round " + currentRoundNumber
                    + " • Rounds " + formatRoundScore() + " • Points " + formatPointScore() + " ⚔")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            bossBar.setColor(BossEvent.BossBarColor.GREEN);
            bossBar.setProgress(1.0f);
        }
    }

    private List<DuelistState> activeDuelists() {
        List<DuelistState> list = new ArrayList<>(2);
        if (duelistA != null) list.add(duelistA);
        if (duelistB != null) list.add(duelistB);
        return list;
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

    private String formatRoundScore() {
        if (duelistA == null) return "0 - 0";
        if (duelistB == null) return duelistA.name + " " + duelistA.roundWins;
        return duelistA.name + " " + duelistA.roundWins + " - " + duelistB.roundWins + " " + duelistB.name;
    }

    private String formatPointScore() {
        if (duelistA == null) return "0 - 0";
        if (duelistB == null) return duelistA.pointWins + "/" + settings.getPointsPerRound();
        return duelistA.pointWins + " - " + duelistB.pointWins;
    }

    private void broadcast(MinecraftServer server, Component msg) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            sp.sendSystemMessage(msg);
        }
    }

    private void broadcastScoreTitle(MinecraftServer server, String title, String subtitle) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            SoundHelper.sendTitle(
                    sp,
                    Component.literal(title).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal(subtitle).withStyle(ChatFormatting.AQUA),
                    3, 30, 6
            );
        }
    }

    private void playToAll(MinecraftServer server, net.minecraft.sounds.SoundEvent sound, float vol, float pitch) {
        for (ServerPlayer sp : getOnlineParticipants(server)) {
            SoundHelper.play(sp, sound, vol, pitch);
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
