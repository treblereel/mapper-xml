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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.xerces.xs.XSComplexTypeDefinition;
import org.apache.xerces.xs.XSConstants;
import org.apache.xerces.xs.XSElementDeclaration;
import org.apache.xerces.xs.XSModelGroup;
import org.apache.xerces.xs.XSObjectList;
import org.apache.xerces.xs.XSParticle;
import org.apache.xerces.xs.XSSimpleTypeDefinition;
import org.apache.xerces.xs.XSTerm;
import org.apache.xerces.xs.XSTypeDefinition;
import org.apache.xerces.xs.XSWildcard;
import org.treblereel.gwt.xml.mapper.xsd.model.Alternative;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaClass;
import org.treblereel.gwt.xml.mapper.xsd.model.JavaProperty;
import org.treblereel.gwt.xml.mapper.xsd.model.TypeRef;

/**
 * Turns the particle tree of a complex type into the content properties of its class: a field per
 * element when the model allows it, else one content list ({@code List<Object>} with {@code
 * XmlElements}) that keeps the elements in document order.
 */
final class ContentModelBuilder {

  private final SchemaCollector collector;
  private final SchemaCollector.ClassBuilder owner;

  ContentModelBuilder(SchemaCollector collector, SchemaCollector.ClassBuilder owner) {
    this.collector = collector;
    this.owner = owner;
  }

  void build(XSParticle particle, boolean mixed) {
    build(particle == null ? List.of() : List.of(particle), mixed);
  }

  void build(List<XSParticle> particles, boolean mixed) {
    Analysis analysis = new Analysis();
    for (XSParticle particle : particles) {
      analysis.walk(particle, false);
    }
    if (mixed || analysis.collapse) {
      contentList(analysis, mixed);
    } else {
      for (XSParticle particle : particles) {
        fields(particle, 1, false);
      }
    }
  }

  /**
   * @return true if the content of a type goes into one content list
   */
  static boolean collapses(XSParticle particle, boolean mixed) {
    if (mixed) {
      return true;
    }
    Analysis analysis = new Analysis();
    if (particle != null) {
      analysis.walk(particle, false);
    }
    return analysis.collapse;
  }

  // ---------------------------------------------------------------- analysis

  /** Collects the terms in order and decides whether the content must collapse into a list. */
  private static final class Analysis {

    final Map<String, XSTerm> terms = new LinkedHashMap<>();
    boolean collapse;

    /**
     * @return the number of distinct terms below the particle
     */
    int walk(XSParticle particle, boolean repeatedAbove) {
      boolean repeats =
          repeatedAbove || particle.getMaxOccursUnbounded() || particle.getMaxOccurs() > 1;
      XSTerm term = particle.getTerm();
      if (term instanceof XSModelGroup) {
        java.util.Set<String> below = new java.util.HashSet<>();
        XSObjectList particles = ((XSModelGroup) term).getParticles();
        int before = terms.size();
        for (int i = 0; i < particles.getLength(); i++) {
          XSParticle child = (XSParticle) particles.item(i);
          collectKeys(child, below);
          walk(child, repeats);
        }
        if (repeats && below.size() > 1) {
          collapse = true;
        }
        return terms.size() - before;
      }
      String key = keyOf(term);
      if (terms.containsKey(key) && !(term instanceof XSWildcard)) {
        // the same element at two places
        collapse = true;
      }
      terms.putIfAbsent(key, term);
      return 1;
    }

    private void collectKeys(XSParticle particle, java.util.Set<String> keys) {
      XSTerm term = particle.getTerm();
      if (term instanceof XSModelGroup) {
        XSObjectList particles = ((XSModelGroup) term).getParticles();
        for (int i = 0; i < particles.getLength(); i++) {
          collectKeys((XSParticle) particles.item(i), keys);
        }
      } else {
        keys.add(keyOf(term));
      }
    }

    private static String keyOf(XSTerm term) {
      return term instanceof XSWildcard ? "*" : SchemaCollector.key(term);
    }
  }

  // ---------------------------------------------------------------- content list

