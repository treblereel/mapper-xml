/*
 * Copyright © 2020 Treblereel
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

package org.treblereel.gwt.xml.mapper.client.tests;

import static org.junit.Assert.assertEquals;

import com.google.j2cl.junit.apt.J2clTestInput;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/**
 * The input is a {@link String}, so its characters are already decoded: neither the platform
 * default charset nor the encoding named in the XML declaration may change them.
 */
@J2clTestInput(EncodingTest.class)
public class EncodingTest {

  // Non-ASCII content is written with unicode escapes so the test does not depend on the
  // encoding of this source file.
  private static final String CYRILLIC = "\u041f\u0440\u0438\u0432\u0435\u0442";
  private static final String LATIN = "caf\u00e9";

  private final EncodingTest_Text_XMLMapperImpl mapper = EncodingTest_Text_XMLMapperImpl.INSTANCE;

  @Test
  public void testNonAsciiWithUtf8Declaration() throws XMLStreamException {
    String xml =
        "<?xml version='1.0' encoding='UTF-8'?><Text><value>" + CYRILLIC + "</value></Text>";
    assertEquals(CYRILLIC, mapper.read(xml).value);
  }

  @Test
  public void testNonAsciiWithNonUtf8Declaration() throws XMLStreamException {
    String xml =
        "<?xml version='1.0' encoding='ISO-8859-1'?><Text><value>" + LATIN + "</value></Text>";
    assertEquals(LATIN, mapper.read(xml).value);
  }

  @Test
  public void testNonAsciiRoundTrip() throws XMLStreamException {
    Text text = new Text();
    text.value = CYRILLIC + " " + LATIN;
    assertEquals(text.value, mapper.read(mapper.write(text)).value);
  }

  @XMLMapper
  public static class Text {
    public String value;
  }
}
