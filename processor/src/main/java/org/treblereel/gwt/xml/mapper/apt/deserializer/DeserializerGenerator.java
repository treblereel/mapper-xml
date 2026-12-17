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
package org.treblereel.gwt.xml.mapper.apt.deserializer;

import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.NullLiteralExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.google.auto.common.MoreElements;
import com.google.auto.common.MoreTypes;
import jakarta.xml.bind.annotation.XmlAccessType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.RecordComponentElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeMirror;
import org.treblereel.gwt.xml.mapper.api.MapperContextProvider;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializerParameters;
import org.treblereel.gwt.xml.mapper.api.deser.XmlElementWrapperDeserializer;
import org.treblereel.gwt.xml.mapper.api.deser.bean.AbstractBeanXMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.deser.bean.AbstractBuilderBeanXMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.deser.bean.BeanPropertyDeserializer;
import org.treblereel.gwt.xml.mapper.api.deser.bean.HasDeserializerAndParameters;
import org.treblereel.gwt.xml.mapper.api.deser.bean.IdRefBeanPropertyDeserializer;
import org.treblereel.gwt.xml.mapper.api.deser.bean.IdRefsBeanPropertyDeserializer;
import org.treblereel.gwt.xml.mapper.api.deser.bean.Instance;
import org.treblereel.gwt.xml.mapper.api.deser.bean.InstanceBuilder;
import org.treblereel.gwt.xml.mapper.api.deser.bean.MapLike;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;
import org.treblereel.gwt.xml.mapper.apt.TypeUtils;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;
import org.treblereel.gwt.xml.mapper.apt.definition.BeanDefinition;
import org.treblereel.gwt.xml.mapper.apt.definition.ElementNames;
import org.treblereel.gwt.xml.mapper.apt.definition.PropertyDefinition;
import org.treblereel.gwt.xml.mapper.apt.definition.XmlAnyElementSupport;
import org.treblereel.gwt.xml.mapper.apt.generator.AbstractGenerator;
import org.treblereel.gwt.xml.mapper.apt.logger.TreeLogger;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 3/18/20
 */
public class DeserializerGenerator extends AbstractGenerator {

  /** The name of the builder a record is read into, a nested class of its deserializer. */
  private static final String RECORD_BUILDER = "XMLRecordBuilder";

  public DeserializerGenerator(GenerationContext context, TreeLogger logger) {
    super(context, logger.branch(TreeLogger.INFO, "Deserializers generation started"));
  }

  @Override
  protected String getMapperName(TypeElement type) {
    return context.getTypeUtils().deserializerName(type.asType());
  }

  @Override
  protected void configureClassType(BeanDefinition type) {
    cu.addImport(MapperContextProvider.class);
    cu.addImport(XMLDeserializationContext.class);
    cu.addImport(XMLDeserializer.class);
    cu.addImport(XMLDeserializerParameters.class);
    cu.addImport(AbstractBeanXMLDeserializer.class);
    cu.addImport(BeanPropertyDeserializer.class);
    cu.addImport(HasDeserializerAndParameters.class);
    cu.addImport(Instance.class);
    cu.addImport(Map.class);
    cu.addImport(MapLike.class);
    cu.addImport(InstanceBuilder.class);
    cu.addImport(XMLReader.class);
    cu.addImport(XMLReader.class);
    cu.addImport(type.getQualifiedName());

    if (isRecord(type)) {
      cu.addImport(AbstractBuilderBeanXMLDeserializer.class);
      declaration
          .getExtendedTypes()
          .add(
              new ClassOrInterfaceType()
                  .setName(AbstractBuilderBeanXMLDeserializer.class.getSimpleName())
                  .setTypeArguments(
                      new ClassOrInterfaceType().setName(type.getSimpleName()),
                      new ClassOrInterfaceType().setName(recordBuilder())));
      addRecordBuilder(type);
    } else {
      declaration
          .getExtendedTypes()
          .add(
              new ClassOrInterfaceType()
                  .setName(AbstractBeanXMLDeserializer.class.getSimpleName())
                  .setTypeArguments(new ClassOrInterfaceType().setName(type.getSimpleName())));
    }
  }

  private static boolean isRecord(BeanDefinition type) {
    return TypeUtils.isRecord(type.getElement());
  }

