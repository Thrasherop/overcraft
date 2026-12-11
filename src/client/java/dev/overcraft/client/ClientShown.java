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
	/** Ours: how long after a press the server still needs to know (a cast, a swing, a burst): the longest casts are about a second. */
	private static final int AFTER_PRESS_TICKS = 25;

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

	/** Each tick of the hero's controls. */
	static void tick(LocalPlayer player, int held) {
		Minecraft mc = Minecraft.getInstance();
		if ((held & (HeroInputPayload.HELD_PRIMARY | HeroInputPayload.HELD_SECONDARY)) != 0 || player.level().getGameTime() < until) {
			DevLag.out(view(mc, player, false));
		}
	}

	private static boolean is(Action action, com.mojang.blaze3d.platform.InputConstants.Key key) {
		return net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(HeroControls.get(action)).equals(key);
	}

	private record Seen(int id, Vec3 rel, double off) {
	}

	private static HeroViewPayload view(Minecraft mc, LocalPlayer player, boolean click) {
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		Vec3 eye = player.getEyePosition(partial), look = player.getViewVector(1);
		List<Seen> seen = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == player || !(e instanceof LivingEntity living) || !living.isAlive()) {
				continue;
			}
			Vec3 rel = e.getPosition(partial).subtract(eye);
			double far = rel.length();
			if (far > REACH) {
				continue;
			}
			// how far its middle is from the aim, in metres across; behind, as far as it is (an area or a melee takes the near ones)
			Vec3 middle = rel.add(0, e.getBbHeight() / 2, 0);
			double ahead = middle.dot(look);
			seen.add(new Seen(e.getId(), rel, ahead <= 0 ? far : middle.subtract(look.scale(ahead)).length()));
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
		return new HeroViewPayload(click, player.getYRot(), player.getXRot(), ids, rel);
	}
}
