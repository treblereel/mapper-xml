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
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.util.ArrayList;
import java.util.Arrays;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;

/** Text and inline elements of a mixed element keep their order and their whitespace. */
@J2clTestInput(MixedContentTest.class)
public class MixedContentTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  private final P_XMLMapperImpl mapper = P_XMLMapperImpl.INSTANCE;
  private final Doc_XMLMapperImpl docMapper = Doc_XMLMapperImpl.INSTANCE;

  private P read(String xml) throws XMLStreamException {
    return mapper.read(xml);
  }

  private String write(P p) throws XMLStreamException {
    return mapper.write(p);
  }

  private void assertRoundTrip(String xml) throws XMLStreamException {
    assertEquals(DECLARATION + xml, write(read(xml)));
  }

  private static String text(Object item) {
    return (String) item;
  }

  @Test
  public void testInterleaved() throws XMLStreamException {
    P p = read("<p id=\"1\">Run <b>oc</b> to <i>start</i>.</p>");
    assertEquals("1", p.id);
    assertEquals(5, p.content.size());
    assertEquals("Run ", text(p.content.get(0)));
    assertEquals(Arrays.<Object>asList("oc"), ((B) p.content.get(1)).content);
    assertEquals(" to ", text(p.content.get(2)));
    assertEquals(Arrays.<Object>asList("start"), ((I) p.content.get(3)).content);
    assertEquals(".", text(p.content.get(4)));
    assertRoundTrip("<p id=\"1\">Run <b>oc</b> to <i>start</i>.</p>");
  }

  @Test
  public void testNested() throws XMLStreamException {
    P p = read("<p><b>x <i>y</i></b></p>");
    B b = (B) p.content.get(0);
    assertEquals("x ", text(b.content.get(0)));
    assertEquals(Arrays.<Object>asList("y"), ((I) b.content.get(1)).content);
    assertRoundTrip("<p><b>x <i>y</i></b></p>");
  }

  @Test
  public void testWhitespaceBetween() throws XMLStreamException {
    P p = read("<p><b>a</b> <i>b</i></p>");
    assertEquals(3, p.content.size());
    assertEquals(" ", text(p.content.get(1)));
    assertRoundTrip("<p><b>a</b> <i>b</i></p>");
  }

  @Test
  public void testLeadingAndTrailingWhitespace() throws XMLStreamException {
    assertRoundTrip("<p>\n  <b>a</b>\n</p>");
  }

  @Test
  public void testWhitespaceOnly() throws XMLStreamException {
    assertEquals(Arrays.<Object>asList(" "), read("<p> </p>").content);
  }

  @Test
  public void testEmpty() throws XMLStreamException {
    P p = read("<p/>");
    assertTrue(p.content == null || p.content.isEmpty());
    assertEquals(DECLARATION + "<p/>", write(p));
  }

  @Test
  public void testTextOnly() throws XMLStreamException {
    assertEquals(Arrays.<Object>asList("just text"), read("<p>just text</p>").content);
    assertRoundTrip("<p>just text</p>");
  }

  @Test
  public void testElementsOnly() throws XMLStreamException {
    assertEquals(2, read("<p><b>a</b><i>b</i></p>").content.size());
    assertRoundTrip("<p><b>a</b><i>b</i></p>");
  }

  @Test
  public void testCData() throws XMLStreamException {
    P p = read("<p>a<![CDATA[<x>]]>b</p>");
    assertEquals(Arrays.<Object>asList("a<x>b"), p.content);
    assertEquals(Arrays.<Object>asList("a<x>b"), read(write(p)).content);
  }

  @Test
  public void testEscaping() throws XMLStreamException {
    P p = new P();
    p.content = new ArrayList<>(Arrays.<Object>asList("a < b & c"));
    String xml = write(p);
    assertEquals(DECLARATION + "<p>a &lt; b &amp; c</p>", xml);
    assertEquals(Arrays.<Object>asList("a < b & c"), read(xml).content);
  }

  @Test
  public void testEdits() throws XMLStreamException {
    P p = read("<p>A<b>B</b>C</p>");
    p.content.set(0, "Z");
    p.content.add(1, new I(new ArrayList<>(Arrays.<Object>asList("N"))));
    p.content.remove(p.content.size() - 1);
    assertEquals(DECLARATION + "<p>Z<i>N</i><b>B</b></p>", write(p));
  }

  @Test
  public void testPrettyPrint() throws XMLStreamException {
    Doc doc = new Doc();
    doc.title = "T";
    doc.p = new ArrayList<>();
    doc.p.add(read("<p>Run <b>oc</b>.</p>"));
    assertEquals(
        DECLARATION + "\n<doc>\n  <title>T</title>\n  <p>Run <b>oc</b>.</p>\n</doc>",
        docMapper.write(doc, DefaultXMLSerializationContext.builder().prettyPrint(true).build()));
  }

  @Test
  public void testElementOnlyIndentedInput() throws XMLStreamException {
    Doc doc = docMapper.read("<doc>\n  <title>T</title>\n  <p>a <b>b</b></p>\n</doc>");
    assertEquals("T", doc.title);
    assertEquals(
        DECLARATION + "<doc><title>T</title><p>a <b>b</b></p></doc>", docMapper.write(doc));
  }

  @Test
  public void testUnknownElementJoinsText() throws XMLStreamException {
    assertEquals(Arrays.<Object>asList("ab"), read("<p>a<u>x</u>b</p>").content);
  }

  @Test
  public void testSubtypeOfAlternative() throws XMLStreamException {
    Note_XMLMapperImpl notes = Note_XMLMapperImpl.INSTANCE;
    StrongEm strong = new StrongEm();
    strong.level = "2";
    strong.content = new ArrayList<>(Arrays.<Object>asList("x"));
    Note note = new Note();
    note.content = new ArrayList<>(Arrays.<Object>asList("a ", strong));
    Note read = notes.read(notes.write(note));
    assertTrue(read.content.get(1) instanceof StrongEm);
    assertEquals("2", ((StrongEm) read.content.get(1)).level);
    assertEquals(Arrays.<Object>asList("x"), ((StrongEm) read.content.get(1)).content);
  }
}
