package io.github.landrcy.finlandia.swing;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Full-body elastic transformations for <b>Swing</b> (plus Testing Grounds).
 * Each form visibly shifts and rearranges the player's actual skinned {@code PlayerModel}
 * parts &amp; world-space 3D geometry while granting distinct movement &amp; combat powers!
 */
public enum SwingBodyForm {
    NONE(
            "Normal Steve", Items.PLAYER_HEAD, ChatFormatting.WHITE,
            "Standard elastic Steve (arms swing, stilts grow!)",
            List.of("LMB/RMB: Use your selected hotbar tool", "Hold V / C anytime: Grow or shrink Stilt Legs!")
    ),
    TANK(
            "Tank Form", Items.TNT, ChatFormatting.DARK_GREEN,
            "Morph into an armored Skin-Tank with a live cannon!",
            List.of("Body shifts into wide hull, treads & rotating 3D cannon barrel", "LMB: Fire Explosive Tank Cannon Shell! • RMB: Smoke Lob")
    ),
    FINGER_GUN(
            "Finger Gun", Items.BLAZE_ROD, ChatFormatting.GOLD,
            "Lock your arm into an elastic rapid-fire Finger Gun!",
            List.of("LMB: Rapid-Fire Elastic Finger Bullets!", "RMB: Charged Big-Bang Finger Blast (piercing shockwave!)")
    ),
    BOAT(
            "Boat Form", Items.OAK_BOAT, ChatFormatting.AQUA,
            "Flatten into a Living Speedboat (auto-triggers on water!)",
            List.of("Body flattens into hull while arms paddle like oars!", "Blazing water glide • LMB: Hydro-Boost Surge • Space: Wave Hop")
    ),
    BALL(
            "Rolling Ball", Items.SLIME_BALL, ChatFormatting.LIGHT_PURPLE,
            "Curl into a high-speed spinning rubber sphere!",
            List.of("Spins rapidly as you roll & bounces off walls!", "Rams enemies like a bowling ball • LMB: Turbo Spin-Dash • Space: Super-Bounce")
    ),
    WINGS(
            "Wing Arms", Items.ELYTRA, ChatFormatting.YELLOW,
            "Stretch both arms into giant flapping Skin-Wings!",
            List.of("Hold/Tap Space: Flap your huge arm-wings to FLY!", "Smooth low-gravity glide • LMB: Wing Gust Blast")
    ),
    HELICOPTER(
            "Helicopter Arms", Items.WIND_CHARGE, ChatFormatting.GREEN,
            "Spin both outstretched arms overhead like rotor blades!",
            List.of("Hold Space: Hover & Ascend • Hold Shift: Descend", "Effortless 360° air strafing • LMB: Downwash Wind Push")
    ),
    SPRING_COIL(
            "Spring Coil", Items.PISTON, ChatFormatting.RED,
            "Compress your legs into a high-tension Pogo Spring!",
            List.of("Hold Shift: Charge spring coil tension", "Release Shift / Space: Rocket 22+ blocks skyward! • LMB: Shockwave Slam")
    ),
    DRILL(
            "Drill Torpedo", Items.IRON_PICKAXE, ChatFormatting.BLUE,
            "Fuse your arms ahead into a spinning Rocket Drill!",
            List.of("Body tilts horizontal & spins like a torpedo!", "LMB: High-Speed Rocket Drill Dash through air or water!")
    );

    private final String displayName;
    private final Item icon;
    private final ChatFormatting color;
    private final String tagline;
    private final List<String> lore;

    SwingBodyForm(String displayName, Item icon, ChatFormatting color, String tagline, List<String> lore) {
        this.displayName = displayName;
        this.icon = icon;
        this.color = color;
        this.tagline = tagline;
        this.lore = lore;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Item getIcon() {
        return icon;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public String getTagline() {
        return tagline;
    }

    public List<String> getLore() {
        return lore;
    }

    public static SwingBodyForm fromOrdinal(int ord) {
        SwingBodyForm[] vals = values();
        return (ord >= 0 && ord < vals.length) ? vals[ord] : NONE;
    }

    public SwingBodyForm next() {
        SwingBodyForm[] vals = values();
        return vals[(this.ordinal() + 1) % vals.length];
    }
}
