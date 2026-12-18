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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.treblereel.gwt.xml.mapper.xsd.TestResources.path;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLSerializationContext;

/** Generates beans, compiles them with the mapper-xml processor, and round-trips documents. */
class IntegrationTest {

  static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  /** Generates into src, compiles with the processor into classes, and loads them. */
  static ClassLoader build(GeneratorOptions.Builder options, Path dir, String... schemas)
      throws IOException {
    Path src = dir.resolve("src");
    for (String schema : schemas) {
      options.schema(path(schema));
    }
    List<Path> files = XsdGenerator.generate(options.outputDir(src).build());
    Path classes = Files.createDirectories(dir.resolve("classes"));
    String classpath = System.getProperty("java.class.path");
    List<String> args =
        new ArrayList<>(
            Arrays.asList(
                "--release",
                "8",
                "-nowarn",
                "-Xlint:-options",
                "-d",
                classes.toString(),
                "-s",
                Files.createDirectories(dir.resolve("generated")).toString(),
                // the GWT jars carry sources: never compile them from the classpath
                "-sourcepath",
                src.toString(),
                "-implicit:none",
                "-classpath",
                classpath,
                "-processorpath",
                classpath));
    for (Path file : files) {
      args.add(file.toString());
    }
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    java.io.ByteArrayOutputStream errors = new java.io.ByteArrayOutputStream();
    int code = compiler.run(null, null, errors, args.toArray(new String[0]));
    assertEquals(0, code, errors.toString());
    return new URLClassLoader(
        new URL[] {classes.toUri().toURL()}, IntegrationTest.class.getClassLoader());
  }

  static Object mapper(ClassLoader loader, String bean) throws ReflectiveOperationException {
    return Class.forName(bean + "_XMLMapperImpl", true, loader).getField("INSTANCE").get(null);
  }

  static Object read(Object mapper, String xml, XMLDeserializationContext ctx) throws Exception {
    try {
      return mapper
          .getClass()
          .getMethod("read", String.class, XMLDeserializationContext.class)
          .invoke(mapper, xml, ctx);
    } catch (InvocationTargetException e) {
      throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
    }
  }

  static String write(Object mapper, Object bean, XMLSerializationContext ctx) throws Exception {
    try {
      return (String)
          mapper
              .getClass()
              .getMethod("write", Object.class, XMLSerializationContext.class)
              .invoke(mapper, bean, ctx);
    } catch (InvocationTargetException e) {
      throw e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
    }
  }

  static String roundTrip(Object mapper, String xml) throws Exception {
    return write(
        mapper,
        read(mapper, xml, DefaultXMLDeserializationContext.builder().build()),
        DefaultXMLSerializationContext.builder().build());
  }

