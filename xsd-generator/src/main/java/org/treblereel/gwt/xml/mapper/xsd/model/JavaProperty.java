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
package org.treblereel.gwt.xml.mapper.xsd.model;

import java.util.List;

/**
 * A field of a generated class.
 *
 * @param kind what the field maps
 * @param javaName the field name
 * @param namespace the namespace of the element or attribute when it must be named, else null
 * @param xmlName the element or attribute name, null for a value, content list or wildcard
 * @param type the field type
 * @param required written as {@code required = true}
 * @param nillable written as {@code nillable = true}
 * @param xmlList written as {@code @XmlList}
 * @param mixed a content list with text, {@code @XmlMixed}
 * @param anyElement a content list that also keeps unknown elements, {@code @XmlAnyElement}
 * @param alternatives the elements of a content list
 * @param javadoc the documentation of the schema, or null
 * @param defaultValue the default or fixed value of an attribute, normalized, or null
 */
public record JavaProperty(
    Kind kind,
    String javaName,
    String namespace,
    String xmlName,
    TypeRef type,
    boolean required,
    boolean nillable,
    boolean xmlList,
    boolean mixed,
    boolean anyElement,
    List<Alternative> alternatives,
    String javadoc,
    String defaultValue) {

  /** What a field maps. */
  public enum Kind {
    ELEMENT,
    ATTRIBUTE,
    VALUE,
    CONTENT_LIST,
    ANY_ELEMENT,
    ANY_ATTRIBUTE
  }

  public JavaProperty {
    alternatives = List.copyOf(alternatives);
  }

  /** A property without a default value. */
  public JavaProperty(
      Kind kind,
      String javaName,
      String namespace,
      String xmlName,
      TypeRef type,
      boolean required,
      boolean nillable,
      boolean xmlList,
      boolean mixed,
      boolean anyElement,
      List<Alternative> alternatives,
      String javadoc) {
    this(
        kind,
        javaName,
        namespace,
        xmlName,
        type,
        required,
        nillable,
        xmlList,
        mixed,
        anyElement,
        alternatives,
        javadoc,
        null);
  }

  /**
   * @return true if the property is part of the element content, listed in propOrder
   */
  public boolean isContent() {
    return kind == Kind.ELEMENT || kind == Kind.CONTENT_LIST || kind == Kind.ANY_ELEMENT;
  }
}
