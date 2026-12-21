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

import java.util.List;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.exception.XMLDeserializationException;
import org.treblereel.gwt.xml.mapper.api.exception.XMLSerializationException;
import org.treblereel.gwt.xml.mapper.api.stream.XMLReader;
import org.treblereel.gwt.xml.mapper.api.stream.XMLWriter;

/**
 * Base implementation of {@link ObjectMapper}. It delegates the serialization/deserialization to a
 * serializer/deserializer.
 *
 * @author Nicolas Morel
 * @version $Id: $
 */
public abstract class AbstractObjectMapper<T> implements ObjectMapper<T> {

  private final String rootName;

  private XMLDeserializer<T> deserializer;

  private XMLSerializer<T> serializer;

  /**
   * Constructor for AbstractObjectMapper.
   *
   * @param rootName a {@link java.lang.String} object.
   */
  protected AbstractObjectMapper(String rootName) {
    this.rootName = rootName;
  }

  /** {@inheritDoc} */
  @Override
  public T read(String in) throws XMLDeserializationException, XMLStreamException {
    return read(in, DefaultXMLDeserializationContext.builder().build());
  }

  /** {@inheritDoc} */
  public T read(String in, XMLDeserializationContext ctx)
      throws XMLDeserializationException, XMLStreamException {
    XMLReader reader = ctx.newXMLReader(in);

    try {
      ElementOrder order = ctx.getElementOrder();
      List<MiscNode> prolog = null;
      if (order != null) {
        // what precedes the root element is the prolog of the document
        while (reader.peek() != XMLStreamConstants.START_ELEMENT && reader.hasNext()) {
          reader.next();
        }
        prolog = reader.drainMisc();
      }
      // a deserializer of its own: bean deserializers keep the state of the read they are in, so
      // one shared by threads reading at the same time mixes their documents
      T result = newDeserializer(reader).deserialize(reader, ctx);
      // read on to the end, so that what follows the root element is checked as well: the parser
      // of the browser rejects a document that is not well-formed after its root, so must this one
      while (reader.hasNext() && reader.peek() != XMLStreamConstants.END_DOCUMENT) {
        reader.next();
      }
      if (order != null && result != null) {
        order.recordProlog(result, prolog);
        order.recordEpilog(result, reader.drainMisc());
        order.recordDeclaration(result, hasDeclaration(in));
      }
      ctx.resolveIdReferences();
      return result;
    } catch (XMLDeserializationException e) {
      // already logged, we just throw it
      throw e;
    } catch (RuntimeException e) {
      throw ctx.traceError(e, reader);
    }
  }

  /**
   * {@inheritDoc}
   *
   * <p>Getter for the field <code>deserializer</code>.
   */
  @Override
  public XMLDeserializer<T> getDeserializer(XMLReader reader) {
    if (null == deserializer) {
      deserializer = newDeserializer(reader);
    }
    return deserializer;
  }

  /**
   * Instantiates a new deserializer
   *
   * @return a new deserializer
   */
  protected abstract XMLDeserializer<T> newDeserializer(XMLReader reader);

  /** {@inheritDoc} */
  @Override
  public String write(T value) throws XMLSerializationException, XMLStreamException {
    return write(value, DefaultXMLSerializationContext.builder().build());
  }

  /** {@inheritDoc} */
  public String write(T value, XMLSerializationContext ctx)
      throws XMLSerializationException, XMLStreamException {
    XMLWriter writer = ctx.newXMLWriter();
    try {
      ElementOrder order = ctx.getElementOrder();
      if (order != null && value != null) {
        writeMisc(writer, order.prologOf(value));
      }
      // a serializer of its own, for the same reason as in read
      ((XMLSerializer<T>) newSerializer()).serialize(writer, value, ctx);
      if (order != null && value != null) {
        writeMisc(writer, order.epilogOf(value));
      }
      String output = writer.getOutput();
      Boolean declared =
          order != null && value != null && ctx.isDocumentAsRead()
              ? order.declarationOf(value)
              : null;
      return declared == null ? output : asRead(output, declared, ctx.isPrettyPrint());
    } catch (XMLSerializationException e) {
      // already logged, we just throw it
      throw new Error(e);
    } catch (RuntimeException e) {
      throw ctx.traceError(value, e, writer);
    } catch (Exception e) {
      throw new Error(e);
    } finally {
      writer.close();
    }
  }

  /** The XML declaration that the writers put first. */
  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  /**
   * @return true if a document begins with an XML declaration, after a byte order mark
   */
  static boolean hasDeclaration(String in) {
    int start = in.startsWith("\uFEFF") ? 1 : 0;
    return in.startsWith("<?xml", start)
        && in.length() > start + 5
        && Character.isWhitespace(in.charAt(start + 5));
  }

  /**
   * Gives a document written for a bean that was read the declaration only if the document read had
   * one, with double quotes, and, when pretty-printed, one line break at its end.
   */
  static String asRead(String output, boolean declared, boolean prettyPrint) {
    String body = output;
    if (body.startsWith(DECLARATION)) {
      body = body.substring(DECLARATION.length());
      while (body.startsWith("\n") || body.startsWith("\r")) {
        body = body.substring(1);
      }
    }
    StringBuilder result = new StringBuilder();
    if (declared) {
      result.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
      result.append(prettyPrint ? "\n" : "");
    }
    result.append(body);
    if (prettyPrint) {
      int end = result.length();
      while (end > 0 && (result.charAt(end - 1) == '\n' || result.charAt(end - 1) == '\r')) {
        end--;
      }
      result.setLength(end);
      result.append('\n');
    }
    return result.toString();
  }

  private static void writeMisc(XMLWriter writer, List<MiscNode> nodes) throws XMLStreamException {
    if (nodes == null) {
      return;
    }
    for (MiscNode node : nodes) {
      if (node.getKind() == MiscNode.Kind.DOCTYPE) {
        writer.writeDoctype(node);
      } else if (node.getKind() == MiscNode.Kind.COMMENT) {
        writer.writeComment(node.getText());
      } else {
        writer.writeProcessingInstruction(node.getTarget(), node.getData());
      }
    }
  }

  /**
   * {@inheritDoc}
   *
   * <p>Getter for the field <code>serializer</code>.
   */
  @Override
  public XMLSerializer<T> getSerializer() {
    if (null == serializer) {
      serializer = (XMLSerializer<T>) newSerializer();
    }
    return serializer;
  }

  /**
   * Instantiates a new serializer
   *
   * @return a new serializer
   */
  protected abstract XMLSerializer<?> newSerializer();
}
