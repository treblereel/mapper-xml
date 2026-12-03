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

package org.treblereel.gwt.xml.mapper.api;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Remembers, for each bean read with {@code recordOrder}, the order of its child elements and
 * attributes in the source document, so that writing with {@code keepOrder} follows it and the text
 * changes only where the model changed. Beans are identified by instance: keep this object next to
 * the model while the document is edited, and use a new one, or {@link #clear()}, when the text is
 * read again.
 *
 * <p>The recording and lookup methods are used by the mapper itself.
 */
public final class ElementOrder {

  private final Map<Object, Record> records = new IdentityHashMap<>();

  /** Forgets everything recorded. */
  public void clear() {
    records.clear();
  }

  /**
   * Records a child element of a bean.
   *
   * @param bean the bean the element belongs to
   * @param property the name of the property the element maps to
   */
  public void recordElement(Object bean, String property) {
    Record record = record(bean);
    Integer count = record.occurrences.get(property);
    int index = count == null ? 0 : count;
    record.occurrences.put(property, index + 1);
    record.elements.add(new Entry(property, index));
  }

  /**
   * Records an attribute of a bean, once.
   *
   * @param bean the bean the attribute belongs to
   * @param property the name of the property the attribute maps to
   */
  public void recordAttribute(Object bean, String property) {
    Record record = record(bean);
    if (!record.attributes.contains(property)) {
      record.attributes.add(property);
    }
  }

  /**
   * @param bean a bean
   * @return its child elements in document order, or null if nothing was recorded for it
   */
  public List<Entry> elementsOf(Object bean) {
    Record record = records.get(bean);
    return record == null ? null : record.elements;
  }

  /**
   * @param bean a bean
   * @return its attributes in document order, or null if nothing was recorded for it
   */
  public List<String> attributesOf(Object bean) {
    Record record = records.get(bean);
    return record == null ? null : record.attributes;
  }

  private Record record(Object bean) {
    Record record = records.get(bean);
    if (record == null) {
      record = new Record();
      records.put(bean, record);
    }
    return record;
  }

  private static final class Record {

    private final List<Entry> elements = new ArrayList<>();
    private final List<String> attributes = new ArrayList<>();
    private final Map<String, Integer> occurrences = new HashMap<>();
  }

  /** A child element: the property it maps to and its occurrence among that property's elements. */
  public static final class Entry {

    private final String property;
    private final int index;

    private Entry(String property, int index) {
      this.property = property;
      this.index = index;
    }

    public String getProperty() {
      return property;
    }

    public int getIndex() {
      return index;
    }
  }
}
