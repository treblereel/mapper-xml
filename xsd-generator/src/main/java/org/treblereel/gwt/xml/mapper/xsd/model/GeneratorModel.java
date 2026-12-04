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
 * Everything to generate.
 *
 * @param packages the packages
 * @param classes the top-level classes
 * @param enums the top-level enums
 */
public record GeneratorModel(
    List<JavaPackage> packages, List<JavaClass> classes, List<JavaEnum> enums) {

  public GeneratorModel {
    packages = List.copyOf(packages);
    classes = List.copyOf(classes);
    enums = List.copyOf(enums);
  }
}
