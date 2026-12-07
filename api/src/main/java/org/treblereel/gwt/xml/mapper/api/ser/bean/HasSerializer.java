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

package org.treblereel.gwt.xml.mapper.api.ser.bean;

import org.treblereel.gwt.xml.mapper.api.XMLSerializer;

/**
 * Lazy initialize a {@link XMLSerializer}
 *
 * @author Nicolas Morel
 * @version $Id: $
 */
public abstract class HasSerializer<V, S extends XMLSerializer<V>> {

  private S serializer;
  private Class serializerClass;

  /**
   * The serializer for a value of a class: made again when the class differs from the last one, as
   * a polymorphic property picks its serializer by the class of its value.
   *
   * @return a S object.
   */
  protected S getSerializer(Class value) {
    if (null == serializer || (value != null && value != serializerClass)) {
      serializer = (S) newSerializer(value);
      serializerClass = value;
    }
    return serializer;
  }

  /**
   * newSerializer
   *
   * @return a {@link XMLSerializer} object.
   */
  protected abstract XMLSerializer<?> newSerializer(Class value);
}
