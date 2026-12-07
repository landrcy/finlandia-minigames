package io.github.landrcy.finlandia.bedwars;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The four classic BedWars teams with their colors, blocks, and cardinal island directions.
 */
public enum BedWarsTeamColor {
    RED(
            "Red", "R", ChatFormatting.RED, 0xFFFF5555, 0xDC2626,
            () -> Blocks.WOOL.red(), () -> Blocks.DYED_TERRACOTTA.red(),
            () -> Blocks.STAINED_GLASS.red(), () -> Blocks.BED.red(),
            Direction.NORTH
    ),
    BLUE(
            "Blue", "B", ChatFormatting.BLUE, 0xFF5555FF, 0x2563EB,
            () -> Blocks.WOOL.blue(), () -> Blocks.DYED_TERRACOTTA.blue(),
            () -> Blocks.STAINED_GLASS.blue(), () -> Blocks.BED.blue(),
            Direction.EAST
    ),
    GREEN(
            "Green", "G", ChatFormatting.GREEN, 0xFF55FF55, 0x16A34A,
            () -> Blocks.WOOL.lime(), () -> Blocks.DYED_TERRACOTTA.lime(),
            () -> Blocks.STAINED_GLASS.lime(), () -> Blocks.BED.lime(),
            Direction.SOUTH
    ),
    YELLOW(
            "Yellow", "Y", ChatFormatting.YELLOW, 0xFFFFFF55, 0xEAB308,
            () -> Blocks.WOOL.yellow(), () -> Blocks.DYED_TERRACOTTA.yellow(),
            () -> Blocks.STAINED_GLASS.yellow(), () -> Blocks.BED.yellow(),
            Direction.WEST
    );

    private final String displayName;
    private final String shortLetter;
    private final ChatFormatting chatColor;
    private final int argbColor;
    private final int armorRgb;
    private final Supplier<Block> woolBlock;
    private final Supplier<Block> terracottaBlock;
    private final Supplier<Block> glassBlock;
    private final Supplier<Block> bedBlock;
    private final Direction islandDirection;

    BedWarsTeamColor(
            String displayName,
            String shortLetter,
            ChatFormatting chatColor,
            int argbColor,
            int armorRgb,
            Supplier<Block> woolBlock,
            Supplier<Block> terracottaBlock,
            Supplier<Block> glassBlock,
            Supplier<Block> bedBlock,
            Direction islandDirection
    ) {
        this.displayName = displayName;
        this.shortLetter = shortLetter;
        this.chatColor = chatColor;
        this.argbColor = argbColor;
        this.armorRgb = armorRgb;
        this.woolBlock = woolBlock;
        this.terracottaBlock = terracottaBlock;
        this.glassBlock = glassBlock;
        this.bedBlock = bedBlock;
        this.islandDirection = islandDirection;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getShortLetter() {
        return shortLetter;
    }

    public ChatFormatting getChatColor() {
        return chatColor;
    }

    public int getArgbColor() {
        return argbColor;
    }

    public int getArmorRgb() {
        return armorRgb;
    }

    public Block getWoolBlock() {
        return woolBlock.get();
    }

    public Block getTerracottaBlock() {
        return terracottaBlock.get();
    }

    public Block getGlassBlock() {
        return glassBlock.get();
    }

    public Block getBedBlock() {
        return bedBlock.get();
    }

    public Direction getIslandDirection() {
        return islandDirection;
    }

    public static Optional<BedWarsTeamColor> fromName(String input) {
        if (input == null) {
            return Optional.empty();
        }
        String norm = input.trim().toLowerCase(Locale.ROOT);
        for (BedWarsTeamColor color : values()) {
            if (color.name().toLowerCase(Locale.ROOT).equals(norm)
                    || color.shortLetter.toLowerCase(Locale.ROOT).equals(norm)) {
                return Optional.of(color);
            }
        }
        return Optional.empty();
    }
}
