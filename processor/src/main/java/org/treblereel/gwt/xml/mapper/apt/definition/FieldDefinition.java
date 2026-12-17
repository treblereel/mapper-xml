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
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.ThrowStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.ast.type.TypeParameter;
import com.google.auto.common.MoreTypes;
import jakarta.xml.bind.annotation.XmlElementRefs;
import jakarta.xml.bind.annotation.XmlElements;
import jakarta.xml.bind.annotation.XmlSeeAlso;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.MirroredTypesException;
import javax.lang.model.type.TypeMirror;
import org.treblereel.gwt.xml.mapper.api.Inheritance;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.exception.XMLDeserializationException;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;
import org.treblereel.gwt.xml.mapper.api.utils.Pair;
import org.treblereel.gwt.xml.mapper.apt.TypeUtils;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 4/1/20
 */
public abstract class FieldDefinition extends Definition {

  protected FieldDefinition(TypeMirror property, GenerationContext context) {
    super(property, context);
  }

  protected Expression generateXMLDeserializerFactory(
      PropertyDefinition field, TypeMirror type, String typeArg, CompilationUnit cu) {
    return generateXMLDeserializerFactory(
        field, type, typeArg, cu, maybePolymorphicType(field, type));
  }

  protected Expression generateXMLDeserializerFactory(
      PropertyDefinition field,
      TypeMirror type,
      String typeArg,
      CompilationUnit cu,
      Pair<Class, Map<String, TypeMirror>> maybePolymorphicType) {
    TypeUtils typeUtils = context.getTypeUtils();

    cu.addImport(Function.class);
    cu.addImport(XMLReader.class);
    cu.addImport(XMLDeserializationException.class);
    NodeList<BodyDeclaration<?>> anonymousClassBody = new NodeList<>();

    NodeList<Type> typeArguments = new NodeList<>();
    typeArguments.add(new ClassOrInterfaceType().setName("String"));
    typeArguments.add(
        new ClassOrInterfaceType()
            .setName(XMLDeserializer.class.getSimpleName())
            .setTypeArguments(new TypeParameter().setName(typeArg)));

    ClassOrInterfaceType iface = new ClassOrInterfaceType().setName(Function.class.getSimpleName());
    iface.setTypeArguments(typeArguments);

    ObjectCreationExpr func = new ObjectCreationExpr().setType(iface);
    func.setAnonymousClassBody(anonymousClassBody);

    MethodDeclaration method = new MethodDeclaration();
    method.setModifiers(Modifier.Keyword.PUBLIC);
    method.addAnnotation(Override.class);
    method.setName("apply");
    method.setType(new ClassOrInterfaceType().setName(XMLDeserializer.class.getSimpleName()));
    method.addParameter("String", "value");
    Map<String, TypeMirror> choices = new LinkedHashMap<>(maybePolymorphicType.value);
    if (maybePolymorphicType.key.equals(XmlSeeAlso.class)) {
      // documents written before the JAXB naming rules used the class or root element name
      for (TypeMirror choice : maybePolymorphicType.value.values()) {
        for (String legacy : context.getBeanDefinition(choice).getLegacyNames()) {
          choices.putIfAbsent(legacy, choice);
        }
      }
    }
    List<Pair<Expression, TypeMirror>> conditions = new ArrayList<>();
    if (isElementChoice(maybePolymorphicType.key)) {
      conditions = elementChoiceTests(choices);
    } else {
      for (Map.Entry<String, TypeMirror> choice : choices.entrySet()) {
        conditions.add(
            new Pair<>(
                new MethodCallExpr(new StringLiteralExpr(choice.getKey()), "equals")
                    .addArgument(new NameExpr("value")),
                choice.getValue()));
      }
    }
    for (Pair<Expression, TypeMirror> condition : conditions) {
      method
          .getBody()
          .ifPresent(
              body ->
                  body.addAndGetStatement(
                      new IfStmt()
                          .setCondition(condition.key)
                          .setThenStmt(
                              new ReturnStmt(
                                  new ObjectCreationExpr()
                                      .setType(
                                          new ClassOrInterfaceType()
                                              .setName(
                                                  typeUtils.canonicalDeserializerName(
                                                      condition.value)))))));
    }
    anonymousClassBody.add(method);

    Statement expression;
    TypeMirror typeMirror = typeUtils.getTypeMirror(field).orElse(type);
    if (field.hasXmlJavaTypeAdapter()) {
      expression =
          new ReturnStmt(
              new XmlJavaTypeAdapterFieldDefinition(
                      typeMirror, context, field.getXmlJavaTypeAdapter())
                  .getFieldDeserializer(field, cu));

    } else if (isAbstractOrObject(typeMirror)) {
      if (context
          .getTypeUtils()
          .isSimpleType(context.getProcessingEnv().getTypeUtils().erasure(type))) {
        expression =
            new ReturnStmt(
                propertyDefinitionFactory.getFieldDefinition(type).getFieldDeserializer(field, cu));
      } else {
        ClassOrInterfaceType instanceBuilderType =
            new ClassOrInterfaceType().setName(XMLDeserializationException.class.getSimpleName());
        expression =
            new ThrowStmt()
                .setExpression(
                    new ObjectCreationExpr()
                        .setType(instanceBuilderType)
                        .addArgument(new NameExpr("\"Unknown property '\" + value + \"'\"")));
      }
    } else {
      expression =
          new ReturnStmt(
              propertyDefinitionFactory.getFieldDefinition(type).getFieldDeserializer(null, cu));
    }
    method.getBody().ifPresent(body -> body.addAndGetStatement(expression));
    return func;
  }

