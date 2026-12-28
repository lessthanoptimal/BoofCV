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

package boofcv.alg.enhance.impl;

import boofcv.BoofTesting;
import boofcv.alg.enhance.EnhanceImageOps;
import boofcv.alg.enhance.GEnhanceImageOps;
import boofcv.alg.misc.GImageMiscOps;
import boofcv.alg.misc.GImageStatistics;
import boofcv.core.image.GeneralizedImageOps;
import boofcv.struct.image.GrayI;
import boofcv.struct.image.ImageGray;
import boofcv.testing.BoofStandardJUnit;
import org.ddogleg.struct.DogArray_I32;
import org.junit.jupiter.api.Test;
import pabeles.concurrency.GrowArray;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SuppressWarnings({"unchecked", "rawtypes"})
public class TestImplEnhanceHistogram extends BoofStandardJUnit {

	int width = 15;
	int height = 20;

	@Test void applyTransform() {
		int numFound = 0;

		Method[] methods = ImplEnhanceHistogram.class.getMethods();
		for( int i = 0; i < methods.length; i++ ) {
			if( methods[i].getName().compareTo("applyTransform") != 0 )
				continue;

			numFound++;

			Class imageType = methods[i].getParameterTypes()[0];
			ImageGray input = GeneralizedImageOps.createSingleBand(imageType,width,height);
			ImageGray output = GeneralizedImageOps.createSingleBand(imageType,width,height);

			applyTransform( input , output );

			BoofTesting.checkSubImage(this,"applyTransform",true,input,output);
		}

		assertEquals(5,numFound);
	}

