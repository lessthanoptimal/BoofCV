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

package boofcv.alg.feature.detect.line;

import boofcv.abst.feature.detect.extract.ConfigExtract;
import boofcv.abst.feature.detect.extract.NonMaxSuppression;
import boofcv.factory.feature.detect.extract.FactoryFeatureExtractor;
import boofcv.struct.image.GrayF32;
import boofcv.testing.BoofStandardJUnit;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestHoughParametersFootOfNorm extends BoofStandardJUnit {
	/// Only points close to the image center are invalid
	@Test void isTransformValid() {
		var alg = new HoughParametersFootOfNorm(5);
		alg.initialize(100, 200, new GrayF32(1, 1));

		assertFalse(alg.isTransformValid(50, 100));
		assertFalse(alg.isTransformValid(54, 96));
		assertTrue(alg.isTransformValid(55, 100));
		assertTrue(alg.isTransformValid(50, 95));
		assertTrue(alg.isTransformValid(50, 50));
	}

	@Nested
	class Gradient extends CommonHoughGradientChecks {
		@Override
		HoughTransformGradient createAlgorithm( Class derivType ) {
			NonMaxSuppression extractor = FactoryFeatureExtractor.nonmax(new ConfigExtract(4, 5, 0, true), 1);
			var hough = new HoughParametersFootOfNorm(5);
			return new HoughTransformGradient(extractor,hough,derivType);
		}
	}

	@Nested
	class Gradient_MT extends CommonHoughGradientChecks {
		@Override
		HoughTransformGradient createAlgorithm( Class derivType ) {
			NonMaxSuppression extractor = FactoryFeatureExtractor.nonmax(new ConfigExtract(4, 5, 0, true), 1);
			var hough = new HoughParametersFootOfNorm(5);
			return new HoughTransformGradient_MT(extractor,hough,derivType);
		}
	}
}