  /** The type the properties are set on: the bean itself, or the builder of a record. */
  private String targetType(BeanDefinition type) {
    // qualified: the nested class is not in scope in the extends clause of its own class
    return isRecord(type) ? recordBuilder() : type.getSimpleName();
  }

  private String recordBuilder() {
    return declaration.getNameAsString() + "." + RECORD_BUILDER;
  }

  /**
   * Adds the builder of a record, a field per component, and {@code build()}, which creates the
   * record with its canonical constructor.
   */
  private void addRecordBuilder(BeanDefinition type) {
    TypeElement record = type.getElement();
    ClassOrInterfaceDeclaration builder =
        new ClassOrInterfaceDeclaration(
            new NodeList<>(Modifier.staticModifier(), Modifier.finalModifier()),
            false,
            RECORD_BUILDER);
    ObjectCreationExpr creation =
        new ObjectCreationExpr().setType(new ClassOrInterfaceType().setName(type.getSimpleName()));
    for (RecordComponentElement component : record.getRecordComponents()) {
      String name = component.getSimpleName().toString();
      TypeMirror componentType =
          context.getProcessingEnv().getTypeUtils().erasure(component.asType());
      builder.addField(componentType.toString(), name);
      creation.addArgument(new FieldAccessExpr(new NameExpr("builder"), name));
    }
    declaration.addMember(builder);

    MethodDeclaration build = declaration.addMethod("build", Modifier.Keyword.PROTECTED);
    build.addAnnotation(Override.class);
    build.setType(type.getSimpleName());
    build.addParameter(recordBuilder(), "builder");
    build.addParameter(XMLDeserializationContext.class.getSimpleName(), "ctx");
    BlockStmt body = new BlockStmt();
    body.addStatement(
        new VariableDeclarationExpr(
            new VariableDeclarator(
                new ClassOrInterfaceType().setName(type.getSimpleName()), "bean", creation)));
    for (PropertyDefinition field : type.getFields()) {
      if (field.isXmlId()) {
        // only now can the record be the target of @XmlIDREF references
        String name = field.getProperty().getSimpleName().toString();
        Expression id = new FieldAccessExpr(new NameExpr("builder"), name);
        Expression register =
            new MethodCallExpr(new NameExpr("ctx"), "addId")
                .addArgument(new MethodCallExpr(new NameExpr("String"), "valueOf").addArgument(id))
                .addArgument(new NameExpr("bean"));
        body.addStatement(
            field.getProperty().asType().getKind().isPrimitive()
                ? new ExpressionStmt(register)
                : new IfStmt(
                    new BinaryExpr(id, new NullLiteralExpr(), BinaryExpr.Operator.NOT_EQUALS),
                    new ExpressionStmt(register),
                    null));
      }
    }
    body.addStatement(new ReturnStmt(new NameExpr("bean")));
    build.setBody(body);
  }

  @Override
  protected void getType(BeanDefinition type) {
    declaration
        .addMethod("getDeserializedType", Modifier.Keyword.PUBLIC)
        .addAnnotation(Override.class)
        .setType(Class.class)
        .getBody()
        .ifPresent(
            body ->
                body.addStatement(
                    new ReturnStmt(
                        new FieldAccessExpr(new NameExpr(type.getSimpleName()), "class"))));

    declaration
        .addMethod("getXmlRootElement", Modifier.Keyword.PROTECTED)
        .addAnnotation(Override.class)
        .setType(String.class)
        .getBody()
        .ifPresent(
            body ->
                body.addStatement(new ReturnStmt(new StringLiteralExpr(type.getXmlRootElement()))));

    type.getFields().stream()
        .filter(p -> p.isXmlValue() && !(p.isCData() && p.getCData().value()))
        .forEach(
            xmlvalue ->
                declaration
                    .addMethod("getXmlValuePropertyName", Modifier.Keyword.PROTECTED)
                    .addAnnotation(Override.class)
                    .setType(String.class)
                    .getBody()
                    .ifPresent(
                        body ->
                            body.addStatement(
                                new ReturnStmt(
                                    new StringLiteralExpr(xmlvalue.getPropertyName())))));

    type.getFields().stream()
        .filter(p -> p.isXmlAnyElement() && XmlAnyElementSupport.isMultiple(p.getProperty()))
        .findFirst()
        .ifPresent(
            any ->
                declaration
                    .addMethod("isXmlAnyElementMultiple", Modifier.Keyword.PROTECTED)
                    .addAnnotation(Override.class)
                    .setType(boolean.class)
                    .getBody()
                    .ifPresent(
                        body -> body.addStatement(new ReturnStmt(new BooleanLiteralExpr(true)))));

    type.getFields().stream()
        .filter(PropertyDefinition::isXmlMixed)
        .findFirst()
        .ifPresent(
            mixed ->
                declaration
                    .addMethod("getXmlMixedPropertyName", Modifier.Keyword.PROTECTED)
                    .addAnnotation(Override.class)
                    .setType(String.class)
                    .getBody()
                    .ifPresent(
                        body ->
                            body.addStatement(
                                new ReturnStmt(new StringLiteralExpr(mixed.getPropertyName())))));
  }

