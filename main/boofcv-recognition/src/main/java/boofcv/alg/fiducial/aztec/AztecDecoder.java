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

import boofcv.alg.fiducial.aztec.AztecCode.Mode;
import boofcv.alg.fiducial.qrcode.EciEncoding;
import boofcv.alg.fiducial.qrcode.PackedBits8;
import boofcv.misc.BoofMiscOps;
import lombok.Getter;
import org.ddogleg.struct.VerbosePrint;
import org.ddogleg.util.VerboseUtils;
import org.jetbrains.annotations.Nullable;

import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Set;

/**
 * Converts a raw binary stream read from the image and converts it into a String message.
 *
 * @author Peter Abeles
 */
public class AztecDecoder extends AztecMessageErrorCorrection implements VerbosePrint {
	//------------------ state of decoder -----------------
	// Specifies the encoding mode for the active character set
	Mode current = Mode.UPPER;
	// If not latched (shift mode) then it will switch back to this mode after 1 character
	@Nullable AztecCode.Mode shiftMode = null;
	// if lacked it won't revert to the old mode
	boolean latched;
	// Results of decoded
	StringBuilder workString = new StringBuilder();
	// Character set specified by the most recent ECI. If null then there was no ECI and ISO 8859-1 is used
	@Nullable Charset charsetEci = null;
	// Index of the first character in workString that charsetEci applies to
	int eciStart;

	@Nullable PrintStream verbose = null;

	/** True if it failed when doing error correction */
	@Getter boolean failedECC;

	/**
	 * Extracts the message from this marker.
	 *
	 * @param marker Marker which is to be decoded
	 * @return true if successful
	 */
	public boolean process( AztecCode marker ) {
		// Sanity check that the marker has been set up correctly
		BoofMiscOps.checkTrue(marker.dataLayers >= 1);
		Objects.requireNonNull(marker.rawbits);

		// Apply error correction to the message
		failedECC = false;
		if (!applyErrorCorrection(marker)) {
			failedECC = true;
			if (verbose != null) verbose.println("ECC failed");
			return false;
		}

		// Remove padding from the encoded bits
		PackedBits8 paddedBits = PackedBits8.wrap(marker.corrected, marker.messageWordCount*marker.getWordBitCount());
		var bits = new PackedBits8();
		if (!removeExtraBits(marker.getWordBitCount(), marker.messageWordCount, paddedBits, bits))
			return false;

		return bitsToMessage(marker, bits);
	}

	/**
	 * Removes extra bits in raw stream caused by padding being added to avoid a word that's all zero or ones.
	 */
	boolean removeExtraBits( int wordBitCount, int messageWordCount, PackedBits8 bitsExtras, PackedBits8 bits ) {
		// sanity check to make sure only whole words are inside the input bit array
		BoofMiscOps.checkTrue(bitsExtras.size%wordBitCount == 0);

		int numWords = bitsExtras.size/wordBitCount;

		// a word with all ones
		int ones = (1 << wordBitCount) - 1;

		// Remove extra 0 and 1 added to data stream
		int onesMinusOne = (1 << wordBitCount) - 2;
		for (int i = 0; i < numWords; i++) {
			int value = bitsExtras.read(i*wordBitCount, wordBitCount, true);
			if (value == 1 || value == onesMinusOne) {
				bits.append(value >> 1, wordBitCount - 1, false);
			} else if (i < messageWordCount && (value == 0 || value == ones)) {
				if (verbose != null) verbose.println("invalid message word. All zeros or ones");
				// These are illegal values in the raw message. In all likelihood the message is very small
				// and filled with all zeros
				return false;
			} else {
				bits.append(value, wordBitCount, false);
			}
		}
		return true;
	}

