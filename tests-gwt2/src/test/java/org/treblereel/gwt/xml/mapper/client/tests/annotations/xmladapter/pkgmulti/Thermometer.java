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

import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

@XMLMapper
public class Thermometer {

  private Celsius celsius;

  private Kelvin kelvin;

  public Celsius getCelsius() {
    return celsius;
  }

  public void setCelsius(Celsius celsius) {
    this.celsius = celsius;
  }

  public Kelvin getKelvin() {
    return kelvin;
  }

  public void setKelvin(Kelvin kelvin) {
    this.kelvin = kelvin;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Thermometer)) return false;
    Thermometer that = (Thermometer) o;
    return (celsius != null ? celsius.equals(that.celsius) : that.celsius == null)
        && (kelvin != null ? kelvin.equals(that.kelvin) : that.kelvin == null);
  }

  @Override
  public int hashCode() {
    return 31 * (celsius != null ? celsius.hashCode() : 0)
        + (kelvin != null ? kelvin.hashCode() : 0);
  }
}
