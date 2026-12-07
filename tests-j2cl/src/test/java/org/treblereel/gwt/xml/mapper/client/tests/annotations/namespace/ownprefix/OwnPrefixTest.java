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
package org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.ownprefix;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;

/** A package that declares a prefix for its own namespace writes its elements without it. */
@J2clTestInput(OwnPrefixTest.class)
public class OwnPrefixTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  private final Formula_XMLMapperImpl mapper = Formula_XMLMapperImpl.INSTANCE;

  @Test
  public void testNewBeanHasNoPrefix() throws XMLStreamException {
    Formula formula = new Formula();
    formula.term = "x";
    formula.part = new Part();
    formula.part.v = "1";
    String written = mapper.write(formula);
    // the element declares urn:f as the default namespace: it needs no prefix, nor its children
    assertFalse(written, written.contains("<f:"));
    assertTrue(written, written.contains("xmlns=\"urn:f\""));
    Formula read = mapper.read(written);
    assertEquals("x", read.term);
    assertEquals("1", read.part.v);
  }

  @Test
  public void testKeptAsRead() throws XMLStreamException {
    String xml = "<formula xmlns=\"urn:f\"><term>x</term><part><v>1</v></part></formula>";
    ElementOrder order = new ElementOrder();
    Formula formula =
        mapper.read(xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
    assertEquals(
        DECLARATION + xml,
        mapper.write(formula, DefaultXMLSerializationContext.builder().keepOrder(order).build()));
  }

  @Test
  public void testPrefixedInput() throws XMLStreamException {
    Formula formula = mapper.read("<f:formula xmlns:f=\"urn:f\"><f:term>x</f:term></f:formula>");
    assertEquals("x", formula.term);
    String written = mapper.write(formula);
    assertFalse(written, written.contains("<f:"));
    assertEquals("x", mapper.read(written).term);
  }
}
