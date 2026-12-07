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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What to generate and how.
 *
 * @param schemas the entry schemas; their components are merged into one model
 * @param catalogs XML catalogs that resolve schema locations, such as DITA's URNs
 * @param outputDir where the Java sources are written
 * @param packages the package of each target namespace
 * @param defaultPackage the package of no-namespace components and of unmapped namespaces
 * @param simpleTypes typed simple values, or lexical strings for lossless round trips
 * @param inlineSingleUseTypes fold a named type used only as the base of one other type into it
 * @param opaqueNamespaces namespaces whose elements are kept as raw fragments, not generated
 * @param keepUnknown give every class a place for the elements and attributes the schema does not
 *     declare, so that documents that are not valid keep them
 */
public record GeneratorOptions(
    List<Path> schemas,
    List<Path> catalogs,
    Path outputDir,
    Map<String, String> packages,
    String defaultPackage,
    SimpleTypeMode simpleTypes,
    boolean inlineSingleUseTypes,
    Set<String> opaqueNamespaces,
    boolean keepUnknown) {

  /** How simple values are mapped. */
  public enum SimpleTypeMode {
    /** Java types per XSD type, enums for enumerations. */
    TYPED,
    /** The lexical value as written, always a String. */
    STRING
  }

  public GeneratorOptions {
    schemas = List.copyOf(schemas);
    catalogs = List.copyOf(catalogs);
    packages = Map.copyOf(packages);
    opaqueNamespaces = Set.copyOf(opaqueNamespaces);
    if (simpleTypes == null) {
      simpleTypes = SimpleTypeMode.TYPED;
    }
  }

  public static Builder builder() {
    return new Builder();
  }

  /** Builds {@link GeneratorOptions}. */
  public static final class Builder {

    private final List<Path> schemas = new ArrayList<>();
    private final List<Path> catalogs = new ArrayList<>();
    private Path outputDir;
    private final Map<String, String> packages = new LinkedHashMap<>();
    private String defaultPackage;
    private SimpleTypeMode simpleTypes = SimpleTypeMode.TYPED;
    private boolean inlineSingleUseTypes;
    private final Set<String> opaqueNamespaces = new LinkedHashSet<>();
    private boolean keepUnknown;

    public Builder schema(Path schema) {
      schemas.add(schema);
      return this;
    }

    public Builder catalog(Path catalog) {
      catalogs.add(catalog);
      return this;
    }

    public Builder outputDir(Path outputDir) {
      this.outputDir = outputDir;
      return this;
    }

    public Builder namespacePackage(String namespace, String packageName) {
      packages.put(namespace, packageName);
      return this;
    }

    public Builder defaultPackage(String defaultPackage) {
      this.defaultPackage = defaultPackage;
      return this;
    }

    public Builder simpleTypes(SimpleTypeMode simpleTypes) {
      this.simpleTypes = simpleTypes;
      return this;
    }

    public Builder inlineSingleUseTypes(boolean inlineSingleUseTypes) {
      this.inlineSingleUseTypes = inlineSingleUseTypes;
      return this;
    }

    public Builder opaqueNamespace(String namespace) {
      opaqueNamespaces.add(namespace);
      return this;
    }

    public Builder keepUnknown(boolean keepUnknown) {
      this.keepUnknown = keepUnknown;
      return this;
    }

    public GeneratorOptions build() {
      return new GeneratorOptions(
          schemas,
          catalogs,
          outputDir,
          packages,
          defaultPackage,
          simpleTypes,
          inlineSingleUseTypes,
          opaqueNamespaces,
          keepUnknown);
    }
  }
}
