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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.rules;

import com.google.gwt.junit.client.GWTTestCase;
import java.util.Arrays;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.client.tests.XmlAssert;

/** The namespaces of elements and attributes follow the rules of Jakarta XML Binding. */
public class NamespaceRulesTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final String XML =
      "<?xml version='1.0' encoding='UTF-8'?>"
          + "<doc xmlns=\"urn:root\" xmlns:a=\"urn:a\" xmlns:ns1=\"urn:type\" ns1:lang=\"en\">"
          + "<title xmlns=\"urn:type\">T</title>"
          + "<items xmlns=\"urn:type\"><item>x</item><item>y</item></items>"
          + "<part xmlns=\"urn:type\"><a:name>P</a:name></part></doc>";

  public void testWriteAndRead() throws XMLStreamException {
    Doc doc = new Doc();
    doc.lang = "en";
    doc.title = "T";
    doc.item = Arrays.asList("x", "y");
    doc.part = new Part();
    doc.part.name = "P";

    String xml = Doc_XMLMapperImpl.INSTANCE.write(doc);
    XmlAssert.assertXmlEquals(XML, xml);

    Doc read = Doc_XMLMapperImpl.INSTANCE.read(xml);
    assertEquals("en", read.lang);
    assertEquals("T", read.title);
    assertEquals(Arrays.asList("x", "y"), read.item);
    assertEquals("P", read.part.name);
  }
}