  public abstract Expression getFieldDeserializer(PropertyDefinition field, CompilationUnit cu);

  /** An abstract type, or {@code Object}, has no serializer of its own. */
  private static boolean isAbstractOrObject(TypeMirror type) {
    TypeElement element = MoreTypes.asTypeElement(type);
    return element.getModifiers().contains(javax.lang.model.element.Modifier.ABSTRACT)
        || element.getQualifiedName().contentEquals(Object.class.getCanonicalName());
  }

  /**
   * The tests that pick an element choice by the tag the reader reports ({@link
   * XMLDeserializer#getTag}): first the subtypes of an alternative by their {@code xsi:type}, then
   * every key exactly, then the local name of each key whose local name no other key shares, so
   * that a document in a namespace the model does not name still matches.
   */
  protected List<Pair<Expression, TypeMirror>> elementChoiceTests(Map<String, TypeMirror> choices) {
    Map<String, Integer> locals = new HashMap<>();
    for (String key : choices.keySet()) {
      locals.merge(ElementNames.localPart(key), 1, Integer::sum);
    }
    List<Pair<Expression, TypeMirror>> result = new ArrayList<>();
    for (Map.Entry<String, TypeMirror> choice : choices.entrySet()) {
      for (TypeMirror subtype : subtypesOf(choice.getValue(), choices.values())) {
        result.add(
            new Pair<>(
                new BinaryExpr(
                    tagPart(context.getBeanDefinition(subtype).getXmlTypeName(), "xsiTypeOfTag"),
                    new EnclosedExpr(tagMatches(choice.getKey(), locals)),
                    BinaryExpr.Operator.AND),
                subtype));
      }
    }
    for (Map.Entry<String, TypeMirror> choice : choices.entrySet()) {
      result.add(new Pair<>(tagPart(choice.getKey(), "elementOfTag"), choice.getValue()));
    }
    for (Map.Entry<String, TypeMirror> choice : choices.entrySet()) {
      String local = ElementNames.localPart(choice.getKey());
      if (locals.get(local) == 1) {
        result.add(new Pair<>(tagPart(local, "localOfTag"), choice.getValue()));
      }
    }
    return result;
  }

