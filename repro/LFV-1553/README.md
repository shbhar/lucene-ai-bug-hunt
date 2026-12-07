# Test suite on branch_11x and main (both unreleased) until upstream's repair #17086 of 2026-11-27: the two testDictionaryReuse tests added by #14397 failed for some seeds, because they asserted one segment on a writer made with newIndexWriterConfig(), which for some seeds sets maxBufferedDocs so low (2..6 for the seven documents of the stored-fields test, 2..5 for the six of the term-vectors test) that the documents were flushed into several segments; the failures did not come from the code under test

Finding LFV-1553 · Area: test sources / core codec tests: the dictionary-reuse tests of the compressing stored-fields and term-vectors formats (LZ4 with a preset dictionary) · Priority: low · Impact: minor · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1553.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1553.html)

AI-assisted finding, confirmed by automated checks. Upstream status: Fixed, by Alan Woodward (romseygeek; Lucene committer; PR #17086, merged by them on 2026-11-27; their cherry-pick to branch_11x was committed the same day) on 2026-11-27 (https://github.com/apache/lucene/pull/17086). Alan Woodward (romseygeek) repaired the two tests in PR #17086, opened on 2026-11-26 with the words that testDictionaryReuse 'makes assumptions about the segment layout, which can be incorrect if we randomly use a very small index buffer and force extra flushes': the writer of each test now gets setMaxBufferedDocs(IndexWriterConfig.DISABLE_AUTO_FLUSH) and the default RAM buffer size. The first commit changed the stored-fields test; a second commit of 2026-11-27 brought the same change to the term-vectors test, and its author merged the pull request into main that day as cae8a4c32e2; the author's cherry-pick to branch_11x, 278b0d20d3f, was committed the same day and was on the branch when read on 2026-11-27. From our runs of 2026-11-27, each with and without assertions: Lucene's own two tests, compiled from the files as each commit has them, pass on main cae8a4c32e27 and on branch_11x 278b0d20d3f7 with the seeds that failed before and in 20,000 iterations per test with each of two master seeds, and fail on the commits before them (main c608a54cf430, branch_11x 3346063cbe05). This site files nothing upstream.

Fixed upstream: [#17086](https://github.com/apache/lucene/pull/17086) (commit [cae8a4c32e27](https://github.com/apache/lucene/commit/cae8a4c32e272a9a4a102b91f1bf88c4ea5dcf64)), merged 2026-11-27; also on branch_11x ([278b0d20d3f7](https://github.com/apache/lucene/commit/278b0d20d3f7)).

## What it shows

You ran Lucene's own tests on branch_11x or on main before upstream's repair of 2026-11-27 (#17086) and expected TestCompressingStoredFieldsFormat.testDictionaryReuse and TestCompressingTermVectorsFormat.testDictionaryReuse, the two tests added with #14397, to pass unless the code they test is wrong. Instead they failed for some seeds with 'java.lang.AssertionError: expected:&lt;1&gt; but was:&lt;2&gt;' (in other runs 3, and 4 for the stored-fields test), for example both with the master seed 8621B64601478ADE: each asserted that its seven or six documents are one segment, on a writer made with newIndexWriterConfig() and NoMergePolicy, and for some seeds that helper of the test framework sets maxBufferedDocs to a value of 2..6 (2..5 for the six documents), so the writer flushed several segments and nothing merged them. It was a false alarm of the two tests, not a wrong stored value or term vector: the assertion failed before the test read a stored value or term vector, and the same seeds passed once the tests pinned maxBufferedDocs (run with .setMaxBufferedDocs(100) on the two writer configs); the tests are on branch_11x (since the backport 15b6826d849f of 2026-11-19) and on main, both unreleased, and in no release; on a build of branch_11x 5d7ca54ba503 the same master seed failed both tests, with assertions on and off. Repaired upstream on 2026-11-27 by #17086, which sets setMaxBufferedDocs(IndexWriterConfig.DISABLE_AUTO_FLUSH) and the default RAM buffer size on the two writers: from main cae8a4c32e27 and branch_11x 278b0d20d3f7 on the same seeds pass (run on 2026-11-27, with assertions on and off).

## Expected vs actual

- Expected: One segment: `assertEquals(1, reader.leaves().size())` holds, as both `testDictionaryReuse` tests assert.
- Actual: `java.lang.AssertionError: expected:<1> but was:<2>` for the one test of this page with its seed `7D797B773AD37D33`; Lucene's own two tests with the seed `8621B64601478ADE`, in a checkout from before upstream's repair of 2026-11-27: `but was:<3>` (stored fields) and `but was:<2>` (term vectors).

## Files

- [src/org/apache/lucene/codecs/lucene90/compressing/TestSevenDocumentsAreOneSegment.java](src/org/apache/lucene/codecs/lucene90/compressing/TestSevenDocumentsAreOneSegment.java) (JUnit test)

## Run it

- Tested on Lucene main 9e9140c43b08 (a commit of 2026-11-27): Lucene's own two tests pass there with the seed 8621B64601478ADE, with assertions on and off, so the finding no longer reproduces (re-run of 2026-11-27; Lucene's own build on 2026-11-28). The test of this folder still fails 1 of 1, with assertions on and off (run on 2026-11-28): it keeps the writer set-up from before upstream's repair.
- Tested on Lucene branch_11x bc20ad4e7963 (a commit of 2026-11-27): the same: Lucene's own two tests pass (runs of 2026-11-27 and 2026-11-28), and the test of this folder still fails 1 of 1, with assertions on and off (run on 2026-11-28; set V=11.0.0-SNAPSHOT).
- Tested on Lucene main 1a59f96fc6de (a commit of 2026-11-21): reproduced, with assertions on and off.
- Tested on Lucene branch_11x 3221dd4cf3a1 (a commit of 2026-11-20): reproduced, with assertions on and off (set V=11.0.0-SNAPSHOT).
- Tested on Lucene main f2b061406c4b (a commit of 2026-11-19): reproduced, with assertions on and off.
- Tested on Lucene branch_11x 75eea467ac52 (a commit of 2026-11-19): reproduced, with assertions on and off (set V=11.0.0-SNAPSHOT).
- Tested on Lucene main f6e694652c3d (a commit of 2026-11-19): reproduced, with assertions on and off.
- What the test is: the writer set-up that Lucene's two testDictionaryReuse tests had until upstream's repair of 2026-11-27 (newIndexWriterConfig() with NoMergePolicy, without their codec line) and their assertion, with seven empty documents. It is a copy of that set-up and does not follow upstream's files, so it fails on a build with the repair as on one without: with the seed 7D797B773AD37D33 the seven documents are flushed into two segments on the builds named above, and the test fails with 'expected:&lt;1&gt; but was:&lt;2&gt;'. The seed is this test's own (Lucene's own two tests pass with it) and is bound to the order in which a build's test framework draws its random values, so this test does not show which builds have the two tests or the finding: with the same seed it also fails on main 2dcbaebd8fd6 and on branch_11x b98f116b3179, two commits from before #14397 reached each branch, and it passes with the 10.6.0 release jars (runs of 2026-11-19, with assertions on and off; for the release, the three 10.6.0 jars from Maven Central, org.apache.lucene: lucene-core, lucene-codecs and lucene-test-framework, stand in place of the three $LUCENE jars). Whether a build has the finding is read from Lucene's own two tests, run in a checkout of main or of branch_11x: ./gradlew :lucene:core:test --tests org.apache.lucene.codecs.lucene90.compressing.TestCompressingStoredFieldsFormat.testDictionaryReuse --tests org.apache.lucene.codecs.lucene90.compressing.TestCompressingTermVectorsFormat.testDictionaryReuse -Ptests.seed=8621B64601478ADE. In a checkout that has the two tests and not yet upstream's repair (#17086; main from a4c11a89a5e9 up to c608a54cf430, branch_11x from 15b6826d849f up to 3346063cbe05) it fails both, 'expected:&lt;1&gt; but was:&lt;3&gt;' for the stored-fields test and 'expected:&lt;1&gt; but was:&lt;2&gt;' for the term-vectors test (run on 2026-11-20 on main f2b061406c4b and on branch_11x 75eea467ac52 and on 2026-11-28 on main c608a54cf430 and on branch_11x 3346063cbe05, also with -Ptests.asserts=false). With the repair (main from cae8a4c32e27, branch_11x from 278b0d20d3f7) it passes both (run on 2026-11-28 on main 9e9140c43b08 and on branch_11x bc20ad4e7963, also with -Ptests.asserts=false). To see the failure, check out main c608a54cf430 or branch_11x 3346063cbe05, the last commit of each before the repair. On a checkout of branch_11x set V=11.0.0-SNAPSHOT in the commands below.
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: it no longer reproduces there.
- How to read the outcome: the test of this folder fails with java.lang.AssertionError: expected:&lt;1&gt; but was:&lt;2&gt; where the writer set-up that the two tests had before upstream's repair gives two segments, also on a build with the repair; whether a build has the finding is read from Lucene's own two tests, as the note above says.
- Seeds: a rerun with the same seed replays the same random choices. Assertions off (-da -dsa -Dtests.asserts=false) is the production-like setting.

```bash
# Lucene checkout at the tested commit, built with: ./gradlew --no-daemon assemble   (JDK 25)
LUCENE=/path/to/lucene; V=12.0.0-SNAPSHOT
CP=$LUCENE/lucene/core/build/libs/lucene-core-$V.jar
CP=$CP:$LUCENE/lucene/codecs/build/libs/lucene-codecs-$V.jar
CP=$CP:$LUCENE/lucene/test-framework/build/libs/lucene-test-framework-$V.jar
CP=$CP:randomizedtesting-runner-2.9.2.jar:junit-4.13.2.jar:hamcrest-3.0.jar   # test-framework dependencies (Maven Central)
CP=$CP:junit-platform-console-standalone-6.1.3.jar   # JUnit Platform console launcher (Maven Central)

javac -d classes -cp "$CP" $(find src -name '*.java')

# run 1: assertions on, seed 7D797B773AD37D33
java -ea -esa --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -Dtests.seed=7D797B773AD37D33 \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.codecs.lucene90.compressing.TestSevenDocumentsAreOneSegment
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Files shown on the finding page

- [TestSevenDocumentsAreOneSegment.java](TestSevenDocumentsAreOneSegment.java)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
