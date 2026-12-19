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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AbstractJModMojoTest {

    private static final String JMOD = "jmod";

    @TempDir
    Path tempDir;

    @Test
    void prefersTheJdkThatRunsMaven() throws IOException {
        Path runningJdk = fakeJdk("running-jdk");
        Path otherJdk = fakeJdk("other-jdk");

        File jmod = AbstractJModMojo.findJModExecutable(runningJdk.toString(), javaHome(otherJdk), JMOD);

        assertEquals(runningJdk.resolve("bin").resolve(JMOD).toFile(), jmod);
    }

    @Test
    void fallsBackToTheParentOfABundledJre() throws IOException {
        Path jdk = fakeJdk("jdk8");
        Path jre = Files.createDirectories(jdk.resolve("jre"));

        File jmod = AbstractJModMojo.findJModExecutable(jre.toString(), Collections.emptyMap(), JMOD);

        assertEquals(jdk.resolve("bin").resolve(JMOD).toFile().getCanonicalFile(), jmod.getCanonicalFile());
    }

    @Test
    void fallsBackToJavaHomeWhenTheRunningJdkHasNoJMod() throws IOException {
        Path jre = Files.createDirectories(tempDir.resolve("runtime-without-jmod/bin"))
                .getParent();
        Path otherJdk = fakeJdk("other-jdk");

        File jmod = AbstractJModMojo.findJModExecutable(jre.toString(), javaHome(otherJdk), JMOD);

        assertEquals(otherJdk.resolve("bin").resolve(JMOD).toFile(), jmod);
    }

    @Test
    void failsWithoutJMod() throws IOException {
        Path jre = Files.createDirectories(tempDir.resolve("runtime-without-jmod/bin"))
                .getParent();

        IOException e = assertThrows(
                IOException.class,
                () -> AbstractJModMojo.findJModExecutable(jre.toString(), Collections.emptyMap(), JMOD));

        assertEquals("The environment variable JAVA_HOME is not correctly set.", e.getMessage());
    }

    private Path fakeJdk(String name) throws IOException {
        Path bin = Files.createDirectories(tempDir.resolve(name).resolve("bin"));
        Files.createFile(bin.resolve(JMOD));
        return bin.getParent();
    }

    private static Map<String, String> javaHome(Path jdk) {
        return Collections.singletonMap("JAVA_HOME", jdk.toString());
    }
}
