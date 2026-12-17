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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.treblereel.gwt.xml.mapper.xsd.TestResources.path;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.apache.xerces.xs.XSModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.XmlFragment;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;

/** The full SVG 1.1 schema in svg11/: generated, compiled with the processor, and round-tripped. */
class SvgAcceptanceTest {

  static final String SVG = "http://www.w3.org/2000/svg";
  static final String PACKAGE = "org.example.svg";

  static ClassLoader loader;

  /** The elements with mixed content, as {namespace}name. */
  static Set<String> mixed = new HashSet<>();

  @BeforeAll
  static void generateAndCompile() throws Exception {
    Path dir = Paths.get("target", "svg-acceptance");
    if (Files.exists(dir)) {
      try (java.util.stream.Stream<Path> files = Files.walk(dir)) {
        files.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
      }
    }
    GeneratorOptions.Builder options =
        GeneratorOptions.builder().namespacePackage(SVG, PACKAGE).keepUnknown(true);
    loader = IntegrationTest.build(options, dir, "svg11/svg11.xsd");
    GeneratorOptions built = options.build();
    List<XSModel> models = new ArrayList<>();
    List<String> sources = new ArrayList<>();
    for (Path schema : built.schemas()) {
      models.add(SchemaLoader.load(schema, built.catalogs()));
      sources.add(schema.toString());
    }
    for (JavaClass type : Models.all(new SchemaCollector(built).collect(models, sources))) {
      for (JavaProperty property : type.properties()) {
        if (property.mixed() && type.rootName() != null) {
          mixed.add("{" + SVG + "}" + type.rootName());
        }
      }
    }
  }

  private static String sample(String name) throws Exception {
    return new String(Files.readAllBytes(path("svg11/samples/" + name)), StandardCharsets.UTF_8);
  }

  private static Object svg() throws ReflectiveOperationException {
    return IntegrationTest.mapper(loader, PACKAGE + ".Svg");
  }

  @ParameterizedTest
  @ValueSource(strings = {"01-shapes.svg", "02-structure.svg", "03-text.svg", "04-filter-anim.svg"})
  void roundTrip(String name) throws Exception {
    String xml = sample(name);
    String written = IntegrationTest.roundTripWithOrder(svg(), xml);
    assertNull(
        DomCompare.difference(DomCompare.parse(xml), DomCompare.parse(written), mixed), written);
  }

  @Test
  void elementsAreReadIntoClasses() throws Exception {
    Set<String> classes = new TreeSet<>();
    List<Object> fragments = new ArrayList<>();
    for (String name : Arrays.asList("01-shapes.svg", "02-structure.svg", "03-text.svg")) {
      collect(read(name), classes, fragments);
    }
    assertTrue(fragments.isEmpty(), String.valueOf(fragments));
    assertTrue(
        classes.containsAll(
            Arrays.asList(
                "Circle",
                "Ellipse",
                "Line",
                "Path",
                "Polygon",
                "Polyline",
                "Rect",
                "Defs",
                "LinearGradient",
                "Stop",
                "Symbol",
                "ClipPath",
                "Marker",
                "G",
                "Use",
                "A",
                "Image",
                "Text",
                "Tspan",
                "TextPath",
                "Style",
                "Switch")),
        String.valueOf(classes));
  }

  @Test
  void elementsTheSchemaDoesNotAllowThereAreKept() throws Exception {
    Set<String> classes = new TreeSet<>();
    List<Object> fragments = new ArrayList<>();
    collect(read("04-filter-anim.svg"), classes, fragments);
    assertTrue(
        classes.containsAll(
            Arrays.asList(
                "Filter",
                "FeGaussianBlur",
                "FeOffset",
                "Pattern",
                "Mask",
                "Animate",
                "AnimateTransform",
                "Metadata")),
        String.valueOf(classes));
    // <foreignObject> is allowed only inside <switch>, and the content of <metadata> is any
    assertEquals(2, fragments.size(), String.valueOf(fragments));
  }

  @Test
  void attributesAreTyped() throws Exception {
    Class<?> rect = loader.loadClass(PACKAGE + ".Rect");
    for (String name : Arrays.asList("x", "y", "width", "height", "rx", "fill", "stroke")) {
      assertEquals(String.class, rect.getDeclaredField(name).getType(), name);
    }
    assertTrue(rect.getDeclaredField("strokeLinecap").getType().isEnum());
  }

  private static Object read(String name) throws Exception {
    return IntegrationTest.read(
        svg(), sample(name), DefaultXMLDeserializationContext.builder().build());
  }

  /** Collects the classes and the raw fragments reachable from a bean. */
  private static void collect(Object value, Set<String> classes, List<Object> fragments)
      throws IllegalAccessException {
    collect(value, classes, fragments, Collections.newSetFromMap(new IdentityHashMap<>()));
  }

  private static void collect(
      Object value, Set<String> classes, List<Object> fragments, Set<Object> seen)
      throws IllegalAccessException {
    if (value instanceof XmlFragment) {
      fragments.add(value);
    } else if (value instanceof Iterable) {
      for (Object item : (Iterable<?>) value) {
        collect(item, classes, fragments, seen);
      }
    } else if (value != null
        && value.getClass().getName().startsWith(PACKAGE + ".")
        && !value.getClass().isEnum()
        && seen.add(value)) {
      classes.add(value.getClass().getSimpleName());
      for (Class<?> type = value.getClass(); type != Object.class; type = type.getSuperclass()) {
        for (Field field : type.getDeclaredFields()) {
          if (!Modifier.isStatic(field.getModifiers())) {
            field.setAccessible(true);
            collect(field.get(value), classes, fragments, seen);
          }
        }
      }
    }
  }
}
