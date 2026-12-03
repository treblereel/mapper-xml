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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;

/**
 * Works out the order in which the properties of a bean are written when an {@link ElementOrder}
 * has an entry for it: the recorded sequence first, single items of repeated elements at their
 * recorded positions, items added since right after the last recorded item of their property, and
 * properties without an entry before the first recorded property declared after them.
 */
final class OrderedProperties {

  /** One write: a property, and for a repeated element the items [from, to), else from = -1. */
  static final class Step {

    final BeanPropertySerializer serializer;
    final int from;
    final int to;

    Step(BeanPropertySerializer serializer, int from, int to) {
      this.serializer = serializer;
      this.from = from;
      this.to = to;
    }
  }

  private OrderedProperties() {}

  /**
   * @param serializers the element properties, in the order of the fields
   * @param entries the recorded child elements of the bean
   * @param sizes the number of items of each repeated-element property
   */
  static List<Step> elements(
      List<BeanPropertySerializer> serializers,
      List<ElementOrder.Entry> entries,
      Map<BeanPropertySerializer, Integer> sizes) {
    Map<String, BeanPropertySerializer> byName = byName(serializers);
    List<Step> steps = new ArrayList<>();
    Set<BeanPropertySerializer> placed = new HashSet<>();
    Map<BeanPropertySerializer, Integer> highest = new HashMap<>();
    Map<BeanPropertySerializer, Step> lastStep = new HashMap<>();
    for (ElementOrder.Entry entry : entries) {
      BeanPropertySerializer serializer = byName.get(entry.getProperty());
      if (serializer == null) {
        continue;
      }
      if (serializer.isRepeatedElement()) {
        placed.add(serializer);
        Integer known = highest.get(serializer);
        highest.put(
            serializer, known == null ? entry.getIndex() : Math.max(known, entry.getIndex()));
        if (entry.getIndex() < sizes.get(serializer)) {
          Step step = new Step(serializer, entry.getIndex(), entry.getIndex() + 1);
          steps.add(step);
          lastStep.put(serializer, step);
        }
      } else if (placed.add(serializer)) {
        steps.add(new Step(serializer, -1, -1));
      }
    }
    // items added since the reading go right after the last recorded item of their property
    for (Map.Entry<BeanPropertySerializer, Integer> recorded : highest.entrySet()) {
      BeanPropertySerializer serializer = recorded.getKey();
      int from = recorded.getValue() + 1;
      int size = sizes.get(serializer);
      if (size > from) {
        Step last = lastStep.get(serializer);
        int at = last == null ? steps.size() : steps.indexOf(last) + 1;
        steps.add(at, new Step(serializer, from, size));
      }
    }
    for (BeanPropertySerializer serializer : serializers) {
      if (!placed.contains(serializer)) {
        steps.add(insertionPoint(steps, serializers, serializer), new Step(serializer, -1, -1));
      }
    }
    return steps;
  }

  /**
   * @param serializers the attribute properties, in the order of the fields
   * @param recorded the recorded attributes of the bean
   */
  static List<BeanPropertySerializer> attributes(
      List<BeanPropertySerializer> serializers, List<String> recorded) {
    Map<String, BeanPropertySerializer> byName = byName(serializers);
    List<Step> steps = new ArrayList<>();
    Set<BeanPropertySerializer> placed = new HashSet<>();
    for (String name : recorded) {
      BeanPropertySerializer serializer = byName.get(name);
      if (serializer != null && placed.add(serializer)) {
        steps.add(new Step(serializer, -1, -1));
      }
    }
    for (BeanPropertySerializer serializer : serializers) {
      if (!placed.contains(serializer)) {
        steps.add(insertionPoint(steps, serializers, serializer), new Step(serializer, -1, -1));
      }
    }
    List<BeanPropertySerializer> result = new ArrayList<>();
    for (Step step : steps) {
      result.add(step.serializer);
    }
    return result;
  }

  /** Before the first step of a property declared after the given one, else at the end. */
  private static int insertionPoint(
      List<Step> steps,
      List<BeanPropertySerializer> serializers,
      BeanPropertySerializer serializer) {
    int declared = serializers.indexOf(serializer);
    for (int i = 0; i < steps.size(); i++) {
      if (serializers.indexOf(steps.get(i).serializer) > declared) {
        return i;
      }
    }
    return steps.size();
  }

  private static Map<String, BeanPropertySerializer> byName(
      List<BeanPropertySerializer> serializers) {
    Map<String, BeanPropertySerializer> result = new HashMap<>();
    for (BeanPropertySerializer serializer : serializers) {
      result.put(serializer.getPropertyName(), serializer);
    }
    return result;
  }
}
