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

package boofcv.override;

import org.jetbrains.annotations.Nullable;

import java.util.concurrent.atomic.AtomicLong;

/// Exceptions thrown by the overrides of one [BOverrideClass], after which BoofCV used its own implementation.
/// Without it, a broken override only shows up as slower code. [BOverrideUnsupportedException] isn't recorded, since
/// it means the override doesn't support the input.
public class BOverrideFailures {
	private final AtomicLong count = new AtomicLong();
	private volatile @Nullable RuntimeException last;

	/// Records an exception thrown by an override, unless it's a [BOverrideUnsupportedException]
	public void add( RuntimeException e ) {
		if (e instanceof BOverrideUnsupportedException)
			return;
		last = e;
		count.incrementAndGet();
	}

	/// Number of exceptions since creation or the last [#reset]
	public long getCount() {return count.get();}

	/// The most recent exception, or null if there are none
	public @Nullable RuntimeException getLast() {return last;}

	public void reset() {
		count.set(0);
		last = null;
	}
}
