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
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.treblereel.gwt.xml.mapper.api.ElementOrder;
import org.treblereel.gwt.xml.mapper.api.MiscNode;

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

    /** Comments and processing instructions written right before this step. */
    List<MiscNode> misc = Collections.emptyList();

    /** The pieces the text of the element was read from, or null. */
    List<ElementOrder.TextPart> textParts;

    /** An attribute kept only in the element order, for a step without a property. */
    String attribute;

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
   * @param sizes the number of items of each repeated-element property; a property missing here
   *     (its value is null) is placed as a whole at its first entry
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
    // comments and processing instructions go with the next element that is written
    List<MiscNode> pending = new ArrayList<>();
    for (ElementOrder.Entry entry : entries) {
      if (entry.getMisc() != null) {
        pending.add(entry.getMisc());
        continue;
      }
      BeanPropertySerializer serializer = byName.get(entry.getProperty());
      if (serializer == null) {
        continue;
      }
      Step step = null;
      if (sizes.containsKey(serializer)) {
        placed.add(serializer);
        Integer known = highest.get(serializer);
        highest.put(
            serializer, known == null ? entry.getIndex() : Math.max(known, entry.getIndex()));
        if (entry.getIndex() < sizes.get(serializer)) {
          step = new Step(serializer, entry.getIndex(), entry.getIndex() + 1);
          lastStep.put(serializer, step);
        }
      } else if (placed.add(serializer)) {
        step = new Step(serializer, -1, -1);
      }
      if (step != null) {
        step.textParts = entry.getTextParts();
        if (!pending.isEmpty()) {
          step.misc = pending;
          pending = new ArrayList<>();
        }
        steps.add(step);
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
    addUnplaced(steps, serializers, placed);
    if (!pending.isEmpty()) {
      // after the last child: a step that writes no property
      Step trailing = new Step(null, -1, -1);
      trailing.misc = pending;
      steps.add(trailing);
    }
    return steps;
  }

  /**
   * @param serializers the attribute properties, in the order of the fields
   * @param recorded the recorded attributes of the bean
   * @return the attribute properties and the keys of the attributes kept only in the element order
   *     ({@link ElementOrder#isOtherAttributeKey(String)}), in the order to write them
   */
  static List<Object> attributes(List<BeanPropertySerializer> serializers, List<String> recorded) {
    Map<String, BeanPropertySerializer> byName = byName(serializers);
    List<Step> steps = new ArrayList<>();
    Set<BeanPropertySerializer> placed = new HashSet<>();
    for (String name : recorded) {
      BeanPropertySerializer serializer = byName.get(name);
      if (serializer != null && placed.add(serializer)) {
        steps.add(new Step(serializer, -1, -1));
      } else if (serializer == null && ElementOrder.isOtherAttributeKey(name)) {
        Step step = new Step(null, -1, -1);
        step.attribute = name;
        steps.add(step);
      }
    }
    addUnplaced(steps, serializers, placed);
    List<Object> result = new ArrayList<>();
    for (Step step : steps) {
      result.add(step.serializer != null ? step.serializer : step.attribute);
    }
    return result;
  }

  /**
   * Adds the properties without an entry, each before the first step of a property declared after
   * it, else at the end.
   */
  private static void addUnplaced(
      List<Step> steps,
      List<BeanPropertySerializer> serializers,
      Set<BeanPropertySerializer> placed) {
    Map<BeanPropertySerializer, Integer> declared = new HashMap<>();
    for (int i = 0; i < serializers.size(); i++) {
      declared.put(serializers.get(i), i);
    }
    for (int i = 0; i < serializers.size(); i++) {
      BeanPropertySerializer serializer = serializers.get(i);
      if (!placed.contains(serializer)) {
        int at = steps.size();
        for (int j = 0; j < steps.size(); j++) {
          Integer position = declared.get(steps.get(j).serializer);
          if (position != null && position > i) {
            at = j;
            break;
          }
        }
        steps.add(at, new Step(serializer, -1, -1));
      }
    }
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
