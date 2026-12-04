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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.treblereel.gwt.xml.mapper.xsd.Models.collect;
import static org.treblereel.gwt.xml.mapper.xsd.Models.hasType;
import static org.treblereel.gwt.xml.mapper.xsd.Models.property;
import static org.treblereel.gwt.xml.mapper.xsd.Models.type;

import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel;

class ModelMergerTest {

  private static GeneratorModel shells(boolean inline) {
    return collect(
        GeneratorOptions.builder().defaultPackage("com.m").inlineSingleUseTypes(inline),
        "xsd/merge/shell1.xsd",
        "xsd/merge/shell2.xsd");
  }

  @Test
  void unionOfAlternatives() {
    assertEquals(
        List.of("ph", "b", "i"),
        property(type(shells(false), "Ph"), "content").alternatives().stream()
            .map(a -> a.localName())
            .collect(Collectors.toList()));
  }

  @Test
  void optionalWhenMissing() {
    GeneratorModel model = shells(false);
    assertTrue(property(type(model, "Card"), "name").required());
    assertFalse(property(type(model, "Card"), "extra").required());
  }

  @Test
  void conflictFails() {
    GenerationException failure =
        assertThrows(
            GenerationException.class,
            () ->
                collect(
                    GeneratorOptions.builder().defaultPackage("com.m"),
                    "xsd/merge/confA.xsd",
                    "xsd/merge/confB.xsd"));
    String message = failure.getMessage();
    assertTrue(message.contains("Box") && message.contains("v"), message);
    assertTrue(message.contains("confA.xsd") && message.contains("confB.xsd"), message);
  }

  @Test
  void structureOverUnion() {
    // T is the base of u's type in both shells, and of w's type in shell2 only: not single-use
    GeneratorModel model = shells(true);
    assertTrue(hasType(model, "T"));
    assertEquals("com.m.T", type(model, "U").superClass().qualifiedName());
  }
}
