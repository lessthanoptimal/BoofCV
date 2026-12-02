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

/// Thrown by an override that doesn't support its input, so BoofCV uses its own implementation instead. Unlike any
/// other exception an override throws, it isn't a failure and [BOverrideFailures] doesn't record it.
public class BOverrideUnsupportedException extends RuntimeException {
	public BOverrideUnsupportedException( String message ) {
		super(message);
	}

	/// See RuntimeException. Without a stack trace it's cheap to throw on every call
	protected BOverrideUnsupportedException( String message, @Nullable Throwable cause, boolean enableSuppression,
											 boolean writableStackTrace ) {
		super(message, cause, enableSuppression, writableStackTrace);
	}
}
