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
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.exception.XMLDeserializationException;
import org.treblereel.gwt.xml.mapper.api.stream.References;
import org.treblereel.gwt.xml.mapper.api.stream.XMLIterator;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;
import org.treblereel.gwt.xml.mapper.api.stream.impl.DefaultXMLIterator;
import org.treblereel.gwt.xml.mapper.api.stream.impl.DefaultXMLReader;
import org.treblereel.gwt.xml.mapper.api.stream.impl.JsNativeXMLReader;

/**
 * Context for the deserialization process.
 *
 * @author Nicolas Morel
 * @version $Id: $
 */
public class DefaultXMLDeserializationContext implements XMLDeserializationContext {

  private static final Logger logger = Logger.getLogger("XMLDeserialization");
  /*
   * Deserialization options
   */
  private final boolean failOnUnknownProperties;
  private final boolean wrapExceptions;
  private final boolean readUnknownEnumValuesAsNull;
  private final boolean useBrowserTimezone;
  private final XMLIterator iterator;
  private final Map<String, Object> ids = new HashMap<>();
  private final List<IdReference> idReferences = new ArrayList<>();
  private final boolean readDateAsTimestamps;
  private final ElementOrder elementOrder;
  private final Map<String, String> entities;

  private DefaultXMLDeserializationContext(
      boolean failOnUnknownProperties,
      boolean wrapExceptions,
      boolean readUnknownEnumValuesAsNull,
      boolean useBrowserTimezone,
      boolean readDateAsTimestamps,
      ElementOrder elementOrder,
      Map<String, String> entities) {
    this.elementOrder = elementOrder;
    this.entities = entities;
    this.failOnUnknownProperties = failOnUnknownProperties;
    this.wrapExceptions = wrapExceptions;
    this.readUnknownEnumValuesAsNull = readUnknownEnumValuesAsNull;
    this.useBrowserTimezone = useBrowserTimezone;
    this.readDateAsTimestamps = readDateAsTimestamps;
    this.iterator = new DefaultXMLIterator();
  }

  /**
   * builder
   *
   * @return a {@link DefaultXMLDeserializationContext.Builder} object.
   */
  public static Builder builder() {
    return new DefaultBuilder();
  }

  /**
   * {@inheritDoc}
   *
   * <p>isFailOnUnknownProperties
   *
   * @see Builder#failOnUnknownProperties(boolean)
   */
  @Override
  public boolean isFailOnUnknownProperties() {
    return failOnUnknownProperties;
  }

  /**
   * {@inheritDoc}
   *
   * <p>isReadUnknownEnumValuesAsNull
   *
   * @see Builder#readUnknownEnumValuesAsNull(boolean)
   */
  @Override
  public boolean isReadUnknownEnumValuesAsNull() {
    return readUnknownEnumValuesAsNull;
  }

  /**
   * {@inheritDoc}
   *
   * <p>isUseBrowserTimezone
   *
   * @see Builder#isUseBrowserTimezone()
   */
  @Override
  public boolean isUseBrowserTimezone() {
    return useBrowserTimezone;
  }

  @Override
  public boolean isReadDateAsTimestamps() {
    return readDateAsTimestamps;
  }

  /**
   * {@inheritDoc}
   *
   * <p>newXMLReader
   */
  @Override
  public XMLReader newXMLReader(String input) throws XMLStreamException {
    // entities are resolved before parsing; their form is kept only when an order is recorded
    References references = References.prepare(input, entities, getElementOrder() != null);
    XMLReader reader = new XMLReaderHolder().newXMLReader(references.getInput());
    if (references.hasMarkers() || references.getInternalSubset() != null) {
      reader.setReferences(references);
    }
    // comments and processing instructions are kept only when an order is recorded
    reader.setCollectMisc(getElementOrder() != null);
    return reader;
  }

  @Override
  public XMLIterator iterator() {
    return iterator;
  }

  /**
   * {@inheritDoc}
   *
   * <p>Trace an error with current reader state and returns a corresponding exception.
   */
  @Override
  public XMLDeserializationException traceError(String message) {
    getLogger().log(Level.SEVERE, message);
    return new XMLDeserializationException(message);
  }

  /**
   * {@inheritDoc}
   *
   * <p>Trace an error with current reader state and returns a corresponding exception.
   */
  @Override
  public RuntimeException traceError(RuntimeException cause, XMLReader reader)
      throws XMLStreamException {
    getLogger().log(Level.SEVERE, "Error during deserialization", cause);
    traceReaderInfo(reader);
    return wrapExceptions ? new XMLDeserializationException(cause) : cause;
  }

  /** {@inheritDoc} */
  @Override
  public ElementOrder getElementOrder() {
    return elementOrder;
  }

  @Override
  public XMLDeserializerParameters defaultParameters() {
    return MapperContextProvider.get().defaultDeserializerParameters();
  }

  @Override
  public void addId(String id, Object instance) {
    if (id != null) {
      ids.put(id, instance);
    }
  }

  @Override
  public void addIdReference(String id, Consumer<Object> resolver) {
    if (id != null) {
      idReferences.add(new IdReference(id, resolver));
    }
  }

  @Override
  public void resolveIdReferences() {
    for (IdReference reference : idReferences) {
      Object target = ids.get(reference.id);
      if (target != null) {
        reference.resolver.accept(target);
      }
    }
    idReferences.clear();
    ids.clear();
  }

  private static final class IdReference {

    private final String id;
    private final Consumer<Object> resolver;

