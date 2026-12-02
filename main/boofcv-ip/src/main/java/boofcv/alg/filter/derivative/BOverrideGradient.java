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

import boofcv.override.BOverrideClass;
import boofcv.override.BOverrideFailures;
import boofcv.override.BOverrideManager;
import boofcv.override.BOverrideUnsupportedException;
import boofcv.struct.border.BorderType;
import boofcv.struct.border.ImageBorder;
import boofcv.struct.image.ImageGray;
import org.jetbrains.annotations.Nullable;

/// Override for the gradient classes listed in [DerivativeType]. An override declines an input by throwing a
/// [BOverrideUnsupportedException], and the gradient class then uses its own code. It does the same after any other
/// RuntimeException, which [#failures] records
public class BOverrideGradient extends BOverrideClass {

	/// Exceptions the overrides below threw, after which BoofCV used its own implementation
	public static final BOverrideFailures failures = new BOverrideFailures();

	static {
		BOverrideManager.register(BOverrideGradient.class);
	}

	public static @Nullable Gradient gradient;

	/// Same arguments as `process()` in the gradient class selected by type. The outputs have already been reshaped
	public interface Gradient {
		void process( DerivativeType type, ImageGray<?> input, ImageGray<?> derivX, ImageGray<?> derivY,
					  BorderType border );
	}

	/// Returns true if the override processed the image
	public static boolean invokeNative( DerivativeType type, ImageGray<?> input, ImageGray<?> derivX,
										ImageGray<?> derivY, @Nullable ImageBorder<?> border ) {
		if (gradient == null || !canOverride(border))
			return false;
		try {
			gradient.process(type, input, derivX, derivY, overrideBorderOrSkip(border));
			return true;
		} catch (RuntimeException e) {
			failures.add(e);
			return false;
		}
	}
}
