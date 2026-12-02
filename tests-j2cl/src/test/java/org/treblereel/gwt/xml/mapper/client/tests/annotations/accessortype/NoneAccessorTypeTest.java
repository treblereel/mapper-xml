/*
 * Copyright © 2020 Treblereel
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
package org.treblereel.gwt.xml.mapper.client.tests.annotations.accessortype;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlElements;
import jakarta.xml.bind.annotation.XmlValue;
import java.util.Arrays;
import java.util.List;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/**
 * With {@code XmlAccessType.NONE} only annotated fields are mapped, and every mapping annotation
 * counts, not just {@code @XmlElement}, {@code @XmlAttribute} and {@code @XmlCData}.
 */
@J2clTestInput(NoneAccessorTypeTest.class)
public class NoneAccessorTypeTest {

  private final NoneAccessorTypeTest_Price_XMLMapperImpl priceMapper =
      NoneAccessorTypeTest_Price_XMLMapperImpl.INSTANCE;
  private final NoneAccessorTypeTest_Order_XMLMapperImpl orderMapper =
      NoneAccessorTypeTest_Order_XMLMapperImpl.INSTANCE;

  @Test
  public void testXmlValueIsRead() throws XMLStreamException {
    Price price = priceMapper.read("<Price currency=\"EUR\">9.99</Price>");
    assertEquals("EUR", price.currency);
    assertEquals("9.99", price.amount);
  }

  @Test
  public void testXmlValueIsWritten() throws XMLStreamException {
    Price price = new Price();
    price.currency = "EUR";
    price.amount = "9.99";
    price.ignored = "ignored";
    String xml = priceMapper.write(price);
    assertTrue(xml, xml.contains(">9.99</Price>"));
    assertFalse(xml, xml.contains("ignored"));
    Price result = priceMapper.read(xml);
    assertEquals("EUR", result.currency);
    assertEquals("9.99", result.amount);
  }

  @Test
  public void testElementWrapperAndElementsAreMapped() throws XMLStreamException {
    Circle circle = new Circle();
    circle.radius = 1;
    Square square = new Square();
    square.side = 2;
    Order order = new Order();
    order.tags = Arrays.asList("a", "b");
    order.shapes = Arrays.asList(circle, square);
    order.ignored = "ignored";

    String xml = orderMapper.write(order);
    assertTrue(xml, xml.contains("<tags>"));
    assertTrue(xml, xml.contains("xsi:type=\"circle\""));
    assertTrue(xml, xml.contains("xsi:type=\"square\""));
    assertFalse(xml, xml.contains("ignored"));

    Order result = orderMapper.read(xml);
    assertEquals(Arrays.asList("a", "b"), result.tags);
    assertEquals(2, result.shapes.size());
    assertEquals(1, ((Circle) result.shapes.get(0)).radius);
    assertEquals(2, ((Square) result.shapes.get(1)).side);
    assertNull(result.ignored);
  }

  @XMLMapper
  @XmlAccessorType(XmlAccessType.NONE)
  public static class Price {
    @XmlAttribute public String currency;
    @XmlValue public String amount;
    public String ignored;
  }

  @XMLMapper
  @XmlAccessorType(XmlAccessType.NONE)
  public static class Order {
    @XmlElementWrapper(name = "tags")
    @XmlElement(name = "tag")
    public List<String> tags;

    @XmlElements({
      @XmlElement(name = "circle", type = Circle.class),
      @XmlElement(name = "square", type = Square.class)
    })
    public List<Shape> shapes;

    public String ignored;
  }

  public interface Shape {}

  public static class Circle implements Shape {
    public int radius;
  }

  public static class Square implements Shape {
    public int side;
  }
}
