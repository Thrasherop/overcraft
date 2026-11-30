package dev.overcraft.client.effect;

import dev.overcraft.client.effect.EffectArt.Palette;
import dev.overcraft.client.effect.Fx.Particle;
import dev.overcraft.client.effect.Fx.Shape;
import dev.overcraft.net.EffectPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Moira's effects (#187; tools/reference/moira-effects.md, read from her effects' data, 2026-11-29). Her held looks are driven by state the
 * server syncs, set here by the caller (each tick or on change; idempotent): {@link #spray} (Biotic Grasp's heal spray, 1F0E at her hp
 * 000B), {@link #beam} (the damage beam 1F12 at hp 000A, 1F31 to the target, 2061 in the target's own view), {@link #coalescence} (1F09
 * from hp 000B). The orbs are drawn from their renderer each frame ({@link #orb}: 1F8E / 1F7C, the tendrils 1F8F / 1F90 / 1F7D / 1F7E,
 * a bounce 1F91 / 1F92). The server's one-shot messages ({@link #dispatch}): moira_spray_hit (1F43, and the ally's heal-over-time look 2074
 * for 3 s), moira_fade_start (1F19), moira_fade_end (1F1A), moira_orb_bounce. Her renderers are twins as Widowmaker's: hers gold (heal) /
 * purple (damage), as her enemies see them orange / red (H rows, M roles). Sizes in metres, times in seconds; each says where it came
 * from: H read in the data, M inferred, ours where the data gives nothing or we drew it smaller.
 */
public final class MoiraFx {
	/** Its art, made ahead as the hero is picked (HeroFxArt). */
	public static final List<EffectArt.Art> ART = List.of(
		new EffectArt.Art("brigitte_smoke#32", Palette.MOIRA_SPRAY, false),
		new EffectArt.Art("spark#4", Palette.MOIRA_SPRAY_RIBBON, false),
		new EffectArt.Art("spark#4", Palette.MOIRA_SPRAY_STREAK, false),
		new EffectArt.Art("spark#4", Palette.MOIRA_SPRAY_HIT, false),
		new EffectArt.Art("lucio_sparkle", Palette.MOIRA_SPRAY_HIT, false),
		new EffectArt.Art("cat_halo_ring", Palette.MOIRA_HOT, false),
		new EffectArt.Art("cat_heal_dot", Palette.MOIRA_HOT, false),
		new EffectArt.Art("moira_beam_band", Palette.MOIRA_BEAM, false),
		new EffectArt.Art("moira_beam_band", Palette.MOIRA_BEAM_THIN, false),
		new EffectArt.Art("glow", Palette.MOIRA_BEAM_HAND, false),
		new EffectArt.Art("moira_orb_swirl", Palette.MOIRA_BEAM_TARGET, false),
		new EffectArt.Art("glow", Palette.MOIRA_BEAM_END, false),
		new EffectArt.Art("mercy_glow", Palette.MOIRA_ORB_HEAL_GLOW, false),
		new EffectArt.Art("moira_orb_swirl", Palette.MOIRA_ORB_HEAL, false),
		new EffectArt.Art("glow_hot", Palette.MOIRA_ORB_HEAL_CORE, false),
		new EffectArt.Art("spark#4", Palette.MOIRA_ORB_HEAL_CORE, false),
		new EffectArt.Art("mercy_glow", Palette.MOIRA_ORB_DMG_CORE, false),
		new EffectArt.Art("moira_orb_swirl", Palette.MOIRA_ORB_DMG, false),
		new EffectArt.Art("glow_hot", Palette.MOIRA_ORB_DMG_CORE, false),
		new EffectArt.Art("spark#4", Palette.MOIRA_ORB_DMG_STREAK, false),
		new EffectArt.Art("moira_beam_band", Palette.MOIRA_TENDRIL_HEAL, false),
		new EffectArt.Art("moira_beam_band", Palette.MOIRA_TENDRIL_DMG, false),
		new EffectArt.Art("moira_fade_smoke", Palette.MOIRA_FADE_SMOKE, true),
		new EffectArt.Art("moira_fade_smoke", Palette.MOIRA_FADE_FLASH, false),
		new EffectArt.Art("spark#4", Palette.MOIRA_FADE_SPARK, false),
		new EffectArt.Art("spark#4", Palette.MOIRA_FADE_STREAK, false),
		new EffectArt.Art("moira_fade_smoke", Palette.MOIRA_FADE_END_FLASH, false),
		new EffectArt.Art("moira_coal_core", Palette.MOIRA_COAL_GOLD, false),
		new EffectArt.Art("moira_coal_band", Palette.MOIRA_COAL_PURPLE, false),
		new EffectArt.Art("moira_coal_streaks", Palette.MOIRA_COAL_PURPLE, false),
		new EffectArt.Art("glow", Palette.MOIRA_COAL_GLOW, false),
		new EffectArt.Art("spark#4", Palette.MOIRA_COAL_HAND, false));
	public static final List<EffectArt.Art> ART_ENEMY = List.of(
		new EffectArt.Art("brigitte_smoke#32", Palette.MOIRA_SPRAY_ENEMY, false),
		new EffectArt.Art("spark#4", Palette.MOIRA_SPRAY_RIBBON_ENEMY, false),
		new EffectArt.Art("moira_beam_band", Palette.MOIRA_BEAM_THIN_ENEMY, false),
		new EffectArt.Art("glow", Palette.MOIRA_BEAM_HAND_ENEMY, false),
		new EffectArt.Art("moira_orb_swirl", Palette.MOIRA_BEAM_TARGET_ENEMY, false),
		new EffectArt.Art("mercy_glow", Palette.MOIRA_ORB_HEAL_GLOW_ENEMY, false),
		new EffectArt.Art("moira_orb_swirl", Palette.MOIRA_ORB_HEAL_ENEMY, false),
		new EffectArt.Art("glow_hot", Palette.MOIRA_ORB_HEAL_CORE_ENEMY, false),
		new EffectArt.Art("mercy_glow", Palette.MOIRA_ORB_DMG_GLOW_ENEMY, false),
		new EffectArt.Art("moira_orb_swirl", Palette.MOIRA_ORB_DMG_ENEMY, false),
		new EffectArt.Art("glow_hot", Palette.MOIRA_ORB_DMG_CORE_ENEMY, false),
		new EffectArt.Art("spark#4", Palette.MOIRA_ORB_DMG_STREAK_ENEMY, false),
		new EffectArt.Art("moira_beam_band", Palette.MOIRA_TENDRIL_HEAL_ENEMY, false),
		new EffectArt.Art("moira_beam_band", Palette.MOIRA_TENDRIL_DMG_ENEMY, false),
		new EffectArt.Art("moira_fade_smoke", Palette.MOIRA_FADE_SMOKE_ENEMY, true),
		new EffectArt.Art("moira_coal_core", Palette.MOIRA_COAL_GOLD_ENEMY, false),
		new EffectArt.Art("moira_coal_band", Palette.MOIRA_COAL_PURPLE_ENEMY, false));

