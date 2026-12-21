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

import elemental2.dom.Attr;
import elemental2.dom.CDATASection;
import elemental2.dom.Document;
import elemental2.dom.DocumentType;
import elemental2.dom.Node;
import elemental2.dom.ProcessingInstruction;
import elemental2.dom.Text;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import javax.xml.namespace.QName;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import jsinterop.annotations.JsMethod;
import jsinterop.annotations.JsPackage;
import jsinterop.annotations.JsType;
import org.treblereel.gwt.xml.mapper.api.MiscNode;
import org.treblereel.gwt.xml.mapper.api.stream.References;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 4/19/20
 */
public class JsNativeXMLReader implements XMLReader {

  private Document doc;

  private Iterator<NodeWrapper> iterator;
  private NodeWrapper current;

  private boolean preserveWhitespace;
  private boolean collectMisc;
  private List<MiscNode> misc = new ArrayList<>();
  private MiscNode doctype;
  protected References references;

  protected JsNativeXMLReader() {}

  /**
   * @param input the document to read
   * @throws XMLStreamException if {@code input} is not well-formed, as the reader of the JVM does
   */
  public JsNativeXMLReader(String input) throws XMLStreamException {
    doc = new DOMParser().parseFromString(input, "text/xml");
    String error = ParserError.find(doc);
    if (error != null) {
      throw new XMLStreamException("Not well-formed: " + error);
    }
    List<NodeWrapper> nodes = new LinkedList<>();
    visit(doc, null, nodes);
    iterator = nodes.iterator();
    current = iterator.next();
  }

  @Override
  public boolean hasNext() throws XMLStreamException {
    return iterator.hasNext();
  }

  @Override
  public int peek() throws XMLStreamException {
    return current.type;
  }

  @Override
  public QName peekNodeName() throws XMLStreamException {
    if (current.node.prefix != null && !current.node.prefix.isEmpty()) {
      String nodeName = current.node.nodeName.replace(current.node.prefix + ":", "");
      return new QName(current.node.namespaceURI, nodeName, current.node.prefix);
    }
    return new QName(current.node.namespaceURI, current.node.nodeName);
  }

  @Override
  public String rowValue() throws XMLStreamException {
    return decode(((Text) current.node).data);
  }

  @Override
  public void setReferences(References references) {
    this.references = references;
  }

  @Override
  public List<org.treblereel.gwt.xml.mapper.api.ElementOrder.TextPart> getTextParts() {
    if (references == null
        || (current.type != XMLStreamConstants.CHARACTERS
            && current.type != XMLStreamConstants.CDATA)) {
      return null;
    }
    return references.parts(((Text) current.node).data, current.type == XMLStreamConstants.CDATA);
  }

  /** Adds the internal subset, which the browser parser does not report, to a DOCTYPE. */
  private MiscNode withInternalSubset(MiscNode node) {
    if (node.getInternalSubset() != null
        || references == null
        || references.getInternalSubset() == null
        || references.getInternalSubset().trim().isEmpty()) {
      return node;
    }
    return MiscNode.doctype(
        node.getName(), node.getPublicId(), node.getSystemId(), references.getInternalSubset());
  }

  /** Turns the markers of references back into their values. */
  protected String decode(String text) {
    return references == null ? text : references.decode(text);
  }

  @Override
  public String nextString() throws XMLStreamException {
    if (current.type == XMLStreamConstants.START_ELEMENT) {
      next();
    }
    if (current.type == XMLStreamConstants.END_ELEMENT) {
      return null;
    }

    return decode(((Text) current.node).data);
  }

  @Override
  public boolean nextBoolean() throws XMLStreamException {
    String value = nextString();
    if (value == null) {
      return false;
    }
    return Boolean.valueOf(value);
  }

  @Override
  public double nextDouble() throws XMLStreamException {
    String value = nextString();
    if (value == null) {
      return 0;
    }
    return Double.valueOf(value);
  }

  @Override
  public long nextLong() throws XMLStreamException {
    String value = nextString();
    if (value == null) {
      return 0;
    }
    return Long.valueOf(value);
  }

  @Override
  public int nextInt() throws XMLStreamException {
    String value = nextString();
    if (value == null) {
      return 0;
    }
    return Integer.valueOf(value);
  }

  @Override
  public void close() throws XMLStreamException {}

  @Override
  public void skipValue() throws XMLStreamException {}

  @Override
  public String nextValue() throws XMLStreamException {
    if (current.type == XMLStreamConstants.END_ELEMENT) {
      return ((CDATASection) current.node).data;
    }
    return nextString();
  }

  @Override
  public Number nextNumber() throws XMLStreamException {
    return null;
  }

  @Override
  public void next() throws XMLStreamException {
    while (iterator.hasNext()) {
      NodeWrapper candidate = iterator.next();
      if (candidate.misc != null) {
        if (candidate.misc.getKind() == MiscNode.Kind.DOCTYPE) {
          candidate.misc = withInternalSubset(candidate.misc);
          doctype = candidate.misc;
        }
        if (collectMisc) {
          misc.add(candidate.misc);
        }
        continue;
      }
      if (candidate.ignorable && !preserveWhitespace) {
        continue;
      }
      current = candidate;
      return;
    }
  }

  @Override
  public void setPreserveWhitespace(boolean preserve) {
    this.preserveWhitespace = preserve;
  }

  @Override
  public boolean isPreserveWhitespace() {
    return preserveWhitespace;
  }

  @Override
  public void setCollectMisc(boolean collect) {
    this.collectMisc = collect;
  }

