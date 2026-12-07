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
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;

/** Writing with keepOrder follows the order recorded when reading. */
public class ElementOrderWriteTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private final Task_XMLMapperImpl mapper = Task_XMLMapperImpl.INSTANCE;

  public void testRoundTripKeepsTheOrder() throws XMLStreamException {
    ElementOrder order = new ElementOrder();
    Task task =
        mapper.read(
            OrderSamples.asReadByHtmlUnit(OrderSamples.SOURCE),
            DefaultXMLDeserializationContext.builder().recordOrder(order).build());

    assertEquals(
        OrderSamples.asReadByHtmlUnit(OrderSamples.SOURCE),
        mapper.write(task, DefaultXMLSerializationContext.builder().keepOrder(order).build()));
  }

  public void testWithoutOrderUsesFieldOrder() throws XMLStreamException {
    assertEquals(OrderSamples.FIELD_ORDER, mapper.write(mapper.read(OrderSamples.SOURCE)));
  }
}
