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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilderFactory;
import org.apache.xerces.xs.StringList;
import org.apache.xerces.xs.XSAnnotation;
import org.apache.xerces.xs.XSAttributeDeclaration;
import org.apache.xerces.xs.XSAttributeUse;
import org.apache.xerces.xs.XSComplexTypeDefinition;
import org.apache.xerces.xs.XSConstants;
import org.apache.xerces.xs.XSElementDeclaration;
import org.apache.xerces.xs.XSModel;
import org.apache.xerces.xs.XSNamedMap;
import org.apache.xerces.xs.XSNamespaceItem;
import org.apache.xerces.xs.XSNamespaceItemList;
import org.apache.xerces.xs.XSObject;
import org.apache.xerces.xs.XSObjectList;
import org.apache.xerces.xs.XSSimpleTypeDefinition;
import org.apache.xerces.xs.XSTypeDefinition;
import org.treblereel.gwt.xml.mapper.xsd.model.GeneratorModel;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaEnum;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaPackage;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;
import org.treblereel.gwt.xml.mapper.xsd.model.TypeRef;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

/**
 * Turns loaded schemas into the model of the classes to generate. Decisions about the shape of a
 * class (its name, whether its root element is on the type or on a subclass, whether a type is
 * folded into the one deriving from it) are made once, over all the schemas.
 */
public class SchemaCollector {

  static final String XSD_NS = "http://www.w3.org/2001/XMLSchema";

  private final GeneratorOptions options;

  /** Global elements by key, over all schemas, first declaration wins. */
  private final Map<String, XSElementDeclaration> elements = new TreeMap<>();

  /** Named complex types by key. */
  private final Map<String, XSComplexTypeDefinition> types = new TreeMap<>();

  /** For each named complex type, the types that derive from it (by identity). */
  private final Map<String, Set<String>> derivedFrom = new HashMap<>();

  /** For each named complex type, the element declarations that use it as their type. */
  private final Map<String, Set<String>> usedAsElementType = new HashMap<>();

  /** The global elements and named types of each schema, by key. */
  private final List<Map<String, XSElementDeclaration>> modelElements = new ArrayList<>();

  private final List<Map<String, XSComplexTypeDefinition>> modelTypes = new ArrayList<>();

  /** The classes that extend each class through XSD type derivation, for @XmlSeeAlso. */
  private final Map<String, Set<String>> derivedClasses = new TreeMap<>();

  /** The members of each substitution group head, by the head's key. */
  private final Map<String, Set<String>> substitutes = new HashMap<>();

  /** For each named complex type, the non-abstract global elements of that type. */
  private final Map<String, Set<String>> elementsOfType = new HashMap<>();

  /** The class of each global element that has one of its own, and of each named type. */
  private final Map<String, TypeRef> classOfElement = new HashMap<>();

  private final Map<String, TypeRef> classOfType = new HashMap<>();

  /** The root element of each type class whose only element puts its root on the type. */
  private final Map<String, XSElementDeclaration> rootOfType = new HashMap<>();

  /** Names taken in each package. */
  private final Map<String, Set<String>> takenNames = new HashMap<>();

  private final Map<String, JavaEnum> topLevelEnums = new TreeMap<>();
  private final Map<String, TypeRef> enumOfType = new HashMap<>();
  private final Map<String, Map<String, String>> prefixesOfNamespace = new HashMap<>();

  /**
   * The class of each anonymous complex type whose content is being built: a type that contains
   * itself, through a group or a nested element, refers to that class instead of nesting forever.
   */
  private final Map<XSComplexTypeDefinition, TypeRef> anonymousInProgress = new IdentityHashMap<>();

  public SchemaCollector(GeneratorOptions options) {
    this.options = options;
  }

  public GeneratorModel collect(List<XSModel> models) {
    List<String> sources = new ArrayList<>();
    for (int i = 0; i < models.size(); i++) {
      sources.add("schema " + (i + 1));
    }
    return collect(models, sources);
  }

  /**
   * @param models the loaded entry schemas
   * @param sources their names, for messages
   */
  public GeneratorModel collect(List<XSModel> models, List<String> sources) {
    for (XSModel model : models) {
      index(model);
    }
    assignNames();
    List<List<JavaClass>> perSchema = new ArrayList<>();
    for (int i = 0; i < models.size(); i++) {
      List<JavaClass> classes = new ArrayList<>();
      for (Map.Entry<String, XSComplexTypeDefinition> entry : modelTypes.get(i).entrySet()) {
        if (classOfType.containsKey(entry.getKey())) {
          classes.add(typeClass(entry.getKey(), entry.getValue()));
        }
      }
      for (Map.Entry<String, XSElementDeclaration> entry : modelElements.get(i).entrySet()) {
        JavaClass type = elementClass(entry.getKey(), entry.getValue());
        if (type != null) {
          classes.add(type);
        }
      }
      perSchema.add(classes);
    }
    List<JavaClass> classes = new ModelMerger().merge(perSchema, sources);
    classes.replaceAll(this::withSeeAlso);
    classes.sort(
        Comparator.comparing((JavaClass c) -> c.packageName()).thenComparing(JavaClass::name));
    return new GeneratorModel(packages(classes), classes, new ArrayList<>(topLevelEnums.values()));
  }

