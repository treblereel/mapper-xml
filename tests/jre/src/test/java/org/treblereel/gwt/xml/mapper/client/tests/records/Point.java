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

package org.treblereel.gwt.xml.mapper.client.tests.records;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlTransient;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/** An attribute, a renamed element, a transient component and a compact constructor. */
@XMLMapper
@XmlRootElement(name = "point")
public record Point(
    @XmlAttribute int x, @XmlElement(name = "why") int y, @XmlTransient String label) {

  public Point {
    if (x < 0) {
      throw new IllegalArgumentException("x must not be negative: " + x);
    }
  }

  public Point(int x, int y) {
    this(x, y, null);
  }
}