  private static Expression tagMatches(String key, Map<String, Integer> locals) {
    Expression exact = tagPart(key, "elementOfTag");
    String local = ElementNames.localPart(key);
    if (locals.get(local) != 1) {
      return exact;
    }
    return new BinaryExpr(exact, tagPart(local, "localOfTag"), BinaryExpr.Operator.OR);
  }

  /** {@code "expected".equals(XMLDeserializer.part(value))} */
  private static Expression tagPart(String expected, String part) {
    return new MethodCallExpr(new StringLiteralExpr(expected), "equals")
        .addArgument(
            new MethodCallExpr(new NameExpr(XMLDeserializer.class.getCanonicalName()), part)
                .addArgument(new NameExpr("value")));
  }

  /**
   * @return the subtypes of an alternative listed through {@code XmlSeeAlso}, transitively, for
   *     which it is the most specific of the alternatives
   */
  protected List<TypeMirror> subtypesOf(
      TypeMirror alternative, Collection<TypeMirror> alternatives) {
    javax.lang.model.util.Types types = context.getProcessingEnv().getTypeUtils();
    List<TypeMirror> result = new ArrayList<>();
    List<TypeMirror> pending = new ArrayList<>();
    pending.add(alternative);
    Set<String> seen = new HashSet<>();
    while (!pending.isEmpty()) {
      TypeMirror type = pending.remove(0);
      XmlSeeAlso seeAlso = MoreTypes.asTypeElement(type).getAnnotation(XmlSeeAlso.class);
      if (seeAlso == null) {
        continue;
      }
      for (TypeElement listed : getXmlSeeAlso(seeAlso)) {
        TypeMirror subtype = listed.asType();
        if (!seen.add(listed.getQualifiedName().toString())
            || types.isSameType(subtype, alternative)
            || !types.isSubtype(subtype, alternative)) {
          continue;
        }
        pending.add(subtype);
        boolean moreSpecific = false;
        for (TypeMirror other : alternatives) {
          if (!types.isSameType(other, alternative)
              && types.isSubtype(other, alternative)
              && types.isSubtype(subtype, other)) {
            moreSpecific = true;
          }
        }
        if (!moreSpecific) {
          result.add(subtype);
        }
      }
    }
    return result;
  }

  /**
   * @param annotation the annotation {@link #maybePolymorphicType} found
   * @return true if the element is chosen by name, as for {@code XmlElements} and {@code
   *     XmlElementRefs}, rather than by {@code xsi:type}
   */
  protected static boolean isElementChoice(Class annotation) {
    return annotation.equals(XmlElements.class) || annotation.equals(XmlElementRefs.class);
  }

  protected Pair<Class, Map<String, TypeMirror>> maybePolymorphicType(
      PropertyDefinition field, TypeMirror type) {
    if (field != null && field.getProperty() != null) {
      XmlElements xmlElements = field.getProperty().getAnnotation(XmlElements.class);
      if (xmlElements != null) {
        return new Pair<>(
            XmlElements.class,
            TypeUtils.getXmlElements(context, field.getProperty(), XmlElements.class));
      }
      XmlElementRefs xmlElementRefs = field.getProperty().getAnnotation(XmlElementRefs.class);
      if (xmlElementRefs != null) {
        return new Pair<>(
            XmlElementRefs.class,
            TypeUtils.getXmlElements(context, field.getProperty(), XmlElementRefs.class));
      }
      XmlSeeAlso xmlSeeAlso = MoreTypes.asTypeElement(type).getAnnotation(XmlSeeAlso.class);
      if (xmlSeeAlso != null) {
        Map<String, TypeMirror> result = new HashMap<>();
        for (TypeElement typeElement : getXmlSeeAlso(xmlSeeAlso)) {
          result.put(
              context.getBeanDefinition(typeElement.asType()).getXmlTypeName(),
              typeElement.asType());
        }

        return new Pair<>(XmlSeeAlso.class, result);
      }
    }
    return new Pair<>(Class.class, Collections.emptyMap());
  }

