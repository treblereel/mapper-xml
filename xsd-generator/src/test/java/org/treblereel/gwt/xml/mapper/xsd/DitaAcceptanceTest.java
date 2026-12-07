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

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.treblereel.gwt.xml.mapper.xsd.TestResources.path;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The DITA 1.3 schemas: generated, compiled with the processor, and round-tripped on a corpus. SVG
 * gets classes from the full SVG 1.1 schema in svg11/, which replaces the stub of the DITA package
 * through svg11/catalog.xml; MathML is kept as raw fragments.
 */
class DitaAcceptanceTest {

  static final String SVG = "http://www.w3.org/2000/svg";
  static final String MATHML = "http://www.w3.org/1998/Math/MathML";

  static ClassLoader loader;
  static GeneratorOptions options;
  static final String SVG_PACKAGE = "org.treblereel.dita.svg";

  /** The elements with mixed content, whose whitespace counts, as {namespace}name. */
  static java.util.Set<String> mixed = new java.util.HashSet<>();
  /** The class of each root element, by {namespace}name. */
  static java.util.Map<String, String> rootClasses = new java.util.HashMap<>();

  @BeforeAll
  static void generateAndCompile() throws Exception {
    Path dir = Paths.get("target", "dita-acceptance");
    if (Files.exists(dir)) {
      try (java.util.stream.Stream<Path> files = Files.walk(dir)) {
        files.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
      }
    }
    GeneratorOptions.Builder options =
        GeneratorOptions.builder()
            .catalog(path("svg11/catalog.xml"))
            .catalog(path("dita13/catalog.xml"))
            .defaultPackage("org.treblereel.dita.model")
            .simpleTypes(GeneratorOptions.SimpleTypeMode.STRING)
            .inlineSingleUseTypes(true)
            .keepUnknown(true)
            .namespacePackage(SVG, SVG_PACKAGE)
            .opaqueNamespace(MATHML);
    String[] shells = {
      "dita13/technicalContent/xsd/ditabase.xsd",
      "dita13/technicalContent/xsd/map.xsd",
      "dita13/bookmap/xsd/bookmap.xsd"
    };
    loader = IntegrationTest.build(options, dir, shells);
    DitaAcceptanceTest.options = options.build();
    java.util.List<org.apache.xerces.xs.XSModel> models = new java.util.ArrayList<>();
    java.util.List<String> sources = new java.util.ArrayList<>();
    for (Path schema : DitaAcceptanceTest.options.schemas()) {
      models.add(SchemaLoader.load(schema, DitaAcceptanceTest.options.catalogs()));
      sources.add(schema.toString());
    }
    for (org.treblereel.gwt.xml.mapper.xsd.model.JavaClass type :
        Models.all(new SchemaCollector(DitaAcceptanceTest.options).collect(models, sources))) {
      String name = "{" + namespaceOf(type.packageName()) + "}" + type.rootName();
      if (type.rootName() != null && !type.name().contains(".")) {
        rootClasses.putIfAbsent(name, type.packageName() + "." + type.name());
      }
      for (org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty property : type.properties()) {
        if (property.mixed() && type.rootName() != null) {
          mixed.add(name);
        }
      }
    }
  }

  /** The namespace of the classes in a package: SVG for the SVG package, else none. */
  static String namespaceOf(String packageName) {
    return SVG_PACKAGE.equals(packageName) ? SVG : "";
  }

  /** The {namespace}name of an element. */
  static String qualified(org.w3c.dom.Element element) {
    String namespace = element.getNamespaceURI();
    return "{" + (namespace == null ? "" : namespace) + "}" + element.getLocalName();
  }

  static Object mapperFor(String root) throws Exception {
    String type = rootClasses.get(root);
    if (type == null) {
      throw new ClassNotFoundException("no mapper for <" + root + ">");
    }
    return IntegrationTest.mapper(loader, type);
  }

