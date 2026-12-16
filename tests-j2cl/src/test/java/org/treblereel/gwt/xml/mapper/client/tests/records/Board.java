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

import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlIDREF;
import java.util.List;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/** A class that holds records: in a list, as alternatives, as simple content and by reference. */
@XMLMapper
public class Board {

  public List<Point> points;

  @XmlElement(name = "circle", type = Circle.class)
  @XmlElement(name = "square", type = Square.class)
  public List<Shape> shapes;

  public Note note;

  @XmlElement(name = "tag")
  public List<Tag> tags;

  @XmlIDREF public Tag selected;
}
