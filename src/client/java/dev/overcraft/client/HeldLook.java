package dev.overcraft.client;

import dev.overcraft.client.model.HeroModels;
import dev.overcraft.client.model.Skeleton;
import dev.overcraft.client.model.SkinnedModel;
import dev.overcraft.hero.Held;
import dev.overcraft.hero.Hero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Slept, knocked down and stunned creatures as they're drawn (#203; Held has when each part of it plays). A hero plays their own clips (the
 * crowd-control script's aliases 0x64 / 0x65 / 0x66, and 0x70 for a stun), a mob is laid over by its size, and the local player's own view drops
 * to the ground with them: the first-person clips' Camera bone, laid on the world's view.
 */
public final class HeldLook {
	private HeldLook() {
	}

	/** Seconds: into the fall, and back to what they do when the hold ends early or its clip is over (ours). */
	private static final float BLEND_IN = 0.1F, BLEND_OUT = 0.2F;

	private static final class State {
		Held held;
		double first, gone = -1;
	}

	private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

	/** {@code held} and how much of it shows (0-1). */
	public record Look(Held held, float weight, double now) {
	}

	/** How {@code entity} is held at {@code now} (game time in ticks, with the frame's fraction), or null. */
	public static @Nullable Look of(LivingEntity entity, double now) {
		Held held = Held.of(entity);
		State s = STATES.get(entity);
		if (held == null && s == null) {
			return null;
		}
		if (s == null || now < s.first - 40) {
			// (a clock behind the last one's: another world)
			if (held == null) {
				STATES.remove(entity);
				return null;
			}
			s = new State();
			s.first = now;
			STATES.put(entity, s);
		}
		if (held != null) {
			if (s.gone >= 0) {
				s.gone = -1;
				s.first = now;
			}
			s.held = held;
			return new Look(held, (float) Math.clamp((now - s.first) / 20 / BLEND_IN, 0, 1), now);
		}
		if (s.gone < 0) {
			s.gone = now;
		}
		float weight = 1 - (float) ((now - s.gone) / 20 / BLEND_OUT);
		if (weight <= 0 || entity.isPassenger()) {
			STATES.remove(entity);
			return null;
		}
		return new Look(s.held, weight, now);
	}

	/** Ours: how far a stunned mob reels back, degrees (the heroes have clips for it; those without reel as it does). */
	private static final float REEL = 14;

	/**
	 * A creature with no clips of its own, laid over: {aside, up, ahead (m, its own frame), turn about its x, turn about its z (radians)}, or null
	 * standing.
	 */
	public static float @Nullable [] laid(LivingEntity entity, float partialTicks) {
		double now = entity.level().getGameTime() + partialTicks;
		Look look = of(entity, now);
		if (look == null || entity instanceof net.minecraft.world.entity.monster.Shulker) {
			// (a shulker holds on to its block)
			return null;
		}
		if (look.held.kind() == Held.STUN) {
			float back = reel(look.held.through(now)) * look.weight;
			return back == 0 ? null : new float[] {0, 0, 0, -back * REEL * Mth.DEG_TO_RAD, 0};
		}
		float over = look.held.over(now) * look.weight;
		if (over <= 0) {
			return null;
		}
		Held.Way way = Held.way(entity);
		double[] at = Held.shift(way, entity.getBbWidth(), entity.getBbHeight(), over);
		float quarter = over * Mth.HALF_PI;
		return new float[] {(float) at[0], (float) at[1], (float) at[2], way == Held.Way.BACK ? -quarter : 0,
			way == Held.Way.SIDE ? quarter : way == Held.Way.OVER ? 2 * quarter : 0};
	}

	/** A stun's reel through its time: quick back, slow home (0-1). */
	public static float reel(float t) {
		return Mth.sin(Mth.sqrt(Math.clamp(t, 0, 1)) * Mth.PI);
	}

	// ---- heroes ----

	/** A clip and where in it. */
	public record Part(SkinnedModel.Clip clip, float time) {
	}

