package io.github.landrcy.finlandia.gungame;

import io.github.landrcy.finlandia.FinlandiaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * Custom 3D Melee Weapons for Finlandia Gun Game's high-intensity melee tiers:
 * <ul>
 *   <li><b>Honjo Katana</b> — Blazing-fast melee + Right-Click Iaijutsu Dash-Slash</li>
 *   <li><b>Energy Plasma Sword</b> — Sci-fi plasma blade + Right-Click 7-block Cyan Plasma Arc Wave</li>
 *   <li><b>Obsidian Greatsword</b> — Heavy cleave broadsword + Right-Click Sweeping Obsidian Cleave</li>
 *   <li><b>Gravity Hammer</b> — Final Tier kinetic maul + Right-Click Gravity Shockwave Slam!</li>
 * </ul>
 */
public final class FinlandiaMeleeWeaponItem extends Item {

    public enum Style {
        KATANA("Katana", "Honjo Katana", ChatFormatting.WHITE, "Iaijutsu Dash-Slash", 7.5, -1.8, 7.0f, 36, 4.8, 0xE6F2FF),
        PLASMA_SWORD("Plasma Sword", "Energy Plasma Sword", ChatFormatting.AQUA, "Plasma Arc Wave", 8.5, -2.2, 8.5f, 40, 7.0, 0x2CE8FF),
        GREATSWORD("Greatsword", "Obsidian Greatsword", ChatFormatting.LIGHT_PURPLE, "Obsidian Cleave", 11.0, -2.8, 10.5f, 48, 4.5, 0x9B4DFF),
        GRAVITY_HAMMER("Gravity Hammer", "Gravity Hammer", ChatFormatting.DARK_PURPLE, "Gravity Shockwave Slam", 14.0, -3.0, 12.0f, 54, 4.8, 0xB855FF);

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
        return ItemAttributeModifiers.builder()
                .add(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, style.attackDamage - 1.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, style.attackSpeedDelta, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .build();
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
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Left-Click: Melee Strike • Right-Click: " + style.abilityName)
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        return stack;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel sl) {
            float pitch = 0.96f + sl.getRandom().nextFloat() * 0.08f;
            sl.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                    actionSound.get(), SoundSource.PLAYERS, 0.92f, pitch);

            DustParticleOptions dust = new DustParticleOptions(style.dustColor, 0.65f);
            sl.sendParticles(dust, target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ(),
                    10, 0.25, 0.25, 0.25, 0.08);
            if (style == Style.PLASMA_SWORD) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.25, 0.25, 0.25, 0.16);
            } else if (style == Style.GRAVITY_HAMMER) {
                // Kinetic upward gravity knockback on Gravity Hammer hit!
                Vec3 dir = target.position().subtract(attacker.position());
                Vec3 horiz = new Vec3(dir.x, 0.0, dir.z);
                if (horiz.lengthSqr() > 1e-6) {
                    horiz = horiz.normalize().scale(0.85);
                }
                target.setDeltaMovement(horiz.x, 0.62, horiz.z);
                target.syncVelocity = true;
                sl.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 0.8, target.getZ(), 16, 0.4, 0.3, 0.4, 0.12);
            }
        }
        super.postHurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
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

        player.getCooldowns().addCooldown(stack, style.abilityCooldownTicks);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                actionSound.get(), SoundSource.PLAYERS, 1.15f, 1.0f);

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
        if (flatLook.lengthSqr() > 1e-6) {
            flatLook = flatLook.normalize();
        }
        DustParticleOptions dust = new DustParticleOptions(style.dustColor, 0.85f);

        // Mobility dash for Katana & Greatsword so melee tiers can close distance against firearms!
        if (style == Style.KATANA || style == Style.GREATSWORD) {
            double dashPower = (style == Style.KATANA) ? 1.15 : 0.78;
            player.setDeltaMovement(flatLook.x * dashPower, Math.max(player.getDeltaMovement().y, 0.22), flatLook.z * dashPower);
            player.syncVelocity = true;
        }

        // Visual slash arc / wave / shockwave ring
        if (style == Style.GRAVITY_HAMMER) {
            Vec3 center = player.position().add(flatLook.scale(2.4)).add(0.0, 0.35, 0.0);
            for (int deg = 0; deg < 360; deg += 15) {
                double rad = Math.toRadians(deg);
                for (double r : new double[]{1.6, 3.0, 4.2}) {
                    sl.sendParticles(dust, center.x + Math.cos(rad) * r, center.y, center.z + Math.sin(rad) * r,
                            1, 0.0, 0.04, 0.0, 0.0);
                }
            }
            sl.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5, center.z, 2, 0.5, 0.2, 0.5, 0.0);
            damageCone(sl, player, center, 4.5, true);
        } else {
            Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
            if (right.lengthSqr() > 1e-6) right = right.normalize();
            int steps = (int) Math.ceil(style.abilityRange * 2.0);
            for (int i = 1; i <= steps; i++) {
                double d = (style.abilityRange * i) / steps;
                Vec3 pt = eye.add(look.scale(d)).add(0.0, -0.25, 0.0);
                double arcSpan = (style == Style.GREATSWORD) ? 1.4 : 0.9;
                for (double s = -arcSpan; s <= arcSpan; s += 0.45) {
                    Vec3 ap = pt.add(right.scale(s));
                    sl.sendParticles(dust, ap.x, ap.y, ap.z, 1, 0.02, 0.02, 0.02, 0.0);
                    if (style == Style.PLASMA_SWORD && i % 2 == 0) {
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, ap.x, ap.y, ap.z, 1, 0.04, 0.04, 0.04, 0.04);
                    }
                }
            }
            Vec3 hitCenter = eye.add(look.scale(style.abilityRange * 0.55));
            damageCone(sl, player, hitCenter, style.abilityRange * 0.65, false);
        }

        if (player instanceof ServerPlayer sp) {
            sp.sendOverlayMessage(Component.literal("⚔ " + style.abilityName + "!")
                    .withStyle(style.color, ChatFormatting.BOLD));
        }
        return InteractionResult.SUCCESS;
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
                if (horiz.lengthSqr() > 1e-6) horiz = horiz.normalize().scale(0.95);
                target.setDeltaMovement(horiz.x, 0.78, horiz.z);
                target.syncVelocity = true;
            }
        }
    }
}
