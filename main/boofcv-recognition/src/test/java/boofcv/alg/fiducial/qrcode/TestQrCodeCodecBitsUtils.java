/*
 * Copyright (c) 2026, Peter Abeles. All Rights Reserved.
 *
 * This file is part of BoofCV (http://boofcv.org).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package boofcv.alg.fiducial.qrcode;

import boofcv.testing.BoofStandardJUnit;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class TestQrCodeCodecBitsUtils extends BoofStandardJUnit {

	@Test void checkAlphaNumericLookUpTable() {
		assertEquals(45, QrCodeCodecBitsUtils.ALPHANUMERIC.length());
	}

	@Test void alphanumericToValues() {
		byte[] found = QrCodeCodecBitsUtils.alphanumericToValues("14AE%*+-./:");
		byte[] expected = new byte[]{1, 4, 10, 14, 38, 39, 40, 41, 42, 43, 44};

		assertArrayEquals(expected, found);
	}

	@Test void valueToAlphanumeric() {
		byte[] input = new byte[]{1, 4, 10, 14, 38, 39, 40, 41, 42, 43, 44};
		String expected = "14AE%*+-./:";
		for (int i = 0; i < input.length; i++) {
			char c = QrCodeCodecBitsUtils.valueToAlphanumeric(input[i]);
			assertEquals(expected.charAt(i), c);
		}
	}

	/// Tell it to encode a raw byte array and see if it does it correctly. No hints
	@Test void binaryAutoEncoding() {
		checkBinaryBytes(255, null);
	}

	/// Tell it that it should use raw bytes
	@Test void binaryBytesHint() {
		// reduce the number of values so that UTF-8 is still an option, and it will modify the byte
		// values unless you force it into raw mode
		checkBinaryBytes(150, EciEncoding.BINARY);
	}

	/// ISO 8859-1 text where the last byte looks like the start of a multibyte UTF-8 character
	@Test void decodeByte_ISO8859_1_endsWithAccent() {
		QrCodeCodecBitsUtils alg = decodeBytes("Café".getBytes(StandardCharsets.ISO_8859_1));
		assertEquals(EciEncoding.ISO8859_1, alg.selectedByteEncoding);
		assertEquals("Café", alg.workString.toString());
	}

	/// The last character in UTF-8 text is clipped. Everything before it should still be decoded
	@Test void decodeByte_UTF8_clippedLastCharacter() {
		// 2, 3, and 4 byte characters
		for (String text : new String[]{"éß", "日本語", "abc日語def木", "😀😀"}) {
			byte[] complete = text.getBytes(StandardCharsets.UTF_8);
			String expected = text.substring(0, text.offsetByCodePoints(text.length(), -1));
			int validBytes = expected.getBytes(StandardCharsets.UTF_8).length;

			for (int length = complete.length - 1; length > validBytes; length--) {
				QrCodeCodecBitsUtils alg = decodeBytes(Arrays.copyOf(complete, length));
				assertEquals(EciEncoding.UTF8, alg.selectedByteEncoding);
				// Java replaces the clipped character with U+FFFD
				assertEquals(expected + "\uFFFD", alg.workString.toString());
			}
		}
	}

	/// Without a complete multibyte character there's no evidence that it's UTF-8 and the default is used
	@Test void decodeByte_UTF8_clippedOnlyMultibyte() {
		byte[] complete = "Café".getBytes(StandardCharsets.UTF_8);
		QrCodeCodecBitsUtils alg = decodeBytes(Arrays.copyOf(complete, complete.length - 1));
		assertEquals(EciEncoding.ISO8859_1, alg.selectedByteEncoding);
		assertEquals("CafÃ", alg.workString.toString());
	}

	/// Some software incorrectly encodes UTF-16 surrogates as UTF-8. The other characters should be preserved
	@Test void decodeByte_UTF8_surrogates() {
		// 日本, 😀 as two surrogates, 語
		byte[] data = {(byte)0xE6, (byte)0x97, (byte)0xA5, (byte)0xE6, (byte)0x9C, (byte)0xAC,
				(byte)0xED, (byte)0xA0, (byte)0xBD, (byte)0xED, (byte)0xB8, (byte)0x80,
				(byte)0xE8, (byte)0xAA, (byte)0x9E};
		QrCodeCodecBitsUtils alg = decodeBytes(data);
		assertEquals(EciEncoding.UTF8, alg.selectedByteEncoding);
		assertEquals("日本語", alg.workString.toString().replace("\uFFFD", ""));
	}

	private static QrCodeCodecBitsUtils decodeBytes( byte[] data ) {
		var packed = new PackedBits8();
		QrCodeCodecBitsUtils.encodeBytes(data, data.length, 8, packed);
		var alg = new QrCodeCodecBitsUtils(null, EciEncoding.ISO8859_1);
		assertTrue(alg.decodeByte(packed, 0, 8) >= 0);
		return alg;
	}

	void checkBinaryBytes( int length, @Nullable String forceEncoding ) {
		// encode fewer values so that it could possibly be UTF-8 without the hint
		byte[] data = new byte[length];
		for (int i = 0; i < data.length; i++) {
			data[i] = (byte)i;
		}

		var packed = new PackedBits8();
		QrCodeCodecBitsUtils.encodeBytes(data, data.length, 8, packed);
		var alg = new QrCodeCodecBitsUtils(forceEncoding, EciEncoding.ISO8859_1);

		alg.decodeByte(packed, 0, 8);

		if (forceEncoding != null)
			assertEquals(forceEncoding, alg.selectedByteEncoding);
		else
			assertEquals(EciEncoding.ISO8859_1, alg.selectedByteEncoding);
		String found = alg.workString.toString();
		assertEquals(data.length, found.length());
		for (int i = 0; i < data.length; i++) {
			assertEquals(data[i], (byte)found.charAt(i));
		}
	}
}
