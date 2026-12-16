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

['target/unpacked', 'target/output with spaces'].each { path ->
    def extracted = new File(basedir, path)
    assert new File(extracted, 'classes/module-info.class').isFile()
    ['bin', 'conf', 'include', 'legal', 'lib'].each { section ->
        assert new File(extracted, "${section}/fixture.txt").text == section
    }
}

assert new File(basedir, 'target/output with spaces/conf/unrelated.txt').text == 'will be preserved'

def log = new File(basedir, 'build.log').text
assert log.contains('Unable to find ' + new File(basedir, 'target/missing.jmod').absolutePath)
assert log.contains('Invalid JMOD file')
assert log.contains('zip END header not found')