  // ---------------------------------------------------------------- index and names

  private void index(XSModel model) {
    Map<String, XSElementDeclaration> ownElements = new TreeMap<>();
    Map<String, XSComplexTypeDefinition> ownTypes = new TreeMap<>();
    modelElements.add(ownElements);
    modelTypes.add(ownTypes);
    XSNamedMap globalElements = model.getComponents(XSConstants.ELEMENT_DECLARATION);
    for (int i = 0; i < globalElements.getLength(); i++) {
      XSElementDeclaration element = (XSElementDeclaration) globalElements.item(i);
      if (element.getSubstitutionGroupAffiliation() != null) {
        substitutes
            .computeIfAbsent(
                key(element.getSubstitutionGroupAffiliation()), k -> new java.util.TreeSet<>())
            .add(key(element));
      }
      if (generated(element.getNamespace())) {
        elements.putIfAbsent(key(element), element);
        ownElements.put(key(element), element);
        XSTypeDefinition type = element.getTypeDefinition();
        if (!element.getAbstract() && hasTypeClass(type)) {
          elementsOfType
              .computeIfAbsent(key(type), k -> new java.util.TreeSet<>())
              .add(key(element));
        }
      }
    }
    XSNamedMap globalTypes = model.getComponents(XSConstants.TYPE_DEFINITION);
    for (int i = 0; i < globalTypes.getLength(); i++) {
      XSTypeDefinition type = (XSTypeDefinition) globalTypes.item(i);
      if (type instanceof XSComplexTypeDefinition && generated(type.getNamespace())) {
        types.putIfAbsent(key(type), (XSComplexTypeDefinition) type);
        ownTypes.put(key(type), (XSComplexTypeDefinition) type);
      }
    }
    Set<Object> visited = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    for (int i = 0; i < globalTypes.getLength(); i++) {
      XSTypeDefinition type = (XSTypeDefinition) globalTypes.item(i);
      countUses(type, key(type), visited);
    }
    for (int i = 0; i < globalElements.getLength(); i++) {
      XSElementDeclaration element = (XSElementDeclaration) globalElements.item(i);
      countElement(element, "E" + key(element), visited);
    }
    XSNamespaceItemList namespaces = model.getNamespaceItems();
    for (int i = 0; i < namespaces.getLength(); i++) {
      XSNamespaceItem item = namespaces.item(i);
      StringList locations = item.getDocumentLocations();
      for (int j = 0; j < locations.getLength(); j++) {
        readPrefixes(item.getSchemaNamespace(), locations.item(j));
      }
    }
  }

  /**
   * @param id a name for the element that is the same in every schema
   */
  private void countElement(XSElementDeclaration element, String id, Set<Object> visited) {
    XSTypeDefinition type = element.getTypeDefinition();
    if (type.getName() != null && type instanceof XSComplexTypeDefinition) {
      usedAsElementType.computeIfAbsent(key(type), k -> new HashSet<>()).add(id);
      return;
    }
    countUses(type, id, visited);
  }

  /**
   * Counts derivations and element uses in a type and the local types inside it.
   *
   * @param id a name for the type that is the same in every schema
   */
  private void countUses(XSTypeDefinition type, String id, Set<Object> visited) {
    if (!(type instanceof XSComplexTypeDefinition) || !visited.add(type)) {
      return;
    }
    XSComplexTypeDefinition complex = (XSComplexTypeDefinition) type;
    XSTypeDefinition base = complex.getBaseType();
    if (base != null
        && base.getName() != null
        && base instanceof XSComplexTypeDefinition
        && base != type) {
      derivedFrom.computeIfAbsent(key(base), k -> new HashSet<>()).add(id);
    }
    countParticle(complex.getParticle(), id, visited);
  }

