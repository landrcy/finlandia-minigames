package io.github.landrcy.finlandia.tntfall;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.function.Supplier;

/**
 * The 3 themed multi-layered gravity-island maps for <b>TNT Fall</b> (4P / 8P / 12P).
 * Every island deck consists of real gravity blocks (Sand, Red Sand, Gravel, Concrete Powder)
 * resting on fragile hidden Tinted Glass supports so explosions & collapse waves drop massive avalanches!
 */
public enum TntFallMapSize {
    SMALL_DUNES(
            "dunes",
            "Desert Dunes",
            "Small · 4P",
            4,
            34,
            2,
            3,
            ChatFormatting.YELLOW,
            () -> Items.SAND,
            "Sun-scorched Sand & Red Sand mesas with 2-deck starter dunes & a 3-deck Pyramid Crater!"
    ),
    CLASSIC_VOLCANIC(
            "volcanic",
            "Volcanic Ash",
            "Classic · 8P",
            8,
            44,
            2,
            3,
            ChatFormatting.RED,
            () -> Items.GRAVEL,
            "Smoldering Gravel & Obsidian-Ash calderas with 2-deck starter cliffs & a 3-deck Magma Mid!"
    ),
    MEGA_RAINBOW(
            "rainbow",
            "Rainbow Powder",
            "Mega · 12P",
            12,
            54,
            3,
            3,
            ChatFormatting.LIGHT_PURPLE,
            () -> Items.CONCRETE_POWDER.magenta(),
            "Colossal 12-player prism islands — 3 stacked Concrete Powder decks per island & huge Prismatic Mid!"
    );

    public static final TntFallMapSize DEFAULT = CLASSIC_VOLCANIC;

    private final String id;
    private final String mapName;
    private final String scaleLabel;
    private final int maxPlayers;
    private final int ringRadius;
    private final int starterDecks;
    private final int midDecks;
    private final ChatFormatting color;
    private final Supplier<Item> icon;
    private final String description;

    TntFallMapSize(
            String id,
            String mapName,
            String scaleLabel,
            int maxPlayers,
            int ringRadius,
            int starterDecks,
            int midDecks,
            ChatFormatting color,
            Supplier<Item> icon,
            String description
    ) {
        this.id = id;
        this.mapName = mapName;
        this.scaleLabel = scaleLabel;
        this.maxPlayers = maxPlayers;
        this.ringRadius = ringRadius;
        this.starterDecks = starterDecks;
        this.midDecks = midDecks;
        this.color = color;
        this.icon = icon;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getMapName() {
        return mapName;
    }

    public String getScaleLabel() {
        return scaleLabel;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public int getRingRadius() {
        return ringRadius;
    }

    public int getStarterDecks() {
        return starterDecks;
    }

    public int getMidDecks() {
        return midDecks;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public Item getIcon() {
        return icon.get();
    }

    public String getDescription() {
        return description;
    }

    public TntFallMapSize next() {
        TntFallMapSize[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static TntFallMapSize fromId(String raw) {
        if (raw == null) return DEFAULT;
        for (TntFallMapSize s : values()) {
            if (s.id.equalsIgnoreCase(raw.trim())) {
                return s;
            }
        }
        return DEFAULT;
    }
}
