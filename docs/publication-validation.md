# Publication validation

AnnoDocimal releases one product version across six Maven artifacts and two Gradle plugin IDs. The publication audit
checks that complete product without signing, publishing, credentials, or a pre-existing local Maven repository.

| Maven coordinate | Published role |
| --- | --- |
| `com.blackbuild.annodocimal:anno-docimal-annotations` | Documentation carrier annotations |
| `com.blackbuild.annodocimal:anno-docimal-apt` | Java annotation processor |
| `com.blackbuild.annodocimal:anno-docimal-ast` | Groovy AST capture and supported authoring API |
| `com.blackbuild.annodocimal:anno-docimal-global-ast` | Global Groovy AST capture service |
| `com.blackbuild.annodocimal:anno-docimal-generator` | Standalone source-projection generator |
| `com.blackbuild.annodocimal:anno-docimal-gradle-plugin` | Shaded Gradle plugin implementation |

The plugin marker IDs are `com.blackbuild.annodocimal.base-plugin` and
`com.blackbuild.annodocimal.groovy-plugin`. Their marker POMs point to the plugin implementation at the same version.

## Local publication audit

Run the complete network-independent audit with:

```shell
./gradlew :publication-smoke-tests:test
```

The audit stages unsigned artifacts directly under `build/publication-audit-repository`; it does not invoke a Maven
publish task, a Plugin Portal task, or a signing task. It verifies:

- all six primary JARs, POMs, Gradle module metadata files, source JARs, and Javadoc JARs;
- both plugin marker POMs and their exact implementation dependencies;
- intended Maven scopes, Gradle variants, referenced files, and publication descriptions;
- stable automatic module names plus the annotation-processor and global-AST service providers;
- both plugin descriptors and their implementation classes;
- relocated generator dependencies and the absence of accidental unrelocated, Gradle, Groovy, or JSpecify contents in
  the shaded generator and plugin JARs; and
- clean, offline Gradle and Apache Maven consumers resolving all six coordinates. The Gradle fixture also applies both
  plugin IDs. The Maven runtime is a pinned build-tool dependency and uses a fresh isolated local repository.

CI exposes this same audit as the **Clean publication and consumer smoke tests** check. Its result is behavioral
evidence for the local publication contract; a passing Sonar analysis is supplementary static analysis and never
substitutes for this check.

`verifyPublicationReleaseConfiguration`, included in the root `check`, inspects the signing tasks for every Maven
publication, the Maven Central staging and snapshot endpoints, and the Gradle Plugin Portal publication task. It does
not read signing credentials, create signatures, open a staging repository, or publish anything.

