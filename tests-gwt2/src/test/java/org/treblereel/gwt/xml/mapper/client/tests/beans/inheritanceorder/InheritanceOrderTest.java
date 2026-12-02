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

package org.treblereel.gwt.xml.mapper.client.tests.beans.inheritanceorder;

import com.google.gwt.junit.client.GWTTestCase;
import javax.xml.stream.XMLStreamException;

/** Properties of a superclass come before the properties of its subclasses, as in JAXB. */
public class InheritanceOrderTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final String PROLOG = "<?xml version='1.0' encoding='UTF-8'?>";

  public void testSuperclassPropertiesFirst() throws XMLStreamException {
    Puppy puppy = new Puppy();
    puppy.name = "Rex";
    puppy.breed = "Beagle";
    puppy.age = 1;

    String xml = PROLOG + "<Puppy><name>Rex</name><breed>Beagle</breed><age>1</age></Puppy>";
    assertEquals(xml, Puppy_XMLMapperImpl.INSTANCE.write(puppy));
    assertEquals(xml, Puppy_XMLMapperImpl.INSTANCE.write(Puppy_XMLMapperImpl.INSTANCE.read(xml)));
  }

  public void testTransientSuperclassPropertiesFirst() throws XMLStreamException {
    Tagged tagged = new Tagged();
    tagged.label = "L";
    tagged.tag = "T";

    String xml = PROLOG + "<Tagged><label>L</label><tag>T</tag></Tagged>";
    assertEquals(xml, Tagged_XMLMapperImpl.INSTANCE.write(tagged));
    assertEquals(xml, Tagged_XMLMapperImpl.INSTANCE.write(Tagged_XMLMapperImpl.INSTANCE.read(xml)));
  }

  public void testPropOrderWins() throws XMLStreamException {
    OrderedDog dog = new OrderedDog();
    dog.name = "Rex";
    dog.breed = "Beagle";
    dog.owner = "Ann";

    String xml =
        PROLOG + "<OrderedDog><owner>Ann</owner><breed>Beagle</breed><name>Rex</name></OrderedDog>";
    assertEquals(xml, OrderedDog_XMLMapperImpl.INSTANCE.write(dog));
  }
}