  @Override
  public List<MiscNode> drainMisc() {
    if (misc.isEmpty()) {
      return Collections.emptyList();
    }
    List<MiscNode> result = misc;
    misc = new ArrayList<>();
    return result;
  }

  @Override
  public MiscNode getDoctype() {
    return doctype;
  }

  @Override
  public String nextFragment() throws XMLStreamException {
    if (current.type != XMLStreamConstants.START_ELEMENT) {
      throw new XMLStreamException("nextFragment() must be called on a start element");
    }
    Node element = current.node;
    String markup = new NodeSerializer().serializeToString(element);
    if (references != null) {
      markup = references.decodeEscaped(markup);
    }
    // move to the end tag of the element, past whatever the subtree contains
    while (iterator.hasNext()) {
      NodeWrapper candidate = iterator.next();
      if (candidate.node == element && candidate.type == XMLStreamConstants.END_ELEMENT) {
        current = candidate;
        break;
      }
    }
    return markup;
  }

  @Override
  public String getInput() throws XMLStreamException {
    return doc.documentElement.toString();
  }

  @Override
  public int getAttributeCount() {
    return current.node.attributes.getLength();
  }

  @Override
  public QName getAttributeName(int index) {
    Attr attr = (Attr) current.node.attributes.item(index);
    String localName = attr.localName != null ? attr.localName : attr.name;
    return new QName(attr.namespaceURI, localName, attr.prefix == null ? "" : attr.prefix);
  }

  @Override
  public Map<String, String> getNamespaceDeclarations() {
    Map<String, String> result = new LinkedHashMap<>();
    if (current == null || current.type != XMLStreamConstants.START_ELEMENT) {
      return result;
    }
    for (int i = 0; i < current.node.attributes.getLength(); i++) {
      Attr attr = (Attr) current.node.attributes.item(i);
      if ("http://www.w3.org/2000/xmlns/".equals(attr.namespaceURI)) {
        String localName = attr.localName != null ? attr.localName : attr.name;
        result.put("xmlns".equals(localName) ? "" : localName, attr.value);
      }
    }
    return result;
  }

  @Override
  public String getAttributeValue(int index) {
    return ((Attr) current.node.attributes.item(index)).value;
  }

  @Override
  public String getAttributeType(int index) {
    return null;
  }

  public void visit(Node node, Node parent, List<NodeWrapper> nodes) {
    int nodeType = node.nodeType;
    if (nodeType == 8) {
      nodes.add(new NodeWrapper(MiscNode.comment(((elemental2.dom.Comment) node).data)));
      return;
    }
    if (nodeType == 7) {
      ProcessingInstruction pi = (ProcessingInstruction) node;
      nodes.add(new NodeWrapper(MiscNode.processingInstruction(pi.target, pi.data)));
      return;
    }
    if (nodeType == 10) {
      DocumentType type = (DocumentType) node;
      nodes.add(
          new NodeWrapper(
              MiscNode.doctype(
                  type.name, emptyToNull(type.publicId), emptyToNull(type.systemId), null)));
      return;
    }
    NodeWrapper wrapper = new NodeWrapper(node, toNodeType(nodeType));
    wrapper.ignorable = isIgnorableWhitespace(node, parent);
    nodes.add(wrapper);
    if (node.hasChildNodes()) {
      for (int i = 0; i < node.childNodes.getLength(); i++) {
        visit(node.childNodes.item(i), node, nodes);
      }
    }
    if (nodeType == 1) {
      nodes.add(new NodeWrapper(node, XMLStreamConstants.END_ELEMENT));
    }
  }

  private static String emptyToNull(String value) {
    return value == null || value.isEmpty() ? null : value;
  }

  /**
   * Whitespace-only text in an element that also has child elements is indentation rather than
   * content, unless whitespace is being preserved.
   */
  private boolean isIgnorableWhitespace(Node node, Node parent) {
    if (parent == null || !(node instanceof Text) || node instanceof CDATASection) {
      return false;
    }
    return ((Text) node).data.matches("[ \t\n\r]*") && hasElementChild(parent);
  }

  public int toNodeType(int nativeType) {
    if (nativeType == 1) {
      return XMLStreamConstants.START_ELEMENT;
    }

    if (nativeType == 2) {
      return XMLStreamConstants.ATTRIBUTE;
    }

    if (nativeType == 3) {
      return XMLStreamConstants.CHARACTERS;
    }

    if (nativeType == 4) {
      return XMLStreamConstants.CDATA;
    }

    if (nativeType == 9) {
      return XMLStreamConstants.START_DOCUMENT;
    }
    throw new UnsupportedOperationException("type" + nativeType);
  }

  private boolean hasElementChild(Node node) {
    if (node.hasChildNodes()) {
      for (int i = 0; i < node.childNodes.getLength(); i++) {
        if (node.childNodes.item(i).nodeType == 1) {
          return true;
        }
      }
    }
    return false;
  }

  private static class NodeWrapper {

    int type;
    Node node;
    boolean ignorable;
    MiscNode misc;

    NodeWrapper(Node node, int type) {
      this.node = node;
      this.type = type;
    }

    NodeWrapper(MiscNode misc) {
      this.misc = misc;
    }

    @Override
    public String toString() {
      return "NodeWrapper{" + "type=" + type + ", node=" + node + '}';
    }
  }

  @JsType(isNative = true, name = "DOMParser", namespace = JsPackage.GLOBAL)
  private static class DOMParser {

    public native Document parseFromString(String contents, String mimeType);
  }

  @JsType(isNative = true, name = "XMLSerializer", namespace = JsPackage.GLOBAL)
  private static class NodeSerializer {

    @JsMethod
    public native String serializeToString(Node node);
  }
}
