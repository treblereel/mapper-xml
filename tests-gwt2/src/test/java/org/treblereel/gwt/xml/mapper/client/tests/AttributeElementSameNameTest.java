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
package org.treblereel.gwt.xml.mapper.client.tests;

import com.google.gwt.junit.client.GWTTestCase;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/**
 * An attribute and a child element may share a local name; each must be read into its own field.
 */
public class AttributeElementSameNameTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private final AttributeElementSameNameTest_Dup_XMLMapperImpl mapper =
      AttributeElementSameNameTest_Dup_XMLMapperImpl.INSTANCE;

  public void testReadAttributeAndElement() throws XMLStreamException {
    Dup dup = mapper.read("<Dup id=\"A\"><id>E</id></Dup>");
    assertEquals("A", dup.attrId);
    assertEquals("E", dup.elemId);
  }

  public void testReadElementOnly() throws XMLStreamException {
    Dup dup = mapper.read("<Dup><id>E</id></Dup>");
    assertNull(dup.attrId);
    assertEquals("E", dup.elemId);
  }

  public void testReadAttributeOnly() throws XMLStreamException {
    Dup dup = mapper.read("<Dup id=\"A\"/>");
    assertEquals("A", dup.attrId);
    assertNull(dup.elemId);
  }

  public void testRoundTrip() throws XMLStreamException {
    Dup dup = new Dup();
    dup.attrId = "A";
    dup.elemId = "E";
    Dup result = mapper.read(mapper.write(dup));
    assertEquals("A", result.attrId);
    assertEquals("E", result.elemId);
  }

  @XMLMapper
  public static class Dup {
    @XmlAttribute(name = "id")
    public String attrId;

    @XmlElement(name = "id")
    public String elemId;
  }
}
