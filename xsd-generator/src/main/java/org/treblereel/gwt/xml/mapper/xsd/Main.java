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

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

/** The command line of the generator. */
public final class Main {

  private static final String USAGE =
      "Usage: Main --schema <file> [--schema <file>...] --out <dir>\n"
          + "  [--catalog <file>...] [--package <namespace>=<package>...]\n"
          + "  [--default-package <package>] [--simple-types typed|string]\n"
          + "  [--inline-single-use-types] [--opaque-namespace <uri>...] [--keep-unknown]";

  private Main() {}

  public static void main(String[] args) {
    int code = run(args);
    if (code != 0) {
      throw new IllegalStateException("XSD generation failed (exit code " + code + ")");
    }
  }

  /**
   * @return 0 on success, 1 on a usage, input or generation error (reported on stderr)
   */
  static int run(String[] args) {
    GeneratorOptions.Builder options = GeneratorOptions.builder();
    boolean hasSchema = false;
    boolean hasOut = false;
    try {
      for (int i = 0; i < args.length; i++) {
        String arg = args[i];
        switch (arg) {
          case "--schema":
            Path schema = Paths.get(value(args, ++i, arg));
            if (!Files.isRegularFile(schema)) {
              System.err.println("Schema not found: " + schema);
              return 1;
            }
            options.schema(schema);
            hasSchema = true;
            break;
          case "--catalog":
            Path catalog = Paths.get(value(args, ++i, arg));
            if (!Files.isRegularFile(catalog)) {
              System.err.println("Catalog not found: " + catalog);
              return 1;
            }
            options.catalog(catalog);
            break;
          case "--out":
            options.outputDir(Paths.get(value(args, ++i, arg)));
            hasOut = true;
            break;
          case "--package":
            String mapping = value(args, ++i, arg);
            int equals = mapping.lastIndexOf('=');
            if (equals <= 0 || equals == mapping.length() - 1) {
              System.err.println("Expected <namespace>=<package>, got " + mapping);
              return 1;
            }
            options.namespacePackage(mapping.substring(0, equals), mapping.substring(equals + 1));
            break;
          case "--default-package":
            options.defaultPackage(value(args, ++i, arg));
            break;
          case "--simple-types":
            options.simpleTypes(
                GeneratorOptions.SimpleTypeMode.valueOf(
                    value(args, ++i, arg).toUpperCase(Locale.ROOT)));
            break;
          case "--inline-single-use-types":
            options.inlineSingleUseTypes(true);
            break;
          case "--keep-unknown":
            options.keepUnknown(true);
            break;
          case "--opaque-namespace":
            options.opaqueNamespace(value(args, ++i, arg));
            break;
          default:
            System.err.println("Unknown option " + arg + "\n" + USAGE);
            return 1;
        }
      }
    } catch (IllegalArgumentException e) {
      System.err.println(e.getMessage() + "\n" + USAGE);
      return 1;
    }
    if (!hasSchema || !hasOut) {
      System.err.println(USAGE);
      return 1;
    }
    try {
      XsdGenerator.generate(options.build());
      return 0;
    } catch (GenerationException e) {
      System.err.println(e.getMessage());
      return 1;
    } catch (RuntimeException e) {
      e.printStackTrace(System.err);
      return 1;
    }
  }

  private static String value(String[] args, int index, String option) {
    if (index >= args.length) {
      throw new IllegalArgumentException(option + " needs a value");
    }
    return args[index];
  }
}
