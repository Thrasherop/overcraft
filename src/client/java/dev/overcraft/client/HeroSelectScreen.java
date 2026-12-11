package dev.overcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.overcraft.client.controls.HeroControls;
import dev.overcraft.client.controls.HeroControls.Action;
import dev.overcraft.client.hud.HudDraw;
import dev.overcraft.client.hud.HudText;
import dev.overcraft.client.hud.HudText.Align;
import dev.overcraft.client.hud.HudText.Face;
import dev.overcraft.client.model.HeroModelRenderer;
import dev.overcraft.client.model.HeroModels;
import dev.overcraft.client.screen.OwScreen;
import dev.overcraft.hero.Hero;
import dev.overcraft.net.SelectHeroPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static dev.overcraft.client.hud.HudDraw.fill;
import static dev.overcraft.client.hud.HudDraw.gradient;
import static dev.overcraft.client.hud.HudDraw.image;
import static dev.overcraft.client.hud.HudDraw.outline;

/**
 * "Select your hero", on joining a world and with H near your bed, laid out like Overwatch's 2026 select screen
 * (tools/reference/kiriko-reference.md, section 6): the hero itself large in the middle (the real model, when the
 * local pack has it), the name huge at the top right with role and sub-role, the roster in role groups along the bottom
 * with the pick framed in orange, an orange READY button, key hints at the bottom. Overwatch keeps the abilities behind
 * F1 (hero details); here a row of their icons and keys shows, and F1 adds their descriptions.
 *
 * <p>Click a portrait to preview, READY (or Enter, or the portrait again) to play it; Esc keeps the current hero (or
 * plain Minecraft).
 */
public class HeroSelectScreen extends OwScreen {
	/** How far (blocks) the previewed model sits below the middle of its frame: puts her head near the top. */
	private static final float MODEL_DROP = 0.18f;
	private static final float PORTRAIT = 72;
	private static final float PORTRAIT_GAP = 8;
	private static final float GROUP_GAP = 48;
	private static final float ROSTER_TOP = 830;
	private static final float READY_W = 300;
	private static final float READY_H = 58;
	private static final float READY_Y = 978;
	private static final float ICON = 56;

	private final boolean onJoin;
	private Hero preview;
	private boolean details;

	private record Card(Hero hero, float x, float y) {
	}

