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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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

  /** The DITA 1.3 corpus files that are valid for the shells, without a BOM. */
  static Map<Path, String> validCorpus() throws Exception {
    Path corpus = path("dita13-corpus");
    Map<Path, String> result = new TreeMap<>();
    try (Stream<Path> walk = Files.walk(corpus)) {
      for (Path file :
          walk.filter(f -> f.toString().endsWith(".dita") || f.toString().endsWith(".ditamap"))
              .sorted()
              .collect(Collectors.toList())) {
        String xml = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        if (xml.startsWith("﻿")) {
          xml = xml.substring(1);
        }
        String root = DomCompare.parse(xml).getDocumentElement().getLocalName();
        if (invalid(xml, root) == null) {
          result.put(corpus.relativize(file), xml);
        }
      }
    }
    return result;
  }

  /**
   * What is wrong with the canonical form of a document, or null: its meaning must be the input's,
   * writing it again must change nothing, it has an XML declaration only if the input had one, and
   * it ends with one line break.
   */
  static String canonicalProblem(String xml) throws Exception {
    Document input = DomCompare.parse(xml);
    Object mapper = mapperFor(qualified(input.getDocumentElement()));
    String once = IntegrationTest.canonical(mapper, xml);
    String difference = DomCompare.difference(input, DomCompare.parse(once), mixed);
    if (difference != null) {
      return "meaning: " + difference;
    }
    String twice = IntegrationTest.canonical(mapper, once);
    if (!once.equals(twice)) {
      return "not idempotent: " + firstDifference(once, twice);
    }
    if (xml.trim().startsWith("<?xml") != once.startsWith("<?xml")) {
      return "declaration: input "
          + xml.trim().startsWith("<?xml")
          + ", output "
          + once.startsWith("<?xml");
    }
    if (!once.endsWith(">\n") || once.endsWith("\n\n")) {
      return "final line break";
    }
    return null;
  }

  /** The first line where two texts differ, from both. */
  static String firstDifference(String a, String b) {
    String[] x = a.split("\n", -1);
    String[] y = b.split("\n", -1);
    for (int i = 0; i < Math.max(x.length, y.length); i++) {
      String p = i < x.length ? x[i] : "<end>";
      String q = i < y.length ? y[i] : "<end>";
      if (!p.equals(q)) {
        return "line " + (i + 1) + ": [" + p + "] vs [" + q + "]";
      }
    }
    return "equal";
  }

  /** Reads a fixture of dita13-canonical byte for byte. */
  static String fixture(String name) throws Exception {
    return new String(Files.readAllBytes(path("dita13-canonical/" + name)), StandardCharsets.UTF_8);
  }

  /** The canonical form of a fixture is its expected file, and the expected file is canonical. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "noDeclaration",
        "declarationKept",
        "doctypeAndPi",
        "indentation",
        "mixedNotIndented",
        "preformattedKept",
        "xmlSpacePreserve",
        "noDefaults",
        "attributeOrder",
        "innerCommentPiCdata",
        "bomAndCrlf",
        "emptyAttributes",
        "repeatedSingle",
        "outOfOrder",
        "textInImage"
      })
  void canonicalForm(String name) throws Exception {
    String input = fixture(name + ".dita");
    String expected = fixture(name + ".expected.dita");
    // the root's name from the text: a fixture may refer to an entity that no parser here declares
    Matcher root = Pattern.compile("<([A-Za-z][\\w.-]*)[\\s>/]").matcher(expected);
    assertTrue(root.find(), name);
    Object mapper = mapperFor("{}" + root.group(1));
    assertEquals(expected, IntegrationTest.canonical(mapper, input), name);
    assertEquals(
        expected, IntegrationTest.canonical(mapper, expected), name + " is not canonical itself");
  }

  /**
   * The canonical form of the DITA files of a directory named by -Ddita.external, for a real
   * project. Prints a summary; fails on differences only with -Ddita.external.strict=true.
   */
  @Test
  void externalCanonical() throws Exception {
    String directory = System.getProperty("dita.external");
    assumeTrue(directory != null && !directory.isEmpty(), "no -Ddita.external");
    List<Path> files;
    try (Stream<Path> walk = Files.walk(Paths.get(directory))) {
      files =
          walk.filter(f -> f.toString().endsWith(".dita") || f.toString().endsWith(".ditamap"))
              .sorted()
              .collect(Collectors.toList());
    }
    Pattern entity = Pattern.compile("&(?!(amp|lt|gt|quot|apos);)[A-Za-z_][\\w.-]*;");
    int ok = 0;
    int notWellFormed = 0;
    int notDita = 0;
    int entities = 0;
    List<String> differing = new ArrayList<>();
    List<String> failed = new ArrayList<>();
    for (Path file : files) {
      String xml = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
      if (xml.startsWith("﻿")) {
        xml = xml.substring(1);
      }
      if (entity.matcher(xml).find()) {
        entities++;
      }
      Document input;
      try {
        input = DomCompare.parse(xml);
      } catch (Exception e) {
        notWellFormed++;
        continue;
      }
      if (!rootClasses.containsKey(qualified(input.getDocumentElement()))) {
        notDita++;
        continue;
      }
      try {
        String problem = canonicalProblem(xml);
        if (problem == null) {
          ok++;
        } else {
          differing.add(file + ": " + problem);
        }
      } catch (Throwable e) {
        failed.add(file + ": " + e);
      }
    }
    System.out.println(
        "External canonical "
            + directory
            + ": files "
            + files.size()
            + ", canonical "
            + ok
            + ", differing "
            + differing.size()
            + ", failed "
            + failed.size()
            + ", not well-formed "
            + notWellFormed
            + ", skipped: not DITA 1.3 "
            + notDita
            + ", with entities other than the predefined "
            + entities);
    for (String line : differing) {
      System.out.println("  DIFF " + line);
    }
    for (String line : failed) {
      System.out.println("  FAIL " + line);
    }
    if (Boolean.getBoolean("dita.external.strict")) {
      assertTrue(
          differing.isEmpty() && failed.isEmpty(), differing.size() + failed.size() + " files");
    }
  }

  /** One mapper read and written by several threads at once gives each its own document. */
  @Test
  void concurrentCanonical() throws Exception {
    List<String> names = Arrays.asList("outOfOrder", "attributeOrder", "mixedNotIndented");
    ExecutorService pool = Executors.newFixedThreadPool(8);
    try {
      List<Future<?>> runs = new ArrayList<>();
      for (int thread = 0; thread < 8; thread++) {
        int offset = thread;
        runs.add(
            pool.submit(
                () -> {
                  for (int round = 0; round < 100; round++) {
                    String name = names.get((offset + round) % names.size());
                    assertEquals(
                        fixture(name + ".expected.dita"),
                        IntegrationTest.canonical(mapperFor("{}topic"), fixture(name + ".dita")),
                        name);
                  }
                  return null;
                }));
      }
      for (Future<?> run : runs) {
        run.get();
      }
    } finally {
      pool.shutdownNow();
    }
  }

  /** Text where the schema allows none is kept, and writing it again changes nothing. */
  @Test
  void strayTextIsStable() throws Exception {
    String input = fixture("strayText.dita");
    Object mapper = mapperFor("{}topic");
    String once = IntegrationTest.canonical(mapper, input);
    // the text is kept in place; pretty print lays out the whitespace around it, which counts for
    // nothing in content that holds elements only
    assertEquals(
        "<topic id=\"t\">\n  <title>T</title>\n  <body>loose\n    <p>a</p>tail\n  </body>\n</topic>\n",
        once);
    assertEquals(once, IntegrationTest.canonical(mapper, once));
  }

  /** A reference to an undeclared entity: the document cannot be read, so it is not rewritten. */
  @Test
  void undeclaredEntityFails() throws Exception {
    String input =
        "<!DOCTYPE topic PUBLIC \"-//OASIS//DTD DITA Topic//EN\" \"topic.dtd\">\n"
            + "<topic id=\"t\"><title>T</title><body><p>Use &product; now</p></body></topic>\n";
    Exception e =
        assertThrows(Exception.class, () -> IntegrationTest.canonical(mapperFor("{}topic"), input));
    assertTrue(String.valueOf(e.getMessage()).contains("product"), String.valueOf(e));
  }

  /** A reference in text that the schema allows nowhere cannot be kept. */
  @Test
  void strayTextWithEntityFails() throws Exception {
    String input =
        "<!DOCTYPE topic [<!ENTITY product \"X\">]>\n"
            + "<topic id=\"t\"><title>T</title><body>&product;<p>a</p></body></topic>\n";
    Exception e =
        assertThrows(Exception.class, () -> IntegrationTest.canonical(mapperFor("{}topic"), input));
    assertTrue(String.valueOf(e.getMessage()).contains("&product;"), String.valueOf(e));
  }

  /** Without an element order a bean is read and written as before these features. */
  @Test
  void withoutOrderNothingChanges() throws Exception {
    String xml =
        "<topic id=\"t\" audience=\"\"><title>T</title><titlealts><navtitle>A</navtitle>"
            + "<navtitle>B</navtitle></titlealts><body>loose<p>a</p></body></topic>";
    assertEquals(
        IntegrationTest.DECLARATION
            + "<topic xmlns:ditaarch=\"http://dita.oasis-open.org/architecture/2005/\" id=\"t\">"
            + "<title>T</title><titlealts><navtitle>B</navtitle></titlealts>"
            + "<body><p>a</p></body></topic>",
        IntegrationTest.roundTrip(mapperFor("{}topic"), xml));
  }

  @Test
  void corpusCanonical() throws Exception {
    Map<Path, String> corpus = validCorpus();
    List<String> failures = new ArrayList<>();
    for (Map.Entry<Path, String> file : corpus.entrySet()) {
      try {
        String problem = canonicalProblem(file.getValue());
        if (problem != null) {
          failures.add(file.getKey() + ": " + problem);
        }
      } catch (Throwable e) {
        failures.add(file.getKey() + ": " + e);
      }
    }
    System.out.println(
        "DITA corpus canonical: " + (corpus.size() - failures.size()) + "/" + corpus.size());
    for (String failure : failures) {
      System.out.println("  FAIL " + failure);
    }
    assertTrue(corpus.size() >= 100, "only " + corpus.size() + " valid documents");
    assertTrue(failures.isEmpty(), failures.size() + " of " + corpus.size() + " differ");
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
