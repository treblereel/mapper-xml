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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.repeatable;

import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementRef;
import jakarta.xml.bind.annotation.adapters.HexBinaryAdapter;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.util.List;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelementref.JarTask;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelementref.JavacTask;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelementref.Task;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelements.Circle;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelements.Shape;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelements.Square;

/** Repeated @XmlElement and @XmlElementRef, without the @XmlElements and @XmlElementRefs. */
@XMLMapper
public class Parcel {

  @XmlElement(name = "circle", type = Circle.class)
  @XmlElement(name = "square", type = Square.class, namespace = "urn:sq")
  public Shape shape;

  @XmlElementRef(name = "jar", type = JarTask.class)
  @XmlElementRef(name = "javac", type = JavacTask.class)
  public List<Task> tasks;

  public Meters length;

  public Grams weight;

  @XmlJavaTypeAdapter(HexBinaryAdapter.class)
  public byte[] checksum;
}