  /** Validates a document against the DITA 1.3 shell for its root element, without loading DTDs. */
  /** The namespace declarations of an element, prefix to namespace. */
  static java.util.Map<String, String> declarations(org.w3c.dom.Element element) {
    java.util.Map<String, String> result = new java.util.TreeMap<>();
    org.w3c.dom.NamedNodeMap attributes = element.getAttributes();
    for (int i = 0; i < attributes.getLength(); i++) {
      org.w3c.dom.Node attribute = attributes.item(i);
      if ("http://www.w3.org/2000/xmlns/".equals(attribute.getNamespaceURI())) {
        result.put(attribute.getNodeName(), attribute.getNodeValue());
      }
    }
    return result;
  }

  static String invalid(String xml, String root) {
    String shell =
        root.equals("map")
            ? "dita13/technicalContent/xsd/map.xsd"
            : root.equals("bookmap")
                ? "dita13/bookmap/xsd/bookmap.xsd"
                : "dita13/technicalContent/xsd/ditabase.xsd";
    try {
      javax.xml.validation.Validator validator = schema(shell).newValidator();
      javax.xml.parsers.SAXParserFactory factory = javax.xml.parsers.SAXParserFactory.newInstance();
      factory.setNamespaceAware(true);
      factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
      validator.validate(
          new javax.xml.transform.sax.SAXSource(
              factory.newSAXParser().getXMLReader(),
              new org.xml.sax.InputSource(new java.io.StringReader(xml))));
      return null;
    } catch (Exception e) {
      return String.valueOf(e.getMessage());
    }
  }

  private static final java.util.Map<String, javax.xml.validation.Schema> SCHEMAS =
      new java.util.HashMap<>();

  private static javax.xml.validation.Schema schema(String shell) throws Exception {
    javax.xml.validation.Schema known = SCHEMAS.get(shell);
    if (known == null) {
      javax.xml.validation.SchemaFactory factory =
          javax.xml.validation.SchemaFactory.newInstance(
              javax.xml.XMLConstants.W3C_XML_SCHEMA_NS_URI);
      factory.setResourceResolver(
          javax.xml.catalog.CatalogManager.catalogResolver(
              javax.xml.catalog.CatalogFeatures.builder()
                  .with(javax.xml.catalog.CatalogFeatures.Feature.RESOLVE, "continue")
                  .build(),
              path("svg11/catalog.xml").toUri(),
              path("dita13/catalog.xml").toUri()));
      // the SVG 1.1 content models violate Unique Particle Attribution, as the DTD conversion does
      factory.setFeature("http://apache.org/xml/features/validation/schema-full-checking", false);
      known = factory.newSchema(path(shell).toFile());
      SCHEMAS.put(shell, known);
    }
    return known;
  }

  @Test
  void corpusRoundTrip() throws Exception {
    Path corpus = path("dita13-corpus");
    java.util.List<Path> files;
    try (java.util.stream.Stream<Path> walk = Files.walk(corpus)) {
      files =
          walk.filter(f -> f.toString().endsWith(".dita") || f.toString().endsWith(".ditamap"))
              .sorted()
              .collect(java.util.stream.Collectors.toList());
    }
    java.util.List<String> failures = new java.util.ArrayList<>();
    java.util.List<String> skipped = new java.util.ArrayList<>();
    int keptInvalid = 0;
    for (Path file : files) {
      String xml = new String(Files.readAllBytes(file), java.nio.charset.StandardCharsets.UTF_8);
      if (xml.startsWith("\uFEFF")) {
        xml = xml.substring(1);
      }
      try {
        org.w3c.dom.Document input = DomCompare.parse(xml);
        String root = input.getDocumentElement().getLocalName();
        String invalid = invalid(xml, root);
        Object mapper = mapperFor(qualified(input.getDocumentElement()));
        String written =
            IntegrationTest.roundTripWithOrder(
                mapper, xml.replaceFirst("^\\s*<\\?xml[^>]*\\?>\\s*", ""));
        org.w3c.dom.Document output = DomCompare.parse(written);
        String difference = DomCompare.difference(input, output, mixed);
        if (difference == null
            && !declarations(input.getDocumentElement())
                .equals(declarations(output.getDocumentElement()))) {
          difference =
              "namespace declarations of the root "
                  + declarations(input.getDocumentElement())
                  + " => "
                  + declarations(output.getDocumentElement());
        }
        if (invalid != null) {
          // not valid for the shells: what the schema does not know is kept by --keep-unknown
          if (difference == null) {
            keptInvalid++;
          } else {
            skipped.add(corpus.relativize(file) + ": " + invalid + " => " + difference);
          }
        } else if (difference != null) {
          failures.add(corpus.relativize(file) + ": " + difference);
        }
      } catch (Throwable e) {
        failures.add(corpus.relativize(file) + ": " + e);
      }
    }
    int valid = files.size() - skipped.size() - keptInvalid;
    System.out.println(
        "DITA corpus: "
            + (valid - failures.size())
            + "/"
            + valid
            + " valid documents round-trip; "
            + skipped.size()
            + " of "
            + files.size()
            + " are not valid DITA 1.3 for these shells and differ; "
            + keptInvalid
            + " invalid documents round-trip too (--keep-unknown)");
    for (String failure : failures) {
      System.out.println("  FAIL " + failure);
    }
    for (String skip : skipped) {
      System.out.println("  SKIP " + skip);
    }
    assertTrue(valid >= 100, "only " + valid + " valid documents in the corpus");
    assertTrue(skipped.isEmpty(), skipped.size() + " invalid documents lose content");
    assertTrue(failures.isEmpty(), failures.size() + " of " + valid + " valid documents differ");
  }

