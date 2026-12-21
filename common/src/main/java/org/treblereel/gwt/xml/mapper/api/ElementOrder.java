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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.xml.namespace.QName;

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
  private final Map<Object, List<TextPart>> valueTexts = new IdentityHashMap<>();
  private final Map<Object, Map<String, String>> namespaces = new IdentityHashMap<>();
  private final Map<Object, Boolean> declarations = new IdentityHashMap<>();

  /** Forgets everything recorded. */
  public void clear() {
    records.clear();
    prologs.clear();
    epilogs.clear();
    valueTexts.clear();
    namespaces.clear();
    declarations.clear();
  }

  /**
   * Moves what was recorded for one object to another. A record is read into a builder and created
   * at the end of its element: what was recorded for the builder belongs to the record.
   *
   * @param from the object the entries were recorded for
   * @param to the object they belong to
   */
  public void rebind(Object from, Object to) {
    if (from == to) {
      return;
    }
    move(records, from, to);
    move(prologs, from, to);
    move(epilogs, from, to);
    move(valueTexts, from, to);
    move(namespaces, from, to);
    move(declarations, from, to);
  }

  private static <V> void move(Map<Object, V> map, Object from, Object to) {
    V value = map.remove(from);
    if (value != null) {
      map.put(to, value);
    }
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

  /**
   * @return the nodes before the root element read into this bean, or null
   */
  public List<MiscNode> prologOf(Object root) {
    return prologs.get(root);
  }

  /**
   * Records whether the document read into a root bean began with an XML declaration.
   *
   * @param root the bean of the root element
   * @param declared true if the document had a declaration
   */
  public void recordDeclaration(Object root, boolean declared) {
    declarations.put(root, declared);
  }

  /**
   * @return whether the document read into this bean had an XML declaration, or null if it was not
   *     read
   */
  public Boolean declarationOf(Object root) {
    return declarations.get(root);
  }

  /**
   * @return the nodes after the root element read into this bean, or null
   */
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
   * Records the pieces of the text of the child element of a bean recorded last, when some were
   * CDATA sections or references.
   *
   * @param bean the bean the element belongs to
   * @param parts the pieces, in order
   */
  public void recordElementText(Object bean, List<TextPart> parts) {
    Record record = records.get(bean);
    if (record != null && !record.elements.isEmpty() && !isPlain(parts)) {
      record.elements.get(record.elements.size() - 1).textParts = new ArrayList<>(parts);
    }
  }

  /**
   * Records the pieces of the text of a bean, its {@code @XmlValue}, when some were CDATA sections
   * or references.
   *
   * @param bean the bean
   * @param parts the pieces, in order
   */
  public void recordValueText(Object bean, List<TextPart> parts) {
    if (!isPlain(parts)) {
      valueTexts.put(bean, new ArrayList<>(parts));
    }
  }

  /**
   * @return the pieces of the text of the bean, its {@code @XmlValue}, or null
   */
  public List<TextPart> valueTextOf(Object bean) {
    return valueTexts.get(bean);
  }

  /**
   * @return true if no piece is a CDATA section or a reference
   */
  public static boolean isPlain(List<TextPart> parts) {
    for (TextPart part : parts) {
      if (!part.isPlain()) {
        return false;
      }
    }
    return true;
  }

  /**
   * Records the namespace declarations of the element of a bean, also when there are none: writing
   * with {@code keepOrder} then declares these on it instead of the prefixes of {@code @XmlNs}
   * (leaving out one an ancestor already binds the same way), and any other prefix where it is
   * used.
   *
   * @param bean the bean
   * @param declarations prefix (the empty string for the default namespace) to namespace
   */
  public void recordNamespaces(Object bean, Map<String, String> declarations) {
    namespaces.put(bean, new LinkedHashMap<>(declarations));
  }

  /**
   * @return the namespace declarations recorded for the element of a bean, or null
   */
  public Map<String, String> namespacesOf(Object bean) {
    return namespaces.get(bean);
  }

  /**
   * Records an attribute of a bean that no property maps and that is kept only here, such as {@code
   * xsi:schemaLocation}, in its place among the attributes.
   *
   * @param bean the bean the attribute belongs to
   * @param name its name, with the prefix it was read with
   * @param value its value
   */
  public void recordOtherAttribute(Object bean, QName name, String value) {
    Record record = record(bean);
    String key = otherAttributeKey(name);
    if (!record.attributes.contains(key)) {
      record.attributes.add(key);
    }
    record.otherAttributes.put(key, new OtherAttribute(name, value));
  }

  /**
   * @param bean a bean
   * @param key an entry of {@link #attributesOf(Object)} for which {@link
   *     #isOtherAttributeKey(String)} holds
   * @return the attribute, or null
   */
  public OtherAttribute otherAttributeOf(Object bean, String key) {
    Record record = records.get(bean);
    return record == null ? null : record.otherAttributes.get(key);
  }

  /**
   * @return true for an entry of {@link #attributesOf(Object)} that is not a property name
   */
  public static boolean isOtherAttributeKey(String key) {
    return key.startsWith("{");
  }

  private static String otherAttributeKey(QName name) {
    return "{" + name.getNamespaceURI() + "}" + name.getLocalPart();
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
   * Records a text of a mixed-content list that was read, wholly or in part, from CDATA sections or
   * references.
   *
   * @param list the list of the mixed-content property
   * @param text the text
   * @param index its position in the list
   * @param parts the pieces the text was read from, in order
   */
  public void recordMixedText(Object list, String text, int index, List<TextPart> parts) {
    Entry entry = new Entry(null, index, null, text, true);
    entry.textParts = new ArrayList<>(parts);
    record(list).elements.add(entry);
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
    private final Map<String, OtherAttribute> otherAttributes = new HashMap<>();
  }

  /** An attribute kept only in the element order. */
  public static final class OtherAttribute {

    private final QName name;
    private final String value;

    private OtherAttribute(QName name, String value) {
      this.name = name;
      this.value = value;
    }

    /**
     * @return its name, with the prefix it was read with
     */
    public QName getName() {
      return name;
    }

    public String getValue() {
      return value;
    }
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
    private List<TextPart> textParts;

    private Entry(String property, int index, MiscNode misc, Object item, boolean mixedItem) {
      this.property = property;
      this.index = index;
      this.misc = misc;
      this.item = item;
      this.mixedItem = mixedItem;
    }

    /**
     * @return the property of an element, else null
     */
    public String getProperty() {
      return property;
    }

    /**
     * @return the occurrence of an element, or the position of a mixed-content item
     */
    public int getIndex() {
      return index;
    }

    /**
     * @return the comment or processing instruction, else null
     */
    public MiscNode getMisc() {
      return misc;
    }

    /**
     * @return the bean, fragment or text of a mixed-content item, else null
     */
    public Object getItem() {
      return item;
    }

    /**
     * @return true for an item of a mixed-content list
     */
    public boolean isMixedItem() {
      return mixedItem;
    }

    /**
     * @return the pieces the text of an element, or a text of a mixed-content list, was read from
     *     when some of them were CDATA sections or references, else null
     */
    public List<TextPart> getTextParts() {
      return textParts;
    }
  }

  /** A piece of a text: plain text, a CDATA section or an entity or character reference. */
  public static final class TextPart {

    private final String text;
    private final boolean cdata;
    private final String reference;

    /**
     * @param text the text of the piece
     * @param cdata true if it was a CDATA section
     */
    public TextPart(String text, boolean cdata) {
      this(text, cdata, null);
    }

    /**
     * @param text the text of the piece
     * @param cdata true if it was a CDATA section
     * @param reference the entity or character reference it was read from, as written, or null
     */
    public TextPart(String text, boolean cdata, String reference) {
      this.text = text;
      this.cdata = cdata;
      this.reference = reference;
    }

    /**
     * @return the reference the piece was read from, such as {@code &nbsp;}, or null
     */
    public String getReference() {
      return reference;
    }

    /**
     * @return true for a piece that is neither plain text nor a CDATA section's text alone
     */
    boolean isPlain() {
      return !cdata && reference == null;
    }

    public String getText() {
      return text;
    }

    /**
     * @return true if the piece was a CDATA section
     */
    public boolean isCData() {
      return cdata;
    }
  }
}
