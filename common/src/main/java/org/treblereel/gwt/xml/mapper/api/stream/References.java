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
package org.treblereel.gwt.xml.mapper.api.stream;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;

/**
 * Resolves the entity references of a document before it is parsed, the same way on the JVM and in
 * the browser: an entity is declared in the internal subset of the {@code DOCTYPE} or given by the
 * context; external DTDs are never read. An undeclared entity is an error that names it.
 *
 * <p>When the form of the references is kept (an element order is recorded), each reference in text
 * content, including character references and {@code &gt;}, {@code &quot;}, {@code &apos;}, is
 * replaced by a marker that the reader turns back into its value and reports as a {@link
 * ElementOrder.TextPart} with the reference. In attribute values references are always replaced by
 * their value. Entity values are text: markup in them is escaped.
 */
public final class References {

  /** Starts a marker: a noncharacter, which a document does not contain. */
  public static final char START = '﷐';

  /** Ends a marker. */
  public static final char END = '﷑';

  private static final int MAX_DEPTH = 16;
  private static final int MAX_EXPANSION = 1 << 20;

  private final Map<String, String> declared = new HashMap<>();
  private final Map<String, String> given;
  private final boolean keepForm;
  private final List<String> sources = new ArrayList<>();
  private final List<String> values = new ArrayList<>();
  private final StringBuilder out = new StringBuilder();
  private int expanded;
  private String input;
  private String internalSubset;

  private References(Map<String, String> given, boolean keepForm) {
    this.given = given;
    this.keepForm = keepForm;
  }

  /**
   * @param input the document
   * @param entities the entities given by the context, name to replacement text, or null
   * @param keepForm true to mark the references in text content
   * @return the references of the document; {@link #getInput()} is what the parser reads
   * @throws XMLStreamException if an entity is not declared
   */
  public static References prepare(String input, Map<String, String> entities, boolean keepForm)
      throws XMLStreamException {
    References references = new References(entities, keepForm);
    if (input.indexOf('&') < 0 && input.indexOf("<!DOCTYPE") < 0) {
      references.input = input;
    } else {
      references.scan(input);
      references.input = references.out.toString();
    }
    return references;
  }

  /**
   * @return the document to parse
   */
  public String getInput() {
    return input;
  }

  /**
   * @return the internal subset of the {@code DOCTYPE} without the brackets, as written, or null;
   *     the browser parser does not report it
   */
  public String getInternalSubset() {
    return internalSubset;
  }

  /**
   * @return true if the input carries markers to turn back
   */
  public boolean hasMarkers() {
    return !sources.isEmpty();
  }

  /**
   * @param text text as parsed
   * @return the text with the markers replaced by the values of their references
   */
  public String decode(String text) {
    if (text == null || text.indexOf(START) < 0) {
      return text;
    }
    StringBuilder result = new StringBuilder();
    int i = 0;
    while (i < text.length()) {
      int end = markerEnd(text, i);
      if (end > 0) {
        result.append(values.get(index(text, i, end)));
        i = end + 1;
      } else {
        result.append(text.charAt(i++));
      }
    }
    return result.toString();
  }

  /**
   * @param text text as parsed
   * @return the text with the markers replaced by the values, escaped for markup
   */
  public String decodeEscaped(String text) {
    if (text == null || text.indexOf(START) < 0) {
      return text;
    }
    StringBuilder result = new StringBuilder();
    int i = 0;
    while (i < text.length()) {
      int end = markerEnd(text, i);
      if (end > 0) {
        escape(result, values.get(index(text, i, end)), false);
        i = end + 1;
      } else {
        result.append(text.charAt(i++));
      }
    }
    return result.toString();
  }

  /**
   * @param text text as parsed
   * @param cdata true if it is a CDATA section
   * @return its pieces, the references apart, or null if it has none
   */
  public List<ElementOrder.TextPart> parts(String text, boolean cdata) {
    if (text == null || text.indexOf(START) < 0) {
      return null;
    }
    List<ElementOrder.TextPart> result = new ArrayList<>();
    StringBuilder plain = new StringBuilder();
    int i = 0;
    while (i < text.length()) {
      int end = markerEnd(text, i);
      if (end > 0) {
        if (plain.length() > 0) {
          result.add(new ElementOrder.TextPart(plain.toString(), cdata));
          plain.setLength(0);
        }
        int index = index(text, i, end);
        result.add(new ElementOrder.TextPart(values.get(index), false, sources.get(index)));
        i = end + 1;
      } else {
        plain.append(text.charAt(i++));
      }
    }
    if (plain.length() > 0) {
      result.add(new ElementOrder.TextPart(plain.toString(), cdata));
    }
    return result;
  }