	/** Her posed points (HeroModelRenderer): her damage hand (hp 000A: 1F12, the hand glow 2076) and heal hand (hp 000B: 1F0E, 1F09, 208D). */
	public static final String[] POINTS = {"hardpoint_000A", "hardpoint_000B"};
	private static final int DAMAGE_HAND = 0, HEAL_HAND = 1;
	private static final Vec3 UP = new Vec3(0, 1, 0);

	/** The spray's puffs (1F0E C75 / C77): 35 m/s, 0.425 s (= 14.9 m, her 15 m range), 0.4-0.6 m, 50 /s each (H); ours 40 /s in all. */
	private static final float SPRAY_SPEED = 35, SPRAY_LIFE = 0.425f, SPRAY_RATE = 40;
	/** Its ribbons (1F0E C82 / C88: 0.25 m wide, 40 m/s, 0.25 s, 100 /s, H): ours drawn as 20 streaks a second. */
	private static final float RIBBON_SPEED = 40, RIBBON_LIFE = 0.25f, RIBBON_WIDTH = 0.25f, RIBBON_RATE = 20;
	/** The beam's ribbons (1F31 C58 / C60 / C62: 0.5 / 0.75 / 0.5 m; strands C65-C69 0.06 / 0.04 / 0.02 m, H). Ours: the wide ones at 0.35 alpha. */
	private static final float[] BEAM_WIDE = {0.5f, 0.75f}, BEAM_THIN = {0.06f, 0.04f, 0.02f};
	/** Coalescence's beam (1F09, H): 30 m (moira-map.md 1BC9); its ribbons gold 1.5 / 1.2 m, purple 1.0 / 0.8 m, the streaked 99F 0.6 m. */
	private static final float COAL_REACH = 30;
	/** The heal-over-time look on a sprayed ally (2074, refreshed by each hit; the heal lasts 3 s: moira-map.md 10B3, H). */
	private static final float HOT_TIME = 3;
	/** A heal orb's tendrils (1F8F 0.2 m, 1F90 0.1 m) and a damage orb's (1F7D 0.4 m, 1F7E 0.1 m) (H). */
	private static final float[] TENDRIL_HEAL = {0.2f, 0.1f}, TENDRIL_DMG = {0.4f, 0.1f};

	private static final class Posed {
		Vec3[] points = new Vec3[0];
		long tick;
	}

	/** An emitter's rate kept between frames (WidowmakerFx's). */
	private static final class Rate {
		float last = -1;
		float carry = Fx.RANDOM.nextFloat();

		int take(float perSecond) {
			float now = Fx.now();
			float dt = last < 0 ? 0 : Math.clamp(now - last, 0, 0.25f);
			last = now;
			carry += perSecond * dt;
			int n = (int) carry;
			carry -= n;
			return n;
		}
	}

	/** One Moira's held looks: spray on, the beam's target (or -1), Coalescence on, and their emitters. */
	private static final class Held {
		boolean spray, coalescence;
		int target = -1;
		final Rate puffs = new Rate(), ribbons = new Rate(), streaks = new Rate(), wisps = new Rate(), targetWisps = new Rate(),
			coalWisps = new Rate();
	}

	/** An orb seen last frame: where, how it moved (a bounce turns it), its streaks' rate. */
	private static final class Orb {
		Vec3 at = Vec3.ZERO;
		Vec3 move = Vec3.ZERO;
		float seen;
		final Rate streaks = new Rate();
	}

	/** A sprayed ally's heal-over-time look: until when, its emitters. */
	private static final class Hot {
		float until;
		final Rate rings = new Rate(), dots = new Rate();
	}

	private static final Map<Integer, Posed> POSED = new HashMap<>();
	private static final Map<Integer, Held> HELD = new HashMap<>();
	private static final Map<Integer, Orb> ORBS = new HashMap<>();
	private static final Map<Integer, Hot> HOTS = new HashMap<>();
	/** Who had Coalescence on last frame (its start flash drawn once). */
	private static final Set<Integer> COALESCING = new HashSet<>();

	private MoiraFx() {
	}

	// ---- her posed points (HeroModelRenderer) ----

	public static void posed(Entity moira, Vec3[] points) {
		Posed p = POSED.computeIfAbsent(moira.getId(), id -> new Posed());
		p.points = points;
		p.tick = moira.level().getGameTime();
	}

	private static boolean ownFirstPerson(@Nullable Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return e != null && e == mc.player && mc.options.getCameraType().isFirstPerson();
	}

	/**
	 * A hand as drawn: posed (hp 000A / 000B) when her model drew this frame, else ours: in her own first person low and to the side of the
	 * view (the heal hand left, the damage hand right: Overwatch's, M), in third person ahead of her chest on that side.
	 */
	private static Vec3 hand(Entity moira, int which, float partial) {
		if (!ownFirstPerson(moira)) {
			Posed p = POSED.get(moira.getId());
			if (p != null && moira.level().getGameTime() - p.tick <= 1 && which < p.points.length && p.points[which] != null) {
				return p.points[which];
			}
		}
		Vec3 eye = moira.getEyePosition(partial);
		Vec3 look = moira.getViewVector(partial);
		Vec3 right = look.cross(UP);
		right = right.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : right.normalize();
		float side = which == HEAL_HAND ? -1 : 1;
		if (ownFirstPerson(moira)) {
			return eye.add(look.scale(0.6)).add(right.scale(0.22 * side)).add(0, -0.22, 0);
		}
		return eye.add(look.scale(0.45)).add(right.scale(0.3 * side)).add(0, -0.45, 0);
	}

	private static @Nullable Entity entity(int id) {
		var level = Minecraft.getInstance().level;
		return level == null || id < 0 ? null : level.getEntity(id);
	}

	// ---- state from the server (the caller syncs it) ----

	/** Biotic Grasp's heal spray held (primary fire with energy) or not. */
	public static void spray(Entity moira, boolean on) {
		if (on) {
			HELD.computeIfAbsent(moira.getId(), id -> new Held()).spray = true;
		} else {
			Held h = HELD.get(moira.getId());
			if (h != null) {
				h.spray = false;
			}
		}
	}

