package io.github.landrcy.finlandia.mixin;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.ffa.FfaGame;
import io.github.landrcy.finlandia.kitevolution.KitEvolutionGame;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.commands.EnchantCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

/**
 * Unlocks non-OP {@code /enchant <enchantment> [level]} for players inside the
 * <b>FFA Kit-Builder Lobby</b> OR the active <b>Kit Evolution FFA</b> round winner during
 * Kit Editing, while preserving exact vanilla OP {@code /enchant <targets> <enchantment> [level]}
 * everywhere else with zero Brigadier command ambiguity.
 */
@Mixin(EnchantCommand.class)
public abstract class EnchantCommandMixin {

    @Shadow
    private static int enchant(
            CommandSourceStack source,
            Collection<? extends Entity> targets,
            Holder<Enchantment> enchantment,
            int level
    ) throws CommandSyntaxException {
        throw new AssertionError();
    }

    private static boolean canUseCustomEnchant(CommandSourceStack src) {
        return FfaGame.canUseFfaEnchant(src) || KitEvolutionGame.canUseKitEvolutionEnchant(src);
    }

    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void finlandia$registerFfaAwareEnchant(
            CommandDispatcher<CommandSourceStack> dispatcher,
            CommandBuildContext buildContext,
            CallbackInfo ci
    ) {
        dispatcher.register(Commands.literal("enchant")
                .requires(src -> Commands.LEVEL_GAMEMASTERS.check(src.permissions()) || canUseCustomEnchant(src))
                // Branch A: Vanilla OP / command-block /enchant <targets> <enchantment> [level] outside Kit Editors
                .then(Commands.argument("targets", EntityArgument.entities())
                        .requires(src -> Commands.LEVEL_GAMEMASTERS.check(src.permissions()) && !canUseCustomEnchant(src))
                        .then(Commands.argument("enchantment", ResourceArgument.resource(buildContext, Registries.ENCHANTMENT))
                                .executes(ctx -> enchant(
                                        ctx.getSource(),
                                        EntityArgument.getEntities(ctx, "targets"),
                                        ResourceArgument.getEnchantment(ctx, "enchantment"),
                                        1))
                                .then(Commands.argument("level", IntegerArgumentType.integer(0))
                                        .executes(ctx -> enchant(
                                                ctx.getSource(),
                                                EntityArgument.getEntities(ctx, "targets"),
                                                ResourceArgument.getEnchantment(ctx, "enchantment"),
                                                IntegerArgumentType.getInteger(ctx, "level"))))))
                // Branch B: FFA Kit-Builder Lobby & Kit Evolution Winner /enchant <enchantment> [level]
                .then(Commands.argument("enchantment", ResourceArgument.resource(buildContext, Registries.ENCHANTMENT))
                        .requires(EnchantCommandMixin::canUseCustomEnchant)
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            var holder = ResourceArgument.getEnchantment(ctx, "enchantment");
                            if (KitEvolutionGame.canUseKitEvolutionEnchant(ctx.getSource())) {
                                return FinlandiaMod.getArcadeManager().getKitEvolutionGame()
                                        .enchantHeldItem(player, holder, holder.value().getMaxLevel())
                                        ? Command.SINGLE_SUCCESS : 0;
                            }
                            return FinlandiaMod.getArcadeManager().getFfaGame()
                                    .enchantHeldItem(player, holder, holder.value().getMaxLevel())
                                    ? Command.SINGLE_SUCCESS : 0;
                        })
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 10))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    var holder = ResourceArgument.getEnchantment(ctx, "enchantment");
                                    int lvl = IntegerArgumentType.getInteger(ctx, "level");
                                    if (KitEvolutionGame.canUseKitEvolutionEnchant(ctx.getSource())) {
                                        return FinlandiaMod.getArcadeManager().getKitEvolutionGame()
                                                .enchantHeldItem(player, holder, lvl)
                                                ? Command.SINGLE_SUCCESS : 0;
                                    }
                                    return FinlandiaMod.getArcadeManager().getFfaGame()
                                            .enchantHeldItem(player, holder, lvl)
                                            ? Command.SINGLE_SUCCESS : 0;
                                }))));
        ci.cancel();
    }
}
