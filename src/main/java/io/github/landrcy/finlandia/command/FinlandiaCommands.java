package io.github.landrcy.finlandia.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.landrcy.finlandia.FinlandiaMod;
import io.github.landrcy.finlandia.bedwars.BedWarsGameMode;
import io.github.landrcy.finlandia.bedwars.BedWarsManager;
import io.github.landrcy.finlandia.bedwars.BedWarsMapSize;
import io.github.landrcy.finlandia.bedwars.BedWarsSession;
import io.github.landrcy.finlandia.bedwars.BedWarsTeamColor;
import io.github.landrcy.finlandia.core.FinlandiaWorlds;
import io.github.landrcy.finlandia.core.PartyManager;
import io.github.landrcy.finlandia.ffa.FfaGame;
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.FinlandiaArcadeManager;
import io.github.landrcy.finlandia.hub.GameSelectorMenu;
import io.github.landrcy.finlandia.pit.PitGame;
import io.github.landrcy.finlandia.skywars.SkyWarsGame;
import io.github.landrcy.finlandia.skywars.SkyWarsMapSize;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.Locale;
import java.util.Optional;

/**
 * Brigadier commands for {@code /hub}, {@code /lobby}, {@code /menu}, {@code /play}, {@code /ready},
 * {@code /party} ({@code /p}, {@code /pc}), {@code /bw}, {@code /sw}, {@code /ffa}, {@code /pit},
 * {@code /ench}, and {@code /finlandia}.
 */
public final class FinlandiaCommands {

    private FinlandiaCommands() {}

    public static void register(
            CommandDispatcher<CommandSourceStack> dispatcher,
            CommandBuildContext buildContext,
            FinlandiaArcadeManager arcade
    ) {
        BedWarsManager bedWars = arcade.getBedWarsManager();
        PartyManager party = arcade.getPartyManager();
        FfaGame ffa = arcade.getFfaGame();
        SkyWarsGame skyWars = arcade.getSkyWarsGame();
        PitGame pit = arcade.getPitGame();

        SuggestionProvider<CommandSourceStack> gameSuggestions = (ctx, builder) -> {
            String rem = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (String id : arcade.getGameIds()) {
                if (id.startsWith(rem)) {
                    builder.suggest(id);
                }
            }
            return builder.buildFuture();
        };

        SuggestionProvider<CommandSourceStack> arenaSuggestions = (ctx, builder) -> {
            String rem = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (String name : bedWars.getArenaNames()) {
                if (name.startsWith(rem)) {
                    builder.suggest(name);
                }
            }
            return builder.buildFuture();
        };

        SuggestionProvider<CommandSourceStack> teamSuggestions = (ctx, builder) -> {
            String rem = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (BedWarsTeamColor color : BedWarsTeamColor.values()) {
                String n = color.name().toLowerCase(Locale.ROOT);
                if (n.startsWith(rem)) {
                    builder.suggest(n);
                }
            }
            return builder.buildFuture();
        };

        SuggestionProvider<CommandSourceStack> mapSizeSuggestions = (ctx, builder) -> {
            String rem = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (BedWarsMapSize size : BedWarsMapSize.values()) {
                if (size.getId().startsWith(rem)) {
                    builder.suggest(size.getId());
                }
                String mapLower = size.getMapName().toLowerCase(Locale.ROOT);
                if (!mapLower.equals(size.getId()) && mapLower.startsWith(rem)) {
                    builder.suggest(mapLower);
                }
            }
            return builder.buildFuture();
        };

        SuggestionProvider<CommandSourceStack> swMapSuggestions = (ctx, builder) -> {
            String rem = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (SkyWarsMapSize size : SkyWarsMapSize.values()) {
                if (size.getId().startsWith(rem)) {
                    builder.suggest(size.getId());
                }
                String mapSlug = size.getMapName().toLowerCase(Locale.ROOT).replace(' ', '_');
                if (mapSlug.startsWith(rem)) {
                    builder.suggest(mapSlug);
                }
            }
            return builder.buildFuture();
        };

        SuggestionProvider<CommandSourceStack> modeSuggestions = (ctx, builder) -> {
            String rem = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (BedWarsGameMode mode : BedWarsGameMode.values()) {
                if (mode.getId().startsWith(rem)) {
                    builder.suggest(mode.getId());
                }
            }
            return builder.buildFuture();
        };

        // /hub and /lobby -> warp to the Finlandia Grand Sky Hub + give Nether Star
        Command<CommandSourceStack> hubCmd = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            arcade.sendToHub(player, ctx.getSource().getServer());
            return Command.SINGLE_SUCCESS;
        };
        dispatcher.register(Commands.literal("hub").executes(hubCmd));
        dispatcher.register(Commands.literal("lobby").executes(hubCmd));

