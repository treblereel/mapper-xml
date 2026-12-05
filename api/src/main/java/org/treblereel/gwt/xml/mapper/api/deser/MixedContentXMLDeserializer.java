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
package org.treblereel.gwt.xml.mapper.api.deser;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;
import org.treblereel.gwt.xml.mapper.api.MiscNode;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializationContext;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializer;
import org.treblereel.gwt.xml.mapper.api.XMLDeserializerParameters;
import org.treblereel.gwt.xml.mapper.api.XmlFragment;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;

/**
 * Reads the whole content of an element with mixed content ({@code @XmlMixed}) into a list: each
 * run of text, whitespace included, becomes a {@code String}, each child element the bean its
 * alternative maps it to. Adjacent text and CDATA are joined. Child elements without an alternative
 * are kept as {@link XmlFragment}s when the property is also {@code @XmlAnyElement}, else skipped.
 * The reader starts on the start tag of the element and ends on its end tag.
 */
public class MixedContentXMLDeserializer extends XMLDeserializer<List<Object>> {

  private final Function<String, XMLDeserializer<?>> alternatives;
  private boolean keepUnknownElements;

  protected MixedContentXMLDeserializer(Function<String, XMLDeserializer<?>> alternatives) {
    this.alternatives = alternatives;
  }

  /**
   * Keeps the child elements without an alternative as {@link XmlFragment}s, for a property that is
   * also {@code @XmlAnyElement}.
   *
   * @return this deserializer
   */
  public MixedContentXMLDeserializer keepUnknownElements() {
    this.keepUnknownElements = true;
    return this;
  }

  /**
   * @param alternatives the deserializer for a child element name, or null when it has none
   * @return a new deserializer
   */
  public static MixedContentXMLDeserializer newInstance(
      Function<String, XMLDeserializer<?>> alternatives) {
    return new MixedContentXMLDeserializer(alternatives);
  }

  @Override
  protected List<Object> doDeserialize(
      XMLReader reader, XMLDeserializationContext ctx, XMLDeserializerParameters params)
      throws XMLStreamException {
    List<Object> result = new ArrayList<>();
    ElementOrder order = ctx.getElementOrder();
    boolean preserve = reader.isPreserveWhitespace();
    reader.setPreserveWhitespace(true);
    try {
      StringBuilder text = null;
      List<ElementOrder.TextPart> parts = new ArrayList<>();
      reader.next();
      while (true) {
        List<MiscNode> misc = reader.drainMisc();
        if (!misc.isEmpty() && order != null) {
          // a kept comment ends the text before it
          text = flush(result, text, parts, order);
          for (MiscNode node : misc) {
            order.recordMisc(result, node);
          }
        }
        int event = reader.peek();
        if (event == XMLStreamConstants.CHARACTERS
            || event == XMLStreamConstants.CDATA
            || event == XMLStreamConstants.SPACE) {
          if (text == null) {
            text = new StringBuilder();
          }
          String piece = reader.rowValue();
          text.append(piece);
          if (order != null) {
            List<ElementOrder.TextPart> pieces = reader.getTextParts();
            if (pieces != null) {
              parts.addAll(pieces);
            } else {
              parts.add(new ElementOrder.TextPart(piece, event == XMLStreamConstants.CDATA));
            }
          }
        } else if (event == XMLStreamConstants.START_ELEMENT) {
          Object value = readElement(reader, ctx, params);
          if (value != null) {
            // a skipped element does not end the text around it
            text = flush(result, text, parts, order);
            add(result, value, value, order);
          }
          // comments inside a child that is not a bean are not kept
          reader.drainMisc();
        } else if (event == XMLStreamConstants.END_ELEMENT
            || event == XMLStreamConstants.END_DOCUMENT
            || !reader.hasNext()) {
          flush(result, text, parts, order);
          return result;
        }
        reader.next();
      }
    } finally {
      reader.setPreserveWhitespace(preserve);
    }
  }

  /**
   * Reads one child element; the reader ends on its end tag.
   *
   * @return the item, or null if the element is skipped
   */
  protected Object readElement(
      XMLReader reader, XMLDeserializationContext ctx, XMLDeserializerParameters params)
      throws XMLStreamException {
    XMLDeserializer<?> deserializer = alternatives.apply(XMLDeserializer.choiceTagOf(reader));
    if (deserializer != null) {
      return deserializer.deserialize(reader, ctx, params);
    }
    if (keepUnknownElements) {
      return new XmlFragment(reader.nextFragment());
    }
    skipElement(reader);
    return null;
  }

  private static StringBuilder flush(
      List<Object> result,
      StringBuilder text,
      List<ElementOrder.TextPart> parts,
      ElementOrder order) {
    if (text != null && text.length() > 0) {
      String value = text.toString();
      if (!ElementOrder.isPlain(parts)) {
        order.recordMixedText(result, value, result.size(), parts);
        result.add(value);
      } else {
        add(result, value, value, order);
      }
    }
    parts.clear();
    return null;
  }

  private static void add(List<Object> result, Object value, Object anchor, ElementOrder order) {
    if (order != null) {
      order.recordMixedItem(result, anchor, result.size());
    }
    result.add(value);
  }

  /** Moves the reader from the start of an element to its matching end. */
  protected static void skipElement(XMLReader reader) throws XMLStreamException {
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
}