  @Override
  protected void init(BeanDefinition beanDefinition) {
    logger.log(
        TreeLogger.INFO,
        "Generating " + context.getTypeUtils().deserializerName(beanDefinition.getBean()));
    initDeserializers(beanDefinition);
    initInstanceBuilder(beanDefinition);
  }

  private void initDeserializers(BeanDefinition beanDefinition) {
    MethodDeclaration initSerializers =
        declaration.addMethod("initDeserializers", Modifier.Keyword.PROTECTED);

    initSerializers
        .addAnnotation(Override.class)
        .setType(
            new ClassOrInterfaceType()
                .setName(MapLike.class.getSimpleName())
                .setTypeArguments(
                    new ClassOrInterfaceType()
                        .setName(BeanPropertyDeserializer.class.getSimpleName())
                        .setTypeArguments(
                            new ClassOrInterfaceType().setName(targetType(beanDefinition)),
                            new ClassOrInterfaceType().setName("?"))));
    ClassOrInterfaceType varType =
        new ClassOrInterfaceType()
            .setName("MapLike")
            .setTypeArguments(
                new ClassOrInterfaceType()
                    .setName(BeanPropertyDeserializer.class.getSimpleName())
                    .setTypeArguments(
                        new ClassOrInterfaceType().setName(targetType(beanDefinition)),
                        new ClassOrInterfaceType().setName("?")));

    VariableDeclarator map = new VariableDeclarator();
    map.setType(varType);
    map.setName("map");
    map.setInitializer(new NameExpr("MapperContextProvider.get().mapLikeFactory().make()"));

    ExpressionStmt expressionStmt = new ExpressionStmt();
    VariableDeclarationExpr variableDeclarationExpr = new VariableDeclarationExpr();
    variableDeclarationExpr.setModifiers(Modifier.Keyword.FINAL);
    expressionStmt.setExpression(variableDeclarationExpr);
    variableDeclarationExpr.getVariables().add(map);

    initSerializers
        .getBody()
        .ifPresent(
            body -> {
              body.addStatement(expressionStmt);
              for (PropertyDefinition field : beanDefinition.getFields()) {
                // a mixed property is found by its own name: it reads the whole content
                if (!field.isXmlMixed()
                    && field.isUnWrapped()
                    && (field.hasXmlSeeAlso() || field.isElementChoice())) {
                  addBeanPropertyDeserializerInstance(
                      body, beanDefinition.getElement(), beanDefinition, field);
                } else {
                  addBeanPropertyDeserializer(
                      body, beanDefinition.getElement(), beanDefinition, field);
                }
              }
              body.addStatement(new ReturnStmt("map"));
            });
  }

