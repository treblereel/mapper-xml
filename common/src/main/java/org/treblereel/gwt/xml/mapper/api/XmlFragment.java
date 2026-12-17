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
 * An element the model does not map, kept as raw markup with its whole subtree, so that it is
 * written back as it was: content of a foreign vocabulary such as SVG or MathML, or of {@code
 * xs:any}. The markup is self-contained: the namespaces it uses are declared on its root element.
 * Properties annotated with {@code @XmlAnyElement} hold such fragments.
 */
public final class XmlFragment {

  private final String xml;

  /**
   * @param xml the markup of one element
   */
  public XmlFragment(String xml) {
    if (xml == null) {
      throw new NullPointerException("xml == null");
    }
    this.xml = xml;
  }

  /**
   * @return the markup of the element
   */
  public String getXml() {
    return xml;
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof XmlFragment && xml.equals(((XmlFragment) o).xml);
  }

  @Override
  public int hashCode() {
    return xml.hashCode();
  }

  @Override
  public String toString() {
    return xml;
  }
}
