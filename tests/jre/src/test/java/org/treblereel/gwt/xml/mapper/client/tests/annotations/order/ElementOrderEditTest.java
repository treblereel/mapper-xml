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

import com.google.j2cl.junit.apt.J2clTestInput;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;

/** Edits of the model keep the recorded order of everything they do not touch. */
@J2clTestInput(ElementOrderEditTest.class)
public class ElementOrderEditTest {

  private static final String NIL =
      "<due xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:nil=\"true\"/>";

  private final Task_XMLMapperImpl mapper = Task_XMLMapperImpl.INSTANCE;
  private final ElementOrder order = new ElementOrder();

  private Task read() throws XMLStreamException {
    return mapper.read(
        OrderSamples.SOURCE, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
  }

  private String write(Task task) throws XMLStreamException {
    return mapper.write(task, DefaultXMLSerializationContext.builder().keepOrder(order).build());
  }

  private static String source(String from, String to) {
    return OrderSamples.SOURCE.replace(from, to);
  }

  @Test
  public void testChangedValue() throws XMLStreamException {
    Task task = read();
    task.title = "T2";
    assertEquals(source("<title>T</title>", "<title>T2</title>"), write(task));
  }

  @Test
  public void testAddedItem() throws XMLStreamException {
    Task task = read();
    task.alias.add("a3");
    assertEquals(source("<alias>a2</alias>", "<alias>a2</alias><alias>a3</alias>"), write(task));
  }

  @Test
  public void testRemovedItem() throws XMLStreamException {
    Task task = read();
    task.alias.remove(0);
    assertEquals(
        source(
            "<alias>a1</alias><phone>p1</phone><alias>a2</alias>",
            "<alias>a2</alias><phone>p1</phone>"),
        write(task));
  }

  @Test
  public void testPropertySetAfterReading() throws XMLStreamException {
    Task task = read();
    task.comment = "C";
    assertEquals(source("<owner>O</owner>", "<comment>C</comment><owner>O</owner>"), write(task));
  }

  @Test
  public void testNilPropertyGetsAValue() throws XMLStreamException {
    Task task = read();
    task.due = "D";
    assertEquals(source(NIL, "<due>D</due>"), write(task));
  }

  @Test
  public void testReplacedNestedInstance() throws XMLStreamException {
    Task task = read();
    task.step = new Step();
    task.step.a = "A";
    task.step.b = "B";
    assertEquals(
        source("<step><a>A</a><b>B</b></step>", "<step><b>B</b><a>A</a></step>"), write(task));
  }

  @Test
  public void testAddedBeanItem() throws XMLStreamException {
    Task task = read();
    Step step = new Step();
    step.b = "B3";
    step.a = "A3";
    task.steps.add(step);
    assertEquals(
        source("</steps></task>", "</steps><steps><b>B3</b><a>A3</a></steps></task>"), write(task));
  }

  @Test
  public void testSecondRead() throws XMLStreamException {
    read();
    Task second = read();
    assertEquals(OrderSamples.SOURCE, write(second));
  }

  @Test
  public void testOrderWithoutEntries() throws XMLStreamException {
    Task task = mapper.read(OrderSamples.SOURCE);
    assertEquals(OrderSamples.FIELD_ORDER, write(task));
  }

  @Test
  public void testAdapterKeepsOnlyItsPlace() throws XMLStreamException {
    String prolog = "<?xml version='1.0' encoding='UTF-8'?>";
    Shape_XMLMapperImpl shapes = Shape_XMLMapperImpl.INSTANCE;
    Shape shape =
        shapes.read(
            prolog
                + "<shape><color>c</color><point><x>1</x><y>2</y></point><label>l</label></shape>",
            DefaultXMLDeserializationContext.builder().recordOrder(order).build());

    assertEquals(
        prolog + "<shape><color>c</color><point><y>2</y><x>1</x></point><label>l</label></shape>",
        shapes.write(shape, DefaultXMLSerializationContext.builder().keepOrder(order).build()));
  }

  @Test
  public void testWithPrettyPrint() throws XMLStreamException {
    Task task = read();
    assertEquals(
        OrderSamples.PRETTY,
        mapper.write(
            task,
            DefaultXMLSerializationContext.builder().keepOrder(order).prettyPrint(true).build()));
  }

  @Test
  public void testCollectionSetToNullWithSerializeNulls() throws XMLStreamException {
    Task task = read();
    task.alias = null;
    String written =
        mapper.write(
            task,
            DefaultXMLSerializationContext.builder().keepOrder(order).serializeNulls(true).build());
    // a null collection is written once, where its first item was
    assertTrue(written, written.contains("<title>T</title><alias/><phone>p1</phone><codes>"));
  }
}
