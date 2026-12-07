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

import java.util.function.Function;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.XMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLSerializer;
import org.treblereel.gwt.xml.mapper.api.XMLSerializerParameters;
import org.treblereel.gwt.xml.mapper.api.stream.XMLWriter;

/**
 * Serializes an object referenced with {@code @XmlIDREF} as its {@code @XmlID} value, the text of
 * an element or an attribute, instead of the object itself.
 *
 * @param <T> the type of the referenced object
 */
public class XmlIdRefXMLSerializer<T> extends XMLSerializer<T> {

  private final Function<T, Object> id;

  public XmlIdRefXMLSerializer(Function<T, Object> id) {
    this.id = id;
  }

  @Override
  protected void doSerialize(
      XMLWriter writer, T value, XMLSerializationContext ctx, XMLSerializerParameters params)
      throws XMLStreamException {
    Object identifier = id.apply(value);
    if (identifier == null) {
      return;
    }
    if (isAttribute) {
      writeAttribute(writer, String.valueOf(identifier));
    } else {
      writeValue(writer, String.valueOf(identifier));
    }
  }
}
