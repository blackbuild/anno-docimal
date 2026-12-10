/*
 * The MIT License (MIT)
 *
 * Copyright (c) 2024-2026 Stephan Pauxberger
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

import org.gradle.testkit.runner.GradleRunner
import spock.lang.Issue
import spock.lang.Specification
import spock.lang.TempDir

import java.util.jar.JarEntry
import java.util.jar.JarFile
import java.util.jar.JarOutputStream

@Issue('104')
class AnnodocimalShadingConventionTest extends Specification {
    @TempDir File projectDir

    def 'preserves distinct upstream legal texts when dependencies use the same path'() {
        given:
        def firstNotice = 'Notice from the first bundled dependency'
        def secondNotice = 'Notice from the second bundled dependency'
        def firstLicense = 'License from the first bundled dependency'
        def secondLicense = 'License from the second bundled dependency'
        writeJar('first.jar', ['META-INF/NOTICE.txt': firstNotice, 'LICENSE': firstLicense])
        writeJar('second.jar', ['META-INF/NOTICE.txt': secondNotice, 'META-INF/LICENSE': secondLicense])
        new File(projectDir, 'settings.gradle').text = "rootProject.name = 'legal-resources'"
        new File(projectDir, 'build.gradle').text = '''
plugins {
    id 'java'
    id 'annodocimal-shading.conventions'
}

dependencies {
    implementation files('first.jar', 'second.jar')
}
'''

        when:
        GradleRunner.create().withProjectDir(projectDir).withPluginClasspath()
                .withArguments('shadowJar', '--offline').build()

        then:
        new JarFile(new File(projectDir, 'build/libs/legal-resources-all.jar')).withCloseable { jar ->
            def notices = jar.entries().findAll { it.name == 'META-INF/NOTICE.txt' }
            assert notices.size() == 1
            assert jar.getInputStream(notices[0]).getText('UTF-8').readLines().toSet() ==
                    [firstNotice, secondNotice] as Set
            assert entryText(jar, 'LICENSE') == firstLicense
            assert entryText(jar, 'META-INF/LICENSE') == secondLicense
            true
        }
    }

    private void writeJar(String name, Map<String, String> resources) {
        new JarOutputStream(new File(projectDir, name).newOutputStream()).withCloseable { jar ->
            resources.each { path, contents ->
                jar.putNextEntry(new JarEntry(path))
                jar.write(contents.getBytes('UTF-8'))
                jar.closeEntry()
            }
        }
    }

    private static String entryText(JarFile jar, String path) {
        jar.getInputStream(jar.getJarEntry(path)).getText('UTF-8')
    }
}
