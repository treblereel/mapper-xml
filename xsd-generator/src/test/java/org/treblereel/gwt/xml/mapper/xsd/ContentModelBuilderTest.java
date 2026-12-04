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
import static org.treblereel.gwt.xml.mapper.xsd.Models.typeName;

import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.xml.mapper.xsd.model.Alternative;
import org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;

class ContentModelBuilderTest {

  private static final String SVG = "http://www.w3.org/2000/svg";

  private static GeneratorModel model() {
    return collect(
        GeneratorOptions.builder().defaultPackage("com.c").opaqueNamespace(SVG),
        "xsd/content/content.xsd");
  }

  private static List<String> alternatives(JavaProperty property) {
    return property.alternatives().stream()
        .map(
            a ->
                a.localName()
                    + "="
                    + a.type().simpleName().substring(a.type().simpleName().lastIndexOf('.') + 1))
        .collect(Collectors.toList());
  }

  private static List<String> javaNames(JavaClass type) {
    return type.properties().stream().map(JavaProperty::javaName).collect(Collectors.toList());
  }

  @Test
  void sequenceFields() {
    JavaClass seq = type(model(), "Seq");
    assertEquals(List.of("a", "b"), javaNames(seq));
    assertEquals("java.lang.String", typeName(property(seq, "a")));
    assertEquals("java.util.List<java.lang.String>", typeName(property(seq, "b")));
  }

  @Test
  void singleChoice() {
    JavaClass single = type(model(), "Single");
    assertFalse(property(single, "x").required());
    assertEquals("java.lang.Integer", typeName(property(single, "y")));
  }

  @Test
  void repeatingChoice() {
    JavaProperty content = property(type(model(), "Repeating"), "content");
    assertEquals(JavaProperty.Kind.CONTENT_LIST, content.kind());
    assertEquals("java.util.List<java.lang.Object>", typeName(content));
    assertEquals(List.of("b=B", "i=I"), alternatives(content));
    assertFalse(content.mixed());
  }

  @Test
  void repeatedName() {
    JavaProperty content = property(type(model(), "Repeated"), "content");
    assertEquals(JavaProperty.Kind.CONTENT_LIST, content.kind());
    assertEquals(List.of("b=B", "i=I"), alternatives(content));
  }

  @Test
  void mixedType() {
    JavaClass b = type(model(), "B");
    JavaProperty content = property(b, "content");
    assertTrue(content.mixed());
    assertEquals(List.of("b=B", "i=I"), alternatives(content));
    JavaProperty empty = property(type(model(), "I"), "content");
    assertTrue(empty.mixed());
    assertTrue(empty.alternatives().isEmpty());
    // a mixed list needs alternatives or @XmlAnyElement for the processor
    assertTrue(empty.anyElement());
  }

  @Test
  void anyInMixed() {
    JavaProperty content = property(type(model(), "AnyMixed"), "content");
    assertTrue(content.mixed());
    assertTrue(content.anyElement());
    assertEquals(List.of("b=B"), alternatives(content));
  }

  @Test
  void anyAlone() {
    JavaProperty any = property(type(model(), "AnyAlone"), "any");
    assertEquals(JavaProperty.Kind.ANY_ELEMENT, any.kind());
    assertEquals("java.lang.Object", typeName(any));
  }

  @Test
  void substitutionGroup() {
    JavaProperty head = property(type(model(), "Drawing"), "head");
    assertEquals(JavaProperty.Kind.CONTENT_LIST, head.kind());
    assertEquals(List.of("circle=Circle", "square=Square"), alternatives(head));
    assertEquals("java.util.List<com.c.Shape>", typeName(head));
  }

  @Test
  void opaqueNamespace() {
    GeneratorModel model = model();
    assertFalse(hasType(model, "Svg"));
    JavaProperty svg = property(type(model, "Picture"), "any");
    assertEquals(JavaProperty.Kind.ANY_ELEMENT, svg.kind());
  }

  @Test
  void simpleContent() {
    JavaClass money = type(model(), "Money");
    assertEquals(JavaProperty.Kind.VALUE, property(money, "value").kind());
    assertEquals("java.math.BigDecimal", typeName(property(money, "value")));
    assertEquals(JavaProperty.Kind.ATTRIBUTE, property(money, "currency").kind());
  }

  @Test
  void simpleAlternativeWrapper() {
    GeneratorModel model = model();
    JavaProperty content = property(type(model, "ListElement"), "content");
    assertEquals(List.of("e1=E1", "e2=E2"), alternatives(content));
    JavaClass e1 = type(model, "ListElement.E1");
    assertEquals("e1", e1.rootName());
    assertEquals(JavaProperty.Kind.VALUE, property(e1, "value").kind());
  }

  @Test
  void sameClassAlternatives() {
    GeneratorModel model = model();
    JavaClass pair = type(model, "PairElement");
    JavaProperty content = property(pair, "content");
    assertEquals(List.of("left=Left", "right=Right"), alternatives(content));
    for (Alternative alternative : content.alternatives()) {
      JavaClass sub = type(model, alternative.type().simpleName());
      assertEquals("com.c.T", sub.superClass().qualifiedName());
      assertEquals(alternative.localName(), sub.rootName());
    }
  }

  @Test
  void recursiveContent() {
    JavaClass sec = type(model(), "Sec");
    assertEquals("java.util.List<com.c.Sec>", typeName(property(sec, "sec")));
    assertNull(sec.superClass());
  }
}
