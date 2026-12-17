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

package org.treblereel.gwt.xml.mapper.apt.definition;

import com.google.auto.common.MoreTypes;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;

/**
 * Tells which properties annotated with {@code @XmlList} can be mapped to a whitespace-separated
 * value: collections of simple types whose items have a plain string form.
 */
public final class XmlListSupport {

  private static final Set<String> ITEM_TYPES =
      new HashSet<>(
          Arrays.asList(
              String.class.getCanonicalName(),
              Boolean.class.getCanonicalName(),
              Character.class.getCanonicalName(),
              Byte.class.getCanonicalName(),
              Short.class.getCanonicalName(),
              Integer.class.getCanonicalName(),
              Long.class.getCanonicalName(),
              Float.class.getCanonicalName(),
              Double.class.getCanonicalName(),
              BigInteger.class.getCanonicalName(),
              BigDecimal.class.getCanonicalName()));

  private XmlListSupport() {}

  /**
   * @param type the property type
   * @return true if the type is a collection of a supported item type that can be instantiated
   */
  public static boolean isSupported(TypeMirror type, GenerationContext context) {
    return itemType(type, context) != null && collectionClass(type) != null;
  }

  /**
   * @return the item type of a supported collection, or null
   */
  static TypeMirror itemType(TypeMirror type, GenerationContext context) {
    if (type.getKind() != TypeKind.DECLARED || !context.getTypeUtils().isCollection(type)) {
      return null;
    }
    List<? extends TypeMirror> arguments = ((DeclaredType) type).getTypeArguments();
    if (arguments.size() != 1) {
      return null;
    }
    TypeMirror item = context.getTypeUtils().removeOuterWildCards(arguments.get(0));
    if (item.getKind() != TypeKind.DECLARED) {
      return null;
    }
    String name = MoreTypes.asTypeElement(item).getQualifiedName().toString();
    return ITEM_TYPES.contains(name) ? item : null;
  }

  /**
   * @return the class to instantiate for the collection type, or null if there is none
   */
  public static String collectionClass(TypeMirror type) {
    TypeElement element = MoreTypes.asTypeElement(type);
    String name = element.getQualifiedName().toString();
    switch (name) {
      case "java.util.Collection":
      case "java.util.List":
      case "java.util.AbstractCollection":
      case "java.util.AbstractList":
        return "java.util.ArrayList";
      case "java.util.Set":
      case "java.util.AbstractSet":
        return "java.util.LinkedHashSet";
      case "java.util.SortedSet":
      case "java.util.NavigableSet":
        return "java.util.TreeSet";
      default:
        return isInstantiable(element) ? name : null;
    }
  }

  private static boolean isInstantiable(TypeElement element) {
    if (element.getKind() != ElementKind.CLASS
        || element.getModifiers().contains(Modifier.ABSTRACT)) {
      return false;
    }
    for (ExecutableElement constructor :
        ElementFilter.constructorsIn(element.getEnclosedElements())) {
      if (constructor.getParameters().isEmpty()
          && constructor.getModifiers().contains(Modifier.PUBLIC)) {
        return true;
      }
    }
    return false;
  }
}