  static String roundTripWithOrder(Object mapper, String xml) throws Exception {
    ElementOrder order = new ElementOrder();
    Object bean =
        read(mapper, xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
    return write(mapper, bean, DefaultXMLSerializationContext.builder().keepOrder(order).build());
  }

  /**
   * The canonical form: read recording the order, written with it, pretty-printed by two spaces.
   */
  static String canonical(Object mapper, String xml) throws Exception {
    ElementOrder order = new ElementOrder();
    Object bean =
        read(mapper, xml, DefaultXMLDeserializationContext.builder().recordOrder(order).build());
    return write(
        mapper,
        bean,
        DefaultXMLSerializationContext.builder()
            .keepOrder(order)
            .prettyPrint(true)
            .indent("  ")
            .documentAsRead(true)
            .build());
  }

  private static final String PO =
      "<purchaseOrder xmlns=\"urn:po\" orderDate=\"1999-10-20\"><shipTo country=\"US\"><name>Alice</name>"
          + "<zip>90952</zip></shipTo><comment>Hurry</comment><items><item partNum=\"872-AA\" status=\"STATUS\">"
          + "<productName>Lawnmower</productName><quantity>QUANTITY</quantity><USPrice>148.95</USPrice></item>"
          + "</items></purchaseOrder>";

  @Test
  void purchaseOrder(@TempDir Path dir) throws Exception {
    ClassLoader loader =
        build(
            GeneratorOptions.builder().namespacePackage("urn:po", "com.po"), dir, "xsd/it/po.xsd");
    String xml = PO.replace("STATUS", "late").replace("QUANTITY", "1");
    assertEquals(DECLARATION + xml, roundTrip(mapper(loader, "com.po.PurchaseOrderType"), xml));
  }

  @Test
  void stringMode(@TempDir Path dir) throws Exception {
    ClassLoader loader =
        build(
            GeneratorOptions.builder()
                .namespacePackage("urn:po", "com.po")
                .simpleTypes(GeneratorOptions.SimpleTypeMode.STRING),
            dir,
            "xsd/it/po.xsd");
    String xml = PO.replace("STATUS", "hgih").replace("QUANTITY", "007");
    assertEquals(DECLARATION + xml, roundTrip(mapper(loader, "com.po.PurchaseOrderType"), xml));
  }

  @Test
  void mixedAndAny(@TempDir Path dir) throws Exception {
    ClassLoader loader =
        build(GeneratorOptions.builder().defaultPackage("com.mx"), dir, "xsd/it/mixed.xsd");
    String xml =
        "<doc><!--c--><para id=\"p1\">Text <b>bold</b> and "
            + "<svg xmlns=\"http://www.w3.org/2000/svg\"><circle r=\"1\"/></svg>.</para></doc>";
    assertEquals(DECLARATION + xml, roundTripWithOrder(mapper(loader, "com.mx.Doc"), xml));
  }

  @Test
  void polymorphism(@TempDir Path dir) throws Exception {
    ClassLoader loader =
        build(GeneratorOptions.builder().defaultPackage("com.pl"), dir, "xsd/it/poly.xsd");
    String xml =
        "<zoo><animal xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:type=\"Cat\">"
            + "<name>Tom</name><lives>9</lives></animal><circle><id>c</id><r>1</r></circle>"
            + "<square><id>s</id><side>2</side></square></zoo>";
    Object mapper = mapper(loader, "com.pl.Zoo");
    Object zoo = read(mapper, xml, DefaultXMLDeserializationContext.builder().build());
    Object animals = zoo.getClass().getMethod("getAnimal").invoke(zoo);
    assertEquals("com.pl.Cat", ((List<?>) animals).get(0).getClass().getName());
    assertEquals(DECLARATION + xml, roundTrip(mapper, xml));
  }

  @Test
  void namespaces(@TempDir Path dir) throws Exception {
    ClassLoader loader =
        build(
            GeneratorOptions.builder()
                .namespacePackage("urn:one", "com.one")
                .namespacePackage("urn:two", "com.two"),
            dir,
            "xsd/it/one.xsd");
    Object mapper = mapper(loader, "com.one.Box");
    String xml =
        "<one:box xmlns:one=\"urn:one\" xmlns:two=\"urn:two\"><one:item>x</one:item><two:item k=\"v\"/></one:box>";
    Object box = read(mapper, xml, DefaultXMLDeserializationContext.builder().build());
    List<?> content = (List<?>) box.getClass().getMethod("getContent").invoke(box);
    assertEquals(2, content.size());
    assertEquals("com.one.Box$Item", content.get(0).getClass().getName());
    assertEquals("com.two.Item", content.get(1).getClass().getName());
    String once = roundTrip(mapper, xml);
    assertEquals(once, roundTrip(mapper, once.substring(DECLARATION.length())));
  }

  @Test
  void deterministicOutput(@TempDir Path first, @TempDir Path second) throws IOException {
    for (Path dir : List.of(first, second)) {
      XsdGenerator.generate(
          GeneratorOptions.builder()
              .schema(path("xsd/it/poly.xsd"))
              .schema(path("xsd/it/mixed.xsd"))
              .defaultPackage("com.det")
              .outputDir(dir)
              .build());
    }
    assertEquals(tree(first), tree(second));
  }

  private static Map<String, String> tree(Path root) throws IOException {
    Map<String, String> result = new TreeMap<>();
    try (Stream<Path> files = Files.walk(root)) {
      for (Path file : files.filter(Files::isRegularFile).collect(Collectors.toList())) {
        result.put(root.relativize(file).toString(), Files.readString(file));
      }
    }
    assertTrue(!result.isEmpty());
    return result;
  }
}
