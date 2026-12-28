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

	/** Tell it to encode a raw byte array and see if it does it correctly. No hints */
	@Test void binaryAutoEncoding() {
		checkBinaryBytes(255, null);
	}

	/** Tell it that it should use raw bytes */
	@Test void binaryBytesHint() {
		// reduce the number of values so that UTF-8 is still an option, and it will modify the byte
		// values unless you force it into raw mode
		checkBinaryBytes(150, EciEncoding.BINARY);
	}

	/** ISO 8859-1 text where the last byte looks like the start of a multibyte UTF-8 character */
	@Test void decodeByte_ISO8859_1_endsWithAccent() {
		byte[] data = "Café".getBytes(StandardCharsets.ISO_8859_1);

		var packed = new PackedBits8();
		QrCodeCodecBitsUtils.encodeBytes(data, data.length, 8, packed);
		var alg = new QrCodeCodecBitsUtils(null, EciEncoding.ISO8859_1);

		assertTrue(alg.decodeByte(packed, 0, 8) >= 0);
		assertEquals(EciEncoding.ISO8859_1, alg.selectedByteEncoding);
		assertEquals("Café", alg.workString.toString());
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
