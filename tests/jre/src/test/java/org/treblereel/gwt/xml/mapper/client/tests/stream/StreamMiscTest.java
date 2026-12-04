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
package org.treblereel.gwt.xml.mapper.client.tests.stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.MiscNode;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;
import org.treblereel.gwt.xml.mapper.api.stream.impl.DefaultXMLReader;
import org.treblereel.gwt.xml.mapper.api.stream.impl.DefaultXMLWriter;

/** The stream additions the mixed content and comment features rely on (JVM readers/writers). */
public class StreamMiscTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  /** Moves to the first START_ELEMENT. */
  private static void toRoot(XMLReader reader) throws XMLStreamException {
    while (reader.peek() != XMLStreamConstants.START_ELEMENT) {
      reader.next();
    }
  }

  /** Describes the events from the current one up to and including the end of the root. */
  private static String events(XMLReader reader) throws XMLStreamException {
    List<String> result = new ArrayList<>();
    int depth = 0;
    while (true) {
      int event = reader.peek();
      if (event == XMLStreamConstants.START_ELEMENT) {
        depth++;
        result.add("<" + reader.peekNodeName().getLocalPart());
      } else if (event == XMLStreamConstants.END_ELEMENT) {
        depth--;
        result.add(reader.peekNodeName().getLocalPart() + ">");
        if (depth == 0) {
          break;
        }
      } else if (event == XMLStreamConstants.CHARACTERS) {
        result.add("'" + reader.rowValue() + "'");
      } else {
        result.add("?" + event);
      }
      reader.next();
    }
    return String.join(" ", result);
  }

  @Test
  public void testWhitespaceSkippedByDefault() throws XMLStreamException {
    XMLReader reader = new DefaultXMLReader("<a> <b/> <c/> </a>");
    toRoot(reader);
    assertEquals("<a <b b> <c c> a>", events(reader));
  }

  @Test
  public void testWhitespacePreserved() throws XMLStreamException {
    XMLReader reader = new DefaultXMLReader("<a> <b/> <c/> </a>");
    toRoot(reader);
    reader.setPreserveWhitespace(true);
    assertEquals("<a ' ' <b b> ' ' <c c> ' ' a>", events(reader));
  }

  @Test
  public void testMiscQueue() throws XMLStreamException {
    XMLReader reader = new DefaultXMLReader("<a><!--x--><b/><?pi d?></a>");
    reader.setCollectMisc(true);
    toRoot(reader);
    assertTrue(reader.drainMisc().isEmpty());
    reader.next();
    assertEquals("b", reader.peekNodeName().getLocalPart());
    List<MiscNode> beforeB = reader.drainMisc();
    assertEquals(1, beforeB.size());
    assertEquals(MiscNode.Kind.COMMENT, beforeB.get(0).getKind());
    assertEquals("x", beforeB.get(0).getText());
    reader.next(); // end of b
    reader.next(); // end of a
    assertEquals(XMLStreamConstants.END_ELEMENT, reader.peek());
    assertEquals("a", reader.peekNodeName().getLocalPart());
    List<MiscNode> beforeEnd = reader.drainMisc();
    assertEquals(1, beforeEnd.size());
    assertEquals(MiscNode.Kind.PROCESSING_INSTRUCTION, beforeEnd.get(0).getKind());
    assertEquals("pi", beforeEnd.get(0).getTarget());
    assertEquals("d", beforeEnd.get(0).getData());
  }

  @Test
  public void testMiscNotCollectedByDefault() throws XMLStreamException {
    XMLReader reader = new DefaultXMLReader("<a><!--x--><b/></a>");
    toRoot(reader);
    reader.next();
    assertTrue(reader.drainMisc().isEmpty());
  }

  @Test
  public void testDoctype() throws XMLStreamException {
    XMLReader reader =
        new DefaultXMLReader(
            "<!DOCTYPE topic PUBLIC \"-//OASIS//DTD DITA Topic//EN\" \"topic.dtd\"><topic/>");
    toRoot(reader);
    MiscNode doctype = reader.getDoctype();
    assertEquals(MiscNode.Kind.DOCTYPE, doctype.getKind());
    assertEquals("topic", doctype.getName());
    assertEquals("-//OASIS//DTD DITA Topic//EN", doctype.getPublicId());
    assertEquals("topic.dtd", doctype.getSystemId());
    assertNull(doctype.getInternalSubset());
  }

  @Test
  public void testNoDoctype() throws XMLStreamException {
    XMLReader reader = new DefaultXMLReader("<topic/>");
    toRoot(reader);
    assertNull(reader.getDoctype());
  }

  @Test
  public void testFragment() throws XMLStreamException {
    XMLReader reader =
        new DefaultXMLReader("<r xmlns:s=\"urn:s\"><s:x a=\"1\"><!--c--> <y/></s:x><z/></r>");
    toRoot(reader);
    reader.next();
    assertEquals("<s:x xmlns:s=\"urn:s\" a=\"1\"><!--c--> <y/></s:x>", reader.nextFragment());
    // the reader ends on the end tag of the fragment, like after any other element
    assertEquals(XMLStreamConstants.END_ELEMENT, reader.peek());
    assertEquals("x", reader.peekNodeName().getLocalPart());
    reader.next();
    assertEquals(XMLStreamConstants.START_ELEMENT, reader.peek());
    assertEquals("z", reader.peekNodeName().getLocalPart());
  }

  @Test
  public void testFragmentDefaultNamespaceAndEscaping() throws XMLStreamException {
    XMLReader reader =
        new DefaultXMLReader(
            "<r><svg xmlns=\"http://www.w3.org/2000/svg\"><t a=\"&lt;&amp;&quot;\">1 &lt; 2</t></svg></r>");
    toRoot(reader);
    reader.next();
    assertEquals(
        "<svg xmlns=\"http://www.w3.org/2000/svg\"><t a=\"&lt;&amp;&quot;\">1 &lt; 2</t></svg>",
        reader.nextFragment());
    assertEquals("svg", reader.peekNodeName().getLocalPart());
    reader.next();
    assertEquals(XMLStreamConstants.END_ELEMENT, reader.peek());
    assertEquals("r", reader.peekNodeName().getLocalPart());
  }

  @Test
  public void testWrites() throws XMLStreamException {
    DefaultXMLWriter writer = new DefaultXMLWriter();
    writer.beginObject("r");
    writer.writeComment("c");
    writer.writeProcessingInstruction("t", "d");
    writer.writeRaw("<x xmlns=\"urn:x\"/>");
    writer.endObject();
    assertEquals(DECLARATION + "<r><!--c--><?t d?><x xmlns=\"urn:x\"/></r>", writer.getOutput());
  }

  @Test
  public void testWriteRawMalformed() throws XMLStreamException {
    DefaultXMLWriter writer = new DefaultXMLWriter();
    writer.beginObject("r");
    try {
      writer.writeRaw("<x>");
      fail("malformed markup must be rejected");
    } catch (XMLStreamException expected) {
      // expected
    }
  }

  @Test
  public void testVerbatimSuppressesPrettyPrint() throws XMLStreamException {
    DefaultXMLWriter writer = new DefaultXMLWriter();
    writer.setIndent("  ");
    writer.beginObject("doc");
    writer.beginObject("p");
    writer.beginVerbatim();
    writer.writeCharacters("a");
    writer.beginObject("b");
    writer.writeCharacters("x");
    writer.endObject();
    writer.endVerbatim();
    writer.endObject();
    writer.endObject();
    assertEquals(DECLARATION + "\n<doc>\n  <p>a<b>x</b></p>\n</doc>", writer.getOutput());
  }

  private static void assertRawRejected(String markup) throws XMLStreamException {
    DefaultXMLWriter writer = new DefaultXMLWriter();
    writer.beginObject("r");
    try {
      writer.writeRaw(markup);
      fail("must be rejected: " + markup);
    } catch (XMLStreamException expected) {
      assertTrue(
          String.valueOf(expected.getMessage()),
          String.valueOf(expected.getMessage()).contains("Not one well-formed element"));
    }
  }

  @Test
  public void testWriteRawRejectsDoctypeWithoutLoadingIt() throws XMLStreamException {
    assertRawRejected("<!DOCTYPE a SYSTEM \"file:///nonexistent/zz.dtd\"><a/>");
  }

  @Test
  public void testWriteRawRejectsDeclarationAndTrailingNodes() throws XMLStreamException {
    assertRawRejected("<?xml version=\"1.0\"?><a/>");
    assertRawRejected("<a/><!--x-->");
  }
}
