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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.anyattribute;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.util.LinkedHashMap;
import javax.xml.namespace.QName;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;

/**
 * @XmlAnyAttribute keeps the attributes that no other property maps, as in JAXB.
 */
@J2clTestInput(AnyAttributeTest.class)
public class AnyAttributeTest {

  private static final String PROLOG = "<?xml version='1.0' encoding='UTF-8'?>";

  Item_XMLMapperImpl mapper = Item_XMLMapperImpl.INSTANCE;

  @Test
  public void testReadUnmappedAttributes() throws XMLStreamException {
    Item item =
        mapper.read(
            PROLOG
                + "<item xmlns:x=\"urn:x\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\""
                + " id=\"1\" color=\"red\" x:size=\"L\" xsi:foo=\"bar\"><name>n</name></item>");

    assertEquals("1", item.id);
    assertEquals("n", item.name);
    // namespace declarations and xsi attributes are left out
    assertEquals(2, item.other.size());
    assertEquals("red", item.other.get(new QName("color")));
    assertEquals("L", item.other.get(new QName("urn:x", "size")));
  }

  @Test
  public void testNoUnmappedAttributes() throws XMLStreamException {
    assertNull(mapper.read(PROLOG + "<item id=\"1\"><name>n</name></item>").other);
  }

  @Test
  public void testWrite() throws XMLStreamException {
    Item item = new Item();
    item.id = "2";
    item.name = "m";
    item.other = new LinkedHashMap<>();
    item.other.put(new QName("color"), "blue");
    item.other.put(new QName("urn:x", "size"), "S");
    item.other.put(new QName("urn:y", "k", "yy"), "v");

    assertEquals(
        PROLOG
            + "<item id=\"2\" color=\"blue\" xmlns:ns1=\"urn:x\" ns1:size=\"S\""
            + " xmlns:yy=\"urn:y\" yy:k=\"v\"><name>m</name></item>",
        mapper.write(item));
  }
}
