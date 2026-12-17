/*
 * Copyright © 2020 Treblereel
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
package org.treblereel.gwt.xml.mapper.api.stream.impl;

import elemental2.dom.Document;
import elemental2.dom.DomGlobal;
import elemental2.dom.Element;
import elemental2.dom.Node;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.xml.stream.XMLStreamException;
import jsinterop.annotations.JsMethod;
import jsinterop.annotations.JsPackage;
import jsinterop.annotations.JsType;
import org.treblereel.gwt.xml.mapper.api.MiscNode;
import org.treblereel.gwt.xml.mapper.api.stream.References;
import org.treblereel.gwt.xml.mapper.api.stream.XMLWriter;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 4/18/20
 */
public class JsNativeXMLWriter implements XMLWriter {

  private static final String HEADER = "<?xml version='1.0' encoding='UTF-8'?>";
  private static final String XMLNS_NS = "http://www.w3.org/2000/xmlns/";
  static final String XSI_NS = "http://www.w3.org/2001/XMLSchema-instance";

  protected String deferredName;

  /** The indentation of one level when pretty print is on, null when it is off. */
  protected String indent;

  protected boolean beginNs = true;

  /** How many {@link #beginVerbatim()} calls are open; pretty print adds nothing while above 0. */
  private int verbatim;

  /** While true, text is written as CDATA sections. */
  private boolean textAsCData;

  /** The pieces a text was read from, while set. */
  protected List<org.treblereel.gwt.xml.mapper.api.ElementOrder.TextPart> textParts;

  /** The references written, by the index in their markers. */
  private final List<String> references = new ArrayList<>();

  private Deque<Node> stack = new ArrayDeque<>();

  /** The default namespace in scope for each open element, innermost first. */
  private final Deque<String> defaultNamespaces = new ArrayDeque<>();

  /** The prefixes declared on each open element, the innermost first. */
  private final Deque<Map<String, String>> prefixScopes = new ArrayDeque<>();

  /** For each open element, innermost first, whether it has a child element yet. */
  private final Deque<Boolean> childElements = new ArrayDeque<>();

  private Map<String, String> namespacePrefixes = new HashMap<>();

  /** What precedes and follows the root element: comments, processing instructions, DOCTYPE. */
  private final List<String> prolog = new ArrayList<>();

  private final List<String> epilog = new ArrayList<>();

  private Document xml;
  private Element root;

  public JsNativeXMLWriter() {
    if (DomGlobal.document != null) {
      xml = DomGlobal.document.implementation.createDocument("", "", null);
    }
  }

  @Override
  public boolean getSerializeNulls() {
    return false;
  }

  @Override
  public void setSerializeNulls(boolean serializeNulls) {}

  @Override
  public XMLWriter beginArray() throws XMLStreamException {
    Element array = xml.createElement(deferredName);
    appendChildElement(array);
    stack.push(array);
    enterElement(null);
    return this;
  }

  @Override
  public XMLWriter endArray() throws XMLStreamException {
    appendWhitespace(whitespaceBeforeEnd());
    stack.pop();
    exitElement();
    return this;
  }

  @Override
  public XMLWriter beginObject(String name) throws XMLStreamException {
    Element element = xml.createElement(name);
    if (root == null) {
      root = element;
      xml.appendChild(root);
    } else {
      appendChildElement(element);
    }
    stack.push(element);

    enterElement(null);
    return this;
  }

  @Override
  public XMLWriter beginObject(String namespace, String name) throws XMLStreamException {
    Element element = xml.createElement(name);
    element.setAttribute("xmlns", namespace);

    if (root == null) {
      root = element;
      xml.appendChild(root);
    } else {
      appendChildElement(element);
    }
    stack.push(element);
    enterElement(namespace);
    return this;
  }

  @Override
  public XMLWriter beginObject(String prefix, String namespace, String name)
      throws XMLStreamException {
    Element element = xml.createElementNS(namespace, prefix + ":" + name);
    if (root == null) {
      root = element;
      xml.appendChild(root);
    } else {
      appendChildElement(element);
    }
    stack.push(element);
    enterElement(null);
    return this;
  }

  @Override
  public XMLWriter endObject() throws XMLStreamException {
    appendWhitespace(whitespaceBeforeEnd());
    stack.pop();
    exitElement();
    return this;
  }

