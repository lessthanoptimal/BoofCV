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

package boofcv.alg.misc;

import boofcv.struct.image.*;

/// Generalized version of [ImageStatistics]. Type checking is performed at runtime instead of at compile time.
@SuppressWarnings({"rawtypes", "unchecked"})
public class GImageStatistics {
	/// Returns the absolute value of the element with the smallest absolute value, across all bands
	///
	/// @param input Input image. Not modified.
	/// @return Smallest pixel absolute value.
	public static double minAbs( ImageBase input ) {
		if (input instanceof ImageGray) {
			if (GrayU8.class == input.getClass()) {
				return ImageStatistics.minAbs((GrayU8)input);
			} else if (GrayS8.class == input.getClass()) {
				return ImageStatistics.minAbs((GrayS8)input);
			} else if (GrayU16.class == input.getClass()) {
				return ImageStatistics.minAbs((GrayU16)input);
			} else if (GrayS16.class == input.getClass()) {
				return ImageStatistics.minAbs((GrayS16)input);
			} else if (GrayS32.class == input.getClass()) {
				return ImageStatistics.minAbs((GrayS32)input);
			} else if (GrayS64.class == input.getClass()) {
				return ImageStatistics.minAbs((GrayS64)input);
			} else if (GrayF32.class == input.getClass()) {
				return ImageStatistics.minAbs((GrayF32)input);
			} else if (GrayF64.class == input.getClass()) {
				return ImageStatistics.minAbs((GrayF64)input);
			} else {
				throw new IllegalArgumentException("Unknown Image Type: " + input.getClass().getSimpleName());
			}
		} else if (input instanceof ImageInterleaved) {
			if (InterleavedU8.class == input.getClass()) {
				return ImageStatistics.minAbs((InterleavedU8)input);
			} else if (InterleavedS8.class == input.getClass()) {
				return ImageStatistics.minAbs((InterleavedS8)input);
			} else if (InterleavedU16.class == input.getClass()) {
				return ImageStatistics.minAbs((InterleavedU16)input);
			} else if (InterleavedS16.class == input.getClass()) {
				return ImageStatistics.minAbs((InterleavedS16)input);
			} else if (InterleavedS32.class == input.getClass()) {
				return ImageStatistics.minAbs((InterleavedS32)input);
			} else if (InterleavedS64.class == input.getClass()) {
				return ImageStatistics.minAbs((InterleavedS64)input);
			} else if (InterleavedF32.class == input.getClass()) {
				return ImageStatistics.minAbs((InterleavedF32)input);
			} else if (InterleavedF64.class == input.getClass()) {
				return ImageStatistics.minAbs((InterleavedF64)input);
			} else {
				throw new IllegalArgumentException("Unknown Image Type: " + input.getClass().getSimpleName());
			}
		} else if (input instanceof Planar pl) {
			int N = pl.getNumBands();
			if (N == 0)
				throw new IllegalArgumentException("Must have at least one band");
			double result = minAbs(pl.bands[0]);
			for (int i = 1; i < N; i++) {
				result = Math.max(result, minAbs(pl.bands[i]));
			}
			return result;
		} else {
			throw new IllegalArgumentException("Image type not yet supported " + input.getClass().getSimpleName());
		}
	}

