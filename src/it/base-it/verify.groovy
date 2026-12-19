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

import java.util.jar.*

def target = new File(basedir, 'target')
assert (target.exists() && target.isDirectory()) : 'target file is missing or not a directory.'

def artifact = new File( target, 'jmods/maven-jmod-plugin-base-it.jmod' )
assert ( artifact.exists() && artifact.isFile() ) : 'target file is missing or a directory.'

def resourceNames = ['classes/module-info.class', 'classes/myproject/HelloWorld.class',] as Set

// jmod --date shipped in JDK 19 and was backported to a JDK 17 update, but is not
// present in JDK 18. Probe the tool instead of assuming a feature release, so a
// JDK 17 build with the backport is checked too.
def javaHome = new File(System.getProperty('java.home')).canonicalFile
def jmodName = System.getProperty('os.name').toLowerCase(Locale.ROOT).startsWith('windows') ? 'jmod.exe' : 'jmod'
def jmodCandidates = [new File(new File(javaHome, 'bin'), jmodName), new File(new File(javaHome, '../bin'), jmodName)]
def envJavaHome = System.getenv('JAVA_HOME')
if (envJavaHome) {
    jmodCandidates << new File(new File(envJavaHome, 'bin'), jmodName)
}
def jmod = jmodCandidates.find { it.isFile() }
assert jmod != null : 'jmod executable not found'

def help = new ProcessBuilder(jmod.absolutePath, '--help').start()
def helpOutput = help.inputStream.getText('UTF-8')
help.waitFor()
assert help.exitValue() == 0 : 'jmod --help did not succeed'
def supportsDate = helpOutput.contains('--date')

// jmod stores the UTC wall clock in the ZIP DOS timestamp field, which
// java.util.zip reinterprets in the default time zone. Compare wall-clock
// values so the check is independent of the machine's time zone.
def expectedEntryTime = java.time.LocalDateTime.parse('2020-01-02T03:04:06')

def contents = [] as Set

def jar = new JarFile( artifact )
def jarEntries = jar.entries()
while ( jarEntries.hasMoreElements() ) {
    def entry = (JarEntry) jarEntries.nextElement()
    if ( !entry.isDirectory() ) {
        // Only compare files
        contents.add( entry.getName() )
        if (supportsDate) {
            assert entry.getLastModifiedTime().toInstant()
                    .atZone(java.time.ZoneId.systemDefault()).toLocalDateTime() == expectedEntryTime
        }
    }
}

jar.close()
assert resourceNames == contents
