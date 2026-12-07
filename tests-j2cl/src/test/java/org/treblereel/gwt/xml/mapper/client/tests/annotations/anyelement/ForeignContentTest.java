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
package org.treblereel.gwt.xml.mapper.client.tests.annotations.anyelement;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.google.j2cl.junit.apt.J2clTestInput;
import java.util.ArrayList;
import java.util.Arrays;
import javax.xml.stream.XMLStreamException;
import org.junit.Test;
import org.treblereel.gwt.xml.mapper.api.DefaultXMLSerializationContext;
import org.treblereel.gwt.xml.mapper.api.XmlFragment;
import org.treblereel.gwt.xml.mapper.api.exception.XMLSerializationException;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.order.Task;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.order.Task_XMLMapperImpl;

/** Elements no property maps are kept as raw markup with @XmlAnyElement. */
@J2clTestInput(ForeignContentTest.class)
public class ForeignContentTest {

  private static final String DECLARATION = "<?xml version='1.0' encoding='UTF-8'?>";

  private final Figure_XMLMapperImpl figures = Figure_XMLMapperImpl.INSTANCE;
  private final Foreign_XMLMapperImpl foreigns = Foreign_XMLMapperImpl.INSTANCE;
  private final Para_XMLMapperImpl paras = Para_XMLMapperImpl.INSTANCE;

  @Test
  public void testSvgInNoNamespaceBean() throws XMLStreamException {
    String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"><circle r=\"1\"/></svg>";
    String xml = "<figure><title>T</title>" + svg + "</figure>";
    Figure figure = figures.read(xml);
    assertEquals("T", figure.title);
    assertEquals(Arrays.<Object>asList(new XmlFragment(svg)), figure.any);
    assertEquals(DECLARATION + xml, figures.write(figure));
  }

  @Test
  public void testRepeatedUnknown() throws XMLStreamException {
    String xml = "<figure><x/><y>1</y></figure>";
    Figure figure = figures.read(xml);
    assertEquals(
        Arrays.<Object>asList(new XmlFragment("<x/>"), new XmlFragment("<y>1</y>")), figure.any);
    assertEquals(DECLARATION + xml, figures.write(figure));
  }

  @Test
  public void testSingleObject() throws XMLStreamException {
    String xml = "<foreign><m:math xmlns:m=\"urn:m\"/></foreign>";
    Foreign foreign = foreigns.read(xml);
    assertEquals(new XmlFragment("<m:math xmlns:m=\"urn:m\"/>"), foreign.one);
    assertEquals(DECLARATION + xml, foreigns.write(foreign));
  }

  @Test
  public void testFragmentInMixed() throws XMLStreamException {
    String xml = "<para>a<q>z</q>b<b>c</b></para>";
    Para para = paras.read(xml);
    assertEquals(4, para.content.size());
    assertEquals("a", para.content.get(0));
    assertEquals(new XmlFragment("<q>z</q>"), para.content.get(1));
    assertEquals("b", para.content.get(2));
    assertEquals(Arrays.<Object>asList("c"), ((Bold) para.content.get(3)).content);
    assertEquals(DECLARATION + xml, paras.write(para));
  }

  @Test
  public void testVerbatimInside() throws XMLStreamException {
    String fragment = "<x>\n  <!--c--><![CDATA[d]]> </x>";
    String xml = "<figure>" + fragment + "</figure>";
    Figure figure = figures.read(xml);
    assertEquals(Arrays.<Object>asList(new XmlFragment(fragment)), figure.any);
    assertEquals(DECLARATION + xml, figures.write(figure));
  }

  @Test
  public void testInheritedPrefix() throws XMLStreamException {
    Figure figure = figures.read("<figure xmlns:s=\"urn:s\"><s:x/></figure>");
    assertEquals(Arrays.<Object>asList(new XmlFragment("<s:x xmlns:s=\"urn:s\"/>")), figure.any);
  }

  @Test
  public void testPrettyPrintLeavesFragment() throws XMLStreamException {
    Figure figure = new Figure();
    figure.title = "T";
    figure.any = new ArrayList<>(Arrays.<Object>asList(new XmlFragment("<x><y/></x>")));
    assertEquals(
        DECLARATION + "\n<figure>\n  <title>T</title>\n  <x><y/></x>\n</figure>",
        figures.write(figure, DefaultXMLSerializationContext.builder().prettyPrint(true).build()));
  }

  @Test
  public void testMalformedFragment() throws XMLStreamException {
    Figure figure = new Figure();
    figure.any = new ArrayList<>(Arrays.<Object>asList(new XmlFragment("<x>")));
    try {
      figures.write(figure);
      fail("a malformed fragment must not be written");
    } catch (Error expected) {
      // the mapper wraps every XMLSerializationException in an Error
      assertTrue(expected.getCause() instanceof XMLSerializationException);
    }
  }

  @Test
  public void testBeanWithoutAnyDrops() throws XMLStreamException {
    Task_XMLMapperImpl tasks = Task_XMLMapperImpl.INSTANCE;
    Task task = tasks.read("<task><title>T</title><zzz/></task>");
    assertEquals(tasks.write(tasks.read("<task><title>T</title></task>")), tasks.write(task));
  }
}
