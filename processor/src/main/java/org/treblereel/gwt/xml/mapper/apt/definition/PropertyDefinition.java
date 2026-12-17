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

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.google.auto.common.MoreElements;
import com.google.auto.common.MoreTypes;
import jakarta.xml.bind.annotation.XmlAnyAttribute;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlCData;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementRef;
import jakarta.xml.bind.annotation.XmlElementRefs;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlElements;
import jakarta.xml.bind.annotation.XmlID;
import jakarta.xml.bind.annotation.XmlIDREF;
import jakarta.xml.bind.annotation.XmlList;
import jakarta.xml.bind.annotation.XmlNsForm;
import jakarta.xml.bind.annotation.XmlSchema;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.XmlValue;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapters;
import java.util.Map;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.MirroredTypeException;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import org.treblereel.gwt.xml.mapper.api.PropertyType;
import org.treblereel.gwt.xml.mapper.api.annotation.XmlTypeAdapter;
import org.treblereel.gwt.xml.mapper.api.annotation.XmlUnwrappedCollection;
import org.treblereel.gwt.xml.mapper.api.utils.Pair;
import org.treblereel.gwt.xml.mapper.apt.TypeUtils;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;
import org.treblereel.gwt.xml.mapper.apt.exception.GenerationException;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 4/1/20
 */
public class PropertyDefinition extends Definition {

  public static final String DEFAULT = "##default";
  private final VariableElement property;

  protected PropertyDefinition(VariableElement property, GenerationContext context) {
    super(property.asType(), context);
    this.property = property;
  }

  public Expression getFieldDeserializer(CompilationUnit cu) {
    FieldDefinition fieldDefinition = propertyDefinitionFactory.getFieldDefinition(this);
    Expression result = fieldDefinition.getFieldDeserializer(this, cu);
    if (isCData()) {
      String value =
          PropertyType.class.getCanonicalName()
              + "."
              + (getCData().value() ? "CDATA" : "CDATA_INLINE");
      result = new MethodCallExpr(result, "setPropertyType").addArgument(new NameExpr(value));
    }
    return result;
  }

  public boolean isCData() {
    return bean.toString().equals(String.class.getCanonicalName())
        && property.getAnnotation(XmlCData.class) != null;
  }

  public XmlCData getCData() {
    return property.getAnnotation(XmlCData.class);
  }

  public Expression getFieldSerializer(CompilationUnit cu) {
    FieldDefinition fieldDefinition = propertyDefinitionFactory.getFieldDefinition(this);
    return fieldDefinition.getFieldSerializer(this, cu);
  }

  public String getPropertyName() {
    if (property.getAnnotation(XmlElementWrapper.class) != null
        && !property.getAnnotation(XmlElementWrapper.class).name().equals(DEFAULT)) {
      if (isElementChoice()) {
        return property.getAnnotation(XmlElementWrapper.class).name();
      }
    }

    if (property.getAnnotation(XmlElement.class) != null
        && !property.getAnnotation(XmlElement.class).name().equals(DEFAULT)) {
      return property.getAnnotation(XmlElement.class).name();
    }

    if (property.getAnnotation(XmlAttribute.class) != null
        && !property.getAnnotation(XmlAttribute.class).name().equals(DEFAULT)) {
      return property.getAnnotation(XmlAttribute.class).name();
    }

    return property.getSimpleName().toString();
  }

  public String getNamespace() {
    if (property.getAnnotation(XmlElementRef.class) != null
        || property.getAnnotation(XmlElementRefs.class) != null) {
      // the element of a reference is the root element of the referenced type, in its namespace
      return null;
    }

    if (property.getAnnotation(XmlElement.class) != null
        && !property.getAnnotation(XmlElement.class).namespace().equals(DEFAULT)) {
      return property.getAnnotation(XmlElement.class).namespace();
    }

    if (property.getAnnotation(XmlAttribute.class) != null
        && !property.getAnnotation(XmlAttribute.class).namespace().equals(DEFAULT)) {
      return property.getAnnotation(XmlAttribute.class).namespace();
    }

    if (isXmlValue()) {
      return null;
    }
    if (isAttribute()) {
      // an attribute without a prefix has no namespace, unless attributeFormDefault = QUALIFIED
      XmlSchema schema = MoreElements.getPackage(property).getAnnotation(XmlSchema.class);
      return schema != null && schema.attributeFormDefault() == XmlNsForm.QUALIFIED
          ? emptyToNull(getClassNamespace())
          : null;
    }
    return isQualified() ? getClassNamespace() : "";
  }

