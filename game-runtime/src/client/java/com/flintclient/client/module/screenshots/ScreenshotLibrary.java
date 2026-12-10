package com.flintclient.client.module.screenshots;

import com.flintclient.client.FlintClient;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * Reads the profile's real PNG and JPEG screenshots (the {@code screenshots} folder Minecraft saves F2 captures to).
 * Listing and decoding happen off the render thread; images are scaled down to the size they're shown
 * at, so the gallery never holds full-size screenshots in GPU memory.
 *
 * <p>With the {@code decodeExecutor} module, decodes run one at a time on TGGClient's own low-priority
 * thread instead of Minecraft's shared worker pool (which also builds chunk meshes). The thread is made
 * on first use and ends after half a minute with nothing to do.
 */
public final class ScreenshotLibrary {
	private static final long DECODER_IDLE_SECONDS = 30;
	/** Reject corrupt or extreme images before NativeImage allocates their decoded pixel buffer. */
	private static final long MAX_SCREENSHOT_BYTES = 256L * 1024 * 1024;
	private static final long MAX_SCREENSHOT_PIXELS = 24_000_000L;
	private static final int MAX_SCREENSHOT_SIDE = 16_384;
	private static boolean ownDecoder;
	private static @Nullable ThreadPoolExecutor decoder;

	public record Shot(Path path, long modified, long size) {
		public String name() {
			return path.getFileName().toString();
		}
	}

	private ScreenshotLibrary() {
	}

	/** Decodes on TGGClient's own thread (the {@code decodeExecutor} module). Set once at start-up. */
	public static void useOwnDecoder(boolean on) {
		ownDecoder = on;
	}