  private void countParticle(
      org.apache.xerces.xs.XSParticle particle, String id, Set<Object> visited) {
    if (particle == null) {
      return;
    }
    org.apache.xerces.xs.XSTerm term = particle.getTerm();
    if (term instanceof org.apache.xerces.xs.XSModelGroup) {
      XSObjectList particles = ((org.apache.xerces.xs.XSModelGroup) term).getParticles();
      for (int i = 0; i < particles.getLength(); i++) {
        countParticle((org.apache.xerces.xs.XSParticle) particles.item(i), id, visited);
      }
    } else if (term instanceof XSElementDeclaration
        && ((XSElementDeclaration) term).getScope() != XSConstants.SCOPE_GLOBAL) {
      if (visited.add(term)) {
        countElement((XSElementDeclaration) term, id + "/" + key(term), visited);
      }
    }
  }

  /**
   * A named type that only one other type derives from, and that no element uses: with {@code
   * --inline-single-use-types} it is folded into the type deriving from it.
   */
  boolean inlined(XSTypeDefinition type) {
    String key = key(type);
    return options.inlineSingleUseTypes()
        && type instanceof XSComplexTypeDefinition
        && !((XSComplexTypeDefinition) type).getAbstract()
        && derivedFrom.getOrDefault(key, Set.of()).size() == 1
        && usedAsElementType.getOrDefault(key, Set.of()).isEmpty();
  }

  /**
   * @return the elements that can stand for a head, transitively, by key order; the head itself
   *     first unless it is abstract; empty if nothing substitutes it
   */
  List<XSElementDeclaration> substitutionGroup(XSElementDeclaration head) {
    List<XSElementDeclaration> result = new ArrayList<>();
    if (!substitutes.containsKey(key(head))) {
      return result;
    }
    if (!head.getAbstract()) {
      result.add(head);
    }
    java.util.Deque<String> pending = new java.util.ArrayDeque<>(substitutes.get(key(head)));
    Set<String> seen = new HashSet<>();
    while (!pending.isEmpty()) {
      String member = pending.poll();
      if (!seen.add(member)) {
        continue;
      }
      XSElementDeclaration declaration = elements.get(member);
      if (declaration != null && !declaration.getAbstract()) {
        result.add(declaration);
      }
      pending.addAll(substitutes.getOrDefault(member, Set.of()));
    }
    return result;
  }

  boolean generated(String namespace) {
    return !XSD_NS.equals(namespace)
        && !"http://www.w3.org/XML/1998/namespace".equals(namespace)
        && (namespace == null || !options.opaqueNamespaces().contains(namespace));
  }

  static String key(XSObject object) {
    return (object.getNamespace() == null ? "" : "{" + object.getNamespace() + "}")
        + object.getName();
  }

  /** Names for the classes of named types and global elements, decided over all schemas. */
  private void assignNames() {
    // the element names first, so that a type that collides gets the suffix
    Map<String, String> elementNames = new HashMap<>();
    for (Map.Entry<String, XSElementDeclaration> entry : elements.entrySet()) {
      XSElementDeclaration element = entry.getValue();
      XSTypeDefinition type = element.getTypeDefinition();
      if (hasTypeClass(type)) {
        Set<String> users = elementsOfType.getOrDefault(key(type), Set.of());
        if (users.size() == 1 && users.contains(entry.getKey())) {
          rootOfType.put(key(type), element);
          continue;
        }
        if (element.getAbstract()) {
          continue;
        }
      }
      String pkg = packageOf(element.getNamespace());
      String name = unique(pkg, NamingUtils.className(element.getName()), "Element");
      elementNames.put(entry.getKey(), name);
      classOfElement.put(entry.getKey(), new TypeRef(pkg, name, List.of(), false));
    }
    for (Map.Entry<String, XSComplexTypeDefinition> entry : types.entrySet()) {
      if (inlined(entry.getValue())) {
        continue;
      }
      String pkg = packageOf(entry.getValue().getNamespace());
      String name = unique(pkg, NamingUtils.className(entry.getValue().getName()), "Type");
      classOfType.put(entry.getKey(), new TypeRef(pkg, name, List.of(), false));
    }
  }

  private String unique(String pkg, String candidate, String suffix) {
    Set<String> taken = takenNames.computeIfAbsent(pkg, p -> new HashSet<>());
    String name = candidate;
    if (NamingUtils.JAVA_LANG.contains(name) || taken.contains(name)) {
      name = candidate + suffix;
    }
    int n = 2;
    while (taken.contains(name)) {
      name = candidate + suffix + n++;
    }
    taken.add(name);
    return name;
  }

  String packageOf(String namespace) {
    if (namespace == null || namespace.isEmpty()) {
      return options.defaultPackage() != null ? options.defaultPackage() : "generated";
    }
    String mapped = options.packages().get(namespace);
    return mapped != null ? mapped : NamingUtils.packageFromNamespace(namespace);
  }

