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

import boofcv.generate.AutoTypeImage;
import boofcv.generate.ImageFamily;
import boofcv.generate.CodeGeneratorBase;

import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.List;

/// Generates functions inside ImageStatistics.
public class GenerateImageStatistics extends CodeGeneratorBase {

	private AutoTypeImage input;

	@Override
	public void generateCode() throws FileNotFoundException {
		printPreamble();
		printAll();
		out.println("}");
	}

	private void printPreamble() throws FileNotFoundException {
		out.print("import boofcv.struct.image.*;\n" +
				"import javax.annotation.Generated;\n" +
				"import boofcv.alg.InputSanityCheck;\n" +
				"import java.util.Arrays;\n" +
				"import boofcv.alg.misc.impl.ImplImageStatistics;\n" +
				"import boofcv.alg.misc.impl.ImplImageStatistics_MT;\n" +
				"import boofcv.concurrency.BoofConcurrency;\n" +
				"\n" +
				"/**\n" +
				" * Computes statistical properties of pixels inside an image.\n" +
				generateDocString() +
				"public class " + className + " {\n\n");
	}

	public void printAll() {
		AutoTypeImage[] types = AutoTypeImage.getSpecificTypes();

		ImageFamily[] families = new ImageFamily[]{ImageFamily.GRAY, ImageFamily.INTERLEAVED};

		List<CodeGenerator> functions = new ArrayList<>();
		functions.add(new GenerateMin());
		functions.add(new GenerateMax());
		functions.add(new GenerateMinAbs());
		functions.add(new GenerateMaxAbs());
		functions.add(new GenerateMeanDiffSq());
		functions.add(new GenerateMeanDiffAbs());

		for (AutoTypeImage t : types) {
			input = t;

			for (CodeGenerator generator : functions) {
				for (ImageFamily f : families) {
					generator.printHighLevel(f);
				}
			}
			for (ImageFamily f : families) {
				printSum(f);
				printSumAbs(f);
				printMean(f);
			}

			printVariance();
			printHistogram();
			printHistogramScaled();
		}
	}

	public void printHistogram() {
		String sumType = input.getSumType();

		out.print("\t/// Computes the histogram of intensity values for the image.\n" +
				"\t///\n" +
				"\t/// @param input (input) Image.\n" +
				"\t/// @param minValue (input) Minimum possible intensity value\n" +
				"\t/// @param histogram (output) Storage for histogram. Must have an element for every value from minValue to the\n" +
				"\t/// largest pixel value.\n" +
				"\tpublic static void histogram( " + input.getSingleBandName() + " input, " + sumType + " minValue, int[] histogram ) {\n" +
				"\t\tint N = input.width*input.height;\n" +
				"\t\tif (BoofConcurrency.USE_CONCURRENT && N >= BoofConcurrency.SMALL_IMAGE) {\n" +
				"\t\t\tImplImageStatistics_MT.histogram(input, minValue, histogram);\n" +
				"\t\t} else {\n" +
				"\t\t\tImplImageStatistics.histogram(input, minValue, histogram);\n" +
				"\t\t}\n" +
				"\t}\n\n");
	}

	public void printHistogramScaled() {
		String sumType = input.getSumType();

		out.print("\t/// Computes the histogram of intensity values for the image while scaling the range to match the histogram.\n" +
				"\t///\n" +
				"\t/// @param input (input) Image.\n" +
				"\t/// @param minValue (input) Minimum possible intensity value\n" +
				"\t/// @param maxValue (input) Maximum possible intensity value, inclusive\n" +
				"\t/// @param histogram (output) Storage for histogram. Its length is the number of bins.\n" +
				"\tpublic static void histogramScaled( " + input.getSingleBandName() + " input, " + sumType + " minValue, " + sumType + " maxValue, int[] histogram ) {\n" +
				"\t\tint N = input.width*input.height;\n" +
				"\t\tif (BoofConcurrency.USE_CONCURRENT && N >= BoofConcurrency.SMALL_IMAGE) {\n" +
				"\t\t\tImplImageStatistics_MT.histogramScaled(input, minValue, maxValue, histogram);\n" +
				"\t\t} else {\n" +
				"\t\t\tImplImageStatistics.histogramScaled(input, minValue, maxValue, histogram);\n" +
				"\t\t}\n" +
				"\t}\n\n");
	}

	private String totalType() {
		return input.isInteger() ? "long" : input.getSumType();
	}

