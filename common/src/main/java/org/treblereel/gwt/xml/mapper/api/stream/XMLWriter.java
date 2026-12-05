/*
 * Copyright 2013 Nicolas Morel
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

import java.util.List;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.MiscNode;

/**
 * XMLWriter interface.
 *
 * @author nicolasmorel
 * @version $Id: $
 */
public interface XMLWriter {

  /**
   * getSerializeNulls
   *
   * @return a boolean.
   */
  boolean getSerializeNulls();

  /**
   * Sets whether object members are serialized when their value is null. This has no impact on
   * array elements. The default is true.
   *
   * @param serializeNulls a boolean.
   */
  void setSerializeNulls(boolean serializeNulls);

  /**
   * Begins encoding a new array. Each call to this method must be paired with a call to {@link
   * #endArray}.
   *
   * @return this writer.
   */
  XMLWriter beginArray() throws XMLStreamException;

  /**
   * Ends encoding the current array.
   *
   * @return this writer.
   */
  XMLWriter endArray() throws XMLStreamException;

  /**
   * Begins encoding a new object. Each call to this method must be paired with a call to {@link
   * #endObject}.
   *
   * @return this writer.
   */
  XMLWriter beginObject(String name) throws XMLStreamException;

  XMLWriter beginObject(String namespace, String name) throws XMLStreamException;

  XMLWriter beginObject(String prefix, String namespace, String name) throws XMLStreamException;

  /**
   * Ends encoding the current object.
   *
   * @return this writer.
   */
  XMLWriter endObject() throws XMLStreamException;

  /**
   * Encodes the property name.
   *
   * @param name the name of the forthcoming value. May not be null.
   * @return this writer.
   */
  XMLWriter name(String name) throws XMLStreamException;

  /**
   * Encodes the property name without escaping it.
   *
   * @param name the name of the forthcoming value. May not be null.
   * @return this writer.
   */
  XMLWriter unescapeName(String name) throws XMLStreamException;

  /**
   * Encodes {@code value}.
   *
   * @param value the literal string value, or null to encode a null literal.
   * @return this writer.
   */
  XMLWriter value(String value) throws XMLStreamException;

  /**
   * Encodes {@code value} without escaping it.
   *
   * @param value the literal string value, or null to encode a null literal.
   * @return this writer.
   */
  XMLWriter unescapeValue(String value) throws XMLStreamException;

  /**
   * Encodes {@code null}.
   *
   * @return this writer.
   */
  XMLWriter nullValue() throws XMLStreamException;

  /**
   * Turns pretty print on with the given indentation, or off with null.
   *
   * @param indent the string written for each level of indentation, or null
   */
  void setIndent(String indent);

  /**
   * Encodes {@code null} as an empty element marked with {@code xsi:nil="true"}, as Jakarta XML
   * Binding does for a nillable element.
   *
   * @return this writer.
   */
  XMLWriter nilValue() throws XMLStreamException;

  /**
   * Encodes {@code value}.
   *
   * @param value a boolean.
   * @return this writer.
   */
  XMLWriter value(boolean value) throws XMLStreamException;

  /**
   * Encodes {@code value}.
   *
   * @param value a finite value. May not be {@link java.lang.Double#isNaN() NaNs} or {@link
   *     java.lang.Double#isInfinite() infinities}.
   * @return this writer.
   */
  XMLWriter value(double value) throws XMLStreamException;

  /**
   * Encodes {@code value}.
   *
   * @param value a long.
   * @return this writer.
   */
  XMLWriter value(long value) throws XMLStreamException;

  /**
   * Encodes {@code value}.
   *
   * @param value a finite value. May not be {@link java.lang.Double#isNaN() NaNs} or {@link
   *     java.lang.Double#isInfinite() infinities}.
   * @return this writer.
   */
  XMLWriter value(Number value) throws XMLStreamException;

  /**
   * Ensures all buffered data is written to the underlying {@link java.lang.StringBuilder} and
   * flushes that writer.
   */
  void flush() throws XMLStreamException;

  /** Flushes and closes this writer and the underlying {@link java.lang.StringBuilder}. */
  void close() throws XMLStreamException;

  /**
   * getOutput
   *
   * @return the output when the serialization is over
   */
  String getOutput();

  void writeDefaultNamespace(String namespace) throws XMLStreamException;

  /**
   * @return the default namespace in scope at the current position, the empty string when there is
   *     none
   */
  String inScopeDefaultNamespace();

  void writeNamespace(String prefix, String namespace) throws XMLStreamException;

  /**
   * @param prefix a prefix
   * @return the namespace the prefix is bound to at the current position, or null
   */
  String inScopeNamespace(String prefix);

  /**
   * @param namespace a namespace
   * @return a prefix bound to it at the current position, the innermost first, or null
   */
  String inScopePrefix(String namespace);

  void endNs();

  void writeCData(String value) throws XMLStreamException;

  void writeCharacters(String value) throws XMLStreamException;

  void writeAttribute(String propertyName, String value) throws XMLStreamException;

  void writeSchemaLocation(String s, String schemaLocation) throws XMLStreamException;

  void writeTargetNamespace(String targetNamespace) throws XMLStreamException;

  /**
   * Writes a comment.
   *
   * @param text the text of the comment, without {@code <!--} and {@code -->}
   */
  void writeComment(String text) throws XMLStreamException;

  /**
   * Writes a processing instruction.
   *
   * @param target its target
   * @param data its data, possibly empty or null
   */
  void writeProcessingInstruction(String target, String data) throws XMLStreamException;

  /**
   * Writes a {@code DOCTYPE}, before the root element.
   *
   * @param doctype a node of kind {@link MiscNode.Kind#DOCTYPE}
   */
  void writeDoctype(MiscNode doctype) throws XMLStreamException;

  /**
   * Writes markup as it is, as a child of the innermost open element.
   *
   * @param markup one well-formed element
   * @throws XMLStreamException if the markup is not one well-formed element
   */
  void writeRaw(String markup) throws XMLStreamException;

  /**
   * Starts a part of the output that pretty print leaves alone: no line breaks or indentation are
   * added until the matching {@link #endVerbatim()}. Calls nest.
   */
  void beginVerbatim();

  /** Ends a part started by {@link #beginVerbatim()}. */
  void endVerbatim();

  /**
   * While on, the text of the elements written, and {@link #writeCharacters(String)}, become CDATA
   * sections; a text that is empty or contains the end of a section is still written as text.
   *
   * @param textAsCData true to switch it on
   */
  void setTextAsCData(boolean textAsCData);

  /**
   * While set, a text written as the text of an element, or with {@link #writeCharacters(String)},
   * that equals these pieces joined is written as them, CDATA sections and references included;
   * another text is written as one CDATA section if every piece was one, else as text.
   *
   * @param parts the pieces the text was read from, or null to stop
   */
  void setTextParts(List<org.treblereel.gwt.xml.mapper.api.ElementOrder.TextPart> parts);

  /**
   * Writes an entity or character reference as it is.
   *
   * @param reference the reference, such as {@code &nbsp;} or {@code &#160;}
   */
  void writeReference(String reference) throws XMLStreamException;
}
