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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.nillable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.google.j2cl.junit.apt.J2clTestInput;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;

/**
 * @XmlElement(nillable = true) writes xsi:nil for null, and xsi:nil is always read as null.
 */
@J2clTestInput(NillableTest.class)
public class NillableTest {

  private static final String PROLOG = "<?xml version='1.0' encoding='UTF-8'?>";
  private static final String XSI = "xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"";

  Person_XMLMapperImpl mapper = Person_XMLMapperImpl.INSTANCE;

  @Test
  public void testWriteNilForNillableNulls() throws XMLStreamException {
    String xml =
        PROLOG
            + "<person><count>0</count>"
            + "<middleName "
            + XSI
            + " xsi:nil=\"true\"/>"
            + "<age "
            + XSI
            + " xsi:nil=\"true\"/>"
            + "<address "
            + XSI
            + " xsi:nil=\"true\"/>"
            + "</person>";
    assertEquals(xml, mapper.write(new Person()));
  }

  @Test
  public void testWriteValuesWithoutNil() throws XMLStreamException {
    Person person = new Person();
    person.count = 2;
    person.middleName = "J";
    person.age = 40;
    person.address = new Address();
    person.address.city = "Oslo";
    person.nick = "jj";

    String xml =
        PROLOG
            + "<person><count>2</count><middleName>J</middleName><age>40</age>"
            + "<address><city>Oslo</city></address><nick>jj</nick></person>";
    assertEquals(xml, mapper.write(person));
  }

  @Test
  public void testReadNilAsNull() throws XMLStreamException {
    String xml =
        PROLOG
            + "<person "
            + XSI
            + "><count xsi:nil=\"true\"/>"
            + "<middleName xsi:nil=\"true\"/><age xsi:nil=\"true\"/>"
            + "<address xsi:nil=\"true\"><city>ignored</city></address>"
            + "<nick xsi:nil=\"true\"/></person>";
    Person person = mapper.read(xml);
    assertEquals(0, person.count);
    assertNull(person.middleName);
    assertNull(person.age);
    assertNull(person.address);
    assertNull(person.nick);
  }

  @Test
  public void testReadPropertiesAfterNil() throws XMLStreamException {
    String xml =
        PROLOG
            + "<person><middleName "
            + XSI
            + " xsi:nil=\"true\"/><age>7</age>"
            + "<nick>n</nick></person>";
    Person person = mapper.read(xml);
    assertNull(person.middleName);
    assertEquals(Integer.valueOf(7), person.age);
    assertEquals("n", person.nick);
  }
}
