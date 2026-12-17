/*
 * Copyright © 2020 Treblereel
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
package org.treblereel.gwt.xml.mapper.apt.processor;

import com.google.auto.common.MoreElements;
import com.google.auto.common.MoreTypes;
import jakarta.xml.bind.annotation.XmlAnyAttribute;
import jakarta.xml.bind.annotation.XmlElementRefs;
import jakarta.xml.bind.annotation.XmlElements;
import jakarta.xml.bind.annotation.XmlIDREF;
import jakarta.xml.bind.annotation.XmlTransient;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapters;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.MirroredTypeException;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;
import org.treblereel.gwt.xml.mapper.apt.TypeUtils;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;
import org.treblereel.gwt.xml.mapper.apt.definition.BeanDefinition;
import org.treblereel.gwt.xml.mapper.apt.definition.XmlAnyElementSupport;
import org.treblereel.gwt.xml.mapper.apt.definition.XmlMixedSupport;
import org.treblereel.gwt.xml.mapper.apt.exception.GenerationException;
import org.treblereel.gwt.xml.mapper.apt.generator.MapperGenerator;
import org.treblereel.gwt.xml.mapper.apt.logger.TreeLogger;
import org.treblereel.gwt.xml.mapper.apt.processor.check.BeanCheck;
import org.treblereel.gwt.xml.mapper.apt.processor.check.UnsupportedAnnotationsCheck;
import org.treblereel.gwt.xml.mapper.apt.processor.check.XmlAnyElementCheck;
import org.treblereel.gwt.xml.mapper.apt.processor.check.XmlMixedCheck;
import org.treblereel.gwt.xml.mapper.apt.processor.check.XmlValueBeanCheck;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 3/11/20
 */
public class BeanProcessor {

  private final GenerationContext context;
  private final TreeLogger logger;
  private final Set<TypeElement> annotatedBeans;
  private final Set<TypeElement> beans = new HashSet<>();
  private final TypeUtils typeUtils;
  private final MapperGenerator mapperGenerator;

  private final Set<BeanCheck> beanChecks =
      new HashSet<BeanCheck>() {
        {
          add(new XmlValueBeanCheck());
          add(new XmlMixedCheck());
          add(new XmlAnyElementCheck());
          add(new UnsupportedAnnotationsCheck());
        }
      };

  public BeanProcessor(
      GenerationContext context, TreeLogger logger, Set<TypeElement> annotatedBeans) {
    this.context = context;
    this.logger = logger;
    this.annotatedBeans = annotatedBeans;
    this.typeUtils = context.getTypeUtils();
    this.mapperGenerator = new MapperGenerator(context, logger);
  }

  public void process() {
    annotatedBeans.forEach(this::processBean);
    beans.forEach(context::addBeanDefinition);
    context.getBeans().stream()
        .filter(elm -> context.getTypeRegistry().get(elm.getElement().toString()) == null)
        .filter(
            elm ->
                !MoreTypes.asTypeElement(elm.getBean()).getModifiers().contains(Modifier.ABSTRACT))
        .filter(type -> !hasXmlAdapter(type.getElement()))
        .forEach(mapperGenerator::generate);
  }

  private void processBean(TypeElement bean) {
    if (bean.getAnnotation(XMLMapper.class) != null
        && bean.getAnnotation(XmlTransient.class) != null) {
      throw new GenerationException(
          bean + " is @XmlTransient: as in JAXB, a @XmlTransient class is not mapped");
    }
    if (!beans.contains(bean)) {
      beans.add(checkBean(bean));
      context.getTypeUtils().getAllFieldsIn(bean).forEach(this::processField);
    }
  }

  private void processField(VariableElement field) {
    if (checkField(field) && XmlAnyElementSupport.isAnyElement(field)) {
      // fragments, not beans
      return;
    }
    if (checkField(field) && XmlMixedSupport.isMixed(field)) {
      // the items are text and the alternatives, not the declared item type
      XmlMixedSupport.alternatives(field, context).values().forEach(this::checkTypeAndAdd);
      return;
    }
    if (checkField(field)) {
      // Ensure the serializer/deserializer is generated for the fields concrete type, considering
      // XmlElement and XmlElementRef types
      TypeMirror typeMirror = typeUtils.getTypeMirror(field).orElse(field.asType());
      if (field.getAnnotation(XmlElements.class) == null
          && field.getAnnotation(XmlElementRefs.class) == null) {
        checkNotTransient(field, typeMirror);
      }
      checkTypeAndAdd(typeMirror);
    }
  }

  /**
   * Rejects a property whose type, or item type, is a {@code @XmlTransient} class: as in JAXB, such
   * a class is not mapped itself, only its subclasses are. The element choices of {@code
   * XmlElements} and {@code XmlElementRefs} name concrete classes and are not checked.
   */
  private void checkNotTransient(VariableElement field, TypeMirror type) {
    TypeMirror item = type;
    if (item.getKind().equals(TypeKind.ARRAY)) {
      item = ((ArrayType) item).getComponentType();
    } else if (typeUtils.isCollection(item)
        && !((DeclaredType) item).getTypeArguments().isEmpty()) {
      item = ((DeclaredType) item).getTypeArguments().get(0);
    }
    if (item.getKind().equals(TypeKind.DECLARED)
        && MoreTypes.asElement(item).getAnnotation(XmlTransient.class) != null) {
      throw new GenerationException(
          "The property ["
              + field.getSimpleName()
              + "] of ["
              + field.getEnclosingElement()
              + "] is of type "
              + MoreTypes.asElement(item)
              + ", but "
              + MoreTypes.asElement(item)
              + " is @XmlTransient: as in JAXB, a @XmlTransient class is not mapped, only its"
              + " subclasses are");
    }
  }

