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

public class RecordCheckTest {

  @Rule public TemporaryFolder output = new TemporaryFolder();

  private ProcessorHarness harness() {
    return new ProcessorHarness(output);
  }

  @Test
  public void testRecordNeedsNoConstructorNorWarnings() throws IOException {
    // the annotations the compiler copies onto the accessors are not reported
    assertEquals(
        Collections.emptyList(),
        harness()
            .compile(
                source(
                    "p.R",
                    "@XMLMapper public record R(@XmlAttribute int x,",
                    "    @XmlElement(name = \"why\") String y, @XmlTransient String z) {}")));
  }

  @Test
  public void testIdRefComponentFails() throws IOException {
    String failure =
        harness()
            .failure(
                source("p.T", "public record T(@XmlID @XmlAttribute String id) {}"),
                source("p.R", "@XMLMapper public record R(@XmlIDREF T target) {}"));
    assertTrue(failure, failure.contains("@XmlIDREF is not supported on a record component"));
  }
}