  private static int markerEnd(String text, int i) {
    if (text.charAt(i) != START) {
      return -1;
    }
    int end = text.indexOf(END, i);
    return end > i + 1 ? end : -1;
  }

  private static int index(String text, int start, int end) {
    return Integer.parseInt(text.substring(start + 1, end));
  }

  private void scan(String s) throws XMLStreamException {
    int i = 0;
    int n = s.length();
    while (i < n) {
      char c = s.charAt(i);
      if (c == '<') {
        if (s.startsWith("<!--", i)) {
          i = copyTo(s, i, "-->");
        } else if (s.startsWith("<![CDATA[", i)) {
          i = copyTo(s, i, "]]>");
        } else if (s.startsWith("<?", i)) {
          i = copyTo(s, i, "?>");
        } else if (s.startsWith("<!DOCTYPE", i)) {
          i = doctype(s, i);
        } else {
          i = tag(s, i);
        }
      } else if (c == '&') {
        i = reference(s, i, false);
      } else {
        out.append(c);
        i++;
      }
    }
  }

  /** Copies up to and including the end; to the end of the input if it is missing. */
  private int copyTo(String s, int i, String end) {
    int at = s.indexOf(end, i);
    int stop = at < 0 ? s.length() : at + end.length();
    out.append(s, i, stop);
    return stop;
  }

  private int tag(String s, int i) throws XMLStreamException {
    char quote = 0;
    out.append(s.charAt(i++));
    while (i < s.length()) {
      char c = s.charAt(i);
      if (quote != 0) {
        if (c == quote) {
          quote = 0;
        } else if (c == '&') {
          i = reference(s, i, true);
          continue;
        }
      } else if (c == '"' || c == '\'') {
        quote = c;
      } else if (c == '>') {
        out.append(c);
        return i + 1;
      }
      out.append(c);
      i++;
    }
    return i;
  }

  /** Copies the DOCTYPE and reads the entities its internal subset declares. */
  private int doctype(String s, int i) {
    int start = i;
    char quote = 0;
    int subset = -1;
    while (i < s.length()) {
      char c = s.charAt(i);
      if (quote != 0) {
        if (c == quote) {
          quote = 0;
        }
      } else if (c == '"' || c == '\'') {
        quote = c;
      } else if (c == '[' && subset < 0) {
        subset = i + 1;
        i = subsetEnd(s, subset);
        internalSubset = s.substring(subset, Math.min(i, s.length()));
        declarations(internalSubset);
        continue;
      } else if (c == '>') {
        i++;
        break;
      }
      i++;
    }
    out.append(s, start, Math.min(i, s.length()));
    return i;
  }

  /** The position of the ] that ends an internal subset. */
  private static int subsetEnd(String s, int i) {
    char quote = 0;
    while (i < s.length()) {
      char c = s.charAt(i);
      if (quote != 0) {
        if (c == quote) {
          quote = 0;
        }
      } else if (s.startsWith("<!--", i)) {
        int end = s.indexOf("-->", i);
        i = end < 0 ? s.length() : end + 3;
        continue;
      } else if (c == '"' || c == '\'') {
        quote = c;
      } else if (c == ']') {
        return i;
      }
      i++;
    }
    return i;
  }

  /** Reads the general entities with a literal value; the first declaration of a name wins. */
  private void declarations(String subset) {
    int i = 0;
    while ((i = subset.indexOf("<!ENTITY", i)) >= 0) {
      i += "<!ENTITY".length();
      i = skipSpace(subset, i);
      if (i >= subset.length() || subset.charAt(i) == '%') {
        continue;
      }
      int nameEnd = i;
      while (nameEnd < subset.length()
          && !isSpace(subset.charAt(nameEnd))
          && subset.charAt(nameEnd) != '>') {
        nameEnd++;
      }
      String name = subset.substring(i, nameEnd);
      i = skipSpace(subset, nameEnd);
      if (i >= subset.length()) {
        return;
      }
      char quote = subset.charAt(i);
      if (quote != '"' && quote != '\'') {
        // an external entity: its value is not read
        continue;
      }
      int end = subset.indexOf(quote, i + 1);
      if (end < 0) {
        return;
      }
      if (!declared.containsKey(name)) {
        declared.put(name, subset.substring(i + 1, end));
      }
      i = end + 1;
    }
  }