  // ---------------------------------------------------------------- classes

  private JavaClass typeClass(String key, XSComplexTypeDefinition type) {
    TypeRef ref = classOfType.get(key);
    XSElementDeclaration root = rootOfType.get(key);
    ClassBuilder builder = new ClassBuilder(ref.packageName(), ref.simpleName());
    TypeRef superClass = builder.content(type);
    return builder.build(
        type.getAbstract(),
        superClass,
        root == null ? null : rootNamespace(root, ref.packageName()),
        root == null ? null : root.getName(),
        type.getName(),
        documentation(type.getAnnotations()));
  }

  /** The class of a global element that has one of its own, or null. */
  private JavaClass elementClass(String key, XSElementDeclaration element) {
    TypeRef ref = classOfElement.get(key);
    if (ref == null) {
      return null;
    }
    XSTypeDefinition type = element.getTypeDefinition();
    ClassBuilder builder = new ClassBuilder(ref.packageName(), ref.simpleName());
    TypeRef superClass = null;
    if (hasTypeClass(type)) {
      // a named type shared by several elements: a subclass per element carries the root
      superClass = classOfType.get(key(type));
    } else if (type instanceof XSComplexTypeDefinition) {
      superClass = builder.content((XSComplexTypeDefinition) type);
    } else {
      builder.value((XSSimpleTypeDefinition) type, element.getName());
      if (options.keepUnknown()) {
        builder.unknownAttributes();
      }
    }
    String doc = documentation(element.getAnnotations());
    return builder.build(
        false,
        superClass,
        element.getAbstract() ? null : rootNamespace(element, ref.packageName()),
        element.getAbstract() ? null : element.getName(),
        type.getName() != null ? element.getName() : element.getName(),
        doc);
  }

  /** Lists, on every class that XSD types derive from, the classes that extend it. */
  private JavaClass withSeeAlso(JavaClass type) {
    List<JavaClass> nested = new ArrayList<>();
    for (JavaClass inner : type.nestedClasses()) {
      nested.add(withSeeAlso(inner));
    }
    List<TypeRef> seeAlso = new ArrayList<>();
    for (String derived :
        derivedClasses.getOrDefault(type.packageName() + "." + type.name(), Set.of())) {
      int dot = derived.lastIndexOf('.');
      seeAlso.add(
          new TypeRef(derived.substring(0, dot), derived.substring(dot + 1), List.of(), false));
    }
    return new JavaClass(
        type.packageName(),
        type.name(),
        type.isAbstract(),
        type.superClass(),
        type.rootNamespace(),
        type.rootName(),
        type.xmlTypeName(),
        seeAlso,
        type.properties(),
        nested,
        type.nestedEnums(),
        type.javadoc());
  }

  private String rootNamespace(XSElementDeclaration element, String pkg) {
    String namespace = element.getNamespace();
    return Objects.equals(namespace, namespaceOfPackage(pkg)) ? null : namespace;
  }

  private String namespaceOfPackage(String pkg) {
    for (XSElementDeclaration element : elements.values()) {
      if (packageOf(element.getNamespace()).equals(pkg)) {
        return element.getNamespace();
      }
    }
    for (XSComplexTypeDefinition type : types.values()) {
      if (packageOf(type.getNamespace()).equals(pkg)) {
        return type.getNamespace();
      }
    }
    return null;
  }

  /**
   * @return the class of an anonymous type whose content is being built, or null
   */
  TypeRef anonymousInProgress(XSComplexTypeDefinition type) {
    return anonymousInProgress.get(type);
  }

  void startAnonymous(XSComplexTypeDefinition type, TypeRef ref) {
    anonymousInProgress.put(type, ref);
  }

  void endAnonymous(XSComplexTypeDefinition type) {
    anonymousInProgress.remove(type);
  }

  TypeRef classOfType(XSTypeDefinition type) {
    return classOfType.get(key(type));
  }

  /** The class of the content of an element: for a field or an alternative. */
  TypeRef classOfGlobalElement(XSElementDeclaration element) {
    TypeRef own = classOfElement.get(key(element));
    if (own != null) {
      return own;
    }
    XSTypeDefinition type = element.getTypeDefinition();
    if (hasTypeClass(type)) {
      return classOfType.get(key(type));
    }
    return null;
  }

  /**
   * A named complex type that gets a class of its own: not xs:anyType and the other built-in types,
   * not a type of an opaque vocabulary. An element of any other type gets a class of its own.
   */
  private boolean hasTypeClass(XSTypeDefinition type) {
    return type.getName() != null
        && type instanceof XSComplexTypeDefinition
        && generated(type.getNamespace());
  }

