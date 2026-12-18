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
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.XMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLSerializer;
import org.treblereel.gwt.xml.mapper.api.XMLSerializerParameters;
import org.treblereel.gwt.xml.mapper.api.XmlFragment;
import org.treblereel.gwt.xml.mapper.api.exception.XMLSerializationException;
import org.treblereel.gwt.xml.mapper.api.stream.XMLWriter;

/**
 * Writes the value of an {@code @XmlAnyElement} property: an {@link XmlFragment}, or a collection
 * of them, as raw markup. Null items are skipped.
 */
public class XmlAnyElementXMLSerializer extends XMLSerializer<Object> {

  /**
   * @return a serializer; it keeps no state of its own between calls
   */
  public static XmlAnyElementXMLSerializer getInstance() {
    return new XmlAnyElementXMLSerializer();
  }

  @Override
  protected void doSerialize(
      XMLWriter writer, Object value, XMLSerializationContext ctx, XMLSerializerParameters params)
      throws XMLStreamException {
    if (value instanceof Collection) {
      for (Object item : (Collection<?>) value) {
        write(writer, item, propertyName);
      }
    } else {
      write(writer, value, propertyName);
    }
  }

  /**
   * Writes one fragment.
   *
   * @throws XMLSerializationException if the item is not a well-formed fragment
   */
  public static void write(XMLWriter writer, Object item, String propertyName)
      throws XMLStreamException {
    if (item == null) {
      return;
    }
    if (item instanceof String) {
      // text that the schema allows nowhere, kept in its place
      writer.writeCharacters((String) item);
      return;
    }
    if (!(item instanceof XmlFragment)) {
      throw new XMLSerializationException(
          "The @XmlAnyElement property '"
              + propertyName
              + "' holds a "
              + item.getClass()
              + ", not an XmlFragment");
    }
    try {
      writer.writeRaw(((XmlFragment) item).getXml());
    } catch (XMLStreamException e) {
      throw new XMLSerializationException(
          "The @XmlAnyElement property '" + propertyName + "' holds a malformed fragment", e);
    }
  }
}
