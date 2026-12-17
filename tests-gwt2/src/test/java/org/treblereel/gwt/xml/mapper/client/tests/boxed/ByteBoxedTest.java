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
package org.treblereel.gwt.xml.mapper.client.tests.boxed;

import com.google.gwt.junit.client.GWTTestCase;
import java.util.Objects;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 4/22/20
 */
public class ByteBoxedTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final String XML_0 = "<?xml version='1.0' encoding='UTF-8'?><byteType/>";
  private static final String XML_123 =
      "<?xml version='1.0' encoding='UTF-8'?><byteType><check>123</check></byteType>";
  private static final String XML_22 =
      "<?xml version='1.0' encoding='UTF-8'?><byteType><check>-22</check></byteType>";

  private ByteBoxedTest_ByteType_XMLMapperImpl mapper =
      ByteBoxedTest_ByteType_XMLMapperImpl.INSTANCE;

  public void testSerializeValue() throws XMLStreamException {
    ByteType test = new ByteType();
    assertEquals(XML_0, mapper.write(test));
    test.setCheck((byte) 123);
    assertEquals(XML_123, mapper.write(test));
    assertEquals(test, mapper.read(mapper.write(test)));
    test.setCheck((byte) -22);
    assertEquals(XML_22, mapper.write(test));
    assertEquals(test, mapper.read(mapper.write(test)));
  }

  public void testDeserializeValue() throws XMLStreamException {
    assertNull(mapper.read(XML_0).getCheck());
    assertEquals(Byte.valueOf((byte) 123), mapper.read(XML_123).getCheck());
    assertEquals(Byte.valueOf((byte) -22), mapper.read(XML_22).getCheck());
  }

  @XMLMapper
  public static class ByteType {

    private Byte check;

    @Override
    public int hashCode() {
      return Objects.hash(getCheck());
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) {
        return true;
      }
      if (!(o instanceof ByteType)) {
        return false;
      }
      ByteType byteType = (ByteType) o;
      return getCheck() == byteType.getCheck();
    }

    public Byte getCheck() {
      return check;
    }

    public void setCheck(Byte check) {
      this.check = check;
    }
  }
}
