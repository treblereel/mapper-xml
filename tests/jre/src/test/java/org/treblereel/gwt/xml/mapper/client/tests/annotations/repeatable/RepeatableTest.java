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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.repeatable;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.util.Arrays;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelementref.JarTask;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelementref.JavacTask;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelements.Square;

/** Repeatable annotations act as their containers; hexBinary goes through HexBinaryAdapter. */
@J2clTestInput(RepeatableTest.class)
public class RepeatableTest {

  private static final String XML =
      "<?xml version='1.0' encoding='UTF-8'?><parcel>"
          + "<square xmlns=\"urn:sq\"><side xmlns=\"\">4</side></square>"
          + "<jar><firstName>a</firstName></jar><javac/>"
          + "<length>12</length><weight>300</weight>"
          + "<checksum>0001ABFF</checksum>"
          + "</parcel>";

  private static Parcel parcel() {
    Parcel parcel = new Parcel();
    parcel.shape = new Square(4);
    JarTask jar = new JarTask();
    jar.setFirstName("a");
    parcel.tasks = Arrays.asList(jar, new JavacTask());
    parcel.length = new Meters("12");
    parcel.weight = new Grams("300");
    parcel.checksum = new byte[] {0, 1, (byte) 0xAB, (byte) 0xFF};
    return parcel;
  }

  @Test
  public void testWrite() throws XMLStreamException {
    assertEquals(XML, Parcel_XMLMapperImpl.INSTANCE.write(parcel()));
  }

  @Test
  public void testRead() throws XMLStreamException {
    Parcel parcel = Parcel_XMLMapperImpl.INSTANCE.read(XML);

    assertEquals(4, ((Square) parcel.shape).side);
    assertEquals(2, parcel.tasks.size());
    assertEquals("a", ((JarTask) parcel.tasks.get(0)).getFirstName());
    assertTrue(parcel.tasks.get(1) instanceof JavacTask);
    assertEquals("12", parcel.length.getValue());
    assertEquals("300", parcel.weight.getValue());
    assertArrayEquals(new byte[] {0, 1, (byte) 0xAB, (byte) 0xFF}, parcel.checksum);
  }
}
