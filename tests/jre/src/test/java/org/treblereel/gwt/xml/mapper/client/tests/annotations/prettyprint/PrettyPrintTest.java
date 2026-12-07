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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.prettyprint;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.math.BigDecimal;
import java.util.Arrays;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLSerializationContext;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.prettyprint.ns.Doc;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.prettyprint.ns.Doc_XMLMapperImpl;

/** With pretty print on, each child element is on its own line, indented by its depth. */
@J2clTestInput(PrettyPrintTest.class)
public class PrettyPrintTest {

  private static final String FULL =
      "<?xml version='1.0' encoding='UTF-8'?>\n"
          + "<person id=\"1\">\n"
          + "  <name>Ann</name>\n"
          + "  <middle xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:nil=\"true\"/>\n"
          + "  <home>\n"
          + "    <city>Oslo</city>\n"
          + "  </home>\n"
          + "  <alias>A</alias>\n"
          + "  <alias>B</alias>\n"
          + "  <tags>\n"
          + "    <tag>a</tag>\n"
          + "    <tag>b</tag>\n"
          + "  </tags>\n"
          + "  <price currency=\"EUR\">1.5</price>\n"
          + "  <note><![CDATA[x < y]]></note>\n"
          + "</person>";

  private final Person_XMLMapperImpl mapper = Person_XMLMapperImpl.INSTANCE;

  private static XMLSerializationContext pretty() {
    return DefaultXMLSerializationContext.builder().prettyPrint(true).build();
  }

  private static Person person() {
    Person person = new Person();
    person.id = "1";
    person.name = "Ann";
    person.home = new Address();
    person.home.city = "Oslo";
    person.alias = Arrays.asList("A", "B");
    person.tag = Arrays.asList("a", "b");
    person.price = new Money();
    person.price.currency = "EUR";
    person.price.amount = new BigDecimal("1.5");
    person.note = "x < y";
    return person;
  }

  @Test
  public void testFullDocument() throws XMLStreamException {
    assertEquals(FULL, mapper.write(person(), pretty()));
  }

  @Test
  public void testOffByDefault() throws XMLStreamException {
    assertEquals(FULL.replaceAll("\n *", ""), mapper.write(person()));
  }

  @Test
  public void testReadBack() throws XMLStreamException {
    assertEquals(FULL, mapper.write(mapper.read(FULL), pretty()));
  }

  @Test
  public void testCustomIndent() throws XMLStreamException {
    XMLSerializationContext tabs =
        DefaultXMLSerializationContext.builder().prettyPrint(true).indent("\t").build();

    assertEquals(FULL.replace("  ", "\t"), mapper.write(person(), tabs));
  }

  @Test
  public void testEmptyChild() throws XMLStreamException {
    Person person = new Person();
    person.id = "2";
    person.home = new Address();

    assertEquals(
        "<?xml version='1.0' encoding='UTF-8'?>\n<person id=\"2\">\n"
            + "  <middle xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:nil=\"true\"/>\n"
            + "  <home/>\n</person>",
        mapper.write(person, pretty()));
  }

  @Test
  public void testNamespacedDocument() throws XMLStreamException {
    Doc doc = new Doc();
    doc.title = "T";

    assertEquals(
        "<?xml version='1.0' encoding='UTF-8'?>\n<doc xmlns=\"urn:d\">\n  <title>T</title>\n</doc>",
        Doc_XMLMapperImpl.INSTANCE.write(doc, pretty()));
  }

  @Test
  public void testIndentMustBeWhitespace() {
    // anything else would be added as text to every element that has child elements
    for (String indent : new String[] {"--", "\n", null}) {
      try {
        DefaultXMLSerializationContext.builder().indent(indent);
        fail("indent " + indent + " must be rejected");
      } catch (IllegalArgumentException expected) {
        // expected
      }
    }
  }
}