	/**
	 * The clip of what it's doing, stretched to that part's own length as 224E's are: the hero's own names first, then the ones all heroes share;
	 * Mercy's with her blaster out. Null when the model has none (Kiriko's and Lucio's first person; a stun's, for several).
	 */
	public static @Nullable Part part(SkinnedModel model, Look look, boolean blaster) {
		Held held = look.held;
		float t = held.through(look.now);
		// Kiriko's and Lucio's maps call the whole fall "knockdown"
		boolean fallIsKnockdown = model.clips.containsKey("knockdown_getup");
		SkinnedModel.Clip clip = switch (held.phase(look.now)) {
			case Held.FALLING -> fallIsKnockdown ? model.clips.get("knockdown")
				: first(model, blaster, "knockdown_start", "knockdown_start_sm0", "add_knockdown_start", "knockdown_shared_sm0");
			case Held.LYING -> fallIsKnockdown ? first(model, false, "knockdown_hold", "knockdown")
				: first(model, blaster, "knockdown", "knockdown_sm0", "add_knockdown", "knockdown_shared_2_sm0");
			case Held.RISING -> first(model, blaster, "knockdown_getup", "knockdown_end", "knockdown_end_sm0", "add_knockdown_end", "knockdown_shared_3_sm0");
			default -> first(model, blaster, "stun", "stun_sm0", "stunned");
		};
		if (clip == null) {
			return null;
		}
		if (held.phase(look.now) != Held.LYING) {
			return new Part(clip, t * clip.duration());
		}
		// lying: the hold's loop, or with none of its own (Kiriko) the fall's last frame
		return new Part(clip, clip.name().equals("knockdown") && fallIsKnockdown ? clip.duration() : clip.duration() > 0 ? t % clip.duration() : 0);
	}

	private static SkinnedModel.@Nullable Clip first(SkinnedModel model, boolean blaster, String... names) {
		for (String name : names) {
			SkinnedModel.Clip clip = blaster ? model.clips.get(name + "_blaster") : null;
			clip = clip != null ? clip : model.clips.get(name);
			if (clip != null) {
				return clip;
			}
		}
		return null;
	}

	/** Lays the hold's clip over a third-person pose. False when there's nothing to show. */
	public static boolean pose(SkinnedModel model, @Nullable Look look, Skeleton.Pose pose, boolean blaster) {
		if (look == null) {
			return false;
		}
		Part part = part(model, look, blaster);
		if (part != null) {
			Skeleton.Pose held = new Skeleton.Pose(model.nodeNames.length).rest(model);
			Skeleton.sample(part.clip, part.time, held);
			Skeleton.blend(pose, held, look.weight, null);
			return true;
		}
		int hips = look.held.kind() == Held.STUN ? model.node("Pelvis") : -1;
		if (hips >= 0) {
			// no stun clip in this hero's map (Ana, Cassidy, Kiriko and more): a reel from the hips, ours
			Quaternionf parent = model.parent[hips] < 0 ? new Quaternionf()
				: Skeleton.world(model, pose, model.parent[hips]).getUnnormalizedRotation(new Quaternionf()).normalize();
			Quaternionf back = new Quaternionf().rotateX(-reel(look.held.through(look.now)) * REEL * look.weight * Mth.DEG_TO_RAD);
			pose.r[hips].premul(new Quaternionf(parent).invert().mul(back).mul(parent)).normalize();
		}
		return hips >= 0;
	}

	/**
	 * The first-person arms' clip over their pose. Most are additive (add_knockdown...; Brigitte's, Juno's and Mercy's too, under plain names), D.Va's,
	 * Jetpack Cat's and Sojourn's, and every stun's, are whole poses: told apart by where the fall first puts the Camera bone (at its place, or at 0).
	 */
	public static void poseView(SkinnedModel model, @Nullable Look look, Skeleton.Pose pose, boolean blaster) {
		Part part = look == null ? null : part(model, look, blaster);
		if (part == null) {
			return;
		}
		if (additive(model, look.held, blaster)) {
			Skeleton.addAdditive(part.clip, part.time, pose, look.weight);
			return;
		}
		Skeleton.Pose held = new Skeleton.Pose(model.nodeNames.length).rest(model);
		Skeleton.sample(part.clip, part.time, held);
		Skeleton.blend(pose, held, look.weight, null);
	}

	/** How far down the first-person hands go with no clip to take them along (Kiriko's, Lucio's, Minecraft mode's), m: off the screen, as the clips' go (ours). */
	private static final float HANDS_DOWN = 0.9F, HANDS_REEL = 0.12F;

