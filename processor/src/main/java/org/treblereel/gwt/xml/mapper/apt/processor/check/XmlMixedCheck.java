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
package org.treblereel.gwt.xml.mapper.apt.processor.check;

import jakarta.xml.bind.annotation.XmlAnyAttribute;
import jakarta.xml.bind.annotation.XmlAnyElement;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlList;
import jakarta.xml.bind.annotation.XmlTransient;
import jakarta.xml.bind.annotation.XmlValue;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.lang.annotation.Annotation;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;
import org.treblereel.gwt.xml.mapper.apt.definition.BeanDefinition;
import org.treblereel.gwt.xml.mapper.apt.definition.XmlMixedSupport;
import org.treblereel.gwt.xml.mapper.apt.exception.GenerationException;

/**
 * Checks a class with a mixed-content property ({@link XmlMixedSupport}): one such property, with
 * bean alternatives, and only attributes beside it, since it holds the whole content.
 */
public class XmlMixedCheck implements BeanCheck {

  private static final List<Class<? extends Annotation>> NOT_ALLOWED =
      Arrays.asList(
          XmlElementWrapper.class, XmlList.class, XmlValue.class, XmlJavaTypeAdapter.class);

  @Override
  public void check(TypeElement type, GenerationContext context) {
    Collection<VariableElement> fields = context.getTypeUtils().getAllFieldsIn(type);
    List<VariableElement> mixed =
        fields.stream().filter(XmlMixedSupport::isMixed).collect(Collectors.toList());
    if (mixed.isEmpty()) {
      return;
    }
    if (mixed.size() > 1) {
      throw new GenerationException(
          "A class can have only one @XmlMixed property, but " + type + " has " + mixed);
    }
    VariableElement field = mixed.get(0);
    for (Class<? extends Annotation> annotation : NOT_ALLOWED) {
      if (field.getAnnotation(annotation) != null) {
        throw new GenerationException(
            "@"
                + annotation.getSimpleName()
                + " is not allowed on the @XmlMixed property "
                + describe(field));
      }
    }
    Map<String, TypeMirror> alternatives = XmlMixedSupport.alternatives(field, context);
    if (alternatives.isEmpty() && !allowsNoAlternatives(field)) {
      throw new GenerationException(
          "The @XmlMixed property " + describe(field) + " needs @XmlElements or @XmlElementRefs");
    }
    for (Map.Entry<String, TypeMirror> alternative : alternatives.entrySet()) {
      if (!isBean(alternative.getValue(), context)) {
        throw new GenerationException(
            "The alternatives of the @XmlMixed property "
                + describe(field)
                + " must be beans, but '"
                + alternative.getKey()
                + "' is "
                + alternative.getValue());
      }
    }
    boolean annotatedOnly = BeanDefinition.mapsAnnotatedFieldsOnly(type);
    for (VariableElement other : fields) {
      if (other.equals(field)
          || other.getModifiers().contains(Modifier.STATIC)
          || other.getModifiers().contains(Modifier.TRANSIENT)
          || other.getAnnotation(XmlTransient.class) != null
          || other.getAnnotation(XmlAttribute.class) != null
          || other.getAnnotation(XmlAnyAttribute.class) != null
          || (annotatedOnly && !BeanDefinition.hasMappingAnnotation(other))) {
        continue;
      }
      throw new GenerationException(
          type
              + " has the @XmlMixed property "
              + field.getSimpleName()
              + ", which holds the whole content: it can have only attributes beside it, but "
              + other.getSimpleName()
              + " is an element");
    }
  }

  /** With {@code @XmlAnyElement}, the elements are kept as fragments: alternatives are optional. */
  private static boolean allowsNoAlternatives(VariableElement field) {
    return field.getAnnotation(XmlAnyElement.class) != null;
  }

  private static boolean isBean(TypeMirror type, GenerationContext context) {
    return type.getKind() == TypeKind.DECLARED
        && !context.getTypeUtils().isSimpleType(type)
        && ((javax.lang.model.type.DeclaredType) type).asElement().getKind() != ElementKind.ENUM;
  }

  private static String describe(VariableElement field) {
    return field.getSimpleName() + " of " + field.getEnclosingElement();
  }
}
