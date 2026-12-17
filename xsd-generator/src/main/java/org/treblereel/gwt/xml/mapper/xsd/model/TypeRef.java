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
 * A Java type in generated code.
 *
 * @param packageName its package, null for a primitive
 * @param simpleName its name in the package, {@code Outer.Inner} for a nested class
 * @param typeArguments its type arguments
 * @param primitive true for a primitive type
 */
public record TypeRef(
    String packageName, String simpleName, List<TypeRef> typeArguments, boolean primitive) {

  public TypeRef {
    typeArguments = List.copyOf(typeArguments);
  }

  public static TypeRef of(Class<?> type) {
    if (type.isPrimitive()) {
      return primitive(type.getName());
    }
    return new TypeRef(type.getPackage().getName(), type.getSimpleName(), List.of(), false);
  }

  public static TypeRef primitive(String name) {
    return new TypeRef(null, name, List.of(), true);
  }

  public static TypeRef list(TypeRef item) {
    return new TypeRef("java.util", "List", List.of(item), false);
  }

  /**
   * @return the qualified name of the raw type
   */
  public String qualifiedName() {
    return packageName == null || packageName.isEmpty()
        ? simpleName
        : packageName + "." + simpleName;
  }

  /**
   * @return the name of the class to import: the outermost class of a nested one
   */
  public String importName() {
    int dot = simpleName.indexOf('.');
    String outer = dot < 0 ? simpleName : simpleName.substring(0, dot);
    return packageName + "." + outer;
  }

  /**
   * @return true for {@code List<...>}
   */
  public boolean isList() {
    return "java.util".equals(packageName) && "List".equals(simpleName);
  }

  /**
   * @return the boxed type of a primitive, else this
   */
  public TypeRef boxed() {
    if (!primitive || simpleName.endsWith("[]")) {
      return this;
    }
    switch (simpleName) {
      case "int":
        return new TypeRef("java.lang", "Integer", List.of(), false);
      case "char":
        return new TypeRef("java.lang", "Character", List.of(), false);
      default:
        return new TypeRef(
            "java.lang",
            Character.toUpperCase(simpleName.charAt(0)) + simpleName.substring(1),
            List.of(),
            false);
    }
  }
}
