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

package boofcv.alg.fiducial.aztec;

import boofcv.alg.fiducial.qrcode.PackedBits8;
import boofcv.testing.BoofStandardJUnit;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import static java.nio.charset.StandardCharsets.UTF_16LE;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

public class TestAztecDecoder extends BoofStandardJUnit {
	@Test void test0() {
		AztecCode marker = new AztecEncoder().
				addLower("moo").addUpper("A").addPunctuation("!").addDigit("312").fixate();
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));

		assertEquals("mooA!312", marker.message);
		assertEquals(0, marker.totalBitErrors);
	}

	/// Multiple punctuations need to be handled correctly
	@Test void test1() {
		AztecCode marker = new AztecEncoder().addUpper("C").addPunctuation("!!!").addDigit("0").addPunctuation("!!").fixate();
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));

		assertEquals("C!!!0!!", marker.message);
		assertEquals(0, marker.totalBitErrors);
	}

	/// Multiple punctuations need to be handled correctly
	@Test void test2() {
		AztecCode marker = new AztecEncoder().addLower("c").addPunctuation("!!").addMixed("^").addPunctuation("!!").fixate();

		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));

		assertEquals("c!!^!!", marker.message);
		assertEquals(0, marker.totalBitErrors);
	}

	/// A few cases where the same mode is entered twice
	@Test void test3() {
		AztecCode marker = new AztecEncoder().
				addPunctuation("?").addPunctuation("?").
				addUpper("ABC").addUpper("CDEF").
				addLower("ab").addLower("erf").fixate();

		// clear the old data
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));

		assertEquals("??ABCCDEFaberf", marker.message);
		assertEquals(0, marker.totalBitErrors);
	}

	/// Test encoding byte data with a length <= 31
	@Test void byteSmall() {
		AztecCode marker = new AztecEncoder().
				addUpper("A").addBytes(new byte[]{1, 100, (byte)200}, 0, 3).addLower("a").fixate();

		// clear the old data
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));

		assertEquals('A', marker.message.charAt(0));
		assertEquals(1, (int)marker.message.charAt(1));
		assertEquals(100, (int)marker.message.charAt(2));
		assertEquals(200, (int)marker.message.charAt(3));
		assertEquals('a', marker.message.charAt(4));
	}

	/// Test encoding byte data with a length > 31, plus test their being an offset
	@Test void byteLarge() {
		byte[] data = new byte[100];
		for (int i = 0; i < data.length; i++) {
			data[i] = (byte)(100 + i);
		}
		AztecCode marker = new AztecEncoder().
				addUpper("A").addBytes(data, 1, 99).addLower("a").fixate();

		// clear the old data
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));

		assertEquals('A', marker.message.charAt(0));
		for (int i = 1; i < 100; i++) {
			assertEquals(100 + i, (int)marker.message.charAt(i));
		}
		assertEquals('a', marker.message.charAt(100));
	}

	/// A longer message which will not have a word size of 6
	@Test void longerMessage() {
		String message = " ABCDEFGHIJKLMNOPQRSTUVWXYZABCDEFGHIJKLMNOPQRSTUVWXYZABCDEFGHIJKLMNOPQRSTUVWXYZABCDEFGHIJKLMNOPQRSTUVWXYZ" +
				" ABCDEFGHIJKLMNOPQRSTUVWXYZABCDEFGHIJKLMNOPQRSTUVWXYZABCDEFGHIJKLMNOPQRSTUVWXYZABCDEFGHIJKLMNOPQRSTUVWXYZ";
		AztecCode marker = new AztecEncoder().addUpper(message).fixate();
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));
		assertEquals(message, marker.message);
	}

	/// Call the same decoder multiple times to make sure it clears correctly.
	@Test void multipleCalls() {
		AztecCode marker = new AztecEncoder().
				addPunctuation("?").addPunctuation("?").
				addUpper("ABC").addUpper("CDEF").
				addLower("ab").addLower("erf").fixate();
		var decoder = new AztecDecoder();

		for (int trial = 0; trial < 3; trial++) {
			clearMarker(marker);
			assertTrue(decoder.process(marker));

			assertEquals("??ABCCDEFaberf", marker.message);
			assertEquals(0, marker.totalBitErrors);
		}
	}

	@Test void upper() {
		String message = " ABCDEFGHIJKLMNOPQRSTUVWXYZ";
		AztecCode marker = new AztecEncoder().addUpper(message).fixate();
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));
		assertEquals(message, marker.message);
	}

	@Test void lower() {
		String message = " abcdefghijklmnopqrstuvwxyz";
		AztecCode marker = new AztecEncoder().addLower(message).fixate();
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));
		assertEquals(message, marker.message);
	}

	@Test void punctuation() {
		String message = "\r\r\n. , : !\"#$%'()*+,-./:;<=>?[]{}";
		AztecCode marker = new AztecEncoder().addPunctuation(message).fixate();
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));
		assertEquals(message, marker.message);
	}

	@Test void digits() {
		String message = " 0123456789,.";
		AztecCode marker = new AztecEncoder().addDigit(message).fixate();
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));
		assertEquals(message, marker.message);
	}

	@Test void mixed() {
		String message = " @\\^_`|~";
		AztecCode marker = new AztecEncoder().addMixed(message).fixate();
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));
		assertEquals(message, marker.message);
	}

	/// All control characters which can be encoded in MIXED mode
	@Test void mixed_control() {
		var message = new StringBuilder();
		for (int c = 1; c <= 13; c++) {
			message.append((char)c);
		}
		for (int c = 27; c <= 31; c++) {
			message.append((char)c);
		}
		message.append((char)127);

		AztecCode marker = new AztecEncoder().addMixed(message.toString()).fixate();
		clearMarker(marker);

		assertTrue(new AztecDecoder().process(marker));
		assertEquals(message.toString(), marker.message);
	}

	/// The failure is set by the decoder and doesn't depend on its previous value
	@Test void process_failure() {
		AztecCode marker = new AztecEncoder().addUpper("TEST").fixate();
		marker.failure = AztecCode.Failure.MESSAGE_PARSE;
		assertTrue(new AztecDecoder().process(marker));
		assertEquals(AztecCode.Failure.NONE, marker.failure);

		// Too many errors to correct
		for (int i = 0; i < marker.rawbits.length; i++) {
			marker.rawbits[i] ^= (byte)0xFF;
		}
		assertFalse(new AztecDecoder().process(marker));
		assertEquals(AztecCode.Failure.MESSAGE_ECC, marker.failure);
	}

	/// Characters from all modes are converted using the character set in the ECI
	@Test void eci() {
		var bits = new PackedBits8();
		appendFlag(bits, 2, 2, 6);
		appendUpper(bits, 'A');
		appendBytes(bits, "\u00e9\u20ac".getBytes(UTF_8));
		appendUpper(bits, 'B');

		assertEquals("A\u00e9\u20acB", decode(new AztecDecoder(), bits));
	}

	/// Example from section 16.5 in ISO/IEC 24778:2008
	@Test void eci_standard() {
		var bits = new PackedBits8();
		appendBytes(bits, new byte[]{(byte)182});
		appendFlag(bits, 1, 7);
		appendBytes(bits, new byte[]{(byte)182});

		assertEquals("\u00b6\u0416", decode(new AztecDecoder(), bits));
	}

	/// Each ECI only changes how the characters after it are converted
	@Test void eci_multiple() {
		var bits = new PackedBits8();
		appendBytes(bits, new byte[]{(byte)0xA4});
		appendFlag(bits, 2, 1, 7);
		appendBytes(bits, new byte[]{(byte)0xA4});
		appendFlag(bits, 6, 0, 0, 0, 0, 2, 6);
		appendBytes(bits, "\u00e9".getBytes(UTF_8));

		// 0xA4 is a currency sign in ISO 8859-1 and a euro sign in ISO 8859-15
		assertEquals("\u00a4\u20ac\u00e9", decode(new AztecDecoder(), bits));
	}

	/// ASCII characters also have multiple bytes in this character set
	@Test void eci_utf16() {
		var bits = new PackedBits8();
		appendFlag(bits, 2, 3, 3);
		appendBytes(bits, "A\u6728".getBytes(UTF_16LE));

		assertEquals("A\u6728", decode(new AztecDecoder(), bits));
	}

	/// A character's bytes can be split across multiple BYTE segments
	@Test void eci_splitCharacter() {
		var bits = new PackedBits8();
		appendFlag(bits, 2, 2, 6);
		appendBytes(bits, new byte[]{(byte)0xC3});
		appendBytes(bits, new byte[]{(byte)0xA9});

		assertEquals("\u00e9", decode(new AztecDecoder(), bits));
	}

	/// The character set from an ECI must not be applied to the next marker
	@Test void eci_multipleCalls() {
		var decoder = new AztecDecoder();

		var bits = new PackedBits8();
		appendFlag(bits, 2, 2, 6);
		appendBytes(bits, "\u00e9".getBytes(UTF_8));
		assertEquals("\u00e9", decode(decoder, bits));

		bits = new PackedBits8();
		appendBytes(bits, new byte[]{(byte)0xE9});
		assertEquals("\u00e9", decode(decoder, bits));
	}

	@Test void eci_invalid() {
		// designator isn't assigned to a character set
		var bits = new PackedBits8();
		appendFlag(bits, 3, 8, 9, 9);
		checkFailure(bits, AztecCode.Failure.UNSUPPORTED_ECI);

		// ISO 8859-10 isn't supported by Java
		bits = new PackedBits8();
		appendFlag(bits, 2, 1, 2);
		checkFailure(bits, AztecCode.Failure.UNSUPPORTED_ECI);

		// not a digit
		bits = new PackedBits8();
		appendFlag(bits, 2, 2, 10);
		checkFailure(bits, AztecCode.Failure.MESSAGE_PARSE);

		// message ends inside the designator
		bits = new PackedBits8();
		appendFlag(bits, 3, 0, 2);
		checkFailure(bits, AztecCode.Failure.MESSAGE_PARSE);

		// invalid value
		bits = new PackedBits8();
		appendFlag(bits, 7);
		checkFailure(bits, AztecCode.Failure.INVALID_FLAG);
	}

	/// The decoder can be customized to ignore FLG(7)
	@Test void handleInvalidFlag_override() {
		var bits = new PackedBits8();
		appendUpper(bits, 'A');
		appendFlag(bits, 7);
		appendUpper(bits, 'B');

		var decoder = new AztecDecoder() {
			@Override protected int handleInvalidFlag( AztecCode marker, int location ) {
				return location;
			}
		};
		AztecCode marker = createMarker(bits);
		assertTrue(decoder.process(marker));
		assertEquals("AB", marker.message);
		assertEquals(AztecCode.Failure.NONE, marker.failure);
	}

	/// FNC1 is a group separator when it isn't at the start of the message
	@Test void fnc1_separator() {
		var bits = new PackedBits8();
		appendUpper(bits, 'A');
		appendUpper(bits, 'B');
		appendFlag(bits, 0);
		appendUpper(bits, 'C');

		checkFormat(bits, "AB\u001dC", AztecCode.Format.UNSPECIFIED);
	}

	/// FNC1 before the first character isn't in the message, but the ones after it are
	@Test void fnc1_gs1() {
		var bits = new PackedBits8();
		appendFlag(bits, 0);
		appendUpper(bits, 'A');
		appendFlag(bits, 0);
		appendUpper(bits, 'B');

		checkFormat(bits, "A\u001dB", AztecCode.Format.GS1);
	}

	/// An ECI isn't a character in the message
	@Test void fnc1_gs1_eci() {
		var bits = new PackedBits8();
		appendFlag(bits, 2, 2, 6);
		appendFlag(bits, 0);
		appendBytes(bits, "\u00e9".getBytes(UTF_8));

		checkFormat(bits, "\u00e9", AztecCode.Format.GS1);
	}

	/// FNC1 after a single letter or two digits isn't in the message, but the ones after it are
	@Test void fnc1_industry() {
		for (String prefix : new String[]{"A", "z", "09"}) {
			var bits = new PackedBits8();
			appendBytes(bits, prefix.getBytes(UTF_8));
			appendFlag(bits, 0);
			appendUpper(bits, 'B');
			appendFlag(bits, 0);
			appendUpper(bits, 'C');

			checkFormat(bits, prefix + "B\u001dC", AztecCode.Format.INDUSTRY);
		}
	}

	@Test void isIndustryPrefix() {
		for (String text : new String[]{"A", "Z", "a", "z", "00", "99"}) {
			assertTrue(AztecDecoder.isIndustryPrefix(text), text);
		}
		for (String text : new String[]{"", "1", "!", "\u00e9", "AB", "A1", "1A", "123"}) {
			assertFalse(AztecDecoder.isIndustryPrefix(text), text);
		}
	}

	private void checkFormat( PackedBits8 bits, String message, AztecCode.Format format ) {
		var marker = new AztecCode();
		// the previous value should be ignored
		marker.format = AztecCode.Format.INDUSTRY;
		assertTrue(new AztecDecoder().bitsToMessage(marker, bits));
		assertEquals(message, marker.message);
		assertEquals(format, marker.format);
	}

	private void checkFailure( PackedBits8 bits, AztecCode.Failure expected ) {
		AztecCode marker = createMarker(bits);
		assertFalse(new AztecDecoder().process(marker));
		assertEquals(expected, marker.failure);
	}

	/// Creates a marker, with error correction, from a message that has already been encoded
	private AztecCode createMarker( PackedBits8 bits ) {
		var encoder = new AztecEncoder();
		for (int i = 0; i < bits.size; i++) {
			encoder.bits.append(bits.get(i), 1, false);
		}
		return encoder.fixate();
	}

	/// Returns the message or null if it could not be parsed
	private @Nullable String decode( AztecDecoder decoder, PackedBits8 bits ) {
		var marker = new AztecCode();
		return decoder.bitsToMessage(marker, bits) ? marker.message : null;
	}

	/// Shifts from UPPER to PUNCT then adds FLG(n) and the digits of an ECI designator
	private void appendFlag( PackedBits8 bits, int n, int... digits ) {
		bits.append(0, 5, false);
		bits.append(0, 5, false);
		bits.append(n, 3, false);
		for (int digit : digits) {
			bits.append(digit + 2, 4, false);
		}
	}

	private void appendUpper( PackedBits8 bits, char c ) {
		bits.append(c - 'A' + 2, 5, false);
	}

	/// Shifts from UPPER to BYTE then adds the data. There can be at most 31 bytes.
	private void appendBytes( PackedBits8 bits, byte[] data ) {
		bits.append(31, 5, false);
		bits.append(data.length, 5, false);
		for (byte b : data) {
			bits.append(b & 0xFF, 8, false);
		}
	}

	/// Remove ground truth data from the marker, making sure everything found has been decoded
	private void clearMarker( AztecCode marker ) {
		marker.corrected = new byte[0];
		marker.message = "";
		marker.totalBitErrors = -1;
	}
}