  /**
   * Returns the namespace of the class declaring the property, the one its qualified local elements
   * are in: {@code @XmlType(namespace)}, else the namespace of {@code @XmlSchema} on its package,
   * else no namespace.
   */
  private String getClassNamespace() {
    XmlType xmlType = property.getEnclosingElement().getAnnotation(XmlType.class);
    if (xmlType != null && !xmlType.namespace().equals(DEFAULT)) {
      return xmlType.namespace();
    }
    XmlSchema schema = MoreElements.getPackage(property).getAnnotation(XmlSchema.class);
    return schema != null ? schema.namespace() : "";
  }

  private static String emptyToNull(String namespace) {
    return namespace == null || namespace.isEmpty() ? null : namespace;
  }

  /**
   * Tells whether the element of this property is in the namespace of its class. As Jakarta XML
   * Binding requires, an element without an explicit namespace has no namespace unless the package
   * of the class declaring the property is {@code @XmlSchema(elementFormDefault = QUALIFIED)}.
   * Attributes and {@code @XmlValue} have no element of their own and are reported as qualified.
   */
  public boolean isQualified() {
    if (isAttribute() || isXmlValue()) {
      return true;
    }
    XmlElement element = property.getAnnotation(XmlElement.class);
    if (element != null && !element.namespace().equals(DEFAULT)) {
      return true;
    }
    XmlSchema schema = MoreElements.getPackage(property).getAnnotation(XmlSchema.class);
    return schema != null && schema.elementFormDefault() == XmlNsForm.QUALIFIED;
  }

  private boolean isWrapperQualified() {
    XmlSchema schema = MoreElements.getPackage(property).getAnnotation(XmlSchema.class);
    return schema != null && schema.elementFormDefault() == XmlNsForm.QUALIFIED;
  }

  /**
   * @return true if the property holds the attributes that no other property maps
   */
  public boolean isXmlAnyAttribute() {
    return property.getAnnotation(XmlAnyAttribute.class) != null;
  }

  public boolean isAttribute() {
    if (isXmlAnyAttribute()) {
      return true;
    }
    if (getBean().getKind().equals(TypeKind.DECLARED)
        && MoreTypes.asElement(getBean()).getAnnotation(XmlTypeAdapter.class) != null) {
      return MoreTypes.asElement(getBean()).getAnnotation(XmlTypeAdapter.class).isAttribute();
    }

    if (property.getAnnotation(XmlElement.class) != null
        && property.getAnnotation(XmlAttribute.class) != null) {
      throw new GenerationException(
          "The property ["
              + property.getSimpleName()
              + "] "
              + "at ["
              + property.getEnclosingElement()
              + "] annotated with @XmlElement and @XmlAttribute, it's only possible to use one of them.");
    }

    return property.getAnnotation(XmlAttribute.class) != null;
  }

  public boolean isWrapped() {
    return property.getAnnotation(XmlElementWrapper.class) != null;
  }

  /**
   * Tells whether a null value is written as {@code xsi:nil="true"}. Only single-valued properties
   * are supported: for arrays, collections and maps {@code nillable} is still ignored.
   */
  public boolean isNillable() {
    XmlElement element = property.getAnnotation(XmlElement.class);
    if (element == null || !element.nillable() || isAttribute() || isXmlValue()) {
      return false;
    }
    TypeMirror type = getBean();
    return !type.getKind().equals(TypeKind.ARRAY)
        && !context.getTypeUtils().isCollection(type)
        && !context.getTypeUtils().isIterable(type)
        && !context.getTypeUtils().isMap(type);
  }

  /**
   * @return true if the property references objects by their {@code @XmlID}
   */
  public boolean isXmlIdRef() {
    return property.getAnnotation(XmlIDREF.class) != null;
  }

