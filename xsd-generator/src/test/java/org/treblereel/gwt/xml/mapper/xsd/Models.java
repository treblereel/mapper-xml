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

import static org.junit.jupiter.api.Assertions.fail;
import static org.treblereel.gwt.xml.mapper.xsd.TestResources.path;

import java.util.ArrayList;
import java.util.List;
import org.apache.xerces.xs.XSModel;
import org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaEnum;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;

/** Collects test schemas and finds things in the model. */
final class Models {

  private Models() {}

  static GeneratorModel collect(GeneratorOptions.Builder options, String... resources) {
    List<XSModel> models = new ArrayList<>();
    for (String resource : resources) {
      options.schema(path(resource));
    }
    GeneratorOptions built = options.build();
    List<String> sources = new ArrayList<>();
    for (java.nio.file.Path schema : built.schemas()) {
      models.add(SchemaLoader.load(schema, built.catalogs()));
      sources.add(schema.toString());
    }
    return new SchemaCollector(built).collect(models, sources);
  }

  static List<JavaClass> all(GeneratorModel model) {
    List<JavaClass> result = new ArrayList<>();
    for (JavaClass type : model.classes()) {
      addAll(type, result);
    }
    return result;
  }

  private static void addAll(JavaClass type, List<JavaClass> result) {
    result.add(type);
    for (JavaClass nested : type.nestedClasses()) {
      addAll(nested, result);
    }
  }

  static JavaClass type(GeneratorModel model, String name) {
    for (JavaClass type : all(model)) {
      if (type.name().equals(name)) {
        return type;
      }
    }
    return fail("no class " + name + " in " + all(model).stream().map(JavaClass::name).toList());
  }

  static boolean hasType(GeneratorModel model, String name) {
    return all(model).stream().anyMatch(t -> t.name().equals(name));
  }

  static JavaEnum enumeration(GeneratorModel model, String name) {
    for (JavaEnum e : model.enums()) {
      if (e.name().equals(name)) {
        return e;
      }
    }
    for (JavaClass type : all(model)) {
      for (JavaEnum e : type.nestedEnums()) {
        if (e.name().equals(name)) {
          return e;
        }
      }
    }
    return fail("no enum " + name);
  }

  static JavaProperty property(JavaClass type, String javaName) {
    for (JavaProperty property : type.properties()) {
      if (property.javaName().equals(javaName)) {
        return property;
      }
    }
    return fail(
        "no property "
            + javaName
            + " in "
            + type.name()
            + ": "
            + type.properties().stream().map(JavaProperty::javaName).toList());
  }

  /** The type as written in Java, with qualified names: java.util.List<java.lang.String>. */
  static String typeName(JavaProperty property) {
    return render(property.type());
  }

  static String render(org.treblereel.gwt.xml.mapper.xsd.model.TypeRef type) {
    String result = type.qualifiedName();
    if (!type.typeArguments().isEmpty()) {
      result +=
          type.typeArguments().stream()
              .map(Models::render)
              .collect(java.util.stream.Collectors.joining(",", "<", ">"));
    }
    return result;
  }
}
