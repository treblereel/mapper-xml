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

import org.treblereel.gwt.xml.mapper.api.XMLDeserializationContext;

/**
 * Base implementation of {@link org.treblereel.gwt.xml.mapper.api.XMLDeserializer} for beans
 * created before their properties are read: the properties are set on the bean itself.
 *
 * @author Nicolas Morel
 * @version $Id: $
 */
public abstract class AbstractBeanXMLDeserializer<T>
    extends AbstractBuilderBeanXMLDeserializer<T, T> {

  @Override
  protected final T build(T bean, XMLDeserializationContext ctx) {
    return bean;
  }

  /** {@inheritDoc} */
  @Override
  public AbstractBeanXMLDeserializer<T> getDeserializer() {
    return this;
  }
}