  @Test
  void svgIsReadIntoClasses() throws Exception {
    String xml =
        new String(
            Files.readAllBytes(path("dita13-corpus/svg/02-structure.dita")),
            java.nio.charset.StandardCharsets.UTF_8);
    Object topic =
        IntegrationTest.read(
            mapperFor("{}topic"),
            xml.replaceFirst("^\\s*<\\?xml[^>]*\\?>\\s*", ""),
            org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext.builder().build());
    java.util.Set<String> svg = new java.util.TreeSet<>();
    java.util.List<Object> fragments = new java.util.ArrayList<>();
    collect(
        topic,
        svg,
        fragments,
        java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
    assertTrue(fragments.isEmpty(), String.valueOf(fragments));
    assertTrue(
        svg.containsAll(
            java.util.Arrays.asList(
                "Svg",
                "Defs",
                "LinearGradient",
                "Stop",
                "ClipPath",
                "Marker",
                "G",
                "Rect",
                "Use",
                "A",
                "Image")),
        String.valueOf(svg));
  }

  /** Collects the SVG classes and the raw fragments reachable from a bean. */
  private static void collect(
      Object value,
      java.util.Set<String> svg,
      java.util.List<Object> fragments,
      java.util.Set<Object> seen)
      throws IllegalAccessException {
    if (value instanceof org.treblereel.gwt.xml.mapper.api.XmlFragment) {
      fragments.add(value);
    } else if (value instanceof Iterable) {
      for (Object item : (Iterable<?>) value) {
        collect(item, svg, fragments, seen);
      }
    } else if (value != null
        && value.getClass().getName().startsWith("org.treblereel.dita.")
        && !value.getClass().isEnum()
        && seen.add(value)) {
      if (value.getClass().getPackage().getName().equals(SVG_PACKAGE)) {
        svg.add(value.getClass().getSimpleName());
      }
      for (Class<?> type = value.getClass(); type != Object.class; type = type.getSuperclass()) {
        for (java.lang.reflect.Field field : type.getDeclaredFields()) {
          if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
            field.setAccessible(true);
            collect(field.get(value), svg, fragments, seen);
          }
        }
      }
    }
  }

  @Test
  void compiles() throws Exception {
    long classes;
    try (java.util.stream.Stream<Path> files =
        Files.walk(Paths.get("target", "dita-acceptance", "src"))) {
      classes = files.filter(f -> f.toString().endsWith(".java")).count();
    }
    System.out.println("DITA 1.3: " + classes + " generated source files");
    assertTrue(classes > 300, String.valueOf(classes));
    assertTrue(loader.loadClass("org.treblereel.dita.model.Topic_XMLMapperImpl") != null);
  }
}
