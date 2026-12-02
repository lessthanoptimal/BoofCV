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

package boofcv.factory.feature.detect.extract;

import boofcv.abst.feature.detect.extract.ConfigExtract;
import boofcv.abst.feature.detect.extract.NonMaxSuppression;
import boofcv.override.BOverrideManager;
import boofcv.override.BOverrideUnsupportedException;
import boofcv.struct.QueueCorner;
import boofcv.testing.BoofStandardJUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class TestFactoryFeatureExtractor extends BoofStandardJUnit {
	@AfterEach void clearOverrides() {
		BOverrideManager.clear();
	}

	/// If an override returns null or throws a BOverrideUnsupportedException, the factory creates BoofCV's extractor
	@Test void overrideDeclines() {
		checkOverrideDeclines(false);
		checkOverrideDeclines(true);
	}

	void checkOverrideDeclines( boolean exception ) {
		List<String> called = new ArrayList<>();
		BOverrideFactoryFeatureExtractor.nonmax = ( config, intensityScale ) -> {
			called.add("nonmax");
			if (exception)
				throw new BOverrideUnsupportedException("Unsupported");
			return null;
		};
		BOverrideFactoryFeatureExtractor.nonmaxCandidate = config -> {
			called.add("nonmaxCandidate");
			if (exception)
				throw new BOverrideUnsupportedException("Unsupported");
			return null;
		};

		assertNotNull(FactoryFeatureExtractor.nonmax(new ConfigExtract(), 1.0f));
		assertNotNull(FactoryFeatureExtractor.nonmaxCandidate(new ConfigExtract()));
		assertEquals(List.of("nonmax", "nonmaxCandidate"), called);
	}

	/// If an override returns an extractor, the factory returns it after setting its storage access
	@Test void overrideReturnsExtractor() {
		List<String> called = new ArrayList<>();
		NonMaxSuppression<?> expected = (NonMaxSuppression<?>)Proxy.newProxyInstance(
				NonMaxSuppression.class.getClassLoader(), new Class<?>[]{NonMaxSuppression.class},
				( proxy, method, args ) -> {
					called.add(method.getName());
					return null;
				});
		BOverrideFactoryFeatureExtractor.nonmax = ( config, intensityScale ) -> expected;
		BOverrideFactoryFeatureExtractor.nonmaxCandidate = config -> expected;

		NonMaxSuppression<QueueCorner> found = FactoryFeatureExtractor.nonmax(new ConfigExtract(), 1.0f);
		assertSame(expected, found);
		assertSame(expected, FactoryFeatureExtractor.nonmaxCandidate(new ConfigExtract()));
		assertEquals(List.of("storageAccess", "storageAccess"), called);
	}
}
