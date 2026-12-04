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
package org.treblereel.gwt.xml.mapper.apt.processor.check;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.treblereel.gwt.xml.mapper.apt.processor.check.ProcessorHarness.source;

import java.io.IOException;
import java.util.Collections;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SeeAlsoTypeTest {

  @Rule public TemporaryFolder output = new TemporaryFolder();

  @Test
  public void testSeeAlsoWithTypeCompiles() throws IOException {
    assertEquals(
        Collections.emptyList(),
        new ProcessorHarness(output)
            .compile(
                source(
                    "p.Shape",
                    "@XmlType(name = \"Shape\") @XmlSeeAlso(Circle.class)",
                    "public abstract class Shape { public String id; }"),
                source(
                    "p.Circle",
                    "@XmlType(name = \"Circle\") public class Circle extends Shape { public int r; }"),
                source(
                    "p.Canvas",
                    "@XMLMapper @XmlRootElement(name = \"canvas\")",
                    "public class Canvas { public List<Shape> shape; }")));
  }

  @Test
  public void testSeeAlsoWithoutTypeFails() throws IOException {
    String failure =
        new ProcessorHarness(output)
            .failure(
                source(
                    "p.Base", "@XmlSeeAlso(Plain.class) public class Base { public String id; }"),
                source("p.Plain", "public class Plain extends Base {}"),
                source(
                    "p.Holder",
                    "@XMLMapper @XmlRootElement(name = \"holder\")",
                    "public class Holder { public Base base; }"));
    assertTrue(failure, failure.contains("@XmlType") && failure.contains("@XmlRootElement"));
  }
}