    private IdReference(String id, Consumer<Object> resolver) {
      this.id = id;
      this.resolver = resolver;
    }
  }

  /** {@inheritDoc} */
  @Override
  public Logger getLogger() {
    return logger;
  }

  /** Trace the current reader state */
  private void traceReaderInfo(XMLReader reader) throws XMLStreamException {
    if (null != reader && getLogger().isLoggable(Level.INFO)) {
      getLogger().log(Level.INFO, "Error in input <" + reader.getInput() + ">");
    }
  }

  /**
   * Builder for {@link XMLDeserializationContext}. To override default settings globally, you can
   * extend this class, modify the default settings inside the constructor and tell the compiler to
   * use your builder instead in your gwt.xml file :
   *
   * <pre>{@code
   * <replace-with class="your.package.YourBuilder">
   *   <when-type-assignable class="org.treblereel.gwt.xml.mapper.api.XMLDeserializationContext.Builder" />
   * </replace-with>
   *
   * }</pre>
   */
  public static class Builder {

    protected boolean failOnUnknownProperties = false;

    protected boolean wrapExceptions = true;

    protected boolean readUnknownEnumValuesAsNull = false;

    protected boolean useBrowserTimezone = false;

    private boolean readDateAsTimestamp = false;

    private ElementOrder elementOrder;

    private Map<String, String> entities;

    private Builder() {}

    /**
     * Determines whether encountering of unknown properties (ones that do not map to a property,
     * and there is no "any setter" or handler that can handle it) should result in a failure (by
     * throwing a {@link XMLDeserializationException}) or not. This setting only takes effect after
     * all other handling methods for unknown properties have been tried, and property remains
     * unhandled.
     *
     * <p>Feature is disabled by default, as in Jakarta XML Binding: unknown elements and attributes
     * are skipped. When enabled, a {@link XMLDeserializationException} is thrown if an unknown
     * property is encountered.
     *
     * @param failOnUnknownProperties true if should fail on unknown properties
     * @return the builder
     */
    public Builder failOnUnknownProperties(boolean failOnUnknownProperties) {
      this.failOnUnknownProperties = failOnUnknownProperties;
      return this;
    }

    /**
     * Feature that determines whether xml-mapper code should catch and wrap {@link
     * RuntimeException}s (but never {@link Error}s!) to add additional information about location
     * (within input) of problem or not. If enabled, exceptions will be caught and re-thrown; this
     * can be convenient both in that all exceptions will be checked and declared, and so there is
     * more contextual information. However, sometimes calling application may just want "raw"
     * unchecked exceptions passed as is. <br>
     * <br>
     * Feature is enabled by default.
     *
     * @param wrapExceptions true if should wrapExceptions
     * @return the builder
     */
    public Builder wrapExceptions(boolean wrapExceptions) {
      this.wrapExceptions = wrapExceptions;
      return this;
    }

    /**
     * Feature that determines whether xml-mapper should return null for unknown enum values.
     * Default is false which will throw {@link IllegalArgumentException} when unknown enum value is
     * found.
     *
     * @param readUnknownEnumValuesAsNull true if should readUnknownEnumValuesAsNull
     * @return the builder
     */
    public Builder readUnknownEnumValuesAsNull(boolean readUnknownEnumValuesAsNull) {
      this.readUnknownEnumValuesAsNull = readUnknownEnumValuesAsNull;
      return this;
    }

    /**
     * Feature that specifies whether dates that doesn't contain timezone information are
     * interpreted using the browser timezone or being relative to UTC (the default).
     *
     * @param useBrowserTimezone true if should use browser timezone
     * @return the builder
     */
    public Builder useBrowserTimezone(boolean useBrowserTimezone) {
      this.useBrowserTimezone = useBrowserTimezone;
      return this;
    }

    public Builder readDateAsTimestamp(boolean readDateAsTimestamp) {
      this.readDateAsTimestamp = readDateAsTimestamp;
      return this;
    }

    public final XMLDeserializationContext build() {
      return new DefaultXMLDeserializationContext(
          failOnUnknownProperties,
          wrapExceptions,
          readUnknownEnumValuesAsNull,
          useBrowserTimezone,
          readDateAsTimestamp,
          elementOrder,
          entities);
    }

    /**
     * Gives the replacement text of entities that a document uses without declaring them in the
     * internal subset of its {@code DOCTYPE}, such as {@code nbsp} from an external DTD, which is
     * never read. A declaration in the document wins. Without one an undeclared entity is an error.
     *
     * @param entities entity name to replacement text
     * @return the builder
     */
    public Builder entities(Map<String, String> entities) {
      this.entities = entities;
      return this;
    }

    /**
     * Records the order of the elements and attributes of every bean read, so that writing with
     * {@code keepOrder} can follow it.
     *
     * @param elementOrder where to record it
     * @return the builder
     */
    public Builder recordOrder(ElementOrder elementOrder) {
      this.elementOrder = elementOrder;
      return this;
    }
  }

  public static class DefaultBuilder extends Builder {

    private DefaultBuilder() {}
  }

  private static class XMLReaderHolder extends GWTXMLReaderHolder {

    @GwtIncompatible
    @Override
    public XMLReader newXMLReader(String input) throws XMLStreamException {
      return new DefaultXMLReader(input);
    }
  }

  private static class GWTXMLReaderHolder {

    public XMLReader newXMLReader(String input) throws XMLStreamException {
      return new JsNativeXMLReader(input);
    }
  }
}
