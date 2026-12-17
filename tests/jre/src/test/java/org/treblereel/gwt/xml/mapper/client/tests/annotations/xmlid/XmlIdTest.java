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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.util.Arrays;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;

/**
 * @XmlIDREF writes the @XmlID of the referenced object and resolves it back when reading.
 */
@J2clTestInput(XmlIdTest.class)
public class XmlIdTest {

  private static final String XML =
      "<?xml version='1.0' encoding='UTF-8'?><company founder=\"e1\"><ceo>e2</ceo>"
          + "<employee id=\"e1\"><name>Ann</name></employee>"
          + "<employee id=\"e2\"><name>Bob</name><manager>e1</manager></employee>"
          + "<board>e1</board><board>e2</board></company>";

  Company_XMLMapperImpl mapper = Company_XMLMapperImpl.INSTANCE;

  @Test
  public void testWrite() throws XMLStreamException {
    Employee ann = new Employee("e1", "Ann");
    Employee bob = new Employee("e2", "Bob");
    bob.manager = ann;
    Company company = new Company();
    company.founder = ann;
    company.ceo = bob;
    company.employees = Arrays.asList(ann, bob);
    company.board = Arrays.asList(ann, bob);

    assertEquals(XML, mapper.write(company));
  }

  @Test
  public void testReadResolvesReferences() throws XMLStreamException {
    Company company = mapper.read(XML);

    Employee ann = company.employees.get(0);
    Employee bob = company.employees.get(1);
    assertEquals("Ann", ann.name);
    assertSame(ann, company.founder);
    assertSame(bob, company.ceo);
    assertSame(ann, bob.manager);
    assertNull(ann.manager);
    assertEquals(2, company.board.size());
    assertSame(ann, company.board.get(0));
    assertSame(bob, company.board.get(1));
  }

  @Test
  public void testUnknownReferenceIsNull() throws XMLStreamException {
    Company company =
        mapper.read(
            "<?xml version='1.0' encoding='UTF-8'?><company><ceo>nobody</ceo>"
                + "<employee id=\"e1\"><name>Ann</name></employee></company>");

    assertNull(company.ceo);
  }
}