	/// Returns the absolute value of the element with the largest absolute value, across all bands
	///
	/// @param input Input image. Not modified.
	/// @return Largest pixel absolute value.
	public static double maxAbs( ImageBase input ) {
		if (input instanceof ImageGray) {
			if (GrayU8.class == input.getClass()) {
				return ImageStatistics.maxAbs((GrayU8)input);
			} else if (GrayS8.class == input.getClass()) {
				return ImageStatistics.maxAbs((GrayS8)input);
			} else if (GrayU16.class == input.getClass()) {
				return ImageStatistics.maxAbs((GrayU16)input);
			} else if (GrayS16.class == input.getClass()) {
				return ImageStatistics.maxAbs((GrayS16)input);
			} else if (GrayS32.class == input.getClass()) {
				return ImageStatistics.maxAbs((GrayS32)input);
			} else if (GrayS64.class == input.getClass()) {
				return ImageStatistics.maxAbs((GrayS64)input);
			} else if (GrayF32.class == input.getClass()) {
				return ImageStatistics.maxAbs((GrayF32)input);
			} else if (GrayF64.class == input.getClass()) {
				return ImageStatistics.maxAbs((GrayF64)input);
			} else {
				throw new IllegalArgumentException("Unknown Image Type: " + input.getClass().getSimpleName());
			}
		} else if (input instanceof ImageInterleaved) {
			if (InterleavedU8.class == input.getClass()) {
				return ImageStatistics.maxAbs((InterleavedU8)input);
			} else if (InterleavedS8.class == input.getClass()) {
				return ImageStatistics.maxAbs((InterleavedS8)input);
			} else if (InterleavedU16.class == input.getClass()) {
				return ImageStatistics.maxAbs((InterleavedU16)input);
			} else if (InterleavedS16.class == input.getClass()) {
				return ImageStatistics.maxAbs((InterleavedS16)input);
			} else if (InterleavedS32.class == input.getClass()) {
				return ImageStatistics.maxAbs((InterleavedS32)input);
			} else if (InterleavedS64.class == input.getClass()) {
				return ImageStatistics.maxAbs((InterleavedS64)input);
			} else if (InterleavedF32.class == input.getClass()) {
				return ImageStatistics.maxAbs((InterleavedF32)input);
			} else if (InterleavedF64.class == input.getClass()) {
				return ImageStatistics.maxAbs((InterleavedF64)input);
			} else {
				throw new IllegalArgumentException("Unknown Image Type: " + input.getClass().getSimpleName());
			}
		} else if (input instanceof Planar pl) {
			int N = pl.getNumBands();
			if (N == 0)
				throw new IllegalArgumentException("Must have at least one band");
			double result = maxAbs(pl.bands[0]);
			for (int i = 1; i < N; i++) {
				result = Math.max(result, maxAbs(pl.bands[i]));
			}
			return result;
		} else {
			throw new IllegalArgumentException("Image type not yet supported " + input.getClass().getSimpleName());
		}
	}

	/// Returns the maximum pixel value across all bands.
	///
	/// @param input Input image. Not modified.
	/// @return Maximum pixel value.
	public static double max( ImageBase input ) {
		if (input instanceof ImageGray) {
			if (GrayU8.class == input.getClass()) {
				return ImageStatistics.max((GrayU8)input);
			} else if (GrayS8.class == input.getClass()) {
				return ImageStatistics.max((GrayS8)input);
			} else if (GrayU16.class == input.getClass()) {
				return ImageStatistics.max((GrayU16)input);
			} else if (GrayS16.class == input.getClass()) {
				return ImageStatistics.max((GrayS16)input);
			} else if (GrayS32.class == input.getClass()) {
				return ImageStatistics.max((GrayS32)input);
			} else if (GrayS64.class == input.getClass()) {
				return ImageStatistics.max((GrayS64)input);
			} else if (GrayF32.class == input.getClass()) {
				return ImageStatistics.max((GrayF32)input);
			} else if (GrayF64.class == input.getClass()) {
				return ImageStatistics.max((GrayF64)input);
			} else {
				throw new IllegalArgumentException("Unknown Image Type");
			}
		} else if (input instanceof ImageInterleaved) {
			if (InterleavedU8.class == input.getClass()) {
				return ImageStatistics.max((InterleavedU8)input);
			} else if (InterleavedS8.class == input.getClass()) {
				return ImageStatistics.max((InterleavedS8)input);
			} else if (InterleavedU16.class == input.getClass()) {
				return ImageStatistics.max((InterleavedU16)input);
			} else if (InterleavedS16.class == input.getClass()) {
				return ImageStatistics.max((InterleavedS16)input);
			} else if (InterleavedS32.class == input.getClass()) {
				return ImageStatistics.max((InterleavedS32)input);
			} else if (InterleavedS64.class == input.getClass()) {
				return ImageStatistics.max((InterleavedS64)input);
			} else if (InterleavedF32.class == input.getClass()) {
				return ImageStatistics.max((InterleavedF32)input);
			} else if (InterleavedF64.class == input.getClass()) {
				return ImageStatistics.max((InterleavedF64)input);
			} else {
				throw new IllegalArgumentException("Unknown Image Type");
			}
		} else if (input instanceof Planar pl) {
			int N = pl.getNumBands();
			if (N == 0)
				throw new IllegalArgumentException("Must have at least one band");
			double result = max(pl.bands[0]);
			for (int i = 1; i < N; i++) {
				result = Math.max(result, max(pl.bands[i]));
			}
			return result;
		} else {
			throw new IllegalArgumentException("Image type not yet supported " + input.getClass().getSimpleName());
		}
	}

