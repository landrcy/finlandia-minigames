package io.github.landrcy.finlandia.classtrees;

import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PlayerStateStore;
import io.github.landrcy.finlandia.core.SoundHelper;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.HubItems;
import io.github.landrcy.finlandia.mixin.MannequinAccessor;
import io.github.landrcy.finlandia.network.ServerHudSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Class Trees</b> — 5 Color-Themed Classes × 3-Tier Branching Evolution Trees (35 Kits total!)
 * with permanent saved progression, authentic vanilla-style custom weapon models, a 5-wing floating Sky Hall
 * directly above a multi-zone FFA battleground, 35 signature Right-Click abilities, a 1v1 Duel Pad,
 * and smart solo-friendly Arena Challengers!
 */
public final class ClassTreesGame implements FinlandiaGame {

    private static final String TAG_CT_ITEM = "finlandia_ct_item";
    private static final String ID_TREE_TOME = "ct_tree_tome";
    private static final String ID_PRIMARY_WEAPON = "ct_primary";
    private static final String ID_SECONDARY_WEAPON = "ct_secondary";
    private static final String TAG_BOT_CHALLENGER = "finlandia_ct_challenger";
    private static final String TAG_WRAITH_PREFIX = "finlandia_ct_wraith_";

    private static final class SnareTrap {
        final UUID ownerId;
        final Vec3 pos;
        int ticksRemaining;

        SnareTrap(UUID ownerId, Vec3 pos, int ticks) {
            this.ownerId = ownerId;
            this.pos = pos;
            this.ticksRemaining = ticks;
        }
    }

    private static final class SummonedWraith {
        final UUID ownerId;
        final UUID entityId;
        int ticksRemaining;

        SummonedWraith(UUID ownerId, UUID entityId, int ticks) {
            this.ownerId = ownerId;
            this.entityId = entityId;
            this.ticksRemaining = ticks;
        }
    }

    private final PlayerStateStore sharedStates;
    private final ClassTreeStore store = new ClassTreeStore();
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> inArena = new LinkedHashSet<>();
    private final Map<UUID, Long> dropSafeUntilTick = new HashMap<>();
    private final Map<UUID, Long> parryUntilTick = new HashMap<>();
    private final Map<UUID, Long> bobWeaveUntilTick = new HashMap<>();
    private final Map<UUID, Integer> champComboCount = new HashMap<>();
    private final Map<UUID, UUID> lastDamager = new HashMap<>();
    private final Map<UUID, Long> lastDamagedTick = new HashMap<>();

    // Sky Hall NPCs (5 Class Masters + 1 Duel Master)
    private final Map<ClassBranch, UUID> classNpcIds = new EnumMap<>(ClassBranch.class);
    private final Map<UUID, ClassBranch> npcToBranch = new HashMap<>();
    private UUID duelNpcId = null;

    // 1v1 Duel state
    private UUID duelPlayerA = null;
    private UUID duelPlayerB = null;
    private int duelCountdownTicks = 0;
    private boolean duelActive = false;

    // Solo-friendly Arena Challengers + Active Traps & Wraiths
    private final List<UUID> arenaChallengers = new ArrayList<>();
    private final List<SnareTrap> activeTraps = new ArrayList<>();
    private final List<SummonedWraith> activeWraiths = new ArrayList<>();
    private final Random rng = new Random();
    private long serverTick = 0L;

    public ClassTreesGame(PlayerStateStore sharedStates) {
        this.sharedStates = sharedStates;
    }

    public ClassTreeStore getStore() {
        return store;
    }

    @Override
    public String id() {
        return "classtrees";
    }

    @Override
    public String displayName() {
        return "Class Trees";
    }

    @Override
    public String shortDescription() {
        return "5 Classes × 3-Tier Branching Evolution Trees (35 Kits!)";
    }

    @Override
    public List<String> menuLore() {
        return List.of(
                "5 Colored Wings: Sword, Archer, Axe, Magic & Brawler!",
                "35 branching kits with vanilla-style custom weapons!",
                "Permanent kill unlocks (3 & 10 kills) + Prestige Stars",
                "Drop-in FFA Arena right below the Sky Hall + 1v1 Duel Pad!"
        );
    }

    @Override
    public Item menuIcon() {
        return Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE;
    }

    @Override
    public int getParticipantCount() {
        return participants.size();
    }

    @Override
    public String getStatusBadge() {
        return participants.isEmpty() ? "OPEN" : "FIGHTING (" + participants.size() + ")";
    }

    @Override
    public boolean isParticipant(UUID uuid) {
        return participants.contains(uuid);
    }

    @Override
    public boolean isActive() {
        return !participants.isEmpty();
    }

    @Override
    public boolean join(ServerPlayer player, MinecraftServer server) {
        store.ensureLoaded();
        sharedStates.captureIfAbsent(player);
        participants.add(player.getUUID());
        inArena.remove(player.getUUID());

        ServerLevel level = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.CLASS_TREES_DIMENSION);
        ClassTreeArenaBuilder.ensureBuilt(level);
        ensureSkyHallNpcs(level);

        sendPlayerToSkyHall(player, level);

