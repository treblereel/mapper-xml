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
import jakarta.xml.bind.annotation.XmlAnyElement;
import java.util.Collection;
import java.util.List;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import org.treblereel.gwt.xml.mapper.api.XmlFragment;

/**
 * Which fields hold the elements no other property maps, as {@link XmlFragment}s: an {@code
 * Object}, {@code List<Object>}, {@code Collection<Object>} or {@code List<XmlFragment>} annotated
 * with {@code @XmlAnyElement} and not {@code @XmlMixed} (a mixed property keeps them in its list).
 */
public final class XmlAnyElementSupport {

  private XmlAnyElementSupport() {}

  /**
   * @return true if the field is a supported {@code @XmlAnyElement} property
   */
  public static boolean isAnyElement(VariableElement field) {
    return field.getAnnotation(XmlAnyElement.class) != null
        && !XmlMixedSupport.isMixed(field)
        && (isSingle(field) || isMultiple(field));
  }

  /**
   * @return true if the field holds one element
   */
  public static boolean isSingle(VariableElement field) {
    return is(field.asType(), Object.class.getCanonicalName());
  }

  /**
   * @return true if the field holds a collection of elements
   */
  public static boolean isMultiple(VariableElement field) {
    if (field.asType().getKind() != TypeKind.DECLARED) {
      return false;
    }
    DeclaredType type = (DeclaredType) field.asType();
    if (type.getTypeArguments().size() != 1) {
      return false;
    }
    TypeMirror item = type.getTypeArguments().get(0);
    if (is(type, List.class.getCanonicalName())) {
      return is(item, Object.class.getCanonicalName())
          || is(item, XmlFragment.class.getCanonicalName());
    }
    return is(type, Collection.class.getCanonicalName())
        && is(item, Object.class.getCanonicalName());
  }

  private static boolean is(TypeMirror type, String name) {
    return type.getKind() == TypeKind.DECLARED
        && MoreTypes.asTypeElement(type).getQualifiedName().contentEquals(name);
  }
}
