package dev.overcraft.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.overcraft.client.ClientHero;
import dev.overcraft.client.HeroHud;
import dev.overcraft.client.controls.HeroControls;
import dev.overcraft.client.controls.HeroControls.Action;
import dev.overcraft.client.controls.HeroControls.Section;
import dev.overcraft.client.controls.HeroOptions;
import dev.overcraft.client.hud.HudText;
import dev.overcraft.client.sound.SoundVolumes;
import dev.overcraft.client.hud.HudText.Align;
import dev.overcraft.client.hud.HudText.Face;
import dev.overcraft.hero.Hero;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.MouseSettingsScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import static dev.overcraft.client.hud.HudDraw.fill;
import static dev.overcraft.client.hud.HudDraw.outline;

/**
 * Hero mode's options, Overwatch style: tabs across the top (CONTROLS, HERO and SOUND here; video and mouse open
 * Minecraft's own screens, which hero mode shares). SOUND: Overcraft's own sound levels (SoundVolumes), and a row that
 * opens Minecraft's Music &amp; Sounds screen. CONTROLS: the hero's key set by section, each action with the hero's
 * own name for it (PRIMARY FIRE: HEALING OFUDA); click a key box, then press a key or mouse button; Esc cancels, Delete
 * clears. Under them Minecraft's own keys as they are in hero mode (#197; Minecraft mode's are on Minecraft's Controls screen). HERO: Overwatch's hero-specific options (HeroOptions); click to switch, or the arrows to change a percentage or the hunger bars.
 */
public class OverwatchOptionsScreen extends OwScreen {
	private static final float LEFT = 130;
	private static final float TOP = 228;
	private static final float ROW_H = 35;
	private static final float WIDTH = 900;
	/**
	 * Where the controls list ends, clear of the footer's buttons: past it the list scrolls, as Overwatch's does (its
	 * last rows ran under ESC BACK and RESTORE DEFAULTS at 1080p).
	 */
	private static final float LIST_BOTTOM = 980;

	private final Screen parent;
	private @Nullable Slot listening;

	/** What a row's key box sets: a hero's action, or one of Minecraft's keys as it is in hero mode (HeroControls.shared). */
	private record Slot(@Nullable Action action, net.minecraft.client.@Nullable KeyMapping shared) {
		InputConstants.Key key() {
			return action != null ? action.key() : HeroControls.heroKey(shared);
		}

		boolean conflicts() {
			return action != null ? HeroControls.conflicts(action) : HeroControls.conflicts(shared);
		}

		String label() {
			return Component.translatable(action != null ? "overcraft.controls." + action.id() : shared.getName()).getString().toUpperCase(Locale.ROOT);
		}
	}

	/** A tab: a page of this screen (page >= 0) or another screen to open. */
	private record Tab(String key, @Nullable Supplier<Screen> open, int page) {
	}

	private static final int CONTROLS = 0;
	private static final int HERO = 1;
	private static final int SOUND = 2;
	private int page = CONTROLS;

	/**
	 * One of the HERO page's options: a switch, a percentage from 10 to 100 in steps of 10, or hunger bars; hero, whose own it is
	 * (null: every hero's).
	 */
	private record Option(String key, @Nullable BooleanSupplier on, @Nullable Consumer<Boolean> setOn,
						  @Nullable IntSupplier percent, @Nullable IntConsumer setPercent, @Nullable Hero hero) {
		Option(String key, @Nullable BooleanSupplier on, @Nullable Consumer<Boolean> setOn, @Nullable IntSupplier percent,
			   @Nullable IntConsumer setPercent) {
			this(key, on, setOn, percent, setPercent, Hero.KIRIKO);
		}

		/** In hunger bars, not percent. */
		boolean bars() {
			return key.equals("auto_eat");
		}
	}

