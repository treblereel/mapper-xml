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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.treblereel.gwt.xml.mapper.xsd.model.Alternative;
import org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaEnum;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaPackage;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;
import org.treblereel.gwt.xml.mapper.xsd.model.TypeRef;

class JavaEmitterTest {

  private static final String PKG = "com.example";

  private static JavaProperty property(
      JavaProperty.Kind kind, String javaName, String xmlName, TypeRef type) {
    return new JavaProperty(
        kind, javaName, null, xmlName, type, false, false, false, false, false, List.of(), null);
  }

  private static JavaClass bean(String name, String root, List<JavaProperty> properties) {
    return new JavaClass(
        PKG,
        name,
        false,
        null,
        null,
        root,
        name,
        List.of(),
        properties,
        List.of(),
        List.of(),
        null);
  }

  private static GeneratorModel model() {
    TypeRef b = new TypeRef(PKG, "B", List.of(), false);
    TypeRef importance = new TypeRef(PKG, "Importance", List.of(), false);
    JavaProperty content =
        new JavaProperty(
            JavaProperty.Kind.CONTENT_LIST,
            "content",
            null,
            null,
            TypeRef.list(TypeRef.of(Object.class)),
            false,
            false,
            false,
            true,
            false,
            List.of(new Alternative(null, "b", b)),
            "The content.");
    JavaClass p =
        new JavaClass(
            PKG,
            "P",
            false,
            null,
            null,
            "p",
            "p.class",
            List.of(),
            List.of(
                new JavaProperty(
                    JavaProperty.Kind.ATTRIBUTE,
                    "id",
                    null,
                    "id",
                    TypeRef.of(String.class),
                    true,
                    false,
                    false,
                    false,
                    false,
                    List.of(),
                    null),
                new JavaProperty(
                    JavaProperty.Kind.ATTRIBUTE,
                    "lang",
                    "http://www.w3.org/XML/1998/namespace",
                    "lang",
                    TypeRef.of(String.class),
                    false,
                    false,
                    false,
                    false,
                    false,
                    List.of(),
                    null),
                property(JavaProperty.Kind.ATTRIBUTE, "importance", "importance", importance),
                content),
            List.of(),
            List.of(),
            "A paragraph.");
    JavaClass bean =
        bean(
            "B",
            "b",
            List.of(
                property(JavaProperty.Kind.ELEMENT, "title", "title", TypeRef.of(String.class)),
                property(
                    JavaProperty.Kind.ELEMENT,
                    "items",
                    "item",
                    TypeRef.list(TypeRef.of(String.class))),
                property(JavaProperty.Kind.ELEMENT, "flag", "flag", TypeRef.primitive("boolean")),
                property(JavaProperty.Kind.ANY_ELEMENT, "any", null, TypeRef.of(Object.class))));
    JavaClass value =
        bean(
            "Money",
            "money",
            List.of(
                property(
                    JavaProperty.Kind.ATTRIBUTE, "currency", "currency", TypeRef.of(String.class)),
                property(
                    JavaProperty.Kind.VALUE,
                    "value",
                    null,
                    TypeRef.of(java.math.BigDecimal.class))));
    JavaClass base =
        new JavaClass(
            PKG,
            "Shape",
            true,
            null,
            null,
            null,
            "Shape",
            List.of(new TypeRef(PKG, "Circle", List.of(), false)),
            List.of(property(JavaProperty.Kind.ELEMENT, "id", "id", TypeRef.of(String.class))),
            List.of(),
            List.of(),
            null);
    JavaClass sub =
        new JavaClass(
            PKG,
            "Circle",
            false,
            new TypeRef(PKG, "Shape", List.of(), false),
            null,
            null,
            "Circle",
            List.of(),
            List.of(property(JavaProperty.Kind.ELEMENT, "r", "r", TypeRef.primitive("int"))),
            List.of(),
            List.of(),
            null);
    JavaClass objectClash =
        bean(
            "ObjectElement",
            "object",
            List.of(
                property(JavaProperty.Kind.ATTRIBUTE, "clazz", "class", TypeRef.of(String.class))));
    Map<String, String> constants = new LinkedHashMap<>();
    constants.put("HIGH", "high");
    constants.put("VALUE_1_0", "1.0");
    JavaEnum importanceEnum = new JavaEnum(PKG, "Importance", constants, null);
    JavaPackage pkg = new JavaPackage(PKG, "urn:example", true, false, Map.of("ex", "urn:example"));
    return new GeneratorModel(
        List.of(pkg), List.of(p, bean, value, base, sub, objectClash), List.of(importanceEnum));
  }

  private static CompilationUnit parse(Path out, String name) throws IOException {
    return new JavaParser()
        .parse(out.resolve(PKG.replace('.', '/')).resolve(name + ".java"))
        .getResult()
        .get();
  }

  private static String annotations(
      com.github.javaparser.ast.nodeTypes.NodeWithAnnotations<?> node) {
    return node.getAnnotations().stream().map(Object::toString).collect(Collectors.joining(" "));
  }

