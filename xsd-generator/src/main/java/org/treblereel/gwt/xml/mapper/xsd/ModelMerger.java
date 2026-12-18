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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.treblereel.gwt.xml.mapper.xsd.model.Alternative;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaEnum;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;
import org.treblereel.gwt.xml.mapper.xsd.model.TypeRef;

/**
 * Merges the classes built from several entry schemas, which may give the same component different
 * content (DITA shells redefine the same groups): the union of properties and alternatives;
 * properties found in only some schemas become optional; incompatible types are an error.
 */
public class ModelMerger {

  /**
   * @param perSchema the classes of each schema
   * @param sources the names of the schemas, for messages
   * @return one class per package and name, in the order first seen
   */
  public List<JavaClass> merge(List<List<JavaClass>> perSchema, List<String> sources) {
    Map<String, JavaClass> merged = new LinkedHashMap<>();
    Map<String, Integer> origin = new LinkedHashMap<>();
    Map<String, Integer> seen = new LinkedHashMap<>();
    for (int i = 0; i < perSchema.size(); i++) {
      for (JavaClass type : perSchema.get(i)) {
        String key = type.packageName() + "." + type.name();
        JavaClass known = merged.get(key);
        seen.merge(key, 1, Integer::sum);
        if (known == null) {
          merged.put(key, type);
          origin.put(key, i);
        } else {
          merged.put(key, merge(known, type, sources.get(origin.get(key)), sources.get(i)));
        }
      }
    }
    return new ArrayList<>(merged.values());
  }

  JavaClass merge(JavaClass a, JavaClass b, String sourceA, String sourceB) {
    if (!Objects.equals(a.superClass(), b.superClass())) {
      throw conflict(a, "its superclass", sourceA, sourceB);
    }
    Map<String, JavaProperty> properties = new LinkedHashMap<>();
    for (JavaProperty property : a.properties()) {
      properties.put(property.javaName(), property);
    }
    Set<String> inB = new LinkedHashSet<>();
    List<String> order = new ArrayList<>(properties.keySet());
    String previous = null;
    for (JavaProperty property : b.properties()) {
      inB.add(property.javaName());
      JavaProperty known = properties.get(property.javaName());
      if (known == null) {
        // after the property that precedes it in this schema, so that sequences keep their order
        int at = previous == null ? 0 : order.indexOf(previous) + 1;
        order.add(at, property.javaName());
      }
      properties.put(
          property.javaName(),
          known == null ? optional(property) : merge(a, known, property, sourceA, sourceB));
      previous = property.javaName();
    }
    for (JavaProperty property : a.properties()) {
      if (!inB.contains(property.javaName())) {
        properties.put(property.javaName(), optional(property));
      }
    }
    Map<String, JavaProperty> ordered = new LinkedHashMap<>();
    for (String name : order) {
      ordered.put(name, properties.get(name));
    }
    properties = ordered;
    Map<String, JavaClass> nested = new LinkedHashMap<>();
    for (JavaClass type : a.nestedClasses()) {
      nested.put(type.name(), type);
    }
    for (JavaClass type : b.nestedClasses()) {
      JavaClass known = nested.get(type.name());
      nested.put(type.name(), known == null ? type : merge(known, type, sourceA, sourceB));
    }
    Map<String, JavaEnum> enums = new LinkedHashMap<>();
    for (JavaEnum type : a.nestedEnums()) {
      enums.put(type.name(), type);
    }
    for (JavaEnum type : b.nestedEnums()) {
      enums.merge(type.name(), type, ModelMerger::merge);
    }
    Set<TypeRef> seeAlso = new LinkedHashSet<>(a.seeAlso());
    seeAlso.addAll(b.seeAlso());
    return new JavaClass(
        a.packageName(),
        a.name(),
        a.isAbstract() && b.isAbstract(),
        a.superClass(),
        a.rootNamespace(),
        a.rootName() != null ? a.rootName() : b.rootName(),
        a.xmlTypeName(),
        new ArrayList<>(seeAlso),
        new ArrayList<>(properties.values()),
        new ArrayList<>(nested.values()),
        new ArrayList<>(enums.values()),
        a.javadoc() != null ? a.javadoc() : b.javadoc());
  }

  private JavaProperty merge(
      JavaClass owner, JavaProperty a, JavaProperty b, String sourceA, String sourceB) {
    if (a.kind() != b.kind() || !a.type().equals(b.type()) || a.xmlList() != b.xmlList()) {
      throw conflict(owner, "the property " + a.javaName(), sourceA, sourceB);
    }
    List<Alternative> alternatives = new ArrayList<>(a.alternatives());
    for (Alternative alternative : b.alternatives()) {
      boolean known = false;
      for (Alternative existing : a.alternatives()) {
        if (Objects.equals(existing.namespace(), alternative.namespace())
            && existing.localName().equals(alternative.localName())) {
          known = true;
        }
      }
      if (!known) {
        alternatives.add(alternative);
      }
    }
    return new JavaProperty(
        a.kind(),
        a.javaName(),
        a.namespace(),
        a.xmlName(),
        a.type(),
        a.required() && b.required(),
        a.nillable() || b.nillable(),
        a.xmlList(),
        a.mixed() || b.mixed(),
        a.anyElement() || b.anyElement(),
        alternatives,
        a.javadoc() != null ? a.javadoc() : b.javadoc(),
        // two schemas that disagree on a default leave none
        Objects.equals(a.defaultValue(), b.defaultValue()) ? a.defaultValue() : null);
  }

  private static JavaProperty optional(JavaProperty property) {
    if (!property.required()) {
      return property;
    }
    return new JavaProperty(
        property.kind(),
        property.javaName(),
        property.namespace(),
        property.xmlName(),
        property.type().primitive() ? property.type().boxed() : property.type(),
        false,
        property.nillable(),
        property.xmlList(),
        property.mixed(),
        property.anyElement(),
        property.alternatives(),
        property.javadoc(),
        property.defaultValue());
  }

  private static JavaEnum merge(JavaEnum a, JavaEnum b) {
    Map<String, String> constants = new LinkedHashMap<>(a.constantToValue());
    for (Map.Entry<String, String> constant : b.constantToValue().entrySet()) {
      if (!constants.containsValue(constant.getValue())) {
        String name = constant.getKey();
        int n = 2;
        while (constants.containsKey(name)) {
          name = constant.getKey() + "_" + n++;
        }
        constants.put(name, constant.getValue());
      }
    }
    return new JavaEnum(a.packageName(), a.name(), constants, a.javadoc());
  }

  private static GenerationException conflict(
      JavaClass owner, String what, String sourceA, String sourceB) {
    return new GenerationException(
        "The schemas give "
            + what
            + " of "
            + owner.packageName()
            + "."
            + owner.name()
            + " different, incompatible shapes: "
            + sourceA
            + " and "
            + sourceB);
  }
}
