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

import javax.inject.Inject;

import java.io.File;
import java.io.IOException;

import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.shared.utils.cli.Commandline;
import org.apache.maven.toolchain.ToolchainManager;

/**
 * Extracts a JMOD file using the selected JDK's {@code jmod extract} command.
 *
 * @since 3.1.0
 */
@Mojo(name = "unpack")
public class JModUnpackMojo extends AbstractJModMojo {

    /**
     * JMOD file to extract.
     */
    @Parameter(
            defaultValue = "${project.build.directory}/jmods/${project.artifactId}.jmod",
            property = "jmodfile",
            required = true)
    private File jmodFile;

    /**
     * Destination directory for extracted files. The JDK tool creates it if needed and replaces files with
     * matching paths. Other files in the directory are preserved.
     */
    @Parameter(defaultValue = "${project.build.directory}/unpacked", property = "jmod.outputDirectory", required = true)
    private File outputDirectory;

    @Inject
    public JModUnpackMojo(ToolchainManager toolchainManager) {
        super(toolchainManager);
    }

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (!jmodFile.isFile()) {
            throw new MojoFailureException("Unable to find " + jmodFile.getAbsolutePath());
        }
        try {
            Commandline command = new Commandline();
            command.setExecutable(getJModExecutable());
            command.createArg().setValue("extract");
            command.createArg().setValue("--dir");
            command.createArg().setValue(outputDirectory.getAbsolutePath());
            command.createArg().setValue(jmodFile.getAbsolutePath());
            executeCommand(command, outputDirectory);
        } catch (IOException e) {
            throw new MojoFailureException("Unable to find jmod command: " + e.getMessage(), e);
        }
    }
}
