# SortedSetSelector's MIN, MAX, MIDDLE_MIN and MIDDLE_MAX views read the current document's ordinals again after an intoBitSet call that does not move (upTo &lt;= docID()), so on SimpleTextCodec, which since 10.6.0 exposes every single-valued SORTED_SET field through the MIN view, IndexSearcher.count of a FILTER conjunction throws ArrayIndexOutOfBoundsException: in the release 10.6.0; on main and branch_11x until upstream's fix #17107 of 2026-12-03 (new in 10.6.0)

Finding LFV-1349 · Area: search / SortedSetSelector views (intoBitSet), reached through codecs / SimpleText doc values · Priority: low · Impact: minor · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1349.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1349.html)

AI-assisted finding, confirmed by automated checks. Upstream status: Fixed, by qidaye (PR #17107) on 2026-12-03 (https://github.com/apache/lucene/pull/17107). PR #17107 ('Fix SortedSetSelector wrappers re-reading ords in intoBitSet', by qidaye, opened on 2026-12-02) was merged into main on 2026-12-03 as 489908fc2f30 and picked onto branch_11x as c7be6707a9e4 the same day; main and branch_11x have the change when read on 2026-12-04. The merged commit removes the intoBitSet overrides of the four SortedSetSelector views (25 lines of SortedSetSelector.java), adds four test methods to TestSortedSetSelector.java and an entry to CHANGES.txt. From our runs of 2026-12-03, each with and without assertions: this finding's test passes on main 489908fc2f30, 5751975bba64 and 141dd7d501be and on branch_11x c7be6707a9e4 and 94566db3c915, and it fails on main c20ee1349da0 and on branch_11x 52f15cb85b45, the commits before the change. This site files nothing upstream.

Fixed upstream: [#17107](https://github.com/apache/lucene/pull/17107) (commit [489908fc2f30](https://github.com/apache/lucene/commit/489908fc2f302e2f14c93a527522ce5e7d28ec6b)), merged 2026-12-03; also on branch_11x ([c7be6707a9e4](https://github.com/apache/lucene/commit/c7be6707a9e4)) and branch_10_6 ([45ead49ead91](https://github.com/apache/lucene/commit/45ead49ead91)).

## What it shows

You index 4,500 documents with SimpleTextCodec, a single-valued SORTED_SET field f on docs 0 and 4400 and a numeric doc-values field g on docs 1 and 4400, and call IndexSearcher.count on FILTER FieldExistsQuery(f) + FILTER FieldExistsQuery(g). You expect 1, as on the default codec and on 10.5.2. Instead count throws ArrayIndexOutOfBoundsException 'Index 1 out of bounds for length 1': the conjunction scorer makes an intoBitSet call that cannot move the iterator (upTo &lt;= docID()), which the intoBitSet javadoc defines as a no-op, but the SortedSetSelector MIN view that SimpleText puts in front of the field since 10.6.0 calls nextOrd() again for the current document and runs past its single ordinal. Where: the 10.6.0 release, and main and branch_11x until upstream's fix #17107 of 2026-12-03, which removed the views' intoBitSet overrides; on builds of main 489908fc2f30 and of branch_11x c7be6707a9e4 the count returns 1 (runs of 2026-12-03, with assertions on and off).

## Expected vs actual

- Expected: `count` returns 1 (only doc 4400 has both fields) and the test passes.
- Actual: On 10.6.0, and on main before upstream's fix #17107 of 2026-12-03 (the line numbers are of main `5adff78bb168`): `ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 1` at `SimpleTextDocValuesReader$9.nextOrd(:851)`, from `SortedSetSelector$MinValue.intoBitSet(:137)`.

## Files

- [src/org/apache/lucene/search/TestSimpleTextSortedSetConjunctionCount.java](src/org/apache/lucene/search/TestSimpleTextSortedSetConjunctionCount.java) (JUnit test)

## Run it

- Tested on Lucene main 5adff78bb168 (a commit of 2026-11-02): reproduced.
- The test fails with the 10.6.0 release jars, and it failed the same way on a build of branch_11x (bc20ad4e7963) and on Lucene main (9e9140c43b08), with and without assertions (run on 2026-11-28). Upstream's fix #17107 of 2026-12-03 repaired the defect on main (489908fc2f30), on branch_11x (the pick c7be6707a9e4) and on branch_10_6 (the pick 45ead49ead91): the test passes on builds of the main and branch_11x commits, with and without assertions (run on 2026-12-03). The finding's record has 10.6.0 as the first release with it (10.5.2 passes the test). What the test does: with SimpleTextCodec it indexes 4,500 documents, a single-valued SortedSetDocValuesField f on documents 0 and 4400 and a NumericDocValuesField g on documents 1 and 4400, and expects IndexSearcher.count of FILTER FieldExistsQuery(f) + FILTER FieldExistsQuery(g) to return 1. On a build with the defect the count throws java.lang.ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 1 from SimpleTextDocValuesReader's nextOrd under SortedSetSelector$MinValue.intoBitSet, so the test's own assertion is not reached. The layout is fixed by the test, not by the seed. To see the failure, set V=10.6.0 and use the three 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework) in place of the three $LUCENE jars; on a checkout of main or of branch_11x that has the fix the test passes (a branch_11x checkout builds 11.0.0-SNAPSHOT jars: set V=11.0.0-SNAPSHOT there). The file under src/ is in the package org.apache.lucene.search; the file at the top of this folder is the same test in the package org.apache.lucene.codecs.simpletext, as the finding page prints it: copied to lucene/codecs/src/test/org/apache/lucene/codecs/simpletext/ and run with ./gradlew :lucene:codecs:test --tests org.apache.lucene.codecs.simpletext.TestSimpleTextSortedSetConjunctionCount -Ptests.seed=DEADBEEF it reported 1 test completed, 1 failed, with the same exception, on main 9e9140c43b08, with -Ptests.asserts=true and with -Ptests.asserts=false.
- This finding was re-run on Lucene main 5371f3ea2d84 on 2026-12-06: it no longer reproduces there.
- How to read the outcome: a failing test is the finding reproducing: the count throws java.lang.ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 1; on the builds of main and branch_11x with upstream's fix that the note names, the test passes.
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

# run 1: assertions on, seed DEADBEEF
java -ea -esa -Xmx512m --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -XX:ActiveProcessorCount=3 -Dtests.seed=DEADBEEF \
     -cp "classes:$CP" org.junit.platform.console.ConsoleLauncher \
     execute --select-class org.apache.lucene.search.TestSimpleTextSortedSetConjunctionCount
```

Gradle alternative: copy the test into the matching module's `src/test/` tree of the checkout and run `./gradlew -p lucene/<module> test --tests <class> -Ptests.seed=<seed>` (add `-Ptests.asserts=true` for a run with assertions and `-Ptests.asserts=false` for one without: on main and on branch_11x the build takes the default from the seed).

## Files shown on the finding page

- [TestSimpleTextSortedSetConjunctionCount.java](TestSimpleTextSortedSetConjunctionCount.java)

## Feedback

Open an issue in [lucene-ai-bug-hunt](https://github.com/shbhar/lucene-ai-bug-hunt/issues). Please do not open issues or pull requests in apache/lucene about this finding unless a Lucene committer agrees it should be filed.
