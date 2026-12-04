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

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * A package of generated classes, written as {@code package-info.java}.
 *
 * @param name the package
 * @param namespace its target namespace, or null
 * @param elementQualified {@code elementFormDefault="qualified"}
 * @param attributeQualified {@code attributeFormDefault="qualified"}
 * @param prefixToNamespace the prefixes to declare with {@code @XmlNs}
 */
public record JavaPackage(
    String name,
    String namespace,
    boolean elementQualified,
    boolean attributeQualified,
    Map<String, String> prefixToNamespace) {

  public JavaPackage {
    prefixToNamespace = Collections.unmodifiableMap(new TreeMap<>(prefixToNamespace));
  }
}
