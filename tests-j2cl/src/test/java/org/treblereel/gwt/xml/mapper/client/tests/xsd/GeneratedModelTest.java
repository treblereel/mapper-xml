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
package org.treblereel.gwt.xml.mapper.client.tests.xsd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.XmlFragment;
import org.treblereel.gwt.xml.mapper.client.tests.xsd.generated.B;
import org.treblereel.gwt.xml.mapper.client.tests.xsd.generated.Book;
import org.treblereel.gwt.xml.mapper.client.tests.xsd.generated.CornerShelf;
import org.treblereel.gwt.xml.mapper.client.tests.xsd.generated.Dvd;
import org.treblereel.gwt.xml.mapper.client.tests.xsd.generated.Kind;
import org.treblereel.gwt.xml.mapper.client.tests.xsd.generated.Library;
import org.treblereel.gwt.xml.mapper.client.tests.xsd.generated.Library_XMLMapperImpl;

/** A model generated from library.xsd at build time, by the XSD generator. */
@J2clTestInput(GeneratedModelTest.class)
public class GeneratedModelTest {

  private static final String XML =
      "<?xml version='1.0' encoding='UTF-8'?><library kind=\"public\"><para>Hello <b>world</b> "
          + "<x>y</x>.</para><items><book title=\"A\"/><dvd title=\"B\"/></items><shelf><label>L1</label>"
          + "</shelf><shelf xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:type=\"CornerShelf\">"
          + "<label>L2</label><angle>90</angle></shelf></library>";

  private final Library_XMLMapperImpl mapper = Library_XMLMapperImpl.INSTANCE;

  @Test
  public void testRoundTrip() throws XMLStreamException {
    Library library = mapper.read(XML);
    assertEquals(Kind.PUBLIC, library.getKind());
    assertEquals("Hello ", library.getPara().get(0).getContent().get(0));
    assertTrue(library.getPara().get(0).getContent().get(1) instanceof B);
    assertEquals(new XmlFragment("<x>y</x>"), library.getPara().get(0).getContent().get(3));
    assertTrue(library.getItems().getContent().get(0) instanceof Book);
    assertEquals("B", ((Dvd) library.getItems().getContent().get(1)).getTitle());
    assertTrue(library.getShelf().get(1) instanceof CornerShelf);
    assertEquals(90, (int) ((CornerShelf) library.getShelf().get(1)).getAngle());
    assertEquals(XML, mapper.write(library));
  }
}
