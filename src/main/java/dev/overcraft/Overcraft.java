package dev.overcraft;

import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.Perk;
import dev.overcraft.hero.Perks;
import dev.overcraft.hero.Teams;
import dev.overcraft.hero.HeroWeaponItem;
import dev.overcraft.hero.KillFeed;
import dev.overcraft.hero.OvercraftCommand;
import dev.overcraft.hero.Voice;
import dev.overcraft.kiriko.KitsuneRush;
import dev.overcraft.net.EffectPayload;
import dev.overcraft.net.KillFeedPayload;
import dev.overcraft.net.HeroActionPayload;
import dev.overcraft.net.HeroInputPayload;
import dev.overcraft.net.HeroModePayload;
import dev.overcraft.net.HeroOptionsPayload;
import dev.overcraft.net.HeroSyncPayload;
import dev.overcraft.net.PickPerkPayload;
import dev.overcraft.net.TeamPayload;
import dev.overcraft.net.CalloutPayload;
import dev.overcraft.net.VoiceLinePayload;
import dev.overcraft.net.EmotePayload;
import dev.overcraft.net.PingPayload;
import dev.overcraft.comms.Callout;
import dev.overcraft.comms.Comms;
import dev.overcraft.net.SelectHeroPayload;
import dev.overcraft.net.OwnSoundPayload;
import dev.overcraft.net.VictoryPayload;
import dev.overcraft.mercy.Souls;
import dev.overcraft.registry.OcEntities;
import dev.overcraft.registry.OcItems;
import dev.overcraft.registry.OcSounds;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Overcraft implements ModInitializer {
	public static final String MOD_ID = "overcraft";
	public static final Logger LOG = LoggerFactory.getLogger("Overcraft");

	/**
	 * The oldest asset pack this build works with (tools/build_asset_pack.py writes the build's version into the zip,
	 * assets/overcraft/asset_pack.json): raise it whenever the pack must be rebuilt for a build (clips renamed, sounds
	 * added), so an old zip is flagged in game (#21).
	 */
	public static final String ASSETS_NEEDED = "0.3.139";

	/** This build's version (gradle.properties, through fabric.mod.json), as "0.2.0". */
	public static String version() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(MOD_ID)
			.map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}

	/** Compares dotted versions ("0.2.0" against "0.10.1") by their numbers: negative, zero or positive. */
	public static int compareVersions(String a, String b) {
		String[] x = a.split("[.-]");
		String[] y = b.split("[.-]");
		for (int i = 0; i < Math.max(x.length, y.length); i++) {
			int p = i < x.length ? parseOr0(x[i]) : 0;
			int q = i < y.length ? parseOr0(y[i]) : 0;
			if (p != q) {
				return Integer.compare(p, q);
			}
		}
		return 0;
	}

	private static int parseOr0(String s) {
		try {
			return Integer.parseInt(s);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		// first, so everything after it (and a crash while loading) is recorded (owner, 2026-12-05)
		dev.overcraft.diag.Diag.init();
		ServerLifecycleEvents.SERVER_STARTED.register(dev.overcraft.diag.ServerDiag::started);
		ServerLifecycleEvents.SERVER_STOPPING.register(dev.overcraft.diag.ServerDiag::stopping);
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> dev.overcraft.diag.ServerDiag.stopped());
		OcItems.init();
		OcEntities.init();
		dev.overcraft.hero.HeroStats.init();
		OcSounds.init();
		HeroManager.init();
		Souls.init();
		Teams.init();
		dev.overcraft.hero.HeroHunger.init();

		PayloadTypeRegistry.serverboundPlay().register(SelectHeroPayload.TYPE, SelectHeroPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(HeroInputPayload.TYPE, HeroInputPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(dev.overcraft.net.HeroViewPayload.TYPE, dev.overcraft.net.HeroViewPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(HeroOptionsPayload.TYPE, HeroOptionsPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(HeroModePayload.TYPE, HeroModePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PickPerkPayload.TYPE, PickPerkPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TeamPayload.TYPE, TeamPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CalloutPayload.TYPE, CalloutPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(VoiceLinePayload.TYPE, VoiceLinePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(EmotePayload.TYPE, EmotePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(dev.overcraft.net.SprayPayload.TYPE, dev.overcraft.net.SprayPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(dev.overcraft.net.LifelineGrabPayload.TYPE, dev.overcraft.net.LifelineGrabPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PingPayload.TYPE, PingPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PingPayload.TYPE, PingPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.diag.MarkPayload.TYPE, dev.overcraft.diag.MarkPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.diag.BugReportOpenPayload.TYPE, dev.overcraft.diag.BugReportOpenPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(dev.overcraft.diag.BugReportTextPayload.TYPE, dev.overcraft.diag.BugReportTextPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(dev.overcraft.diag.BugReportLogPayload.TYPE, dev.overcraft.diag.BugReportLogPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(dev.overcraft.diag.BugReportShotPayload.TYPE, dev.overcraft.diag.BugReportShotPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.net.StatsPayload.TYPE, dev.overcraft.net.StatsPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(HeroSyncPayload.TYPE, HeroSyncPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(HeroActionPayload.TYPE, HeroActionPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(EffectPayload.TYPE, EffectPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(KillFeedPayload.TYPE, KillFeedPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.net.ConspiratorPayload.TYPE, dev.overcraft.net.ConspiratorPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.net.DeadeyePayload.TYPE, dev.overcraft.net.DeadeyePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(VictoryPayload.TYPE, VictoryPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.net.EndPhasePayload.TYPE, dev.overcraft.net.EndPhasePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.net.OpenSelectPayload.TYPE, dev.overcraft.net.OpenSelectPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.net.ResurrectPayload.TYPE, dev.overcraft.net.ResurrectPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.net.GripPayload.TYPE, dev.overcraft.net.GripPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OwnSoundPayload.TYPE, OwnSoundPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.net.PotgPayload.TYPE, dev.overcraft.net.PotgPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(dev.overcraft.net.HighlightsPayload.TYPE, dev.overcraft.net.HighlightsPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(dev.overcraft.net.HighlightsPayload.TYPE, dev.overcraft.net.HighlightsPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(dev.overcraft.net.HighlightsPayload.TYPE,
			(payload, context) -> dev.overcraft.potg.PotgReplay.highlightsAsked(context.player(), payload.watch(), payload.data()));

		ServerPlayNetworking.registerGlobalReceiver(SelectHeroPayload.TYPE, (payload, context) -> {
			if (dev.overcraft.potg.PotgReplay.viewing(context.player())) {
				return;
			}
			Hero hero = Hero.byId(payload.heroId());
			HeroManager.select(context.player(), hero);
			if (hero == null) {
				HeroManager.syncNone(context.player());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(HeroModePayload.TYPE,
			(payload, context) -> {
				if (!dev.overcraft.potg.PotgReplay.viewing(context.player())) {
					HeroManager.setHeroMode(context.player(), payload.on());
				}
			});
		ServerPlayNetworking.registerGlobalReceiver(HeroOptionsPayload.TYPE,
			(payload, context) -> HeroManager.setOptions(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(HeroInputPayload.TYPE,
			(payload, context) -> {
				// a replay's viewer acts on nothing (dev only, PotgReplay)
				if (!dev.overcraft.potg.PotgReplay.viewing(context.player())) {
					HeroManager.onInput(context.player(), payload);
				}
			});
		ServerPlayNetworking.registerGlobalReceiver(dev.overcraft.net.HeroViewPayload.TYPE, (payload, context) -> {
			if (!dev.overcraft.potg.PotgReplay.viewing(context.player())) {
				dev.overcraft.hero.Shown.received(context.player(), payload);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(CalloutPayload.TYPE, (payload, context) -> {
			Callout callout = Callout.byIndex(payload.callout());
			if (callout != null) {
				Comms.callout(context.player(), callout);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(dev.overcraft.diag.BugReportTextPayload.TYPE,
			(payload, context) -> dev.overcraft.diag.BugReports.text(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(dev.overcraft.diag.BugReportLogPayload.TYPE,
			(payload, context) -> dev.overcraft.diag.BugReports.log(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(dev.overcraft.diag.BugReportShotPayload.TYPE,
			(payload, context) -> dev.overcraft.diag.BugReports.shot(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(PingPayload.TYPE,
			(payload, context) -> dev.overcraft.comms.Pings.ping(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(EmotePayload.TYPE,
			(payload, context) -> Comms.emote(context.player(), payload.id()));
		// a spray (#41): the player's current hero's, by name (a plain id: the client picks it from that hero's sprays)
		ServerPlayNetworking.registerGlobalReceiver(dev.overcraft.net.SprayPayload.TYPE, (payload, context) -> {
			var player = context.player();
			var hero = dev.overcraft.hero.HeroManager.hero(player);
			if (hero != null && dev.overcraft.hero.HeroManager.heroMode(player) && payload.name().matches("[a-z0-9_]{1,48}")) {
				dev.overcraft.entity.SprayEntity.place(player, hero.id, payload.name());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(dev.overcraft.net.LifelineGrabPayload.TYPE,
			(payload, context) -> dev.overcraft.jetpackcat.JetpackCat.grab(context.player(), payload.cat()));
		ServerPlayNetworking.registerGlobalReceiver(VoiceLinePayload.TYPE,
			(payload, context) -> Comms.voiceLine(context.player(), payload.id()));
		ServerPlayNetworking.registerGlobalReceiver(TeamPayload.TYPE,
			(payload, context) -> context.player().sendSystemMessage(Teams.join(context.player(), payload.team())));
		ServerPlayNetworking.registerGlobalReceiver(PickPerkPayload.TYPE,
			(payload, context) -> Perks.pick(context.player(), Perk.byIndex(payload.perk())));

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			// a Play of the Game showing holds the world still, the mod's ticks with it (PotgReplay)
			// each system's time, for the diagnostics (a lag spike's report says which one it was)
			long t = System.nanoTime();
			boolean held = dev.overcraft.potg.PotgReplay.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("PotgReplay", t);
			if (held) {
				return;
			}
			KitsuneRush.tickAll(server);
			t = dev.overcraft.diag.ServerDiag.lap("KitsuneRush", t);
			Combat.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("Combat", t);
			// Illari's Sunburns and Sunstruck marks
			dev.overcraft.illari.Illari.tickAll(server);
			t = dev.overcraft.diag.ServerDiag.lap("Illari", t);
			// Ashe's Dynamite burns and Viper's Stings
			dev.overcraft.ashe.Ashe.tickAll(server);
			t = dev.overcraft.diag.ServerDiag.lap("Ashe", t);
			// Widowmaker's poisons and Seeker Mine darts
			dev.overcraft.widowmaker.Widowmaker.tickAll(server);
			t = dev.overcraft.diag.ServerDiag.lap("Widowmaker", t);
			// Moira's spray's heals over time
			dev.overcraft.moira.Moira.tickAll(server);
			t = dev.overcraft.diag.ServerDiag.lap("Moira", t);
			// Silver Bullet's bleeds
			dev.overcraft.cassidy.Cassidy.tickBleeds(server);
			t = dev.overcraft.diag.ServerDiag.lap("Cassidy.tickBleeds", t);
			dev.overcraft.hero.Effects.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("Effects", t);
			HeroManager.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("HeroManager", t);
			dev.overcraft.mercy.Boosts.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("Boosts", t);
			dev.overcraft.ana.Nano.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("Nano", t);
			dev.overcraft.ana.Anesthetic.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("Anesthetic", t);
			dev.overcraft.sombra.HotfixHeal.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("HotfixHeal", t);
			dev.overcraft.sombra.Cyberspace.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("Cyberspace", t);
			dev.overcraft.sombra.Hack.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("Hack", t);
			dev.overcraft.brigitte.Inspire.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("Inspire", t);
			dev.overcraft.brigitte.RepairPack.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("RepairPack", t);
			dev.overcraft.juno.Torpedoes.tickAll(server);
			dev.overcraft.entity.enemy.EnemyJuno.tickAdrift();
			t = dev.overcraft.diag.ServerDiag.lap("Torpedoes", t);
			dev.overcraft.juno.HyperRing.tickAll(server);
			t = dev.overcraft.diag.ServerDiag.lap("HyperRing", t);
			dev.overcraft.juno.OrbitalRay.tickAll(server);
			t = dev.overcraft.diag.ServerDiag.lap("OrbitalRay", t);
			dev.overcraft.sojourn.Disruptor.tickAll(server);
			t = dev.overcraft.diag.ServerDiag.lap("Disruptor", t);
			dev.overcraft.brigitte.Brigitte.tickPushes();
			t = dev.overcraft.diag.ServerDiag.lap("Brigitte.tickPushes", t);
			dev.overcraft.brigitte.Barrier.tickProjectiles(server);
			t = dev.overcraft.diag.ServerDiag.lap("Barrier.tickProjectiles", t);
			Souls.tick(server, dev.overcraft.mercy.MercyStats.SOUL_TIME);
			t = dev.overcraft.diag.ServerDiag.lap("Souls", t);
			// Play of the Game: the scoring and the recorders (the whole run), the last of the tick
			dev.overcraft.potg.PlayScore.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("PlayScore", t);
			dev.overcraft.potg.PotgRecorder.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("PotgRecorder", t);
			dev.overcraft.potg.PlayerStats.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("PlayerStats", t);
			// the dragon fight's end-phase music, from a third of its health (#45)
			dev.overcraft.potg.EndPhase.tick(server);
			t = dev.overcraft.diag.ServerDiag.lap("EndPhase", t);
		});
		ServerPlayConnectionEvents.JOIN.register((listener, sender, server) -> {
			dev.overcraft.diag.Diag.line("S", "JOIN " + listener.player.getGameProfile().name() + " (ping " + listener.latency() + " ms)");
			HeroManager.onJoin(listener.player);
			dev.overcraft.potg.EndPhase.joined(listener.player);
		});
		// a player who starts seeing someone hears of the states others heard begin (#96)
		net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents.START_TRACKING.register(HeroManager::showState);
		ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> {
			dev.overcraft.diag.Diag.line("S", "LEAVE " + listener.player.getGameProfile().name());
			HeroManager.onLeave(listener.player);
			Comms.forget(listener.player);
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (alive) {
				// coming back from the End alive isn't a respawn: no refill (a critique)
				return;
			}
			boolean resurrected = Souls.resurrecting(newPlayer);
			dev.overcraft.diag.Diag.line("S", "RESPAWN " + newPlayer.getGameProfile().name() + (resurrected ? " (resurrected)" : "") + " in "
				+ newPlayer.level().dimension().identifier().getPath());
			// the mode they died in, on the new player before the kit measures their body (D.Va respawned in Minecraft mode
			// got the mech's 675 on a plain-sized player: her mode wasn't on the new player yet, found playing 2026-11-18)
			if (oldPlayer.hasAttached(HeroManager.HERO_MODE)) {
				newPlayer.setAttached(HeroManager.HERO_MODE, HeroManager.heroMode(oldPlayer));
			}
			HeroManager.onRespawn(newPlayer, resurrected);
			// a Mercy's Resurrect puts them back where they fell, with its health (after the kit, which sets the health)
			Souls.onRespawn(oldPlayer, newPlayer);
			// Play of the Game: a respawn can land in a new dimension (an anchor in the Nether)
			dev.overcraft.potg.PlayerStats.entered(newPlayer);
		});
		// Play of the Game: a player's first entry into the Nether and the End (PotgValues, owner 2026-11-11)
		net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(
			(player, origin, destination) -> {
				dev.overcraft.diag.Diag.line("S", "DIMENSION " + player.getGameProfile().name() + ": " + origin.dimension().identifier().getPath() + " -> "
					+ destination.dimension().identifier().getPath());
				dev.overcraft.potg.PlayerStats.entered(player);
			});

		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (Combat.refusesDamage(entity, source)) {
				return false;
			}
			// a player watching (a highlight's intro, the POTG's card) can't move or act, so nothing hurts them (POTG critique #3,
			// reproduced: a husk took a highlight's watcher from 20 to 8 behind the intro's Holder; the world runs on for a solo
			// watch). /kill and the void still reach them (bypasses invulnerability)
			if (entity instanceof net.minecraft.server.level.ServerPlayer viewer && dev.overcraft.potg.PotgReplay.viewing(viewer)
				&& !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				return false;
			}
			// a fall in hero mode hurts from the hero's own safe height (LivingEntityMixin), unless an ability lands it (#35)
			// a real fall only: IS_FALL also holds an ender pearl's and a stalagmite's, which a safe landing doesn't excuse (a critique)
			return !(source.is(net.minecraft.world.damagesource.DamageTypes.FALL) && entity instanceof Player player && HeroManager.inHeroPlay(player)
				&& HeroManager.fallIsSafe(player));
		});
		ServerLivingEntityEvents.AFTER_DEATH.register(KillFeed::onDeath);
		// Voice's kill lines come from KillFeed.onDeath, which knows whose kill it is (a fall after a boop too)
		ServerLivingEntityEvents.AFTER_DEATH.register(Souls::onDeath);
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
			OvercraftCommand.register(dispatcher);
			dev.overcraft.diag.ServerDiag.register(dispatcher);
			dev.overcraft.diag.BugReports.register(dispatcher);
			dev.overcraft.lifeweaver.Freaks.register(dispatcher);
		});
		// a hero who dies leaves play at once (#100: HeroKit.leavePlay): Brigitte's barrier goes down (it stood on over her body,
		// and she came back in its stance: #88), a tow or a carry lets go, a stealth ends
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			Combat.clearHealing(entity);
			if (entity instanceof ServerPlayer player) {
				dev.overcraft.diag.Diag.line("S", "DEATH " + player.getGameProfile().name() + ": " + source.getMsgId()
					+ (source.getEntity() != null ? " by " + source.getEntity().getType().toShortString() : "") + " at "
					+ player.level().dimension().identifier().getPath() + " " + player.blockPosition().toShortString());
			} else {
				dev.overcraft.diag.Diag.event("S", "DIED " + entity.getType().toShortString() + " (" + source.getMsgId() + ")");
			}
			if (entity instanceof ServerPlayer player) {
				HeroManager.onDeath(player);
				dev.overcraft.potg.PlayScore.died(player);
				dev.overcraft.potg.PlayerStats.died(player);
				dev.overcraft.potg.MobStats.killed(player, source);
			}
		});
		// killing the Ender Dragon wins the match: everyone sees Overwatch's VICTORY and hears its music at the killing blow (#18),
		// wherever they are (the owner on 0.3.66, #161: a player in the Nether had no music); the music runs on into the POTG
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof EnderDragon && entity.level() instanceof ServerLevel level) {
				// a highlight watched alone ends first: its viewer gets this VICTORY once back (#172)
				dev.overcraft.potg.PotgReplay.soloEndsAtDragonDeath(level.getServer());
				for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
					ServerPlayNetworking.send(player, new VictoryPayload());
				}
				// its end-phase music ends here, faded out by VICTORY on each client (#45)
				dev.overcraft.potg.EndPhase.dragonDied((EnderDragon) entity);
				// its Play of the Game starts on the music's cue (PotgReplay.CARD_AFTER_KILL_MS)
				dev.overcraft.potg.PotgReplay.dragonDied((EnderDragon) entity, source);
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
			if (entity instanceof Player player && damage > 0) {
				HeroManager.onDamaged(player);
				// the end screen's enemy side: what each mob did to players this run (owner, 2026-11-11)
				dev.overcraft.potg.MobStats.damaged(player, source, damage);
			}
			if (damage > 0 && source.getEntity() instanceof net.minecraft.world.entity.Mob mob && source.getEntity() != entity) {
				dev.overcraft.hero.Allies.remember(mob, entity);
			}
			if (damage > 0) {
				Combat.onHurt(entity, source);
				// Captive Sun's mark counts it toward Sunstruck
				dev.overcraft.illari.Illari.onDamaged(entity, damage);
				// a sleeper wakes from any damage once it has slept 0.5 s (224E #202 / #205 -> #332)
				dev.overcraft.hero.Sleep.onDamaged(entity);
			}
		});
		// a hero's weapon never lies about in the world (dropped on death, thrown out of the inventory)
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ItemEntity item && item.getItem().getItem() instanceof HeroWeaponItem) {
				entity.discard();
			}
			// a mob hacked by EMP launches nothing for its 3 s (Hack: the arrow, the potion, the fireball, the fangs)
			if (dev.overcraft.sombra.Hack.launchedBySilenced(entity)) {
				entity.discard();
			}
		});
		// Play of the Game: scoring runs the whole time; the recorders' segments close (kept ones saved) as the world closes
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			dev.overcraft.potg.PotgRecorder.serverStarted(server);
			dev.overcraft.potg.PlayScore.open();
			// the freak list (owner, 2026-11-20): this world's, before anyone casts a tree
			dev.overcraft.lifeweaver.Freaks.load(server);
			// the replay engine's classes loaded in the background, not on a player's first hero pick (#178)
			dev.overcraft.potg.ReplayWarmup.start();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			dev.overcraft.potg.PotgReplay.serverStopping(server);
			dev.overcraft.potg.MobStats.flush(server, true);
			dev.overcraft.potg.PlayerStats.flush(server);
			dev.overcraft.potg.PotgRecorder.stopAll(server);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			HeroManager.clear();
			dev.overcraft.potg.EndPhase.clear();
			Combat.clear();
			dev.overcraft.torbjorn.Torbjorn.clear();
			dev.overcraft.hero.Effects.clear();
			Comms.clearEmotes();
			dev.overcraft.sigma.GraviticFlux.clearAll();
			dev.overcraft.hero.Sleep.clear();
			KitsuneRush.clear();
			Souls.clear();
			dev.overcraft.mercy.Boosts.clear();
			dev.overcraft.ana.Nano.clear();
			dev.overcraft.ana.Anesthetic.clear();
			dev.overcraft.sombra.HotfixHeal.clear();
			dev.overcraft.sombra.Cyberspace.clear();
			dev.overcraft.sombra.Hack.clear();
			dev.overcraft.brigitte.Inspire.clear();
			dev.overcraft.brigitte.RepairPack.clear();
			dev.overcraft.juno.Torpedoes.clearAll();
			dev.overcraft.entity.enemy.EnemyJuno.clearAdrift();
			dev.overcraft.juno.HyperRing.clearAll();
			dev.overcraft.juno.OrbitalRay.clearAll();
			dev.overcraft.sojourn.Disruptor.clearAll();
			dev.overcraft.lifeweaver.LifeGrip.clear();
			dev.overcraft.potg.PotgReplay.clear();
			// the scoring and the highlights are statics: a world left must not hand its state to the next one
			dev.overcraft.potg.PlayScore.clear();
			dev.overcraft.potg.Highlights.clear();
			dev.overcraft.potg.MobStats.clear();
			dev.overcraft.potg.PlayerStats.clear();
		});
	}
}
