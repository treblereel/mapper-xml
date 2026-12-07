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
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.NullLiteralExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.ast.type.WildcardType;
import jakarta.xml.bind.annotation.XmlAnyElement;
import java.util.Map;
import java.util.function.Function;
import javax.lang.model.type.TypeMirror;
import org.treblereel.gwt.xml.mapper.api.Inheritance;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.XMLSerializer;
import org.treblereel.gwt.xml.mapper.api.deser.MixedContentXMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.ser.MixedContentXMLSerializer;
import org.treblereel.gwt.xml.mapper.api.utils.Pair;
import org.treblereel.gwt.xml.mapper.apt.TypeUtils;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;

/**
 * A mixed-content field, see {@link XmlMixedSupport}: the whole content of the bean element is read
 * into, and written from, one list of text and element items.
 */
public class XmlMixedFieldDefinition extends FieldDefinition {

  protected XmlMixedFieldDefinition(TypeMirror property, GenerationContext context) {
    super(property, context);
  }

  @Override
  public Expression getFieldDeserializer(PropertyDefinition field, CompilationUnit cu) {
    cu.addImport(Function.class);
    cu.addImport(XMLDeserializer.class);
    TypeUtils typeUtils = context.getTypeUtils();
    BlockStmt body = new BlockStmt();
    for (Pair<Expression, TypeMirror> alternative :
        elementChoiceTests(XmlMixedSupport.alternatives(field.getProperty(), context))) {
      body.addStatement(
          new IfStmt()
              .setCondition(alternative.key)
              .setThenStmt(
                  new ReturnStmt(
                      new ObjectCreationExpr()
                          .setType(
                              new ClassOrInterfaceType()
                                  .setName(
                                      typeUtils.canonicalDeserializerName(alternative.value))))));
    }
    body.addStatement(new ReturnStmt(new NullLiteralExpr()));
    MethodCallExpr deserializer =
        new MethodCallExpr(
                new NameExpr(MixedContentXMLDeserializer.class.getCanonicalName()), "newInstance")
            .addArgument(function("String", XMLDeserializer.class.getSimpleName(), body));
    if (field.getProperty().getAnnotation(XmlAnyElement.class) != null) {
      deserializer = new MethodCallExpr(deserializer, "keepUnknownElements");
    }
    return deserializer;
  }

  @Override
  public Expression getFieldSerializer(PropertyDefinition field, CompilationUnit cu) {
    cu.addImport(Function.class);
    cu.addImport(XMLSerializer.class);
    cu.addImport(Inheritance.class);
    TypeUtils typeUtils = context.getTypeUtils();
    BlockStmt body = new BlockStmt();
    Map<String, TypeMirror> alternatives =
        XmlMixedSupport.alternatives(field.getProperty(), context);
    for (Map.Entry<String, TypeMirror> alternative : alternatives.entrySet()) {
      for (TypeMirror subtype : subtypesOf(alternative.getValue(), alternatives.values())) {
        body.addStatement(
            new IfStmt()
                .setCondition(classEquals(subtype))
                .setThenStmt(
                    new ReturnStmt(subtypeSerializer(subtype, alternative.getKey(), typeUtils))));
      }
    }
    for (Map.Entry<String, TypeMirror> alternative : alternatives.entrySet()) {
      Expression serializer =
          new MethodCallExpr(
                  new ObjectCreationExpr()
                      .setType(
                          new ClassOrInterfaceType()
                              .setName(typeUtils.canonicalSerializerName(alternative.getValue()))),
                  "setType")
              .addArgument(new StringLiteralExpr(ElementNames.localPart(alternative.getKey())))
              .addArgument(new NameExpr("Inheritance.TAG"));
      String namespace = ElementNames.namespace(alternative.getKey());
      if (namespace != null) {
        serializer =
            new MethodCallExpr(serializer, "fixNamespace")
                .addArgument(new StringLiteralExpr(namespace));
      }
      body.addStatement(
          new IfStmt()
              .setCondition(
                  new MethodCallExpr(
                          new FieldAccessExpr(
                              new NameExpr(
                                  context
                                      .getProcessingEnv()
                                      .getTypeUtils()
                                      .erasure(alternative.getValue())
                                      .toString()),
                              "class"),
                          "equals")
                      .addArgument(new NameExpr("value")))
              .setThenStmt(new ReturnStmt(serializer)));
    }
    body.addStatement(new ReturnStmt(new NullLiteralExpr()));
    return new MethodCallExpr(
            new NameExpr(MixedContentXMLSerializer.class.getCanonicalName()), "newInstance")
        .addArgument(function("Class", XMLSerializer.class.getSimpleName(), body))
        .addArgument(new StringLiteralExpr(field.getPropertyName()));
  }

  /** {@code new Function<argument, result<?>>() { public result apply(argument value) {...} }} */
  private static ObjectCreationExpr function(String argument, String result, BlockStmt body) {
    NodeList<Type> typeArguments = new NodeList<>();
    typeArguments.add(new ClassOrInterfaceType().setName(argument));
    typeArguments.add(
        new ClassOrInterfaceType().setName(result).setTypeArguments(new WildcardType()));
    MethodDeclaration apply = new MethodDeclaration();
    apply.setModifiers(Modifier.Keyword.PUBLIC);
    apply.addAnnotation(Override.class);
    apply.setName("apply");
    apply.setType(new ClassOrInterfaceType().setName(result).setTypeArguments(new WildcardType()));
    apply.addParameter(argument, "value");
    apply.setBody(body);
    NodeList<BodyDeclaration<?>> anonymousBody = new NodeList<>();
    anonymousBody.add(apply);
    return new ObjectCreationExpr()
        .setType(
            new ClassOrInterfaceType()
                .setName(Function.class.getSimpleName())
                .setTypeArguments(typeArguments))
        .setAnonymousClassBody(anonymousBody);
  }

  @Override
  public String toString() {
    return "XmlMixedFieldDefinition{" + "bean=" + bean + '}';
  }
}
