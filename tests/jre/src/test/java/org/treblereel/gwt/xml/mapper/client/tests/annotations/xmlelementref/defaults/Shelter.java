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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.xmlelementref.defaults;

import jakarta.xml.bind.annotation.XmlElementRef;
import jakarta.xml.bind.annotation.XmlElementRefs;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.List;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/** The element of a reference without a name is the root element of the referenced type. */
@XMLMapper
@XmlRootElement(name = "shelter")
public class Shelter {

  @XmlElementRefs({@XmlElementRef(type = Kitten.class), @XmlElementRef(type = Hound.class)})
  public List<Pet> pets;
}
