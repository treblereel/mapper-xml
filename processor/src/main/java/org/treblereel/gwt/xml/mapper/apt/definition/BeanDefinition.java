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
package org.treblereel.gwt.xml.mapper.apt.definition;

import com.google.auto.common.MoreElements;
import com.google.auto.common.MoreTypes;
import jakarta.xml.bind.annotation.XmlAccessOrder;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorOrder;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlCData;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementRef;
import jakarta.xml.bind.annotation.XmlElementRefs;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlElements;
import jakarta.xml.bind.annotation.XmlNs;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlSchema;
import jakarta.xml.bind.annotation.XmlSeeAlso;
import jakarta.xml.bind.annotation.XmlTransient;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlValue;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.MirroredTypeException;
import javax.lang.model.type.MirroredTypesException;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import org.treblereel.gwt.xml.mapper.api.annotation.TargetNamespace;
import org.treblereel.gwt.xml.mapper.api.annotation.XmlUnwrappedCollection;
import org.treblereel.gwt.xml.mapper.api.annotation.XmlXsiType;
import org.treblereel.gwt.xml.mapper.api.utils.Pair;
import org.treblereel.gwt.xml.mapper.apt.TypeUtils;
import org.treblereel.gwt.xml.mapper.apt.XmlNames;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;
import org.treblereel.gwt.xml.mapper.apt.exception.GenerationException;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 4/1/20
 */
public class BeanDefinition extends Definition {

  private final TypeElement element;
  private final XmlRootElement xmlRootElement;
  private final XmlType xmlType;
  private final XmlSchema xmlSchema;
  private final XmlAccessorType xmlAccessorType;
  private final XmlSeeAlso xmlSeeAlso;
  private Set<PropertyDefinition> fields = new LinkedHashSet<>();

  /** The annotations that map a field when the bean uses {@link XmlAccessType#NONE}. */
  private static final List<Class<? extends Annotation>> MAPPING_ANNOTATIONS =
      Arrays.asList(
          XmlAttribute.class,
          XmlCData.class,
          XmlElement.class,
          XmlElements.class,
          XmlElementRef.class,
          XmlElementRefs.class,
          XmlElementWrapper.class,
          XmlValue.class,
          XmlJavaTypeAdapter.class,
          XmlUnwrappedCollection.class);

  private static final String DEFAULT = "##default";

  public BeanDefinition(TypeElement element, GenerationContext context) {
    super(element.asType(), context);
    this.element = element;

    xmlRootElement = getElement().getAnnotation(XmlRootElement.class);
    xmlType = getElement().getAnnotation(XmlType.class);
    xmlAccessorType = getElement().getAnnotation(XmlAccessorType.class);
    xmlSchema = MoreElements.getPackage(element).getAnnotation(XmlSchema.class);
    xmlSeeAlso = getElement().getAnnotation(XmlSeeAlso.class);

    loadProperties();
  }

  /**
   * Tells whether only annotated fields of the type are mapped, which is the case for {@link
   * XmlAccessType#NONE}. Since we can't use reflection, the other access types are all processed as
   * the default: every field is mapped.
   *
   * @param type the bean type
   * @return true if fields without a mapping annotation are not mapped
   */
  public static boolean mapsAnnotatedFieldsOnly(TypeElement type) {
    XmlAccessorType accessorType = type.getAnnotation(XmlAccessorType.class);
    return accessorType != null && accessorType.value().equals(XmlAccessType.NONE);
  }

  /**
   * Tells whether the field carries an annotation that maps it to XML.
   *
   * @param field the field
   * @return true if the field is mapped even when the bean uses {@link XmlAccessType#NONE}
   */
  public static boolean hasMappingAnnotation(Element field) {
    for (Class<? extends Annotation> annotation : MAPPING_ANNOTATIONS) {
      if (field.getAnnotation(annotation) != null) {
        return true;
      }
    }
    return false;
  }

  public TypeElement getElement() {
    return element;
  }