	public void printSum( ImageFamily family ) {
		out.print("\t/**\n" +
				"\t * <p>\n" +
				"\t * Returns the sum of all the pixels in the image.\n" +
				"\t * </p>\n" +
				"\t *\n" +
				"\t * @param img Input image. Not modified.\n" +
				"\t */\n" +
				"\tpublic static " + totalType() + " sum( " + input.getImageName(family) + " input ) {\n" +
				"\n" +
				"\t\tint N = input.width*input.height;\n" +
				"\t\tif (BoofConcurrency.USE_CONCURRENT && N >= BoofConcurrency.SMALL_IMAGE) {\n" +
				"\t\t\treturn ImplImageStatistics_MT.sum(input);\n" +
				"\t\t} else {\n" +
				"\t\t\treturn ImplImageStatistics.sum(input);\n" +
				"\t\t}\n" +
				"\t}\n\n");
	}

	public void printSumAbs( ImageFamily family ) {

		out.print("\t/**\n" +
				"\t * <p>\n" +
				"\t * Returns the sum of all the pixels in the image.\n" +
				"\t * </p>\n" +
				"\t *\n" +
				"\t * @param img Input image. Not modified.\n" +
				"\t */\n" +
				"\tpublic static " + totalType() + " sumAbs( " + input.getImageName(family) + " input ) {\n");
		if (input.isSigned()) {
			out.print("\n\t\tint N = input.width*input.height;\n" +
					"\t\tif (BoofConcurrency.USE_CONCURRENT && N >= BoofConcurrency.SMALL_IMAGE) {\n" +
					"\t\t\treturn ImplImageStatistics_MT.sumAbs(input);\n" +
					"\t\t} else {\n" +
					"\t\t\treturn ImplImageStatistics.sumAbs(input);\n" +
					"\t\t}\n");
		} else {
			out.print("\t\treturn sum(input);\n");
		}
		out.print("\t}\n\n");
	}

	public void printMean( ImageFamily family ) {
		String columns = family == ImageFamily.INTERLEAVED ? "*img.numBands" : "";
		String sumType = input.isInteger() ? "double" : input.getSumType();

		out.print("\t/**\n" +
				"\t * Returns the mean pixel intensity value.\n" +
				"\t *\n" +
				"\t * @param img Input image. Not modified.\n" +
				"\t * @return Mean pixel intensity value\n" +
				"\t */\n" +
				"\tpublic static " + sumType + " mean( " + input.getImageName(family) + " img ) {\n" +
				"\t\treturn sum(img)/(" + sumType + ")(img.width*img.height" + columns + ");\n" +
				"\t}\n\n");
	}

	public void printVariance() {

		String sumType = input.isInteger() ? "double" : input.getSumType();

		out.print("\t/**\n" +
				"\t * Computes the variance of pixel intensity values inside the image.\n" +
				"\t *\n" +
				"\t * @param img Input image. Not modified.\n" +
				"\t * @param mean Mean pixel intensity value.\n" +
				"\t * @return Pixel variance\n" +
				"\t */\n" +
				"\tpublic static " + sumType + " variance( " + input.getSingleBandName() + " img, " + sumType + " mean ) {\n" +
				"\n" +
				"\t\tint N = img.width*img.height;\n" +
				"\t\tif (BoofConcurrency.USE_CONCURRENT && N >= BoofConcurrency.SMALL_IMAGE) {\n" +
				"\t\t\treturn ImplImageStatistics_MT.variance(img, mean);\n" +
				"\t\t} else {\n" +
				"\t\t\treturn ImplImageStatistics.variance(img, mean);\n" +
				"\t\t}\n" +
				"\t}\n\n");
	}

	private class GenerateMin extends InitValue {
		public GenerateMin() {
			super("min", "v < output",
					"\t/**\n" +
							"\t * Returns the minimum element value.\n" +
							"\t *\n" +
							"\t * @param input Input image. Not modified.\n" +
							"\t * @return Minimum pixel value.\n" +
							"\t */"
			);
		}

		@Override public String getValueMassage() {return "array[index] " + input.getBitWise();}
	}

	private class GenerateMax extends InitValue {
		public GenerateMax() {
			super("max", "v > output",
					"\t/**\n" +
							"\t * Returns the maximum element value.\n" +
							"\t *\n" +
							"\t * @param input Input image. Not modified.\n" +
							"\t * @return Maximum pixel value.\n" +
							"\t */"
			);
		}

		@Override public String getValueMassage() {return "array[index] " + input.getBitWise();}
	}

	private class GenerateMinAbs extends InitValue {
		public GenerateMinAbs() {
			super("minAbs", "v < output",
					"\t/**\n" +
							"\t * Returns the minimum element value.\n" +
							"\t *\n" +
							"\t * @param input Input image. Not modified.\n" +
							"\t * @return Minimum pixel value.\n" +
							"\t */"
			);
		}

		@Override public String getValueMassage() {
			if (input.isSigned())
				return "Math.abs(array[index])";
			else
				return "array[index] " + input.getBitWise();
		}
	}

