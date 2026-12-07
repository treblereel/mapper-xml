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

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.xerces.xs.XSModel;
import org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel;

/** Generates {@code @XMLMapper} beans from XML Schemas. */
public final class XsdGenerator {

  private XsdGenerator() {}

  /**
   * Loads every entry schema, collects and merges them into one model, and writes the Java sources.
   *
   * @return the written files, sorted
   * @throws GenerationException if a schema cannot be read or turned into beans
   */
  public static List<Path> generate(GeneratorOptions options) {
    if (options.schemas().isEmpty()) {
      throw new GenerationException("No schema to generate from");
    }
    if (options.outputDir() == null) {
      throw new GenerationException("No output directory");
    }
    List<XSModel> models = new ArrayList<>();
    List<String> sources = new ArrayList<>();
    for (Path schema : options.schemas()) {
      models.add(SchemaLoader.load(schema, options.catalogs()));
      sources.add(schema.toString());
    }
    GeneratorModel model = new SchemaCollector(options).collect(models, sources);
    return new JavaEmitter().emit(model, options.outputDir());
  }
}
