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

/**
 * A node of a document that is not an element or text: a comment, a processing instruction or the
 * {@code DOCTYPE}. The mapper keeps them in an {@link ElementOrder} so that they can be written
 * back where they were.
 */
public final class MiscNode {

  /** What a node is. */
  public enum Kind {
    COMMENT,
    PROCESSING_INSTRUCTION,
    DOCTYPE
  }

  private final Kind kind;
  private final String text;
  private final String target;
  private final String name;
  private final String publicId;
  private final String systemId;
  private final String internalSubset;

  private MiscNode(
      Kind kind,
      String text,
      String target,
      String name,
      String publicId,
      String systemId,
      String internalSubset) {
    this.kind = kind;
    this.text = text;
    this.target = target;
    this.name = name;
    this.publicId = publicId;
    this.systemId = systemId;
    this.internalSubset = internalSubset;
  }

  /**
   * @param text the text of the comment, without {@code <!--} and {@code -->}
   * @return a comment
   */
  public static MiscNode comment(String text) {
    return new MiscNode(Kind.COMMENT, text, null, null, null, null, null);
  }

  /**
   * @param target the target of the processing instruction
   * @param data its data, possibly empty
   * @return a processing instruction
   */
  public static MiscNode processingInstruction(String target, String data) {
    return new MiscNode(Kind.PROCESSING_INSTRUCTION, data, target, null, null, null, null);
  }

  /**
   * @param name the root element name the {@code DOCTYPE} declares
   * @param publicId its public id, or null
   * @param systemId its system id, or null
   * @param internalSubset its internal subset without the brackets, or null
   * @return a {@code DOCTYPE}
   */
  public static MiscNode doctype(
      String name, String publicId, String systemId, String internalSubset) {
    return new MiscNode(Kind.DOCTYPE, null, null, name, publicId, systemId, internalSubset);
  }

  public Kind getKind() {
    return kind;
  }

  /**
   * @return the text of a comment, the data of a processing instruction, else null
   */
  public String getText() {
    return text;
  }

  /**
   * @return the target of a processing instruction, else null
   */
  public String getTarget() {
    return target;
  }

  /**
   * @return the data of a processing instruction, else null
   */
  public String getData() {
    return kind == Kind.PROCESSING_INSTRUCTION ? text : null;
  }

  /**
   * @return the root element name of a {@code DOCTYPE}, else null
   */
  public String getName() {
    return name;
  }

  /**
   * @return the public id of a {@code DOCTYPE}, or null
   */
  public String getPublicId() {
    return publicId;
  }

  /**
   * @return the system id of a {@code DOCTYPE}, or null
   */
  public String getSystemId() {
    return systemId;
  }

  /**
   * @return the internal subset of a {@code DOCTYPE}, or null
   */
  public String getInternalSubset() {
    return internalSubset;
  }

  @Override
  public String toString() {
    switch (kind) {
      case COMMENT:
        return "<!--" + text + "-->";
      case PROCESSING_INSTRUCTION:
        return "<?" + target + (text == null || text.isEmpty() ? "" : " " + text) + "?>";
      default:
        return doctypeDeclaration();
    }
  }

  /**
   * @return the {@code DOCTYPE} declaration built from its parts
   */
  public String doctypeDeclaration() {
    StringBuilder result = new StringBuilder("<!DOCTYPE ").append(name);
    if (publicId != null) {
      result.append(" PUBLIC \"").append(publicId).append("\"");
      if (systemId != null) {
        result.append(" \"").append(systemId).append("\"");
      }
    } else if (systemId != null) {
      result.append(" SYSTEM \"").append(systemId).append("\"");
    }
    if (internalSubset != null && !internalSubset.isEmpty()) {
      result.append(" [").append(internalSubset).append("]");
    }
    return result.append(">").toString();
  }
}
