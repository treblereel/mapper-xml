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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.defaultvalue;

import com.google.gwt.junit.client.GWTTestCase;
import javax.xml.stream.XMLStreamException;

/**
 * @XmlElement(defaultValue) is the value of an element that is present but empty, as in JAXB.
 */
public class DefaultValueTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final String PROLOG = "<?xml version='1.0' encoding='UTF-8'?>";

  Settings_XMLMapperImpl mapper = Settings_XMLMapperImpl.INSTANCE;

  public void testEmptyElementsGetTheDefault() throws XMLStreamException {
    Settings settings = mapper.read(PROLOG + "<settings><name/><size></size><level/></settings>");

    assertEquals("dflt", settings.name);
    assertEquals(Integer.valueOf(42), settings.size);
    assertEquals(7, settings.level);
  }

  public void testMissingElementsDoNotGetTheDefault() throws XMLStreamException {
    Settings settings = mapper.read(PROLOG + "<settings/>");

    assertNull(settings.name);
    assertNull(settings.size);
    assertEquals(0, settings.level);
  }

  public void testValuesWin() throws XMLStreamException {
    Settings settings =
        mapper.read(PROLOG + "<settings><name>x</name><size>1</size><level>2</level></settings>");

    assertEquals("x", settings.name);
    assertEquals(Integer.valueOf(1), settings.size);
    assertEquals(2, settings.level);
  }

  public void testWriteIsNotAffected() throws XMLStreamException {
    assertEquals(PROLOG + "<settings><level>0</level></settings>", mapper.write(new Settings()));
  }
}