	/** The damage beam's locked target (null: no beam). */
	public static void beam(Entity moira, @Nullable Entity target) {
		if (target != null) {
			HELD.computeIfAbsent(moira.getId(), id -> new Held()).target = target.getId();
		} else {
			Held h = HELD.get(moira.getId());
			if (h != null && h.target >= 0) {
				Vec3 end = endOf(h.target);
				h.target = -1;
				if (end != null) {
					beamEnd(end, KirikoFx.enemyOf(moira));
				}
			}
		}
	}

	/** Coalescence firing (its 8 s) or not. */
	public static void coalescence(Entity moira, boolean on) {
		if (on) {
			HELD.computeIfAbsent(moira.getId(), id -> new Held()).coalescence = true;
		} else {
			Held h = HELD.get(moira.getId());
			if (h != null) {
				h.coalescence = false;
			}
		}
	}

	/** Her effects from the server; false for others' names. */
	static boolean dispatch(EffectPayload e, boolean enemy) {
		if (!e.effect().startsWith("moira_")) {
			return false;
		}
		Vec3 at = new Vec3(e.x(), e.y(), e.z());
		Vec3 dir = new Vec3(e.dx(), e.dy(), e.dz());
		switch (e.effect()) {
			// a spray projectile's hit on an ally (at; entity: the ally, whose heal over time it starts or refreshes)
			case "moira_spray_hit" -> {
				sprayHit(at, dir);
				if (e.entity() >= 0) {
					HOTS.computeIfAbsent(e.entity(), id -> new Hot()).until = Fx.now() + HOT_TIME;
				}
			}
			// Fade's start and end where she is (at: her feet)
			case "moira_fade_start" -> fadeStart(at, enemy);
			case "moira_fade_end" -> fadeEnd(at, enemy);
			// an orb's bounce (variant 0 heal, 1 damage; dir the surface's normal), should the server send it (the client sees bounces itself)
			case "moira_orb_bounce" -> orbBounce(at, e.variant() == 0, enemy);
			default -> {
				return false;
			}
		}
		return true;
	}

	// ---- each frame ----

