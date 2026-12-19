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

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Arrays;

import org.apache.maven.artifact.DefaultArtifact;
import org.apache.maven.artifact.handler.DefaultArtifactHandler;
import org.apache.maven.model.Build;
import org.apache.maven.project.MavenProject;
import org.apache.maven.shared.utils.cli.Commandline;
import org.apache.maven.toolchain.Toolchain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression test for <a href="https://github.com/apache/maven-jmod-plugin/issues/84">issue #84</a>:
 * JDKs built with JEP 493 ship {@code jmod} but no packaged system modules under {@code $JAVA_HOME/jmods}.
 */
class JModCreateMojoJep493Test {

    @TempDir
    Path tempDir;

    @Test
    void createWithoutPackagedSystemJmodsDoesNotPassAModulePath() throws Exception {
        File javaHomeWithoutJmods = tempDir.resolve("jdk-without-jmods").toFile();
        assertTrue(javaHomeWithoutJmods.mkdir(), "test setup: fake JDK home");
        assertFalse(new File(javaHomeWithoutJmods, "jmods").exists(), "test setup: no jmods directory");

        RecordingJModCreateMojo mojo = newMojo(javaHomeWithoutJmods);

        mojo.execute();

        assertNotNull(mojo.commandLine, "jmod create command line");
        assertArrayEquals(
                new String[] {
                    "create", "--class-path=", new File(mojo.outputDirectory, "jmods/test.jmod").getAbsolutePath()
                },
                mojo.commandLine.getArguments());
    }

    @Test
    void createWithPackagedSystemJmodsKeepsThemOnTheModulePath() throws Exception {
        File javaHomeWithJmods = tempDir.resolve("jdk-with-jmods").toFile();
        File systemJmods = new File(javaHomeWithJmods, "jmods");
        assertTrue(systemJmods.mkdirs(), "test setup: fake jmods directory");

        RecordingJModCreateMojo mojo = newMojo(javaHomeWithJmods);

        mojo.execute();

        assertNotNull(mojo.commandLine, "jmod create command line");
        assertTrue(
                Arrays.asList(mojo.commandLine.getArguments())
                        .contains("--module-path=" + escaped(systemJmods.getAbsolutePath())),
                () -> "system jmods missing from " + Arrays.toString(mojo.commandLine.getArguments()));
    }

    @Test
    void createWithConfiguredModulePathAndWithoutSystemJmodsKeepsTheConfiguredPath() throws Exception {
        File javaHomeWithoutJmods =
                tempDir.resolve("jdk-without-jmods-configured").toFile();
        assertTrue(javaHomeWithoutJmods.mkdir(), "test setup: fake JDK home");
        String configuredModulePath = tempDir.resolve("application-modules").toString();

        RecordingJModCreateMojo mojo = newMojo(javaHomeWithoutJmods);
        mojo.setField("modulepathElements", Arrays.asList(configuredModulePath));

        // preparePaths() resets module path elements, so build the command line directly with the configured
        // entries and a nonexistent system JMOD directory.
        Method builder = JModCreateMojo.class.getDeclaredMethod("createJModCreateCommandLine", File.class, File.class);
        builder.setAccessible(true);
        Commandline command = (Commandline) builder.invoke(
                mojo, new File(mojo.outputDirectory, "jmods/test.jmod"), new File(javaHomeWithoutJmods, "jmods"));

        assertNotNull(command, "jmod create command line");
        assertTrue(
                Arrays.asList(command.getArguments()).contains("--module-path=" + escaped(configuredModulePath)),
                () -> "configured module path lost: " + Arrays.toString(command.getArguments()));
        assertFalse(
                Arrays.asList(command.getArguments()).stream()
                        .anyMatch(arg ->
                                arg.contains(escaped(new File(javaHomeWithoutJmods, "jmods").getAbsolutePath()))),
                () -> "nonexistent system jmods added: " + Arrays.toString(command.getArguments()));
    }

    @Test
    void createViaToolchainWithoutPackagedSystemJmodsDoesNotPassAModulePath() throws Exception {
        File javaHomeWithoutJmods =
                tempDir.resolve("toolchain-jdk-without-jmods").toFile();
        File bin = new File(javaHomeWithoutJmods, "bin");
        assertTrue(bin.mkdirs(), "test setup: fake toolchain JDK bin");
        // AbstractJModMojo looks for jmod.exe on Windows
        assertTrue(new File(bin, "jmod").createNewFile(), "test setup: fake jmod executable");
        assertTrue(new File(bin, "jmod.exe").createNewFile(), "test setup: fake jmod.exe executable");
        assertFalse(new File(javaHomeWithoutJmods, "jmods").exists(), "test setup: no jmods directory");

        RecordingJModCreateMojo mojo = newMojo(javaHomeWithoutJmods);
        mojo.toolchain = new Toolchain() {
            @Override
            public String getType() {
                return "jdk";
            }

            @Override
            public String findTool(String tool) {
                return new File(bin, tool).getAbsolutePath();
            }
        };

        mojo.execute();

        assertNotNull(mojo.commandLine, "jmod create command line");
        assertFalse(
                Arrays.asList(mojo.commandLine.getArguments()).stream()
                        .anyMatch(arg -> arg.startsWith("--module-path")),
                () -> "unexpected module path in " + Arrays.toString(mojo.commandLine.getArguments()));
    }

    /** JModCreateMojo doubles backslashes in path arguments, which matters on Windows. */
    private static String escaped(String path) {
        return path.replace("\\", "\\\\");
    }

    private RecordingJModCreateMojo newMojo(File javaHome) throws Exception {
        File outputDirectory = tempDir.resolve("target-" + javaHome.getName()).toFile();
        RecordingJModCreateMojo mojo = new RecordingJModCreateMojo(javaHome, outputDirectory);

        MavenProject project = new MavenProject();
        project.setFile(tempDir.resolve("pom.xml").toFile());
        Build build = new Build();
        build.setOutputDirectory(outputDirectory.getAbsolutePath());
        project.getModel().setBuild(build);
        project.setArtifact(new DefaultArtifact(
                "test", "test", "1.0", "compile", "jmod", null, new DefaultArtifactHandler("jmod")));
        mojo.project = project;
        return mojo;
    }

    /**
     * Stubs out only the process execution and executable lookup, so the test can run on any JDK while still
     * exercising {@link JModCreateMojo#execute()} and its JMODS-directory handling.
     */
    private static class RecordingJModCreateMojo extends JModCreateMojo {

        private final File javaHome;
        private final File outputDirectory;
        private MavenProject project;
        private Toolchain toolchain;
        private Commandline commandLine;

        RecordingJModCreateMojo(File javaHome, File outputDirectory) throws Exception {
            super(null, null);
            this.javaHome = javaHome;
            this.outputDirectory = outputDirectory;
            setField("outputFileName", "test");
            setField("outputDirectory", outputDirectory);
            setField("targetClassesDirectory", new File(outputDirectory, "classes"));
        }

        @Override
        public MavenProject getProject() {
            return project;
        }

        @Override
        protected String getJModExecutable() throws IOException {
            if (toolchain != null) {
                return super.getJModExecutable();
            }
            return new File(javaHome, "bin/jmod").getAbsolutePath();
        }

        @Override
        protected Toolchain getToolchain() {
            return toolchain;
        }

        @Override
        protected void executeCommand(Commandline cmd, File outputDirectory) {
            this.commandLine = cmd;
        }

        private void setField(String name, Object value) throws Exception {
            Field field = JModCreateMojo.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(this, value);
        }
    }
}
