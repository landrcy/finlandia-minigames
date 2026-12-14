package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Truly distinct 3D Melee Weapons for Finlandia Gun Game:
 * <ul>
 *   <li><b>Honjo Katana</b> — Starts <b>Sheathed</b> at your side! Toggle Draw/Sheathe with <b>Shift+Right-Click</b>
 *       or <b>{@code R}</b>; leave it sheathed and <b>Left-Click</b> for a blazing <b>Iaido Quick-Draw Slash</b>;
 *       <b>Right-Click</b> anytime for a <b>0.6s Samurai Parry</b> that blocks melee, stuns attackers &amp; deflects bullets!</li>
 *   <li><b>Energy Plasma Sword</b> — Right-Click <b>Bullet-Deflecting Shield (0.5s) + 9-block Cyan Plasma Arc Wave</b></li>
 *   <li><b>Obsidian Greatsword</b> — Heavy sweeping claymore + Right-Click <b>Seismic Leap Cleave</b></li>
 *   <li><b>Gravity Hammer</b> — Right-Click <b>Gravity Shockwave Slam + Bullet Deflection + Gravity Rocket-Jump</b> when aimed down!</li>
 * </ul>
 */
public final class FinlandiaMeleeWeaponItem extends Item {

    private static final Identifier KATANA_SPEED_ID = FinlandiaMod.id("katana_mobility");
    private static final Map<UUID, Long> DEFLECT_UNTIL_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> KATANA_PARRY_UNTIL_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> KATANA_IAIDO_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    public enum Style {
        KATANA("Katana", "Honjo Katana", ChatFormatting.WHITE, "Samurai Parry / Iaido Quick-Slash", 8.0, -1.6, 10.5f, 44, 5.2, 0xFFF2CC),
        PLASMA_SWORD("Plasma Sword", "Energy Plasma Sword", ChatFormatting.AQUA, "Deflect + 9b Plasma Wave", 8.5, -2.1, 9.0f, 36, 9.0, 0x2CE8FF),
        GREATSWORD("Greatsword", "Obsidian Greatsword", ChatFormatting.LIGHT_PURPLE, "Seismic Cleave Lunge", 11.5, -2.7, 11.5f, 44, 4.8, 0x9B4DFF),
        GRAVITY_HAMMER("Gravity Hammer", "Gravity Hammer", ChatFormatting.DARK_PURPLE, "Gravity Slam / Rocket-Jump", 14.0, -3.0, 13.0f, 48, 5.2, 0xB855FF);

        public final String shortLabel;
        public final String displayName;
        public final ChatFormatting color;
        public final String abilityName;
        public final double attackDamage;
        public final double attackSpeedDelta;
        public final float abilityDamage;
        public final int abilityCooldownTicks;
        public final double abilityRange;
        public final int dustColor;

        Style(String shortLabel, String displayName, ChatFormatting color, String abilityName,
              double attackDamage, double attackSpeedDelta, float abilityDamage,
              int abilityCooldownTicks, double abilityRange, int dustColor) {
            this.shortLabel = shortLabel;
            this.displayName = displayName;
            this.color = color;
            this.abilityName = abilityName;
            this.attackDamage = attackDamage;
            this.attackSpeedDelta = attackSpeedDelta;
            this.abilityDamage = abilityDamage;
            this.abilityCooldownTicks = abilityCooldownTicks;
            this.abilityRange = abilityRange;
            this.dustColor = dustColor;
        }
    }

    private final Style style;
    private final Supplier<SoundEvent> actionSound;

    public FinlandiaMeleeWeaponItem(Properties properties, Style style, Supplier<SoundEvent> actionSound) {
        super(properties.attributes(createAttributes(style)));
        this.style = style;
        this.actionSound = actionSound;
    }