	/** Each frame (OvercraftClient): the held spray, beam and Coalescence, the allies' heal over time, forgetting what's gone. */
	public static void frame() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			POSED.clear();
			HELD.clear();
			ORBS.clear();
			HOTS.clear();
			COALESCING.clear();
			return;
		}
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		float now = Fx.now();
		HELD.entrySet().removeIf(en -> {
			Entity moira = mc.level.getEntity(en.getKey());
			Held h = en.getValue();
			if (moira == null || !moira.isAlive()) {
				COALESCING.remove(en.getKey());
				return true;
			}
			boolean enemy = KirikoFx.enemyOf(moira);
			if (h.spray) {
				sprayFrame(moira, h, partial, enemy);
			}
			Entity target = entity(h.target);
			if (h.target >= 0 && (target == null || !target.isAlive())) {
				h.target = -1;
			}
			if (target != null) {
				beamFrame(moira, target, h, partial, enemy);
			}
			if (h.coalescence) {
				coalescenceFrame(moira, h, partial, enemy, COALESCING.add(moira.getId()));
			} else {
				COALESCING.remove(moira.getId());
			}
			return !h.spray && h.target < 0 && !h.coalescence;
		});
		HOTS.entrySet().removeIf(en -> {
			Entity ally = mc.level.getEntity(en.getKey());
			if (ally == null || !ally.isAlive() || now > en.getValue().until) {
				return true;
			}
			hotFrame(ally, en.getValue(), partial, Math.clamp((en.getValue().until - now) / 0.5f, 0, 1));
			return false;
		});
		ORBS.entrySet().removeIf(en -> now - en.getValue().seen > 0.5f);
		if (mc.level.getGameTime() % 40 == 0) {
			POSED.keySet().removeIf(id -> mc.level.getEntity(id) == null);
		}
	}

	// ---- Biotic Grasp: the heal spray (0F76 #1389: 1F0E at hp 000B), its hit 1F43, the ally's heal over time 2074 ----

	/**
	 * One frame of the spray (1F0E, H): puffs 1DFCA x 1DFCB x 2C98D at 35 m/s living 0.425 s, 0.4-0.6 m (2A24 r4 gold / 2571 r4, C75 / C79;
	 * ours on 1DFCB alone, brigitte_smoke, 40 /s); its ribbons 1038 x 1344 0.25 m at 40 m/s, 0.25 s (EE1C r5 / DBD3 r5, C82 / C88; ours as
	 * streaks); streaks 1 +- 0.5 m at 5-10 m/s, 0.1-0.15 s, 10 /s near the hand (AAC7 r3, C61). The puffs stop at the first block (ours:
	 * the spray's projectiles pierce creatures, not walls, M). In her own first person at half size (ours).
	 */
	private static void sprayFrame(Entity moira, Held h, float partial, boolean enemy) {
		Vec3 from = hand(moira, HEAL_HAND, partial);
		Vec3 look = moira.getViewVector(partial);
		Vec3 aimAt = moira.getEyePosition(partial).add(look.scale(SPRAY_SPEED * SPRAY_LIFE));
		float reach = (float) Math.min(SPRAY_SPEED * SPRAY_LIFE, wallAt(moira, aimAt, partial).distanceTo(from));
		Vec3 fwd = aimAt.subtract(from).normalize();
		boolean own = ownFirstPerson(moira);
		float k = own ? 0.5f : 1;
		float life = Math.max(0.05f, reach / SPRAY_SPEED);
		for (int i = h.puffs.take(SPRAY_RATE); i > 0; i--) {
			Particle p = Fx.particle("brigitte_smoke#32", enemy ? Palette.MOIRA_SPRAY_ENEMY : Palette.MOIRA_SPRAY);
			if (p == null) {
				break;
			}
			float size = range(0.4f, 0.6f) * k;
			Fx.add(p.at(from.add(fwd.scale(range(0, 0.3f)))).velocity(cone(fwd, 3).scale(SPRAY_SPEED)).life(life)
				.size(size * 0.5f, size * 1.5f).spin(range(0, 6.28f), range(-3, 3)).alpha(0.6f).fade(0.05f, 0.5f).nearFade(own ? 0.4f : 0.8f));
		}
		for (int i = h.ribbons.take(RIBBON_RATE); i > 0; i--) {
			Particle r = Fx.particle("spark#4", enemy ? Palette.MOIRA_SPRAY_RIBBON_ENEMY : Palette.MOIRA_SPRAY_RIBBON);
			if (r == null) {
				break;
			}
			Fx.add(r.at(from).shape(Shape.STREAK).velocity(cone(fwd, 2).scale(RIBBON_SPEED)).life(Math.min(RIBBON_LIFE, reach / RIBBON_SPEED))
				.size(2.5f * k, 2.5f * k).aspect(RIBBON_WIDTH / 2.5f).alpha(0.5f).fade(0.05f, 0.5f).nearFade(own ? 0.4f : 0.8f));
		}
		for (int i = h.streaks.take(10); i > 0; i--) {
			Particle s = Fx.particle("spark#4", Palette.MOIRA_SPRAY_STREAK);
			if (s == null) {
				break;
			}
			float size = range(0.5f, 1.5f) * k;
			Fx.add(s.at(from).shape(Shape.STREAK).velocity(cone(fwd, 2.5f).scale(range(5, 10))).life(range(0.1f, 0.15f))
				.size(size, size).aspect(0.15f).fade(0.05f, 0.5f).nearFade(own ? 0.3f : 0.6f));
		}
	}

	/** Where her aim from the eyes to {@code to} first meets a block (or {@code to}). */
	private static Vec3 wallAt(Entity moira, Vec3 to, float partial) {
		Vec3 eye = moira.getEyePosition(partial);
		HitResult hit = moira.level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, moira));
		return hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
	}

	/**
	 * A spray projectile's hit (1F43, spray 1C70's m_AED73588, H): one spark 1F35 0.15-0.3 m, 3-4 m/s, 0.1-0.5 s (2A15 r1 yellow, C5) and a
	 * flare BCD 0.1-0.2 m at 1.7-3.1 m/s, 0.08-1.0 s (C7; drawn in 2A15's yellow, ours: 16C0 r0 reads as a parameter row).
	 */
	private static void sprayHit(Vec3 at, Vec3 dir) {
		Vec3 n = dir.lengthSqr() < 1.0E-6 ? UP : dir.normalize();
		Particle s = Fx.particle("spark#4", Palette.MOIRA_SPRAY_HIT);
		if (s != null) {
			Fx.add(s.at(at).velocity(cone(n, 90).scale(range(3, 4))).life(range(0.1f, 0.5f)).size(range(0.15f, 0.3f), 0.05f)
				.spin(range(0, 6.28f), -3).loop(20).fade(0.02f, 0.6f).nearFade(0.3f));
		}
		Particle f = Fx.particle("lucio_sparkle", Palette.MOIRA_SPRAY_HIT);
		if (f != null) {
			Fx.add(f.at(at).velocity(cone(n, 60).scale(range(1.66f, 3.12f))).life(range(0.08f, 1.02f)).size(range(0.1f, 0.2f), 0.05f)
				.spin(range(0, 6.28f), -3).fade(0.02f, 0.6f).nearFade(0.3f));
		}
	}

	/**
	 * The heal over time's look on an ally (2074, H): rising rings 52E8 2 m, 3 /s, 0.6 s at 0.56-0.78 m/s (B498 r2 yellow, C10); dots 126A
	 * 0.49-0.61 m, 20 /s, 0.62-1.3 s drifting 0.07-0.42 m/s (C16; ours 8 /s in B498's yellow: 888E r0 reads as a parameter row). Ours: the
	 * ring scaled to the creature's height (2 m for a player's 1.8), the last half second fading.
	 */
	private static void hotFrame(Entity ally, Hot h, float partial, float fade) {
		Vec3 feet = ally.getPosition(partial);
		float scale = Math.clamp(ally.getBbHeight() / 1.8f, 0.4f, 2);
		for (int i = h.rings.take(3); i > 0; i--) {
			Particle r = Fx.particle("cat_halo_ring", Palette.MOIRA_HOT);
			if (r == null) {
				break;
			}
			Fx.add(r.at(feet.add(0, 0.1, 0)).normal(UP).velocity(UP.scale(range(0.56f, 0.78f))).life(0.6f).size(2 * scale * 0.6f, 2 * scale)
				.alpha(0.5f * fade).fade(0.1f, 0.6f).nearFade(1));
		}
		for (int i = h.dots.take(8); i > 0; i--) {
			Particle d = Fx.particle("cat_heal_dot", Palette.MOIRA_HOT);
			if (d == null) {
				break;
			}
			Vec3 off = new Vec3(Fx.RANDOM.nextGaussian() * ally.getBbWidth() * 0.4, range(0.1f, ally.getBbHeight()),
				Fx.RANDOM.nextGaussian() * ally.getBbWidth() * 0.4);
			float size = range(0.49f, 0.61f) * scale * 0.5f;
			Fx.add(d.at(feet.add(off)).velocity(UP.scale(range(0.07f, 0.42f))).life(range(0.62f, 1.3f)).size(size, size * 0.5f)
				.alpha(fade).spin(range(0, 6.28f), range(0.14f, 0.88f)).fade(0.1f, 0.6f).nearFade(0.5f));
		}
	}

	// ---- Biotic Grasp: the damage beam (1F12 at hp 000A, 1F31 to the target's hp 0001, 2061 in the target's view, 208E its end) ----

	/** Where the beam meets a creature: its chest (hp 0001, M). */
	private static @Nullable Vec3 endOf(int id) {
		Entity e = entity(id);
		return e == null ? null : e.getBoundingBox().getCenter().add(0, e.getBbHeight() * 0.1, 0);
	}

	/**
	 * One frame of the beam (H): from her damage hand to the target, ribbons 12201 x 19167 0.5 / 0.75 / 0.5 m (186B / 907F / F35E r5 purple,
	 * one look for all: no twin) and strands 0.06 / 0.04 / 0.02 m (01FA / 6294 / 12CD r4 purple; their twins E016 / 8378 / F321 r4 red for
	 * her enemies); the target sees only the red strands (2061). At her hand wisps on meshes F146 / F147 0.2 +- 0.05 and 0.5 +- 0.25 m, 3 /s,
	 * 0.75 s (B409 r7 / 3981 r7, 1F12 C32-C44; ours glows); on the target wisps on F157 / F158 1 m, 8 /s, 0.2-1 s (D86E r7 / 2F02 r8, 1F31
	 * C40-C54; ours the swirl as sprites). Ours: the wide ribbons at 0.35 alpha, a frame's life (drawn again each frame).
	 */
	private static void beamFrame(Entity moira, Entity target, Held h, float partial, boolean enemy) {
		Vec3 from = hand(moira, DAMAGE_HAND, partial);
		Vec3 to = target.getPosition(partial).add(0, target.getBbHeight() * 0.6, 0);
		Minecraft mc = Minecraft.getInstance();
		boolean seenByTarget = target == mc.player && !ownFirstPerson(moira);
		String key = "moira_beam/" + moira.getId() + "/";
		if (!seenByTarget) {
			for (int i = 0; i < BEAM_WIDE.length; i++) {
				band(key + "w" + i, "moira_beam_band", Palette.MOIRA_BEAM, from, to, BEAM_WIDE[i], 0.35f);
			}
		}
		Palette thin = enemy || seenByTarget ? Palette.MOIRA_BEAM_THIN_ENEMY : Palette.MOIRA_BEAM_THIN;
		for (int i = 0; i < BEAM_THIN.length; i++) {
			band(key + "t" + i, "moira_beam_band", thin, from, to, BEAM_THIN[i], 0.9f);
		}
		boolean own = ownFirstPerson(moira);
		for (int i = h.wisps.take(6); i > 0; i--) {
			Particle w = Fx.particle("glow", enemy ? Palette.MOIRA_BEAM_HAND_ENEMY : Palette.MOIRA_BEAM_HAND);
			if (w == null) {
				break;
			}
			float size = (Fx.RANDOM.nextBoolean() ? range(0.15f, 0.25f) : range(0.25f, 0.75f)) * (own ? 0.4f : 1);
			Fx.add(w.at(from).life(0.75f).size(size, size * 0.6f).alpha(0.6f).fade(0.1f, 0.6f).nearFade(own ? 0.2f : 0.5f));
		}
		if (!seenByTarget) {
			Vec3 at = target.getBoundingBox().getCenter();
			for (int i = h.targetWisps.take(8); i > 0; i--) {
				Particle w = Fx.particle("moira_orb_swirl", enemy ? Palette.MOIRA_BEAM_TARGET_ENEMY : Palette.MOIRA_BEAM_TARGET);
				if (w == null) {
					break;
				}
				float size = Math.max(0.5f, target.getBbHeight() * 0.55f);
				Fx.add(w.at(at.add(randomUnit().scale(target.getBbWidth() * 0.3))).life(range(0.2f, 1)).size(size, size * 0.7f)
					.spin(range(0, 6.28f), range(-2, 2)).alpha(0.5f).fade(0.1f, 0.6f).nearFade(0.6f));
			}
		}
	}

	/** The ribbons baked with soft edges on all four sides, and the share of their length each end's ramp takes (build_asset_pack.py). */
	private static final java.util.Set<String> SOFT_EDGED = java.util.Set.of("moira_coal_core", "moira_coal_band", "moira_coal_streaks");
	private static final float EDGE_RAMP = 0.15f;

	/** A band from {@code from} to {@code to} held under key: made once, moved and stretched each frame (Fx.attach), a frame's life. */
	private static void band(String key, String mask, Palette colour, Vec3 from, Vec3 to, float width, float alpha) {
		band(key, mask, colour, from, to, width, alpha, false);
	}

	/** The same; {@code near}: her own view's, the first 4 m in short pieces that ramp in (each piece repeats its texture: ours). */
	private static void band(String key, String mask, Palette colour, Vec3 from, Vec3 to, float width, float alpha, boolean near) {
		band(key, mask, colour, from, to, width, alpha, near, 0);
	}

	/**
	 * The same, flowing: {@code scroll} m/s outward. Its pieces run on a grid that slides along the beam at that speed, so the texture
	 * each one carries moves with it (Fx's quads have no UV offset); with a flow the width breathes +-12 % in a wave that travels with
	 * it, the ribbons' twist. Ours, both: the renderers' UV scroll and twist rates aren't in what the cards read (1F09 C102-C115,
	 * work_fxx_cards_coal.txt: no scroll field).
	 */
	private static void band(String key, String mask, Palette colour, Vec3 from, Vec3 to, float width, float alpha, boolean near, float scroll) {
		Vec3 piece = to.subtract(from);
		float len = (float) piece.length();
		if (len < 0.2f) {
			return;
		}
		// in pieces, each turned to the camera about its own middle: one 30 m quad turned about its middle 15 m off showed a short
		// wedge in third person and, seen end on from her own eyes, a flat sheet over the screen (the coordinator's play, 2026-11-29:
		// m13_coal / m15_coal3p). In her own view the first 4 m in 0.5 m pieces, then 3 m ones; each fades near the camera over 3 m (by
		// its own middle), so the end at her hand ramps in instead of ending in a straight edge. End to end: overlapping, the added
		// light showed a bright bar at every join
		Vec3 dir = piece.scale(1 / len);
		float now = Fx.now();
		float nearEnd = near ? Math.min(4, len) : 0;
		int i = 0;
		for (int region = 0; region < 2; region++) {
			float a = region == 0 ? 0 : nearEnd, b = region == 0 ? nearEnd : len, grid = region == 0 ? 0.5f : 3f;
			if (b - a < 1.0E-3f) {
				continue;
			}
			float shift = scroll > 0 ? (now * scroll) % grid : 0;
			for (float c = a + shift - (shift > 0 ? grid : 0); c < b - 1.0E-3f; c += grid) {
				float s0 = Math.max(c, a), s1 = Math.min(c + grid, b);
				float pieceLen = s1 - s0;
				if (pieceLen < 0.02f) {
					continue;
				}
				float at = (s0 + s1) / 2;
				// the gold keeps its width: breathing, its 1.5 m edge stepped piece by piece (played from the side, e_side_1)
				float breathe = scroll > 0 && !mask.equals("moira_coal_core") ? 0.12f : 0;
				float w = width * (1 + breathe * (float) Math.sin(2 * Math.PI * (at / 5 - now * scroll / 5)));
				// soft-edged masks (build_asset_pack SOFT_EDGED: their ends ramp over EDGE_RAMP of their length) laid one ramp longer at
				// each end, so where two meet the ramps add up to one and nothing ends in a straight line (n1_coal1p)
				float quad = SOFT_EDGED.contains(mask) ? pieceLen / (1 - EDGE_RAMP) : pieceLen;
				Particle p = Fx.attach(key + "/" + i, from.add(dir.scale(at)), () -> {
					Particle q = Fx.particle(mask, colour);
					return q == null ? null : q.life(0.15f).fade(0.01f, 0.5f);
				});
				if (p != null) {
					p.axis(piece).size(quad, quad).aspect(w / quad).alpha(alpha).nearFade(3);
				}
				i++;
			}
		}
	}

	/** The beam's end where it let go (208E, H): sparks 1F6D 0.1-0.22 m stretched 2.7 (A143 r0, C5) and a flash on CAE 0.32-0.79 m, 0.11-0.23 s (18F8 r0, C7). */
	private static void beamEnd(Vec3 at, boolean enemy) {
		Particle f = Fx.particle("glow", Palette.MOIRA_BEAM_END);
		if (f != null) {
			float size = range(0.32f, 0.79f);
			Fx.add(f.at(at).life(range(0.11f, 0.23f)).size(size, size).fade(0.02f, 0.6f).nearFade(0.5f));
		}
		for (int i = 0; i < 3; i++) {
			Particle s = Fx.particle("spark#4", enemy ? Palette.MOIRA_BEAM_THIN_ENEMY : Palette.MOIRA_BEAM_THIN);
			if (s != null) {
				Fx.add(s.at(at).shape(Shape.STREAK).velocity(randomUnit().scale(0.69)).life(range(0.1f, 0.15f)).size(range(0.1f, 0.22f), 0.1f)
					.aspect(0.37f).fade(0.02f, 0.5f).nearFade(0.3f));
			}
		}
	}

	// ---- Biotic Orb (10E4; the orbs 1E60 / 1E61: 1F8E / 1F7C, bounces 1F91 / 1F92; tendrils 1102 / 1101) ----

	/**
	 * Each frame of an orb's renderer: the orb and its tendrils to each target in range (heal: allies within 5 m; damage: enemies within 4 m;
	 * the server's list). The orb (1F8E heal / 1F7C damage, H): a glow DBF 1.75 m (5509 r4 gold / F48E r4; the damage orb's purple twin 9FC0
	 * has no colour row: ours its core's purple, 4B89 r4 red for enemies), a shell 507F 0.5 m (DE13 r8 / D5E0 r8; C935 r8 / DF5D r8: ours the
	 * swirl 11949 as a sprite, spinning), a core 507F 0.3 m (B9F9 r2 / 84B7 r2; 39DA r2 / 9829 r2: ours glow_hot), streaks 1F35 0.25-0.5 m
	 * stretch 8 at 1-2 m/s, 1-2.5 s, 18-25 /s (ours 10 /s, 1 s). Tendrils 12201 x 19167 (H): heal 0.2 / 0.1 m (2C94 r4 / E305 r4 gold; 320E /
	 * D223 r4 orange), damage 0.4 / 0.1 m (4C6E / 30FD r4 purple; CF5B / 4568 r4 red). A sharp turn in its path is drawn as a bounce (ours:
	 * the client sees it; the data plays 1F91 / 1F92 on the orb's world hit).
	 */
	public static void orb(Entity orb, boolean heal, List<? extends Entity> targets, boolean enemy) {
		Minecraft mc = Minecraft.getInstance();
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		Vec3 at = orb.getPosition(partial).add(0, orb.getBbHeight() * 0.5, 0);
		float now = Fx.now();
		Orb o = ORBS.computeIfAbsent(orb.getId(), id -> new Orb());
		Vec3 move = orb.getDeltaMovement();
		if (o.seen > 0 && o.move.lengthSqr() > 1.0E-4 && move.lengthSqr() > 1.0E-4 && o.move.normalize().dot(move.normalize()) < 0.3) {
			orbBounce(at, heal, enemy);
		}
		o.at = at;
		o.move = move;
		o.seen = now;
		String key = "moira_orb/" + orb.getId() + "/";
		Palette glow = heal ? (enemy ? Palette.MOIRA_ORB_HEAL_GLOW_ENEMY : Palette.MOIRA_ORB_HEAL_GLOW)
			: (enemy ? Palette.MOIRA_ORB_DMG_GLOW_ENEMY : Palette.MOIRA_ORB_DMG_CORE);
		Palette shell = heal ? (enemy ? Palette.MOIRA_ORB_HEAL_ENEMY : Palette.MOIRA_ORB_HEAL)
			: (enemy ? Palette.MOIRA_ORB_DMG_ENEMY : Palette.MOIRA_ORB_DMG);
		Palette core = heal ? (enemy ? Palette.MOIRA_ORB_HEAL_CORE_ENEMY : Palette.MOIRA_ORB_HEAL_CORE)
			: (enemy ? Palette.MOIRA_ORB_DMG_CORE_ENEMY : Palette.MOIRA_ORB_DMG_CORE);
		Particle g = Fx.attach(key + "glow", at, () -> {
			Particle p = Fx.particle("mercy_glow", glow);
			return p == null ? null : p.life(0.3f).size(1.75f, 1.75f).alpha(0.35f).fade(0.05f, 0.6f).nearFade(1);
		});
		if (g != null) {
			g.alpha(0.3f + 0.08f * (float) Math.sin(now * 9));
		}
		Fx.attach(key + "shell", at, () -> {
			Particle p = Fx.particle("moira_orb_swirl", shell);
			return p == null ? null : p.life(0.3f).size(0.5f, 0.5f).spin(range(0, 6.28f), 3).alpha(0.9f).fade(0.05f, 0.6f).nearFade(0.4f);
		});
		Fx.attach(key + "core", at, () -> {
			Particle p = Fx.particle("glow_hot", core);
			return p == null ? null : p.life(0.3f).size(0.3f, 0.3f).fade(0.05f, 0.6f).nearFade(0.3f);
		});
		for (int i = o.streaks.take(10); i > 0; i--) {
			Particle s = Fx.particle("spark#4", heal ? core : (enemy ? Palette.MOIRA_ORB_DMG_STREAK_ENEMY : Palette.MOIRA_ORB_DMG_STREAK));
			if (s == null) {
				break;
			}
			float size = range(0.25f, 0.5f) * 0.5f;
			Fx.add(s.at(at).shape(Shape.STREAK).velocity(randomUnit().scale(range(1, 2))).drag(0.3f).life(1).size(size, size * 0.3f)
				.aspect(0.125f).fade(0.05f, 0.6f).nearFade(0.4f));
		}
		float[] widths = heal ? TENDRIL_HEAL : TENDRIL_DMG;
		Palette[] tendril = heal ? new Palette[] {enemy ? Palette.MOIRA_TENDRIL_HEAL_ENEMY : Palette.MOIRA_TENDRIL_HEAL}
			: new Palette[] {enemy ? Palette.MOIRA_TENDRIL_DMG_ENEMY : Palette.MOIRA_TENDRIL_DMG};
		for (Entity t : targets) {
			if (t == null || !t.isAlive()) {
				continue;
			}
			Vec3 to = t.getPosition(partial).add(0, t.getBbHeight() * 0.6, 0);
			for (int i = 0; i < widths.length; i++) {
				band(key + "t" + t.getId() + "/" + i, "moira_beam_band", tendril[0], at, to, widths[i], i == 0 ? 0.6f : 0.9f);
			}
		}
	}

	/**
	 * An orb's bounce (1F91 heal / 1F92 damage, on its world hit, H): flashes on DBF and a quad 0.3-0.8 m, 0.2 s (F19F r0 tint 15 / 12.2 /
	 * 0.43 gold; E751 r0 7.9 / 0.43 / 15 purple; 4668 r0 red for her enemies, M), lights (not drawn).
	 */
	private static void orbBounce(Vec3 at, boolean heal, boolean enemy) {
		Palette c = heal ? (enemy ? Palette.MOIRA_ORB_HEAL_CORE_ENEMY : Palette.MOIRA_ORB_HEAL_CORE)
			: (enemy ? Palette.MOIRA_ORB_DMG_CORE_ENEMY : Palette.MOIRA_ORB_DMG_CORE);
		for (int i = 0; i < 2; i++) {
			Particle f = Fx.particle(i == 0 ? "glow_hot" : "mercy_glow", c);
			if (f != null) {
				float size = range(0.3f, 0.8f);
				Fx.add(f.at(at).life(0.2f).size(size, size * 1.3f).fade(0.02f, 0.6f).nearFade(0.5f));
			}
		}
	}

	// ---- Fade (0F7C: 1F19 at the start, 1F1A at the end; she is unseen between) ----

	/**
	 * Fade's start (1F19, at her hp 0001 + 0.375 m, H): smoke 1001B x 10CA7 x 16E9D 5 m, 0.385 s and 5 m, 0.2 s (DDAD r7 / ACD9 r5 dark violet;
	 * F7C1 r7 / 86B5 r5 dark red for her enemies), puffs 507F 1.5 m, 0.4-0.45 s and 3 801 2.25 +- 0.5 m, 0.3-0.6 s (the same rows), flashes
	 * 2.5 +- 1 m, 0.4-0.65 s and 2.25 +- 1 m, 0.5-0.75 s (5079 r1 / 9F04 r1 violet), 25 sparks 1F35 drawn in at 7-12 m/s, 0.15 +- 0.1 m,
	 * 0.2-0.25 s (E0E7 r0, twice). Ours: the smoke blended at half the data's size (5 m quads swallowed the view), the sparks from 2 m out.
	 */
	public static void fadeStart(Vec3 feet, boolean enemy) {
		Vec3 at = feet.add(0, 1.0 + 0.375 * 0.5, 0);
		Palette smoke = enemy ? Palette.MOIRA_FADE_SMOKE_ENEMY : Palette.MOIRA_FADE_SMOKE;
		float[][] smokes = {{5, 0.385f}, {5, 0.2f}, {1.5f, 0.43f}, {2.25f, 0.45f}, {2.25f, 0.45f}, {2.25f, 0.45f}};
		for (float[] s : smokes) {
			Particle p = Fx.soft("moira_fade_smoke", smoke);
			if (p != null) {
				float size = s[0] * 0.5f * range(0.8f, 1.2f);
				Fx.add(p.at(at.add(randomUnit().scale(0.2))).life(s[1] + range(0, 0.15f)).size(size * 0.6f, size).spin(range(0, 6.28f), range(-1, 1))
					.alpha(0.85f).fade(0.05f, 0.7f).nearFade(1.5f));
			}
		}
		for (int i = 0; i < 2; i++) {
			Particle f = Fx.particle("moira_fade_smoke", Palette.MOIRA_FADE_FLASH);
			if (f != null) {
				float size = range(1.5f, 3.5f) * 0.5f;
				Fx.add(f.at(at).life(range(0.4f, 0.75f)).size(size, size * 1.3f).spin(range(0, 6.28f), 0).alpha(0.7f).fade(0.05f, 0.6f).nearFade(1));
			}
		}
		for (int i = 0; i < 25; i++) {
			Particle s = Fx.particle("spark#4", Palette.MOIRA_FADE_SPARK);
			if (s == null) {
				break;
			}
			Vec3 out = randomUnit();
			float speed = range(7, 12);
			float life = range(0.2f, 0.25f);
			Fx.add(s.at(at.add(out.scale(speed * life))).shape(Shape.STREAK).velocity(out.scale(-speed)).life(life).size(range(0.05f, 0.25f), 0.05f)
				.aspect(0.3f).fade(0.02f, 0.5f).nearFade(0.4f));
		}
	}

	/**
	 * Fade's end (1F1A, H): 40 streaks 1F35 out at 5-12 m/s, 0.25-0.35 m, stretch 8, 1-2.5 s (6466 r1 lavender, twice: C20 / C24), puffs 507F
	 * 1.5 m, 0.5-0.75 s and 4 801 2.25-2.75 m, 0.4-0.7 s (the start's rows), a flash 1.5 +- 0.75 m, 1-1.25 s (2243 r1, C32 / C34). Ours: one
	 * set of the 40 streaks slowed by drag (they'd fly 30 m), the smoke at half size, as the start.
	 */
	public static void fadeEnd(Vec3 feet, boolean enemy) {
		Vec3 at = feet.add(0, 1.0, 0);
		Palette smoke = enemy ? Palette.MOIRA_FADE_SMOKE_ENEMY : Palette.MOIRA_FADE_SMOKE;
		for (int i = 0; i < 5; i++) {
			Particle p = Fx.soft("moira_fade_smoke", smoke);
			if (p != null) {
				float size = (i == 0 ? 1.5f : range(2.25f, 2.75f)) * 0.5f;
				Fx.add(p.at(at.add(randomUnit().scale(0.2))).life(range(0.4f, 0.75f)).size(size * 0.6f, size).spin(range(0, 6.28f), range(-1, 1))
					.alpha(0.85f).fade(0.05f, 0.7f).nearFade(1.5f));
			}
		}
		Particle f = Fx.particle("moira_fade_smoke", Palette.MOIRA_FADE_END_FLASH);
		if (f != null) {
			float size = range(0.75f, 2.25f) * 0.5f;
			Fx.add(f.at(at).life(range(1, 1.25f)).size(size, size * 1.3f).spin(range(0, 6.28f), 0).alpha(0.6f).fade(0.05f, 0.7f).nearFade(1));
		}
		for (int i = 0; i < 40; i++) {
			Particle s = Fx.particle("spark#4", Palette.MOIRA_FADE_STREAK);
			if (s == null) {
				break;
			}
			float size = range(0.25f, 0.35f);
			Fx.add(s.at(at).shape(Shape.STREAK).velocity(randomUnit().scale(range(5, 12))).drag(0.05f).life(range(1, 2.5f)).size(size, size * 0.3f)
				.aspect(0.125f).fade(0.02f, 0.6f).nearFade(0.5f));
		}
	}

	// ---- Coalescence (1007: the beam 1F09 from hp 000B, 8 s) ----

	/**
	 * One frame of Coalescence (1F09, H): from her heal hand 30 m along her aim (ours: stopped by the first block; it pierces creatures),
	 * ribbons gold 16E9D x C495 1.5 m and 1.2 m (D012 / B855 r5; C915 r5 orange as her enemies see it), purple 127C6 x 19167 1.0 m and 0.8 m
	 * (CF0C / E5C4 r5; A304 r5), the streaked 99F ribbon 16E9D x 2C857 0.6 m (65C5 r5 purple; ours as a flat band). At her hand a glow
	 * 12A1D x 12737 on 566F x 15 = 0.84 m, 2 s (813C r6 / F194 r6, C120 / C122) and wisps F1B6 10 /s, 0.5 +- 0.25 s (B3F2 r8 purple; ours
	 * sparks); lights 2 / 1.5 m (not drawn). Its first frame a flash of the glow at 2.5 m (ours: the data's 1007 cast has no effect of its
	 * own, 1F30 is sounds). Ours: the wide ribbons at 0.3-0.5 alpha, half size in her own first person.
	 */
	private static void coalescenceFrame(Entity moira, Held h, float partial, boolean enemy, boolean first) {
		Vec3 from = hand(moira, HEAL_HAND, partial);
		Vec3 look = moira.getViewVector(partial);
		Vec3 to = wallAt(moira, moira.getEyePosition(partial).add(look.scale(COAL_REACH)), partial);
		boolean own = ownFirstPerson(moira);
		float k = own ? 0.5f : 1;
		String key = "moira_coal/" + moira.getId() + "/";
		Palette gold = enemy ? Palette.MOIRA_COAL_GOLD_ENEMY : Palette.MOIRA_COAL_GOLD;
		Palette purple = enemy ? Palette.MOIRA_COAL_PURPLE_ENEMY : Palette.MOIRA_COAL_PURPLE;
		Vec3 start = from;
		// the data's alphas added up to white over the middle (seen from the side): the gold ribbons at 0.25 / 0.35 (ours); each flows
		// outward at its own speed, 4-12 m/s (ours: band)
		band(key + "g0", "moira_coal_core", gold, start, to, 1.5f * k, 0.25f, own, 4);
		band(key + "g1", "moira_coal_core", gold, start, to, 1.2f * k, 0.35f, own, 5);
		band(key + "p0", "moira_coal_band", purple, start, to, 1.0f * k, 0.8f, own, 7);
		band(key + "p1", "moira_coal_band", purple, start, to, 0.8f * k, 0.8f, own, 9);
		band(key + "s0", "moira_coal_streaks", Palette.MOIRA_COAL_PURPLE, start, to, 0.6f * k, 0.5f, own, 12);
		// in her own view a soft glow (the orb's broad mercy_glow, 0.3 m at 0.35, ours): the "glow" mask through MOIRA_COAL_GLOW's
		// steep ramp drew a hard-edged yellow disc in front of her hand, 0.6 m from her eyes (the coordinator's n1_coal1p)
		Particle g = Fx.attach(key + (own ? "glow1p" : "glow"), from, () -> {
			Particle p = own ? Fx.particle("mercy_glow", Palette.MOIRA_ORB_HEAL_GLOW) : Fx.particle("glow", Palette.MOIRA_COAL_GLOW);
			return p == null ? null : p.life(0.3f).fade(0.05f, 0.6f);
		});
		if (g != null) {
			if (own) {
				g.size(0.3f, 0.3f).alpha(0.35f).nearFade(0.2f);
			} else {
				g.size(0.84f, 0.84f).alpha(0.8f).nearFade(0.5f);
			}
		}
		if (first && !own) {
			Particle f = Fx.particle("glow", Palette.MOIRA_COAL_GLOW);
			if (f != null) {
				Fx.add(f.at(from).life(0.5f).size(2.5f * k, 0.8f * k).alpha(0.7f).fade(0.02f, 0.6f).nearFade(1));
			}
		}
		// in her own view 4 a second at 0.04 m (ours): at 10 and 0.085 m they floated round her hand as pink discs (n1_coal1p)
		for (int i = h.coalWisps.take(own ? 4 : 10); i > 0; i--) {
			Particle w = Fx.particle("spark#4", Palette.MOIRA_COAL_HAND);
			if (w == null) {
				break;
			}
			Fx.add(w.at(from).velocity(randomUnit().scale(0.5)).life(range(0.25f, 0.75f)).size(own ? 0.04f : 0.17f, 0.02f).spin(range(0, 6.28f), 0)
				.loop(12).fade(0.05f, 0.6f).nearFade(own ? 0.2f : 0.4f));
		}
	}

	// ---- helpers ----

	/** A direction within this many degrees of axis. */
	private static Vec3 cone(Vec3 axis, float degrees) {
		Vec3 a = axis.lengthSqr() < 1.0E-6 ? UP : axis.normalize();
		Vec3 side = a.cross(Math.abs(a.y) < 0.9 ? UP : new Vec3(1, 0, 0)).normalize();
		Vec3 up = side.cross(a);
		double turn = Fx.RANDOM.nextDouble() * Math.PI * 2;
		double off = Math.tan(Math.toRadians(Math.min(degrees, 89))) * Math.sqrt(Fx.RANDOM.nextDouble());
		return a.add(side.scale(Math.cos(turn) * off)).add(up.scale(Math.sin(turn) * off)).normalize();
	}

	private static Vec3 randomUnit() {
		Vec3 v = new Vec3(Fx.RANDOM.nextGaussian(), Fx.RANDOM.nextGaussian(), Fx.RANDOM.nextGaussian());
		return v.lengthSqr() < 1.0E-6 ? UP : v.normalize();
	}

	private static float range(float a, float b) {
		return a + Fx.RANDOM.nextFloat() * (b - a);
	}
}
