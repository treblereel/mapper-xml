/*
 * Copyright © 2021 Treblereel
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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlvalue;

import com.google.gwt.junit.client.GWTTestCase;
import javax.xml.stream.XMLStreamException;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 7/11/21
 */
public class EventTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final Event_XMLMapperImpl mapper = Event_XMLMapperImpl.INSTANCE;
  private static final String XML =
      "<?xml version='1.0' encoding='UTF-8'?><event type=\"setType\" gender=\"setGender\">setDescription</event>";

  public void testSerializeValue() throws XMLStreamException {
    Event test = new Event();
    test.setType("setType");
    test.setGender("setGender");
    test.setDescription("setDescription");
    test.setDescription2("setDescription2");
    String result = mapper.write(test);
    assertEquals(XML, result);
  }

  public void testDeserializeValue() throws XMLStreamException {
    Event test = new Event();
    test.setType("setType");
    test.setGender("setGender");
    test.setDescription("setDescription");
    test.setDescription2("setDescription2");

    Event result = mapper.read(XML);
    assertEquals(XML, mapper.write(result));
    assertEquals(test, result);
  }
}
