# SortedSetSelector's MIN, MAX, MIDDLE_MIN and MIDDLE_MAX views read the current document's ordinals again after an intoBitSet call that does not move (upTo &lt;= docID()), so on SimpleTextCodec, which since 10.6.0 exposes every single-valued SORTED_SET field through the MIN view, IndexSearcher.count of a FILTER conjunction throws ArrayIndexOutOfBoundsException (new in 10.6.0)

Finding LFV-1349 · Area: search / SortedSetSelector views (intoBitSet), reached through codecs / SimpleText doc values · Priority: low · Impact: minor · Novelty: new

Finding page: [https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1349.html](https://shbhar.github.io/lucene-ai-bug-hunt/bugs/LFV-1349.html)

AI-assisted finding, confirmed by automated checks, not yet triaged by a human Lucene committer. This site files nothing upstream.

## What it shows

You index 4,500 documents with SimpleTextCodec, a single-valued SORTED_SET field f on docs 0 and 4400 and a numeric doc-values field g on docs 1 and 4400, and call IndexSearcher.count on FILTER FieldExistsQuery(f) + FILTER FieldExistsQuery(g). You expect 1, as on the default codec and on 10.5.2. Instead count throws ArrayIndexOutOfBoundsException 'Index 1 out of bounds for length 1': the conjunction scorer makes an intoBitSet call that cannot move the iterator (upTo &lt;= docID()), which the intoBitSet javadoc defines as a no-op, but the SortedSetSelector MIN view that SimpleText puts in front of the field since 10.6.0 calls nextOrd() again for the current document and runs past its single ordinal.

## Expected vs actual

- Expected: `count` returns 1 (only doc 4400 has both fields) and the test passes.
- Actual: `ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 1` at `SimpleTextDocValuesReader$9.nextOrd(:851)`, from `SortedSetSelector$MinValue.intoBitSet(:137)`.

## Files

- [src/org/apache/lucene/search/TestSimpleTextSortedSetConjunctionCount.java](src/org/apache/lucene/search/TestSimpleTextSortedSetConjunctionCount.java) (JUnit test)

## Run it

- Tested on Lucene main 9e9140c43b08 (a commit of 2026-11-27): still reproduces.
- Tested on Lucene main 5adff78bb168 (a commit of 2026-11-02): reproduced.
- Not new in 11.0: the test fails the same way with the 10.6.0 release jars, on a build of branch_11x (bc20ad4e7963) and on Lucene main (9e9140c43b08), with and without assertions (run on 2026-11-28); the finding's record has 10.6.0 as the first release with it (10.5.2 passes the test). What the test does: with SimpleTextCodec it indexes 4,500 documents, a single-valued SortedSetDocValuesField f on documents 0 and 4400 and a NumericDocValuesField g on documents 1 and 4400, and expects IndexSearcher.count of FILTER FieldExistsQuery(f) + FILTER FieldExistsQuery(g) to return 1. The count throws java.lang.ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 1 from SimpleTextDocValuesReader's nextOrd under SortedSetSelector$MinValue.intoBitSet, so the test's own assertion is not reached. The layout is fixed by the test, not by the seed. On a branch_11x checkout set V=11.0.0-SNAPSHOT; for the release, set V=10.6.0 and use the three 10.6.0 jars from Maven Central (org.apache.lucene: lucene-core, lucene-codecs, lucene-test-framework) in place of the three $LUCENE jars. The file under src/ is in the package org.apache.lucene.search; the file at the top of this folder is the same test in the package org.apache.lucene.codecs.simpletext, as the finding page prints it: copied to lucene/codecs/src/test/org/apache/lucene/codecs/simpletext/ and run with ./gradlew :lucene:codecs:test --tests org.apache.lucene.codecs.simpletext.TestSimpleTextSortedSetConjunctionCount -Ptests.seed=DEADBEEF it reports 1 test completed, 1 failed, with the same exception, on main 9e9140c43b08, with -Ptests.asserts=true and with -Ptests.asserts=false.
- How to read the outcome: a failing test is the finding reproducing (the failure message states expected against actual, or names the exception that was thrown).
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