  /**
   * @return true if the property is a collection of {@code @XmlIDREF} references
   */
  public boolean isXmlIdRefCollection() {
    return isXmlIdRef() && XmlIdRefFieldDefinition.isCollection(getBean(), context);
  }

  /**
   * @return true if the property holds the identifier of the bean
   */
  public boolean isXmlId() {
    return property.getAnnotation(XmlID.class) != null;
  }

  /**
   * @return the class to instantiate for a collection of references
   */
  public String getXmlIdRefCollectionClass() {
    String result = XmlListSupport.collectionClass(getBean());
    if (result == null) {
      throw new GenerationException(
          "Unable to instantiate " + getBean() + " for @XmlIDREF " + property);
    }
    return result;
  }

  /**
   * @return the {@code XmlElement(defaultValue)} of a property with simple content, or null
   */
  public String getDefaultValue() {
    XmlElement element = property.getAnnotation(XmlElement.class);
    if (element == null || "\u0000".equals(element.defaultValue()) || isAttribute()) {
      return null;
    }
    TypeMirror type = getBean();
    boolean simple =
        type.getKind().isPrimitive()
            || context.getTypeUtils().isSimpleType(type)
            || (type.getKind().equals(TypeKind.DECLARED)
                && MoreTypes.asElement(type).getKind().equals(ElementKind.ENUM));
    return simple ? element.defaultValue() : null;
  }

  /**
   * Tells whether the property is an array, a collection or an iterable whose items are written as
   * separate elements, each of which an element order can place: not wrapped, not an {@code
   * XmlList} value, not a map, a 2D array or a {@code byte[]}.
   */
  public boolean isRepeatedElement() {
    TypeMirror type = getBean();
    boolean array = type.getKind().equals(TypeKind.ARRAY);
    if (!array
        && !context.getTypeUtils().isCollection(type)
        && !context.getTypeUtils().isIterable(type)) {
      return false;
    }
    if (isWrapped() || isAttribute() || isXmlValue() || isXmlMixed()) {
      return false;
    }
    if (property.getAnnotation(XmlList.class) != null
        && XmlListSupport.isSupported(type, context)) {
      return false;
    }
    if (array) {
      TypeMirror component = ((ArrayType) type).getComponentType();
      return !component.getKind().equals(TypeKind.ARRAY)
          && !component.getKind().equals(TypeKind.BYTE);
    }
    return true;
  }

  /**
   * @return true if the property holds unmapped elements, see {@link XmlAnyElementSupport}
   */
  public boolean isXmlAnyElement() {
    return XmlAnyElementSupport.isAnyElement(property);
  }

  /**
   * @return true if the property holds mixed content, see {@link XmlMixedSupport}
   */
  public boolean isXmlMixed() {
    return XmlMixedSupport.isMixed(property);
  }

  public boolean isXmlValue() {
    return property.getAnnotation(XmlValue.class) != null;
  }

  /**
   * Tells whether the element of the property is chosen by the type of its value, with {@code
   * XmlElements} or {@code XmlElementRefs}, rather than named after the property.
   */
  public boolean isElementChoice() {
    return property.getAnnotation(XmlElements.class) != null
        || property.getAnnotation(XmlElementRefs.class) != null;
  }

  /**
   * @return the element names of an {@link #isElementChoice() element choice} and their types, or
   *     null
   */
  public Map<String, TypeMirror> getElementChoices() {
    if (asTypeMirror() == null) {
      return null;
    }
    if (property.getAnnotation(XmlElements.class) != null) {
      return TypeUtils.getXmlElements(context, getProperty(), XmlElements.class);
    }
    return getXmlElementRefs();
  }

  public boolean isUnWrapped() {
    if (isElementChoice()) {
      if (property.getAnnotation(XmlElementWrapper.class) != null) {
        return false;
      }
      return true;
    }

    if (property.getAnnotation(XmlUnwrappedCollection.class) != null) {
      if (getBean().getKind().equals(TypeKind.ARRAY)
          || context.getTypeUtils().isCollection(getBean())
          || context.getTypeUtils().isIterable(getBean())) return true;
    }
    return false;
  }

