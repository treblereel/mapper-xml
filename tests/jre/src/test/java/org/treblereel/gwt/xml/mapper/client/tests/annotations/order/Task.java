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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.order;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlElements;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.List;
import java.util.Set;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

@XMLMapper
@XmlRootElement(name = "task")
public class Task {

  @XmlAttribute public String id;

  @XmlAttribute public String name;

  public String title;

  public String comment;

  public String owner;

  @XmlElement(nillable = true)
  public String due;

  public List<String> alias;

  public List<String> phone;

  public Set<String> codes;

  public Step step;

  public List<Step> steps;

  @XmlElementWrapper(name = "tags")
  public List<String> tag;

  @XmlElements({
    @XmlElement(name = "note", type = Note.class),
    @XmlElement(name = "link", type = Link.class)
  })
  public List<Item> items;
}