  /**
   * @return true if the class of a type extends the class of its base, rather than copying it
   */
  boolean extendsBase(XSComplexTypeDefinition type) {
    XSTypeDefinition base = type.getBaseType();
    if (base == type
        || base == null
        || !hasTypeClass(base)
        || !classOfType.containsKey(key(base))) {
      return false;
    }
    XSComplexTypeDefinition baseType = (XSComplexTypeDefinition) base;
    boolean collapses =
        ContentModelBuilder.collapses(
            type.getParticle(), type.getContentType() == XSComplexTypeDefinition.CONTENTTYPE_MIXED);
    return !(collapses && baseType.getParticle() != null) && ownParticles(type, baseType) != null;
  }

  /** Element-only or empty content: a mixed list keeps unknown elements itself. */
  private static boolean holdsElements(XSComplexTypeDefinition type) {
    return type.getContentType() == XSComplexTypeDefinition.CONTENTTYPE_ELEMENT
        || type.getContentType() == XSComplexTypeDefinition.CONTENTTYPE_EMPTY;
  }

  /**
   * With {@code --keep-unknown}: whether the class of a type has, or inherits, a place for unknown
   * elements. A class hierarchy gets exactly one: a type without content that other types derive
   * from leaves it to them, since one of them may be mixed and keep unknown elements in its list.
   */
  private boolean keepsUnknownElements(XSComplexTypeDefinition type) {
    if (type.getContentType() == XSComplexTypeDefinition.CONTENTTYPE_MIXED) {
      return true;
    }
    if (type.getContentType() == XSComplexTypeDefinition.CONTENTTYPE_SIMPLE) {
      return false;
    }
    if (extendsBase(type)) {
      return true;
    }
    return type.getParticle() != null
        || type.getName() == null
        || derivedFrom.getOrDefault(key(type), Set.of()).isEmpty();
  }

  /**
   * @return true if the class of a type is a subclass of the class of an ancestor type
   */
  boolean isSubclass(XSTypeDefinition type, XSTypeDefinition ancestor) {
    XSTypeDefinition current = type;
    while (current != ancestor) {
      if (!(current instanceof XSComplexTypeDefinition)
          || !extendsBase((XSComplexTypeDefinition) current)) {
        return false;
      }
      current = current.getBaseType();
    }
    return true;
  }

  /**
   * The particles an extension adds to its base: the rest of the sequence that starts with the
   * base's particle; none for a restriction; null when they cannot be told apart.
   */
  static List<org.apache.xerces.xs.XSParticle> ownParticles(
      XSComplexTypeDefinition type, XSComplexTypeDefinition base) {
    if (type.getDerivationMethod() == XSConstants.DERIVATION_RESTRICTION) {
      return List.of();
    }
    org.apache.xerces.xs.XSParticle particle = type.getParticle();
    org.apache.xerces.xs.XSParticle baseParticle = base.getParticle();
    if (particle == null) {
      return List.of();
    }
    if (baseParticle == null) {
      return List.of(particle);
    }
    if (particle == baseParticle || particle.getTerm() == baseParticle.getTerm()) {
      return List.of();
    }
    if (particle.getTerm() instanceof org.apache.xerces.xs.XSModelGroup) {
      XSObjectList particles =
          ((org.apache.xerces.xs.XSModelGroup) particle.getTerm()).getParticles();
      if (particles.getLength() >= 1
          && ((org.apache.xerces.xs.XSParticle) particles.item(0)).getTerm()
              == baseParticle.getTerm()) {
        List<org.apache.xerces.xs.XSParticle> result = new ArrayList<>();
        for (int i = 1; i < particles.getLength(); i++) {
          result.add((org.apache.xerces.xs.XSParticle) particles.item(i));
        }
        return result;
      }
    }
    return null;
  }

  /** The Java names of the properties a class inherits from the class of a type, and above. */
  private Set<String> inheritedNames(XSComplexTypeDefinition type) {
    Set<String> result = new HashSet<>();
    XSObjectList uses = type.getAttributeUses();
    for (int i = 0; i < uses.getLength(); i++) {
      result.add(
          NamingUtils.fieldName(((XSAttributeUse) uses.item(i)).getAttrDeclaration().getName()));
    }
    result.add("otherAttributes");
    result.add("content");
    result.add("any");
    result.add("value");
    collectElementNames(type.getParticle(), result);
    return result;
  }

