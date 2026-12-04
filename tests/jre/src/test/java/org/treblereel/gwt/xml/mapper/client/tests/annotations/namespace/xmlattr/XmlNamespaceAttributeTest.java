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
package org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.xmlattr;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.xmlattr.w.Wrapper;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.xmlattr.w.Wrapper_XMLMapperImpl;

/** Attributes in the XML namespace use the xml prefix, which is never declared. */
@J2clTestInput(XmlNamespaceAttributeTest.class)
public class XmlNamespaceAttributeTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  @Test
  public void testXmlLang() throws XMLStreamException {
    Text_XMLMapperImpl mapper = Text_XMLMapperImpl.INSTANCE;
    String xml = "<text xml:lang=\"en\" xml:space=\"preserve\">a  b</text>";
    Text text = mapper.read(xml);
    assertEquals("en", text.lang);
    assertEquals("preserve", text.space);
    assertEquals("a  b", text.value);
    String written = mapper.write(text);
    assertEquals(DECLARATION + xml, written);
    assertFalse(written, written.contains("xmlns:xml"));
  }

  @Test
  public void testXmlLangUnderDefaultNamespace() throws XMLStreamException {
    Text text = new Text();
    text.lang = "de";
    text.value = "t";
    Wrapper wrapper = new Wrapper();
    wrapper.text = text;
    String written = Wrapper_XMLMapperImpl.INSTANCE.write(wrapper);
    assertTrue(written, written.contains("xml:lang=\"de\""));
    assertFalse(written, written.contains("xmlns:xml"));
    assertEquals("de", Wrapper_XMLMapperImpl.INSTANCE.read(written).text.lang);
  }
}
