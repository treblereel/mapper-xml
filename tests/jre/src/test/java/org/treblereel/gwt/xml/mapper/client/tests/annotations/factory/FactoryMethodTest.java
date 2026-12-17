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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.factory;

import static org.junit.Assert.assertEquals;

import com.google.j2cl.junit.apt.J2clTestInput;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;

/**
 * @XmlType(factoryClass, factoryMethod) creates the instances when reading, as in JAXB.
 */
@J2clTestInput(FactoryMethodTest.class)
public class FactoryMethodTest {

  private static final String PROLOG = "<?xml version='1.0' encoding='UTF-8'?>";

  @Test
  public void testFactoryMethodOfTheClass() throws XMLStreamException {
    Money money = Money_XMLMapperImpl.INSTANCE.read(PROLOG + "<money><amount>5</amount></money>");

    assertEquals("EUR", money.currency);
    assertEquals(5, money.amount);
  }

  @Test
  public void testFactoryClass() throws XMLStreamException {
    Ticket ticket = Ticket_XMLMapperImpl.INSTANCE.read(PROLOG + "<ticket><note>n</note></ticket>");

    assertEquals("generated", ticket.id);
    assertEquals("n", ticket.note);
  }

  @Test
  public void testWrite() throws XMLStreamException {
    Money money = Money.zero();
    money.amount = 3;

    assertEquals(
        PROLOG + "<money><currency>EUR</currency><amount>3</amount></money>",
        Money_XMLMapperImpl.INSTANCE.write(money));
  }
}
