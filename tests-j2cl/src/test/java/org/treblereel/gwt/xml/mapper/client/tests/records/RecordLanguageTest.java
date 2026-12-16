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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.google.j2cl.junit.apt.J2clTestInput;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlTransient;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

/** Records are a language feature the platform must support, no mapper is involved here. */
@J2clTestInput(RecordLanguageTest.class)
public class RecordLanguageTest {

  record Point(@XmlAttribute int x, @XmlElement(name = "why") int y, @XmlTransient String label) {
    Point {
      if (x < 0) {
        throw new IllegalArgumentException("x");
      }
    }
  }

  record Box<T>(List<T> items) {}

  @Test
  public void testRecord() {
    Point point = new Point(1, 2, "a");
    assertEquals(1, point.x());
    assertEquals(2, point.y());
    assertEquals("a", point.label());
    assertEquals(new Point(1, 2, "a"), point);
    assertEquals(new Point(1, 2, "a").hashCode(), point.hashCode());
    assertEquals(2, new Box<>(Arrays.asList("a", "b")).items().size());
    try {
      new Point(-1, 0, null);
      fail();
    } catch (IllegalArgumentException expected) {
    }
  }
}
