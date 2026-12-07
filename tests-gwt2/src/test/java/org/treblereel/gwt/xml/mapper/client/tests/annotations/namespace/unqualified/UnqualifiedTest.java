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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.unqualified;

import com.google.gwt.junit.client.GWTTestCase;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.unqualified.inner.Inner;

/**
 * Local elements of a class whose package is not elementFormDefault = QUALIFIED have no namespace,
 * so they reset an inherited default namespace with xmlns="".
 */
public class UnqualifiedTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final String XML =
      "<?xml version='1.0' encoding='UTF-8'?><outer xmlns=\"urn:outer\"><title>T</title>"
          + "<inner><name xmlns=\"\">N</name></inner></outer>";

  public void testWriteAndRead() throws XMLStreamException {
    Outer outer = new Outer();
    outer.title = "T";
    outer.inner = new Inner();
    outer.inner.name = "N";

    assertEquals(XML, Outer_XMLMapperImpl.INSTANCE.write(outer));

    Outer read = Outer_XMLMapperImpl.INSTANCE.read(XML);
    assertEquals("T", read.title);
    assertEquals("N", read.inner.name);
  }
}
