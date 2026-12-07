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

package org.treblereel.gwt.xml.mapper.api.deser.bean;

import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;

/**
 * Deserializes a bean's property
 *
 * @author Nicolas Morel
 * @version $Id: $
 */
public abstract class BeanPropertyDeserializer<T, V>
    extends HasDeserializerAndParameters<V, XMLDeserializer<V>> {

  /**
   * Returns the key an attribute property is registered under in a bean's map of property
   * deserializers. Attributes get their own keys so that an attribute and a child element with the
   * same local name do not replace each other.
   *
   * @param name the local name of the attribute
   * @return the key for the attribute
   */
  /** The key of the {@code @XmlAnyAttribute} property, which takes the attributes left over. */
  public static final String ANY_ATTRIBUTE_KEY = "@*";

  /**
   * The key of the {@code @XmlAnyElement} property, which holds the child elements no other
   * property maps, as {@link org.treblereel.gwt.xml.mapper.api.XmlFragment}s.
   */
  public static final String ANY_ELEMENT_KEY = "<*>";

  public static String attributeKey(String name) {
    return "@" + name;
  }

  private boolean cdata = false;

  public BeanPropertyDeserializer() {}

  public BeanPropertyDeserializer(boolean cdata) {
    this.cdata = cdata;
  }

  /**
   * Deserializes the property defined for this instance.
   *
   * @param reader reader
   * @param bean bean to set the deserialized property to
   * @param ctx context of the deserialization process
   */
  public void deserialize(XMLReader reader, T bean, XMLDeserializationContext ctx)
      throws XMLStreamException {
    V value = deserialize(reader, ctx);
    if (value == null && getDefaultValue() != null) {
      // the element is present but empty: it takes the default value, as in JAXB
      value = deserialize(getDefaultValue(), ctx);
    }
    if (value != null) {
      setValue(bean, value, ctx);
    }
  }

  /**
   * Returns the value of an element of this property that is present but empty, set with {@code
   * XmlElement(defaultValue)}. A missing element does not take it.
   *
   * @return the default value, or null if there is none
   */
  protected String getDefaultValue() {
    return null;
  }

  /**
   * setValue
   *
   * @param bean a T object.
   * @param value a V object.
   * @param ctx a {@link XMLDeserializationContext} object.
   */
  public abstract void setValue(T bean, V value, XMLDeserializationContext ctx);

  /**
   * Returns the name of the property, the key of its entries in an {@code ElementOrder}: the same
   * name its serializer has.
   *
   * @return the property name, or null if it is not known
   */
  public String getPropertyName() {
    return null;
  }

  public void deserialize(String value, T bean, XMLDeserializationContext ctx) {
    setValue(bean, deserialize(value, ctx), ctx);
  }

  protected boolean isAttribute() {
    return false;
  }
}
