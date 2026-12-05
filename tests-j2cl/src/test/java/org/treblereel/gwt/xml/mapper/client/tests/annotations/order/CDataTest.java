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
import org.treblereel.gwt.xml.mapper.client.tests.annotations.mixed.P;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.mixed.P_XMLMapperImpl;

/** Text read from a CDATA section is written as one again when the element order is kept. */
@J2clTestInput(CDataTest.class)
public class CDataTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  private static final String SNIPPET =
      "<snippet><title><![CDATA[a < b]]></title><line>x</line><line><![CDATA[y & z]]></line>"
          + "<code lang=\"js\"><![CDATA[if (a < b) {}]]></code></snippet>";

  private final Snippet_XMLMapperImpl snippets = Snippet_XMLMapperImpl.INSTANCE;
  private final P_XMLMapperImpl paragraphs = P_XMLMapperImpl.INSTANCE;
  private final ElementOrder order = new ElementOrder();

  private Snippet readSnippet(String xml) throws XMLStreamException {
    return snippets.read(
        xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
  }

  private String write(Snippet snippet) throws XMLStreamException {
    return snippets.write(
        snippet, DefaultXMLSerializationContext.builder().keepOrder(order).build());
  }

  private P readP(String xml) throws XMLStreamException {
    return paragraphs.read(
        xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
  }

  private String write(P p) throws XMLStreamException {
    return paragraphs.write(p, DefaultXMLSerializationContext.builder().keepOrder(order).build());
  }

  @Test
  public void testElements() throws XMLStreamException {
    Snippet snippet = readSnippet(SNIPPET);
    assertEquals("a < b", snippet.title);
    assertEquals("y & z", snippet.line.get(1));
    assertEquals("if (a < b) {}", snippet.code.text);
    assertEquals(DECLARATION + SNIPPET, write(snippet));
  }

  @Test
  public void testWithoutOrder() throws XMLStreamException {
    assertEquals(
        DECLARATION
            + "<snippet><title>a &lt; b</title><line>x</line><line>y &amp; z</line>"
            + "<code lang=\"js\">if (a &lt; b) {}</code></snippet>",
        snippets.write(snippets.read(SNIPPET)));
  }

  @Test
  public void testElementsEdited() throws XMLStreamException {
    Snippet snippet = readSnippet(SNIPPET);
    snippet.title = "c < d";
    snippet.line.set(0, "x & x");
    snippet.line.add("n < m");
    snippet.code.text = "1 < 2";
    assertEquals(
        DECLARATION
            + "<snippet><title><![CDATA[c < d]]></title><line>x &amp; x</line>"
            + "<line><![CDATA[y & z]]></line><line>n &lt; m</line>"
            + "<code lang=\"js\"><![CDATA[1 < 2]]></code></snippet>",
        write(snippet));
  }

  @Test
  public void testEndOfSectionInText() throws XMLStreamException {
    Snippet snippet = readSnippet("<snippet><title><![CDATA[a]]></title></snippet>");
    snippet.title = "a]]>b";
    assertEquals(DECLARATION + "<snippet><title>a]]&gt;b</title></snippet>", write(snippet));
  }

  @Test
  public void testMixed() throws XMLStreamException {
    String xml = "<p>a <![CDATA[<x>]]> b<b>t</b><![CDATA[1 < 2]]></p>";
    P p = readP(xml);
    assertEquals(3, p.content.size());
    assertEquals("a <x> b", p.content.get(0));
    assertEquals("1 < 2", p.content.get(2));
    assertEquals(DECLARATION + xml, write(p));
  }

  @Test
  public void testMixedEdited() throws XMLStreamException {
    P p = readP("<p>a <![CDATA[<x>]]> b<b>t</b><![CDATA[1 < 2]]></p>");
    // a text that was partly a section is written as plain text once it changes
    p.content.set(0, "a & b");
    // a text that was one section stays one
    p.content.set(2, "3 < 4");
    assertEquals(DECLARATION + "<p>a &amp; b<b>t</b><![CDATA[3 < 4]]></p>", write(p));
  }

  @Test
  public void testMixedWithoutOrder() throws XMLStreamException {
    assertEquals(
        DECLARATION + "<p>a &lt;x b</p>",
        paragraphs.write(paragraphs.read("<p>a <![CDATA[<x]]> b</p>")));
  }
}
