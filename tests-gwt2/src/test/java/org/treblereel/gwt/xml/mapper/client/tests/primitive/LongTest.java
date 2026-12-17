/*
 * Copyright © 2020 Treblereel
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
package org.treblereel.gwt.xml.mapper.client.tests.primitive;

import com.google.gwt.junit.client.GWTTestCase;
import java.util.Objects;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 4/22/20
 */
public class LongTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final String XML_EMPTY =
      "<?xml version='1.0' encoding='UTF-8'?><longType><value/></longType>";
  private static final String XML_TAG_EMPTY =
      "<?xml version='1.0' encoding='UTF-8'?><longType><value></value></longType>";
  private static final String XML_0 =
      "<?xml version='1.0' encoding='UTF-8'?><longType><value>0</value></longType>";
  private static final String XML_17222 =
      "<?xml version='1.0' encoding='UTF-8'?><longType><value>17222</value></longType>";
  private static final String XML__17222 =
      "<?xml version='1.0' encoding='UTF-8'?><longType><value>-17222</value></longType>";

  private LongTest_LongType_XMLMapperImpl mapper = LongTest_LongType_XMLMapperImpl.INSTANCE;

  public void testSerializeValue() throws XMLStreamException {
    LongTest.LongType test = new LongTest.LongType();
    assertEquals(XML_0, mapper.write(test));
    test.setValue(17222l);
    assertEquals(XML_17222, mapper.write(test));
    assertEquals(test, mapper.read(mapper.write(test)));
    test.setValue(-17222l);
    assertEquals(XML__17222, mapper.write(test));
    assertEquals(test, mapper.read(mapper.write(test)));
  }

  public void testDeserializeValue() throws XMLStreamException {
    assertEquals(0, mapper.read(XML_EMPTY).getValue());
    assertEquals(0, mapper.read(XML_0).getValue());
    assertEquals(0, mapper.read(XML_TAG_EMPTY).getValue());
    assertEquals(17222l, mapper.read(XML_17222).getValue());
    assertEquals(-17222l, mapper.read(XML__17222).getValue());
  }

  @XMLMapper
  public static class LongType {

    private long value;

    @Override
    public int hashCode() {
      return Objects.hash(getValue());
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) {
        return true;
      }
      if (!(o instanceof LongType)) {
        return false;
      }
      LongType longType = (LongType) o;
      return getValue() == longType.getValue();
    }

    public long getValue() {
      return value;
    }

    public void setValue(long value) {
      this.value = value;
    }
  }
}
