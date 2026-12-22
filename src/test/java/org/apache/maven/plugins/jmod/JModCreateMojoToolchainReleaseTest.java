/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.maven.plugins.jmod;

import javax.tools.ToolProvider;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import org.apache.maven.artifact.Artifact;
import org.apache.maven.artifact.DefaultArtifact;
import org.apache.maven.artifact.handler.DefaultArtifactHandler;
import org.apache.maven.model.Build;
import org.apache.maven.project.MavenProject;
import org.apache.maven.toolchain.Toolchain;
import org.apache.maven.toolchain.java.JavaToolchainImpl;
import org.apache.maven.toolchain.model.ToolchainModel;
import org.codehaus.plexus.languages.java.jpms.LocationManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnJre;
import org.junit.jupiter.api.condition.JRE;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;

// its javac cannot compile module descriptors
@DisabledOnJre(JRE.JAVA_8)
class JModCreateMojoToolchainReleaseTest {

    @TempDir
    Path tempDir;

    @Test
    void resolvesMultiReleaseDescriptorsForTheToolchainRelease() throws Exception {
        // a toolchain JDK newer than any JDK running this test
        Path jdkHome = Files.createDirectory(tempDir.resolve("jdk"));
        Files.write(jdkHome.resolve("release"), Collections.singletonList("JAVA_VERSION=\"99.0.1\""));

        assertDependenciesOnModulePath(jdkHome, jdkHome.toFile(), 99);
    }

    @Test
    void resolvesMultiReleaseDescriptorsForTheJmodInUseWhenTheToolchainHasNone() throws Exception {
        Path jdk8Home = Files.createDirectory(tempDir.resolve("jdk8"));
        Files.write(jdk8Home.resolve("release"), Collections.singletonList("JAVA_VERSION=\"1.8.0_442\""));

        assertDependenciesOnModulePath(jdk8Home, new File(System.getProperty("java.home")), 9);
    }

    private void assertDependenciesOnModulePath(Path toolchainHome, File jmodJavaHome, int release) throws Exception {
        // only the versioned descriptor of "a" says that "b" is required
        File a = jar(
                "a",
                "module a { requires b; }",
                "META-INF/versions/" + release + "/module-info.class",
                classes("b", ""));
        File b = jar("b", "module b {}", "module-info.class", null);
        Path classes = classes("app", "module app { requires a; }", tempDir.resolve("a-classes"));

        // package private, and its logger type comes from a dependency this plugin does not declare
        Constructor<?> constructor = JavaToolchainImpl.class.getDeclaredConstructors()[0];
        constructor.setAccessible(true);
        JavaToolchainImpl toolchain = (JavaToolchainImpl) constructor.newInstance(new ToolchainModel(), null);
        toolchain.setJavaHome(toolchainHome.toString());

        MavenProject project = new MavenProject();
        Build build = new Build();
        build.setOutputDirectory(classes.toString());
        project.getModel().setBuild(build);
        project.setArtifacts(new LinkedHashSet<>(Arrays.asList(artifact("a", a), artifact("b", b))));

        JModCreateMojo mojo = new JModCreateMojo(null, new LocationManager()) {
            @Override
            protected Toolchain getToolchain() {
                return toolchain;
            }

            @Override
            public MavenProject getProject() {
                return project;
            }
        };
        setField(mojo, "targetClassesDirectory", classes.toFile());

        Method preparePaths = JModCreateMojo.class.getDeclaredMethod("preparePaths", File.class);
        preparePaths.setAccessible(true);
        preparePaths.invoke(mojo, jmodJavaHome);

        // both dependencies are in the same directory, and neither may end up packaged into the jmod
        assertEquals(Arrays.asList(classes.toString(), tempDir.toString()), getField(mojo, "modulepathElements"));
        assertEquals(Collections.emptyList(), getField(mojo, "classpathElements"));
    }

    private Path classes(String module, String descriptor, Path... modulePath) throws IOException {
        Path source = Files.createDirectories(tempDir.resolve(module + "-src")).resolve("module-info.java");
        String content = descriptor.isEmpty() ? "module " + module + " {}" : descriptor;
        Files.write(source, Collections.singletonList(content));
        Path classes = tempDir.resolve(module + "-classes");
        String[] args = modulePath.length == 0
                ? new String[] {"-d", classes.toString(), source.toString()}
                : new String[] {"-p", modulePath[0].toString(), "-d", classes.toString(), source.toString()};
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, args));
        return classes;
    }

    private File jar(String module, String descriptor, String entry, Path modulePath) throws IOException {
        Path classes = modulePath == null ? classes(module, descriptor) : classes(module, descriptor, modulePath);
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().putValue("Multi-Release", "true");
        Path jar = tempDir.resolve(module + ".jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar), manifest)) {
            out.putNextEntry(new JarEntry(entry));
            Files.copy(classes.resolve("module-info.class"), out);
        }
        return jar.toFile();
    }

    private static Artifact artifact(String id, File file) {
        Artifact artifact =
                new DefaultArtifact("test", id, "1.0", "compile", "jar", null, new DefaultArtifactHandler("jar"));
        artifact.setFile(file);
        return artifact;
    }

    private static void setField(JModCreateMojo mojo, String name, Object value) throws Exception {
        Field field = JModCreateMojo.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(mojo, value);
    }

    private static Object getField(JModCreateMojo mojo, String name) throws Exception {
        Field field = JModCreateMojo.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(mojo);
    }
}