`publishCompleteProduct` is the sole checked-in remote-product entry point. It first requires the protected
`ANNODOCIMAL_RELEASE_AUTHORIZED` stage to agree with exact `-Prelease.stage` and `-Prelease.version` inputs, rejects
composite builds, and runs root `check` before it can invoke any Central or Plugin Portal task. The manually dispatched
release workflow selects that sentinel only after its unprivileged preflight maps the valid `rc` or `final` stage to the
separate `annodocimal-release-rc` or `annodocimal-release-final` environment. It does not authorize a tag, GitHub
Release, or Pages mutation; those remain ordered external steps in [the #45 runbook](../RELEASING.md).

## Archive license texts

Every published main, sources, Javadoc, and test-fixtures JAR contains the root MIT license at
`META-INF/anno-docimal/LICENSE`. To verify a staged or downloaded JAR against the root license from its source revision:

```shell
unzip -p "$jar" META-INF/anno-docimal/LICENSE | cmp LICENSE -
```

The Javadoc JARs also contain the JDK's OpenJDK and jQuery legal files under `legal/`. The generator and Gradle plugin
main JARs additionally contain `JavaPoet-LICENSE.txt`, `ASM-LICENSE.txt`, and `THIRD-PARTY-NOTICES.txt` under
`META-INF/anno-docimal/`. The notice identifies JavaPoet, ASM, and ASM Tree. When shaded dependencies contribute
different license or notice files at the same archive path, the first keeps its path and the other copies are stored
intact under `META-INF/anno-docimal/shaded-legal/`, keyed by SHA-256 and original path. The current upstream
binary JARs contain no standalone license or notice entries. The bundled texts come from the tagged
[JavaPoet 1.13.0 license](https://github.com/square/javapoet/blob/javapoet-1.13.0/LICENSE.txt) and
[ASM 9.10.1 license](https://gitlab.ow2.org/asm/asm/-/blob/ASM_9_10_1/LICENSE.txt). Recheck the license texts,
attribution, and any upstream notice files when updating these dependencies.

The staged archive example is exercised by `LocalPublicationContractTest.published JARs carry the complete project
license` for [issue #104](https://github.com/blackbuild/anno-docimal/issues/104). The audit also checks the shaded
license and notice contents, the MIT declaration in all six implementation POMs, and both POM-only plugin markers.
Run the separate build-logic test to verify that colliding upstream files survive shading:

```shell
./gradlew -p buildSrc test --tests AnnodocimalShadingConventionTest
```

For the 1.0.2 release, run the publication audit against the exact release build and check the same entries in the
release's staged archives. After propagation, download the six main, six sources, six Javadoc, and AST test-fixtures
JARs from Maven Central and check their license entries against the staged release. Fetch the Gradle plugin
implementation JAR through the Plugin Portal and compare its SHA-256 with Central's copy. Retain the archive,
POM, and marker checks with the release evidence before completing #104.

## Authorized public RC validation

After one exact immutable RC version has been explicitly authorized and published to the public repositories, validate
that version with:

```shell
./gradlew publicRcSmoke -PannodocimalVersion=1.0.0-rc.1
```

The version must match `MAJOR.MINOR.PATCH-rc.NUMBER`; dynamic versions and snapshots are rejected. The generated clean
fixtures use fresh, isolated Gradle user homes and only Maven Central and the Gradle Plugin Portal. They contain no local
repository, flat-directory, composite-build, or project fallback, and exercise all six Maven artifacts and both plugin
IDs at the exact supplied version.

Preparing this task does not authorize an RC or a release. Until an authorized RC exists publicly, successful public
resolution remains an external delivery condition. Issue #45 owns the release runbook, protected authorization,
publication order, and recovery procedure. Its documentation-site handoff must retain proof before a final render writes
an RC successor status record; that mutable root record is the only permitted post-publication status change and never
rewrites an RC snapshot or manifest. A `pending` candidate or final documentation render may provide protected,
unlisted pre-publication evidence, but it authorizes no artifact publication, public status record, or navigation alias.
That single-use pending evidence is distinct from the disposable, non-release static-HTML presentation rehearsal. Its
local artifact is selected from `local-rehearsal/`; one or more maintainer-led platform rehearsals may temporarily use
that artifact from a clearly experimental Pages branch. They record each validation in #71 and keep Pages unprotected
until the first result is verified and accepted, after which Pages is deactivated and the branch is removed. They are not
retained on the canonical Pages ledger.

The canonical documentation writer is a separate, master-only, reviewed
`annodocimal-pages-writer`-gated job, not part of render, crawl, publication smoke, or rehearsal. It requires the
requested exact source to still be current `master`, validates the staged immutable manifest binding, and uses the
dedicated environment-scoped Pages-writer App only for the `gh-pages` push. A remote read-back must confirm the pushed
commit and manifest before the job succeeds. The separate `github-pages` environment is the credential-free GitHub
Pages service deployment from the protected `gh-pages` branch; it never receives or mints the App token. This is
deployment integrity evidence; it neither authorizes a release nor changes #45's ordering, recovery, RC/final, tagging,
signing, or release-record ownership.

The sole source-selection exception is an `archived` render from its exact `v<version>` tag. It remains protected by the
same App-only writer, immutable-path absence check, manifest binding, and remote read-back; it exists only so historical
documentation can occupy its required `/<version>/` route and appear in the `/archive/` discovery index.

Public routing preserves every RC, final, and historical snapshot at `/<version>/`; `/archive/` is only the historical
discovery index. The protected writer may advance labelled `/preview/`, `/stable/`, or `/<maintained-line>/` aliases only
when its `deploy=true` dispatch supplies the HTTPS #45-recorded public-artifact proof reference. Pending evidence rejects that input,
stays at `pending/<version>/<full-source-sha>/`, and advances neither aliases nor public status.