	/// Returns the minimum pixel value across all bands
	///
	/// @param input Input image. Not modified.
	/// @return Minimum pixel value.
	public static double min( ImageBase input ) {
		if (input instanceof ImageGray) {
			if (GrayU8.class == input.getClass()) {
				return ImageStatistics.min((GrayU8)input);
			} else if (GrayS8.class == input.getClass()) {
				return ImageStatistics.min((GrayS8)input);
			} else if (GrayU16.class == input.getClass()) {
				return ImageStatistics.min((GrayU16)input);
			} else if (GrayS16.class == input.getClass()) {
				return ImageStatistics.min((GrayS16)input);
			} else if (GrayS32.class == input.getClass()) {
				return ImageStatistics.min((GrayS32)input);
			} else if (GrayS64.class == input.getClass()) {
				return ImageStatistics.min((GrayS64)input);
			} else if (GrayF32.class == input.getClass()) {
				return ImageStatistics.min((GrayF32)input);
			} else if (GrayF64.class == input.getClass()) {
				return ImageStatistics.min((GrayF64)input);
			} else {
				throw new IllegalArgumentException("Unknown Image Type: " + input.getClass().getSimpleName());
			}
		} else if (input instanceof ImageInterleaved) {
			if (InterleavedU8.class == input.getClass()) {
				return ImageStatistics.min((InterleavedU8)input);
			} else if (InterleavedS8.class == input.getClass()) {
				return ImageStatistics.min((InterleavedS8)input);
			} else if (InterleavedU16.class == input.getClass()) {
				return ImageStatistics.min((InterleavedU16)input);
			} else if (InterleavedS16.class == input.getClass()) {
				return ImageStatistics.min((InterleavedS16)input);
			} else if (InterleavedS32.class == input.getClass()) {
				return ImageStatistics.min((InterleavedS32)input);
			} else if (InterleavedS64.class == input.getClass()) {
				return ImageStatistics.min((InterleavedS64)input);
			} else if (InterleavedF32.class == input.getClass()) {
				return ImageStatistics.min((InterleavedF32)input);
			} else if (InterleavedF64.class == input.getClass()) {
				return ImageStatistics.min((InterleavedF64)input);
			} else {
				throw new IllegalArgumentException("Unknown Image Type: " + input.getClass().getSimpleName());
			}
		} else if (input instanceof Planar pl) {
			int N = pl.getNumBands();
			if (N == 0)
				throw new IllegalArgumentException("Must have at least one band");
			double result = min(pl.bands[0]);
			for (int i = 1; i < N; i++) {
				result = Math.min(result, min(pl.bands[i]));
			}
			return result;
		} else {
			throw new IllegalArgumentException("Image type not yet supported " + input.getClass().getSimpleName());
		}
	}

	/// Returns the sum of all the pixels in the image across all bands.
	///
	/// @param input Input image. Not modified.
	/// @return Sum of pixel intensity values
	public static double sum( ImageBase input ) {

		if (input instanceof ImageGray) {
			if (GrayU8.class == input.getClass()) {
				return ImageStatistics.sum((GrayU8)input);
			} else if (GrayS8.class == input.getClass()) {
				return ImageStatistics.sum((GrayS8)input);
			} else if (GrayU16.class == input.getClass()) {
				return ImageStatistics.sum((GrayU16)input);
			} else if (GrayS16.class == input.getClass()) {
				return ImageStatistics.sum((GrayS16)input);
			} else if (GrayS32.class == input.getClass()) {
				return ImageStatistics.sum((GrayS32)input);
			} else if (GrayS64.class == input.getClass()) {
				return ImageStatistics.sum((GrayS64)input);
			} else if (GrayF32.class == input.getClass()) {
				return ImageStatistics.sum((GrayF32)input);
			} else if (GrayF64.class == input.getClass()) {
				return ImageStatistics.sum((GrayF64)input);
			} else {
				throw new IllegalArgumentException("Unknown image Type");
			}
		} else if (input instanceof ImageInterleaved) {
			if (InterleavedU8.class == input.getClass()) {
				return ImageStatistics.sum((InterleavedU8)input);
			} else if (InterleavedS8.class == input.getClass()) {
				return ImageStatistics.sum((InterleavedS8)input);
			} else if (InterleavedU16.class == input.getClass()) {
				return ImageStatistics.sum((InterleavedU16)input);
			} else if (InterleavedS16.class == input.getClass()) {
				return ImageStatistics.sum((InterleavedS16)input);
			} else if (InterleavedS32.class == input.getClass()) {
				return ImageStatistics.sum((InterleavedS32)input);
			} else if (InterleavedS64.class == input.getClass()) {
				return ImageStatistics.sum((InterleavedS64)input);
			} else if (InterleavedF32.class == input.getClass()) {
				return ImageStatistics.sum((InterleavedF32)input);
			} else if (InterleavedF64.class == input.getClass()) {
				return ImageStatistics.sum((InterleavedF64)input);
			} else {
				throw new IllegalArgumentException("Unknown image Type");
			}
		} else if (input instanceof Planar in) {
			double sum = 0;
			for (int i = 0; i < in.getNumBands(); i++) {
				sum += sum(in.getBand(i));
			}
			return sum;
		} else {
			throw new IllegalArgumentException("Image type not yet supported " + input.getClass().getSimpleName());
		}
	}