    private static ItemAttributeModifiers createAttributes(Style style) {
        ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder()
                .add(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, style.attackDamage - 1.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, style.attackSpeedDelta, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                );
        if (style == Style.KATANA) {
            b.add(
                    Attributes.MOVEMENT_SPEED,
                    new AttributeModifier(KATANA_SPEED_ID, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.MAINHAND
            );
        }
        return b.build();
    }

    public static boolean isDeflecting(UUID playerId, long gameTime) {
        Long until = DEFLECT_UNTIL_TICK.get(playerId);
        return until != null && gameTime <= until;
    }

    public static boolean isKatanaParrying(UUID playerId, long gameTime) {
        Long until = KATANA_PARRY_UNTIL_TICK.get(playerId);
        return until != null && gameTime <= until;
    }

    /** Returns true if the given ItemStack is a Honjo Katana currently UNSHEATHED (drawn bare blade). */
    public static boolean isKatanaDrawn(ItemStack stack) {
        if (!isKatana(stack)) {
            return false;
        }
        CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return cmd != null && Boolean.TRUE.equals(cmd.getBoolean(0));
    }

    public static boolean isKatana(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && stack.getItem() instanceof FinlandiaMeleeWeaponItem m
                && m.style == Style.KATANA;
    }

    public static void setKatanaDrawn(ItemStack stack, boolean drawn) {
        if (!isKatana(stack)) {
            return;
        }
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(drawn), List.of(), List.of()));
    }

    public Style getStyle() {
        return style;
    }

    public String getShortLabel() {
        return style.shortLabel;
    }

    public SoundEvent getActionSound() {
        return actionSound.get();
    }

    public static boolean isCustomMelee(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof FinlandiaMeleeWeaponItem;
    }

    public ItemStack createReadyStack() {
        ItemStack stack = new ItemStack(this);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(style.displayName)
                .withStyle(s -> s.withItalic(false).withColor(style.color).withBold(true)));
        if (style == Style.KATANA) {
            // Katana starts sleekly SHEATHED at your side!
            setKatanaDrawn(stack, false);
            stack.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal("Shift+Right-Click / R: Draw or Sheathe Blade")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)),
                    Component.literal("Sheathed Left-Click: Blazing Iaido Quick-Slash!")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)),
                    Component.literal("Right-Click: 0.6s Samurai Parry (Blocks Melee & Deflects Bullets!)")
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
            )));
        } else {
            stack.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal("Left-Click: Strike • Right-Click: " + style.abilityName)
                            .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
            )));
        }
        return stack;
    }

    /** Toggles Katana between Sheathed (carried at side) and Drawn (bare blade ready in hand). */
    public static void toggleKatanaSheath(ServerLevel sl, Player player, ItemStack stack) {
        if (!isKatana(stack)) {
            return;
        }
        boolean nowDrawn = !isKatanaDrawn(stack);
        setKatanaDrawn(stack, nowDrawn);
        if (nowDrawn) {
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    FinlandiaSounds.KATANA_SLASH, SoundSource.PLAYERS, 0.85f, 1.45f);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.55f, 1.85f);
        } else {
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BAMBOO_WOOD_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.75f, 1.55f);
        }
        if (player instanceof ServerPlayer sp) {
            sp.containerMenu.broadcastChanges();
            sp.sendOverlayMessage(Component.literal(nowDrawn
                            ? "⚔ Katana UNSHEATHED — Left-Click: Slash • Right-Click: Parry"
                            : "⚔ Katana SHEATHED — Left-Click: Iaido Quick-Slash • R: Draw")
                    .withStyle(nowDrawn ? ChatFormatting.WHITE : ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    /**
     * Executes a blazing-fast <b>Iaido Quick-Draw Slash</b> directly from the sheath:
     * flashes forward slicing all targets in a wide crescent arc for heavy burst damage,
     * then immediately snaps back into the scabbard!
     */
    public void performKatanaIaidoQuickSlash(ServerLevel sl, Player player, ItemStack stack) {
        if (style != Style.KATANA || !isKatana(stack)) {
            return;
        }
        long now = sl.getGameTime();
        Long cdUntil = KATANA_IAIDO_COOLDOWN_UNTIL.get(player.getUUID());
        if (cdUntil != null && now < cdUntil) {
            return;
        }
        if (player instanceof ServerPlayer sp) {
            var gg = FinlandiaMod.getArcadeManager().getGunGame();
            if (gg.isParticipant(sp.getUUID()) && !gg.canPlayerShoot(sp)) {
                return;
            }
        }
        KATANA_IAIDO_COOLDOWN_UNTIL.put(player.getUUID(), now + 26L);
        player.getCooldowns().addCooldown(stack, 26);

        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                FinlandiaSounds.KATANA_SLASH, SoundSource.PLAYERS, 1.25f, 1.22f);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.95f, 1.35f);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
        if (flatLook.lengthSqr() > 1e-6) {
            flatLook = flatLook.normalize();
        }
        // Crisp Iaido flash-lunge forward
        player.setDeltaMovement(flatLook.x * 1.28, Math.max(player.getDeltaMovement().y, 0.20), flatLook.z * 1.28);
        player.syncVelocity = true;

        DustParticleOptions goldWhite = new DustParticleOptions(0xFFF2B8, 0.95f);
        spawnSlashArc(sl, eye, look, style.abilityRange, 1.35, goldWhite, true);
        sl.sendParticles(FinlandiaParticles.IMPACT_SPARK,
                eye.x + look.x * 2.2, eye.y - 0.15, eye.z + look.z * 2.2,
                10, 0.45, 0.25, 0.45, 0.18);
        damageCone(sl, player, eye.add(look.scale(2.8)), 3.6, false);

        if (player instanceof ServerPlayer sp) {
            sp.sendOverlayMessage(Component.literal("⚡ IAIDO QUICK-SLASH!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
    }

    /**
     * Intercepts incoming damage when a player has an active <b>Katana Samurai Parry</b> window:
     * negates 100% damage, stuns melee attackers, reflects 50% damage, and refunds half cooldown!
     */
    public static boolean tryConsumeKatanaParry(ServerPlayer victim, DamageSource source, float amount) {
        if (victim == null || amount <= 0.0f || !(victim.level() instanceof ServerLevel sl)) {
            return false;
        }
        if (!isKatanaParrying(victim.getUUID(), sl.getGameTime())) {
            return false;
        }
        // Don't parry void/out-of-world or starvation/drowning
        if (source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)
                || source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || source.is(net.minecraft.world.damagesource.DamageTypes.STARVE)
                || source.is(net.minecraft.world.damagesource.DamageTypes.DROWN)) {
            return false;
        }
        KATANA_PARRY_UNTIL_TICK.remove(victim.getUUID());
        DEFLECT_UNTIL_TICK.remove(victim.getUUID());

        // Refund half parry cooldown on a clean parry!
        ItemStack held = victim.getMainHandItem();
        if (isKatana(held)) {
            victim.getCooldowns().addCooldown(held, 20);
        }

        // Blazing metallic parry clang + golden sparks!
        sl.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.75f, 1.75f);
        sl.playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                FinlandiaSounds.KATANA_SLASH, SoundSource.PLAYERS, 1.15f, 1.45f);
        sl.sendParticles(FinlandiaParticles.IMPACT_SPARK,
                victim.getX(), victim.getY() + 1.15, victim.getZ(),
                18, 0.35, 0.35, 0.35, 0.28);
        sl.sendParticles(ParticleTypes.SWEEP_ATTACK,
                victim.getX(), victim.getY() + 1.1, victim.getZ(), 2, 0.25, 0.15, 0.25, 0.0);

        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity livingAttacker && livingAttacker != victim && livingAttacker.isAlive()) {
            // Stun attacker for 1.2s + push back + reflect 50% damage!
            livingAttacker.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 24, 3, false, true, true));
            livingAttacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 24, 2, false, true, true));
            Vec3 away = livingAttacker.position().subtract(victim.position());
            Vec3 horiz = new Vec3(away.x, 0.0, away.z);
            if (horiz.lengthSqr() > 1e-6) {
                horiz = horiz.normalize().scale(0.85);
            }
            livingAttacker.setDeltaMovement(horiz.x, 0.32, horiz.z);
            livingAttacker.syncVelocity = true;
            float reflected = Math.max(2.0f, amount * 0.50f);
            livingAttacker.hurtServer(sl, sl.damageSources().playerAttack(victim), reflected);
            if (livingAttacker instanceof ServerPlayer attSp) {
                attSp.sendOverlayMessage(Component.literal("✖ PARRIED & STUNNED!")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
        }
        victim.sendOverlayMessage(Component.literal("✦ PERFECT KATANA PARRY! ✦")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel sl) {
            if (style == Style.KATANA && !isKatanaDrawn(stack) && attacker instanceof Player p) {
                // Hitting an entity directly while sheathed triggers the full Iaido Quick-Draw Slash!
                performKatanaIaidoQuickSlash(sl, p, stack);
                super.postHurtEnemy(stack, target, attacker);
                return;
            }
            float pitch = 0.96f + sl.getRandom().nextFloat() * 0.08f;
            sl.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                    actionSound.get(), SoundSource.PLAYERS, 0.95f, pitch);

            DustParticleOptions dust = new DustParticleOptions(style.dustColor, 0.65f);
            sl.sendParticles(dust, target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(),
                    10, 0.25, 0.25, 0.25, 0.08);
            if (style == Style.PLASMA_SWORD) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.25, 0.25, 0.25, 0.16);
            } else if (style == Style.GRAVITY_HAMMER) {
                Vec3 dir = target.position().subtract(attacker.position());
                Vec3 horiz = new Vec3(dir.x, 0.0, dir.z);
                if (horiz.lengthSqr() > 1e-6) {
                    horiz = horiz.normalize().scale(0.95);
                }
                target.setDeltaMovement(horiz.x, 0.68, horiz.z);
                target.syncVelocity = true;
                sl.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 0.8, target.getZ(), 16, 0.4, 0.3, 0.4, 0.12);
            }
        }
        super.postHurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Katana Shift+Right-Click = Instant Draw / Sheathe Toggle (no cooldown needed!)
        if (style == Style.KATANA && player.isShiftKeyDown()) {
            if (!level.isClientSide() && level instanceof ServerLevel sl) {
                toggleKatanaSheath(sl, player, stack);
            }
            return InteractionResult.SUCCESS;
        }

        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ServerLevel sl = (ServerLevel) level;
        if (player instanceof ServerPlayer sp) {
            var gg = FinlandiaMod.getArcadeManager().getGunGame();
            if (gg.isParticipant(sp.getUUID()) && !gg.canPlayerShoot(sp)) {
                return InteractionResult.PASS;
            }
        }

        // Katana Right-Click = 0.6s Samurai Parry Stance (negates melee + stuns + deflects bullets!)
        if (style == Style.KATANA) {
            if (!isKatanaDrawn(stack)) {
                setKatanaDrawn(stack, true);
                if (player instanceof ServerPlayer sp) {
                    sp.containerMenu.broadcastChanges();
                }
            }
            long until = sl.getGameTime() + 12L;
            KATANA_PARRY_UNTIL_TICK.put(player.getUUID(), until);
            DEFLECT_UNTIL_TICK.put(player.getUUID(), until);
            player.getCooldowns().addCooldown(stack, style.abilityCooldownTicks);

            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.7f, 1.9f);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.55f, 1.6f);
            Vec3 front = player.getEyePosition().add(player.getLookAngle().scale(0.85));
            sl.sendParticles(FinlandiaParticles.IMPACT_SPARK, front.x, front.y - 0.1, front.z, 6, 0.2, 0.2, 0.2, 0.08);
            if (player instanceof ServerPlayer sp) {
                sp.sendOverlayMessage(Component.literal("⚔ PARRY STANCE (0.6s)")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }
            return InteractionResult.SUCCESS;
        }

        player.getCooldowns().addCooldown(stack, style.abilityCooldownTicks);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                actionSound.get(), SoundSource.PLAYERS, 1.18f, 1.0f);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
        if (flatLook.lengthSqr() > 1e-6) {
            flatLook = flatLook.normalize();
        }
        DustParticleOptions dust = new DustParticleOptions(style.dustColor, 0.85f);

        // Plasma Sword & Gravity Hammer open a 12-tick active bullet-deflection window!
        if (style == Style.PLASMA_SWORD || style == Style.GRAVITY_HAMMER) {
            DEFLECT_UNTIL_TICK.put(player.getUUID(), sl.getGameTime() + 12L);
        }

        if (style == Style.GREATSWORD) {
            // Seismic Leap Cleave: heavy forward leap + wide 1.6b sweeping obsidian arc!
            player.setDeltaMovement(flatLook.x * 0.92, Math.max(player.getDeltaMovement().y, 0.34), flatLook.z * 0.92);
            player.syncVelocity = true;
            spawnSlashArc(sl, eye, look, style.abilityRange, 1.6, dust, false);
            damageCone(sl, player, eye.add(look.scale(2.6)), 3.6, false);
        } else if (style == Style.PLASMA_SWORD) {
            // 9-block Cyan Plasma Crescent Wave + Bullet Deflection!
            spawnSlashArc(sl, eye, look, style.abilityRange, 1.1, dust, true);
            damageCone(sl, player, eye.add(look.scale(4.8)), 4.6, false);
        } else if (style == Style.GRAVITY_HAMMER) {
            // Gravity Shockwave Slam + Gravity Rocket-Jump when aimed down!
            boolean rocketJump = look.y < -0.50;
            Vec3 center = rocketJump
                    ? player.position().add(0.0, 0.25, 0.0)
                    : player.position().add(flatLook.scale(2.5)).add(0.0, 0.35, 0.0);
            if (rocketJump) {
                player.setDeltaMovement(flatLook.x * 0.75, 1.05, flatLook.z * 0.75);
                player.syncVelocity = true;
                player.fallDistance = 0.0f;
            }
            for (int deg = 0; deg < 360; deg += 15) {
                double rad = Math.toRadians(deg);
                for (double r : new double[]{1.6, 3.2, 4.8}) {
                    sl.sendParticles(dust, center.x + Math.cos(rad) * r, center.y, center.z + Math.sin(rad) * r,
                            1, 0.0, 0.05, 0.0, 0.0);
                }
            }
            sl.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5, center.z, 2, 0.5, 0.2, 0.5, 0.0);
            damageCone(sl, player, center, 5.0, true);
        }

        if (player instanceof ServerPlayer sp) {
            sp.sendOverlayMessage(Component.literal("⚔ " + style.abilityName + "!")
                    .withStyle(style.color, ChatFormatting.BOLD));
        }
        return InteractionResult.SUCCESS;
    }

    private void spawnSlashArc(ServerLevel sl, Vec3 eye, Vec3 look, double range, double arcSpan, DustParticleOptions dust, boolean sparks) {
        Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
        if (right.lengthSqr() > 1e-6) right = right.normalize();
        int steps = (int) Math.ceil(range * 2.0);
        for (int i = 1; i <= steps; i++) {
            double d = (range * i) / steps;
            Vec3 pt = eye.add(look.scale(d)).add(0.0, -0.22, 0.0);
            for (double s = -arcSpan; s <= arcSpan; s += 0.45) {
                Vec3 ap = pt.add(right.scale(s));
                sl.sendParticles(dust, ap.x, ap.y, ap.z, 1, 0.02, 0.02, 0.02, 0.0);
                if (sparks && i % 2 == 0) {
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, ap.x, ap.y, ap.z, 1, 0.04, 0.04, 0.04, 0.04);
                }
            }
        }
    }

    private void damageCone(ServerLevel sl, Player attacker, Vec3 center, double radius, boolean launchUp) {
        AABB box = new AABB(center, center).inflate(radius);
        List<LivingEntity> targets = sl.getEntitiesOfClass(
                LivingEntity.class, box, e -> e != attacker && e.isAlive() && !e.isSpectator()
        );
        for (LivingEntity target : targets) {
            if (attacker instanceof ServerPlayer sp && target instanceof ServerPlayer victimSp) {
                FinlandiaMod.getArcadeManager().getGunGame().notePendingShot(sp.getUUID(), victimSp.getUUID(), false, style.shortLabel);
            }
            target.damageCooldownTime = 0;
            target.setInvulnerableTime(0);
            boolean hurt = target.hurtServer(sl, sl.damageSources().playerAttack(attacker), style.abilityDamage);
            if (hurt && launchUp) {
                Vec3 away = target.position().subtract(attacker.position());
                Vec3 horiz = new Vec3(away.x, 0.0, away.z);
                if (horiz.lengthSqr() > 1e-6) horiz = horiz.normalize().scale(1.05);
                target.setDeltaMovement(horiz.x, 0.85, horiz.z);
                target.syncVelocity = true;
            }
        }
    }
}