	/** {@link #HANDS_DOWN}, as much of it as they're down now. */
	public static float handsDown(AbstractClientPlayer player, float partialTicks) {
		Look look = of(player, player.level().getGameTime() + partialTicks);
		if (look == null) {
			return 0;
		}
		Hero hero = ClientHero.heroView() ? ClientHero.hero() : null;
		HeroModels.Loaded loaded = hero == null ? null : HeroModels.firstPerson(hero, player);
		if (loaded != null && part(loaded.model(), look, false) != null) {
			return 0;
		}
		float t = look.held.through(look.now);
		return look.weight * switch (look.held.phase(look.now)) {
			// out of view early in the fall and back late in the get-up, as Cassidy's and Ana's clips have them
			case Held.FALLING -> HANDS_DOWN * (float) Mth.smoothstep(Math.clamp(t / 0.3F, 0, 1));
			case Held.LYING -> HANDS_DOWN;
			case Held.RISING -> HANDS_DOWN * (1 - (float) Mth.smoothstep(Math.clamp((t - 0.55F) / 0.4F, 0, 1)));
			default -> HANDS_REEL * reel(t);
		};
	}

	/** The fall's first frame, standing. */
	private static final Look START = new Look(new Held(Held.KNOCKDOWN, 0, 2, 4, 6), 1, 0);

	private static boolean additive(SkinnedModel model, Held held, boolean blaster) {
		Part start = held.kind() == Held.STUN ? null : part(model, START, blaster);
		if (start == null) {
			return false;
		}
		SkinnedModel.Clip clip = start.clip;
		int camera = dev.overcraft.client.model.HeroAnimator.eyeNode(model);
		for (SkinnedModel.Channel ch : clip.channels()) {
			if (ch.node() == camera && ch.path() == 'T') {
				return new Vector3f(ch.value(0), ch.value(1), ch.value(2)).length() < 0.5F;
			}
		}
		return clip.name().startsWith("add_");
	}

	// ---- the local player's view ----

	/** Whether the local player's mouse turns nothing: a stunned, slept or knocked down hero can't aim (W Status effect: "unable to move, shoot, aim"). */
	public static boolean aimHeld(LocalPlayer player) {
		return Held.of(player) != null && !player.isDeadOrDying();
	}

	/** The view's drop and turn from the player's own eyes, in their own frame (x to their left, z ahead), or null. */
	private static boolean view(AbstractClientPlayer player, float partialTicks, Vector3f at, Quaternionf turn) {
		Look look = of(player, player.level().getGameTime() + partialTicks);
		if (look == null) {
			return false;
		}
		Hero hero = ClientHero.heroView() ? ClientHero.hero() : null;
		HeroModels.Loaded loaded = hero == null ? null : HeroModels.firstPerson(hero, player);
		Part part = loaded == null ? null : part(loaded.model(), look, false);
		int camera = part == null ? -1 : dev.overcraft.client.model.HeroAnimator.eyeNode(loaded.model());
		if (camera >= 0) {
			boolean additive = additive(loaded.model(), look.held, false);
			Transform now = camera(loaded.model(), part, additive, camera);
			// from where its eyes are standing: the fall's first frame (a stun's own)
			Part stand = look.held.kind() == Held.STUN ? new Part(part.clip, 0) : part(loaded.model(), START, false);
			Transform from = stand == null ? now : camera(loaded.model(), stand, additive, camera);
			at.set(now.at).sub(from.at);
			turn.set(now.turn).mul(from.turn.invert());
		} else {
			curve(look, at, turn);
		}
		at.mul(look.weight);
		turn.slerp(new Quaternionf(), 1 - look.weight);
		return true;
	}

	private record Transform(Vector3f at, Quaternionf turn) {
	}

	private static Transform camera(SkinnedModel model, Part part, boolean additive, int camera) {
		Skeleton.Pose pose = new Skeleton.Pose(model.nodeNames.length).rest(model);
		if (additive) {
			Skeleton.addAdditive(part.clip, part.time, pose, 1);
		} else {
			Skeleton.sample(part.clip, part.time, pose);
		}
		org.joml.Matrix4f m = Skeleton.world(model, pose, camera);
		return new Transform(m.getTranslation(new Vector3f()), m.getUnnormalizedRotation(new Quaternionf()).normalize());
	}