	/// Returns the mean pixel intensity value.
	///
	/// @param input Input image. Not modified.
	/// @return Mean pixel value
	public static double mean( ImageBase input ) {

		if (input instanceof ImageGray) {
			if (GrayU8.class == input.getClass()) {
				return ImageStatistics.mean((GrayU8)input);
			} else if (GrayS8.class == input.getClass()) {
				return ImageStatistics.mean((GrayS8)input);
			} else if (GrayU16.class == input.getClass()) {
				return ImageStatistics.mean((GrayU16)input);
			} else if (GrayS16.class == input.getClass()) {
				return ImageStatistics.mean((GrayS16)input);
			} else if (GrayS32.class == input.getClass()) {
				return ImageStatistics.mean((GrayS32)input);
			} else if (GrayS64.class == input.getClass()) {
				return ImageStatistics.mean((GrayS64)input);
			} else if (GrayF32.class == input.getClass()) {
				return ImageStatistics.mean((GrayF32)input);
			} else if (GrayF64.class == input.getClass()) {
				return ImageStatistics.mean((GrayF64)input);
			} else {
				throw new IllegalArgumentException("Unknown image Type");
			}
		} else if (input instanceof ImageInterleaved) {
			if (InterleavedU8.class == input.getClass()) {
				return ImageStatistics.mean((InterleavedU8)input);
			} else if (InterleavedS8.class == input.getClass()) {
				return ImageStatistics.mean((InterleavedS8)input);
			} else if (InterleavedU16.class == input.getClass()) {
				return ImageStatistics.mean((InterleavedU16)input);
			} else if (InterleavedS16.class == input.getClass()) {
				return ImageStatistics.mean((InterleavedS16)input);
			} else if (InterleavedS32.class == input.getClass()) {
				return ImageStatistics.mean((InterleavedS32)input);
			} else if (InterleavedS64.class == input.getClass()) {
				return ImageStatistics.mean((InterleavedS64)input);
			} else if (InterleavedF32.class == input.getClass()) {
				return ImageStatistics.mean((InterleavedF32)input);
			} else if (InterleavedF64.class == input.getClass()) {
				return ImageStatistics.mean((InterleavedF64)input);
			} else {
				throw new IllegalArgumentException("Unknown image Type");
			}
		} else if (input instanceof Planar in) {
			double mean = 0;
			for (int i = 0; i < in.getNumBands(); i++) {
				mean += mean(in.getBand(i));
			}
			return mean/in.getNumBands();
		} else {
			throw new IllegalArgumentException("Image type not yet supported " + input.getClass().getSimpleName());
		}
	}

	/// Computes the variance of pixel intensity values inside the image.
	///
	/// @param input Input image. Not modified.
	/// @param mean Mean pixel intensity value.
	/// @return Pixel variance
	public static <T extends ImageGray<T>> double variance( T input, double mean ) {

		if (GrayU8.class == input.getClass()) {
			return ImageStatistics.variance((GrayU8)input, mean);
		} else if (GrayS8.class == input.getClass()) {
			return ImageStatistics.variance((GrayS8)input, mean);
		} else if (GrayU16.class == input.getClass()) {
			return ImageStatistics.variance((GrayU16)input, mean);
		} else if (GrayS16.class == input.getClass()) {
			return ImageStatistics.variance((GrayS16)input, mean);
		} else if (GrayS32.class == input.getClass()) {
			return ImageStatistics.variance((GrayS32)input, mean);
		} else if (GrayS64.class == input.getClass()) {
			return ImageStatistics.variance((GrayS64)input, mean);
		} else if (GrayF32.class == input.getClass()) {
			return ImageStatistics.variance((GrayF32)input, (float)mean);
		} else if (GrayF64.class == input.getClass()) {
			return ImageStatistics.variance((GrayF64)input, mean);
		} else {
			throw new IllegalArgumentException("Unknown image Type");
		}
	}

