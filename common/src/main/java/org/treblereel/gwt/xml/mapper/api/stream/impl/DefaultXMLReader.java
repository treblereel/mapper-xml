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
import javax.xml.namespace.QName;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.GwtIncompatible;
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
   * Skips whitespace-only text between tags, which is indentation rather than content. The one
   * exception is whitespace that makes up the whole content of an element, which is kept. This
   * matches what {@link JsNativeXMLReader} does in the browser.
   *
   * @param previous the event the reader was on before moving to the current one
   */
  @GwtIncompatible
  private void skipIgnorableWhitespace(int previous) throws XMLStreamException {
    StringBuilder whitespace = null;
    while (isWhitespaceText()) {
      if (whitespace == null) {
        whitespace = new StringBuilder();
      }
      whitespace.append(reader.getText());
      reader.next();
    }
    if (whitespace != null
        && previous == XMLStreamConstants.START_ELEMENT
        && reader.getEventType() == XMLStreamConstants.END_ELEMENT) {
      pendingWhitespace = whitespace.toString();
    }
  }

  @GwtIncompatible
  private boolean isWhitespaceText() {
    int event = reader.getEventType();
    return (event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.SPACE)
        && reader.isWhiteSpace();
  }

  @GwtIncompatible
  private String text() {
    return pendingWhitespace != null ? pendingWhitespace : reader.getText();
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
    skipIgnorableWhitespace(previous);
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
  public String getAttributeType(int index) {
    return reader.getAttributeType(index);
  }
}