	/**
	 * Cassidy's Camera bone through his first-person fall and get-up (the curve most heroes share), for who has no clip of their own: Kiriko, Lucio,
	 * and anyone in Minecraft mode. {through the clip, up (m), ahead (m), pitch down, roll (degrees)}.
	 */
	private static final float[][] FALL = {{0, 0, 0, 0, 0}, {0.067F, 0.104F, 0.085F, 3.8F, -1.4F}, {0.133F, 0.197F, -0.008F, -0.4F, -3.3F}, {0.2F, 0.232F, -0.14F, -2.8F, -3.9F},
		{0.267F, 0.219F, -0.186F, -3.8F, -3}, {0.333F, 0.132F, -0.105F, -3.7F, -0.4F}, {0.4F, -0.095F, -0.015F, -2.4F, 1.2F}, {0.467F, -0.483F, 0, 10.7F, 2.8F},
		{0.533F, -0.84F, 0, 1.8F, -0.4F}, {0.6F, -0.84F, 0, 3.2F, 0.1F}, {0.667F, -0.84F, 0, 1.9F, 2.3F}, {0.733F, -0.84F, 0, 1.5F, 3.7F}, {1, -0.84F, 0, 1.5F, 3.8F}};
	private static final float[][] GET_UP = {{0, -0.84F, 0, 1.5F, 3.8F}, {0.133F, -0.84F, 0, -1.1F, 2.6F}, {0.2F, -0.84F, 0, -1.9F, -0.2F}, {0.267F, -0.827F, -0.041F, 2.9F, -2.6F},
		{0.333F, -0.798F, -0.068F, 8.4F, -2.7F}, {0.4F, -0.716F, -0.083F, 10.5F, -1}, {0.467F, -0.339F, -0.087F, 10.6F, 3.8F}, {0.533F, -0.021F, -0.062F, 6, 4.3F},
		{0.6F, 0.156F, -0.004F, -1.3F, 4.3F}, {0.667F, 0.162F, 0, -2.3F, 2.6F}, {0.733F, 0.036F, 0.003F, -1, -1.4F}, {0.8F, -0.051F, 0.025F, 0.8F, -1.3F}, {1, 0, 0, 0, 0}};
	/** ... and through his stun (a whole pose: its turn alone; it moves the eyes 3 cm). */
	private static final float[][] STUNNED = {{0, 0, 0, 0, 0}, {0.067F, 0, 0.026F, 4.8F, 0.3F}, {0.133F, 0, 0.004F, 4.1F, -0.2F}, {0.2F, 0, 0, -0.3F, -0.4F}, {0.267F, 0, 0, -4.5F, -0.5F},
		{0.4F, 0, 0, -6.4F, 0}, {0.533F, 0, 0, -5.5F, 0}, {0.667F, 0, 0, -2.6F, 0}, {0.8F, 0, 0, 0.4F, 0}, {1, 0, 0, 0, 0}};

	private static void curve(Look look, Vector3f at, Quaternionf turn) {
		int phase = look.held.phase(look.now);
		float[][] keys = phase == Held.RISING ? GET_UP : phase == Held.REELING ? STUNNED : FALL;
		float t = phase == Held.LYING ? 1 : look.held.through(look.now);
		int i = 0;
		while (i < keys.length - 2 && keys[i + 1][0] <= t) {
			i++;
		}
		float[] a = keys[i], b = keys[i + 1];
		float f = Math.clamp((t - a[0]) / (b[0] - a[0]), 0, 1);
		at.set(0, Mth.lerp(f, a[1], b[1]), Mth.lerp(f, a[2], b[2]));
		turn.identity().rotateZ(Mth.lerp(f, a[4], b[4]) * Mth.DEG_TO_RAD).rotateX(Mth.lerp(f, a[3], b[3]) * Mth.DEG_TO_RAD);
	}

	/** Where the local player's first-person view goes ({x, y, z}) and how it's turned from their look ({@code turn}, to go before it), or null for their own. */
	public static @Nullable Vec3 camera(LocalPlayer player, float partialTicks, Vec3 eye, Quaternionf turn) {
		Vector3f at = new Vector3f();
		if (!Minecraft.getInstance().options.getCameraType().isFirstPerson() || player.isDeadOrDying() || !view(player, partialTicks, at, turn)) {
			return null;
		}
		float yaw = -player.getViewYRot(partialTicks) * Mth.DEG_TO_RAD;
		at.rotateY(yaw);
		Quaternionf facing = new Quaternionf().rotateY(yaw);
		turn.set(new Quaternionf(facing).mul(turn).mul(facing.invert()));
		return DvaCallView.inOpenAir(player, eye, eye.add(at.x, at.y, at.z));
	}
}
