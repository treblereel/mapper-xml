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

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.UnknownType;
import com.google.auto.common.MoreTypes;
import jakarta.xml.bind.annotation.XmlID;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import org.treblereel.gwt.xml.mapper.api.deser.StringXMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.ser.CollectionXMLSerializer;
import org.treblereel.gwt.xml.mapper.api.ser.XmlIdRefXMLSerializer;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;
import org.treblereel.gwt.xml.mapper.apt.exception.GenerationException;

/**
 * A property annotated with {@code @XmlIDREF}: an object, or a collection of objects, written as
 * the {@code @XmlID} values of the objects. See {@code IdRefBeanPropertyDeserializer} for reading.
 */
public class XmlIdRefFieldDefinition extends FieldDefinition {

  protected XmlIdRefFieldDefinition(TypeMirror property, GenerationContext context) {
    super(property, context);
  }

  /**
   * @return true if the property is a collection of references
   */
  static boolean isCollection(TypeMirror type, GenerationContext context) {
    return context.getTypeUtils().isCollection(type);
  }

  /**
   * @return the type of the referenced objects
   */
  static TypeMirror referencedType(TypeMirror type, GenerationContext context) {
    if (isCollection(type, context)) {
      return context
          .getTypeUtils()
          .removeOuterWildCards(((DeclaredType) type).getTypeArguments().get(0));
    }
    return type;
  }

  @Override
  public Expression getFieldDeserializer(PropertyDefinition field, CompilationUnit cu) {
    if (!isCollection(getBean(), context)) {
      return new MethodCallExpr(
          new NameExpr(StringXMLDeserializer.class.getCanonicalName()), "getInstance");
    }
    // the identifiers are read as a collection of strings, then resolved
    TypeMirror strings =
        context
            .getProcessingEnv()
            .getTypeUtils()
            .getDeclaredType(
                context.getProcessingEnv().getElementUtils().getTypeElement("java.util.List"),
                context.getTypeUtils().toType(String.class));
    return propertyDefinitionFactory.getFieldDefinition(strings).getFieldDeserializer(field, cu);
  }

  @Override
  public Expression getFieldSerializer(PropertyDefinition field, CompilationUnit cu) {
    TypeMirror referenced = referencedType(getBean(), context);
    Expression id = idAccessor(MoreTypes.asTypeElement(referenced), new NameExpr("v"));
    ClassOrInterfaceType serializerType =
        new ClassOrInterfaceType(null, XmlIdRefXMLSerializer.class.getCanonicalName())
            .setTypeArguments(
                new ClassOrInterfaceType(
                    null, MoreTypes.asTypeElement(referenced).getQualifiedName().toString()));
    Expression serializer =
        new ObjectCreationExpr()
            .setType(serializerType)
            .addArgument(new LambdaExpr(new NodeList<>(new Parameter(new UnknownType(), "v")), id));

    Expression result = serializer;
    if (isCollection(getBean(), context)) {
      result =
          new MethodCallExpr(
                  new NameExpr(CollectionXMLSerializer.class.getCanonicalName()), "newInstance")
              .addArgument(
                  new LambdaExpr(
                      new NodeList<>(new Parameter(new UnknownType(), "type")), serializer))
              .addArgument(new StringLiteralExpr(field.getPropertyName()));
    }
    if (field.getNamespace() != null) {
      result =
          new MethodCallExpr(result, "setNamespace")
              .addArgument(new StringLiteralExpr(field.getNamespace()));
    }
    return result;
  }

  /**
   * @return the expression reading the @XmlID of a referenced object
   */
  private Expression idAccessor(TypeElement referenced, Expression object) {
    for (VariableElement candidate : context.getTypeUtils().getAllFieldsIn(referenced)) {
      if (candidate.getAnnotation(XmlID.class) != null) {
        if (context.getTypeUtils().hasGetter(candidate)) {
          return new MethodCallExpr(
              object, context.getTypeUtils().getGetter(candidate).getSimpleName().toString());
        }
        return new FieldAccessExpr(object, candidate.getSimpleName().toString());
      }
    }
    throw new GenerationException(
        referenced + " is referenced with @XmlIDREF but has no property annotated with @XmlID");
  }

  @Override
  public String toString() {
    return "XmlIdRefFieldDefinition{" + "bean=" + bean + '}';
  }
}
