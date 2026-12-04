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

import com.google.gwt.junit.client.GWTTestCase;
import java.util.ArrayList;
import java.util.Arrays;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;

/** Comments and processing instructions are kept with an ElementOrder. */
public class CommentsTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  private final Card_XMLMapperImpl mapper = Card_XMLMapperImpl.INSTANCE;
  private final ElementOrder order = new ElementOrder();

  private Card read(String xml) throws XMLStreamException {
    return mapper.read(xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
  }

  private String write(Card card) throws XMLStreamException {
    return mapper.write(card, DefaultXMLSerializationContext.builder().keepOrder(order).build());
  }

  private void assertRoundTrip(String xml) throws XMLStreamException {
    assertEquals(DECLARATION + xml, write(read(xml)));
  }

  public void testElementOnly() throws XMLStreamException {
    Card card =
        read("<card id=\"1\"><!--a--><title>T</title><?pi x?><owner>O</owner><!--z--></card>");
    // HtmlUnit, which runs the GWT2 tests, does not serialize processing instructions inside
    // elements; Chrome keeps them (the same test in tests-j2cl)
    assertEquals(
        DECLARATION + "<card id=\"1\"><!--a--><title>T</title><owner>O</owner><!--z--></card>",
        write(card));
  }

  public void testNestedBean() throws XMLStreamException {
    assertRoundTrip("<card><step><b>B</b><!--c--><a>A</a></step></card>");
  }

  public void testAnchorRemoved() throws XMLStreamException {
    Card card = read("<card><title>T</title><!--c--><owner>O</owner><phone>p</phone></card>");
    card.owner = null;
    assertEquals(
        DECLARATION + "<card><title>T</title><!--c--><phone>p</phone></card>", write(card));
  }

  public void testNewPropertyBeforeAnchor() throws XMLStreamException {
    Card card = read("<card><!--c--><owner>O</owner></card>");
    card.title = "T";
    assertEquals(
        DECLARATION + "<card><title>T</title><!--c--><owner>O</owner></card>", write(card));
  }

  public void testTrailingCommentStaysLast() throws XMLStreamException {
    Card card = read("<card><title>T</title><!--end--></card>");
    card.phone = new ArrayList<>(Arrays.asList("p"));
    assertEquals(
        DECLARATION + "<card><title>T</title><phone>p</phone><!--end--></card>", write(card));
  }

  public void testCommentInsideSimpleElementDropped() throws XMLStreamException {
    Card card = read("<card><title>T<!--x--></title><owner>O</owner></card>");
    assertEquals(DECLARATION + "<card><title>T</title><owner>O</owner></card>", write(card));
  }

  public void testWithoutOrderDropped() throws XMLStreamException {
    assertEquals(
        DECLARATION + "<card><title>T</title></card>",
        mapper.write(mapper.read("<card><!--a--><title>T</title></card>")));
  }

  public void testWithPrettyPrint() throws XMLStreamException {
    Card card =
        read("<card id=\"1\"><!--a--><title>T</title><?pi x?><owner>O</owner><!--z--></card>");
    // HtmlUnit, which runs the GWT2 tests, does not serialize processing instructions inside
    // elements; Chrome keeps them (the same test in tests-j2cl). The indentation before the
    // dropped instruction stays.
    assertEquals(
        DECLARATION
            + "\n<card id=\"1\">\n  <!--a-->\n  <title>T</title>\n  \n  <owner>O</owner>\n"
            + "  <!--z-->\n</card>",
        mapper.write(
            card,
            DefaultXMLSerializationContext.builder().keepOrder(order).prettyPrint(true).build()));
  }

  public void testTextAroundCommentInSimpleElement() throws XMLStreamException {
    assertEquals("ab", mapper.read("<card><title>a<!--in-->b</title></card>").title);
    assertEquals("ab", read("<card><title>a<?pi x?>b</title></card>").title);
  }
}
