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
package org.treblereel.gwt.xml.mapper.client.tests.annotations.mixed;

import static org.junit.Assert.assertEquals;

import com.google.j2cl.junit.apt.J2clTestInput;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;

/** Comments in mixed content stay with the item that follows them. */
@J2clTestInput(MixedCommentsTest.class)
public class MixedCommentsTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  private final P_XMLMapperImpl mapper = P_XMLMapperImpl.INSTANCE;
  private final ElementOrder order = new ElementOrder();

  private P read(String xml) throws XMLStreamException {
    return mapper.read(xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
  }

  private String write(P p) throws XMLStreamException {
    return mapper.write(p, DefaultXMLSerializationContext.builder().keepOrder(order).build());
  }

  @Test
  public void testMixed() throws XMLStreamException {
    String xml = "<p>a<!--c--><b>x</b>b</p>";
    assertEquals(DECLARATION + xml, write(read(xml)));
  }

  @Test
  public void testNested() throws XMLStreamException {
    String xml = "<p><b>x<!--c-->y</b><?pi d?></p>";
    assertEquals(DECLARATION + xml, write(read(xml)));
  }

  @Test
  public void testBeanItemMoved() throws XMLStreamException {
    P p = read("<p><!--c--><b>x</b>t</p>");
    p.content.add(p.content.remove(0));
    assertEquals(DECLARATION + "<p>t<!--c--><b>x</b></p>", write(p));
  }

  @Test
  public void testTextEdited() throws XMLStreamException {
    P p = read("<p>a<!--c-->b</p>");
    p.content.set(1, "B");
    assertEquals(DECLARATION + "<p>a<!--c-->B</p>", write(p));
  }

  @Test
  public void testAnchorRemoved() throws XMLStreamException {
    P p = read("<p>a<!--c--><b>x</b>z</p>");
    p.content.remove(1);
    assertEquals(DECLARATION + "<p>a<!--c-->z</p>", write(p));
  }

  @Test
  public void testTrailing() throws XMLStreamException {
    String xml = "<p>a<!--end--></p>";
    assertEquals(DECLARATION + xml, write(read(xml)));
  }
}
