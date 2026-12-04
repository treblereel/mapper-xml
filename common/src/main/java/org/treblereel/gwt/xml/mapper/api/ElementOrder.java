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
  private final Map<Object, List<MiscNode>> prologs = new IdentityHashMap<>();
  private final Map<Object, List<MiscNode>> epilogs = new IdentityHashMap<>();

  /** Forgets everything recorded. */
  public void clear() {
    records.clear();
    prologs.clear();
    epilogs.clear();
  }

  /**
   * Records what precedes the root element of a document: comments, processing instructions and the
   * {@code DOCTYPE}, in document order.
   *
   * @param root the bean read from the root element
   * @param prolog the nodes before it
   */
  public void recordProlog(Object root, List<MiscNode> prolog) {
    if (!prolog.isEmpty()) {
      prologs.put(root, new ArrayList<>(prolog));
    }
  }

  /**
   * Records the comments and processing instructions after the root element of a document.
   *
   * @param root the bean read from the root element
   * @param epilog the nodes after it
   */
  public void recordEpilog(Object root, List<MiscNode> epilog) {
    if (!epilog.isEmpty()) {
      epilogs.put(root, new ArrayList<>(epilog));
    }
  }

  /** @return the nodes before the root element read into this bean, or null */
  public List<MiscNode> prologOf(Object root) {
    return prologs.get(root);
  }

  /** @return the nodes after the root element read into this bean, or null */
  public List<MiscNode> epilogOf(Object root) {
    return epilogs.get(root);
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
    record.elements.add(new Entry(property, index, null, null, false));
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
   * Records a comment or processing instruction among the children of a bean, or of a mixed-content
   * list.
   *
   * @param owner the bean, or the list of a mixed-content property
   * @param node the comment or processing instruction
   */
  public void recordMisc(Object owner, MiscNode node) {
    record(owner).elements.add(new Entry(null, -1, node, null, false));
  }

  /**
   * Records an item of a mixed-content list, as read.
   *
   * @param list the list of the mixed-content property
   * @param item the item: a bean, a fragment or the text
   * @param index its position in the list
   */
  public void recordMixedItem(Object list, Object item, int index) {
    record(list).elements.add(new Entry(null, index, null, item, true));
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

  /**
   * A child: an element, with the property it maps to and its occurrence among that property's
   * elements; a comment or processing instruction ({@link #getMisc()}); or an item of a
   * mixed-content list ({@link #isMixedItem()}).
   */
  public static final class Entry {

    private final String property;
    private final int index;
    private final MiscNode misc;
    private final Object item;
    private final boolean mixedItem;

    private Entry(String property, int index, MiscNode misc, Object item, boolean mixedItem) {
      this.property = property;
      this.index = index;
      this.misc = misc;
      this.item = item;
      this.mixedItem = mixedItem;
    }

    /** @return the property of an element, else null */
    public String getProperty() {
      return property;
    }

    /** @return the occurrence of an element, or the position of a mixed-content item */
    public int getIndex() {
      return index;
    }

    /** @return the comment or processing instruction, else null */
    public MiscNode getMisc() {
      return misc;
    }

    /** @return the bean, fragment or text of a mixed-content item, else null */
    public Object getItem() {
      return item;
    }

    /** @return true for an item of a mixed-content list */
    public boolean isMixedItem() {
      return mixedItem;
    }
  }
}
