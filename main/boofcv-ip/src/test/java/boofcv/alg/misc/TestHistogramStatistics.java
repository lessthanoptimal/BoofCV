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

import boofcv.testing.BoofStandardJUnit;
import org.ejml.UtilEjml;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TestHistogramStatistics extends BoofStandardJUnit {
	@Test void variance() {
		int[] histogram = new int[]{0,3,10,3,6};

		double mean = HistogramStatistics.mean(histogram,4);
		double found = HistogramStatistics.variance(histogram,mean,4);
		assertEquals(0.375,found, UtilEjml.TEST_F64);
	}

	@Test void count() {
		int[] histogram = new int[]{0,3,10,3,6};

		int found = HistogramStatistics.count(histogram,4);
		assertEquals(16,found);
	}

	@Test void mean() {
		int[] histogram = new int[]{0,3,10,3,6};

		double found = HistogramStatistics.mean(histogram,4);
		assertEquals((3+10*2+3*3)/(16.0),found, UtilEjml.TEST_F64);
	}

	/// A bin's count times its value is larger than an integer
	@Test void mean_overflow() {
		int[] histogram = new int[256];
		histogram[100] = 1_000_000;
		histogram[200] = 20_000_000;

		double expected = (100.0*1_000_000 + 200.0*20_000_000)/21_000_000;
		assertEquals(expected, HistogramStatistics.mean(histogram, 256), UtilEjml.TEST_F64);
	}

	@Test void percentile() {
		int[] histogram = new int[]{0,3,10,3,6};

		int found = HistogramStatistics.percentile(histogram,0,4);
		assertEquals(0,found, UtilEjml.TEST_F64);
		found = HistogramStatistics.percentile(histogram,1.0,4);
		assertEquals(3,found, UtilEjml.TEST_F64);
		found = HistogramStatistics.percentile(histogram,0.2,4);
		assertEquals(1,found, UtilEjml.TEST_F64);
		found = HistogramStatistics.percentile(histogram,0.6,4);
		assertEquals(2,found, UtilEjml.TEST_F64);
	}
}