	/// Computes the mean of the difference squared between the two images.
	///
	/// @param inputA Input image. Not modified.
	/// @param inputB Input image. Not modified.
	/// @return Mean difference squared
	public static <T extends ImageBase<T>> double meanDiffSq( T inputA, T inputB ) {

		if (inputA instanceof ImageGray) {
			if (GrayU8.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((GrayU8)inputA, (GrayU8)inputB);
			} else if (GrayS8.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((GrayS8)inputA, (GrayS8)inputB);
			} else if (GrayU16.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((GrayU16)inputA, (GrayU16)inputB);
			} else if (GrayS16.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((GrayS16)inputA, (GrayS16)inputB);
			} else if (GrayS32.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((GrayS32)inputA, (GrayS32)inputB);
			} else if (GrayS64.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((GrayS64)inputA, (GrayS64)inputB);
			} else if (GrayF32.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((GrayF32)inputA, (GrayF32)inputB);
			} else if (GrayF64.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((GrayF64)inputA, (GrayF64)inputB);
			} else {
				throw new IllegalArgumentException("Unknown image Type");
			}
		} else if (inputA instanceof ImageInterleaved) {
			if (InterleavedU8.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((InterleavedU8)inputA, (InterleavedU8)inputB);
			} else if (InterleavedS8.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((InterleavedS8)inputA, (InterleavedS8)inputB);
			} else if (InterleavedU16.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((InterleavedU16)inputA, (InterleavedU16)inputB);
			} else if (InterleavedS16.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((InterleavedS16)inputA, (InterleavedS16)inputB);
			} else if (InterleavedS32.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((InterleavedS32)inputA, (InterleavedS32)inputB);
			} else if (InterleavedS64.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((InterleavedS64)inputA, (InterleavedS64)inputB);
			} else if (InterleavedF32.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((InterleavedF32)inputA, (InterleavedF32)inputB);
			} else if (InterleavedF64.class == inputA.getClass()) {
				return ImageStatistics.meanDiffSq((InterleavedF64)inputA, (InterleavedF64)inputB);
			} else {
				throw new IllegalArgumentException("Unknown image Type");
			}
		} else if (inputA instanceof Planar inA) {
			double mean = 0;
			var inB = (Planar)inputB;
			for (int i = 0; i < inA.getNumBands(); i++) {
				mean += meanDiffSq(inA.getBand(i), inB.getBand(i));
			}
			return mean/inA.getNumBands();
		} else {
			throw new IllegalArgumentException("Image type not yet supported " + inputA.getClass().getSimpleName());
		}
	}

	/// Computes the mean of the absolute value of the difference between the two images across all bands
	///
	/// @param inputA Input image. Not modified.
	/// @param inputB Input image. Not modified.
	/// @return Mean absolute difference
	public static <T extends ImageBase<T>> double meanDiffAbs( T inputA, T inputB ) {

		if (inputA instanceof ImageGray) {
			if (GrayU8.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((GrayU8)inputA, (GrayU8)inputB);
			} else if (GrayS8.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((GrayS8)inputA, (GrayS8)inputB);
			} else if (GrayU16.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((GrayU16)inputA, (GrayU16)inputB);
			} else if (GrayS16.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((GrayS16)inputA, (GrayS16)inputB);
			} else if (GrayS32.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((GrayS32)inputA, (GrayS32)inputB);
			} else if (GrayS64.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((GrayS64)inputA, (GrayS64)inputB);
			} else if (GrayF32.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((GrayF32)inputA, (GrayF32)inputB);
			} else if (GrayF64.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((GrayF64)inputA, (GrayF64)inputB);
			} else {
				throw new IllegalArgumentException("Unknown image Type");
			}
		} else if (inputA instanceof ImageInterleaved) {
			if (InterleavedU8.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((InterleavedU8)inputA, (InterleavedU8)inputB);
			} else if (InterleavedS8.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((InterleavedS8)inputA, (InterleavedS8)inputB);
			} else if (InterleavedU16.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((InterleavedU16)inputA, (InterleavedU16)inputB);
			} else if (InterleavedS16.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((InterleavedS16)inputA, (InterleavedS16)inputB);
			} else if (InterleavedS32.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((InterleavedS32)inputA, (InterleavedS32)inputB);
			} else if (InterleavedS64.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((InterleavedS64)inputA, (InterleavedS64)inputB);
			} else if (InterleavedF32.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((InterleavedF32)inputA, (InterleavedF32)inputB);
			} else if (InterleavedF64.class == inputA.getClass()) {
				return ImageStatistics.meanDiffAbs((InterleavedF64)inputA, (InterleavedF64)inputB);
			} else {
				throw new IllegalArgumentException("Unknown image Type");
			}
		} else if (inputA instanceof Planar inA) {
			double mean = 0;
			var inB = (Planar)inputB;
			for (int i = 0; i < inA.getNumBands(); i++) {
				mean += meanDiffAbs(inA.getBand(i), inB.getBand(i));
			}
			return mean/inA.getNumBands();
		} else {
			throw new IllegalArgumentException("Image type not yet supported " + inputA.getClass().getSimpleName());
		}
	}

