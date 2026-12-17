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

package org.treblereel.gwt.xml.mapper.api.deser.bean;

import java.util.Collection;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;

/**
 * Deserializes a collection annotated with {@code @XmlIDREF}: the identifiers are read as strings
 * and each one is resolved to the object with that {@code @XmlID} once the whole document is read,
 * keeping their order. Identifiers that match no object are left out.
 *
 * @param <T> the bean type
 * @param <C> the collection type
 */
public abstract class IdRefsBeanPropertyDeserializer<T, C extends Collection>
    extends BeanPropertyDeserializer<T, C> {

  /**
   * @return a new, empty collection of the type of the property
   */
  protected abstract C newCollection();

  @Override
  @SuppressWarnings("unchecked")
  public void deserialize(XMLReader reader, T bean, XMLDeserializationContext ctx)
      throws XMLStreamException {
    Collection<?> ids = (Collection<?>) (Object) deserialize(reader, ctx);
    C result = newCollection();
    setValue(bean, result, ctx);
    if (ids != null) {
      for (Object id : ids) {
        if (id != null && !id.toString().trim().isEmpty()) {
          ctx.addIdReference(id.toString().trim(), target -> result.add(target));
        }
      }
    }
  }
}
