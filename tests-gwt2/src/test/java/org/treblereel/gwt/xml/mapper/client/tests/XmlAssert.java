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

package org.treblereel.gwt.xml.mapper.client.tests;

import elemental2.dom.Attr;
import elemental2.dom.Document;
import elemental2.dom.Element;
import elemental2.dom.Node;
import java.util.Map;
import java.util.TreeMap;
import jsinterop.annotations.JsPackage;
import jsinterop.annotations.JsType;
import junit.framework.Assert;

/**
 * Compares XML documents by what they mean rather than by their text: element and attribute names
 * with their namespaces, attribute values, text and the order of child elements. Namespace
 * declarations, attribute order and the form of empty elements are left out, since the DOM
 * serializers of browsers, HtmlUnit among them, write them differently.
 */
public final class XmlAssert {

  private static final String XMLNS = "http://www.w3.org/2000/xmlns/";

  private XmlAssert() {}

  public static void assertXmlEquals(String expected, String actual) {
    Assert.assertEquals(
        "expected: <" + expected + ">, actual: <" + actual + ">",
        canonical(expected),
        canonical(actual));
  }

  private static String canonical(String xml) {
    Document document = new DOMParser().parseFromString(xml, "application/xml");
    StringBuilder result = new StringBuilder();
    append(document.documentElement, result);
    return result.toString();
  }

  private static void append(Element element, StringBuilder result) {
    result.append('<').append(name(element.namespaceURI, element.localName));
    Map<String, String> attributes = new TreeMap<>();
    for (int i = 0; i < element.attributes.length; i++) {
      Attr attribute = element.attributes.getAt(i);
      if (XMLNS.equals(attribute.namespaceURI)
          || "xmlns".equals(attribute.name)
          || attribute.name.startsWith("xmlns:")) {
        continue;
      }
      attributes.put(name(attribute.namespaceURI, attribute.localName), attribute.value);
    }
    for (Map.Entry<String, String> attribute : attributes.entrySet()) {
      result.append(' ').append(attribute.getKey()).append("=\"").append(attribute.getValue());
      result.append('"');
    }
    result.append('>');
    StringBuilder text = new StringBuilder();
    StringBuilder children = new StringBuilder();
    for (int i = 0; i < element.childNodes.length; i++) {
      Node child = element.childNodes.getAt(i);
      if (child.nodeType == Node.ELEMENT_NODE) {
        append((Element) child, children);
      } else if (child.nodeType == Node.TEXT_NODE || child.nodeType == Node.CDATA_SECTION_NODE) {
        text.append(child.nodeValue);
      }
    }
    result.append(text.toString().trim()).append(children).append("</>");
  }

  @JsType(isNative = true, name = "DOMParser", namespace = JsPackage.GLOBAL)
  private static class DOMParser {

    public native Document parseFromString(String contents, String mimeType);
  }

  private static String name(String namespace, String localName) {
    return namespace == null || namespace.isEmpty() ? localName : "{" + namespace + "}" + localName;
  }
}
