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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelementref.defaults;

import com.google.gwt.junit.client.GWTTestCase;
import java.util.Arrays;
import javax.xml.stream.XMLStreamException;

public class ElementRefDefaultsTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final String XML =
      "<?xml version='1.0' encoding='UTF-8'?><shelter>"
          + "<kitten><name>K</name></kitten><hound><name>H</name></hound></shelter>";

  public void testWriteAndRead() throws XMLStreamException {
    Kitten kitten = new Kitten();
    kitten.name = "K";
    Hound hound = new Hound();
    hound.name = "H";
    Shelter shelter = new Shelter();
    shelter.pets = Arrays.asList(kitten, hound);

    assertEquals(XML, Shelter_XMLMapperImpl.INSTANCE.write(shelter));

    Shelter read = Shelter_XMLMapperImpl.INSTANCE.read(XML);
    assertEquals(2, read.pets.size());
    assertTrue(read.pets.get(0) instanceof Kitten);
    assertEquals("H", read.pets.get(1).name);
  }
}
