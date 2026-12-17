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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.accessororder;

import com.google.gwt.junit.client.GWTTestCase;
import javax.xml.stream.XMLStreamException;

/**
 * @XmlAccessorOrder(ALPHABETICAL) sorts the properties of the class by name.
 */
public class AccessorOrderTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  public void testAlphabeticalOrder() throws XMLStreamException {
    Sorted sorted = new Sorted();
    sorted.b1 = "1";
    sorted.b2 = "2";
    sorted.alpha = "a";
    sorted.mid = "m";
    sorted.zeta = "z";

    assertEquals(
        "<?xml version='1.0' encoding='UTF-8'?><sorted><b2>2</b2><b1>1</b1>"
            + "<alpha>a</alpha><mid>m</mid><zeta>z</zeta></sorted>",
        Sorted_XMLMapperImpl.INSTANCE.write(sorted));
  }
}
