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
import elemental2.dom.Element;
import elemental2.dom.Node;
import elemental2.dom.NodeList;
import jsinterop.annotations.JsPackage;
import jsinterop.annotations.JsType;

/**
 * Finds the error that the parser of the browser reports for a document that is not well-formed.
 *
 * <p>{@code DOMParser.parseFromString} never throws: it puts a {@code parsererror} element into the
 * document instead. Chrome and Safari insert it into what was parsed, Firefox replaces the whole
 * document with it, and each uses a namespace of its own. That namespace is learned once, by
 * parsing a document that is not well-formed, so that only the element of the parser is taken for
 * an error and not one of the document that happens to have the same name.
 */
final class ParserError {

  private static final String NAME = "parsererror";

  private static String namespace;

  private ParserError() {}

  /**
   * @return the message of the parser if {@code doc} is not well-formed, {@code null} otherwise
   */
  static String find(Document doc) {
    NodeList<Element> found = doc.getElementsByTagNameNS(namespace(), NAME);
    if (found.length == 0) {
      return null;
    }
    String message = message(found.item(0)).trim();
    return message.isEmpty() ? "not well-formed" : message;
  }

  private static String namespace() {
    if (namespace == null) {
      Document probe = new DOMParser().parseFromString("<", "text/xml");
      NodeList<Element> found = probe.getElementsByTagName(NAME);
      String ns = found.length == 0 ? null : found.item(0).namespaceURI;
      namespace = ns == null ? "" : ns;
    }
    return namespace;
  }

  /**
   * The message without what the browser adds around it: Chrome and Safari put it in a {@code div}
   * between two headings, Firefox in text followed by a {@code sourcetext} element.
   */
  private static String message(Element error) {
    StringBuilder text = new StringBuilder();
    for (int i = 0; i < error.childNodes.getLength(); i++) {
      Node child = error.childNodes.item(i);
      if (child.nodeType == Node.ELEMENT_NODE && "div".equals(child.nodeName.toLowerCase())) {
        return child.textContent;
      }
      if (child.nodeType == Node.TEXT_NODE) {
        text.append(child.textContent);
      }
    }
    return text.length() > 0 ? text.toString() : error.textContent;
  }

  @JsType(isNative = true, name = "DOMParser", namespace = JsPackage.GLOBAL)
  private static class DOMParser {
    public native Document parseFromString(String contents, String mimeType);
  }
}
