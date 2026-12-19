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
package org.apache.maven.plugins.jmod.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.Properties;

import org.apache.maven.lifecycle.mapping.LifecycleMapping;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JModLifecycleMappingProviderTest {

    @Test
    void bindsEveryDefaultPhaseFromTheBuiltResource() {
        LifecycleMapping mapping = new JModLifecycleMappingProvider().get();

        Map<String, String> phases = mapping.getLifecycles().get("default").getPhases();

        assertEquals(
                Arrays.asList(
                        "process-resources",
                        "compile",
                        "process-test-resources",
                        "test-compile",
                        "test",
                        "package",
                        "install",
                        "deploy"),
                new ArrayList<>(phases.keySet()));
        for (Map.Entry<String, String> phase : phases.entrySet()) {
            assertFalse(phase.getValue().contains("${"), "unfiltered version in " + phase);
        }
        assertTrue(phases.get("package").startsWith("org.apache.maven.plugins:maven-jmod-plugin:"));
        assertTrue(phases.get("package").endsWith(":create"));
    }

    @Test
    void rejectsAMissingPhase() {
        Properties bindings = new Properties();
        bindings.setProperty("compile", "org.apache.maven.plugins:maven-compiler-plugin:1.0:compile");

        IllegalStateException e =
                assertThrows(IllegalStateException.class, () -> new JModLifecycleMappingProvider(bindings));

        assertTrue(e.getMessage().contains("process-resources"), e.getMessage());
    }
}
