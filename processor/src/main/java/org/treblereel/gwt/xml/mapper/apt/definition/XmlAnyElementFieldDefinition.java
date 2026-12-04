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
import javax.lang.model.type.TypeMirror;
import org.treblereel.gwt.xml.mapper.api.deser.StringXMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.ser.XmlAnyElementXMLSerializer;
import org.treblereel.gwt.xml.mapper.apt.context.GenerationContext;

/**
 * An {@code @XmlAnyElement} property, see {@link XmlAnyElementSupport}. The bean deserializer fills
 * it with the child elements no other property maps, see {@code
 * BeanPropertyDeserializer.ANY_ELEMENT_KEY}.
 */
public class XmlAnyElementFieldDefinition extends FieldDefinition {

  protected XmlAnyElementFieldDefinition(TypeMirror property, GenerationContext context) {
    super(property, context);
  }

  @Override
  public Expression getFieldDeserializer(PropertyDefinition field, CompilationUnit cu) {
    // the elements are collected by the bean deserializer, not read by this one
    return new MethodCallExpr(
        new NameExpr(StringXMLDeserializer.class.getCanonicalName()), "getInstance");
  }

  @Override
  public Expression getFieldSerializer(PropertyDefinition field, CompilationUnit cu) {
    return new MethodCallExpr(
        new NameExpr(XmlAnyElementXMLSerializer.class.getCanonicalName()), "getInstance");
  }

  @Override
  public String toString() {
    return "XmlAnyElementFieldDefinition{" + "bean=" + bean + '}';
  }
}
