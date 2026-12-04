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
package org.treblereel.gwt.xml.mapper.api.ser;

import java.util.Collection;
import java.util.function.Function;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.XMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLSerializer;
import org.treblereel.gwt.xml.mapper.api.XMLSerializerParameters;
import org.treblereel.gwt.xml.mapper.api.XmlFragment;
import org.treblereel.gwt.xml.mapper.api.exception.XMLSerializationException;
import org.treblereel.gwt.xml.mapper.api.stream.XMLWriter;

/**
 * Writes the items of a mixed-content list ({@code @XmlMixed}) into the element of the bean that
 * holds it: a {@code String} as text, any other item as the element of its alternative. Pretty
 * print adds nothing inside. Null items are skipped.
 */
public class MixedContentXMLSerializer extends XMLSerializer<Collection<?>> {

  private final Function<Class, XMLSerializer<?>> alternatives;

  protected MixedContentXMLSerializer(
      Function<Class, XMLSerializer<?>> alternatives, String propertyName) {
    this.alternatives = alternatives;
    this.propertyName = propertyName;
  }

  /**
   * @param alternatives the serializer for the class of an item, or null when it has none
   * @param propertyName the name of the property
   * @return a new serializer
   */
  public static MixedContentXMLSerializer newInstance(
      Function<Class, XMLSerializer<?>> alternatives, String propertyName) {
    return new MixedContentXMLSerializer(alternatives, propertyName);
  }

  @Override
  protected void doSerialize(
      XMLWriter writer,
      Collection<?> values,
      XMLSerializationContext ctx,
      XMLSerializerParameters params)
      throws XMLStreamException {
    writer.beginVerbatim();
    try {
      for (Object item : values) {
        writeItem(writer, item, ctx, params);
      }
    } finally {
      writer.endVerbatim();
    }
  }

  /** Writes one item of the list. */
  protected void writeItem(
      XMLWriter writer, Object item, XMLSerializationContext ctx, XMLSerializerParameters params)
      throws XMLStreamException {
    if (item == null) {
      return;
    }
    if (item instanceof String) {
      writer.writeCharacters((String) item);
      return;
    }
    if (item instanceof XmlFragment) {
      XmlAnyElementXMLSerializer.write(writer, item, propertyName);
      return;
    }
    XMLSerializer<Object> serializer = (XMLSerializer<Object>) alternatives.apply(item.getClass());
    if (serializer == null) {
      throw new XMLSerializationException(
          "No element of the mixed property '"
              + propertyName
              + "' is mapped to "
              + item.getClass());
    }
    serializer.setParent(parent).serialize(writer, item, ctx, params);
  }
}
