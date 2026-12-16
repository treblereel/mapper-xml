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

package org.treblereel.gwt.xml.mapper.client.tests.records;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.util.Arrays;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;
import org.treblereel.gwt.xml.mapper.api.exception.XMLDeserializationException;

/** Records are read into a builder and created by their canonical constructor. */
@J2clTestInput(RecordTest.class)
public class RecordTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  private static final String POINT = DECLARATION + "<point x=\"1\"><why>2</why></point>";

  private static final String PERSON =
      DECLARATION
          + "<person id=\"p1\"><name>John</name><age>30</age><active>true</active>"
          + "<tags><tag>a</tag><tag>b</tag></tags>"
          + "<address zip=\"75001\"><city>Paris</city></address>"
          + "<color>GREEN</color><temperature>21.5</temperature></person>";

  private static final String BOARD =
      DECLARATION
          + "<board>"
          + "<points x=\"1\"><why>2</why></points><points x=\"3\"><why>4</why></points>"
          + "<circle><radius>5</radius></circle><square><side>6</side></square>"
          + "<note lang=\"en\">hello</note>"
          + "<tag id=\"t1\"><label>one</label></tag><tag id=\"t2\"><label>two</label></tag>"
          + "<selected>t2</selected>"
          + "</board>";

  private final Point_XMLMapperImpl points = Point_XMLMapperImpl.INSTANCE;
  private final Person_XMLMapperImpl persons = Person_XMLMapperImpl.INSTANCE;
  private final Board_XMLMapperImpl boards = Board_XMLMapperImpl.INSTANCE;

  private static Person person() {
    return new Person(
        "p1",
        "John",
        30,
        true,
        Arrays.asList("a", "b"),
        new Address("Paris", "75001"),
        Color.GREEN,
        new Celsius("21.5"));
  }

  @Test
  public void testWritePoint() throws XMLStreamException {
    assertEquals(POINT, points.write(new Point(1, 2, "not written")));
  }

  @Test
  public void testReadPoint() throws XMLStreamException {
    // a transient component gets its default value
    assertEquals(new Point(1, 2), points.read(POINT));
  }

  @Test
  public void testCompactConstructorThrows() throws XMLStreamException {
    try {
      points.read("<point x=\"-1\"><why>2</why></point>");
      fail();
    } catch (XMLDeserializationException e) {
      // wrapped, as any exception thrown while a class is read
      assertTrue(e.getCause() instanceof IllegalArgumentException);
      assertTrue(e.getMessage(), e.getMessage().contains("-1"));
    }
  }

  @Test
  public void testWritePerson() throws XMLStreamException {
    assertEquals(PERSON, persons.write(person()));
  }

  @Test
  public void testReadPerson() throws XMLStreamException {
    assertEquals(person(), persons.read(PERSON));
  }

  @Test
  public void testMissingComponentsGetDefaults() throws XMLStreamException {
    Person read = persons.read("<person><name>Ann</name></person>");
    assertEquals(new Person(null, "Ann", null, false, null, null, null, null), read);
  }

  @Test
  public void testNilComponent() throws XMLStreamException {
    Person read =
        persons.read(
            "<person xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">"
                + "<name>Ann</name><age xsi:nil=\"true\"/><active>true</active></person>");
    assertNull(read.age());
    assertTrue(read.active());
  }

  @Test
  public void testKeptAsRead() throws XMLStreamException {
    String xml =
        "<!-- before --><person xmlns:x=\"urn:x\" id=\"p1\"><!-- first -->"
            + "<active>true</active><name>John</name>"
            + "<address zip=\"75001\"><!-- inside --><city>Paris</city></address>"
            + "</person>";
    ElementOrder order = new ElementOrder();
    Person read =
        persons.read(xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
    assertEquals("John", read.name());
    assertEquals(
        DECLARATION + xml,
        persons.write(read, DefaultXMLSerializationContext.builder().keepOrder(order).build()));
  }

  @Test
  public void testWriteBoard() throws XMLStreamException {
    assertEquals(BOARD, boards.write(board()));
  }

  @Test
  public void testReadBoard() throws XMLStreamException {
    Board read = boards.read(BOARD);
    assertEquals(Arrays.asList(new Point(1, 2), new Point(3, 4)), read.points);
    assertEquals(Arrays.asList(new Circle(5), new Square(6)), read.shapes);
    assertEquals(new Note("en", "hello"), read.note);
    assertEquals(Arrays.asList(new Tag("t1", "one"), new Tag("t2", "two")), read.tags);
    // the reference resolves to the record read from the list
    assertSame(read.tags.get(1), read.selected);
  }

  @Test
  public void testRecordsAreValues() throws XMLStreamException {
    Board read = boards.read(BOARD);
    assertFalse(read.points.get(0) == read.points.get(1));
    assertEquals(new Point(1, 2).hashCode(), read.points.get(0).hashCode());
  }

  private static Board board() {
    Board board = new Board();
    board.points = Arrays.asList(new Point(1, 2), new Point(3, 4));
    board.shapes = Arrays.asList(new Circle(5), new Square(6));
    board.note = new Note("en", "hello");
    board.tags = Arrays.asList(new Tag("t1", "one"), new Tag("t2", "two"));
    board.selected = board.tags.get(1);
    return board;
  }
}
