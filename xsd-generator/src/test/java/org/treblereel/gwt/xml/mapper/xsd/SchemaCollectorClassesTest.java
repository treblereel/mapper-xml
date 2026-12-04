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
import static org.treblereel.gwt.xml.mapper.xsd.Models.property;
import static org.treblereel.gwt.xml.mapper.xsd.Models.type;
import static org.treblereel.gwt.xml.mapper.xsd.Models.typeName;

import org.junit.jupiter.api.Test;
import org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaPackage;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;

class SchemaCollectorClassesTest {

  private static final String XML_NS = "http://www.w3.org/XML/1998/namespace";

  private static GeneratorModel model() {
    return collect(
        GeneratorOptions.builder().namespacePackage("urn:a", "com.a"), "xsd/classes/classes.xsd");
  }

  @Test
  void rootOnTheOnlyElementOfANamedType() {
    JavaClass single = type(model(), "Single");
    assertEquals("single", single.rootName());
    assertEquals("Single", single.xmlTypeName());
    assertEquals("com.a", single.packageName());
    assertEquals("A single type.", single.javadoc());
    JavaProperty title = property(single, "title");
    assertEquals(JavaProperty.Kind.ELEMENT, title.kind());
    assertEquals("urn:a", title.namespace());
    assertTrue(title.required());
  }

  @Test
  void subclassPerElementOfASharedType() {
    GeneratorModel model = model();
    assertNull(type(model, "Shared").rootName());
    JavaClass first = type(model, "First");
    assertEquals("first", first.rootName());
    assertEquals("com.a.Shared", first.superClass().qualifiedName());
    assertTrue(first.properties().isEmpty());
    assertEquals("second", type(model, "Second").rootName());
  }

  @Test
  void anonymousTypesAndAttributes() {
    GeneratorModel model = model();
    JavaClass anonymous = type(model, "Anonymous");
    assertEquals("anonymous", anonymous.rootName());
    assertEquals("Anonymous.Local", typeName(property(anonymous, "local")).replace("com.a.", ""));
    JavaClass local = type(model, "Anonymous.Local");
    assertNull(local.rootName());
    assertEquals(JavaProperty.Kind.ATTRIBUTE, property(local, "x").kind());

    JavaProperty id = property(anonymous, "id");
    assertEquals(JavaProperty.Kind.ATTRIBUTE, id.kind());
    assertTrue(id.required());
    assertEquals("java.lang.String", typeName(id));
    assertEquals("java.lang.Integer", typeName(property(anonymous, "count")));
    assertEquals("com.a.Anonymous.Importance", typeName(property(anonymous, "importance")));
    assertEquals(2, Models.enumeration(model, "Anonymous.Importance").constantToValue().size());
    JavaProperty lang = property(anonymous, "lang");
    assertEquals(XML_NS, lang.namespace());
    assertEquals("lang", lang.xmlName());
    JavaProperty any = property(anonymous, "otherAttributes");
    assertEquals(JavaProperty.Kind.ANY_ATTRIBUTE, any.kind());
    assertEquals("java.util.Map<javax.xml.namespace.QName,java.lang.String>", typeName(any));
  }

  @Test
  void nameCollisions() {
    GeneratorModel model = model();
    assertNull(type(model, "PersonType").rootName());
    assertEquals("person", type(model, "Person").rootName());
    assertEquals("com.a.PersonType", type(model, "Person").superClass().qualifiedName());
    JavaClass object = type(model, "ObjectElement");
    assertEquals("object", object.rootName());
    assertEquals("class", property(object, "clazz").xmlName());
  }

  @Test
  void packages() {
    GeneratorModel model = model();
    JavaPackage pkg =
        model.packages().stream().filter(p -> p.name().equals("com.a")).findFirst().get();
    assertEquals("urn:a", pkg.namespace());
    assertEquals("urn:a", pkg.prefixToNamespace().get("a"));
    assertFalse(pkg.prefixToNamespace().containsKey("xml"));
    assertFalse(pkg.prefixToNamespace().containsKey("xs"));
  }
}
