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

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.xml.catalog.Catalog;
import javax.xml.catalog.CatalogFeatures;
import javax.xml.catalog.CatalogManager;
import org.apache.xerces.dom.DOMInputImpl;
import org.apache.xerces.impl.xs.XSLoaderImpl;
import org.apache.xerces.xs.XSModel;
import org.w3c.dom.DOMError;
import org.w3c.dom.DOMErrorHandler;
import org.w3c.dom.DOMLocator;
import org.w3c.dom.ls.LSInput;
import org.w3c.dom.ls.LSResourceResolver;

/**
 * Loads a schema into a resolved Xerces {@link XSModel}: includes, imports, redefines, groups and
 * type derivation are resolved by Xerces. Locations are resolved through the XML catalogs first,
 * then relative to the referencing schema. Nothing is loaded from the network.
 */
public final class SchemaLoader {

  private SchemaLoader() {}

  /**
   * @param schema the schema file
   * @param catalogs XML catalogs, possibly none
   * @return the model of the schema and everything it references
   * @throws GenerationException if a schema cannot be found or read, or is invalid
   */
  public static XSModel load(Path schema, List<Path> catalogs) {
    Catalog catalog = catalogs.isEmpty() ? null : catalog(catalogs);
    List<String> errors = new ArrayList<>();
    XSLoaderImpl loader = new XSLoaderImpl();
    loader.getConfig().setParameter("resource-resolver", new Resolver(catalog));
    loader.getConfig().setParameter("error-handler", new Errors(errors));
    XSModel model;
    try {
      model = loader.loadURI(schema.toAbsolutePath().toUri().toString());
    } catch (GenerationException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new GenerationException("Cannot load " + schema + ": " + e.getMessage(), e);
    }
    if (!errors.isEmpty()) {
      throw new GenerationException("Cannot load " + schema + ":\n" + String.join("\n", errors));
    }
    if (model == null) {
      throw new GenerationException("Cannot load " + schema);
    }
    return model;
  }

  private static Catalog catalog(List<Path> catalogs) {
    URI[] uris = new URI[catalogs.size()];
    for (int i = 0; i < catalogs.size(); i++) {
      uris[i] = catalogs.get(i).toAbsolutePath().toUri();
    }
    CatalogFeatures features =
        CatalogFeatures.builder()
            .with(CatalogFeatures.Feature.PREFER, "system")
            .with(CatalogFeatures.Feature.RESOLVE, "continue")
            .build();
    return CatalogManager.catalog(features, uris);
  }

  /** Catalog first, then relative to the referencing schema; never the network. */
  private static final class Resolver implements LSResourceResolver {

    private final Catalog catalog;

    Resolver(Catalog catalog) {
      this.catalog = catalog;
    }

    @Override
    public LSInput resolveResource(
        String type, String namespace, String publicId, String systemId, String baseUri) {
      if ("http://www.w3.org/TR/REC-xml".equals(type)) {
        // the DTD of a schema document is not needed: an empty external subset
        DOMInputImpl empty = new DOMInputImpl();
        empty.setByteStream(new java.io.ByteArrayInputStream(new byte[0]));
        empty.setSystemId(systemId);
        empty.setBaseURI(baseUri);
        return empty;
      }
      if (systemId == null) {
        return null;
      }
      String resolved = catalog == null ? null : match(catalog, systemId, publicId);
      URI location;
      try {
        location =
            resolved != null
                ? URI.create(resolved)
                : baseUri == null ? URI.create(systemId) : URI.create(baseUri).resolve(systemId);
      } catch (IllegalArgumentException e) {
        throw unresolved(systemId, baseUri);
      }
      if (!"file".equals(location.getScheme()) && !"jar".equals(location.getScheme())) {
        throw unresolved(systemId, baseUri);
      }
      try {
        InputStream stream = location.toURL().openStream();
        DOMInputImpl input = new DOMInputImpl();
        input.setByteStream(stream);
        input.setSystemId(location.toString());
        input.setBaseURI(baseUri);
        return input;
      } catch (IOException e) {
        throw new GenerationException(
            "Cannot read " + location + " (" + systemId + ") referenced from " + baseUri, e);
      }
    }

    /** Searches a catalog and, in order, the catalogs it delegates to with nextCatalog. */
    private static String match(Catalog catalog, String systemId, String publicId) {
      String resolved = catalog.matchSystem(systemId);
      if (resolved == null) {
        resolved = catalog.matchURI(systemId);
      }
      if (resolved == null && publicId != null) {
        resolved = catalog.matchPublic(publicId);
      }
      if (resolved != null) {
        return resolved;
      }
      for (Catalog next : (Iterable<Catalog>) catalog.catalogs()::iterator) {
        resolved = match(next, systemId, publicId);
        if (resolved != null) {
          return resolved;
        }
      }
      return null;
    }

    private static GenerationException unresolved(String systemId, String baseUri) {
      return new GenerationException(
          "Cannot resolve the schema location "
              + systemId
              + " referenced from "
              + baseUri
              + ": add it to an XML catalog or use a file path");
    }
  }

  /** Collects errors; a missing referenced schema is a warning in Xerces but an error here. */
  private static final class Errors implements DOMErrorHandler {

    private final List<String> errors;

    Errors(List<String> errors) {
      this.errors = errors;
    }

    @Override
    public boolean handleError(DOMError error) {
      Object related = error.getRelatedException();
      if (related instanceof GenerationException) {
        throw (GenerationException) related;
      }
      if (error.getSeverity() != DOMError.SEVERITY_WARNING
          || String.valueOf(error.getMessage()).contains("schema_reference")) {
        DOMLocator at = error.getLocation();
        errors.add(
            (at == null ? "" : at.getUri() + ":" + at.getLineNumber() + ": ") + error.getMessage());
      }
      return true;
    }
  }
}
