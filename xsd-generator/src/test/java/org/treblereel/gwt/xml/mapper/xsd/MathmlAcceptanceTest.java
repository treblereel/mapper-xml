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

import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The MathML 3 schema of the DITA package, whose anonymous types contain themselves: generated,
 * compiled with the processor, and round-tripped.
 */
class MathmlAcceptanceTest {

  static final String MATHML = "http://www.w3.org/1998/Math/MathML";

  static ClassLoader loader;

  @BeforeAll
  static void generateAndCompile() throws Exception {
    Path dir = Paths.get("target", "mathml-acceptance");
    if (Files.exists(dir)) {
      try (java.util.stream.Stream<Path> files = Files.walk(dir)) {
        files.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
      }
    }
    loader =
        IntegrationTest.build(
            GeneratorOptions.builder()
                .namespacePackage(MATHML, "org.example.mathml")
                .keepUnknown(true),
            dir,
            "dita13/technicalContent/xsd/mathml/mathml3/mathml3.xsd");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        // presentation markup
        "<mrow><msup><mi>x</mi><mn>2</mn></msup><mo>+</mo><mfrac><mn>1</mn><mi>y</mi></mfrac></mrow>",
        // content markup
        "<apply><plus/><ci>a</ci><apply><times/><cn>2</cn><ci>b</ci></apply></apply>"
      })
  void roundTrip(String content) throws Exception {
    String xml = "<math xmlns=\"" + MATHML + "\">" + content + "</math>";
    String written =
        IntegrationTest.roundTripWithOrder(
            IntegrationTest.mapper(loader, "org.example.mathml.MathElement"), xml);
    // the same elements in the same namespace, whatever the prefix
    assertNull(
        DomCompare.difference(
            DomCompare.parse(xml), DomCompare.parse(written), java.util.Collections.emptySet()),
        written);
  }
}
