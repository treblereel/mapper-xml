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

import static org.junit.Assert.assertTrue;
import static org.treblereel.gwt.xml.mapper.apt.processor.check.ProcessorHarness.source;

import java.io.IOException;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class XmlElementsNamespaceTest {

  @Rule public TemporaryFolder output = new TemporaryFolder();

  @Test
  public void testDuplicateAlternativeFails() throws IOException {
    String failure =
        new ProcessorHarness(output)
            .failure(
                source("p.A", "@XmlRootElement(name = \"a\") public class A { public String v; }"),
                source("p.B", "@XmlRootElement(name = \"b\") public class B { public String v; }"),
                source(
                    "p.Box",
                    "@XMLMapper @XmlRootElement(name = \"box\") public class Box {",
                    "  @XmlElements({",
                    "    @XmlElement(name = \"item\", namespace = \"urn:a\", type = A.class),",
                    "    @XmlElement(name = \"item\", namespace = \"urn:a\", type = B.class)})",
                    "  public List<Object> items;",
                    "}"));
    assertTrue(failure, failure.contains("{urn:a}item"));
  }
}
