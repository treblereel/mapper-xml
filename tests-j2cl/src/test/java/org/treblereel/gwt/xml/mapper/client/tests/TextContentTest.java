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
import jakarta.xml.bind.annotation.XmlCData;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/** Text and CDATA content must reach the bean unchanged, whatever its length or markup. */
@J2clTestInput(TextContentTest.class)
public class TextContentTest {

  private static final String MARKUP = "<p>a</p>\n  <p>b</p>";

  private final TextContentTest_Script_XMLMapperImpl mapper =
      TextContentTest_Script_XMLMapperImpl.INSTANCE;

  @Test
  public void testCDataWithWhitespaceBetweenTags() throws XMLStreamException {
    String xml = "<script><body><![CDATA[" + MARKUP + "]]></body></script>";
    assertEquals(MARKUP, mapper.read(xml).body);
  }

  @Test
  public void testCDataWithWhitespaceBetweenTagsRoundTrip() throws XMLStreamException {
    Script script = new Script();
    script.body = MARKUP;
    assertEquals(MARKUP, mapper.read(mapper.write(script)).body);
  }

  @Test
  public void testIndentedDocument() throws XMLStreamException {
    String xml =
        "<?xml version='1.0' encoding='UTF-8'?>\n"
            + "<script>\n"
            + "  <name>main</name>\n"
            + "  <body><![CDATA[a > b]]></body>\n"
            + "</script>\n";
    Script script = mapper.read(xml);
    assertEquals("main", script.name);
    assertEquals("a > b", script.body);
  }

  @Test
  public void testLongText() throws XMLStreamException {
    String longText = repeat("0123456789", 1000);
    assertEquals(longText, mapper.read("<script><name>" + longText + "</name></script>").name);
  }

  @Test
  public void testLongTextRoundTrip() throws XMLStreamException {
    Script script = new Script();
    script.name = repeat("0123456789", 1000);
    script.body = repeat(MARKUP, 500);
    Script result = mapper.read(mapper.write(script));
    assertEquals(script.name, result.name);
    assertEquals(script.body, result.body);
  }

  private static String repeat(String value, int times) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < times; i++) {
      sb.append(value);
    }
    return sb.toString();
  }

  @XMLMapper
  public static class Script {
    public String name;
    @XmlCData public String body;
  }
}
