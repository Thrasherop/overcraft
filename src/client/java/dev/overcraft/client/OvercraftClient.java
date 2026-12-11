package dev.overcraft.client;

import dev.overcraft.Overcraft;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.OwMovement;
import dev.overcraft.client.dev.DevServer;
import dev.overcraft.client.controls.HeroControls;
import dev.overcraft.client.controls.HeroOptions;
import dev.overcraft.client.effect.Cleansed;
import dev.overcraft.client.effect.Fx;
import dev.overcraft.client.effect.FxRender;
import dev.overcraft.client.effect.KirikoFx;
import dev.overcraft.client.hud.KillFeedHud;
import dev.overcraft.client.model.HeroAnimator;
import dev.overcraft.client.model.HeroModelRenderer;
import dev.overcraft.client.model.HeroModels;
import dev.overcraft.client.model.KitsuneRenderer;
import dev.overcraft.client.hud.VictoryHud;
import dev.overcraft.net.OwnSoundPayload;
import dev.overcraft.net.VictoryPayload;
import dev.overcraft.client.model.ProjectileModelRenderer;
import dev.overcraft.net.EffectPayload;
import dev.overcraft.net.HeroActionPayload;
import dev.overcraft.net.HeroSyncPayload;
import dev.overcraft.net.KillFeedPayload;
import dev.overcraft.registry.OcEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class OvercraftClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// the client's side of the diagnostics: frame spikes, a heartbeat, /lagmark (dev.overcraft.diag.Diag)
		dev.overcraft.client.diag.ClientDiag.init();
		ClientHero.init();
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(client -> dev.overcraft.client.controls.HeroControls.started());
		ClientTickEvents.END_CLIENT_TICK.register(client -> dev.overcraft.client.controls.HeroControls.tick());
		DevServer.startIfEnabled();
		ClientPotg.init();

		ClientPlayNetworking.registerGlobalReceiver(HeroSyncPayload.TYPE, (payload, context) -> dev.overcraft.client.dev.DevLag.in(() -> ClientHero.onSync(payload)));
		ClientPlayNetworking.registerGlobalReceiver(EffectPayload.TYPE, (payload, context) -> dev.overcraft.client.dev.DevLag.in(() -> {
			if (!ClientShots.echoEffect(payload)) {
				KirikoFx.play(payload);
			}
		}));
		ClientPlayNetworking.registerGlobalReceiver(KillFeedPayload.TYPE, (payload, context) -> KillFeedHud.add(payload));
		ClientPlayNetworking.registerGlobalReceiver(dev.overcraft.net.StatsPayload.TYPE,
			(payload, context) -> dev.overcraft.client.hud.ScoreboardHud.set(payload));
		ClientPlayNetworking.registerGlobalReceiver(dev.overcraft.net.ConspiratorPayload.TYPE,
			(payload, context) -> dev.overcraft.client.hud.ConspiratorHud.receive(payload));
		ClientPlayNetworking.registerGlobalReceiver(dev.overcraft.net.DeadeyePayload.TYPE,
			(payload, context) -> dev.overcraft.client.hud.DeadeyeHud.receive(payload));
		// not during a showing: a replayed dragon kill carries its own VICTORY, which restarted the music mid-POTG (#161)
		// an operator's /changehero with no hero (#165): the select screen, a free pick wherever they are
		ClientPlayNetworking.registerGlobalReceiver(dev.overcraft.net.OpenSelectPayload.TYPE, (payload, context) -> {
			if (!dev.overcraft.client.ClientPotg.active()) {
				net.minecraft.client.Minecraft.getInstance().gui.setScreen(new dev.overcraft.client.HeroSelectScreen(false));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(VictoryPayload.TYPE, (payload, context) -> {
			if (!dev.overcraft.client.ClientPotg.active()) {
				VictoryHud.show();
			}
		});
		// the dragon fight's end-phase music (#45)
		ClientPlayNetworking.registerGlobalReceiver(dev.overcraft.net.EndPhasePayload.TYPE, (payload, context) -> EndMusic.receive(payload));
		// a Mercy resurrected us: respawn as the death screen's button does (the server puts us back where we fell)
		ClientPlayNetworking.registerGlobalReceiver(dev.overcraft.net.GripPayload.TYPE, (payload, context) ->
			ClientLifeweaver.onGrip(payload));
		ClientPlayNetworking.registerGlobalReceiver(dev.overcraft.net.ResurrectPayload.TYPE, (payload, context) -> {
			if (context.player() != null && context.player().isDeadOrDying()) {
				context.player().respawn();
				context.client().gui.setScreen(null);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(OwnSoundPayload.TYPE, (payload, context) -> dev.overcraft.client.dev.DevLag.in(() ->
{
			if (!ClientShots.echoOwnSound(Identifier.parse(payload.sound()))) {
				ClientHero.playOwn(Identifier.parse(payload.sound()), payload.volume(), payload.pitch(), payload.seed());
			}
		}));
		// Mercy's beams follow her staff and their targets frame by frame, before the effects are drawn
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> ClientShown.drawn(net.minecraft.client.Minecraft.getInstance()));
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.MercyFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.DvaFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.IllariFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.TorbjornFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.CassidyFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.PharahFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.JunkratFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.AsheFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.WidowmakerFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.MoiraFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.LifeweaverFx.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(Fx::render);
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.hero.PressTrace.frame());
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> dev.overcraft.client.effect.EffectArt.frame());
		ClientPlayNetworking.registerGlobalReceiver(dev.overcraft.net.PingPayload.TYPE,
			(payload, context) -> dev.overcraft.client.comms.Pings.receive(payload));
		ClientPlayNetworking.registerGlobalReceiver(HeroActionPayload.TYPE, (payload, context) -> dev.overcraft.client.dev.DevLag.in(() -> {
			if (context.client().level != null) {
				if (payload.clip().startsWith("emote:")) {
					// "emote:<id>", or "emote:<id>@<ticks>": already that far on, for one who has just come to see it (Comms.showEmote, #96)
					String[] emote = payload.clip().substring("emote:".length()).split("@");
					float ran = emote.length > 1 ? Integer.parseInt(emote[1]) / 20f : 0;
					HeroAnimator.emote(payload.entityId(), emote[0], context.client().level.getGameTime() / 20f - ran);
					return;
				}
				if (!ClientShots.echoClip(payload.entityId(), payload.clip())) {
					action(payload.entityId(), payload.clip(), context.client().level.getGameTime() / 20f);
				}
			}
		}));
		HeroModels.init();
		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> ClientHero.onJoin());
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
			ClientSojourn.reset();
			ClientShots.reset();
			dev.overcraft.client.hud.ScoreboardHud.clear();
			ClientHero.onDisconnect();
			ClientPotg.onDisconnect();
			HeroAnimator.clear();
			HeroModelRenderer.clear();
			ClientLifeweaver.clear();
			dev.overcraft.client.effect.LifeweaverFx.clear();
			dev.overcraft.client.effect.AnaFx.clear();
			dev.overcraft.client.effect.SombraFx.clear();
			dev.overcraft.client.effect.BrigitteFx.clear();
			dev.overcraft.client.effect.JunoFx.clear();
			dev.overcraft.client.effect.SojournFx.clear();
			dev.overcraft.client.effect.SigmaFx.clear();
			ClientBrigitte.clear();
			Fx.clear();
			Cleansed.clear();
			KillFeedHud.clear();
			dev.overcraft.client.hud.ConspiratorHud.clear();
			dev.overcraft.client.hud.DeadeyeHud.clear();
			HeroHud.clearMoments();
			VictoryHud.clear();
			EndMusic.clear();
			RushSound.clear();
			LucioMusic.clear();
			dev.overcraft.client.comms.EmoteSounds.clear();
			dev.overcraft.client.effect.LucioFx.clear();
		});
		ClientTickEvents.START_CLIENT_TICK.register(ClientHero::tick);
		ClientTickEvents.START_CLIENT_TICK.register(ClientPotg::tick);
		ClientTickEvents.START_CLIENT_TICK.register(ClientTow::tick);
		// every Moira's spray, beam and Coalescence from her synced look, for MoiraFx
		ClientTickEvents.END_CLIENT_TICK.register(dev.overcraft.client.ClientMoira::tick);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ClientHero.endTick(client);
			EndMusic.tick(client);
			RushSound.tick(client);
			LucioMusic.tick(client);
			JetpackCatSounds.tick(client);
			MercySounds.tick(client);
			LifeweaverSounds.tick(client);
			AnaSounds.tick(client);
			dev.overcraft.client.comms.EmoteSounds.tick(client);
			if (client.level != null) {
				dev.overcraft.client.effect.LucioFx.shields(client.level);
				dev.overcraft.client.effect.MercyFx.tick(client.level);
				dev.overcraft.client.effect.JetpackCatFx.aim(client);
				dev.overcraft.client.effect.JetpackCatFx.tethers(client.level);
				dev.overcraft.client.effect.LifeweaverFx.tick(client);
				dev.overcraft.client.effect.AnaFx.tick(client);
				dev.overcraft.client.effect.SombraFx.tick(client);
				ClientJuno.tick(client);
				ClientSojourn.tick(client);
				dev.overcraft.client.effect.HeroFxArt.tick(client);
				ClientPharah.tick(client);
			ClientSigma.tick(client);
				dev.overcraft.client.effect.BrigitteFx.tick(client);
				dev.overcraft.client.effect.JunoFx.tick(client);
				dev.overcraft.client.effect.SojournFx.tick(client);
				dev.overcraft.client.effect.SigmaFx.tick(client);
			}
			// (after JunoFx's, which moves what her loops follow; with no world, it stops them)
			JunoSounds.tick(client);
			SojournSounds.tick(client);
			SigmaSounds.tick(client);
			DvaSounds.tick(client);
			PharahSounds.tick(client);
			if (client.level != null && client.level.getGameTime() % 200 == 0) {
				HeroAnimator.prune(client.level.getGameTime() / 20f);
			}
		});

		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.KUNAI, ctx -> new ProjectileModelRenderer<>(ctx, "kunai", 1.0f, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.OFUDA, ctx -> new ProjectileModelRenderer<>(ctx, "ofuda", 0.75f, false, 2, true));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.SUZU, ctx -> new ProjectileModelRenderer<>(ctx, "suzu", 1.0f, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.KITSUNE, KitsuneRenderer::new);
		// Lúcio's sonic rounds: a bright green orb (our own sprite), full bright
		// the round has no model: its flight effect is its look (LucioFx), its item only without the local pack
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.SONIC, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx, "sonic", 0.6f,
			false, 1, true));
		// Jetpack Cat's shots: no model in her data (particles only), so drawn by their flight effect
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.PAW, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx, "paw", 0.4f,
			false, 1, true));

		// Mercy's blaster shots: drawn by their flight effect (MercyFx), the item only without the local pack
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.BLASTER_SHOT, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"blaster_shot", 0.3f, false, 1, true));
		// Sojourn's Railgun rounds: no model in her data (2F98 is effects only), drawn by their flight effect (SojournFx)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.RAILGUN_SHOT, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"railgun_shot", 0.2f, false, 1, true));
		// Sojourn's Disruptor Shot: drawn by its flight effect (SojournFx), the item only without the local pack
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.DISRUPTOR_SHOT, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"disruptor_shot", 0.3f, false, 1, true));
		// Lifeweaver's: the blossom and the thorns have no model in his data, their flight effects are their look
		// (LifeweaverFx: the item only without the local pack); the thrown platform and seed are his model 126CC; the
		// platform, the seed on the ground and the tree their own models with their clips
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.BLOSSOM, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"blossom", 0.6f, false, 1, true));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.THORN, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"thorn", 0.3f, false, 1, true));
		// Ana's: all three fell back to Minecraft's items (arrow, splash potion). The shot's model 11741 and the grenade's 11763
		// (hero_models/projectile_*.glb); the sleep dart's model is 11740, the chambered dart already in the pack as ana_dart (ana-effects H)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ANA_DART, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"ana_dart", 0.3f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.SLEEP_DART, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"=ana_dart", 0.3f, false, 1, false));
		// (the grenade's entity 1426: -720 a second, D, its role M)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.BIOTIC_GRENADE, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"biotic_grenade", 0.4f, false, 1, false).tumbling(-720));
		// the beacon, model 10518 (hero_models/sombra_beacon.glb, not projectile_*: it drew an ender eye, #87); upright, tumbling as 1575 says
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.TRANSLOCATOR, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"=sombra_beacon", 0.4f, false, 1, false).upright().tumbling(-720));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.CYBERSPACE, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"sombra_cyberspace", 0.4f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.PETAL_THROW, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"lifeweaver_seed", 0.5f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.PETAL_PLATFORM, dev.overcraft.client.model.LifeweaverPropRenderer::platform);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.SEED, dev.overcraft.client.model.LifeweaverPropRenderer::seed);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.TREE_OF_LIFE, dev.overcraft.client.model.LifeweaverPropRenderer::tree);
		// Sigma's: the Hyperspheres have no model in his data (2D35 / 32B4 are effects only): the item stands in until his
		// effects (step 10); the barrier is his model C015 with its four orbs FC88
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.HYPERSPHERE, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"hypersphere", 0.6f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.SIGMA_BARRIER, dev.overcraft.client.model.SigmaBarrierRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.DVA_MECH, dev.overcraft.client.model.DvaMechRenderer::new);
		// D.Va's missiles and Light Gun rounds: stand-in items until her effects (1E8A / 1000, step 11)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.DVA_MISSILE, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"dva_missile", 0.35f, false, 1, false));
		// Pharah's rockets (12F5B; Barrage's and Rocket Salvo's the same model) and Concussive Blast (stand-in item)
		// Tracer's Pulse Bomb (model 160BB)
		// Cassidy's Flashbang (model 118EB on entity 037D)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.FLASHBANG, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"cassidy_flashbang", 0.4f, false, 1, false));
		// Junkrat's frag and bombs (118EA), mine (10093), trap (100DC; set down 29B2) and tire (118D8)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.FRAG, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"junkrat_frag", 0.35f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.CONCUSSION_MINE, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"junkrat_mine", 0.4f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.STEEL_TRAP, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"junkrat_trap", 0.5f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.RIP_TIRE, dev.overcraft.client.model.LifeweaverPropRenderer::tire);
		// Torbjörn's rivets, pellets and slag: no models in his data (effects only), the items stand in; his turret (1000C)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.RIVET, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"torbjorn_rivet", 0.25f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.TORBJORN_PELLET, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"torbjorn_pellet", 0.12f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.SLAG, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"torbjorn_slag", 0.4f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.TURRET, dev.overcraft.client.model.LifeweaverPropRenderer::turret);
		// a spray on a wall (#41)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.SPRAY, dev.overcraft.client.model.SprayRenderer::new);
		// Illari's Healing Pylon (134D8) and Captive Sun's ball (10BAE)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.HEALING_PYLON, dev.overcraft.client.model.LifeweaverPropRenderer::pylon);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.CAPTIVE_SUN, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"illari_sun", 1f, false, 1, false));
		// Ashe's Dynamite (107A8) and B.O.B. (10800)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.DYNAMITE, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"ashe_dynamite", 1f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.BOB, dev.overcraft.client.model.LifeweaverPropRenderer::bob);
		// the enemy heroes at night (#46): drawn as their heroes (EnemyHeroRenderer)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_TRACER, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_CASSIDY, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_JUNKRAT, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_PHARAH, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_ASHE, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_SOJOURN, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_TORBJORN, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_WIDOWMAKER, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_DVA, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_SIGMA, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_KIRIKO, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_LUCIO, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_JETPACK_CAT, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_MERCY, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_LIFEWEAVER, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_ANA, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_ILLARI, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_SOMBRA, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_BRIGITTE, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_MOIRA, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_JUNO, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_DVA_PILOT, dev.overcraft.client.model.EnemyHeroRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ENEMY_TURRET, dev.overcraft.client.model.LifeweaverPropRenderer::turret);
		// Moira's Biotic Orb: no model, its look is MoiraFx.orb's (ProjectileModelRenderer)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.BIOTIC_ORB, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"=moira_orb", 0.3f, false, 1, false));
		// Widowmaker's Venom Mine (10A75) and grappling claw (0711, its rope drawn by WidowmakerFx.hook)
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.VENOM_MINE, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"widowmaker_mine", 0.3f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.GRAPPLE_HOOK, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"=widowmaker_hook", 0.3f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.PULSE_BOMB, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"tracer_bomb", 0.4f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.PHARAH_ROCKET, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"pharah_rocket", 0.35f, false, 1, false));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.LIGHT_GUN_SHOT, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"dva_light_gun_shot", 0.3f, false, 1, false));
		// his Accretion rock: its model C5CA (hero_models/sigma_rock.glb), the stone item without the pack
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, OcEntities.ACCRETION, ctx -> new dev.overcraft.client.model.ProjectileModelRenderer<>(ctx,
			"=sigma_rock", 1.2f, false, 1, false));

		// under everything: Sombra's stealth tints the view, not the HUD (#87)
		HudElementRegistry.addFirst(Overcraft.id("stealth_wash"), g -> HeroHud.stealthWash(g, g.deltaTracker()));
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Overcraft.id("hero_hud"), g -> HeroHud.render(g, g.deltaTracker()));
		// a Play of the Game's replay: the viewer is a spectator (no hotbar), the HUD is the scorer's (#155)
		HudElementRegistry.attachElementAfter(VanillaHudElements.SPECTATOR_MENU, Overcraft.id("hero_hud_potg"), g -> HeroHud.renderFollowed(g, g.deltaTracker()));
		HudElementRegistry.attachElementBefore(VanillaHudElements.HOTBAR, Overcraft.id("rush_view"), g -> HeroHud.rushView(g, g.deltaTracker()));
		// over everything else, in either mode
		HudElementRegistry.addLast(Overcraft.id("victory"), g -> VictoryHud.render(g, g.deltaTracker()));
		// hero mode replaces Minecraft's hotbar and status bars with the hero's HUD. The info bar's foreground too: the
		// experience fill, and the locator bar's dot for each other player (a pink square by the ult meter, found
		// playing on LAN; the hero HUD marks allies itself)
		for (Identifier id : new Identifier[] {VanillaHudElements.HOTBAR, VanillaHudElements.HEALTH_BAR,
			VanillaHudElements.ARMOR_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.EXPERIENCE_LEVEL,
			VanillaHudElements.INFO_BAR, VanillaHudElements.INFO_BAR_FOREGROUND, VanillaHudElements.HELD_ITEM_TOOLTIP}) {
			HudElementRegistry.replaceElement(id, vanilla -> hiddenInHeroMode(vanilla));
		}
		// the air bubbles join the hero HUD, above the health (HeroHud.airPlace)
		// Tab in hero mode: Overwatch's scoreboard in place of the player list (ScoreboardHud)
		HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, vanilla -> graphics -> {
			if (dev.overcraft.client.hud.ScoreboardHud.showing()) {
				dev.overcraft.client.hud.ScoreboardHud.render(graphics, graphics.deltaTracker());
			} else {
				vanilla.extractRenderState(graphics);
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.AIR_BAR, vanilla -> graphics -> {
			if (!ClientHero.heroView()) {
				vanilla.extractRenderState(graphics);
				return;
			}
			graphics.pose().pushMatrix();
			HeroHud.airPlace(graphics);
			vanilla.extractRenderState(graphics);
			graphics.pose().popMatrix();
		});
		// and a ridden animal's hearts with them
		HudElementRegistry.replaceElement(VanillaHudElements.MOUNT_HEALTH, vanilla -> graphics -> {
			if (!ClientHero.heroView()) {
				vanilla.extractRenderState(graphics);
				return;
			}
			graphics.pose().pushMatrix();
			HeroHud.mountPlace(graphics);
			vanilla.extractRenderState(graphics);
			graphics.pose().popMatrix();
		});
		// and the chat moves out of the hero HUD's way: as Overwatch's, small text at the left above the health (while
		// typing, just lifted, so clicks on its lines still land)
		HudElementRegistry.replaceElement(VanillaHudElements.CHAT, vanilla -> graphics -> {
			boolean lift = ClientHero.heroView();
			if (lift) {
				graphics.pose().pushMatrix();
				if (ClientHero.chatQuiet()) {
					HeroHud.chatPlace(graphics);
				} else {
					graphics.pose().translate(0, -HeroHud.chatLift(graphics.guiWidth(), graphics.guiHeight()));
				}
			}
			vanilla.extractRenderState(graphics);
			if (lift) {
				graphics.pose().popMatrix();
			}
		});

		Minecraft mc = Minecraft.getInstance();
		// a Life Grip moves whoever it has, hero or not (their own client: ClientLifeweaver.grip)
		OwMovement.active = entity -> entity == mc.player && (ClientHero.controls() || ClientLifeweaver.gripped());
		OwMovement.wallClimb = entity -> entity == mc.player && ClientHero.hero() == Hero.KIRIKO;
		// the client's own player's body box follows the client's own hero mode (HeroBody)
		dev.overcraft.hero.HeroBody.local = player -> player != mc.player ? null
			: java.util.Optional.ofNullable(ClientHero.hero() != null && ClientHero.heroModeOn() && !player.isSpectator()
				? ClientHero.hero() : null);
		// a Stalwart tank's own client resists the slows it moves under (Tank)
		dev.overcraft.hero.Tank.resistsSlows = entity -> entity == mc.player && ClientHero.controls()
			&& dev.overcraft.hero.Tank.stalwart(ClientHero.hero());
		OwMovement.wallRide = entity -> entity == mc.player && ClientHero.hero() == Hero.LUCIO;
		OwMovement.roped = entity -> entity == mc.player && ClientTow.taut();
		OwMovement.gravityScale = entity -> (entity == mc.player && ClientHero.hero() == Hero.LUCIO && ClientHero.barrierSlam(mc)
			? dev.overcraft.lucio.LucioStats.BARRIER_GRAVITY : 1)
			// Minecraft's gravity attribute on them, against its default 0.08 (Hyper Strike's float, Sleep.stun: x0.01)
			* entity.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY) / 0.08;
		OwMovement.mover = entity -> entity == mc.player && ClientHero.hero() == Hero.LUCIO ? OwMovement.Mover.LUCIO : OwMovement.Mover.DEFAULT;
		OwMovement.jumpKeyHeld = entity -> entity == mc.player && HeroControls.get(HeroControls.Action.JUMP).isDown()
			&& !ClientMercy.heldForLaunch(HeroControls.Action.JUMP);
		// Illari in Captive Sun's flight (Illari.MODE_FLIGHT): her client flies her (OwMovement.fly, Valkyrie's mover at her speed)
		OwMovement.illariFlight = entity -> entity != mc.player || ClientHero.hero() != Hero.ILLARI || !ClientHero.controls()
			|| (ClientHero.sync().mode() & dev.overcraft.illari.Illari.MODE_FLIGHT) == 0 ? 0
			: dev.overcraft.illari.Illari.flightSpeed((ClientHero.sync().mode() & dev.overcraft.illari.Illari.MODE_SOLSTICE) != 0);
		// Moira in Fade (Moira.LOOK_FADE on her synced look): her client runs her x3.5 and jumps her 6 m/s higher (9 with Phantom Step)
		OwMovement.speedScale = entity -> entity != mc.player || ClientHero.hero() != Hero.MOIRA ? 1
			: dev.overcraft.moira.Moira.fadeSpeedScale(java.util.Objects.requireNonNullElse(entity.getAttached(dev.overcraft.hero.HeroManager.MOIRA_LOOK), 0));
		OwMovement.jumpBonus = entity -> entity != mc.player || ClientHero.hero() != Hero.MOIRA ? 0
			: dev.overcraft.moira.Moira.fadeJump(java.util.Objects.requireNonNullElse(entity.getAttached(dev.overcraft.hero.HeroManager.MOIRA_LOOK), 0));
		OwMovement.flight = entity -> entity == mc.player && (ClientHero.hero() == Hero.JETPACK_CAT || OwMovement.illariFlight.applyAsDouble(entity) > 0
			|| ClientHero.hero() == Hero.MERCY && ClientMercy.valkyrie(entity));
		OwMovement.valkyrie = entity -> entity == mc.player && ClientHero.hero() == Hero.MERCY && ClientMercy.valkyrie(entity);
		OwMovement.glide = entity -> {
			OwMovement.Glide grip = ClientLifeweaver.grip(entity);
			return grip != null ? grip : ClientMercy.glide(entity);
		};
		// Lifeweaver's dash, else Brigitte's Shield Bash
		OwMovement.dash = entity -> {
			net.minecraft.world.phys.Vec3 lw = ClientLifeweaver.dash(entity);
			if (lw != null) {
				return lw;
			}
			net.minecraft.world.phys.Vec3 roll = ClientCassidy.roll(entity);
			return roll != null ? roll : ClientBrigitte.bash(entity);
		};
		OwMovement.abilityMoving = entity -> ClientLifeweaver.grip(entity) != null || ClientMercy.glide(entity) != null || ClientLifeweaver.dashing(entity) || ClientBrigitte.bashing(entity) || ClientSojourn.slide(entity) != null || ClientCassidy.rolling(entity);
		OwMovement.descent = ClientMercy::descent;
		// Sigma: Accretion's gather holds his jump; Gravitic Flux's flight (its rise first)
		OwMovement.levitating = ClientSigma::levitating;
		// (and Cassidy in Deadeye: W, no jump while channelling)
		OwMovement.noJump = entity -> entity == mc.player && (ClientHero.hero() == Hero.SIGMA
			&& (ClientHero.sync().mode() & dev.overcraft.sigma.Sigma.MODE_GATHER) != 0 || ClientCassidy.inDeadeye()
			// Junkrat on his tire: Jump is the tire's (Junkrat.driveTire), not his
			|| ClientJunkrat.inputsOff(entity)
			// rooted (Steel Trap: its jump strength taken to nothing, as a creature's, Junkrat.root)
			|| entity.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH) <= 1.0E-4);
		OwMovement.sigmaFlight = entity -> entity != mc.player || ClientHero.hero() != Hero.SIGMA
			|| (ClientHero.sync().mode() & dev.overcraft.sigma.Sigma.MODE_FLUX_FLIGHT) == 0 ? 0
			: (ClientHero.sync().mode() & dev.overcraft.sigma.Sigma.MODE_FLUX_RISE) != 0 ? 1 : 2;
		// D.Va's Boosters: the server's flight, her client's move
		OwMovement.dvaBoosters = entity -> entity == mc.player && ClientHero.hero() == Hero.DVA
			&& (ClientHero.sync().mode() & dev.overcraft.dva.Dva.MODE_BOOSTING) != 0;
		// Juno's Martian Overboots (double jump, hover) and Glide Boost
		OwMovement.airJumps = ClientJuno::airJumps;
		OwMovement.doubleJumped = ClientJuno::doubleJumped;
		OwMovement.junoGlide = ClientJuno::glide;
		// Sojourn's Power Slide and its jump
		OwMovement.slide = ClientSojourn::slide;
		OwMovement.slideEnded = ClientSojourn::ended;
		// Pharah's Hover Jets (and the push her jets turn on)
		OwMovement.pharahHover = ClientPharah::hover;
		OwMovement.pharahBarrage = ClientPharah::barrageFlight;
		// Tracer's Recall holds her still while the server moves her (Junkrat's tire doesn't: only his inputs are off, gravity still
		// acts on him: ClientJunkrat.inputsOff, KeyboardInputMixin)
		OwMovement.held = ClientTracer::held;
		OwMovement.undamped = ClientMercy::undamped;
		OwMovement.boosting = entity -> entity == mc.player ? ClientHero.boostTicks() : -1;
		OwMovement.driven = entity -> entity == mc.player && ClientHero.hero() == Hero.JETPACK_CAT && ClientHero.catnapperDriven();
		OwMovement.crouchHeld = entity -> entity == mc.player && HeroControls.get(HeroControls.Action.CROUCH).isDown()
			&& !ClientMercy.heldForLaunch(HeroControls.Action.CROUCH);
		// jump held, or (Overwatch's "Automatically climb walls") just being in the air
		OwMovement.jumpHeld = entity -> entity == mc.player && (HeroControls.get(HeroControls.Action.JUMP).isDown()
			|| HeroOptions.get().autoClimb && !entity.onGround());
	}

	private static HudElement hiddenInHeroMode(HudElement vanilla) {
		return graphics -> {
			if (!ClientHero.heroView()) {
				vanilla.extractRenderState(graphics);
			}
		};
	}

	/** A hero's clip, as of {@code at} (s), with what comes with it: the server's, or this player's own shot as they click (ClientShots). */
	static void action(int entityId, String clip, float at) {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		HeroAnimator.trigger(entityId, clip, at);
		if (clip.startsWith("throw_ofuda") && mc.level.getEntity(entityId) instanceof LivingEntity hero) {
			if (hero == mc.player && ClientHero.heroView() && mc.options.getCameraType().isFirstPerson()
				&& HeroModelRenderer.viewFingertipFresh()) {
				// her own view: at the flicking fingertip of her arms, following it (a world point stayed behind when
				// the hand moved on, the seventh critique)
				KirikoFx.ofudaHandPuffInView();
			} else {
				// the puff at her throwing fingers: a little right of and below the eyes, ahead
				Vec3 look = hero.getViewVector(1);
				Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
				KirikoFx.ofudaHandPuff(hero.getEyePosition().add(look.scale(0.7)).add(right.scale(0.18)).add(0, -0.16, 0),
					KirikoFx.enemyOf(hero));
			}
		}
	}
}
