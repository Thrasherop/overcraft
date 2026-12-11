package dev.overcraft.hero;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;

/**
 * The operators' command (#23), for testing and for servers: {@code /overcraft reset [players]} readies every
 * cooldown and refills the ammo; {@code /overcraft ult [players] [percent]} sets the ult charge (100% by default);
 * {@code /overcraft perks [players] [level]} sets the perk level (1-3, 3 by default) with no perks picked, so they can
 * be picked again (#36). Without players, the one running it. {@code /overcraft team join <team>} and {@code /overcraft
 * team leave} change the player's own team, for everyone while the allow_team_change rule is on (Teams).
 */
public final class OvercraftCommand {
	private OvercraftCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		// /overcraft team is for everyone (Teams.ALLOW_TEAM_CHANGE decides); the rest is for operators
		dispatcher.register(Commands.literal("overcraft")
			.then(Commands.literal("team")
				.then(Commands.literal("leave").executes(c -> team(c, "")))
				.then(Commands.literal("join").then(Commands.argument("team", StringArgument.word())
					.suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, c, b) -> SuggestionContext.suggest(teamNames(server), b)))
					.executes(c -> team(c, StringArgument.getString(c, "team"))))))
			.then(Commands.literal("reset")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.executes(c -> reset(c, List.of(c.getSource().getPlayerOrException())))
				.then(Commands.argument("players", EntityArgument.players())
					.executes(c -> reset(c, EntityArgument.getPlayers(c, "players")))))
			.then(Commands.literal("ult")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.executes(c -> ult(c, List.of(c.getSource().getPlayerOrException()), 100))
				.then(Commands.argument("players", EntityArgument.players())
					.executes(c -> ult(c, EntityArgument.getPlayers(c, "players"), 100))
					.then(Commands.argument("percent", IntegerArgument.integer(0, 100))
						.executes(c -> ult(c, EntityArgument.getPlayers(c, "players"), IntegerArgument.getInteger(c, "percent"))))))
			.then(Commands.literal("perks")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.executes(c -> perks(c, List.of(c.getSource().getPlayerOrException()), 3))
				.then(Commands.argument("players", EntityArgument.players())
					.executes(c -> perks(c, EntityArgument.getPlayers(c, "players"), 3))
					.then(Commands.argument("level", IntegerArgument.integer(1, 3))
						.executes(c -> perks(c, EntityArgument.getPlayers(c, "players"), IntegerArgument.getInteger(c, "level")))))));
		// /giveult [players] [percent]: the same as /overcraft ult, shorter, for testing (the owner, 2026-10-27): yourself,
		// to full, with no arguments
		dispatcher.register(Commands.literal("giveult")
			.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.executes(c -> ult(c, List.of(c.getSource().getPlayerOrException()), 100))
			.then(Commands.argument("players", EntityArgument.players())
				.executes(c -> ult(c, EntityArgument.getPlayers(c, "players"), 100))
				.then(Commands.argument("percent", IntegerArgument.integer(0, 100))
					.executes(c -> ult(c, EntityArgument.getPlayers(c, "players"), IntegerArgument.getInteger(c, "percent"))))));
		// /changehero <hero> [players]: an operator's hero change, anywhere and any time (#156, the owner): a free pick, then
		// the select's own path (kit, perks, hero mode on), as the select screen does near a bed
		// /changehero alone opens the select screen, a free pick anywhere (the owner: "/changehero should pull up the UI", #165)
		dispatcher.register(Commands.literal("changehero")
			.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.executes(c -> openSelect(c, List.of(c.getSource().getPlayerOrException())))
			.then(Commands.argument("hero", StringArgument.word())
				.suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, c, b) -> SuggestionContext.suggest(heroIds(), b)))
				.executes(c -> changeHero(c, List.of(c.getSource().getPlayerOrException()), StringArgument.getString(c, "hero")))
				.then(Commands.argument("players", EntityArgument.players())
					.executes(c -> changeHero(c, EntityArgument.getPlayers(c, "players"), StringArgument.getString(c, "hero"))))));
		// /perks [players] [level] and /perks reset [players]: /overcraft perks, shorter (#157, the owner): level 3 by default;
		// reset puts them back to level 1, nothing earned or picked
		dispatcher.register(Commands.literal("perks")
			.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.executes(c -> perks(c, List.of(c.getSource().getPlayerOrException()), 3))
			.then(Commands.literal("reset")
				.executes(c -> perks(c, List.of(c.getSource().getPlayerOrException()), 1))
				.then(Commands.argument("players", EntityArgument.players())
					.executes(c -> perks(c, EntityArgument.getPlayers(c, "players"), 1))))
			.then(Commands.argument("players", EntityArgument.players())
				.executes(c -> perks(c, EntityArgument.getPlayers(c, "players"), 3))
				.then(Commands.argument("level", IntegerArgument.integer(1, 3))
					.executes(c -> perks(c, EntityArgument.getPlayers(c, "players"), IntegerArgument.getInteger(c, "level"))))));
		// /overcraft potg disk|highlights|watch [n]|now: Play of the Game, dev builds only (runClient sets overcraft.dev): the
		// recorders' disk, the caller's saved highlights, watching one alone (the highlight viewer's code path, until its menu
		// is built), and the POTG now (the dragon's choice, everyone, the world held), for testing
		if (Boolean.getBoolean("overcraft.dev")) {
			dispatcher.register(Commands.literal("overcraft").then(Commands.literal("potg")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("disk").executes(c -> potg(c, dev.overcraft.potg.PotgRecorder.report(c.getSource().getServer()))))
				.then(Commands.literal("highlights").executes(c -> potg(c, dev.overcraft.potg.Highlights.of(c.getSource().getServer(),
					c.getSource().getPlayerOrException().getUUID()).toString())))
				.then(Commands.literal("watch").executes(c -> watch(c, 0))
					.then(Commands.argument("n", IntegerArgument.integer(0, dev.overcraft.potg.Highlights.KEPT - 1))
						.executes(c -> watch(c, IntegerArgument.getInteger(c, "n")))))
				.then(Commands.literal("now").executes(c -> {
					var choice = dev.overcraft.potg.PlayScore.choose(c.getSource().getServer(), 0);
					return potg(c, choice == null ? "No highlights yet" : dev.overcraft.potg.PotgReplay.startPotg(c.getSource().getServer(),
						dev.overcraft.potg.PotgReplay.show(choice.highlight(), choice.owner())));
				}))));
		}
	}

	private static int watch(CommandContext<CommandSourceStack> c, int n) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		var list = dev.overcraft.potg.Highlights.of(c.getSource().getServer(), player.getUUID());
		return potg(c, n >= list.size() ? "No highlight " + n + " (" + list.size() + " kept)"
			: dev.overcraft.potg.PotgReplay.watchHighlight(player, player.getUUID(), list.get(n)));
	}

	private static int potg(CommandContext<CommandSourceStack> c, String result) {
		c.getSource().sendSuccess(() -> Component.literal(result), false);
		return 1;
	}

	private static int team(CommandContext<CommandSourceStack> c, String name) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		Component result = Teams.join(player, name);
		c.getSource().sendSuccess(() -> result, false);
		return 1;
	}

	/** Blue and Red (made when first joined) and every team that exists. */
	private static java.util.Set<String> teamNames(net.minecraft.server.MinecraftServer server) {
		java.util.Set<String> names = new java.util.TreeSet<>(List.of(Teams.BLUE, Teams.RED));
		names.addAll(server.getScoreboard().getTeamNames());
		return names;
	}

	private static List<String> heroIds() {
		List<String> ids = new java.util.ArrayList<>();
		for (Hero h : Hero.values()) {
			if (h.playable && HeroManager.kit(h) != null) {
				ids.add(h.id);
			}
		}
		return ids;
	}

	private static int changeHero(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players, String id) {
		Hero hero = Hero.byId(id);
		if (hero == null || !hero.playable || HeroManager.kit(hero) == null) {
			c.getSource().sendFailure(Component.translatable("overcraft.command.changehero.unknown", id));
			return 0;
		}
		int done = 0;
		for (ServerPlayer player : players) {
			if (!player.isAlive()) {
				// a pick fills the hero's health: on a dead player it brought them back on the server while their screen still
				// said they'd died, and their Respawn was then refused (found testing, 2026-11-16): they respawn first
				c.getSource().sendFailure(Component.translatable("overcraft.command.changehero.dead", player.getName()));
				continue;
			}
			HeroManager.forceSelect(player, hero);
			done++;
		}
		int count = done;
		c.getSource().sendSuccess(() -> Component.translatable("overcraft.command.changehero", count, hero.id), true);
		return done;
	}

	/** Opens the hero select on their screens, a free pick wherever they are (#165); not for the dead. */
	private static int openSelect(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) {
		int done = 0;
		for (ServerPlayer player : players) {
			if (!player.isAlive()) {
				c.getSource().sendFailure(Component.translatable("overcraft.command.changehero.dead", player.getName()));
				continue;
			}
			HeroManager.allowFreePick(player);
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, new dev.overcraft.net.OpenSelectPayload());
			done++;
		}
		return done;
	}

	private static int perks(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players, int level) {
		int done = 0;
		for (ServerPlayer player : players) {
			HeroState s = HeroManager.state(player);
			if (s == null || s.hero == null) {
				continue;
			}
			s.perkXp = level == 1 ? 0 : level == 2 ? Perks.minorXp(s.hero) : Perks.majorXp(s.hero);
			s.minorPerk = s.majorPerk = null;
			HeroManager.savePerks(player, s);
			done++;
		}
		int count = done;
		c.getSource().sendSuccess(() -> Component.translatable("overcraft.command.perks", count, level), true);
		return done;
	}

	private static int reset(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) throws CommandSyntaxException {
		int done = 0;
		for (ServerPlayer player : players) {
			HeroState s = HeroManager.state(player);
			if (s == null || s.hero == null) {
				continue;
			}
			s.ability1Cooldown = s.ability2Cooldown = s.ability3Cooldown = 0;
			s.meleeCooldown = 0;
			s.weaponRecovery = 0;
			s.primaryReload = s.secondaryReload = -1;
			HeroKit kit = HeroManager.kit(s.hero);
			if (kit != null) {
				kit.equip(player, s);
			}
			done++;
		}
		int count = done;
		c.getSource().sendSuccess(() -> Component.translatable("overcraft.command.reset", count), true);
		return done;
	}

	private static int ult(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players, int percent) {
		int done = 0;
		for (ServerPlayer player : players) {
			HeroState s = HeroManager.state(player);
			if (s == null || s.hero == null) {
				continue;
			}
			s.ultCharge = 0;
			Combat.addUltCharge(player, Combat.ultCost(s) * percent / 100.0);
			done++;
		}
		int count = done;
		c.getSource().sendSuccess(() -> Component.translatable("overcraft.command.ult", count, percent), true);
		return done;
	}
}
