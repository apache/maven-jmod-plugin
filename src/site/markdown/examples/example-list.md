---
title: List the entries of a JMOD file
author: 
  - Karl Heinz Marbaise khmarbaise@apache.org
date: 2017-09-01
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

# List the entries of a JMOD file

The `list` goal prints every entry of a JMOD file. Configure the plugin as an extension [as shown on the usage page](../usage.html),
then add an execution of the `list` goal:

```xml
<plugin>
  <artifactId>maven-jmod-plugin</artifactId>
  <!-- version and <extensions>true</extensions> as on the usage page -->
  <executions>
    <execution>
      <id>list</id>
      <goals>
        <goal>list</goal>
      </goals>
      <phase>verify</phase>
    </execution>
  </executions>
</plugin>
```

Run the build:

```shell
mvn clean verify
```

The `package` phase creates the JMOD file, and the `list` goal then prints:

```text
[INFO] The following files are contained in the module file /.../first-mod/target/jmods/first-mod.jmod
[INFO] classes/module-info.class
[INFO] classes/com/corporate/project/Main.class
[INFO] conf/config.1
[INFO] conf/config.2
[INFO] conf/sub-configuration/config.sub
[INFO] include/first.h
[INFO] legal/first.md
[INFO] bin/first.cmd
[INFO] bin/first.sh
[INFO] bin/test.sh
[INFO] lib/native-lib.so
```

To run the goal once on an existing JMOD file, call it from the command line instead:

```shell
mvn jmod:list -Djmodfile=target/jmods/first-mod.jmod
```
