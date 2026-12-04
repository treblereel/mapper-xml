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
package org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelements.ns;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.util.ArrayList;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;

/** Element choices are told apart by namespace and local name. */
@J2clTestInput(XmlElementsNamespaceTest.class)
public class XmlElementsNamespaceTest {

  private final Box_XMLMapperImpl mapper = Box_XMLMapperImpl.INSTANCE;

  @Test
  public void testRead() throws XMLStreamException {
    Box box =
        mapper.read(
            "<box><a:item xmlns:a=\"urn:a\"><v>1</v></a:item>"
                + "<b:item xmlns:b=\"urn:b\"><v>2</v></b:item></box>");
    assertEquals(2, box.items.size());
    assertTrue(box.items.get(0) instanceof ItemA);
    assertEquals("1", ((ItemA) box.items.get(0)).v);
    assertTrue(box.items.get(1) instanceof ItemB);
    assertEquals("2", ((ItemB) box.items.get(1)).v);
  }

  @Test
  public void testRoundTrip() throws XMLStreamException {
    Box box = new Box();
    box.items = new ArrayList<>();
    box.items.add(new ItemA("1"));
    box.items.add(new ItemB("2"));
    assertEquals(
        "<?xml version='1.0' encoding='UTF-8'?><box><item xmlns=\"urn:a\"><v xmlns=\"\">1</v></item>"
            + "<item xmlns=\"urn:b\"><v xmlns=\"\">2</v></item></box>",
        mapper.write(box));
    Box read = mapper.read(mapper.write(box));
    assertTrue(read.items.get(0) instanceof ItemA);
    assertEquals("1", ((ItemA) read.items.get(0)).v);
    assertTrue(read.items.get(1) instanceof ItemB);
    assertEquals("2", ((ItemB) read.items.get(1)).v);
  }

  @Test
  public void testNamespaceWithHash() throws XMLStreamException {
    HashBox_XMLMapperImpl hashes = HashBox_XMLMapperImpl.INSTANCE;
    HashBox box = new HashBox();
    box.items = new ArrayList<>();
    HashItem item = new HashItem();
    item.v = "h";
    box.items.add(item);
    box.items.add(new ItemA("a"));
    HashBox read = hashes.read(hashes.write(box));
    assertTrue(read.items.get(0) instanceof HashItem);
    assertEquals("h", ((HashItem) read.items.get(0)).v);
    assertTrue(read.items.get(1) instanceof ItemA);
  }
}