	public static Path folder() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
	}

	/** PNG and JPEG screenshots, newest first. */
	public static CompletableFuture<List<Shot>> list() {
		return CompletableFuture.supplyAsync(() -> {
			Path folder = folder();
			if (!Files.isDirectory(folder)) {
				return List.<Shot>of();
			}
			List<Shot> shots = new ArrayList<>();
			try (Stream<Path> files = Files.list(folder)) {
				files.filter(p -> {
					String name = p.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
					return (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"))
						&& !Files.isSymbolicLink(p) && Files.isRegularFile(p);
				})
					.forEach(p -> {
						try {
							long size = Files.size(p);
							if (size <= MAX_SCREENSHOT_BYTES) shots.add(new Shot(p, Files.getLastModifiedTime(p).toMillis(), size));
						} catch (IOException ignored) {
							// A file that vanished while listing is simply skipped.
						}
					});
			} catch (IOException e) {
				FlintClient.LOGGER.warn("Couldn't list screenshots", e);
			}
			shots.sort(Comparator.comparingLong(Shot::modified).reversed());
			return shots;
		}, Util.ioPool());
	}

	/**
	 * Decodes a screenshot and scales it for a {@code boxW}×{@code boxH}-pixel box: {@code cover} fills the
	 * box exactly (cropping the overflowing side evenly), otherwise it fits inside (never enlarged).
	 * Corners are rounded to {@code radius} px in the image's own alpha, so it sits cleanly on any
	 * background. The returned image is owned by the caller; {@code size[0..1]} gets the original size.
	 * {@code wanted} is asked just before decoding starts: when it says no, nothing is read and the
	 * result is null.
	 */
	public static CompletableFuture<@Nullable NativeImage> load(Path path, int boxW, int boxH, boolean cover, int radius, int[] size, BooleanSupplier wanted) {
		return CompletableFuture.supplyAsync(() -> {
			if (!wanted.getAsBoolean()) {
				return null;
			}
			try {
				validateImage(path);
			} catch (IOException e) {
				throw new IllegalStateException("Screenshot is invalid or too large: " + path.getFileName(), e);
			}
			try (InputStream in = Files.newInputStream(path); NativeImage full = NativeImage.read(in)) {
				size[0] = full.getWidth();
				size[1] = full.getHeight();
				NativeImage out;
				if (cover) {
					float scale = Math.max(boxW / (float) full.getWidth(), boxH / (float) full.getHeight());
					int cropW = Math.min(full.getWidth(), Math.round(boxW / scale));
					int cropH = Math.min(full.getHeight(), Math.round(boxH / scale));
					out = downscale(full, (full.getWidth() - cropW) / 2, (full.getHeight() - cropH) / 2, cropW, cropH, boxW, boxH);
				} else {
					float fit = Math.min(1.0F, Math.min(boxW / (float) full.getWidth(), boxH / (float) full.getHeight()));
					int w = Math.max(1, Math.round(full.getWidth() * fit));
					int h = Math.max(1, Math.round(full.getHeight() * fit));
					out = downscale(full, 0, 0, full.getWidth(), full.getHeight(), w, h);
				}
				roundCorners(out, radius);
				return out;
			} catch (IOException e) {
				throw new IllegalStateException("Couldn't read " + path.getFileName(), e);
			}
		}, decodeExecutor());
	}

	/** Checks PNG/JPEG dimensions and file size before passing the image to Minecraft's native decoder. */
	static void validateImage(Path path) throws IOException {
		long bytes = Files.size(path);
		if (bytes < 4 || bytes > MAX_SCREENSHOT_BYTES) {
			throw new IOException("file size outside screenshot limits");
		}
		try (java.io.DataInputStream in = new java.io.DataInputStream(Files.newInputStream(path))) {
			int first = in.readUnsignedByte();
			int second = in.readUnsignedByte();
			if (first == 0x89 && second == 'P') {
				byte[] header = new byte[24];
				header[0] = (byte) first;
				header[1] = (byte) second;
				in.readFully(header, 2, 22);
				byte[] signature = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
				for (int i = 0; i < signature.length; i++) {
					if (header[i] != signature[i]) throw new IOException("not a PNG image");
				}
				if (pngInt(header, 8) != 13 || header[12] != 'I' || header[13] != 'H' || header[14] != 'D' || header[15] != 'R') {
					throw new IOException("invalid PNG header");
				}
				checkDimensions(Integer.toUnsignedLong(pngInt(header, 16)), Integer.toUnsignedLong(pngInt(header, 20)));
			} else if (first == 0xFF && second == 0xD8) {
				validateJpeg(in);
			} else {
				throw new IOException("not a PNG or JPEG image");
			}
		}
	}

	private static void validateJpeg(java.io.DataInputStream in) throws IOException {
		long metadataBytes = 0;
		for (int segments = 0; segments < 4096; segments++) {
			int prefix = in.readUnsignedByte();
			if (prefix != 0xFF) throw new IOException("invalid JPEG marker");
			int marker;
			do {
				marker = in.readUnsignedByte();
			} while (marker == 0xFF);
			if (marker == 0xD9 || marker == 0xDA) throw new IOException("JPEG has no frame dimensions");
			if (marker == 0x01 || marker >= 0xD0 && marker <= 0xD7) continue;
			int length = in.readUnsignedShort();
			if (length < 2) throw new IOException("invalid JPEG segment length");
			if (isJpegFrame(marker)) {
				if (length < 8) throw new IOException("invalid JPEG frame header");
				in.readUnsignedByte(); // sample precision
				long height = in.readUnsignedShort();
				long width = in.readUnsignedShort();
				checkDimensions(width, height);
				return;
			}
			metadataBytes += length;
			if (metadataBytes > 8L * 1024 * 1024) throw new IOException("excessive JPEG metadata");
			in.skipNBytes(length - 2L);
		}
		throw new IOException("too many JPEG segments");
	}

	private static boolean isJpegFrame(int marker) {
		return marker >= 0xC0 && marker <= 0xC3 || marker >= 0xC5 && marker <= 0xC7 || marker >= 0xC9 && marker <= 0xCB
			|| marker >= 0xCD && marker <= 0xCF;
	}

	private static void checkDimensions(long width, long height) throws IOException {
		if (width == 0 || height == 0 || width > MAX_SCREENSHOT_SIDE || height > MAX_SCREENSHOT_SIDE
			|| width > MAX_SCREENSHOT_PIXELS / height) {
			throw new IOException("image dimensions exceed screenshot limits");
		}
	}

	private static int pngInt(byte[] bytes, int offset) {
		return (bytes[offset] & 255) << 24 | (bytes[offset + 1] & 255) << 16 | (bytes[offset + 2] & 255) << 8 | bytes[offset + 3] & 255;
	}

	/** Render thread (where decodes are requested). */
	private static Executor decodeExecutor() {
		if (!ownDecoder) {
			return Util.backgroundExecutor();
		}
		if (decoder == null) {
			decoder = new ThreadPoolExecutor(1, 1, DECODER_IDLE_SECONDS, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), runnable -> {
				Thread thread = new Thread(runnable, "TGGClient screenshot decoder");
				thread.setDaemon(true);
				thread.setPriority(Thread.MIN_PRIORITY);
				return thread;
			});
			decoder.allowCoreThreadTimeOut(true);
		}
		return decoder;
	}

	/** Fades the four corners outside a radius-{@code r} arc to transparent (antialiased). */
	private static void roundCorners(NativeImage image, int r) {
		int w = image.getWidth();
		int h = image.getHeight();
		r = Math.min(r, Math.min(w, h) / 2);
		for (int py = 0; py < r; py++) {
			for (int px = 0; px < r; px++) {
				float dx = r - (px + 0.5F);
				float dy = r - (py + 0.5F);
				float coverage = Math.clamp(0.5F - ((float) Math.sqrt(dx * dx + dy * dy) - r), 0.0F, 1.0F);
				if (coverage >= 1.0F) {
					continue;
				}
				for (int[] at : new int[][] {{px, py}, {w - 1 - px, py}, {px, h - 1 - py}, {w - 1 - px, h - 1 - py}}) {
					int argb = image.getPixel(at[0], at[1]);
					image.setPixel(at[0], at[1], (Math.round((argb >>> 24) * coverage) << 24) | (argb & 0xFFFFFF));
				}
			}
		}
	}

	/** Box-filter downscale of a source region (averages every source pixel under each target pixel). */
	private static NativeImage downscale(NativeImage src, int sx0, int sy0, int sw, int sh, int w, int h) {
		NativeImage out = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++) {
			int y0 = sy0 + (int) ((long) y * sh / h);
			int y1 = Math.max(y0 + 1, sy0 + (int) ((long) (y + 1) * sh / h));
			for (int x = 0; x < w; x++) {
				int x0 = sx0 + (int) ((long) x * sw / w);
				int x1 = Math.max(x0 + 1, sx0 + (int) ((long) (x + 1) * sw / w));
				long r = 0;
				long g = 0;
				long b = 0;
				int n = 0;
				for (int sy = y0; sy < y1; sy++) {
					for (int sx = x0; sx < x1; sx++) {
						int argb = src.getPixel(sx, sy);
						r += (argb >> 16) & 255;
						g += (argb >> 8) & 255;
						b += argb & 255;
						n++;
					}
				}
				out.setPixel(x, y, 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n));
			}
		}
		return out;
	}
}
