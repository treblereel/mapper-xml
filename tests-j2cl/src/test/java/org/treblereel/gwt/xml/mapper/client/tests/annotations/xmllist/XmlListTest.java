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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.xmllist;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;

/**
 * @XmlList maps a collection of simple values to a single whitespace-separated value.
 */
@J2clTestInput(XmlListTest.class)
public class XmlListTest {

  private static final String PROLOG = "<?xml version='1.0' encoding='UTF-8'?>";

  Sample_XMLMapperImpl mapper = Sample_XMLMapperImpl.INSTANCE;

  @Test
  public void testWrite() throws XMLStreamException {
    Sample sample = new Sample();
    sample.tags = new LinkedHashSet<>(Arrays.asList("a", "b"));
    sample.numbers = Arrays.asList(1, 2, 3);
    sample.doubles = Arrays.asList(1.5, 2.25);
    sample.amounts = Arrays.asList(new BigDecimal("1E+3"), new BigDecimal("0.5"));

    assertEquals(
        PROLOG
            + "<sample tags=\"a b\"><numbers>1 2 3</numbers><doubles>1.5 2.25</doubles>"
            + "<amounts>1000 0.5</amounts></sample>",
        mapper.write(sample));
  }

  @Test
  public void testRead() throws XMLStreamException {
    Sample sample =
        mapper.read(
            PROLOG
                + "<sample tags=\"  a   b \"><numbers> 1\n 2\t3 </numbers>"
                + "<doubles>1.5 2.25</doubles><amounts>1000 0.5</amounts></sample>");

    assertEquals(new LinkedHashSet<>(Arrays.asList("a", "b")), sample.tags);
    assertEquals(Arrays.asList(1, 2, 3), sample.numbers);
    assertEquals(Arrays.asList(1.5, 2.25), sample.doubles);
    assertEquals(Arrays.asList(new BigDecimal("1000"), new BigDecimal("0.5")), sample.amounts);
  }

  @Test
  public void testReadEmptyAndMissing() throws XMLStreamException {
    Sample sample = mapper.read(PROLOG + "<sample><numbers></numbers></sample>");

    assertEquals(new ArrayList<Integer>(), sample.numbers);
    assertNull(sample.doubles);
    assertNull(sample.tags);
  }

  @Test
  public void testXmlValue() throws XMLStreamException {
    Values values = new Values();
    values.values = Arrays.asList(7L, 8L);
    String xml = PROLOG + "<values>7 8</values>";

    assertEquals(xml, Values_XMLMapperImpl.INSTANCE.write(values));
    assertEquals(Arrays.asList(7L, 8L), Values_XMLMapperImpl.INSTANCE.read(xml).values);
  }
}
