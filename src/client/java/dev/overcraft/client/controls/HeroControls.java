package dev.overcraft.client.controls;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.overcraft.Overcraft;
import dev.overcraft.client.ClientHero;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Hero mode's own controls: Overwatch's key set, separate from Minecraft's (owner, 2026-10-26: "Hitting G toggles
 * between all keybinds"). In hero mode these keys work and Minecraft's gameplay keys (moving, attacking, using,
 * inventory, dropping, sneaking...) don't; in Minecraft mode it's the other way round. Minecraft's other keys (camera, chat,
 * screenshot, player list...) and other mods' work in both, each with a key of its own per mode ({@link #shared}).
 *
 * <p>The mappings aren't in Minecraft's Controls screen: they're set on the Overwatch options screen (Esc in hero mode)
 * and saved in config/overcraft-hero-controls.json. Defaults are Overwatch's, except the fire buttons: the owner chose
 * kunai on the left button and ofuda on the right (2026-10-25), the other way round from Overwatch's default.
 */
public final class HeroControls {
	private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Overcraft.id("hero_controls"));
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("overcraft-hero-controls.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** MINECRAFT: Minecraft's own keys as they are in hero mode ({@link #shared}). */
	public enum Section { MOVEMENT, COMBAT, INTERFACE, MINECRAFT }

	public enum Action {
		MOVE_FORWARD(Section.MOVEMENT, keyboard(InputConstants.KEY_W)),
		MOVE_BACK(Section.MOVEMENT, keyboard(InputConstants.KEY_S)),
		MOVE_LEFT(Section.MOVEMENT, keyboard(InputConstants.KEY_A)),
		MOVE_RIGHT(Section.MOVEMENT, keyboard(InputConstants.KEY_D)),
		JUMP(Section.MOVEMENT, keyboard(InputConstants.KEY_SPACE)),
		CROUCH(Section.MOVEMENT, keyboard(InputConstants.KEY_LCONTROL)),
		/** Overwatch's primary fire (Kiriko: Healing Ofuda), on the right button by the owner's choice. */
		PRIMARY_FIRE(Section.COMBAT, mouse(InputConstants.MOUSE_BUTTON_RIGHT)),
		/** Overwatch's secondary fire (Kiriko: Kunai), on the left button. */
		SECONDARY_FIRE(Section.COMBAT, mouse(InputConstants.MOUSE_BUTTON_LEFT)),
		ABILITY_1(Section.COMBAT, keyboard(InputConstants.KEY_LSHIFT)),
		ABILITY_2(Section.COMBAT, keyboard(InputConstants.KEY_E)),
		ULTIMATE(Section.COMBAT, keyboard(InputConstants.KEY_Q)),
		RELOAD(Section.COMBAT, keyboard(InputConstants.KEY_R)),
		QUICK_MELEE(Section.COMBAT, keyboard(InputConstants.KEY_V)),
		/** Overwatch's weapon keys (Mercy: the Caduceus Staff, the Caduceus Blaster; the scroll wheel swaps too). */
		WEAPON_1(Section.COMBAT, keyboard(InputConstants.KEY_1)),
		WEAPON_2(Section.COMBAT, keyboard(InputConstants.KEY_2)),
		/** Overwatch's interact key: here doors, buttons, chests and villagers, which the fire buttons no longer do. */
		INTERACT(Section.INTERFACE, keyboard(InputConstants.KEY_F)),
		/** Hold to choose a perk once one is ready, left or right click picking (Overwatch's: Left Alt, #36). */
		PERK_MENU(Section.INTERFACE, keyboard(InputConstants.KEY_LALT)),
		/** Hold for the communication wheel, tap for "Good job" (the owner: T, as Overwatch's; dev.overcraft.comms). */
		COMMS(Section.INTERFACE, keyboard(InputConstants.KEY_T)),
		/** Put down a spray on the block in front (#41; Y, the owner's ask as the issue's title). */
		SPRAY(Section.INTERFACE, keyboard(InputConstants.KEY_Y)),
		/** Ping what the crosshair is on; twice quickly, a warning (Overwatch's PC default: the middle button, #40). */
		PING(Section.INTERFACE, mouse(InputConstants.MOUSE_BUTTON_MIDDLE)),
		/** Overwatch's chat key: Enter, since T is the wheel's in hero mode. */
		CHAT(Section.INTERFACE, keyboard(InputConstants.KEY_RETURN)),
		HERO_SELECT(Section.INTERFACE, keyboard(InputConstants.KEY_H)),
		MINECRAFT_MODE(Section.INTERFACE, keyboard(InputConstants.KEY_G));

		public final Section section;
		public final InputConstants.Key defaultKey;
		public final KeyMapping mapping;

		Action(Section section, InputConstants.Key defaultKey) {
			this.section = section;
			this.defaultKey = defaultKey;
			this.mapping = new KeyMapping("key.overcraft.hero." + id(), defaultKey.getType(), defaultKey.getValue(), CATEGORY);
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		public InputConstants.Key key() {
			return KeyMappingHelper.getBoundKeyOf(mapping);
		}
	}

	/**
	 * Minecraft's and other mods' keys that work in both modes, with the key each has in hero mode (owner, 2026-12-10: "have a seperate set of
	 * keybinds (like F5) between hero and normal", #197). Minecraft's own setting is never touched, so its Controls screen is Minecraft mode's
	 * set, and taking the mod out changes nothing: KeyMappingMixin answers with these in hero mode. By name ("key.togglePerspective"), since
	 * another mod's can be gone the next time.
	 */
	private static final Map<String, InputConstants.Key> HERO_KEYS = new LinkedHashMap<>();
	private static boolean sharedReady, wasHero;

	private HeroControls() {
	}

	/**
	 * The keys that work in both modes, in the Controls screen's order. Not debug's (F3 and what's pressed with it) and spectators', which are never a hero's, or
	 * the creative inventory's, which a hero can't open.
	 */
	public static List<KeyMapping> shared() {
		Options o = Minecraft.getInstance().options;
		return java.util.Arrays.stream(o.keyMappings).filter(key -> key.getCategory() != KeyMapping.Category.DEBUG
			&& key.getCategory() != KeyMapping.Category.SPECTATOR && key.getCategory() != KeyMapping.Category.CREATIVE
			&& key != o.keyChat && !gameplay(o, key)).sorted().toList();
	}

	/** Once every mod's keys are there (the client has started): each one not seen before starts as the key it has in Minecraft. */
	public static void started() {
		boolean added = false;
		for (KeyMapping key : shared()) {
			added |= HERO_KEYS.putIfAbsent(key.getName(), start(key, KeyMappingHelper.getBoundKeyOf(key))) == null;
		}
		sharedReady = true;
		if (added) {
			save();
		}
	}

	/** What a key starts as in hero mode: {@code minecraft}, but quick actions are on G out of the box, which is the way back to Minecraft mode: none. */
	private static InputConstants.Key start(KeyMapping mapping, InputConstants.Key minecraft) {
		return mapping == Minecraft.getInstance().options.keyQuickActions && minecraft.equals(Action.MINECRAFT_MODE.key()) ? InputConstants.UNKNOWN : minecraft;
	}

	/** The key that works this mapping in hero mode: its own there, or the one it has. */
	public static InputConstants.Key heroKey(KeyMapping mapping) {
		InputConstants.Key own = HERO_KEYS.get(mapping.getName());
		return own == null ? KeyMappingHelper.getBoundKeyOf(mapping) : own;
	}

	/** The key that works this mapping now, when it isn't the one Minecraft has for it; null: Minecraft's. */
	public static InputConstants.@org.jspecify.annotations.Nullable Key now(KeyMapping mapping) {
		if (!sharedReady || !ClientHero.heroView()) {
			return null;
		}
		InputConstants.Key own = HERO_KEYS.get(mapping.getName());
		return own == null || own.equals(KeyMappingHelper.getBoundKeyOf(mapping)) ? null : own;
	}

	/** The mappings a key works now, when that isn't what Minecraft has ({@code its}); null: it is. */
	public static @org.jspecify.annotations.Nullable List<KeyMapping> on(InputConstants.Key key, @org.jspecify.annotations.Nullable List<KeyMapping> its) {
		if (!sharedReady || !ClientHero.heroView()) {
			return null;
		}
		List<KeyMapping> all = new java.util.ArrayList<>(its == null ? List.of() : its);
		boolean changed = all.removeIf(mapping -> now(mapping) != null);
		for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
			if (key.equals(now(mapping)) && !key.equals(InputConstants.UNKNOWN)) {
				all.add(mapping);
				changed = true;
			}
		}
		return changed ? all : null;
	}

	/** Every client tick: on a change of mode, the keys that differ between the two are let go, since their release would go to the other set. */
	public static void tick() {
		boolean hero = ClientHero.heroView();
		if (hero == wasHero || !sharedReady) {
			return;
		}
		wasHero = hero;
		for (KeyMapping mapping : shared()) {
			if (!heroKey(mapping).equals(KeyMappingHelper.getBoundKeyOf(mapping))) {
				mapping.setDown(false);
				while (mapping.consumeClick()) {
				}
			}
		}
	}

	public static void set(KeyMapping shared, InputConstants.Key key) {
		shared.setDown(false);
		HERO_KEYS.put(shared.getName(), key);
		save();
	}

	private static InputConstants.Key keyboard(int key) {
		return InputConstants.Type.KEYBOARD.getOrCreate(key);
	}

	private static InputConstants.Key mouse(int button) {
		return InputConstants.Type.MOUSE.getOrCreate(button);
	}

	public static KeyMapping get(Action action) {
		return action.mapping;
	}

	/** A hero key bound to this mouse button is down. */
	/**
	 * Whether the mouse's left and right buttons are down, as Minecraft's own keys see them (MouseHandlerMixin): MouseHandler kept these itself until 26.4. Pressed and let go
	 * in a screen don't count.
	 */
	public static boolean leftPressed, rightPressed;

	/**
	 * Whether a hero key bound to this mouse button was clicked since its clicks were last taken (taken here): a click
	 * pressed and let go between two ticks, which {@link #mouseButtonHeld} never sees down.
	 */
	public static boolean mouseButtonClicked(int button) {
		InputConstants.Key mouse = mouse(button);
		boolean any = false;
		for (Action action : Action.values()) {
			if (action.key().equals(mouse)) {
				while (action.mapping.consumeClick()) {
					any = true;
				}
			}
		}
		return any;
	}

	public static boolean mouseButtonHeld(int button) {
		InputConstants.Key mouse = mouse(button);
		for (Action action : Action.values()) {
			if (action.key().equals(mouse) && action.mapping.isDown()) {
				return true;
			}
		}
		return false;
	}

	/** Loads the saved keys (once, at start). */
	public static void load() {
		if (Files.exists(FILE)) {
			try {
				JsonObject saved = GSON.fromJson(Files.readString(FILE), JsonObject.class);
				for (Action action : Action.values()) {
					if (saved != null && saved.has(action.id())) {
						action.mapping.setKey(InputConstants.getKey(saved.get(action.id()).getAsString()));
					}
				}
				if (saved != null && saved.has("minecraft")) {
					for (var entry : saved.getAsJsonObject("minecraft").entrySet()) {
						HERO_KEYS.put(entry.getKey(), InputConstants.getKey(entry.getValue().getAsString()));
					}
				}
			} catch (IOException | RuntimeException e) {
				Overcraft.LOG.warn("Couldn't read {}: {}", FILE, e.toString());
			}
		}
		KeyMapping.resetMapping();
	}

	public static void save() {
		JsonObject out = new JsonObject();
		for (Action action : Action.values()) {
			out.addProperty(action.id(), action.key().getName());
		}
		JsonObject minecraft = new JsonObject();
		HERO_KEYS.forEach((name, key) -> minecraft.addProperty(name, key.getName()));
		out.add("minecraft", minecraft);
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(out));
		} catch (IOException e) {
			Overcraft.LOG.warn("Couldn't save {}: {}", FILE, e.toString());
		}
	}

	public static void set(Action action, InputConstants.Key key) {
		action.mapping.setKey(key);
		KeyMapping.resetMapping();
		save();
	}

	public static void resetAll() {
		for (Action action : Action.values()) {
			action.mapping.setKey(action.defaultKey);
		}
		for (KeyMapping key : shared()) {
			HERO_KEYS.put(key.getName(), start(key, key.getDefaultKey()));
		}
		KeyMapping.resetMapping();
		save();
	}

	/** Something else of hero mode's on the same key (both would fire). */
	public static boolean conflicts(Action action) {
		return uses(action.key()) > 1;
	}

	public static boolean conflicts(KeyMapping shared) {
		return !windowOnly(shared) && uses(heroKey(shared)) > 1;
	}

	/** A key only an open window listens to (26.4's "repeat recipe or trade", on R as Reload is): it never fires along with an action. */
	private static boolean windowOnly(KeyMapping key) {
		return key == Minecraft.getInstance().options.keyRepeatRecipeOrTrade;
	}

	/** How many of hero mode's actions and Minecraft's keys there are on this key. */
	private static long uses(InputConstants.Key key) {
		return key.equals(InputConstants.UNKNOWN) ? 0 : java.util.Arrays.stream(Action.values()).filter(a -> a.key().equals(key)).count()
			+ shared().stream().filter(m -> !windowOnly(m) && heroKey(m).equals(key)).count();
	}

	/** Drops the clicks hero keys collect while Minecraft mode is on, so none fire on entering hero mode. */
	public static void drainAll() {
		for (Action action : Action.values()) {
			while (action.mapping.consumeClick()) {
			}
		}
	}

	/**
	 * Minecraft's gameplay keys, which do nothing in hero mode (the hero's keys do instead). Minecraft's own hero-mode
	 * and change-hero keys are here too: in hero mode MINECRAFT_MODE and HERO_SELECT take their place.
	 */
	public static boolean suppressedInHeroMode(KeyMapping key) {
		Options o = Minecraft.getInstance().options;
		if (o == null) {
			return false;
		}
		return gameplay(o, key)
			// Minecraft's chat on the wheel's key (T): the wheel has it in hero mode, chat is on the hero's chat key
			|| key == o.keyChat && KeyMappingHelper.getBoundKeyOf(key).equals(Action.COMMS.key());
	}

	private static boolean gameplay(Options o, KeyMapping key) {
		return key == o.keyUp || key == o.keyDown || key == o.keyLeft || key == o.keyRight || key == o.keyJump
			|| key == o.keyShift || key == o.keySprint || key == o.keyAttack || key == o.keyUse || key == o.keyPickItem
			|| key == o.keyDrop || key == o.keyInventory || key == o.keySwapOffhand
			|| key == ClientHero.HERO_MODE || key == ClientHero.HERO_SELECT
			// no hotbar in hero mode: its keys don't change the held slot (they used to switch modes, until #26)
			|| java.util.Arrays.asList(o.keyHotbarSlots).contains(key);
	}
}
