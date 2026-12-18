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

import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.PackageDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.EnumConstantDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.ArrayInitializerExpr;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.ClassExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.DoubleLiteralExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LongLiteralExpr;
import com.github.javaparser.ast.expr.MarkerAnnotationExpr;
import com.github.javaparser.ast.expr.MemberValuePair;
import com.github.javaparser.ast.expr.Name;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.ast.expr.NullLiteralExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.SingleMemberAnnotationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.PrimitiveType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.treblereel.gwt.xml.mapper.xsd.model.Alternative;
import org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaEnum;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaPackage;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;
import org.treblereel.gwt.xml.mapper.xsd.model.TypeRef;

/**
 * Writes the model as Java sources: one file per top-level class or enum, and a {@code
 * package-info.java} per package. The output does not depend on map iteration order.
 */
public class JavaEmitter {

  private static final String JAXB = "jakarta.xml.bind.annotation.";
  private static final String XML_MAPPER = "org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper";

  /** The enums of the model by qualified name, to write the default value of an enum attribute. */
  private final Map<String, JavaEnum> enums = new HashMap<>();

  /**
   * @param model what to write
   * @param outputDir the source root
   * @return the written files, sorted
   */
  public List<Path> emit(GeneratorModel model, Path outputDir) {
    List<Path> written = new ArrayList<>();
    enums.clear();
    for (JavaEnum type : model.enums()) {
      enums.put(type.packageName() + "." + type.name(), type);
    }
    for (JavaClass type : model.classes()) {
      collectEnums(type);
    }
    for (JavaPackage pkg : model.packages()) {
      if (pkg.namespace() != null || !pkg.prefixToNamespace().isEmpty()) {
        written.add(write(outputDir, pkg.name(), "package-info", packageInfo(pkg)));
      }
    }
    for (JavaClass type : model.classes()) {
      written.add(write(outputDir, type.packageName(), type.name(), classFile(type)));
    }
    for (JavaEnum type : model.enums()) {
      written.add(write(outputDir, type.packageName(), type.name(), enumFile(type)));
    }
    written.sort(null);
    return written;
  }

  private void collectEnums(JavaClass type) {
    for (JavaEnum nested : type.nestedEnums()) {
      enums.put(nested.packageName() + "." + nested.name(), nested);
    }
    for (JavaClass nested : type.nestedClasses()) {
      collectEnums(nested);
    }
  }

