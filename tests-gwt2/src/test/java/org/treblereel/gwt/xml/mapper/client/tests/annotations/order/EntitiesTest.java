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
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.mixed.B;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.mixed.P;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.mixed.P_XMLMapperImpl;

/**
 * Entities come from the internal subset of the DOCTYPE and from the context; with the element
 * order kept, entity and character references are written back where the text did not change.
 */
public class EntitiesTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";
  private static final String NBSP = " ";

  private final P_XMLMapperImpl paragraphs = P_XMLMapperImpl.INSTANCE;
  private final Snippet_XMLMapperImpl snippets = Snippet_XMLMapperImpl.INSTANCE;
  private final ElementOrder order = new ElementOrder();

  private static Map<String, String> entities() {
    Map<String, String> entities = new HashMap<>();
    entities.put("nbsp", NBSP);
    entities.put("mdash", "—");
    return entities;
  }

  private XMLDeserializationContext recording() {
    return DefaultXMLDeserializationContext.builder()
        .entities(entities())
        .recordOrder(order)
        .build();
  }

  private XMLDeserializationContext plain() {
    return DefaultXMLDeserializationContext.builder().entities(entities()).build();
  }

  private String write(P p) throws XMLStreamException {
    return paragraphs.write(p, DefaultXMLSerializationContext.builder().keepOrder(order).build());
  }

  private String write(Snippet snippet) throws XMLStreamException {
    return snippets.write(
        snippet, DefaultXMLSerializationContext.builder().keepOrder(order).build());
  }

  public void testInternalSubset() throws XMLStreamException {
    P p =
        paragraphs.read(
            "<!DOCTYPE p [<!ENTITY co \"ACME &amp; Co\"><!ENTITY full \"&co; Ltd&#46;\">]>"
                + "<p>a &co; b &full;</p>");
    assertEquals(Arrays.asList("a ACME & Co b ACME & Co Ltd."), p.content);
  }

  public void testEntitiesOfTheContext() throws XMLStreamException {
    P p = paragraphs.read("<p>a&nbsp;b&mdash;c</p>", plain());
    assertEquals(Arrays.asList("a" + NBSP + "b—c"), p.content);
  }

  public void testDocumentWinsOverTheContext() throws XMLStreamException {
    P p = paragraphs.read("<!DOCTYPE p [<!ENTITY nbsp \"_\">]><p>a&nbsp;b</p>", plain());
    assertEquals(Arrays.asList("a_b"), p.content);
  }

  public void testUndeclaredEntity() {
    try {
      paragraphs.read("<p>a&nbsp;b</p>");
      fail("an undeclared entity must be rejected");
    } catch (Exception expected) {
      assertTrue(String.valueOf(expected.getMessage()), expected.getMessage().contains("nbsp"));
    }
  }

  public void testWithoutOrder() throws XMLStreamException {
    P p = paragraphs.read("<p>a&nbsp;b &#60;</p>", plain());
    assertEquals(DECLARATION + "<p>a" + NBSP + "b &lt;</p>", paragraphs.write(p));
  }

  public void testMixed() throws XMLStreamException {
    String xml =
        "<!DOCTYPE p [<!ENTITY co \"ACME\">]>"
            + "<p>a&nbsp;b&#160;&gt;&#x3C;<b>t</b>&co;&quot;</p>";
    P p = paragraphs.read(xml, recording());
    assertEquals(3, p.content.size());
    assertEquals("a" + NBSP + "b" + NBSP + "><", p.content.get(0));
    assertEquals("ACME\"", p.content.get(2));
    assertEquals(DECLARATION + xml, write(p));
  }

  public void testMixedEdited() throws XMLStreamException {
    P p = paragraphs.read("<p>a&nbsp;b<b>t</b>&mdash;</p>", recording());
    p.content.set(0, "x" + NBSP + "y");
    p.content.add(new B());
    // HtmlUnit, which runs the GWT2 tests, writes an empty b as <b></b> (<b/> in tests/jre and
    // tests-j2cl)
    assertEquals(DECLARATION + "<p>x" + NBSP + "y<b>t</b>&mdash;<b></b></p>", write(p));
  }

  public void testSimpleElements() throws XMLStreamException {
    String xml =
        "<snippet><title>a&nbsp;b</title><line>1 &gt; 0</line><line>x</line>"
            + "<code lang=\"js\">x&#160;y</code></snippet>";
    Snippet snippet = snippets.read(xml, recording());
    assertEquals("a" + NBSP + "b", snippet.title);
    assertEquals("1 > 0", snippet.line.get(0));
    assertEquals("x" + NBSP + "y", snippet.code.text);
    assertEquals(DECLARATION + xml, write(snippet));
  }

  public void testSimpleElementsEdited() throws XMLStreamException {
    Snippet snippet =
        snippets.read(
            "<snippet><title>a&nbsp;b</title><line>1 &gt; 0</line></snippet>", recording());
    snippet.title = "c" + NBSP + "d";
    assertEquals(
        DECLARATION + "<snippet><title>c" + NBSP + "d</title><line>1 &gt; 0</line></snippet>",
        write(snippet));
  }

  public void testAttribute() throws XMLStreamException {
    // HtmlUnit does not escape a quote in an attribute value, so this copy leaves &quot; out
    // (tests/jre and tests-j2cl have it)
    Snippet snippet =
        snippets.read("<snippet><code lang=\"a&nbsp;b\">x</code></snippet>", recording());
    assertEquals("a" + NBSP + "b", snippet.code.lang);
    assertEquals(
        DECLARATION + "<snippet><code lang=\"a" + NBSP + "b\">x</code></snippet>", write(snippet));
  }
}
