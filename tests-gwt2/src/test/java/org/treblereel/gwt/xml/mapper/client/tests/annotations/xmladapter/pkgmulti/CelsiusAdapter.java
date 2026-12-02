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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.xmladapter.pkgmulti;

import jakarta.xml.bind.annotation.adapters.XmlAdapter;

public class CelsiusAdapter extends XmlAdapter<String, Celsius> {

  @Override
  public Celsius unmarshal(String v) throws Exception {
    return new Celsius(v);
  }

  @Override
  public String marshal(Celsius v) throws Exception {
    return v.getValue();
  }
}