  private void contentList(Analysis analysis, boolean mixed) {
    boolean anyElement = false;
    List<XSElementDeclaration> elements = new ArrayList<>();
    for (XSTerm term : analysis.terms.values()) {
      if (term instanceof XSWildcard) {
        anyElement = true;
        continue;
      }
      XSElementDeclaration element = (XSElementDeclaration) term;
      if (!collector.generated(element.getNamespace())) {
        anyElement = true;
        continue;
      }
      List<XSElementDeclaration> group = collector.substitutionGroup(element);
      if (group.isEmpty()) {
        elements.add(element);
      } else {
        elements.addAll(group);
      }
    }
    // a mixed list keeps unknown elements itself (it needs alternatives or @XmlAnyElement anyway);
    // an element-only list cannot: the processor maps them to a property of their own
    boolean listKeepsUnknown =
        mixed && (anyElement || elements.isEmpty() || collector.options().keepUnknown());
    owner.content.add(
        new JavaProperty(
            JavaProperty.Kind.CONTENT_LIST,
            owner.javaName("content", false),
            null,
            null,
            TypeRef.list(TypeRef.of(Object.class)),
            false,
            false,
            false,
            mixed,
            listKeepsUnknown,
            alternatives(elements),
            null));
    if (anyElement && !mixed) {
      anyElement(-1);
    }
  }

  /**
   * The alternatives of a content list or substitution group, each with a class of its own: an
   * element of a simple type gets a wrapper class, elements that share a class a subclass each.
   */
  private List<Alternative> alternatives(List<XSElementDeclaration> elements) {
    Map<String, XSElementDeclaration> distinct = new LinkedHashMap<>();
    for (XSElementDeclaration element : elements) {
      distinct.putIfAbsent(SchemaCollector.key(element), element);
    }
    List<XSElementDeclaration> list = new ArrayList<>(distinct.values());
    List<TypeRef> classes = new ArrayList<>();
    Map<String, Integer> uses = new LinkedHashMap<>();
    for (XSElementDeclaration element : list) {
      TypeRef type = alternativeClass(element);
      classes.add(type);
      uses.merge(type.qualifiedName(), 1, Integer::sum);
    }
    List<Alternative> result = new ArrayList<>();
    for (int i = 0; i < list.size(); i++) {
      XSElementDeclaration element = list.get(i);
      TypeRef type = classes.get(i);
      if (uses.get(type.qualifiedName()) > 1) {
        type = subclass(element, type);
      }
      result.add(new Alternative(element.getNamespace(), element.getName(), type));
    }
    return result;
  }

  private TypeRef alternativeClass(XSElementDeclaration element) {
    if (element.getScope() == XSConstants.SCOPE_GLOBAL) {
      TypeRef own = collector.classOfGlobalElement(element);
      if (own != null) {
        return own;
      }
    }
    XSTypeDefinition type = element.getTypeDefinition();
    if (type instanceof XSSimpleTypeDefinition) {
      // a wrapper class: the list holds beans
      String nestedName = owner.nestedName(NamingUtils.className(element.getName()));
      SchemaCollector.ClassBuilder wrapper =
          collector.new ClassBuilder(owner.pkg, owner.name + "." + nestedName);
      wrapper.value((XSSimpleTypeDefinition) type, element.getName());
      if (collector.options().keepUnknown()) {
        wrapper.unknownAttributes();
      }
      JavaClass built =
          wrapper.build(
              false, null, element.getNamespace(), element.getName(), element.getName(), null);
      owner.nestedClasses.add(built);
      return built.ref();
    }
    return typeOf(element, true);
  }

  /** A subclass of a shared class for one element, so that every alternative has its own class. */
  private TypeRef subclass(XSElementDeclaration element, TypeRef shared) {
    String nestedName = owner.nestedName(NamingUtils.className(element.getName()));
    SchemaCollector.ClassBuilder sub =
        collector.new ClassBuilder(owner.pkg, owner.name + "." + nestedName);
    JavaClass built =
        sub.build(
            false, shared, element.getNamespace(), element.getName(), element.getName(), null);
    owner.nestedClasses.add(built);
    return built.ref();
  }

  // ---------------------------------------------------------------- fields

  /** One field per element particle; repetition of an enclosing group multiplies occurrences. */
  private void fields(XSParticle particle, int outerMax, boolean optional) {
    int max = multiply(outerMax, particle.getMaxOccursUnbounded() ? -1 : particle.getMaxOccurs());
    boolean isOptional = optional || particle.getMinOccurs() == 0;
    XSTerm term = particle.getTerm();
    if (term instanceof XSElementDeclaration) {
      element((XSElementDeclaration) term, max, isOptional);
    } else if (term instanceof XSWildcard) {
      anyElement(max);
    } else if (term instanceof XSModelGroup) {
      XSModelGroup group = (XSModelGroup) term;
      boolean choice = group.getCompositor() == XSModelGroup.COMPOSITOR_CHOICE;
      XSObjectList particles = group.getParticles();
      for (int i = 0; i < particles.getLength(); i++) {
        fields((XSParticle) particles.item(i), max, isOptional || choice);
      }
    }
  }

