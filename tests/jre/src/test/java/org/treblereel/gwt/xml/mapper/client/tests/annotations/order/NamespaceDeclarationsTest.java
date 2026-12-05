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
import javax.xml.namespace.QName;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.anyattribute.Item;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.anyattribute.Item_XMLMapperImpl;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.rules.Doc;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.rules.Doc_XMLMapperImpl;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.rules.Part;

/**
 * With the element order kept, namespace declarations and xsi attributes are written where they
 * were read; a prefix of {@code @XmlNs} is declared only where it is used.
 */
@J2clTestInput(NamespaceDeclarationsTest.class)
public class NamespaceDeclarationsTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";
  private static final String XSI = "http://www.w3.org/2001/XMLSchema-instance";

  private final Doc_XMLMapperImpl docs = Doc_XMLMapperImpl.INSTANCE;
  private final Item_XMLMapperImpl items = Item_XMLMapperImpl.INSTANCE;
  private final ElementOrder order = new ElementOrder();

  private Doc readDoc(String xml) throws XMLStreamException {
    return docs.read(xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
  }

  private String write(Doc doc) throws XMLStreamException {
    return docs.write(doc, DefaultXMLSerializationContext.builder().keepOrder(order).build());
  }

  private Item readItem(String xml) throws XMLStreamException {
    return items.read(xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
  }

  private String write(Item item) throws XMLStreamException {
    return items.write(item, DefaultXMLSerializationContext.builder().keepOrder(order).build());
  }

  @Test
  public void testDeclarationsStayWhereTheyWere() throws XMLStreamException {
    String xml =
        "<doc xmlns=\"urn:root\" xmlns:ns1=\"urn:type\" ns1:lang=\"en\">"
            + "<title xmlns=\"urn:type\">T</title>"
            + "<part xmlns=\"urn:type\" xmlns:a=\"urn:a\"><a:name>P</a:name></part></doc>";
    assertEquals(DECLARATION + xml, write(readDoc(xml)));
  }

  @Test
  public void testPrefixOfTheSource() throws XMLStreamException {
    String xml =
        "<doc xmlns=\"urn:root\" xmlns:t=\"urn:type\" t:lang=\"en\">"
            + "<title xmlns=\"urn:type\">T</title></doc>";
    assertEquals(DECLARATION + xml, write(readDoc(xml)));
  }

  @Test
  public void testUnusedDeclarationKept() throws XMLStreamException {
    String xml =
        "<doc xmlns=\"urn:root\" xmlns:x=\"urn:x\"><title xmlns=\"urn:type\">T</title></doc>";
    assertEquals(DECLARATION + xml, write(readDoc(xml)));
  }

  @Test
  public void testNoDeclarationAdded() throws XMLStreamException {
    String xml = "<doc xmlns=\"urn:root\"><title xmlns=\"urn:type\">T</title></doc>";
    assertEquals(DECLARATION + xml, write(readDoc(xml)));
  }

  @Test
  public void testNewElementDeclaresItsPrefix() throws XMLStreamException {
    Doc doc = readDoc("<doc xmlns=\"urn:root\"><title xmlns=\"urn:type\">T</title></doc>");
    doc.part = new Part();
    doc.part.name = "P";
    assertEquals(
        DECLARATION
            + "<doc xmlns=\"urn:root\"><title xmlns=\"urn:type\">T</title>"
            + "<part xmlns=\"urn:type\"><a:name xmlns:a=\"urn:a\">P</a:name></part></doc>",
        write(doc));
  }

  @Test
  public void testWithoutOrder() throws XMLStreamException {
    Doc doc = docs.read("<doc xmlns=\"urn:root\"><title xmlns=\"urn:type\">T</title></doc>");
    assertEquals(
        DECLARATION
            + "<doc xmlns=\"urn:root\" xmlns:a=\"urn:a\"><title xmlns=\"urn:type\">T</title></doc>",
        docs.write(doc));
  }

  @Test
  public void testXsiAttributes() throws XMLStreamException {
    String xml =
        "<item xmlns:xsi=\""
            + XSI
            + "\" id=\"1\" xsi:noNamespaceSchemaLocation=\"item.xsd\""
            + " color=\"red\"><name>n</name></item>";
    Item item = readItem(xml);
    assertEquals(1, item.other.size());
    assertEquals("red", item.other.get(new QName("color")));
    assertEquals(DECLARATION + xml, write(item));
  }

  @Test
  public void testXsiAttributesWithoutOrder() throws XMLStreamException {
    String xml =
        "<item xmlns:xsi=\""
            + XSI
            + "\" id=\"1\" xsi:schemaLocation=\"urn:i item.xsd\""
            + " color=\"red\"><name>n</name></item>";
    assertEquals(
        DECLARATION + "<item id=\"1\" color=\"red\"><name>n</name></item>",
        items.write(items.read(xml)));
  }
}
