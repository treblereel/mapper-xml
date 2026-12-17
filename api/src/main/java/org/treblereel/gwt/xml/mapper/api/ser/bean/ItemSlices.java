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

package org.treblereel.gwt.xml.mapper.api.ser.bean;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * Takes some items of the value of a property whose items are written as separate elements: a
 * collection, an iterable or an array. Used to write single items where an element order puts them.
 */
final class ItemSlices {

  private ItemSlices() {}

  /**
   * @return the number of items of the value, 0 for null
   */
  static int size(Object value) {
    if (value == null) {
      return 0;
    }
    if (value instanceof Collection) {
      return ((Collection<?>) value).size();
    }
    if (value instanceof Iterable) {
      int size = 0;
      for (Object ignored : (Iterable<?>) value) {
        size++;
      }
      return size;
    }
    if (value instanceof Object[]) {
      return ((Object[]) value).length;
    }
    if (value instanceof int[]) {
      return ((int[]) value).length;
    }
    if (value instanceof long[]) {
      return ((long[]) value).length;
    }
    if (value instanceof double[]) {
      return ((double[]) value).length;
    }
    if (value instanceof float[]) {
      return ((float[]) value).length;
    }
    if (value instanceof short[]) {
      return ((short[]) value).length;
    }
    if (value instanceof byte[]) {
      return ((byte[]) value).length;
    }
    if (value instanceof char[]) {
      return ((char[]) value).length;
    }
    if (value instanceof boolean[]) {
      return ((boolean[]) value).length;
    }
    return 1;
  }

  /**
   * @return a copy of the items [from, to) of the value, of the same kind of value
   */
  /**
   * Returns the value in a form whose items {@link #slice} reaches by index: a list for an {@link
   * Iterable}, the value itself for an array. Done once per write, so that writing the items one by
   * one does not walk the collection for each of them.
   */
  static Object indexed(Object value) {
    if (value instanceof Iterable) {
      List<Object> result = new ArrayList<>();
      for (Object item : (Iterable<?>) value) {
        result.add(item);
      }
      return result;
    }
    return value;
  }

  /** The items [from, to) of a value returned by {@link #indexed}. */
  static Object slice(Object value, int from, int to) {
    if (value instanceof List) {
      return new ArrayList<>(((List<?>) value).subList(from, to));
    }
    if (value instanceof Object[]) {
      return Arrays.copyOfRange((Object[]) value, from, to);
    }
    if (value instanceof int[]) {
      return Arrays.copyOfRange((int[]) value, from, to);
    }
    if (value instanceof long[]) {
      return Arrays.copyOfRange((long[]) value, from, to);
    }
    if (value instanceof double[]) {
      return Arrays.copyOfRange((double[]) value, from, to);
    }
    if (value instanceof float[]) {
      return Arrays.copyOfRange((float[]) value, from, to);
    }
    if (value instanceof short[]) {
      return Arrays.copyOfRange((short[]) value, from, to);
    }
    if (value instanceof byte[]) {
      return Arrays.copyOfRange((byte[]) value, from, to);
    }
    if (value instanceof char[]) {
      return Arrays.copyOfRange((char[]) value, from, to);
    }
    if (value instanceof boolean[]) {
      return Arrays.copyOfRange((boolean[]) value, from, to);
    }
    return value;
  }
}
