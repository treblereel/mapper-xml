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
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TypeExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import javax.lang.model.type.TypeMirror;
import org.treblereel.gwt.xml.mapper.api.deser.XmlListXMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.ser.XmlListXMLSerializer;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;

/** A collection of simple values annotated with {@code @XmlList}, see {@link XmlListSupport}. */
public class XmlListFieldDefinition extends FieldDefinition {

  protected XmlListFieldDefinition(TypeMirror property, GenerationContext context) {
    super(property, context);
  }

  @Override
  public Expression getFieldDeserializer(PropertyDefinition field, CompilationUnit cu) {
    TypeMirror item = XmlListSupport.itemType(getBean(), context);
    Expression itemDeserializer =
        new MethodCallExpr(
            new NameExpr(context.getTypeRegistry().getDeserializer(item).toString()),
            "getInstance");
    Expression collectionFactory =
        new MethodReferenceExpr(
            new TypeExpr(new ClassOrInterfaceType(null, XmlListSupport.collectionClass(getBean()))),
            null,
            "new");
    return new MethodCallExpr(
            new NameExpr(XmlListXMLDeserializer.class.getCanonicalName()), "newInstance")
        .addArgument(itemDeserializer)
        .addArgument(collectionFactory);
  }

  @Override
  public Expression getFieldSerializer(PropertyDefinition field, CompilationUnit cu) {
    Expression method =
        new MethodCallExpr(
            new NameExpr(XmlListXMLSerializer.class.getCanonicalName()), "getInstance");
    if (field != null && field.getNamespace() != null) {
      method =
          new MethodCallExpr(method, "setNamespace")
              .addArgument(new StringLiteralExpr(field.getNamespace()));
    }
    return method;
  }

  @Override
  public String toString() {
    return "XmlListFieldDefinition{" + "bean=" + bean + '}';
  }
}
