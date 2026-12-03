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

/** Writing with keepOrder follows the order recorded when reading. */
@J2clTestInput(ElementOrderWriteTest.class)
public class ElementOrderWriteTest {

  private final Task_XMLMapperImpl mapper = Task_XMLMapperImpl.INSTANCE;

  @Test
  public void testRoundTripKeepsTheOrder() throws XMLStreamException {
    ElementOrder order = new ElementOrder();
    Task task =
        mapper.read(
            OrderSamples.SOURCE,
            DefaultXMLDeserializationContext.builder().recordOrder(order).build());

    assertEquals(
        OrderSamples.SOURCE,
        mapper.write(task, DefaultXMLSerializationContext.builder().keepOrder(order).build()));
  }

  @Test
  public void testWithoutOrderUsesFieldOrder() throws XMLStreamException {
    assertEquals(OrderSamples.FIELD_ORDER, mapper.write(mapper.read(OrderSamples.SOURCE)));
  }
}
