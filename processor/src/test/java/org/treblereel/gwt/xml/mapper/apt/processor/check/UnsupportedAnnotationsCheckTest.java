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

package org.treblereel.gwt.xml.mapper.apt.processor.check;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.treblereel.gwt.xml.mapper.apt.ApplicationProcessor;

public class UnsupportedAnnotationsCheckTest {

  @Rule public TemporaryFolder output = new TemporaryFolder();

  @Test
  public void testSupportedBeanHasNoWarnings() throws IOException {
    List<String> warnings =
        compile(
            source(
                "p.Bean",
                "@XMLMapper @XmlRootElement(name = \"bean\") public class Bean {",
                "  @XmlAttribute(required = true) public String id;",
                "  @XmlElement(name = \"v\", required = true) public String value;",
                "  @XmlElementWrapper(name = \"items\") public List<String> items;",
                "}"));
    assertEquals(Collections.emptyList(), warnings);
  }

  @Test
  public void testWarnsOnUnsupportedFieldAnnotations() throws IOException {
    List<String> warnings =
        compile(
            source(
                "p.Bean",
                "@XMLMapper public class Bean {",
                "  @XmlMixed public List<String> mixed;",
                "  @XmlList public List<String> list;",
                "  @XmlList public String[] array;",
                "}"));
    assertWarnings(
        warnings,
        "@XmlMixed is not supported by mapper-xml and is ignored",
        "@XmlList on this type is not supported by mapper-xml and is ignored:"
            + " only collections of strings, numbers, booleans and characters are");
  }

  @Test
  public void testWarnsOnIgnoredAnnotationAttributes() throws IOException {
    List<String> warnings =
        compile(
            source(
                "p.Bean",
                "@XMLMapper public class Bean {",
                "  @XmlElement(nillable = true) public String nillable;",
                "  @XmlElement(nillable = true) public List<String> nillableList;",
                "  @XmlElement(defaultValue = \"x\") public String withDefault;",
                "  @XmlElement(defaultValue = \"x\") public A complexWithDefault;",
                "  @XmlElementWrapper(nillable = true) public List<String> wrapped;",
                "  @XmlElements({@XmlElement(name = \"a\", type = A.class, namespace = \"urn:a\")})",
                "  public List<A> choice;",
                "  public static class A {",
                "    public String value;",
                "  }",
                "}"));
    assertWarnings(
        warnings,
        "@XmlElement(nillable) on an array, collection or map is not supported by mapper-xml"
            + " and is ignored",
        "@XmlElement(defaultValue) on a property with complex content is not supported by"
            + " mapper-xml and is ignored",
        "@XmlElementWrapper(nillable) is not supported by mapper-xml and is ignored");
  }

  @Test
  public void testWarnsOnAnnotatedMethods() throws IOException {
    List<String> warnings =
        compile(
            source(
                "p.Bean",
                "@XMLMapper public class Bean {",
                "  private String value;",
                "  @XmlAttribute public String getValue() { return value; }",
                "  public void setValue(String value) { this.value = value; }",
                "}"));
    assertWarnings(
        warnings, "@XmlAttribute on a method is ignored by mapper-xml, annotate the field instead");
  }

  @Test
  public void testSupportedClassAnnotationsHaveNoWarnings() throws IOException {
    List<String> warnings =
        compile(
            source(
                "p.Bean",
                "@XMLMapper @XmlAccessorOrder(XmlAccessOrder.ALPHABETICAL)",
                "@XmlType(factoryClass = Bean.class, factoryMethod = \"create\")",
                "public class Bean {",
                "  public String value;",
                "  public static Bean create() { return new Bean(); }",
                "}"));
    assertEquals(Collections.emptyList(), warnings);
  }

  @Test
  public void testTransientSuperclassHasNoWarnings() throws IOException {
    // As the spec requires, the properties of a @XmlTransient superclass are mapped in the subclass
    List<String> warnings =
        compile(
            source("p.Base", "@XmlTransient public class Base {", "  public String base;", "}"),
            source(
                "p.Bean",
                "@XMLMapper public class Bean extends Base {",
                "  public String value;",
                "}"));
    assertEquals(Collections.emptyList(), warnings);
  }