	/** The first ALL_HEROES options are every hero's (under "ALL HEROES"), the rest the hero's own (under their name). */
	private static final int ALL_HEROES = 3;
	/** The lowest step of eating by itself: never. Above it, hunger bars. */
	private static final int NEVER = 2;
	private static final List<Option> ALL_OPTIONS = List.of(
		new Option("friendly_fire", () -> HeroOptions.get().friendlyFire, v -> HeroOptions.get().friendlyFire = v, null, null,
			null),
		new Option("hero_arms", () -> HeroOptions.get().heroArms, v -> HeroOptions.get().heroArms = v, null, null, null),
		new Option("auto_eat", null, null, () -> Math.max(NEVER, HeroOptions.get().autoEatBars),
			v -> HeroOptions.get().autoEatBars = v <= NEVER ? 0 : v, null),
		new Option("ofuda_sensitivity", null, null, () -> HeroOptions.get().ofudaSensitivity,
			v -> HeroOptions.get().ofudaSensitivity = v),
		new Option("toggle_ofuda", () -> HeroOptions.get().toggleOfuda, v -> HeroOptions.get().toggleOfuda = v, null, null),
		new Option("swift_step_sensitivity", null, null, () -> HeroOptions.get().swiftStepSensitivity,
			v -> HeroOptions.get().swiftStepSensitivity = v),
		new Option("auto_climb", () -> HeroOptions.get().autoClimb, v -> HeroOptions.get().autoClimb = v, null, null),
		new Option("ofuda_cancels_reload", () -> HeroOptions.get().ofudaCancelsReload,
			v -> HeroOptions.get().ofudaCancelsReload = v, null, null),
		new Option("ofuda_ui", () -> HeroOptions.get().ofudaUi, v -> HeroOptions.get().ofudaUi = v, null, null),
		// Jetpack Cat's (her data's hero settings, research\jetpack_catssets2\settings_strings.json)
		new Option("hide_purr_ring", () -> HeroOptions.get().hidePurrRing, v -> HeroOptions.get().hidePurrRing = v, null, null,
			Hero.JETPACK_CAT));

	/** The page's options: every hero's, then the shown hero's own. */
	private static List<Option> options() {
		Hero hero = shownHero();
		return ALL_OPTIONS.stream().filter(o -> o.hero() == null || o.hero() == hero).toList();
	}

	/** The hero whose own options the page shows: the one played, else Kiriko. */
	private static Hero shownHero() {
		return ClientHero.hero() != null ? ClientHero.hero() : Hero.KIRIKO;
	}

	private record Row(@Nullable Section header, @Nullable Slot slot, float y) {
	}

	private final List<Tab> tabs;
	private final List<Row> rows = new ArrayList<>();
	/** How far the controls list is scrolled (reference pixels). */
	private float scroll;
	private float listHeight;

	public OverwatchOptionsScreen(Screen parent) {
		super(Component.translatable("overcraft.options.title"));
		this.parent = parent;
		this.tabs = List.of(
			new Tab("controls", null, CONTROLS),
			new Tab("hero", null, HERO),
			new Tab("video", () -> new VideoSettingsScreen(this, minecraft, minecraft.options), -1),
			new Tab("sound", null, SOUND),
			new Tab("mouse", () -> new MouseSettingsScreen(this, minecraft.options), -1));
	}

	/** Opened on its SOUND page (from Minecraft's Music &amp; Sounds screen). */
	public static OverwatchOptionsScreen sound(Screen parent) {
		OverwatchOptionsScreen screen = new OverwatchOptionsScreen(parent);
		screen.page = SOUND;
		return screen;
	}

	@Override
	protected void init() {
		rows.clear();
		float y = TOP;
		Section section = null;
		for (Action action : Action.values()) {
			if (action.section != section) {
				section = action.section;
				y += section == Action.values()[0].section ? 0 : 14;
				rows.add(new Row(section, null, y));
				y += ROW_H;
			}
			rows.add(new Row(null, new Slot(action, null), y));
			y += ROW_H;
		}
		y += 14;
		rows.add(new Row(Section.MINECRAFT, null, y));
		for (net.minecraft.client.KeyMapping key : HeroControls.shared()) {
			if (key == dev.overcraft.client.ClientPotg.HIGHLIGHTS && !dev.overcraft.client.ClientPotg.highlightsOpen()) {
				// as the menu's button: no hint of it until it opens (owner)
				continue;
			}
			y += ROW_H;
			rows.add(new Row(null, new Slot(null, key), y));
		}
		y += ROW_H;
		listHeight = y - TOP;
		scroll = Math.clamp(scroll, 0, maxScroll());
	}

	private float maxScroll() {
		return Math.max(0, listHeight - (LIST_BOTTOM - TOP));
	}

	/** A row's place on screen, scrolled. */
	private float rowY(Row row) {
		return row.y() - scroll;
	}

