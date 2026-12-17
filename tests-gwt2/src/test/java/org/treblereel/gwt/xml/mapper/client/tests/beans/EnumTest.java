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
package org.treblereel.gwt.xml.mapper.client.tests.beans;

import com.google.gwt.junit.client.GWTTestCase;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 3/26/20
 */
public class EnumTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  EnumBean_XMLMapperImpl mapper = EnumBean_XMLMapperImpl.INSTANCE;

  public void testDeserializeValue() throws XMLStreamException {
    assertEquals(
        EnumBean.Enums.ONE,
        mapper
            .read("<?xml version='1.0' encoding='UTF-8'?><enumBean><val>1</val></enumBean>")
            .getVal());
    assertEquals(
        null,
        mapper
            .INSTANCE
            .read(
                "<?xml version='1.0' encoding='UTF-8'?><enumBean><val>UNKNOWN</val></enumBean>",
                DefaultXMLDeserializationContext.builder()
                    .readUnknownEnumValuesAsNull(true)
                    .build())
            .getVal());
  }

  public void testSerializeValue() throws XMLStreamException {
    EnumBean test = new EnumBean();
    test.setVal(EnumBean.Enums.ONE);
    assertEquals(
        "<?xml version='1.0' encoding='UTF-8'?><enumBean><val>1</val></enumBean>",
        mapper.write(test));
    assertEquals(test, mapper.read(mapper.write(test)));

    test.setVal(EnumBean.Enums.TWO);
    assertEquals(
        "<?xml version='1.0' encoding='UTF-8'?><enumBean><val>TWO</val></enumBean>",
        mapper.write(test));
    assertEquals(test, mapper.read(mapper.write(test)));

    test.setVal(EnumBean.Enums.THREE);
    assertEquals(
        "<?xml version='1.0' encoding='UTF-8'?><enumBean><val>_three</val></enumBean>",
        mapper.write(test));
    assertEquals(test, mapper.read(mapper.write(test)));
  }
}
