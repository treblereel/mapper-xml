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

import java.io.StringReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.xml.XMLConstants;
import javax.xml.catalog.CatalogFeatures;
import javax.xml.catalog.CatalogManager;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.sax.SAXSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import org.apache.xerces.xs.XSModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.XmlFragment;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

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
  static Set<String> mixed = new HashSet<>();

  /** The class of each root element, by {namespace}name. */
  static Map<String, String> rootClasses = new HashMap<>();

  @BeforeAll
  static void generateAndCompile() throws Exception {
    Path dir = Paths.get("target", "dita-acceptance");
    if (Files.exists(dir)) {
      try (Stream<Path> files = Files.walk(dir)) {
        files.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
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
    List<XSModel> models = new ArrayList<>();
    List<String> sources = new ArrayList<>();
    for (Path schema : DitaAcceptanceTest.options.schemas()) {
      models.add(SchemaLoader.load(schema, DitaAcceptanceTest.options.catalogs()));
      sources.add(schema.toString());
    }
    for (JavaClass type :
        Models.all(new SchemaCollector(DitaAcceptanceTest.options).collect(models, sources))) {
      String name = "{" + namespaceOf(type.packageName()) + "}" + type.rootName();
      if (type.rootName() != null && !type.name().contains(".")) {
        rootClasses.putIfAbsent(name, type.packageName() + "." + type.name());
      }
      for (JavaProperty property : type.properties()) {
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
  static String qualified(Element element) {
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
  static Map<String, String> declarations(Element element) {
    Map<String, String> result = new TreeMap<>();
    NamedNodeMap attributes = element.getAttributes();
    for (int i = 0; i < attributes.getLength(); i++) {
      Node attribute = attributes.item(i);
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
      Validator validator = schema(shell).newValidator();
      SAXParserFactory factory = SAXParserFactory.newInstance();
      factory.setNamespaceAware(true);
      factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
      validator.validate(
          new SAXSource(
              factory.newSAXParser().getXMLReader(), new InputSource(new StringReader(xml))));
      return null;
    } catch (Exception e) {
      return String.valueOf(e.getMessage());
    }
  }

  private static final Map<String, Schema> SCHEMAS = new HashMap<>();

  private static Schema schema(String shell) throws Exception {
    Schema known = SCHEMAS.get(shell);
    if (known == null) {
      SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
      factory.setResourceResolver(
          CatalogManager.catalogResolver(
              CatalogFeatures.builder().with(CatalogFeatures.Feature.RESOLVE, "continue").build(),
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
    List<Path> files;
    try (Stream<Path> walk = Files.walk(corpus)) {
      files =
          walk.filter(f -> f.toString().endsWith(".dita") || f.toString().endsWith(".ditamap"))
              .sorted()
              .collect(Collectors.toList());
    }
    List<String> failures = new ArrayList<>();
    List<String> skipped = new ArrayList<>();
    int keptInvalid = 0;
    for (Path file : files) {
      String xml = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
      if (xml.startsWith("\uFEFF")) {
        xml = xml.substring(1);
      }
      try {
        Document input = DomCompare.parse(xml);
        String root = input.getDocumentElement().getLocalName();
        String invalid = invalid(xml, root);
        Object mapper = mapperFor(qualified(input.getDocumentElement()));
        String written =
            IntegrationTest.roundTripWithOrder(
                mapper, xml.replaceFirst("^\\s*<\\?xml[^>]*\\?>\\s*", ""));
        Document output = DomCompare.parse(written);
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
            StandardCharsets.UTF_8);
    Object topic =
        IntegrationTest.read(
            mapperFor("{}topic"),
            xml.replaceFirst("^\\s*<\\?xml[^>]*\\?>\\s*", ""),
            DefaultXMLDeserializationContext.builder().build());
    Set<String> svg = new TreeSet<>();
    List<Object> fragments = new ArrayList<>();
    collect(topic, svg, fragments, Collections.newSetFromMap(new IdentityHashMap<>()));
    assertTrue(fragments.isEmpty(), String.valueOf(fragments));
    assertTrue(
        svg.containsAll(
            Arrays.asList(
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
      Object value, Set<String> svg, List<Object> fragments, Set<Object> seen)
      throws IllegalAccessException {
    if (value instanceof XmlFragment) {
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
        for (Field field : type.getDeclaredFields()) {
          if (!Modifier.isStatic(field.getModifiers())) {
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
    try (Stream<Path> files = Files.walk(Paths.get("target", "dita-acceptance", "src"))) {
      classes = files.filter(f -> f.toString().endsWith(".java")).count();
    }
    System.out.println("DITA 1.3: " + classes + " generated source files");
    assertTrue(classes > 300, String.valueOf(classes));
    assertTrue(loader.loadClass("org.treblereel.dita.model.Topic_XMLMapperImpl") != null);
  }
}
