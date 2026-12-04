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
package org.treblereel.gwt.xml.mapper.client.tests.annotations.order;

import static org.junit.Assert.assertEquals;

import com.google.j2cl.junit.apt.J2clTestInput;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;

/** The DOCTYPE and the comments around the root element are kept with an ElementOrder. */
@J2clTestInput(PrologTest.class)
public class PrologTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  private final Card_XMLMapperImpl mapper = Card_XMLMapperImpl.INSTANCE;
  private final ElementOrder order = new ElementOrder();

  private Card read(String xml) throws XMLStreamException {
    return mapper.read(xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
  }

  private String write(Card card, boolean prettyPrint) throws XMLStreamException {
    return mapper.write(
        card,
        DefaultXMLSerializationContext.builder().keepOrder(order).prettyPrint(prettyPrint).build());
  }

  @Test
  public void testDoctypePublic() throws XMLStreamException {
    String xml =
        "<!DOCTYPE card PUBLIC \"-//X//DTD Card//EN\" \"card.dtd\"><card><title>T</title></card>";
    assertEquals(DECLARATION + xml, write(read(xml), false));
  }

  @Test
  public void testCommentsAroundRoot() throws XMLStreamException {
    String xml = "<!--head--><?pi a?><!DOCTYPE card SYSTEM \"card.dtd\"><card/><!--tail-->";
    assertEquals(DECLARATION + xml, write(read(xml), false));
  }

  @Test
  public void testPrettyPrint() throws XMLStreamException {
    Card card = read("<!--head--><?pi a?><!DOCTYPE card SYSTEM \"card.dtd\"><card/><!--tail-->");
    assertEquals(
        DECLARATION
            + "\n<!--head-->\n<?pi a?>\n<!DOCTYPE card SYSTEM \"card.dtd\">\n<card/>\n<!--tail-->",
        write(card, true));
  }

  @Test
  public void testWithoutOrder() throws XMLStreamException {
    assertEquals(
        DECLARATION + "<card><title>T</title></card>",
        mapper.write(
            mapper.read(
                "<!DOCTYPE card SYSTEM \"card.dtd\"><!--c--><card><title>T</title></card>")));
  }

  @Test
  public void testMissingDtdWithoutOrder() throws XMLStreamException {
    assertEquals(
        "T", mapper.read("<!DOCTYPE card SYSTEM \"nope.dtd\"><card><title>T</title></card>").title);
  }

  @Test
  public void testInternalSubsetJvm() throws XMLStreamException {
    String xml = "<!DOCTYPE card [<!ELEMENT card ANY>]><card/>";
    assertEquals(DECLARATION + xml, write(read(xml), false));
  }
}
