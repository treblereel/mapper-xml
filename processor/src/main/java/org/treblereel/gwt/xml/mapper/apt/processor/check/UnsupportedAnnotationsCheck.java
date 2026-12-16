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

import com.google.auto.common.MoreElements;
import jakarta.xml.bind.annotation.XmlAnyElement;
import jakarta.xml.bind.annotation.XmlAttachmentRef;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlInlineBinaryData;
import jakarta.xml.bind.annotation.XmlList;
import jakarta.xml.bind.annotation.XmlMimeType;
import jakarta.xml.bind.annotation.XmlMixed;
import java.lang.annotation.Annotation;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.RecordComponentElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.tools.Diagnostic;
import org.treblereel.gwt.xml.mapper.apt.TypeUtils;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;
import org.treblereel.gwt.xml.mapper.apt.definition.XmlListSupport;
import org.treblereel.gwt.xml.mapper.apt.definition.XmlMixedSupport;

/**
 * Warns about Jakarta XML Binding annotations and attributes that the processor accepts but does
 * not apply, so that a model written for JAXB does not lose data silently. Only what changes the
 * XML at runtime is reported: attributes that only affect schema generation, such as {@code
 * required}, are left alone.
 */
public class UnsupportedAnnotationsCheck implements BeanCheck {

  private static final String JAXB_PACKAGE = "jakarta.xml.bind.annotation";
  private static final String DEFAULT = "##default";
  private static final String NO_DEFAULT_VALUE = "\u0000";
  private static final String IGNORED = " is not supported by mapper-xml and is ignored";

  private static final List<Class<? extends Annotation>> UNSUPPORTED_ON_FIELD =
      Arrays.asList(
          XmlMixed.class, XmlMimeType.class, XmlInlineBinaryData.class, XmlAttachmentRef.class);

  /** Warnings already reported, per element: a type reachable from several beans is seen often. */
  private final Map<Element, Set<String>> reported = new HashMap<>();

  @Override
  public void check(TypeElement type, GenerationContext context) {
    for (VariableElement field : context.getTypeUtils().getAllFieldsIn(type)) {
      checkField(field, context);
    }
    for (ExecutableElement method :
        ElementFilter.methodsIn(context.getProcessingEnv().getElementUtils().getAllMembers(type))) {
      checkMethod(method, context);
    }
  }

  private void checkField(VariableElement field, GenerationContext context) {
    for (Class<? extends Annotation> annotation : UNSUPPORTED_ON_FIELD) {
      if (annotation == XmlMixed.class && XmlMixedSupport.isMixed(field)) {
        continue;
      }
      if (field.getAnnotation(annotation) != null) {
        warn(context, field, "@" + annotation.getSimpleName() + IGNORED);
      }
    }

    XmlAnyElement anyElement = field.getAnnotation(XmlAnyElement.class);
    if (anyElement != null && !isW3cDomHandler(anyElement)) {
      warn(context, field, "@XmlAnyElement(value)" + IGNORED);
    }

    if (field.getAnnotation(XmlList.class) != null
        && !XmlListSupport.isSupported(field.asType(), context)) {
      warn(
          context,
          field,
          "@XmlList on this type is not supported by mapper-xml and is ignored:"
              + " only collections of strings, numbers, booleans and characters are");
    }

    XmlElement element = field.getAnnotation(XmlElement.class);
    if (element != null) {
      if (element.nillable() && isMultiValued(field.asType(), context)) {
        warn(context, field, "@XmlElement(nillable) on an array, collection or map" + IGNORED);
      }
      if (!NO_DEFAULT_VALUE.equals(element.defaultValue())
          && !isSimpleContent(field.asType(), context)) {
        warn(
            context,
            field,
            "@XmlElement(defaultValue) on a property with complex content" + IGNORED);
      }
    }

    XmlElementWrapper wrapper = field.getAnnotation(XmlElementWrapper.class);
    if (wrapper != null && wrapper.nillable()) {
      warn(context, field, "@XmlElementWrapper(nillable)" + IGNORED);
    }
  }

  private void checkMethod(ExecutableElement method, GenerationContext context) {
    if (isRecordAccessor(method)) {
      // the compiler copies the annotations of a record component onto its accessor
      return;
    }
    for (AnnotationMirror annotation : method.getAnnotationMirrors()) {
      TypeElement annotationType = (TypeElement) annotation.getAnnotationType().asElement();
      String pkg = MoreElements.getPackage(annotationType).getQualifiedName().toString();
      if (pkg.equals(JAXB_PACKAGE) || pkg.startsWith(JAXB_PACKAGE + ".")) {
        warn(
            context,
            method,
            "@"
                + annotationType.getSimpleName()
                + " on a method is ignored by mapper-xml, annotate the field instead");
      }
    }
  }

  private static boolean isRecordAccessor(ExecutableElement method) {
    Element owner = method.getEnclosingElement();
    if (!TypeUtils.isRecord(owner)) {
      return false;
    }
    for (RecordComponentElement component : ((TypeElement) owner).getRecordComponents()) {
      if (method.equals(component.getAccessor())) {
        return true;
      }
    }
    return false;
  }

  private static boolean isW3cDomHandler(XmlAnyElement annotation) {
    try {
      return annotation.value().getName().equals("jakarta.xml.bind.annotation.W3CDomHandler");
    } catch (javax.lang.model.type.MirroredTypeException e) {
      return e.getTypeMirror().toString().equals("jakarta.xml.bind.annotation.W3CDomHandler");
    }
  }

  private static boolean isSimpleContent(TypeMirror type, GenerationContext context) {
    return type.getKind().isPrimitive()
        || context.getTypeUtils().isSimpleType(type)
        || (type.getKind() == TypeKind.DECLARED
            && ((DeclaredType) type).asElement().getKind() == ElementKind.ENUM);
  }

  private static boolean isMultiValued(TypeMirror type, GenerationContext context) {
    return type.getKind() == TypeKind.ARRAY
        || context.getTypeUtils().isCollection(type)
        || context.getTypeUtils().isIterable(type)
        || context.getTypeUtils().isMap(type);
  }

  private void warn(GenerationContext context, Element element, String message) {
    if (reported.computeIfAbsent(element, e -> new HashSet<>()).add(message)) {
      context
          .getProcessingEnv()
          .getMessager()
          .printMessage(Diagnostic.Kind.WARNING, message, element);
    }
  }
}
