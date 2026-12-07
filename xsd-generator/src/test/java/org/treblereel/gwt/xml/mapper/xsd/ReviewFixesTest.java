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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.treblereel.gwt.xml.mapper.xsd.Models.collect;
import static org.treblereel.gwt.xml.mapper.xsd.Models.property;
import static org.treblereel.gwt.xml.mapper.xsd.Models.type;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;

/** Schemas the final review found mishandled. */
class ReviewFixesTest {

  private static GeneratorOptions.Builder options() {
    return GeneratorOptions.builder().defaultPackage("com.r");
  }

  @Test
  void nestedClassWithTheNameOfAnOuterOne(@TempDir Path dir) throws Exception {
    IntegrationTest.build(options(), dir, "xsd/review/nested.xsd");
  }

  @Test
  void anonymousTypesThatContainThemselves(@TempDir Path dir) throws Exception {
    ClassLoader loader = IntegrationTest.build(options(), dir, "xsd/review/recursive.xsd");
    String xml =
        "<tree><node v=\"1\"><node v=\"2\"><node v=\"3\"/></node></node><node/>"
            + "<a><t>x</t><b><a><b/><t>y</t></a></b></a></tree>";
    assertEquals(
        IntegrationTest.DECLARATION + xml,
        IntegrationTest.roundTrip(IntegrationTest.mapper(loader, "com.r.Tree"), xml));
  }

  @Test
  void enumConstantsStayDistinct() {
    Map<String, String> constants =
        NamingUtils.enumConstants(Arrays.asList("", "1", "1.0", "-", "value 2"));
    assertEquals(5, constants.size(), constants.toString());
    assertEquals(
        List.of("", "1", "1.0", "-", "value 2"),
        constants.values().stream().collect(Collectors.toList()));
  }

  @Test
  void anyTypeElements(@TempDir Path dir) throws Exception {
    ClassLoader loader = IntegrationTest.build(options(), dir, "xsd/review/anytype.xsd");
    for (String root : new String[] {"payload", "untyped"}) {
      String bean = "com.r." + NamingUtils.className(root);
      String xml = "<" + root + ">t<x a=\"1\"/>u</" + root + ">";
      assertEquals(
          IntegrationTest.DECLARATION + xml,
          IntegrationTest.roundTrip(IntegrationTest.mapper(loader, bean), xml),
          root);
    }
  }

  @Test
  void propertyClashingWithAnInheritedOne(@TempDir Path dir) throws Exception {
    JavaClass derived = type(collect(options(), "xsd/review/inherited.xsd"), "Derived");
    assertEquals("codeAttr", derived.properties().get(0).javaName());
    IntegrationTest.build(options(), dir.resolve("compile"), "xsd/review/inherited.xsd");
  }

  @Test
  void substitutionMemberThatCopiesItsBase(@TempDir Path dir) throws Exception {
    ClassLoader loader = IntegrationTest.build(options(), dir, "xsd/review/sg.xsd");
    Object mapper = IntegrationTest.mapper(loader, "com.r.Drawing");
    String group = "<drawing><group><id>g</id><a>1</a></group></drawing>";
    assertEquals(IntegrationTest.DECLARATION + group, IntegrationTest.roundTrip(mapper, group));
    String circle = "<drawing><circle><id>c</id><r>1</r></circle></drawing>";
    assertEquals(IntegrationTest.DECLARATION + circle, IntegrationTest.roundTrip(mapper, circle));
  }

  @Test
  void schemaWithADoctype() {
    assertNotNull(type(collect(options(), "xsd/review/dtd.xsd"), "D"));
  }

  @Test
  void mergeKeepsTheSequenceOrder() {
    JavaClass t = type(collect(options(), "xsd/review/orderA.xsd", "xsd/review/orderB.xsd"), "T");
    assertEquals(
        List.of("x", "y", "z"),
        t.properties().stream().map(JavaProperty::javaName).collect(Collectors.toList()));
    assertTrue(!property(t, "y").required());
  }

  private static long count(JavaClass type, JavaProperty.Kind kind) {
    return type.properties().stream().filter(p -> p.kind() == kind).count();
  }

  @Test
  void keepUnknownAddsWildcards() {
    org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel model =
        collect(options().keepUnknown(true), "xsd/review/unknown.xsd");
    JavaClass doc = type(model, "Doc");
    assertEquals(1, count(doc, JavaProperty.Kind.ANY_ELEMENT));
    assertEquals(1, count(doc, JavaProperty.Kind.ANY_ATTRIBUTE));
    assertEquals("java.util.List<java.lang.Object>", Models.typeName(property(doc, "any")));
    // a mixed list keeps unknown elements itself
    JavaClass para = type(model, "Para");
    assertTrue(property(para, "content").anyElement());
    assertEquals(0, count(para, JavaProperty.Kind.ANY_ELEMENT));
    assertEquals(1, count(para, JavaProperty.Kind.ANY_ATTRIBUTE));
    // a subclass inherits both
    JavaClass big = type(model, "BigItem");
    assertEquals(0, count(big, JavaProperty.Kind.ANY_ELEMENT));
    assertEquals(0, count(big, JavaProperty.Kind.ANY_ATTRIBUTE));
    assertEquals(1, count(type(model, "Item"), JavaProperty.Kind.ANY_ELEMENT));
    // an element-only content list gets a separate property for unknown elements
    JavaClass list = type(model, "ListElement");
    assertEquals(1, count(list, JavaProperty.Kind.CONTENT_LIST));
    assertEquals(1, count(list, JavaProperty.Kind.ANY_ELEMENT));
    // simple content cannot hold elements
    JavaClass price = type(model, "Price");
    assertEquals(0, count(price, JavaProperty.Kind.ANY_ELEMENT));
    assertEquals(1, count(price, JavaProperty.Kind.ANY_ATTRIBUTE));
    // off by default
    assertEquals(
        0,
        count(
            type(collect(options(), "xsd/review/unknown.xsd"), "Doc"),
            JavaProperty.Kind.ANY_ELEMENT));
  }

  @Test
  void keepUnknownRoundTrip(@TempDir Path dir) throws Exception {
    ClassLoader loader =
        IntegrationTest.build(options().keepUnknown(true), dir, "xsd/review/unknown.xsd");
    Object mapper = IntegrationTest.mapper(loader, "com.r.Doc");
    String xml =
        "<doc id=\"d\" data-x=\"1\"><title>T</title><custom k=\"v\">z</custom>"
            + "<para foo=\"bar\">a <mark>m</mark> <b>c</b></para>"
            + "<item xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:type=\"BigItem\" extra=\"e\">"
            + "<name>n</name><size>2</size><more/></item>"
            + "<list><b>x</b><odd/><para>p</para></list><price cur=\"EUR\" vat=\"20\">1.5</price></doc>";
    assertEquals(
        IntegrationTest.DECLARATION + xml, IntegrationTest.roundTripWithOrder(mapper, xml));
  }
}
