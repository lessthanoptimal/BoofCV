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

package boofcv.abst.disparity;

import boofcv.BoofTesting;
import boofcv.alg.misc.GImageMiscOps;
import boofcv.concurrency.BoofConcurrency;
import boofcv.core.image.GeneralizedImageOps;
import boofcv.struct.image.ImageBase;
import boofcv.struct.image.ImageGray;
import boofcv.struct.image.ImageType;
import boofcv.testing.BoofStandardJUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public abstract class GenericStereoDisparityChecks<Image extends ImageBase<Image>, Disparity extends ImageGray<Disparity>>
		extends BoofStandardJUnit {
	int width = 80;
	int height = 60;

	double minPixelValue;
	double maxPixelValue;
	ImageType<Image> inputType;
	ImageType<Disparity> disparityType;

	Image left, right;

	/// If false, sub-image inputs aren't tested
	protected boolean subimageInputs = true;

	protected GenericStereoDisparityChecks( ImageType<Image> inputType, ImageType<Disparity> disparityType ) {
		this.inputType = inputType;
		this.disparityType = disparityType;

		if (inputType.getDataType().isInteger()) {
			switch (inputType.getDataType().getNumBits()) {
				case 8 -> {
					minPixelValue = 0;
					maxPixelValue = 255;
				}
				case 16 -> {
					minPixelValue = 0;
					maxPixelValue = 2000;
				}
				default -> throw new RuntimeException("Unexpected input image");
			}
		} else {
			minPixelValue = -1;
			maxPixelValue = 1;
		}

		left = inputType.createImage(width, height);
		right = inputType.createImage(width, height);

		// Randomly fill images, but the right should have a constant offset of 8
		GImageMiscOps.fillUniform(left, rand, minPixelValue, maxPixelValue);
		GImageMiscOps.copy(8, 0, 0, 0, width - 8, height, left, right);
	}

	public abstract StereoDisparity<Image, Disparity> createAlg( int disparityMin, int disparityRange );

	/** True if the algorithm being tested supports a negative minimum disparity. */
	protected boolean supportsNegativeDisparity() { return false; }

	/**
	 * Checks to see if it blows up, sets invalid as invalid, and marks at least some pixels as valid
	 */
	@Test
	void minimalSanityCheck() {
		for (int disparityMin : new int[]{0, 1, 5}) {
			for (int range : new int[]{1, 20}) {
				sanityCheck(disparityMin, range);
			}
		}

		if (supportsNegativeDisparity()) {
			// negative minimum disparity. The range is chosen so the true (+8) disparity stays inside it.
			for (int disparityMin : new int[]{-3, -8}) {
				sanityCheck(disparityMin, 20);
			}
		}
	}

	private void sanityCheck( int disparityMin, int range ) {
		StereoDisparity<Image, Disparity> alg = createAlg(disparityMin, range);
		alg.process(left, right);
		checkDisparity(disparityMin, range, alg.getDisparity());

		assertEquals(disparityMin, alg.getDisparityMin());
		assertEquals(range, alg.getDisparityRange());
		assertTrue(range <= alg.getInvalidValue());
	}

	/** The reported disparity type must match the type of the returned disparity image */
	@Test void disparityType() {
		StereoDisparity<Image, Disparity> alg = createAlg(0, 20);
		assertEquals(disparityType.getImageClass(), alg.getDisparityType());
		alg.process(left, right);
		assertEquals(alg.getDisparityType(), alg.getDisparity().getClass());
	}

	@Test
	void runTwiceSameResult() {
		StereoDisparity<Image, Disparity> alg = createAlg(0, 20);
		alg.process(left, right);

		Disparity expected = alg.getDisparity().clone();
		alg.process(left, right);

		BoofTesting.assertEquals(expected, alg.getDisparity(), 1e-4);
	}

	/// Sub-image inputs must give the same disparity as the images they were copied from
	@Test void subimageInputs() {
		if (!subimageInputs)
			return;
		StereoDisparity<Image, Disparity> alg = createAlg(0, 20);
		alg.process(left, right);
		Disparity expected = alg.getDisparity().clone();

		alg.process(BoofTesting.createSubImageOf(left), BoofTesting.createSubImageOf(right));
		BoofTesting.assertEquals(expected, alg.getDisparity(), 0.0);
	}

	/** Checks to see if it blows up if the image's width is smaller than the maximum disparity */
	@Test void disparityLargerThanImage() {
		BoofConcurrency.USE_CONCURRENT = false;
		Image left = this.left.createNew(15, 30);
		Image right = this.right.createNew(15, 30);

		createAlg(0, 30).process(left, right);
	}

	private void checkDisparity( int min, int range, Disparity disparity ) {
		int max = min + range - 1;
		int totalValid = 0;
		int totalEligible = 0;
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				// columns where no disparity keeps the match inside the image are invalid (either border)
				int hi = Math.min(max, x);
				int lo = Math.max(min, x - (width - 1));
				double v = GeneralizedImageOps.get(disparity, x, y);
				if (hi < lo) {
					assertEquals(range, v, 1e-4);
				} else {
					totalEligible++;
					if (v < range)
						totalValid++;
				}
			}
		}

		assertTrue(totalValid/(double)totalEligible >= 0.4);
	}
}
