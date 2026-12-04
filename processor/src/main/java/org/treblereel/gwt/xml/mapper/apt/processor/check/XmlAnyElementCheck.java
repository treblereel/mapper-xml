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

import jakarta.xml.bind.annotation.XmlAnyElement;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlList;
import jakarta.xml.bind.annotation.XmlValue;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.lang.annotation.Annotation;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;
import org.treblereel.gwt.xml.mapper.apt.definition.XmlAnyElementSupport;
import org.treblereel.gwt.xml.mapper.apt.definition.XmlMixedSupport;
import org.treblereel.gwt.xml.mapper.apt.exception.GenerationException;

/** Checks the {@code @XmlAnyElement} properties of a class, see {@link XmlAnyElementSupport}. */
public class XmlAnyElementCheck implements BeanCheck {

  private static final List<Class<? extends Annotation>> NOT_ALLOWED =
      Arrays.asList(
          XmlElementWrapper.class,
          XmlList.class,
          XmlValue.class,
          XmlAttribute.class,
          XmlJavaTypeAdapter.class);

  @Override
  public void check(TypeElement type, GenerationContext context) {
    List<VariableElement> fields =
        context.getTypeUtils().getAllFieldsIn(type).stream()
            .filter(f -> f.getAnnotation(XmlAnyElement.class) != null)
            .collect(Collectors.toList());
    if (fields.size() > 1) {
      throw new GenerationException(
          "A class can have only one @XmlAnyElement property, but " + type + " has " + fields);
    }
    for (VariableElement field : fields) {
      for (Class<? extends Annotation> annotation : NOT_ALLOWED) {
        if (field.getAnnotation(annotation) != null) {
          throw new GenerationException(
              "@"
                  + annotation.getSimpleName()
                  + " is not allowed on the @XmlAnyElement property "
                  + describe(field));
        }
      }
      if (!XmlMixedSupport.isMixed(field) && !XmlAnyElementSupport.isAnyElement(field)) {
        throw new GenerationException(
            "The @XmlAnyElement property "
                + describe(field)
                + " must be Object, List<Object>, Collection<Object> or List<XmlFragment>,"
                + " but is "
                + field.asType());
      }
    }
  }

  private static String describe(VariableElement field) {
    return field.getSimpleName() + " of " + field.getEnclosingElement();
  }
}
