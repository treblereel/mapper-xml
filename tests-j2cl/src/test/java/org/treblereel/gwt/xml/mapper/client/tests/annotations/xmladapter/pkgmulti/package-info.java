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

/** Several package-level adapters: every one of them must be applied, not only the first. */
@XmlJavaTypeAdapters({
  @XmlJavaTypeAdapter(value = CelsiusAdapter.class, type = Celsius.class),
  @XmlJavaTypeAdapter(value = KelvinAdapter.class, type = Kelvin.class),
})
package org.treblereel.gwt.xml.mapper.client.tests.annotations.xmladapter.pkgmulti;

import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapters;
