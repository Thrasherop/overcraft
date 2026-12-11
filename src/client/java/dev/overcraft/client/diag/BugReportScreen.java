package dev.overcraft.client.diag;

import dev.overcraft.diag.BugReports;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.network.chat.Component;

/**
 * /bugreport's book: Minecraft's book page with one box to type in, that scrolls instead of turning pages. Send and Cancel end
 * the report; Escape, a death or anything else that closes it keeps what was typed for the next /bugreport. The game goes on
 * behind it.
 */
public final class BugReportScreen extends Screen {
	private static final int BLACK = 0xFF000000, GREY = 0xFF6B6357;
	private static final int PAGE = 192;
	private static final Component HEADING = Component.literal("What went wrong?");
	/** Typed and not sent: it outlives the screen (and a disconnect). */
	private static String draft = "";

	private static final int TILE_W = 54, TILE_H = 30, SHOTS_Y = 37, SHOT_ROWS = 4, PICKED = 0xFF6BE36B;

	private final int id;
	private boolean done;

	BugReportScreen(int id) {
		super(Component.literal("Bug report"));
		this.id = id;
	}

	private int left() {
		return (width - PAGE) / 2;
	}

	/** The screenshots go beside the page (its picture ends 24 short of its 192), one or two across as there's room. */
	private int shotsX() {
		return left() + 174;
	}

	private int shotColumns() {
		return width - shotsX() >= 2 * (TILE_W + 4) + 2 ? 2 : 1;
	}

	private int shotsWidth() {
		return Math.max(shotColumns() * (TILE_W + 4), font.width(shotsHeading()) + 4);
	}

	private String shotsHeading() {
		return shotColumns() == 2 ? "Add screenshots?" : "Screenshots?";
	}

	private int shotRows() {
		return Math.clamp(Math.ceilDiv(BugShots.list().size(), shotColumns()), 1, SHOT_ROWS);
	}

	/** One place for a screenshot: whichever is there, as they finish loading behind the book. */
	private final class Tile extends net.minecraft.client.gui.components.AbstractButton {
		private final int place;

		Tile(int place, int x, int y) {
			super(x, y, TILE_W, TILE_H, Component.literal("Screenshot " + (place + 1)));
			this.place = place;
		}

		private BugShots.Shot shot() {
			return place < BugShots.list().size() ? BugShots.list().get(place) : null;
		}

		/** The cursor stays in the book: a click here doesn't stop the typing. */
		@Override
		public boolean shouldTakeFocusAfterInteraction() {
			return false;
		}

		@Override
		public void onPress(net.minecraft.client.input.InputWithModifiers input) {
			if (shot() != null) {
				BugShots.toggle(shot());
			}
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
			BugShots.Shot shot = shot();
			if (shot == null) {
				return;
			}
			graphics.blit(RenderPipelines.GUI_TEXTURED, shot.thumb, getX(), getY(), 0, 0, TILE_W, TILE_H, 1, 1, 1, 1);
			String when = shot.file == null ? "now" : ago(System.currentTimeMillis() - shot.taken);
			graphics.fill(getX(), getY() + TILE_H - 10, getX() + font.width(when) + 4, getY() + TILE_H, 0xA0000000);
			graphics.text(font, when, getX() + 2, getY() + TILE_H - 9, 0xFFFFFFFF);
			if (shot.picked > 0) {
				graphics.outline(getX() - 1, getY() - 1, TILE_W + 2, TILE_H + 2, PICKED);
				graphics.outline(getX(), getY(), TILE_W, TILE_H, PICKED);
				graphics.fill(getX() + TILE_W - 11, getY(), getX() + TILE_W, getY() + 11, PICKED);
				graphics.text(font, String.valueOf(shot.picked), getX() + TILE_W - 8, getY() + 2, BLACK, false);
			} else if (isHoveredOrFocused()) {
				graphics.outline(getX(), getY(), TILE_W, TILE_H, 0xFFFFFFFF);
			}
		}

		@Override
		protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput output) {
			defaultButtonNarrationText(output);
		}
	}

	private static String ago(long ms) {
		long minutes = Math.max(1, ms / 60_000);
		return minutes < 60 ? minutes + "m ago" : minutes < 24 * 60 ? minutes / 60 + "h ago" : minutes / (24 * 60) + "d ago";
	}

	@Override
	protected void init() {
		MultiLineEditBox box = MultiLineEditBox.builder()
			.setShowDecorations(false)
			.setShowBackground(false)
			.setTextColor(BLACK)
			.setCursorColor(BLACK)
			.setTextShadow(false)
			.setX(left() + 31)
			.setY(30)
			// 12 lines, its 4 px padding and the clip's 1: scrolled to the end, the top line is whole. The scroll bar stays on the page
			.build(font, 115, 113, HEADING);
		box.setCharacterLimit(BugReports.MAX_TEXT);
		box.setValue(draft, true);
		box.setValueListener(value -> draft = value);
		addRenderableWidget(box);
		setInitialFocus(box);
		// four rows end above Send, which reaches under them
		BugShots.places(minecraft, SHOT_ROWS * shotColumns());
		for (int i = 0; BugShots.offered() && i < SHOT_ROWS * shotColumns(); i++) {
			addRenderableWidget(new Tile(i, shotsX() + i % shotColumns() * (TILE_W + 4), SHOTS_Y + i / shotColumns() * (TILE_H + 4)));
		}
		addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> end(true)).pos(width / 2 - 100, PAGE + 4).width(98).build());
		addRenderableWidget(Button.builder(Component.literal("Send"), b -> end(false)).pos(width / 2 + 2, PAGE + 4).width(98).build());
	}

	private void end(boolean cancelled) {
		done = true;
		ClientBugReport.sendText(id, cancelled, cancelled ? "" : draft);
		draft = "";
		minecraft.gui.setScreen(null);
	}

	/** Escape: an empty book is a cancel; a started one is kept. */
	@Override
	public void onClose() {
		if (draft.isBlank() && BugShots.picked().isEmpty()) {
			end(true);
		} else {
			minecraft.gui.setScreen(null);
		}
	}

	@Override
	public void removed() {
		super.removed();
		if (!done && (!draft.isBlank() || !BugShots.picked().isEmpty()) && minecraft.player != null) {
			minecraft.player.sendSystemMessage(Component.literal("Your bug report isn't sent yet. Type /bugreport to finish it."));
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		graphics.text(font, HEADING, left() + 35, 18, BLACK, false);
		graphics.text(font, "Your game's log is", left() + 35, 144, GREY, false);
		graphics.text(font, "sent with this.", left() + 35, 153, GREY, false);
		if (!BugShots.offered()) {
			return;
		}
		graphics.fill(shotsX() - 4, 10, shotsX() + shotsWidth(), SHOTS_Y + shotRows() * (TILE_H + 4), 0xB0000000);
		graphics.text(font, shotsHeading(), shotsX(), 14, 0xFFFFFFFF);
		int picked = BugShots.picked().size();
		graphics.text(font, picked == 0 ? "Click to pick" : picked + " picked" + (picked == BugReports.MAX_SHOTS ? " (max)" : ""), shotsX(), 24,
			picked == 0 ? 0xFFB8B8B8 : PICKED);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BookViewScreen.BOOK_LOCATION, left(), 2, 0, 0, PAGE, PAGE, 256, 256);
	}
}
