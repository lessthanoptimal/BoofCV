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
import org.ddogleg.struct.DogArray_I8;
import org.ddogleg.struct.VerbosePrint;
import org.ddogleg.util.VerboseUtils;
import org.jetbrains.annotations.Nullable;

import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Set;

/// Converts a raw binary stream read from the image and converts it into a String message.
public class AztecDecoder extends AztecMessageErrorCorrection implements VerbosePrint {
	//------------------ state of decoder -----------------
	// Specifies the encoding mode for the active character set
	Mode current = Mode.UPPER;
	// If not latched (shift mode) then it will switch back to this mode after 1 character
	@Nullable AztecCode.Mode shiftMode = null;
	// if lacked it won't revert to the old mode
	boolean latched;
	// Raw bytes are added until an event causes them to be decoded into `workString`
	DogArray_I8 workBytes = new DogArray_I8();
	// Text which has been decoded
	StringBuilder workString = new StringBuilder();
	// Character set which specifies how `workBytes` is interpreted. Can be changed by an ECI
	Charset charset = StandardCharsets.ISO_8859_1;

	@Nullable PrintStream verbose = null;

	/// Extracts the message from this marker. If it fails then [AztecCode#failure] specifies the reason.
	///
	/// @param marker Marker which is to be decoded
	/// @return true if successful
	public boolean process( AztecCode marker ) {
		// Sanity check that the marker has been set up correctly
		BoofMiscOps.checkTrue(marker.dataLayers >= 1);
		Objects.requireNonNull(marker.rawbits);

		// Apply error correction to the message
		if (!applyErrorCorrection(marker)) {
			marker.failure = AztecCode.Failure.MESSAGE_ECC;
			if (verbose != null) verbose.println("ECC failed");
			return false;
		}

		// Assume it fails until the entire message has been read. A more specific reason can replace this
		marker.failure = AztecCode.Failure.MESSAGE_PARSE;

		// Remove padding from the encoded bits
		PackedBits8 paddedBits = PackedBits8.wrap(marker.corrected, marker.messageWordCount*marker.getWordBitCount());
		var bits = new PackedBits8();
		if (!removeExtraBits(marker.getWordBitCount(), marker.messageWordCount, paddedBits, bits))
			return false;

		if (!bitsToMessage(marker, bits))
			return false;

		marker.failure = AztecCode.Failure.NONE;
		return true;
	}

	/// Removes extra bits in raw stream caused by padding being added to avoid a word that's all zero or ones.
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

	/// Converts the corrected bits into a message.
	///
	/// @return true if successful
	boolean bitsToMessage( AztecCode marker, PackedBits8 bits ) {
		// Reset the state
		latched = false;
		shiftMode = null;
		workBytes.reset();
		workString.delete(0, workString.length());
		charset = StandardCharsets.ISO_8859_1;
		current = Mode.UPPER;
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
					workBytes.add(bits.read(location, 8, true));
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

						// An ECI only changes the character set of bytes that come after this point. FNC1 needs to know
						// if it's at the start of the message
						workBytesIntoWorkString();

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

		workBytesIntoWorkString();
		marker.message = workString.toString();

		return true;
	}

	/// Decodes FLG(n), which is either FNC1 or an ECI. The 3-bit number 'n' specifies which one.
	///
	/// - 0 is FNC1. See [#handleFnc1]
	/// - 1 to 6 is an ECI and the number of digits in it. Each digit has the same value as in DIGIT mode
	/// - 7 is invalid. See [#handleInvalidFlag]
	///
	/// @param location Location of the first bit after FLG(n)'s value in PUNCT mode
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

		if (n == 7)
			return handleInvalidFlag(marker, location);

		if (location + n*Mode.DIGIT.wordSize > bits.size) {
			if (verbose != null) verbose.println("Message ended inside an ECI designator");
			return -1;
		}

		// Decode the ECI number that determines the character set
		int designator = 0;
		for (int i = 0; i < n; i++) {
			int digit = bits.read(location, Mode.DIGIT.wordSize, true) - 2;
			location += Mode.DIGIT.wordSize;
			if (digit < 0 || digit > 9) {
				if (verbose != null) verbose.println("Invalid digit in ECI designator. value=" + digit);
				return -1;
			}
			designator = designator*10 + digit;
		}

		// Lookup which charset it should use now
		try {
			charset = EciEncoding.getEciCharacterSet(designator);
		} catch (IllegalArgumentException e) {
			if (verbose != null) verbose.println("Unsupported ECI designator " + designator);
			marker.failure = AztecCode.Failure.UNSUPPORTED_ECI;
			return -1;
		}
		return location;
	}

	/// Handles FLG(7), which the standard says is invalid. By default decoding fails. To ignore it, override this
	/// function and return 'location'.
	///
	/// @param location Location of the first bit after FLG(7)
	/// @return Location of the next bit to read or -1 if it failed
	protected int handleInvalidFlag( AztecCode marker, int location ) {
		if (verbose != null) verbose.println("Invalid FLG(n). n=7");
		marker.failure = AztecCode.Failure.INVALID_FLAG;
		return -1;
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
		workBytes.add(29);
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

	/// Decodes [#workBytes] using the current [#charset] and appends it to [#workString]
	void workBytesIntoWorkString() {
		workString.append(new String(workBytes.data, 0, workBytes.size, charset));
		workBytes.reset();
	}

	boolean handleUpper( int value ) {
		if (value == 0) {
			current = Mode.PUNCT;
			latched = false;
		} else if (value == 1) {
			workBytes.add(' ');
		} else if (value <= 27) {
			workBytes.add('A' + (value - 2));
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
			workBytes.add(' ');
		} else if (value <= 27) {
			workBytes.add('a' + (value - 2));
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
			workBytes.add(' ');
		} else if (value <= 14) {
			workBytes.add(value - 1);
		} else if (value <= 19) {
			workBytes.add(value - 15 + 27);
		} else if (value == 20) {
			workBytes.add('@');
		} else if (value == 21) {
			workBytes.add('\\');
		} else if (value <= 24) {
			workBytes.add(value - 22 + 94);
		} else {
			switch (value) {
				case 25 -> workBytes.add('|');
				case 26 -> workBytes.add('~');
				case 27 -> workBytes.add(127);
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
			case 1 -> workBytes.add('\r');
			case 2 -> {
				workBytes.add('\r');
				workBytes.add('\n');
			}
			case 3 -> {
				workBytes.add('.');
				workBytes.add(' ');
			}
			case 4 -> {
				workBytes.add(',');
				workBytes.add(' ');
			}
			case 5 -> {
				workBytes.add(':');
				workBytes.add(' ');
			}
			case 27 -> workBytes.add('[');
			case 28 -> workBytes.add(']');
			case 29 -> workBytes.add('{');
			case 30 -> workBytes.add('}');
			case 31 -> current = Mode.UPPER;
			default -> {
				if (value <= 20) {
					workBytes.add(value - 6 + 33);
				} else if (value <= 26) {
					workBytes.add(value - 21 + 58);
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
			workBytes.add(' ');
		} else if (value <= 11) {
			workBytes.add(value - 2 + 48);
		} else {
			switch (value) {
				case 12 -> workBytes.add(',');
				case 13 -> workBytes.add('.');
				case 14 -> current = Mode.UPPER;
				case 15 -> {
					current = Mode.UPPER;
					latched = false;
				}
			}
		}
		return true;
	}

	@Override public void setVerbose( @Nullable PrintStream out, @Nullable Set<String> set ) {
		this.verbose = VerboseUtils.addPrefix(this, out);
	}
}
