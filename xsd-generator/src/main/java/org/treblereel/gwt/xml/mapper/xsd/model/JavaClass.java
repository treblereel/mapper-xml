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
package org.treblereel.gwt.xml.mapper.xsd.model;

import java.util.List;

/**
 * A generated class.
 *
 * @param packageName its package
 * @param name its name, {@code Outer.Inner} when nested
 * @param isAbstract an abstract class
 * @param superClass the class it extends, or null
 * @param rootNamespace the namespace of its root element when it must be named, else null
 * @param rootName its root element, or null; a class with a root element is an {@code @XMLMapper}
 * @param xmlTypeName its {@code @XmlType} name, the value of {@code xsi:type}
 * @param seeAlso its subclasses, for {@code xsi:type}
 * @param properties its fields, in content order
 * @param nestedClasses its nested classes
 * @param nestedEnums its nested enums
 * @param javadoc the documentation of the schema, or null
 */
public record JavaClass(
    String packageName,
    String name,
    boolean isAbstract,
    TypeRef superClass,
    String rootNamespace,
    String rootName,
    String xmlTypeName,
    List<TypeRef> seeAlso,
    List<JavaProperty> properties,
    List<JavaClass> nestedClasses,
    List<JavaEnum> nestedEnums,
    String javadoc) {

  public JavaClass {
    seeAlso = List.copyOf(seeAlso);
    properties = List.copyOf(properties);
    nestedClasses = List.copyOf(nestedClasses);
    nestedEnums = List.copyOf(nestedEnums);
  }

  /**
   * @return the name of the class inside its outer class, or its name
   */
  public String simpleName() {
    return name.substring(name.lastIndexOf('.') + 1);
  }

  /**
   * @return a reference to this class
   */
  public TypeRef ref() {
    return new TypeRef(packageName, name, List.of(), false);
  }
}
