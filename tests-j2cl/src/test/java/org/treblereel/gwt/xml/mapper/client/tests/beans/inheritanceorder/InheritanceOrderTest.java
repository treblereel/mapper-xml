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

import static org.junit.Assert.assertEquals;

import com.google.j2cl.junit.apt.J2clTestInput;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;

/** Properties of a superclass come before the properties of its subclasses, as in JAXB. */
@J2clTestInput(InheritanceOrderTest.class)
public class InheritanceOrderTest {

  private static final String PROLOG = "<?xml version='1.0' encoding='UTF-8'?>";

  @Test
  public void testSuperclassPropertiesFirst() throws XMLStreamException {
    Puppy puppy = new Puppy();
    puppy.name = "Rex";
    puppy.breed = "Beagle";
    puppy.age = 1;

    String xml = PROLOG + "<puppy><name>Rex</name><breed>Beagle</breed><age>1</age></puppy>";
    assertEquals(xml, Puppy_XMLMapperImpl.INSTANCE.write(puppy));
    assertEquals(xml, Puppy_XMLMapperImpl.INSTANCE.write(Puppy_XMLMapperImpl.INSTANCE.read(xml)));
  }

  @Test
  public void testTransientSuperclassPropertiesFirst() throws XMLStreamException {
    Tagged tagged = new Tagged();
    tagged.label = "L";
    tagged.tag = "T";

    String xml = PROLOG + "<tagged><label>L</label><tag>T</tag></tagged>";
    assertEquals(xml, Tagged_XMLMapperImpl.INSTANCE.write(tagged));
    assertEquals(xml, Tagged_XMLMapperImpl.INSTANCE.write(Tagged_XMLMapperImpl.INSTANCE.read(xml)));
  }

  @Test
  public void testPropOrderWins() throws XMLStreamException {
    OrderedDog dog = new OrderedDog();
    dog.name = "Rex";
    dog.breed = "Beagle";
    dog.owner = "Ann";

    String xml =
        PROLOG + "<orderedDog><owner>Ann</owner><breed>Beagle</breed><name>Rex</name></orderedDog>";
    assertEquals(xml, OrderedDog_XMLMapperImpl.INSTANCE.write(dog));
  }
}
