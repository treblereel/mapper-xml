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
import com.github.javaparser.ast.expr.NameExpr;
import com.google.auto.common.MoreTypes;
import java.util.List;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.xml.namespace.QName;
import org.treblereel.gwt.xml.mapper.api.deser.StringXMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.ser.XmlAnyAttributeSerializer;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;
import org.treblereel.gwt.xml.mapper.apt.exception.GenerationException;

/**
 * A {@code Map<QName, ?>} annotated with {@code @XmlAnyAttribute}: it holds the attributes of the
 * element that no other property maps. The bean deserializer fills it, see {@code
 * BeanPropertyDeserializer.ANY_ATTRIBUTE_KEY}.
 */
public class XmlAnyAttributeFieldDefinition extends FieldDefinition {

  protected XmlAnyAttributeFieldDefinition(TypeMirror property, GenerationContext context) {
    super(property, context);
  }

  /** Checks that a property annotated with {@code @XmlAnyAttribute} is a {@code Map<QName, ?>}. */
  static void check(PropertyDefinition field, GenerationContext context) {
    TypeMirror type = field.getBean();
    if (type.getKind() == TypeKind.DECLARED && context.getTypeUtils().isMap(type)) {
      List<? extends TypeMirror> arguments = ((DeclaredType) type).getTypeArguments();
      if (arguments.size() == 2
          && arguments.get(0).getKind() == TypeKind.DECLARED
          && MoreTypes.asTypeElement(arguments.get(0))
              .getQualifiedName()
              .contentEquals(QName.class.getCanonicalName())) {
        return;
      }
    }
    throw new GenerationException(
        "The @XmlAnyAttribute property "
            + field.getProperty()
            + " of "
            + field.getProperty().getEnclosingElement()
            + " must be a Map<QName, ?>");
  }

  @Override
  public Expression getFieldDeserializer(PropertyDefinition field, CompilationUnit cu) {
    // the attributes are collected by the bean deserializer, not read by this one
    return new MethodCallExpr(
        new NameExpr(StringXMLDeserializer.class.getCanonicalName()), "getInstance");
  }

  @Override
  public Expression getFieldSerializer(PropertyDefinition field, CompilationUnit cu) {
    return new MethodCallExpr(
        new NameExpr(XmlAnyAttributeSerializer.class.getCanonicalName()), "getInstance");
  }

  @Override
  public String toString() {
    return "XmlAnyAttributeFieldDefinition{" + "bean=" + bean + '}';
  }
}
