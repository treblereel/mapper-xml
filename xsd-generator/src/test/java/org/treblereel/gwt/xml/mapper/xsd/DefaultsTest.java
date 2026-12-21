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
package org.treblereel.gwt.xml.mapper.xsd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.treblereel.gwt.xml.mapper.xsd.IntegrationTest.DECLARATION;
import static org.treblereel.gwt.xml.mapper.xsd.IntegrationTest.build;
import static org.treblereel.gwt.xml.mapper.xsd.IntegrationTest.mapper;
import static org.treblereel.gwt.xml.mapper.xsd.IntegrationTest.read;
import static org.treblereel.gwt.xml.mapper.xsd.IntegrationTest.roundTrip;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLDeserializationContext;

/**
 * The default and fixed values of attributes: the field keeps what the document has, so a document
 * is written as read, and {@code get...OrDefault()} gives the value the schema supplies when it has
 * none, as a validating parser would.
 */
class DefaultsTest {

  @TempDir static Path dir;
  static Object topicMapper;

  @BeforeAll
  static void generate() throws Exception {
    ClassLoader loader =
        build(GeneratorOptions.builder().defaultPackage("com.df"), dir, "xsd/it/defaults.xsd");
    topicMapper = mapper(loader, "com.df.Topic");
  }

  static Object topic(String xml) throws Exception {
    return read(topicMapper, xml, DefaultXMLDeserializationContext.builder().build());
  }

  static Object call(Object bean, String method) throws Exception {
    return bean.getClass().getMethod(method).invoke(bean);
  }

  @Test
  void absentAttributesGetTheirDefaults() throws Exception {
    Object topic = topic("<topic id=\"t\"/>");
    assertNull(call(topic, "getClazz"));
    assertEquals("- topic/topic ", call(topic, "getClazzOrDefault"));
    assertEquals("YES", ((Enum<?>) call(topic, "getTocOrDefault")).name());
    assertEquals("1.3", call(topic, "getVersionOrDefault"));
    assertEquals(Boolean.FALSE, call(topic, "getDraftOrDefault"));
    assertEquals(2, call(topic, "getLevelOrDefault"));
  }

  @Test
  void presentAttributesWin() throws Exception {
    Object topic =
        topic(
            "<topic class=\"- topic/topic concept/concept \" toc=\"no\" draft=\"true\" level=\"5\"/>");
    assertEquals("- topic/topic concept/concept ", call(topic, "getClazzOrDefault"));
    assertEquals("NO", ((Enum<?>) call(topic, "getTocOrDefault")).name());
    assertEquals(Boolean.TRUE, call(topic, "getDraftOrDefault"));
    assertEquals(5, call(topic, "getLevelOrDefault"));
  }

  /** A use that sets its own default overrides the one of the global attribute it refers to. */
  @Test
  void useOverridesTheDeclaration() throws Exception {
    Object topic = topic("<topic><p>x</p></topic>");
    Object p = ((List<?>) call(topic, "getP")).get(0);
    assertEquals("- topic/p ", call(p, "getClazzOrDefault"));
  }

  /** Defaults are not written into a document that had none. */
  @Test
  void defaultsAreNotWritten() throws Exception {
    String xml = "<topic id=\"t\"><p>x</p></topic>";
    assertEquals(DECLARATION + xml, roundTrip(topicMapper, xml));
  }

  /** An attribute without a default gets no extra method. */
  @Test
  void noDefaultNoMethod() throws Exception {
    Object topic = topic("<topic/>");
    assertThrows(NoSuchMethodException.class, () -> topic.getClass().getMethod("getIdOrDefault"));
  }
}
