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
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A generated enum.
 *
 * @param packageName its package
 * @param name its name, {@code Outer.Inner} when nested
 * @param constantToValue the constants and their XML values, in order
 * @param javadoc the documentation of the schema, or null
 */
public record JavaEnum(
    String packageName, String name, Map<String, String> constantToValue, String javadoc) {

  public JavaEnum {
    constantToValue = Collections.unmodifiableMap(new LinkedHashMap<>(constantToValue));
  }

  /**
   * @return the name of the enum inside its outer class, or its name
   */
  public String simpleName() {
    return name.substring(name.lastIndexOf('.') + 1);
  }
}
