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

package boofcv.alg.filter.derivative;

import boofcv.BoofTesting;
import boofcv.alg.misc.GImageMiscOps;
import boofcv.core.image.border.FactoryImageBorder;
import boofcv.alg.filter.blur.BOverrideBlurImageOps;
import boofcv.override.BOverrideManager;
import boofcv.override.BOverrideUnsupportedException;
import boofcv.struct.border.BorderType;
import boofcv.struct.border.ImageBorder_S32;
import boofcv.struct.image.GrayF32;
import boofcv.struct.image.GrayS16;
import boofcv.struct.image.GrayS32;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.ImageGray;
import boofcv.testing.BoofStandardJUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestBOverrideGradient extends BoofStandardJUnit {
	@AfterEach void clearOverrides() {
		BOverrideManager.clear();
		BOverrideGradient.failures.reset();
	}

	/// Every gradient gives its type and the reshaped outputs to a registered override, and uses its own code if
	/// the override throws a RuntimeException
	@Test void override() {
		for (DerivativeType type : DerivativeType.values()) {
			for (Class<?> imageType : new Class[]{GrayU8.class, GrayS16.class, GrayF32.class}) {
				ImageGray input = imageType == GrayF32.class ? new GrayF32(20, 15) :
						imageType == GrayS16.class ? new GrayS16(20, 15) : new GrayU8(20, 15);
				ImageGray derivType = imageType == GrayF32.class ? new GrayF32(1, 1) : new GrayS16(1, 1);
				check(input, derivType, ( dx, dy ) -> GImageDerivativeOps.gradient(type, input, dx, dy, BorderType.REFLECT),
						type);
			}
		}

		// The only gradient with a different output type for the same input
		var input = new GrayU8(20, 15);
		check(input, new GrayS32(1, 1), ( dx, dy ) -> GradientThree.process(input, (GrayS32)dx, (GrayS32)dy,
				(ImageBorder_S32)FactoryImageBorder.wrap(BorderType.REFLECT, input)), DerivativeType.THREE);
	}

	/// An override that throws falls back to BoofCV's code. Only an exception other than
	/// BOverrideUnsupportedException is recorded, and only in this family's failures
	@Test void failures() {
		var input = new GrayU8(20, 15);
		var dx = new GrayS16(20, 15);
		var dy = new GrayS16(20, 15);

		BOverrideGradient.gradient = ( t, in, x, y, border ) -> {
			throw new BOverrideUnsupportedException("Unsupported");
		};
		assertFalse(BOverrideGradient.invokeNative(DerivativeType.SOBEL, input, dx, dy, null));
		assertEquals(0, BOverrideGradient.failures.getCount());

		var failure = new IllegalStateException("Broken");
		BOverrideGradient.gradient = ( t, in, x, y, border ) -> {
			throw failure;
		};
		assertFalse(BOverrideGradient.invokeNative(DerivativeType.SOBEL, input, dx, dy, null));
		assertEquals(1, BOverrideGradient.failures.getCount());
		assertSame(failure, BOverrideGradient.failures.getLast());
		assertEquals(0, BOverrideBlurImageOps.failures.getCount());
	}

	interface Process {
		void process( ImageGray dx, ImageGray dy );
	}

	private void check( ImageGray input, ImageGray derivType, Process process, DerivativeType type ) {
		GImageMiscOps.fillUniform(input, rand, 0, 100);
		ImageGray expectedX = (ImageGray)derivType.createNew(1, 1);
		ImageGray expectedY = (ImageGray)derivType.createNew(1, 1);
		process.process(expectedX, expectedY);

		// The override fills the outputs with 3
		List<Object> called = new ArrayList<>();
		BOverrideGradient.gradient = ( t, in, dx, dy, border ) -> {
			called.add(t);
			called.add(border);
			GImageMiscOps.fill(dx, 3);
			GImageMiscOps.fill(dy, 3);
		};
		ImageGray foundX = (ImageGray)derivType.createNew(1, 1);
		ImageGray foundY = (ImageGray)derivType.createNew(1, 1);
		process.process(foundX, foundY);
		assertEquals(List.of(type, BorderType.REFLECT), called);
		ImageGray threes = (ImageGray)expectedX.createSameShape();
		GImageMiscOps.fill(threes, 3);
		BoofTesting.assertEquals(threes, foundX, 0);
		BoofTesting.assertEquals(threes, foundY, 0);

		BOverrideGradient.gradient = ( t, in, dx, dy, border ) -> {
			throw new IllegalArgumentException("Unsupported");
		};
		process.process(foundX, foundY);
		BoofTesting.assertEquals(expectedX, foundX, 0);
		BoofTesting.assertEquals(expectedY, foundY, 0);
	}
}
