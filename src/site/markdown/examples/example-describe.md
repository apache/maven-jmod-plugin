---
title: Describe a JMOD file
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

# Describe a JMOD file

The `describe` goal prints the module descriptor stored in a JMOD file: its name and version, exports and requirements. Configure the plugin as an extension [as shown on the usage page](../usage.html),
then add an execution of the `describe` goal:

```xml
<plugin>
  <artifactId>maven-jmod-plugin</artifactId>
  <!-- version and <extensions>true</extensions> as on the usage page -->
  <executions>
    <execution>
      <id>describe</id>
      <goals>
        <goal>describe</goal>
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

The `package` phase creates the JMOD file, and the `describe` goal then prints:

```text
[INFO] The following information is contained in the module file /.../first-mod/target/jmods/first-mod.jmod
[INFO] com.corporate.project@1.0-SNAPSHOT
[INFO] exports com.corporate.project
[INFO] requires java.base
```

To run the goal once on an existing JMOD file, call it from the command line instead:

```shell
mvn jmod:describe -Djmodfile=target/jmods/first-mod.jmod
```