  @Override
  public XMLWriter name(String name) throws XMLStreamException {
    checkName(name);
    StringBuffer sb = new StringBuffer();
    sb.append('\"').append(name).append('\"');
    deferredName = sb.toString();
    return this;
  }

  @Override
  public XMLWriter unescapeName(String name) throws XMLStreamException {
    checkName(name);
    deferredName = name;
    return this;
  }

  @Override
  public XMLWriter value(String value) throws XMLStreamException {
    Element element = xml.createElement(deferredName);
    if (textParts != null) {
      appendText(element, value);
    } else if (isCData(value)) {
      element.appendChild(xml.createCDATASection(value));
    } else {
      element.textContent = value;
    }

    appendChildElement(element);
    return this;
  }

  @Override
  public XMLWriter unescapeValue(String value) throws XMLStreamException {
    return null;
  }

  @Override
  public XMLWriter nullValue() throws XMLStreamException {
    appendChildElement(xml.createElement(deferredName));
    return this;
  }

  /** Appends an element to the innermost open element, after the whitespace of pretty print. */
  private void appendChildElement(Element element) {
    appendWhitespace(whitespaceBeforeChild());
    stack.getFirst().appendChild(element);
  }

  private void appendWhitespace(String whitespace) {
    if (whitespace != null) {
      stack.getFirst().appendChild(xml.createTextNode(whitespace));
    }
  }

  @Override
  public void setIndent(String indent) {
    this.indent = indent;
  }

  @Override
  public XMLWriter nilValue() throws XMLStreamException {
    Element element = xml.createElement(deferredName);
    element.setAttributeNS(XMLNS_NS, "xmlns:xsi", XSI_NS);
    element.setAttributeNS(XSI_NS, "xsi:nil", "true");
    appendChildElement(element);
    return this;
  }

  @Override
  public XMLWriter value(boolean value) throws XMLStreamException {
    value(value ? "true" : "false");
    return this;
  }

  @Override
  public XMLWriter value(double value) throws XMLStreamException {
    if (Double.isNaN(value) || Double.isInfinite(value)) {
      throw new IllegalArgumentException("Numeric values must be finite, but was " + value);
    }
    value(Double.toString(value));
    return this;
  }

  @Override
  public XMLWriter value(long value) throws XMLStreamException {
    value(Long.toString(value));
    return this;
  }

  @Override
  public XMLWriter value(Number value) throws XMLStreamException {
    if (value == null) {
      nullValue();
      return this;
    }
    String string = value.toString();

    if (string.equals("-Infinity") || string.equals("Infinity") || string.equals("NaN")) {
      throw new IllegalArgumentException("Numeric values must be finite, but was " + value);
    }
    value(value.toString());
    return this;
  }

  @Override
  public void flush() throws XMLStreamException {}

  @Override
  public void close() throws XMLStreamException {}

  @Override
  public String getOutput() {
    List<String> parts = new ArrayList<>(prolog);
    parts.add(withReferences(new XMLSerializer().serializeToString(xml)));
    parts.addAll(epilog);
    // the prolog, the root element and the epilog, each on a line of its own with pretty print
    StringBuilder result = new StringBuilder(HEADER);
    for (String part : parts) {
      if (isPrettyPrint()) {
        result.append("\n");
      }
      result.append(part);
    }
    return result.toString();
  }

  @Override
  public void writeDefaultNamespace(String namespace) throws XMLStreamException {
    if (beginNs) {
      ((Element) stack.getFirst()).setAttribute("xmlns", namespace);
      declareDefaultNamespace(namespace);
    }
  }

  /** Records that the innermost open element declares a prefix. */
  protected void declarePrefix(String prefix, String namespace) {
    if (!prefixScopes.isEmpty()) {
      prefixScopes.peek().put(prefix, namespace);
    }
  }

  @Override
  public String inScopeNamespace(String prefix) {
    if ("xml".equals(prefix)) {
      return "http://www.w3.org/XML/1998/namespace";
    }
    for (Map<String, String> scope : prefixScopes) {
      if (scope.containsKey(prefix)) {
        return scope.get(prefix);
      }
    }
    return null;
  }

  @Override
  public String inScopePrefix(String namespace) {
    for (Map<String, String> scope : prefixScopes) {
      for (Map.Entry<String, String> entry : scope.entrySet()) {
        if (entry.getValue().equals(namespace)
            && namespace.equals(inScopeNamespace(entry.getKey()))) {
          return entry.getKey();
        }
      }
    }
    return null;
  }