  private void addBeanPropertyDeserializerInstance(
      BlockStmt body, TypeElement type, BeanDefinition beanDefinition, PropertyDefinition field) {
    ClassOrInterfaceType typeArg = getWrappedType(field);
    ClassOrInterfaceType beanPropertyDeserializer =
        new ClassOrInterfaceType().setName(BeanPropertyDeserializer.class.getSimpleName());
    beanPropertyDeserializer.setTypeArguments(
        new ClassOrInterfaceType().setName(targetType(beanDefinition)), typeArg);

    VariableDeclarator result = new VariableDeclarator();
    result.setType(beanPropertyDeserializer);
    result.setName(field.getPropertyName());

    NodeList<BodyDeclaration<?>> anonymousClassBody = new NodeList<>();

    result.setInitializer(
        new ObjectCreationExpr()
            .setType(beanPropertyDeserializer)
            .setAnonymousClassBody(anonymousClassBody));
    addNewDeserializer(field, anonymousClassBody);
    setValue(type, typeArg, beanDefinition, field, anonymousClassBody);
    getPropertyName(field, anonymousClassBody);

    ExpressionStmt expressionStmt = new ExpressionStmt();
    VariableDeclarationExpr variableDeclarationExpr = new VariableDeclarationExpr();

    expressionStmt.setExpression(variableDeclarationExpr);
    variableDeclarationExpr.getVariables().add(result);
    body.addStatement(variableDeclarationExpr);
    addAliasToMap(body, field);
  }

  private void addAliasToMap(BlockStmt body, PropertyDefinition field) {
    // an element choice names its elements itself, whatever @XmlSeeAlso its type has
    if (field.isElementChoice()) {
      Set<String> locals = new LinkedHashSet<>();
      for (String key : field.getElementChoices().keySet()) {
        locals.add(ElementNames.localPart(key));
      }
      for (String typeElement : locals) {
        body.addStatement(
            new MethodCallExpr(new NameExpr("map"), "put")
                .addArgument(new StringLiteralExpr(typeElement))
                .addArgument(field.getPropertyName()));
      }
    } else if (field.hasXmlSeeAlso()) {

      Set<String> names = new LinkedHashSet<>();
      List<TypeElement> types = new ArrayList<>(Arrays.asList(field.getXmlSeeAlso()));
      types.add(field.asTypeElement());
      for (TypeElement typeElement : types) {
        BeanDefinition definition = context.getBeanDefinition(typeElement.asType());
        names.add(definition.getXmlRootElement());
        // the names of documents written before the JAXB naming rules
        names.addAll(definition.getLegacyNames());
      }
      for (String name : names) {
        body.addStatement(
            new MethodCallExpr(new NameExpr("map"), "put")
                .addArgument(new StringLiteralExpr(name))
                .addArgument(field.getPropertyName()));
      }
    }
    if (field.isWrapped()) {
      body.addStatement(
          new MethodCallExpr(new NameExpr("map"), "put")
              .addArgument(new StringLiteralExpr(field.getWrapped().key))
              .addArgument(field.getPropertyName()));
    }
  }

  private void addBeanPropertyDeserializer(
      BlockStmt body, TypeElement type, BeanDefinition beanDefinition, PropertyDefinition field) {
    NodeList<BodyDeclaration<?>> anonymousClassBody = new NodeList<>();

    ClassOrInterfaceType typeArg = getWrappedType(field);
    String propertyDeserializerClass =
        field.isXmlIdRefCollection()
            ? IdRefsBeanPropertyDeserializer.class.getCanonicalName()
            : field.isXmlIdRef()
                ? IdRefBeanPropertyDeserializer.class.getCanonicalName()
                : BeanPropertyDeserializer.class.getSimpleName();
    ClassOrInterfaceType beanPropertyDeserializer =
        new ClassOrInterfaceType().setName(propertyDeserializerClass);
    beanPropertyDeserializer.setTypeArguments(
        new ClassOrInterfaceType().setName(targetType(beanDefinition)), typeArg);
    Expression mapPropertyName = getMapPropertyName(field);
    body.addStatement(
        new MethodCallExpr(new NameExpr("map"), "put")
            .addArgument(mapPropertyName)
            .addArgument(
                new ObjectCreationExpr()
                    .setType(beanPropertyDeserializer)
                    .setAnonymousClassBody(anonymousClassBody)));
    addNewDeserializer(field, anonymousClassBody);
    setValue(type, typeArg, beanDefinition, field, anonymousClassBody);
    getPropertyName(field, anonymousClassBody);
    isAttribute(anonymousClassBody, field);
    if (field.getDefaultValue() != null) {
      MethodDeclaration defaultValue = new MethodDeclaration();
      defaultValue.setModifiers(Modifier.Keyword.PROTECTED);
      defaultValue.addAnnotation(Override.class);
      defaultValue.setName("getDefaultValue");
      defaultValue.setType(new ClassOrInterfaceType().setName("String"));
      defaultValue
          .getBody()
          .ifPresent(
              methodBody ->
                  methodBody.addAndGetStatement(
                      new ReturnStmt(new StringLiteralExpr(field.getDefaultValue()))));
      anonymousClassBody.add(defaultValue);
    }
    if (field.isXmlIdRefCollection()) {
      MethodDeclaration newCollection = new MethodDeclaration();
      newCollection.setModifiers(Modifier.Keyword.PROTECTED);
      newCollection.addAnnotation(Override.class);
      newCollection.setName("newCollection");
      newCollection.setType(typeArg);
      newCollection
          .getBody()
          .ifPresent(
              methodBody ->
                  methodBody.addAndGetStatement(
                      new ReturnStmt(
                          new ObjectCreationExpr()
                              .setType(
                                  new ClassOrInterfaceType()
                                      .setName(field.getXmlIdRefCollectionClass())
                                      .setTypeArguments(new NodeList<>())))));
      anonymousClassBody.add(newCollection);
    }
  }