	/// Computes the histogram of intensity values for the image. Each bin is one intensity value and the first bin is
	/// minValue. Floating point images are truncated to an integer using "(int)(value - minValue)".
	///
	/// @param input (input) Image.
	/// @param minValue (input) Minimum possible intensity value
	/// @param histogram (output) Storage for histogram. Must have an element for every value from minValue to the
	/// largest pixel value.
	public static void histogram( ImageGray input, double minValue, int[] histogram ) {
		if (GrayU8.class == input.getClass()) {
			ImageStatistics.histogram((GrayU8)input, (int)minValue, histogram);
		} else if (GrayS8.class == input.getClass()) {
			ImageStatistics.histogram((GrayS8)input, (int)minValue, histogram);
		} else if (GrayU16.class == input.getClass()) {
			ImageStatistics.histogram((GrayU16)input, (int)minValue, histogram);
		} else if (GrayS16.class == input.getClass()) {
			ImageStatistics.histogram((GrayS16)input, (int)minValue, histogram);
		} else if (GrayS32.class == input.getClass()) {
			ImageStatistics.histogram((GrayS32)input, (int)minValue, histogram);
		} else if (GrayS64.class == input.getClass()) {
			ImageStatistics.histogram((GrayS64)input, (long)minValue, histogram);
		} else if (GrayF32.class == input.getClass()) {
			ImageStatistics.histogram((GrayF32)input, (float)minValue, histogram);
		} else if (GrayF64.class == input.getClass()) {
			ImageStatistics.histogram((GrayF64)input, minValue, histogram);
		} else {
			throw new IllegalArgumentException("Unknown image Type");
		}
	}

	/// Computes the histogram after rescaling intensity values to fit inside `histogram`. All bins cover an equal range
	/// of values. This is useful when the range of values is large and a bin for each value would be too sparse to show
	/// the shape of the distribution. E.g. GrayU16 with pixel values from 0 to 65535 could instead use 200 bins.
	///
	/// @param input (input) Image. All pixels must have a value from minValue to maxValue.
	/// @param minValue (input) Minimum possible intensity value
	/// @param maxValue (input) Maximum possible intensity value, inclusive
	/// @param histogram (output) Storage for histogram. Its length specifies the number of bins.
	public static void histogramScaled( ImageGray input, double minValue, double maxValue, int[] histogram ) {
		if (GrayU8.class == input.getClass()) {
			ImageStatistics.histogramScaled((GrayU8)input, (int)minValue, (int)maxValue, histogram);
		} else if (GrayS8.class == input.getClass()) {
			ImageStatistics.histogramScaled((GrayS8)input, (int)minValue, (int)maxValue, histogram);
		} else if (GrayU16.class == input.getClass()) {
			ImageStatistics.histogramScaled((GrayU16)input, (int)minValue, (int)maxValue, histogram);
		} else if (GrayS16.class == input.getClass()) {
			ImageStatistics.histogramScaled((GrayS16)input, (int)minValue, (int)maxValue, histogram);
		} else if (GrayS32.class == input.getClass()) {
			ImageStatistics.histogramScaled((GrayS32)input, (int)minValue, (int)maxValue, histogram);
		} else if (GrayS64.class == input.getClass()) {
			ImageStatistics.histogramScaled((GrayS64)input, (long)minValue, (long)maxValue, histogram);
		} else if (GrayF32.class == input.getClass()) {
			ImageStatistics.histogramScaled((GrayF32)input, (float)minValue, (float)maxValue, histogram);
		} else if (GrayF64.class == input.getClass()) {
			ImageStatistics.histogramScaled((GrayF64)input, minValue, maxValue, histogram);
		} else {
			throw new IllegalArgumentException("Unknown image Type");
		}
	}
}
