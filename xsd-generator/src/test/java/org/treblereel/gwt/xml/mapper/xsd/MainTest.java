/*
 * Copyright © 2026 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.treblereel.gwt.xml.mapper.xsd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.treblereel.gwt.xml.mapper.xsd.TestResources.path;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {

  private static String[] capture(String... args) {
    PrintStream original = System.err;
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    System.setErr(new PrintStream(err, true, StandardCharsets.UTF_8));
    try {
      int code = Main.run(args);
      return new String[] {String.valueOf(code), err.toString(StandardCharsets.UTF_8)};
    } finally {
      System.setErr(original);
    }
  }

  @Test
  void noArgs() {
    String[] result = capture();
    assertEquals("1", result[0]);
    assertTrue(result[1].contains("Usage"), result[1]);
  }

  @Test
  void missingSchema(@TempDir Path out) {
    String[] result = capture("--schema", "nope.xsd", "--out", out.toString());
    assertEquals("1", result[0]);
    assertTrue(result[1].contains("nope.xsd"), result[1]);
  }

  @Test
  void unknownOption(@TempDir Path out) {
    assertEquals("1", capture("--frobnicate", "--out", out.toString())[0]);
  }

  @Test
  void validRun(@TempDir Path out) throws Exception {
    String[] result =
        capture(
            "--schema",
            path("xsd/it/po.xsd").toString(),
            "--package",
            "urn:po=com.po",
            "--simple-types",
            "typed",
            "--keep-unknown",
            "--out",
            out.toString());
    assertEquals("0", result[0], result[1]);
    assertTrue(Files.exists(out.resolve("com/po/PurchaseOrderType.java")));
    assertTrue(Files.exists(out.resolve("com/po/package-info.java")));
    assertTrue(
        new String(Files.readAllBytes(out.resolve("com/po/PurchaseOrderType.java")))
            .contains("@XmlAnyAttribute"));
  }
}