  @Test
  public void testPropertyOfTransientTypeFails() throws IOException {
    // as in JAXB, a @XmlTransient class is not mapped: only its subclasses are
    String failure =
        failure(
            source("p.Base", "@XmlTransient public class Base {", "  public String base;", "}"),
            source("p.Bean", "@XMLMapper public class Bean {", "  public Base base;", "}"));
    assertTrue(failure, failure.contains("p.Base is @XmlTransient"));
  }

  @Test
  public void testCollectionOfTransientTypeFails() throws IOException {
    String failure =
        failure(
            source("p.Base", "@XmlTransient public class Base {", "  public String base;", "}"),
            source("p.Bean", "@XMLMapper public class Bean {", "  public List<Base> bases;", "}"));
    assertTrue(failure, failure.contains("p.Base is @XmlTransient"));
  }

  @Test
  public void testTransientMapperFails() throws IOException {
    String failure =
        failure(
            source(
                "p.Bean",
                "@XMLMapper @XmlTransient public class Bean {",
                "  public String v;",
                "}"));
    assertTrue(failure, failure.contains("p.Bean is @XmlTransient"));
  }

  @Test
  public void testElementChoiceOfTransientTypeIsAccepted() throws IOException {
    // the element choices name concrete classes: the declared type is never mapped itself
    List<String> warnings =
        compile(
            source(
                "p.Base",
                "@XmlTransient public abstract class Base {",
                "  public String base;",
                "}"),
            source("p.Sub", "public class Sub extends Base {", "  public String own;", "}"),
            source(
                "p.Bean",
                "@XMLMapper public class Bean {",
                "  @XmlElements({@XmlElement(name = \"sub\", type = Sub.class)})",
                "  public Base base;",
                "}"));
    assertEquals(Collections.emptyList(), warnings);
  }

  @Test
  public void testSchemaFormsHaveNoWarnings() throws IOException {
    // elementFormDefault and attributeFormDefault are both supported
    List<String> warnings =
        compile(
            packageInfo(
                "p",
                "@XmlSchema(namespace = \"urn:p\", attributeFormDefault = XmlNsForm.QUALIFIED)"),
            source("p.Bean", "@XMLMapper public class Bean {", "  public Other other;", "}"),
            source("p.Other", "public class Other {", "  public String value;", "}"));
    assertEquals(Collections.emptyList(), warnings);
  }

  @Test
  public void testQualifiedSchemaHasNoWarnings() throws IOException {
    List<String> warnings =
        compile(
            packageInfo(
                "p", "@XmlSchema(namespace = \"urn:p\", elementFormDefault = XmlNsForm.QUALIFIED)"),
            source("p.Bean", "@XMLMapper public class Bean {", "  public String value;", "}"));
    assertEquals(Collections.emptyList(), warnings);
  }

  @Test
  public void testXmlIdAndXmlIdRefHaveNoWarnings() throws IOException {
    List<String> warnings =
        compile(
            source(
                "p.Bean",
                "@XMLMapper public class Bean {",
                "  @XmlIDREF public Item ref;",
                "  public static class Item {",
                "    @XmlID @XmlAttribute public String id;",
                "  }",
                "}"));
    assertEquals(Collections.emptyList(), warnings);
  }

  @Test
  public void testXmlIdRefWithoutXmlIdFails() throws IOException {
    String failure =
        failure(
            source(
                "p.Bean",
                "@XMLMapper public class Bean {",
                "  @XmlIDREF public Item ref;",
                "  public static class Item {",
                "    public String id;",
                "  }",
                "}"));
    assertTrue(failure, failure.contains("has no property annotated with @XmlID"));
  }