	private class GenerateMaxAbs extends InitValue {
		public GenerateMaxAbs() {
			super("maxAbs", "v > output",
					"\t/**\n" +
							"\t * Returns the maximum element value.\n" +
							"\t *\n" +
							"\t * @param input Input image. Not modified.\n" +
							"\t * @return Maximum pixel value.\n" +
							"\t */"
			);
		}

		@Override public String getValueMassage() {
			if (input.isSigned())
				return "Math.abs(array[index])";
			else
				return "array[index] " + input.getBitWise();
		}
	}

	private class GenerateMeanDiffSq extends GenerateDifference {
		public GenerateMeanDiffSq() {
			super("meanDiffSq", "difference*difference",
					"\t/**\n" +
							"\t * <p>Computes the mean squared error (MSE) between the two images.</p>\n" +
							"\t *\n" +
							"\t * @param imgA first image. Not modified.\n" +
							"\t * @param imgB second image. Not modified.\n" +
							"\t * @return error between the two images.\n" +
							"\t */");
		}
	}

	private class GenerateMeanDiffAbs extends GenerateDifference {
		public GenerateMeanDiffAbs() {
			super("meanDiffAbs", "Math.abs(difference)",
					"\t/**\n" +
							"\t * <p>Computes the mean of absolute value error between the two images.</p>\n" +
							"\t *\n" +
							"\t * @param imgA first image. Not modified.\n" +
							"\t * @param imgB second image. Not modified.\n" +
							"\t * @return error between the two images.\n" +
							"\t */");
		}
	}

	private abstract class InitValue implements CodeGenerator {

		String name;
		String conditional;
		String javaDoc;

		protected InitValue( String name, String conditional, String javaDoc ) {
			this.name = name;
			this.conditional = conditional;
			this.javaDoc = javaDoc;
		}

		@Override public void printHighLevel( ImageFamily family ) {

			String sumType = input.getSumType();
			String columns = family == ImageFamily.INTERLEAVED ? "input.width*input.numBands" : "input.width";
			String nameUn = this.name + (input.isSigned() ? "" : "U");

			out.println(javaDoc);
			out.print(
					"\tpublic static " + sumType + " " + name + "( " + input.getImageName(family) + " input ) {\n" +
							"\t\tint N = input.width*input.height;\n" +
							"\t\tif (BoofConcurrency.USE_CONCURRENT && N >= BoofConcurrency.SMALL_IMAGE) {\n" +
							"\t\t\treturn ImplImageStatistics_MT." + nameUn + "(input.data, input.startIndex, input.height, " + columns + ", input.stride);\n" +
							"\t\t} else {\n" +
							"\t\t\treturn ImplImageStatistics." + nameUn + "(input.data, input.startIndex, input.height, " + columns + ", input.stride);\n" +
							"\t\t}\n" +
							"\t}\n\n");
		}

		public abstract String getValueMassage();
	}

	private class GenerateDifference implements CodeGenerator {
		String name;
		String operation;
		String javaDoc;

		public GenerateDifference( String name, String operation, String javaDoc ) {
			this.name = name;
			this.operation = operation;
			this.javaDoc = javaDoc;
		}

		@Override public void printHighLevel( ImageFamily family ) {

			String columns = family == ImageFamily.INTERLEAVED ? "imgA.width*imgA.numBands" : "imgA.width";
			String nameUn = this.name + (input.isSigned() ? "" : "U");
			String imageName = input.getImageName(family);

			out.println(javaDoc);
			out.print("\tpublic static double " + name + "( " + imageName + " imgA, " + imageName + " imgB ) {\n" +
					"\t\tInputSanityCheck.checkSameShape(imgA, imgB);\n" +
					"\t\tint N = imgA.width*imgA.height;\n" +
					"\t\tif (BoofConcurrency.USE_CONCURRENT && N >= BoofConcurrency.SMALL_IMAGE) {\n" +
					"\t\t\treturn ImplImageStatistics_MT." + nameUn + "(imgA.data, imgA.startIndex, imgA.stride, imgB.data, imgB.startIndex, imgB.stride, imgA.height, " + columns + ");\n" +
					"\t\t} else {\n" +
					"\t\t\treturn ImplImageStatistics." + nameUn + "(imgA.data, imgA.startIndex, imgA.stride, imgB.data, imgB.startIndex, imgB.stride, imgA.height, " + columns + ");\n" +
					"\t\t}\n" +
					"\t}\n\n");
		}
	}

	private interface CodeGenerator {
		void printHighLevel( ImageFamily family );
	}

	public static void main( String[] args ) throws FileNotFoundException {
		var gen = new GenerateImageStatistics();
		gen.setModuleName("boofcv-ip");
		gen.parseArguments(args);
		gen.generate();
	}
}
