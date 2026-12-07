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
import java.util.List;
import javax.tools.JavaFileObject;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class XmlMixedCheckTest {

  @Rule public TemporaryFolder output = new TemporaryFolder();

  private ProcessorHarness harness() {
    return new ProcessorHarness(output);
  }

  private static JavaFileObject bold() {
    return source(
        "p.B",
        "@XmlRootElement(name = \"b\") public class B {",
        "  @XmlMixed @XmlElements(@XmlElement(name = \"b\", type = B.class))",
        "  public List<Object> content;",
        "}");
  }

  private static JavaFileObject paragraph(String... fields) {
    String[] lines = new String[fields.length + 2];
    lines[0] = "@XMLMapper @XmlRootElement(name = \"p\") public class P {";
    System.arraycopy(fields, 0, lines, 1, fields.length);
    lines[lines.length - 1] = "}";
    return source("p.P", lines);
  }

  @Test
  public void testMixedFieldHasNoWarnings() throws IOException {
    List<String> warnings =
        harness()
            .compile(
                bold(),
                paragraph(
                    "  @XmlAttribute public String id;",
                    "  @XmlMixed @XmlElements(@XmlElement(name = \"b\", type = B.class))",
                    "  public List<Object> content;"));
    assertEquals(Collections.emptyList(), warnings);
  }

  @Test
  public void testSingleElementTypeIsAnAlternative() throws IOException {
    List<String> warnings =
        harness()
            .compile(
                bold(),
                paragraph(
                    "  @XmlMixed @XmlElement(name = \"b\", type = B.class)",
                    "  public List<Serializable> content;"));
    assertEquals(Collections.emptyList(), warnings);
  }

  @Test
  public void testTwoMixedFieldsFail() throws IOException {
    String failure =
        harness()
            .failure(
                bold(),
                paragraph(
                    "  @XmlMixed @XmlElements(@XmlElement(name = \"b\", type = B.class))",
                    "  public List<Object> one;",
                    "  @XmlMixed @XmlElements(@XmlElement(name = \"b\", type = B.class))",
                    "  public List<Object> two;"));
    assertTrue(failure, failure.contains("only one @XmlMixed"));
  }

  @Test
  public void testNoAlternativesFail() throws IOException {
    String failure = harness().failure(paragraph("  @XmlMixed public List<Object> content;"));
    assertTrue(failure, failure.contains("needs @XmlElements or @XmlElementRefs"));
  }

  @Test
  public void testSimpleAlternativeFails() throws IOException {
    String failure =
        harness()
            .failure(
                paragraph(
                    "  @XmlMixed @XmlElements(@XmlElement(name = \"s\", type = String.class))",
                    "  public List<Object> content;"));
    assertTrue(failure, failure.contains("must be beans"));
  }

  @Test
  public void testOtherElementPropertyFails() throws IOException {
    String failure =
        harness()
            .failure(
                bold(),
                paragraph(
                    "  public String title;",
                    "  @XmlMixed @XmlElements(@XmlElement(name = \"b\", type = B.class))",
                    "  public List<Object> content;"));
    assertTrue(failure, failure.contains("only attributes"));
  }

  @Test
  public void testWrapperFails() throws IOException {
    String failure =
        harness()
            .failure(
                bold(),
                paragraph(
                    "  @XmlMixed @XmlElementWrapper(name = \"w\")",
                    "  @XmlElements(@XmlElement(name = \"b\", type = B.class))",
                    "  public List<Object> content;"));
    assertTrue(failure, failure.contains("@XmlElementWrapper"));
  }

  @Test
  public void testTypedListKeepsTheWarning() throws IOException {
    List<String> warnings =
        harness()
            .compile(
                source("p.IExt", "public interface IExt {}"),
                source(
                    "p.Ext", "@XmlRootElement(name = \"ext\") public class Ext implements IExt {}"),
                paragraph(
                    "  @XmlMixed @XmlElementRef(type = Ext.class)",
                    "  public List<IExt> content;"));
    assertEquals(1, warnings.size());
    assertTrue(warnings.get(0), warnings.get(0).contains("@XmlMixed is not supported"));
  }
}
