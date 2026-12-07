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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.exception.XMLSerializationException;
import org.treblereel.gwt.xml.mapper.api.stream.XMLWriter;
import org.treblereel.gwt.xml.mapper.api.utils.Pair;

/**
 * Base class for all the serializer. It handles null values and exceptions. The rest is delegated
 * to implementations.
 *
 * @author Nicolas Morel
 * @version $Id: $Id
 */
public abstract class XMLSerializer<T> {

  /** The namespace of the {@code xml} prefix ({@code xml:lang}, {@code xml:space}). */
  public static final String XML_NAMESPACE = "http://www.w3.org/XML/1998/namespace";

  /** The namespace of the {@code xsi} attributes ({@code xsi:type}, {@code xsi:nil}). */
  public static final String XSI_NAMESPACE = "http://www.w3.org/2001/XMLSchema-instance";

  protected String propertyName;

  protected PropertyType type = PropertyType.COMMON;

  protected boolean isAttribute = false;

  protected XMLSerializer parent;

  private final Map<String, String> generatedPrefixes = new HashMap<>();
  protected String namespace;
  private boolean namespaceFixed;

  protected String prefix;

  protected List<String> xsiType = new ArrayList<>();

  protected Inheritance inheritanceType = Inheritance.NONE;

  protected Map<String, String> namespaces = new LinkedHashMap<>();

  public XMLSerializer<T> setPropertyName(String propertyName) {
    if (!inheritanceType.equals(Inheritance.TAG)) {
      this.propertyName = propertyName;
    }
    return this;
  }

  public XMLSerializer<T> setPropertyType(PropertyType type) {
    this.type = type;
    return this;
  }

  public XMLSerializer<T> isAttribute(boolean isAttribute) {
    this.isAttribute = isAttribute;
    return this;
  }

  public XMLSerializer<T> setPrefix(String prefix) {
    this.prefix = prefix;
    return this;
  }

  public XMLSerializer setParent(XMLSerializer parent) {
    this.parent = parent;
    return this;
  }

  /**
   * Serializes an object into XML output.
   *
   * @param writer {@link XMLWriter} used to write the serialized XML
   * @param value Object to serialize
   * @param ctx Context for the full serialization process
   * @throws XMLSerializationException if an error occurs during the serialization
   */
  public void serialize(XMLWriter writer, T value, XMLSerializationContext ctx)
      throws XMLSerializationException, XMLStreamException {
    serialize(writer, value, ctx, ctx.defaultParameters());
  }

  /**
   * Serializes an object into XML output.
   *
   * @param writer {@link XMLWriter} used to write the serialized XML
   * @param value Object to serialize
   * @param ctx Context for the full serialization process
   * @param params Parameters for this serialization
   * @throws XMLSerializationException if an error occurs during the serialization
   */
  public void serialize(
      XMLWriter writer, T value, XMLSerializationContext ctx, XMLSerializerParameters params)
      throws XMLSerializationException, XMLStreamException {
    serialize(writer, value, ctx, params, false);
  }

  /**
   * Serializes an object into XML output.
   *
   * @param writer {@link XMLWriter} used to write the serialized XML
   * @param value Object to serialize
   * @param ctx Context for the full serialization process
   * @param params Parameters for this serialization
   * @param isMapValue indicate if you're serializing a Map value
   * @throws XMLSerializationException if an error occurs during the serialization
   */
  public void serialize(
      XMLWriter writer,
      T value,
      XMLSerializationContext ctx,
      XMLSerializerParameters params,
      boolean isMapValue)
      throws XMLSerializationException, XMLStreamException {
    if (null == value) {
      if (ctx.isSerializeNulls() || (isMapValue && ctx.isWriteNullMapValues())) {
        serializeNullValue(writer, ctx, params);
      }
    } else {
      doSerialize(writer, value, ctx, params);
    }
  }

  /**
   * Serialize the null value. This method allows children to override the default behaviour.
   *
   * @param writer {@link XMLWriter} used to write the serialized XML
   * @param ctx Context for the full serialization process
   * @param params Parameters for this serialization
   */
  protected void serializeNullValue(
      XMLWriter writer, XMLSerializationContext ctx, XMLSerializerParameters params)
      throws XMLStreamException {
    if (isAttribute) {
      writer.writeAttribute(propertyName, "");
    } else {
      writer.nullValue();
    }
  }

  /**
   * Serializes a non-null object into XML output.
   *
   * @param writer {@link XMLWriter} used to write the serialized XML
   * @param value Object to serialize
   * @param ctx Context for the full serialization process
   * @param params Parameters for this serialization
   */
  protected abstract void doSerialize(
      XMLWriter writer, T value, XMLSerializationContext ctx, XMLSerializerParameters params)
      throws XMLStreamException;

