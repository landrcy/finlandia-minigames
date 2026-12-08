package io.github.landrcy.finlandia.block;

import io.github.landrcy.finlandia.core.SoundHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Authentic <b>Lucky Block</b> ({@code finlandia:lucky_block}) powering the imported
 * <b>Lucky Block Challenge: Lucky Pillars</b> map natively on Minecraft 26.3 Fabric.
 *
 * <p>Breaking a Lucky Block triggers one of 36+ chaotic classic outcomes: OP enchanted
 * gear, knockback slap sticks, elytras, totems, building blocks, jackpot fountains,
 * anvil cage traps, primed TNT, lightning strikes, lava pockets, slime trampolines,
 * "Lucky Bob", charged creepers, friendly iron golems, rainbow sheep explosions, and more!</p>
 */
public final class LuckyBlock extends Block {

    public static final int OUTCOME_COUNT = 36;

    public LuckyBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void playerDestroy(
            ServerLevel level,
            ServerPlayer player,
            BlockPos pos,
            BlockState state,
            @Nullable BlockEntity blockEntity,
            ItemStack tool
    ) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        triggerLuckyOutcome(level, player, pos);
    }

    public static void triggerLuckyOutcome(ServerLevel level, ServerPlayer player, BlockPos pos) {
        RandomSource rng = level.getRandom();
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;

        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 14, 0.45, 0.45, 0.45, 0.08);
        int roll = rng.nextInt(OUTCOME_COUNT);

        switch (roll) {
            // === OP & CLASSIC WEAPONS ===
            case 0 -> {
                ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
                enchant(level, sword, Enchantments.SHARPNESS, 2 + rng.nextInt(3));
                if (rng.nextBoolean()) enchant(level, sword, Enchantments.FIRE_ASPECT, 1);
                if (rng.nextBoolean()) enchant(level, sword, Enchantments.KNOCKBACK, 1);
                nameItem(sword, "Lucky Sword", ChatFormatting.GOLD);
                drop(level, x, y, z, sword);
                chime(player, "★ Lucky Sword!", ChatFormatting.GOLD);
            }
            case 1 -> {
                ItemStack stick = new ItemStack(Items.STICK);
                enchant(level, stick, Enchantments.KNOCKBACK, 4);
                nameItem(stick, "Lucky Slap Stick", ChatFormatting.YELLOW);
                drop(level, x, y, z, stick);
                chime(player, "★ Lucky Slap Stick (Knockback IV)!", ChatFormatting.YELLOW);
            }
            case 2 -> {
                ItemStack bow = new ItemStack(Items.BOW);
                enchant(level, bow, Enchantments.POWER, 2 + rng.nextInt(2));
                enchant(level, bow, Enchantments.PUNCH, 2);
                if (rng.nextBoolean()) enchant(level, bow, Enchantments.FLAME, 1);
                nameItem(bow, "Lucky Bow", ChatFormatting.AQUA);
                drop(level, x, y, z, bow);
                drop(level, x, y, z, new ItemStack(Items.ARROW, 20));
                chime(player, "★ Lucky Bow + 20 Arrows!", ChatFormatting.AQUA);
            }
            case 3 -> {
                ItemStack xbow = new ItemStack(Items.CROSSBOW);
                enchant(level, xbow, Enchantments.MULTISHOT, 1);
                enchant(level, xbow, Enchantments.QUICK_CHARGE, 2);
                nameItem(xbow, "Tri-Shot Lucky Crossbow", ChatFormatting.LIGHT_PURPLE);
                drop(level, x, y, z, xbow);
                drop(level, x, y, z, new ItemStack(Items.ARROW, 16));
                chime(player, "★ Multishot Lucky Crossbow!", ChatFormatting.LIGHT_PURPLE);
            }
            case 4 -> {
                ItemStack axe = new ItemStack(Items.NETHERITE_AXE);
                io.github.landrcy.finlandia.bedwars.BedWarsShopCatalog.applyAxeDamageReduction(axe);
                enchant(level, axe, Enchantments.SHARPNESS, 2);
                nameItem(axe, "Lucky Cleaver", ChatFormatting.RED);
                drop(level, x, y, z, axe);
                chime(player, "★ Netherite Lucky Cleaver!", ChatFormatting.RED);
            }
            case 5 -> {
                ItemStack mace = new ItemStack(Items.MACE);
                enchant(level, mace, Enchantments.WIND_BURST, 1);
                nameItem(mace, "Lucky Smasher", ChatFormatting.AQUA);
                drop(level, x, y, z, mace);
                drop(level, x, y, z, new ItemStack(Items.WIND_CHARGE, 12));
                chime(player, "★ Lucky Mace + 12 Wind Charges!", ChatFormatting.AQUA);
            }
            case 6 -> {
                ItemStack trident = new ItemStack(Items.TRIDENT);
                enchant(level, trident, Enchantments.LOYALTY, 3);
                enchant(level, trident, Enchantments.IMPALING, 2);
                nameItem(trident, "Lucky Trident", ChatFormatting.DARK_AQUA);
                drop(level, x, y, z, trident);
                chime(player, "★ Loyalty III Lucky Trident!", ChatFormatting.DARK_AQUA);
            }
            case 7 -> {
                ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
                enchant(level, pick, Enchantments.EFFICIENCY, 4);
                nameItem(pick, "Turbo Pillar Breaker", ChatFormatting.GREEN);
                drop(level, x, y, z, pick);
                drop(level, x, y, z, new ItemStack(Items.GOLDEN_APPLE, 3));
                chime(player, "★ Efficiency IV Pickaxe + 3 Gapples!", ChatFormatting.GREEN);
            }

            // === ARMOR, SURVIVAL & MOBILITY LOOT ===
            case 8 -> {
                ItemStack[] pieces = {
                        new ItemStack(Items.DIAMOND_HELMET),
                        new ItemStack(Items.DIAMOND_CHESTPLATE),
                        new ItemStack(Items.DIAMOND_LEGGINGS),
                        new ItemStack(Items.DIAMOND_BOOTS)
                };
                ItemStack chosen = pieces[rng.nextInt(pieces.length)];
                enchant(level, chosen, Enchantments.PROTECTION, 3);
                enchant(level, chosen, Enchantments.UNBREAKING, 2);
                nameItem(chosen, "Lucky Diamond Armor", ChatFormatting.AQUA);
                drop(level, x, y, z, chosen);
                chime(player, "★ Protection III Diamond Armor!", ChatFormatting.AQUA);
            }
            case 9 -> {
                ItemStack[] ironSet = {
                        new ItemStack(Items.IRON_HELMET),
                        new ItemStack(Items.IRON_CHESTPLATE),
                        new ItemStack(Items.IRON_LEGGINGS),
                        new ItemStack(Items.IRON_BOOTS)
                };
                for (ItemStack p : ironSet) {
                    enchant(level, p, Enchantments.PROTECTION, 1);
                    drop(level, x, y, z, p);
                }
                chime(player, "★ Full Enchanted Iron Armor Set!", ChatFormatting.WHITE);
            }
            case 10 -> {
                drop(level, x, y, z, new ItemStack(Items.TOTEM_OF_UNDYING));
                drop(level, x, y, z, new ItemStack(Items.GOLDEN_APPLE, 2));
                chime(player, "★ Totem of Undying + 2 Golden Apples!", ChatFormatting.GOLD);
            }
            case 11 -> {
                drop(level, x, y, z, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
                chime(player, "★ JACKPOT! Enchanted Golden Apple!", ChatFormatting.LIGHT_PURPLE);
            }
            case 12 -> {
                drop(level, x, y, z, new ItemStack(Items.ELYTRA));
                drop(level, x, y, z, new ItemStack(Items.FIREWORK_ROCKET, 8));
                chime(player, "★ Elytra + 8 Firework Rockets!", ChatFormatting.AQUA);
            }
            case 13 -> {
                drop(level, x, y, z, new ItemStack(Items.ENDER_PEARL, 5));
                drop(level, x, y, z, new ItemStack(Items.WATER_BUCKET));
                chime(player, "★ Clutch Kit: 5 Ender Pearls + Water Bucket!", ChatFormatting.DARK_AQUA);
            }
            case 14 -> {
                ItemStack[] blocks = {
                        new ItemStack(Items.OAK_PLANKS, 32),
                        new ItemStack(Items.COBBLESTONE, 32),
                        new ItemStack(Items.END_STONE, 24),
                        new ItemStack(Items.OBSIDIAN, 10)
                };
                drop(level, x, y, z, blocks[rng.nextInt(blocks.length)]);
                drop(level, x, y, z, new ItemStack(Items.COBWEB, 6));
                chime(player, "★ Bridge Blocks + 6 Cobwebs!", ChatFormatting.GREEN);
            }
            case 15 -> {
                drop(level, x, y, z, new ItemStack(Items.SHIELD));
                drop(level, x, y, z, new ItemStack(Items.SNOWBALL, 16));
                drop(level, x, y, z, new ItemStack(Items.FIRE_CHARGE, 4));
                chime(player, "★ Combat Pack: Shield, Snowballs & Fireballs!", ChatFormatting.GOLD);
            }
            case 16 -> {
                drop(level, x, y, z, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HEALING));
                drop(level, x, y, z, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_SWIFTNESS));
                drop(level, x, y, z, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_STRENGTH));
                chime(player, "★ Lucky Potion Pack (Heal, Speed, Strength)!", ChatFormatting.LIGHT_PURPLE);
            }
            case 17 -> {
                drop(level, x, y, z, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HARMING));
                drop(level, x, y, z, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_POISON));
                drop(level, x, y, z, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.SLOWNESS));
                chime(player, "★ Throwable Debuff Potions!", ChatFormatting.DARK_PURPLE);
            }
            case 18 -> {
                // Diamond / Gold / Emerald Fountain!
                for (int i = 0; i < 8; i++) {
                    ItemStack gem = switch (i % 3) {
                        case 0 -> new ItemStack(Items.DIAMOND);
                        case 1 -> new ItemStack(Items.EMERALD);
                        default -> new ItemStack(Items.GOLD_INGOT);
                    };
                    ItemEntity ie = new ItemEntity(level, x, y + 0.3, z, gem);
                    ie.setDeltaMovement((rng.nextDouble() - 0.5) * 0.35, 0.45 + rng.nextDouble() * 0.25, (rng.nextDouble() - 0.5) * 0.35);
                    level.addFreshEntity(ie);
                }
                level.sendParticles(ParticleTypes.FIREWORK, x, y + 0.5, z, 24, 0.4, 0.6, 0.4, 0.15);
                chime(player, "★ Gem Fountain! Diamonds, Emeralds & Gold!", ChatFormatting.AQUA);
            }
            case 19 -> {
                // Bonus Lucky Blocks!
                int count = 2 + rng.nextInt(3);
                drop(level, x, y, z, new ItemStack(FinlandiaBlocks.LUCKY_BLOCK_ITEM, count));
                chime(player, "★ Lucky Bonus! +" + count + " Extra Lucky Blocks!", ChatFormatting.YELLOW);
            }
            case 20 -> {
                // Lucky Food & Buff Feast
                drop(level, x, y, z, new ItemStack(Items.COOKED_BEEF, 8));
                drop(level, x, y, z, new ItemStack(Items.GOLDEN_CARROT, 6));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1));
                chime(player, "★ Royal Feast + Absorption II!", ChatFormatting.GREEN);
            }
            case 21 -> {
                // Lucky Golden Gear + Jump Boost
                drop(level, x, y, z, new ItemStack(Items.GOLDEN_SWORD));
                drop(level, x, y, z, new ItemStack(Items.GOLDEN_CHESTPLATE));
                drop(level, x, y, z, new ItemStack(Items.WIND_CHARGE, 8));
                player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 300, 2));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0));
                chime(player, "★ Moon Boots! Jump Boost III + Slow Falling!", ChatFormatting.YELLOW);
            }

            // === TRAPS, STRUCTURES & CHAOS ===
            case 22 -> {
                // Primed TNT Surprise!
                int count = 1 + rng.nextInt(2);
                for (int i = 0; i < count; i++) {
                    PrimedTnt tnt = new PrimedTnt(level, x + (i * 0.25), y + 0.2, z, player);
                    tnt.setFuse(50 + i * 15);
                    level.addFreshEntity(tnt);
                }
                warn(player, "☠ UNLUCKY! Watch out — Primed TNT!");
            }
            case 23 -> {
                // Lightning Strike!
                LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
                if (bolt != null) {
                    bolt.setPos(x, y, z);
                    level.addFreshEntity(bolt);
                }
                warn(player, "⚡ UNLUCKY! Struck by Lightning!");
            }
            case 24 -> {
                // Classic Lava Pocket!
                if (level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, Blocks.LAVA.defaultBlockState(), Block.UPDATE_ALL);
                }
                warn(player, "☠ UNLUCKY! Lava Pocket!");
            }
            case 25 -> {
                // Classic Lucky Block Anvil Drop!
                BlockPos above = player.blockPosition().above(7);
                if (level.getBlockState(above).isAir()) {
                    level.setBlock(above, Blocks.ANVIL.defaultBlockState(), Block.UPDATE_ALL);
                }
                warn(player, "☠ UNLUCKY! Look up — Falling Anvil!");
            }
            case 26 -> {
                // Slime Trampoline Launch!
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos bp = pos.offset(dx, 0, dz);
                        if (level.getBlockState(bp).isAir()) {
                            level.setBlock(bp, Blocks.SLIME_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                        }
                    }
                }
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0));
                player.setDeltaMovement(new Vec3(0.0, 1.35, 0.0));
                player.syncVelocity = true;
                chime(player, "★ BOING! Slime Trampoline Pad!", ChatFormatting.GREEN);
            }
            case 27 -> {
                // Cobweb Snare!
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos bp = pos.offset(dx, 0, dz);
                        if (level.getBlockState(bp).isAir()) {
                            level.setBlock(bp, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_ALL);
                        }
                    }
                }
                warn(player, "☠ UNLUCKY! Trapped in Cobwebs!");
            }
            case 28 -> {
                // Wishing Well / Gold Platform!
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos bp = pos.offset(dx, 0, dz);
                        if (level.getBlockState(bp).isAir()) {
                            level.setBlock(bp, (dx == 0 && dz == 0 ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_BLOCK).defaultBlockState(), Block.UPDATE_ALL);
                        }
                    }
                }
                drop(level, x, y + 1.0, z, new ItemStack(Items.DIAMOND, 3));
                chime(player, "★ Mini Wishing Well + 3 Diamonds!", ChatFormatting.GOLD);
            }

            // === CLASSIC LUCKY BLOCK MOBS ===
            case 29 -> {
                // Lucky Bob! (Golden-armored Zombie)
                var bob = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
                if (bob != null) {
                    bob.setPos(x, y, z);
                    bob.setCustomName(Component.literal("Lucky Bob").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    bob.setCustomNameVisible(true);
                    bob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
                    bob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
                    bob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
                    bob.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
                    ItemStack sw = new ItemStack(Items.GOLDEN_SWORD);
                    enchant(level, sw, Enchantments.SHARPNESS, 2);
                    bob.setItemSlot(EquipmentSlot.MAINHAND, sw);
                    level.addFreshEntity(bob);
                }
                warn(player, "☠ Watch out — Lucky Bob has appeared!");
            }
            case 30 -> {
                // Creeper Surprise!
                var creeper = EntityTypes.CREEPER.create(level, EntitySpawnReason.EVENT);
                if (creeper != null) {
                    creeper.setPos(x, y, z);
                    level.addFreshEntity(creeper);
                }
                warn(player, "☠ UNLUCKY! Sssssss... Creeper!");
            }
            case 31 -> {
                // Friendly Tamed Wolves!
                for (int i = 0; i < 2; i++) {
                    var wolf = EntityTypes.WOLF.create(level, EntitySpawnReason.EVENT);
                    if (wolf != null) {
                        wolf.setPos(x + (i == 0 ? -0.3 : 0.3), y, z);
                        wolf.tame(player);
                        level.addFreshEntity(wolf);
                    }
                }
                chime(player, "★ 2 Friendly Lucky Wolves joined your side!", ChatFormatting.GREEN);
            }
            case 32 -> {
                // Iron Golem Bodyguard!
                var golem = EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.EVENT);
                if (golem != null) {
                    golem.setPos(x, y, z);
                    golem.setPlayerCreated(true);
                    level.addFreshEntity(golem);
                }
                chime(player, "★ Iron Golem spawned on your pillar!", ChatFormatting.WHITE);
            }
            case 33 -> {
                // Rainbow Sheep Explosion!
                DyeColor[] colors = DyeColor.values();
                for (int i = 0; i < 4; i++) {
                    var sheep = EntityTypes.SHEEP.create(level, EntitySpawnReason.EVENT);
                    if (sheep != null) {
                        sheep.setPos(x, y + 0.3, z);
                        sheep.setColor(colors[rng.nextInt(colors.length)]);
                        sheep.setDeltaMovement((rng.nextDouble() - 0.5) * 0.4, 0.35, (rng.nextDouble() - 0.5) * 0.4);
                        level.addFreshEntity(sheep);
                    }
                }
                chime(player, "★ Rainbow Sheep Party!", ChatFormatting.LIGHT_PURPLE);
            }
            case 34 -> {
                // Skeleton Sniper or Breeze!
                var mob = rng.nextBoolean()
                        ? EntityTypes.SKELETON.create(level, EntitySpawnReason.EVENT)
                        : EntityTypes.BREEZE.create(level, EntitySpawnReason.EVENT);
                if (mob != null) {
                    mob.setPos(x, y, z);
                    if (mob instanceof net.minecraft.world.entity.monster.skeleton.Skeleton sk) {
                        sk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                    }
                    level.addFreshEntity(mob);
                }
                warn(player, "☠ UNLUCKY! Hostile mob ambush!");
            }
            default -> {
                // Chaos Brew: Speed + Levitation + Surprise Drops
                player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 45, 1));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140, 0));
                drop(level, x, y, z, new ItemStack(Items.TNT, 4));
                drop(level, x, y, z, new ItemStack(Items.FLINT_AND_STEEL));
                chime(player, "★ Chaos Float + 4 TNT & Flint and Steel!", ChatFormatting.YELLOW);
            }
        }
    }

    private static void enchant(ServerLevel level, ItemStack stack, ResourceKey<Enchantment> key, int lvl) {
        level.registryAccess().lookup(Registries.ENCHANTMENT)
                .flatMap(reg -> reg.get(key))
                .ifPresent((Holder.Reference<Enchantment> h) -> stack.enchant(h, lvl));
    }

    private static void nameItem(ItemStack stack, String name, ChatFormatting color) {
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal(name).withStyle(s -> s.withItalic(false).withColor(color).withBold(true)));
    }

    private static void drop(ServerLevel level, double x, double y, double z, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, x, y, z, stack);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
    }

    private static void chime(ServerPlayer player, String msg, ChatFormatting color) {
        player.sendSystemMessage(Component.literal(msg).withStyle(color));
        SoundHelper.play(player, SoundEvents.PLAYER_LEVELUP, 0.7f, 1.35f);
    }

    private static void warn(ServerPlayer player, String msg) {
        player.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        SoundHelper.play(player, SoundEvents.WITHER_SPAWN, 0.45f, 1.4f);
    }
}
