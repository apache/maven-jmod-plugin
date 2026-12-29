<!---
 Licensed to the Apache Software Foundation (ASF) under one or more
 contributor license agreements.  See the NOTICE file distributed with
 this work for additional information regarding copyright ownership.
 The ASF licenses this file to You under the Apache License, Version 2.0
 (the "License"); you may not use this file except in compliance with
 the License.  You may obtain a copy of the License at

      http://www.apache.org/licenses/LICENSE-2.0

 Unless required by applicable law or agreed to in writing, software
 distributed under the License is distributed on an "AS IS" BASIS,
 WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 See the License for the specific language governing permissions and
 limitations under the License.
-->

# Apache Maven JMod Plugin

[![Apache License, Version 2.0, January 2004](https://img.shields.io/github/license/apache/maven.svg?label=License)](https://www.apache.org/licenses/LICENSE-2.0)
[![Maven Central](https://img.shields.io/maven-central/v/org.apache.maven.plugins/maven-jmod-plugin.svg?label=Maven%20Central)](https://central.sonatype.com/artifact/org.apache.maven.plugins/maven-jmod-plugin)
[![Reproducible Builds](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/jvm-repo-rebuild/reproducible-central/master/content/org/apache/maven/plugins/maven-jmod-plugin/badge.json)](https://github.com/jvm-repo-rebuild/reproducible-central/blob/master/content/org/apache/maven/plugins/maven-jmod-plugin/README.md)
[![Verify](https://github.com/apache/maven-jmod-plugin/actions/workflows/maven-verify.yml/badge.svg)](https://github.com/apache/maven-jmod-plugin/actions/workflows/maven-verify.yml)

Creates [JMOD files](https://openjdk.org/jeps/261) with the JDK's `jmod` tool, and lists,
describes and unpacks them. A project with `<packaging>jmod</packaging>` builds a JMOD file in
the `package` phase, ready for the [Maven JLink Plugin](https://maven.apache.org/plugins/maven-jlink-plugin/).

- Documentation: <https://maven.apache.org/plugins/maven-jmod-plugin/>
- Issues: <https://github.com/apache/maven-jmod-plugin/issues>
- Contributing: read the [Maven developer guide](https://maven.apache.org/guides/development/guide-maven-development.html)
  and discuss new features on the [dev mailing list](https://maven.apache.org/mailing-lists.html) first

## Goals

| Goal | What it does |
|---|---|
| `jmod:create` | Builds the JMOD file; bound to `package` for the `jmod` packaging |
| `jmod:list` | Lists the entries of a JMOD file |
| `jmod:describe` | Prints the module descriptor of a JMOD file |
| `jmod:unpack` | Extracts every section of a JMOD file into a directory |

## Requirements

- Maven 3.9.0 or later. The plugin itself runs on Java 8.
- A JDK 9 or later that provides the `jmod` tool, taken from the JDK
  [toolchain](https://maven.apache.org/guides/mini/guide-using-toolchains.html) when one is configured,
  otherwise from the JDK that runs Maven, then from `JAVA_HOME`.
- JDKs built with [JEP 493](https://openjdk.org/jeps/493)
  ship no `jmods` directory; the plugin works with them too.
- Reproducible JMOD entries (`project.build.outputTimestamp`) need a `jmod` tool with `--date`:
  JDK 19 or later, or a JDK 17 update with the backport.

## Build

```shell
mvn verify
mvn -Prun-its verify
```

The integration tests call `jmod`, so they are skipped when Maven runs on JDK 8. To run them
from JDK 8, point the invoker at a newer JDK:

```shell
mvn -Prun-its verify -Dinvoker.javaHome=/path/to/jdk17
```

See [AGENTS.md](AGENTS.md) for project-specific regression checks.