	/**
	 * Converts the corrected bits into a message.
	 *
	 * @return true if successful
	 */
	boolean bitsToMessage( AztecCode marker, PackedBits8 bits ) {
		// Reset the state
		latched = false;
		shiftMode = null;
		workString.delete(0, workString.length());
		current = Mode.UPPER;
		charsetEci = null;
		eciStart = 0;
		marker.format = AztecCode.Format.UNSPECIFIED;

		int location = 0;
		while (location + current.wordSize <= bits.size) {
			if (current == Mode.BYTE) {
				// Reading raw bytes is a special case
				int length = bits.read(location, 5, true);
				location += 5;
				if (length == 0) {
					length = bits.read(location, 11, true) + 31;
					location += 11;
				}
				if (verbose != null) verbose.println("current=" + current + " length=" + length);
				for (int i = 0; i < length; i++) {
					workString.append((char)bits.read(location, 8, true));
					location += 8;
				}
				// it always returns to the previous mode it was in before entering byte mode
				current = Objects.requireNonNull(shiftMode);
				shiftMode = null;
			} else {
				int value = bits.read(location, current.wordSize, true);
				if (verbose != null) verbose.println("current=" + current + " latched=" + latched + " value=" + value);

				location += current.wordSize;
				latched = true;
				Mode previous = current;
				boolean success = switch (current) {
					case UPPER -> handleUpper(value);
					case LOWER -> handleLower(value);
					case MIXED -> handleMixed(value);
					case PUNCT -> {
						if (value != 0)
							yield handlePunct(value);
						// FLG(n) is the only character that's followed by additional bits
						location = decodeFlag(marker, bits, location);
						yield location >= 0;
					}
					case DIGIT -> handleDigit(value);
					default -> {
						if (verbose != null) verbose.println("Unhandled mode: " + current);
						yield false;
					}
				};
				if (!success)
					return false;

				if (shiftMode != null) {
					current = shiftMode;
				}
				shiftMode = latched ? null : previous;
			}
		}

		applyEci();
		marker.message = workString.toString();

		return true;
	}

	/// Decodes what comes after FLG(n). It's a 3-bit number 'n', which can be followed by the designator of an ECI.
	///
	/// - 0 is FNC1. See [#handleFnc1]
	/// - 1 to 6 is the number of digits in the ECI designator. Each digit has the same value as in DIGIT mode
	/// - 7 is reserved
	///
	/// @param location Location of the first bit after FLG(n)
	/// @return Location of the next bit to read or -1 if it failed
	int decodeFlag( AztecCode marker, PackedBits8 bits, int location ) {
		if (location + 3 > bits.size)
			return -1;
		int n = bits.read(location, 3, true);
		location += 3;

		if (n == 0) {
			handleFnc1(marker);
			return location;
		}

		if (n == 7 || location + n*Mode.DIGIT.wordSize > bits.size) {
			if (verbose != null) verbose.println("Invalid FLG(n). n=" + n);
			return -1;
		}

		int designator = 0;
		for (int i = 0; i < n; i++) {
			int digit = bits.read(location, Mode.DIGIT.wordSize, true) - 2;
			location += Mode.DIGIT.wordSize;
			if (digit < 0 || digit > 9) {
				if (verbose != null) verbose.println("Invalid digit in ECI designator");
				return -1;
			}
			designator = designator*10 + digit;
		}

		// The previous character set applies to everything that was read before this ECI
		applyEci();
		try {
			charsetEci = EciEncoding.getEciCharacterSet(designator);
		} catch (IllegalArgumentException e) {
			if (verbose != null) verbose.println("Unsupported ECI designator " + designator);
			return -1;
		}
		return location;
	}

	/// FNC1 specifies the message's format when it's before the first character, or after a single letter or two digits
	/// at the start. Everywhere else it separates fields and is added to the message as a group separator, ASCII 29.
	void handleFnc1( AztecCode marker ) {
		if (marker.format == AztecCode.Format.UNSPECIFIED) {
			if (workString.length() == 0) {
				marker.format = AztecCode.Format.GS1;
				return;
			} else if (isIndustryPrefix(workString)) {
				marker.format = AztecCode.Format.INDUSTRY;
				return;
			}
		}
		workString.append((char)29);
	}

	/// Returns true if it's a single letter or two digits
	static boolean isIndustryPrefix( CharSequence text ) {
		if (text.length() == 1) {
			char c = text.charAt(0);
			return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
		} else if (text.length() == 2) {
			char a = text.charAt(0), b = text.charAt(1);
			return a >= '0' && a <= '9' && b >= '0' && b <= '9';
		}
		return false;
	}

