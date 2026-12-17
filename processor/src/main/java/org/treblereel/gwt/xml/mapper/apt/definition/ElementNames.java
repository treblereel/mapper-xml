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

/**
 * The keys of element choices ({@code XmlElements}, {@code XmlElementRefs}): the local name, or
 * {@code {namespace}local} (Clark notation) when the entry names its namespace, so that entries
 * with the same local name in different namespaces stay apart.
 */
public final class ElementNames {

  private ElementNames() {}

  /**
   * @return the key of an element choice
   */
  public static String key(String namespace, String localName) {
    return namespace == null || namespace.isEmpty() ? localName : "{" + namespace + "}" + localName;
  }

  /**
   * @return the local name of a key
   */
  public static String localPart(String key) {
    return key.startsWith("{") ? key.substring(key.indexOf('}') + 1) : key;
  }

  /**
   * @return the namespace of a key, or null when it names none
   */
  public static String namespace(String key) {
    return key.startsWith("{") ? key.substring(1, key.indexOf('}')) : null;
  }
}