	public HeroSelectScreen(boolean onJoin) {
		super(Component.translatable("overcraft.select.title"));
		this.onJoin = onJoin;
		Hero current = ClientHero.hero();
		this.preview = current != null ? current : Hero.KIRIKO;
		HeroModelRenderer.restartShowcase();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private void confirmPick() {
		if (!preview.playable) {
			return;
		}
		ClientPlayNetworking.send(new SelectHeroPayload(preview.id));
		ClientHero.pickedHero();
		onClose();
	}

	// ---- layout ----

	/** The roster's portraits, grouped by role (only roles with heroes), centred along the bottom. */
	private List<Card> cards() {
		List<List<Hero>> groups = new ArrayList<>();
		for (Hero.Role role : Hero.Role.values()) {
			List<Hero> group = new ArrayList<>();
			for (Hero hero : Hero.values()) {
				if (hero.role == role) {
					group.add(hero);
				}
			}
			if (!group.isEmpty()) {
				groups.add(group);
			}
		}
		float total = -GROUP_GAP;
		for (List<Hero> group : groups) {
			total += GROUP_GAP + groupWidth(group);
		}
		float x = (refWidth() - total) / 2;
		List<Card> cards = new ArrayList<>();
		for (List<Hero> group : groups) {
			float start = x;
			for (Hero hero : group) {
				cards.add(new Card(hero, x, ROSTER_TOP));
				x += PORTRAIT + PORTRAIT_GAP;
			}
			x = start + groupWidth(group) + GROUP_GAP;
		}
		return cards;
	}

	/**
	 * A role group's width: its portraits, or its header (badge and name) when that's wider. Sojourn alone under DAMAGE: the
	 * header ran into SUPPORT's (found playing, 2026-11-02).
	 */
	private static float groupWidth(List<Hero> group) {
		float portraits = group.size() * (PORTRAIT + PORTRAIT_GAP) - PORTRAIT_GAP;
		String role = Component.translatable("overcraft.role." + group.get(0).role.name().toLowerCase(Locale.ROOT)).getString()
			.toUpperCase(Locale.ROOT);
		return Math.max(portraits, 32 + HudText.width(Face.BODY, role, 16) + 8);
	}

	private @Nullable Hero cardAt(double mouseX, double mouseY) {
		float x = refX(mouseX);
		float y = refY(mouseY);
		for (Card card : cards()) {
			if (x >= card.x() && x < card.x() + PORTRAIT && y >= card.y() && y < card.y() + PORTRAIT) {
				return card.hero();
			}
		}
		return null;
	}

	private boolean overReady(double mouseX, double mouseY) {
		float x = refX(mouseX);
		float y = refY(mouseY);
		float left = refWidth() / 2 - READY_W / 2;
		return x >= left && x <= left + READY_W && y >= READY_Y - READY_H / 2 && y <= READY_Y + READY_H / 2;
	}

	// ---- input ----

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			Hero clicked = cardAt(event.x(), event.y());
			if (clicked != null) {
				boolean again = clicked == preview;
				if (preview != clicked) {
					HeroModelRenderer.restartShowcase();
				}
				preview = clicked;
				if (again || doubleClick) {
					confirmPick();
				}
				return true;
			}
			if (overReady(event.x(), event.y())) {
				confirmPick();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_SPACE) {
			confirmPick();
			return true;
		}
		if (key == InputConstants.KEY_F1) {
			details = !details;
			return true;
		}
		if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT) {
			List<Card> cards = cards();
			int at = 0;
			for (int i = 0; i < cards.size(); i++) {
				if (cards.get(i).hero() == preview) {
					at = i;
				}
			}
			preview = cards.get(Math.floorMod(at + (key == InputConstants.KEY_LEFT ? -1 : 1), cards.size())).hero();
			HeroModelRenderer.restartShowcase();
			return true;
		}
		return super.keyPressed(event);
	}

	// ---- drawing ----

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (minecraft.level != null) {
			extractBlurredBackground(g);
		}
		g.fill(0, 0, width, height, 0x73060A10);
		begin(g);
		// darker along the bottom, under the roster
		gradient(g, 0, 640, refWidth(), HudDraw.REF_H - 640, 0x00000000, 0xD9000000);
		g.pose().popMatrix();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		hero(g, mouseX, mouseY);
		begin(g);
		// her legs run on behind the roster, fading into its dark band (no hard edge across the coat)
		gradient(g, 0, 690, refWidth(), 190, 0x00060A10, 0xE6060A10);
		fill(g, 0, 880, refWidth(), HudDraw.REF_H - 880, 0xE6060A10);
		float w = refWidth();
		header(g);
		nameplate(g, w);
		kit(g, w);
		roster(g, mouseX, mouseY);
		ready(g, w, mouseX, mouseY);
		hints(g, w);
		g.pose().popMatrix();
	}

	/**
	 * The previewed hero, large in the middle: the player drawn as that hero (their real model), or the hero's card
	 * art when there's no model for it.
	 */
	private void hero(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		float s = scale();
		if (HeroModels.get(preview) != null && minecraft.player != null) {
			// framed as Overwatch frames its heroes: large, from mid-thigh up, the head near the top and the legs cut
			// off above the roster (the critique: a full body at 55% of the height looked small)
			int top = (int) (40 * s);
			int bottom = height;
			int size = (int) (860 * s * framing(preview));
			int cx = width / 2;
			HeroModelRenderer.preview(preview);
			try {
				// looking ahead into the distance, as Overwatch's hero select (not following the mouse: #29). Minecraft's
				// preview turns toward a point: the box's own centre is straight ahead
				// Minecraft centres the entity on half its box: a bigger hero box (Sigma's 2.5 m: HeroBody) would move every
				// previewed hero, so the drop is kept against Minecraft's 1.8 m (found playing: Kiriko previewed low)
				float boxShift = (minecraft.player.getBbHeight() - 1.8f) / 2;
				InventoryScreen.extractEntityInInventoryFollowsMouse(g, cx - size, top, cx + size, bottom, size, drop(preview) - boxShift,
					cx, (top + bottom) / 2f, minecraft.player);
			} finally {
				HeroModelRenderer.preview(null);
			}
			return;
		}
		Identifier art = HeroArt.card(preview);
		Identifier bust = art == null ? HeroArt.bust(preview) : null;
		if (bust != null) {
			// no card art extracted for this hero (Sombra, Illari): the head-and-shoulders bust instead
			begin(g);
			float h = 560;
			float w = h * 200 / 280;
			image(g, bust, refWidth() / 2 - w / 2, 180, w, h, preview.playable ? 0xFFFFFFFF : 0xFFA4A9B3);
			g.pose().popMatrix();
		} else if (art != null) {
			begin(g);
			float h = 740;
			float w = h * 368 / 500;
			float left = refWidth() / 2 - w / 2;
			// the card art stops at the knees: let its lower part melt away rather than end in a line
			HudDraw.imageFadingDown(g, art, left, 90, w, h, 368, 500, 0.3f, preview.playable ? 0xFFFFFF : 0x9A9FA9);
			g.pose().popMatrix();
		}
	}

	/** Top left: the screen's title, as Overwatch shows the mode, and why it's showing. Its Esc agrees with the footer's: with no
	 * hero yet (on joining, or H anywhere) Esc plays as yourself; with one, it keeps theirs (rejoining, or at the bed). */
	private void header(GuiGraphicsExtractor g) {
		HudText.draw(g, Face.NUMBERS, Component.translatable("overcraft.select.mode").getString().toUpperCase(Locale.ROOT),
			90, 120, 54, 0xB3FFFFFF, Align.LEFT);
		String line = ClientHero.hero() == null ? "overcraft.select.subtitle_join"
			: onJoin ? "overcraft.select.subtitle_rejoin" : "overcraft.select.subtitle_bed";
		HudText.draw(g, Face.BODY, Component.translatable(line)
			.getString().toUpperCase(Locale.ROOT), 92, 152, 15, TEXT, Align.LEFT);
	}

	/** Top right: the name huge, then role and sub-role, then health. */
	private void nameplate(GuiGraphicsExtractor g, float w) {
		float right = w - 90;
		HudText.draw(g, Face.NUMBERS, preview.displayName.toUpperCase(Locale.ROOT), right, 175, 100, WHITE, Align.RIGHT);
		String sub = Component.translatable("overcraft.subrole." + preview.subRole).getString().toUpperCase(Locale.ROOT);
		String role = Component.translatable("overcraft.role." + preview.role.name().toLowerCase(Locale.ROOT)).getString()
			.toUpperCase(Locale.ROOT);
		float subW = HudText.width(Face.BODY, sub, 20);
		HudText.draw(g, Face.BODY, sub, right, 215, 20, ORANGE, Align.RIGHT);
		Identifier badge = HeroArt.role(preview.role);
		float roleRight = right - subW - 18;
		HudText.draw(g, Face.BODY, role, roleRight, 215, 20, TEXT, Align.RIGHT);
		if (badge != null) {
			float roleW = HudText.width(Face.BODY, role, 20);
			image(g, badge, roleRight - roleW - 34, 191, 26, 26, WHITE);
		}
		// with shields (Lifeweaver's), both: Overwatch's hero info counts them apart
		Component health = preview.shields() > 0
			? Component.translatable("overcraft.select.health_shields", preview.owHealth - preview.shields(), preview.shields())
			: preview.armor() > 0
			? Component.translatable("overcraft.select.health_armor", preview.owHealth - preview.armor(), preview.armor())
			: Component.translatable("overcraft.select.health", preview.owHealth);
		HudText.draw(g, Face.BODY, health.getString().toUpperCase(Locale.ROOT), right, 245, 14, TEXT_DIM, Align.RIGHT);
	}

	/**
	 * Right, under the name: the kit's icons with their keys; with F1, each one's name and description too (Overwatch's
	 * hero details).
	 */
	private void kit(GuiGraphicsExtractor g, float w) {
		if (!preview.playable) {
			HudText.draw(g, Face.BODY, Component.translatable("overcraft.select.coming_soon_long").getString().toUpperCase(Locale.ROOT),
				w - 90, 290, 15, TEXT_DIM, Align.RIGHT);
			return;
		}
		List<Line> lines = kit(preview);
		if (details) {
			float panelW = 560;
			float x = w - 90 - panelW;
			float y = 280;
			fill(g, x - 20, y - 16, panelW + 40, lines.size() * 74 + 24, 0xB30B1118);
			for (Line line : lines) {
				Identifier icon = HeroArt.ability(preview, line.ability());
				if (icon != null) {
					fill(g, x, y, ICON, ICON, 0xE6F2F2F2);
					image(g, icon, x + 6, y + 6, ICON - 12, ICON - 12, 0xFF111111);
				}
				String name = Component.translatable("overcraft.ability." + line.ability()).getString().toUpperCase(Locale.ROOT);
				HudText.draw(g, Face.BODY, name, x + ICON + 16, y + 20, 17, WHITE, Align.LEFT);
				float nameW = HudText.width(Face.BODY, name, 17);
				keyBox(g, line.key(), x + ICON + 16 + nameW + 14 + Math.max(30, HudText.width(Face.SMALL, line.key(), 13) + 16) / 2, y + 14, WHITE);
				drawWrapped(g, Component.translatable("overcraft.ability." + line.ability() + ".desc").getString(), x + ICON + 16,
					y + 44, panelW - ICON - 16, 13);
				y += 74;
			}
			return;
		}
		float x = w - 90 - lines.size() * (ICON + 12) + 12;
		for (Line line : lines) {
			Identifier icon = HeroArt.ability(preview, line.ability());
			fill(g, x, 280, ICON, ICON, 0xD9F2F2F2);
			if (icon != null) {
				image(g, icon, x + 6, 286, ICON - 12, ICON - 12, 0xFF111111);
			}
			keyBox(g, line.key(), x + ICON / 2, 280 + ICON + 20, WHITE);
			x += ICON + 12;
		}
	}

	/** Text wrapped to a width, line by line (Overwatch's details are short paragraphs). */
	private static void drawWrapped(GuiGraphicsExtractor g, String text, float x, float y, float width, float cap) {
		StringBuilder line = new StringBuilder();
		float lineY = y;
		for (String word : text.split(" ")) {
			String tryLine = line.isEmpty() ? word : line + " " + word;
			if (HudText.width(Face.BODY, tryLine, cap) > width && !line.isEmpty()) {
				HudText.draw(g, Face.BODY, line.toString(), x, lineY, cap, TEXT_DIM, Align.LEFT);
				lineY += cap * 1.6f;
				line = new StringBuilder(word);
			} else {
				line = new StringBuilder(tryLine);
			}
		}
		if (!line.isEmpty()) {
			HudText.draw(g, Face.BODY, line.toString(), x, lineY, cap, TEXT_DIM, Align.LEFT);
		}
	}

	/** The roster: role headers with a rule, portraits, the pick framed in orange with its name under it. */
	private void roster(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		List<Card> cards = cards();
		Hero hovered = cardAt(mouseX, mouseY);
		Hero.Role lastRole = null;
		for (int i = 0; i < cards.size(); i++) {
			Card card = cards.get(i);
			Hero hero = card.hero();
			if (hero.role != lastRole) {
				lastRole = hero.role;
				float groupEnd = card.x();
				List<Hero> group = new ArrayList<>();
				for (int j = i; j < cards.size() && cards.get(j).hero().role == lastRole; j++) {
					group.add(cards.get(j).hero());
				}
				groupEnd = card.x() + groupWidth(group);
				String role = Component.translatable("overcraft.role." + lastRole.name().toLowerCase(Locale.ROOT)).getString()
					.toUpperCase(Locale.ROOT);
				Identifier badge = HeroArt.role(lastRole);
				float textX = card.x();
				if (badge != null) {
					image(g, badge, card.x(), ROSTER_TOP - 42, 24, 24, WHITE);
					textX += 32;
				}
				HudText.draw(g, Face.BODY, role, textX, ROSTER_TOP - 23, 16, TEXT, Align.LEFT);
				fill(g, card.x(), ROSTER_TOP - 12, groupEnd - card.x(), 2, 0x66FFFFFF);
			}
			boolean picked = hero == preview;
			float x = card.x();
			float y = card.y() - (picked ? 6 : hero == hovered ? 2 : 0);
			if (picked) {
				// the orange glow round the pick
				outline(g, x - 6, y - 6, PORTRAIT + 12, PORTRAIT + 12, 3, 0x66F99E1A);
				outline(g, x - 3, y - 3, PORTRAIT + 6, PORTRAIT + 6, 3, ORANGE);
			}
			fill(g, x, y, PORTRAIT, PORTRAIT, 0xCC1B2333);
			Identifier portrait = HeroArt.portrait(hero);
			if (portrait != null) {
				image(g, portrait, x, y, PORTRAIT, PORTRAIT, hero.playable ? WHITE : 0xFF6A6F79);
			} else {
				HudText.draw(g, Face.NUMBERS, hero.displayName.substring(0, 1), x + PORTRAIT / 2, y + PORTRAIT / 2 + 18, 36,
					hero.playable ? WHITE : 0xFF7A8294, Align.CENTER);
			}
			if (!hero.playable) {
				fill(g, x, y + PORTRAIT - 20, PORTRAIT, 20, 0xCC0B1118);
				HudText.draw(g, Face.SMALL, Component.translatable("overcraft.select.soon").getString().toUpperCase(Locale.ROOT),
					x + PORTRAIT / 2, y + PORTRAIT - 5, 10, TEXT_DIM, Align.CENTER);
			}
			if (!picked) {
				outline(g, x, y, PORTRAIT, PORTRAIT, 1.5f, hero == hovered ? 0xE6FFFFFF : 0x40FFFFFF);
			}
			if (hero == ClientHero.hero()) {
				// the hero being played now
				fill(g, x + 8, y + PORTRAIT + 4, PORTRAIT - 16, 3, WHITE);
			}
			if (picked) {
				String name = hero.displayName.toUpperCase(Locale.ROOT);
				float nameW = HudText.width(Face.BODY, name, 12) + 16;
				fill(g, x + PORTRAIT / 2 - nameW / 2, y + PORTRAIT + 10, nameW, 22, ORANGE);
				HudText.draw(g, Face.BODY, name, x + PORTRAIT / 2, y + PORTRAIT + 27, 12, 0xFF1A1206, Align.CENTER);
			}
		}
	}

	/** The orange READY button (grey "coming soon" for heroes not playable yet). */
	private void ready(GuiGraphicsExtractor g, float w, int mouseX, int mouseY) {
		float left = w / 2 - READY_W / 2;
		float top = READY_Y - READY_H / 2;
		boolean hover = overReady(mouseX, mouseY);
		if (preview.playable) {
			fill(g, left, top, READY_W, READY_H, hover ? 0xFFFFB13B : ORANGE);
			HudText.draw(g, Face.NUMBERS, Component.translatable("overcraft.select.ready").getString().toUpperCase(Locale.ROOT),
				w / 2, READY_Y + 16, 32, WHITE, Align.CENTER);
		} else {
			fill(g, left, top, READY_W, READY_H, 0xCC3A4152);
			HudText.draw(g, Face.BODY, Component.translatable("overcraft.select.coming_soon").getString().toUpperCase(Locale.ROOT),
				w / 2, READY_Y + 8, 16, TEXT_DIM, Align.CENTER);
		}
	}

	/** The key hints along the bottom, as Overwatch lists them. */
	private void hints(GuiGraphicsExtractor g, float w) {
		float y = 1046;
		keyBox(g, "F1", 106, y - 5, WHITE);
		HudText.draw(g, Face.BODY, Component.translatable("overcraft.select.details").getString().toUpperCase(Locale.ROOT),
			130, y + 2, 13, TEXT, Align.LEFT);
		String back = Component.translatable(ClientHero.hero() == null ? "overcraft.select.back_none" : "overcraft.select.back")
			.getString().toUpperCase(Locale.ROOT);
		HudText.draw(g, Face.BODY, back, w - 90, y + 2, 13, TEXT, Align.RIGHT);
		keyBox(g, "ESC", w - 90 - HudText.width(Face.BODY, back, 13) - 30, y - 5, WHITE);
	}

	/**
	 * How large a hero is drawn against a standing one: Jetpack Cat hovers in a jetpack wider than she's tall, and at a
	 * standing hero's size her thrusters ran off the top and sides (ours, by eye from a screenshot).
	 */
	private static float framing(Hero hero) {
		// Mercy's wings spread 1.7 m and rise over her head; Lifeweaver stands 2.03 m with his back petals over his head
		// (ours, by eye as hers)
		// Ana's showcase stands with her hood up and cape out: Lifeweaver's size kept her whole (ours, by eye)
		// Torbjörn: short and broad, his select pose bent forward with the gun at the camera: at 0.72 he filled the frame (the critic of
		// 385d464; ours, by eye)
		return hero == Hero.TORBJORN ? 0.6f : hero == Hero.JETPACK_CAT ? 0.55f : hero == Hero.MERCY ? 0.78f : hero == Hero.LIFEWEAVER || hero == Hero.ANA || hero == Hero.SOMBRA || hero == Hero.BRIGITTE || hero == Hero.JUNO || hero == Hero.SOJOURN || hero == Hero.PHARAH || hero == Hero.TRACER || hero == Hero.CASSIDY || hero == Hero.JUNKRAT || hero == Hero.TORBJORN || hero == Hero.ILLARI || hero == Hero.ASHE || hero == Hero.WIDOWMAKER || hero == Hero.MOIRA ? 0.72f
			// Sigma floats with his head 2.1 m up and his hands out at his sides (ours, by eye)
			: hero == Hero.SIGMA ? SIGMA_FRAME[0] : hero == Hero.DVA ? DVA_FRAME[0] : 1;
	}

	/**
	 * Sigma's framing and drop: he floats with his head 2.12 m up (his idle's Head bone), so framed as the others (head near
	 * the top, cut at mid-thigh) he is drawn larger and lower (ours, by eye; DevServer "selectframe" sets them).
	 */
	public static final float[] SIGMA_FRAME = {0.62f, 0.85f};
	/** D.Va's: her MEKA, 2.43 m tall and 2.62 m wide with its cannons (ours, by eye; "selectframe dva <framing> <drop>"). */
	public static final float[] DVA_FRAME = {0.42f, 0.55f};

	/** How far a hero's model sits below the middle of its frame: her showcase lifts her out of her seat (ours, by eye). */
	private static float drop(Hero hero) {
		return hero == Hero.JETPACK_CAT ? 0.45f : hero == Hero.SIGMA ? SIGMA_FRAME[1] : hero == Hero.DVA ? DVA_FRAME[1] : MODEL_DROP;
	}

	/** One ability of the kit: the key and the ability (its name, description and icon go by this id). */
	private record Line(String key, String ability) {
	}

	private static List<Line> kit(Hero hero) {
		return switch (hero) {
			case KIRIKO -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "healing_ofuda"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "kunai"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "swift_step"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "protection_suzu"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "kitsune_rush"),
				new Line(Component.translatable("overcraft.key.passive").getString(), "wall_climb"));
			// Overwatch's order: the Sonic Amplifier (its primary fire, on the left button as Kiriko's kunai), Soundwave
			// (the right), the abilities, the ultimate, the passive
			case LUCIO -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "sonic_amplifier"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "soundwave"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "crossfade"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "amp_it_up"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "sound_barrier"),
				new Line(Component.translatable("overcraft.key.passive").getString(), "wall_ride"));
			// Biotic Pawjectiles (her primary fire, on the left button), Frenetic Flight (the right), Lifeline, Purr,
			// Catnapper, the Jetpack
			case JETPACK_CAT -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "biotic_pawjectiles"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "frenetic_flight"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "lifeline"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "purr"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "catnapper"),
				new Line(Component.translatable("overcraft.key.passive").getString(), "jetpack"));
			// Overwatch's order (her data's loadouts): the staff's two beams (left heals, right boosts: Overwatch's own
			// layout), the blaster (1 / 2), Guardian Angel, Resurrect, Flash Heal (Reload), Valkyrie, Angelic Descent
			case MERCY -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "caduceus_staff"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "damage_boost"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.WEAPON_2)), "caduceus_blaster"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "guardian_angel"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "resurrect"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.RELOAD)), "flash_heal"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "valkyrie"),
				new Line(Component.translatable("overcraft.key.passive").getString(), "angelic_descent"));
			// Overwatch's order (his data's loadouts): Healing Blossom (the left button), Thorn Volley (the right), Petal
			// Platform, Life Grip, Rejuvenating Dash (Jump in the air), Tree of Life; no passive (Parting Gift's gone)
			case LIFEWEAVER -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "healing_blossom"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "thorn_volley"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "petal_platform"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "life_grip"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.JUMP)), "rejuvenating_dash"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "tree_of_life"));
			// her data's loadouts in order: the Biotic Rifle (the left button), Take Aim (the right), Sleep Dart, Biotic
			// Grenade, Nano Boost; no passive of her own (Tactician is the sub-role's)
			// her data's loadouts in order: the Machine Pistol (the left button), Hotfix (the right), Cyberspace, Translocator,
			// EMP, Conspirator (her passive)
			// her data's loadouts in order: Rocket Flail (the left button), Barrier Shield (the right) and Shield Bash with it,
			// Whip Shot, Repair Pack, Rally, Inspire (her passive)
			// her data's loadouts in order: Mediblaster (the left button), Pulsar Torpedoes (the right), Glide Boost, Martian
			// Overboots (jump), Hyper Ring, Orbital Ray
			// his data's loadouts in order: Hyperspheres (the left button), Experimental Barrier (the right), Kinetic Grasp,
			// Accretion, Gravitic Flux; no passive of his own (Stalwart is the sub-role's)
			case SIGMA -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "hyperspheres"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "experimental_barrier"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "kinetic_grasp"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "accretion"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "gravitic_flux"));
			// her data's loadouts in order, the mech's then the pilot's: Fusion Cannons (the left button), Defense Matrix (the
			// right), Boosters, Micro Missiles, Self-Destruct; Light Gun (the left), Call Mech; no passive of her own (Initiator
			// is the sub-role's; Eject! is the mech's death)
			case DVA -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "fusion_cannons"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "defense_matrix"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "boosters"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "micro_missiles"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "self_destruct"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "light_gun"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "call_mech"));
			case JUNO -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "mediblaster"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "pulsar_torpedoes"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "glide_boost"),
				new Line(HeroHud.shortKey(net.minecraft.client.Minecraft.getInstance().options.keyJump), "martian_overboots"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "hyper_ring"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "orbital_ray"));
			// her data's loadouts in order: the Railgun (the left button), Charged Shot (the right), Power Slide (its jump on
			// Jump), Disruptor Shot, Overclock; no passive of her own (Sharpshooter is the sub-role's)
			case SOJOURN -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "railgun"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "charged_shot"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "power_slide"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "disruptor_shot"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "overclock"));
			// her data's loadouts: the Rocket Launcher (the left button), Jet Dash (the right), Jump Jet, Concussive Blast, Barrage,
			// Hover Jets (Jump held); no other passive (Recon is the sub-role's)
			case PHARAH -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "rocket_launcher"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "jet_dash"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "jump_jet"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "concussive_blast"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "barrage"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.JUMP)), "hover_jets"));
			// her data's loadouts: the Pulse Pistols (the left button), Blink (Shift or the right), Recall, Pulse Bomb; no other
			// passive (Flanker is the sub-role's)
			case TRACER -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "pulse_pistols"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "blink"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "blink"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "recall"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "pulse_bomb"));
			// his data's loadouts: Peacekeeper (the left button), Fan the Hammer (the right), Combat Roll, Flashbang, Deadeye; no other
			// passive (Sharpshooter is the sub-role's)
			// her data's loadouts: The Viper (the left button), Take Aim (the right), Coach Gun, Dynamite, B.O.B.; no passive of her own
			// (Sharpshooter is the sub-role's)
			case ASHE -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "the_viper"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "take_aim"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "coach_gun"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "dynamite"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "b_o_b"));
			// her data's loadouts: Widow's Kiss (the left button), Take Aim (the right), Grappling Hook, Venom Mine, Infra-Sight; no
			// passive of her own (Sharpshooter is the sub-role's)
			// her data's loadouts: Biotic Grasp (the left button heals, the right drains), Biotic Orb, Fade, Coalescence; no passive of her own
			// (Medic is the sub-role's)
			case MOIRA -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "biotic_grasp"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "secondary_fire"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "fade"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "biotic_orb"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "coalescence"));
			case WIDOWMAKER -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "widow_s_kiss"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "take_aim"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "grappling_hook"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "venom_mine"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "infra_sight"));
			case CASSIDY -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "peacekeeper"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "fan_the_hammer"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "combat_roll"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "flashbang"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "deadeye"));
			// his data's loadouts: the Frag Launcher (the left button), Concussion Mine (Shift; the right button sets it off), Steel Trap,
			// RIP-Tire; Total Mayhem his passive (Specialist is the sub-role's)
			// her data's loadouts: the Solar Rifle (the left button), its healing beam (the right), Outburst, Healing Pylon, Captive Sun;
			// no passive of her own (Survivor is the sub-role's)
			case ILLARI -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "solar_rifle"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "healing_beam"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "outburst"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "healing_pylon"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "captive_sun"));
			case JUNKRAT -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "frag_launcher"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "concussion_mine"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "steel_trap"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "rip_tire"),
				new Line(Component.translatable("overcraft.key.passive").getString(), "total_mayhem"));
			// his data's loadouts: the Rivet Gun (the left button; the right its alt), the Forge Hammer (weapon 2), Deploy Turret,
			// Overload, Molten Core (Specialist is the sub-role's)
			case TORBJORN -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "rivet_gun"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.WEAPON_2)), "forge_hammer"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "deploy_turret"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "overload"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "molten_core"));
			case BRIGITTE -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "rocket_flail"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "barrier_shield"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "shield_bash"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "whip_shot"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "repair_pack"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "rally"),
				new Line(Component.translatable("overcraft.key.passive").getString(), "inspire"));
			case SOMBRA -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "machine_pistol"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "hotfix"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "cyberspace"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "translocator"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "emp"),
				new Line(Component.translatable("overcraft.key.passive").getString(), "conspirator"));
			case ANA -> List.of(
				new Line(HeroHud.shortKey(HeroControls.get(Action.SECONDARY_FIRE)), "biotic_rifle"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.PRIMARY_FIRE)), "take_aim"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_1)), "sleep_dart"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ABILITY_2)), "biotic_grenade"),
				new Line(HeroHud.shortKey(HeroControls.get(Action.ULTIMATE)), "nano_boost"));
			default -> List.of();
		};
	}
}
