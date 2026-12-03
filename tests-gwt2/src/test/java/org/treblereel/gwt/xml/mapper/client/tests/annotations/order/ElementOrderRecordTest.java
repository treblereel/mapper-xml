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
import java.util.List;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;

/** Reading with recordOrder remembers, for each bean, the order of its elements and attributes. */
public class ElementOrderRecordTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private final Task_XMLMapperImpl mapper = Task_XMLMapperImpl.INSTANCE;

  private static String describe(List<ElementOrder.Entry> entries) {
    StringBuilder result = new StringBuilder();
    for (ElementOrder.Entry entry : entries) {
      if (result.length() > 0) {
        result.append(' ');
      }
      result.append(entry.getProperty()).append(':').append(entry.getIndex());
    }
    return result.toString();
  }

  public void testRecordsElementsAndAttributes() throws XMLStreamException {
    ElementOrder order = new ElementOrder();
    Task task =
        mapper.read(
            OrderSamples.SOURCE,
            DefaultXMLDeserializationContext.builder().recordOrder(order).build());

    // HtmlUnit's DOM lists the attributes as id, name; see OrderSamples.asReadByHtmlUnit
    assertEquals(Arrays.asList("id", "name"), order.attributesOf(task));
    assertEquals(
        "owner:0 step:0 title:0 alias:0 phone:0 alias:1 codes:0 codes:1 due:0 items:0 items:1"
            + " tag:0 steps:0 steps:1",
        describe(order.elementsOf(task)));
    assertEquals("a:0 b:0", describe(order.elementsOf(task.step)));
    assertEquals("b:0 a:0", describe(order.elementsOf(task.steps.get(1))));
  }

  public void testNothingRecordedWithoutTheOption() throws XMLStreamException {
    ElementOrder order = new ElementOrder();
    Task task = mapper.read(OrderSamples.SOURCE);

    assertNull(order.elementsOf(task));
  }
}
