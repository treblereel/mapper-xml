/*
 * Copyright 2013 Nicolas Morel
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

package org.treblereel.gwt.xml.mapper.api.utils;

import elemental2.core.JsDate;
import java.util.Date;
import org.treblereel.gwt.xml.mapper.api.MapperContext;
import org.treblereel.gwt.xml.mapper.api.XMLSerializerParameters;

/**
 * JsDateFormat class.
 *
 * @author Nicolas Morel
 * @version $Id: $
 */
public final class JsDateFormat implements MapperContext.DateFormat {

  @Override
  public String format(Date date) {
    return format(null, date);
  }

  @Override
  public String format(XMLSerializerParameters params, Date date) {
    JsDate jsDate = new JsDate();
    double milliseconds = date.getTime();
    jsDate.setTime(milliseconds);
    return jsDate.toISOString();
  }

  @Override
  public Date parse(boolean useBrowserTimezone, String pattern, Boolean hasTz, String date) {
    Date local = parseLocal(date);
    if (local != null) {
      return local;
    }
    return new Date((long) JsDate.parse(date));
  }

  /**
   * Parses a date or a date-time without a timezone as local time, as Jakarta XML Binding does.
   * {@code Date.parse} is not used for them: it reads a date alone as UTC, and older engines read a
   * date-time without a timezone as UTC as well.
   *
   * @return the date, or null if the value has a timezone or is not in that form
   */
  private static Date parseLocal(String value) {
    if (value == null) {
      return null;
    }
    String v = value.trim();
    if (v.length() < 10 || v.charAt(4) != '-' || v.charAt(7) != '-') {
      return null;
    }
    String time = "";
    if (v.length() > 10) {
      if (v.charAt(10) != 'T') {
        return null;
      }
      time = v.substring(11);
      if (time.endsWith("Z") || time.indexOf('+') >= 0 || time.indexOf('-') >= 0) {
        return null;
      }
      if (time.length() < 5 || time.charAt(2) != ':') {
        return null;
      }
    }
    try {
      double year = Integer.parseInt(v.substring(0, 4));
      double month = Integer.parseInt(v.substring(5, 7)) - 1;
      double day = Integer.parseInt(v.substring(8, 10));
      double hours = 0;
      double minutes = 0;
      double seconds = 0;
      double millis = 0;
      if (!time.isEmpty()) {
        hours = Integer.parseInt(time.substring(0, 2));
        minutes = Integer.parseInt(time.substring(3, 5));
        if (time.length() >= 8 && time.charAt(5) == ':') {
          seconds = Integer.parseInt(time.substring(6, 8));
          if (time.length() > 9 && time.charAt(8) == '.') {
            String fraction = (time.substring(9) + "000").substring(0, 3);
            millis = Integer.parseInt(fraction);
          }
        }
      }
      JsDate date = new JsDate(year, month, day, hours, minutes, seconds, millis);
      return new Date((long) date.getTime());
    } catch (NumberFormatException e) {
      return null;
    }
  }
}
