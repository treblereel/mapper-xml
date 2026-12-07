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

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.DocumentType;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/**
 * Compares two documents as the mapper is expected to keep them: indentation in element-only
 * content does not count, text in mixed content counts exactly, and so do attributes, comments,
 * processing instructions and the DOCTYPE. Namespace declarations do not count.
 */
final class DomCompare {

  private DomCompare() {}

  static Document parse(String xml) throws Exception {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);
    factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
    factory.setCoalescing(true);
    return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
  }

  /**
   * @param mixed the elements with mixed content, as {namespace}name
   * @return the first difference, or null when there is none
   */
  static String difference(Document expected, Document actual, Set<String> mixed) {
    String doctype = doctypeDifference(expected.getDoctype(), actual.getDoctype());
    if (doctype != null) {
      return doctype;
    }
    String prolog = childrenDifference("/", topLevel(expected), topLevel(actual), mixed);
    if (prolog != null) {
      return prolog;
    }
    return elementDifference("", expected.getDocumentElement(), actual.getDocumentElement(), mixed);
  }

  private static List<String> topLevel(Document document) {
    List<String> result = new ArrayList<>();
    for (Node child = document.getFirstChild(); child != null; child = child.getNextSibling()) {
      if (child.getNodeType() == Node.COMMENT_NODE
          || child.getNodeType() == Node.PROCESSING_INSTRUCTION_NODE) {
        result.add(describe(child));
      } else if (child.getNodeType() == Node.ELEMENT_NODE) {
        result.add("<root>");
      }
    }
    return result;
  }

  private static String childrenDifference(
      String path, List<String> a, List<String> b, Set<String> mixed) {
    return a.equals(b) ? null : path + ": expected " + a + " but was " + b;
  }

  private static String doctypeDifference(DocumentType a, DocumentType b) {
    String left = a == null ? null : a.getName() + " " + a.getPublicId() + " " + a.getSystemId();
    String right = b == null ? null : b.getName() + " " + b.getPublicId() + " " + b.getSystemId();
    return Objects.equals(left, right) ? null : "DOCTYPE: expected " + left + " but was " + right;
  }

  private static String elementDifference(String path, Element a, Element b, Set<String> mixed) {
    String here = path + "/" + a.getLocalName();
    if (!Objects.equals(a.getNamespaceURI(), b.getNamespaceURI())
        || !Objects.equals(a.getLocalName(), b.getLocalName())) {
      return here + ": element " + name(a) + " became " + name(b);
    }
    if (!attributes(a).equals(attributes(b))) {
      return here + ": attributes " + attributes(a) + " became " + attributes(b);
    }
    boolean keepWhitespace =
        mixed.contains(
            "{"
                + (a.getNamespaceURI() == null ? "" : a.getNamespaceURI())
                + "}"
                + a.getLocalName());
    List<Node> left = children(a, keepWhitespace);
    List<Node> right = children(b, keepWhitespace);
    if (left.size() != right.size()) {
      return here + ": children " + describeAll(left) + " became " + describeAll(right);
    }
    for (int i = 0; i < left.size(); i++) {
      Node x = left.get(i);
      Node y = right.get(i);
      if (x.getNodeType() != y.getNodeType()) {
        return here + ": child " + i + " " + describe(x) + " became " + describe(y);
      }
      if (x.getNodeType() == Node.ELEMENT_NODE) {
        String inner = elementDifference(here, (Element) x, (Element) y, mixed);
        if (inner != null) {
          return inner;
        }
      } else if (!describe(x).equals(describe(y))) {
        return here + ": child " + i + " " + describe(x) + " became " + describe(y);
      }
    }
    return null;
  }

  private static String name(Element e) {
    return "{" + e.getNamespaceURI() + "}" + e.getLocalName();
  }

  private static Map<String, String> attributes(Element e) {
    Map<String, String> result = new TreeMap<>();
    NamedNodeMap attributes = e.getAttributes();
    for (int i = 0; i < attributes.getLength(); i++) {
      Node attribute = attributes.item(i);
      if ("http://www.w3.org/2000/xmlns/".equals(attribute.getNamespaceURI())) {
        continue;
      }
      String key =
          (attribute.getNamespaceURI() == null ? "" : "{" + attribute.getNamespaceURI() + "}")
              + (attribute.getLocalName() == null
                  ? attribute.getNodeName()
                  : attribute.getLocalName());
      result.put(key, attribute.getNodeValue());
    }
    return result;
  }

  /** The children that count: adjacent text joined; whitespace-only text dropped unless kept. */
  private static List<Node> children(Element e, boolean keepWhitespace) {
    List<Node> result = new ArrayList<>();
    StringBuilder text = null;
    for (Node child = e.getFirstChild(); child != null; child = child.getNextSibling()) {
      short type = child.getNodeType();
      if (type == Node.TEXT_NODE || type == Node.CDATA_SECTION_NODE) {
        if (text == null) {
          text = new StringBuilder();
        }
        text.append(child.getNodeValue());
        continue;
      }
      addText(result, e.getOwnerDocument(), text, keepWhitespace);
      text = null;
      if (type == Node.ELEMENT_NODE
          || type == Node.COMMENT_NODE
          || type == Node.PROCESSING_INSTRUCTION_NODE) {
        result.add(child);
      }
    }
    addText(result, e.getOwnerDocument(), text, keepWhitespace);
    return result;
  }

  private static void addText(List<Node> result, Document owner, StringBuilder text, boolean keep) {
    if (text != null && (keep || !text.toString().trim().isEmpty())) {
      result.add(owner.createTextNode(text.toString()));
    }
  }

  private static String describeAll(List<Node> nodes) {
    List<String> result = new ArrayList<>();
    for (Node node : nodes) {
      result.add(describe(node));
    }
    return result.toString();
  }

  private static String describe(Node node) {
    switch (node.getNodeType()) {
      case Node.ELEMENT_NODE:
        return "<" + node.getLocalName() + ">";
      case Node.TEXT_NODE:
        return "'" + node.getNodeValue().replace("\n", "\\n") + "'";
      case Node.COMMENT_NODE:
        return "<!--" + node.getNodeValue() + "-->";
      default:
        return "<?" + node.getNodeName() + " " + node.getNodeValue() + "?>";
    }
  }
}