  @Test
  void classAnnotationsAndAccessors(@TempDir Path out) throws IOException {
    new JavaEmitter().emit(model(), out);
    ClassOrInterfaceDeclaration p = parse(out, "P").getClassByName("P").get();
    String classAnnotations = annotations(p);
    assertTrue(classAnnotations.contains("@XMLMapper"), classAnnotations);
    assertTrue(classAnnotations.contains("@XmlRootElement(name = \"p\")"), classAnnotations);
    assertTrue(classAnnotations.contains("@XmlType(name = \"p.class\""), classAnnotations);
    assertFalse(classAnnotations.contains("propOrder"), classAnnotations);
    assertTrue(p.getJavadocComment().isPresent());

    FieldDeclaration id = p.getFieldByName("id").get();
    assertTrue(id.isPrivate());
    assertEquals("@XmlAttribute(name = \"id\", required = true)", annotations(id));
    assertEquals(
        "@XmlAttribute(name = \"lang\", namespace = \"http://www.w3.org/XML/1998/namespace\")",
        annotations(p.getFieldByName("lang").get()));
    String content = annotations(p.getFieldByName("content").get());
    assertTrue(content.contains("@XmlMixed"), content);
    assertTrue(
        content.contains("@XmlElements({ @XmlElement(name = \"b\", type = B.class) })"), content);
    assertEquals(
        "List<Object>", p.getFieldByName("content").get().getVariable(0).getTypeAsString());
    assertTrue(p.getMethodsByName("getContent").size() == 1);
    assertTrue(p.getMethodsByName("setContent").size() == 1);
  }

  @Test
  void elementsValuesAndInheritance(@TempDir Path out) throws IOException {
    new JavaEmitter().emit(model(), out);
    ClassOrInterfaceDeclaration b = parse(out, "B").getClassByName("B").get();
    assertEquals("@XmlElement(name = \"item\")", annotations(b.getFieldByName("items").get()));
    assertEquals("@XmlAnyElement", annotations(b.getFieldByName("any").get()));
    assertTrue(b.getMethodsByName("isFlag").size() == 1);
    ClassOrInterfaceDeclaration money = parse(out, "Money").getClassByName("Money").get();
    assertEquals("@XmlValue", annotations(money.getFieldByName("value").get()));
    ClassOrInterfaceDeclaration shape = parse(out, "Shape").getClassByName("Shape").get();
    assertTrue(shape.isAbstract());
    assertTrue(annotations(shape).contains("@XmlSeeAlso({ Circle.class })"), annotations(shape));
    assertFalse(annotations(shape).contains("@XMLMapper"));
    ClassOrInterfaceDeclaration circle = parse(out, "Circle").getClassByName("Circle").get();
    assertEquals("Shape", circle.getExtendedTypes(0).getNameAsString());
  }

  @Test
  void enumAndPackageInfo(@TempDir Path out) throws IOException {
    new JavaEmitter().emit(model(), out);
    EnumDeclaration importance = parse(out, "Importance").getEnumByName("Importance").get();
    assertEquals("HIGH", importance.getEntry(0).getNameAsString());
    assertEquals("@XmlEnumValue(\"1.0\")", annotations(importance.getEntry(1)));
    String info = new String(Files.readAllBytes(out.resolve("com/example/package-info.java")));
    assertTrue(info.contains("namespace = \"urn:example\""), info);
    assertTrue(info.contains("elementFormDefault = XmlNsForm.QUALIFIED"), info);
    assertTrue(info.contains("@XmlNs(prefix = \"ex\", namespaceURI = \"urn:example\")"), info);
  }

  @Test
  void javaLangAndKeywordNamesCompile(@TempDir Path out) throws IOException {
    new JavaEmitter().emit(model(), out);
    List<String> sources;
    try (Stream<Path> files = Files.walk(out)) {
      sources =
          files
              .filter(f -> f.toString().endsWith(".java"))
              .map(Path::toString)
              .collect(Collectors.toList());
    }
    Path classes = Files.createDirectories(out.resolve("classes"));
    List<String> args =
        new ArrayList<>(
            Arrays.asList(
                "-proc:none",
                "-d",
                classes.toString(),
                "-classpath",
                System.getProperty("java.class.path")));
    args.addAll(sources);
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    assertEquals(0, compiler.run(null, null, null, args.toArray(new String[0])));
  }

  @Test
  void deterministic(@TempDir Path first, @TempDir Path second) throws IOException {
    new JavaEmitter().emit(model(), first);
    new JavaEmitter().emit(model(), second);
    for (String name : List.of("P", "B", "Importance", "package-info")) {
      Path file = Path.of(PKG.replace('.', File.separatorChar), name + ".java");
      assertEquals(
          Files.readString(first.resolve(file)), Files.readString(second.resolve(file)), name);
    }
    assertTrue(Collections.emptyList().isEmpty());
  }
}
