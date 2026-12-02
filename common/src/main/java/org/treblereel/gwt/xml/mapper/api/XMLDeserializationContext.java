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
package org.treblereel.gwt.xml.mapper.api;

import java.util.function.Consumer;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.exception.XMLDeserializationException;
import org.treblereel.gwt.xml.mapper.api.stream.XMLIterator;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;

/**
 * XMLDeserializationContext interface.
 *
 * @author vegegoku
 * @version $Id: $Id
 */
public interface XMLDeserializationContext extends XMLMappingContext {

  /**
   * isFailOnUnknownProperties.
   *
   * @return a boolean.
   */
  boolean isFailOnUnknownProperties();

  /**
   * isAcceptSingleValueAsArray.
   *
   * @return a boolean.
   */
  boolean isAcceptSingleValueAsArray();

  /**
   * isUseSafeEval.
   *
   * @return a boolean.
   */
  boolean isUseSafeEval();

  /**
   * isReadUnknownEnumValuesAsNull.
   *
   * @return a boolean.
   */
  boolean isReadUnknownEnumValuesAsNull();

  /**
   * isUseBrowserTimezone.
   *
   * @return a boolean.
   */
  boolean isUseBrowserTimezone();

  boolean isReadDateAsTimestamps();

  /**
   * newXMLReader.
   *
   * @param input a {@link String} object.
   * @return a {@link XMLReader} object.
   */
  XMLReader newXMLReader(String input) throws XMLStreamException;

  XMLIterator iterator();

  /**
   * traceError.
   *
   * @param message a {@link String} object.
   * @return a {@link XMLDeserializationException} object.
   */
  XMLDeserializationException traceError(String message) throws XMLStreamException;

  /**
   * traceError.
   *
   * @param message a {@link String} object.
   * @param reader a {@link XMLReader} object.
   * @return a {@link XMLDeserializationException} object.
   */
  XMLDeserializationException traceError(String message, XMLReader reader)
      throws XMLStreamException;

  /**
   * traceError.
   *
   * @param cause a {@link RuntimeException} object.
   * @return a {@link RuntimeException} object.
   */
  RuntimeException traceError(RuntimeException cause);

  /**
   * traceError.
   *
   * @param cause a {@link RuntimeException} object.
   * @param reader a {@link XMLReader} object.
   * @return a {@link RuntimeException} object.
   */
  RuntimeException traceError(RuntimeException cause, XMLReader reader) throws XMLStreamException;

  /**
   * defaultParameters.
   *
   * @return a {@link XMLDeserializerParameters} object.
   */
  XMLDeserializerParameters defaultParameters();

  /**
   * Records the object identified by an {@code @XmlID} value, so that {@code @XmlIDREF} references
   * to it can be resolved.
   *
   * @param id the identifier
   * @param instance the identified object
   */
  void addId(String id, Object instance);

  /**
   * Records an {@code @XmlIDREF} reference, resolved by {@link #resolveIdReferences()} once the
   * whole document is read, since a reference may come before the object it points to.
   *
   * @param id the identifier referenced
   * @param resolver receives the referenced object; it is not called if no object has the id
   */
  void addIdReference(String id, Consumer<Object> resolver);

  /** Resolves the references recorded by {@link #addIdReference} and forgets all identifiers. */
  void resolveIdReferences();
}
