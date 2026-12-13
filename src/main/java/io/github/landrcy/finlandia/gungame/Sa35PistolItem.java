package io.github.landrcy.finlandia.gungame;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * <b>SA-35 Hi-Power 9mm</b> — Custom 3D semi-automatic service pistol for Finlandia Gun Game.
 * <ul>
 *   <li>15-round magazine, 64-block hitscan range</li>
 *   <li>6.0 body damage (3 ❤), 10.0 headshot damage (5 ❤)</li>
 *   <li>4-tick semi-auto fire cadence (5 shots/sec), 26-tick (1.3s) tactical reload</li>
 *   <li>Realistic 1st-person &amp; 3rd-person two-handed holding, recoil, sprint &amp; reload animations</li>
 * </ul>
 */
public final class Sa35PistolItem extends FinlandiaGunItem {

    public static final int MAX_AMMO = 15;
    public static final double RANGE = 64.0;
    public static final int FIRE_COOLDOWN_TICKS = 4;
    public static final int RELOAD_COOLDOWN_TICKS = 26;
    public static final float BODY_DAMAGE = 6.0f;
    public static final float HEADSHOT_DAMAGE = 10.0f;
    public static final float RECOIL_PITCH_DEG = 1.45f;
    public static final float RECOIL_VISUAL_STRENGTH = 1.0f;

    public Sa35PistolItem(Properties properties) {
        super(
                properties,
                "SA-35",
                MAX_AMMO,
                RANGE,
                FIRE_COOLDOWN_TICKS,
                RELOAD_COOLDOWN_TICKS,
                BODY_DAMAGE,
                HEADSHOT_DAMAGE,
                RECOIL_PITCH_DEG,
                RECOIL_VISUAL_STRENGTH
        );
    }

    public static ItemStack createLoadedStack() {
        ItemStack stack = new ItemStack(FinlandiaItems.SA35_PISTOL);
        FinlandiaItems.SA35_PISTOL.refillAmmo(stack);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("SA-35 Hi-Power 9mm")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD).withBold(true)));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("Semi-Auto 9mm Pistol • 15-Round Mag")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)),
                Component.literal("Right-Click to Fire • Sneak + Right-Click to Reload")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.YELLOW))
        )));
        return stack;
    }
}
