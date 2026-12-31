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
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.charset.UnsupportedCharsetException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class TestEciEncoding extends BoofStandardJUnit {
	@Test void isValidUTF8() {
		assertTrue(EciEncoding.isValidUTF8("asdfafd".getBytes(StandardCharsets.UTF_8)));
		assertTrue(EciEncoding.isValidUTF8("目asdfafd木要₹".getBytes(StandardCharsets.UTF_8)));

		byte[] damaged = "a目sdfafd木".getBytes(StandardCharsets.UTF_8);
		damaged[1] = (byte)(0b0110_0000);
		assertFalse(EciEncoding.isValidUTF8(damaged));

		// mess up one of the extended byte characters by changing the first two bits
		damaged = "a目sdfafd木".getBytes(StandardCharsets.UTF_8);
		damaged[2] |= 0b1100_000;
		assertFalse(EciEncoding.isValidUTF8(damaged));
	}

	/// Give it a byte string of ascii characters and see if it says it's not UTF-8
	@Test void isValidUTF8_ISO_8859_1() {
		assertFalse(EciEncoding.isValidUTF8("asdfafdÿ¡£".getBytes(StandardCharsets.ISO_8859_1)));
	}

	/// The last byte says that more bytes follow, but the message ends there
	@Test void isValidUTF8_truncated() {
		assertFalse(EciEncoding.isValidUTF8("Café".getBytes(StandardCharsets.ISO_8859_1)));
		assertFalse(EciEncoding.isValidUTF8("Weiß".getBytes(StandardCharsets.ISO_8859_1)));

		// Remove one byte at a time from the end of a 2, 3, and 4 byte character
		for (String letter : new String[]{"é", "目", "😀"}) {
			byte[] complete = ("a" + letter).getBytes(StandardCharsets.UTF_8);
			assertTrue(EciEncoding.isValidUTF8(complete));
			for (int length = complete.length - 1; length > 1; length--) {
				assertFalse(EciEncoding.isValidUTF8(Arrays.copyOf(complete, length)));
			}
		}
	}

	/// Follows the bit pattern of a multibyte character but isn't allowed by the Unicode standard
	@Test void isValidUTF8_malformed() {
		// 'À' followed by '©' in ISO 8859-1 looks like an overlong 2 byte character
		assertFalse(EciEncoding.isValidUTF8("À©".getBytes(StandardCharsets.ISO_8859_1)));

		// Overlong. First is the largest invalid value, second is the smallest valid value
		checkUTF8(false, 0xC1, 0xBF);
		checkUTF8(true, 0xC2, 0x80);
		checkUTF8(false, 0xE0, 0x9F, 0xBF);
		checkUTF8(true, 0xE0, 0xA0, 0x80);
		checkUTF8(false, 0xF0, 0x8F, 0xBF, 0xBF);
		checkUTF8(true, 0xF0, 0x90, 0x80, 0x80);

		// Surrogates, U+D800 to U+DFFF, are intentionally accepted
		checkUTF8(true, 0xED, 0x9F, 0xBF);
		checkUTF8(true, 0xED, 0xA0, 0x80);
		checkUTF8(true, 0xED, 0xBF, 0xBF);
		checkUTF8(true, 0xEE, 0x80, 0x80);

		// Largest valid value is U+10FFFF
		checkUTF8(true, 0xF4, 0x8F, 0xBF, 0xBF);
		checkUTF8(false, 0xF4, 0x90, 0x80, 0x80);
		checkUTF8(false, 0xF5, 0x80, 0x80, 0x80);
		checkUTF8(false, 0xF7, 0xBF, 0xBF, 0xBF);
	}

	@Test void isClippedUTF8() {
		for (String letter : new String[]{"é", "目", "😀"}) {
			byte[] complete = ("a木" + letter).getBytes(StandardCharsets.UTF_8);
			assertFalse(EciEncoding.isClippedUTF8(complete));
			int start = "a木".getBytes(StandardCharsets.UTF_8).length;
			for (int length = complete.length - 1; length > start; length--) {
				assertTrue(EciEncoding.isClippedUTF8(Arrays.copyOf(complete, length)));
			}
			// Nothing is clipped
			assertFalse(EciEncoding.isClippedUTF8(Arrays.copyOf(complete, start)));
		}

		// No complete multibyte character before the clipped one
		assertFalse(EciEncoding.isClippedUTF8("Café".getBytes(StandardCharsets.ISO_8859_1)));
		assertFalse(EciEncoding.isClippedUTF8("é".getBytes(StandardCharsets.ISO_8859_1)));
		// The text before it isn't UTF-8
		assertFalse(EciEncoding.isClippedUTF8("Fußballcafé".getBytes(StandardCharsets.ISO_8859_1)));
		assertFalse(EciEncoding.isClippedUTF8(new byte[0]));
	}

	/// Decodes bytes with a known value, so that a wrong character set or byte order is caught
	@Test void getEciCharacterSet() {
		checkCharacterSet(3, "é", 0xE9);
		checkCharacterSet(20, "木", 0x96, 0xD8);
		checkCharacterSet(25, "木", 0x67, 0x28);
		checkCharacterSet(26, "木", 0xE6, 0x9C, 0xA8);
		checkCharacterSet(29, "木", 0xC4, 0xBE);
		checkCharacterSet(31, "木", 0xC4, 0xBE);
		// Four byte characters are in GB 18030 but not GBK
		checkCharacterSet(32, "😀", 0x94, 0x39, 0xFC, 0x36);
		checkCharacterSet(33, "木", 0x28, 0x67);
		checkCharacterSet(34, "木", 0x00, 0x00, 0x67, 0x28);
		checkCharacterSet(35, "木", 0x28, 0x67, 0x00, 0x00);
	}

	@Test void getEciCharacterSet_unknown() {
		for (int designator : new int[]{-1, 14, 19, 36, 899}) {
			assertThrows(IllegalArgumentException.class, () -> EciEncoding.getEciCharacterSet(designator));
		}
	}

	/// Every designator has a valid name. These two are the only ones Java doesn't support
	@Test void getEciCharacterSet_unsupported() {
		for (int designator = 0; designator <= 35; designator++) {
			int _designator = designator;
			if (designator == 12 || designator == 16)
				assertThrows(UnsupportedCharsetException.class, () -> EciEncoding.getEciCharacterSet(_designator));
			else if (designator != 14 && designator != 19)
				assertNotNull(EciEncoding.getEciCharacterSet(designator));
		}
	}

	private static void checkCharacterSet( int designator, String expected, int... values ) {
		assertEquals(expected, new String(toBytes(values), EciEncoding.getEciCharacterSet(designator)), () -> "ECI " + designator);
	}

	private static void checkUTF8( boolean expected, int... values ) {
		assertEquals(expected, EciEncoding.isValidUTF8(toBytes(values)), () -> Arrays.toString(values));
	}

	private static byte[] toBytes( int... values ) {
		var bytes = new byte[values.length];
		for (int i = 0; i < values.length; i++) {
			bytes[i] = (byte)values[i];
		}
		return bytes;
	}
}
