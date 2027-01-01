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

package boofcv.gui;

import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.io.PrintStream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TestApplicationLauncherApp {
	/// Text with characters that are more than one byte long
	@Test void textOutputStream() throws Exception {
		var area = new JTextArea();
		var out = new PrintStream(new ApplicationLauncherApp.TextOutputStream(area), false, UTF_8);
		out.print("Café 日本\n");
		out.print("done");
		out.write('!');
		out.flush();

		// wait for the text to be added
		SwingUtilities.invokeAndWait(() -> {});
		assertEquals("Café 日本\ndone!", area.getText());
	}
}
