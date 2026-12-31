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

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/// Information on different character encodings and ECI character sets
public class EciEncoding {
	// BINARY is specific to BoofCV and is used to indicate that there should be no encoding done
	public static final String BINARY = "binary";

	// Standard QR Code string encodings
	public static final String UTF8 = "UTF-8";
	public static final String ISO8859_1 = "ISO-8859-1";
	public static final String JIS = "JIS";

	/// Returns true if the message is well-formed UTF-8. Overlong encodings and values larger than U+10FFFF are not
	/// valid. See Table 3-7 in the Unicode standard. An empty message returns false.
	///
	/// Surrogates are accepted, even though the standard forbids them. Some software incorrectly encodes characters
	/// above U+FFFF, e.g. emoji, as two surrogates, and the rest of the message can still be decoded as UTF-8.
	public static boolean isValidUTF8( byte[] message ) {
		int index = 0;
		while (index < message.length) {
			// determine the number of bytes per letter
			int letterSize;
			// inclusive range of the second byte. A few first bytes have a smaller range
			int secondMin = 0x80;
			int secondMax = 0xBF;
			int value = message[index] & 0xFF;
			if (value >> 3 == 0b1111_0) {
				if (value > 0xF4) // larger than U+10FFFF
					return false;
				letterSize = 4;
				if (value == 0xF0) // smaller values are overlong
					secondMin = 0x90;
				else if (value == 0xF4) // larger values are past U+10FFFF
					secondMax = 0x8F;
			} else if (value >> 4 == 0b1110) {
				letterSize = 3;
				if (value == 0xE0) // smaller values are overlong
					secondMin = 0xA0;
			} else if (value >> 5 == 0b110) {
				if (value < 0xC2) // overlong
					return false;
				letterSize = 2;
			} else if ((value >> 7) == 0) {
				letterSize = 1;
			} else {
				return false;
			}
			// The message ends before the character does
			if (index + letterSize > message.length)
				return false;
			if (letterSize > 1) {
				int second = message[index + 1] & 0xFF;
				if (second < secondMin || second > secondMax)
					return false;
			}
			// all remaining bytes in a multibyte UTF-8 character start with 0b10xx_xxxx
			for (int i = 2; i < letterSize; i++) {
				if ((message[index + i] & 0xFF) >> 6 != 0b10)
					return false;
			}
			index += letterSize;
			if (index == message.length)
				return true;
		}
		return false;
	}

	/// Returns true if the message is UTF-8, but the last character is missing one or more bytes. There must be at
	/// least one complete multibyte character before it. Otherwise, there's no evidence that it's UTF-8 and not another
	/// encoding, e.g. "Café" in ISO 8859-1.
	public static boolean isClippedUTF8( byte[] message ) {
		// Find the first byte in the last character
		int start = message.length - 1;
		while (start > 0 && (message[start] & 0xFF) >> 6 == 0b10) {
			start--;
		}
		if (start <= 0)
			return false;

		int value = message[start] & 0xFF;
		int letterSize;
		if (value >= 0xC2 && value <= 0xDF) {
			letterSize = 2;
		} else if (value >= 0xE0 && value <= 0xEF) {
			letterSize = 3;
		} else if (value >= 0xF0 && value <= 0xF4) {
			letterSize = 4;
		} else {
			return false;
		}
		if (start + letterSize <= message.length)
			return false;

		boolean multibyte = false;
		for (int i = 0; i < start; i++) {
			if (message[i] < 0) {
				multibyte = true;
				break;
			}
		}
		return multibyte && isValidUTF8(Arrays.copyOf(message, start));
	}

	/// ECI designator to character set. Designators are assigned by AIM and listed in
	/// [Extended Channel Interpretations, Part 3: Register](https://web.aimglobal.org/external/wcpages/wcecommerce/eComItemDetailsPage.aspx?ItemID=805).
	/// This table is based on ZXing, zxing-cpp, and Wikipedia. It hasn't been checked against the register.
	///
	/// @param designator ECI designator
	/// @return The character set
	/// @throws IllegalArgumentException If the designator is unknown
	/// @throws java.nio.charset.UnsupportedCharsetException If Java doesn't support it, e.g. ISO 8859-10 and 8859-14.
	/// A library such as ICU4J can add them, see [java.nio.charset.spi.CharsetProvider]
	public static Charset getEciCharacterSet( int designator ) {
		return switch (designator) {
			// Built into every version of Java
			case 1, 3 -> StandardCharsets.ISO_8859_1;
			case 25 -> StandardCharsets.UTF_16BE;
			case 26 -> StandardCharsets.UTF_8;
			case 27, 170 -> StandardCharsets.US_ASCII;
			case 33 -> StandardCharsets.UTF_16LE;

			// The rest are looked up by name and might not be supported
			default -> {
				String name = switch (designator) {
					case 0, 2 -> "Cp437";
					case 4 -> "ISO-8859-2";
					case 5 -> "ISO-8859-3";
					case 6 -> "ISO-8859-4";
					case 7 -> "ISO-8859-5";
					case 8 -> "ISO-8859-6";
					case 9 -> "ISO-8859-7";
					case 10 -> "ISO-8859-8";
					case 11 -> "ISO-8859-9";
					case 12 -> "ISO-8859-10";
					case 13 -> "ISO-8859-11";
					case 15 -> "ISO-8859-13";
					case 16 -> "ISO-8859-14";
					case 17 -> "ISO-8859-15";
					case 18 -> "ISO-8859-16";
					case 20 -> "Shift_JIS";
					case 21 -> "windows-1250";
					case 22 -> "windows-1251";
					case 23 -> "windows-1252";
					case 24 -> "windows-1256";
					case 28 -> "Big5";
					case 29, 32 -> "GB18030";
					case 30 -> "EUC-KR";
					case 31 -> "GBK";
					case 34 -> "UTF-32BE";
					case 35 -> "UTF-32LE";
					default -> throw new IllegalArgumentException("Unknown ECI designator " + designator);
				};
				yield Charset.forName(name);
			}
		};
	}
}
