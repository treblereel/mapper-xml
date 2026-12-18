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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.xml.namespace.QName;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;
import org.treblereel.gwt.xml.mapper.api.MapperContextProvider;
import org.treblereel.gwt.xml.mapper.api.MiscNode;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializerParameters;
import org.treblereel.gwt.xml.mapper.api.XmlFragment;
import org.treblereel.gwt.xml.mapper.api.deser.collection.BaseIterableXMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;

/**
 * Base implementation of {@link XMLDeserializer} for beans: the properties are read into a builder
 * of type {@code B}, which {@link #build} turns into the bean. For a class the builder is the bean
 * itself, see {@link AbstractBeanXMLDeserializer}.
 *
 * @param <T> the type of the bean
 * @param <B> the type the properties are read into
 * @author Nicolas Morel
 * @version $Id: $
 */
public abstract class AbstractBuilderBeanXMLDeserializer<T, B> extends XMLDeserializer<T>
    implements InternalDeserializer<T, AbstractBuilderBeanXMLDeserializer<T, B>> {

  private static final QName XSI_NIL =
      new QName("http://www.w3.org/2001/XMLSchema-instance", "nil");

  protected final InstanceBuilder<B> instanceBuilder;
  private final IdentityDeserializationInfo defaultIdentityInfo;
  private MapLike<BeanPropertyDeserializer<B, ?>> deserializers;

  /** Constructor for AbstractBuilderBeanXMLDeserializer. */
  protected AbstractBuilderBeanXMLDeserializer() {
    this.instanceBuilder = initInstanceBuilder();
    this.defaultIdentityInfo = initIdentityInfo();
  }

  /**
   * Initialize the {@link InstanceBuilder}. Returns null if the class isn't instantiable.
   *
   * @return a {@link InstanceBuilder} object.
   */
  protected InstanceBuilder<B> initInstanceBuilder() {
    return null;
  }

  /**
   * Initialize the {@link IdentityDeserializationInfo}.
   *
   * @return a {@link IdentityDeserializationInfo} object.
   */
  protected IdentityDeserializationInfo initIdentityInfo() {
    return null;
  }

  /** {@inheritDoc} */
  @Override
  public T doDeserialize(
      XMLReader reader, XMLDeserializationContext ctx, XMLDeserializerParameters params)
      throws XMLStreamException {
    deserializers = initDeserializers();
    // Processing the parameters. We fallback to default if parameter is not present.
    final IdentityDeserializationInfo identityInfo =
        null == params.getIdentityInfo() ? defaultIdentityInfo : params.getIdentityInfo();
    return deserializeWrapped(reader, ctx, params, identityInfo, null, null);
  }

  /**
   * Initialize the {@link MapLike} containing the property deserializers. Returns an empty map if
   * there are no properties to deserialize.
   *
   * @return a {@link MapLike} object.
   */
  protected MapLike<BeanPropertyDeserializer<B, ?>> initDeserializers() {
    // Change by Ahmad Bawaneh, replace JSNI types with IsInterop types
    return MapperContextProvider.get().mapLikeFactory().make();
  }

  /** {@inheritDoc} */
  @Override
  public T deserializeWrapped(
      XMLReader reader,
      XMLDeserializationContext ctx,
      XMLDeserializerParameters params,
      IdentityDeserializationInfo identityInfo,
      TypeDeserializationInfo typeInfo,
      String typeInformation)
      throws XMLStreamException {
    return deserializeInline(reader, ctx, params, identityInfo, typeInfo, typeInformation, null);
  }

  /**
   * {@inheritDoc}
   *
   * <p>Deserializes all the properties of the bean. The {@link XMLReader} must be in a json object.
   */
  @Override
  public final T deserializeInline(
      final XMLReader reader,
      final XMLDeserializationContext ctx,
      XMLDeserializerParameters params,
      IdentityDeserializationInfo identityInfo,
      TypeDeserializationInfo typeInfo,
      String type,
      Map<String, String> bufferedProperties)
      throws XMLStreamException {
    // whitespace-only text between the child elements of a bean is indentation, also when the
    // bean sits inside mixed content, where the reader reports it
    boolean preserveWhitespace = reader.isPreserveWhitespace();
    reader.setPreserveWhitespace(false);
    try {
      return deserializeContent(reader, ctx, params);
    } finally {
      reader.setPreserveWhitespace(preserveWhitespace);
    }
  }

  private T deserializeContent(
      final XMLReader reader, final XMLDeserializationContext ctx, XMLDeserializerParameters params)
      throws XMLStreamException {
    boolean processed = false;
    if (reader.peek() == XMLStreamConstants.START_DOCUMENT) {
      reader.next();
    }
    if (reader.peek() == XMLStreamConstants.DTD) {
      reader.next();
    }
    if (reader.peek() == XMLStreamConstants.COMMENT) {
      reader.next();
    }

    // what precedes the element belongs to its parent, or to the prolog
    reader.drainMisc();
    B instance = instanceBuilder.newInstance(reader, ctx, params, null, null).getInstance();
    ElementOrder elementOrder = ctx.getElementOrder();
    if (elementOrder != null) {
      elementOrder.recordNamespaces(instance, reader.getNamespaceDeclarations());
    }

    if (reader.getAttributeCount() > 0) {
      BeanPropertyDeserializer<B, ?> anyAttribute =
          deserializers.get(BeanPropertyDeserializer.ANY_ATTRIBUTE_KEY);
      Map<QName, String> otherAttributes = null;
      for (int i = 0; i < reader.getAttributeCount(); i++) {
        String propertyName = getPropertyName(reader.getAttributeName(i));
        BeanPropertyDeserializer<B, ?> property =
            deserializers.get(BeanPropertyDeserializer.attributeKey(propertyName));
        if (property != null) {
          processed = true;
          recordAttribute(ctx, instance, property);
          if (reader.getAttributeValue(i) != null) {
            ctx.defaultParameters().setTypeInfo(new TypeDeserializationInfo<T>(propertyName));
            property.deserialize(reader.getAttributeValue(i), instance, ctx);
          }
        } else if (elementOrder != null && isKeptXsiAttribute(reader.getAttributeName(i))) {
          // xsi:schemaLocation and the like: kept in the element order only
          elementOrder.recordOtherAttribute(
              instance, reader.getAttributeName(i), reader.getAttributeValue(i));
        } else if (anyAttribute != null && isWildcardAttribute(reader.getAttributeName(i))) {
          if (otherAttributes == null) {
            otherAttributes = new LinkedHashMap<>();
            // all of them are written together, where the first one was
            recordAttribute(ctx, instance, anyAttribute);
          }
          otherAttributes.put(reader.getAttributeName(i), reader.getAttributeValue(i));
        }
      }
      if (otherAttributes != null) {
        processed = true;
        ((BeanPropertyDeserializer<B, Map<QName, String>>) anyAttribute)
            .setValue(instance, otherAttributes, ctx);
      }
    }
    B result = null;

    if (deserializers.get("$CDATA") != null) {
      deserializers.get("$CDATA").deserialize(reader, instance, ctx);
      processed = true;
      // Following properties could be skipped
    } else if (getXmlValuePropertyName() != null) {
      String xmlValue = getXmlValuePropertyName();

      initDeserializers().get(xmlValue).deserialize(reader, instance, ctx);
      if (elementOrder != null && isText(reader.peek())) {
        elementOrder.recordValueText(instance, textParts(reader));
      }
      processed = true;
    } else if (getXmlMixedPropertyName() != null) {
      // the whole content goes to the mixed property; the reader ends on the end tag of the bean
      deserializers.get(getXmlMixedPropertyName()).deserialize(reader, instance, ctx);
      processed = true;
    } else {
      BeanPropertyDeserializer<B, ?> anyElement =
          deserializers.get(BeanPropertyDeserializer.ANY_ELEMENT_KEY);
      List<Object> anyElements = anyElement == null ? null : new ArrayList<>();
      // the single-valued properties read so far: a repeated one is kept as markup, not lost
      Set<String> singles = new HashSet<>();
      result =
          ctx.iterator()
              .iterateOverBean(
                  reader,
                  (reader1, propertyName, ctx1, bean) -> {
                    // a child element may have the same name as the bean element; only the
                    // bean element itself, handed over when text follows it, is skipped
                    if (anyElement != null
                        && ctx1.getElementOrder() != null
                        && isText(reader1.peek())
                        && propertyName.getLocalPart().equals(getRootNodeName())
                        && !reader1.rowValue().trim().isEmpty()) {
                      // text where the schema allows none: kept in its place, without the
                      // whitespace around it, which pretty print lays out anew
                      for (ElementOrder.TextPart part : textParts(reader1)) {
                        if (part.getReference() != null) {
                          throw new XMLStreamException(
                              "Text with the reference "
                                  + part.getReference()
                                  + " where the schema allows no text cannot be kept");
                        }
                      }
                      recordElement(ctx1, bean, anyElement);
                      anyElements.add(reader1.rowValue().trim());
                      return bean;
                    }
                    if (reader1.peek() == XMLStreamConstants.START_ELEMENT) {
                      // comments and processing instructions before this child
                      recordMisc(ctx1, bean, reader1.drainMisc());
                    }
                    if (anyElement != null
                        && reader1.peek() == XMLStreamConstants.START_ELEMENT
                        && (deserializers.get(propertyName.getLocalPart()) == null
                            || ctx1.getElementOrder() != null
                                && isRepeatedSingle(
                                    deserializers.get(propertyName.getLocalPart()),
                                    propertyName.getLocalPart(),
                                    singles,
                                    reader1))) {
                      // an element no property maps: kept as markup
                      recordElement(ctx1, bean, anyElement);
                      anyElements.add(new XmlFragment(reader1.nextFragment()));
                      return bean;
                    }
                    if (reader1.peek() == XMLStreamConstants.START_ELEMENT
                        || !propertyName.getLocalPart().equals(getRootNodeName())) {
                      BeanPropertyDeserializer<B, ?> property =
                          getPropertyDeserializer(propertyName.getLocalPart(), ctx1);
                      if (property != null) {
                        recordElement(ctx1, bean, property);
                      }
                      if (property != null && isNil(reader1)) {
                        // xsi:nil="true" stands for null: the property keeps its default value
                        skipElement(reader1);
                      } else if (property != null) {
                        ctx1.defaultParameters()
                            .setTypeInfo(
                                new TypeDeserializationInfo<>(propertyName.getLocalPart()));
                        property.deserialize(reader1, bean, ctx1);
                      } else {
                        skipElement(reader1);
                      }
                      // a simple element leaves the reader on its text: move to its end tag; the
                      // comments inside an element that is not a bean are not kept
                      if (property != null && isText(reader1.peek())) {
                        // text split by a comment or processing instruction is joined
                        List<ElementOrder.TextPart> parts =
                            ctx1.getElementOrder() == null
                                ? null
                                : new ArrayList<>(textParts(reader1));
                        StringBuilder text = new StringBuilder(reader1.rowValue());
                        reader1.next();
                        boolean split = false;
                        while (isText(reader1.peek())) {
                          if (parts != null) {
                            parts.addAll(textParts(reader1));
                          }
                          text.append(reader1.rowValue());
                          split = true;
                          reader1.next();
                        }
                        if (split) {
                          property.deserialize(text.toString(), bean, ctx1);
                        }
                        if (parts != null && property.getPropertyName() != null) {
                          // CDATA sections and references are written back where they were
                          ctx1.getElementOrder().recordElementText(bean, parts);
                        }
                      }
                      while (isText(reader1.peek())) {
                        reader1.next();
                      }
                      reader1.drainMisc();
                    }
                    return bean;
                  },
                  instance,
                  ctx,
                  params);
      // comments and processing instructions after the last child
      recordMisc(ctx, instance, reader.drainMisc());
      if (anyElements != null && !anyElements.isEmpty()) {
        ((BeanPropertyDeserializer<B, Object>) anyElement)
            .setValue(instance, isXmlAnyElementMultiple() ? anyElements : anyElements.get(0), ctx);
      }
    }
    B read = result == null && processed ? instance : result;
    return read == null ? null : finish(read, ctx);
  }

  /** Turns what was read into the bean; what the element order recorded moves along. */
  private T finish(B builder, XMLDeserializationContext ctx) {
    T bean = build(builder, ctx);
    ElementOrder order = ctx.getElementOrder();
    if (order != null && (Object) bean != builder) {
      order.rebind(builder, bean);
    }
    return bean;
  }

  /**
   * Creates the bean from what the properties were read into. A record is read into a builder and
   * created once, from all its components; any other bean is its own builder.
   *
   * @param builder the object the properties were set on
   * @param ctx the context of the read
   * @return the bean
   */
  protected abstract T build(B builder, XMLDeserializationContext ctx);

  /**
   * Tells whether an attribute goes to the {@code @XmlAnyAttribute} property: namespace
   * declarations and {@code xsi} attributes do not, as in JAXB.
   */
  private static boolean isWildcardAttribute(QName name) {
    String namespace = name.getNamespaceURI();
    return !"http://www.w3.org/2000/xmlns/".equals(namespace)
        && !XSI_NIL.getNamespaceURI().equals(namespace)
        && !"xmlns".equals(name.getPrefix())
        && !"xmlns".equals(name.getLocalPart());
  }

  /** Tells whether an xsi attribute that the mapper does not use itself, as xsi:type, is kept. */
  private static boolean isKeptXsiAttribute(QName name) {
    return XSI_NIL.getNamespaceURI().equals(name.getNamespaceURI())
        && !"type".equals(name.getLocalPart())
        && !"nil".equals(name.getLocalPart());
  }

  /** Records an attribute of the bean in the element order, when one is being recorded. */
  private static void recordAttribute(
      XMLDeserializationContext ctx, Object bean, BeanPropertyDeserializer<?, ?> property) {
    ElementOrder order = ctx.getElementOrder();
    if (order != null && property.getPropertyName() != null) {
      order.recordAttribute(bean, property.getPropertyName());
    }
  }

  /** Records comments and processing instructions of the bean, when an order is being recorded. */
  private static void recordMisc(XMLDeserializationContext ctx, Object bean, List<MiscNode> nodes) {
    ElementOrder order = ctx.getElementOrder();
    if (order != null) {
      for (MiscNode node : nodes) {
        order.recordMisc(bean, node);
      }
    }
  }

  /** Records a child element of the bean in the element order, when one is being recorded. */
  private static void recordElement(
      XMLDeserializationContext ctx, Object bean, BeanPropertyDeserializer<?, ?> property) {
    ElementOrder order = ctx.getElementOrder();
    if (order != null && property.getPropertyName() != null) {
      order.recordElement(bean, property.getPropertyName());
    }
  }

  /** The pieces of the text the reader is on: references and a CDATA section apart. */
  private static List<ElementOrder.TextPart> textParts(XMLReader reader) throws XMLStreamException {
    List<ElementOrder.TextPart> parts = reader.getTextParts();
    if (parts != null) {
      return parts;
    }
    return Collections.singletonList(
        new ElementOrder.TextPart(reader.rowValue(), reader.peek() == XMLStreamConstants.CDATA));
  }

  /**
   * Tells whether an element maps to a property that holds one value and was read before in this
   * bean, and records it as read otherwise.
   */
  private static boolean isRepeatedSingle(
      BeanPropertyDeserializer<?, ?> property, String name, Set<String> singles, XMLReader reader) {
    if (property.getDeserializer(reader) instanceof BaseIterableXMLDeserializer) {
      return false;
    }
    return !singles.add(name);
  }

  private static boolean isText(int event) {
    return event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.CDATA;
  }

  /** Tells whether the element the reader is on is marked with {@code xsi:nil="true"}. */
  private static boolean isNil(XMLReader reader) throws XMLStreamException {
    if (reader.peek() != XMLStreamConstants.START_ELEMENT) {
      return false;
    }
    for (int i = 0; i < reader.getAttributeCount(); i++) {
      if (XSI_NIL.equals(reader.getAttributeName(i))) {
        String value = reader.getAttributeValue(i);
        return "true".equals(value) || "1".equals(value);
      }
    }
    return false;
  }

  /**
   * Moves the reader from the start of an element to its matching end, so that nothing inside an
   * element without a property is read into the bean. The bean iterator expects to find the reader
   * on that end tag, just as it does after a property has been deserialized.
   */
  private static void skipElement(XMLReader reader) throws XMLStreamException {
    int depth = 0;
    while (true) {
      int event = reader.peek();
      if (event == XMLStreamConstants.START_ELEMENT) {
        depth++;
      } else if (event == XMLStreamConstants.END_ELEMENT) {
        depth--;
        if (depth == 0) {
          return;
        }
      } else if (event == XMLStreamConstants.END_DOCUMENT || !reader.hasNext()) {
        return;
      }
      reader.next();
    }
  }

  private String getPropertyName(QName property) {
    return property.getLocalPart();
  }

  private String getRootNodeName() {
    if (getXmlRootElement() == null) {
      return getDeserializedType().getSimpleName();
    } else {
      return getXmlRootElement();
    }
  }

  protected abstract String getXmlRootElement();

  protected String getXmlValuePropertyName() {
    return null;
  }

  /**
   * @return true if the {@code @XmlAnyElement} property is a collection, false if it holds one
   *     element
   */
  protected boolean isXmlAnyElementMultiple() {
    return false;
  }

  /**
   * @return the name of the {@code @XmlMixed} property that holds the whole content, or null
   */
  protected String getXmlMixedPropertyName() {
    return null;
  }

  /**
   * getDeserializedType
   *
   * @return a {@link Class} object.
   */
  public abstract Class getDeserializedType();

  private BeanPropertyDeserializer<B, ?> getPropertyDeserializer(
      String propertyName, XMLDeserializationContext ctx) throws XMLStreamException {
    BeanPropertyDeserializer<B, ?> property = deserializers.get(propertyName);
    if (null == property && ctx.isFailOnUnknownProperties()) {
      throw ctx.traceError(
          "Unknown property '"
              + propertyName
              + "' in (de)serializer "
              + this.getClass().getCanonicalName());
    }
    return property;
  }

  /** {@inheritDoc} */
  @Override
  public AbstractBuilderBeanXMLDeserializer<T, B> getDeserializer() {
    return this;
  }
}
