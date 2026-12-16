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
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.util.List;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/** Primitives, boxed values, a wrapped list, a nested record, an enum and an adapter. */
@XMLMapper
public record Person(
    @XmlAttribute String id,
    String name,
    Integer age,
    boolean active,
    @XmlElementWrapper(name = "tags") @XmlElement(name = "tag") List<String> tags,
    Address address,
    Color color,
    @XmlJavaTypeAdapter(CelsiusAdapter.class) Celsius temperature) {}
