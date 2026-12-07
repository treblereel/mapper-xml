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
package org.treblereel.gwt.xml.mapper.xsd;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.apache.xerces.xs.StringList;
import org.apache.xerces.xs.XSConstants;
import org.apache.xerces.xs.XSSimpleTypeDefinition;
import org.treblereel.gwt.xml.mapper.xsd.model.TypeRef;

/** Java types for XSD simple types, see the table in the design. */
final class SimpleTypeMapper {

  /** Item types {@code @XmlList} supports. */
  private static final Set<String> LIST_ITEMS =
      Set.of(
          "String",
          "Boolean",
          "Character",
          "Byte",
          "Short",
          "Integer",
          "Long",
          "Float",
          "Double",
          "BigInteger",
          "BigDecimal");

  private SimpleTypeMapper() {}

  /** A mapped simple type: the Java type, and whether it is written with {@code @XmlList}. */
  record Mapped(TypeRef type, boolean xmlList) {}

  /** Creates the enum of a simple type with an enumeration, or returns the one created already. */
  interface EnumSink {
    TypeRef enumFor(XSSimpleTypeDefinition type, List<String> values);
  }

  static Mapped map(
      XSSimpleTypeDefinition type,
      boolean required,
      GeneratorOptions.SimpleTypeMode mode,
      EnumSink enums) {
    if (mode == GeneratorOptions.SimpleTypeMode.STRING || type == null) {
      return new Mapped(TypeRef.of(String.class), false);
    }
    if (type.getVariety() == XSSimpleTypeDefinition.VARIETY_LIST) {
      Mapped item = map(type.getItemType(), false, mode, enums);
      TypeRef boxed = item.type().boxed();
      if (!LIST_ITEMS.contains(boxed.simpleName()) || item.xmlList()) {
        boxed = TypeRef.of(String.class);
      }
      return new Mapped(TypeRef.list(boxed), true);
    }
    if (type.getVariety() == XSSimpleTypeDefinition.VARIETY_UNION) {
      return new Mapped(TypeRef.of(String.class), false);
    }
    short kind = type.getBuiltInKind();
    List<String> values = enumeration(type);
    if (!values.isEmpty() && isStringLike(kind)) {
      return new Mapped(enums.enumFor(type, values), false);
    }
    TypeRef result = builtIn(kind);
    if (result.isList()) {
      return new Mapped(result, true);
    }
    return new Mapped(required ? result : result.boxed(), false);
  }

  private static List<String> enumeration(XSSimpleTypeDefinition type) {
    List<String> result = new ArrayList<>();
    StringList values = type.getLexicalEnumeration();
    if (values != null) {
      for (int i = 0; i < values.getLength(); i++) {
        result.add(values.item(i));
      }
    }
    return result;
  }

  private static boolean isStringLike(short kind) {
    return builtIn(kind).equals(TypeRef.of(String.class));
  }

  private static TypeRef builtIn(short kind) {
    switch (kind) {
      case XSConstants.BOOLEAN_DT:
        return TypeRef.primitive("boolean");
      case XSConstants.BYTE_DT:
        return TypeRef.primitive("byte");
      case XSConstants.SHORT_DT:
      case XSConstants.UNSIGNEDBYTE_DT:
        return TypeRef.primitive("short");
      case XSConstants.INT_DT:
      case XSConstants.UNSIGNEDSHORT_DT:
        return TypeRef.primitive("int");
      case XSConstants.LONG_DT:
      case XSConstants.UNSIGNEDINT_DT:
        return TypeRef.primitive("long");
      case XSConstants.INTEGER_DT:
      case XSConstants.UNSIGNEDLONG_DT:
      case XSConstants.NONNEGATIVEINTEGER_DT:
      case XSConstants.POSITIVEINTEGER_DT:
      case XSConstants.NONPOSITIVEINTEGER_DT:
      case XSConstants.NEGATIVEINTEGER_DT:
        return TypeRef.of(java.math.BigInteger.class);
      case XSConstants.DECIMAL_DT:
        return TypeRef.of(java.math.BigDecimal.class);
      case XSConstants.FLOAT_DT:
        return TypeRef.primitive("float");
      case XSConstants.DOUBLE_DT:
        return TypeRef.primitive("double");
      case XSConstants.BASE64BINARY_DT:
        return new TypeRef(null, "byte[]", List.of(), true);
      default:
        // strings, names, URIs, QNames, dates, durations, hex binary: kept as written
        return TypeRef.of(String.class);
    }
  }
}