  @Override
  public String inScopeDefaultNamespace() {
    String namespace = defaultNamespaces.peek();
    return namespace == null ? "" : namespace;
  }

  /**
   * Records that an element was started.
   *
   * @param defaultNamespace the default namespace it declares, or null if it inherits one
   */
  protected void enterElement(String defaultNamespace) {
    defaultNamespaces.push(defaultNamespace != null ? defaultNamespace : inScopeDefaultNamespace());
    prefixScopes.push(new HashMap<String, String>());
    childElements.push(Boolean.FALSE);
  }

  /** Records that the innermost element was ended. */
  protected void exitElement() {
    if (!defaultNamespaces.isEmpty()) {
      defaultNamespaces.pop();
    }
    if (!prefixScopes.isEmpty()) {
      prefixScopes.pop();
    }
    if (!childElements.isEmpty()) {
      childElements.pop();
    }
  }

  /**
   * @return true if the output is indented
   */
  protected boolean isPrettyPrint() {
    return indent != null;
  }

  /**
   * Returns the whitespace to write before an element is started, and records that the innermost
   * open element has a child element.
   *
   * @return a line break and the indentation of the new element, or null if pretty print is off or
   *     the element is the root
   */
  protected String whitespaceBeforeChild() {
    if (indent == null || childElements.isEmpty() || verbatim > 0) {
      return null;
    }
    childElements.pop();
    childElements.push(Boolean.TRUE);
    return lineBreak(childElements.size());
  }

  /**
   * Returns the whitespace to write before the innermost element is ended: its end tag goes on a
   * line of its own only if it has child elements.
   *
   * @return a line break and the indentation of the element, or null
   */
  protected String whitespaceBeforeEnd() {
    if (indent == null || childElements.isEmpty() || !childElements.peek() || verbatim > 0) {
      return null;
    }
    return lineBreak(childElements.size() - 1);
  }

  private String lineBreak(int depth) {
    StringBuilder result = new StringBuilder("\n");
    for (int i = 0; i < depth; i++) {
      result.append(indent);
    }
    return result.toString();
  }

  /** Records that the innermost element declares a default namespace. */
  protected void declareDefaultNamespace(String namespace) {
    if (!defaultNamespaces.isEmpty()) {
      defaultNamespaces.pop();
    }
    defaultNamespaces.push(namespace);
  }

  @Override
  public void writeNamespace(String prefix, String namespace) throws XMLStreamException {
    declarePrefix(prefix, namespace);
    namespacePrefixes.put(prefix, namespace);
    ((Element) stack.getFirst()).setAttributeNS(XMLNS_NS, "xmlns:" + prefix, namespace);
  }

  @Override
  public void endNs() {
    beginNs = false;
  }

  @Override
  public void writeCData(String value) throws XMLStreamException {
    stack.getFirst().appendChild(xml.createCDATASection(value));
  }

  @Override
  public void writeCharacters(String value) throws XMLStreamException {
    if (textParts != null) {
      appendText((Element) stack.getFirst(), value);
      return;
    }
    if (isCData(value)) {
      writeCData(value);
      return;
    }
    stack.getFirst().appendChild(xml.createTextNode(value));
  }

  @Override
  public void setTextAsCData(boolean textAsCData) {
    this.textAsCData = textAsCData;
  }

  @Override
  public void setTextParts(List<org.treblereel.gwt.xml.mapper.api.ElementOrder.TextPart> parts) {
    this.textParts = parts;
  }

  @Override
  public void writeReference(String reference) throws XMLStreamException {
    stack.getFirst().appendChild(xml.createTextNode(referenceMarker(reference)));
  }

  /** A marker the output replaces with the reference: the DOM has no entity references. */
  private String referenceMarker(String reference) {
    String marker = References.START + String.valueOf(references.size()) + References.END;
    references.add(reference);
    return marker;
  }

  /** Appends a text as the pieces it was read from, when it did not change. */
  private void appendText(Element element, String value) {
    if (value == null) {
      return;
    }
    StringBuilder read = new StringBuilder();
    boolean onlySections = true;
    for (org.treblereel.gwt.xml.mapper.api.ElementOrder.TextPart part : textParts) {
      read.append(part.getText());
      onlySections &= part.isCData() && part.getReference() == null;
    }
    if (!value.equals(read.toString())) {
      if (onlySections && !value.isEmpty() && !value.contains("]]>")) {
        element.appendChild(xml.createCDATASection(value));
      } else {
        element.appendChild(xml.createTextNode(value));
      }
      return;
    }
    for (org.treblereel.gwt.xml.mapper.api.ElementOrder.TextPart part : textParts) {
      if (part.getReference() != null) {
        element.appendChild(xml.createTextNode(referenceMarker(part.getReference())));
      } else if (part.isCData()) {
        element.appendChild(xml.createCDATASection(part.getText()));
      } else {
        element.appendChild(xml.createTextNode(part.getText()));
      }
    }
  }