  private static void collectElementNames(
      org.apache.xerces.xs.XSParticle particle, Set<String> names) {
    if (particle == null) {
      return;
    }
    org.apache.xerces.xs.XSTerm term = particle.getTerm();
    if (term instanceof org.apache.xerces.xs.XSModelGroup) {
      XSObjectList particles = ((org.apache.xerces.xs.XSModelGroup) term).getParticles();
      for (int i = 0; i < particles.getLength(); i++) {
        collectElementNames((org.apache.xerces.xs.XSParticle) particles.item(i), names);
      }
    } else if (term instanceof XSElementDeclaration) {
      names.add(NamingUtils.fieldName(term.getName()));
    }
  }

  /** Builds one class and its nested classes and enums. */
  final class ClassBuilder {

    final String pkg;
    final String name;
    final List<JavaProperty> attributes = new ArrayList<>();
    final List<JavaProperty> content = new ArrayList<>();
    final List<JavaClass> nestedClasses = new ArrayList<>();
    final Map<String, JavaEnum> nestedEnums = new LinkedHashMap<>();
    final Set<String> javaNames = new HashSet<>();
    final Set<String> nestedNames = new HashSet<>();

    ClassBuilder(String pkg, String name) {
      this.pkg = pkg;
      this.name = name;
    }

    TypeRef ref() {
      return new TypeRef(pkg, name, List.of(), false);
    }

    /**
     * Fills the class from a complex type.
     *
     * @return the class it extends, when the type derives from a named type with a class of its own
     */
    TypeRef content(XSComplexTypeDefinition type) {
      XSTypeDefinition base = type.getBaseType();
      if (!extendsBase(type)) {
        // no base class, or the content goes into one list of its own: copy the base
        fullContent(type);
        return null;
      }
      TypeRef superClass = classOfType.get(key(base));
      List<org.apache.xerces.xs.XSParticle> own =
          ownParticles(type, (XSComplexTypeDefinition) base);
      // a property must not take the name of an inherited one
      javaNames.addAll(inheritedNames((XSComplexTypeDefinition) base));
      derivedClasses
          .computeIfAbsent(superClass.qualifiedName(), k -> new java.util.TreeSet<>())
          .add(pkg + "." + name);
      XSComplexTypeDefinition baseType = (XSComplexTypeDefinition) base;
      Set<String> inherited = new HashSet<>();
      XSObjectList baseUses = baseType.getAttributeUses();
      for (int i = 0; i < baseUses.getLength(); i++) {
        inherited.add(key(((XSAttributeUse) baseUses.item(i)).getAttrDeclaration()));
      }
      attributes(type.getAttributeUses(), inherited);
      // with --keep-unknown the base class has the property already
      if (!options.keepUnknown()
          && type.getAttributeWildcard() != null
          && baseType.getAttributeWildcard() == null) {
        anyAttribute();
      }
      if (!own.isEmpty()) {
        new ContentModelBuilder(SchemaCollector.this, this)
            .build(own, type.getContentType() == XSComplexTypeDefinition.CONTENTTYPE_MIXED);
      }
      if (options.keepUnknown()
          && holdsElements(type)
          && !keepsUnknownElements((XSComplexTypeDefinition) base)) {
        unknownElements();
      }
      return superClass;
    }

    private void anyAttribute() {
      attributes.add(
          property(
              JavaProperty.Kind.ANY_ATTRIBUTE,
              "otherAttributes",
              null,
              null,
              new TypeRef(
                  "java.util",
                  "Map",
                  List.of(
                      new TypeRef("javax.xml.namespace", "QName", List.of(), false),
                      TypeRef.of(String.class)),
                  false),
              false,
              false,
              null));
    }

    private void fullContent(XSComplexTypeDefinition type) {
      attributes(type.getAttributeUses());
      if (type.getAttributeWildcard() != null) {
        attributes.add(
            property(
                JavaProperty.Kind.ANY_ATTRIBUTE,
                "otherAttributes",
                null,
                null,
                new TypeRef(
                    "java.util",
                    "Map",
                    List.of(
                        new TypeRef("javax.xml.namespace", "QName", List.of(), false),
                        TypeRef.of(String.class)),
                    false),
                false,
                false,
                null));
      }
      switch (type.getContentType()) {
        case XSComplexTypeDefinition.CONTENTTYPE_SIMPLE:
          value(type.getSimpleType(), "value");
          break;
        case XSComplexTypeDefinition.CONTENTTYPE_ELEMENT:
        case XSComplexTypeDefinition.CONTENTTYPE_MIXED:
          new ContentModelBuilder(SchemaCollector.this, this)
              .build(
                  type.getParticle(),
                  type.getContentType() == XSComplexTypeDefinition.CONTENTTYPE_MIXED);
          break;
        default:
          break;
      }
      if (options.keepUnknown()) {
        unknownAttributes();
        if (holdsElements(type) && keepsUnknownElements(type)) {
          unknownElements();
        }
      }
    }

