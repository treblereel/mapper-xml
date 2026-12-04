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

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NamingUtilsTest {

  @Test
  void classNames() {
    assertEquals("PClass", NamingUtils.className("p.class"));
    assertEquals("IndexBase", NamingUtils.className("index-base"));
    assertEquals("Topic", NamingUtils.className("topic"));
    assertEquals("AbcDef", NamingUtils.className("abc_def"));
  }

  @Test
  void fieldNames() {
    assertEquals("lang", NamingUtils.fieldName("xml:lang"));
    assertEquals("clazz", NamingUtils.fieldName("class"));
    assertEquals("default_", NamingUtils.fieldName("default"));
    assertEquals("outputclass", NamingUtils.fieldName("outputclass"));
    assertEquals("indexBase", NamingUtils.fieldName("index-base"));
    assertEquals("ditaArchVersion", NamingUtils.fieldName("ditaarch:DITAArchVersion"));
  }

  @Test
  void enumConstants() {
    Map<String, String> expected = new LinkedHashMap<>();
    expected.put("HIGH", "high");
    expected.put("DITA_USE_CONREF_TARGET", "-dita-use-conref-target");
    expected.put("VALUE_1_0", "1.0");
    expected.put("VALUE_4", "");
    expected.put("VALUE_5", "HIGH");
    assertEquals(
        expected,
        NamingUtils.enumConstants(
            Arrays.asList("high", "-dita-use-conref-target", "1.0", "", "HIGH")));
  }

  @Test
  void packages() {
    assertEquals(
        "org.oasis_open.dita.architecture._2005",
        NamingUtils.packageFromNamespace("http://dita.oasis-open.org/architecture/2005/"));
    assertEquals(
        "org.w3._2000.svg", NamingUtils.packageFromNamespace("http://www.w3.org/2000/svg"));
    assertEquals("a", NamingUtils.packageFromNamespace("urn:a"));
    assertEquals(
        "oasis.names.tc.dita", NamingUtils.packageFromNamespace("urn:oasis:names:tc:dita"));
  }
}