  private static Path write(Path outputDir, String packageName, String name, String source) {
    Path dir = outputDir.resolve(packageName.replace('.', '/'));
    Path file = dir.resolve(name + ".java");
    try {
      Files.createDirectories(dir);
      Files.write(file, source.getBytes(StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return file;
  }

  String packageInfo(JavaPackage pkg) {
    NodeList<MemberValuePair> pairs = new NodeList<>();
    if (pkg.namespace() != null) {
      pairs.add(new MemberValuePair("namespace", string(pkg.namespace())));
    }
    if (pkg.elementQualified()) {
      pairs.add(
          new MemberValuePair(
              "elementFormDefault", new FieldAccessExpr(new NameExpr("XmlNsForm"), "QUALIFIED")));
    }
    if (pkg.attributeQualified()) {
      pairs.add(
          new MemberValuePair(
              "attributeFormDefault", new FieldAccessExpr(new NameExpr("XmlNsForm"), "QUALIFIED")));
    }
    if (!pkg.prefixToNamespace().isEmpty()) {
      NodeList<Expression> xmlns = new NodeList<>();
      for (Map.Entry<String, String> ns : pkg.prefixToNamespace().entrySet()) {
        NodeList<MemberValuePair> nsPairs = new NodeList<>();
        nsPairs.add(new MemberValuePair("prefix", string(ns.getKey())));
        nsPairs.add(new MemberValuePair("namespaceURI", string(ns.getValue())));
        xmlns.add(new NormalAnnotationExpr(new Name("XmlNs"), nsPairs));
      }
      pairs.add(new MemberValuePair("xmlns", new ArrayInitializerExpr(xmlns)));
    }
    CompilationUnit cu = new CompilationUnit();
    cu.setPackageDeclaration(
        new PackageDeclaration(
            new NodeList<>(new NormalAnnotationExpr(new Name("XmlSchema"), pairs)),
            new Name(pkg.name())));
    cu.addImport(JAXB + "XmlNs");
    cu.addImport(JAXB + "XmlNsForm");
    cu.addImport(JAXB + "XmlSchema");
    return cu.toString();
  }

  String classFile(JavaClass type) {
    CompilationUnit cu = new CompilationUnit(type.packageName());
    Imports imports = new Imports(type.packageName());
    // nested classes shadow imported classes with the same simple name
    reserveNestedNames(type, imports);
    ClassOrInterfaceDeclaration decl = cu.addClass(type.simpleName());
    fillClass(decl, type, imports);
    imports.addTo(cu);
    return cu.toString();
  }

  private static void reserveNestedNames(JavaClass type, Imports imports) {
    imports.reserve(type.simpleName(), type.packageName() + "." + type.name());
    for (JavaClass nested : type.nestedClasses()) {
      reserveNestedNames(nested, imports);
    }
    for (JavaEnum nested : type.nestedEnums()) {
      imports.reserve(nested.simpleName(), nested.packageName() + "." + nested.name());
    }
  }

  String enumFile(JavaEnum type) {
    CompilationUnit cu = new CompilationUnit(type.packageName());
    Imports imports = new Imports(type.packageName());
    EnumDeclaration decl = cu.addEnum(type.simpleName());
    fillEnum(decl, type, imports);
    imports.addTo(cu);
    return cu.toString();
  }

  private void fillEnum(EnumDeclaration decl, JavaEnum type, Imports imports) {
    if (type.javadoc() != null) {
      decl.setJavadocComment(javadoc(type.javadoc()));
    }
    for (Map.Entry<String, String> constant : type.constantToValue().entrySet()) {
      EnumConstantDeclaration entry = new EnumConstantDeclaration(constant.getKey());
      entry.addAnnotation(
          new SingleMemberAnnotationExpr(
              new Name(imports.use(JAXB + "XmlEnumValue")), string(constant.getValue())));
      decl.addEntry(entry);
    }
  }

  private void fillClass(ClassOrInterfaceDeclaration decl, JavaClass type, Imports imports) {
    if (type.isAbstract()) {
      decl.addModifier(Modifier.Keyword.ABSTRACT);
    }
    if (type.javadoc() != null) {
      decl.setJavadocComment(javadoc(type.javadoc()));
    }
    if (type.rootName() != null) {
      decl.addAnnotation(new MarkerAnnotationExpr(imports.use(XML_MAPPER)));
      NodeList<MemberValuePair> root = new NodeList<>();
      root.add(new MemberValuePair("name", string(type.rootName())));
      if (type.rootNamespace() != null) {
        root.add(new MemberValuePair("namespace", string(type.rootNamespace())));
      }
      decl.addAnnotation(
          new NormalAnnotationExpr(new Name(imports.use(JAXB + "XmlRootElement")), root));
    }
    // no propOrder: the processor appends the properties a propOrder leaves out, which would put
    // inherited elements after the subclass's own; declaration order, superclass first, is the
    // content-model order
    NodeList<MemberValuePair> xmlType = new NodeList<>();
    xmlType.add(new MemberValuePair("name", string(type.xmlTypeName())));
    decl.addAnnotation(new NormalAnnotationExpr(new Name(imports.use(JAXB + "XmlType")), xmlType));
    if (!type.seeAlso().isEmpty()) {
      NodeList<Expression> classes = new NodeList<>();
      for (TypeRef sub : type.seeAlso()) {
        classes.add(classExpr(imports.name(sub)));
      }
      decl.addAnnotation(
          new SingleMemberAnnotationExpr(
              new Name(imports.use(JAXB + "XmlSeeAlso")), new ArrayInitializerExpr(classes)));
    }
    if (type.superClass() != null) {
      decl.addExtendedType(imports.name(type.superClass()));
    }
    for (JavaProperty property : type.properties()) {
      FieldDeclaration field =
          decl.addField(
              imports.render(property.type()), property.javaName(), Modifier.Keyword.PRIVATE);
      if (property.javadoc() != null) {
        field.setJavadocComment(javadoc(property.javadoc()));
      }
      for (AnnotationExpr annotation : annotations(property, imports)) {
        field.addAnnotation(annotation);
      }
    }
    for (JavaProperty property : type.properties()) {
      accessors(decl, property, imports);
      orDefault(decl, property, imports);
    }
    for (JavaClass nested : type.nestedClasses()) {
      ClassOrInterfaceDeclaration inner =
          new ClassOrInterfaceDeclaration(
              Modifier.createModifierList(Modifier.Keyword.PUBLIC, Modifier.Keyword.STATIC),
              false,
              nested.simpleName());
      fillClass(inner, nested, imports);
      decl.addMember(inner);
    }
    for (JavaEnum nested : type.nestedEnums()) {
      EnumDeclaration inner =
          new EnumDeclaration(
              Modifier.createModifierList(Modifier.Keyword.PUBLIC), nested.simpleName());
      fillEnum(inner, nested, imports);
      decl.addMember(inner);
    }
  }

  private List<AnnotationExpr> annotations(JavaProperty property, Imports imports) {
    List<AnnotationExpr> result = new ArrayList<>();
    switch (property.kind()) {
      case ATTRIBUTE:
        result.add(
            new NormalAnnotationExpr(
                new Name(imports.use(JAXB + "XmlAttribute")), nameAndNamespace(property)));
        break;
      case ELEMENT:
        NodeList<MemberValuePair> element = nameAndNamespace(property);
        if (property.nillable()) {
          element.add(new MemberValuePair("nillable", new BooleanLiteralExpr(true)));
        }
        result.add(new NormalAnnotationExpr(new Name(imports.use(JAXB + "XmlElement")), element));
        if (property.xmlList()) {
          result.add(new MarkerAnnotationExpr(imports.use(JAXB + "XmlList")));
        }
        break;
      case VALUE:
        result.add(new MarkerAnnotationExpr(imports.use(JAXB + "XmlValue")));
        if (property.xmlList()) {
          result.add(new MarkerAnnotationExpr(imports.use(JAXB + "XmlList")));
        }
        break;
      case CONTENT_LIST:
        if (property.mixed()) {
          result.add(new MarkerAnnotationExpr(imports.use(JAXB + "XmlMixed")));
        }
        if (property.anyElement()) {
          result.add(new MarkerAnnotationExpr(imports.use(JAXB + "XmlAnyElement")));
        }
        if (!property.alternatives().isEmpty()) {
          NodeList<Expression> elements = new NodeList<>();
          for (Alternative alternative : property.alternatives()) {
            NodeList<MemberValuePair> pairs = new NodeList<>();
            pairs.add(new MemberValuePair("name", string(alternative.localName())));
            if (alternative.namespace() != null) {
              pairs.add(new MemberValuePair("namespace", string(alternative.namespace())));
            }
            pairs.add(new MemberValuePair("type", classExpr(imports.name(alternative.type()))));
            elements.add(
                new NormalAnnotationExpr(new Name(imports.use(JAXB + "XmlElement")), pairs));
          }
          result.add(
              new SingleMemberAnnotationExpr(
                  new Name(imports.use(JAXB + "XmlElements")), new ArrayInitializerExpr(elements)));
        }
        break;
      case ANY_ELEMENT:
        result.add(new MarkerAnnotationExpr(imports.use(JAXB + "XmlAnyElement")));
        break;
      case ANY_ATTRIBUTE:
        result.add(new MarkerAnnotationExpr(imports.use(JAXB + "XmlAnyAttribute")));
        break;
      default:
        throw new IllegalStateException(property.kind().toString());
    }
    return result;
  }

  private static NodeList<MemberValuePair> nameAndNamespace(JavaProperty property) {
    NodeList<MemberValuePair> pairs = new NodeList<>();
    pairs.add(new MemberValuePair("name", string(property.xmlName())));
    if (property.namespace() != null) {
      pairs.add(new MemberValuePair("namespace", string(property.namespace())));
    }
    if (property.required()) {
      pairs.add(new MemberValuePair("required", new BooleanLiteralExpr(true)));
    }
    return pairs;
  }

  private static void accessors(
      ClassOrInterfaceDeclaration decl, JavaProperty property, Imports imports) {
    String type = imports.render(property.type());
    String name = property.javaName();
    String capitalized = Character.toUpperCase(name.charAt(0)) + name.substring(1);
    boolean isBoolean =
        property.type().primitive() && property.type().simpleName().equals("boolean");
    MethodDeclaration getter =
        decl.addMethod((isBoolean ? "is" : "get") + capitalized, Modifier.Keyword.PUBLIC);
    getter.setType(type);
    getter.setBody(new BlockStmt().addStatement(new ReturnStmt(new NameExpr(name))));
    MethodDeclaration setter = decl.addMethod("set" + capitalized, Modifier.Keyword.PUBLIC);
    setter.addParameter(type, name);
    setter.setBody(
        new BlockStmt()
            .addStatement(
                new ExpressionStmt(
                    new AssignExpr(
                        new FieldAccessExpr(new ThisExpr(), name),
                        new NameExpr(name),
                        AssignExpr.Operator.ASSIGN))));
  }

  /**
   * A {@code get...OrDefault()} method for an attribute with a default or fixed value: the field
   * keeps what the document has, so that a document is written as read, and the method gives the
   * value the schema supplies when the document has none.
   */
  private void orDefault(ClassOrInterfaceDeclaration decl, JavaProperty property, Imports imports) {
    if (property.kind() != JavaProperty.Kind.ATTRIBUTE) {
      return;
    }
    Expression value = defaultExpression(property, imports);
    if (value == null) {
      return;
    }
    String name = property.javaName();
    String capitalized = Character.toUpperCase(name.charAt(0)) + name.substring(1);
    MethodDeclaration method =
        decl.addMethod("get" + capitalized + "OrDefault", Modifier.Keyword.PUBLIC);
    method.setType(imports.render(property.type()));
    method.setJavadocComment(
        javadoc(
            "The value of the attribute "
                + property.xmlName()
                + ", or \""
                + property.defaultValue()
                + "\" that the schema gives it when the document has none."));
    method.setBody(
        new BlockStmt()
            .addStatement(
                new ReturnStmt(
                    new ConditionalExpr(
                        new BinaryExpr(
                            new NameExpr(name),
                            new NullLiteralExpr(),
                            BinaryExpr.Operator.NOT_EQUALS),
                        new NameExpr(name),
                        value))));
  }

  /**
   * The default value of a property as a Java expression of its type, or null: for a primitive (a
   * required attribute is always present), a list, a type without a literal, or a value that does
   * not parse.
   */
  private Expression defaultExpression(JavaProperty property, Imports imports) {
    String value = property.defaultValue();
    TypeRef type = property.type();
    if (value == null || type.primitive() || !type.typeArguments().isEmpty()) {
      return null;
    }
    JavaEnum javaEnum = enums.get(type.qualifiedName());
    if (javaEnum != null) {
      for (Map.Entry<String, String> constant : javaEnum.constantToValue().entrySet()) {
        if (constant.getValue().equals(value)) {
          return new FieldAccessExpr(new NameExpr(imports.name(type)), constant.getKey());
        }
      }
      return null;
    }
    try {
      switch (type.qualifiedName()) {
        case "java.lang.String":
          return string(value);
        case "java.lang.Boolean":
          return new BooleanLiteralExpr(value.equals("true") || value.equals("1"));
        case "java.lang.Integer":
          return new IntegerLiteralExpr(String.valueOf(Integer.parseInt(value)));
        case "java.lang.Short":
          return new CastExpr(
              PrimitiveType.shortType(),
              new IntegerLiteralExpr(String.valueOf(Short.parseShort(value))));
        case "java.lang.Byte":
          return new CastExpr(
              PrimitiveType.byteType(),
              new IntegerLiteralExpr(String.valueOf(Byte.parseByte(value))));
        case "java.lang.Long":
          return new LongLiteralExpr(Long.parseLong(value) + "L");
        case "java.lang.Float":
          float f = Float.parseFloat(value);
          return Float.isInfinite(f) || Float.isNaN(f) ? null : new DoubleLiteralExpr(f + "f");
        case "java.lang.Double":
          double d = Double.parseDouble(value);
          return Double.isInfinite(d) || Double.isNaN(d)
              ? null
              : new DoubleLiteralExpr(Double.toString(d));
        case "java.math.BigInteger":
          return new ObjectCreationExpr(
              null,
              new ClassOrInterfaceType().setName(imports.name(type)),
              new NodeList<>(
                  string(
                      new BigInteger(value.startsWith("+") ? value.substring(1) : value)
                          .toString())));
        case "java.math.BigDecimal":
          return new ObjectCreationExpr(
              null,
              new ClassOrInterfaceType().setName(imports.name(type)),
              new NodeList<>(string(new BigDecimal(value).toString())));
        default:
          return null;
      }
    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static ClassExpr classExpr(String name) {
    return new ClassExpr(new ClassOrInterfaceType().setName(name));
  }

  private static StringLiteralExpr string(String value) {
    StringBuilder escaped = new StringBuilder();
    for (char c : value.toCharArray()) {
      switch (c) {
        case '\\':
          escaped.append("\\\\");
          break;
        case '"':
          escaped.append("\\\"");
          break;
        case '\n':
          escaped.append("\\n");
          break;
        case '\r':
          escaped.append("\\r");
          break;
        case '\t':
          escaped.append("\\t");
          break;
        default:
          escaped.append(c);
      }
    }
    return new StringLiteralExpr(escaped.toString());
  }

  private static String javadoc(String text) {
    // a backslash could start a unicode escape, which javac reads even in comments
    String cleaned =
        text.trim().replace("\\", "&#92;").replace("*/", "*&#47;").replace("@", "{@literal @}");
    return " " + cleaned.replaceAll("\\s*\\n\\s*", "\n ") + " ";
  }

  /** The imports of one file: simple names where they are free, qualified names otherwise. */
  private static final class Imports {

    private final String packageName;
    private final Map<String, String> bySimpleName = new HashMap<>();

    /** Simple names declared in the file, which only their own class may use. */
    private final Map<String, String> declared = new HashMap<>();

    private final TreeSet<String> imports = new TreeSet<>();

    Imports(String packageName) {
      this.packageName = packageName;
    }

    void reserve(String simpleName, String qualifiedName) {
      declared.putIfAbsent(simpleName, qualifiedName);
    }

    /**
     * @return the name to write for a class given by its qualified name
     */
    String use(String qualifiedName) {
      int dot = qualifiedName.lastIndexOf('.');
      String pkg = dot < 0 ? "" : qualifiedName.substring(0, dot);
      String simple = qualifiedName.substring(dot + 1);
      String shadow = declared.get(simple);
      if (shadow != null && !shadow.equals(qualifiedName)) {
        return qualifiedName;
      }
      if (pkg.equals("java.lang") && !simple.contains(".")) {
        return simple;
      }
      String taken = bySimpleName.get(simple);
      if (taken != null && !taken.equals(qualifiedName)) {
        return qualifiedName;
      }
      bySimpleName.put(simple, qualifiedName);
      if (!pkg.equals(packageName)) {
        imports.add(qualifiedName);
      }
      return simple;
    }

    /**
     * @return the name to write for a raw type
     */
    String name(TypeRef type) {
      if (type.primitive()) {
        return type.simpleName();
      }
      String simple = type.simpleName();
      int dot = simple.indexOf('.');
      if (dot < 0) {
        return use(type.qualifiedName());
      }
      // a nested class: import its outer class
      String outer = use(type.importName());
      return outer + simple.substring(dot);
    }

    /**
     * @return the type with its type arguments
     */
    String render(TypeRef type) {
      String name = name(type);
      if (type.typeArguments().isEmpty()) {
        return name;
      }
      return name
          + type.typeArguments().stream()
              .map(this::render)
              .collect(Collectors.joining(", ", "<", ">"));
    }

    void addTo(CompilationUnit cu) {
      for (String name : imports) {
        cu.addImport(name);
      }
    }
  }

  /**
   * @return the declared type of the top-level declaration, for tests
   */
  static TypeDeclaration<?> first(CompilationUnit cu) {
    return cu.getType(0);
  }
}
