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
// @formatter:off
/*
 * Copyright (C) 2010 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.treblereel.gwt.xml.mapper.api.stream.impl;

import java.io.StringReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.xml.namespace.QName;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.GwtIncompatible;
import org.treblereel.gwt.xml.mapper.api.MiscNode;
import org.treblereel.gwt.xml.mapper.api.utils.NumberUtils;

public class DefaultXMLReader extends JsNativeXMLReader {

  @GwtIncompatible private final javax.xml.stream.XMLStreamReader reader;

  private String input;

  /**
   * Whitespace-only text that is the whole content of an element, such as {@code <a> </a>}. It is
   * held back while the underlying reader has already moved on to the closing tag, and reported as
   * the current CHARACTERS event until the next call to {@link #next()}.
   */
  @GwtIncompatible private String pendingWhitespace;

  @GwtIncompatible private boolean preserveWhitespace;
  @GwtIncompatible private boolean collectMisc;
  @GwtIncompatible private List<MiscNode> misc = new ArrayList<>();
  @GwtIncompatible private MiscNode doctype;

  @GwtIncompatible
  private final com.ctc.wstx.stax.WstxInputFactory xmlInputFactory =
      new com.ctc.wstx.stax.WstxInputFactory();

  /**
   * Creates a new instance that reads a JSON-encoded stream from {@code in}.
   *
   * @param in a {@link String} object.
   */
  @GwtIncompatible
  public DefaultXMLReader(String in) throws XMLStreamException {

    xmlInputFactory.setProperty(org.codehaus.stax2.XMLInputFactory2.SUPPORT_DTD, false);
    // Report each run of text as one event: by default Woodstox splits long text into several
    // CHARACTERS events, and the deserializers only read the first one.
    xmlInputFactory.setProperty(
        com.ctc.wstx.api.WstxInputProperties.P_MIN_TEXT_SEGMENT, Integer.MAX_VALUE);

    if (in == null) {
      throw new NullPointerException("in == null");
    }
    this.input = in;

    if (xmlInputFactory == null) {
      throw new NullPointerException("xmlInputFactory == null");
    }

    reader = xmlInputFactory.createXMLStreamReader(new StringReader(input));
  }

  /**
   * Skips what is not content: comments, processing instructions and the {@code DOCTYPE} (queued or
   * remembered), and whitespace-only text between tags, which is indentation rather than content
   * unless whitespace is being preserved. The one exception is whitespace that makes up the whole
   * content of an element, which is kept. This matches what {@link JsNativeXMLReader} does in the
   * browser.
   *
   * @param previous the event the reader was on before moving to the current one
   */
  @GwtIncompatible
  private void skipNonContent(int previous) throws XMLStreamException {
    StringBuilder whitespace = null;
    while (true) {
      int event = reader.getEventType();
      if (event == XMLStreamConstants.COMMENT) {
        if (collectMisc) {
          misc.add(MiscNode.comment(reader.getText()));
        }
      } else if (event == XMLStreamConstants.PROCESSING_INSTRUCTION) {
        if (collectMisc) {
          misc.add(MiscNode.processingInstruction(reader.getPITarget(), reader.getPIData()));
        }
      } else if (event == XMLStreamConstants.DTD) {
        doctype = readDoctype();
        if (collectMisc && doctype != null) {
          misc.add(doctype);
        }
      } else if (!preserveWhitespace && isWhitespaceText()) {
        if (whitespace == null) {
          whitespace = new StringBuilder();
        }
        whitespace.append(reader.getText());
      } else {
        break;
      }
      reader.next();
    }
    if (whitespace != null
        && previous == XMLStreamConstants.START_ELEMENT
        && reader.getEventType() == XMLStreamConstants.END_ELEMENT) {
      pendingWhitespace = whitespace.toString();
    }
  }

  @GwtIncompatible
  private MiscNode readDoctype() throws XMLStreamException {
    org.codehaus.stax2.DTDInfo info = ((org.codehaus.stax2.XMLStreamReader2) reader).getDTDInfo();
    if (info == null) {
      return null;
    }
    String subset = info.getDTDInternalSubset();
    return MiscNode.doctype(
        info.getDTDRootName(),
        info.getDTDPublicId(),
        info.getDTDSystemId(),
        subset == null || subset.trim().isEmpty() ? null : subset);
  }

  @GwtIncompatible
  private boolean isWhitespaceText() {
    int event = reader.getEventType();
    return (event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.SPACE)
        && reader.isWhiteSpace();
  }

  @GwtIncompatible
  private String text() {
    return pendingWhitespace != null ? pendingWhitespace : decode(reader.getText());
  }

  @Override
  @GwtIncompatible
  public List<org.treblereel.gwt.xml.mapper.api.ElementOrder.TextPart> getTextParts() {
    int event = peek();
    if (references == null
        || pendingWhitespace != null
        || (event != XMLStreamConstants.CHARACTERS && event != XMLStreamConstants.CDATA)) {
      return null;
    }
    return references.parts(reader.getText(), event == XMLStreamConstants.CDATA);
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public boolean hasNext() throws XMLStreamException {
    try {
      return pendingWhitespace != null || reader.hasNext();
    } catch (javax.xml.stream.XMLStreamException e) {
      throw new XMLStreamException(e);
    }
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public int peek() {
    if (pendingWhitespace != null) {
      return XMLStreamConstants.CHARACTERS;
    }
    return reader.getEventType();
  }

  @Override
  @GwtIncompatible
  public QName peekNodeName() throws XMLStreamException {
    return reader.getName();
  }

  @Override
  @GwtIncompatible
  public String rowValue() throws XMLStreamException {
    return text();
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public String nextString() throws XMLStreamException {
    if (peek() == XMLStreamConstants.START_ELEMENT) {
      next();
    }

    if (peek() == XMLStreamConstants.END_ELEMENT) {
      return null;
    }
    return text();
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public boolean nextBoolean() throws XMLStreamException {
    String value = nextString();
    if (value == null) {
      return false;
    }
    return Boolean.valueOf(value);
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public double nextDouble() throws XMLStreamException {
    String value = nextString();
    if (value == null) {
      return 0;
    }
    return Double.valueOf(value);
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public long nextLong() throws XMLStreamException {
    String value = nextString();
    if (value == null) {
      return 0;
    }
    return Long.valueOf(value);
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public int nextInt() throws XMLStreamException {
    String value = nextString();
    if (value == null) {
      return 0;
    }
    return Integer.valueOf(value);
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public void close() throws XMLStreamException {
    reader.close();
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public void skipValue() throws XMLStreamException {
    next();
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public String nextValue() {
    return text();
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public String getInput() throws XMLStreamException {
    return input;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public Number nextNumber() throws XMLStreamException {
    return NumberUtils.toNumber(nextString());
  }

  @Override
  @GwtIncompatible
  public void next() throws XMLStreamException {
    if (pendingWhitespace != null) {
      // The underlying reader is already on the event that follows the held-back whitespace.
      pendingWhitespace = null;
      return;
    }
    int previous = reader.getEventType();
    reader.next();
    skipNonContent(previous);
  }

  @Override
  @GwtIncompatible
  public void setPreserveWhitespace(boolean preserve) {
    this.preserveWhitespace = preserve;
  }

  @Override
  @GwtIncompatible
  public boolean isPreserveWhitespace() {
    return preserveWhitespace;
  }

  @Override
  @GwtIncompatible
  public void setCollectMisc(boolean collect) {
    this.collectMisc = collect;
  }

  @Override
  @GwtIncompatible
  public List<MiscNode> drainMisc() {
    if (misc.isEmpty()) {
      return Collections.emptyList();
    }
    List<MiscNode> result = misc;
    misc = new ArrayList<>();
    return result;
  }

  @Override
  @GwtIncompatible
  public MiscNode getDoctype() {
    return doctype;
  }

  @Override
  @GwtIncompatible
  public String nextFragment() throws XMLStreamException {
    if (peek() != XMLStreamConstants.START_ELEMENT) {
      throw new XMLStreamException("nextFragment() must be called on a start element");
    }
    try {
      StringBuilder markup = new StringBuilder();
      Deque<Map<String, String>> scopes = new ArrayDeque<>();
      Deque<String> names = new ArrayDeque<>();
      boolean open = startTag(markup, scopes, names);
      while (!names.isEmpty()) {
        reader.next();
        int event = reader.getEventType();
        if (event == XMLStreamConstants.START_ELEMENT) {
          closeStartTag(markup, open);
          open = startTag(markup, scopes, names);
          continue;
        }
        if (event == XMLStreamConstants.END_ELEMENT) {
          if (open) {
            markup.append("/>");
          } else {
            markup.append("</").append(names.peek()).append('>');
          }
          open = false;
          names.pop();
          scopes.pop();
          continue;
        }
        closeStartTag(markup, open);
        open = false;
        if (event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.SPACE) {
          escape(markup, decode(reader.getText()), false);
        } else if (event == XMLStreamConstants.CDATA) {
          markup.append("<![CDATA[").append(reader.getText()).append("]]>");
        } else if (event == XMLStreamConstants.COMMENT) {
          markup.append("<!--").append(reader.getText()).append("-->");
        } else if (event == XMLStreamConstants.PROCESSING_INSTRUCTION) {
          String data = reader.getPIData();
          markup.append("<?").append(reader.getPITarget());
          if (data != null && !data.isEmpty()) {
            markup.append(' ').append(data);
          }
          markup.append("?>");
        } else if (event == XMLStreamConstants.ENTITY_REFERENCE) {
          markup.append('&').append(reader.getLocalName()).append(';');
        }
      }
      return markup.toString();
    } catch (javax.xml.stream.XMLStreamException e) {
      throw new XMLStreamException(e);
    }
  }

  /**
   * Writes the start tag the reader is on, without its closing {@code >}, declaring the namespaces
   * it uses that are not declared inside the fragment yet.
   *
   * @return true, the start tag is open
   */
  @GwtIncompatible
  private boolean startTag(
      StringBuilder markup, Deque<Map<String, String>> scopes, Deque<String> names) {
    Map<String, String> declared = new LinkedHashMap<>();
    for (int i = 0; i < reader.getNamespaceCount(); i++) {
      declared.put(
          nullToEmpty(reader.getNamespacePrefix(i)), nullToEmpty(reader.getNamespaceURI(i)));
    }
    Map<String, String> needed = new LinkedHashMap<>();
    require(
        needed,
        declared,
        scopes,
        nullToEmpty(reader.getPrefix()),
        nullToEmpty(reader.getNamespaceURI()));
    for (int i = 0; i < reader.getAttributeCount(); i++) {
      String prefix = nullToEmpty(reader.getAttributePrefix(i));
      if (!prefix.isEmpty()) {
        require(needed, declared, scopes, prefix, nullToEmpty(reader.getAttributeNamespace(i)));
      }
    }
    String name = qualified(reader.getPrefix(), reader.getLocalName());
    markup.append('<').append(name);
    Map<String, String> scope = new HashMap<>(declared);
    scope.putAll(needed);
    for (Map.Entry<String, String> entry : declared.entrySet()) {
      declaration(markup, entry.getKey(), entry.getValue());
    }
    for (Map.Entry<String, String> entry : needed.entrySet()) {
      declaration(markup, entry.getKey(), entry.getValue());
    }
    for (int i = 0; i < reader.getAttributeCount(); i++) {
      markup
          .append(' ')
          .append(qualified(reader.getAttributePrefix(i), reader.getAttributeLocalName(i)))
          .append("=\"");
      escape(markup, reader.getAttributeValue(i), true);
      markup.append('"');
    }
    scopes.push(scope);
    names.push(name);
    return true;
  }

  @GwtIncompatible
  private static void require(
      Map<String, String> needed,
      Map<String, String> declared,
      Deque<Map<String, String>> scopes,
      String prefix,
      String namespace) {
    if (declared.containsKey(prefix) || needed.containsKey(prefix)) {
      return;
    }
    for (Map<String, String> scope : scopes) {
      if (scope.containsKey(prefix)) {
        if (!scope.get(prefix).equals(namespace)) {
          needed.put(prefix, namespace);
        }
        return;
      }
    }
    if (!prefix.isEmpty() || !namespace.isEmpty()) {
      needed.put(prefix, namespace);
    }
  }

  @GwtIncompatible
  private static void declaration(StringBuilder markup, String prefix, String namespace) {
    markup.append(prefix.isEmpty() ? " xmlns" : " xmlns:" + prefix).append("=\"");
    escape(markup, namespace, true);
    markup.append('"');
  }

  @GwtIncompatible
  private static void closeStartTag(StringBuilder markup, boolean open) {
    if (open) {
      markup.append('>');
    }
  }

  @GwtIncompatible
  private static String qualified(String prefix, String localName) {
    return prefix == null || prefix.isEmpty() ? localName : prefix + ':' + localName;
  }

  @GwtIncompatible
  private static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }

  @GwtIncompatible
  private static void escape(StringBuilder markup, String value, boolean attribute) {
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c == '&') {
        markup.append("&amp;");
      } else if (c == '<') {
        markup.append("&lt;");
      } else if (c == '>' && !attribute) {
        markup.append("&gt;");
      } else if (c == '"' && attribute) {
        markup.append("&quot;");
      } else {
        markup.append(c);
      }
    }
  }

  @Override
  @GwtIncompatible
  public int getAttributeCount() {
    if (pendingWhitespace != null) {
      return 0;
    }
    return reader.getAttributeCount();
  }

  @Override
  @GwtIncompatible
  public QName getAttributeName(int index) {
    return reader.getAttributeName(index);
  }

  @Override
  @GwtIncompatible
  public String getAttributeValue(int index) {
    return reader.getAttributeValue(index);
  }

  @Override
  @GwtIncompatible
  public Map<String, String> getNamespaceDeclarations() {
    Map<String, String> result = new LinkedHashMap<>();
    if (pendingWhitespace != null || reader.getEventType() != XMLStreamConstants.START_ELEMENT) {
      return result;
    }
    for (int i = 0; i < reader.getNamespaceCount(); i++) {
      result.put(nullToEmpty(reader.getNamespacePrefix(i)), nullToEmpty(reader.getNamespaceURI(i)));
    }
    return result;
  }

  @Override
  @GwtIncompatible
  public String getAttributeType(int index) {
    return reader.getAttributeType(index);
  }
}