  /** Replaces the markers of references in the serialized document. */
  private String withReferences(String serialized) {
    if (references.isEmpty() || serialized.indexOf(References.START) < 0) {
      return serialized;
    }
    StringBuilder result = new StringBuilder();
    int i = 0;
    while (i < serialized.length()) {
      char c = serialized.charAt(i);
      int end = c == References.START ? serialized.indexOf(References.END, i) : -1;
      if (end > i + 1) {
        result.append(references.get(Integer.parseInt(serialized.substring(i + 1, end))));
        i = end + 1;
      } else {
        result.append(c);
        i++;
      }
    }
    return result.toString();
  }

  /** Tells whether a text is to be written as a CDATA section now. */
  protected boolean isCData(String value) {
    return textAsCData && value != null && !value.isEmpty() && !value.contains("]]>");
  }

  @Override
  public void writeComment(String text) throws XMLStreamException {
    appendMisc(xml.createComment(text));
  }

  @Override
  public void writeProcessingInstruction(String target, String data) throws XMLStreamException {
    appendMisc(xml.createProcessingInstruction(target, data == null ? "" : data));
  }

  @Override
  public void writeDoctype(MiscNode doctype) throws XMLStreamException {
    prolog.add(doctype.toString());
  }

  @Override
  public void writeRaw(String markup) throws XMLStreamException {
    Document parsed = new DOMParser().parseFromString(markup, "text/xml");
    if (parsed.documentElement == null || parsed.getElementsByTagName("parsererror").length > 0) {
      throw new XMLStreamException("Not one well-formed element: " + markup);
    }
    appendMisc(xml.importNode(parsed.documentElement, true));
  }

  /**
   * Appends a node that is not an element of the model: to the innermost open element, after the
   * whitespace of pretty print, or to the document when no element is open.
   */
  private void appendMisc(Node node) {
    if (stack.isEmpty()) {
      // around the root element: kept as text, written by getOutput
      String markup = new XMLSerializer().serializeToString(node);
      (root == null ? prolog : epilog).add(markup);
      return;
    }
    appendWhitespace(whitespaceBeforeChild());
    stack.getFirst().appendChild(node);
  }

  @Override
  public void beginVerbatim() {
    verbatim++;
  }

  @Override
  public void endVerbatim() {
    if (verbatim > 0) {
      verbatim--;
    }
  }

  @Override
  public void writeAttribute(String propertyName, String value) throws XMLStreamException {
    if (propertyName != null && value != null) {
      Element element = (Element) stack.getFirst();
      int colonIndex = propertyName.indexOf(':');
      if (colonIndex > 0) {
        String prefix = propertyName.substring(0, colonIndex);
        String nsUri =
            "xml".equals(prefix)
                ? "http://www.w3.org/XML/1998/namespace"
                : namespacePrefixes.get(prefix);
        if (nsUri != null) {
          element.setAttributeNS(nsUri, propertyName, value);
        } else {
          element.setAttribute(propertyName, value);
        }
      } else {
        element.setAttribute(propertyName, value);
      }
    }
  }

  @Override
  public void writeSchemaLocation(String s, String schemaLocation) throws XMLStreamException {
    if (beginNs) {
      ((Element) stack.getFirst()).setAttribute(s, schemaLocation);
    }
  }

  @Override
  public void writeTargetNamespace(String targetNamespace) throws XMLStreamException {
    ((Element) stack.getFirst()).setAttribute("targetNamespace", targetNamespace);
  }

  private void checkName(String name) {
    if (name == null) {
      throw new NullPointerException("name == null");
    }
  }

  @JsType(isNative = true, name = "DOMParser", namespace = JsPackage.GLOBAL)
  private static class DOMParser {

    public native Document parseFromString(String contents, String mimeType);
  }

  @JsType(isNative = true, namespace = JsPackage.GLOBAL)
  public static class XMLSerializer {
    @JsMethod
    public native String serializeToString(Node node);
  }
}