  private TypeElement[] getXmlSeeAlso(XmlSeeAlso xmlSeeAlso) {
    try {
      xmlSeeAlso.value();
    } catch (MirroredTypesException e) {
      TypeElement[] result = new TypeElement[e.getTypeMirrors().size()];
      for (int i = 0; i < e.getTypeMirrors().size(); i++) {
        result[i] = MoreTypes.asTypeElement(e.getTypeMirrors().get(i));
      }
      return result;
    }
    return new TypeElement[0];
  }

  protected Expression generateXMLSerializerFactory(
      PropertyDefinition field, TypeMirror type, String typeArg, CompilationUnit cu) {
    TypeUtils typeUtils = context.getTypeUtils();
    NodeList<BodyDeclaration<?>> anonymousClassBody = new NodeList<>();

    NodeList<Type> typeArguments = new NodeList<>();
    typeArguments.add(new ClassOrInterfaceType().setName("Class"));
    typeArguments.add(
        new ClassOrInterfaceType()
            .setName("XMLSerializer")
            .setTypeArguments(new TypeParameter().setName(typeArg)));

    ClassOrInterfaceType iface = new ClassOrInterfaceType().setName("Function");
    iface.setTypeArguments(typeArguments);

    ObjectCreationExpr func = new ObjectCreationExpr().setType(iface);
    func.setAnonymousClassBody(anonymousClassBody);

    MethodDeclaration method = new MethodDeclaration();
    method.setModifiers(Modifier.Keyword.PUBLIC);
    method.addAnnotation(Override.class);
    method.setName("apply");
    method.setType(new ClassOrInterfaceType().setName("XMLSerializer"));
    method.addParameter("Class", "value");

    maybeAddXMLSerializers(field, type, typeUtils, method, cu);
    anonymousClassBody.add(method);

    Statement defaultReturn;
    TypeMirror typeMirror = typeUtils.getTypeMirror(field).orElse(type);
    if (field.hasXmlJavaTypeAdapter()) {
      defaultReturn =
          new ReturnStmt(
              new XmlJavaTypeAdapterFieldDefinition(
                      typeMirror, context, field.getXmlJavaTypeAdapter())
                  .getFieldSerializer(field, cu));

    } else if (isAbstractOrObject(typeMirror)) {
      if (context
          .getTypeUtils()
          .isSimpleType(context.getProcessingEnv().getTypeUtils().erasure(type))) {
        defaultReturn =
            new ReturnStmt(
                propertyDefinitionFactory.getFieldDefinition(type).getFieldSerializer(field, cu));
      } else {
        ClassOrInterfaceType instanceBuilderType =
            new ClassOrInterfaceType().setName(Error.class.getSimpleName());
        defaultReturn =
            new ThrowStmt().setExpression(new ObjectCreationExpr().setType(instanceBuilderType));
      }
    } else {
      defaultReturn =
          new ReturnStmt(
              propertyDefinitionFactory
                  .getFieldDefinition(typeMirror)
                  .getFieldSerializer(null, cu));
    }

    method.getBody().ifPresent(body -> body.addAndGetStatement(defaultReturn));

    return func;
  }