        ClassKit kit = store.getOrCreate(player.getUUID()).getSelectedKit();
        SoundHelper.sendTitle(
                player,
                Component.literal("✦ CLASS TREES ✦").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("5 Classes • 35 Branching Kits • Jump Down to Fight!").withStyle(ChatFormatting.AQUA),
                5, 55, 10
        );
        SoundHelper.play(player, SoundEvents.BEACON_ACTIVATE, 0.7f, 1.35f);
        player.sendSystemMessage(Component.literal("[Class Trees] ")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("Equipped: ")
                        .withStyle(ChatFormatting.GRAY))
                .append(Component.literal(kit.displayName + " (" + kit.branch.displayName + " T" + kit.tier + ")")
                        .withStyle(kit.branch.color, ChatFormatting.BOLD))
                .append(Component.literal(" — Walk to any of the 5 colored wings or right-click your Class Tree Tome to evolve, then jump down the center shaft to fight!")
                        .withStyle(ChatFormatting.GRAY)));
        return true;
    }

    @Override
    public void leave(ServerPlayer player, MinecraftServer server, boolean silent) {
        cleanupPlayerRuntime(player, server);
        participants.remove(player.getUUID());
        if (!silent) {
            player.sendSystemMessage(Component.literal("Left Class Trees (your kills & unlocks are permanently saved!).")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void leaveForWarp(ServerPlayer player, MinecraftServer server) {
        cleanupPlayerRuntime(player, server);
        participants.remove(player.getUUID());
    }

    private void cleanupPlayerRuntime(ServerPlayer player, MinecraftServer server) {
        UUID id = player.getUUID();
        inArena.remove(id);
        dropSafeUntilTick.remove(id);
        parryUntilTick.remove(id);
        bobWeaveUntilTick.remove(id);
        champComboCount.remove(id);
        lastDamager.remove(id);
        lastDamagedTick.remove(id);
        resetPlayerAttributes(player);
        player.removeAllEffects();

        if (id.equals(duelPlayerA) || id.equals(duelPlayerB)) {
            UUID otherId = id.equals(duelPlayerA) ? duelPlayerB : duelPlayerA;
            endDuelAbruptly(server, otherId);
        }
    }

    @Override
    public boolean startFromLobby(ServerPlayer starter, MinecraftServer server) {
        dropPlayerIntoArena(starter);
        return true;
    }

    @Override
    public void openLobbyConfig(ServerPlayer player) {
        ClassTreeMenu.open(player, this, null);
    }

    @Override
    public void forceStop(MinecraftServer server) {
        for (UUID uuid : new ArrayList<>(participants)) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) {
                resetPlayerAttributes(sp);
            }
        }
        participants.clear();
        inArena.clear();
        duelPlayerA = null;
        duelPlayerB = null;
        duelActive = false;
        duelCountdownTicks = 0;
    }

    // --- Public Kit Selection & Arena Drop ---

    public void selectKit(ServerPlayer player, ClassKit kit) {
        store.setSelectedKit(player.getUUID(), kit);
        SoundHelper.sendActionBar(player,
                Component.literal("✦ Selected " + kit.displayName + " [" + kit.branch.displayName + " T" + kit.tier + "] — Jump down to fight!")
                        .withStyle(kit.branch.color, ChatFormatting.BOLD));
        if (!inArena.contains(player.getUUID())) {
            giveSkyHallHotbar(player, kit);
        }
    }

    public void dropPlayerIntoArena(ServerPlayer player) {
        if (player.level() instanceof ServerLevel level) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            double r = 2.0 + rng.nextDouble() * 3.0;
            player.teleportTo(level, Math.cos(ang) * r + 0.5, ClassTreeArenaBuilder.LOBBY_Y - 5.0, Math.sin(ang) * r + 0.5,
                    Set.of(), player.getYRot(), 15.0f, true);
            enterFfaArena(player);
        }
    }

    private void sendPlayerToSkyHall(ServerPlayer player, ServerLevel level) {
        inArena.remove(player.getUUID());
        parryUntilTick.remove(player.getUUID());
        bobWeaveUntilTick.remove(player.getUUID());
        champComboCount.remove(player.getUUID());
        lastDamager.remove(player.getUUID());
        lastDamagedTick.remove(player.getUUID());

        sharedStates.prepareClean(player, GameType.ADVENTURE);
        resetPlayerAttributes(player);
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(10.0f);

        Vec3 spawn = ClassTreeArenaBuilder.getLobbySpawn();
        player.teleportTo(level, spawn.x, spawn.y, spawn.z, Set.of(), 180.0f, 0.0f, true);
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));

        ClassKit kit = store.getOrCreate(player.getUUID()).getSelectedKit();
        giveSkyHallHotbar(player, kit);
    }

    private void giveSkyHallHotbar(ServerPlayer player, ClassKit kit) {
        player.getInventory().clearContent();

        // Slot 0: Class Tree Tome (Opens 5-class 35-kit interactive visual tree GUI!)
        ItemStack tome = new ItemStack(Items.NETHER_STAR);
        tome.set(DataComponents.CUSTOM_NAME, Component.literal("✦ Class Evolution Tree")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        tome.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Right-Click to view all 5 Classes & 35 branching kits!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                Component.literal("Current Kit: " + kit.displayName).withStyle(s -> s.withItalic(false).withColor(kit.branch.color))
        )));
        tagItem(tome, ID_TREE_TOME);
        player.getInventory().setItem(0, tome);

        // Slot 4: Preview of your Equipped Kit's Custom Vanilla Weapon!
        player.getInventory().setItem(4, buildPrimaryWeapon(kit, player.level().registryAccess()));
        if (kit.branch == ClassBranch.BRAWLER) {
            player.setItemSlot(EquipmentSlot.OFFHAND, buildOffhandGlove(kit));
        }

        // Slot 8: Return to Hub Bed
        player.getInventory().setItem(8, HubItems.createReturnHubBed());
        player.containerMenu.broadcastChanges();
    }

    private void enterFfaArena(ServerPlayer player) {
        UUID id = player.getUUID();
        inArena.add(id);
        dropSafeUntilTick.put(id, serverTick + 80L); // 4s fall-damage immunity on drop!

        ClassKit kit = store.getOrCreate(id).getSelectedKit();
        equipBattleKit(player, kit);

        SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_STRONG, 0.85f, 1.15f);
        SoundHelper.sendActionBar(player,
                Component.literal("⚔ " + kit.displayName + " (" + kit.branch.displayName + " T" + kit.tier + ") — RMB: " + kit.abilityName + "!")
                        .withStyle(kit.branch.color, ChatFormatting.BOLD));
    }

    private void equipBattleKit(ServerPlayer player, ClassKit kit) {
        player.getInventory().clearContent();
        player.removeAllEffects();
        var reg = player.level().registryAccess();

        // 1. Primary custom vanilla-style weapon (Slot 0)
        player.getInventory().setItem(0, buildPrimaryWeapon(kit, reg));

        // 2. Secondary Bow/Crossbow (Slot 1) + 64 Auto-Replenishing Arrows for Archers
        if (kit.secondaryItem != null) {
            player.getInventory().setItem(1, buildSecondaryWeapon(kit, reg));
            player.getInventory().setItem(9, new ItemStack(Items.ARROW, 64));
        }

        // 3. Starter Golden Apple (Slot 2)
        player.getInventory().setItem(2, new ItemStack(Items.GOLDEN_APPLE, 1));

        // 4. Offhand Shield for Shield kits, or matching left-knuckle 3D gauntlet for all Brawler kits!
        if (kit.hasShield) {
            ItemStack shield = new ItemStack(Items.SHIELD);
            shield.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
            player.setItemSlot(EquipmentSlot.OFFHAND, shield);
        } else if (kit.branch == ClassBranch.BRAWLER) {
            player.setItemSlot(EquipmentSlot.OFFHAND, buildOffhandGlove(kit));
        }

        // 5. Full Iron Armor Baseline (with optional Prot I/II or Diamond Chestplate on Tanks!)
        equipArmor(player, kit, reg);

        // 6. Apply Kit Attributes (Max HP, Reach Bonus, Knockback Resistance)
        resetPlayerAttributes(player);
        setBaseAttr(player, Attributes.MAX_HEALTH, 20.0 + kit.maxHpBonus);
        setBaseAttr(player, Attributes.ENTITY_INTERACTION_RANGE, Math.max(1.85, 3.0 + kit.reachBonus));
        if (kit == ClassKit.AXE_JUGGERNAUT || kit == ClassKit.BRAWLER_TITANFIST) {
            setBaseAttr(player, Attributes.KNOCKBACK_RESISTANCE, 0.45);
        }
        if (kit == ClassKit.BRAWLER_MONK) {
            setBaseAttr(player, Attributes.SAFE_FALL_DISTANCE, 64.0);
        }
        player.setHealth(player.getMaxHealth());

        // 7. Passive Speed / Jump / Fire Immunity buffs
        applyKitPassives(player, kit);

        player.containerMenu.broadcastChanges();
    }

    private void applyKitPassives(ServerPlayer player, ClassKit kit) {
        if (kit.speedAmp > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 600, kit.speedAmp - 1, true, false));
        }
        if (kit.jumpAmp > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 20 * 600, kit.jumpAmp - 1, true, false));
        }
        if (kit == ClassKit.MAGIC_PYROMANCER) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 600, 0, true, false));
        }
    }

    private ItemStack buildPrimaryWeapon(ClassKit kit, net.minecraft.core.RegistryAccess reg) {
        ItemStack stack = new ItemStack(kit.primaryItem);
        stack.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        if (kit.primaryModel != null) {
            stack.set(DataComponents.ITEM_MODEL, FinlandiaMod.id(kit.primaryModel));
        }
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(kit.displayName)
                .withStyle(s -> s.withItalic(false).withColor(kit.branch.color).withBold(true)));

        // Exact vanilla-formula attribute modifiers (base player dmg = 1.0, base player attack speed = 4.0)
        ItemAttributeModifiers.Builder attrs = ItemAttributeModifiers.builder();
        attrs.add(
                Attributes.ATTACK_DAMAGE,
                new AttributeModifier(FinlandiaMod.id("ct_dmg"), kit.attackDamage - 1.0, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND
        );
        attrs.add(
                Attributes.ATTACK_SPEED,
                new AttributeModifier(FinlandiaMod.id("ct_spd"), kit.attackSpeed - 4.0, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND
        );
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attrs.build());

        // Optional authentic vanilla knockback enchantment on Timber Lumberjack & Titanfist
        if (kit == ClassKit.AXE_LUMBERJACK || kit == ClassKit.BRAWLER_TITANFIST) {
            var enchReg = reg.lookupOrThrow(Registries.ENCHANTMENT);
            stack.enchant(enchReg.getOrThrow(Enchantments.KNOCKBACK), 2);
        }

        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal(kit.description).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("RMB Ability: " + kit.abilityName).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)),
                Component.literal(kit.abilityDescription).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        tagItem(stack, ID_PRIMARY_WEAPON);
        return stack;
    }

    private ItemStack buildOffhandGlove(ClassKit kit) {
        ItemStack stack = new ItemStack(kit.primaryItem);
        stack.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        if (kit.primaryModel != null) {
            stack.set(DataComponents.ITEM_MODEL, FinlandiaMod.id(kit.primaryModel));
        }
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(kit.displayName + " (Left)")
                .withStyle(s -> s.withItalic(false).withColor(kit.branch.color).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Matching left-knuckle 3D gauntlet!").withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))
        )));
        return stack;
    }

    private ItemStack buildSecondaryWeapon(ClassKit kit, net.minecraft.core.RegistryAccess reg) {
        ItemStack stack = new ItemStack(kit.secondaryItem);
        stack.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        if (kit.secondaryModel != null) {
            stack.set(DataComponents.ITEM_MODEL, FinlandiaMod.id(kit.secondaryModel));
        }
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(kit.displayName + " Bow")
                .withStyle(s -> s.withItalic(false).withColor(kit.branch.color).withBold(true)));
        var enchReg = reg.lookupOrThrow(Registries.ENCHANTMENT);
        if (kit == ClassKit.ARCHER_MARKSMAN) {
            stack.enchant(enchReg.getOrThrow(Enchantments.POWER), 2);
        } else if (kit == ClassKit.ARCHER_SNIPER) {
            stack.enchant(enchReg.getOrThrow(Enchantments.POWER), 3);
        } else if (kit == ClassKit.ARCHER_ARBALIST) {
            stack.enchant(enchReg.getOrThrow(Enchantments.QUICK_CHARGE), 2);
            stack.enchant(enchReg.getOrThrow(Enchantments.PIERCING), 2);
        } else if (kit == ClassKit.ARCHER_RANGER || kit == ClassKit.ARCHER_SCOUT || kit == ClassKit.ARCHER_TRAPPER) {
            stack.enchant(enchReg.getOrThrow(Enchantments.POWER), 1);
        }
        tagItem(stack, ID_SECONDARY_WEAPON);
        return stack;
    }

    private void equipArmor(ServerPlayer player, ClassKit kit, net.minecraft.core.RegistryAccess reg) {
        ItemStack helm = new ItemStack(Items.IRON_HELMET);
        ItemStack chest = new ItemStack(kit.diamondChest ? Items.DIAMOND_CHESTPLATE : Items.IRON_CHESTPLATE);
        ItemStack legs = new ItemStack(Items.IRON_LEGGINGS);
        ItemStack boots = new ItemStack(Items.IRON_BOOTS);
        var enchReg = reg.lookupOrThrow(Registries.ENCHANTMENT);
        for (ItemStack piece : new ItemStack[]{helm, chest, legs, boots}) {
            piece.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
            if (kit.armorProtLevel > 0) {
                piece.enchant(enchReg.getOrThrow(Enchantments.PROTECTION), kit.armorProtLevel);
            }
        }
        player.setItemSlot(EquipmentSlot.HEAD, helm);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, boots);
    }

    private static void resetPlayerAttributes(ServerPlayer player) {
        setBaseAttr(player, Attributes.MAX_HEALTH, 20.0);
        setBaseAttr(player, Attributes.ENTITY_INTERACTION_RANGE, 3.0);
        setBaseAttr(player, Attributes.KNOCKBACK_RESISTANCE, 0.0);
        setBaseAttr(player, Attributes.SAFE_FALL_DISTANCE, 3.0);
    }

    private static void setBaseAttr(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double val) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(val);
        }
    }

    // --- Main Server Tick ---

    @Override
    public void tick(MinecraftServer server) {
        if (participants.isEmpty()) return;
        serverTick++;

        ServerLevel level = FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.CLASS_TREES_DIMENSION);
        List<ServerPlayer> online = new ArrayList<>();
        List<UUID> stale = new ArrayList<>();

        for (UUID uuid : participants) {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp == null || sp.hasDisconnected() || sp.isRemoved()) {
                stale.add(uuid);
                continue;
            }
            online.add(sp);
            sp.getFoodData().setFoodLevel(20);
            sp.getFoodData().setSaturation(10.0f);

            // Detect jumping down from the floating Sky Hall into the FFA battleground!
            boolean currentlyInArena = inArena.contains(uuid);
            if (!currentlyInArena && sp.getY() < ClassTreeArenaBuilder.LOBBY_Y - 4.0) {
                enterFfaArena(sp);
            }

            // Void safety net — credit last attacker if knocked off while fighting!
            if (sp.getY() < ClassTreeArenaBuilder.ARENA_Y - 18.0) {
                if (currentlyInArena) {
                    handlePlayerDefeat(sp, level.damageSources().fellOutOfWorld(), level, server);
                } else {
                    sendPlayerToSkyHall(sp, level);
                }
                continue;
            }

            // Keep Archer arrows topped up cleanly
            if (currentlyInArena && serverTick % 40L == 0L) {
                ClassKit kit = store.getOrCreate(uuid).getSelectedKit();
                if (kit.secondaryItem != null && sp.getInventory().countItem(Items.ARROW) < 16) {
                    sp.getInventory().add(new ItemStack(Items.ARROW, 32));
                }
                applyKitPassives(sp, kit);
            }

            // Check perimeter Launch Pads inside FFA Arena!
            if (currentlyInArena && !duelActive && sp.onGround()) {
                for (Vec3 pad : ClassTreeArenaBuilder.getLaunchPadCenters()) {
                    if (sp.position().distanceToSqr(pad) <= 2.4 * 2.4) {
                        Vec3 towardCenter = new Vec3(-sp.getX(), 0.0, -sp.getZ()).normalize();
                        sp.setDeltaMovement(towardCenter.x * 1.15, 0.92, towardCenter.z * 1.15);
                        sp.syncVelocity = true;
                        sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
                        dropSafeUntilTick.put(uuid, serverTick + 60L);
                        SoundHelper.play(sp, SoundEvents.SLIME_JUMP, 0.9f, 1.25f);
                        level.sendParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY() + 0.2, sp.getZ(), 10, 0.35, 0.1, 0.35, 0.05);
                        break;
                    }
                }
            }
        }
        participants.removeAll(stale);

        // 1v1 Duel Pad Check
        tickDuelPad(level, server, online);

        // Tick Active Snare Traps & Necromancer Soul Wraiths
        tickTraps(level);
        tickWraiths(level);

        // Keep Sky Hall NPCs & Solo-Friendly Arena Challengers alive
        if (serverTick % 60L == 0L) {
            ensureSkyHallNpcs(level);
            ensureArenaChallengers(level, online);
        }
    }

    // --- 1v1 Duel Pad & Pit ---

    private void tickDuelPad(ServerLevel level, MinecraftServer server, List<ServerPlayer> online) {
        if (duelActive) {
            ServerPlayer a = duelPlayerA != null ? server.getPlayerList().getPlayer(duelPlayerA) : null;
            ServerPlayer b = duelPlayerB != null ? server.getPlayerList().getPlayer(duelPlayerB) : null;
            if (a == null || b == null || !participants.contains(duelPlayerA) || !participants.contains(duelPlayerB)) {
                endDuelAbruptly(server, a != null ? duelPlayerA : duelPlayerB);
            }
            return;
        }

        List<ServerPlayer> onPad = new ArrayList<>();
        for (ServerPlayer sp : online) {
            if (!inArena.contains(sp.getUUID()) && ClassTreeArenaBuilder.isOnDuelPad(sp.position())) {
                onPad.add(sp);
            }
        }

        if (onPad.size() < 2) {
            duelCountdownTicks = 0;
            if (onPad.size() == 1 && serverTick % 20L == 0L) {
                SoundHelper.sendActionBar(onPad.get(0),
                        Component.literal("⚔ 1v1 DUEL PAD — Waiting for 1 opponent to step onto the Gold Pad...")
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
            return;
        }

        ServerPlayer pA = onPad.get(0);
        ServerPlayer pB = onPad.get(1);
        duelCountdownTicks++;
        if (duelCountdownTicks == 1 || duelCountdownTicks == 21 || duelCountdownTicks == 41) {
            int sec = 3 - (duelCountdownTicks / 20);
            for (ServerPlayer sp : List.of(pA, pB)) {
                SoundHelper.sendTitle(sp,
                        Component.literal("⚔ 1v1 DUEL IN " + sec + "...").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal(pA.getName().getString() + " vs " + pB.getName().getString()).withStyle(ChatFormatting.YELLOW),
                        2, 18, 4);
                SoundHelper.play(sp, SoundEvents.NOTE_BLOCK_PLING.value(), 0.9f, 1.0f + (3 - sec) * 0.2f);
            }
        }
        if (duelCountdownTicks >= 60) {
            duelCountdownTicks = 0;
            duelPlayerA = pA.getUUID();
            duelPlayerB = pB.getUUID();
            duelActive = true;

            Vec3 sa = ClassTreeArenaBuilder.getDuelSpawnA();
            Vec3 sb = ClassTreeArenaBuilder.getDuelSpawnB();
            pA.teleportTo(level, sa.x, sa.y, sa.z, Set.of(), -90.0f, 0.0f, true);
            pB.teleportTo(level, sb.x, sb.y, sb.z, Set.of(), 90.0f, 0.0f, true);
            inArena.add(duelPlayerA);
            inArena.add(duelPlayerB);
            equipBattleKit(pA, store.getOrCreate(duelPlayerA).getSelectedKit());
            equipBattleKit(pB, store.getOrCreate(duelPlayerB).getSelectedKit());

            for (ServerPlayer sp : List.of(pA, pB)) {
                SoundHelper.sendTitle(sp,
                        Component.literal("FIGHT!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                        Component.literal("Winner gets +2 Bonus Class Kills!").withStyle(ChatFormatting.GOLD),
                        3, 28, 6);
                SoundHelper.play(sp, SoundEvents.ENDER_DRAGON_GROWL, 0.6f, 1.3f);
            }
        }
    }

    private void endDuelAbruptly(MinecraftServer server, UUID survivorId) {
        duelActive = false;
        duelPlayerA = null;
        duelPlayerB = null;
        duelCountdownTicks = 0;
        if (survivorId != null) {
            ServerPlayer sp = server.getPlayerList().getPlayer(survivorId);
            if (sp != null && participants.contains(survivorId)) {
                sendPlayerToSkyHall(sp, FinlandiaWorlds.getDimensionLevel(server, FinlandiaWorlds.CLASS_TREES_DIMENSION));
            }
        }
    }

    // --- Sky Hall Class Master NPCs & Solo-Friendly Arena Challengers ---

    private void ensureSkyHallNpcs(ServerLevel level) {
        for (ClassBranch branch : ClassBranch.values()) {
            UUID existingId = classNpcIds.get(branch);
            Entity existing = existingId != null ? level.getEntity(existingId) : null;
            if (existing != null && existing.isAlive()) {
                continue;
            }
            if (existingId != null) {
                npcToBranch.remove(existingId);
            }
            Mannequin npc = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.COMMAND);
            if (npc == null) continue;
            Vec3 pos = ClassTreeArenaBuilder.getWingNpcPos(branch);
            // Face cleanly toward the center of the Sky Hall (0, 0)
            float faceYaw = (float) (Math.atan2(pos.x, -pos.z) * (180.0 / Math.PI));
            npc.setPos(pos.x, pos.y, pos.z);
            npc.setYRot(faceYaw);
            npc.setYHeadRot(faceYaw);
            npc.setYBodyRot(faceYaw);
            npc.addTag("finlandia_ct_npc");
            MannequinAccessor acc = (MannequinAccessor) npc;
            acc.finlandia$setHideDescription(true);
            acc.finlandia$setImmovable(true);
            npc.setCustomName(Component.literal("✦ " + branch.displayName.toUpperCase() + " TREE ✦")
                    .withStyle(branch.color, ChatFormatting.BOLD));
            npc.setCustomNameVisible(true);

            // Showcase each class's iconic custom vanilla weapon!
            ClassKit showcase = switch (branch) {
                case SWORD -> ClassKit.SWORD_GREATSWORD;
                case ARCHER -> ClassKit.ARCHER_SNIPER;
                case AXE -> ClassKit.AXE_EXECUTIONER;
                case MAGIC -> ClassKit.MAGIC_PYROMANCER;
                case BRAWLER -> ClassKit.BRAWLER_HEAVYWEIGHT;
            };
            ItemStack held = showcase.secondaryItem != null
                    ? buildSecondaryWeapon(showcase, level.registryAccess())
                    : buildPrimaryWeapon(showcase, level.registryAccess());
            npc.setItemSlot(EquipmentSlot.MAINHAND, held);
            if (branch == ClassBranch.BRAWLER) {
                npc.setItemSlot(EquipmentSlot.OFFHAND, buildOffhandGlove(showcase));
            }
            npc.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            npc.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            npc.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            npc.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));

            level.addFreshEntity(npc);
            classNpcIds.put(branch, npc.getUUID());
            npcToBranch.put(npc.getUUID(), branch);
        }

        // Duel Master NPC beside the South Gold Duel Pad
        Entity dNpc = duelNpcId != null ? level.getEntity(duelNpcId) : null;
        if (dNpc == null || !dNpc.isAlive()) {
            Mannequin npc = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.COMMAND);
            if (npc != null) {
                npc.setPos(3.5, ClassTreeArenaBuilder.LOBBY_Y + 1.0, 19.5);
                npc.setYRot(90.0f);
                npc.setYHeadRot(90.0f);
                npc.setYBodyRot(90.0f);
                npc.addTag("finlandia_ct_npc");
                ((MannequinAccessor) npc).finlandia$setHideDescription(true);
                ((MannequinAccessor) npc).finlandia$setImmovable(true);
                npc.setCustomName(Component.literal("⚔ 1v1 DUEL PAD ⚔").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                npc.setCustomNameVisible(true);
                npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
                npc.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
                level.addFreshEntity(npc);
                duelNpcId = npc.getUUID();
            }
        }
    }

    private void ensureArenaChallengers(ServerLevel level, List<ServerPlayer> online) {
        arenaChallengers.removeIf(id -> {
            Entity e = level.getEntity(id);
            return e == null || !e.isAlive();
        });
        int realArenaFighters = 0;
        for (ServerPlayer sp : online) {
            if (inArena.contains(sp.getUUID()) && !ClassTreeArenaBuilder.isInDuelPit(sp.position())) {
                realArenaFighters++;
            }
        }
        // Keep 4 sparring Challengers active when solo/small lobby so players can ALWAYS grind & evolve!
        int desired = realArenaFighters >= 3 ? 0 : 4;
        if (arenaChallengers.size() >= desired) return;

        String[] names = {"⚔ Crimson Challenger", "🏹 Emerald Challenger", "🪓 Amber Challenger", "🥊 Cyan Challenger"};
        ChatFormatting[] cols = {ChatFormatting.RED, ChatFormatting.GREEN, ChatFormatting.GOLD, ChatFormatting.AQUA};
        Item[] weapons = {Items.IRON_SWORD, Items.STONE_SWORD, Items.IRON_AXE, Items.IRON_INGOT};
        double[][] spots = {{14, -14}, {-14, -14}, {14, 14}, {-14, 14}};

        for (int i = arenaChallengers.size(); i < desired; i++) {
            Zombie bot = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
            if (bot == null) continue;
            int idx = i % 4;
            bot.setPos(spots[idx][0] + 0.5, ClassTreeArenaBuilder.ARENA_Y + 1.0, spots[idx][1] + 0.5);
            bot.setCustomName(Component.literal(names[idx]).withStyle(cols[idx], ChatFormatting.BOLD));
            bot.setCustomNameVisible(true);
            bot.addTag(TAG_BOT_CHALLENGER);
            bot.setPersistenceRequired();
            if (idx == 3) {
                bot.setItemSlot(EquipmentSlot.MAINHAND, buildOffhandGlove(ClassKit.BRAWLER_STARTER));
                bot.setItemSlot(EquipmentSlot.OFFHAND, buildOffhandGlove(ClassKit.BRAWLER_STARTER));
                bot.setDropChance(EquipmentSlot.OFFHAND, 0.0f);
            } else {
                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapons[idx]));
            }
            bot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            bot.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            bot.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            bot.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
            bot.setDropChance(EquipmentSlot.HEAD, 0.0f);
            bot.setDropChance(EquipmentSlot.CHEST, 0.0f);
            bot.setDropChance(EquipmentSlot.LEGS, 0.0f);
            bot.setDropChance(EquipmentSlot.FEET, 0.0f);
            var hpAttr = bot.getAttribute(Attributes.MAX_HEALTH);
            if (hpAttr != null) hpAttr.setBaseValue(20.0);
            bot.setHealth(20.0f);
            level.addFreshEntity(bot);
            arenaChallengers.add(bot.getUUID());
        }
    }

    // --- Event Callbacks ---

    @Override
    public InteractionResult onUseEntity(ServerPlayer player, Entity target) {
        if (!participants.contains(player.getUUID()) || target == null) {
            return InteractionResult.PASS;
        }
        ClassBranch branch = npcToBranch.get(target.getUUID());
        if (branch != null) {
            ClassTreeMenu.open(player, this, branch);
            return InteractionResult.SUCCESS;
        }
        if (target.getUUID().equals(duelNpcId)) {
            player.sendSystemMessage(Component.literal("⚔ Step onto the Gold 1v1 Duel Pad with another player to start a 1v1 duel (+2 Bonus Class Kills to winner)!")
                    .withStyle(ChatFormatting.GOLD));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onUseItem(ServerPlayer player, InteractionHand hand) {
        if (!participants.contains(player.getUUID())) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);

        if (HubItems.ID_RETURN_HUB.equals(HubItems.getItemId(stack))) {
            var server = player.level().getServer();
            if (server != null) {
                FinlandiaMod.getArcadeManager().sendToHub(player, server);
            }
            return InteractionResult.SUCCESS;
        }

        String tag = getItemTag(stack);
        if (ID_TREE_TOME.equals(tag)) {
            ClassTreeMenu.open(player, this, null);
            return InteractionResult.SUCCESS;
        }

        if (ID_PRIMARY_WEAPON.equals(tag) && inArena.contains(player.getUUID())) {
            if (player.getCooldowns().isOnCooldown(stack)) {
                return InteractionResult.FAIL;
            }
            ClassKit kit = store.getOrCreate(player.getUUID()).getSelectedKit();
            if (player.level() instanceof ServerLevel sl) {
                triggerKitAbility(sl, player, kit, stack);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult onAttackEntity(ServerPlayer player, Entity target) {
        if (!participants.contains(player.getUUID())) return InteractionResult.PASS;
        // Protect Sky Hall NPCs & Sky Hall safe zone
        if (npcToBranch.containsKey(target.getUUID()) || target.getUUID().equals(duelNpcId)) {
            ClassBranch b = npcToBranch.get(target.getUUID());
            if (b != null) ClassTreeMenu.open(player, this, b);
            return InteractionResult.FAIL;
        }
        if (!inArena.contains(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        if (target instanceof ServerPlayer victim && !inArena.contains(victim.getUUID())) {
            return InteractionResult.FAIL;
        }

        // Apply active melee passives (Assassin Backstab, Berserker Low-HP Fury, Champion 4th-hit KO Crit!)
        if (target instanceof LivingEntity victim && player.level() instanceof ServerLevel sl) {
            recordDamageCredit(victim, player);
            ClassKit kit = store.getOrCreate(player.getUUID()).getSelectedKit();
            if (kit == ClassKit.SWORD_ASSASSIN) {
                Vec3 toVictim = victim.position().subtract(player.position()).multiply(1, 0, 1);
                Vec3 victimLook = victim.getLookAngle().multiply(1, 0, 1);
                if (toVictim.lengthSqr() > 0.01 && victimLook.lengthSqr() > 0.01
                        && toVictim.normalize().dot(victimLook.normalize()) > 0.35) {
                    victim.hurtServer(sl, sl.damageSources().playerAttack(player), 3.5f);
                    sl.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 10, 0.3, 0.3, 0.3, 0.15);
                    SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.9f, 1.45f);
                }
            } else if (kit == ClassKit.AXE_BERSERKER) {
                float missingRatio = Mth.clamp(1.0f - (player.getHealth() / player.getMaxHealth()), 0.0f, 1.0f);
                if (missingRatio > 0.15f) {
                    victim.hurtServer(sl, sl.damageSources().playerAttack(player), 3.5f * missingRatio);
                    sl.sendParticles(new DustParticleOptions(0xEF4444, 1.1f), victim.getX(), victim.getY(0.5), victim.getZ(), 6, 0.25, 0.25, 0.25, 0.02);
                }
            } else if (kit == ClassKit.BRAWLER_CHAMPION) {
                int count = champComboCount.getOrDefault(player.getUUID(), 0) + 1;
                if (count >= 4) {
                    champComboCount.put(player.getUUID(), 0);
                    victim.hurtServer(sl, sl.damageSources().playerAttack(player), 4.5f);
                    Vec3 kb = victim.position().subtract(player.position()).multiply(1, 0, 1);
                    if (kb.lengthSqr() > 0.01) {
                        Vec3 d = kb.normalize();
                        victim.push(d.x * 0.75, 0.45, d.z * 0.75);
                    }
                    sl.sendParticles(ParticleTypes.ENCHANTED_HIT, victim.getX(), victim.getY(0.6), victim.getZ(), 16, 0.4, 0.4, 0.4, 0.15);
                    SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_CRIT, 1.0f, 1.25f);
                    SoundHelper.sendActionBar(player, Component.literal("🥊 KNOCKOUT CRIT! (+4.5 DMG)").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                } else {
                    champComboCount.put(player.getUUID(), count);
                }
            }
        }
        return InteractionResult.PASS;
    }

    /**
     * Records damage credit on non-player entities (Arena Challengers!) from arrows, melee, magic, and Soul Wraiths
     * so indirect kills (burn, fall, freeze, Wraiths, void) ALWAYS award class kills!
     */
    public void onLivingDamage(LivingEntity victim, DamageSource source, float amount) {
        if (victim == null || !victim.entityTags().contains(TAG_BOT_CHALLENGER)) return;
        MinecraftServer server = victim.level().getServer();
        ServerPlayer attacker = resolveAttacker(source, server);
        if (attacker != null && participants.contains(attacker.getUUID())) {
            recordDamageCredit(victim, attacker);
        }
    }

    private void recordDamageCredit(LivingEntity victim, ServerPlayer attacker) {
        if (victim == null || attacker == null) return;
        if (victim.getUUID().equals(attacker.getUUID())) return;
        lastDamager.put(victim.getUUID(), attacker.getUUID());
        lastDamagedTick.put(victim.getUUID(), serverTick);
    }

    private ServerPlayer resolveAttacker(DamageSource source, MinecraftServer server) {
        if (source == null) return null;
        Entity e = source.getEntity();
        if (e instanceof ServerPlayer sp) {
            return sp;
        }
        if (e != null && server != null) {
            for (String tag : e.entityTags()) {
                if (tag.startsWith(TAG_WRAITH_PREFIX)) {
                    try {
                        UUID ownerId = UUID.fromString(tag.substring(TAG_WRAITH_PREFIX.length()));
                        ServerPlayer owner = server.getPlayerList().getPlayer(ownerId);
                        if (owner != null) return owner;
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        }
        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile proj && proj.getOwner() instanceof ServerPlayer sp) {
            return sp;
        }
        return null;
    }

    private ServerPlayer resolveKiller(LivingEntity victim, DamageSource source, MinecraftServer server) {
        ServerPlayer direct = resolveAttacker(source, server);
        if (direct != null && !direct.getUUID().equals(victim.getUUID())) {
            return direct;
        }
        if (server != null) {
            UUID lastId = lastDamager.get(victim.getUUID());
            if (lastId != null && !lastId.equals(victim.getUUID())
                    && (serverTick - lastDamagedTick.getOrDefault(victim.getUUID(), 0L)) <= 240L) {
                ServerPlayer sp = server.getPlayerList().getPlayer(lastId);
                if (sp != null) return sp;
            }
        }
        LivingEntity credit = victim.getKillCredit();
        if (credit instanceof ServerPlayer sp && !sp.getUUID().equals(victim.getUUID())) {
            return sp;
        }
        return null;
    }

    @Override
    public boolean onAllowDamage(ServerPlayer victim, DamageSource source, float amount) {
        if (!participants.contains(victim.getUUID())) return true;

        // Sky Hall is 100% safe!
        if (!inArena.contains(victim.getUUID()) || ClassTreeArenaBuilder.isInSkyHall(victim.position())) {
            return false;
        }
        // Drop-in fall immunity & Monk zero fall damage
        if (source.is(DamageTypes.FALL)) {
            if (serverTick <= dropSafeUntilTick.getOrDefault(victim.getUUID(), 0L)) {
                return false;
            }
            if (store.getOrCreate(victim.getUUID()).getSelectedKit() == ClassKit.BRAWLER_MONK) {
                return false;
            }
        }
        // Champion Bob & Weave brief invulnerability
        if (serverTick <= bobWeaveUntilTick.getOrDefault(victim.getUUID(), 0L)) {
            SoundHelper.play(victim, SoundEvents.WIND_CHARGE_BURST.value(), 0.7f, 1.6f);
            return false;
        }
        // Blademaster Parry Riposte!
        if (serverTick <= parryUntilTick.getOrDefault(victim.getUUID(), 0L)) {
            parryUntilTick.remove(victim.getUUID());
            Entity attacker = source.getEntity();
            if (attacker instanceof LivingEntity le && victim.level() instanceof ServerLevel sl) {
                recordDamageCredit(le, victim);
                le.hurtServer(sl, sl.damageSources().playerAttack(victim), 5.5f);
                sl.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 14, 0.4, 0.4, 0.4, 0.15);
            }
            SoundHelper.play(victim, SoundEvents.SHIELD_BLOCK.value(), 1.0f, 1.45f);
            SoundHelper.sendActionBar(victim, Component.literal("⚔ PARRY RIPOSTE! Reflected 5.5 DMG!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            return false;
        }
        // Track last player damager (melee, arrows, magic, Soul Wraiths) for 100% reliable kill credit
        ServerPlayer attacker = resolveAttacker(source, victim.level().getServer());
        if (attacker != null && !attacker.getUUID().equals(victim.getUUID())) {
            recordDamageCredit(victim, attacker);
        }
        return true;
    }

    @Override
    public boolean onAllowDeath(ServerPlayer victim, DamageSource source, float damageAmount) {
        if (!participants.contains(victim.getUUID())) return true;
        MinecraftServer server = victim.level().getServer();
        ServerLevel level = (ServerLevel) victim.level();
        handlePlayerDefeat(victim, source, level, server);
        return false;
    }

    private void handlePlayerDefeat(ServerPlayer victim, DamageSource source, ServerLevel level, MinecraftServer server) {
        ServerPlayer killer = resolveKiller(victim, source, server);

        // Check if this was a 1v1 Duel!
        boolean wasDuel = duelActive && (victim.getUUID().equals(duelPlayerA) || victim.getUUID().equals(duelPlayerB));
        if (wasDuel && server != null) {
            UUID winnerId = victim.getUUID().equals(duelPlayerA) ? duelPlayerB : duelPlayerA;
            ServerPlayer winner = server.getPlayerList().getPlayer(winnerId);
            duelActive = false;
            duelPlayerA = null;
            duelPlayerB = null;
            if (winner != null) {
                store.recordDuelWin(winner.getUUID());
                awardClassKills(winner, 2, victim.getName().getString() + " (1v1 Duel!)");
                SoundHelper.sendTitle(winner,
                        Component.literal("🏆 DUEL VICTORY!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal("+2 Bonus Class Kills!").withStyle(ChatFormatting.GREEN),
                        4, 45, 10);
                sendPlayerToSkyHall(winner, level);
            }
        } else if (killer != null && participants.contains(killer.getUUID())) {
            awardClassKills(killer, 1, victim.getName().getString());
        }

        // Clean respawn right back in the 5-wing Sky Hall!
        SoundHelper.play(victim, SoundEvents.PLAYER_DEATH, 0.8f, 1.0f);
        SoundHelper.sendTitle(victim,
                Component.literal("DEFEATED").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.literal("Pick or evolve your Class Kit in the Sky Hall!").withStyle(ChatFormatting.GRAY),
                4, 36, 8);
        sendPlayerToSkyHall(victim, level);
    }

    @Override
    public void onLivingDeath(LivingEntity entity, DamageSource source, MinecraftServer server) {
        if (entity == null || !entity.entityTags().contains(TAG_BOT_CHALLENGER)) return;
        arenaChallengers.remove(entity.getUUID());
        ServerPlayer killer = resolveKiller(entity, source, server);
        lastDamager.remove(entity.getUUID());
        lastDamagedTick.remove(entity.getUUID());
        if (killer != null && participants.contains(killer.getUUID())) {
            awardClassKills(killer, 1, entity.getName().getString());
        }
    }

    private void awardClassKills(ServerPlayer killer, int count, String victimName) {
        ClassKit kit = store.getOrCreate(killer.getUUID()).getSelectedKit();
        int unlockedTier = store.recordKill(killer.getUUID(), kit, count);
        int classKills = store.getOrCreate(killer.getUUID()).getClassKills(kit.branch);

        // Combat sustain reward on every kill!
        float heal = (kit == ClassKit.MAGIC_NECROMANCER) ? 8.0f : 4.0f;
        killer.heal(heal);
        if (inArena.contains(killer.getUUID())) {
            killer.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 1));
        }

        SoundHelper.play(killer, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.35f);
        killer.sendSystemMessage(Component.literal("[Class Trees] ")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("+" + count + " " + kit.branch.displayName + " Kill! ")
                        .withStyle(kit.branch.color, ChatFormatting.BOLD))
                .append(Component.literal("(" + classKills + " total " + kit.branch.displayName + " kills — defeated " + victimName + ")")
                        .withStyle(ChatFormatting.GRAY)));

        if (unlockedTier == 2 || unlockedTier == 3) {
            SoundHelper.sendTitle(killer,
                    Component.literal("★ TIER " + unlockedTier + " UNLOCKED! ★").withStyle(kit.branch.color, ChatFormatting.BOLD),
                    Component.literal("New " + kit.branch.displayName + " Evolution Branches ready in the Sky Hall!").withStyle(ChatFormatting.YELLOW),
                    5, 55, 12);
            SoundHelper.play(killer, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.15f);
        }
        MinecraftServer srv = killer.level().getServer();
        if (srv != null) {
            FinlandiaMod.getArcadeManager().syncHudToAll(srv);
        }
    }

    // --- All 35 Signature Right-Click Kit Abilities ---

    private void triggerKitAbility(ServerLevel level, ServerPlayer player, ClassKit kit, ItemStack weapon) {
        player.getCooldowns().addCooldown(weapon, kit.abilityCooldownTicks);
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
        flatLook = flatLook.lengthSqr() > 1e-4 ? flatLook.normalize() : new Vec3(0, 0, 1);

        switch (kit) {
            // === SWORD ===
            case SWORD_STARTER -> {
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 50, 0, true, false));
                player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 2.0f));
                SoundHelper.play(player, SoundEvents.SHIELD_BLOCK.value(), 0.9f, 1.3f);
            }
            case SWORD_GREATSWORD -> {
                // Cleave Sweep
                Vec3 center = player.position().add(flatLook.scale(2.4)).add(0, 1.0, 0);
                damageEnemiesInRadius(level, player, center, 3.2, 5.0f, 0.85, 0.30);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 5, 0.9, 0.2, 0.9, 0.0);
                SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 0.75f);
            }
            case SWORD_COLOSSUS -> {
                // Groundbreaker Slam
                Vec3 slam = player.position().add(flatLook.scale(2.6));
                damageEnemiesInRadius(level, player, slam, 4.6, 7.0f, 0.6, 0.65);
                level.sendParticles(ParticleTypes.EXPLOSION, slam.x, slam.y + 0.4, slam.z, 4, 1.4, 0.2, 1.4, 0.0);
                SoundHelper.play(player, SoundEvents.MACE_SMASH_GROUND, 1.0f, 0.85f);
            }
            case SWORD_CRUSADER -> {
                // Aegis Dash
                launchPlayer(player, flatLook.scale(1.35).add(0, 0.22, 0));
                damageEnemiesInRadius(level, player, player.position().add(flatLook.scale(2.2)), 2.8, 4.5f, 0.9, 0.3);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1, true, false));
                SoundHelper.play(player, SoundEvents.SHIELD_BLOCK.value(), 1.0f, 1.15f);
            }
            case SWORD_DUELIST -> {
                // Lunge Thrust
                launchPlayer(player, flatLook.scale(1.3).add(0, 0.16, 0));
                LivingEntity hit = raycastEnemy(level, player, 5.5, 0.8);
                if (hit != null) {
                    recordDamageCredit(hit, player);
                    hit.hurtServer(level, level.damageSources().playerAttack(player), 5.0f);
                    level.sendParticles(ParticleTypes.CRIT, hit.getX(), hit.getY(0.5), hit.getZ(), 10, 0.3, 0.3, 0.3, 0.15);
                }
                SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 1.55f);
            }
            case SWORD_ASSASSIN -> {
                // Shadow Step (6b blink + 1.5s invis)
                Vec3 dest = raycastFreeSpot(level, player, 6.2);
                level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 0.8, player.getZ(), 14, 0.4, 0.5, 0.4, 0.04);
                player.teleportTo(level, dest.x, dest.y, dest.z, Set.of(), player.getYRot(), player.getXRot(), true);
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false));
                SoundHelper.play(player, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.45f);
            }
            case SWORD_BLADEMASTER -> {
                // Parry Riposte (1.0s stance)
                parryUntilTick.put(player.getUUID(), serverTick + 20L);
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.4, 0.4, 0.4, 0.05);
                SoundHelper.play(player, SoundEvents.ANVIL_LAND, 0.45f, 1.8f);
                SoundHelper.sendActionBar(player, Component.literal("⚔ PARRY STANCE ACTIVE (1.0s)!").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            }

            // === ARCHER ===
            case ARCHER_STARTER -> {
                launchPlayer(player, flatLook.scale(-0.95).add(0, 0.42, 0));
                SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST.value(), 0.7f, 1.35f);
            }
            case ARCHER_MARKSMAN -> {
                fireCustomArrow(level, player, look, 3.2f, 7.5, true);
                SoundHelper.play(player, SoundEvents.ARROW_SHOOT, 1.0f, 1.35f);
            }
            case ARCHER_SNIPER -> {
                // Laser-straight high-velocity Rail-Arrow!
                fireCustomArrow(level, player, look, 4.4f, 11.0, true);
                spawnBeamParticles(level, eye.add(look.scale(0.8)), eye.add(look.scale(24.0)), 0x22C55E);
                SoundHelper.play(player, SoundEvents.CROSSBOW_SHOOT, 1.0f, 0.75f);
            }
            case ARCHER_ARBALIST -> {
                // Triple Bolt Fan
                Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
                for (int i = -1; i <= 1; i++) {
                    fireCustomArrow(level, player, look.add(right.scale(i * 0.11)).normalize(), 2.9f, 4.5, false);
                }
                SoundHelper.play(player, SoundEvents.CROSSBOW_SHOOT, 1.0f, 1.15f);
            }
            case ARCHER_RANGER -> {
                // Backflip Volley
                launchPlayer(player, flatLook.scale(-1.05).add(0, 0.48, 0));
                Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
                for (int i = -1; i <= 1; i++) {
                    fireCustomArrow(level, player, look.add(right.scale(i * 0.14)).normalize(), 2.5f, 3.8, false);
                }
                SoundHelper.play(player, SoundEvents.ARROW_SHOOT, 1.0f, 1.45f);
            }
            case ARCHER_SCOUT -> {
                // Grapple Arrow zip!
                BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(26.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 target = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : eye.add(look.scale(14.0));
                Vec3 zip = target.subtract(player.position()).normalize().scale(1.55).add(0, 0.35, 0);
                launchPlayer(player, zip);
                spawnBeamParticles(level, eye, target, 0x38BDF8);
                dropSafeUntilTick.put(player.getUUID(), serverTick + 60L);
                SoundHelper.play(player, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.0f, 1.25f);
            }
            case ARCHER_TRAPPER -> {
                // Snare Bear-Trap
                activeTraps.add(new SnareTrap(player.getUUID(), player.position(), 20 * 25));
                level.sendParticles(new DustParticleOptions(0x22C55E, 1.2f), player.getX(), player.getY() + 0.15, player.getZ(), 12, 0.5, 0.1, 0.5, 0.0);
                SoundHelper.play(player, SoundEvents.IRON_TRAPDOOR_CLOSE, 1.0f, 0.85f);
                SoundHelper.sendActionBar(player, Component.literal("🪤 Snare Bear-Trap armed!").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            }

            // === AXE ===
            case AXE_STARTER -> {
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 55, 0, true, false));
                player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 2.0f));
                SoundHelper.play(player, SoundEvents.SHIELD_BLOCK.value(), 0.9f, 0.95f);
            }
            case AXE_EXECUTIONER -> {
                // Guillotine Chop (+4 execute dmg under 50% HP!)
                LivingEntity hit = raycastEnemy(level, player, 4.8, 0.95);
                if (hit != null) {
                    recordDamageCredit(hit, player);
                    boolean execute = hit.getHealth() <= hit.getMaxHealth() * 0.5f;
                    float dmg = execute ? 10.5f : 6.5f;
                    hit.hurtServer(level, level.damageSources().playerAttack(player), dmg);
                    level.sendParticles(ParticleTypes.CRIT, hit.getX(), hit.getY(0.6), hit.getZ(), 16, 0.4, 0.4, 0.4, 0.18);
                    SoundHelper.play(player, SoundEvents.ANVIL_LAND, 0.8f, execute ? 0.65f : 0.95f);
                } else {
                    SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 0.65f);
                }
            }
            case AXE_BERSERKER -> {
                // Bloodlust Roar
                player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 100, 0, true, false));
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1, true, false));
                player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 4.0f));
                level.sendParticles(new DustParticleOptions(0xEF4444, 1.4f), player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.6, 0.6, 0.6, 0.04);
                SoundHelper.play(player, SoundEvents.RAVAGER_ROAR, 0.8f, 1.15f);
            }
            case AXE_JUGGERNAUT -> {
                // Unstoppable Charge
                launchPlayer(player, flatLook.scale(1.55).add(0, 0.18, 0));
                damageEnemiesInRadius(level, player, player.position().add(flatLook.scale(2.5)), 3.4, 6.5f, 1.25, 0.42);
                SoundHelper.play(player, SoundEvents.RAVAGER_ATTACK, 1.0f, 0.85f);
            }
            case AXE_VIKING -> {
                // Throwing Hatchet
                LivingEntity hit = raycastEnemy(level, player, 18.0, 0.85);
                Vec3 end = hit != null ? hit.getEyePosition() : eye.add(look.scale(16.0));
                spawnBeamParticles(level, eye.add(look.scale(0.6)), end, 0xF59E0B);
                if (hit != null) {
                    recordDamageCredit(hit, player);
                    hit.hurtServer(level, level.damageSources().playerAttack(player), 6.5f);
                    hit.push(look.x * 0.65, 0.25, look.z * 0.65);
                }
                SoundHelper.play(player, SoundEvents.TRIDENT_THROW.value(), 1.0f, 0.9f);
            }
            case AXE_RAIDER -> {
                // Warhorn Blitz
                launchPlayer(player, flatLook.scale(1.35).add(0, 0.25, 0));
                damageEnemiesInRadius(level, player, player.position(), 4.2, 4.0f, 1.1, 0.38);
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 0, true, false));
                SoundHelper.play(player, SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value(), 0.9f, 1.05f);
            }
            case AXE_LUMBERJACK -> {
                // Timber Slam (huge vertical sky launch!)
                Vec3 slam = player.position().add(flatLook.scale(2.4));
                damageEnemiesInRadius(level, player, slam, 3.6, 6.5f, 0.4, 1.05);
                level.sendParticles(ParticleTypes.CLOUD, slam.x, slam.y + 0.5, slam.z, 16, 0.8, 0.3, 0.8, 0.08);
                SoundHelper.play(player, SoundEvents.WOOD_BREAK, 1.0f, 0.65f);
            }

            // === MAGIC ===
            case MAGIC_STARTER -> {
                // Arcane Bolt
                LivingEntity hit = raycastEnemy(level, player, 24.0, 0.85);
                Vec3 end = hit != null ? hit.getEyePosition() : eye.add(look.scale(20.0));
                spawnBeamParticles(level, eye.add(look.scale(0.6)), end, 0xA855F7);
                if (hit != null) {
                    recordDamageCredit(hit, player);
                    hit.hurtServer(level, level.damageSources().indirectMagic(player, player), 5.0f);
                }
                SoundHelper.play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.45f);
            }
            case MAGIC_ELEMENTALIST -> {
                // Fireball Orb
                BlockHitResult bHit = level.clip(new ClipContext(eye, eye.add(look.scale(24.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                LivingEntity eHit = raycastEnemy(level, player, 24.0, 0.95);
                Vec3 impact = eHit != null ? eHit.position().add(0, 0.8, 0)
                        : (bHit.getType() == HitResult.Type.BLOCK ? bHit.getLocation() : eye.add(look.scale(18.0)));
                spawnBeamParticles(level, eye.add(look.scale(0.6)), impact, 0xF97316);
                level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 2, 0.4, 0.4, 0.4, 0.0);
                level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 18, 0.9, 0.6, 0.9, 0.08);
                damageEnemiesInRadius(level, player, impact, 3.8, 6.5f, 0.7, 0.32);
                igniteEnemiesInRadius(level, player, impact, 3.8, 60);
                SoundHelper.play(player, SoundEvents.BLAZE_SHOOT, 1.0f, 0.95f);
            }
            case MAGIC_PYROMANCER -> {
                // Meteor Barrage (3 scorching blasts!)
                Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
                for (int i = -1; i <= 1; i++) {
                    Vec3 dir = look.add(right.scale(i * 0.14)).normalize();
                    BlockHitResult bHit = level.clip(new ClipContext(eye, eye.add(dir.scale(22.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                    Vec3 impact = bHit.getType() == HitResult.Type.BLOCK ? bHit.getLocation() : eye.add(dir.scale(15.0));
                    spawnBeamParticles(level, eye.add(dir.scale(0.8)), impact, 0xEF4444);
                    level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y + 0.3, impact.z, 14, 0.8, 0.4, 0.8, 0.08);
                    damageEnemiesInRadius(level, player, impact, 3.2, 4.8f, 0.5, 0.28);
                    igniteEnemiesInRadius(level, player, impact, 3.2, 80);
                }
                SoundHelper.play(player, SoundEvents.FIRECHARGE_USE, 1.0f, 0.8f);
            }
            case MAGIC_CRYOMANCER -> {
                // Glacial Spike (6.5 dmg + Slowness III freeze!)
                LivingEntity hit = raycastEnemy(level, player, 26.0, 0.95);
                Vec3 end = hit != null ? hit.getEyePosition() : eye.add(look.scale(22.0));
                spawnBeamParticles(level, eye.add(look.scale(0.6)), end, 0x38BDF8);
                if (hit != null) {
                    recordDamageCredit(hit, player);
                    hit.hurtServer(level, level.damageSources().indirectMagic(player, player), 6.5f);
                    hit.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 2, true, true));
                    level.sendParticles(ParticleTypes.SNOWFLAKE, hit.getX(), hit.getY(0.6), hit.getZ(), 20, 0.5, 0.6, 0.5, 0.05);
                }
                SoundHelper.play(player, SoundEvents.GLASS_BREAK, 0.9f, 1.45f);
            }
            case MAGIC_ARCANIST -> {
                // Chain Lightning (hits primary + arcs to 2 nearby enemies!)
                LivingEntity first = raycastEnemy(level, player, 22.0, 1.0);
                Vec3 end = first != null ? first.getEyePosition() : eye.add(look.scale(18.0));
                spawnBeamParticles(level, eye.add(look.scale(0.6)), end, 0xC084FC);
                if (first != null) {
                    recordDamageCredit(first, player);
                    first.hurtServer(level, level.damageSources().indirectMagic(player, player), 5.5f);
                    int chained = 0;
                    for (LivingEntity other : findEnemiesNear(level, player, first.position(), 6.5)) {
                        if (other == first) continue;
                        recordDamageCredit(other, player);
                        other.hurtServer(level, level.damageSources().indirectMagic(player, player), 4.2f);
                        spawnBeamParticles(level, first.getEyePosition(), other.getEyePosition(), 0xE879F9);
                        if (++chained >= 2) break;
                    }
                }
                SoundHelper.play(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.55f, 1.65f);
            }
            case MAGIC_STORMCALLER -> {
                // Thunderstrike (real lightning bolt on crosshair!)
                LivingEntity eHit = raycastEnemy(level, player, 28.0, 1.1);
                BlockHitResult bHit = level.clip(new ClipContext(eye, eye.add(look.scale(28.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 strike = eHit != null ? eHit.position() : (bHit.getType() == HitResult.Type.BLOCK ? bHit.getLocation() : eye.add(look.scale(16.0)));
                LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.COMMAND);
                if (bolt != null) {
                    bolt.setVisualOnly(true);
                    bolt.setPos(strike.x, strike.y, strike.z);
                    level.addFreshEntity(bolt);
                }
                damageEnemiesInRadius(level, player, strike, 4.2, 8.5f, 0.65, 0.52);
                SoundHelper.play(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7f, 1.15f);
            }
            case MAGIC_NECROMANCER -> {
                // Summon 2 Soul Wraiths!
                for (int i = 0; i < 2; i++) {
                    Zombie wraith = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
                    if (wraith == null) continue;
                    wraith.setPos(player.getX() + (i == 0 ? -1.1 : 1.1), player.getY() + 0.3, player.getZ());
                    wraith.setCustomName(Component.literal("👻 Soul Wraith").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                    wraith.setCustomNameVisible(true);
                    wraith.addTag(TAG_WRAITH_PREFIX + player.getUUID());
                    wraith.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.WITHER_SKELETON_SKULL));
                    wraith.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                    var scaleAttr = wraith.getAttribute(Attributes.SCALE);
                    if (scaleAttr != null) scaleAttr.setBaseValue(0.68);
                    wraith.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, true, false));
                    level.addFreshEntity(wraith);
                    activeWraiths.add(new SummonedWraith(player.getUUID(), wraith.getUUID(), 160));
                }
                SoundHelper.play(player, SoundEvents.WITHER_SPAWN, 0.45f, 1.65f);
            }

            // === BRAWLER ===
            case BRAWLER_STARTER -> {
                // Jab Dash
                launchPlayer(player, flatLook.scale(1.25).add(0, 0.16, 0));
                SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST.value(), 0.75f, 1.45f);
            }
            case BRAWLER_HEAVYWEIGHT -> {
                // Haymaker Uppercut
                Vec3 punch = player.position().add(flatLook.scale(2.0)).add(0, 0.8, 0);
                damageEnemiesInRadius(level, player, punch, 3.0, 7.0f, 0.45, 0.98);
                level.sendParticles(ParticleTypes.EXPLOSION, punch.x, punch.y, punch.z, 2, 0.3, 0.3, 0.3, 0.0);
                SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0f, 0.7f);
            }
            case BRAWLER_TITANFIST -> {
                // Seismic Ground-Pound
                damageEnemiesInRadius(level, player, player.position(), 5.5, 7.5f, 0.85, 0.88);
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 0.3, player.getZ(), 1, 0, 0, 0, 0);
                SoundHelper.play(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.0f, 0.85f);
            }
            case BRAWLER_GRAPPLER -> {
                // Suplex Yoink!
                LivingEntity target = raycastEnemy(level, player, 7.0, 1.15);
                if (target != null) {
                    recordDamageCredit(target, player);
                    Vec3 front = player.position().add(flatLook.scale(1.4));
                    target.teleportTo(level, front.x, front.y + 0.4, front.z, Set.of(), target.getYRot(), target.getXRot(), true);
                    target.hurtServer(level, level.damageSources().playerAttack(player), 7.5f);
                    target.push(0, -0.55, 0);
                    level.sendParticles(ParticleTypes.CRIT, front.x, front.y + 0.6, front.z, 16, 0.4, 0.4, 0.4, 0.15);
                    SoundHelper.play(player, SoundEvents.IRON_GOLEM_ATTACK, 1.0f, 0.9f);
                } else {
                    SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_NODAMAGE, 0.9f, 1.0f);
                }
            }
            case BRAWLER_BOXER -> {
                // Flurry Combo!
                launchPlayer(player, flatLook.scale(1.15).add(0, 0.14, 0));
                Vec3 hitPos = player.position().add(flatLook.scale(2.1)).add(0, 0.9, 0);
                damageEnemiesInRadius(level, player, hitPos, 2.8, 7.2f, 0.55, 0.24);
                level.sendParticles(ParticleTypes.CRIT, hitPos.x, hitPos.y, hitPos.z, 18, 0.5, 0.4, 0.5, 0.2);
                SoundHelper.play(player, SoundEvents.PLAYER_ATTACK_STRONG, 1.0f, 1.45f);
            }
            case BRAWLER_MONK -> {
                // Palm Shockwave + Chi Heal!
                Vec3 blast = player.position().add(flatLook.scale(2.6)).add(0, 0.9, 0);
                damageEnemiesInRadius(level, player, blast, 4.2, 5.0f, 1.55, 0.52);
                player.heal(4.0f);
                level.sendParticles(ParticleTypes.SONIC_BOOM, blast.x, blast.y, blast.z, 1, 0, 0, 0, 0);
                SoundHelper.play(player, SoundEvents.WARDEN_SONIC_BOOM, 0.55f, 1.45f);
            }
            case BRAWLER_CHAMPION -> {
                // Bob & Weave (0.9s invulnerable sidestep + guaranteed next KO punch!)
                bobWeaveUntilTick.put(player.getUUID(), serverTick + 18L);
                champComboCount.put(player.getUUID(), 3); // Next hit triggers instant KO Crit!
                launchPlayer(player, flatLook.scale(1.05).add(0, 0.22, 0));
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.5, player.getZ(), 12, 0.4, 0.3, 0.4, 0.08);
                SoundHelper.play(player, SoundEvents.WIND_CHARGE_BURST.value(), 0.85f, 1.55f);
                SoundHelper.sendActionBar(player, Component.literal("🥊 BOB & WEAVE! Next punch = KO CRIT!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
        }
    }

    // --- Ability Helpers ---

    private void tickTraps(ServerLevel level) {
        Iterator<SnareTrap> it = activeTraps.iterator();
        while (it.hasNext()) {
            SnareTrap t = it.next();
            t.ticksRemaining--;
            if (t.ticksRemaining <= 0) {
                it.remove();
                continue;
            }
            if (serverTick % 8L == 0L) {
                level.sendParticles(new DustParticleOptions(0x22C55E, 0.8f), t.pos.x, t.pos.y + 0.12, t.pos.z, 2, 0.35, 0.05, 0.35, 0.0);
            }
            AABB box = new AABB(t.pos.x - 1.3, t.pos.y - 0.5, t.pos.z - 1.3, t.pos.x + 1.3, t.pos.y + 1.5, t.pos.z + 1.3);
            for (Entity e : level.getEntities((Entity) null, box, ent -> ent instanceof LivingEntity && ent.isAlive()
                    && !ent.getUUID().equals(t.ownerId) && !npcToBranch.containsKey(ent.getUUID()))) {
                if (e instanceof ServerPlayer sp && !inArena.contains(sp.getUUID())) continue;
                LivingEntity le = (LivingEntity) e;
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(t.ownerId);
                recordDamageCredit(le, owner);
                le.hurtServer(level, owner != null ? level.damageSources().playerAttack(owner) : level.damageSources().generic(), 5.5f);
                le.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 4, true, true));
                level.playSound(null, t.pos.x, t.pos.y, t.pos.z, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 1.0f, 0.7f);
                level.sendParticles(ParticleTypes.CRIT, t.pos.x, t.pos.y + 0.5, t.pos.z, 14, 0.4, 0.4, 0.4, 0.15);
                it.remove();
                break;
            }
        }
    }

    private void tickWraiths(ServerLevel level) {
        Iterator<SummonedWraith> it = activeWraiths.iterator();
        while (it.hasNext()) {
            SummonedWraith w = it.next();
            w.ticksRemaining--;
            Entity ent = level.getEntity(w.entityId);
            if (ent == null || !ent.isAlive() || w.ticksRemaining <= 0) {
                if (ent != null && !ent.isRemoved()) {
                    level.sendParticles(ParticleTypes.SOUL, ent.getX(), ent.getY() + 0.5, ent.getZ(), 8, 0.3, 0.3, 0.3, 0.04);
                    ent.discard();
                }
                it.remove();
                continue;
            }
            if (ent instanceof Zombie z && serverTick % 10L == 0L) {
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(w.ownerId);
                if (owner != null) {
                    List<LivingEntity> enemies = findEnemiesNear(level, owner, z.position(), 18.0);
                    if (!enemies.isEmpty()) {
                        z.setTarget(enemies.get(0));
                    }
                }
            }
        }
    }

    private void damageEnemiesInRadius(ServerLevel level, ServerPlayer attacker, Vec3 center, double radius, float dmg, double horizKb, double vertKb) {
        for (LivingEntity e : findEnemiesNear(level, attacker, center, radius)) {
            recordDamageCredit(e, attacker);
            e.hurtServer(level, level.damageSources().playerAttack(attacker), dmg);
            Vec3 push = e.position().subtract(center).multiply(1, 0, 1);
            Vec3 dir = push.lengthSqr() > 1e-4 ? push.normalize() : attacker.getLookAngle().multiply(1, 0, 1).normalize();
            e.push(dir.x * horizKb, vertKb, dir.z * horizKb);
            if (e instanceof ServerPlayer sp) {
                sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            }
        }
    }

    private void igniteEnemiesInRadius(ServerLevel level, ServerPlayer attacker, Vec3 center, double radius, int fireTicks) {
        for (LivingEntity e : findEnemiesNear(level, attacker, center, radius)) {
            recordDamageCredit(e, attacker);
            e.igniteForTicks(fireTicks);
        }
    }

    private List<LivingEntity> findEnemiesNear(ServerLevel level, ServerPlayer attacker, Vec3 center, double radius) {
        AABB box = new AABB(center.x - radius, center.y - radius, center.z - radius,
                center.x + radius, center.y + radius, center.z + radius);
        String ownWraithTag = TAG_WRAITH_PREFIX + attacker.getUUID();
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : level.getEntities(attacker, box, ent -> ent instanceof LivingEntity && ent.isAlive()
                && !ent.isSpectator()
                && !npcToBranch.containsKey(ent.getUUID())
                && !ent.getUUID().equals(duelNpcId)
                && !ent.entityTags().contains(ownWraithTag))) {
            if (e instanceof ServerPlayer sp && !inArena.contains(sp.getUUID())) continue;
            if (e.position().distanceToSqr(center) <= radius * radius) {
                out.add((LivingEntity) e);
            }
        }
        return out;
    }

    private LivingEntity raycastEnemy(ServerLevel level, ServerPlayer shooter, double range, double inflate) {
        Vec3 eye = shooter.getEyePosition();
        Vec3 look = shooter.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(range));
        AABB box = new AABB(eye, end).inflate(inflate + 1.0);
        String ownWraithTag = TAG_WRAITH_PREFIX + shooter.getUUID();
        LivingEntity best = null;
        double bestDist = range;
        for (Entity e : level.getEntities(shooter, box, ent -> ent instanceof LivingEntity && ent.isAlive()
                && !ent.isSpectator()
                && !npcToBranch.containsKey(ent.getUUID())
                && !ent.getUUID().equals(duelNpcId)
                && !ent.entityTags().contains(ownWraithTag))) {
            if (e instanceof ServerPlayer sp && !inArena.contains(sp.getUUID())) continue;
            var hit = e.getBoundingBox().inflate(inflate).clip(eye, end);
            if (hit.isPresent()) {
                double d = eye.distanceTo(hit.get());
                if (d < bestDist) {
                    bestDist = d;
                    best = (LivingEntity) e;
                }
            }
        }
        return best;
    }

    private Vec3 raycastFreeSpot(ServerLevel level, ServerPlayer player, double maxDist) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(maxDist)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 pos = hit.getType() == HitResult.Type.BLOCK
                ? hit.getLocation().subtract(look.scale(0.85))
                : eye.add(look.scale(maxDist));
        return new Vec3(pos.x, Math.max(ClassTreeArenaBuilder.ARENA_Y + 1.0, pos.y - 0.8), pos.z);
    }

    private static void fireCustomArrow(ServerLevel level, ServerPlayer owner, Vec3 dir, float speed, double baseDamage, boolean crit) {
        Vec3 start = owner.getEyePosition().add(dir.scale(0.6));
        Arrow arrow = new Arrow(EntityTypes.ARROW, level);
        arrow.setOwner(owner);
        arrow.setPos(start.x, start.y, start.z);
        arrow.shoot(dir.x, dir.y, dir.z, speed, 0.8f);
        arrow.setBaseDamage(baseDamage);
        arrow.setCritArrow(crit);
        arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
        level.addFreshEntity(arrow);
    }

    private static void launchPlayer(ServerPlayer player, Vec3 vel) {
        player.setDeltaMovement(vel);
        player.syncVelocity = true;
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private static void spawnBeamParticles(ServerLevel level, Vec3 a, Vec3 b, int rgb) {
        int steps = Math.max(6, Math.min(36, (int) (a.distanceTo(b) * 2.2)));
        DustParticleOptions dust = new DustParticleOptions(rgb, 1.1f);
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, (double) i / steps);
            level.sendParticles(dust, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
        }
    }

    private static void tagItem(ItemStack stack, String id) {
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_CT_ITEM, id);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static String getItemTag(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        return cd == null ? "" : cd.copyTag().getStringOr(TAG_CT_ITEM, "");
    }

    @Override
    public ServerHudSyncPayload buildHudPayload(ServerPlayer viewer, int totalOnline) {
        ClassTreeStore.PlayerProgress prog = store.getOrCreate(viewer.getUUID());
        ClassKit kit = prog.getSelectedKit();
        int classKills = prog.getClassKills(kit.branch);
        String nextGoal = classKills < 3 ? (classKills + "/3 -> Tier 2")
                : (classKills < 10 ? (classKills + "/10 -> Tier 3") : "MAX TIER ★");
        String zone = inArena.contains(viewer.getUUID())
                ? (ClassTreeArenaBuilder.isInDuelPit(viewer.position()) ? "1v1 DUEL" : "FFA ARENA")
                : "SKY HALL";
        return ServerHudSyncPayload.minigame(
                FinlandiaMod.SERVER_NAME,
                FinlandiaMod.getModVersion(),
                totalOnline,
                "Class Trees",
                zone,
                List.of(
                        "§6Kit: " + kit.branch.color + kit.displayName + " §7(T" + kit.tier + ")",
                        "§e" + kit.branch.displayName + " Kills: §f" + nextGoal,
                        "§bRMB: §f" + kit.abilityName,
                        "§dPrestige: §6" + (prog.prestige == 0 ? "0" : "★" + prog.prestige) + " §8| §7Duels: §a" + prog.duelWins
                )
        );
    }
}