  private void loadProperties() {
    boolean annotatedOnly = mapsAnnotatedFieldsOnly(element);
    Predicate<VariableElement> isAnnotated = field -> !annotatedOnly || hasMappingAnnotation(field);

    Stream<PropertyDefinition> stream = getPropertyDefinitionAsStream(isAnnotated);

    if (xmlType == null || Arrays.stream(xmlType.propOrder()).allMatch(p -> p.equals(""))) {
      stream.collect(Collectors.toList()).stream()
          .collect(
              Collectors.groupingBy(
                  p -> p.getProperty().getEnclosingElement(),
                  LinkedHashMap::new,
                  Collectors.toList()))
          .forEach(
              (declaringClass, properties) -> {
                if (isAlphabetical((TypeElement) declaringClass)) {
                  properties.sort(
                      Comparator.comparing(p -> p.getProperty().getSimpleName().toString()));
                }
                fields.addAll(properties);
              });
    } else {
      Set<String> propOrder = new LinkedHashSet<>(Arrays.asList(xmlType.propOrder()));
      Map<String, PropertyDefinition> temp =
          stream.collect(Collectors.toMap(PropertyDefinition::getPropertyName, x -> x));
      for (String s : propOrder) {
        if (temp.containsKey(s)) {
          fields.add(temp.get(s));
        } else if (temp.values().stream()
            .anyMatch(p -> p.getProperty().getSimpleName().toString().equals(s))) {
          temp.entrySet().stream()
              .filter(e -> e.getValue().getProperty().getSimpleName().toString().equals(s))
              .findFirst()
              .ifPresent(e -> fields.add(e.getValue()));
        } else {
          throw new GenerationException(
              "Property "
                  + s
                  + " appears in @XmlType.propOrder, but no such property exists."
                  + getElement());
        }
      }
      temp.entrySet().stream()
          .filter(v -> !propOrder.contains(v.getKey()))
          .forEach(v -> fields.add(v.getValue()));
    }
  }

  /**
   * Tells whether the properties declared in a class are ordered by name: {@code
   * XmlAccessorOrder(ALPHABETICAL)} on the class, inherited from a superclass, or on its package.
   * The properties of a superclass still come before those of its subclasses.
   */
  private static boolean isAlphabetical(TypeElement declaringClass) {
    XmlAccessorOrder order = declaringClass.getAnnotation(XmlAccessorOrder.class);
    if (order == null) {
      order = MoreElements.getPackage(declaringClass).getAnnotation(XmlAccessorOrder.class);
    }
    return order != null && order.value() == XmlAccessOrder.ALPHABETICAL;
  }

  private Stream<PropertyDefinition> getPropertyDefinitionAsStream(
      Predicate<VariableElement> isAnnotated) {
    return context.getTypeUtils().getAllFieldsIn(element).stream()
        .filter(field -> !field.getModifiers().contains(Modifier.STATIC))
        // the fields of a record are final: they are its components
        .filter(
            field ->
                !field.getModifiers().contains(Modifier.FINAL)
                    || TypeUtils.isRecordComponent(field))
        .filter(field -> !field.getModifiers().contains(Modifier.TRANSIENT))
        .filter(field -> field.getAnnotation(XmlTransient.class) == null)
        .filter(isAnnotated)
        .map(
            field -> {
              PropertyDefinition propertyDefinition = new PropertyDefinition(field, context);
              if (TypeUtils.hasTypeParameter(field.asType())) {
                TypeMirror typeMirror =
                    context
                        .getProcessingEnv()
                        .getTypeUtils()
                        .asMemberOf((DeclaredType) element.asType(), field);
                propertyDefinition.setBean(typeMirror);
              }
              return propertyDefinition;
            });
  }

  public Set<PropertyDefinition> getFields() {
    return fields;
  }