  private StringLiteralExpr getMapPropertyName(PropertyDefinition field) {
    if (field.isCData() && (!field.getCData().value() || field.isXmlValue())) {
      return new StringLiteralExpr("$CDATA");
    }
    if (field.isXmlAnyAttribute()) {
      return new StringLiteralExpr(BeanPropertyDeserializer.ANY_ATTRIBUTE_KEY);
    }
    if (field.isXmlAnyElement()) {
      return new StringLiteralExpr(BeanPropertyDeserializer.ANY_ELEMENT_KEY);
    }
    if (field.isAttribute()) {
      return new StringLiteralExpr(BeanPropertyDeserializer.attributeKey(field.getPropertyName()));
    }
    return new StringLiteralExpr(
        field.isWrapped() ? field.getWrapped().key : field.getPropertyName());
  }

  private ClassOrInterfaceType getWrappedType(PropertyDefinition field) {
    return new ClassOrInterfaceType().setName(TypeUtils.wrapperType(field.getBean()));
  }

  private void addNewDeserializer(
      PropertyDefinition field, NodeList<BodyDeclaration<?>> anonymousClassBody) {
    MethodDeclaration method = new MethodDeclaration();
    method.setModifiers(Modifier.Keyword.PROTECTED);
    method.addAnnotation(Override.class);
    method.setName("newDeserializer");
    method.addParameter(XMLReader.class.getCanonicalName(), "reader");
    method.setType(new ClassOrInterfaceType().setName("XMLDeserializer<?>"));
    method
        .getBody()
        .ifPresent(
            body ->
                body.addAndGetStatement(
                    new ReturnStmt().setExpression(createFieldDeserializerExpr(field))));
    anonymousClassBody.add(method);
  }

  private Expression createFieldDeserializerExpr(PropertyDefinition field) {
    Expression expr = field.getFieldDeserializer(cu);
    if (field.isWrapped()) {
      ClassOrInterfaceType wrapper =
          new ClassOrInterfaceType()
              .setName(XmlElementWrapperDeserializer.class.getCanonicalName());
      ObjectCreationExpr beanProperty = new ObjectCreationExpr();
      beanProperty.setType(wrapper);
      expr =
          beanProperty.addArgument(expr).addArgument(new StringLiteralExpr(field.getWrapped().key));
    }
    return expr;
  }

  /**
   * Generates {@code getPropertyName()}, which returns the name the serializer of the property has:
   * the key of the property's entries in an {@code ElementOrder}.
   */
  private void getPropertyName(
      PropertyDefinition field, NodeList<BodyDeclaration<?>> anonymousClassBody) {
    MethodDeclaration method = new MethodDeclaration();
    method.setModifiers(Modifier.Keyword.PUBLIC);
    method.addAnnotation(Override.class);
    method.setName("getPropertyName");
    method.setType(new ClassOrInterfaceType().setName("String"));
    method
        .getBody()
        .ifPresent(
            body ->
                body.addAndGetStatement(
                    new ReturnStmt(new StringLiteralExpr(field.getPropertyName()))));
    anonymousClassBody.add(method);
  }

