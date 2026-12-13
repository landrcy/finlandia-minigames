package io.github.landrcy.finlandia.gungame;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * <b>Desert Eagle .429 DE</b> — Tier 2 heavy magnum hand cannon!
 * <ul>
 *   <li>7-round magazine, 72-block range, 9-tick heavy semi-auto cadence</li>
 *   <li>10.0 body damage (5 ❤ — 2-shot body!), 16.0 headshot damage (8 ❤!)</li>
 *   <li>Big magnum muzzle climb &amp; booming .429 magnum custom audio</li>
 * </ul>
 */
public final class DesertEagleItem extends FinlandiaGunItem {

    public static final int MAX_AMMO = 7;
    public static final double RANGE = 72.0;
    public static final int FIRE_COOLDOWN_TICKS = 9;
    public static final int RELOAD_COOLDOWN_TICKS = 30;
    public static final float BODY_DAMAGE = 10.0f;
    public static final float HEADSHOT_DAMAGE = 16.0f;
    public static final float RECOIL_PITCH_DEG = 3.2f;
    public static final float RECOIL_VISUAL_STRENGTH = 1.95f;

    public DesertEagleItem(Properties properties) {
        super(
                properties,
                "Deagle .429",
                HoldStyle.HEAVY_PISTOL,
                MAX_AMMO,
                RANGE,
                FIRE_COOLDOWN_TICKS,
                RELOAD_COOLDOWN_TICKS,
                BODY_DAMAGE,
                HEADSHOT_DAMAGE,
                RECOIL_PITCH_DEG,
                RECOIL_VISUAL_STRENGTH,
                () -> FinlandiaSounds.DEAGLE_FIRE,
                () -> FinlandiaSounds.DEAGLE_RELOAD,
                1.35f
        );
    }

    @Override
    public ItemStack createLoadedGunStack() {
        return createLoadedStack();
    }

    public static ItemStack createLoadedStack() {
        ItemStack stack = new ItemStack(FinlandiaItems.DESERT_EAGLE_429);
        FinlandiaItems.DESERT_EAGLE_429.refillAmmo(stack);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Desert Eagle .429 DE")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Heavy .429 Magnum Hand Cannon • 7-Round Mag")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Right-Click to Fire • Sneak + Right-Click to Reload")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD))
        )));
        return stack;
    }
}
