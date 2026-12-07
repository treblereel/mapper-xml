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
 * Copyright 2014 Nicolas Morel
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

import java.util.List;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.GwtIncompatible;
import org.treblereel.gwt.xml.mapper.api.MiscNode;

/**
 * DefaultXMLWriter class.
 *
 * @author nicolasmorel
 * @version $Id: $
 */
public class DefaultXMLWriter extends JsNativeXMLWriter {

  /** The output data, containing at most one top-level array or object. */
  @GwtIncompatible private final javax.xml.stream.XMLStreamWriter out;

  @GwtIncompatible private final java.io.StringWriter sw = new java.io.StringWriter();

  @GwtIncompatible private boolean serializeNulls = true;
  @GwtIncompatible private boolean writeDefaultNamespace = true;
  @GwtIncompatible private int objCounter = 0;
  @GwtIncompatible private boolean documentStarted;
  @GwtIncompatible private boolean documentEnded;

  @GwtIncompatible
  private com.ctc.wstx.stax.WstxOutputFactory xmlOutputFactory =
      new com.ctc.wstx.stax.WstxOutputFactory();

  /**
   * Creates a new instance that writes a XML-encoded stream to {@code out}.
   *
   * @param out a {@link StringBuilder} object.
   */
  @GwtIncompatible
  public DefaultXMLWriter() throws XMLStreamException {
    this.out = xmlOutputFactory.createXMLStreamWriter(sw);
  }

