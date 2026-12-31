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

package boofcv.alg.feature.detect.intensity.impl;

import boofcv.BoofDefaults;
import boofcv.struct.image.GrayF32;
import pabeles.concurrency.GrowArray;

import javax.annotation.Generated;
import java.util.Arrays;

//CONCURRENT_INLINE import boofcv.concurrency.BoofConcurrency;

/**
 * <p>
 * Implementation of {@link ImplSsdCornerBase} for {@link GrayF32}.
 * </p>
 * 
 *
 * <p>DO NOT MODIFY. Automatically generated code created by GenerateImplSsdCorner</p>
 *
 * @author Peter Abeles
 */
@Generated("boofcv.alg.feature.detect.intensity.impl.GenerateImplSsdCorner")
public class ImplSsdCorner_F32 extends ImplSsdCornerBox<GrayF32,GrayF32> {

	private GrowArray<WorkSpace> workspaces = new GrowArray<>(() -> new WorkSpace(0));
	private CornerIntensity_F32 intensity;

	public ImplSsdCorner_F32(int windowRadius, CornerIntensity_F32 intensity) {
		super(windowRadius, GrayF32.class, GrayF32.class);
		this.intensity = intensity;
	}

	@Override
	protected void setImageShape(int imageWidth, int imageHeight) {
		super.setImageShape(imageWidth,imageHeight);
		workspaces = new GrowArray<>(() -> new WorkSpace(imageWidth));
	}

	/**
	 * Compute the derivative sum along the x-axis while taking advantage of duplicate
	 * calculations for each window.
	 */
	@Override
	protected void horizontal() {
		float[] dataX = derivX.data;
		float[] dataY = derivY.data;

		float[] hXX = horizXX.data;
		float[] hXY = horizXY.data;
		float[] hYY = horizYY.data;

		final int imgHeight = derivX.getHeight();
		final int imgWidth = derivX.getWidth();

		int windowWidth = radius*2 + 1;

		int radp1 = radius + 1;

		//CONCURRENT_BELOW BoofConcurrency.loopFor(0,imgHeight,row->{
		for (int row = 0; row < imgHeight; row++) {

			int pix = row*imgWidth;
			int end = pix + windowWidth;

			float totalXX = 0;
			float totalXY = 0;
			float totalYY = 0;

			int indexX = derivX.startIndex + row*derivX.stride;
			int indexY = derivY.startIndex + row*derivY.stride;

			for (; pix < end; pix++) {
				float dx = dataX[indexX++];
				float dy = dataY[indexY++];

				totalXX += dx*dx;
				totalXY += dx*dy;
				totalYY += dy*dy;
			}

			hXX[pix - radp1] = totalXX;
			hXY[pix - radp1] = totalXY;
			hYY[pix - radp1] = totalYY;

			end = row*imgWidth + imgWidth;
			for (; pix < end; pix++, indexX++, indexY++) {

				float dx = dataX[indexX - windowWidth];
				float dy = dataY[indexY - windowWidth];

				// saving these multiplications in an array to avoid recalculating them made
				// the algorithm about 50% slower
				totalXX -= dx*dx;
				totalXY -= dx*dy;
				totalYY -= dy*dy;

				dx = dataX[indexX];
				dy = dataY[indexY];

				totalXX += dx*dx;
				totalXY += dx*dy;
				totalYY += dy*dy;

				hXX[pix - radius] = totalXX;
				hXY[pix - radius] = totalXY;
				hYY[pix - radius] = totalYY;
			}
		}
		//CONCURRENT_ABOVE });
	}

	@Override
	protected void vertical( GrayF32 intensity ) {
		final int end = horizXX.getHeight() - radius;

		WorkSpace work = workspaces.grow(); //CONCURRENT_REMOVE_LINE
		// Running sums start over at the same rows for any number of threads
		final int restart = BoofDefaults.VERTICAL_RESTART;
		//CONCURRENT_BELOW BoofConcurrency.loopFor(radius, end, restart, workspaces, ( work, y0 ) -> {
		for (int y0 = radius; y0 < end; y0 += restart) {
			vertical(work, intensity, y0, Math.min(end, y0 + restart));
		}
		//CONCURRENT_ABOVE });
	}

	/**
	 * Compute the derivative sum along the y-axis while taking advantage of duplicate
	 * calculations for each window and avoiding cache misses. Then compute the eigen values.
	 * Only output rows y0 to y1 are computed.
	 */
	private void vertical( WorkSpace work, GrayF32 intensity, int y0, int y1 ) {
		final float[] hXX = horizXX.data;
		final float[] hXY = horizXY.data;
		final float[] hYY = horizYY.data;
		final float[] inten = intensity.data;

		final int imgWidth = horizXX.getWidth();
		final int startX = radius;
		final int endX = imgWidth - radius;
		final int backStep = (radius*2 + 1)*imgWidth;

		final float[] tempXX = work.xx;
		final float[] tempXY = work.yy;
		final float[] tempYY = work.zz;
		Arrays.fill(tempXX, 0);
		Arrays.fill(tempXY, 0);
		Arrays.fill(tempYY, 0);
		for (int y = y0 - radius; y <= y0 + radius; y++) {
			int srcIndex = y*imgWidth + startX;
			for (int x = startX; x < endX; x++, srcIndex++) {
				tempXX[x] += hXX[srcIndex];
				tempXY[x] += hXY[srcIndex];
				tempYY[x] += hYY[srcIndex];
			}
		}

		// defines the A matrix, from which the eigenvalues are computed
		for (int x = startX; x < endX; x++) {
			inten[y0*imgWidth + x] = this.intensity.compute(tempXX[x], tempXY[x], tempYY[x]);
		}

		// change the order it is processed in to reduce cache misses
		for (int y = y0 + 1; y < y1; y++) {
			int srcIndex = (y + radius)*imgWidth + startX;
			int destIndex = y*imgWidth + startX;

			for (int x = startX; x < endX; x++, srcIndex++, destIndex++) {
				float totalXX = tempXX[x] - hXX[srcIndex - backStep];
				tempXX[x] = totalXX += hXX[srcIndex];
				float totalXY = tempXY[x] - hXY[srcIndex - backStep];
				tempXY[x] = totalXY += hXY[srcIndex];
				float totalYY = tempYY[x] - hYY[srcIndex - backStep];
				tempYY[x] = totalYY += hYY[srcIndex];

				inten[destIndex] = this.intensity.compute(totalXX, totalXY, totalYY);
			}
		}
	}

	@Override public float thresholdScaleByDerivative( int divisor ) {
		return 1.0f;
	}

	private static class WorkSpace {
		public final float[] xx;
		public final float[] yy;
		public final float[] zz;

		public WorkSpace( int size ) {
			xx = new float[size];
			yy = new float[size];
			zz = new float[size];
		}
	}
}
