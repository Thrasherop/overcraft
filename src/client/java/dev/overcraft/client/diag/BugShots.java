package dev.overcraft.client.diag;

import com.mojang.blaze3d.platform.NativeImage;
import dev.overcraft.Overcraft;
import dev.overcraft.diag.BugReportShotPayload;
import dev.overcraft.diag.BugReports;
import dev.overcraft.diag.Diag;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * The screenshots /bugreport offers (owner, #193: "should ask to send a screenshot", "multiple screenshots if they want that"): the
 * game as it looked when the command landed, then the newest ones in the player's screenshots folder. Only the ones they pick
 * leave their computer, as JPEGs without the file's name. The list is the render thread's; reading and packing are not.
 */
final class BugShots {
	/** How many of the folder's newest are offered, beside the one of this moment. */
	private static final int RECENT = 7;
	private static final int THUMB_W = 216, THUMB_H = 120;
	private static final int SENT_W = 1920, SENT_H = 1080;

	static final class Shot {
		/** Null: this moment's, held in memory. */
		final @Nullable Path file;
		final long taken;
		final Identifier thumb;
		int width, height;
		int @Nullable [] pixels;
		/** When it was picked (1 first), 0 not. */
		int picked;

		private Shot(@Nullable Path file, long taken, Identifier thumb) {
			this.file = file;
			this.taken = taken;
			this.thumb = thumb;
		}
	}

	private static final List<Shot> SHOTS = new ArrayList<>();
	private static int nextThumb, round;
	/** The places the book has for them. */
	private static int places = RECENT + 1;

	private BugShots() {
	}

	/** A server from before screenshots (0.3.143 and older) takes the report without them. */
	static boolean offered() {
		return ClientPlayNetworking.canSend(BugReportShotPayload.TYPE);
	}

	static List<Shot> list() {
		return SHOTS;
	}

	static void places(Minecraft mc, int count) {
		places = count;
		trim(mc);
	}

	/** More than there's room for (a book opened again finds newer ones): the oldest not picked go, so every picked one stays in sight. */
	private static void trim(Minecraft mc) {
		for (int i = SHOTS.size() - 1; i > 0 && SHOTS.size() > places; i--) {
			if (SHOTS.get(i).picked == 0) {
				mc.getTextureManager().release(SHOTS.remove(i).thumb);
			}
		}
	}

	static List<Shot> picked() {
		return SHOTS.stream().filter(s -> s.picked > 0).sorted(Comparator.comparingInt(s -> s.picked)).toList();
	}

	static void toggle(Shot shot) {
		if (shot.picked > 0) {
			int was = shot.picked;
			shot.picked = 0;
			SHOTS.stream().filter(s -> s.picked > was).forEach(s -> s.picked--);
		} else if (picked().size() < BugReports.MAX_SHOTS) {
			shot.picked = picked().size() + 1;
		}
	}

	/** The book opens: {@code fresh} is a new report, else a started one is picked up again and keeps its moment and its picks. */
	static void begin(Minecraft mc, boolean fresh) {
		if (!offered()) {
			return;
		}
		if (fresh || SHOTS.isEmpty()) {
			clear(mc);
			int now = round;
			long at = System.currentTimeMillis();
			Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> add(mc, now, null, at, image));
		}
		int now = round;
		Path folder = mc.gameDirectory.toPath().resolve(Screenshot.SCREENSHOT_DIR);
		List<Path> have = SHOTS.stream().map(s -> s.file).filter(f -> f != null).toList();
		Util.ioPool().execute(() -> {
			for (Path file : newest(folder)) {
				if (!have.contains(file)) {
					try {
						add(mc, now, file, Files.getLastModifiedTime(file).toMillis(), NativeImage.read(Files.readAllBytes(file)));
					} catch (IOException | RuntimeException e) {
						Diag.line("C", "BUGREPORT couldn't read a screenshot: " + e);
					}
				}
			}
		});
	}

	static void clear(Minecraft mc) {
		round++;
		SHOTS.forEach(s -> mc.getTextureManager().release(s.thumb));
		SHOTS.clear();
	}

	private static List<Path> newest(Path folder) {
		if (!Files.isDirectory(folder)) {
			return List.of();
		}
		try (Stream<Path> files = Files.list(folder)) {
			return files.filter(f -> f.getFileName().toString().endsWith(".png"))
				.sorted(Comparator.comparingLong((Path f) -> f.toFile().lastModified()).reversed()).limit(RECENT).toList();
		} catch (IOException e) {
			return List.of();
		}
	}

	/** Any thread: the picture shrunk to a thumbnail, then onto the list. Closes {@code image}. */
	private static void add(Minecraft mc, int from, @Nullable Path file, long taken, NativeImage image) {
		Shot shot;
		NativeImage small = new NativeImage(THUMB_W, THUMB_H, false);
		try (image) {
			int w = image.getWidth(), h = image.getHeight();
			// the middle of it, in the thumbnail's shape
			int cutW = Math.min(w, h * THUMB_W / THUMB_H), cutH = Math.min(h, w * THUMB_H / THUMB_W);
			image.resizeSubRectTo((w - cutW) / 2, (h - cutH) / 2, cutW, cutH, small);
			shot = new Shot(file, taken, Overcraft.id("bug_shot_" + Integer.toHexString(System.identityHashCode(small)) + "_" + taken));
			if (file == null) {
				shot.width = w;
				shot.height = h;
				shot.pixels = image.getPixels();
			}
		}
		mc.execute(() -> {
			if (from != round) {
				small.close();
				return;
			}
			mc.getTextureManager().register(shot.thumb, new DynamicTexture(() -> "Bug report screenshot " + nextThumb++, small));
			SHOTS.add(shot);
			SHOTS.sort(Comparator.comparing((Shot s) -> s.file != null).thenComparing(s -> -s.taken));
			trim(mc);
		});
	}

	/** Off the render thread: the picture as it's sent, at most 1920x1080 and {@link BugReports#MAX_SHOT}; empty if it can't be read. */
	static byte[] jpeg(Shot shot) {
		try {
			int w = shot.width, h = shot.height;
			int[] pixels = shot.pixels;
			if (shot.file != null) {
				try (NativeImage image = NativeImage.read(Files.readAllBytes(shot.file))) {
					w = image.getWidth();
					h = image.getHeight();
					pixels = image.getPixels();
				}
			}
			return jpeg(pixels, w, h);
		} catch (IOException | RuntimeException e) {
			Diag.line("C", "BUGREPORT couldn't pack a screenshot: " + e);
			return new byte[0];
		}
	}

	private static byte[] jpeg(int[] argb, int w, int h) throws IOException {
		BufferedImage full = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		full.setRGB(0, 0, w, h, argb, 0, w);
		double scale = Math.min(1, Math.min((double) SENT_W / w, (double) SENT_H / h));
		BufferedImage out = full;
		if (scale < 1) {
			out = new BufferedImage(Math.max(1, (int) (w * scale)), Math.max(1, (int) (h * scale)), BufferedImage.TYPE_INT_RGB);
			Graphics2D g = out.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.drawImage(full, 0, 0, out.getWidth(), out.getHeight(), null);
			g.dispose();
		}
		ImageIO.setUseCache(false);
		for (float quality = 0.85f; ; quality -= 0.2f) {
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
			try (var stream = ImageIO.createImageOutputStream(bytes)) {
				writer.setOutput(stream);
				ImageWriteParam how = writer.getDefaultWriteParam();
				how.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
				how.setCompressionQuality(quality);
				writer.write(null, new IIOImage(out, null, null), how);
			} finally {
				writer.dispose();
			}
			if (bytes.size() <= BugReports.MAX_SHOT) {
				return bytes.toByteArray();
			}
			if (quality < 0.3f) {
				throw new IOException("too big: " + bytes.size());
			}
		}
	}
}
