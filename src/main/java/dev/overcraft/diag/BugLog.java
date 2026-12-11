package dev.overcraft.diag;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** The player's log as it travels with a bug report: what's private taken out, gzipped, and unpacked with a ceiling. */
public final class BugLog {
	/** Gzipped, at most: what the server takes from one player for one report. */
	public static final int MAX_PACKED = 1024 * 1024;
	/** Unpacked, at most: a small file can unpack to gigabytes, so the server stops here. */
	public static final int MAX_TEXT = 8 * 1024 * 1024;
	/** "C:\Users\Some Name\", "/home/name/", "/Users/name/": the account's name on the player's computer. */
	private static final Pattern HOME = Pattern.compile("(?i)([a-z]:[\\\\/]+users[\\\\/]+|/home/|/users/)(?:[^\\\\/:*?\"<>|\\r\\n]+(?=[\\\\/])|[^\\\\/\\s:*?\"<>|]+)");
	private static final Pattern IPV4 = Pattern.compile("(?<![\\d.]|java )(?!127[.])\\d{1,3}(?:\\.\\d{1,3}){3}(?![\\d.]*\\d)");
	private static final Pattern IPV6 = Pattern.compile("(?i)(?<![\\w:])(?:[0-9a-f]{1,4}:){4,7}[0-9a-f:]*[0-9a-f](?![\\w:])");

	private BugLog() {
	}

	/** The computer's account name and any network addresses, out: the log leaves the player's computer. */
	public static String redact(String text) {
		text = HOME.matcher(text).replaceAll("$1<user>");
		text = IPV4.matcher(text).replaceAll("<ip>");
		return IPV6.matcher(text).replaceAll("<ip>");
	}

	public static byte[] pack(String text) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (GZIPOutputStream gz = new GZIPOutputStream(out)) {
			gz.write(text.getBytes(StandardCharsets.UTF_8));
		}
		return out.toByteArray();
	}

	/** Unpacked, cut off (and saying so) past {@code max} bytes. */
	public static String unpack(byte[] packed, int max) throws IOException {
		try (GZIPInputStream gz = new GZIPInputStream(new ByteArrayInputStream(packed))) {
			byte[] text = gz.readNBytes(max);
			boolean more = gz.read() >= 0;
			return new String(text, StandardCharsets.UTF_8) + (more ? "\n(cut off at " + max + " bytes)\n" : "");
		}
	}
}