  /**
   * {@inheritDoc}
   *
   * <p>Returns true if object members are serialized when their value is null. This has no impact
   * on array elements. The default is true.
   */
  @Override
  @GwtIncompatible
  public final boolean getSerializeNulls() {
    return serializeNulls;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public final void setSerializeNulls(boolean serializeNulls) {
    this.serializeNulls = serializeNulls;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter beginArray() throws XMLStreamException {
    whitespace(whitespaceBeforeChild());
    out.writeStartElement(deferredName);
    enterElement(null);
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter endArray() throws XMLStreamException {
    whitespace(whitespaceBeforeEnd());
    out.writeEndElement();
    exitElement();
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter beginObject(String name) throws XMLStreamException {
    if (objCounter == 0 && !documentStarted) {
      out.writeStartDocument();
      documentStarted = true;
      if (isPrettyPrint()) {
        out.writeCharacters("\n");
      }
    } else if (objCounter == 0 && isPrettyPrint()) {
      out.writeCharacters("\n");
    }
    whitespace(whitespaceBeforeChild());
    out.writeStartElement(name);
    objCounter++;
    enterElement(null);
    return this;
  }

  @Override
  @GwtIncompatible
  public DefaultXMLWriter beginObject(String namespace, String name) throws XMLStreamException {
    if (objCounter == 0 && !documentStarted) {
      out.writeStartDocument();
      documentStarted = true;
      if (isPrettyPrint()) {
        out.writeCharacters("\n");
      }
    } else if (objCounter == 0 && isPrettyPrint()) {
      out.writeCharacters("\n");
    }
    whitespace(whitespaceBeforeChild());
    out.writeStartElement(name);
    out.writeAttribute("xmlns", namespace);

    objCounter++;
    enterElement(namespace);
    return this;
  }

  @Override
  @GwtIncompatible
  public DefaultXMLWriter beginObject(String prefix, String namespace, String name)
      throws XMLStreamException {
    if (objCounter == 0 && !documentStarted) {
      out.writeStartDocument();
      documentStarted = true;
      if (isPrettyPrint()) {
        out.writeCharacters("\n");
      }
    } else if (objCounter == 0 && isPrettyPrint()) {
      out.writeCharacters("\n");
    }
    whitespace(whitespaceBeforeChild());
    out.setPrefix(prefix, namespace);
    out.writeStartElement(namespace, name);
    objCounter++;
    enterElement(null);
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter endObject() throws XMLStreamException {
    whitespace(whitespaceBeforeEnd());
    out.writeEndElement();
    objCounter--;
    exitElement();
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter name(String name) {
    checkName(name);
    StringBuffer sb = new StringBuffer();
    sb.append('\"').append(name).append('\"');
    deferredName = sb.toString();
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter unescapeName(String name) {
    checkName(name);
    deferredName = name;
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter value(String value) throws XMLStreamException {
    if (value == null) {
      return nullValue();
    }
    string(value);
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter unescapeValue(String value) throws XMLStreamException {
    if (value == null) {
      return nullValue();
    }
    StringBuffer sb = new StringBuffer();
    sb.append('\"').append(value).append('\"');
    value(sb.toString());
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter nullValue() throws XMLStreamException {
    whitespace(whitespaceBeforeChild());
    out.writeEmptyElement(deferredName);
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter nilValue() throws XMLStreamException {
    whitespace(whitespaceBeforeChild());
    out.writeEmptyElement(deferredName);
    out.writeNamespace("xsi", XSI_NS);
    out.writeAttribute("xsi:nil", "true");
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter value(boolean value) throws XMLStreamException {
    value(value ? "true" : "false");
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter value(double value) throws XMLStreamException {
    if (Double.isNaN(value) || Double.isInfinite(value)) {
      throw new IllegalArgumentException("Numeric values must be finite, but was " + value);
    }
    value(Double.toString(value));
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter value(long value) throws XMLStreamException {
    value(Long.toString(value));
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public DefaultXMLWriter value(Number value) throws XMLStreamException {
    if (value == null) {
      whitespace(whitespaceBeforeChild());
      out.writeEmptyElement(deferredName);
      return this;
    }
    String string = value.toString();

    if (string.equals("-Infinity") || string.equals("Infinity") || string.equals("NaN")) {
      throw new IllegalArgumentException("Numeric values must be finite, but was " + value);
    }
    value(value.toString());
    return this;
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public void flush() throws XMLStreamException {
    out.flush();
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public void close() throws XMLStreamException {
    out.close();
  }

  /** {@inheritDoc} */
  @Override
  @GwtIncompatible
  public String getOutput() {
    // the document is ended only now: comments and processing instructions may follow the root
    if (documentStarted && !documentEnded) {
      try {
        out.writeEndDocument();
        out.flush();
      } catch (javax.xml.stream.XMLStreamException e) {
        throw new IllegalStateException(e);
      }
      documentEnded = true;
    }
    return sw.toString();
  }

  @Override
  @GwtIncompatible
  public void writeDefaultNamespace(String namespace) throws XMLStreamException {
    if (beginNs && writeDefaultNamespace) {
      out.writeDefaultNamespace(namespace);
      writeDefaultNamespace = false;
      declareDefaultNamespace(namespace);
    }
  }

  @Override
  @GwtIncompatible
  public void writeNamespace(String prefix, String namespace) throws XMLStreamException {
    declarePrefix(prefix, namespace);
    out.writeNamespace(prefix, namespace);
  }

  @Override
  @GwtIncompatible
  public void endNs() {
    beginNs = false;
  }

  @Override
  @GwtIncompatible
  public void writeCData(String value) throws XMLStreamException {
    out.writeCData(value);
  }

  @Override
  @GwtIncompatible
  public void writeCharacters(String value) throws XMLStreamException {
    if (textParts != null) {
      writeText(value);
      return;
    }
    if (isCData(value)) {
      out.writeCData(value);
      return;
    }
    out.writeCharacters(value);
  }

  @Override
  @GwtIncompatible
  public void setTextAsCData(boolean textAsCData) {
    super.setTextAsCData(textAsCData);
  }

  @Override
  @GwtIncompatible
  public void setTextParts(List<org.treblereel.gwt.xml.mapper.api.ElementOrder.TextPart> parts) {
    super.setTextParts(parts);
  }

  @Override
  @GwtIncompatible
  public void writeReference(String reference) throws XMLStreamException {
    out.writeEntityRef(reference.substring(1, reference.length() - 1));
  }

  /** Writes a text as the pieces it was read from, when it did not change. */
  @GwtIncompatible
  private void writeText(String value) throws XMLStreamException {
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
        out.writeCData(value);
      } else {
        out.writeCharacters(value);
      }
      return;
    }
    for (org.treblereel.gwt.xml.mapper.api.ElementOrder.TextPart part : textParts) {
      if (part.getReference() != null) {
        writeReference(part.getReference());
      } else if (part.isCData()) {
        out.writeCData(part.getText());
      } else {
        out.writeCharacters(part.getText());
      }
    }
  }

  @Override
  @GwtIncompatible
  public void writeAttribute(String propertyName, String value) throws XMLStreamException {
    if (propertyName != null && value != null) {
      out.writeAttribute(propertyName, value);
    }
  }

  @Override
  @GwtIncompatible
  public void writeSchemaLocation(String xsi, String schemaLocation) throws XMLStreamException {
    if (beginNs) {
      out.writeAttribute(xsi, schemaLocation);
    }
  }

  @Override
  @GwtIncompatible
  public void writeTargetNamespace(String targetNamespace) throws XMLStreamException {
    if (beginNs) {
      out.writeAttribute("targetNamespace", targetNamespace);
    }
  }

  @Override
  @GwtIncompatible
  public void writeComment(String text) throws XMLStreamException {
    beforeMisc();
    out.writeComment(text);
  }

  @Override
  @GwtIncompatible
  public void writeProcessingInstruction(String target, String data) throws XMLStreamException {
    beforeMisc();
    if (data == null || data.isEmpty()) {
      out.writeProcessingInstruction(target);
    } else {
      out.writeProcessingInstruction(target, data);
    }
  }

  @Override
  @GwtIncompatible
  public void writeDoctype(MiscNode doctype) throws XMLStreamException {
    beforeMisc();
    out.writeDTD(doctype.doctypeDeclaration());
  }

  @Override
  @GwtIncompatible
  public void writeRaw(String markup) throws XMLStreamException {
    checkWellFormed(markup);
    beforeMisc();
    // close a pending start tag before writing raw markup into the element
    out.writeCharacters("");
    ((org.codehaus.stax2.XMLStreamWriter2) out).writeRaw(markup);
  }

  @Override
  @GwtIncompatible
  public void beginVerbatim() {
    super.beginVerbatim();
  }

  @Override
  @GwtIncompatible
  public void endVerbatim() {
    super.endVerbatim();
  }

  /**
   * Before a comment, processing instruction, DOCTYPE or raw markup: the declaration, if no element
   * was started yet, else the whitespace of pretty print.
   */
  @GwtIncompatible
  private void beforeMisc() throws XMLStreamException {
    if (objCounter == 0) {
      if (!documentStarted) {
        out.writeStartDocument();
        documentStarted = true;
      }
      if (isPrettyPrint()) {
        out.writeCharacters("\n");
      }
      return;
    }
    whitespace(whitespaceBeforeChild());
  }

  /** Parses raw markup only to check it; never loads a DTD or an external entity. */
  @GwtIncompatible
  private static final com.ctc.wstx.stax.WstxInputFactory CHECK_FACTORY = checkFactory();

  @GwtIncompatible
  private static com.ctc.wstx.stax.WstxInputFactory checkFactory() {
    com.ctc.wstx.stax.WstxInputFactory factory = new com.ctc.wstx.stax.WstxInputFactory();
    factory.setProperty(org.codehaus.stax2.XMLInputFactory2.SUPPORT_DTD, false);
    factory.setProperty(org.codehaus.stax2.XMLInputFactory2.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
    return factory;
  }

  /**
   * Checks that raw markup is one element and nothing else: no declaration, DOCTYPE or siblings.
   */
  @GwtIncompatible
  private void checkWellFormed(String markup) throws XMLStreamException {
    XMLStreamException failure = new XMLStreamException("Not one well-formed element: " + markup);
    try {
      javax.xml.stream.XMLStreamReader check =
          CHECK_FACTORY.createXMLStreamReader(new java.io.StringReader(markup));
      if (check.getVersion() != null) {
        throw failure;
      }
      int elements = 0;
      int depth = 0;
      while (check.hasNext()) {
        int event = check.next();
        if (event == javax.xml.stream.XMLStreamConstants.START_ELEMENT) {
          if (depth == 0) {
            elements++;
          }
          depth++;
        } else if (event == javax.xml.stream.XMLStreamConstants.END_ELEMENT) {
          depth--;
        } else if (event == javax.xml.stream.XMLStreamConstants.DTD
            || (depth == 0 && event != javax.xml.stream.XMLStreamConstants.END_DOCUMENT)) {
          // anything outside the element
          throw failure;
        }
      }
      if (elements != 1) {
        throw failure;
      }
    } catch (javax.xml.stream.XMLStreamException e) {
      throw new XMLStreamException("Not one well-formed element: " + markup, e);
    }
  }

  /** Writes the whitespace of pretty print, if any. */
  @GwtIncompatible
  private void whitespace(String whitespace) throws XMLStreamException {
    if (whitespace != null) {
      out.writeCharacters(whitespace);
    }
  }

  @GwtIncompatible
  private void string(String value) throws XMLStreamException {
    if (value == null) {
      out.writeEmptyElement(deferredName);
    }
    whitespace(whitespaceBeforeChild());
    out.writeStartElement(deferredName);
    if (textParts != null) {
      writeText(value);
    } else if (isCData(value)) {
      out.writeCData(value);
    } else {
      out.writeCharacters(value);
    }
    out.writeEndElement();
  }

  @GwtIncompatible
  private void checkName(String name) {
    if (name == null) {
      throw new NullPointerException("name == null");
    }
  }
}
// @formatter:on
