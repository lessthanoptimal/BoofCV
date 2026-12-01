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

import boofcv.alg.InputSanityCheck;
import boofcv.alg.filter.convolve.border.ConvolveJustBorder_General_SB;
import boofcv.alg.filter.derivative.impl.GradientFamilyAB;
import boofcv.alg.filter.derivative.impl.GradientFamilyAB_MT;
import boofcv.concurrency.BoofConcurrency;
import boofcv.struct.border.ImageBorder;
import boofcv.struct.border.ImageBorder_F32;
import boofcv.struct.border.ImageBorder_S32;
import boofcv.struct.convolve.Kernel1D_S32;
import boofcv.struct.convolve.Kernel2D;
import boofcv.struct.convolve.Kernel2D_F32;
import boofcv.struct.convolve.Kernel2D_S32;
import boofcv.struct.image.GrayF32;
import boofcv.struct.image.GrayS16;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.ImageGray;
import org.jetbrains.annotations.Nullable;

/// Scharr image derivative operator. Contains 2D kernels and specialized efficient functions for computing image
/// gradient.
///
/// For integer images, divide the result by [#divisor] for proper scaling. Floating
/// point kernels already include this scaling; without it, output magnitudes are
/// inflated by that factor.
///
/// `[-1; 0; 1]` ∗∗ `[3 10 3]` =
///
/// (1/32) ·
///
/// |  -3 |  -10 |  -3 |
/// |-----|------|-----|
/// |   0 |    0 |   0 |
/// |   3 |   10 |   3 |
///
/// where `∗∗` denotes 2D convolution and `·` denotes element-wise scalar multiplication.
///
/// This is by far the most widely used kernel, but apparently the original paper described
/// more accurate kernels and kernels up to 5×5. Unfortunately, the thesis is in German \[1\]
/// and other related papers require you to work through the math, so this implementation is
/// sticking with the standard kernel only.
///
/// Scharr is supposed to be more accurate than Sobel when dealing with optical flow.
///
/// \[1\] Scharr, Hanno, 2000, Dissertation (in German), *Optimal Operators in Digital Image Processing*.
public class GradientScharr {
	/// Integer divisor to ensure brightness does not change
	public static final int divisor = 32;
	public static Kernel1D_S32 kernelSmooth = new Kernel1D_S32(3, new int[]{3, 10, 3});
	public static Kernel1D_S32 kernelDiff = new Kernel1D_S32(3, new int[]{-1, 0, 1});
	public static Kernel2D_S32 kernelX_I32 = new Kernel2D_S32(3, new int[]{-3, 0, 3, -10, 0, 10, -3, 0, 3});
	public static Kernel2D_S32 kernelY_I32 = new Kernel2D_S32(3, new int[]{-3, -10, -3, 0, 0, 0, 3, 10, 3});
	public static Kernel2D_F32 kernelX_F32 = new Kernel2D_F32(
			3, new float[]{-0.093750f, 0, 0.093750f, -0.31250f, 0, 0.31250f, -0.093750f, 0, 0.093750f});
	public static Kernel2D_F32 kernelY_F32 = new Kernel2D_F32(
			3, new float[]{-0.093750f, -0.31250f, -0.093750f, 0, 0, 0, 0.093750f, 0.31250f, 0.093750f});

	/// Returns the kernel for computing the derivative along the x-axis.
	public static Kernel2D getKernelX( boolean isInteger ) {
		if (isInteger)
			return kernelX_I32;
		else
			return kernelX_F32;
	}

	public static <I extends ImageGray<I>, D extends ImageGray<D>> void process( I input, D derivX, D derivY,
																				 @Nullable ImageBorder border ) {
		switch (input.getImageType().getDataType()) {
			case U8 -> process((GrayU8)input, (GrayS16)derivX, (GrayS16)derivY, (ImageBorder_S32)border);
			case S16 -> process((GrayS16)input, (GrayS16)derivX, (GrayS16)derivY, (ImageBorder_S32)border);
			case F32 -> process((GrayF32)input, (GrayF32)derivX, (GrayF32)derivY, (ImageBorder_F32)border);
			default -> throw new IllegalArgumentException("Unknown input image type");
		}
	}

