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

public class XmlAnyElementCheckTest {

  @Rule public TemporaryFolder output = new TemporaryFolder();

  private ProcessorHarness harness() {
    return new ProcessorHarness(output);
  }

  private static JavaFileObject bean(String... fields) {
    String[] lines = new String[fields.length + 2];
    lines[0] = "@XMLMapper @XmlRootElement(name = \"f\") public class F {";
    System.arraycopy(fields, 0, lines, 1, fields.length);
    lines[lines.length - 1] = "}";
    return source("p.F", lines);
  }

  @Test
  public void testListHasNoWarnings() throws IOException {
    List<String> warnings =
        harness()
            .compile(bean("  public String title;", "  @XmlAnyElement public List<Object> any;"));
    assertEquals(Collections.emptyList(), warnings);
  }

  @Test
  public void testSingleObjectHasNoWarnings() throws IOException {
    assertEquals(
        Collections.emptyList(), harness().compile(bean("  @XmlAnyElement public Object any;")));
  }

  @Test
  public void testMixedWithAnyNeedsNoAlternatives() throws IOException {
    assertEquals(
        Collections.emptyList(),
        harness().compile(bean("  @XmlMixed @XmlAnyElement public List<Object> content;")));
  }

  @Test
  public void testOtherTypeFails() throws IOException {
    String failure = harness().failure(bean("  @XmlAnyElement public String any;"));
    assertTrue(failure, failure.contains("must be Object, List<Object>"));
  }

  @Test
  public void testTwoFail() throws IOException {
    String failure =
        harness()
            .failure(
                bean(
                    "  @XmlAnyElement public List<Object> one;",
                    "  @XmlAnyElement public List<Object> two;"));
    assertTrue(failure, failure.contains("only one @XmlAnyElement"));
  }

  @Test
  public void testWithAttributeFails() throws IOException {
    String failure =
        harness().failure(bean("  @XmlAnyElement @XmlAttribute public List<Object> any;"));
    assertTrue(failure, failure.contains("@XmlAttribute"));
  }

  @Test
  public void testDomHandlerWarns() throws IOException {
    List<String> warnings =
        harness()
            .compile(
                source("p.H", "public abstract class H implements DomHandler<Object, Object> {}"),
                bean("  @XmlAnyElement(H.class) public List<Object> any;"));
    assertEquals(1, warnings.size());
    assertTrue(warnings.get(0), warnings.get(0).contains("@XmlAnyElement(value)"));
  }
}