  private static int skipSpace(String s, int i) {
    while (i < s.length() && isSpace(s.charAt(i))) {
      i++;
    }
    return i;
  }

  private static boolean isSpace(char c) {
    return c == ' ' || c == '\t' || c == '\n' || c == '\r';
  }

  /** Handles the reference that starts at i; returns the position after it. */
  private int reference(String s, int i, boolean attribute) throws XMLStreamException {
    int end = s.indexOf(';', i);
    if (end < 0 || end - i > 64 || end == i + 1) {
      // not a reference: the parser reports it
      out.append('&');
      return i + 1;
    }
    String name = s.substring(i + 1, end);
    String source = s.substring(i, end + 1);
    if (name.charAt(0) == '#') {
      if (keepForm && !attribute) {
        mark(source, character(name, source));
      } else {
        out.append(source);
      }
    } else if (name.equals("lt") || name.equals("amp")) {
      // written in this form anyway
      out.append(source);
    } else if (name.equals("gt") || name.equals("quot") || name.equals("apos")) {
      if (keepForm && !attribute) {
        mark(source, name.equals("gt") ? ">" : name.equals("quot") ? "\"" : "'");
      } else {
        out.append(source);
      }
    } else {
      String value = value(name, 0);
      if (keepForm && !attribute) {
        mark(source, value);
      } else {
        escape(out, value, attribute);
      }
    }
    return end + 1;
  }

  private void mark(String source, String value) {
    out.append(START).append(sources.size()).append(END);
    sources.add(source);
    values.add(value);
  }

  /** The replacement text of an entity, its references resolved. */
  private String value(String name, int depth) throws XMLStreamException {
    String raw = declared.get(name);
    if (raw == null) {
      String value = given == null ? null : given.get(name);
      if (value == null) {
        throw new XMLStreamException("Undeclared entity &" + name + ";");
      }
      return count(value);
    }
    if (depth > MAX_DEPTH) {
      throw new XMLStreamException("Entity &" + name + "; nests too deep");
    }
    StringBuilder result = new StringBuilder();
    int i = 0;
    while (i < raw.length()) {
      char c = raw.charAt(i);
      int end = c == '&' ? raw.indexOf(';', i) : -1;
      if (end > i + 1) {
        String inner = raw.substring(i + 1, end);
        if (inner.charAt(0) == '#') {
          result.append(character(inner, raw.substring(i, end + 1)));
        } else if (predefined(inner) != null) {
          result.append(predefined(inner));
        } else {
          result.append(value(inner, depth + 1));
        }
        i = end + 1;
      } else {
        result.append(c);
        i++;
      }
    }
    return count(result.toString());
  }

  private String count(String value) throws XMLStreamException {
    expanded += value.length();
    if (expanded > MAX_EXPANSION) {
      throw new XMLStreamException("Entities expand to more than " + MAX_EXPANSION + " characters");
    }
    return value;
  }

  private static String predefined(String name) {
    switch (name) {
      case "lt":
        return "<";
      case "gt":
        return ">";
      case "amp":
        return "&";
      case "quot":
        return "\"";
      case "apos":
        return "'";
      default:
        return null;
    }
  }

  private static String character(String name, String source) throws XMLStreamException {
    try {
      int code =
          name.startsWith("#x")
              ? Integer.parseInt(name.substring(2), 16)
              : Integer.parseInt(name.substring(1));
      return new String(Character.toChars(code));
    } catch (RuntimeException e) {
      throw new XMLStreamException("Invalid character reference " + source);
    }
  }

  private static void escape(StringBuilder result, String value, boolean attribute) {
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c == '<') {
        result.append("&lt;");
      } else if (c == '&') {
        result.append("&amp;");
      } else if (c == '>') {
        result.append("&gt;");
      } else if (attribute && c == '"') {
        result.append("&quot;");
      } else if (attribute && c == '\'') {
        result.append("&apos;");
      } else {
        result.append(c);
      }
    }
  }
}
