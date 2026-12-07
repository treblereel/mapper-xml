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
package org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelements.subtype;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.util.ArrayList;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;

/** An element choice picks the most specific alternative a value is an instance of. */
@J2clTestInput(XmlElementsSubtypeTest.class)
public class XmlElementsSubtypeTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  private final Zoo_XMLMapperImpl mapper = Zoo_XMLMapperImpl.INSTANCE;

  private static Animal animal(String name) {
    Animal animal = new Animal();
    animal.name = name;
    return animal;
  }

  private static Cat cat(String name) {
    Cat cat = new Cat();
    cat.name = name;
    return cat;
  }

  @Test
  public void testExactClasses() throws XMLStreamException {
    Zoo zoo = new Zoo();
    zoo.animals = new ArrayList<>();
    zoo.animals.add(animal("a"));
    zoo.animals.add(cat("c"));
    assertEquals(
        DECLARATION
            + "<zoo><animal><name>a</name></animal><cat><name>c</name><indoor>false</indoor></cat></zoo>",
        mapper.write(zoo));
  }

  @Test
  public void testMostSpecificWins() throws XMLStreamException {
    Zoo zoo = new Zoo();
    zoo.animals = new ArrayList<>();
    zoo.animals.add(cat("c"));
    assertTrue(mapper.write(zoo).contains("<cat><name>c</name>"));
  }

  @Test
  public void testSubclassOfAlternative() throws XMLStreamException {
    Lion lion = new Lion();
    lion.name = "l";
    lion.pride = 3;
    Zoo zoo = new Zoo();
    zoo.animals = new ArrayList<>();
    zoo.animals.add(lion);
    String xml = mapper.write(zoo);
    assertEquals(
        DECLARATION
            + "<zoo><cat xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:type=\"Lion\">"
            + "<name>l</name><indoor>false</indoor><pride>3</pride></cat></zoo>",
        xml);
    Zoo read = mapper.read(xml);
    assertTrue(read.animals.get(0) instanceof Lion);
    assertEquals(3, ((Lion) read.animals.get(0)).pride);
    assertEquals("l", read.animals.get(0).name);
  }

  @Test
  public void testUnlistedSubclassKeepsTodaysOutput() throws XMLStreamException {
    Mouse mouse = new Mouse();
    mouse.name = "m";
    mouse.hole = "h";
    Zoo zoo = new Zoo();
    zoo.mouse = mouse;
    assertEquals(
        DECLARATION + "<zoo><mouse><name>m</name><hole>h</hole></mouse></zoo>", mapper.write(zoo));
  }

  @Test
  public void testUnlistedSubclassInTheChoice() throws XMLStreamException {
    Mouse mouse = new Mouse();
    mouse.name = "m";
    mouse.hole = "h";
    Zoo zoo = new Zoo();
    zoo.animals = new ArrayList<>();
    zoo.animals.add(mouse);
    // no alternative matches Mouse: today's fallback, the declared type's serializer
    assertEquals(
        "<?xml version='1.0' encoding='UTF-8'?><zoo><animals><name>m</name></animals></zoo>",
        mapper.write(zoo));
  }

  @Test
  public void testSingleChoiceWithDifferentClasses() throws XMLStreamException {
    Zoo first = new Zoo();
    first.pet = animal("a");
    Zoo second = new Zoo();
    second.pet = cat("c");
    assertEquals(DECLARATION + "<zoo><pet><name>a</name></pet></zoo>", mapper.write(first));
    assertEquals(
        DECLARATION + "<zoo><kitten><name>c</name><indoor>false</indoor></kitten></zoo>",
        mapper.write(second));
  }
}
