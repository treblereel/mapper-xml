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
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementRef;
import jakarta.xml.bind.annotation.XmlElementRefs;
import jakarta.xml.bind.annotation.XmlElements;
import jakarta.xml.bind.annotation.XmlMixed;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import org.treblereel.gwt.xml.mapper.apt.TypeUtils;
import org.treblereel.gwt.xml.mapper.apt.XmlNames;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;

/**
 * Which fields are mapped as mixed content: a {@code List<Object>}, {@code Collection<Object>} or
 * {@code List<Serializable>} annotated with {@code @XmlMixed}. Its items are {@code String}s for
 * the text and beans for the elements. Other {@code @XmlMixed} fields cannot hold text and keep the
 * old behaviour: the annotation is ignored with a warning.
 */
public final class XmlMixedSupport {

  private static final String DEFAULT = "##default";

  private XmlMixedSupport() {}

  /**
   * @return true if the field is mapped as mixed content
   */
  public static boolean isMixed(VariableElement field) {
    if (field.getAnnotation(XmlMixed.class) == null
        || field.asType().getKind() != TypeKind.DECLARED) {
      return false;
    }
    DeclaredType type = (DeclaredType) field.asType();
    String container = MoreTypes.asTypeElement(type).getQualifiedName().toString();
    if (!container.equals(List.class.getCanonicalName())
        && !container.equals(java.util.Collection.class.getCanonicalName())) {
      return false;
    }
    if (type.getTypeArguments().size() != 1
        || type.getTypeArguments().get(0).getKind() != TypeKind.DECLARED) {
      return false;
    }
    String item =
        MoreTypes.asTypeElement(type.getTypeArguments().get(0)).getQualifiedName().toString();
    return item.equals(Object.class.getCanonicalName())
        || item.equals(java.io.Serializable.class.getCanonicalName());
  }

  /**
   * @return the element alternatives of a mixed field, by element name: from {@code XmlElements},
   *     {@code XmlElementRefs}, or a single {@code XmlElement(type)} or {@code XmlElementRef}
   */
  public static Map<String, TypeMirror> alternatives(
      VariableElement field, GenerationContext context) {
    Map<String, TypeMirror> result = new LinkedHashMap<>();
    if (field.getAnnotation(XmlElements.class) != null) {
      result.putAll(TypeUtils.getXmlElements(context, field, XmlElements.class));
    } else if (field.getAnnotation(XmlElementRefs.class) != null) {
      result.putAll(TypeUtils.getXmlElements(context, field, XmlElementRefs.class));
    } else {
      TypeMirror type = context.getTypeUtils().getTypeMirror(field).orElse(null);
      if (type != null) {
        XmlElement element = field.getAnnotation(XmlElement.class);
        XmlElementRef ref = field.getAnnotation(XmlElementRef.class);
        String name;
        if (element != null && !DEFAULT.equals(element.name())) {
          name = element.name();
        } else if (ref != null && !DEFAULT.equals(ref.name())) {
          name = ref.name();
        } else if (ref != null) {
          name = rootElementName(MoreTypes.asTypeElement(type));
        } else {
          name = field.getSimpleName().toString();
        }
        result.put(name, type);
      }
    }
    return result;
  }

  private static String rootElementName(TypeElement type) {
    XmlRootElement root = type.getAnnotation(XmlRootElement.class);
    if (root != null && !DEFAULT.equals(root.name())) {
      return root.name();
    }
    return XmlNames.toXmlName(type.getSimpleName().toString());
  }
}
