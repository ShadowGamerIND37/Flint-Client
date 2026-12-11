package com.flintclient.client.module.screenshots;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScreenshotLibraryTest {
	@Test
	void validatesPngAndJpegDimensions(@TempDir Path root) throws Exception {
		Path file = root.resolve("valid.png");
		Files.write(file, header(3840, 2160));
		assertDoesNotThrow(() -> ScreenshotLibrary.validateImage(file));

		Path jpeg = root.resolve("valid.jpg");
		Files.write(jpeg, jpegFrame(3840, 2160));
		assertDoesNotThrow(() -> ScreenshotLibrary.validateImage(jpeg));
	}

	@Test
	void rejectsInvalidAndUnreasonablyLargeImagesBeforeDecode(@TempDir Path root) throws Exception {
		Path file = root.resolve("invalid.png");
		Files.write(file, header(0, 1080));
		assertThrows(IOException.class, () -> ScreenshotLibrary.validateImage(file));

		Files.write(file, header(16_384, 16_384));
		assertThrows(IOException.class, () -> ScreenshotLibrary.validateImage(file));

		Files.write(file, new byte[24]);
		assertThrows(IOException.class, () -> ScreenshotLibrary.validateImage(file));
	}

	private static byte[] jpegFrame(int width, int height) {
		return ByteBuffer.allocate(15).order(ByteOrder.BIG_ENDIAN)
			.put(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xC0})
			.putShort((short) 11).put((byte) 8).putShort((short) height).putShort((short) width)
			.put(new byte[] {1, 1, 0x11, 0}).array();
	}

	private static byte[] header(int width, int height) {
		return ByteBuffer.allocate(24).order(ByteOrder.BIG_ENDIAN)
			.put(new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10})
			.putInt(13)
			.put(new byte[] {'I', 'H', 'D', 'R'})
			.putInt(width)
			.putInt(height)
			.array();
	}
}
