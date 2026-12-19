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

import javax.inject.Named;
import javax.inject.Provider;
import javax.inject.Singleton;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import org.apache.maven.lifecycle.mapping.DefaultLifecycleMapping;
import org.apache.maven.lifecycle.mapping.Lifecycle;
import org.apache.maven.lifecycle.mapping.LifecycleMapping;
import org.apache.maven.lifecycle.mapping.LifecyclePhase;

/**
 * Default lifecycle bindings for the {@code jmod} packaging. The plugin versions come from
 * {@code lifecycle.properties}, which the build fills in from the parent POM.
 */
@Singleton
@Named("jmod")
public final class JModLifecycleMappingProvider implements Provider<LifecycleMapping> {
    static final String BINDINGS_RESOURCE = "lifecycle.properties";

    private static final String[] PHASES = {
        "process-resources", "compile", "process-test-resources", "test-compile", "test", "package", "install", "deploy"
    };

    private final LifecycleMapping lifecycleMapping;

    public JModLifecycleMappingProvider() {
        this(loadBindings());
    }

    JModLifecycleMappingProvider(Properties bindings) {
        Map<String, LifecyclePhase> phases = new LinkedHashMap<>();
        for (String phase : PHASES) {
            String goals = bindings.getProperty(phase);
            if (goals == null || goals.trim().isEmpty()) {
                throw new IllegalStateException("No binding for phase " + phase + " in " + BINDINGS_RESOURCE);
            }
            phases.put(phase, new LifecyclePhase(goals.trim()));
        }
        Lifecycle lifecycle = new Lifecycle();
        lifecycle.setId("default");
        lifecycle.setLifecyclePhases(phases);
        this.lifecycleMapping = new DefaultLifecycleMapping(Collections.singletonList(lifecycle));
    }

    private static Properties loadBindings() {
        Properties bindings = new Properties();
        try (InputStream in = JModLifecycleMappingProvider.class.getResourceAsStream(BINDINGS_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException(
                        "Missing " + BINDINGS_RESOURCE + " next to " + JModLifecycleMappingProvider.class.getName());
            }
            bindings.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + BINDINGS_RESOURCE, e);
        }
        return bindings;
    }

    @Override
    public LifecycleMapping get() {
        return lifecycleMapping;
    }
}
