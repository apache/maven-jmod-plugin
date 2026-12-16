---
title: Unpack Goal
---

<!--
Copyright 2006 The Apache Software Foundation.

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
-->

# Unpack a JMOD file

Run the goal from a Maven project and pass the input archive and output directory.

```shell
mvn org.apache.maven.plugins:maven-jmod-plugin:${project.version}:unpack \
  -Djmodfile="archives/my module.jmod" -Djmod.outputDirectory="target/my module"
```

The input defaults to `target/jmods/<artifactId>.jmod` and the output defaults
to `target/unpacked` with Maven’s standard build directory. In a POM, use
`<jmodFile>` and `<outputDirectory>` in the goal’s configuration.

The goal uses the configured JDK toolchain, if available, to run
`jmod extract`. It extracts all sections, preserving their directory layout.
The tool creates the output directory if needed, replaces files with matching
paths and leaves unrelated files in place. A failed extraction can leave partial
output. Use trusted JMOD files and an output directory you control.
