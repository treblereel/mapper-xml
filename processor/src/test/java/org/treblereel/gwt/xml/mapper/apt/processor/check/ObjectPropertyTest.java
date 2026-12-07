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

import static org.treblereel.gwt.xml.mapper.apt.processor.check.ProcessorHarness.source;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.tools.JavaFileObject;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** A property declared as Object, an element choice, is never mapped as a bean of its own. */
public class ObjectPropertyTest {

  @Rule public TemporaryFolder output = new TemporaryFolder();

  @Test
  public void testObjectChoiceIsNotABean() throws IOException {
    List<JavaFileObject> sources = new ArrayList<>();
    sources.add(source("p.A", "@XmlRootElement(name = \"a\") public class A { public String v; }"));
    sources.add(source("p.B", "@XmlRootElement(name = \"b\") public class B { public String v; }"));
    // enough beans for the order of generation to reach a mapper for java.lang.Object, which
    // would be generated in the package java.lang and fail to compile
    for (int i = 0; i < 40; i++) {
      sources.add(
          source(
              "p.H" + i,
              "@XMLMapper @XmlRootElement(name = \"h" + i + "\") public class H" + i + " {",
              "  @XmlElements({@XmlElement(name = \"a\", type = A.class)})",
              "  public Object one;",
              "  @XmlElements({@XmlElement(name = \"a\", type = A.class),",
              "    @XmlElement(name = \"b\", type = B.class)})",
              "  public Object two;",
              "}"));
    }
    new ProcessorHarness(output).compile(sources.toArray(new JavaFileObject[0]));
  }
}
