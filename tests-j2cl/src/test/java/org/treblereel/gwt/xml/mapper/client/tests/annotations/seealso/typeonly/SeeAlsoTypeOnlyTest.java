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
package org.treblereel.gwt.xml.mapper.client.tests.annotations.seealso.typeonly;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.util.ArrayList;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;

/** xsi:type polymorphism for subtypes that only carry @XmlType. */
@J2clTestInput(SeeAlsoTypeOnlyTest.class)
public class SeeAlsoTypeOnlyTest {

  private static final String XML =
      "<?xml version='1.0' encoding='UTF-8'?><canvas>"
          + "<shape xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:type=\"Circle\">"
          + "<id>c</id><r>1</r></shape>"
          + "<shape xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:type=\"Square\">"
          + "<id>s</id><side>2</side></shape></canvas>";

  private final Canvas_XMLMapperImpl mapper = Canvas_XMLMapperImpl.INSTANCE;

  @Test
  public void testRoundTrip() throws XMLStreamException {
    Circle circle = new Circle();
    circle.id = "c";
    circle.r = 1;
    Square square = new Square();
    square.id = "s";
    square.side = 2;
    Canvas canvas = new Canvas();
    canvas.shape = new ArrayList<>();
    canvas.shape.add(circle);
    canvas.shape.add(square);
    assertEquals(XML, mapper.write(canvas));

    Canvas read = mapper.read(XML);
    assertTrue(read.shape.get(0) instanceof Circle);
    assertEquals(1, ((Circle) read.shape.get(0)).r);
    assertTrue(read.shape.get(1) instanceof Square);
    assertEquals("s", read.shape.get(1).id);
  }
}