  @Test
  public void testNonStaticFactoryMethodFails() throws IOException {
    String failure =
        failure(
            source(
                "p.Factory",
                "public class Factory {",
                "  public Bean create() { return null; }",
                "}"),
            source(
                "p.Bean",
                "@XMLMapper @XmlType(factoryClass = Factory.class, factoryMethod = \"create\")",
                "public class Bean {",
                "  public String value;",
                "}"));
    assertTrue(failure, failure.contains("does not have a static no-arg factory method"));
  }

  @Test
  public void testXmlAnyAttributeMustBeAMapOfQNames() throws IOException {
    String failure =
        failure(
            source(
                "p.Bean",
                "@XMLMapper public class Bean {",
                "  @XmlAnyAttribute public String any;",
                "}"));
    assertTrue(failure, failure.contains("must be a Map<QName, ?>"));
  }

  /** Runs the processor over sources it must reject, and returns why it did. */
  private String failure(JavaFileObject... sources) throws IOException {
    try {
      compile(sources);
    } catch (RuntimeException | AssertionError e) {
      StringBuilder messages = new StringBuilder();
      for (Throwable t = e; t != null; t = t.getCause()) {
        messages.append(t).append('\n');
      }
      return messages.toString();
    }
    throw new AssertionError("the processor accepted the sources");
  }

  /** Asserts that exactly these warnings were reported, each of them once. */
  private static void assertWarnings(List<String> actual, String... expected) {
    List<String> sortedActual = new ArrayList<>(actual);
    List<String> sortedExpected = new ArrayList<>(Arrays.asList(expected));
    Collections.sort(sortedActual);
    Collections.sort(sortedExpected);
    assertEquals(sortedExpected, sortedActual);
  }

  /** Runs the processor over the sources and returns the mapper-xml warnings it reported. */
  private List<String> compile(JavaFileObject... sources) throws IOException {
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    StandardJavaFileManager files = compiler.getStandardFileManager(diagnostics, null, null);
    File generated = output.newFolder();
    files.setLocation(StandardLocation.SOURCE_OUTPUT, Collections.singletonList(generated));
    files.setLocation(StandardLocation.CLASS_OUTPUT, Collections.singletonList(generated));

    JavaCompiler.CompilationTask task =
        compiler.getTask(
            null,
            files,
            diagnostics,
            Arrays.asList("-proc:only", "-classpath", System.getProperty("java.class.path")),
            null,
            Arrays.asList(sources));
    task.setProcessors(Collections.singletonList(new ApplicationProcessor()));
    boolean success = task.call();

    List<Diagnostic<? extends JavaFileObject>> errors =
        diagnostics.getDiagnostics().stream()
            .filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
            .collect(Collectors.toList());
    assertTrue("compilation failed: " + errors, success && errors.isEmpty());

    return diagnostics.getDiagnostics().stream()
        .filter(d -> d.getKind() == Diagnostic.Kind.WARNING)
        .map(d -> d.getMessage(Locale.ROOT))
        .filter(m -> m.contains("mapper-xml"))
        .collect(Collectors.toList());
  }

  private static JavaFileObject source(String qualifiedName, String... lines) {
    String pkg = qualifiedName.substring(0, qualifiedName.lastIndexOf('.'));
    return javaFile(
        qualifiedName.replace('.', '/'),
        "package "
            + pkg
            + ";\n"
            + "import java.util.List;\n"
            + "import jakarta.xml.bind.annotation.*;\n"
            + "import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;\n"
            + String.join("\n", lines));
  }

  private static JavaFileObject packageInfo(String pkg, String annotation) {
    return javaFile(
        pkg.replace('.', '/') + "/package-info",
        annotation
            + "\npackage "
            + pkg
            + ";\n"
            + "import jakarta.xml.bind.annotation.XmlNsForm;\n"
            + "import jakarta.xml.bind.annotation.XmlSchema;\n");
  }

  private static JavaFileObject javaFile(String path, String code) {
    return new SimpleJavaFileObject(
        URI.create("string:///" + path + JavaFileObject.Kind.SOURCE.extension),
        JavaFileObject.Kind.SOURCE) {
      @Override
      public CharSequence getCharContent(boolean ignoreEncodingErrors) {
        return code;
      }
    };
  }
}
