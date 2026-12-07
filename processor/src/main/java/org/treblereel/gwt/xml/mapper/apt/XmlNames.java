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

package org.treblereel.gwt.xml.mapper.apt;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Derives XML names from Java names as Jakarta XML Binding does for the default names of root
 * elements and types: the name is split into words, the first one is lower-cased and the others are
 * capitalized, so {@code Person} becomes {@code person} and {@code NSTest} becomes {@code nsTest}.
 * It follows the algorithm of the JAXB reference implementation.
 */
public final class XmlNames {

  private static final int UPPER_LETTER = 0;
  private static final int LOWER_LETTER = 1;
  private static final int OTHER_LETTER = 2;
  private static final int DIGIT = 3;
  private static final int OTHER = 4;

  private XmlNames() {}

  /**
   * @param name a Java class name
   * @return the default XML name for it
   */
  public static String toXmlName(String name) {
    List<String> words = toWordList(name);
    StringBuilder result = new StringBuilder();
    for (int i = 0; i < words.size(); i++) {
      result.append(i == 0 ? words.get(i).toLowerCase(Locale.ENGLISH) : words.get(i));
    }
    return result.toString();
  }

  static List<String> toWordList(String s) {
    List<String> words = new ArrayList<>();
    int n = s.length();
    int i = 0;
    while (i < n) {
      while (i < n && isPunct(s.charAt(i))) {
        i++;
      }
      if (i >= n) {
        break;
      }
      int end = nextBreak(s, i);
      words.add(capitalize(end == -1 ? s.substring(i) : s.substring(i, end)));
      if (end == -1) {
        break;
      }
      i = end;
    }
    return words;
  }

  private static int nextBreak(String s, int start) {
    int n = s.length();
    int t1 = classify(s.charAt(start));
    for (int i = start + 1; i < n; i++) {
      int t0 = t1;
      char c1 = s.charAt(i);
      t1 = classify(c1);
      if (t0 == OTHER && t1 == OTHER) {
        if (isPunct(c1)) {
          return i;
        }
      } else if ((t0 == DIGIT) != (t1 == DIGIT)
          || (t0 == LOWER_LETTER && t1 != LOWER_LETTER)
          || (t0 <= OTHER_LETTER) != (t1 <= OTHER_LETTER)
          || (t0 == OTHER_LETTER) != (t1 == OTHER_LETTER)) {
        return i;
      } else if (t0 == UPPER_LETTER && t1 == UPPER_LETTER) {
        // an upper-case run ends before the capital that starts the next word: "NSTest"
        if (i < n - 1 && Character.isLowerCase(s.charAt(i + 1))) {
          return i;
        }
      }
    }
    return -1;
  }

  private static int classify(char c) {
    switch (Character.getType(c)) {
      case Character.UPPERCASE_LETTER:
        return UPPER_LETTER;
      case Character.LOWERCASE_LETTER:
        return LOWER_LETTER;
      case Character.TITLECASE_LETTER:
      case Character.MODIFIER_LETTER:
      case Character.OTHER_LETTER:
        return OTHER_LETTER;
      case Character.DECIMAL_DIGIT_NUMBER:
        return DIGIT;
      default:
        return OTHER;
    }
  }

  private static boolean isPunct(char c) {
    return c == '-' || c == '.' || c == ':' || c == '_' || c == '·' || c == '·' || c == '۝'
        || c == '۞';
  }

  private static String capitalize(String s) {
    if (!Character.isLowerCase(s.charAt(0))) {
      return s;
    }
    return Character.toUpperCase(s.charAt(0)) + s.substring(1);
  }
}
