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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;
import org.treblereel.gwt.xml.mapper.api.MiscNode;
import org.treblereel.gwt.xml.mapper.api.XMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLSerializer;
import org.treblereel.gwt.xml.mapper.api.XMLSerializerParameters;
import org.treblereel.gwt.xml.mapper.api.XmlFragment;
import org.treblereel.gwt.xml.mapper.api.exception.XMLSerializationException;
import org.treblereel.gwt.xml.mapper.api.stream.XMLWriter;

/**
 * Writes the items of a mixed-content list ({@code @XmlMixed}) into the element of the bean that
 * holds it: a {@code String} as text, any other item as the element of its alternative. Pretty
 * print adds nothing inside. Null items are skipped.
 */
public class MixedContentXMLSerializer extends XMLSerializer<Collection<?>> {

  private final Function<Class, XMLSerializer<?>> alternatives;

  protected MixedContentXMLSerializer(
      Function<Class, XMLSerializer<?>> alternatives, String propertyName) {
    this.alternatives = alternatives;
    this.propertyName = propertyName;
  }

  /**
   * @param alternatives the serializer for the class of an item, or null when it has none
   * @param propertyName the name of the property
   * @return a new serializer
   */
  public static MixedContentXMLSerializer newInstance(
      Function<Class, XMLSerializer<?>> alternatives, String propertyName) {
    return new MixedContentXMLSerializer(alternatives, propertyName);
  }

  @Override
  protected void doSerialize(
      XMLWriter writer,
      Collection<?> values,
      XMLSerializationContext ctx,
      XMLSerializerParameters params)
      throws XMLStreamException {
    writer.beginVerbatim();
    try {
      ElementOrder order = ctx.getElementOrder();
      List<ElementOrder.Entry> recorded = order == null ? null : order.elementsOf(values);
      if (recorded == null) {
        for (Object item : values) {
          writeItem(writer, item, ctx, params);
        }
        return;
      }
      List<Object> items = new ArrayList<>(values);
      MixedAnchors anchors = new MixedAnchors(recorded, items);
      for (int i = 0; i < items.size(); i++) {
        writeMisc(writer, anchors.before(i));
        List<ElementOrder.TextPart> parts = anchors.textParts(i);
        if (parts != null) {
          writeText(writer, (String) items.get(i), parts);
        } else {
          writeItem(writer, items.get(i), ctx, params);
        }
      }
      writeMisc(writer, anchors.trailing());
    } finally {
      writer.endVerbatim();
    }
  }

  /**
   * Writes a text that was read, wholly or in part, from CDATA sections or references: unchanged,
   * as the pieces it was read from; changed, as one section if it was nothing but sections, else as
   * text.
   */
  private static void writeText(XMLWriter writer, String text, List<ElementOrder.TextPart> parts)
      throws XMLStreamException {
    StringBuilder read = new StringBuilder();
    boolean onlySections = true;
    for (ElementOrder.TextPart part : parts) {
      read.append(part.getText());
      onlySections &= part.isCData() && part.getReference() == null;
    }
    if (text.equals(read.toString())) {
      for (ElementOrder.TextPart part : parts) {
        if (part.getReference() != null) {
          writer.writeReference(part.getReference());
        } else if (part.isCData()) {
          writer.writeCData(part.getText());
        } else {
          writer.writeCharacters(part.getText());
        }
      }
    } else if (onlySections && !text.isEmpty() && !text.contains("]]>")) {
      writer.writeCData(text);
    } else {
      writer.writeCharacters(text);
    }
  }

  /** Writes comments and processing instructions. */
  public static void writeMisc(XMLWriter writer, List<MiscNode> nodes) throws XMLStreamException {
    for (MiscNode node : nodes) {
      if (node.getKind() == MiscNode.Kind.COMMENT) {
        writer.writeComment(node.getText());
      } else if (node.getKind() == MiscNode.Kind.PROCESSING_INSTRUCTION) {
        writer.writeProcessingInstruction(node.getTarget(), node.getData());
      }
    }
  }

