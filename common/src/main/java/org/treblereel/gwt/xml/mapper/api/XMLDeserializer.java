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

package org.treblereel.gwt.xml.mapper.api;

import java.util.function.Function;
import java.util.function.Supplier;
import javax.xml.namespace.QName;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.exception.XMLDeserializationException;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;

/**
 * Base class for all the deserializer. It handles null values and exceptions. The rest is delegated
 * to implementations.
 *
 * @author Nicolas Morel
 * @version $Id: $
 */
public abstract class XMLDeserializer<T> {

  private final QName xsiType = new QName("http://www.w3.org/2001/XMLSchema-instance", "type");
  protected Function<XMLReader, String> xsiTypeChooser = this::getXsiType;
  protected Function<XMLReader, String> xsiTagChooser = this::getTag;
  protected Function<XMLReader, XMLReader> nextTag = this::nextTag;

  private Inheritance type = Inheritance.NONE;
  protected boolean isWrapCollections = false;
  protected Supplier<Function<XMLReader, String>> inheritanceChooser =
      () -> {
        if (type.equals(Inheritance.TAG)) {
          return xsiTagChooser;
        } else {
          return xsiTypeChooser;
        }
      };

  public T deserialize(
      String value, XMLDeserializationContext ctx, XMLDeserializerParameters params)
      throws XMLDeserializationException {
    throw new UnsupportedOperationException();
  }

  /**
   * Deserializes a XML input into an object.
   *
   * @param reader {@link XMLReader} used to read the JSON input
   * @param ctx Context for the full deserialization process
   * @return the deserialized object
   * @throws XMLDeserializationException if an error occurs during the deserialization
   */
  public T deserialize(XMLReader reader, XMLDeserializationContext ctx)
      throws XMLDeserializationException, XMLStreamException {
    return deserialize(reader, ctx, ctx.defaultParameters());
  }

  /**
   * Deserializes a JSON input into an object.
   *
   * @param reader {@link XMLReader} used to read the JSON input
   * @param ctx Context for the full deserialization process
   * @param params Parameters for this deserialization
   * @return the deserialized object
   * @throws XMLDeserializationException if an error occurs during the deserialization
   */
  public T deserialize(
      XMLReader reader, XMLDeserializationContext ctx, XMLDeserializerParameters params)
      throws XMLDeserializationException, XMLStreamException {
    return doDeserialize(reader, ctx, params);
  }

  /**
   * Deserializes a non-null JSON input into an object.
   *
   * @param reader {@link XMLReader} used to read the JSON input
   * @param ctx Context for the full deserialization process
   * @param params Parameters for this deserialization
   * @return the deserialized object
   */
  protected abstract T doDeserialize(
      XMLReader reader, XMLDeserializationContext ctx, XMLDeserializerParameters params)
      throws XMLStreamException;

  protected String getXsiType(XMLReader reader) {
    for (int i = 0; i < reader.getAttributeCount(); i++) {
      if (reader.getAttributeName(i).equals(xsiType)) {
        return reader.getAttributeValue(i);
      }
    }
    return "";
  }

  private XMLReader nextTag(XMLReader xmlReader) {
    try {
      xmlReader.next();
      return xmlReader;
    } catch (XMLStreamException e) {
      throw new XMLDeserializationException(e);
    }
  }

  /**
   * @return the tag of the element the reader is on, {@code {namespace}local} when it is in a
   *     namespace, else its local name
   */
  public static String tagOf(XMLReader reader) throws XMLStreamException {
    QName name = reader.peekNodeName();
    String namespace = name.getNamespaceURI();
    return namespace == null || namespace.isEmpty()
        ? name.getLocalPart()
        : "{" + namespace + "}" + name.getLocalPart();
  }

  /**
   * @param tag a tag as {@link #getTag} reports it
   * @return the element part, {@code {namespace}local} or {@code local}
   */
  public static String elementOfTag(String tag) {
    int hash = xsiTypeSeparator(tag);
    return hash < 0 ? tag : tag.substring(0, hash);
  }

  /** The # before the xsi:type: after the namespace, which may itself contain a #. */
  private static int xsiTypeSeparator(String tag) {
    return tag.indexOf('#', tag.lastIndexOf('}') + 1);
  }

  /**
   * @param tag a tag as {@link #getTag} reports it
   * @return the local name of the element
   */
  public static String localOfTag(String tag) {
    String element = elementOfTag(tag);
    return element.substring(element.indexOf('}') + 1);
  }

  /**
   * @param tag a tag as {@link #getTag} reports it
   * @return the {@code xsi:type} of the element, or null
   */
  public static String xsiTypeOfTag(String tag) {
    int hash = xsiTypeSeparator(tag);
    return hash < 0 ? null : tag.substring(hash + 1);
  }

  /**
   * The tag that picks an element choice: {@link #tagOf}, followed by {@code #} and the {@code
   * xsi:type} when the element has one, so that a subtype of an alternative can be read.
   */
  protected String getTag(XMLReader reader) {
    try {
      return choiceTagOf(reader);
    } catch (XMLStreamException e) {
      throw new XMLDeserializationException(e);
    }
  }

  /**
   * @return the tag that picks an element choice for the element the reader is on: {@link #tagOf},
   *     followed by {@code #} and its {@code xsi:type} when it has one
   */
  public static String choiceTagOf(XMLReader reader) throws XMLStreamException {
    String type = null;
    for (int i = 0; i < reader.getAttributeCount(); i++) {
      QName name = reader.getAttributeName(i);
      if ("type".equals(name.getLocalPart())
          && "http://www.w3.org/2001/XMLSchema-instance".equals(name.getNamespaceURI())) {
        type = reader.getAttributeValue(i);
      }
    }
    return type == null || type.isEmpty() ? tagOf(reader) : tagOf(reader) + "#" + type;
  }

  public XMLDeserializer<T> setInheritanceType(Inheritance type) {
    this.type = type;
    return this;
  }

  public XMLDeserializer<T> setUnWrapCollections() {
    // this.isWrapCollections = false;
    return this;
  }

  /**
   * Tells whether an empty text is a value of this type, as it is for a string, rather than no
   * value: an attribute {@code a=""} then keeps its empty value.
   *
   * @return true if an empty text is deserialized; false by default
   */
  public boolean acceptsEmpty() {
    return false;
  }
}