  private void setValue(
      TypeElement type,
      ClassOrInterfaceType fieldType,
      BeanDefinition beanDefinition,
      PropertyDefinition field,
      NodeList<BodyDeclaration<?>> anonymousClassBody) {
    MethodDeclaration method = new MethodDeclaration();
    method.setModifiers(Modifier.Keyword.PUBLIC);
    method.addAnnotation(Override.class);
    method.setName("setValue");
    method.setType("void");
    method.addParameter(targetType(beanDefinition), "bean");
    method.addParameter(fieldType, "value");
    method.addParameter(XMLDeserializationContext.class.getSimpleName(), "ctx");

    method
        .getBody()
        .ifPresent(body -> body.addAndGetStatement(getFieldAccessor(beanDefinition, field)));
    if (field.isXmlId() && !isRecord(beanDefinition)) {
      // the bean can now be the target of @XmlIDREF references; a record is, once it is built
      method
          .getBody()
          .ifPresent(
              body ->
                  body.addAndGetStatement(
                      new MethodCallExpr(new NameExpr("ctx"), "addId")
                          .addArgument(
                              new MethodCallExpr(new NameExpr("String"), "valueOf")
                                  .addArgument(new NameExpr("value")))
                          .addArgument(new NameExpr("bean"))));
    }
    anonymousClassBody.add(method);
  }

  private Expression getFieldAccessor(BeanDefinition beanDefinition, PropertyDefinition field) {
    boolean hasSetter = typeUtils.hasSetter(field.getProperty());

    if (beanDefinition.getAccessorType().equals(XmlAccessType.FIELD) || !hasSetter) {
      return new AssignExpr()
          .setTarget(
              new FieldAccessExpr(
                  new NameExpr("bean"), field.getProperty().getSimpleName().toString()))
          .setValue(new NameExpr("value"));
    }
    return new MethodCallExpr(
            new NameExpr("bean"),
            typeUtils.getSetter(field.getProperty()).getSimpleName().toString())
        .addArgument("value");
  }

  private void isAttribute(
      NodeList<BodyDeclaration<?>> anonymousClassBody, PropertyDefinition propertyDefinition) {
    if (propertyDefinition.isAttribute()) {
      MethodDeclaration method = new MethodDeclaration();
      method.setModifiers(Modifier.Keyword.PROTECTED);
      method.addAnnotation(Override.class);
      method.setName("isAttribute");
      method.setType(new ClassOrInterfaceType().setName("boolean"));

      method
          .getBody()
          .ifPresent(
              body ->
                  body.addAndGetStatement(
                      new ReturnStmt().setExpression(new BooleanLiteralExpr(true))));
      anonymousClassBody.add(method);
    }
  }

  private void initInstanceBuilder(BeanDefinition type) {
    MethodDeclaration initInstanceBuilder =
        declaration.addMethod("initInstanceBuilder", Modifier.Keyword.PROTECTED);
    initInstanceBuilder
        .addAnnotation(Override.class)
        .setType(
            new ClassOrInterfaceType()
                .setName(InstanceBuilder.class.getSimpleName())
                .setTypeArguments(new ClassOrInterfaceType().setName(targetType(type))));
    VariableDeclarator deserializers = new VariableDeclarator();
    deserializers.setType("MapLike<HasDeserializerAndParameters>");
    deserializers.setName("deserializers");
    deserializers.setInitializer("null");

    ExpressionStmt expressionStmt = new ExpressionStmt();
    VariableDeclarationExpr variableDeclarationExpr = new VariableDeclarationExpr();
    variableDeclarationExpr.setModifiers(Modifier.Keyword.FINAL);
    expressionStmt.setExpression(variableDeclarationExpr);
    variableDeclarationExpr.getVariables().add(deserializers);

    initInstanceBuilder
        .getBody()
        .ifPresent(
            body -> {
              body.addStatement(variableDeclarationExpr);
              addInstanceBuilder(type, body);
            });
  }

  private void addInstanceBuilder(BeanDefinition type, BlockStmt body) {
    ObjectCreationExpr instanceBuilder = new ObjectCreationExpr();
    ClassOrInterfaceType instanceBuilderType =
        new ClassOrInterfaceType()
            .setName(InstanceBuilder.class.getSimpleName())
            .setTypeArguments(new ClassOrInterfaceType().setName(targetType(type)));

    instanceBuilder.setType(instanceBuilderType);
    NodeList<BodyDeclaration<?>> anonymousClassBody = new NodeList<>();
    instanceBuilder.setAnonymousClassBody(anonymousClassBody);

    newInstance(type, anonymousClassBody);
    getParametersDeserializer(anonymousClassBody);
    create(type, anonymousClassBody);

    body.addStatement(new ReturnStmt(instanceBuilder));
  }

