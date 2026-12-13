package io.github.landrcy.finlandia.gungame;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * <b>Electromagnetic Railgun</b> — Tier 5 hypervelocity sci-fi plasma rail cannon!
 * <ul>
 *   <li>4-shot capacitor cell, 110-block range, 18-tick cycle</li>
 *   <li>14.0 body damage (7 ❤), 22.0 headshot damage (11 ❤ — instant 1-tap headshot!)</li>
 *   <li>Blazing cyan plasma beam + electric sparks + Hold Sneak for tactical scope zoom!</li>
 * </ul>
 */
public final class RailgunItem extends FinlandiaGunItem {

    public static final int MAX_AMMO = 4;
    public static final double RANGE = 110.0;
    public static final int FIRE_COOLDOWN_TICKS = 18;
    public static final int RELOAD_COOLDOWN_TICKS = 42;
    public static final float BODY_DAMAGE = 14.0f;
    public static final float HEADSHOT_DAMAGE = 22.0f;
    public static final float RECOIL_PITCH_DEG = 3.8f;
    public static final float RECOIL_VISUAL_STRENGTH = 1.85f;

    public RailgunItem(Properties properties) {
        super(
                properties,
                "Railgun",
                HoldStyle.RAILGUN,
                MAX_AMMO,
                RANGE,
                FIRE_COOLDOWN_TICKS,
                RELOAD_COOLDOWN_TICKS,
                BODY_DAMAGE,
                HEADSHOT_DAMAGE,
                RECOIL_PITCH_DEG,
                RECOIL_VISUAL_STRENGTH,
                () -> FinlandiaSounds.RAILGUN_FIRE,
                () -> FinlandiaSounds.RAILGUN_RELOAD,
                1.65f
        );
    }

    @Override
    public ItemStack createLoadedGunStack() {
        return createLoadedStack();
    }

    public static ItemStack createLoadedStack() {
        ItemStack stack = new ItemStack(FinlandiaItems.RAILGUN);
        FinlandiaItems.RAILGUN.refillAmmo(stack);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Electromagnetic Railgun")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Hypervelocity Plasma Rail Cannon • 4-Cell Cap")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Hold Sneak to Zoom • Right-Click to Discharge")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA))
        )));
        return stack;
    }
}