    /** A property for the attributes the schema does not declare, unless there is one. */
    void unknownAttributes() {
      for (JavaProperty property : attributes) {
        if (property.kind() == JavaProperty.Kind.ANY_ATTRIBUTE) {
          return;
        }
      }
      anyAttribute();
    }

    /** A property for the elements the schema does not declare, unless there is one. */
    private void unknownElements() {
      for (JavaProperty property : content) {
        if (property.kind() == JavaProperty.Kind.ANY_ELEMENT) {
          return;
        }
      }
      content.add(
          property(
              JavaProperty.Kind.ANY_ELEMENT,
              "any",
              null,
              null,
              TypeRef.list(TypeRef.of(Object.class)),
              false,
              false,
              null));
    }

    void value(XSSimpleTypeDefinition type, String context) {
      SimpleTypeMapper.Mapped mapped = simple(type, false, context);
      content.add(
          new JavaProperty(
              JavaProperty.Kind.VALUE,
              javaName("value", false),
              null,
              null,
              mapped.type(),
              false,
              false,
              mapped.xmlList(),
              false,
              false,
              List.of(),
              null));
    }

    private void attributes(XSObjectList uses) {
      attributes(uses, Set.of());
    }

    private void attributes(XSObjectList uses, Set<String> inherited) {
      for (int i = 0; i < uses.getLength(); i++) {
        XSAttributeUse use = (XSAttributeUse) uses.item(i);
        XSAttributeDeclaration declaration = use.getAttrDeclaration();
        if (inherited.contains(key(declaration))) {
          continue;
        }
        SimpleTypeMapper.Mapped mapped =
            simple(declaration.getTypeDefinition(), use.getRequired(), declaration.getName());
        attributes.add(
            new JavaProperty(
                JavaProperty.Kind.ATTRIBUTE,
                javaName(NamingUtils.fieldName(declaration.getName()), true),
                declaration.getNamespace(),
                declaration.getName(),
                mapped.type(),
                use.getRequired(),
                false,
                mapped.xmlList(),
                false,
                false,
                List.of(),
                documentation(declaration.getAnnotations()),
                defaultValue(use)));
      }
    }

    /**
     * The default or fixed value of an attribute use, normalized, or null: the use's own, else the
     * one of the declaration it refers to.
     */
    private static String defaultValue(XSAttributeUse use) {
      if (use.getConstraintType() != XSConstants.VC_NONE && use.getValueConstraintValue() != null) {
        return use.getValueConstraintValue().getNormalizedValue();
      }
      XSAttributeDeclaration declaration = use.getAttrDeclaration();
      if (declaration.getConstraintType() != XSConstants.VC_NONE
          && declaration.getValueConstraintValue() != null) {
        return declaration.getValueConstraintValue().getNormalizedValue();
      }
      return null;
    }

    /** A simple type, with the enum it needs: top level for a named type, nested otherwise. */
    SimpleTypeMapper.Mapped simple(XSSimpleTypeDefinition type, boolean required, String context) {
      return SimpleTypeMapper.map(
          type,
          required,
          options.simpleTypes(),
          (enumType, values) -> {
            if (enumType.getName() != null && enumType.getNamespace() != null
                || enumType.getName() != null && !enumType.getAnonymous()) {
              return topLevelEnum(enumType, values);
            }
            String enumName = nestedName(NamingUtils.className(context));
            String qualified = name + "." + enumName;
            nestedEnums.computeIfAbsent(
                qualified,
                n -> new JavaEnum(pkg, qualified, NamingUtils.enumConstants(values), null));
            return new TypeRef(pkg, qualified, List.of(), false);
          });
    }

    String nestedName(String candidate) {
      // a nested class cannot take the name of any class it is nested in
      List<String> outer = List.of(name.split("\\."));
      // nor a name the processor's generated code imports
      String own = NamingUtils.JAVA_LANG.contains(candidate) ? candidate + "Element" : candidate;
      String result = outer.contains(own) ? own + "Type" : own;
      int n = 2;
      String base = result;
      while (nestedNames.contains(result)) {
        result = base + n++;
      }
      nestedNames.add(result);
      return result;
    }

    /** A Java name not taken in the class; an attribute that collides gets {@code Attr}. */
    String javaName(String candidate, boolean attribute) {
      String result = candidate;
      if (javaNames.contains(result) && attribute) {
        result = candidate + "Attr";
      }
      int n = 2;
      String base = result;
      while (javaNames.contains(result)) {
        result = base + n++;
      }
      javaNames.add(result);
      return result;
    }

