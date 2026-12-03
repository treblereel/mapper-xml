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
import static org.junit.Assert.assertTrue;

import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;

/**
 * Recording and keeping the order grow linearly with the number of children of a bean. JVM only:
 * the bound is about time, which the browser test runners do not measure reliably.
 */
public class ElementOrderSizeTest {

  private static final int ITEMS = 50000;

  @Test
  public void testLargeListRoundTrip() throws XMLStreamException {
    StringBuilder source =
        new StringBuilder(
            "<?xml version='1.0' encoding='UTF-8'?><task><due"
                + " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:nil=\"true\"/>");
    for (int i = 0; i < ITEMS; i++) {
      source.append("<alias>a").append(i).append("</alias>");
      if (i == ITEMS / 2) {
        source.append("<phone>p</phone>");
      }
    }
    String xml = source.append("</task>").toString();
    Task_XMLMapperImpl mapper = Task_XMLMapperImpl.INSTANCE;
    mapper.write(mapper.read(xml)); // warm up

    long start = System.currentTimeMillis();
    ElementOrder order = new ElementOrder();
    Task task =
        mapper.read(xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
    String written =
        mapper.write(task, DefaultXMLSerializationContext.builder().keepOrder(order).build());
    long elapsed = System.currentTimeMillis() - start;

    assertEquals(xml, written);
    assertTrue("took " + elapsed + " ms", elapsed < 1500);
  }
}