	/** Whole rows only: one cut by the list's top or bottom edge isn't drawn (or clickable). */
	private boolean shown(Row row) {
		float y = rowY(row);
		return y >= TOP - 0.5f && y + ROW_H - 4 <= LIST_BOTTOM;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (page == SOUND && soundAt(mouseX, mouseY) >= 0 && soundAt(mouseX, mouseY) < SOUND_ROWS.length) {
			SoundVolumes.Category c = SOUND_ROWS[soundAt(mouseX, mouseY)];
			SoundVolumes.set(c, SoundVolumes.get(c) + (scrollY > 0 ? 10 : -10));
			return true;
		}
		if (page == CONTROLS && maxScroll() > 0) {
			scroll = Math.clamp(scroll - (float) scrollY * ROW_H, 0, maxScroll());
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	// ---- input ----

	private @Nullable Slot keyBoxAt(double mouseX, double mouseY) {
		float x = refX(mouseX);
		float y = refY(mouseY);
		for (Row row : rows) {
			if (row.slot() != null && shown(row) && y >= rowY(row) && y < rowY(row) + ROW_H - 4 && x >= LEFT && x <= LEFT + WIDTH) {
				return row.slot();
			}
		}
		return null;
	}

	private int tabAt(double mouseX, double mouseY) {
		float x = refX(mouseX);
		float y = refY(mouseY);
		if (y < 140 || y > 190) {
			return -1;
		}
		float tx = LEFT;
		for (int i = 0; i < tabs.size(); i++) {
			float w = tabWidth(i);
			if (x >= tx - 8 && x < tx + w + 8) {
				return i;
			}
			tx += w + 48;
		}
		return -1;
	}

	private float tabWidth(int i) {
		return HudText.width(Face.BODY, tabLabel(i), 20);
	}

	private String tabLabel(int i) {
		return Component.translatable("overcraft.options.tab." + tabs.get(i).key()).getString().toUpperCase(Locale.ROOT);
	}

	private boolean defaultsAt(double mouseX, double mouseY) {
		float x = refX(mouseX);
		float y = refY(mouseY);
		return x >= LEFT + WIDTH - 260 && x <= LEFT + WIDTH && y >= 992 && y <= 1028;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (listening != null) {
			// the click after the one on the box: that button is the new key
			bind(InputConstants.Type.MOUSE.getOrCreate(event.button()));
			return true;
		}
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			return super.mouseClicked(event, doubleClick);
		}
		Slot slot = page == CONTROLS ? keyBoxAt(event.x(), event.y()) : null;
		if (slot != null) {
			listening = slot;
			return true;
		}
		if (page == HERO && clickOption(event.x(), event.y())) {
			return true;
		}
		if (page == SOUND && clickSound(event.x(), event.y())) {
			return true;
		}
		int tab = tabAt(event.x(), event.y());
		if (tab >= 0) {
			if (tabs.get(tab).open() != null) {
				minecraft.gui.setScreen(tabs.get(tab).open().get());
			} else {
				page = tabs.get(tab).page();
			}
			return true;
		}
		if (defaultsAt(event.x(), event.y())) {
			if (page == HERO) {
				HeroOptions.reset();
			} else if (page == SOUND) {
				SoundVolumes.reset();
			} else {
				HeroControls.resetAll();
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (listening != null) {
			if (event.key() == InputConstants.KEY_ESCAPE) {
				listening = null;
			} else if (event.key() == InputConstants.KEY_DELETE || event.key() == InputConstants.KEY_BACKSPACE) {
				bind(InputConstants.UNKNOWN);
			} else {
				bind(InputConstants.getKey(event));
			}
			return true;
		}
		return super.keyPressed(event);
	}

	private void bind(InputConstants.Key key) {
		if (listening != null) {
			if (listening.action() != null) {
				HeroControls.set(listening.action(), key);
			} else {
				HeroControls.set(listening.shared(), key);
			}
			listening = null;
		}
	}

	// ---- drawing ----

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mouseX = g.mouseX();
		int mouseY = g.mouseY();
		super.extractRenderState(g);
		begin(g);
		HudText.draw(g, Face.NUMBERS, title.getString().toUpperCase(Locale.ROOT), LEFT, 110, 46, WHITE, Align.LEFT);

		// tabs: this one white and underlined in orange, the others dim
		int hoverTab = tabAt(mouseX, mouseY);
		float tx = LEFT;
		for (int i = 0; i < tabs.size(); i++) {
			float w = tabWidth(i);
			boolean current = tabs.get(i).open() == null && tabs.get(i).page() == page;
			int color = current ? WHITE : i == hoverTab ? 0xE6FFFFFF : TEXT_DIM;
			HudText.draw(g, Face.BODY, tabLabel(i), tx, 176, 20, color, Align.LEFT);
			if (current) {
				fill(g, tx, 186, w, 3, ORANGE);
			}
			tx += w + 48;
		}
		fill(g, LEFT, 196, WIDTH, 1.5f, 0x40FFFFFF);

		if (page == HERO) {
			heroPage(g, mouseX, mouseY);
		}
		if (page == SOUND) {
			soundPage(g, mouseX, mouseY);
		}
		Slot hover = listening == null && page == CONTROLS ? keyBoxAt(mouseX, mouseY) : null;
		Hero hero = ClientHero.hero();
		for (Row row : page == CONTROLS ? rows : List.<Row>of()) {
			if (!shown(row)) {
				continue;
			}
			float rowY = rowY(row);
			if (row.header() != null) {
				String name = Component.translatable("overcraft.options.section." + row.header().name().toLowerCase(Locale.ROOT))
					.getString().toUpperCase(Locale.ROOT);
				HudText.draw(g, Face.BODY, name, LEFT, rowY + 25, 15, ORANGE, Align.LEFT);
				continue;
			}
			Slot slot = row.slot();
			boolean live = slot.equals(listening);
			fill(g, LEFT, rowY, WIDTH, ROW_H - 4, live || slot.equals(hover) ? ROW_HOVER : ROW);
			String name = slot.label();
			HudText.draw(g, Face.BODY, name, LEFT + 18, rowY + 21, 15, TEXT, Align.LEFT);
			String what = slot.action() == null ? null : heroAbility(hero, slot.action());
			if (what != null) {
				float after = LEFT + 18 + HudText.width(Face.BODY, name, 15) + 16;
				HudText.draw(g, Face.BODY, what, after, rowY + 21, 13, TEXT_DIM, Align.LEFT);
			}
			keyCell(g, slot, rowY, live);
		}
		if (page == CONTROLS && maxScroll() > 0) {
			// the scrollbar, right of the list: a faint track, the thumb the share of the list in view
			float track = LIST_BOTTOM - TOP;
			float thumb = track * track / listHeight;
			fill(g, LEFT + WIDTH + 12, TOP, 4, track, 0x26FFFFFF);
			fill(g, LEFT + WIDTH + 12, TOP + (track - thumb) * scroll / maxScroll(), 4, thumb, 0x99FFFFFF);
		}

		// restore defaults, bottom right; Esc back, bottom left
		boolean overDefaults = listening == null && defaultsAt(mouseX, mouseY);
		fill(g, LEFT + WIDTH - 260, 992, 260, 36, overDefaults ? 0x40FFFFFF : 0x26FFFFFF);
		outline(g, LEFT + WIDTH - 260, 992, 260, 36, 1.5f, 0x66FFFFFF);
		HudText.draw(g, Face.BODY, Component.translatable("overcraft.options.defaults").getString().toUpperCase(Locale.ROOT),
			LEFT + WIDTH - 130, 1016, 14, WHITE, Align.CENTER);
		keyBox(g, "ESC", LEFT + 8, 1010, WHITE);
		HudText.draw(g, Face.BODY, Component.translatable(listening != null ? "overcraft.options.cancel" : "overcraft.options.back")
			.getString().toUpperCase(Locale.ROOT), LEFT + 40, 1017, 14, TEXT, Align.LEFT);
		if (listening != null) {
			HudText.draw(g, Face.BODY, Component.translatable("overcraft.options.press_key_hint").getString().toUpperCase(Locale.ROOT),
				LEFT + 150, 1017, 14, TEXT_DIM, Align.LEFT);
		}
		g.pose().popMatrix();
	}

	// ---- the SOUND page ----

	/** Its sliders, in order; the row after them opens Minecraft's own Music &amp; Sounds screen. */
	private static final SoundVolumes.Category[] SOUND_ROWS = SoundVolumes.Category.values();

	private float soundY(int i) {
		return TOP + ROW_H + i * ROW_H + (i >= SOUND_ROWS.length ? 14 : 0);
	}

	/** The SOUND row at the mouse (SOUND_ROWS.length: Minecraft's sounds), or -1. */
	private int soundAt(double mouseX, double mouseY) {
		float x = refX(mouseX);
		float y = refY(mouseY);
		for (int i = 0; i <= SOUND_ROWS.length; i++) {
			if (y >= soundY(i) && y < soundY(i) + ROW_H - 4 && x >= LEFT && x <= LEFT + WIDTH) {
				return i;
			}
		}
		return -1;
	}

	private boolean clickSound(double mouseX, double mouseY) {
		int i = soundAt(mouseX, mouseY);
		if (i < 0) {
			return false;
		}
		if (i == SOUND_ROWS.length) {
			minecraft.gui.setScreen(new SoundOptionsScreen(this, minecraft.options));
			return true;
		}
		// as the HERO page's percentages: the value cell's left half lowers it, the right half raises it
		float cellCenter = LEFT + WIDTH - 4 - 110;
		SoundVolumes.set(SOUND_ROWS[i], SoundVolumes.get(SOUND_ROWS[i]) + (refX(mouseX) < cellCenter ? -10 : 10));
		return true;
	}

	private void soundPage(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		HudText.draw(g, Face.BODY, Component.translatable("overcraft.options.sound.header").getString().toUpperCase(Locale.ROOT),
			LEFT, TOP + 25, 15, ORANGE, Align.LEFT);
		int hover = soundAt(mouseX, mouseY);
		for (int i = 0; i <= SOUND_ROWS.length; i++) {
			float y = soundY(i);
			fill(g, LEFT, y, WIDTH, ROW_H - 4, i == hover ? ROW_HOVER : ROW);
			String key = i < SOUND_ROWS.length ? SOUND_ROWS[i].key() : "minecraft";
			String name = Component.translatable("overcraft.options.sound." + key).getString().toUpperCase(Locale.ROOT);
			HudText.draw(g, Face.BODY, name, LEFT + 18, y + 21, 15, TEXT, Align.LEFT);
			if (i == SOUND_ROWS.length) {
				continue;
			}
			float w = 220;
			float x = LEFT + WIDTH - w - 4;
			float h = ROW_H - 10;
			int now = SoundVolumes.get(SOUND_ROWS[i]);
			fill(g, x, y + 2, w, h, KEY_BOX);
			// the level as a bar in the cell, as Overwatch's sliders show it
			fill(g, x + 30, y + 2 + h - 5, (w - 60) * now / 100f, 2, ORANGE);
			HudText.draw(g, Face.BODY, "<", x + 16, y + 2 + h / 2 + 7, 14, TEXT_DIM, Align.CENTER);
			HudText.draw(g, Face.BODY, ">", x + w - 16, y + 2 + h / 2 + 7, 14, TEXT_DIM, Align.CENTER);
			HudText.draw(g, Face.BODY, now + "%", x + w / 2, y + 2 + h / 2 + 5, 14, WHITE, Align.CENTER);
		}
		if (hover >= 0) {
			String key = hover < SOUND_ROWS.length ? SOUND_ROWS[hover].key() : "minecraft";
			String about = Component.translatable("overcraft.options.sound." + key + ".about").getString();
			HudText.draw(g, Face.BODY, about, LEFT, soundY(SOUND_ROWS.length + 1) + 30, 14, TEXT_DIM, Align.LEFT);
		}
	}

	// ---- the HERO page ----

	private float optionY(int i) {
		return TOP + ROW_H + i * ROW_H + (i >= ALL_HEROES ? ROW_H + 14 : 0);
	}

	/** Index of the option row at the mouse, or -1. */
	private int optionAt(double mouseX, double mouseY) {
		float x = refX(mouseX);
		float y = refY(mouseY);
		List<Option> options = options();
		for (int i = 0; i < options.size(); i++) {
			if (y >= optionY(i) && y < optionY(i) + ROW_H - 4 && x >= LEFT && x <= LEFT + WIDTH) {
				return i;
			}
		}
		return -1;
	}

	private boolean clickOption(double mouseX, double mouseY) {
		int i = optionAt(mouseX, mouseY);
		if (i < 0) {
			return false;
		}
		Option option = options().get(i);
		if (option.on() != null) {
			option.setOn().accept(!option.on().getAsBoolean());
		} else {
			// the value cell's left half lowers it, the right half raises it
			float cellCenter = LEFT + WIDTH - 4 - 110;
			int step = refX(mouseX) < cellCenter ? -10 : 10;
			option.setPercent().accept(option.bars() ? Math.clamp(option.percent().getAsInt() + Integer.signum(step), NEVER, 9)
				: Math.clamp(option.percent().getAsInt() + step, 10, 100));
		}
		HeroOptions.changed();
		return true;
	}

	private void heroPage(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		Hero hero = shownHero();
		List<Option> options = options();
		HudText.draw(g, Face.BODY, Component.translatable("overcraft.options.all_heroes").getString().toUpperCase(Locale.ROOT),
			LEFT, TOP + 25, 15, ORANGE, Align.LEFT);
		if (options.size() > ALL_HEROES) {
			HudText.draw(g, Face.BODY, hero.displayName.toUpperCase(Locale.ROOT), LEFT, optionY(ALL_HEROES) - ROW_H + 25, 15, ORANGE,
				Align.LEFT);
		}
		int hover = optionAt(mouseX, mouseY);
		for (int i = 0; i < options.size(); i++) {
			Option option = options.get(i);
			float y = optionY(i);
			fill(g, LEFT, y, WIDTH, ROW_H - 4, i == hover ? ROW_HOVER : ROW);
			String name = Component.translatable("overcraft.options.hero." + option.key()).getString().toUpperCase(Locale.ROOT);
			HudText.draw(g, Face.BODY, name, LEFT + 18, y + 21, 15, TEXT, Align.LEFT);
			float w = 220;
			float x = LEFT + WIDTH - w - 4;
			float h = ROW_H - 10;
			fill(g, x, y + 2, w, h, KEY_BOX);
			String value;
			if (option.on() != null) {
				value = Component.translatable(option.on().getAsBoolean() ? "options.on" : "options.off").getString()
					.toUpperCase(Locale.ROOT);
			} else {
				int now = option.percent().getAsInt();
				value = !option.bars() ? now + "%" : now <= NEVER ? Component.translatable("options.off").getString().toUpperCase(Locale.ROOT)
					: Component.translatable("overcraft.options.hero.auto_eat.bars", now).getString().toUpperCase(Locale.ROOT);
				HudText.draw(g, Face.BODY, "<", x + 16, y + 2 + h / 2 + 7, 14, TEXT_DIM, Align.CENTER);
				HudText.draw(g, Face.BODY, ">", x + w - 16, y + 2 + h / 2 + 7, 14, TEXT_DIM, Align.CENTER);
			}
			HudText.draw(g, Face.BODY, value, x + w / 2, y + 2 + h / 2 + 7, 14, WHITE, Align.CENTER);
		}
		// what the option under the mouse does, under the list
		if (hover >= 0) {
			String about = Component.translatable("overcraft.options.hero." + options.get(hover).key() + ".about").getString();
			HudText.draw(g, Face.BODY, about, LEFT, optionY(options.size()) + 30, 14, TEXT_DIM, Align.LEFT);
		}
	}

	/** The action's key, in a box on the right: orange while waiting for a key, red-tinted when shared with another. */
	private void keyCell(GuiGraphicsExtractor g, Slot slot, float y, boolean live) {
		float w = 220;
		float x = LEFT + WIDTH - w - 4;
		float h = ROW_H - 10;
		fill(g, x, y + 2, w, h, KEY_BOX);
		String label;
		int color;
		if (live) {
			outline(g, x, y + 2, w, h, 2, ORANGE);
			label = Component.translatable("overcraft.options.press_key").getString().toUpperCase(Locale.ROOT);
			color = ORANGE;
		} else {
			label = slot.key().equals(InputConstants.UNKNOWN) ? "-" : HeroHud.shortKey(slot.key());
			color = slot.conflicts() ? 0xFFFF6B6B : WHITE;
		}
		HudText.draw(g, Face.BODY, label, x + w / 2, y + 2 + h / 2 + 7, 14, color, Align.CENTER);
	}

	/** What the action does for this hero ("HEALING OFUDA" for Kiriko's primary fire), or null. */
	private static @Nullable String heroAbility(@Nullable Hero hero, Action action) {
		if (hero != Hero.KIRIKO) {
			return null;
		}
		String ability = switch (action) {
			case PRIMARY_FIRE -> "healing_ofuda";
			case SECONDARY_FIRE -> "kunai";
			case ABILITY_1 -> "swift_step";
			case ABILITY_2 -> "protection_suzu";
			case ULTIMATE -> "kitsune_rush";
			case JUMP -> "wall_climb";
			default -> null;
		};
		return ability == null ? null
			: Component.translatable("overcraft.ability." + ability).getString().toUpperCase(Locale.ROOT);
	}
}