	/// Converts all characters that were read since the last ECI into its character set. Until then each character
	/// is the value of a single byte.
	void applyEci() {
		if (charsetEci != null) {
			byte[] data = workString.substring(eciStart).getBytes(StandardCharsets.ISO_8859_1);
			workString.setLength(eciStart);
			workString.append(new String(data, charsetEci));
		}
		eciStart = workString.length();
	}

	boolean handleUpper( int value ) {
		if (value == 0) {
			current = Mode.PUNCT;
			latched = false;
		} else if (value == 1) {
			workString.append(' ');
		} else if (value <= 27) {
			workString.append((char)('A' + (value - 2)));
		} else {
			switch (value) {
				case 28 -> current = Mode.LOWER;
				case 29 -> current = Mode.MIXED;
				case 30 -> current = Mode.DIGIT;
				case 31 -> {
					current = Mode.BYTE;
					latched = false;
				}
			}
		}
		return true;
	}

	boolean handleLower( int value ) {
		if (value == 0) {
			current = Mode.PUNCT;
			latched = false;
		} else if (value == 1) {
			workString.append(' ');
		} else if (value <= 27) {
			workString.append((char)('a' + (value - 2)));
		} else {
			switch (value) {
				case 28 -> {
					current = Mode.UPPER;
					latched = false;
				}
				case 29 -> current = Mode.MIXED;
				case 30 -> current = Mode.DIGIT;
				case 31 -> {
					current = Mode.BYTE;
					latched = false;
				}
			}
		}
		return true;
	}

	boolean handleMixed( int value ) {
		if (value == 0) {
			current = Mode.PUNCT;
			latched = false;
		} else if (value == 1) {
			workString.append(' ');
		} else if (value <= 14) {
			workString.append((char)(value - 1));
		} else if (value <= 19) {
			workString.append((char)(value - 15 + 27));
		} else if (value == 20) {
			workString.append('@');
		} else if (value == 21) {
			workString.append('\\');
		} else if (value <= 24) {
			workString.append((char)(value - 22 + 94));
		} else {
			switch (value) {
				case 25 -> workString.append('|');
				case 26 -> workString.append('~');
				case 27 -> workString.append((char)127);
				case 28 -> current = Mode.LOWER;
				case 29 -> current = Mode.UPPER;
				case 30 -> current = Mode.PUNCT;
				case 31 -> {
					current = Mode.BYTE;
					latched = false;
				}
			}
		}
		return true;
	}

	boolean handlePunct( int value ) {
		switch (value) {
			case 1 -> workString.append('\r');
			case 2 -> workString.append("\r\n");
			case 3 -> workString.append(". ");
			case 4 -> workString.append(", ");
			case 5 -> workString.append(": ");
			case 27 -> workString.append('[');
			case 28 -> workString.append(']');
			case 29 -> workString.append('{');
			case 30 -> workString.append('}');
			case 31 -> current = Mode.UPPER;
			default -> {
				if (value <= 20) {
					workString.append((char)(value - 6 + 33));
				} else if (value <= 26) {
					workString.append((char)(value - 21 + 58));
				}
			}
		}
		return true;
	}

	boolean handleDigit( int value ) {
		if (value == 0) {
			current = Mode.PUNCT;
			latched = false;
		} else if (value == 1) {
			workString.append(' ');
		} else if (value <= 11) {
			workString.append((char)(value - 2 + 48));
		} else {
			switch (value) {
				case 12 -> workString.append(',');
				case 13 -> workString.append('.');
				case 14 -> current = Mode.UPPER;
				case 15 -> {
					current = Mode.UPPER;
					latched = false;
				}
			}
		}
		return true;
	}

	boolean handleByte( int value ) {
		workString.append((char)value);
		return true;
	}

	@Override public void setVerbose( @Nullable PrintStream out, @Nullable Set<String> set ) {
		this.verbose = VerboseUtils.addPrefix(this, out);
	}
}
