package dev.overcraft.client;

import dev.overcraft.client.controls.HeroControls;
import dev.overcraft.client.controls.HeroControls.Action;
import dev.overcraft.client.dev.DevLag;
import dev.overcraft.hero.Hero;
import dev.overcraft.net.HeroInputPayload;
import dev.overcraft.net.HeroViewPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Tells the server what this player's screen was showing (#194, HeroViewPayload; the server's side: dev.overcraft.hero.Shown): as a
 * key goes down, and each tick while a fire button is held or an ability may still be hitting something. And sends the press itself
 * as the button goes down, not at the next tick: up to 50 ms, 25 on average, off every shot.
 */
public final class ClientShown {
	/** Ours: creatures further than this aren't told about (the longest shots are 100 m and more, but Minecraft tracks players to 48 blocks or so). */
	private static final double REACH = 128;
	/** Ours: how long after a press the server still needs to know: a cast, a swing, a burst, and what it fired reaching someone (3 s: 54 m for an Ofuda). */
	private static final int AFTER_PRESS_TICKS = 60;

	private static HeroViewPayload clickView;
	private static long until;

	private ClientShown() {
	}

	/** A key went down, at that moment (KeyMappingMixin). */
	public static void clicked(com.mojang.blaze3d.platform.InputConstants.Key key) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		Hero hero = ClientHero.hero();
		if (hero == null || player == null || mc.level == null || !ClientHero.controls() || mc.gui.screen() != null || ClientHero.perkMenuOpen()
			|| dev.overcraft.client.comms.CommsWheel.holding() || Boolean.TRUE.equals(player.getAttached(dev.overcraft.hero.HeroManager.ASLEEP))) {
			return;
		}
		boolean left = is(Action.PRIMARY_FIRE, key), right = is(Action.SECONDARY_FIRE, key);
		if (!left && !right && !is(Action.ABILITY_1, key) && !is(Action.ABILITY_2, key) && !is(Action.ULTIMATE, key) && !is(Action.QUICK_MELEE, key)) {
			return;
		}
		// the mouse's movement this frame first, as Sojourn's Charged Shot does (ClientSojourn.clicked): a flick and a click in one poll
		mc.mouseHandler.handleAccumulatedMovement();
		HeroViewPayload view = view(mc, player, true);
		if (left || right) {
			int bit = right ? HeroInputPayload.HELD_PRIMARY : HeroInputPayload.HELD_SECONDARY;
			// (a key's repeat while it's held is a click too: KeyboardHandler.keyPress)
			if (!ClientHero.fireToggles(left) && !ClientHero.isHeld(bit)) {
				DevLag.out(view);
				ClientHero.holdNow(bit);
				ClientShots.pressed(ClientHero.held());
			}
		} else {
			clickView = view;
		}
		until = mc.level.getGameTime() + AFTER_PRESS_TICKS;
	}

	/** Before this tick's presses go: what was on screen as the ability's key went down. */
	static void beforePress(int pressed) {
		if (clickView != null && pressed != 0) {
			DevLag.out(clickView);
		}
		clickView = null;
	}

	/** The first creature the last frame drew on the line {@code from -> to}, by its box (an ally lets a shot through), or {@code to}. */
	static Vec3 firstHit(Minecraft mc, LocalPlayer player, Vec3 from, Vec3 to) {
		Vec3 best = to;
		for (Drawn d : frameLevel == mc.level ? FRAME : List.<Drawn>of()) {
			if (!d.entity.isAlive() || dev.overcraft.hero.Allies.wasAlly(player, d.entity) || d.entity == player.getVehicle()) {
				continue;
			}
			var box = d.entity.getBoundingBox().move(d.at.subtract(d.entity.position()));
			Vec3 hit = box.clip(from, best).orElse(null);
			if (hit != null) {
				best = hit;
			}
		}
		return best;
	}

	/** Each tick of the hero's controls. */
	static void tick(LocalPlayer player, int held) {
		Minecraft mc = Minecraft.getInstance();
		if ((held & (HeroInputPayload.HELD_PRIMARY | HeroInputPayload.HELD_SECONDARY)) != 0) {
			until = player.level().getGameTime() + AFTER_PRESS_TICKS;
		}
		if (player.level().getGameTime() < until) {
			DevLag.out(view(mc, player, false));
		}
	}

	private static boolean is(Action action, com.mojang.blaze3d.platform.InputConstants.Key key) {
		return net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(HeroControls.get(action)).equals(key);
	}

	private record Seen(int id, Vec3 rel, double off) {
	}

	/** What the last frame drew: where each creature was, and the eye. */
	private static final List<Drawn> FRAME = new ArrayList<>();
	private static Vec3 frameEye = Vec3.ZERO;
	private static Object frameLevel;

	private record Drawn(LivingEntity entity, Vec3 at) {
	}

	/**
	 * Each frame, as it's drawn: a person aims by the frame they last saw. Worked out when the view was sent instead, in the middle of a
	 * tick, the places were already the next frame's while the aim was still the last one's: 9 cm off for a runner at 60 frames a second
	 * (2026-12-11), enough to miss past the edge of a body.
	 */
	public static void drawn(Minecraft mc) {
		FRAME.clear();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || ClientHero.hero() == null || !ClientHero.controls()) {
			frameLevel = null;
			return;
		}
		frameLevel = mc.level;
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		frameEye = player.getEyePosition(partial);
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e != player && e instanceof LivingEntity living && living.isAlive() && e.distanceToSqr(player) < REACH * REACH) {
				FRAME.add(new Drawn(living, e.getPosition(partial)));
			}
		}
	}

	private static HeroViewPayload view(Minecraft mc, LocalPlayer player, boolean click) {
		Vec3 look = player.getViewVector(1);
		List<Seen> seen = new ArrayList<>();
		for (Drawn d : frameLevel == mc.level ? FRAME : List.<Drawn>of()) {
			if (!d.entity.isAlive()) {
				continue;
			}
			Vec3 rel = d.at.subtract(frameEye);
			// how far its middle is from the aim, in metres across; behind, as far as it is (an area or a melee takes the near ones)
			Vec3 middle = rel.add(0, d.entity.getBbHeight() / 2, 0);
			double ahead = middle.dot(look);
			seen.add(new Seen(d.entity.getId(), rel, ahead <= 0 ? rel.length() : middle.subtract(look.scale(ahead)).length()));
		}
		seen.sort(Comparator.comparingDouble(Seen::off));
		int n = Math.min(HeroViewPayload.MOST, seen.size());
		int[] ids = new int[n];
		float[] rel = new float[n * 3];
		for (int i = 0; i < n; i++) {
			Seen s = seen.get(i);
			ids[i] = s.id;
			rel[i * 3] = (float) s.rel.x;
			rel[i * 3 + 1] = (float) s.rel.y;
			rel[i * 3 + 2] = (float) s.rel.z;
		}
		return new HeroViewPayload(click, player.getYRot(), player.getXRot(), frameEye, ids, rel);
	}
}
