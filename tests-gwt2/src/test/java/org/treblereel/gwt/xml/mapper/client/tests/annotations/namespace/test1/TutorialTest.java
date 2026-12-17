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
package org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.test1;

import com.google.gwt.junit.client.GWTTestCase;
import java.util.ArrayList;
import java.util.List;
import javax.xml.stream.XMLStreamException;
import org.treblereel.gwt.xml.mapper.client.tests.XmlAssert;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.test1.ci.Tutorial;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.test1.ci.Tutorial_XMLMapperImpl;
import org.treblereel.gwt.xml.mapper.client.tests.annotations.namespace.test1.cl.Name;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 4/28/20
 */
public class TutorialTest extends GWTTestCase {

  @Override
  public String getModuleName() {
    return "org.treblereel.gwt.xml.mapper.MapperTest";
  }

  private static final String XML =
      "<?xml version='1.0' encoding='UTF-8'?><_tutorial xmlns=\"http://ns\" xmlns:ci=\"http://www.ci\" xmlns:cl=\"http://www.cl\"><id xmlns=\"http://www.omg.org/bpmn20\">0</id><names xmlns=\"http://www.omg.org/bpmn20\"><cl:name>NAME</cl:name></names><names xmlns=\"http://www.omg.org/bpmn20\"><cl:name>NAME2</cl:name></names><wrapper xmlns=\"http://www.omg.org/bpmn20\"><cl:types><cl:name>NAME</cl:name></cl:types><cl:types><cl:name>NAME2</cl:name></cl:types></wrapper><cl:arrays><cl:name>F1</cl:name></cl:arrays><cl:arrays><cl:name>F2</cl:name></cl:arrays></_tutorial>";
  private static final Tutorial_XMLMapperImpl mapper = Tutorial_XMLMapperImpl.INSTANCE;

  public void test() throws XMLStreamException {
    Tutorial tutorial = new Tutorial();
    Name name1 = new Name("NAME");
    Name name2 = new Name("NAME2");
    List<Name> names = new ArrayList<>();
    tutorial.setNames(names);
    tutorial.setTypes(names);
    names.add(name1);
    names.add(name2);

    Name[] arr = new Name[2];
    arr[0] = new Name("F1");
    arr[1] = new Name("F2");
    tutorial.setArrays(arr);

    String xml = mapper.write(tutorial);
    XmlAssert.assertXmlEquals(XML, xml);
    assertEquals(tutorial, mapper.read(xml));
    assertEquals(xml, mapper.write(mapper.read(xml)));
  }
}
