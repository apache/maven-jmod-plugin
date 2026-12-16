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

import java.util.spi.ToolProvider

def target = new File(basedir, 'target')
assert target.deleteDir()
def moduleInfo = new File(target, 'module-info.java')
target.mkdirs()
moduleInfo.text = 'module test.unpack {}'

def classes = new File(target, 'classes')
def javac = ToolProvider.findFirst('javac').orElseThrow()
assert javac.run(System.out, System.err, '-d', classes.path, moduleInfo.path) == 0

def args = ['create', '--class-path', classes.path]
[
    '--cmds': 'bin',
    '--config': 'conf',
    '--header-files': 'include',
    '--legal-notices': 'legal',
    '--libs': 'lib'
].each { option, section ->
    def directory = new File(target, "input/${section}")
    directory.mkdirs()
    new File(directory, 'fixture.txt').text = section
    args += [option, directory.path]
}

def archive = new File(target, 'jmods/unpack-plain.jmod')
archive.parentFile.mkdirs()
def jmod = ToolProvider.findFirst('jmod').orElseThrow()
args += archive.path
assert jmod.run(System.out, System.err, args as String[]) == 0

new File(archive.parentFile, 'input with spaces.jmod').bytes = archive.bytes
new File(target, 'invalid.jmod').text = 'not a JMOD'
new File(target, 'corrupt.jmod').bytes = Arrays.copyOf(archive.bytes, 12)

def existingOutput = new File(target, 'output with spaces/conf')
existingOutput.mkdirs()
new File(existingOutput, 'fixture.txt').text = 'will be replaced'
new File(existingOutput, 'unrelated.txt').text = 'will be preserved'

return true