  protected void writeNamespace(XMLWriter writer, String prefix) throws XMLStreamException {
    writeNamespace(writer, prefix, null);
  }

  /**
   * Writes the namespace declarations of the element just started.
   *
   * @param writer the writer
   * @param prefix the prefix of the element
   * @param recorded the declarations the element had when it was read, written instead of the
   *     prefixes of {@code @XmlNs} and the schema location; null when nothing was recorded
   */
  protected void writeNamespace(XMLWriter writer, String prefix, Map<String, String> recorded)
      throws XMLStreamException {
    Optional<String> defaultNamespace = getDefaultNamespace();
    if (prefix != null && defaultNamespace.isPresent()) {
      writer.writeDefaultNamespace(defaultNamespace.get());
    } else if (getNamespace() != null) {
      writer.writeDefaultNamespace(getNamespace());
    }

    if (recorded != null) {
      // as read; a prefix of @XmlNs that is used is declared where it is used
      for (Map.Entry<String, String> entry : recorded.entrySet()) {
        if (!entry.getKey().isEmpty()
            && !entry.getValue().equals(writer.inScopeNamespace(entry.getKey()))) {
          writer.writeNamespace(entry.getKey(), entry.getValue());
        }
      }
    } else if (!namespaces.isEmpty()) {
      for (Map.Entry<String, String> entry : namespaces.entrySet()) {
        if (!entry.getKey().equals("")
            && lookupNamespace(entry.getKey(), entry.getValue())
            && !entry.getValue().equals(writer.inScopeNamespace(entry.getKey()))) {
          writer.writeNamespace(entry.getKey(), entry.getValue());
        }
      }
    }

    if (recorded == null) {
      writeSchemaLocation(writer);
    }
    writeTargetNamespace(writer);
    writer.endNs();
  }

  /**
   * @param prefix the prefix chosen for the element, from {@code @XmlNs}
   * @return whether the default namespace the element declares is its own namespace, so that the
   *     prefix is not needed
   */
  protected boolean declaresOwnNamespaceAsDefault(String prefix) {
    if (getNamespace() == null) {
      return false;
    }
    Optional<String> defaultNamespace = getDefaultNamespace();
    return prefix == null
        || !defaultNamespace.isPresent()
        || defaultNamespace.get().equals(getNamespace());
  }

  private Optional<String> getDefaultNamespace() {
    if (!namespaces.isEmpty()) {
      return namespaces.entrySet().stream()
          .filter(entry -> entry.getKey().equals(""))
          .findFirst()
          .map(pair -> pair.getValue());
    }
    return Optional.empty();
  }

  public String getNamespace() {
    return null;
  }

  public XMLSerializer<T> setNamespace(String namespace) {
    if (!namespaceFixed) {
      this.namespace = namespace;
    }
    return this;
  }

  /**
   * Sets a namespace that the enclosing property does not override, as for an entry of {@code
   * XmlElements} with its own namespace.
   *
   * @param namespace the namespace of the element
   * @return this serializer
   */
  public XMLSerializer<T> fixNamespace(String namespace) {
    this.namespace = namespace;
    this.namespaceFixed = true;
    return this;
  }

  private void writeSchemaLocation(XMLWriter writer) throws XMLStreamException {
    if (getSchemaLocation() != null) {
      writer.writeSchemaLocation("xsi:schemaLocation", getSchemaLocation());
    }
  }

  private void writeTargetNamespace(XMLWriter writer) throws XMLStreamException {
    if (getTargetNamespace() != null) {
      writer.writeTargetNamespace(getTargetNamespace().value);
    }
  }

  protected String getSchemaLocation() {
    return null;
  }

  protected Pair<String, String> getTargetNamespace() {
    return null;
  }

  public XMLSerializer<T> addNamespace(String prefix, String namespace) {
    namespaces.put(prefix, namespace);
    return this;
  }

  protected String getPrefix(String namespace) {
    String prefix = null;
    if (parent != null) {
      prefix = parent.getPrefix(namespace);
    }
    if (prefix != null) {
      return prefix;
    }

    if (namespace != null && !namespaces.isEmpty()) {
      for (Map.Entry<String, String> entry : namespaces.entrySet()) {
        if (!entry.getKey().equals("") && entry.getValue().equals(namespace)) {
          prefix = entry.getKey();
        }
      }
    }
    return prefix;
  }

  private boolean _lookupNamespace(String namespace) {
    boolean result = false;
    if (parent != null) {
      result = parent._lookupNamespace(namespace);
    }
    if (result) {
      return true;
    } else {
      return namespace.equals(getNamespace());
    }
  }

  protected boolean lookupNamespace(String namespace) {
    if (parent == null) {
      return true;
    }
    return !parent._lookupNamespace(namespace);
  }

