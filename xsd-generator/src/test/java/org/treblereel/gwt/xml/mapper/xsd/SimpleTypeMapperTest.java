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
package org.treblereel.gwt.xml.mapper.xsd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.treblereel.gwt.xml.mapper.xsd.Models.collect;
import static org.treblereel.gwt.xml.mapper.xsd.Models.property;
import static org.treblereel.gwt.xml.mapper.xsd.Models.type;
import static org.treblereel.gwt.xml.mapper.xsd.Models.typeName;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;

class SimpleTypeMapperTest {

  private static GeneratorModel model(GeneratorOptions.SimpleTypeMode mode) {
    return collect(
        GeneratorOptions.builder().namespacePackage("urn:s", "com.s").simpleTypes(mode),
        "xsd/classes/simple.xsd");
  }

  @Test
  void typed() {
    GeneratorModel model = model(GeneratorOptions.SimpleTypeMode.TYPED);
    JavaClass values = type(model, "Values");
    Map<String, String> expected = new LinkedHashMap<>();
    expected.put("string", "java.lang.String");
    expected.put("token", "java.lang.String");
    expected.put("uri", "java.lang.String");
    expected.put("qname", "java.lang.String");
    expected.put("nmtokens", "java.util.List<java.lang.String>");
    expected.put("flag", "boolean");
    expected.put("optionalFlag", "java.lang.Boolean");
    expected.put("b", "byte");
    expected.put("s", "short");
    expected.put("i", "int");
    expected.put("optionalInt", "java.lang.Integer");
    expected.put("l", "long");
    expected.put("ub", "short");
    expected.put("us", "int");
    expected.put("ui", "long");
    expected.put("ul", "java.math.BigInteger");
    expected.put("integer", "java.math.BigInteger");
    expected.put("positive", "java.math.BigInteger");
    expected.put("decimal", "java.math.BigDecimal");
    expected.put("f", "float");
    expected.put("d", "double");
    expected.put("base64", "byte[]");
    expected.put("hex", "java.lang.String");
    expected.put("date", "java.lang.String");
    expected.put("dateTime", "java.lang.String");
    expected.put("duration", "java.lang.String");
    expected.put("odd", "com.s.Odd");
    expected.put("intEnum", "java.lang.Integer");
    expected.put("ints", "java.util.List<java.lang.Integer>");
    expected.put("dates", "java.util.List<java.lang.String>");
    expected.put("either", "java.lang.String");
    expected.put("short3", "java.lang.String");
    for (Map.Entry<String, String> entry : expected.entrySet()) {
      assertEquals(entry.getValue(), typeName(property(values, entry.getKey())), entry.getKey());
    }
    assertTrue(property(values, "nmtokens").xmlList());
    assertTrue(property(values, "ints").xmlList());
    assertTrue(property(values, "dates").xmlList());
    assertTrue(property(values, "flag").required());
  }

  @Test
  void oddEnumValues() {
    Map<String, String> constants = new LinkedHashMap<>();
    constants.put("VALUE_1_0", "1.0");
    constants.put("VALUE_2", "-");
    constants.put("VALUE_3", "");
    assertEquals(
        constants,
        Models.enumeration(model(GeneratorOptions.SimpleTypeMode.TYPED), "Odd").constantToValue());
  }

  @Test
  void stringMode() {
    GeneratorModel model = model(GeneratorOptions.SimpleTypeMode.STRING);
    JavaClass values = type(model, "Values");
    for (String name : new String[] {"flag", "i", "nmtokens", "odd", "ints", "decimal"}) {
      assertEquals("java.lang.String", typeName(property(values, name)), name);
      assertFalse(property(values, name).xmlList(), name);
    }
    assertTrue(model.enums().isEmpty());
  }
}
