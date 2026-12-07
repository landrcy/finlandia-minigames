package io.github.landrcy.finlandia.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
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
import io.github.landrcy.finlandia.games.FinlandiaGame;
import io.github.landrcy.finlandia.hub.FinlandiaArcadeManager;
import io.github.landrcy.finlandia.hub.GameSelectorMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.Locale;
import java.util.Optional;

/**
 * Brigadier commands for {@code /hub}, {@code /lobby}, {@code /menu}, {@code /play}, {@code /ready},
 * {@code /party} ({@code /p}, {@code /pc}), {@code /bw}, and {@code /finlandia}.
 */
public final class FinlandiaCommands {

    private FinlandiaCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, FinlandiaArcadeManager arcade) {
        BedWarsManager bedWars = arcade.getBedWarsManager();
        PartyManager party = arcade.getPartyManager();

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
                if (mapLower.startsWith(rem)) {
                    builder.suggest(mapLower);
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

        // /finlandia info + /finlandia bw ... + /finlandia play ... + /finlandia hub + /finlandia survival + /finlandia stopall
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
                .then(buildBedWarsTree("bw", arcade, bedWars, arenaSuggestions, teamSuggestions, mapSizeSuggestions, modeSuggestions)));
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
                player.sendSystemMessage(Component.literal("Valid Bed Wars maps: 1v1 (ruins), small (dreamgrove), medium (eastwood), large (aquarium)")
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
                                                player.sendSystemMessage(Component.literal("Valid Bed Wars maps: 1v1 (ruins), small (dreamgrove), medium (eastwood), large (aquarium)")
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
        source.sendSuccess(() -> Component.literal("Commands: /hub | /survival | /menu | /play <game> | /party | /ready | /bw mode <1v1..4v4v4v4> | /leave")
                .withStyle(ChatFormatting.YELLOW), false);
    }

    private static void sendBedWarsHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("• Finlandia Minigames Commands •").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        source.sendSuccess(() -> Component.literal("  /hub (or /lobby)").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Warp to the Grand Floating-Islands Sky Hub").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /survival").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Warp back to the regular Survival Overworld").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /menu (or /play <game>)").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Open the Game Selector menu (4 games)").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /party (or /p)").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Create & lead a party (invite, warp, chat, team together)").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /ready (or /bw ready)").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Toggle Ready in Bed Wars, Pillars of Fortune, or SkyWars lobby").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /bw mode <1v1|2v2|3v3|4v4|1v1v1v1|2v2v2v2|3v3v3v3|4v4v4v4>").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Pick any 2-team or 4-team Bed Wars gamemode").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /bw map <1v1|dreamgrove|eastwood|aquarium>").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Pick 1v1 (Ruins), Small (Dreamgrove), Medium (Eastwood), or Large (Aquarium)").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /leave").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Exit your current minigame or real map cleanly").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /bw").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Warp straight into Bed Wars").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("  /finlandia star | /finlandia survival | /finlandia leave").withStyle(ChatFormatting.GOLD), false);
    }
}