    JavaProperty property(
        JavaProperty.Kind kind,
        String javaName,
        String namespace,
        String xmlName,
        TypeRef type,
        boolean required,
        boolean nillable,
        String doc) {
      return new JavaProperty(
          kind,
          javaName(javaName, kind == JavaProperty.Kind.ATTRIBUTE),
          namespace,
          xmlName,
          type,
          required,
          nillable,
          false,
          false,
          false,
          List.of(),
          doc);
    }

    JavaClass build(
        boolean isAbstract,
        TypeRef superClass,
        String rootNamespace,
        String rootName,
        String xmlTypeName,
        String javadoc) {
      List<JavaProperty> properties = new ArrayList<>(attributes);
      properties.addAll(content);
      return new JavaClass(
          pkg,
          name,
          isAbstract,
          superClass,
          rootNamespace,
          rootName,
          xmlTypeName,
          List.of(),
          properties,
          nestedClasses,
          new ArrayList<>(nestedEnums.values()),
          javadoc);
    }
  }

  private TypeRef topLevelEnum(XSSimpleTypeDefinition type, List<String> values) {
    String key = key(type);
    TypeRef known = enumOfType.get(key);
    if (known != null) {
      return known;
    }
    String pkg = packageOf(type.getNamespace());
    String name = unique(pkg, NamingUtils.className(type.getName()), "Type");
    JavaEnum result =
        new JavaEnum(
            pkg, name, NamingUtils.enumConstants(values), documentation(type.getAnnotations()));
    topLevelEnums.put(pkg + "." + name, result);
    TypeRef ref = new TypeRef(pkg, name, List.of(), false);
    enumOfType.put(key, ref);
    return ref;
  }

  // ---------------------------------------------------------------- packages and documentation

  private List<JavaPackage> packages(List<JavaClass> classes) {
    Map<String, JavaPackage> result = new TreeMap<>();
    Set<String> used = new LinkedHashSet<>();
    for (JavaClass type : classes) {
      used.add(type.packageName());
    }
    for (JavaEnum type : topLevelEnums.values()) {
      used.add(type.packageName());
    }
    for (String pkg : used) {
      String namespace = namespaceOfPackage(pkg);
      Map<String, String> prefixes =
          new TreeMap<>(
              prefixesOfNamespace.getOrDefault(namespace == null ? "" : namespace, Map.of()));
      result.put(pkg, new JavaPackage(pkg, namespace, false, false, prefixes));
    }
    return new ArrayList<>(result.values());
  }

  /** The prefixes declared on the root element of a schema document. */
  private void readPrefixes(String namespace, String location) {
    Map<String, String> prefixes =
        prefixesOfNamespace.computeIfAbsent(
            namespace == null ? "" : namespace, n -> new TreeMap<>());
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setNamespaceAware(true);
      factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
      factory.setExpandEntityReferences(false);
      Element root = factory.newDocumentBuilder().parse(location).getDocumentElement();
      NamedNodeMap attributes = root.getAttributes();
      for (int i = 0; i < attributes.getLength(); i++) {
        Node attribute = attributes.item(i);
        String name = attribute.getNodeName();
        String value = attribute.getNodeValue();
        if (name.startsWith("xmlns:")
            && !XSD_NS.equals(value)
            && !"http://www.w3.org/XML/1998/namespace".equals(value)) {
          prefixes.putIfAbsent(name.substring(6), value);
        }
      }
    } catch (Exception e) {
      // the prefixes are a nicety: a document that cannot be read again declares none
    }
  }

  private static final Pattern DOCUMENTATION =
      Pattern.compile(
          "<(?:\\w+:)?documentation[^>]*>(.*?)</(?:\\w+:)?documentation>", Pattern.DOTALL);

  /** The text of the {@code xs:documentation} of a component, or null. */
  static String documentation(XSObjectList annotations) {
    if (annotations == null) {
      return null;
    }
    StringBuilder result = new StringBuilder();
    for (int i = 0; i < annotations.getLength(); i++) {
      String annotation = ((XSAnnotation) annotations.item(i)).getAnnotationString();
      Matcher matcher = DOCUMENTATION.matcher(annotation);
      while (matcher.find()) {
        String text =
            matcher
                .group(1)
                .replaceAll("<[^>]+>", "")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
                .replace("&amp;", "&")
                .replaceAll("\\s+", " ")
                .trim();
        if (!text.isEmpty()) {
          if (result.length() > 0) {
            result.append("\n\n");
          }
          result.append(text);
        }
      }
    }
    return result.length() == 0 ? null : result.toString();
  }

  GeneratorOptions options() {
    return options;
  }
}