  /**
   * Places the comments recorded in a mixed-content list: each belongs to the item that followed
   * it, a bean or fragment by identity, a text by an equal text not taken yet, else by its position
   * as read if there is still text there. Comments whose item is gone move to the next item that is
   * still there, else to the end.
   */
  private static final class MixedAnchors {

    private final Map<Integer, List<MiscNode>> byPosition = new HashMap<>();
    private final List<MiscNode> trailing = new ArrayList<>();
    private final Map<Integer, List<ElementOrder.TextPart>> textParts = new HashMap<>();

    MixedAnchors(List<ElementOrder.Entry> recorded, List<Object> items) {
      Map<Object, Integer> positions = new IdentityHashMap<>();
      Set<Integer> takenTexts = new HashSet<>();
      for (int i = 0; i < items.size(); i++) {
        if (items.get(i) != null && !(items.get(i) instanceof String)) {
          positions.put(items.get(i), i);
        }
      }
      List<MiscNode> pending = new ArrayList<>();
      for (ElementOrder.Entry entry : recorded) {
        if (entry.getMisc() != null) {
          pending.add(entry.getMisc());
          continue;
        }
        if (!entry.isMixedItem() || (pending.isEmpty() && entry.getTextParts() == null)) {
          continue;
        }
        Integer position;
        if (entry.getItem() instanceof String) {
          position = textPosition((String) entry.getItem(), entry.getIndex(), items, takenTexts);
        } else {
          position = positions.get(entry.getItem());
        }
        if (position != null && entry.getTextParts() != null) {
          textParts.put(position, entry.getTextParts());
        }
        if (position != null && !pending.isEmpty()) {
          List<MiscNode> before = byPosition.get(position);
          if (before == null) {
            byPosition.put(position, new ArrayList<>(pending));
          } else {
            before.addAll(pending);
          }
          pending.clear();
        }
      }
      trailing.addAll(pending);
    }

    /**
     * The text still there: equal at its old position, else equal anywhere, else any text at its
     * old position.
     */
    private static Integer textPosition(
        String text, int index, List<Object> items, Set<Integer> taken) {
      if (index < items.size() && text.equals(items.get(index)) && taken.add(index)) {
        return index;
      }
      for (int i = 0; i < items.size(); i++) {
        if (text.equals(items.get(i)) && !taken.contains(i)) {
          taken.add(i);
          return i;
        }
      }
      if (index < items.size() && items.get(index) instanceof String && taken.add(index)) {
        return index;
      }
      return null;
    }

    List<MiscNode> before(int position) {
      List<MiscNode> result = byPosition.get(position);
      return result == null ? Collections.<MiscNode>emptyList() : result;
    }

    /**
     * @return the pieces the text at a position was read from, if some were CDATA, else null
     */
    List<ElementOrder.TextPart> textParts(int position) {
      return textParts.get(position);
    }

    List<MiscNode> trailing() {
      return trailing;
    }
  }

  /** Writes one item of the list. */
  protected void writeItem(
      XMLWriter writer, Object item, XMLSerializationContext ctx, XMLSerializerParameters params)
      throws XMLStreamException {
    if (item == null) {
      return;
    }
    if (item instanceof String) {
      writer.writeCharacters((String) item);
      return;
    }
    if (item instanceof XmlFragment) {
      XmlAnyElementXMLSerializer.write(writer, item, propertyName);
      return;
    }
    XMLSerializer<Object> serializer = (XMLSerializer<Object>) alternatives.apply(item.getClass());
    if (serializer == null) {
      throw new XMLSerializationException(
          "No element of the mixed property '"
              + propertyName
              + "' is mapped to "
              + item.getClass());
    }
    serializer.setParent(parent).serialize(writer, item, ctx, params);
  }
}