  private void maybeAddXMLSerializers(
      PropertyDefinition field,
      TypeMirror type,
      TypeUtils typeUtils,
      MethodDeclaration method,
      CompilationUnit cu) {
    cu.addImport(Function.class);
    cu.addImport(Inheritance.class);
    Pair<Class, Map<String, TypeMirror>> pair = maybePolymorphicType(field, type);
    String inheritance = isElementChoice(pair.key) ? "Inheritance.TAG" : "Inheritance.XSI";
    if (isElementChoice(pair.key)) {
      // the subtypes of an alternative are written as it, with their xsi:type
      for (Map.Entry<String, TypeMirror> choice : pair.value.entrySet()) {
        for (TypeMirror subtype : subtypesOf(choice.getValue(), pair.value.values())) {
          Expression serializer = subtypeSerializer(subtype, choice.getKey(), typeUtils);
          method
              .getBody()
              .ifPresent(
                  body ->
                      body.addAndGetStatement(
                          new IfStmt()
                              .setCondition(classEquals(subtype))
                              .setThenStmt(new ReturnStmt(serializer))));
        }
      }
    }
    for (Map.Entry<String, TypeMirror> typeElement : pair.value.entrySet()) {
      MethodCallExpr methodCallExpr =
          new MethodCallExpr(
                  new ObjectCreationExpr()
                      .setType(
                          new ClassOrInterfaceType()
                              .setName(typeUtils.canonicalSerializerName(typeElement.getValue()))),
                  "setType")
              .addArgument(
                  new StringLiteralExpr(
                      isElementChoice(pair.key)
                          ? ElementNames.localPart(typeElement.getKey())
                          : typeElement.getKey()))
              .addArgument(new NameExpr(inheritance));
      String entryNamespace =
          isElementChoice(pair.key) ? ElementNames.namespace(typeElement.getKey()) : null;
      if (entryNamespace != null) {
        methodCallExpr =
            new MethodCallExpr(methodCallExpr, "fixNamespace")
                .addArgument(new StringLiteralExpr(entryNamespace));
      }
      // TODO
      if (inheritance.equals("Inheritance.XSI")) {
        methodCallExpr =
            new MethodCallExpr(methodCallExpr, "addNamespace")
                .addArgument(new StringLiteralExpr("xsi"))
                .addArgument(new StringLiteralExpr("http://www.w3.org/2001/XMLSchema-instance"));
      }

      ReturnStmt returnStmt = new ReturnStmt(methodCallExpr);
      method
          .getBody()
          .ifPresent(
              body ->
                  body.addAndGetStatement(
                          new IfStmt()
                              .setCondition(
                                  new MethodCallExpr(
                                          new FieldAccessExpr(
                                              new NameExpr(typeElement.getValue().toString()),
                                              "class"),
                                          "equals")
                                      .addArgument(new NameExpr("value"))))
                      .setThenStmt(returnStmt));
    }
  }

  protected Expression classEquals(TypeMirror type) {
    return new MethodCallExpr(
            new FieldAccessExpr(
                new NameExpr(context.getProcessingEnv().getTypeUtils().erasure(type).toString()),
                "class"),
            "equals")
        .addArgument(new NameExpr("value"));
  }

  /** A subtype of an alternative: its own serializer, the element of the alternative, xsi:type. */
  protected Expression subtypeSerializer(TypeMirror subtype, String key, TypeUtils typeUtils) {
    Expression serializer =
        new MethodCallExpr(
                new MethodCallExpr(
                        new MethodCallExpr(
                                new ObjectCreationExpr()
                                    .setType(
                                        new ClassOrInterfaceType()
                                            .setName(typeUtils.canonicalSerializerName(subtype))),
                                "setType")
                            .addArgument(
                                new StringLiteralExpr(
                                    context.getBeanDefinition(subtype).getXmlTypeName()))
                            .addArgument(new NameExpr("Inheritance.XSI")),
                        "addNamespace")
                    .addArgument(new StringLiteralExpr("xsi"))
                    .addArgument(
                        new StringLiteralExpr("http://www.w3.org/2001/XMLSchema-instance")),
                "setType")
            .addArgument(new StringLiteralExpr(ElementNames.localPart(key)))
            .addArgument(new NameExpr("Inheritance.TAG"));
    String namespace = ElementNames.namespace(key);
    if (namespace != null) {
      serializer =
          new MethodCallExpr(serializer, "fixNamespace")
              .addArgument(new StringLiteralExpr(namespace));
    }
    return serializer;
  }

  public abstract Expression getFieldSerializer(PropertyDefinition field, CompilationUnit cu);
}
