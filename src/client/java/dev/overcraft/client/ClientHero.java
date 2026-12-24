package dev.overcraft.client;

import dev.overcraft.hero.Perk;
import dev.overcraft.client.comms.CommsWheel;
import dev.overcraft.client.comms.EmoteCamera;
import dev.overcraft.net.PickPerkPayload;
import dev.overcraft.net.SelectHeroPayload;
import dev.overcraft.net.HeroModePayload;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import com.mojang.blaze3d.platform.InputConstants;
import dev.overcraft.Overcraft;
import dev.overcraft.client.controls.HeroControls;
import dev.overcraft.client.controls.HeroOptions;
import dev.overcraft.client.controls.HeroControls.Action;
import dev.overcraft.client.mixin.MinecraftInvoker;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.OwMovement;
import dev.overcraft.net.HeroInputPayload;
import dev.overcraft.net.HeroSyncPayload;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The client's side of the hero: the last state the server sent, and turning the hero's keys (HeroControls) into
 * hero input while hero mode is on. Hero mode has its own key set, Overwatch's: G switches between it and Minecraft's
 * (the hotbar used to: slot 1 was hero mode, until #26).
 */
public final class ClientHero {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Overcraft.id("heroes"));

	/** Minecraft mode's keys for getting into hero mode and picking a hero (hero mode has its own: HeroControls). */
	public static final KeyMapping HERO_MODE = key("hero_mode", InputConstants.KEY_G);
	public static final KeyMapping HERO_SELECT = key("hero_select", InputConstants.KEY_H);

	private static HeroSyncPayload sync = HeroSyncPayload.NONE;
	private static int lastHeld;
	/** Toggle Healing Ofuda: whether it's on, and whether the ofuda were refilling last tick. */
	private static boolean ofudaOn;
	private static boolean wasRefilling;
	/**
	 * Hero mode as switched here, until the server's synced flag (HeroManager.HERO_MODE) agrees: G acts at once, not a
	 * round trip later. Null: the server's flag.
	 */
	private static @Nullable Boolean heroModeLocal;
	/**
	 * When it was switched here (millis): the server's word wins half a second later. The server can refuse (HeroBody.makeRoom:
	 * no room for Sigma's box), and its flag then never changes to agree: the client stayed in hero mode with a 0.6 m box
	 * while the server had him in Minecraft mode (found playing the G-in-a-tunnel rule, 2026-11-02).
	 */
	private static long heroModeLocalAt;
	private static boolean openSelectOnJoin;
	/** The join's hero select was opened and no hero is picked yet. */
	private static boolean joinSelectShown;
	private static boolean interacting;

	private ClientHero() {
	}

	private static KeyMapping key(String name, int keyCode) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.overcraft." + name, InputConstants.Type.KEYBOARD, keyCode, CATEGORY));
	}

	public static void init() {
		// Minecraft-mode keys are registered by the static fields above; hero mode's come from their own file
		HeroControls.load();
		HeroOptions.load();
		dev.overcraft.client.sound.SoundVolumes.load();
	}

	/** The interact key is being handled: Minecraft's right-click may run (MinecraftMixin). */
	public static boolean interacting() {
		return interacting;
	}

	public static void onSync(HeroSyncPayload payload) {
		sync = payload;
	}

	public static HeroSyncPayload sync() {
		return sync;
	}

	public static @Nullable Hero hero() {
		return sync.heroId().isEmpty() ? null : Hero.byId(sync.heroId());
	}

	/**
	 * The screen in hero mode: a hero and hero mode on, alive or not (the HUD's choice; dying flipped it to Minecraft's
	 * hotbar and hearts behind the death screen).
	 */
	public static boolean heroView() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && hero() != null && heroModeOn() && !player.isSpectator();
	}

	/** The roll now and when it was last eased (eased over 0.25 s: the wall-ride node's blend 4.0, M). */
	private static float wallRollNow, wallRollAt = -1;

	/** Lúcio's first-person roll on the wall this frame, eased in and out (HeroAnimator.wallRoll, CameraMixin). */
	public static float wallRoll(net.minecraft.world.entity.@Nullable Entity entity, float partialTicks) {
		Minecraft mc = Minecraft.getInstance();
		if (entity != mc.player || mc.player == null) {
			return 0;
		}
		float now = (mc.player.level().getGameTime() + partialTicks) / 20f;
		float dt = wallRollAt < 0 ? 0 : Math.clamp(now - wallRollAt, 0, 0.25f);
		wallRollAt = now;
		float want = 0;
		int side = dev.overcraft.hero.OwMovement.wallRiding(mc.player);
		if (side != 0 && mc.options.getCameraType().isFirstPerson() && heroView()) {
			want = dev.overcraft.client.model.HeroAnimator.wallRollFor(side, mc.player.getViewYRot(partialTicks) - dev.overcraft.hero.OwMovement.wallRideYaw(mc.player),
				mc.player.getViewXRot(partialTicks));
		}
		wallRollNow += Math.clamp(want - wallRollNow, -dt * 80, dt * 80);
		if (DEV_ROLLS.size() < 2000 && dt > 0) {
			DEV_ROLLS.add(String.format(java.util.Locale.ROOT, "%.3f yaw %.1f want %.2f roll %.2f", now, mc.player.getViewYRot(partialTicks), want, wallRollNow));
		}
		return wallRollNow;
	}

	/** Dev only (DevBot "roll"): the last frames' roll. */
	private static final java.util.List<String> DEV_ROLLS = new java.util.ArrayList<>();

	public static float devRoll() {
		return wallRollNow;
	}

	public static java.util.List<String> devRollTrace() {
		java.util.List<String> out = new java.util.ArrayList<>(DEV_ROLLS);
		DEV_ROLLS.clear();
		return out;
	}

	/** Hero mode is switched on (G), whether or not the hero can act right now. */
	public static boolean heroModeOn() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return false;
		}
		boolean synced = player.getAttachedOrElse(HeroManager.HERO_MODE, true);
		if (heroModeLocal != null && (heroModeLocal == synced || net.minecraft.util.Util.getMillis() - heroModeLocalAt > 500)) {
			heroModeLocal = null;
		}
		return heroModeLocal != null ? heroModeLocal : synced;
	}

	/** A hero was just picked (the server puts the player in hero mode). */
	public static void pickedHero() {
		heroModeLocal = true;
		heroModeLocalAt = net.minecraft.util.Util.getMillis();
	}

	/**
	 * Hero mode's chat as Overwatch's (small, the HUD font, no panel): in hero view with nobody typing, including behind
	 * the death screen (there Minecraft's chat crossed the portrait, the sixth critique).
	 */
	public static boolean chatQuiet() {
		Screen screen = Minecraft.getInstance().gui.screen();
		return heroView() && (screen == null || screen instanceof DeathScreen);
	}

	/** Hero mode: a hero, hero mode on, alive and playing. */
	public static boolean controls() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && hero() != null && heroModeOn() && player.isAlive() && !player.isSpectator();
	}

	public static void onJoin() {
		if (ClientPotg.active() || ClientPotg.backFromShowing()) {
			// the replay engine logging this player into a replay or back (PotgReplay): not a join, nothing to pick
			return;
		}
		ClientSojourn.reset();
		ClientPharah.reset();
		ClientTracer.reset();
		ClientCassidy.reset();
		ClientJunkrat.reset();
		sync = HeroSyncPayload.NONE;
		lastHeld = 0;
		ofudaOn = false;
		heroModeLocal = null;
		// on a server without Overcraft the mod stays out of sight: no hero select, no messages (#32)
		if (!serverHasOvercraft()) {
			openSelectOnJoin = false;
			return;
		}
		Component outdated = dev.overcraft.client.assets.AssetPackVersion.warning();
		if (outdated != null && Minecraft.getInstance().player != null) {
			Minecraft.getInstance().player.sendSystemMessage(outdated.copy().withStyle(net.minecraft.ChatFormatting.RED));
		}
		HeroOptions.send();
		openSelectOnJoin = true;
	}

	/**
	 * The server has Overcraft (it takes our hero picks). A plain server never sends a hero, so the HUD, controls and
	 * models stay Minecraft's on their own; this keeps the rest quiet there too (#32).
	 */
	public static boolean serverHasOvercraft() {
		return Minecraft.getInstance().player != null && ClientPlayNetworking.canSend(SelectHeroPayload.TYPE);
	}

	/**
	 * Brigitte's barrier camera (0EE3 #857): 2 m back, 4 in Rally (v6054: v1261 2, v1262 4; H), a 0.3 s blend (H), the
	 * change chased over 0.4 s (StateChaseVar #869 / #870's m_5BEFF040: M a time, since #699 gives its 30 m/s rate in
	 * another field, m_9B0385B4). #857's 8.0 is the distance while v44373 (set by game message 1DC5, unknown: L), its 1.04
	 * the field of view in Stadium's third person (1.04 x the "Third Person Field of View" setting v67256), not a height.
	 * The rise is ours (0.5 m: her head and shoulders under the crosshair; at 1 m she sat on the screen's bottom edge under
	 * the ult ring); #857's 6.67 and 2.0 are unread.
	 */
	static final float BARRIER_CAMERA = 2, BARRIER_CAMERA_RALLY = 4, BARRIER_CAMERA_CHASE = 0.4f, BARRIER_CAMERA_BLEND = 0.3f,
		BARRIER_CAMERA_LIFT = 0.5f;

	static final float LIFELINE_VIEW_SEEKING = 3.5f, LIFELINE_VIEW_TOWING = 6.75f, LIFELINE_VIEW_RISE = 0.35f, LIFELINE_VIEW_RIGHT = 0.85f;

	public static void onDisconnect() {
		EmoteCamera.stop(Minecraft.getInstance());
		AbilityCamera.update(Minecraft.getInstance(), false);
		sync = HeroSyncPayload.NONE;
		heroModeLocal = null;
		openSelectOnJoin = false;
		joinSelectShown = false;
	}

	/** Start of each client tick, before Minecraft handles its own keys. */
	public static void tick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || ClientPotg.active()) {
			return;
		}
		// emoting, the view swings out round her and the mouse orbits it, as Overwatch's does; back when it ends
		boolean emoting = hero() != null && dev.overcraft.client.model.HeroAnimator.of(player).emoting();
		net.minecraft.world.entity.player.Input keys = player.input.keyPresses;
		if (emoting && (keys.forward() || keys.backward() || keys.left() || keys.right() || keys.jump() || keys.shift())) {
			// a movement key ends an emote, as in Overwatch, even where she can't move (only moving ended one: walking into
			// a wall she knelt on, the camera squeezed in front of her); the server ends it for everyone watching
			dev.overcraft.client.model.HeroAnimator.emote(player.getId(), "", (player.level().getGameTime()) / 20f);
			if (ClientPlayNetworking.canSend(dev.overcraft.net.EmotePayload.TYPE)) {
				ClientPlayNetworking.send(new dev.overcraft.net.EmotePayload(""));
			}
			emoting = false;
		}
		if (emoting) {
			EmoteCamera.start(mc, player);
		} else {
			EmoteCamera.stop(mc);
		}
		// Jetpack Cat with Lifeline on (towing or seeking), or in Catnapper from its aim to the end of the carry: from behind
		int mode = sync.mode();
		if (controls() && hero() == Hero.BRIGITTE) {
			// Brigitte with her barrier up: from behind, 2 m back (4 in Rally, chased over 0.4 s), blended over 0.3 s, and
			// not for the first 0.35 s of a Shield Bash (0EE3 #857: AbilityCamera, ClientBrigitte.barrierView)
			float scale = player.getScale();
			AbilityCamera.update(mc, ClientBrigitte.barrierView((mode & dev.overcraft.brigitte.Brigitte.MODE_BARRIER) != 0,
					(mode & dev.overcraft.brigitte.Brigitte.MODE_BROKEN) != 0),
				((mode & dev.overcraft.brigitte.Brigitte.MODE_RALLY) != 0 ? BARRIER_CAMERA_RALLY : BARRIER_CAMERA) * scale,
				(BARRIER_CAMERA_RALLY - BARRIER_CAMERA) * scale / BARRIER_CAMERA_CHASE, BARRIER_CAMERA_BLEND, BARRIER_CAMERA_LIFT * scale);
		} else {
			boolean cat = controls() && hero() == Hero.JETPACK_CAT;
			int ult = mode & 7;
			boolean carrying = ult == dev.overcraft.jetpackcat.JetpackCat.ULT_CARRY;
			if (cat && ((mode & dev.overcraft.jetpackcat.JetpackCat.MODE_LIFELINE) != 0 && ult == dev.overcraft.jetpackcat.JetpackCat.ULT_NONE || carrying)) {
				// Lifeline's own view (5A8F #911 STU_582E0D5F, the node Brigitte's barrier view is, H; #1148, #1146, #1147, #1150): 3.5 m back
				// seeking, 6.75 m with someone on the rope (v43716: Catnapper's carry sets it too), chased over 0.35 s and 0.45 s, blended
				// over 0.3 s. Its (0, 0.35, 0) as the rise and its (-0.85, 0, 0) as to her right are M: the fields are unnamed
				boolean towing = (mode & dev.overcraft.jetpackcat.JetpackCat.MODE_TOWING) != 0 || carrying;
				AbilityCamera.update(mc, true, towing ? LIFELINE_VIEW_TOWING : LIFELINE_VIEW_SEEKING,
					(LIFELINE_VIEW_TOWING - LIFELINE_VIEW_SEEKING) / (towing ? 0.45f : 0.35f), 0.3f, LIFELINE_VIEW_RISE, LIFELINE_VIEW_RIGHT);
			} else if (controls() && hero() == Hero.JUNKRAT) {
				// RIP-Tire: from behind the tire while it runs (CameraMixin places it; this keeps the view out of first person)
				AbilityCamera.update(mc, ClientJunkrat.tire() != null);
			} else {
				AbilityCamera.update(mc, cat && ult != dev.overcraft.jetpackcat.JetpackCat.ULT_NONE);
			}
		}
		// hero chat is split into lines in its own face and width (ChatComponentMixin): split the history again on a switch
		boolean view = heroView();
		if (view != chatHeroView) {
			chatHeroView = view;
			mc.gui.hud.getChat().rescaleChat();
		}
		if (openSelectOnJoin && mc.gui.screen() == null && mc.level != null) {
			openSelectOnJoin = false;
			joinSelectShown = true;
			mc.gui.setScreen(new HeroSelectScreen(true));
		}
		if (hero() != null) {
			joinSelectShown = false;
		} else if (joinSelectShown && mc.gui.screen() instanceof DeathScreen) {
			// joined dead (the world left on the death screen): the death screen took the join's hero select away before
			// a pick, and after the respawn there was no hero and no select (found playing): it opens again then
			joinSelectShown = false;
			openSelectOnJoin = true;
		} else if (joinSelectShown && mc.gui.screen() == null && player.isAlive()) {
			// closed alive with no pick: playing as themselves
			joinSelectShown = false;
		}

		if (!serverHasOvercraft()) {
			// a server without Overcraft: G and H do nothing (no "pick a hero", no select screen: #32)
			drain(HERO_MODE);
			drain(HERO_SELECT);
			return;
		}
		// each mode's own keys switch modes and open the hero select (the other mode's are silenced or drained)
		boolean heroMode = controls();
		if (heroMode) {
			// Minecraft mode's G and H are silenced in hero mode; asking drops their clicks (else they'd fire later)
			drain(HERO_MODE);
			drain(HERO_SELECT);
		}
		KeyMapping select = heroMode ? HeroControls.get(Action.HERO_SELECT) : HERO_SELECT;
		KeyMapping toggle = heroMode ? HeroControls.get(Action.MINECRAFT_MODE) : HERO_MODE;
		while (select.consumeClick()) {
			if (hero() == null || sync.canChangeHero()) {
				mc.gui.setScreen(new HeroSelectScreen(false));
			} else {
				player.sendOverlayMessage(Component.translatable("overcraft.change_hero.too_far"));
			}
		}
		boolean toggled = false;
		while (toggle.consumeClick()) {
			toggled = true;
		}
		if (toggled) {
			toggleHeroMode(player);
		}

		boolean controls = controls() && mc.gui.screen() == null;
		tickBoost(controls && !toggled);
		if (!controls || toggled) {
			// Minecraft mode (or just switched): the hero keys' clicks must not fire later
			HeroControls.drainAll();
			ofudaOn = false;
			perkMenu = false;
			CommsWheel.cancel();
			dev.overcraft.client.comms.SprayWheel.cancel();
			if (lastHeld != 0) {
				lastHeld = 0;
				ClientPlayNetworking.send(new HeroInputPayload(0, 0));
			}
			return;
		}

		// the perk menu (#36): Left Alt held while a perk waits; the left or right mouse button picks the left or right
		// perk (Overwatch's, whatever the fire buttons are bound to), and fires nothing meanwhile
		// the spray key: a tap sprays, held opens its wheel (#41); the hero's keys stay live meanwhile
		dev.overcraft.client.comms.SprayWheel.tick(mc);
		if (perkMenu(mc) | CommsWheel.tick(mc)) {
			HeroControls.drainAll();
			ofudaOn = false;
			if (lastHeld != 0) {
				lastHeld = 0;
				ClientPlayNetworking.send(new HeroInputPayload(0, 0));
			}
			return;
		}

		// the fire buttons: held, or tapped since last tick. Overwatch's primary fire throws Kiriko's ofuda, its
		// secondary her kunai; the server's weapon slots are the other way round (primary = kunai).
		boolean ofudaPressed = drain(HeroControls.get(Action.PRIMARY_FIRE));
		boolean kunaiPressed = drain(HeroControls.get(Action.SECONDARY_FIRE));
		boolean kunai = kunaiPressed | HeroControls.get(Action.SECONDARY_FIRE).isDown();
		boolean ofuda;
		if (HeroOptions.get().toggleOfuda && hero() == Hero.KIRIKO) {
			// Overwatch's default: a press starts Healing Ofuda, the next stops it; it also stops when the clip runs out
			// (its refill starts) or the kunai are thrown
			boolean refilling = sync.secondaryReload() >= 0;
			if (ofudaPressed) {
				ofudaOn = !ofudaOn;
			}
			if (refilling && !wasRefilling || kunai) {
				ofudaOn = false;
			}
			wasRefilling = refilling;
			ofuda = ofudaOn;
		} else {
			ofuda = ofudaPressed | HeroControls.get(Action.PRIMARY_FIRE).isDown();
		}
		// for Lúcio the same buttons: the left fires the Sonic Amplifier, the right Soundwave (lucio-plan.md)
		int held = (kunai ? HeroInputPayload.HELD_PRIMARY : 0) | (ofuda ? HeroInputPayload.HELD_SECONDARY : 0)
			| (OwMovement.wallRiding(player) != 0 ? HeroInputPayload.HELD_WALL_RIDE : 0)
			| (OwMovement.isClimbing(player) ? HeroInputPayload.HELD_WALL_CLIMB : 0) | ClientPharah.held(player);

		int pressed = 0;
		pressed |= drain(HeroControls.get(Action.ABILITY_1)) ? HeroInputPayload.PRESS_ABILITY_1 : 0;
		pressed |= drain(HeroControls.get(Action.ABILITY_2)) ? HeroInputPayload.PRESS_ABILITY_2 : 0;
		pressed |= drain(HeroControls.get(Action.ULTIMATE)) ? HeroInputPayload.PRESS_ULTIMATE : 0;
		pressed |= drain(HeroControls.get(Action.RELOAD)) ? HeroInputPayload.PRESS_RELOAD : 0;
		pressed |= drain(HeroControls.get(Action.QUICK_MELEE)) ? HeroInputPayload.PRESS_MELEE : 0;
		int abilities = HeroInputPayload.PRESS_ABILITY_1 | HeroInputPayload.PRESS_ABILITY_2 | HeroInputPayload.PRESS_ULTIMATE;
		if ((pressed & abilities) != 0 && dev.overcraft.hero.HeroHunger.locked(player)) {
			// too hungry: the message says why, and nothing is moved ahead of the server's refusal
			pressed &= ~abilities;
			HeroHud.tooHungry();
		}
		// Tracer's Blink: Shift or the right button, moved here at once (ClientTracer)
		pressed = ClientTracer.input(player, pressed, ofudaPressed);

		dev.overcraft.client.comms.Pings.tick(mc);

		// chat on Overwatch's key (Enter): T is the communication wheel's in hero mode
		if (drain(HeroControls.get(Action.CHAT))) {
			mc.gui.openChatScreen(net.minecraft.client.gui.components.ChatComponent.ChatMethod.MESSAGE);
			return;
		}

		// interact: a Jetpack Cat's Lifeline offered (its prompt), else Minecraft's right-click (doors, buttons, chests,
		// villagers), which the fire buttons don't do
		int offer = dev.overcraft.client.effect.JetpackCatFx.lifelineOffer(player);
		if (offer >= 0 && drain(HeroControls.get(Action.INTERACT))) {
			ClientPlayNetworking.send(new dev.overcraft.net.LifelineGrabPayload(offer));
		} else if (ownTurretOut(player) && drain(HeroControls.get(Action.INTERACT))) {
			// Torbjorn's turret out: Interact recalls it (#146)
			interactPressed = true;
		} else if (drain(HeroControls.get(Action.INTERACT))) {
			interacting = true;
			try {
				((MinecraftInvoker) mc).overcraft$startUseItem();
			} finally {
				interacting = false;
			}
		}

		int extra = (interactPressed ? dev.overcraft.net.HeroInputPayload.EXTRA_INTERACT : 0) | ClientMercy.input(player) | ClientLifeweaver.input(player) | ClientBrigitte.input(player) | ClientJuno.input(player) | ClientSojourn.input(player)
			| ClientSigma.input(player) | ClientCassidy.extra(player, pressed);
		interactPressed = false;
		int wall = OwMovement.wallCode(player);
		ClientShown.beforePress(pressed);
		if (held != lastHeld || pressed != 0 || extra != 0 || wall != lastWall) {
			lastHeld = held;
			lastWall = wall;
			dev.overcraft.hero.PressTrace.mark("sent");
			dev.overcraft.client.dev.DevLag.out(new HeroInputPayload(held, pressed, extra, wall));
		}
		ClientShown.tick(player, held);
		ClientShots.tick(held, pressed, extra);
	}

	private static int lastWall;

	/** Kiriko's left button is a switch, not held (its option): only the tick can read it. */
	static boolean fireToggles(boolean left) {
		return left && HeroOptions.get().toggleOfuda && hero() == Hero.KIRIKO;
	}

	static int held() {
		return lastHeld;
	}

	static boolean isHeld(int bit) {
		return (lastHeld & bit) != 0;
	}

	/** A fire button went down: the server hears it now (ClientShown). */
	static void holdNow(int bit) {
		lastHeld |= bit;
		dev.overcraft.client.dev.DevLag.out(new HeroInputPayload(lastHeld, 0, 0, lastWall));
	}

	/** A press that can't wait for the next tick (Sojourn's Charged Shot: ClientSojourn): sent now, with the right button held. */
	public static void pressNow(int pressed, float yaw, float pitch, float partial) {
		lastHeld |= HeroInputPayload.HELD_SECONDARY;
		dev.overcraft.hero.PressTrace.mark("sent");
		dev.overcraft.client.dev.DevLag.out(new HeroInputPayload(lastHeld, pressed, 0, lastWall, yaw, pitch, partial));
	}

	private static boolean chatHeroView;

	/** The perk menu is up (HeroHud draws it). */
	private static boolean perkMenu;
	private static boolean perkLeftWas;
	private static boolean perkRightWas;
	/** A pick was sent: no other until the server's answer (game time), so a double click picks once. */
	/** When the last perk pick was sent (wall clock, ms: a world's game time stayed behind across worlds and locked picks). */
	private static long perkPickedAt = -1000;
	/** The mouse button that picked a perk is still down. */
	private static boolean perkClickHeld;

	/** Interact was pressed for the kit this tick (Torbjorn's recall). */
	private static boolean interactPressed;

	/**
	 * Torbjorn with his turret out (his sync's MODE_TURRET_OUT; the turret's owner isn't synced to clients): Interact recalls it
	 * (#146).
	 */
	private static boolean ownTurretOut(net.minecraft.client.player.LocalPlayer player) {
		return hero() == dev.overcraft.hero.Hero.TORBJORN && sync != null
			&& (sync.mode() & dev.overcraft.torbjorn.Torbjorn.MODE_TURRET_OUT) != 0;
	}

	public static boolean perkMenuOpen() {
		return perkMenu;
	}

	/** Runs the perk menu this tick; true while it's up. */
	private static boolean perkMenu(Minecraft mc) {
		int tier = sync.perkReady();
		boolean open = tier > 0 && HeroControls.get(Action.PERK_MENU).isDown() && hero() != null;
		// the physical buttons, or a hero key bound to them being held (what the dev harness presses)
		boolean left = HeroControls.leftPressed || HeroControls.mouseButtonHeld(InputConstants.MOUSE_BUTTON_LEFT);
		boolean right = HeroControls.rightPressed || HeroControls.mouseButtonHeld(InputConstants.MOUSE_BUTTON_RIGHT);
		if (open && perkMenu && mc.level != null && net.minecraft.util.Util.getMillis() - perkPickedAt > 500) {
			// a press, not a button already held when the menu came up; or a click that came and went between two ticks (a
			// quick click picked nothing: found playing 2026-11-17, a 20 ms click with the menu up)
			boolean leftClick = HeroControls.mouseButtonClicked(InputConstants.MOUSE_BUTTON_LEFT);
			boolean rightClick = HeroControls.mouseButtonClicked(InputConstants.MOUSE_BUTTON_RIGHT);
			int side = left && !perkLeftWas || leftClick ? 0 : right && !perkRightWas || rightClick ? 1 : -1;
			java.util.List<Perk> choices = Perk.of(hero(), tier == 1 ? Perk.Tier.MINOR : Perk.Tier.MAJOR);
			if (side >= 0 && side < choices.size()) {
				ClientPlayNetworking.send(new PickPerkPayload(choices.get(side).ordinal()));
				perkPickedAt = net.minecraft.util.Util.getMillis();
				perkClickHeld = true;
			}
		}
		perkLeftWas = left;
		perkRightWas = right;
		perkMenu = open;
		// the click that picked fires nothing, even once the menu has closed under it (it threw a kunai: found playing)
		if (perkClickHeld && !left && !right) {
			perkClickHeld = false;
		}
		return open || perkClickHeld;
	}

	/** Jetpack Cat: ticks into Frenetic Flight as held here (-1 not boosting), counted at once, not a round trip later. */
	private static int boostTicks = -1;

	public static int boostTicks() {
		return boostTicks;
	}

	/**
	 * Frenetic Flight is held (Overwatch's secondary fire: the right button here) with energy left, and Catnapper isn't
	 * diving her; the server's energy is the say on when it runs out.
	 */
	private static void tickBoost(boolean controls) {
		// not while the right button picks a perk or an emote (picking a perk burned energy: found playing)
		boolean on = controls && hero() == Hero.JETPACK_CAT && HeroControls.get(Action.PRIMARY_FIRE).isDown()
			&& sync.secondaryAmmo() > 0 && !dev.overcraft.hero.HeroHunger.locked(Minecraft.getInstance().player) && !catnapperDriven() && !perkMenu && !perkClickHeld && !CommsWheel.open();
		boostTicks = on ? boostTicks + 1 : -1;
	}

	/** Catnapper's windup and dive move her (the server sets her velocity). */
	public static boolean catnapperDriven() {
		int phase = sync.mode() & 7;
		return phase == dev.overcraft.jetpackcat.JetpackCat.ULT_WINDUP || phase == dev.overcraft.jetpackcat.JetpackCat.ULT_DIVE;
	}

	/** End of each client tick: heroes don't sprint. */
	/** Sound Barrier on this client: when its cast began (game ticks, -1 none), and whether he has landed since. */
	private static long barrierStart = -1;
	private static boolean barrierLanded;

	/** His slam: from Sound Barrier's cast end until he lands, his gravity is 240% (LucioStats.BARRIER_GRAVITY). */
	public static boolean barrierSlam(Minecraft mc) {
		return barrierStart >= 0 && !barrierLanded && mc.level != null
			&& mc.level.getGameTime() - barrierStart >= Math.round(dev.overcraft.lucio.LucioStats.BARRIER_CAST * 20);
	}

	public static void endTick(Minecraft mc) {
		if (ClientPotg.active()) {
			return; // a Play of the Game shows: the hero does nothing
		}
		if (hero() == Hero.LUCIO && sync.ultActive() && mc.level != null && mc.player != null) {
			if (barrierStart < 0) {
				barrierStart = mc.level.getGameTime();
				barrierLanded = false;
			} else if (mc.player.onGround() && mc.level.getGameTime() - barrierStart > 2) {
				barrierLanded = true;
			}
		} else {
			barrierStart = -1;
		}
		if (mc.player != null && controls() && mc.player.isSprinting()) {
			mc.player.setSprinting(false);
		}
		// no Creative flight in hero mode: tapping jump twice (letting go and climbing on) switched it on mid-climb, and
		// our movement under Minecraft's flight damping left her hovering (#25). Minecraft mode keeps it
		if (mc.player != null && controls() && mc.player.getAbilities().flying && !mc.player.isSpectator()) {
			mc.player.getAbilities().flying = false;
			mc.player.onUpdateAbilities();
		}
	}

	/**
	 * One of the hero's own sounds, in their head: no position, no falloff, as Overwatch plays a hero's own sounds
	 * (OwnSoundPayload, #17). Nothing if no pack has the sound.
	 */
	public static void playOwn(Identifier sound, float volume, float pitch, long seed) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getSoundManager().getSoundEvent(sound) != null) {
			mc.getSoundManager().play(new SimpleSoundInstance(sound, SoundSource.PLAYERS, volume, pitch, RandomSource.create(seed), false,
				0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
		}
	}

	private static void toggleHeroMode(LocalPlayer player) {
		if (hero() == null) {
			player.sendOverlayMessage(Component.translatable("overcraft.hero_mode.no_hero", HERO_SELECT.getTranslatedKeyMessage()));
			return;
		}
		setHeroMode(!heroModeOn());
	}

	/** Hero mode on or off: here at once, and on the server. */
	public static void setHeroMode(boolean on) {
		if (!on) {
			ClientLifeweaver.endDash();
		}
		heroModeLocal = on;
		heroModeLocalAt = net.minecraft.util.Util.getMillis();
		if (ClientPlayNetworking.canSend(HeroModePayload.TYPE)) {
			ClientPlayNetworking.send(new HeroModePayload(on));
		}
	}

	/** The hero keys that were down at the last tick (drain's edge). */
	private static final java.util.Set<KeyMapping> WAS_DOWN = new java.util.HashSet<>();

	/**
	 * Whether {@code key} was pressed since the last tick: a click while it wasn't already down. Minecraft counts every key event
	 * but the release as a click (KeyboardHandler.keyPress: action != 0 -> KeyMapping.click), so a key held past Windows' repeat
	 * delay clicked ~30 times a second: held Shift ended D.Va's Boosters 0.57 s in (#148, reproduced with real auto-repeat). A tap
	 * between two ticks still counts (it clicked, and it wasn't down before).
	 */
	private static boolean drain(KeyMapping key) {
		boolean any = false;
		while (key.consumeClick()) {
			any = true;
		}
		boolean held = !WAS_DOWN.add(key);
		if (!key.isDown()) {
			WAS_DOWN.remove(key);
		}
		return any && !held;
	}
}
