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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.treblereel.gwt.xml.mapper.xsd.Models.collect;
import static org.treblereel.gwt.xml.mapper.xsd.Models.hasType;
import static org.treblereel.gwt.xml.mapper.xsd.Models.property;
import static org.treblereel.gwt.xml.mapper.xsd.Models.type;

import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;

class DerivationTest {

  private static GeneratorModel model(boolean inline) {
    return collect(
        GeneratorOptions.builder().defaultPackage("com.d").inlineSingleUseTypes(inline),
        "xsd/derivation/derivation.xsd");
  }

  private static List<String> javaNames(JavaClass type) {
    return type.properties().stream().map(JavaProperty::javaName).collect(Collectors.toList());
  }

  @Test
  void extension() {
    JavaClass derived = type(model(false), "Derived");
    assertEquals("com.d.Base", derived.superClass().qualifiedName());
    assertEquals(List.of("own", "c"), javaNames(derived));
    assertEquals(List.of("att", "a"), javaNames(type(model(false), "Base")));
  }

  @Test
  void restriction() {
    JavaClass restricted = type(model(false), "Restricted");
    assertEquals("com.d.Base", restricted.superClass().qualifiedName());
    assertTrue(restricted.properties().isEmpty());
  }

  @Test
  void abstractBase() {
    GeneratorModel model = model(false);
    JavaClass base = type(model, "AbstractBase");
    assertTrue(base.isAbstract());
    assertEquals(
        List.of("com.d.Derived1", "com.d.Derived2"),
        base.seeAlso().stream().map(t -> t.qualifiedName()).collect(Collectors.toList()));
    assertEquals("Derived1", type(model, "Derived1").xmlTypeName());
    assertEquals("AbstractBase", base.xmlTypeName());
    assertEquals(
        List.of("com.d.Derived", "com.d.Restricted"),
        type(model, "Base").seeAlso().stream()
            .map(t -> t.qualifiedName())
            .sorted()
            .collect(Collectors.toList()));
  }

  @Test
  void copyForContentList() {
    JavaClass copy = type(model(false), "CopyDerived");
    assertNull(copy.superClass());
    assertEquals(List.of("att", "content"), javaNames(copy));
    assertEquals(
        List.of("x", "m", "n"),
        property(copy, "content").alternatives().stream()
            .map(a -> a.localName())
            .collect(Collectors.toList()));
  }

  @Test
  void inlineSingleUse() {
    GeneratorModel inlined = model(true);
    assertFalse(hasType(inlined, "PClass"));
    JavaClass p = type(inlined, "P");
    assertNull(p.superClass());
    assertEquals(List.of("clazz", "id", "text"), javaNames(p));
    assertEquals("class", property(p, "clazz").xmlName());

    GeneratorModel plain = model(false);
    JavaClass p2 = type(plain, "P");
    assertEquals("com.d.PClass", p2.superClass().qualifiedName());
    assertEquals(List.of("clazz"), javaNames(p2));
    assertTrue(hasType(plain, "PClass"));
  }
}