  private static int multiply(int a, int b) {
    if (a < 0 || b < 0) {
      return -1;
    }
    return a * b;
  }

  private static boolean repeated(int max) {
    return max < 0 || max > 1;
  }

  private void anyElement(int max) {
    owner.content.add(
        owner.property(
            JavaProperty.Kind.ANY_ELEMENT,
            "any",
            null,
            null,
            repeated(max) ? TypeRef.list(TypeRef.of(Object.class)) : TypeRef.of(Object.class),
            false,
            false,
            null));
  }

  private void element(XSElementDeclaration element, int max, boolean optional) {
    if (!collector.generated(element.getNamespace())) {
      // an element of an opaque vocabulary: kept as a fragment
      anyElement(max);
      return;
    }
    List<XSElementDeclaration> group =
        element.getScope() == XSConstants.SCOPE_GLOBAL
            ? collector.substitutionGroup(element)
            : List.of();
    if (!group.isEmpty()) {
      substitutionGroup(element, group, max);
      return;
    }
    boolean repeated = repeated(max);
    TypeRef type = typeOf(element, repeated || optional);
    if (repeated) {
      type = TypeRef.list(type.boxed());
    }
    owner.content.add(
        owner.property(
            JavaProperty.Kind.ELEMENT,
            NamingUtils.fieldName(element.getName()),
            element.getNamespace(),
            element.getName(),
            type,
            !optional,
            element.getNillable(),
            SchemaCollector.documentation(element.getAnnotations())));
  }

  /** A reference to a substitution group head: an element choice of the head and its members. */
  private void substitutionGroup(
      XSElementDeclaration head, List<XSElementDeclaration> group, int max) {
    XSTypeDefinition headType = head.getTypeDefinition();
    TypeRef base = headType.getName() != null ? collector.classOfType(headType) : null;
    for (XSElementDeclaration member : group) {
      if (!collector.isSubclass(member.getTypeDefinition(), headType)) {
        // a member whose class copies the base instead of extending it
        base = null;
      }
    }
    if (base == null) {
      base = TypeRef.of(Object.class);
    }
    owner.content.add(
        new JavaProperty(
            JavaProperty.Kind.CONTENT_LIST,
            owner.javaName(NamingUtils.fieldName(head.getName()), false),
            null,
            null,
            repeated(max) ? TypeRef.list(base) : base,
            false,
            false,
            false,
            false,
            false,
            alternatives(group),
            SchemaCollector.documentation(head.getAnnotations())));
  }

  /** The Java type of an element's content. */
  TypeRef typeOf(XSElementDeclaration element, boolean boxed) {
    if (element.getScope() == XSConstants.SCOPE_GLOBAL) {
      TypeRef own = collector.classOfGlobalElement(element);
      if (own != null && !(element.getTypeDefinition() instanceof XSSimpleTypeDefinition)) {
        return own;
      }
    }
    XSTypeDefinition type = element.getTypeDefinition();
    if (type instanceof XSSimpleTypeDefinition) {
      SimpleTypeMapper.Mapped mapped =
          owner.simple((XSSimpleTypeDefinition) type, !boxed, element.getName());
      return mapped.type();
    }
    if (type.getName() != null) {
      TypeRef named = collector.classOfType(type);
      if (named != null) {
        return named;
      }
    }
    // an anonymous complex type: a nested class of the owner
    XSComplexTypeDefinition anonymous = (XSComplexTypeDefinition) type;
    TypeRef enclosing = collector.anonymousInProgress(anonymous);
    if (enclosing != null) {
      // the type contains itself: the class being built for it
      return enclosing;
    }
    String nestedName = owner.nestedName(NamingUtils.className(element.getName()));
    String name = owner.name + "." + nestedName;
    SchemaCollector.ClassBuilder nested = collector.new ClassBuilder(owner.pkg, name);
    collector.startAnonymous(anonymous, new TypeRef(owner.pkg, name, List.of(), false));
    try {
      nested.content(anonymous);
    } finally {
      collector.endAnonymous(anonymous);
    }
    JavaClass built = nested.build(false, null, null, null, element.getName(), null);
    owner.nestedClasses.add(built);
    return built.ref();
  }
}
