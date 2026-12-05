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

import java.util.Map;
import javax.xml.namespace.QName;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.XMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLSerializer;
import org.treblereel.gwt.xml.mapper.api.XMLSerializerParameters;
import org.treblereel.gwt.xml.mapper.api.stream.XMLWriter;

/**
 * Writes the attributes held by an {@code @XmlAnyAttribute} map. An attribute in a namespace uses
 * the prefix of {@code @XmlNs}, else the prefix of its name, else a generated one, declared on the
 * element.
 */
public class XmlAnyAttributeSerializer extends XMLSerializer<Map<QName, ?>> {

  private XmlAnyAttributeSerializer() {}

  public static XmlAnyAttributeSerializer getInstance() {
    return new XmlAnyAttributeSerializer();
  }

  @Override
  protected void doSerialize(
      XMLWriter writer,
      Map<QName, ?> value,
      XMLSerializationContext ctx,
      XMLSerializerParameters params)
      throws XMLStreamException {
    for (Map.Entry<QName, ?> attribute : value.entrySet()) {
      QName name = attribute.getKey();
      if (name == null || attribute.getValue() == null) {
        continue;
      }
      String text = String.valueOf(attribute.getValue());
      String namespace = name.getNamespaceURI();
      if (namespace == null || namespace.isEmpty()) {
        writer.writeAttribute(name.getLocalPart(), text);
        continue;
      }
      String prefix = getPrefix(namespace);
      if (prefix == null) {
        prefix = writer.inScopePrefix(namespace);
      }
      if (prefix == null) {
        prefix =
            name.getPrefix() != null && !name.getPrefix().isEmpty()
                ? name.getPrefix()
                : generatedPrefix(namespace);
      }
      declarePrefix(writer, prefix, namespace);
      writer.writeAttribute(prefix + ":" + name.getLocalPart(), text);
    }
  }
}