  private void checkTypeAndAdd(TypeMirror type) {
    if (type.getKind().equals(TypeKind.DECLARED)
        && MoreTypes.asTypeElement(type)
            .getQualifiedName()
            .contentEquals(Object.class.getCanonicalName())) {
      // Object is not a bean: element choices name the classes it can hold
      return;
    }
    if (context
            .getTypeRegistry()
            .get(context.getProcessingEnv().getTypeUtils().erasure(type).toString())
        == null) {
      if (type.getKind().equals(TypeKind.ARRAY)) {
        ArrayType arrayType = (ArrayType) type;

        if (!context.getTypeUtils().isSimpleType(arrayType.getComponentType())) {
          processBean(typeUtils.toTypeElement(arrayType.getComponentType()));
        }
      } else if (MoreTypes.isType(type)
          && !MoreTypes.asElement(type).getKind().equals(ElementKind.ENUM)) {
        processBean(typeUtils.toTypeElement(type));
      }
    }

    if (context.getTypeUtils().isCollection(type)) {
      DeclaredType collection = (DeclaredType) type;
      collection.getTypeArguments().forEach(this::checkTypeAndAdd);
    }

    if (context.getTypeUtils().isMap(type)) {
      DeclaredType collection = (DeclaredType) type;
      collection.getTypeArguments().forEach(this::checkTypeAndAdd);
    }
  }

  private boolean checkField(VariableElement field) {
    if (field.getModifiers().contains(Modifier.STATIC)
        || field.getModifiers().contains(Modifier.TRANSIENT)
        || field.getAnnotation(XmlTransient.class) != null
        || (field.getModifiers().contains(Modifier.FINAL) && !TypeUtils.isRecordComponent(field))
        || hasXmlAdapter(field)) {
      return false;
    }
    if (field.getAnnotation(XmlAnyAttribute.class) != null) {
      // a map of attribute names to values: there is no bean to process
      return false;
    }
    if (TypeUtils.isRecordComponent(field)) {
      // read through its accessor, given to the canonical constructor: no setter
      return true;
    }
    if (!field.getModifiers().contains(Modifier.PRIVATE)
        || typeUtils.hasGetter(field) && typeUtils.hasSetter(field)) {
      return true;
    }

    if (!typeUtils.hasGetter(field)) {
      throw new GenerationException(
          String.format(
              "Unable to find suitable getter for [%s] in [%s].",
              field.getSimpleName(), field.getEnclosingElement()));
    }

    if (!typeUtils.hasSetter(field)) {
      throw new GenerationException(
          String.format(
              "Unable to find suitable setter for [%s] in [%s]",
              field.getSimpleName(), field.getEnclosingElement()));
    }

    throw new GenerationException(
        String.format(
            "Unable to process [%s] in [%s]", field.getSimpleName(), field.getEnclosingElement()));
  }

  private boolean hasXmlAdapter(Element field) {
    if (field.getAnnotation(XmlJavaTypeAdapter.class) != null) {
      return true;
    }

    if (MoreElements.getPackage(field).getAnnotation(XmlJavaTypeAdapters.class) != null) {
      for (XmlJavaTypeAdapter typeAdapter :
          MoreElements.getPackage(field).getAnnotation(XmlJavaTypeAdapters.class).value()) {
        try {
          typeAdapter.type();
        } catch (MirroredTypeException e) {
          if (context
              .getProcessingEnv()
              .getTypeUtils()
              .isSameType(e.getTypeMirror(), field.asType())) {
            return true;
          }
        }
      }
    }
    return false;
  }

  private TypeElement checkBean(TypeElement type) {
    if (type.getModifiers().contains(Modifier.PRIVATE)) {
      throw new GenerationException("A @XMLMapper bean [" + type + "] must be public");
    }

    if (type.getEnclosingElement().getKind().isClass()
        && !type.getModifiers().contains(Modifier.STATIC)) {
      throw new GenerationException("A @XMLMapper bean [" + type + "] must be static");
    }

    List<ExecutableElement> constructors = ElementFilter.constructorsIn(type.getEnclosedElements());
    if (TypeUtils.isRecord(type)) {
      // a record is created by its canonical constructor once all its components are read
      constructors = java.util.Collections.emptyList();
      checkRecord(type);
    } else if (BeanDefinition.getFactoryMethod(type) != null) {
      // instances are created by the factory method of @XmlType, not by a constructor
      constructors = java.util.Collections.emptyList();
    }
    if (!constructors.isEmpty()) {
      long nonArgConstructorCount =
          constructors.stream()
              .filter(constr -> !constr.getModifiers().contains(Modifier.PRIVATE))
              .filter(constr -> constr.getParameters().isEmpty())
              .count();
      if (nonArgConstructorCount != 1) {
        throw new GenerationException(
            "A @XMLMapper bean [" + type + "] must have a non-private non-arg constructor");
      }
    }
    beanChecks.forEach(check -> check.check(type, context));

    return type;
  }

  /**
   * A record is created once, at the end of its element: an {@code @XmlIDREF} component, which is
   * set when the whole document has been read, cannot be given to it.
   */
  private void checkRecord(TypeElement type) {
    for (VariableElement field : ElementFilter.fieldsIn(type.getEnclosedElements())) {
      if (TypeUtils.isRecordComponent(field) && field.getAnnotation(XmlIDREF.class) != null) {
        throw new GenerationException(
            "@XmlIDREF is not supported on a record component: ["
                + type
                + "."
                + field.getSimpleName()
                + "] is resolved after the record is created");
      }
    }
  }
}
