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

import com.google.gwt.junit.client.GWTTestCase;
import jakarta.xml.bind.annotation.XmlAttribute;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;

/**
 * A document that is not well-formed is rejected with an {@link XMLStreamException}, on the JVM and
 * in the browser alike, wherever the error is: in the root element, before it or after it.
 */
public class WellFormednessTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private final WellFormednessTest_Topic_XMLMapperImpl mapper =
      WellFormednessTest_Topic_XMLMapperImpl.INSTANCE;

  public void testWrongCloseTag() {
    assertRejected("<topic id=\"t\"><title>T</titel></topic>");
  }

  public void testUnclosedRoot() {
    assertRejected("<topic id=\"t\"><title>T</title>");
  }

  public void testErrorInUnknownElement() {
    assertRejected("<topic id=\"t\"><other><x></other><title>T</title></topic>");
  }

  public void testPlainText() {
    assertRejected("hello");
  }

  public void testEmpty() {
    assertRejected("");
  }

  public void testTextAfterRoot() {
    assertRejected("<topic id=\"t\"><title>T</title></topic>junk");
  }

  public void testSecondRoot() {
    assertRejected("<topic id=\"t\"><title>T</title></topic><topic/>");
  }

  public void testCommentsAndInstructionsAfterRoot() throws XMLStreamException {
    Topic topic = mapper.read("<topic id=\"t\"><title>T</title></topic>\n<!--c-->\n<?pi d?>\n");
    assertEquals("t", topic.id);
    assertEquals("T", topic.title);
  }

  private void assertRejected(String xml) {
    try {
      mapper.read(xml);
    } catch (XMLStreamException e) {
      return;
    }
    fail("not well-formed, but read: " + xml);
  }

  @XMLMapper
  public static class Topic {
    @XmlAttribute public String id;
    public String title;
  }
}
