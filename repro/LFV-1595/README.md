# The sandbox id-version postings format (IDVersionPostingsFormat, @lucene.experimental): IDVersionSegmentTermsEnum.seekExact(id, minIDVersion) can return false for an id whose indexed version is above the bound, when the enum already stands on that id in a block below the root that next() entered (or a seekCeil() that stepped down into it); an enum that is moved only by seekExact calls answered by the indexed version in the runs (the test: 26 ids with version 7, next() and then the bound 6; it fails with and without assertions on the 9.1.0 and 10.6.0 releases, on branch_11x and on main)

Finding LFV-1595 · Area: sandbox / codecs.idversion: the terms enum of the experimental id-version postings format (IDVersionSegmentTermsEnum.seekExact(BytesRef, long), a fork of the block-tree terms dictionary) · Priority: low · Impact: silent wrong results · Novelty: new

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You index ids with the sandbox module's IDVersionPostingsFormat, which stores a version with each id, take the field's terms enum, call next(), which returns the first id 'a00' (indexed with version 7), and then ask the same enum seekExact('a00', 6): is this id indexed with a version of at least 6? You expect true: the method's javadoc lets it fail fast only 'if the version indexed with the requested ID is less than the specified minIDVersion', a new enum of the same segment answers true to the same call, and so does the plain seekExact on the same enum. Instead it returns false, with and without assertions: when the target is the id the enum already stands on, the method first compares the bound with the highest version recorded for the current block, and for a block that next() entered the code does not set that value (it is 0 on a new enum), so the id's own version is not looked at; an enum that is moved only by seekExact calls, the use the format's javadoc describes, was not affected in the runs.

## Expected vs actual

- Expected: You expect true: the method's javadoc lets it fail fast only 'if the version indexed with the requested ID is less than the specified minIDVersion', a new enum of the same segment answers true to the same call, and so does the plain seekExact on the same enum.
- Actual: It returns false, with and without assertions: when the target is the id the enum already stands on, the method first compares the bound with the highest version recorded for the current block, and for a block that next() entered the code does not set that value (it is 0 on a new enum), so the id's own version is not looked at; an enum that is moved only by seekExact calls, the use the format's javadoc describes, was not affected in the runs.

## Files

- [src/org/apache/lucene/sandbox/codecs/idversion/TestIDVersionSeekExactOnTermFromNext.java](src/org/apache/lucene/sandbox/codecs/idversion/TestIDVersionSeekExactOnTermFromNext.java) (JUnit test)

## Run it

- Tested on Lucene main 9e9140c43b08 (a commit of 2026-11-27): reproduced, with assertions on and off.
- Tested on Lucene branch_11x bc20ad4e7963 (a commit of 2026-11-27): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene main b1099362566b (a commit of 2026-11-24): reproduced, with assertions on and off.
- Tested on Lucene branch_11x f4fd551ca6de (a commit of 2026-11-24): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): reproduced, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0).
- Tested on Lucene 9.1.0 (5b522487ba8e) (a commit of 2022-03-16): reproduced, with assertions on and off, on the 9.1.0 release jars, which are built from this commit (the tag releases/lucene/9.1.0).
- Not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (bc20ad4e7963) and on a build of Lucene main (9e9140c43b08), with and without assertions. The format is in Lucene's sandbox module and is marked @lucene.experimental; an enum that is moved only by seekExact calls answered by the indexed version in the runs. What the test does: it indexes 26 ids in one segment with IDVersionPostingsFormat ('a00' to 'a24' and 'b', each with version 7), takes the segment's terms enum, calls next(), which returns 'a00', and then asks the same enum seekExact('a00', 6): is 'a00' indexed with a version of at least 6? It expects true and gets false: java.lang.AssertionError from the test's assertTrue. Lucene throws nothing, and the outcome is the same with assertions on and off. The test's own input has no randomness; its directory comes from the test framework's newDirectory(), which draws it from the seed. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for a release, set V to its version (10.6.0, or 9.1.0, the oldest release this file was run on) and use the six jars of that release from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework, lucene-facet, lucene-queries, lucene-sandbox) in place of the six $LUCENE jars. For the Gradle alternative at the end of this page the module is lucene/sandbox: with the test copied to lucene/sandbox/src/test/org/apache/lucene/sandbox/codecs/idversion/ it reports 1 test completed, 1 failed, with the same error, on branch_11x bc20ad4e7963 and on main 9e9140c43b08, with -Ptests.asserts=true and with -Ptests.asserts=false.
- This finding was re-run on Lucene main a20960887bdb on 2026-11-30: still reproduces.
- How to read the outcome: a failing test is the finding reproducing: the run reports 1 test found and 1 test failed, with java.lang.AssertionError from the test's assertTrue on the answer of seekExact('a00', 6); Lucene throws no exception, and the outcome is the same with assertions on and off.
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=12.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:$LUCENE/lucene/facet/build/libs/lucene-facet-$V.jar
CP=$CP:$LUCENE/lucene/queries/build/libs/lucene-queries-$V.jar
CP=$CP:$LUCENE/lucene/sandbox/build/libs/lucene-sandbox-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions on, seed DEADBEEF
java -ea -esa --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -XX:ActiveProcessorCount=4 -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.sandbox.codecs.idversion.TestIDVersionSeekExactOnTermFromNext
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
