package io.github.landrcy.finlandia.classtrees;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The 5 signature color-themed Class Archetypes of <b>Class Trees</b>, each occupying its own
 * decorated wing of the 5-sided floating Sky Hall and branching through a 3-tier kit evolution tree!
 */
public enum ClassBranch {
    SWORD("sword", "Sword", ChatFormatting.RED, 0xEF4444, 0.0,
            "Balanced melee mastery -> Greatswords or Agile Blades"),
    ARCHER("archer", "Archer", ChatFormatting.GREEN, 0x22C55E, 72.0,
            "Ranged dominance -> Precision Snipers or Mobile Rangers"),
    AXE("axe", "Axe", ChatFormatting.GOLD, 0xF59E0B, 144.0,
            "Heavy shield-crushing Axe PvP -> Executioners or Vikings"),
    MAGIC("magic", "Magic", ChatFormatting.LIGHT_PURPLE, 0xA855F7, 216.0,
            "Arcane & elemental spellcasting -> Elements or Storm/Necro"),
    BRAWLER("brawler", "Brawler", ChatFormatting.AQUA, 0x06B6D4, 288.0,
            "Super short-range fist fighting -> Heavyweights or Boxers");

    public final String id;
    public final String displayName;
    public final ChatFormatting color;
    public final int rgb;
    public final double wingAngleDeg;
    public final String tagline;

    ClassBranch(String id, String displayName, ChatFormatting color, int rgb, double wingAngleDeg, String tagline) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.rgb = rgb;
        this.wingAngleDeg = wingAngleDeg;
        this.tagline = tagline;
    }

    public Item tabIcon() {
        return switch (this) {
            case SWORD -> Items.IRON_SWORD;
            case ARCHER -> Items.BOW;
            case AXE -> Items.IRON_AXE;
            case MAGIC -> Items.AMETHYST_SHARD;
            case BRAWLER -> Items.IRON_INGOT;
        };
    }

    public Item unlockedPane() {
        return switch (this) {
            case SWORD -> Items.STAINED_GLASS_PANE.red();
            case ARCHER -> Items.STAINED_GLASS_PANE.lime();
            case AXE -> Items.STAINED_GLASS_PANE.orange();
            case MAGIC -> Items.STAINED_GLASS_PANE.purple();
            case BRAWLER -> Items.STAINED_GLASS_PANE.cyan();
        };
    }

    public Block primaryBlock() {
        return switch (this) {
            case SWORD -> Blocks.CONCRETE.red();
            case ARCHER -> Blocks.CONCRETE.green();
            case AXE -> Blocks.CONCRETE.orange();
            case MAGIC -> Blocks.CONCRETE.purple();
            case BRAWLER -> Blocks.CONCRETE.cyan();
        };
    }

    public Block accentBlock() {
        return switch (this) {
            case SWORD -> Blocks.WOOL.red();
            case ARCHER -> Blocks.MOSS_BLOCK;
            case AXE -> Blocks.WOOL.orange();
            case MAGIC -> Blocks.AMETHYST_BLOCK;
            case BRAWLER -> Blocks.PRISMARINE_BRICKS;
        };
    }

    public Block trimBlock() {
        return switch (this) {
            case SWORD -> Blocks.CRIMSON_PLANKS;
            case ARCHER -> Blocks.OAK_PLANKS;
            case AXE -> Blocks.SPRUCE_PLANKS;
            case MAGIC -> Blocks.DARK_OAK_PLANKS;
            case BRAWLER -> Blocks.WARPED_PLANKS;
        };
    }

    public static ClassBranch byId(String id) {
        if (id == null) return SWORD;
        for (ClassBranch b : values()) {
            if (b.id.equalsIgnoreCase(id)) return b;
        }
        return SWORD;
    }
}
