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

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.treblereel.gwt.xml.mapper.xsd.TestResources.path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.xerces.xs.XSElementDeclaration;
import org.apache.xerces.xs.XSModel;
import org.apache.xerces.xs.XSModelGroup;
import org.apache.xerces.xs.XSObjectList;
import org.apache.xerces.xs.XSParticle;
import org.apache.xerces.xs.XSTerm;
import org.junit.jupiter.api.Test;

class SchemaLoaderTest {

  private static List<String> elementNames(XSModelGroup group) {
    List<String> result = new ArrayList<>();
    XSObjectList particles = group.getParticles();
    for (int i = 0; i < particles.getLength(); i++) {
      XSTerm term = ((XSParticle) particles.item(i)).getTerm();
      if (term instanceof XSElementDeclaration) {
        result.add(term.getName());
      } else if (term instanceof XSModelGroup) {
        result.addAll(elementNames((XSModelGroup) term));
      }
    }
    return result;
  }

  @Test
  void includeImportRedefine() {
    XSModel model = SchemaLoader.load(path("xsd/loader/a.xsd"), Collections.emptyList());
    assertNotNull(model.getElementDeclaration("root", "urn:a"));
    assertNotNull(model.getElementDeclaration("fromB", "urn:a"));
    assertNotNull(model.getTypeDefinition("T", "urn:c"));
    List<String> names = elementNames(model.getModelGroupDefinition("g", "urn:a").getModelGroup());
    assertTrue(names.contains("base"), names.toString());
    assertTrue(names.contains("extra"), names.toString());
  }

  @Test
  void catalogUrn() {
    XSModel model =
        SchemaLoader.load(
            path("dita13/technicalContent/xsd/concept.xsd"),
            Collections.singletonList(path("dita13/catalog.xml")));
    assertNotNull(model.getElementDeclaration("concept", null));
    assertNotNull(model.getElementDeclaration("p", null));
  }

  @Test
  void unresolvedLocationFails() {
    GenerationException failure =
        assertThrows(
            GenerationException.class,
            () -> SchemaLoader.load(path("xsd/loader/unresolved.xsd"), Collections.emptyList()));
    assertTrue(failure.getMessage().contains("urn:nope"), failure.getMessage());
    assertTrue(failure.getMessage().contains("unresolved.xsd"), failure.getMessage());
  }
}
