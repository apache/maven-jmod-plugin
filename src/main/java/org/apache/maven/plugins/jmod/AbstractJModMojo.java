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
import java.util.List;
import java.util.Map;

import org.apache.maven.execution.MavenSession;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;
import org.apache.maven.shared.utils.cli.CommandLineException;
import org.apache.maven.shared.utils.cli.CommandLineUtils;
import org.apache.maven.shared.utils.cli.Commandline;
import org.apache.maven.toolchain.Toolchain;
import org.apache.maven.toolchain.ToolchainManager;
import org.codehaus.plexus.util.Os;
import org.codehaus.plexus.util.StringUtils;

/**
 * This contains the code to handle toolchains and the execution of the command which is similar to code in
 * maven-jlink-plugin (maven-jdeps-plugin?). Later we need to think about a way to combine that code to reduce
 * duplication.
 *
 * @author Karl Heinz Marbaise <a href="mailto:khmarbaise@apache.org">khmarbaise@apache.org</a>
 */
public abstract class AbstractJModMojo extends AbstractMojo {

    @Parameter(defaultValue = "${project}", readonly = true, required = true)
    private MavenProject project;

    @Parameter(defaultValue = "${session}", readonly = true, required = true)
    private MavenSession session;

    /**
     * <p>
     * Specify the requirements for this JDK toolchain. This overrules the toolchain selected by the
     * maven-toolchain-plugin.
     * </p>
     * <strong>note:</strong> requires at least Maven 3.3.1.
     */
    @Parameter
    private Map<String, String> jdkToolchain;

    private final ToolchainManager toolchainManager;

    protected AbstractJModMojo(ToolchainManager toolchainManager) {
        this.toolchainManager = toolchainManager;
    }

    // TODO: Check how to prevent code duplication in maven-jlink, maven-jmod and maven-jdeps plugin?
    protected String getJModExecutable() throws IOException {
        Toolchain tc = getToolchain();

        String jModExecutable = null;
        if (tc != null) {
            jModExecutable = tc.findTool("jmod");
        }

        String jModCommand = "jmod" + (Os.isFamily(Os.FAMILY_WINDOWS) ? ".exe" : "");

        File jModExe;

        if (jModExecutable != null && !jModExecutable.isEmpty()) {
            jModExe = new File(jModExecutable);

            if (jModExe.isDirectory()) {
                jModExe = new File(jModExe, jModCommand);
            }

            if (Os.isFamily(Os.FAMILY_WINDOWS) && jModExe.getName().indexOf('.') < 0) {
                jModExe = new File(jModExe.getPath() + ".exe");
            }

            if (!jModExe.isFile()) {
                throw new IOException("The jmod executable '" + jModExe + "' doesn't exist or is not a file.");
            }
            return jModExe.getAbsolutePath();
        }

        return findJModExecutable(System.getProperty("java.home"), System.getenv(), jModCommand)
                .getAbsolutePath();
    }

    /**
     * Finds {@code jmod} in the JDK that runs Maven, then in {@code JAVA_HOME}. Since JDK 9 {@code java.home} is
     * the JDK directory itself; JDK 8 pointed it at the bundled JRE, whose parent holds {@code bin}.
     */
    static File findJModExecutable(String javaHomeProperty, Map<String, String> env, String jModCommand)
            throws IOException {
        if (javaHomeProperty != null) {
            File jdkJMod = new File(javaHomeProperty + File.separator + "bin", jModCommand);
            if (jdkJMod.isFile()) {
                return jdkJMod;
            }
            File jreParentJMod =
                    new File(javaHomeProperty + File.separator + ".." + File.separator + "bin", jModCommand);
            if (jreParentJMod.isFile()) {
                return jreParentJMod;
            }
        }

        String javaHome = env.get("JAVA_HOME");
        if (StringUtils.isBlank(javaHome)) {
            throw new IOException("The environment variable JAVA_HOME is not correctly set.");
        }
        if ((!new File(javaHome).getCanonicalFile().exists())
                || (new File(javaHome).getCanonicalFile().isFile())) {
            throw new IOException(
                    "The environment variable JAVA_HOME=" + javaHome + " doesn't exist or is not a valid directory.");
        }

        File jModExe = new File(javaHome + File.separator + "bin", jModCommand);
        if (!jModExe.getCanonicalFile().exists() || !jModExe.getCanonicalFile().isFile()) {
            throw new IOException("The jmod executable '" + jModExe
                    + "' doesn't exist or is not a file. Verify the JAVA_HOME environment variable.");
        }
        return jModExe;
    }

    protected boolean projectHasAlreadySetAnArtifact() {
        if (getProject().getArtifact().getFile() != null) {
            return getProject().getArtifact().getFile().isFile();
        } else {
            return false;
        }
    }

    protected void executeCommand(Commandline cmd, File outputDirectory) throws MojoExecutionException {
        if (getLog().isDebugEnabled()) {
            // no quoted arguments ???
            getLog().debug(CommandLineUtils.toString(cmd.getCommandline()).replaceAll("'", ""));
        }

        CommandLineUtils.StringStreamConsumer err = new CommandLineUtils.StringStreamConsumer();
        CommandLineUtils.StringStreamConsumer out = new CommandLineUtils.StringStreamConsumer();
        try {
            int exitCode = CommandLineUtils.executeCommandLine(cmd, out, err);

            String output = StringUtils.isBlank(out.getOutput())
                    ? null
                    : '\n' + out.getOutput().trim();

            if (exitCode != 0) {
                if (output != null && !output.isEmpty()) {
                    // Reconsider to use WARN / ERROR ?
                    getLog().info(output);
                }

                StringBuilder msg = new StringBuilder("\nExit code: ");
                msg.append(exitCode);
                if (err.getOutput() != null && !err.getOutput().isEmpty()) {
                    msg.append(" - ").append(err.getOutput());
                }
                msg.append('\n');
                msg.append("Command line was: ").append(cmd).append('\n').append('\n');

                throw new MojoExecutionException(msg.toString());
            }

            if (output != null && !output.isEmpty()) {
                String[] splitLines = StringUtils.split(output, "\n");
                for (String outputLine : splitLines) {
                    getLog().info(outputLine);
                }
            }
        } catch (CommandLineException e) {
            throw new MojoExecutionException("Unable to execute jmod command: " + e.getMessage(), e);
        }
    }

    /**
     * Convert a list into a.
     *
     * @param modules the list of modules
     * @return the string with the module list which is separated by {@code ,}
     */
    protected String getCommaSeparatedList(List<String> modules) {
        StringBuilder sb = new StringBuilder();
        for (String module : modules) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(module);
        }
        return sb.toString();
    }

    protected Toolchain getToolchain() {
        Toolchain tc = null;

        if (jdkToolchain != null) {
            List<Toolchain> tcs = toolchainManager.getToolchains(session, "jdk", jdkToolchain);

            if (tcs != null && !tcs.isEmpty()) {
                tc = tcs.get(0);
            }
        }

        if (tc == null) {
            // TODO: Check if we should make the type configurable?
            tc = toolchainManager.getToolchainFromBuildContext("jdk", session);
        }

        return tc;
    }

    public MavenProject getProject() {
        return project;
    }

    public MavenSession getSession() {
        return session;
    }
}
