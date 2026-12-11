package dev.overcraft.client.diag;

import dev.overcraft.diag.BugReports;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.renderer.RenderPipelines;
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

	private final int id;
	private boolean done;

	BugReportScreen(int id) {
		super(Component.literal("Bug report"));
		this.id = id;
	}

	private int left() {
		return (width - PAGE) / 2;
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
		if (draft.isBlank()) {
			end(true);
		} else {
			minecraft.gui.setScreen(null);
		}
	}

	@Override
	public void removed() {
		super.removed();
		if (!done && !draft.isBlank() && minecraft.player != null) {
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
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BookViewScreen.BOOK_LOCATION, left(), 2, 0, 0, PAGE, PAGE, 256, 256);
	}
}