  public boolean hasXmlSeeAlso() {
    return getXmlSeeAlso() != null;
  }

  public boolean hasXmlJavaTypeAdapter() {
    if (property.getAnnotation(XmlJavaTypeAdapter.class) != null) {
      return true;
    }
    if (MoreElements.getPackage(property).getAnnotation(XmlJavaTypeAdapters.class) != null) {

      if (MoreElements.getPackage(property).getAnnotation(XmlJavaTypeAdapters.class) != null) {
        for (XmlJavaTypeAdapter typeAdapter :
            MoreElements.getPackage(property).getAnnotation(XmlJavaTypeAdapters.class).value()) {
          try {
            typeAdapter.type();
          } catch (MirroredTypeException e) {
            if (context
                .getProcessingEnv()
                .getTypeUtils()
                .isSameType(e.getTypeMirror(), property.asType())) {
              return true;
            }
          }
        }
      }
    }
    return false;
  }

  public XmlJavaTypeAdapter getXmlJavaTypeAdapter() {
    if (property.getAnnotation(XmlJavaTypeAdapter.class) != null) {
      return property.getAnnotation(XmlJavaTypeAdapter.class);
    }
    if (MoreElements.getPackage(property).getAnnotation(XmlJavaTypeAdapters.class) != null) {

      if (MoreElements.getPackage(property).getAnnotation(XmlJavaTypeAdapters.class) != null) {
        for (XmlJavaTypeAdapter typeAdapter :
            MoreElements.getPackage(property).getAnnotation(XmlJavaTypeAdapters.class).value()) {
          try {
            typeAdapter.type();
          } catch (MirroredTypeException e) {
            if (context
                .getProcessingEnv()
                .getTypeUtils()
                .isSameType(e.getTypeMirror(), property.asType())) {
              return typeAdapter;
            }
          }
        }
      }
    }
    return null;
  }

  public TypeElement[] getXmlSeeAlso() {
    TypeMirror type = asTypeMirror();
    if (type == null) {
      return null;
    }
    return context.getBeanDefinition(type).getXmlSeeAlso();
  }

  private TypeMirror asTypeMirror() {
    if (bean.getKind().isPrimitive()) {
      return null;
    }
    TypeMirror type = bean;
    if (type.getKind().equals(TypeKind.ARRAY)) {
      ArrayType arrayType = (ArrayType) getBean();
      if (arrayType.getComponentType().getKind().equals(TypeKind.ARRAY)) {
        arrayType = (ArrayType) arrayType.getComponentType();
      }
      type = arrayType.getComponentType();
    }
    if (type.getKind().isPrimitive()) {
      return null;
    }
    return type;
  }

  public boolean hasXmlElementRefs() {
    return getXmlElementRefs() != null;
  }

  public Map<String, TypeMirror> getXmlElementRefs() {
    TypeMirror type = asTypeMirror();
    if (type != null) {
      XmlElementRefs xmlElementRefs = getProperty().getAnnotation(XmlElementRefs.class);
      if (xmlElementRefs != null) {
        return TypeUtils.getXmlElements(context, getProperty(), XmlElementRefs.class);
      }
    }
    return null;
  }

  public VariableElement getProperty() {
    return property;
  }

  public TypeElement asTypeElement() {
    return MoreTypes.asTypeElement(asTypeMirror());
  }

  public Pair<String, String> getWrapped() {
    String name =
        !property.getAnnotation(XmlElementWrapper.class).name().equals(DEFAULT)
            ? property.getAnnotation(XmlElementWrapper.class).name()
            : getPropertyName();
    // the wrapper element follows the rule of a local element of the class
    String namespace =
        !property.getAnnotation(XmlElementWrapper.class).namespace().equals(DEFAULT)
            ? property.getAnnotation(XmlElementWrapper.class).namespace()
            : isWrapperQualified() ? getClassNamespace() : "";
    return new Pair<>(name, namespace);
  }

  @Override
  public String toString() {
    return "PropertyDefinition{" + "property=" + property + '}';
  }
}
