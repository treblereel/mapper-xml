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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.factory;

import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/** Created by its own factory method: it has no no-arg constructor. */
@XMLMapper
@XmlRootElement(name = "money")
@XmlType(factoryMethod = "zero")
public class Money {

  public String currency;

  public int amount;

  private Money(String currency) {
    this.currency = currency;
  }

  public static Money zero() {
    return new Money("EUR");
  }
}
