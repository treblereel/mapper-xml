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
package org.treblereel.gwt.xml.mapper.apt.processor.check;

import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import org.junit.rules.TemporaryFolder;
import org.treblereel.gwt.xml.mapper.apt.ApplicationProcessor;

/** Runs the annotation processor over sources given as strings, for the processor checks tests. */
final class ProcessorHarness {

  private final TemporaryFolder output;

  ProcessorHarness(TemporaryFolder output) {
    this.output = output;
  }

  /** Runs the processor over the sources and returns the mapper-xml warnings it reported. */
  List<String> compile(JavaFileObject... sources) throws IOException {
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    StandardJavaFileManager files = compiler.getStandardFileManager(diagnostics, null, null);
    File generated = output.newFolder();
    files.setLocation(StandardLocation.SOURCE_OUTPUT, Collections.singletonList(generated));
    files.setLocation(StandardLocation.CLASS_OUTPUT, Collections.singletonList(generated));

    JavaCompiler.CompilationTask task =
        compiler.getTask(
            null,
            files,
            diagnostics,
            Arrays.asList("-proc:only", "-classpath", System.getProperty("java.class.path")),
            null,
            Arrays.asList(sources));
    task.setProcessors(Collections.singletonList(new ApplicationProcessor()));
    boolean success = task.call();

    List<Diagnostic<? extends JavaFileObject>> errors =
        diagnostics.getDiagnostics().stream()
            .filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
            .collect(Collectors.toList());
    assertTrue("compilation failed: " + errors, success && errors.isEmpty());

    return diagnostics.getDiagnostics().stream()
        .filter(d -> d.getKind() == Diagnostic.Kind.WARNING)
        .map(d -> d.getMessage(Locale.ROOT))
        .filter(m -> m.contains("mapper-xml"))
        .collect(Collectors.toList());
  }

  /** Runs the processor and returns the messages of the failure it must report. */
  String failure(JavaFileObject... sources) throws IOException {
    try {
      compile(sources);
    } catch (RuntimeException | AssertionError e) {
      StringBuilder messages = new StringBuilder();
      for (Throwable t = e; t != null; t = t.getCause()) {
        messages.append(t).append('\n');
      }
      return messages.toString();
    }
    throw new AssertionError("the processor accepted the sources");
  }

  static JavaFileObject source(String qualifiedName, String... lines) {
    String pkg = qualifiedName.substring(0, qualifiedName.lastIndexOf('.'));
    String path = qualifiedName.replace('.', '/');
    String code =
        "package "
            + pkg
            + ";\n"
            + "import java.util.List;\n"
            + "import java.io.Serializable;\n"
            + "import jakarta.xml.bind.annotation.*;\n"
            + "import org.treblereel.gwt.xml.mapper.api.annotation.XMLMapper;\n"
            + String.join("\n", lines);
    return new SimpleJavaFileObject(
        URI.create("string:///" + path + JavaFileObject.Kind.SOURCE.extension),
        JavaFileObject.Kind.SOURCE) {
      @Override
      public CharSequence getCharContent(boolean ignoreEncodingErrors) {
        return code;
      }
    };
  }
}