  @Override
  public int hashCode() {
    return Objects.hash(element);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof BeanDefinition)) {
      return false;
    }
    BeanDefinition that = (BeanDefinition) o;
    return Objects.equals(element, that.element);
  }

  @Override
  public String toString() {
    return "BeanDefinition{" + "element=" + element + '}';
  }

  /**
   * Returns the factory method that creates instances of a type, set with {@code
   * XmlType(factoryClass, factoryMethod)}: a static no-arg method of the factory class, the type
   * itself by default, as JAXB requires.
   *
   * @param type the bean type
   * @return the factory method, or null if instances are created with the constructor
   */
  public static ExecutableElement getFactoryMethod(TypeElement type) {
    XmlType xmlType = type.getAnnotation(XmlType.class);
    if (xmlType == null || xmlType.factoryMethod().isEmpty()) {
      return null;
    }
    TypeElement factoryClass = type;
    try {
      xmlType.factoryClass();
    } catch (MirroredTypeException e) {
      TypeElement declared = MoreTypes.asTypeElement(e.getTypeMirror());
      if (!declared.getQualifiedName().contentEquals(XmlType.DEFAULT.class.getCanonicalName())) {
        factoryClass = declared;
      }
    }
    for (ExecutableElement method : ElementFilter.methodsIn(factoryClass.getEnclosedElements())) {
      if (method.getSimpleName().contentEquals(xmlType.factoryMethod())
          && method.getParameters().isEmpty()
          && method.getModifiers().contains(Modifier.STATIC)) {
        return method;
      }
    }
    throw new GenerationException(
        "Factory class "
            + factoryClass
            + " does not have a static no-arg factory method "
            + xmlType.factoryMethod()
            + " for "
            + type);
  }

  /**
   * Returns the name of the root element: {@code @XmlRootElement(name)}, else the class name
   * converted as JAXB does, {@code Person} to {@code person}.
   */
  public String getXmlRootElement() {
    if (xmlRootElement != null && !xmlRootElement.name().equals(DEFAULT)) {
      return xmlRootElement.name();
    }
    return XmlNames.toXmlName(getElement().getSimpleName().toString());
  }

  /**
   * Returns the name of the type, the value of {@code xsi:type} for it: {@code @XmlType(name)},
   * else the class name converted as JAXB does.
   */
  public String getXmlTypeName() {
    if (xmlType != null && !xmlType.name().equals(DEFAULT) && !xmlType.name().isEmpty()) {
      return xmlType.name();
    }
    return XmlNames.toXmlName(getElement().getSimpleName().toString());
  }

  /**
   * Returns the names this type was known by before the JAXB naming rules were followed: its class
   * name and its root element name. They are still accepted when reading.
   */
  public Set<String> getLegacyNames() {
    Set<String> result = new LinkedHashSet<>();
    result.add(getElement().getSimpleName().toString());
    result.add(getXmlRootElement());
    return result;
  }

  public List<Pair<String, String>> getXmlNs() {
    List<Pair<String, String>> result = new ArrayList<>();
    if (xmlSchema != null && !xmlSchema.namespace().isEmpty()) {
      result.add(new Pair<>(null, xmlSchema.namespace()));
    } else if (xmlRootElement != null && !xmlRootElement.namespace().equals(DEFAULT)) {
      result.add(new Pair<>(null, xmlRootElement.namespace()));
    }

    if (xmlSchema != null && xmlSchema.xmlns().length > 0) {
      for (XmlNs xmln : xmlSchema.xmlns()) {
        result.add(new Pair<>(xmln.prefix(), xmln.namespaceURI()));
      }
    }

    return result;
  }

  /**
   * Returns the namespace of the root element of the bean. {@code @XmlRootElement(namespace)} and
   * {@code @XmlType(namespace)} can both be set: the latter is the namespace of the qualified local
   * elements of the class.
   */
  public String getNamespace() {
    if (xmlRootElement != null && !xmlRootElement.namespace().equals(DEFAULT)) {
      return xmlRootElement.namespace();
    }

    if (xmlType != null && !xmlType.namespace().equals(DEFAULT)) {
      return xmlType.namespace();
    }

    if (xmlSchema != null && !xmlSchema.namespace().isEmpty()) {
      return xmlSchema.namespace();
    }

    return null;
  }

  public String getSchemaLocation() {
    if (xmlSchema != null && !xmlSchema.location().equals("##generate")) {
      return xmlSchema.location();
    }
    return null;
  }

  public String[] getXsiType() {
    if (element.getAnnotation(XmlXsiType.class) != null) {
      return element.getAnnotation(XmlXsiType.class).value();
    }
    return null;
  }

  public XmlAccessType getAccessorType() {
    if (this.xmlAccessorType == null) {
      return XmlAccessType.PROPERTY;
    }

    return this.xmlAccessorType.value();
  }

  public String getSimpleName() {
    return getElement().getSimpleName().toString();
  }

  public String getQualifiedName() {
    return getElement().getQualifiedName().toString();
  }

  public Pair<String, String> getTargetNamespace() {
    TargetNamespace targetNamespace = getElement().getAnnotation(TargetNamespace.class);
    if (targetNamespace != null) {
      return new Pair<>(targetNamespace.prefix(), targetNamespace.namespace());
    }
    return null;
  }

  public TypeElement[] getXmlSeeAlso() {
    if (xmlSeeAlso != null) {
      try {
        xmlSeeAlso.value();
      } catch (MirroredTypesException e) {
        TypeElement[] result = new TypeElement[e.getTypeMirrors().size()];
        for (int i = 0; i < e.getTypeMirrors().size(); i++) {
          result[i] = MoreTypes.asTypeElement(e.getTypeMirrors().get(i));
        }
        return result;
      }
    }
    return null;
  }
}