	/// Computes the derivative in the X and Y direction using an integer Sobel edge detector.
	///
	/// @param orig Input image. Not modified.
	/// @param derivX Storage for image derivative along the x-axis. Modified.
	/// @param derivY Storage for image derivative along the y-axis. Modified.
	/// @param border Specifies how the image border is handled. If null the border is not processed.
	public static void process( GrayU8 orig, GrayS16 derivX, GrayS16 derivY, @Nullable ImageBorder_S32<GrayU8> border ) {
		InputSanityCheck.reshapeOneIn(orig, derivX, derivY);

		if (BOverrideGradient.invokeNative(DerivativeType.SCHARR, orig, derivX, derivY, border))
			return;

		if (BoofConcurrency.USE_CONCURRENT) {
			GradientFamilyAB_MT.process(orig, 3, 10, derivX, derivY);
		} else {
			GradientFamilyAB.process(orig, 3, 10, derivX, derivY);
		}

		if (border != null) {
			border.setImage(orig);
			ConvolveJustBorder_General_SB.convolve(kernelX_I32, border, derivX);
			ConvolveJustBorder_General_SB.convolve(kernelY_I32, border, derivY);
		}
	}

	/// Computes the derivative in the X and Y direction using an integer Sobel edge detector.
	///
	/// @param orig Input image. Not modified.
	/// @param derivX Storage for image derivative along the x-axis. Modified.
	/// @param derivY Storage for image derivative along the y-axis. Modified.
	/// @param border Specifies how the image border is handled. If null the border is not processed.
	public static void process( GrayS16 orig, GrayS16 derivX, GrayS16 derivY, @Nullable ImageBorder_S32<GrayS16> border ) {
		InputSanityCheck.reshapeOneIn(orig, derivX, derivY);

		if (BOverrideGradient.invokeNative(DerivativeType.SCHARR, orig, derivX, derivY, border))
			return;

		if (BoofConcurrency.USE_CONCURRENT) {
			GradientFamilyAB_MT.process(orig, 3, 10, derivX, derivY);
		} else {
			GradientFamilyAB.process(orig, 3, 10, derivX, derivY);
		}

		if (border != null) {
			border.setImage(orig);
			ConvolveJustBorder_General_SB.convolve(kernelX_I32, border, derivX);
			ConvolveJustBorder_General_SB.convolve(kernelY_I32, border, derivY);
		}
	}

	/// Computes the derivative in the X and Y direction using an integer Sobel edge detector.
	///
	/// @param orig Input image. Not modified.
	/// @param derivX Storage for image derivative along the x-axis. Modified.
	/// @param derivY Storage for image derivative along the y-axis. Modified.
	/// @param border Specifies how the image border is handled. If null the border is not processed.
	public static void process( GrayF32 orig, GrayF32 derivX, GrayF32 derivY, @Nullable ImageBorder_F32 border ) {
		InputSanityCheck.reshapeOneIn(orig, derivX, derivY);

		if (BOverrideGradient.invokeNative(DerivativeType.SCHARR, orig, derivX, derivY, border))
			return;

//		GradientSobel_Outer.process_F32(orig, derivX, derivY);
		if (BoofConcurrency.USE_CONCURRENT) {
			GradientFamilyAB_MT.process(orig, 0.093750f, 0.31250f, derivX, derivY);
		} else {
			GradientFamilyAB.process(orig, 0.093750f, 0.31250f, derivX, derivY);
		}

		if (border != null) {
			border.setImage(orig);
			ConvolveJustBorder_General_SB.convolve(kernelX_F32, border, derivX);
			ConvolveJustBorder_General_SB.convolve(kernelY_F32, border, derivY);
		}
	}
}
