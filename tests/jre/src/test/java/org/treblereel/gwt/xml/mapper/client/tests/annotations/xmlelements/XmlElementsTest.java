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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelements;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.util.Arrays;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;

/**
 * @XmlElements picks the element, name and namespace, by the type of the value: no xsi:type.
 */
@J2clTestInput(XmlElementsTest.class)
public class XmlElementsTest {

  private static final String XML =
      "<?xml version='1.0' encoding='UTF-8'?><drawing>"
          + "<square xmlns=\"urn:sq\"><side xmlns=\"\">1</side></square>"
          + "<c><radius>2</radius></c>"
          + "<s xmlns=\"urn:sq\"><side xmlns=\"\">3</side></s>"
          + "</drawing>";

  @Test
  public void testWrite() throws XMLStreamException {
    Drawing drawing = new Drawing();
    drawing.main = new Square(1);
    drawing.shapes = Arrays.asList(new Circle(2), new Square(3));

    assertEquals(XML, Drawing_XMLMapperImpl.INSTANCE.write(drawing));
  }

  @Test
  public void testRead() throws XMLStreamException {
    Drawing drawing = Drawing_XMLMapperImpl.INSTANCE.read(XML);

    assertEquals(1, ((Square) drawing.main).side);
    assertEquals(2, drawing.shapes.size());
    assertTrue(drawing.shapes.get(0) instanceof Circle);
    assertEquals(2, ((Circle) drawing.shapes.get(0)).radius);
    assertEquals(3, ((Square) drawing.shapes.get(1)).side);
  }
}
