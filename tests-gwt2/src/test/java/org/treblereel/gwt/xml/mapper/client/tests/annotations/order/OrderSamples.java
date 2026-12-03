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

package org.treblereel.gwt.xml.mapper.client.tests.annotations.order;

/** The documents shared by the element order tests. */
public final class OrderSamples {

  public static final String SOURCE =
      "<?xml version='1.0' encoding='UTF-8'?>"
          + "<task name=\"N\" id=\"1\"><owner>O</owner><step><a>A</a><b>B</b></step><title>T</title>"
          + "<alias>a1</alias><phone>p1</phone><alias>a2</alias><codes>c2</codes><codes>c1</codes>"
          + "<due xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:nil=\"true\"/>"
          + "<link><href>h</href></link><note><text>n</text></note>"
          + "<tags><tag>t1</tag><tag>t2</tag></tags>"
          + "<steps><a>A1</a><b>B1</b></steps><steps><b>B2</b><a>A2</a></steps></task>";

  /** SOURCE written without an order: attributes and elements in the order of the fields. */
  public static final String FIELD_ORDER =
      "<?xml version='1.0' encoding='UTF-8'?><task id=\"1\" name=\"N\"><title>T</title><owner>O</owner>"
          + "<due xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:nil=\"true\"/>"
          + "<alias>a1</alias><alias>a2</alias><phone>p1</phone><codes>c2</codes><codes>c1</codes>"
          + "<step><b>B</b><a>A</a></step><steps><b>B1</b><a>A1</a></steps><steps><b>B2</b><a>A2</a></steps>"
          + "<tags><tag>t1</tag><tag>t2</tag></tags><link><href>h</href></link><note><text>n</text></note></task>";

  /** SOURCE with pretty print. */
  public static final String PRETTY =
      "<?xml version='1.0' encoding='UTF-8'?>\n"
          + "<task name=\"N\" id=\"1\">\n"
          + "  <owner>O</owner>\n"
          + "  <step>\n    <a>A</a>\n    <b>B</b>\n  </step>\n"
          + "  <title>T</title>\n"
          + "  <alias>a1</alias>\n  <phone>p1</phone>\n  <alias>a2</alias>\n"
          + "  <codes>c2</codes>\n  <codes>c1</codes>\n"
          + "  <due xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xsi:nil=\"true\"/>\n"
          + "  <link>\n    <href>h</href>\n  </link>\n"
          + "  <note>\n    <text>n</text>\n  </note>\n"
          + "  <tags>\n    <tag>t1</tag>\n    <tag>t2</tag>\n  </tags>\n"
          + "  <steps>\n    <a>A1</a>\n    <b>B1</b>\n  </steps>\n"
          + "  <steps>\n    <b>B2</b>\n    <a>A2</a>\n  </steps>\n"
          + "</task>";

  /**
   * The expected output as HtmlUnit, which runs these tests, gives it: its DOM lists the attributes
   * of the source as {@code id, name} whatever their order in the text, so that is the order
   * recorded. Real browsers keep the source order {@code name, id} (see the J2CL copy of these
   * tests).
   */
  public static String asReadByHtmlUnit(String expected) {
    return expected.replace("<task name=\"N\" id=\"1\">", "<task id=\"1\" name=\"N\">");
  }

  private OrderSamples() {}
}