	public void applyTransform(ImageGray input , ImageGray output ) {
		int min = input.getDataType().isSigned() ? -10 : 0;
		int[] transform = new int[10-min];

		GImageMiscOps.fillUniform(input, rand, Math.min(min+1,0), 9); // upper limit is inclusive
		for( int i = min; i < 10; i++ )
			transform[i-min] = i*2;

		if(input.getDataType().isSigned() ) {
			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class,"applyTransform",
					input,transform,-10,output);
		} else {
			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class,"applyTransform",
				input,transform,output);
		}

		for( int y = 0; y < height; y++ ) {
			for( int x = 0; x < width; x++ ) {
				double valueIn = GeneralizedImageOps.get(input,x,y);
				double valueOut = GeneralizedImageOps.get(output,x,y);

				assertEquals(2*valueIn,valueOut,1e-5);
			}
		}
	}

	/**
	 * Validate naive algorithm by comparing it against to the full image equalization that has been passed
	 * sub-images.
	 */
	@Test void equalizeLocalNaive() {
		int numFound = 0;

		Method[] methods = ImplEnhanceHistogram.class.getMethods();
		for (Method method : methods) {
			if (method.getName().compareTo("equalizeLocalNaive") != 0)
				continue;

			numFound++;

			Class imageType = method.getParameterTypes()[0];
			GrayI input = (GrayI) GeneralizedImageOps.createSingleBand(imageType, width, height);
			GrayI output = (GrayI) GeneralizedImageOps.createSingleBand(imageType, width, height);

			equalizeLocalNaive(input, output);

			BoofTesting.checkSubImage(this, "equalizeLocalNaive", true, input, output);
		}

		assertEquals(2,numFound);
	}

	public void equalizeLocalNaive(GrayI input , GrayI output ) {

		GrayI tmp = GeneralizedImageOps.createSingleBand(input.getClass(),input.width, input.height);
		GrowArray<DogArray_I32> workArrays = new GrowArray<>(DogArray_I32::new);

		int histogramLength = selectHistogramLength(input);
		GImageMiscOps.fillUniform(input,rand,0,histogramLength-1);

		for( int radius = 1; radius < 11; radius++ ) {
			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class, "equalizeLocalNaive", input, radius, histogramLength, output, workArrays);

			int width = 2*radius+1;

			for( int y = 0; y < height; y++ ) {
				int y0 = y - radius;
				int y1 = y + radius+1;
				if( y0 < 0 ) {
					y0 = 0; y1 = y0 +width;
					if( y1 > input.height )  y1 = input.height;
				} else if( y1 > input.height ) {
					y1 = input.height; y0 = y1 - width;
					if( y0 < 0 ) y0 = 0;
				}
				for( int x = 0; x < input.width; x++ ) {
					int x0 = x - radius;
					int x1 = x + radius+1;
					if( x0 < 0 ) {
						x0 = 0; x1 = x0 + width;
						if( x1 > input.width ) x1 = input.width;
					} else if( x1 > input.width ) {
						x1 = input.width; x0 = x1 - width;
						if( x0 < 0 ) x0 = 0;
					}

					// use the full image algorithm
					int[] histogram = new int[histogramLength];
					int[] transform = new int[histogramLength];
					GrayI subIn = (GrayI)input.subimage(x0,y0,x1,y1, null);
					GrayI subOut = (GrayI)tmp.subimage(x0,y0,x1,y1, null);
					GImageStatistics.histogram(subIn,0, histogram);
					EnhanceImageOps.equalize(histogram, transform);
					GEnhanceImageOps.applyTransform(subIn, transform, 0,subOut);

					int expected = subOut.get(x-x0,y-y0);
					int found = output.get(x,y);

					assertEquals(expected,found,x+" "+y);
				}
			}
		}
	}

	@Test void equalizeLocalInner() {
		int numFound = 0;

		Method[] methods = ImplEnhanceHistogram.class.getMethods();
		for (Method method : methods) {
			if (method.getName().compareTo("equalizeLocalNaive") != 0)
				continue;

			numFound++;

			Class imageType = method.getParameterTypes()[0];
			GrayI input = (GrayI) GeneralizedImageOps.createSingleBand(imageType, width, height);
			GrayI output = (GrayI) GeneralizedImageOps.createSingleBand(imageType, width, height);

			equalizeLocalInner(input, output);
			BoofTesting.checkSubImage(this, "equalizeLocalInner", true, input, output);
		}

		assertEquals(2,numFound);
	}

	public void equalizeLocalInner(GrayI input , GrayI found ) {
		GrayI expected = GeneralizedImageOps.createSingleBand(input.getClass(),input.width, input.height);
		GrowArray<DogArray_I32> workArrays = new GrowArray<>(DogArray_I32::new);

		int histogramLength = selectHistogramLength(input);
		GImageMiscOps.fillUniform(input,rand,0,histogramLength-1);

		for( int radius = 1; radius < 6; radius++ ) {
			// fill with zeros so it can be tested using checkBorderZero
			GImageMiscOps.fill(found,0);

			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class, "equalizeLocalNaive", input, radius, histogramLength, expected, workArrays);
			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class, "equalizeLocalInner", input, radius, histogramLength, found, workArrays);

			BoofTesting.assertEqualsInner(expected,found,1e-10,radius,radius,false);
			BoofTesting.checkBorderZero(found,radius);
		}
	}

	@Test void equalizeLocalRow() {
		int numFound = 0;

		Method[] methods = ImplEnhanceHistogram.class.getMethods();
		for (Method method : methods) {
			if (method.getName().compareTo("equalizeLocalRow") != 0)
				continue;

			numFound++;

			Class imageType = method.getParameterTypes()[0];
			GrayI input = (GrayI) GeneralizedImageOps.createSingleBand(imageType, width, height);
			GrayI output = (GrayI) GeneralizedImageOps.createSingleBand(imageType, width, height);

			equalizeLocalRow(input, output);
			BoofTesting.checkSubImage(this, "equalizeLocalRow", true, input, output);
		}

		assertEquals(2,numFound);
	}

	public void equalizeLocalRow(GrayI input , GrayI found ) {
		GrayI expected = GeneralizedImageOps.createSingleBand(input.getClass(),input.width, input.height);
		GrowArray<DogArray_I32> workArrays = new GrowArray<>(DogArray_I32::new);

		int histogramLength = selectHistogramLength(input);
		GImageMiscOps.fillUniform(input,rand,0,histogramLength-1);

		// check the top row
		for( int radius = 1; radius < 6; radius++ ) {
			// fill with zeros so it can be tested using checkBorderZero
			GImageMiscOps.fill(found,0);

			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class,
					"equalizeLocalNaive", input, radius, histogramLength, expected, workArrays);
			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class,
					"equalizeLocalRow", input, radius, histogramLength, 0, found, workArrays);

			GrayI subExpected = (GrayI)expected.subimage(0,0,width,radius, null);
			GrayI subFound = (GrayI)found.subimage(0,0,width,radius, null);

			// check solution
			BoofTesting.assertEquals(subExpected,subFound,1e-10);
			checkZeroOutsideRows(found,0,radius);
		}

		// check the bottom row
		for( int radius = 1; radius < 6; radius++ ) {
			// fill with zeros so it can be tested using checkBorderZero
			GImageMiscOps.fill(found,0);

			int start = input.height-radius;

			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class,
					"equalizeLocalNaive", input, radius, histogramLength, expected, workArrays);
			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class,
					"equalizeLocalRow", input, radius, histogramLength, start, found, workArrays);

			GrayI subExpected = (GrayI)expected.subimage(0,start,width,height, null);
			GrayI subFound = (GrayI)found.subimage(0,start,width,height, null);

			// check solution
			BoofTesting.assertEquals(subExpected,subFound,1e-10);
			checkZeroOutsideRows(found,start,height);
		}
	}

	private void checkZeroOutsideRows(GrayI image , int y0 , int y1) {
		for( int y = 0; y < height; y++ ) {
			if( y >= y0 && y < y1)
				continue;
			for( int x = 0; x < width; x ++ ) {
				assertEquals(0,image.get(x,y),x+" "+y);
			}
		}
	}

	@Test void equalizeLocalCol() {
		int numFound = 0;

		Method[] methods = ImplEnhanceHistogram.class.getMethods();
		for (Method method : methods) {
			if (method.getName().compareTo("equalizeLocalCol") != 0)
				continue;

			numFound++;

			Class imageType = method.getParameterTypes()[0];
			GrayI input = (GrayI) GeneralizedImageOps.createSingleBand(imageType, width, height);
			GrayI output = (GrayI) GeneralizedImageOps.createSingleBand(imageType, width, height);

			equalizeLocalCol(input, output);
			BoofTesting.checkSubImage(this, "equalizeLocalCol", true, input, output);
		}

		assertEquals(2,numFound);
	}

	public void equalizeLocalCol(GrayI input , GrayI found ) {
		GrayI expected = GeneralizedImageOps.createSingleBand(input.getClass(),input.width, input.height);
		GrowArray<DogArray_I32> workArrays = new GrowArray<>(DogArray_I32::new);

		int histogramLength = selectHistogramLength(input);
		GImageMiscOps.fillUniform(input,rand,1,histogramLength-1);

		// check the left column
		for( int radius = 1; radius < 6; radius++ ) {
			// fill with zeros so it can be tested using checkBorderZero
			GImageMiscOps.fill(found,0);

			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class,
					"equalizeLocalNaive", input, radius, histogramLength, expected, workArrays);
			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class,
					"equalizeLocalCol", input, radius, histogramLength, 0, found, workArrays);

			GrayI subExpected = (GrayI)expected.subimage(0,radius,radius,height-radius-1, null);
			GrayI subFound = (GrayI)found.subimage(0,radius,radius,height-radius-1, null);

			// check solution
			BoofTesting.assertEquals(subExpected,subFound,1e-10);
			checkZeroOutsideColumns(found, 0, radius, radius);
		}

		// check the right column
		for( int radius = 1; radius < 6; radius++ ) {
			// fill with zeros so it can be tested using checkBorderZero
			GImageMiscOps.fill(found,0);

			int start = input.width-radius;

			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class,
					"equalizeLocalNaive", input, radius, histogramLength, expected, workArrays);
			BoofTesting.callStaticMethod(ImplEnhanceHistogram.class,
					"equalizeLocalCol", input, radius, histogramLength, start, found, workArrays);

			GrayI subExpected = (GrayI)expected.subimage(start,radius,width,height-radius-1, null);
			GrayI subFound = (GrayI)found.subimage(start,radius,width,height-radius-1, null);

			// check solution
			BoofTesting.assertEquals(subExpected,subFound,1e-10);
			checkZeroOutsideColumns(found, start, width, radius);
		}
	}

	private void checkZeroOutsideColumns(GrayI image , int x0 , int x1, int radius) {
		for( int y = 0; y < height; y++ ) {
			if( y < radius || y >= height-radius) {
				continue;
			}

			for( int x = 0; x < width; x ++ ) {
				if( x >= x0 && x < x1)
					continue;
				assertEquals(0,image.get(x,y),x+" "+y);
			}
		}
	}

	/// Images with 16-bits or more need pixel values which don't fit in 8-bits to catch incorrect bit masks
	private static int selectHistogramLength( GrayI image ) {
		return image.getImageType().getDataType().getNumBits() >= 16 ? 1000 : 10;
	}
}
