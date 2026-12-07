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
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Java names for XML names. */
public final class NamingUtils {

  private static final Set<String> KEYWORDS =
      Set.of(
          "abstract",
          "assert",
          "boolean",
          "break",
          "byte",
          "case",
          "catch",
          "char",
          "class",
          "const",
          "continue",
          "default",
          "do",
          "double",
          "else",
          "enum",
          "extends",
          "final",
          "finally",
          "float",
          "for",
          "goto",
          "if",
          "implements",
          "import",
          "instanceof",
          "int",
          "interface",
          "long",
          "native",
          "new",
          "package",
          "private",
          "protected",
          "public",
          "return",
          "short",
          "static",
          "strictfp",
          "super",
          "switch",
          "synchronized",
          "this",
          "throw",
          "throws",
          "transient",
          "try",
          "void",
          "volatile",
          "while",
          "true",
          "false",
          "null",
          "var",
          "record",
          "yield");

  /** Names of java.lang types a generated class must not take. */
  public static final Set<String> JAVA_LANG =
      Set.of(
          "Object",
          "String",
          "Class",
          "Number",
          "Boolean",
          "Byte",
          "Character",
          "Short",
          "Integer",
          "Long",
          "Float",
          "Double",
          "Void",
          "Enum",
          "Override",
          "Deprecated",
          "System",
          "Math",
          "Thread",
          "Runnable",
          "Iterable",
          "Comparable",
          "Exception",
          "Error",
          "Throwable",
          "Record",
          "Package",
          "Process",
          "Runtime",
          // imported by the code the mapper-xml processor generates
          "Map",
          "List",
          "Set",
          "Collection",
          "Iterator",
          "Function",
          "Optional",
          "Objects",
          "Arrays",
          "QName",
          "Date",
          "Pair",
          "Inheritance",
          "MapLike",
          "XMLReader",
          "XMLWriter");

  private NamingUtils() {}

  /** {@code p.class} becomes {@code PClass}, {@code index-base} becomes {@code IndexBase}. */
  public static String className(String xsdName) {
    StringBuilder result = new StringBuilder();
    for (String part : parts(localName(xsdName))) {
      result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
    }
    if (result.length() == 0) {
      return "Unnamed";
    }
    if (Character.isDigit(result.charAt(0))) {
      result.insert(0, '_');
    }
    return result.toString();
  }

  /**
   * {@code index-base} becomes {@code indexBase}; a prefix is dropped; Java keywords and names
   * whose getter would clash with {@code Object} are renamed: {@code class} becomes {@code clazz}.
   */
  public static String fieldName(String xsdName) {
    String name = decapitalize(className(xsdName));
    if (name.equals("class")) {
      return "clazz";
    }
    if (KEYWORDS.contains(name)) {
      return name + "_";
    }
    return name;
  }

  /**
   * @param values the values of an enumeration, in order
   * @return a constant for each value, in order: UPPER_SNAKE_CASE, {@code VALUE_<position>} for a
   *     value that gives no identifier or a name taken already
   */
  public static Map<String, String> enumConstants(List<String> values) {
    Map<String, String> result = new LinkedHashMap<>();
    for (int i = 0; i < values.size(); i++) {
      String value = values.get(i);
      String constant = upperSnake(value);
      if (constant.isEmpty() || result.containsKey(constant)) {
        constant = "VALUE_" + (i + 1);
      } else if (Character.isDigit(constant.charAt(0))) {
        constant = "VALUE_" + constant;
      }
      String base = constant;
      int n = 2;
      while (result.containsKey(constant)) {
        constant = base + "_" + n++;
      }
      result.put(constant, value);
    }
    return result;
  }

  /** A package for a namespace URI, the way JAXB derives one. */
  public static String packageFromNamespace(String uri) {
    List<String> segments = new ArrayList<>();
    String rest = uri;
    int scheme = rest.indexOf("://");
    if (scheme > 0) {
      rest = rest.substring(scheme + 3);
      int slash = rest.indexOf('/');
      String host = slash < 0 ? rest : rest.substring(0, slash);
      String path = slash < 0 ? "" : rest.substring(slash + 1);
      List<String> hostParts = new ArrayList<>(List.of(host.split("\\.")));
      if (!hostParts.isEmpty() && hostParts.get(0).equals("www")) {
        hostParts.remove(0);
      }
      for (int i = hostParts.size() - 1; i >= 0; i--) {
        segments.add(hostParts.get(i));
      }
      for (String part : path.split("/")) {
        segments.add(part);
      }
    } else {
      if (rest.toLowerCase(Locale.ROOT).startsWith("urn:")) {
        rest = rest.substring(4);
      }
      for (String part : rest.split("[:/.]")) {
        segments.add(part);
      }
    }
    StringBuilder result = new StringBuilder();
    for (String segment : segments) {
      if (segment.isEmpty()) {
        continue;
      }
      String name = segment.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
      if (Character.isDigit(name.charAt(0))) {
        name = "_" + name;
      }
      if (KEYWORDS.contains(name)) {
        name = name + "_";
      }
      if (result.length() > 0) {
        result.append('.');
      }
      result.append(name);
    }
    return result.length() == 0 ? "generated" : result.toString();
  }

  private static String localName(String xsdName) {
    return xsdName.substring(xsdName.indexOf(':') + 1);
  }

  /** The parts of a name between characters that are not letters or digits. */
  private static List<String> parts(String name) {
    List<String> result = new ArrayList<>();
    for (String part : name.split("[^\\p{L}\\p{N}]+")) {
      if (!part.isEmpty()) {
        result.add(part);
      }
    }
    return result;
  }

  /**
   * {@code IndexBase} becomes {@code indexBase}, {@code DITAArchVersion} {@code ditaArchVersion}.
   */
  private static String decapitalize(String name) {
    int upper = 0;
    while (upper < name.length() && Character.isUpperCase(name.charAt(upper))) {
      upper++;
    }
    if (upper == 0) {
      return name;
    }
    if (upper == 1 || upper == name.length()) {
      return upper == name.length()
          ? name.toLowerCase(Locale.ROOT)
          : Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }
    return name.substring(0, upper - 1).toLowerCase(Locale.ROOT) + name.substring(upper - 1);
  }

  private static String upperSnake(String value) {
    StringBuilder result = new StringBuilder();
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (Character.isLetterOrDigit(c)) {
        if (Character.isUpperCase(c)
            && i > 0
            && Character.isLowerCase(value.charAt(i - 1))
            && result.length() > 0) {
          result.append('_');
        }
        result.append(Character.toUpperCase(c));
      } else if (result.length() > 0 && result.charAt(result.length() - 1) != '_') {
        result.append('_');
      }
    }
    while (result.length() > 0 && result.charAt(result.length() - 1) == '_') {
      result.setLength(result.length() - 1);
    }
    return result.toString();
  }
}
