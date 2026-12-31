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

package boofcv.alg.feature.detect.line;

import boofcv.struct.feature.MatrixOfList;
import boofcv.testing.BoofStandardJUnit;
import georegression.struct.line.LineSegment2D_F32;
import georegression.struct.point.Point2D_F32;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;


public class TestConnectLinesGrid extends BoofStandardJUnit {

	/**
	 * Very basic check which sees if lines are being connected in the same region
	 */
	@Test void connectInSameRegion() {
		MatrixOfList<LineSegment2D_F32> grid = new MatrixOfList<>(1, 1);

		grid.get(0,0).add(new LineSegment2D_F32(0,0,2,3));
		grid.get(0,0).add(new LineSegment2D_F32(2,3,4,6));

		ConnectLinesGrid app = new ConnectLinesGrid(0.1,1,1);
		app.process(grid);

		List<LineSegment2D_F32> list = grid.createSingleList();

		assertEquals(1,list.size());
		LineSegment2D_F32 l = list.get(0);
		assertEquals(0,l.a.x,1e-8);
		assertEquals(0,l.a.y,1e-8);
		assertEquals(4,l.b.x,1e-8);
		assertEquals(6,l.b.y,1e-8);
	}

	/**
	 * Orientation of two lines should be compared using the half circle angle.
	 *
	 * The test is designed to test that both angles are computed using atan() and compared
	 * between 0 and 180 degrees
	 */
	@Test void checkHalfCircleAngle() {
		MatrixOfList<LineSegment2D_F32> grid = new MatrixOfList<>(1, 1);

		grid.get(0,0).add(new LineSegment2D_F32(0,0,0,2));
		grid.get(0,0).add(new LineSegment2D_F32(0,0,0.001f,-2));

		ConnectLinesGrid app = new ConnectLinesGrid(0.1,1,1);
		app.process(grid);

		List<LineSegment2D_F32> list = grid.createSingleList();
		assertEquals(1, list.size());
	}

	/**
	 * Very basic check to see if lines are connected between regions.
	 */
	@Test void connectToNeighborRegion() {
		// check all the neighbors around 1,1 and see if they get connected
		checkConnectNeighbor(0,0);
		checkConnectNeighbor(1,0);
		checkConnectNeighbor(2,0);
		checkConnectNeighbor(2,1);
		checkConnectNeighbor(2,2);
		checkConnectNeighbor(1,2);
		checkConnectNeighbor(0,2);
		checkConnectNeighbor(0,1);
	}

	/**
	 * Makes sure the angle tolerance parameter is correctly set and processed
	 */
	@Test void checkAngleTolerance() {
		MatrixOfList<LineSegment2D_F32> grid = new MatrixOfList<>(1, 1);

		grid.get(0,0).add(new LineSegment2D_F32(0,0,2,0));
		grid.get(0,0).add(new LineSegment2D_F32(2,0,4,4));

		// have the tolerance be too tight
		ConnectLinesGrid app = new ConnectLinesGrid(0.1,1,1);
		app.process(grid);
		assertEquals(2,grid.createSingleList().size());

		// now make the tolerance broader
		app = new ConnectLinesGrid(Math.PI,1,1);
		app.process(grid);
		assertEquals(1,grid.createSingleList().size());

	}

	/**
	 * Makes sure the tangent distance tolerance parameter is correctly set and processed
	 */
	@Test void checkTangentTolerance() {
		MatrixOfList<LineSegment2D_F32> grid = new MatrixOfList<>(1, 1);

		grid.get(0,0).add(new LineSegment2D_F32(0,0,2,0));
		grid.get(0,0).add(new LineSegment2D_F32(2,1,4,1));

		// have the tolerance be too tight
		ConnectLinesGrid app = new ConnectLinesGrid(2,0.1,2);
		app.process(grid);
		assertEquals(2,grid.createSingleList().size());

		// now make the tolerance broader
		app = new ConnectLinesGrid(2,1.1,2);
		app.process(grid);
		assertEquals(1,grid.createSingleList().size());
	}

	/**
	 * Makes sure the parallel distance tolerance parameter is correctly set and processed
	 */
	@Test void checkParallelTolerance() {
		MatrixOfList<LineSegment2D_F32> grid = new MatrixOfList<>(1, 1);

		grid.get(0,0).add(new LineSegment2D_F32(0,0,2,0));
		grid.get(0,0).add(new LineSegment2D_F32(3,0,5,0));

		// have the tolerance be too tight
		ConnectLinesGrid app = new ConnectLinesGrid(2,2,0.1);
		app.process(grid);
		assertEquals(2,grid.createSingleList().size());

		// now make the tolerance broader
		app = new ConnectLinesGrid(2,2,1.1);
		app.process(grid);
		assertEquals(1,grid.createSingleList().size());
	}

	/// A line which can't be connected shouldn't change how the other lines are connected
	@Test void ignoreUnrelatedLine() {
		var a = new LineSegment2D_F32(10, 0, 20, 0);
		var unrelated = new LineSegment2D_F32(30, 50, 40, 50);
		var b = new LineSegment2D_F32(9, 0, 0, 0);

		assertEquals(2, countConnected(new ConnectLinesGrid(0.03, 1, 8), a, unrelated, b));
	}

	/// The tolerances are relative to the line's direction and not the image's axes
	@Test void toleranceAtDifferentAngles() {
		for (int degrees = 0; degrees < 180; degrees += 15) {
			float c = (float)Math.cos(Math.toRadians(degrees));
			float s = (float)Math.sin(Math.toRadians(degrees));

			// Second line is 3 pixels past the end of the first
			assertEquals(1, countConnected(new ConnectLinesGrid(0.03, 1, 8),
					new LineSegment2D_F32(0, 0, 20*c, 20*s),
					new LineSegment2D_F32(23*c, 23*s, 43*c, 43*s)));

			// Second line starts at the end of the first, but is 3 pixels to the side
			assertEquals(2, countConnected(new ConnectLinesGrid(0.2, 1, 8),
					new LineSegment2D_F32(0, 0, 20*c, 20*s),
					new LineSegment2D_F32(20*c - 3*s, 20*s + 3*c, 40*c - 3*s, 40*s + 3*c)));
		}
	}

	/// Returns the number of lines after connecting lines that are all in the same region
	private int countConnected( ConnectLinesGrid alg, LineSegment2D_F32... lines ) {
		var grid = new MatrixOfList<LineSegment2D_F32>(1, 1);
		grid.get(0, 0).addAll(Arrays.asList(lines));
		alg.process(grid);
		return grid.createSingleList().size();
	}

	private void checkConnectNeighbor( int x , int y ) {
		MatrixOfList<LineSegment2D_F32> grid = new MatrixOfList<>(3, 3);

		grid.get(1,1).add(new LineSegment2D_F32(0,0,2,3));
		grid.get(x,y).add(new LineSegment2D_F32(2,3,4,6));

		ConnectLinesGrid app = new ConnectLinesGrid(0.1,1,1);
		app.process(grid);

		List<LineSegment2D_F32> list = grid.createSingleList();

		assertEquals(1,list.size());
		LineSegment2D_F32 l = list.get(0);
		if( l.a.x == 4 ) {
			Point2D_F32 temp = l.a;
			l.a = l.b;
			l.b = temp;
		}
		assertEquals(0,l.a.x,1e-8);
		assertEquals(0,l.a.y,1e-8);
		assertEquals(4,l.b.x,1e-8);
		assertEquals(6,l.b.y,1e-8);
	}
}