  protected boolean lookupNamespace(String prefix, String namespace) {
    if (parent == null) {
      return true;
    }
    return !parent._lookupNamespace(prefix, namespace);
  }

  private boolean _lookupNamespace(String prefix, String namespace) {
    boolean result = false;
    if (parent != null) {
      result = parent._lookupNamespace(prefix, namespace);
    }
    if (result) {
      return true;
    } else {
      return namespaces.containsKey(prefix) && namespaces.get(prefix).equals(namespace);
    }
  }

  protected String getXmlRootElement() {
    return null;
  }

  public XMLSerializer<T> setType(String value, Inheritance type) {
    if (Inheritance.XSI.equals(type)) {
      xsiType.add(value);
    } else if (Inheritance.TAG.equals(type)) {
      propertyName = value;
    }
    inheritanceType = type;
    return this;
  }

  /**
   * Declares a prefix on the element just started unless it is already bound to the namespace
   * there.
   */
  protected static void declarePrefix(XMLWriter writer, String prefix, String namespace)
      throws XMLStreamException {
    if (prefix != null
        && !prefix.isEmpty()
        && namespace != null
        && !namespace.equals(writer.inScopeNamespace(prefix))) {
      writer.writeNamespace(prefix, namespace);
    }
  }

  /**
   * The prefix for an attribute in a namespace: the one of {@code @XmlNs}, else one bound to the
   * namespace at the current position, else a generated one. The caller declares it.
   */
  protected String attributePrefix(XMLWriter writer, String namespace) {
    String prefix = getPrefix(namespace);
    if (prefix == null) {
      prefix = writer.inScopePrefix(namespace);
    }
    return prefix != null ? prefix : generatedPrefix(namespace);
  }

  protected void writeAttribute(XMLWriter writer, String value) throws XMLStreamException {
    if (namespace != null && !namespace.isEmpty()) {
      // an attribute is in a namespace only through a prefix
      if (XML_NAMESPACE.equals(namespace)) {
        // the xml prefix is bound by definition and must not be declared
        writer.writeAttribute("xml:" + propertyName, value);
        return;
      }
      String prefix = attributePrefix(writer, namespace);
      declarePrefix(writer, prefix, namespace);
      writer.writeAttribute(prefix + ":" + propertyName, value);
    } else {
      writer.writeAttribute(propertyName, value);
    }
  }

  /**
   * Returns a prefix for a namespace that no {@code @XmlNs} declares, as JAXB does: {@code ns1},
   * {@code ns2}... The same namespace gets the same prefix within a document.
   */
  protected String generatedPrefix(String namespace) {
    XMLSerializer<?> root = this;
    while (root.parent != null) {
      root = root.parent;
    }
    String prefix = root.generatedPrefixes.get(namespace);
    if (prefix == null) {
      prefix = "ns" + (root.generatedPrefixes.size() + 1);
      root.generatedPrefixes.put(namespace, prefix);
    }
    return prefix;
  }

  /**
   * Starts an element in a namespace, as Jakarta XML Binding writes it: without a declaration when
   * the namespace is already the default one in scope, with a prefix when {@code @XmlNs} declares
   * one, or else with a default namespace declaration, {@code xmlns=""} for no namespace.
   *
   * @param writer the writer
   * @param name the local name of the element
   * @param elementNamespace the namespace of the element, or null to inherit the default one
   */
  protected void beginElement(XMLWriter writer, String name, String elementNamespace)
      throws XMLStreamException {
    if (elementNamespace == null || elementNamespace.equals(writer.inScopeDefaultNamespace())) {
      writer.beginObject(name);
      return;
    }
    String prefix = elementNamespace.isEmpty() ? null : getPrefix(elementNamespace);
    if (prefix != null) {
      writer.beginObject(prefix, elementNamespace, name);
      declarePrefix(writer, prefix, elementNamespace);
    } else {
      writer.beginObject(elementNamespace, name);
    }
  }

  protected void beginObject(XMLWriter writer) throws XMLStreamException {
    if (type.equals(PropertyType.XML_VALUE)) {
      return;
    }
    beginElement(writer, propertyName, namespace);
  }

  protected void writeValue(XMLWriter writer, String value) throws XMLStreamException {
    if (type.equals(PropertyType.XML_VALUE)) {
      writer.writeCharacters(value);
      return;
    }
    if (namespace == null || namespace.equals(writer.inScopeDefaultNamespace())) {
      writer.value(value);
    } else {
      beginElement(writer, propertyName, namespace);
      writer.writeCharacters(value);
      writer.endObject();
    }
  }

  /**
   * isEmpty.
   *
   * @param value the value
   * @return true if the value is empty
   */
  protected boolean isEmpty(T value) {
    return null == value;
  }
}