  private void newInstance(BeanDefinition type, NodeList<BodyDeclaration<?>> anonymousClassBody) {
    MethodDeclaration method = new MethodDeclaration();
    method.setModifiers(Modifier.Keyword.PUBLIC);
    method.addAnnotation(Override.class);
    method.setName("newInstance");
    method.setType(
        new ClassOrInterfaceType()
            .setName("Instance")
            .setTypeArguments(new ClassOrInterfaceType().setName(targetType(type))));
    addParameter(method, "XMLReader", "reader");
    addParameter(method, "XMLDeserializationContext", "ctx");
    addParameter(method, "XMLDeserializerParameters", "params");
    addParameter(method, "Map<String, String>", "bufferedProperties");
    addParameter(method, "Map<String, Object>", "bufferedPropertiesValues");

    ObjectCreationExpr instanceBuilder = new ObjectCreationExpr();
    ClassOrInterfaceType instanceBuilderType =
        new ClassOrInterfaceType()
            .setName(Instance.class.getSimpleName())
            .setTypeArguments(new ClassOrInterfaceType().setName(targetType(type)));

    instanceBuilder.setType(instanceBuilderType);
    instanceBuilder.addArgument(new MethodCallExpr("create"));
    instanceBuilder.addArgument("bufferedProperties");

    method
        .getBody()
        .ifPresent(
            body -> body.addAndGetStatement(new ReturnStmt().setExpression(instanceBuilder)));
    anonymousClassBody.add(method);
  }

  private void addParameter(MethodDeclaration method, String type, String name) {
    method.addParameter(new ClassOrInterfaceType().setName(type), name);
  }

  private void getParametersDeserializer(NodeList<BodyDeclaration<?>> anonymousClassBody) {
    MethodDeclaration method = new MethodDeclaration();
    method.setModifiers(Modifier.Keyword.PUBLIC);
    method.addAnnotation(Override.class);
    method.setName("getParametersDeserializer");
    method.setType(
        new ClassOrInterfaceType()
            .setName("MapLike")
            .setTypeArguments(new ClassOrInterfaceType().setName("HasDeserializerAndParameters")));
    method
        .getBody()
        .ifPresent(
            body ->
                body.addAndGetStatement(
                    new ReturnStmt().setExpression(new NameExpr("deserializers"))));
    anonymousClassBody.add(method);
  }

  private void create(BeanDefinition type, NodeList<BodyDeclaration<?>> anonymousClassBody) {
    MethodDeclaration method = new MethodDeclaration();
    method.setModifiers(Modifier.Keyword.PRIVATE);
    method.setName("create");
    method.setType(new ClassOrInterfaceType().setName(targetType(type)));

    ObjectCreationExpr instanceBuilder = new ObjectCreationExpr();
    ClassOrInterfaceType instanceBuilderType = new ClassOrInterfaceType().setName(targetType(type));
    instanceBuilder.setType(instanceBuilderType);

    if (!isRecord(type)
        && type.getXmlSeeAlso() != null
        && MoreTypes.asTypeElement(type.getBean())
            .getModifiers()
            .contains(javax.lang.model.element.Modifier.ABSTRACT)) {
      method
          .getBody()
          .ifPresent(
              body ->
                  body.addAndGetStatement(new ReturnStmt().setExpression(new NullLiteralExpr())));
    } else {
      ExecutableElement factory =
          isRecord(type) ? null : BeanDefinition.getFactoryMethod(type.getElement());
      Expression creation =
          factory == null
              ? instanceBuilder
              : new MethodCallExpr(
                  new NameExpr(
                      MoreElements.asType(factory.getEnclosingElement())
                          .getQualifiedName()
                          .toString()),
                  factory.getSimpleName().toString());
      method
          .getBody()
          .ifPresent(body -> body.addAndGetStatement(new ReturnStmt().setExpression(creation)));
    }

    anonymousClassBody.add(method);
  }
}