        // /survival -> warp back to the regular Survival Overworld
        Command<CommandSourceStack> survivalCmd = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            arcade.sendToSurvival(player, ctx.getSource().getServer());
            return Command.SINGLE_SUCCESS;
        };
        dispatcher.register(Commands.literal("survival").executes(survivalCmd));

        // /menu -> open the Nether Star Game Selector GUI directly
        dispatcher.register(Commands.literal("menu").executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            GameSelectorMenu.open(player, arcade);
            return Command.SINGLE_SUCCESS;
        }));

        // /leave and /exit -> leave current minigame or real map cleanly
        Command<CommandSourceStack> leaveCmd = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
            return Command.SINGLE_SUCCESS;
        };
        dispatcher.register(Commands.literal("leave").executes(leaveCmd));
        dispatcher.register(Commands.literal("exit").executes(leaveCmd));

        // /ready -> toggle Ready-Up state in Bed Wars, Pillars of Fortune, or SkyWars lobby
        dispatcher.register(Commands.literal("ready").executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            arcade.toggleReady(player, ctx.getSource().getServer());
            return Command.SINGLE_SUCCESS;
        }));

        // /party and /p -> Hypixel-style party with Party Leader; /pc -> party chat shortcut
        dispatcher.register(buildPartyTree("party", arcade, party));
        dispatcher.register(buildPartyTree("p", arcade, party));
        dispatcher.register(Commands.literal("pc")
                .then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            party.sendPartyChat(player, StringArgumentType.getString(ctx, "message"), ctx.getSource().getServer());
                            return Command.SINGLE_SUCCESS;
                        })));

        // /play <game> -> warp straight into any minigame's void waiting lobby
        dispatcher.register(Commands.literal("play")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    GameSelectorMenu.open(player, arcade);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.argument("game", StringArgumentType.word())
                        .suggests(gameSuggestions)
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String gameId = StringArgumentType.getString(ctx, "game");
                            arcade.joinGame(player, gameId, ctx.getSource().getServer());
                            return Command.SINGLE_SUCCESS;
                        })));

        // /bw commands
        dispatcher.register(buildBedWarsTree("bw", arcade, bedWars, arenaSuggestions, teamSuggestions, mapSizeSuggestions, modeSuggestions));

        // /sw commands (SkyWars map switcher: Cherry Shrine Small, Frostspire Medium, Magma Forge Large!)
        dispatcher.register(buildSkyWarsTree("sw", arcade, skyWars, swMapSuggestions));

        // /pit commands (Standalone The Pit: shop, perks, spawn, stats!)
        dispatcher.register(buildPitTree("pit", arcade, pit));

        // /ah & /advancementhunters commands (Advancement Hunters!)
        var advGame = arcade.getAdvancementHuntersGame();
        dispatcher.register(buildAdvancementHuntersTree("ah", arcade, advGame));
        dispatcher.register(buildAdvancementHuntersTree("advancementhunters", arcade, advGame));

        // /mh & /manhunt commands (Classic Minecraft Manhunt!)
        var manhuntGame = arcade.getManhuntGame();
        dispatcher.register(buildManhuntTree("mh", arcade, manhuntGame));
        dispatcher.register(buildManhuntTree("manhunt", arcade, manhuntGame));

        // /rounds commands (ROUNDS Roguelike 1v1 Card Duels!)
        var roundsGame = arcade.getRoundsGame();
        dispatcher.register(buildRoundsTree("rounds", arcade, roundsGame));

        // /kitevolution, /evolve, /ke + /done + /durability (/durablity) commands (Kit Evolution FFA!)
        var kitEvo = arcade.getKitEvolutionGame();
        dispatcher.register(buildKitEvolutionTree("kitevolution", arcade, kitEvo));
        dispatcher.register(buildKitEvolutionTree("evolve", arcade, kitEvo));
        dispatcher.register(buildKitEvolutionTree("ke", arcade, kitEvo));

        // /gungame & /gg commands (Gun Game Pistol FFA on Timberbasin Hollow!)
        var gunGame = arcade.getGunGame();
        dispatcher.register(buildGunGameTree("gungame", arcade, gunGame));
        dispatcher.register(buildGunGameTree("gg", arcade, gunGame));

        // /letterwipe & /lw commands (Letter Wipe fresh random-seed survival!)
        var letterWipe = arcade.getLetterWipeGame();
        dispatcher.register(buildLetterWipeTree("letterwipe", arcade, letterWipe));
        dispatcher.register(buildLetterWipeTree("lw", arcade, letterWipe));

        // /swing, /test, /testing shortcuts
        Command<CommandSourceStack> swingCmd = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            arcade.joinGame(player, "swing", ctx.getSource().getServer());
            return Command.SINGLE_SUCCESS;
        };
        Command<CommandSourceStack> testCmd = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            arcade.joinGame(player, "testing", ctx.getSource().getServer());
            return Command.SINGLE_SUCCESS;
        };
        dispatcher.register(Commands.literal("swing").executes(swingCmd));
        dispatcher.register(Commands.literal("test").executes(testCmd));
        dispatcher.register(Commands.literal("testing").executes(testCmd));

        dispatcher.register(Commands.literal("done")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    return kitEvo.finishKitEditing(player, ctx.getSource().getServer())
                            ? Command.SINGLE_SUCCESS : 0;
                }));
        dispatcher.register(buildDurabilityTree("durability", ffa, kitEvo));
        dispatcher.register(buildDurabilityTree("durablity", ffa, kitEvo));

        // /ffa commands & /ench shortcut (FFA Kit-Builder Lobby + Kit Evolution Winner enchant helper)
        dispatcher.register(buildFfaTree("ffa", buildContext, arcade, ffa));
        dispatcher.register(buildFfaEnchantTree("ench", buildContext, ffa, kitEvo));

        // /finlandia info + subcommands
        dispatcher.register(Commands.literal("finlandia")
                .executes(ctx -> {
                    sendServerInfo(ctx.getSource(), arcade);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("version").executes(ctx -> {
                    sendServerInfo(ctx.getSource(), arcade);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("hub").executes(hubCmd))
                .then(Commands.literal("survival").executes(survivalCmd))
                .then(Commands.literal("swing").executes(swingCmd))
                .then(Commands.literal("test").executes(testCmd))
                .then(Commands.literal("testing").executes(testCmd))
                .then(Commands.literal("menu").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    GameSelectorMenu.open(player, arcade);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("star").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.ensurePlayerHasMenuStar(player);
                    player.sendSystemMessage(Component.literal("Given ★ Game Selector Nether Star!").withStyle(ChatFormatting.GOLD));
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("stopall")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_MODERATOR))
                        .executes(ctx -> {
                            arcade.shutdownAll(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.literal("Stopped & reset all active minigames.")
                                    .withStyle(ChatFormatting.YELLOW), true);
                            return Command.SINGLE_SUCCESS;
                        }))
                .then(buildBedWarsTree("bw", arcade, bedWars, arenaSuggestions, teamSuggestions, mapSizeSuggestions, modeSuggestions))
                .then(buildSkyWarsTree("sw", arcade, skyWars, swMapSuggestions))
                .then(buildPitTree("pit", arcade, pit))
                .then(buildRoundsTree("rounds", arcade, roundsGame))
                .then(buildKitEvolutionTree("kitevolution", arcade, kitEvo))
                .then(buildKitEvolutionTree("evolve", arcade, kitEvo))
                .then(buildGunGameTree("gungame", arcade, gunGame))
                .then(buildFfaTree("ffa", buildContext, arcade, ffa))
                .then(buildAdvancementHuntersTree("ah", arcade, advGame))
                .then(buildManhuntTree("mh", arcade, manhuntGame)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildKitEvolutionTree(
            String literal,
            FinlandiaArcadeManager arcade,
            io.github.landrcy.finlandia.kitevolution.KitEvolutionGame kitEvo
    ) {
        return Commands.literal(literal)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "kitevolution", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("start").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!kitEvo.isParticipant(player.getUUID())) {
                        arcade.joinGame(player, "kitevolution", ctx.getSource().getServer());
                    }
                    kitEvo.startFromLobby(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("done").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    return kitEvo.finishKitEditing(player, ctx.getSource().getServer())
                            ? Command.SINGLE_SUCCESS : 0;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!kitEvo.isParticipant(player.getUUID())) {
                        player.sendSystemMessage(Component.literal("Join Kit Evolution FFA first (/evolve)!").withStyle(ChatFormatting.RED));
                        return 0;
                    }
                    kitEvo.resetKitCommand(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("kit").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    kitEvo.showKitSummaryCommand(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("edit").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!kitEvo.isParticipant(player.getUUID())) {
                        arcade.joinGame(player, "kitevolution", ctx.getSource().getServer());
                    }
                    boolean allowed = kitEvo.getParticipantCount() <= 1
                            || ctx.getSource().permissions().hasPermission(Permissions.COMMANDS_MODERATOR);
                    if (!allowed) {
                        player.sendSystemMessage(Component.literal("Win a round to unlock the Kit Editor!").withStyle(ChatFormatting.RED));
                        return 0;
                    }
                    kitEvo.declareRoundWinner(player.getUUID(), ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private static boolean canUseDurabilityCommand(
            CommandSourceStack src,
            FfaGame ffa,
            io.github.landrcy.finlandia.kitevolution.KitEvolutionGame kitEvo
    ) {
        if (src == null) return false;
        if (src.permissions().hasPermission(Permissions.COMMANDS_MODERATOR)) return true;
        if (src.getEntity() instanceof ServerPlayer sp) {
            return kitEvo.isActiveEditor(sp.getUUID()) || FfaGame.canUseFfaEnchant(src);
        }
        return false;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildDurabilityTree(
            String literal,
            FfaGame ffa,
            io.github.landrcy.finlandia.kitevolution.KitEvolutionGame kitEvo
    ) {
        return Commands.literal(literal)
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Usage: ")
                            .withStyle(ChatFormatting.YELLOW)
                            .append(Component.literal("/durability <uses>").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                            .append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                            .append(Component.literal("/durability <remaining> <max>").withStyle(ChatFormatting.AQUA))
                            .append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                            .append(Component.literal("/durability unbreakable").withStyle(ChatFormatting.GREEN))
                            .append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                            .append(Component.literal("/durability reset").withStyle(ChatFormatting.YELLOW)), false);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("unbreakable").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!canUseDurabilityCommand(ctx.getSource(), ffa, kitEvo)) {
                        player.sendSystemMessage(Component.literal("You can use /durability while editing a kit in Kit Evolution FFA or FFA Kit Lobby!")
                                .withStyle(ChatFormatting.RED));
                        return 0;
                    }
                    return io.github.landrcy.finlandia.kitevolution.KitEvolutionGame.setHeldUnbreakable(player)
                            ? Command.SINGLE_SUCCESS : 0;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!canUseDurabilityCommand(ctx.getSource(), ffa, kitEvo)) {
                        player.sendSystemMessage(Component.literal("You can use /durability while editing a kit in Kit Evolution FFA or FFA Kit Lobby!")
                                .withStyle(ChatFormatting.RED));
                        return 0;
                    }
                    return io.github.landrcy.finlandia.kitevolution.KitEvolutionGame.resetHeldDurability(player)
                            ? Command.SINGLE_SUCCESS : 0;
                }))
                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100_000))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (!canUseDurabilityCommand(ctx.getSource(), ffa, kitEvo)) {
                                player.sendSystemMessage(Component.literal("You can use /durability while editing a kit in Kit Evolution FFA or FFA Kit Lobby!")
                                        .withStyle(ChatFormatting.RED));
                                return 0;
                            }
                            int amt = IntegerArgumentType.getInteger(ctx, "amount");
                            return io.github.landrcy.finlandia.kitevolution.KitEvolutionGame.setHeldDurability(player, amt, amt)
                                    ? Command.SINGLE_SUCCESS : 0;
                        })
                        .then(Commands.argument("max", IntegerArgumentType.integer(1, 100_000))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    if (!canUseDurabilityCommand(ctx.getSource(), ffa, kitEvo)) {
                                        player.sendSystemMessage(Component.literal("You can use /durability while editing a kit in Kit Evolution FFA or FFA Kit Lobby!")
                                                .withStyle(ChatFormatting.RED));
                                        return 0;
                                    }
                                    int rem = IntegerArgumentType.getInteger(ctx, "amount");
                                    int max = IntegerArgumentType.getInteger(ctx, "max");
                                    return io.github.landrcy.finlandia.kitevolution.KitEvolutionGame.setHeldDurability(player, rem, max)
                                            ? Command.SINGLE_SUCCESS : 0;
                                })));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildRoundsTree(
            String literal,
            FinlandiaArcadeManager arcade,
            io.github.landrcy.finlandia.rounds.RoundsGame rounds
    ) {
        Command<CommandSourceStack> settingsCmd = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            if (!rounds.isParticipant(player.getUUID())) {
                arcade.joinGame(player, "rounds", ctx.getSource().getServer());
            }
            rounds.openLobbyConfig(player);
            return Command.SINGLE_SUCCESS;
        };
        return Commands.literal(literal)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "rounds", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("settings").executes(settingsCmd))
                .then(Commands.literal("config").executes(settingsCmd))
                .then(Commands.literal("start").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!rounds.isParticipant(player.getUUID())) {
                        arcade.joinGame(player, "rounds", ctx.getSource().getServer());
                    }
                    rounds.startFromLobby(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("pick")
                        .then(Commands.argument("card", IntegerArgumentType.integer(1, 64))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int oneBased = IntegerArgumentType.getInteger(ctx, "card");
                                    if (!rounds.handleCardPick(player, oneBased - 1)) {
                                        player.sendSystemMessage(Component.literal("No active Perk Card pick for slot " + oneBased + "!")
                                                .withStyle(ChatFormatting.RED));
                                        return 0;
                                    }
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("reroll").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!rounds.handleCardReroll(player)) {
                        player.sendSystemMessage(Component.literal("No match reroll available right now!")
                                .withStyle(ChatFormatting.RED));
                        return 0;
                    }
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("perks").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    rounds.showPerksCommand(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSkyWarsTree(
            String literal,
            FinlandiaArcadeManager arcade,
            SkyWarsGame skyWars,
            SuggestionProvider<CommandSourceStack> swMapSuggestions
    ) {
        Command<CommandSourceStack> sizeHandler = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            String raw = StringArgumentType.getString(ctx, "size");
            Optional<SkyWarsMapSize> sizeOpt = SkyWarsMapSize.fromName(raw);
            if (sizeOpt.isEmpty()) {
                player.sendSystemMessage(Component.literal("Valid SkyWars maps (8): clockwork (4P), small (cherry), aqueduct (8P), medium (frostspire), citadel (8P), large (magma), jade (12P), mega (aetherium 16P)")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
            skyWars.changeMapSize(player, sizeOpt.get(), ctx.getSource().getServer());
            arcade.syncHudToAll(ctx.getSource().getServer());
            return Command.SINGLE_SUCCESS;
        };
        return Commands.literal(literal)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "skywars", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("size")
                        .then(Commands.argument("size", StringArgumentType.word())
                                .suggests(swMapSuggestions)
                                .executes(sizeHandler)))
                .then(Commands.literal("map")
                        .then(Commands.argument("size", StringArgumentType.word())
                                .suggests(swMapSuggestions)
                                .executes(sizeHandler)))
                .then(Commands.literal("ready").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    skyWars.toggleReady(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildPitTree(
            String literal,
            FinlandiaArcadeManager arcade,
            PitGame pit
    ) {
        Command<CommandSourceStack> spawnCmd = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            if (!pit.isParticipant(player.getUUID())) {
                arcade.joinGame(player, "pit", ctx.getSource().getServer());
                return Command.SINGLE_SUCCESS;
            }
            return pit.respawnCommand(player, ctx.getSource().getServer()) ? Command.SINGLE_SUCCESS : 0;
        };
        return Commands.literal(literal)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "pit", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("shop").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    pit.openShop(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("upgrades").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    pit.openUpgrades(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("gear").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    pit.openUpgrades(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("perks").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    pit.openPerks(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("spawn").executes(spawnCmd))
                .then(Commands.literal("respawn").executes(spawnCmd))
                .then(Commands.literal("stats").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PitGame.PitProfile p = pit.getOrCreateProfile(player.getUUID());
                    player.sendSystemMessage(Component.literal("⚔ THE PIT Stats • Level [" + p.getLevel() + "] • "
                                    + pit.getGold(player.getUUID()) + "g • Streak: " + pit.getKillStreak(player.getUUID())
                                    + (pit.getBounty(player.getUUID()) > 0 ? " (Bounty: " + pit.getBounty(player.getUUID()) + "g)" : ""))
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildAdvancementHuntersTree(
            String literal,
            FinlandiaArcadeManager arcade,
            io.github.landrcy.finlandia.advancementhunt.AdvancementHuntersGame adv
    ) {
        return Commands.literal(literal)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "advancementhunters", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("config").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    adv.openLobbyConfig(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("ready").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    adv.toggleReady(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("target").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    adv.announceCurrentTargetToPlayer(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("skip").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    return adv.voteSkipTarget(player, ctx.getSource().getServer()) ? Command.SINGLE_SUCCESS : 0;
                }))
                .then(Commands.literal("points")
                        .then(Commands.argument("points", IntegerArgumentType.integer(1, 50))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    adv.setPointsToWin(IntegerArgumentType.getInteger(ctx, "points"), player, ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("dim")
                        .then(Commands.argument("filter", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    var opt = io.github.landrcy.finlandia.advancementhunt.AdvancementDimensionFilter.fromName(StringArgumentType.getString(ctx, "filter"));
                                    if (opt.isEmpty()) {
                                        player.sendSystemMessage(Component.literal("Valid dimensions: overworld, nether, all").withStyle(ChatFormatting.RED));
                                        return 0;
                                    }
                                    adv.setDimensionFilter(opt.get(), player, ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("diff")
                        .then(Commands.argument("difficulty", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    var opt = io.github.landrcy.finlandia.advancementhunt.AdvancementDifficultyFilter.fromName(StringArgumentType.getString(ctx, "difficulty"));
                                    if (opt.isEmpty()) {
                                        player.sendSystemMessage(Component.literal("Valid difficulties: easy, normal, hard, challenge, all").withStyle(ChatFormatting.RED));
                                        return 0;
                                    }
                                    adv.setDifficultyFilter(opt.get(), player, ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("category")
                        .then(Commands.argument("cat", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    var opt = io.github.landrcy.finlandia.advancementhunt.AdvancementCategoryFilter.fromName(StringArgumentType.getString(ctx, "cat"));
                                    if (opt.isEmpty()) {
                                        player.sendSystemMessage(Component.literal("Valid categories: all, story, adventure, husbandry, nether, end").withStyle(ChatFormatting.RED));
                                        return 0;
                                    }
                                    adv.setCategoryFilter(opt.get(), player, ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("pvp").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    adv.togglePvp(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("keepinv").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    adv.toggleKeepInventory(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("seed")
                        .then(Commands.argument("seed", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String raw = StringArgumentType.getString(ctx, "seed");
                                    if ("random".equalsIgnoreCase(raw)) {
                                        adv.setCustomSeed(java.util.OptionalLong.empty(), player, ctx.getSource().getServer());
                                    } else {
                                        long val;
                                        try { val = Long.parseLong(raw); } catch (NumberFormatException ex) { val = raw.hashCode(); }
                                        adv.setCustomSeed(java.util.OptionalLong.of(val), player, ctx.getSource().getServer());
                                    }
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildManhuntTree(
            String literal,
            FinlandiaArcadeManager arcade,
            io.github.landrcy.finlandia.manhunt.ManhuntGame mh
    ) {
        return Commands.literal(literal)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "manhunt", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("config").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    mh.openLobbyConfig(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("ready").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    mh.toggleReady(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("runner").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    mh.setPreferredRole(player, io.github.landrcy.finlandia.manhunt.ManhuntRole.RUNNER, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("hunter").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    mh.setPreferredRole(player, io.github.landrcy.finlandia.manhunt.ManhuntRole.HUNTER, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("auto").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    mh.setPreferredRole(player, io.github.landrcy.finlandia.manhunt.ManhuntRole.AUTO, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("headstart")
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 300))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    mh.setHeadStartSeconds(IntegerArgumentType.getInteger(ctx, "seconds"), player, ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("compass").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    mh.toggleAutoUpdateCompass(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("ff").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    mh.toggleHunterFriendlyFire(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("seed")
                        .then(Commands.argument("seed", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String raw = StringArgumentType.getString(ctx, "seed");
                                    if ("random".equalsIgnoreCase(raw)) {
                                        mh.setCustomSeed(java.util.OptionalLong.empty(), player, ctx.getSource().getServer());
                                    } else {
                                        long val;
                                        try { val = Long.parseLong(raw); } catch (NumberFormatException ex) { val = raw.hashCode(); }
                                        mh.setCustomSeed(java.util.OptionalLong.of(val), player, ctx.getSource().getServer());
                                    }
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildFfaEnchantTree(
            String literal,
            CommandBuildContext buildContext,
            FfaGame ffa,
            io.github.landrcy.finlandia.kitevolution.KitEvolutionGame kitEvo
    ) {
        return Commands.literal(literal)
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Usage (in Kit Evolution Editor or FFA Kit Lobby): ")
                            .withStyle(ChatFormatting.YELLOW)
                            .append(Component.literal("/enchant <enchantment> [level]").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
                            .append(Component.literal(" or ").withStyle(ChatFormatting.YELLOW))
                            .append(Component.literal("/ench clear").withStyle(ChatFormatting.AQUA)), false);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("clear").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (kitEvo != null && kitEvo.isActiveEditor(player.getUUID())) {
                        var held = player.getMainHandItem();
                        if (held.isEmpty()) return 0;
                        held.remove(net.minecraft.core.component.DataComponents.ENCHANTMENTS);
                        player.containerMenu.broadcastChanges();
                        player.sendSystemMessage(Component.literal("Cleared enchantments from " + held.getHoverName().getString() + ".")
                                .withStyle(ChatFormatting.YELLOW));
                        return Command.SINGLE_SUCCESS;
                    }
                    return ffa.clearHeldEnchantments(player) ? Command.SINGLE_SUCCESS : 0;
                }))
                .then(Commands.argument("enchantment", ResourceArgument.resource(buildContext, Registries.ENCHANTMENT))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            var holder = ResourceArgument.getEnchantment(ctx, "enchantment");
                            if (kitEvo != null && kitEvo.isActiveEditor(player.getUUID())) {
                                return kitEvo.enchantHeldItem(player, holder, holder.value().getMaxLevel())
                                        ? Command.SINGLE_SUCCESS : 0;
                            }
                            return ffa.enchantHeldItem(player, holder, holder.value().getMaxLevel())
                                    ? Command.SINGLE_SUCCESS : 0;
                        })
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 10))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    var holder = ResourceArgument.getEnchantment(ctx, "enchantment");
                                    int level = IntegerArgumentType.getInteger(ctx, "level");
                                    if (kitEvo != null && kitEvo.isActiveEditor(player.getUUID())) {
                                        return kitEvo.enchantHeldItem(player, holder, level)
                                                ? Command.SINGLE_SUCCESS : 0;
                                    }
                                    return ffa.enchantHeldItem(player, holder, level)
                                            ? Command.SINGLE_SUCCESS : 0;
                                })));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildFfaTree(
            String literal,
            CommandBuildContext buildContext,
            FinlandiaArcadeManager arcade,
            FfaGame ffa
    ) {
        Command<CommandSourceStack> dropCmd = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            if (!ffa.isParticipant(player.getUUID())) {
                arcade.joinGame(player, "ffa", ctx.getSource().getServer());
                return Command.SINGLE_SUCCESS;
            }
            return ffa.dropIntoArena(player, ctx.getSource().getServer()) ? Command.SINGLE_SUCCESS : 0;
        };
        return Commands.literal(literal)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "ffa", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("help").executes(ctx -> {
                    sendFfaHelp(ctx.getSource());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("drop").executes(dropCmd))
                .then(Commands.literal("play").executes(dropCmd))
                .then(Commands.literal("lobby").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!ffa.isParticipant(player.getUUID())) {
                        arcade.joinGame(player, "ffa", ctx.getSource().getServer());
                        return Command.SINGLE_SUCCESS;
                    }
                    return ffa.returnToLobby(player, ctx.getSource().getServer()) ? Command.SINGLE_SUCCESS : 0;
                }))
                .then(Commands.literal("savekit").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    return ffa.saveCurrentKit(player) ? Command.SINGLE_SUCCESS : 0;
                }))
                .then(Commands.literal("starter").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    return ffa.loadStarterKitInLobby(player) ? Command.SINGLE_SUCCESS : 0;
                }))
                .then(Commands.literal("clear").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    return ffa.clearLobbyInventory(player) ? Command.SINGLE_SUCCESS : 0;
                }))
                .then(buildFfaEnchantTree("enchant", buildContext, ffa, null))
                .then(Commands.literal("rotate")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_MODERATOR)
                                || (src.getEntity() instanceof ServerPlayer sp
                                && ffa.isParticipant(sp.getUUID())
                                && ffa.getParticipantCount() <= 1))
                        .executes(ctx -> {
                            ServerLevel ffaLevel = ctx.getSource().getServer().getLevel(FinlandiaWorlds.FFA_DIMENSION);
                            if (ffaLevel == null) {
                                ctx.getSource().sendFailure(Component.literal("Dimension finlandia:ffa is unavailable."));
                                return 0;
                            }
                            ffa.rotateArenaSlice(ffaLevel, ctx.getSource().getServer(), true);
                            return Command.SINGLE_SUCCESS;
                        }));
    }

    private static void sendFfaHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("• FFA Commands (16-Chunk Custom Kit PvP) •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        source.sendSuccess(() -> Component.literal("  /ffa").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Join the Creative Kit-Builder Sky Lobby (NO command items!)").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /enchant <enchantment> [level]").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(" (or /ench, /ffa enchant) - Enchant your held item in Kit Lobby").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /ffa drop (or /ffa play)").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(" - Save kit & Sky-Drop with Elytra (invincible -> kit on land!)").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /ffa savekit | /ffa starter | /ffa clear | /ffa lobby").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(" - Manage custom kit or return to Kit Lobby").withStyle(ChatFormatting.GRAY)), false);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildPartyTree(
            String literal,
            FinlandiaArcadeManager arcade,
            PartyManager party
    ) {
        return Commands.literal(literal)
                .executes(ctx -> {
                    sendPartyHelp(ctx.getSource());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("help").executes(ctx -> {
                    sendPartyHelp(ctx.getSource());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("list").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    party.sendList(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer sender = ctx.getSource().getPlayerOrException();
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    party.invite(sender, target, ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("accept")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            party.accept(player, null, ctx.getSource().getServer());
                            return Command.SINGLE_SUCCESS;
                        })
                        .then(Commands.argument("leader", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    party.accept(player, StringArgumentType.getString(ctx, "leader"), ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("decline")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            party.decline(player, null, ctx.getSource().getServer());
                            return Command.SINGLE_SUCCESS;
                        })
                        .then(Commands.argument("leader", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    party.decline(player, StringArgumentType.getString(ctx, "leader"), ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    party.leave(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("kick")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer leader = ctx.getSource().getPlayerOrException();
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    party.kick(leader, target, ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("promote")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer leader = ctx.getSource().getPlayerOrException();
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    party.promote(leader, target, ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("disband").executes(ctx -> {
                    ServerPlayer leader = ctx.getSource().getPlayerOrException();
                    party.disband(leader, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("warp").executes(ctx -> {
                    ServerPlayer leader = ctx.getSource().getPlayerOrException();
                    arcade.warpPartyToLeader(leader, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("chat")
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    party.sendPartyChat(player, StringArgumentType.getString(ctx, "message"), ctx.getSource().getServer());
                                    return Command.SINGLE_SUCCESS;
                                })));
    }

    private static void sendPartyHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("• Party Commands (/party or /p) •").withStyle(ChatFormatting.BLUE, ChatFormatting.BOLD), false);
        source.sendSuccess(() -> Component.literal("  /party invite <player>").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Create a party (as ★ Leader) & invite a player").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /party accept | /party decline").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Respond to a party invite").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /party list | /party leave | /pc <msg>").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - View party, leave, or send party chat").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /party promote <player> | /party kick <player>").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" - Leader: transfer leadership or kick").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /party warp | /party disband").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" - Leader: warp everyone to your game or disband").withStyle(ChatFormatting.GRAY)), false);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildBedWarsTree(
            String literal,
            FinlandiaArcadeManager arcade,
            BedWarsManager bedWars,
            SuggestionProvider<CommandSourceStack> arenaSuggestions,
            SuggestionProvider<CommandSourceStack> teamSuggestions,
            SuggestionProvider<CommandSourceStack> mapSizeSuggestions,
            SuggestionProvider<CommandSourceStack> modeSuggestions
    ) {
        Command<CommandSourceStack> sizeHandler = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            String raw = StringArgumentType.getString(ctx, "size");
            Optional<BedWarsMapSize> sizeOpt = BedWarsMapSize.fromName(raw);
            if (sizeOpt.isEmpty()) {
                player.sendSystemMessage(Component.literal("Valid Bed Wars maps: ruins (1v1), lighthouse, temple, sakura, dreamgrove (small), eastwood (medium), aquarium (large)")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
            bedWars.changeMapSize(player, sizeOpt.get());
            return Command.SINGLE_SUCCESS;
        };

        Command<CommandSourceStack> modeHandler = ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            String raw = StringArgumentType.getString(ctx, "mode");
            Optional<BedWarsGameMode> modeOpt = BedWarsGameMode.fromName(raw);
            if (modeOpt.isEmpty()) {
                player.sendSystemMessage(Component.literal("Valid Bed Wars modes: 1v1, 2v2, 3v3, 4v4, 1v1v1v1, 2v2v2v2, 3v3v3v3, 4v4v4v4")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
            bedWars.changeGameMode(player, modeOpt.get());
            return Command.SINGLE_SUCCESS;
        };

        return Commands.literal(literal)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "bedwars", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("help").executes(ctx -> {
                    sendBedWarsHelp(ctx.getSource());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("list").executes(ctx -> {
                    handleList(ctx.getSource(), bedWars);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("ready").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    bedWars.toggleReady(player);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("mode")
                        .then(Commands.argument("mode", StringArgumentType.word())
                                .suggests(modeSuggestions)
                                .executes(modeHandler)))
                .then(Commands.literal("size")
                        .then(Commands.argument("size", StringArgumentType.word())
                                .suggests(mapSizeSuggestions)
                                .executes(sizeHandler)))
                .then(Commands.literal("map")
                        .then(Commands.argument("size", StringArgumentType.word())
                                .suggests(mapSizeSuggestions)
                                .executes(sizeHandler)))
                .then(Commands.literal("create")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_MODERATOR))
                        .then(Commands.argument("arena", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String arenaName = StringArgumentType.getString(ctx, "arena");
                                    handleCreateVoidArena(player, bedWars, arenaName, BedWarsMapSize.DEFAULT);
                                    return Command.SINGLE_SUCCESS;
                                })
                                .then(Commands.argument("size", StringArgumentType.word())
                                        .suggests(mapSizeSuggestions)
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            String arenaName = StringArgumentType.getString(ctx, "arena");
                                            String rawSize = StringArgumentType.getString(ctx, "size");
                                            Optional<BedWarsMapSize> sizeOpt = BedWarsMapSize.fromName(rawSize);
                                            if (sizeOpt.isEmpty()) {
                                                player.sendSystemMessage(Component.literal("Valid Bed Wars maps: ruins (1v1), lighthouse, temple, sakura, dreamgrove (small), eastwood (medium), aquarium (large)")
                                                        .withStyle(ChatFormatting.RED));
                                                return 0;
                                            }
                                            handleCreateVoidArena(player, bedWars, arenaName, sizeOpt.get());
                                            return Command.SINGLE_SUCCESS;
                                        }))))
                .then(Commands.literal("join")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            arcade.joinGame(player, "bedwars", ctx.getSource().getServer());
                            return Command.SINGLE_SUCCESS;
                        })
                        .then(Commands.argument("arena", StringArgumentType.word())
                                .suggests(arenaSuggestions)
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String arenaName = StringArgumentType.getString(ctx, "arena");
                                    bedWars.joinArena(player, arenaName);
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("team")
                        .then(Commands.argument("color", StringArgumentType.word())
                                .suggests(teamSuggestions)
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String raw = StringArgumentType.getString(ctx, "color");
                                    Optional<BedWarsTeamColor> colorOpt = BedWarsTeamColor.fromName(raw);
                                    if (colorOpt.isEmpty()) {
                                        player.sendSystemMessage(Component.literal("Valid teams: red, blue, green, yellow")
                                                .withStyle(ChatFormatting.RED));
                                        return 0;
                                    }
                                    bedWars.selectTeam(player, colorOpt.get());
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("start")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_MODERATOR))
                        .then(Commands.argument("arena", StringArgumentType.word())
                                .suggests(arenaSuggestions)
                                .executes(ctx -> {
                                    String arenaName = StringArgumentType.getString(ctx, "arena");
                                    if (bedWars.forceStart(arenaName, ctx.getSource().getServer())) {
                                        ctx.getSource().sendSuccess(() -> Component.literal("Force-started BedWars arena '" + arenaName + "'!")
                                                .withStyle(ChatFormatting.GREEN), true);
                                    } else {
                                        ctx.getSource().sendFailure(Component.literal("Could not start '" + arenaName + "'."));
                                    }
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("stop")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_MODERATOR))
                        .then(Commands.argument("arena", StringArgumentType.word())
                                .suggests(arenaSuggestions)
                                .executes(ctx -> {
                                    String arenaName = StringArgumentType.getString(ctx, "arena");
                                    if (bedWars.forceStop(arenaName, ctx.getSource().getServer())) {
                                        ctx.getSource().sendSuccess(() -> Component.literal("Stopped & reset BedWars arena '" + arenaName + "'.")
                                                .withStyle(ChatFormatting.YELLOW), true);
                                    } else {
                                        ctx.getSource().sendFailure(Component.literal("Unknown BedWars arena: " + arenaName));
                                    }
                                    return Command.SINGLE_SUCCESS;
                                })));
    }

    private static void handleCreateVoidArena(
            ServerPlayer player,
            BedWarsManager bedWars,
            String arenaName,
            BedWarsMapSize mapSize
    ) {
        ServerLevel voidLevel = FinlandiaWorlds.getVoidLevel(player.level().getServer());
        int offset = bedWars.getSessions().size() * 320;
        BlockPos center = FinlandiaWorlds.BEDWARS_CENTER.offset(0, 0, offset);
        try {
            bedWars.createAndBuildArena(voidLevel.getServer(), voidLevel, arenaName, center, mapSize);
            player.sendSystemMessage(Component.literal("Built pure-VOID ")
                    .withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(mapSize.getDisplayName().toUpperCase()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal(" BedWars arena '").withStyle(ChatFormatting.GREEN))
                    .append(Component.literal(arenaName).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal("' in finlandia:void_arena! Join with /bw join " + arenaName)
                            .withStyle(ChatFormatting.GREEN)));
        } catch (IllegalStateException ex) {
            player.sendSystemMessage(Component.literal(ex.getMessage()).withStyle(ChatFormatting.RED));
        }
    }

    private static void handleList(CommandSourceStack source, BedWarsManager bedWars) {
        if (bedWars.getSessions().isEmpty()) {
            source.sendSuccess(() -> Component.literal("Click Bed Wars in your ★ Nether Star menu (or run /bw) to auto-create the Void arena!")
                    .withStyle(ChatFormatting.YELLOW), false);
            return;
        }
        source.sendSuccess(() -> Component.literal("• BedWars Void Arenas •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (BedWarsSession session : bedWars.getSessions()) {
            source.sendSuccess(() -> Component.literal("  " + session.getArena().getName() + " ")
                    .withStyle(ChatFormatting.WHITE)
                    .append(Component.literal("[" + session.getArena().getMapSize().getMapName()
                            + " • " + session.getGameMode().getDisplayName() + "] ").withStyle(ChatFormatting.GOLD))
                    .append(Component.literal("[" + session.getState().name() + "] ").withStyle(ChatFormatting.AQUA))
                    .append(Component.literal("(" + session.getParticipantCount() + "/" + session.getGameMode().getMaxPlayers() + " players, "
                            + session.getReadyCount() + "/" + session.getRequiredReadyCount() + " ready)").withStyle(ChatFormatting.GRAY)), false);
        }
    }

    private static void sendServerInfo(CommandSourceStack source, FinlandiaArcadeManager arcade) {
        int online = source.getServer().getPlayerList().getPlayerCount();
        source.sendSuccess(() -> Component.literal("• " + FinlandiaMod.SERVER_NAME + " •")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        source.sendSuccess(() -> Component.literal("players online: " + online).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.literal("version: " + FinlandiaMod.getModVersion()).withStyle(ChatFormatting.AQUA), false);
        StringBuilder names = new StringBuilder();
        for (FinlandiaGame g : arcade.getGames()) {
            if (!names.isEmpty()) {
                names.append(", ");
            }
            names.append(g.displayName());
        }
        source.sendSuccess(() -> Component.literal("Games (" + arcade.getGames().size() + "): " + names).withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal("Commands: /hub | /survival | /menu | /play <game> | /ah | /mh | /pit | /sw | /ffa | /enchant | /party | /ready | /bw | /leave")
                .withStyle(ChatFormatting.YELLOW), false);
    }

    private static void sendBedWarsHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("• Finlandia Minigames Commands •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        source.sendSuccess(() -> Component.literal("  /hub (or /lobby)").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Warp to the Grand Octagonal Floating-Islands Sky Hub").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /survival").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Warp back to the regular Survival Overworld").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /menu (or /play <game>)").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Open the Game Selector menu (7 games)").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /pit | /pit shop | /pit perks | /pit spawn").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" - The Pit (Gladiator Ring): Sky-Dome Slow-Falling PvP, Gold & Perks!").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /sw | /sw map <clockwork|small|aqueduct|medium|citadel|large|jade|mega>").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(" - SkyWars: 8 Custom Maps across 5 Scales (Mini 4P → Mega 16P)!").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /ffa | /ffa drop | /enchant <name> [lvl]").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(" - 16×16 Open-Void FFA: Unbreakable Kits, Infinite Stacks & Kill-Refresh Totems!").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /party (or /p)").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Create & lead a party (invite, warp, chat, team together)").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /ready (or /bw ready)").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Toggle Ready in Bed Wars, Pillars of Fortune, or SkyWars lobby").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /bw mode <1v1|2v2|3v3|4v4|1v1v1v1|2v2v2v2|3v3v3v3|4v4v4v4>").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Pick any 2-team or 4-team Bed Wars gamemode").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /bw map <ruins|lighthouse|temple|sakura|dreamgrove|eastwood|aquarium>").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Pick any of the 7 Bed Wars maps (4× 1v1 + 3× 4-Team)!").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /leave").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Exit your current minigame or real map cleanly").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /finlandia star | /finlandia survival | /finlandia leave").withStyle(ChatFormatting.GOLD), false);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildGunGameTree(
            String literal,
            FinlandiaArcadeManager arcade,
            io.github.landrcy.finlandia.gungame.GunGame gunGame
    ) {
        return Commands.literal(literal)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "gungame", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("join").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "gungame", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("ready").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    gunGame.toggleReady(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("start").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!gunGame.isParticipant(player.getUUID())) {
                        arcade.joinGame(player, "gungame", ctx.getSource().getServer());
                    }
                    gunGame.startFromLobby(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("mode")
                        .then(Commands.argument("mode", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String raw = StringArgumentType.getString(ctx, "mode");
                                    if (!gunGame.setGameModeByName(raw, player)) {
                                        player.sendSystemMessage(Component.literal("Modes: full, firearms, melee, pistol, deagle, m16, barrett, railgun")
                                                .withStyle(ChatFormatting.YELLOW));
                                        return 0;
                                    }
                                    return Command.SINGLE_SUCCESS;
                                })))
                .then(Commands.literal("kills")
                        .then(Commands.argument("target", IntegerArgumentType.integer(1, 30))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int target = IntegerArgumentType.getInteger(ctx, "target");
                                    gunGame.setKillsToWinOption(target);
                                    player.sendSystemMessage(Component.literal("🔫 Gun Game target set to "
                                            + gunGame.getKillsToWin() + " kills.")
                                            .withStyle(ChatFormatting.GOLD));
                                    return Command.SINGLE_SUCCESS;
                                })));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildLetterWipeTree(
            String literal,
            FinlandiaArcadeManager arcade,
            io.github.landrcy.finlandia.letterwipe.LetterWipeGame lw
    ) {
        LiteralArgumentBuilder<CommandSourceStack> nowCmd = Commands.literal("now")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!lw.triggerNow(player, null, ctx.getSource().getServer())) {
                        player.sendSystemMessage(Component.literal("Start a Letter Wipe match first (or wait for the current sweep to finish)!")
                                .withStyle(ChatFormatting.YELLOW));
                        return 0;
                    }
                    return Command.SINGLE_SUCCESS;
                });
        for (char c = 'a'; c <= 'z'; c++) {
            final char letter = Character.toUpperCase(c);
            nowCmd.then(Commands.literal(String.valueOf(c)).executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                if (!lw.triggerNow(player, letter, ctx.getSource().getServer())) {
                    player.sendSystemMessage(Component.literal("Start a Letter Wipe match first (or wait for the current sweep to finish)!")
                            .withStyle(ChatFormatting.YELLOW));
                    return 0;
                }
                return Command.SINGLE_SUCCESS;
            }));
        }

        return Commands.literal(literal)
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "letterwipe", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("join").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.joinGame(player, "letterwipe", ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("ready").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    lw.toggleReady(player, ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("start").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!lw.isParticipant(player.getUUID())) {
                        arcade.joinGame(player, "letterwipe", ctx.getSource().getServer());
                    }
                    lw.startMatch(ctx.getSource().getServer());
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    arcade.leaveCurrentGame(player, ctx.getSource().getServer(), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("toggle").executes(ctx -> {
                    boolean nowOn = lw.setWipesEnabled(!lw.isWipesEnabled(), ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("Letter Wipe auto-wipes: " + (nowOn ? "ON" : "OFF"))
                            .withStyle(nowOn ? ChatFormatting.GREEN : ChatFormatting.YELLOW), true);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("on").executes(ctx -> {
                    lw.setWipesEnabled(true, ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("Letter Wipe auto-wipes: ON").withStyle(ChatFormatting.GREEN), true);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("off").executes(ctx -> {
                    lw.setWipesEnabled(false, ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.literal("Letter Wipe auto-wipes: OFF").withStyle(ChatFormatting.YELLOW), true);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("status").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Letter Wipe: "
                            + lw.getState() + " | Auto-Wipes=" + (lw.isWipesEnabled() ? "ON" : "OFF")
                            + " | Interval=" + lw.getIntervalSeconds() + "s | Seed=" + lw.getActiveSeed())
                            .withStyle(ChatFormatting.GOLD), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(nowCmd);
    }
}
