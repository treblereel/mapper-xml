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

package org.treblereel.gwt.xml.mapper.api.deser;

import java.util.Collection;
import java.util.function.Supplier;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializerParameters;
import org.treblereel.gwt.xml.mapper.api.exception.XMLDeserializationException;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;

/**
 * Deserializes a whitespace-separated value into a collection, for a property annotated with
 * {@code @XmlList}. Each item is read by the deserializer of the item type, as for an attribute.
 *
 * @param <T> the item type
 * @param <C> the collection type
 */
public class XmlListXMLDeserializer<T, C extends Collection<T>> extends XMLDeserializer<C> {

  private final XMLDeserializer<T> itemDeserializer;
  private final Supplier<C> collectionFactory;

  private XmlListXMLDeserializer(
      XMLDeserializer<T> itemDeserializer, Supplier<C> collectionFactory) {
    this.itemDeserializer = itemDeserializer;
    this.collectionFactory = collectionFactory;
  }

  public static <T, C extends Collection<T>> XmlListXMLDeserializer<T, C> newInstance(
      XMLDeserializer<T> itemDeserializer, Supplier<C> collectionFactory) {
    return new XmlListXMLDeserializer<>(itemDeserializer, collectionFactory);
  }

  @Override
  protected C doDeserialize(
      XMLReader reader, XMLDeserializationContext ctx, XMLDeserializerParameters params)
      throws XMLStreamException {
    String value = reader.nextString();
    return split(value == null ? "" : value, ctx, params);
  }

  @Override
  public C deserialize(
      String value, XMLDeserializationContext ctx, XMLDeserializerParameters params)
      throws XMLDeserializationException {
    return value == null ? null : split(value, ctx, params);
  }

  private C split(String value, XMLDeserializationContext ctx, XMLDeserializerParameters params) {
    C result = collectionFactory.get();
    for (String token : value.trim().split("\\s+")) {
      if (!token.isEmpty()) {
        result.add(itemDeserializer.deserialize(token, ctx, params));
      }
    }
    return result;
  }
}
