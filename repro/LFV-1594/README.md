# IDVersionSegmentTermsEnum of the sandbox id-version postings format (IDVersionPostingsFormat, @lucene.experimental) can answer a seekExact from a block it has not loaded: on an enum that next(), or a seekCeil() that stepped to the next indexed id, moved into a block, after a seekExact(laterId, minIDVersion) that returned false by the block's maximum version, seekExact of the id the enum stood on returns true and postings() gives document 0 for an id that is document 1 (getVersion() 0 for version 100); with assertions on that seek throws AssertionError (a test of this sequence, in a copy adapted to the older API before 9.1.0, fails on each of the 15 releases it ran on from 4.9.0, the first with the class, to 10.6.0, and on branch_11x and main)

Finding LFV-1594 · Area: sandbox / codecs.idversion: the terms enum of the experimental id-version postings format (IDVersionSegmentTermsEnum, a fork of the block tree terms dictionary's enum) · Priority: low · Impact: silent wrong results · Novelty: new

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

The sandbox IDVersionPostingsFormat (experimental; no other code of Lucene uses it) stores a version with each id, and its terms enum offers seekExact(id, minIDVersion), a lookup that can answer false from the terms index alone when the block's maximum version is below the bound. You walk the ids of a segment with next() and stand on 'id00' (a seekCeil() that steps to 'id00' leads to the same), ask the same enum seekExact('id01', 8), which rightly returns false because 'id01' has version 7, and then call seekExact('id00') to go back; you expect what a seekExact that returns true gives on a terms enum: the enum positioned on 'id00', with its postings. Instead the seek returns true without loading the block again: with assertions off postings() gives document 0 although 'id00' is document 1 (getVersion() gives 0, not 7), and with assertions on the seek throws AssertionError; in the runs an enum that is moved only by the seekExact forms, the lookup use the format documents, answers right.

## Expected vs actual

- Expected: You expect what a seekExact that returns true gives on a terms enum: the enum positioned on 'id00', with its postings.
- Actual: The seek returns true without loading the block again: with assertions off postings() gives document 0 although 'id00' is document 1 (getVersion() gives 0, not 7), and with assertions on the seek throws AssertionError; in the runs an enum that is moved only by the seekExact forms, the lookup use the format documents, answers right.

## Files

- [src/org/apache/lucene/sandbox/codecs/idversion/TestIDVersionSeekExactAfterFastVersionMiss.java](src/org/apache/lucene/sandbox/codecs/idversion/TestIDVersionSeekExactAfterFastVersionMiss.java) (JUnit test)

## Run it

- Tested on Lucene main 9e9140c43b08 (a commit of 2026-11-27): reproduced, with assertions on and off.
- Tested on Lucene branch_11x bc20ad4e7963 (a commit of 2026-11-27): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene main b1099362566b (a commit of 2026-11-24): reproduced, with assertions on and off.
- Tested on Lucene branch_11x f4fd551ca6de (a commit of 2026-11-24): reproduced, with assertions on and off (11.0.0-SNAPSHOT).
- Tested on Lucene 10.6.0 (4ae946e5a9b9) (a commit of 2026-10-26): reproduced, with assertions on and off, on the 10.6.0 release jars, which are built from this commit (the tag releases/lucene/10.6.0).
- Tested on Lucene 9.1.0 (5b522487ba8e) (a commit of 2022-03-16): reproduced, with assertions on and off, on the 9.1.0 release jars, which are built from this commit (the tag releases/lucene/9.1.0).
- Not new in 11.0: the test fails the same two ways with the 10.6.0 release jars, on a build of branch_11x (bc20ad4e7963) and on a build of Lucene main (9e9140c43b08). The format is in Lucene's sandbox module and is marked @lucene.experimental. What the test does: it indexes 26 ids in one segment with IDVersionPostingsFormat, 'zz' first (document 0) and then 'id00' to 'id24', each with version 7; on the segment's terms enum it calls next(), which returns 'id00', then seekExact('id01', 8), which returns false because 'id01' has version 7, then seekExact('id00'), and it expects document 1 from postings(). The two modes show two outcomes. With assertions on (the command as printed) the seekExact of 'id00' throws java.lang.AssertionError out of IDVersionSegmentTermsEnumFrame.decodeMetaData, an assertion of Lucene's own, and the test's check of the document is not reached. With assertions off (-da -dsa -Dtests.asserts=false in place of -ea -esa) that seek returns true and postings() gives document 0: java.lang.AssertionError: expected:&lt;1&gt; but was:&lt;0&gt;. The finding rests on the run with assertions off. The test's own input has no randomness. A branch_11x checkout builds 11.0.0-SNAPSHOT jars, so set V=11.0.0-SNAPSHOT there; for a release, set V to its version (10.6.0, or 9.1.0, the oldest release this file was run on) and use the six jars of that release from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework, lucene-facet, lucene-queries, lucene-sandbox) in place of the six $LUCENE jars. For the Gradle alternative at the end of this page the module is lucene/sandbox: with the test copied to lucene/sandbox/src/test/org/apache/lucene/sandbox/codecs/idversion/ it reports 1 test completed, 1 failed, in the same two ways, on branch_11x bc20ad4e7963 and on main 9e9140c43b08, with -Ptests.asserts=true and with -Ptests.asserts=false.
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: still reproduces.
- How to read the outcome: a failing test is the finding reproducing: the run reports 1 test found and 1 test failed; with assertions on (the command as printed) the failure is java.lang.AssertionError thrown in IDVersionSegmentTermsEnumFrame.decodeMetaData under the test's seekExact of 'id00', and with assertions off it is java.lang.AssertionError: expected:&lt;1&gt; but was:&lt;0&gt; at the test's check of the document.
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
     execute --select-class org.apache.lucene.sandbox.codecs.idversion.TestIDVersionSeekExactAfterFastVersionMiss
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
